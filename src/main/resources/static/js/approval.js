(() => {
  function clearError() {
    const error = document.getElementById('approval-error');
    if (error) {
      error.textContent = '';
      error.hidden = true;
    }
  }

  function showError(code, status) {
    const error = document.getElementById('approval-error');
    if (error) {
      error.textContent = `${code} (${status})`;
      error.hidden = false;
    }
  }

  async function approve(sessionId) {
    const controls = document.getElementById('approval-controls');
    if (controls?.dataset.approved === 'true') {
      showError('SOAP_APPROVED_LOCKED', 403);
      return false;
    }
    clearError();
    try {
      const response = await fetch(`/api/sessions/${encodeURIComponent(sessionId)}/approve`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ confirmed: true })
      });
      if (!response.ok) {
        const data = await response.json().catch(() => ({}));
        showError(data.code || 'APPROVAL_FAILED', response.status);
        return false;
      }
      if (typeof window !== 'undefined' && window.location) {
        window.location.reload();
      }
      return true;
    } catch {
      showError('APPROVAL_ERROR', 503);
      return false;
    }
  }

  const api = { approve };
  if (typeof window !== 'undefined') {
    window.VetApproval = api;
  }
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
})();
