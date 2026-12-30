import { beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import { createRequire } from 'node:module';

const require = createRequire(import.meta.url);
const scriptPath = new URL('../../main/resources/static/js/dashboard.js', import.meta.url).pathname;
let values;

beforeEach(() => {
  values = new Map();
  global.localStorage = {
    getItem(key) { return values.has(key) ? values.get(key) : null; },
    setItem(key, value) { values.set(key, String(value)); }
  };
  global.window = {};
  delete require.cache[require.resolve(scriptPath)];
});

function loadDashboard() {
  return require(scriptPath);
}

test('collapse toggle explicitly persists skryba.roomsCollapsed', () => {
  const dashboard = loadDashboard();
  const component = dashboard.component();
  component.init();
  assert.equal(component.collapsed, false);

  component.toggle();
  assert.equal(component.collapsed, true);
  assert.equal(values.get('skryba.roomsCollapsed'), 'true');

  component.toggle();
  assert.equal(component.collapsed, false);
  assert.equal(values.get('skryba.roomsCollapsed'), 'false');
});

test('collapse state is restored from the same explicit key', () => {
  values.set('skryba.roomsCollapsed', 'true');
  const dashboard = loadDashboard();
  const component = dashboard.component();
  component.init();
  assert.equal(component.collapsed, true);
});
