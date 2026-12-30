@param java.util.List<com.vetassistant.session.rooms.RoomStatus> rooms
<!doctype html>
<html lang="pl">
  <head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>VetAssistant — gabinety</title>
    <link rel="stylesheet" href="/static/css/app.css">
  </head>
  <body x-data="VetRoomDashboard.component()" class="bg-slate-50 text-slate-900">
    <main class="mx-auto max-w-3xl p-6">
      <div class="mb-6 flex items-center justify-between gap-3">
        <h1 class="text-2xl font-bold">VetAssistant — gabinety</h1>
        <button
          id="rooms-collapse-toggle"
          type="button"
          class="rounded-lg border border-slate-300 px-4 py-2"
          x-on:click="toggle()"
          x-bind:aria-expanded="!collapsed"
          data-collapse-storage="localStorage"
          data-collapse-storage-key="skryba.roomsCollapsed"
          x-text="collapsed ? 'Rozwiń gabinety' : 'Zwiń gabinety'">
          Zwiń gabinety
        </button>
      </div>
      <div id="rooms-cards" class="grid gap-4" x-show="!collapsed" data-route-template="/rooms/{roomId}">
        @for(com.vetassistant.session.rooms.RoomStatus room : rooms)
          <article
            class="room-card rounded-xl border border-slate-200 bg-white p-6 shadow-sm"
            data-room-id="${room.roomId()}"
            data-occupancy="${Boolean.toString(room.occupancy())}"
            data-tab-locked="${Boolean.toString(room.tabLocked())}"
            data-tabLease="${room.tabLocked() ? "locked" : "free"}">
            <div class="mb-4 flex items-center justify-between gap-3">
              <h2 class="text-xl font-semibold">${room.roomId() == 1 ? "Gabinet 1" : room.roomId() == 2 ? "Gabinet 2" : "Gabinet 3"}</h2>
              <a class="rounded-lg bg-teal-600 px-4 py-2 text-white" href="${room.route()}">Otwórz gabinet</a>
            </div>
            <dl class="grid gap-3 text-sm">
              <div>
                <dt class="font-semibold">occupancy</dt>
                <dd>${room.occupancy() ? "Zajęty" : "Wolny"}</dd>
              </div>
              <div>
                <dt class="font-semibold">tab lease</dt>
                <dd>${room.tabLocked() ? "Zablokowana karta" : "Brak blokady"}</dd>
              </div>
              <div>
                <dt class="font-semibold">session</dt>
                @if(room.sessionState() == null)
                  <dd>brak aktywnej sesji</dd>
                @else
                  <dd>${room.sessionState()} ${room.activeSessionId() == null ? "" : room.activeSessionId().toString()}</dd>
                @endif
              </div>
              <div>
                <dt class="font-semibold">synthesis queue</dt>
                @if(room.synthesisQueuePosition() == null)
                  <dd>kolejka pusta</dd>
                @else
                  <dd>pozycja ${room.synthesisQueuePosition()}</dd>
                @endif
              </div>
            </dl>
            @template.rooms.TabLeaseLockBanner(room.roomId(), room.lockBannerVisible())
          </article>
        @endfor
      </div>
    </main>
    <script src="/static/js/room-lease.js" defer></script>
    <script src="/static/js/dashboard.js" defer></script>
    <script src="/static/vendor/htmx.min.js"></script>
    <script src="/static/vendor/alpine.min.js" defer></script>
  </body>
</html>
