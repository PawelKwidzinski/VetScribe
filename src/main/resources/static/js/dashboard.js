(() => {
  const STORAGE_KEY = 'skryba.roomsCollapsed';

  function readCollapsed() {
    return localStorage.getItem('skryba.roomsCollapsed') === 'true';
  }

  function writeCollapsed(collapsed) {
    localStorage.setItem('skryba.roomsCollapsed', String(collapsed));
  }

  function component() {
    return {
      collapsed: false,
      init() {
        this.collapsed = readCollapsed();
      },
      toggle() {
        this.collapsed = !this.collapsed;
        writeCollapsed(this.collapsed);
      }
    };
  }

  const api = { component, readCollapsed, writeCollapsed, STORAGE_KEY };
  if (typeof window !== 'undefined') {
    window.VetRoomDashboard = api;
  }
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
})();
