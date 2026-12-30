(() => {
  let testStream = null;

  function currentGain() {
    return window.VetAudioPreflight?.getGain?.() ?? 4;
  }

  function paintGain(value) {
    const gain = Number(value);
    document.querySelectorAll('[data-mic-gain]').forEach((input) => {
      input.value = String(gain);
    });
    document.querySelectorAll('[data-mic-gain-value]').forEach((label) => {
      label.textContent = `${gain.toFixed(1)}×`;
    });
  }

  function setGain(value) {
    const gain = Number(value);
    if (!Number.isFinite(gain)) {
      return;
    }
    window.VetAudioPreflight?.setGain?.(gain);
    paintGain(gain);
    const roomGain = document.getElementById('recording-gain');
    if (roomGain && Number(roomGain.value) !== gain) {
      roomGain.value = String(gain);
      roomGain.dispatchEvent(new Event('change', { bubbles: true }));
    }
  }

  function open() {
    const modal = document.getElementById('mic-config-modal');
    if (!modal) {
      return;
    }
    paintGain(currentGain());
    modal.hidden = false;
    document.body.classList.add('overflow-hidden');
    modal.querySelector('button')?.focus();
  }

  function stopTest() {
    if (testStream) {
      testStream.getTracks().forEach((track) => track.stop());
      testStream = null;
    }
  }

  function close() {
    const modal = document.getElementById('mic-config-modal');
    if (modal) {
      modal.hidden = true;
    }
    document.body.classList.remove('overflow-hidden');
    stopTest();
  }

  async function testMicrophone() {
    const status = document.getElementById('mic-preflight-status');
    const button = document.getElementById('mic-test-toggle');
    if (!navigator.mediaDevices?.getUserMedia) {
      if (status) status.textContent = 'Ta przeglądarka nie udostępnia mikrofonu.';
      return false;
    }
    if (button) button.disabled = true;
    if (status) status.textContent = 'Proszę zezwolić na dostęp do mikrofonu…';
    try {
      testStream = await navigator.mediaDevices.getUserMedia({ audio: true });
      if (status) status.textContent = 'Mikrofon jest dostępny. Nagranie nie zostało zapisane.';
      return true;
    } catch {
      if (status) status.textContent = 'Nie uzyskano dostępu do mikrofonu. Sprawdź uprawnienia przeglądarki.';
      return false;
    } finally {
      stopTest();
      if (button) button.disabled = false;
    }
  }

  function init() {
    paintGain(currentGain());
    document.querySelectorAll('[data-mic-modal-open]').forEach((button) => {
      button.addEventListener('click', open);
    });
    document.querySelectorAll('[data-mic-modal-close]').forEach((button) => {
      button.addEventListener('click', close);
    });
    document.querySelectorAll('[data-mic-gain]').forEach((input) => {
      input.addEventListener('input', () => setGain(input.value));
    });
    document.getElementById('mic-test-toggle')?.addEventListener('click', testMicrophone);
    document.getElementById('recording-gain')?.addEventListener('change', (event) => paintGain(event.target.value));
    document.addEventListener('keydown', (event) => {
      if (event.key === 'Escape') close();
    });
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init, { once: true });
  } else {
    init();
  }

  window.VetMicPreflight = { open, close, setGain, testMicrophone, paintGain };
})();
