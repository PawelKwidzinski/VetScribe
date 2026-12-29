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
  <body x-data="{ consentConfirmed: false }" class="bg-slate-50 text-slate-900">
    <main class="mx-auto max-w-3xl p-6">
      <h1 class="mb-6 text-2xl font-bold">Gabinet ${roomId} — zgoda na nagranie</h1>
      <section class="rounded-xl border border-slate-200 bg-white p-6 shadow-sm">
        <h2 class="mb-4 text-xl font-semibold">Klauzula zgody v1.3</h2>
        <p class="mb-4 leading-7">${clause.text()}</p>
        <ul class="mb-6 list-disc pl-5 text-sm text-slate-600">
          @for(String citation : clause.citations())
            <li>${citation}</li>
          @endfor
        </ul>
        <label class="mb-6 flex items-center gap-3">
          <input type="checkbox" x-model="consentConfirmed" class="h-5 w-5">
          <span>Potwierdzam świadomą zgodę ustną</span>
        </label>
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
    <script src="/static/vendor/htmx.min.js"></script>
    <script src="/static/vendor/alpine.min.js" defer></script>
  </body>
</html>
