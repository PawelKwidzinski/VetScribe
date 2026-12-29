(() => {
  const SECTIONS = new Set(['S', 'O', 'A', 'P']);
  let context;
  let source;
  let worklet;
  let gainNode;
  let stream;
  let socket;
  let chunks = [];
  let recording = false;
  let pendingClip = null;
  let activeSection = 'S';

  function sessionId() {
    return document.body.dataset.sessionId;
  }

  function selectedSection() {
    const select = document.getElementById('dictation-section');
    return select && SECTIONS.has(select.value) ? select.value : activeSection;
  }

  function isApproved() {
    const controls = document.getElementById('dictation-controls');
    return controls?.dataset.approved === 'true';
  }

  function clearError() {
    const error = document.getElementById('dictation-error');
    if (error) {
      error.textContent = '';
      error.hidden = true;
    }
  }

  function showError(code, status) {
    const error = document.getElementById('dictation-error');
    if (error) {
      error.textContent = `${code} (${status})`;
      error.hidden = false;
    }
  }

  function showTranscript(data) {
    const output = document.getElementById('dictation-transcript');
    if (output) {
      output.textContent = data.text;
    }
    const textarea = document.querySelector(`textarea[name="section${data.section}"]`);
    if (textarea) {
      textarea.value = textarea.value ? `${textarea.value}\n${data.text}` : data.text;
    }
    clearError();
  }

  function concatChunks() {
    const length = chunks.reduce((total, chunk) => total + chunk.length, 0);
    const result = new Float32Array(length);
    let offset = 0;
    for (const chunk of chunks) {
      result.set(chunk, offset);
      offset += chunk.length;
    }
    return result;
  }

  function cleanupAudio() {
    if (worklet) {
      worklet.port.onmessage = null;
    }
    if (source) {
      source.disconnect();
    }
    if (stream) {
      stream.getTracks().forEach((track) => track.stop());
    }
    if (context) {
      context.close();
    }
  }

  function finishClip(clip) {
    if (!socket) {
      return;
    }
    if (socket.readyState === WebSocket.OPEN) {
      if (clip.length > 0) {
        socket.send(clip.buffer);
      }
      socket.close();
    } else if (socket.readyState === 0) {
      pendingClip = clip;
      socket.onopen = () => {
        if (pendingClip) {
          socket.send(pendingClip.buffer);
          pendingClip = null;
        }
        socket.close();
      };
    } else {
      pendingClip = null;
    }
  }

  async function start(section) {
    if (recording) {
      return true;
    }
    if (isApproved()) {
      showError('SOAP_APPROVED_LOCKED', 403);
      return false;
    }
    if (!SECTIONS.has(section)) {
      showError('DICTATION_INVALID', 400);
      return false;
    }
    activeSection = section;
    chunks = [];
    pendingClip = null;
    clearError();
    try {
      stream = await navigator.mediaDevices.getUserMedia({
        audio: { sampleRate: 48000, channelCount: 1 }
      });
      context = new AudioContext({ sampleRate: 48000 });
      await context.audioWorklet.addModule('/static/js/pcm-worklet.js');
      source = context.createMediaStreamSource(stream);
      worklet = new AudioWorkletNode(context, 'pcm-capture');
      worklet.parameters.get('gain').value = window.VetAudioPreflight?.getGain?.() ?? 4;
      gainNode = context.createGain();
      gainNode.gain.value = 0;
      source.connect(worklet);
      worklet.connect(gainNode);
      gainNode.connect(context.destination);
      const protocol = location.protocol === 'https:' ? 'wss://' : 'ws://';
      socket = new WebSocket(
        `${protocol}${location.hostname}:8443/ws/dictation?sessionId=${sessionId()}&section=${section}`
      );
      socket.binaryType = 'arraybuffer';
      socket.onmessage = (event) => {
        try {
          const data = JSON.parse(event.data);
          if (data.code) {
            showError(data.code, data.status);
          } else {
            showTranscript(data);
          }
        } catch {
          showError('ASR_SIDECAR_ERROR', 503);
        }
      };
      socket.onerror = () => showError('ASR_SIDECAR_ERROR', 503);
      worklet.port.onmessage = (event) => {
        if (recording) {
          chunks.push(new Float32Array(event.data));
        }
      };
      recording = true;
      return true;
    } catch {
      recording = false;
      cleanupAudio();
      if (socket) {
        socket.close();
      }
      showError('AUDIO_CAPTURE_ERROR', 503);
      return false;
    }
  }

  function stop() {
    if (!recording) {
      return;
    }
    recording = false;
    const clip = concatChunks();
    chunks = [];
    finishClip(clip);
    cleanupAudio();
  }

  function toggle() {
    return recording ? stop() : start(selectedSection());
  }

  function handleKeyDown(event) {
    if (event.code === 'RightControl' && !event.repeat) {
      event.preventDefault();
      return start(selectedSection());
    }
  }

  function handleKeyUp(event) {
    if (event.code === 'RightControl') {
      event.preventDefault();
      stop();
    }
  }

  function destroy() {
    stop();
    if (typeof document.removeEventListener === 'function') {
      document.removeEventListener('keydown', handleKeyDown);
      document.removeEventListener('keyup', handleKeyUp);
    }
  }

  const api = { start, stop, toggle, handleKeyDown, handleKeyUp, destroy };
  if (typeof window !== 'undefined') {
    window.VetDictation = api;
  }
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
  if (typeof document !== 'undefined') {
    document.addEventListener('keydown', handleKeyDown);
    document.addEventListener('keyup', handleKeyUp);
  }
})();
