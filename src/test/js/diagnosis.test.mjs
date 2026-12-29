import { beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const scriptPath = new URL('../../main/resources/static/js/diagnosis.js', import.meta.url).pathname;
let state;

beforeEach(() => {
  state = { requests: [], reloads: 0 };
  const elements = {
    'diagnosis-preview': { textContent: '' },
    'diagnosis-error': { textContent: '', hidden: true }
  };
  global.document = { getElementById: (id) => elements[id] || null };
  global.window = { location: { reload: () => { state.reloads += 1; } } };
  global.fetch = async (url, options) => {
    state.requests.push({ url, options });
    return {
      ok: true,
      status: 200,
      json: async () => ({
        srwCode: 'SRW-STO-001',
        veNomCode: 'VN-STO-001',
        officialPolishName: 'Choroba przyzębia',
        latinName: 'Morbus periodontalis',
        species: 'Pies / Kot'
      })
    };
  };
  delete require.cache[require.resolve(scriptPath)];
});

function loadDiagnosis() {
  return require(scriptPath);
}

test('exact catalog lookup renders deterministic grounded fields', async () => {
  const diagnosis = loadDiagnosis();

  const result = await diagnosis.lookup('SRW-STO-001');

  assert.equal(result, true);
  assert.equal(state.requests[0].url, '/api/diagnosis/catalog/SRW-STO-001');
  assert.match(global.document.getElementById('diagnosis-preview').textContent, /SRW-STO-001.*VN-STO-001/);
  assert.match(global.document.getElementById('diagnosis-preview').textContent, /Choroba przyzębia/);
});

test('unknown code shows DIAGNOSIS_CODE_UNKNOWN without reloading', async () => {
  const diagnosis = loadDiagnosis();
  global.fetch = async (url, options) => {
    state.requests.push({ url, options });
    return { ok: false, status: 400, json: async () => ({ code: 'DIAGNOSIS_CODE_UNKNOWN' }) };
  };

  const result = await diagnosis.add('session-1', 'UNKNOWN');

  assert.equal(result, false);
  assert.equal(state.reloads, 0);
  assert.match(global.document.getElementById('diagnosis-error').textContent, /DIAGNOSIS_CODE_UNKNOWN.*400/);
  assert.deepEqual(JSON.parse(state.requests[0].options.body), { srwCode: 'UNKNOWN' });
});

test('valid code is stored and review reloads', async () => {
  const diagnosis = loadDiagnosis();

  const result = await diagnosis.add('session-1', 'SRW-STO-001');

  assert.equal(result, true);
  assert.equal(state.requests[0].url, '/api/sessions/session-1/diagnosis-codes');
  assert.equal(state.requests[0].options.method, 'POST');
  assert.equal(state.reloads, 1);
});
