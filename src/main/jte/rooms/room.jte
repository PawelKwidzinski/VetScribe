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
  <body
    data-room-id="${roomId}"
    x-data="VetRoomFlow.component(${roomId})"
    class="bg-slate-50 text-slate-900">
    <main class="mx-auto max-w-5xl p-6">
      <h1 class="mb-6 text-2xl font-bold">Gabinet ${roomId} — wizyta</h1>
      @template.rooms.TabLeaseLockBanner(roomId, false)
      <div id="consent-revoked" x-show="revoked" role="status" class="mb-6 rounded-lg border border-amber-300 bg-amber-50 p-4 text-amber-900">
        <strong>Zgoda została wycofana. Dane zostały usunięte zgodnie z RODO Art. 17.</strong>
        <button id="clinician-note" type="button" x-on:click="createClinicianNote()" class="mt-3 rounded-lg border border-amber-400 px-4 py-2">Notatka kliniczna</button>
      </div>
      <div x-show="error" role="alert" class="mb-6 rounded-lg border border-red-300 bg-white p-4 text-red-700" x-text="error"></div>

      <section id="screen-consent" data-screen="consent" x-show="screen === 'consent'" class="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
        <h2 class="mb-4 text-xl font-semibold">1. Zgoda i gatunek</h2>
        <h3 class="mb-4 text-xl font-semibold">Klauzula zgody v1.3</h3>
        <p class="mb-4 leading-7">${clause.text()}</p>
        <ul class="mb-6 list-disc pl-5 text-sm text-slate-600">
          @for(String citation : clause.citations())
            <li>${citation}</li>
          @endfor
        </ul>
        <div class="mb-6">
          <h3 class="mb-3 text-sm font-semibold">Gatunek</h3>
          <div class="grid grid-cols-3 gap-2" aria-label="Gatunek">
            <button type="button" x-on:click="selectSpecies('Dog')" x-bind:aria-pressed="species === 'Dog'" x-bind:class="species === 'Dog' ? 'bg-teal-600 text-white' : 'bg-white text-slate-700'" class="rounded-lg border border-slate-200 px-4 py-3">Pies</button>
            <button type="button" x-on:click="selectSpecies('Cat')" x-bind:aria-pressed="species === 'Cat'" x-bind:class="species === 'Cat' ? 'bg-teal-600 text-white' : 'bg-white text-slate-700'" class="rounded-lg border border-slate-200 px-4 py-3">Kot</button>
            <button type="button" x-on:click="selectSpecies('Other')" x-bind:aria-pressed="species === 'Other'" x-bind:class="species === 'Other' ? 'bg-teal-600 text-white' : 'bg-white text-slate-700'" class="rounded-lg border border-slate-200 px-4 py-3">Inne</button>
          </div>
        </div>
        <label class="mb-6 flex items-center gap-3">
          <input type="checkbox" x-model="consentConfirmed" class="h-5 w-5">
          <span>Potwierdzam świadomą zgodę ustną</span>
        </label>
        <button
          id="continue-to-recording"
          type="button"
          x-on:click="continueToRecording()"
          x-bind:disabled="!consentConfirmed || locked"
          disabled
          class="rounded-lg bg-teal-600 px-5 py-3 font-semibold text-white disabled:opacity-40">
          Przejdź do nagrywania
        </button>
      </section>

      <section id="screen-recording" data-screen="recording" x-show="screen === 'recording'" class="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
        <h2 class="mb-4 text-xl font-semibold">2. Kokpit nagrywania</h2>
        <div id="recording-state-badge" class="mb-6 rounded-full bg-teal-100 px-4 py-2 text-sm font-semibold text-teal-900" x-text="recording ? 'RECORDING' : 'ENDED'"></div>
        <div class="mb-6 rounded-lg border border-slate-200 p-4">
          <label class="mb-3 flex items-center gap-3" for="recording-gain">
            <span>Gain</span>
            <input id="recording-gain" type="range" min="1" max="8" step="0.5" value="4" x-model="gain" x-on:change="setGain(gain)">
            <span x-text="gain"></span>
          </label>
          <label class="flex items-center gap-3" for="mic-control">
            <input id="mic-control" type="checkbox" x-model="micEnabled" checked>
            <span>Mikrofon</span>
          </label>
        </div>
        <div class="flex gap-2">
          <button
            id="start-recording"
            type="button"
            x-on:click="startRecording()"
            x-bind:disabled="!sessionId || locked || recording"
            disabled
            class="rounded-lg bg-teal-600 px-5 py-3 font-semibold text-white disabled:opacity-40">
            Start
          </button>
          <button id="end-recording" type="button" x-on:click="endRecording()" x-bind:disabled="!sessionId || locked" class="rounded-lg border border-slate-300 px-5 py-3">End Consultation</button>
          <button id="cancel-recording" type="button" x-on:click="cancelRecording()" x-bind:disabled="!sessionId || locked" class="rounded-lg border border-red-300 px-5 py-3 text-red-700">Cancel</button>
          <button id="revoke-consent" type="button" x-on:click="revokeConsent()" x-bind:disabled="!sessionId" class="rounded-lg border border-amber-400 px-5 py-3 text-amber-900">Wycofaj zgodę</button>
        </div>
      </section>

      <section id="screen-review" data-screen="review" x-show="screen === 'review'" class="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
        <h2 class="mb-4 text-xl font-semibold">3. Przegląd, dyktowanie i eksport</h2>
        <a id="open-review" class="mb-6 inline rounded-lg border border-slate-300 px-4 py-2" x-bind:href="reviewUrl()">Otwórz pełny przegląd</a>
        <section id="approval-controls" x-bind:data-approved="approved" class="mb-6 rounded-lg border border-slate-200 p-4" aria-label="Approval and export controls">
          <button id="approve-note" type="button" x-show="!approved" x-on:click="approve()" class="rounded bg-teal-600 px-4 py-2 text-white">Zatwierdź notatkę</button>
          <button id="export-full-note" type="button" x-bind:disabled="!approved" disabled x-on:click="VetExport.exportFull(sessionId)" class="ml-2 rounded border border-slate-300 px-4 py-2">Eksportuj notatkę</button>
          <div id="export-error" role="alert" class="mt-2 text-red-700" hidden></div>
        </section>
        <section class="mb-6 grid gap-4 md:grid-cols-2" aria-label="SOAP review">
          <label class="rounded-lg border border-slate-200 p-4">S<textarea id="review-S" name="sectionS" class="mt-2 w-full"></textarea></label>
          <label class="rounded-lg border border-slate-200 p-4">O<textarea id="review-O" name="sectionO" class="mt-2 w-full"></textarea></label>
          <label class="rounded-lg border border-slate-200 p-4">A<textarea id="review-A" name="sectionA" class="mt-2 w-full"></textarea></label>
          <label class="rounded-lg border border-slate-200 p-4">P<textarea id="review-P" name="sectionP" class="mt-2 w-full"></textarea></label>
          <button type="button" x-bind:disabled="approved" x-on:click="saveReview()" class="rounded bg-teal-600 px-4 py-2 text-white">Zapisz przegląd</button>
        </section>
        <section id="dictation-controls" x-bind:data-approved="approved" class="mb-6 rounded-lg border border-slate-200 p-4" aria-label="Dictation controls">
          <h3 class="mb-3 text-xl font-semibold">Dictation</h3>
          <label for="dictation-section">Section</label>
          <select id="dictation-section" x-bind:disabled="approved" class="rounded border border-slate-300 p-2">
            <option value="S">S</option><option value="O">O</option><option value="A">A</option><option value="P">P</option>
          </select>
          <button id="nagraj-dictation" type="button" x-bind:disabled="approved" x-on:click="VetDictation.toggle()" class="rounded bg-teal-600 px-4 py-2 text-white">Nagraj / Push to talk</button>
          <div id="dictation-transcript" class="mt-3 rounded bg-slate-100 p-3" aria-live="polite"></div>
          <div id="dictation-error" role="alert" class="mt-2 text-red-700" hidden></div>
        </section>
      </section>
    </main>
    <script src="/static/js/audio-preflight.js" defer></script>
    <script src="/static/js/audio-capture.js" defer></script>
    <script src="/static/js/room-lease.js" defer></script>
    <script src="/static/js/room-flow.js" defer></script>
    <script src="/static/js/metrics.js" defer></script>
    <script src="/static/js/dictation.js" defer></script>
    <script src="/static/js/approval.js" defer></script>
    <script src="/static/js/export.js" defer></script>
    <script src="/static/vendor/htmx.min.js"></script>
    <script src="/static/vendor/alpine.min.js" defer></script>
  </body>
</html>
