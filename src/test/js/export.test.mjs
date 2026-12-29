import { beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const scriptPath = new URL('../../main/resources/static/js/export.js', import.meta.url).pathname;
let state;

beforeEach(() => {
  state = { requests: [], writes: [] };
  const controls = { dataset: { approved: 'true' } };
  const error = { textContent: '', hidden: true };
  global.document = {
    getElementById: (id) => {
      if (id === 'approval-controls') return controls;
      if (id === 'export-error') return error;
      return null;
    }
  };
  global.window = {};
  global.ClipboardItem = class {
    constructor(data) {
      this.data = data;
    }
  };
  Object.defineProperty(globalThis, 'navigator', {
    configurable: true,
    writable: true,
    value: {
      clipboard: {
        write: async (items) => {
          state.writes.push(items);
        }
      }
    }
  });
  global.fetch = async (url) => {
    state.requests.push(url);
    return {
      ok: true,
      status: 200,
      json: async () => ({
        sessionId: 'session-1',
        approved: true,
        html: '<h1>edited S</h1>',
        plain: 'S\nedited S',
        sectionPlain: { S: 'edited S', O: 'edited O', A: 'edited A', P: 'edited P' }
      })
    };
  };
  delete require.cache[require.resolve(scriptPath)];
});

function loadExport() {
  return require(scriptPath);
}

test('full export writes HTML and plain text in one ClipboardItem', async () => {
  const exporter = loadExport();

  const result = await exporter.exportFull('session-1');

  assert.equal(result, true);
  assert.deepEqual(state.requests, ['/api/sessions/session-1/export']);
  assert.equal(state.writes.length, 1);
  const data = state.writes[0][0].data;
  assert.deepEqual(Object.keys(data).sort(), ['text/html', 'text/plain']);
  assert.equal(await data['text/html'].text(), '<h1>edited S</h1>');
  assert.equal(await data['text/plain'].text(), 'S\nedited S');
});

test('section copy writes plain text only and preserves full dual-format export', async () => {
  const exporter = loadExport();

  assert.equal(await exporter.copySection('session-1', 'A'), true);
  assert.equal(await exporter.exportFull('session-1'), true);

  assert.equal(state.requests.length, 1);
  const sectionData = state.writes[0][0].data;
  assert.deepEqual(Object.keys(sectionData), ['text/plain']);
  assert.equal(await sectionData['text/plain'].text(), 'edited A');
  const fullData = state.writes[1][0].data;
  assert.deepEqual(Object.keys(fullData).sort(), ['text/html', 'text/plain']);
});

test('unapproved export is blocked without fetching or writing clipboard', async () => {
  const exporter = loadExport();
  global.document.getElementById('approval-controls').dataset.approved = 'false';

  const result = await exporter.exportFull('session-1');

  assert.equal(result, false);
  assert.equal(state.requests.length, 0);
  assert.equal(state.writes.length, 0);
  assert.match(global.document.getElementById('export-error').textContent, /EXPORT_NOT_APPROVED.*403/);
});
