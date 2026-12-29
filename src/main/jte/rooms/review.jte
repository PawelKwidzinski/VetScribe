@param java.util.UUID sessionId
@param java.util.List<com.vetassistant.metrics.ClinicalMetric> metrics
@param com.vetassistant.notegeneration.SoapDraft soapDraft
<!doctype html>
<html lang="pl">
  <head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>VetAssistant — przegląd notatki</title>
    <link rel="stylesheet" href="/static/css/app.css">
  </head>
  <body class="bg-slate-50 text-slate-900">
    <main class="mx-auto max-w-5xl p-6">
      <h1 class="mb-6 text-2xl font-bold">Przegląd notatki — ${sessionId.toString()}</h1>
      <section class="mb-8 grid gap-4 md:grid-cols-2" aria-label="SOAP review">
        <label class="rounded-lg border border-slate-200 bg-white p-4">S
          <textarea class="mt-2 w-full" hx-put="/api/sessions/${sessionId.toString()}/soap">${soapDraft.sectionS()}</textarea>
        </label>
        <label class="rounded-lg border border-slate-200 bg-white p-4">O
          <textarea class="mt-2 w-full" hx-put="/api/sessions/${sessionId.toString()}/soap">${soapDraft.sectionO()}</textarea>
        </label>
        <label class="rounded-lg border border-slate-200 bg-white p-4">A
          <textarea class="mt-2 w-full" hx-put="/api/sessions/${sessionId.toString()}/soap">${soapDraft.sectionA()}</textarea>
        </label>
        <label class="rounded-lg border border-slate-200 bg-white p-4">P
          <textarea class="mt-2 w-full" hx-put="/api/sessions/${sessionId.toString()}/soap">${soapDraft.sectionP()}</textarea>
        </label>
      </section>

      <section aria-label="Row 1 Basic metrics">
        <h2 class="mb-3 text-xl font-semibold">Row 1 Basic</h2>
        <div class="grid gap-3 md:grid-cols-2">
          @for(com.vetassistant.metrics.ClinicalMetric metric : metrics)
            @if(metric.row() == 1 || metric.row() == null)
              <div class="metric-chip rounded-lg border border-slate-200 bg-white p-4" data-metric-id="${metric.metricId().toString()}">
                <div class="font-semibold">${metric.canonicalName()}</div>
                <div class="text-sm text-slate-600">Norm: ${metric.speciesNormHint()}</div>
                <div class="mt-2 flex items-center gap-2">
                  <input class="metric-value rounded border border-slate-300 p-2" placeholder="--" x-ref="metricValue" value="${metric.valueText()}">
                  <span>${metric.unit()}</span>
                  @if(metric.amberWarning())<span class="text-amber-600">⚠</span>@endif
                  @if(metric.manuallyEdited())<span class="text-teal-700">✎</span>@endif
                  <button type="button" class="rounded border border-slate-300 px-2" x-on:click="VetMetrics.adjust('${sessionId.toString()}', '${metric.metricId().toString()}', $refs.metricValue.value, -1)">−</button>
                  <button type="button" class="rounded border border-slate-300 px-2" x-on:click="VetMetrics.adjust('${sessionId.toString()}', '${metric.metricId().toString()}', $refs.metricValue.value, 1)">+</button>
                  <button type="button" class="rounded bg-teal-600 px-3 py-2 text-white" x-on:click="VetMetrics.save('${sessionId.toString()}', '${metric.metricId().toString()}', $refs.metricValue.value)">Zapisz</button>
                </div>
              </div>
            @endif
          @endfor
        </div>
      </section>

      <section class="mt-8" aria-label="Row 2 Extended metrics">
        <h2 class="mb-3 text-xl font-semibold">Row 2 Extended</h2>
        <div class="grid gap-3 md:grid-cols-2">
          @for(com.vetassistant.metrics.ClinicalMetric metric : metrics)
            @if(metric.row() == 2 || metric.row() == null)
              <div class="metric-chip rounded-lg border border-slate-200 bg-white p-4" data-metric-id="${metric.metricId().toString()}">
                <div class="font-semibold">${metric.canonicalName()}</div>
                <div class="text-sm text-slate-600">Norm: ${metric.speciesNormHint()}</div>
                <div class="mt-2 flex items-center gap-2">
                  <input class="metric-value rounded border border-slate-300 p-2" placeholder="--" x-ref="metricValue" value="${metric.valueText()}">
                  <span>${metric.unit()}</span>
                  @if(metric.amberWarning())<span class="text-amber-600">⚠</span>@endif
                  @if(metric.manuallyEdited())<span class="text-teal-700">✎</span>@endif
                  <button type="button" class="rounded border border-slate-300 px-2" x-on:click="VetMetrics.adjust('${sessionId.toString()}', '${metric.metricId().toString()}', $refs.metricValue.value, -1)">−</button>
                  <button type="button" class="rounded border border-slate-300 px-2" x-on:click="VetMetrics.adjust('${sessionId.toString()}', '${metric.metricId().toString()}', $refs.metricValue.value, 1)">+</button>
                  <button type="button" class="rounded bg-teal-600 px-3 py-2 text-white" x-on:click="VetMetrics.save('${sessionId.toString()}', '${metric.metricId().toString()}', $refs.metricValue.value)">Zapisz</button>
                </div>
              </div>
            @endif
          @endfor
        </div>
      </section>

      <section class="mt-8 rounded-lg border border-slate-200 bg-white p-4" aria-label="Custom parameter">
        <h2 class="mb-3 text-xl font-semibold">Custom parameter</h2>
        <div class="flex flex-wrap gap-2">
          <input class="rounded border border-slate-300 p-2" x-ref="customName" placeholder="SpO₂">
          <input class="rounded border border-slate-300 p-2" x-ref="customValue" placeholder="98%">
          <input class="rounded border border-slate-300 p-2" x-ref="customUnit" placeholder="%">
          <button type="button" class="rounded bg-teal-600 px-3 py-2 text-white" x-on:click="VetMetrics.addCustom('${sessionId.toString()}', $refs.customName.value, $refs.customValue.value, $refs.customUnit.value)">Dodaj</button>
        </div>
      </section>
    </main>
    <script src="/static/js/metrics.js" defer></script>
    <script src="/static/vendor/htmx.min.js"></script>
    <script src="/static/vendor/alpine.min.js" defer></script>
  </body>
</html>
