@param java.util.UUID sessionId
@param java.util.List<com.vetassistant.metrics.ClinicalMetric> metrics
@param java.util.List<com.vetassistant.dictionary.DiagnosisCodeEntry> diagnosisCodes
@param com.vetassistant.notegeneration.SoapDraft soapDraft
@param boolean approved
<!doctype html>
<html lang="pl">
  <head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>VetAssistant — przegląd notatki</title>
    <link rel="stylesheet" href="/static/css/app.css">
  </head>
  <body class="bg-slate-50 text-slate-900" data-session-id="${sessionId.toString()}">
    <main class="mx-auto max-w-5xl p-6">
      <h1 class="mb-6 text-2xl font-bold">Przegląd notatki — ${sessionId.toString()}</h1>

      @if(approved)
        <section role="alert" class="mb-6 rounded-lg border border-amber-300 bg-amber-50 p-4" aria-label="Approved lock">
          <strong>SOAP_APPROVED_LOCKED</strong>
          <p class="mt-1">Notatka została zatwierdzona. Edycja jest zablokowana.</p>
        </section>
      @else
        <p class="mb-6 text-sm text-slate-600">Edytuj sekcje S/O/A/P i zapisz zmiany.</p>
      @endif

      <section id="approval-controls" data-approved="${Boolean.toString(approved)}" class="mb-8 rounded-lg border border-slate-200 bg-white p-4" aria-label="Approval and export controls">
        <h2 class="mb-3 text-xl font-semibold">Zatwierdzenie i eksport</h2>
        @if(!approved)
          <button id="approve-note" type="button" class="rounded bg-teal-600 px-4 py-2 text-white" x-on:click="VetApproval.approve('${sessionId.toString()}')">Zatwierdź notatkę</button>
        @endif
        <button id="export-full-note" disabled="${!approved}" type="button" class="ml-2 rounded border border-slate-300 px-4 py-2" x-on:click="VetExport.exportFull('${sessionId.toString()}')">Eksportuj notatkę</button>
        <div class="mt-3 flex flex-wrap gap-2" aria-label="Per-section plain copy">
          <button id="export-section-S" disabled="${!approved}" type="button" class="rounded border border-slate-300 px-3 py-1" x-on:click="VetExport.copySection('${sessionId.toString()}', 'S')">Kopiuj S</button>
          <button id="export-section-O" disabled="${!approved}" type="button" class="rounded border border-slate-300 px-3 py-1" x-on:click="VetExport.copySection('${sessionId.toString()}', 'O')">Kopiuj O</button>
          <button id="export-section-A" disabled="${!approved}" type="button" class="rounded border border-slate-300 px-3 py-1" x-on:click="VetExport.copySection('${sessionId.toString()}', 'A')">Kopiuj A</button>
          <button id="export-section-P" disabled="${!approved}" type="button" class="rounded border border-slate-300 px-3 py-1" x-on:click="VetExport.copySection('${sessionId.toString()}', 'P')">Kopiuj P</button>
        </div>
        <div id="approval-error" role="alert" class="mt-2 text-red-700" hidden></div>
        <div id="export-error" role="alert" class="mt-2 text-red-700" hidden></div>
      </section>

      <section class="mb-8 grid gap-4 md:grid-cols-2" aria-label="SOAP review">
        <form hx-put="/api/sessions/${sessionId.toString()}/soap" hx-swap="none" hx-on::after-request="if (event.detail.successful) window.location.reload()">
          <label class="rounded-lg border border-slate-200 bg-white p-4">S
            <textarea name="sectionS" class="mt-2 w-full" disabled="${approved}">${soapDraft.sectionS()}</textarea>
          </label>
          <button type="submit" class="mt-2 rounded bg-teal-600 px-3 py-2 text-white" disabled="${approved}">Zapisz S</button>
        </form>
        <form hx-put="/api/sessions/${sessionId.toString()}/soap" hx-swap="none" hx-on::after-request="if (event.detail.successful) window.location.reload()">
          <label class="rounded-lg border border-slate-200 bg-white p-4">O
            <textarea name="sectionO" class="mt-2 w-full" disabled="${approved}">${soapDraft.sectionO()}</textarea>
          </label>
          <button type="submit" class="mt-2 rounded bg-teal-600 px-3 py-2 text-white" disabled="${approved}">Zapisz O</button>
        </form>
        <form hx-put="/api/sessions/${sessionId.toString()}/soap" hx-swap="none" hx-on::after-request="if (event.detail.successful) window.location.reload()">
          <label class="rounded-lg border border-slate-200 bg-white p-4">A
            <textarea name="sectionA" class="mt-2 w-full" disabled="${approved}">${soapDraft.sectionA()}</textarea>
          </label>
          <button type="submit" class="mt-2 rounded bg-teal-600 px-3 py-2 text-white" disabled="${approved}">Zapisz A</button>
        </form>
        <form hx-put="/api/sessions/${sessionId.toString()}/soap" hx-swap="none" hx-on::after-request="if (event.detail.successful) window.location.reload()">
          <label class="rounded-lg border border-slate-200 bg-white p-4">P
            <textarea name="sectionP" class="mt-2 w-full" disabled="${approved}">${soapDraft.sectionP()}</textarea>
          </label>
          <button type="submit" class="mt-2 rounded bg-teal-600 px-3 py-2 text-white" disabled="${approved}">Zapisz P</button>
        </form>
      </section>

      <section id="dictation-controls" data-approved="${approved}" class="mb-8 rounded-lg border border-slate-200 bg-white p-4" aria-label="Dictation controls">
        <h2 class="mb-3 text-xl font-semibold">Dictation</h2>
        <div class="flex flex-wrap items-center gap-3">
          <label for="dictation-section">Section</label>
          <select id="dictation-section" class="rounded border border-slate-300 p-2" disabled="${approved}">
            <option value="S">S</option>
            <option value="O">O</option>
            <option value="A">A</option>
            <option value="P">P</option>
          </select>
          <button id="nagraj-dictation" type="button" class="rounded bg-teal-600 px-4 py-2 text-white" disabled="${approved}" x-on:click="VetDictation.toggle()">Nagraj / Push to talk</button>
          <span class="text-sm text-slate-600">Right Ctrl: hold to dictate, release to transcribe</span>
        </div>
        <div id="dictation-transcript" class="mt-3 rounded bg-slate-100 p-3" aria-live="polite"></div>
        <div id="dictation-error" role="alert" class="mt-2 text-red-700" hidden></div>
      </section>

      <section id="diagnosis-panel" data-approved="${Boolean.toString(approved)}" class="mt-8 rounded-lg border border-slate-200 bg-white p-4" aria-label="Diagnosis panel">
        <h2 class="mb-3 text-xl font-semibold">Rozpoznania SRW/VeNom</h2>
        <div class="grid gap-3 md:grid-cols-2">
          @for(com.vetassistant.dictionary.DiagnosisCodeEntry code : diagnosisCodes)
            <div class="diagnosis-card rounded-lg border border-slate-200 p-4" data-srw-code="${code.srwCode()}">
              <div class="font-semibold">${code.srwCode()} / ${code.veNomCode()}</div>
              <div class="mt-1">${code.officialPolishName()}</div>
              <div class="text-sm text-slate-600">${code.latinName()}</div>
              <div class="text-sm text-slate-600">${code.species()}</div>
            </div>
          @endfor
          @if(diagnosisCodes.isEmpty())<p class="text-sm text-slate-600">Brak zatwierdzonych kodów.</p>@endif
        </div>
        <div class="mt-4 flex flex-wrap items-center gap-2">
          <input id="diagnosis-code" class="rounded border border-slate-300 p-2" x-ref="diagnosisCode" placeholder="Kod SRW" disabled="${approved}">
          <button id="lookup-diagnosis" type="button" class="rounded border border-slate-300 px-3 py-2" disabled="${approved}" x-on:click="VetDiagnosis.lookup($refs.diagnosisCode.value)">Sprawdź kod</button>
          <button id="add-diagnosis" type="button" class="rounded bg-teal-600 px-3 py-2 text-white" disabled="${approved}" x-on:click="VetDiagnosis.add('${sessionId.toString()}', $refs.diagnosisCode.value)">Dodaj kod</button>
        </div>
        <div id="diagnosis-preview" class="mt-3 rounded bg-slate-100 p-3" aria-live="polite"></div>
        <div id="diagnosis-error" role="alert" class="mt-2 text-red-700" hidden></div>
      </section>

      <section aria-label="Row 1 Basic metrics">
        <h2 class="mb-3 text-xl font-semibold">Row 1 Basic</h2>
        <div class="grid gap-3 md:grid-cols-2">
          @for(com.vetassistant.metrics.ClinicalMetric metric : metrics)
            @if(!metric.custom() && (metric.row() == null || metric.row() == 1))
              <div class="metric-chip rounded-lg border border-slate-200 bg-white p-4" data-metric-id="${metric.metricId().toString()}" data-custom="${metric.custom()}">
                <div class="font-semibold">${metric.canonicalName()}</div>
                <div class="text-sm text-slate-600">Norm: ${metric.speciesNormHint()}</div>
                <div class="mt-2 flex items-center gap-2">
                  <input class="metric-value rounded border border-slate-300 p-2" placeholder="--" x-ref="metricValue" value="${metric.valueText()}" disabled="${approved}">
                  <span>${metric.unit()}</span>
                  @if(metric.amberWarning())<span class="text-amber-600">⚠</span>@endif
                  @if(metric.manuallyEdited())<span class="text-teal-700">✎</span>@endif
                  <button type="button" class="rounded border border-slate-300 px-2" disabled="${approved}" x-on:click="VetMetrics.adjust('${sessionId.toString()}', '${metric.metricId().toString()}', $refs.metricValue.value, -1)">−</button>
                  <button type="button" class="rounded border border-slate-300 px-2" disabled="${approved}" x-on:click="VetMetrics.adjust('${sessionId.toString()}', '${metric.metricId().toString()}', $refs.metricValue.value, 1)">+</button>
                  <button type="button" class="rounded bg-teal-600 px-3 py-2 text-white" disabled="${approved}" x-on:click="VetMetrics.save('${sessionId.toString()}', '${metric.metricId().toString()}', $refs.metricValue.value)">Zapisz</button>
                </div>
              </div>
            @endif
          @endfor
          @if(metrics.isEmpty())<div class="metric-chip rounded-lg border border-slate-200 bg-white p-4">--</div>@endif
        </div>
      </section>

      <section class="mt-8" aria-label="Row 2 Extended metrics">
        <h2 class="mb-3 text-xl font-semibold">Row 2 Extended</h2>
        <div class="grid gap-3 md:grid-cols-2">
          @for(com.vetassistant.metrics.ClinicalMetric metric : metrics)
            @if(!metric.custom() && (metric.row() == null || metric.row() == 2))
              <div class="metric-chip rounded-lg border border-slate-200 bg-white p-4" data-metric-id="${metric.metricId().toString()}" data-custom="${metric.custom()}">
                <div class="font-semibold">${metric.canonicalName()}</div>
                <div class="text-sm text-slate-600">Norm: ${metric.speciesNormHint()}</div>
                <div class="mt-2 flex items-center gap-2">
                  <input class="metric-value rounded border border-slate-300 p-2" placeholder="--" x-ref="metricValue" value="${metric.valueText()}" disabled="${approved}">
                  <span>${metric.unit()}</span>
                  @if(metric.amberWarning())<span class="text-amber-600">⚠</span>@endif
                  @if(metric.manuallyEdited())<span class="text-teal-700">✎</span>@endif
                  <button type="button" class="rounded border border-slate-300 px-2" disabled="${approved}" x-on:click="VetMetrics.adjust('${sessionId.toString()}', '${metric.metricId().toString()}', $refs.metricValue.value, -1)">−</button>
                  <button type="button" class="rounded border border-slate-300 px-2" disabled="${approved}" x-on:click="VetMetrics.adjust('${sessionId.toString()}', '${metric.metricId().toString()}', $refs.metricValue.value, 1)">+</button>
                  <button type="button" class="rounded bg-teal-600 px-3 py-2 text-white" disabled="${approved}" x-on:click="VetMetrics.save('${sessionId.toString()}', '${metric.metricId().toString()}', $refs.metricValue.value)">Zapisz</button>
                </div>
              </div>
            @endif
          @endfor
          @if(metrics.isEmpty())<div class="metric-chip rounded-lg border border-slate-200 bg-white p-4">--</div>@endif
        </div>
      </section>

      <section class="mt-8" aria-label="Custom metric chips">
        <h2 class="mb-3 text-xl font-semibold">Custom parameters</h2>
        <div class="flex flex-wrap gap-2">
          @for(com.vetassistant.metrics.ClinicalMetric metric : metrics)
            @if(metric.custom())
              <div class="metric-chip rounded-lg border border-slate-200 bg-white p-4" data-metric-id="${metric.metricId().toString()}" data-custom="true">
                <div class="font-semibold">${metric.canonicalName()}</div>
                <div class="mt-1">${metric.valueText()} ${metric.unit()}</div>
                <div class="text-sm text-slate-600">Norm: ${metric.speciesNormHint()}</div>
                @if(metric.amberWarning())<span class="text-amber-600">⚠</span>@endif
                @if(metric.manuallyEdited())<span class="text-teal-700">✎</span>@endif
              </div>
            @endif
          @endfor
        </div>
      </section>

      <section class="mt-8 rounded-lg border border-slate-200 bg-white p-4" aria-label="Custom parameter">
        <h2 class="mb-3 text-xl font-semibold">Custom parameter</h2>
        <div class="flex flex-wrap gap-2">
          <input class="rounded border border-slate-300 p-2" x-ref="customName" placeholder="SpO₂" disabled="${approved}">
          <input class="rounded border border-slate-300 p-2" x-ref="customValue" placeholder="98%" disabled="${approved}">
          <input class="rounded border border-slate-300 p-2" x-ref="customUnit" placeholder="%" disabled="${approved}">
          <button type="button" class="rounded bg-teal-600 px-3 py-2 text-white" disabled="${approved}" x-on:click="VetMetrics.addCustom('${sessionId.toString()}', $refs.customName.value, $refs.customValue.value, $refs.customUnit.value)">Dodaj</button>
        </div>
      </section>
    </main>
    <script src="/static/js/metrics.js" defer></script>
    <script src="/static/js/dictation.js" defer></script>
    <script src="/static/js/approval.js" defer></script>
    <script src="/static/js/export.js" defer></script>
    <script src="/static/js/diagnosis.js" defer></script>
    <script src="/static/vendor/htmx.min.js"></script>
    <script src="/static/vendor/alpine.min.js" defer></script>
  </body>
</html>
