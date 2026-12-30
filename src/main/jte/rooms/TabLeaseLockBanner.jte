@param int roomId
@param boolean visible
<div
  id="tab-lease-lock-banner-${roomId}"
  class="tab-lease-lock-banner mb-4 rounded-lg border border-amber-300 bg-amber-50 p-4 text-amber-900"
  data-tab-lease-lock-banner
  data-component="TabLeaseLockBanner"
  data-room-id="${roomId}"
  data-visible="${Boolean.toString(visible)}"
  role="alert"
  hidden="${!visible}">
  <strong>ROOM_LOCKED — Gabinet ${roomId}</strong>
  <p class="mt-1">Inna karta przeglądarki korzysta z tej wizyty. Nie można nadpisać ani wstrzymać aktywnego nagrania.</p>
  <button
    id="takeover-room-${roomId}"
    type="button"
    class="takeover-control mt-3 rounded-lg border border-amber-400 px-4 py-2"
    data-takeover-room="${roomId}">
    Bezpieczne przejęcie sesji
  </button>
</div>
