@param com.vetassistant.consent.ConsentClause clause
@param int roomId
<!doctype html>
<html lang="pl">
  <head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>VetAssistant — Gabinet ${roomId}</title>
    <link rel="stylesheet" href="/static/css/app.css">
  </head>
  <body x-data="{ consentConfirmed: false, species: 'Dog', revoked: false, gain: VetAudioPreflight.getGain() }" class="bg-slate-50 text-slate-900">
    <main class="mx-auto max-w-3xl p-6">
      <div x-show="revoked" role="status" class="mb-6 rounded-lg border border-amber-300 bg-amber-50 p-4 text-amber-900">
        Zgoda została wycofana. Dane zostały usunięte zgodnie z RODO Art. 17.
        <button type="button" class="mt-3 rounded-lg border border-amber-400 px-4 py-2"
          x-on:click="fetch('/api/sessions/clinician-note', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ roomId: ${roomId}, species: species }) })">Notatka kliniczna</button>
      </div>
      <h1 class="mb-6 text-2xl font-bold">Gabinet ${roomId} — zgoda na nagranie</h1>
      <section class="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
        <h2 class="mb-4 text-xl font-semibold">Klauzula zgody v1.3</h2>
        <p class="mb-4 leading-7">${clause.text()}</p>
        <ul class="mb-6 list-disc pl-5 text-sm text-slate-600">
          @for(String citation : clause.citations())
            <li>${citation}</li>
          @endfor
        </ul>
        <div class="mb-6">
          <h3 class="mb-3 text-sm font-semibold">Gatunek</h3>
          <div class="grid grid-cols-3 gap-2">
            <button type="button" x-on:click="species = 'Dog'" x-bind:aria-pressed="species === 'Dog'" x-bind:class="species === 'Dog' ? 'bg-teal-600 text-white' : 'bg-white text-slate-700'" class="rounded-lg border border-slate-200 px-4 py-3">Pies</button>
            <button type="button" x-on:click="species = 'Cat'" x-bind:aria-pressed="species === 'Cat'" x-bind:class="species === 'Cat' ? 'bg-teal-600 text-white' : 'bg-white text-slate-700'" class="rounded-lg border border-slate-200 px-4 py-3">Kot</button>
            <button type="button" x-on:click="species = 'Other'" x-bind:aria-pressed="species === 'Other'" x-bind:class="species === 'Other' ? 'bg-teal-600 text-white' : 'bg-white text-slate-700'" class="rounded-lg border border-slate-200 px-4 py-3">Inne</button>
          </div>
        </div>
        <div class="mb-6 rounded-lg border border-slate-200 p-4">
          <h3 class="mb-3 text-sm font-semibold">Mikrofon — preflight</h3>
          <label class="mb-3 flex items-center gap-3">
            <span>Gain</span>
            <input type="range" min="1" max="8" step="0.5" value="4"
              x-model="gain" x-on:change="VetAudioPreflight.setGain(gain)">
            <span x-text="gain"></span>
          </label>
          <button type="button" class="rounded-lg border border-slate-300 px-4 py-2"
            x-on:click="VetAudioPreflight.calibrateRoomNoise()">Kalibracja hałasu</button>
          <button type="button" class="ml-2 rounded-lg border border-slate-300 px-4 py-2"
            x-on:click="VetAudioPreflight.manualOverride(18)">Ręczne nadpisanie</button>
        </div>
        <label class="mb-6 flex items-center gap-3">
          <input type="checkbox" x-model="consentConfirmed" class="h-5 w-5">
          <span>Potwierdzam świadomą zgodę ustną</span>
        </label>
        <div class="mb-6 flex gap-2">
          <button type="button" x-on:click="VetAudioCapture.start()">Start</button>
          <button type="button" x-on:click="VetAudioCapture.end()">End Consultation</button>
          <button type="button" x-on:click="VetAudioCapture.cancel()">Cancel</button>
        </div>
        <button
          id="start-recording"
          type="button"
          x-bind:disabled="!consentConfirmed"
          disabled
          class="rounded-lg bg-teal-600 px-5 py-3 font-semibold text-white disabled:opacity-40">
          Start recording
        </button>
      </section>
    </main>
    <script src="/static/js/audio-preflight.js" defer></script>
    <script src="/static/js/audio-capture.js" defer></script>
    <script src="/static/vendor/htmx.min.js"></script>
    <script src="/static/vendor/alpine.min.js" defer></script>
  </body>
</html>
