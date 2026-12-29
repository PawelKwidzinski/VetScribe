import { beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const scriptPath = new URL('../../main/resources/static/js/approval.js', import.meta.url).pathname;
let state;

beforeEach(() => {
  state = { requests: [], reloads: 0 };
  const controls = { dataset: { approved: 'false' } };
  const error = { textContent: '', hidden: true };
  global.document = {
    getElementById: (id) => {
      if (id === 'approval-controls') return controls;
      if (id === 'approval-error') return error;
      return null;
    }
  };
  global.window = { location: { reload: () => { state.reloads += 1; } } };
  global.fetch = async (url, options) => {
    state.requests.push({ url, options });
    return { ok: true, status: 200, json: async () => ({}) };
  };
  delete require.cache[require.resolve(scriptPath)];
});

function loadApproval() {
  return require(scriptPath);
}

test('approval posts explicit confirmation and reloads approved review', async () => {
  const approval = loadApproval();

  const result = await approval.approve('session-1');

  assert.equal(result, true);
  assert.equal(state.requests.length, 1);
  assert.equal(state.requests[0].url, '/api/sessions/session-1/approve');
  assert.equal(state.requests[0].options.method, 'POST');
  assert.equal(state.requests[0].options.headers['Content-Type'], 'application/json');
  assert.deepEqual(JSON.parse(state.requests[0].options.body), { confirmed: true });
  assert.equal(state.reloads, 1);
});

test('approved lock prevents another approval without network request', async () => {
  const approval = loadApproval();
  global.document.getElementById('approval-controls').dataset.approved = 'true';

  const result = await approval.approve('session-1');

  assert.equal(result, false);
  assert.equal(state.requests.length, 0);
  assert.match(global.document.getElementById('approval-error').textContent, /SOAP_APPROVED_LOCKED.*403/);
});

test('approval errors are shown without reloading or losing review', async () => {
  const approval = loadApproval();
  global.fetch = async () => ({ ok: false, status: 409, json: async () => ({ code: 'APPROVAL_CONFLICT' }) });

  const result = await approval.approve('session-1');

  assert.equal(result, false);
  assert.equal(state.reloads, 0);
  assert.match(global.document.getElementById('approval-error').textContent, /APPROVAL_CONFLICT.*409/);
  assert.equal(global.document.getElementById('approval-error').hidden, false);
});
