(() => {
  async function responseBody(response) {
    try {
      return await response.json();
    } catch {
      return {};
    }
  }

  function lockedResponse(response, data) {
    return response.status === 409 &&
      (data.error === 'ROOM_LOCKED' || data.code === 'ROOM_LOCKED' || data.lockBannerVisible === true);
  }

  function component(roomId) {
    const lease = () => window.VetRoomLease;
    const capture = () => window.VetAudioCapture;
    const markLocked = (data = {}) => {
      if (lease()) {
        lease().handleConflict(roomId, data);
      }
      return null;
    };

    return {
      roomId: Number(roomId),
      screen: 'consent',
      consentConfirmed: false,
      species: 'Dog',
      gain: window.VetAudioPreflight?.getGain?.() ?? 4,
      micEnabled: true,
      locked: false,
      sessionId: null,
      recording: false,
      approved: false,
      revoked: false,
      error: '',
      transcriptStop: null,

      init() {
        if (window.location?.search && new URLSearchParams(window.location.search).get('revoked') === '1') {
          this.revoked = true;
        }
        if (document.body.dataset.sessionId) {
          this.sessionId = document.body.dataset.sessionId;
          this.connectTranscript();
        }
        if (lease()) {
          lease().enter(this.roomId, (state) => {
            this.locked = state.locked;
          }).catch((error) => {
            if (error.code !== 'ROOM_LOCKED') {
              this.error = error.message;
            }
          });
        }
      },

      selectSpecies(selected) {
        this.species = selected;
      },

      setGain(value) {
        this.gain = Number(value);
        window.VetAudioPreflight?.setGain(this.gain);
      },

      connectTranscript() {
        this.disconnectTranscript();
        const container = document.getElementById('transcript-stream');
        if (container && window.VetTranscriptStream) {
          this.transcriptStop = window.VetTranscriptStream.mount(this.sessionId, container);
        }
      },

      disconnectTranscript() {
        if (this.transcriptStop) {
          this.transcriptStop();
          this.transcriptStop = null;
        }
      },

      reviewUrl() {
        return this.sessionId
          ? `/rooms/${this.roomId}/review?sessionId=${encodeURIComponent(this.sessionId)}`
          : `/rooms/${this.roomId}`;
      },

      async ensureSession() {
        if (this.sessionId) {
          return this.sessionId;
        }
        if (lease() && !(await lease().ensureUnlocked(this.roomId))) {
          this.locked = true;
          return null;
        }
        const leaseToken = lease()?.getLeaseToken(this.roomId) || null;
        const response = await fetch('/api/sessions', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ roomId: this.roomId, species: this.species, leaseToken })
        });
        const data = await responseBody(response);
        if (lockedResponse(response, data)) {
          this.locked = true;
          return markLocked(data);
        }
        if (!response.ok) {
          this.error = data.message || `Nie udało się utworzyć sesji (${response.status})`;
          return null;
        }
        this.sessionId = data.sessionId;
        document.body.dataset.sessionId = this.sessionId;
        this.connectTranscript();
        const consentResponse = await fetch(`/api/sessions/${this.sessionId}/consent`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ clauseVersion: 'v1.3', consentConfirmed: true })
        });
        const consent = await responseBody(consentResponse);
        if (lockedResponse(consentResponse, consent)) {
          this.locked = true;
          return markLocked(consent);
        }
        if (!consentResponse.ok) {
          this.error = consent.message || `Zgoda nie została zarejestrowana (${consentResponse.status})`;
          return null;
        }
        this.consentConfirmed = true;
        this.revoked = false;
        this.error = '';
        return this.sessionId;
      },

      async continueToRecording() {
        if (!this.consentConfirmed || this.locked || !(await this.ensureSession())) {
          return false;
        }
        this.screen = 'recording';
        return true;
      },

      async startRecording() {
        if (this.locked || !this.micEnabled || !(await this.ensureSession())) {
          return false;
        }
        if (lease() && !(await lease().ensureUnlocked(this.roomId))) {
          this.locked = true;
          return false;
        }
        try {
          const started = await capture().start();
          this.recording = started !== false;
          this.error = started === false ? 'Nagrywanie zostało zablokowane.' : '';
          return this.recording;
        } catch (error) {
          if (error.code === 'ROOM_LOCKED' || error.status === 409) {
            this.locked = true;
            markLocked(error.data);
          } else {
            this.error = error.message;
          }
          return false;
        }
      },

      async endRecording() {
        if (this.locked || (lease() && !(await lease().ensureUnlocked(this.roomId)))) {
          this.locked = true;
          return false;
        }
        try {
          const ended = await capture().end();
          if (ended === false) {
            this.recording = false;
            return false;
          }
          this.recording = false;
          await this.loadReview();
          this.screen = 'review';
          return true;
        } catch (error) {
          if (error.code === 'ROOM_LOCKED' || error.status === 409) {
            this.locked = true;
            markLocked(error.data);
          } else {
            this.error = error.message;
          }
          return false;
        }
      },

      async cancelRecording() {
        if (this.locked || (lease() && !(await lease().ensureUnlocked(this.roomId)))) {
          this.locked = true;
          return false;
        }
        try {
          const cancelled = await capture().cancel();
          if (cancelled === false) {
            return false;
          }
          this.recording = false;
          this.sessionId = null;
          this.consentConfirmed = false;
          this.screen = 'consent';
          this.disconnectTranscript();
          delete document.body.dataset.sessionId;
          if (lease()) {
            await lease().release(this.roomId);
          }
          return true;
        } catch (error) {
          this.error = error.message;
          return false;
        }
      },

      async revokeConsent() {
        if (!this.sessionId) {
          return false;
        }
        try {
          const response = await fetch(`/api/sessions/${this.sessionId}/consent/revoke`, {
            method: 'POST'
          });
          const data = await responseBody(response);
          if (lockedResponse(response, data)) {
            this.locked = true;
            markLocked(data);
            return false;
          }
          if (!response.ok) {
            this.error = data.message || 'Nie udało się wycofać zgody.';
            return false;
          }
          if (capture()) {
            capture().stop();
          }
          this.recording = false;
          this.sessionId = null;
          delete document.body.dataset.sessionId;
          this.disconnectTranscript();
          this.revoked = true;
          this.consentConfirmed = false;
          this.screen = 'consent';
          return true;
        } catch (error) {
          this.error = error.message;
          return false;
        }
      },

      async createClinicianNote() {
        if (lease() && !(await lease().ensureUnlocked(this.roomId))) {
          this.locked = true;
          return false;
        }
        try {
          const response = await fetch('/api/sessions/clinician-note', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({
              roomId: this.roomId,
              species: this.species,
              leaseToken: lease()?.getLeaseToken(this.roomId) || null
            })
          });
          const data = await responseBody(response);
          if (lockedResponse(response, data)) {
            this.locked = true;
            markLocked(data);
            return false;
          }
          if (!response.ok) {
            this.error = data.message || 'Nie udało się utworzyć notatki klinicznej.';
            return false;
          }
          this.sessionId = data.sessionId;
          document.body.dataset.sessionId = this.sessionId;
          this.revoked = false;
          await this.loadReview();
          this.screen = 'review';
          return true;
        } catch (error) {
          this.error = error.message;
          return false;
        }
      },

      async loadReview() {
        if (!this.sessionId) {
          return false;
        }
        try {
          const response = await fetch(`/api/sessions/${this.sessionId}/soap`);
          const draft = await responseBody(response);
          if (lockedResponse(response, draft)) {
            this.locked = true;
            markLocked(draft);
            return false;
          }
          if (!response.ok) {
            return false;
          }
          for (const section of ['S', 'O', 'A', 'P']) {
            const textarea = document.getElementById(`review-${section}`);
            if (textarea) {
              textarea.value = draft[`section${section}`] || '';
            }
          }
          return true;
        } catch {
          return false;
        }
      },

      async saveReview() {
        if (!this.sessionId) {
          return false;
        }
        const value = (section) => document.getElementById(`review-${section}`)?.value || '';
        const response = await fetch(`/api/sessions/${this.sessionId}/soap`, {
          method: 'PUT',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            sectionS: value('S'),
            sectionO: value('O'),
            sectionA: value('A'),
            sectionP: value('P')
          })
        });
        if (lockedResponse(response, await responseBody(response))) {
          this.locked = true;
          return markLocked();
        }
        this.error = response.ok ? '' : 'Nie udało się zapisać przeglądu.';
        return response.ok;
      },

      async approve() {
        if (!this.sessionId || !window.VetApproval) {
          return false;
        }
        const approved = await window.VetApproval.approve(this.sessionId);
        this.approved = approved === true;
        return this.approved;
      }
    };
  }

  const api = { component };
  if (typeof window !== 'undefined') {
    window.VetRoomFlow = api;
  }
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
})();
