package com.rashidzada.treasurecatcher;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Pure-Java procedural synthesizer for crisp, zero-asset arcade sound effects
 * and a cheerful marimba background loop.
 */
public final class SoundEngine {

    private static final int SAMPLE_RATE = 22050;
    private static final double[] COMBO_FREQS = {
            523.25, // C5
            587.33, // D5
            659.25, // E5
            783.99, // G5
            880.00, // A5
            1046.50, // C6
            1174.66, // D6
            1318.51  // E6
    };

    private final short[][] comboCatchPcm = new short[COMBO_FREQS.length][];
    private final short[] crownPcm;
    private final short[] powerUpPcm;
    private final short[] shieldBouncePcm;
    private final short[] bombPcm;
    private final short[] levelUpPcm;
    private final short[] clickPcm;
    private final short[] gameOverPcm;

    private final ExecutorService sfxExecutor = Executors.newFixedThreadPool(4);
    private volatile boolean sfxEnabled = true;
    private volatile boolean musicEnabled = true;
    private volatile boolean musicActive = false;
    private volatile boolean released = false;

    private Thread musicThread;

    public SoundEngine() {
        for (int i = 0; i < COMBO_FREQS.length; i++) {
            comboCatchPcm[i] = synthCatchChime(COMBO_FREQS[i], 0.14);
        }
        crownPcm = synthArpeggio(new double[]{523.25, 659.25, 783.99, 1046.50}, 0.065, 0.34);
        powerUpPcm = synthSweep(420, 1260, 0.28);
        shieldBouncePcm = synthSweep(640, 260, 0.18);
        bombPcm = synthExplosion(0.36);
        levelUpPcm = synthArpeggio(new double[]{523.25, 659.25, 783.99, 1046.50, 1318.51}, 0.07, 0.48);
        clickPcm = synthClick(0.045);
        gameOverPcm = synthArpeggio(new double[]{523.25, 493.88, 440.00, 349.23}, 0.12, 0.56);
    }

    public void setSfxEnabled(boolean enabled) {
        this.sfxEnabled = enabled;
    }

    public void setMusicEnabled(boolean enabled) {
        this.musicEnabled = enabled;
        if (!enabled) {
            stopMusicLoop();
        } else if (musicActive) {
            startMusicLoop();
        }
    }

    public void setGameplayMusicActive(boolean active) {
        this.musicActive = active;
        if (active && musicEnabled) {
            startMusicLoop();
        } else {
            stopMusicLoop();
        }
    }

    public void playCatch(int combo) {
        if (!sfxEnabled || released) return;
        int idx = Math.max(0, Math.min(comboCatchPcm.length - 1, combo - 1));
        playPcmAsync(comboCatchPcm[idx], 0.65f);
    }

    public void playCrown() {
        if (!sfxEnabled || released) return;
        playPcmAsync(crownPcm, 0.72f);
    }

    public void playPowerUp() {
        if (!sfxEnabled || released) return;
        playPcmAsync(powerUpPcm, 0.70f);
    }

    public void playShieldBounce() {
        if (!sfxEnabled || released) return;
        playPcmAsync(shieldBouncePcm, 0.75f);
    }

    public void playBomb() {
        if (!sfxEnabled || released) return;
        playPcmAsync(bombPcm, 0.85f);
    }

    public void playLevelUp() {
        if (!sfxEnabled || released) return;
        playPcmAsync(levelUpPcm, 0.75f);
    }

    public void playClick() {
        if (!sfxEnabled || released) return;
        playPcmAsync(clickPcm, 0.50f);
    }

    public void playGameOver() {
        if (!sfxEnabled || released) return;
        playPcmAsync(gameOverPcm, 0.70f);
    }

    public void release() {
        released = true;
        stopMusicLoop();
        sfxExecutor.shutdownNow();
    }

