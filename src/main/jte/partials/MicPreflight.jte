@param String modalTitle
<div id="mic-config-modal" hidden class="fixed inset-0 z-40 flex items-center justify-center p-4" aria-labelledby="mic-modal-title">
  <div class="absolute inset-0 bg-slate-900/60 backdrop-blur-sm" data-mic-modal-close aria-hidden="true"></div>
  <div role="dialog" aria-modal="true" class="relative w-full max-w-md rounded-2xl border border-slate-200 bg-white p-5 shadow-2xl dark:border-slate-700 dark:bg-slate-900">
    <div class="mb-4 flex items-center justify-between gap-3">
      <h2 id="mic-modal-title" class="text-sm font-semibold text-slate-800 dark:text-slate-100">${modalTitle}</h2>
      <button type="button" data-mic-modal-close aria-label="Zamknij" class="grid h-8 w-8 place-items-center rounded-lg text-slate-400 transition hover:bg-slate-100 hover:text-slate-700 dark:hover:bg-slate-800 dark:hover:text-slate-200">
        <svg class="h-4 w-4" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18"/></svg>
      </button>
    </div>
    <div class="mb-4">
      <div class="mb-1.5 flex items-center justify-between text-xs font-semibold text-slate-600 dark:text-slate-300">
        <label for="mic-gain-slider">Wzmocnienie mikrofonu</label>
        <span id="mic-gain-value" data-mic-gain-value class="font-mono tabular-nums text-teal-700 dark:text-teal-400">4.0×</span>
      </div>
      <input id="mic-gain-slider" data-mic-gain type="range" min="1" max="8" step="0.5" value="4" class="w-full accent-teal-700">
    </div>
    <button id="mic-test-toggle" type="button" class="h-10 w-full rounded-xl bg-teal-700 text-sm font-semibold text-white transition hover:bg-teal-800 focus:outline-none focus:ring-2 focus:ring-teal-500 focus:ring-offset-2 dark:focus:ring-offset-slate-900">
      Sprawdź dostęp mikrofonu
    </button>
    <p id="mic-preflight-status" data-mic-preflight-status role="status" class="mt-3 text-xs leading-relaxed text-slate-500 dark:text-slate-400">Test nie zapisuje nagrania. Wzmocnienie pozostaje w pamięci tej przeglądarki.</p>
  </div>
</div>
