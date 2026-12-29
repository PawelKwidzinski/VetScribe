(() => {
  const SECTIONS = new Set(['S', 'O', 'A', 'P']);
  const payloads = new Map();

  function clearError() {
    const error = document.getElementById('export-error');
    if (error) {
      error.textContent = '';
      error.hidden = true;
    }
  }

  function showError(code, status) {
    const error = document.getElementById('export-error');
    if (error) {
      error.textContent = `${code} (${status})`;
      error.hidden = false;
    }
  }

  async function getPayload(sessionId) {
    const controls = document.getElementById('approval-controls');
    if (!controls || controls.dataset.approved !== 'true') {
      showError('EXPORT_NOT_APPROVED', 403);
      return null;
    }
    if (payloads.has(sessionId)) {
      return payloads.get(sessionId);
    }
    try {
      const response = await fetch(`/api/sessions/${encodeURIComponent(sessionId)}/export`);
      if (!response.ok) {
        const data = await response.json().catch(() => ({}));
        showError(data.code || 'EXPORT_FAILED', response.status);
        return null;
      }
      const payload = await response.json();
      payloads.set(sessionId, payload);
      return payload;
    } catch {
      showError('EXPORT_ERROR', 503);
      return null;
    }
  }

  async function writeClipboard(data) {
    const item = new ClipboardItem(data);
    await navigator.clipboard.write([item]);
  }

  async function exportFull(sessionId) {
    clearError();
    const payload = await getPayload(sessionId);
    if (!payload) {
      return false;
    }
    try {
      await writeClipboard({
        'text/html': new Blob([payload.html], { type: 'text/html' }),
        'text/plain': new Blob([payload.plain], { type: 'text/plain' })
      });
      return true;
    } catch {
      showError('EXPORT_CLIPBOARD_ERROR', 503);
      return false;
    }
  }

  async function copySection(sessionId, section) {
    clearError();
    if (!SECTIONS.has(section)) {
      showError('EXPORT_SECTION_INVALID', 400);
      return false;
    }
    const payload = await getPayload(sessionId);
    if (!payload) {
      return false;
    }
    try {
      await writeClipboard({
        'text/plain': new Blob([payload.sectionPlain[section]], { type: 'text/plain' })
      });
      return true;
    } catch {
      showError('EXPORT_CLIPBOARD_ERROR', 503);
      return false;
    }
  }

  const api = { exportFull, copySection };
  if (typeof window !== 'undefined') {
    window.VetExport = api;
  }
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
})();
