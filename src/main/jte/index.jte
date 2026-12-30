@param java.util.List<com.vetassistant.session.rooms.RoomStatus> rooms
<!doctype html>
<html lang="pl">
  <head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Medyczny Skryba — gabinety</title>
    <link rel="stylesheet" href="/static/css/app.css">
    <script src="/static/js/theme.js"></script>
  </head>
  <body x-data="VetRoomDashboard.component()" class="min-h-screen bg-slate-100 text-slate-800 transition-colors dark:bg-slate-950 dark:text-slate-200">
    <header class="sticky top-0 z-20 border-b border-slate-200 bg-white/90 backdrop-blur transition-colors dark:border-slate-800 dark:bg-slate-900/90">
      <div class="mx-auto flex max-w-[1640px] items-center justify-between gap-4 px-4 py-3 sm:px-6 2xl:px-8">
        <a href="/" class="flex items-center gap-3" aria-label="Medyczny Skryba — gabinety">
          <span class="grid h-9 w-9 place-items-center rounded-xl bg-teal-700 text-base font-bold text-white shadow-sm">S</span>
          <span>
            <span class="block text-sm font-semibold leading-tight text-slate-900 dark:text-slate-100 sm:text-base">Medyczny Skryba</span>
            <span class="text-xs text-slate-500 dark:text-slate-400">Gabinet weterynaryjny · <span class="font-semibold text-teal-700 dark:text-teal-400">Gabinety</span></span>
          </span>
        </a>
        <nav data-step-nav class="flex items-center gap-1.5 rounded-xl bg-slate-100 p-1 text-xs font-medium transition-colors dark:bg-slate-800 sm:text-sm" aria-label="Ekrany wizyty">
          <a href="/rooms" id="nav-step-1" class="step-item step-active flex items-center gap-1.5 rounded-lg bg-white px-4 py-2 font-semibold text-teal-700 shadow-sm ring-1 ring-teal-500/20 dark:bg-slate-900 dark:text-teal-400"><span>1. Zgoda</span></a>
          <a href="/rooms" id="nav-step-2" class="step-item step-inactive rounded-lg px-4 py-2 font-medium text-slate-400 transition hover:text-teal-600 dark:text-slate-500"><span>2. Nagrywanie</span></a>
          <a href="/rooms" id="nav-step-3" class="step-item step-inactive rounded-lg px-4 py-2 font-medium text-slate-400 transition hover:text-teal-600 dark:text-slate-500"><span>3. Akceptacja</span></a>
        </nav>
        <div class="flex items-center gap-2 text-xs sm:gap-3">
          <span id="nav-rec-timer" data-rec-timer class="hidden font-mono text-lg font-semibold tabular-nums text-slate-700 dark:text-slate-200">00:00</span>
          <span id="nav-species-badge" data-species-badge class="hidden items-center rounded-full border border-teal-200 bg-teal-50 px-2.5 py-1 font-semibold text-teal-700 dark:border-teal-900 dark:bg-teal-950/60 dark:text-teal-400"><span data-species-label>—</span></span>
          <button type="button" data-mic-modal-open aria-haspopup="dialog" aria-label="Test mikrofonu" class="inline-flex h-9 items-center gap-1.5 rounded-lg border border-slate-300 px-2.5 font-semibold text-slate-500 transition hover:border-teal-500 hover:text-teal-600 dark:border-slate-600 dark:text-slate-400 dark:hover:text-teal-400">
            <svg class="h-4 w-4" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 1a3 3 0 00-3 3v7a3 3 0 006 0V4a3 3 0 00-3-3z"/><path d="M19 10v1a7 7 0 01-14 0v-1M12 18v4"/></svg><span>Testuj</span>
          </button>
          <button type="button" data-theme-toggle aria-label="Przełącz motyw" aria-pressed="false" class="grid h-9 w-9 place-items-center rounded-lg border border-slate-300 text-slate-500 transition hover:border-teal-500 hover:text-teal-600 dark:border-slate-600 dark:text-slate-400 dark:hover:text-teal-400">
            <svg class="h-4 w-4 dark:hidden" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true"><circle cx="12" cy="12" r="4"/><path d="M12 2v2m0 16v2M4.9 4.9l1.4 1.4m11.4 11.4l1.4 1.4M2 12h2m16 0h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/></svg>
            <svg class="hidden h-4 w-4 dark:block" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true"><path d="M21 12.8A9 9 0 1111.2 3a7 7 0 009.8 9.8z"/></svg>
          </button>
          <span class="hidden items-center gap-1.5 rounded-full border border-emerald-200 bg-emerald-50 px-2.5 py-1 text-emerald-700 dark:border-emerald-900 dark:bg-emerald-950/60 dark:text-emerald-400 lg:inline-flex"><svg class="h-3.5 w-3.5" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true"><path d="M5 13l4 4L19 7"/></svg>100% lokalnie · offline</span>
        </div>
      </div>
    </header>

    <main data-room-dashboard class="mx-auto max-w-[1480px] px-4 pb-6 pt-4 sm:px-6 2xl:px-8">
      <section aria-label="Gabinety kliniki" class="mx-auto mb-4 max-w-5xl">
        <div class="mb-3 flex items-center justify-between gap-2">
          <div>
            <h1 class="text-sm font-semibold text-slate-800 dark:text-slate-100">Gabinety kliniki</h1>
            <p class="text-xs text-slate-500 dark:text-slate-400">Wybierz gabinet dla niezależnej wizyty równoległej</p>
          </div>
          <button id="rooms-collapse-toggle" type="button" data-rooms-toggle data-collapse-storage="localStorage" data-collapse-storage-key="skryba.roomsCollapsed" x-on:click="toggle()" x-bind:aria-expanded="!collapsed" class="inline-flex shrink-0 items-center gap-1.5 rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-semibold text-slate-600 transition hover:border-teal-500 hover:text-teal-700 dark:border-slate-600 dark:text-slate-300 dark:hover:text-teal-400">
            <span x-text="collapsed ? 'Rozwiń gabinety' : 'Zwiń gabinety'">Zwiń gabinety</span>
            <svg class="h-3.5 w-3.5 transition-transform" x-bind:class="collapsed ? '-rotate-90' : ''" fill="none" stroke="currentColor" stroke-width="2" viewBox="0 0 24 24" aria-hidden="true"><path d="M6 9l6 6 6-6"/></svg>
          </button>
        </div>
        <div id="rooms-cards" data-room-cards class="grid grid-cols-1 gap-3 sm:grid-cols-3" x-show="!collapsed" data-route-template="/rooms/{roomId}">
          @for(com.vetassistant.session.rooms.RoomStatus room : rooms)
            <article class="room-card rounded-2xl border border-slate-200 bg-white p-4 shadow-sm transition hover:border-teal-400 dark:border-slate-800 dark:bg-slate-900 dark:hover:border-teal-600" data-room-id="${room.roomId()}" data-room-card="${room.roomId()}" data-occupancy="${Boolean.toString(room.occupancy())}" data-tab-locked="${Boolean.toString(room.tabLocked())}" data-tabLease="${room.tabLocked() ? "locked" : "free"}">
              <div class="mb-3 flex items-center justify-between gap-2">
                <h2 class="text-sm font-semibold text-slate-900 dark:text-slate-100">Gabinet ${room.roomId()}</h2>
                <span data-room-status class="inline-flex items-center rounded-full border border-slate-200 bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold text-slate-700 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300">${room.occupancy() ? "ZAJĘTY" : "GOTOWY"}</span>
              </div>
              <dl class="grid gap-2 text-xs text-slate-500 dark:text-slate-400">
                <div class="flex justify-between gap-2"><dt>occupancy</dt><dd class="font-semibold text-slate-700 dark:text-slate-200">${room.occupancy() ? "Zajęty" : "Wolny"}</dd></div>
                <div class="flex justify-between gap-2"><dt>tab lease</dt><dd>${room.tabLocked() ? "Lease aktywny" : "Brak lease"}</dd></div>
                <div class="flex justify-between gap-2"><dt>session</dt><dd>@if(room.sessionState() == null) brak aktywnej sesji @else ${room.sessionState()} @endif</dd></div>
                <div class="flex justify-between gap-2"><dt>synthesis</dt><dd>@if(room.synthesisQueuePosition() == null) kolejka pusta @else pozycja ${room.synthesisQueuePosition()} @endif</dd></div>
              </dl>
              <div class="mt-4 flex items-center justify-between gap-2">
                <a class="rounded-lg bg-teal-700 px-3 py-2 text-xs font-semibold text-white transition hover:bg-teal-800" href="${room.route()}">Otwórz gabinet</a>
                @template.rooms.TabLeaseLockBanner(room.roomId(), false)
              </div>
            </article>
          @endfor
        </div>
        <div id="room-summary-chips" data-room-summary class="hidden flex-wrap items-center gap-2" x-show="collapsed" x-bind:class="collapsed ? 'flex' : 'hidden'">
          @for(com.vetassistant.session.rooms.RoomStatus room : rooms)
            <a href="${room.route()}" data-room-summary-chip="${room.roomId()}" class="inline-flex items-center gap-1.5 rounded-full border border-slate-200 bg-slate-100 px-2.5 py-1 text-[11px] font-semibold text-slate-700 transition hover:opacity-80 dark:border-slate-700 dark:bg-slate-800 dark:text-slate-300">Gabinet ${room.roomId()} · ${room.occupancy() ? "ZAJĘTY" : "GOTOWY"}</a>
          @endfor
        </div>
      </section>
      <section class="mx-auto max-w-3xl rounded-2xl border border-slate-200 bg-white p-6 shadow-sm dark:border-slate-800 dark:bg-slate-900">
        <h2 class="text-lg font-semibold text-slate-900 dark:text-slate-100">Wizyta zaczyna się w gabinecie</h2>
        <p class="mt-2 text-sm leading-relaxed text-slate-500 dark:text-slate-400">Wybierz wolny gabinet. Zgoda, nagranie i notatka pozostają lokalnie i są dostępne dopiero po wyrażeniu zgody właściciela.</p>
      </section>
    </main>
    @template.partials.MicPreflight("Test mikrofonu")
    <script src="/static/js/audio-preflight.js" defer></script>
    <script src="/static/js/mic-preflight.js" defer></script>
    <script src="/static/js/room-lease.js" defer></script>
    <script src="/static/js/dashboard.js" defer></script>
    <script src="/static/vendor/htmx.min.js"></script>
    <script src="/static/vendor/alpine.min.js" defer></script>
  </body>
</html>
