(() => {
  const SAMPLE_RATE = 48000;
  const WS_PORT = 8443;
  let context;
  let source;
  let worklet;
  let gainNode;
  let socket;
  let stream;

  function sessionId() {
    const id = document.body.dataset.sessionId;
    if (!id) {
      throw new Error('A volatile sessionId is required before capture');
    }
    return id;
  }

  function roomId() {
    const id = Number(document.body.dataset.roomId);
    return id >= 1 && id <= 3 ? id : null;
  }

  async function canOperate() {
    const lease = typeof window !== 'undefined' ? window.VetRoomLease : null;
    const id = roomId();
    if (!lease || !id) {
      return true;
    }
    return lease.ensureUnlocked ? lease.ensureUnlocked(id) : !lease.isLocked(id);
  }

  async function responseBody(response) {
    try {
      return await response.json();
    } catch {
      return {};
    }
  }

  function locked(response, data) {
    return response.status === 409 &&
      (data.error === 'ROOM_LOCKED' || data.code === 'ROOM_LOCKED' || data.lockBannerVisible === true);
  }

  function refused(response, data) {
    const error = new Error(data.message || `Recording request failed: ${response.status}`);
    error.status = response.status;
    error.code = data.error || data.code || 'RECORDING_REQUEST_FAILED';
    error.data = data;
    return error;
  }

  async function checkResponse(response) {
    const data = await responseBody(response);
    if (locked(response, data)) {
      if (typeof window !== 'undefined' && window.VetRoomLease && roomId()) {
        window.VetRoomLease.handleConflict(roomId(), data);
      }
      stop();
      return false;
    }
    if (!response.ok) {
      throw refused(response, data);
    }
    return true;
  }

  function navigateAfter(action) {
    if (typeof window === 'undefined' || !window.location || !document.body.dataset) {
      return;
    }
    const target = action === 'end'
      ? document.body.dataset.reviewUrl
      : document.body.dataset.consentUrl;
    if (target) {
      window.location.href = target;
    }
  }

  async function start() {
    if (!(await canOperate())) {
      return false;
    }
    const id = sessionId();
    const response = await fetch(`/api/sessions/${id}/recording/start`, { method: 'POST' });
    if (!(await checkResponse(response))) {
      return false;
    }
    stream = await navigator.mediaDevices.getUserMedia({
      audio: { sampleRate: SAMPLE_RATE, channelCount: 1 }
    });
    context = new AudioContext({ sampleRate: SAMPLE_RATE });
    await context.audioWorklet.addModule('/static/js/pcm-worklet.js');
    source = context.createMediaStreamSource(stream);
    worklet = new AudioWorkletNode(context, 'pcm-capture');
    worklet.parameters.get('gain').value = window.VetAudioPreflight.getGain();
    gainNode = context.createGain();
    gainNode.gain.value = 0;
    source.connect(worklet);
    worklet.connect(gainNode);
    gainNode.connect(context.destination);
    const protocol = location.protocol === 'https:' ? 'wss://' : 'ws://';
    socket = new WebSocket(`${protocol}${location.hostname}:${WS_PORT}/ws/audio?sessionId=${id}`);
    socket.binaryType = 'arraybuffer';
    worklet.port.onmessage = (event) => {
      if (socket.readyState === WebSocket.OPEN) {
        socket.send(event.data);
      }
    };
    return true;
  }

  async function end() {
    if (!(await canOperate())) {
      return false;
    }
    const id = sessionId();
    const response = await fetch(`/api/sessions/${id}/recording/end`, { method: 'POST' });
    if (!(await checkResponse(response))) {
      return false;
    }
    stop();
    navigateAfter('end');
    return true;
  }

  async function cancel() {
    if (!(await canOperate())) {
      return false;
    }
    const id = sessionId();
    const response = await fetch(`/api/sessions/${id}/recording/cancel`, { method: 'POST' });
    if (!(await checkResponse(response))) {
      return false;
    }
    stop();
    navigateAfter('cancel');
    return true;
  }

  function stop() {
    if (socket) {
      socket.close();
    }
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

  const api = { start, end, cancel, stop };
  if (typeof window !== 'undefined') {
    window.VetAudioCapture = api;
  }
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
})();
