import { beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const scriptPath = new URL('../../main/resources/static/js/room-lease.js', import.meta.url).pathname;
let values;
let requests;
let responses;
let nextId;

beforeEach(() => {
  values = new Map();
  requests = [];
  responses = [];
  nextId = 1;
  global.sessionStorage = {
    getItem(key) { return values.has(key) ? values.get(key) : null; },
    setItem(key, value) { values.set(key, String(value)); },
    removeItem(key) { values.delete(key); }
  };
  global.window = {};
  global.document = {
    body: { dataset: { roomId: '1' } },
    querySelectorAll() { return []; },
    getElementById() { return null; },
    addEventListener() {}
  };
  Object.defineProperty(globalThis, 'crypto', {
    configurable: true,
    value: { randomUUID: () => `00000000-0000-4000-8000-${String(nextId++).padStart(12, '0')}` }
  });
  global.fetch = async (url, options = {}) => {
    requests.push({ url, options });
    const response = responses.shift() || { status: 500, body: {} };
    return {
      ok: response.status >= 200 && response.status < 300,
      status: response.status,
      json: async () => response.body || {}
    };
  };
  delete require.cache[require.resolve(scriptPath)];
});

function loadLease() {
  return require(scriptPath);
}

test('takeover sends a new holder, current token and confirmation, then release uses returned token', async () => {
  const lease = loadLease();
  const oldHolder = '10000000-0000-4000-8000-000000000001';
  const oldToken = '20000000-0000-4000-8000-000000000002';
  const newToken = '30000000-0000-4000-8000-000000000003';
  sessionStorage.setItem('skryba.holderTabToken', oldHolder);
  sessionStorage.setItem('skryba.leaseToken.1', oldToken);
  responses.push({ status: 200, body: { leaseToken: newToken, holderTabToken: '40000000-0000-4000-8000-000000000004' } });

  const result = await lease.takeover(1, oldToken);

  assert.equal(result.leaseToken, newToken);
  const takeover = requests[0];
  assert.equal(takeover.url, '/api/rooms/1/lease/takeover');
  const body = JSON.parse(takeover.options.body);
  assert.equal(body.leaseToken, oldToken);
  assert.equal(body.confirm, true);
  assert.notEqual(body.holderTabToken, oldHolder);
  assert.equal(lease.getLeaseToken(1), newToken);

  responses.push({ status: 204, body: {} });
  assert.equal(await lease.release(1), true);
  assert.match(requests[1].url, new RegExp(`leaseToken=${newToken}`));
  assert.equal(lease.getLeaseToken(1), null);
});

test('ROOM_LOCKED shows the banner and prevents a conflicting acquire', async () => {
  const lease = loadLease();
  responses.push({ status: 409, body: { error: 'ROOM_LOCKED', lockBannerVisible: true } });

  const result = await lease.enter(1);

  assert.equal(result.locked, true);
  assert.equal(lease.isLocked(1), true);
  assert.equal(requests.length, 1);
  assert.equal(requests[0].url, '/api/rooms/1/lease');
});
