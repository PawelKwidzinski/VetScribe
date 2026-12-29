@param java.util.UUID sessionId
@param String recordingState
@param String consentState
<!doctype html>
<html lang="pl">
  <head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>VetAssistant — nagrywanie</title>
    <link rel="stylesheet" href="/static/css/app.css">
  </head>
  <body data-session-id="${sessionId.toString()}" x-data="{ recordingState: '${recordingState}', consentState: '${consentState}' }" class="bg-slate-50 text-slate-900">
    <main class="mx-auto max-w-3xl p-6">
      <h1 class="mb-6 text-2xl font-bold">Kokpit nagrywania</h1>
      <div id="recording-state-badge" class="mb-6 rounded-full bg-teal-100 px-4 py-2 text-sm font-semibold text-teal-900" x-text="recordingState"></div>
      <div class="flex gap-2">
        @if(recordingState == "ENDED" && consentState == "CONSENT_GRANTED")
          <button
            id="start-recording"
            type="button"
            x-on:click="VetAudioCapture.start()"
            x-bind:disabled="recordingState !== 'ENDED' || consentState !== 'CONSENT_GRANTED'"
            class="rounded-lg bg-teal-600 px-5 py-3 font-semibold text-white disabled:opacity-40">
            Start
          </button>
        @else
          <button
            id="start-recording"
            type="button"
            x-on:click="VetAudioCapture.start()"
            x-bind:disabled="recordingState !== 'ENDED' || consentState !== 'CONSENT_GRANTED'"
            disabled
            class="rounded-lg bg-teal-600 px-5 py-3 font-semibold text-white disabled:opacity-40">
            Start
          </button>
        @endif
        <button id="end-recording" type="button" x-on:click="VetAudioCapture.end()" class="rounded-lg border border-slate-300 px-5 py-3">End Consultation</button>
        <button id="cancel-recording" type="button" x-on:click="VetAudioCapture.cancel()" class="rounded-lg border border-red-300 px-5 py-3 text-red-700">Cancel</button>
      </div>
    </main>
    <script src="/static/js/audio-preflight.js" defer></script>
    <script src="/static/js/audio-capture.js" defer></script>
    <script src="/static/vendor/htmx.min.js"></script>
    <script src="/static/vendor/alpine.min.js" defer></script>
  </body>
</html>
