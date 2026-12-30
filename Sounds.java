package dev.ggvisuals.mc;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Lightweight WAV sound player independent of Minecraft's audio backend / VulkanMod.
 * Checks config/ggvisuals/sounds/<file> first so the user can drop in any real recorded .wav files!
 */
final class Sounds {
    private static final Map<String, byte[]> CACHE = new ConcurrentHashMap<>();

    static void play(String file, float volume01) {
        if (volume01 <= 0.01f) return;
        final float vol = Math.max(0.01f, Math.min(1.0f, volume01));
        Thread t = new Thread(() -> {
            try {
                byte[] bytes = CACHE.computeIfAbsent(file, Sounds::load);
                if (bytes == null || bytes.length == 0) return;
                try (AudioInputStream ais = AudioSystem.getAudioInputStream(new BufferedInputStream(new ByteArrayInputStream(bytes)))) {
                    Clip clip = AudioSystem.getClip();
                    clip.open(ais);
                    if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                        float dB = (float) (Math.log10(vol) * 20.0);
                        dB = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), dB));
                        gain.setValue(dB);
                    }
                    clip.addLineListener(e -> {
                        if (e.getType() == javax.sound.sampled.LineEvent.Type.STOP) clip.close();
                    });
                    clip.start();
                    long ms = Math.max(30L, (long) (clip.getMicrosecondLength() / 1000L) + 20L);
                    Thread.sleep(Math.min(ms, 1500L));
                }
            } catch (Throwable ignored) {
                // Never crash the game if audio device is unavailable.
            }
        }, "ggvisuals-sfx");
        t.setDaemon(true);
        t.start();
    }

    private static byte[] load(String file) {
        // 1. User override: .minecraft/config/ggvisuals/sounds/<file>
        try {
            Path custom = FabricLoader.getInstance().getConfigDir().resolve("ggvisuals/sounds").resolve(file);
            if (Files.isRegularFile(custom)) return Files.readAllBytes(custom);
        } catch (Exception ignored) { }
        // 2. Built-in fallback asset
        try (InputStream in = Sounds.class.getResourceAsStream("/assets/ggvisuals/sounds/" + file)) {
            if (in == null) return new byte[0];
            return in.readAllBytes();
        } catch (Exception e) {
            return new byte[0];
        }
    }
}
