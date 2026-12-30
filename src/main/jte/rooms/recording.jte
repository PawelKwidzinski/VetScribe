@param java.util.UUID sessionId
@param int roomId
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
  <body
    data-session-id="${sessionId.toString()}"
    data-room-id="${roomId}"
    data-lease-entry="true"
    data-review-url="/rooms/${roomId}/review?sessionId=${sessionId.toString()}"
    data-consent-url="/rooms/${roomId}"
    x-data="{ recordingState: '${recordingState}', consentState: '${consentState}', gain: VetAudioPreflight.getGain(), micEnabled: true }"
    class="bg-slate-50 text-slate-900">
    <main class="mx-auto max-w-3xl p-6">
      <h1 class="mb-6 text-2xl font-bold">Kokpit nagrywania — Gabinet ${roomId}</h1>
      @template.rooms.TabLeaseLockBanner(roomId, false)
      <div id="recording-state-badge" class="mb-6 rounded-full bg-teal-100 px-4 py-2 text-sm font-semibold text-teal-900" x-text="recordingState"></div>
      <div class="mb-6 rounded-lg border border-slate-200 p-4">
        <label class="mb-3 flex items-center gap-3" for="recording-gain">
          <span>Gain</span>
          <input id="recording-gain" type="range" min="1" max="8" step="0.5" value="4" x-model="gain" x-on:change="VetAudioPreflight.setGain(gain)">
          <span x-text="gain"></span>
        </label>
        <label class="flex items-center gap-3" for="mic-control">
          <input id="mic-control" type="checkbox" x-model="micEnabled" checked>
          <span>Mikrofon</span>
        </label>
      </div>
      <div class="flex gap-2">
        @if(recordingState == "ENDED" && consentState == "CONSENT_GRANTED")
          <button
            id="start-recording"
            type="button"
            x-on:click="micEnabled && VetAudioCapture.start()"
            x-bind:disabled="recordingState !== 'ENDED' || consentState !== 'CONSENT_GRANTED'"
            class="rounded-lg bg-teal-600 px-5 py-3 font-semibold text-white disabled:opacity-40">
            Start
          </button>
        @else
          <button
            id="start-recording"
            type="button"
            x-on:click="micEnabled && VetAudioCapture.start()"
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
    <script src="/static/js/room-lease.js" defer></script>
    <script src="/static/vendor/htmx.min.js"></script>
    <script src="/static/vendor/alpine.min.js" defer></script>
  </body>
</html>
