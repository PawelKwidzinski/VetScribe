import { beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const scriptPath = new URL('../../main/resources/static/js/audio-capture.js', import.meta.url).pathname;
let requests;
let mediaRequests;
let conflicts;

beforeEach(() => {
  requests = 0;
  mediaRequests = 0;
  conflicts = 0;
  global.document = { body: { dataset: { sessionId: 'session-1', roomId: '1' } } };
  global.window = {
    VetRoomLease: {
      ensureUnlocked: async () => true,
      isLocked: () => false,
      handleConflict: () => { conflicts += 1; }
    }
  };
  global.fetch = async () => {
    requests += 1;
    return { ok: false, status: 409, json: async () => ({ error: 'ROOM_LOCKED' }) };
  };
  Object.defineProperty(globalThis, 'navigator', {
    configurable: true,
    value: { mediaDevices: { getUserMedia: async () => { mediaRequests += 1; } } }
  });
  delete require.cache[require.resolve(scriptPath)];
});

function loadCapture() {
  return require(scriptPath);
}

test('a locked tab cannot start capture or request the microphone', async () => {
  const capture = loadCapture();
  window.VetRoomLease.ensureUnlocked = async () => false;

  assert.equal(await capture.start(), false);
  assert.equal(requests, 0);
  assert.equal(mediaRequests, 0);
});

test('ROOM_LOCKED from recording start shows conflict state without opening audio', async () => {
  const capture = loadCapture();

  assert.equal(await capture.start(), false);
  assert.equal(requests, 1);
  assert.equal(conflicts, 1);
  assert.equal(mediaRequests, 0);
});
