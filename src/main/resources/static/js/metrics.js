(() => {
  async function request(method, url, body) {
    const response = await fetch(url, {
      method,
      headers: { 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body)
    });
    if (!response.ok) {
      throw new Error(`Metric request failed: ${response.status}`);
    }
    return response.json();
  }

  function adjustedValue(current, delta) {
    const parsed = Number(String(current).replace(',', '.')) || 0;
    const value = parsed + delta;
    return Number.isInteger(value) ? String(value) : value.toFixed(1).replace('.', ',');
  }

  window.VetMetrics = {
    save(sessionId, metricId, valueText) {
      return request('PUT', `/api/sessions/${sessionId}/metrics/${metricId}`, { valueText });
    },
    adjust(sessionId, metricId, current, delta) {
      return this.save(sessionId, metricId, adjustedValue(current, delta));
    },
    addCustom(sessionId, canonicalName, valueText, unit) {
      return request('POST', `/api/sessions/${sessionId}/metrics/custom`, {
        canonicalName,
        valueText,
        unit
      });
    }
  };
})();
