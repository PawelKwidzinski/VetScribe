(() => {
  function mount(sessionId, container) {
    if (!sessionId || !container) {
      return () => {};
    }

    let stopped = false;
    let timer = null;
    let lastSignature = '';

    function render(segments) {
      const placeholder = container.querySelector('[data-transcript-placeholder]');
      if (placeholder) {
        placeholder.hidden = segments.length > 0;
      }
      container.querySelectorAll('.transcript-line').forEach((line) => line.remove());
      for (const segment of segments) {
        const line = document.createElement('p');
        line.className = 'transcript-line';
        line.dataset.sequenceOrder = String(segment.sequenceOrder);
        line.textContent = segment.text;
        container.appendChild(line);
      }
      container.scrollTop = container.scrollHeight;
    }

    async function refresh() {
      if (stopped) {
        return;
      }
      try {
        const response = await fetch(
          `/api/sessions/${encodeURIComponent(sessionId)}/transcript`,
          { headers: { Accept: 'application/json' } }
        );
        if (!response.ok) {
          throw new Error(`Transcript request failed: ${response.status}`);
        }
        const data = await response.json();
        const segments = Array.isArray(data.segments) ? data.segments : [];
        const signature = JSON.stringify(
          segments.map((segment) => [segment.sequenceOrder, segment.text])
        );
        if (signature !== lastSignature) {
          lastSignature = signature;
          render(segments);
        }
      } catch {
        // Keep the last good transcript and retry without interrupting recording.
      } finally {
        if (!stopped) {
          timer = setTimeout(refresh, 500);
        }
      }
    }

    refresh();
    return () => {
      stopped = true;
      if (timer) {
        clearTimeout(timer);
      }
    };
  }

  window.VetTranscriptStream = { mount };
})();
