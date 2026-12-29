import { beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const scriptPath = new URL('../../main/resources/static/js/dictation.js', import.meta.url).pathname;
let state;

beforeEach(() => {
  state = { sockets: [], contexts: [], worklets: [], streams: [], listeners: {} };
  const elements = {
    'dictation-section': { value: 'A' },
    'dictation-transcript': { textContent: '' },
    'dictation-error': { textContent: '', hidden: true },
    'dictation-controls': { dataset: { approved: 'false' } },
    'nagraj-dictation': { disabled: false }
  };
  state.elements = elements;
  global.document = {
    body: { dataset: { sessionId: 'session-1' } },
    getElementById: (id) => elements[id] || null,
    querySelector: () => null,
    addEventListener: (name, handler) => { state.listeners[name] = handler; }
  };
  global.window = {};
  global.location = { protocol: 'https:', hostname: 'localhost' };
  Object.defineProperty(globalThis, 'navigator', {
    configurable: true,
    writable: true,
    value: {
      mediaDevices: {
        getUserMedia: async () => {
          const stream = {
            stopped: false,
            getTracks() {
              return [{ stop: () => { stream.stopped = true; } }];
            }
          };
          state.streams.push(stream);
          return stream;
        }
      }
    }
  });
  global.AudioContext = class {
    constructor() {
      this.closed = false;
      this.audioWorklet = { addModule: async () => {} };
      this.destination = {};
      state.contexts.push(this);
    }
    createMediaStreamSource() {
      return { connect() {}, disconnect() {} };
    }
    createGain() {
      return { connect() {}, gain: { value: 0 } };
    }
    async close() { this.closed = true; }
  };
  global.AudioWorkletNode = class {
    constructor() {
      this.parameters = { get: () => ({ value: 4 }) };
      this.port = {};
      state.worklets.push(this);
    }
    connect() {}
  };
  global.WebSocket = class {
    constructor(url) {
      this.url = url;
      this.readyState = 1;
      this.sent = [];
      this.closed = false;
      state.sockets.push(this);
    }
    send(data) { this.sent.push(data); }
    close() { this.closed = true; this.readyState = 3; }
  };
  global.WebSocket.OPEN = 1;
  global.WebSocket.CLOSED = 3;
  delete require.cache[require.resolve(scriptPath)];
});

function loadDictation() {
  return require(scriptPath);
}

test('captures one transient clip and streams it on release', async () => {
  const dictation = loadDictation();
  await dictation.start('A');
  const worklet = state.worklets[0];
  worklet.port.onmessage({ data: new Float32Array([1, 2]).buffer });
  worklet.port.onmessage({ data: new Float32Array([3]).buffer });

  dictation.stop();

  assert.equal(state.sockets[0].sent.length, 1);
  assert.deepEqual(Array.from(new Float32Array(state.sockets[0].sent[0])), [1, 2, 3]);
  assert.equal(state.streams[0].stopped, true);
  assert.equal(state.contexts[0].closed, true);
  assert.equal(state.sockets[0].closed, true);
});

test('RightCtrl starts and stops push-to-talk dictation', async () => {
  const dictation = loadDictation();
  await dictation.handleKeyDown({ code: 'RightControl', repeat: false, preventDefault() {} });
  assert.equal(state.sockets.length, 1);
  state.worklets[0].port.onmessage({ data: new Float32Array([4]).buffer });

  dictation.handleKeyUp({ code: 'RightControl', preventDefault() {} });

  assert.equal(state.sockets[0].sent.length, 1);
  assert.deepEqual(Array.from(new Float32Array(state.sockets[0].sent[0])), [4]);
});

test('Nagraj toggles dictation capture', async () => {
  const dictation = loadDictation();
  await dictation.toggle();
  assert.equal(state.sockets.length, 1);
  state.worklets[0].port.onmessage({ data: new Float32Array([5]).buffer });

  dictation.toggle();

  assert.equal(state.sockets[0].sent.length, 1);
  assert.deepEqual(Array.from(new Float32Array(state.sockets[0].sent[0])), [5]);
});

test('approved lock prevents capture and shows 403', async () => {
  const dictation = loadDictation();
  state.elements['dictation-controls'].dataset.approved = 'true';

  const result = await dictation.start('S');

  assert.equal(result, false);
  assert.equal(state.sockets.length, 0);
  assert.match(state.elements['dictation-error'].textContent, /SOAP_APPROVED_LOCKED.*403/);
});

test('displays transcript and sidecar errors without clearing transcript', async () => {
  const dictation = loadDictation();
  await dictation.start('A');
  const socket = state.sockets[0];
  socket.onmessage({ data: JSON.stringify({ section: 'A', text: 'dictated text' }) });
  assert.equal(state.elements['dictation-transcript'].textContent, 'dictated text');

  socket.onmessage({ data: JSON.stringify({ code: 'ASR_TIMEOUT', status: 504 }) });

  assert.match(state.elements['dictation-error'].textContent, /ASR_TIMEOUT.*504/);
  assert.equal(state.elements['dictation-transcript'].textContent, 'dictated text');
});
