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

  async function start() {
    const id = sessionId();
    const response = await fetch(`/api/sessions/${id}/recording/start`, { method: 'POST' });
    if (!response.ok) {
      throw new Error(`Recording start refused: ${response.status}`);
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
  }

  async function end() {
    const id = sessionId();
    await fetch(`/api/sessions/${id}/recording/end`, { method: 'POST' });
    stop();
  }

  async function cancel() {
    const id = sessionId();
    await fetch(`/api/sessions/${id}/recording/cancel`, { method: 'POST' });
    stop();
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

  window.VetAudioCapture = { start, end, cancel, stop };
})();
