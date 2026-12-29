(() => {
  function clearError() {
    const error = document.getElementById('diagnosis-error');
    if (error) {
      error.textContent = '';
      error.hidden = true;
    }
  }

  function showError(code, status) {
    const error = document.getElementById('diagnosis-error');
    if (error) {
      error.textContent = `${code} (${status})`;
      error.hidden = false;
    }
  }

  function showPreview(entry) {
    const preview = document.getElementById('diagnosis-preview');
    if (preview) {
      preview.textContent = `${entry.srwCode} / ${entry.veNomCode} — ${entry.officialPolishName} (${entry.latinName}, ${entry.species})`;
    }
  }

  async function lookup(srwCode) {
    clearError();
    if (!srwCode || !srwCode.trim()) {
      showError('DIAGNOSIS_CODE_UNKNOWN', 400);
      return false;
    }
    try {
      const response = await fetch(`/api/diagnosis/catalog/${encodeURIComponent(srwCode)}`);
      if (!response.ok) {
        const data = await response.json().catch(() => ({}));
        showError(data.code || 'DIAGNOSIS_LOOKUP_FAILED', response.status);
        return false;
      }
      showPreview(await response.json());
      return true;
    } catch {
      showError('DIAGNOSIS_LOOKUP_ERROR', 503);
      return false;
    }
  }

  async function add(sessionId, srwCode) {
    clearError();
    if (!srwCode || !srwCode.trim()) {
      showError('DIAGNOSIS_CODE_UNKNOWN', 400);
      return false;
    }
    try {
      const response = await fetch(`/api/sessions/${encodeURIComponent(sessionId)}/diagnosis-codes`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ srwCode })
      });
      if (!response.ok) {
        const data = await response.json().catch(() => ({}));
        showError(data.code || 'DIAGNOSIS_CODE_UNKNOWN', response.status);
        return false;
      }
      if (typeof window !== 'undefined' && window.location) {
        window.location.reload();
      }
      return true;
    } catch {
      showError('DIAGNOSIS_SAVE_ERROR', 503);
      return false;
    }
  }

  const api = { lookup, add };
  if (typeof window !== 'undefined') {
    window.VetDiagnosis = api;
  }
  if (typeof module !== 'undefined' && module.exports) {
    module.exports = api;
  }
})();
