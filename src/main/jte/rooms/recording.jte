@param java.util.UUID sessionId
@param int roomId
@param String recordingState
@param String consentState
<!doctype html>
<html lang="pl">
  <head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Medyczny Skryba — nagrywanie · Gabinet ${roomId}</title>
    <link rel="stylesheet" href="/static/css/app.css">
    <script src="/static/js/theme.js"></script>
  </head>
  <body
    data-session-id="${sessionId.toString()}"
    data-room-id="${roomId}"
    data-lease-entry="true"
    data-review-url="/rooms/${roomId}/review?sessionId=${sessionId.toString()}"
    data-consent-url="/rooms/${roomId}"
    x-data="{ recordingState: '${recordingState}', consentState: '${consentState}', gain: VetAudioPreflight.getGain(), micEnabled: true, transcriptStop: null, init() { this.transcriptStop = VetTranscriptStream.mount('${sessionId.toString()}', document.getElementById('transcript-stream')); }, destroy() { if (this.transcriptStop) this.transcriptStop(); } }"
    class="min-h-screen bg-slate-100 text-slate-800 transition-colors dark:bg-slate-950 dark:text-slate-200">
    <header class="sticky top-0 z-20 border-b border-slate-200 bg-white/90 backdrop-blur transition-colors dark:border-slate-800 dark:bg-slate-900/90">
      <div class="mx-auto flex max-w-[1640px] items-center justify-between gap-4 px-4 py-3 sm:px-6 2xl:px-8">
        <div class="flex items-center gap-3"><span class="grid h-9 w-9 place-items-center rounded-xl bg-teal-700 text-base font-bold text-white shadow-sm">S</span><span><span class="block text-sm font-semibold leading-tight text-slate-900 dark:text-slate-100 sm:text-base">Medyczny Skryba</span><span class="text-xs text-slate-500 dark:text-slate-400">Gabinet weterynaryjny · <a href="/rooms/${roomId}" data-room-badge class="font-semibold text-teal-700 dark:text-teal-400 hover:underline">Gabinet ${roomId}</a></span></span></div>
        <nav data-step-nav class="flex items-center gap-1.5 rounded-xl bg-slate-100 p-1 text-xs font-medium dark:bg-slate-800 sm:text-sm" aria-label="Ekrany wizyty">
          <a href="/rooms/${roomId}" id="nav-step-1" class="step-item rounded-lg px-4 py-2 font-medium text-slate-400 transition hover:text-teal-600 dark:text-slate-500"><span>1. Zgoda</span></a>
          <a href="/rooms/${roomId}/recording?sessionId=${sessionId.toString()}" id="nav-step-2" aria-current="step" class="step-item step-active rounded-lg bg-white px-4 py-2 font-semibold text-teal-700 shadow-sm ring-1 ring-teal-500/20 dark:bg-slate-900 dark:text-teal-400"><span>2. Nagrywanie</span></a>
          <a href="/rooms/${roomId}/review?sessionId=${sessionId.toString()}" id="nav-step-3" class="step-item rounded-lg px-4 py-2 font-medium text-slate-400 transition hover:text-teal-600 dark:text-slate-500"><span>3. Akceptacja</span></a>
        </nav>
        <div class="flex items-center gap-2 text-xs sm:gap-3">
          <span id="nav-rec-timer" data-rec-timer data-recorded-ms="0" data-recording-since="0" data-server-now="0" class="inline-flex font-mono text-lg font-semibold tabular-nums text-slate-700 dark:text-slate-200">00:00</span>
          <span id="nav-species-badge" data-species-badge class="hidden items-center rounded-full border border-teal-200 bg-teal-50 px-2.5 py-1 font-semibold text-teal-700 dark:border-teal-900 dark:bg-teal-950/60 dark:text-teal-400 lg:inline-flex"><span data-species-label>—</span></span>
          <button type="button" data-mic-modal-open aria-haspopup="dialog" aria-label="Test mikrofonu" class="inline-flex h-9 items-center gap-1.5 rounded-lg border border-slate-300 px-2.5 font-semibold text-slate-500 transition hover:border-teal-500 hover:text-teal-600 dark:border-slate-600 dark:text-slate-400 dark:hover:text-teal-400"><svg class="h-4 w-4" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 1a3 3 0 00-3 3v7a3 3 0 006 0V4a3 3 0 00-3-3z"/><path d="M19 10v1a7 7 0 01-14 0v-1M12 18v4"/></svg><span>Testuj</span></button>
          <button type="button" data-theme-toggle aria-label="Przełącz motyw" aria-pressed="false" class="grid h-9 w-9 place-items-center rounded-lg border border-slate-300 text-slate-500 transition hover:border-teal-500 hover:text-teal-600 dark:border-slate-600 dark:text-slate-400 dark:hover:text-teal-400"><svg class="h-4 w-4 dark:hidden" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="4"/><path d="M12 2v2m0 16v2M4.9 4.9l1.4 1.4m11.4 11.4l1.4 1.4M2 12h2m16 0h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/></svg><svg class="hidden h-4 w-4 dark:block" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true"><path d="M21 12.8A9 9 0 1111.2 3a7 7 0 009.8 9.8z"/></svg></button>
          <span class="hidden items-center gap-1.5 rounded-full border border-emerald-200 bg-emerald-50 px-2.5 py-1 text-emerald-700 dark:border-emerald-900 dark:bg-emerald-950/60 dark:text-emerald-400 lg:inline-flex"><svg class="h-3.5 w-3.5" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true"><path d="M5 13l4 4L19 7"/></svg>100% lokalnie · offline</span>
        </div>
      </div>
    </header>

    <main data-recording-screen data-no-session="false" class="mx-auto max-w-[1480px] space-y-4 px-4 pb-6 pt-4 sm:px-6 2xl:px-8">
      @template.rooms.TabLeaseLockBanner(roomId, false)
      <div class="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm dark:border-slate-800 dark:bg-slate-900"><div class="flex flex-wrap items-center justify-between gap-3"><div><h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">Kokpit nagrywania — Gabinet ${roomId}</h1><p class="mt-0.5 text-xs text-slate-500 dark:text-slate-400">Transkrypcja i asystent kliniczny w jednym widoku</p></div><span id="recording-state-badge" data-state-badge class="inline-flex items-center rounded-full border border-teal-200 bg-teal-50 px-3 py-1.5 text-sm font-semibold text-teal-700 dark:border-teal-900 dark:bg-teal-950/60 dark:text-teal-400" x-text="recordingState">${recordingState}</span></div></div>
      <div id="audio-control-bar" class="rounded-2xl border border-slate-200 bg-white px-5 py-3 shadow-sm dark:border-slate-800 dark:bg-slate-900"><div class="flex flex-wrap items-center justify-between gap-3"><span class="text-xs text-slate-500 dark:text-slate-400">Stan zgody: <strong x-text="consentState" class="text-slate-700 dark:text-slate-200">${consentState}</strong></span><a href="/rooms/${roomId}" class="text-sm font-medium text-teal-700 hover:underline dark:text-teal-400">Wróć do zgody</a></div></div>
      <div class="flex flex-col items-stretch gap-4 lg:flex-row">
        <section class="flex max-h-[70vh] w-full flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900 lg:h-[calc(100vh-195px)] lg:max-h-none lg:min-h-0 lg:w-[54%]" aria-label="Transkrypcja nagrania">
          <div class="flex min-h-[78px] shrink-0 flex-wrap items-center justify-between gap-2 border-b border-slate-100 px-5 py-4 dark:border-slate-800"><div><h2 class="text-sm font-semibold text-slate-700 dark:text-slate-200">Transkrypcja nagrania</h2><span class="text-xs text-slate-400 dark:text-slate-500">mowa z gabinetu · tylko lokalnie</span></div><div id="recording-controls" class="flex flex-wrap items-center gap-2" data-rec-state="${recordingState}">
            @if(recordingState == "ENDED" && consentState == "CONSENT_GRANTED")
              <button id="start-recording" type="button" x-on:click="micEnabled && VetAudioCapture.start()" x-bind:disabled="recordingState !== 'ENDED' || consentState !== 'CONSENT_GRANTED' || !micEnabled" class="flex h-10 items-center gap-2 rounded-xl bg-red-600 px-4 text-sm font-semibold text-white shadow-sm transition hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-40"><span class="h-2.5 w-2.5 rounded-full bg-white"></span>Start</button>
            @else
              <button
                id="start-recording"
                type="button"
                x-on:click="micEnabled && VetAudioCapture.start()"
                x-bind:disabled="recordingState !== 'ENDED' || consentState !== 'CONSENT_GRANTED' || !micEnabled"
                disabled
                class="flex h-10 items-center gap-2 rounded-xl bg-red-600 px-4 text-sm font-semibold text-white shadow-sm transition hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-40"><span class="h-2.5 w-2.5 rounded-full bg-white"></span>Start</button>
            @endif
            <button id="end-recording" type="button" x-on:click="VetAudioCapture.end()" x-bind:disabled="recordingState !== 'RECORDING'" class="flex h-10 items-center gap-2 rounded-xl bg-slate-900 px-4 text-sm font-semibold text-white transition hover:bg-slate-800 disabled:opacity-40 dark:bg-slate-700 dark:hover:bg-slate-600">End Consultation</button>
            <button id="cancel-recording" type="button" x-on:click="VetAudioCapture.cancel()" class="flex h-10 items-center rounded-xl border border-red-300 px-4 text-sm font-semibold text-red-700 transition hover:bg-red-50 dark:border-red-800 dark:text-red-300 dark:hover:bg-red-950/40">Cancel</button>
          </div></div>
          <div id="transcript-stream" class="transcript-scroll flex-1 space-y-4 overflow-y-auto px-5 py-4 text-sm leading-relaxed" aria-live="polite"><div data-transcript-placeholder class="rounded-xl border border-slate-200 bg-slate-50/70 p-4 dark:border-slate-800 dark:bg-slate-800/40"><div class="mb-2.5 flex items-center justify-between border-b border-slate-200/60 pb-2 text-xs dark:border-slate-700/60"><span class="inline-flex items-center gap-1.5 font-semibold text-teal-700 dark:text-teal-400"><span class="h-2 w-2 rounded-full bg-teal-500"></span>Jednolity strumień mowy (gabinet)</span></div><p class="italic text-slate-500 dark:text-slate-400">Transkrypcja pojawi się tutaj po rozpoczęciu nagrania.</p></div><div data-transcript-flow class="hidden"></div></div>
        </section>
        <section class="flex max-h-[70vh] w-full flex-col overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm dark:border-slate-800 dark:bg-slate-900 lg:h-[calc(100vh-195px)] lg:max-h-none lg:min-h-0 lg:w-[46%]" aria-label="Asystent kliniczny">
          <div class="flex min-h-[78px] shrink-0 items-center border-b border-slate-100 px-5 py-4 dark:border-slate-800"><div><h2 class="text-sm font-semibold text-slate-800 dark:text-slate-100">Status wizyty — Asystent kliniczny</h2><p class="mt-0.5 text-xs text-slate-400 dark:text-slate-500">Parametry i objawy rejestrowane z wypowiedzi w gabinecie</p></div></div>
          <div class="transcript-scroll flex-1 space-y-4 overflow-y-auto px-5 py-4 text-sm leading-relaxed">
            <div class="rounded-xl border border-slate-200 bg-slate-50/50 p-4 dark:border-slate-800 dark:bg-slate-800/30"><div class="mb-2.5 text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">Zapisane parametry fizykalne</div><div id="crucial-params" data-crucial-params class="space-y-2.5">
              <div data-param-tier="basic" class="space-y-1.5"><div class="text-[10px] font-bold uppercase tracking-wider text-slate-400 dark:text-slate-500">Podstawowe</div><div class="flex flex-wrap gap-1.5"><span data-param-chip data-param-key="weightKg" class="inline-flex rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs dark:border-slate-700 dark:bg-slate-800">Masa ciała <span data-param-value class="ml-1.5 font-semibold text-slate-400 dark:text-slate-500">--</span></span><span data-param-chip data-param-key="temperatureC" class="inline-flex rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs dark:border-slate-700 dark:bg-slate-800">Temperatura <span data-param-value class="ml-1.5 font-semibold text-slate-400 dark:text-slate-500">--</span></span><span data-param-chip data-param-key="heartRateBpm" class="inline-flex rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs dark:border-slate-700 dark:bg-slate-800">Tętno <span data-param-value class="ml-1.5 font-semibold text-slate-400 dark:text-slate-500">--</span></span><span data-param-chip data-param-key="respiratoryRateBpm" class="inline-flex rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs dark:border-slate-700 dark:bg-slate-800">Oddechy <span data-param-value class="ml-1.5 font-semibold text-slate-400 dark:text-slate-500">--</span></span></div></div>
              <div data-param-tier="extended" class="space-y-1.5"><div class="flex justify-between text-[10px] font-bold uppercase tracking-wider text-slate-400 dark:text-slate-500"><span>Rozszerzone</span><span data-extended-counter>0/4</span></div><div class="flex flex-wrap gap-1.5"><span data-param-chip data-param-key="crtSeconds" class="inline-flex rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs dark:border-slate-700 dark:bg-slate-800">CRT <span data-param-value class="ml-1.5 font-semibold text-slate-400 dark:text-slate-500">--</span></span><span data-param-chip data-param-key="mucousMembranes" class="inline-flex rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs dark:border-slate-700 dark:bg-slate-800">Błony śluzowe <span data-param-value class="ml-1.5 font-semibold text-slate-400 dark:text-slate-500">--</span></span><span data-param-chip data-param-key="bcs" class="inline-flex rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs dark:border-slate-700 dark:bg-slate-800">BCS <span data-param-value class="ml-1.5 font-semibold text-slate-400 dark:text-slate-500">--</span></span><span data-param-chip data-param-key="lymphNodes" class="inline-flex rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs dark:border-slate-700 dark:bg-slate-800">Węzły chłonne <span data-param-value class="ml-1.5 font-semibold text-slate-400 dark:text-slate-500">--</span></span></div></div>
            </div></div>
            <div class="rounded-xl border border-slate-200 bg-slate-50/50 p-4 dark:border-slate-800 dark:bg-slate-800/30"><div class="mb-2.5 flex items-center justify-between text-xs font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">Zgłoszone objawy<span data-symptom-count class="rounded-full bg-teal-100 px-1.5 py-0.5 text-[11px] text-teal-700 dark:bg-teal-900/60 dark:text-teal-300">0</span></div><div id="symptom-list-row" class="min-h-[32px]"><p data-symptom-empty class="text-xs italic text-slate-400 dark:text-slate-500">Brak objawów — transkrypcja jest pusta.</p></div></div>
          </div>
          <div class="border-t border-slate-100 px-5 py-4 dark:border-slate-800"><label class="mb-3 flex items-center gap-3 text-sm" for="recording-gain"><span>Gain</span><input id="recording-gain" data-mic-gain type="range" min="1" max="8" step="0.5" value="4" x-model="gain" x-on:change="VetAudioPreflight.setGain(gain)" class="flex-1 accent-teal-700"><span data-mic-gain-value x-text="Number(gain).toFixed(1) + '×'">4.0×</span></label><label class="flex items-center gap-3 text-sm" for="mic-control"><input id="mic-control" type="checkbox" x-model="micEnabled" checked class="h-4 w-4 accent-teal-700"><span>Mikrofon</span></label></div>
        </section>
      </div>
    </main>
    @template.partials.MicPreflight("Test mikrofonu")
    <script src="/static/js/transcript-stream.js" defer></script>
    <script src="/static/js/audio-preflight.js" defer></script>
    <script src="/static/js/mic-preflight.js" defer></script>
    <script src="/static/js/audio-capture.js" defer></script>
    <script src="/static/js/room-lease.js" defer></script>
    <script src="/static/vendor/htmx.min.js"></script>
    <script src="/static/vendor/alpine.min.js" defer></script>
  </body>
</html>
