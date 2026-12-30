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

  window.VetMetrics = {
    save(sessionId, metricId, valueText) {
      return request('PUT', `/api/sessions/${sessionId}/metrics/${metricId}`, { valueText });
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
