(() => {
  const STORAGE_KEY = 'skryba.micGain';
  const DEFAULT_GAIN = 4.0;
  const calibrationConstants = {
    sampleSeconds: 10,
    minFloorRms: 6,
    maxFloorRms: 40,
    activityMargin: 2.0,
    hysteresisMs: 400
  };

  function validGain(value) {
    const number = Number(value);
    return Number.isFinite(number) && number >= 1.0 && number <= 8.0 &&
      Math.abs(number * 2 - Math.round(number * 2)) < 0.000001;
  }

  function getGain() {
    const stored = Number(localStorage.getItem(STORAGE_KEY));
    return validGain(stored) ? stored : DEFAULT_GAIN;
  }

  function setGain(value) {
    if (!validGain(value)) {
      throw new Error('Gain must be 1.0x-8.0x in 0.5x steps');
    }
    localStorage.setItem(STORAGE_KEY, String(Number(value)));
    return Number(value);
  }

  function applyGain(samples) {
    const gain = getGain();
    return samples.map((sample) => sample * gain);
  }

  async function calibrateRoomNoise(stream) {
    const audioStream = stream || await navigator.mediaDevices.getUserMedia({ audio: true });
    const context = new AudioContext();
    const source = context.createMediaStreamSource(audioStream);
    const analyser = context.createAnalyser();
    source.connect(analyser);
    const samples = [];
    const started = performance.now();
    try {
      while (performance.now() - started < calibrationConstants.sampleSeconds * 1000) {
        const frame = new Float32Array(analyser.fftSize);
        analyser.getFloatTimeDomainData(frame);
        let sum = 0;
        for (const sample of frame) {
          sum += sample * sample;
        }
        samples.push(Math.sqrt(sum / frame.length));
        await new Promise((resolve) => setTimeout(resolve, 100));
      }
    } finally {
      source.disconnect();
      audioStream.getTracks().forEach((track) => track.stop());
      await context.close();
    }
    const average = samples.reduce((sum, value) => sum + value, 0) / samples.length;
    const floor = Math.max(calibrationConstants.minFloorRms,
      Math.min(calibrationConstants.maxFloorRms, average));
    return { floorRms: floor, ...calibrationConstants };
  }

  function manualOverride(floorRms) {
    if (floorRms < calibrationConstants.minFloorRms ||
        floorRms > calibrationConstants.maxFloorRms) {
      throw new Error('Manual floor is outside conservative bounds');
    }
    return { floorRms, ...calibrationConstants };
  }

  window.VetAudioPreflight = {
    getGain,
    setGain,
    applyGain,
    calibrateRoomNoise,
    manualOverride,
    calibrationConstants
  };
})();
