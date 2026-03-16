package dev.aicompanion.mod.client;

import dev.aicompanion.mod.AiCompanionMod;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.TargetDataLine;

public final class ClientMicrophoneCaptureSession {
    private static final int SAMPLE_RATE = 16_000;
    private static final int MAX_PCM_BYTES = SAMPLE_RATE * 2 * 12;
    private final AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
    private final Object lock = new Object();

    private TargetDataLine line;
    private ByteArrayOutputStream pcmBuffer;
    private Thread recordingThread;
    private boolean recording;

    public boolean isRecording() {
        synchronized (this.lock) {
            return this.recording;
        }
    }

    public boolean start() {
        synchronized (this.lock) {
            if (this.recording) {
                return false;
            }

            try {
                this.line = AudioSystem.getTargetDataLine(this.format);
                this.line.open(this.format);
                this.line.start();
                this.pcmBuffer = new ByteArrayOutputStream();
                this.recording = true;
                this.recordingThread = new Thread(this::captureLoop, "ai-companion-mic-capture");
                this.recordingThread.setDaemon(true);
                this.recordingThread.start();
                return true;
            } catch (LineUnavailableException exception) {
                AiCompanionMod.LOGGER.warn("Microphone capture could not start.", exception);
                cleanupLocked();
                return false;
            }
        }
    }

    public byte[] stop() {
        Thread threadToJoin;
        synchronized (this.lock) {
            if (!this.recording) {
                return new byte[0];
            }
            this.recording = false;
            if (this.line != null) {
                this.line.stop();
                this.line.close();
            }
            threadToJoin = this.recordingThread;
        }

        if (threadToJoin != null) {
            try {
                threadToJoin.join(1000L);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }

        synchronized (this.lock) {
            byte[] pcm = this.pcmBuffer == null ? new byte[0] : this.pcmBuffer.toByteArray();
            byte[] wav = pcm.length == 0 ? new byte[0] : wrapWav(pcm);
            cleanupLocked();
            return wav;
        }
    }

    private void captureLoop() {
        byte[] buffer = new byte[4096];
        while (true) {
            synchronized (this.lock) {
                if (!this.recording || this.line == null || this.pcmBuffer == null) {
                    return;
                }
            }

            int read = this.line.read(buffer, 0, buffer.length);
            if (read <= 0) {
                continue;
            }

            synchronized (this.lock) {
                if (!this.recording || this.pcmBuffer == null) {
                    return;
                }
                int remaining = MAX_PCM_BYTES - this.pcmBuffer.size();
                if (remaining <= 0) {
                    this.recording = false;
                    this.line.stop();
                    this.line.close();
                    return;
                }
                this.pcmBuffer.write(buffer, 0, Math.min(read, remaining));
            }
        }
    }

    private byte[] wrapWav(byte[] pcm) {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream(44 + pcm.length);
            int byteRate = SAMPLE_RATE * 2;
            writeAscii(out, "RIFF");
            writeIntLE(out, 36 + pcm.length);
            writeAscii(out, "WAVE");
            writeAscii(out, "fmt ");
            writeIntLE(out, 16);
            writeShortLE(out, 1);
            writeShortLE(out, 1);
            writeIntLE(out, SAMPLE_RATE);
            writeIntLE(out, byteRate);
            writeShortLE(out, 2);
            writeShortLE(out, 16);
            writeAscii(out, "data");
            writeIntLE(out, pcm.length);
            out.write(pcm);
            return out.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Unexpected WAV encoding failure", exception);
        }
    }

    private void writeAscii(ByteArrayOutputStream out, String value) throws IOException {
        out.write(value.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    }

    private void writeIntLE(ByteArrayOutputStream out, int value) {
        out.write(value & 0xFF);
        out.write((value >>> 8) & 0xFF);
        out.write((value >>> 16) & 0xFF);
        out.write((value >>> 24) & 0xFF);
    }

    private void writeShortLE(ByteArrayOutputStream out, int value) {
        out.write(value & 0xFF);
        out.write((value >>> 8) & 0xFF);
    }

    private void cleanupLocked() {
        this.line = null;
        this.pcmBuffer = null;
        this.recordingThread = null;
        this.recording = false;
    }
}
