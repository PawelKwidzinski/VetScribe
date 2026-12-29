package com.vetassistant.asrorchestration;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Streaming Silero VAD v5 inference using ONNX Runtime's Java API. */
public final class OnnxSileroVadProbabilitySource implements VadProbabilitySource, AutoCloseable {
    private static final int NEW_SAMPLES = 512;
    private static final int CONTEXT_SAMPLES = 64;
    private static final int STATE_SIZE = 128;
    private final String modelPath;
    private OrtSession session;
    private float[][][] state = new float[2][1][STATE_SIZE];
    private float[][] context = new float[1][CONTEXT_SAMPLES];

    public OnnxSileroVadProbabilitySource(String modelPath) {
        this.modelPath = Objects.requireNonNull(modelPath, "modelPath");
    }

    @Override
    public synchronized float probability(byte[] framePcm16) {
        Objects.requireNonNull(framePcm16, "framePcm16");
        if (framePcm16.length != NEW_SAMPLES * 2) {
            throw new IllegalArgumentException("Silero VAD v5 requires 512 new PCM16 samples");
        }
        try {
            initializeIfNeeded();
            float[][] input = new float[1][CONTEXT_SAMPLES + NEW_SAMPLES];
            System.arraycopy(context[0], 0, input[0], 0, CONTEXT_SAMPLES);
            for (int i = 0; i < NEW_SAMPLES; i++) {
                int low = framePcm16[i * 2] & 0xff;
                int high = framePcm16[i * 2 + 1] & 0xff;
                input[0][CONTEXT_SAMPLES + i] = (short) ((high << 8) | low) / 32768.0f;
            }
            try (OnnxTensor inputTensor =
                            OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), input);
                    OnnxTensor stateTensor =
                            OnnxTensor.createTensor(OrtEnvironment.getEnvironment(), state);
                    OnnxTensor sampleRateTensor =
                            OnnxTensor.createTensor(
                                    OrtEnvironment.getEnvironment(), new long[] {16_000})) {
                Map<String, OnnxTensor> inputs = new HashMap<>();
                inputs.put("input", inputTensor);
                inputs.put("state", stateTensor);
                inputs.put("sr", sampleRateTensor);
                try (OrtSession.Result output = session.run(inputs)) {
                    float[][] probabilities = (float[][]) output.get(0).getValue();
                    state = (float[][][]) output.get(1).getValue();
                    System.arraycopy(
                            input[0],
                            input[0].length - CONTEXT_SAMPLES,
                            context[0],
                            0,
                            CONTEXT_SAMPLES);
                    return probabilities[0][0];
                }
            }
        } catch (OrtException exception) {
            throw new IllegalStateException("Silero VAD ONNX inference failed", exception);
        }
    }

    @Override
    public synchronized void reset() {
        state = new float[2][1][STATE_SIZE];
        context = new float[1][CONTEXT_SAMPLES];
    }

    private void initializeIfNeeded() throws OrtException {
        if (session != null) {
            return;
        }
        if (!Files.isRegularFile(Path.of(modelPath))) {
            throw new IllegalStateException("Silero VAD model not found: " + modelPath);
        }
        OrtSession.SessionOptions options = new OrtSession.SessionOptions();
        options.setInterOpNumThreads(1);
        options.setIntraOpNumThreads(1);
        options.addCPU(true);
        session = OrtEnvironment.getEnvironment().createSession(modelPath, options);
    }

    @Override
    public synchronized void close() {
        if (session != null) {
            try {
                session.close();
            } catch (OrtException exception) {
                throw new IllegalStateException("Could not close Silero VAD session", exception);
            } finally {
                session = null;
            }
        }
    }
}
