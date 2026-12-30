(() => {
  const HOLDER_STORAGE_KEY = 'skryba.holderTabToken';
  const LEASE_STORAGE_PREFIX = 'skryba.leaseToken.';
  const states = new Map();
  let clickBound = false;

  function readSession(key) {
    try {
      return sessionStorage.getItem(key);
    } catch {
      return null;
    }
  }

  function writeSession(key, value) {
    try {
      sessionStorage.setItem(key, value);
    } catch {
      // The in-memory state still keeps the capability volatile for this page.
    }
  }

  function removeSession(key) {
    try {
      sessionStorage.removeItem(key);
    } catch {
      // Ignore storage restrictions; the in-memory capability is cleared below.
    }
  }

  function newUuid() {
    if (globalThis.crypto?.randomUUID) {
      return globalThis.crypto.randomUUID();
    }
    const bytes = new Uint8Array(16);
    if (globalThis.crypto?.getRandomValues) {
      globalThis.crypto.getRandomValues(bytes);
    } else {
      for (let index = 0; index < bytes.length; index += 1) {
        bytes[index] = Math.floor(Math.random() * 256);
      }
    }
    bytes[6] = (bytes[6] & 0x0f) | 0x40;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;
    const hex = Array.from(bytes, (value) => value.toString(16).padStart(2, '0')).join('');
    return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
  }

  function getHolderTabToken() {
    const existing = readSession(HOLDER_STORAGE_KEY);
    if (existing) {
      return existing;
    }
    const holder = newUuid();
    writeSession(HOLDER_STORAGE_KEY, holder);
    return holder;
  }

  function setHolderTabToken(holder) {
    writeSession(HOLDER_STORAGE_KEY, holder);
  }

  function getLeaseToken(roomId) {
    const state = states.get(Number(roomId));
    return readSession(LEASE_STORAGE_PREFIX + roomId) || state?.currentLeaseToken || null;
  }

  function setLeaseToken(roomId, token) {
    const state = stateFor(roomId);
    state.currentLeaseToken = token;
    if (token) {
      writeSession(LEASE_STORAGE_PREFIX + roomId, token);
    } else {
      removeSession(LEASE_STORAGE_PREFIX + roomId);
    }
  }

  function stateFor(roomId) {
    const key = Number(roomId);
    if (!states.has(key)) {
      states.set(key, {
        locked: false,
        acquired: false,
        currentLeaseToken: readSession(LEASE_STORAGE_PREFIX + key),
        ready: null,
        listeners: new Set()
      });
    }
    return states.get(key);
  }

  function banners(roomId) {
    if (typeof document === 'undefined' || !document.querySelectorAll) {
      return [];
    }
    const matches = Array.from(document.querySelectorAll('[data-tab-lease-lock-banner]'))
      .filter((banner) => String(banner.dataset.roomId) === String(roomId));
    if (document.getElementById) {
      const specific = document.getElementById(`tab-lease-lock-banner-${roomId}`);
      if (specific && !matches.includes(specific)) {
        matches.push(specific);
      }
    }
    return matches;
  }

  function setBanner(roomId, visible) {
    for (const banner of banners(roomId)) {
      banner.hidden = !visible;
      banner.dataset.visible = String(visible);
    }
  }

  function notify(roomId) {
    const state = stateFor(roomId);
    for (const listener of state.listeners) {
      listener({ locked: state.locked, bannerVisible: state.locked });
    }
    if (typeof document !== 'undefined' && document.dispatchEvent) {
      document.dispatchEvent(new CustomEvent('vetassistant:lease-state', {
        detail: { roomId: Number(roomId), locked: state.locked }
      }));
    }
  }

  function setLocked(roomId, locked) {
    const state = stateFor(roomId);
    state.locked = Boolean(locked);
    setBanner(roomId, state.locked);
    notify(roomId);
  }

  function isLocked(roomId) {
    return stateFor(roomId).locked;
  }

  async function body(response) {
    try {
      return await response.json();
    } catch {
      return {};
    }
  }

  function isLockedResponse(response, data) {
    return response.status === 409 &&
      (data.error === 'ROOM_LOCKED' || data.code === 'ROOM_LOCKED' || data.lockBannerVisible === true);
  }

  function failure(response, data) {
    const error = new Error(data.message || `Room request failed: ${response.status}`);
    error.status = response.status;
    error.code = data.error || data.code || 'ROOM_REQUEST_FAILED';
    error.data = data;
    return error;
  }

  function handleConflict(roomId, data = {}) {
    const state = stateFor(roomId);
    if (data.leaseToken) {
      state.currentLeaseToken = data.leaseToken;
    }
    setLocked(roomId, true);
    return { ...data, locked: true, bannerVisible: true };
  }

  async function acquire(roomId) {
    const state = stateFor(roomId);
    const holder = getHolderTabToken();
    const currentToken = getLeaseToken(roomId);
    const payload = { holderTabToken: holder };
    if (currentToken) {
      payload.leaseToken = currentToken;
    }
    const response = await fetch(`/api/rooms/${roomId}/lease`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(payload)
    });
    const data = await body(response);
    if (isLockedResponse(response, data)) {
      return handleConflict(roomId, data);
    }
    if (!response.ok) {
      throw failure(response, data);
    }
    setLeaseToken(roomId, data.leaseToken);
    state.acquired = true;
    setLocked(roomId, false);
    return { ...data, lease: data, locked: false, bannerVisible: false };
  }

  function enter(roomId, listener) {
    const state = stateFor(roomId);
    if (listener) {
      state.listeners.add(listener);
      listener({ locked: state.locked, bannerVisible: state.locked });
    }
    if (!state.ready) {
      state.ready = acquire(roomId)
        .catch((error) => {
          if (error.code === 'ROOM_LOCKED') {
            return handleConflict(roomId, error.data);
          }
          throw error;
        })
        .finally(() => {
          state.ready = null;
        });
    }
    return state.ready;
  }

  async function ensureUnlocked(roomId) {
    const state = stateFor(roomId);
    if (state.locked) {
      return false;
    }
    if (state.ready) {
      await state.ready;
    }
    if (state.locked) {
      return false;
    }
    if (state.acquired && getLeaseToken(roomId)) {
      return true;
    }
    const result = await acquire(roomId);
    return result.locked === false;
  }

  async function currentTokenForTakeover(roomId, suppliedToken) {
    if (suppliedToken) {
      return suppliedToken;
    }
    const state = stateFor(roomId);
    if (!state.locked) {
      const current = state.currentLeaseToken || getLeaseToken(roomId);
      if (current) {
        return current;
      }
    }
    const response = await fetch(`/api/rooms/${roomId}`);
    const status = await body(response);
    if (!response.ok) {
      throw failure(response, status);
    }
    return status.tabLeaseToken || state.currentLeaseToken || null;
  }

  async function takeover(roomId, suppliedToken) {
    const currentToken = await currentTokenForTakeover(roomId, suppliedToken);
    const newHolder = newUuid();
    setHolderTabToken(newHolder);
    const response = await fetch(`/api/rooms/${roomId}/lease/takeover`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        holderTabToken: newHolder,
        leaseToken: currentToken,
        confirm: true
      })
    });
    const data = await body(response);
    if (isLockedResponse(response, data)) {
      return handleConflict(roomId, data);
    }
    if (!response.ok) {
      throw failure(response, data);
    }
    setHolderTabToken(data.holderTabToken || newHolder);
    setLeaseToken(roomId, data.leaseToken);
    const state = stateFor(roomId);
    state.acquired = true;
    setLocked(roomId, false);
    return { ...data, lease: data, locked: false, bannerVisible: false };
  }

  async function release(roomId, suppliedToken) {
    const token = suppliedToken || getLeaseToken(roomId);
    if (!token) {
      return false;
    }
    const response = await fetch(
      `/api/rooms/${roomId}/lease?leaseToken=${encodeURIComponent(token)}`,
      { method: 'DELETE' }
    );
    const data = await body(response);
    if (isLockedResponse(response, data)) {
      handleConflict(roomId, data);
      return false;
    }
    if (!response.ok) {
      throw failure(response, data);
    }
    setLeaseToken(roomId, null);
    const state = stateFor(roomId);
    state.acquired = false;
    setLocked(roomId, false);
    return true;
  }

  class TabLeaseLockBanner {
    show(roomId, visible = true) {
      setBanner(roomId, visible);
    }

    hide(roomId) {
      setBanner(roomId, false);
    }
  }

  function bindTakeoverButtons() {
    if (clickBound || typeof document === 'undefined' || !document.addEventListener) {
      return;
    }
    clickBound = true;
    document.addEventListener('click', (event) => {
      const target = event.target;
      const button = target?.closest?.('[data-takeover-room]');
      if (!button) {
        return;
      }
      event.preventDefault();
      takeover(Number(button.dataset.takeoverRoom)).catch((error) => {
        if (error.code === 'ROOM_LOCKED') {
          setLocked(Number(button.dataset.takeoverRoom), true);
        }
      });
    });
  }

  function autoEnter() {
    if (typeof document === 'undefined' || document.body?.dataset.leaseEntry !== 'true') {
      return;
    }
    const roomId = Number(document.body.dataset.roomId);
    if (roomId >= 1 && roomId <= 3) {
      enter(roomId).catch((error) => {
        if (error.code === 'ROOM_LOCKED') {
          setLocked(roomId, true);
        }
      });
    }
  }

  const api = {
    enter,
    acquire,
    ensureUnlocked,
    takeover,
    release,
    handleConflict,
    getHolderTabToken,
    getLeaseToken,
    isLocked,
    setLocked,
    TabLeaseLockBanner,
    HOLDER_STORAGE_KEY,
    LEASE_STORAGE_PREFIX
  };
  if (typeof window !== 'undefined') {
    window.VetRoomLease = api;
    window.TabLeaseLockBanner = TabLeaseLockBanner;
  }
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
  bindTakeoverButtons();
  if (typeof document !== 'undefined') {
    if (document.readyState === 'loading') {
      document.addEventListener('DOMContentLoaded', autoEnter);
    } else {
      autoEnter();
    }
  }
})();
