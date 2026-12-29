class PcmCaptureProcessor extends AudioWorkletProcessor {
  static get parameterDescriptors() {
    return [{ name: 'gain', defaultValue: 4, minValues: 1, maxValues: 8 }];
  }

  process(inputs, outputs, parameters) {
    const input = inputs[0];
    if (input && input.length > 0 && input[0].length > 0) {
      const channel = input[0];
      const pcm = new Float32Array(channel.length);
      const gain = parameters.gain[0];
      for (let i = 0; i < channel.length; i++) {
        pcm[i] = channel[i] * gain;
      }
      this.port.postMessage(pcm.buffer, [pcm.buffer]);
    }
    return true;
  }
}

registerProcessor('pcm-capture', PcmCaptureProcessor);