    private void playPcmAsync(final short[] samples, final float volume) {
        if (samples == null || released) return;
        try {
            sfxExecutor.execute(() -> {
                AudioTrack track = null;
                try {
                    int byteLen = samples.length * 2;
                    track = new AudioTrack.Builder()
                            .setAudioAttributes(new AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_GAME)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                    .build())
                            .setAudioFormat(new AudioFormat.Builder()
                                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                    .setSampleRate(SAMPLE_RATE)
                                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                    .build())
                            .setBufferSizeInBytes(byteLen)
                            .setTransferMode(AudioTrack.MODE_STATIC)
                            .build();
                    track.write(samples, 0, samples.length);
                    track.setVolume(volume);
                    track.play();
                    long sleepMs = (long) ((samples.length * 1000.0) / SAMPLE_RATE) + 35;
                    Thread.sleep(sleepMs);
                } catch (Throwable ignored) {
                } finally {
                    if (track != null) {
                        try {
                            track.stop();
                            track.release();
                        } catch (Throwable ignored) {}
                    }
                }
            });
        } catch (Throwable ignored) {}
    }

    private synchronized void startMusicLoop() {
        if (released || !musicEnabled || !musicActive) return;
        if (musicThread != null && musicThread.isAlive()) return;
        musicThread = new Thread(() -> {
            // Soft cheerful pentatonic marimba loop
            final double[] melody = {
                    523.25, 659.25, 783.99, 659.25,
                    587.33, 659.25, 880.00, 783.99,
                    523.25, 659.25, 783.99, 1046.50,
                    880.00, 783.99, 659.25, 587.33
            };
            final double[] bass = {
                    261.63, 261.63, 261.63, 261.63,
                    293.66, 293.66, 220.00, 220.00,
                    261.63, 261.63, 196.00, 196.00,
                    220.00, 196.00, 174.61, 196.00
            };

            final int stepSamples = (int) (SAMPLE_RATE * 0.24);
            final short[] buf = new short[stepSamples];
            int minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
            AudioTrack track = null;
            try {
                track = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build())
                        .setAudioFormat(new AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(SAMPLE_RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build())
                        .setBufferSizeInBytes(Math.max(minBuf, stepSamples * 4))
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .build();
                track.setVolume(0.20f);
                track.play();

                int step = 0;
                while (!released && musicEnabled && musicActive && !Thread.currentThread().isInterrupted()) {
                    double fLead = melody[step % melody.length];
                    double fBass = bass[step % bass.length];
                    boolean playBass = (step % 2 == 0);
                    for (int i = 0; i < stepSamples; i++) {
                        double t = i / (double) SAMPLE_RATE;
                        double envLead = Math.exp(-t * 14.0) * Math.min(1.0, t * 140.0);
                        double lead = Math.sin(2.0 * Math.PI * fLead * t) * 0.65
                                + Math.sin(2.0 * Math.PI * fLead * 2.0 * t) * 0.18;
                        double bassWave = 0.0;
                        if (playBass) {
                            double envBass = Math.exp(-t * 7.0) * Math.min(1.0, t * 100.0);
                            bassWave = Math.sin(2.0 * Math.PI * fBass * t) * 0.45 * envBass;
                        }
                        double sample = (lead * envLead + bassWave) * 0.42;
                        buf[i] = (short) (Math.max(-1.0, Math.min(1.0, sample)) * Short.MAX_VALUE);
                    }
                    track.write(buf, 0, buf.length);
                    step++;
                }
            } catch (Throwable ignored) {
            } finally {
                if (track != null) {
                    try {
                        track.stop();
                        track.release();
                    } catch (Throwable ignored) {}
                }
            }
        }, "TreasureMusicThread");
        musicThread.setDaemon(true);
        musicThread.start();
    }

    private synchronized void stopMusicLoop() {
        if (musicThread != null) {
            musicThread.interrupt();
            musicThread = null;
        }
    }

    // ---- PCM Synthesis Helpers ----

    private static short[] synthCatchChime(double freq, double durSec) {
        int n = (int) (SAMPLE_RATE * durSec);
        short[] out = new short[n];
        for (int i = 0; i < n; i++) {
            double t = i / (double) SAMPLE_RATE;
            double env = Math.min(1.0, t * 180.0) * Math.exp(-t * 19.0);
            double wave = Math.sin(2.0 * Math.PI * freq * t) * 0.7
                    + Math.sin(2.0 * Math.PI * freq * 1.5 * t) * 0.2
                    + Math.sin(2.0 * Math.PI * freq * 2.0 * t) * 0.1;
            out[i] = clampSample(wave * env * 0.85);
        }
        return out;
    }

    private static short[] synthArpeggio(double[] freqs, double spacingSec, double totalDurSec) {
        int n = (int) (SAMPLE_RATE * totalDurSec);
        short[] out = new short[n];
        for (int i = 0; i < n; i++) {
            double t = i / (double) SAMPLE_RATE;
            double mix = 0.0;
            for (int k = 0; k < freqs.length; k++) {
                double localT = t - k * spacingSec;
                if (localT >= 0) {
                    double env = Math.min(1.0, localT * 150.0) * Math.exp(-localT * 11.0);
                    mix += (Math.sin(2.0 * Math.PI * freqs[k] * localT) * 0.75
                            + Math.sin(2.0 * Math.PI * freqs[k] * 2.0 * localT) * 0.25) * env;
                }
            }
            out[i] = clampSample(mix * 0.42);
        }
        return out;
    }

    private static short[] synthSweep(double fStart, double fEnd, double durSec) {
        int n = (int) (SAMPLE_RATE * durSec);
        short[] out = new short[n];
        double phase = 0.0;
        for (int i = 0; i < n; i++) {
            double frac = i / (double) n;
            double t = i / (double) SAMPLE_RATE;
            double freq = fStart + (fEnd - fStart) * frac;
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            double env = Math.min(1.0, t * 120.0) * (1.0 - frac * 0.85);
            double wave = Math.sin(phase) * 0.75 + Math.sin(phase * 2.0) * 0.25;
            out[i] = clampSample(wave * env * 0.78);
        }
        return out;
    }

    private static short[] synthExplosion(double durSec) {
        int n = (int) (SAMPLE_RATE * durSec);
        short[] out = new short[n];
        Random rng = new Random(42);
        double phase = 0.0;
        double noiseLP = 0.0;
        for (int i = 0; i < n; i++) {
            double t = i / (double) SAMPLE_RATE;
            double frac = i / (double) n;
            double freq = 140.0 * Math.exp(-frac * 2.4) + 32.0;
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE;
            double rawNoise = rng.nextDouble() * 2.0 - 1.0;
            noiseLP = noiseLP * 0.72 + rawNoise * 0.28;
            double env = Math.exp(-t * 8.5);
            double wave = (Math.sin(phase) * 0.65 + noiseLP * 0.65) * env;
            out[i] = clampSample(wave * 0.95);
        }
        return out;
    }

    private static short[] synthClick(double durSec) {
        int n = (int) (SAMPLE_RATE * durSec);
        short[] out = new short[n];
        for (int i = 0; i < n; i++) {
            double t = i / (double) SAMPLE_RATE;
            double env = Math.exp(-t * 70.0);
            double wave = Math.sin(2.0 * Math.PI * 820.0 * t);
            out[i] = clampSample(wave * env * 0.65);
        }
        return out;
    }

    private static short clampSample(double v) {
        return (short) (Math.max(-1.0, Math.min(1.0, v)) * Short.MAX_VALUE);
    }
}
