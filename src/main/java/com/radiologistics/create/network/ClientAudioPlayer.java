package com.radiologistics.create.network;

import com.radiologistics.create.Radiologistics;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = Radiologistics.MODID, value = Dist.CLIENT)
public class ClientAudioPlayer {

    private static final Map<BlockPos, CustomSoundInstance> activeSessions = new ConcurrentHashMap<>();

    private static final Map<BlockPos, Thread> activeStreamThreads = new ConcurrentHashMap<>();
    private static final Map<BlockPos, javax.sound.sampled.Clip> activeClips = new ConcurrentHashMap<>();
    private static final Map<BlockPos, javax.sound.sampled.SourceDataLine> activeLines = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Double> streamBaseVolumes = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Double> streamPitches = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Double> streamPositions = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Long> streamLastUpdateTimes = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Double> streamDurations = new ConcurrentHashMap<>();

    private static final Map<BlockPos, java.util.concurrent.atomic.AtomicBoolean> activeStopFlags = new ConcurrentHashMap<>();
    private static final Map<BlockPos, String> activeStreamUrls = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Thread> activeTtsThreads = new ConcurrentHashMap<>();
    private static final java.util.Set<BlockPos> helmetAudioPositions = ConcurrentHashMap.newKeySet();
    private static final Map<BlockPos, Float> currentPans = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Double> currentVolumes = new ConcurrentHashMap<>();

    public static double getPlaybackTime(BlockPos pos) {
        if (pos == null) return 0.0;
        double duration = getPlaybackDuration(pos);
        double time = 0.0;

        CustomSoundInstance inst = activeSessions.get(pos);
        if (inst != null) {
            time = inst.getPlaybackPositionSeconds();
        } else {
            javax.sound.sampled.Clip clip = activeClips.get(pos);
            if (clip != null && clip.isRunning()) {
                time = clip.getMicrosecondPosition() / 1_000_000.0;
            } else if (activeLines.containsKey(pos) || activeStreamThreads.containsKey(pos)) {
                Double cur = streamPositions.get(pos);
                Long last = streamLastUpdateTimes.get(pos);
                double pitch = streamPitches.getOrDefault(pos, 1.0);
                if (cur != null && last != null) {
                    long now = System.currentTimeMillis();
                    time = cur + ((now - last) / 1000.0) * Math.max(0.0, pitch);
                } else if (cur != null) {
                    time = cur;
                }
            }
        }

        if (duration > 0.0 && time > duration) {
            time = duration;
        }
        return time;
    }

    public static double getPlaybackDuration(BlockPos pos) {
        if (pos == null) return 0.0;
        CustomSoundInstance inst = activeSessions.get(pos);
        if (inst != null) {
            return inst.getDurationMs() / 1000.0;
        }
        javax.sound.sampled.Clip clip = activeClips.get(pos);
        if (clip != null) {
            return clip.getMicrosecondLength() / 1_000_000.0;
        }
        Double dur = streamDurations.get(pos);
        if (dur != null) return dur;
        return 0.0;
    }

    public static boolean isHelmetAudio(BlockPos pos) {
        return pos != null && helmetAudioPositions.contains(pos);
    }

    public static boolean isHelmetAudioPos(BlockPos pos) {
        return isHelmetAudio(pos);
    }

    private static void setClipVolume(javax.sound.sampled.Clip clip, double volume) {
        if (clip == null) return;
        try {
            if (clip.isControlSupported(javax.sound.sampled.FloatControl.Type.MASTER_GAIN)) {
                javax.sound.sampled.FloatControl gainControl =
                        (javax.sound.sampled.FloatControl) clip.getControl(javax.sound.sampled.FloatControl.Type.MASTER_GAIN);
                float dB = (float)(20.0 * Math.log10(Math.max(0.0001, volume)));
                float clamped = Math.max(gainControl.getMinimum(), Math.min(gainControl.getMaximum(), dB));
                if (Math.abs(gainControl.getValue() - clamped) > 0.1f) {
                    gainControl.setValue(clamped);
                }
            }
        } catch (Throwable ignored) {}
    }

    private static void setClipPitch(javax.sound.sampled.Clip clip, double pitch) {
        if (clip == null) return;
        pitch = Math.max(0.05, Math.min(3.0, pitch));
        try {
            if (clip.isControlSupported(javax.sound.sampled.FloatControl.Type.SAMPLE_RATE)) {
                javax.sound.sampled.FloatControl rateControl =
                        (javax.sound.sampled.FloatControl) clip.getControl(javax.sound.sampled.FloatControl.Type.SAMPLE_RATE);
                float targetRate = (float) (clip.getFormat().getSampleRate() * pitch);
                rateControl.setValue(Math.max(rateControl.getMinimum(), Math.min(rateControl.getMaximum(), targetRate)));
            }
        } catch (Throwable ignored) {}
    }

    private static void setClipPan(javax.sound.sampled.Clip clip, float pan) {
        if (clip == null) return;
        try {
            if (clip.isControlSupported(javax.sound.sampled.FloatControl.Type.BALANCE)) {
                javax.sound.sampled.FloatControl balance = (javax.sound.sampled.FloatControl)
                        clip.getControl(javax.sound.sampled.FloatControl.Type.BALANCE);
                if (Math.abs(balance.getValue() - pan) > 0.05f) {
                    balance.setValue(pan);
                }
            } else if (clip.isControlSupported(javax.sound.sampled.FloatControl.Type.PAN)) {
                javax.sound.sampled.FloatControl panControl = (javax.sound.sampled.FloatControl)
                        clip.getControl(javax.sound.sampled.FloatControl.Type.PAN);
                if (Math.abs(panControl.getValue() - pan) > 0.05f) {
                    panControl.setValue(pan);
                }
            }
        } catch (Throwable ignored) {}
    }

    private static float calculatePan(BlockPos sourcePos, Vec3 playerPos, Vec3 playerLook) {
        if (isHelmetAudio(sourcePos)) return 0.0f;
        Vec3 toSource = new Vec3(sourcePos.getX() + 0.5 - playerPos.x, 0, sourcePos.getZ() + 0.5 - playerPos.z);
        double distSq = toSource.lengthSqr();
        if (distSq < 0.01) return 0.0f;
        toSource = toSource.normalize();

        Vec3 lookNorm = new Vec3(playerLook.x, 0, playerLook.z).normalize();
        if (lookNorm.lengthSqr() < 0.001) lookNorm = new Vec3(0, 0, -1);

        double rightX = -lookNorm.z;
        double rightZ = lookNorm.x;

        double pan = toSource.x * rightX + toSource.z * rightZ;
        return (float) Math.max(-1.0, Math.min(1.0, pan));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stopAll();
    }

    @SubscribeEvent
    public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        Vec3 playerPos = mc.player.position();
        Vec3 playerLook = mc.player.getLookAngle();

        long now = System.currentTimeMillis();
        for (BlockPos pos : activeLines.keySet()) {
            Double cur = streamPositions.get(pos);
            Long last = streamLastUpdateTimes.get(pos);
            double pitch = streamPitches.getOrDefault(pos, 1.0);
            if (cur != null && last != null) {
                double dt = (now - last) / 1000.0;
                streamPositions.put(pos, cur + dt * Math.max(0.0, pitch));
                streamLastUpdateTimes.put(pos, now);
            }

            double baseVolume = streamBaseVolumes.getOrDefault(pos, 1.0);
            if (!isHelmetAudio(pos)) {
                double distanceSq = mc.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                double targetVolume = baseVolume * calculateAttenuatedVolume(pos, distanceSq);
                double prevVolume = currentVolumes.getOrDefault(pos, targetVolume);
                double smoothedVolume = prevVolume + (targetVolume - prevVolume) * 0.35;
                currentVolumes.put(pos, smoothedVolume);

                float targetPan = calculatePan(pos, playerPos, playerLook);
                float prevPan = currentPans.getOrDefault(pos, targetPan);
                float smoothedPan = prevPan + (targetPan - prevPan) * 0.35f;
                currentPans.put(pos, smoothedPan);
            }
        }

        for (Map.Entry<BlockPos, javax.sound.sampled.Clip> entry : activeClips.entrySet()) {
            BlockPos pos = entry.getKey();
            javax.sound.sampled.Clip clip = entry.getValue();
            double baseVolume = streamBaseVolumes.getOrDefault(pos, 1.0);
            if (isHelmetAudio(pos)) {
                boolean onHead = isLocalPlayerWearingHelmetLinkedTo(pos);
                double wearFactor = onHead ? 1.0 : 0.0;
                setClipVolume(clip, baseVolume * wearFactor);
                setClipPan(clip, 0.0f);
            } else {
                double distanceSq = mc.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
                double targetVolume = baseVolume * calculateAttenuatedVolume(pos, distanceSq);
                double prevVolume = currentVolumes.getOrDefault(pos, targetVolume);
                double smoothedVolume = prevVolume + (targetVolume - prevVolume) * 0.35;
                currentVolumes.put(pos, smoothedVolume);
                setClipVolume(clip, smoothedVolume);

                float targetPan = calculatePan(pos, playerPos, playerLook);
                float prevPan = currentPans.getOrDefault(pos, targetPan);
                float smoothedPan = prevPan + (targetPan - prevPan) * 0.35f;
                currentPans.put(pos, smoothedPan);
                setClipPan(clip, smoothedPan);
            }
        }

        java.util.Iterator<Map.Entry<BlockPos, CustomSoundInstance>> it = activeSessions.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, CustomSoundInstance> entry = it.next();
            CustomSoundInstance inst = entry.getValue();
            if (inst.isStopped()) {
                it.remove();
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new AudioFinishedPacket(entry.getKey()));
            }
        }
    }

    public static boolean isLocalPlayerWearingHelmetLinkedTo(BlockPos computerPos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || computerPos == null) return false;
        net.minecraft.world.item.ItemStack head = mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
        if (!head.isEmpty() && head.getItem() instanceof com.radiologistics.create.item.PilotHelmetItem) {
            net.minecraft.world.item.component.CustomData customData = head.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
            if (customData != null) {
                net.minecraft.nbt.CompoundTag tag = customData.copyTag();
                if (tag.contains("LinkedComputer")) {
                    return BlockPos.of(tag.getLong("LinkedComputer")).equals(computerPos);
                }
            }
        }
        return false;
    }

    private static double calculateAttenuatedVolume(BlockPos pos, double distanceSq) {
        if (isHelmetAudio(pos)) {
            boolean onHead = isLocalPlayerWearingHelmetLinkedTo(pos);
            return onHead ? 1.0 : 0.0;
        }
        double maxRange = 24.0;
        double maxRangeSq = maxRange * maxRange;
        if (distanceSq >= maxRangeSq) {
            return 0.0;
        }
        double distance = Math.sqrt(distanceSq);
        double norm = distance / maxRange;
        return 0.5 * (1.0 + Math.cos(norm * Math.PI));
    }

    private static void stopNarrator() {
        try {
            com.mojang.text2speech.Narrator nativeNarrator = com.mojang.text2speech.Narrator.getNarrator();
            if (nativeNarrator != null && nativeNarrator.active()) {
                nativeNarrator.clear();
                nativeNarrator.say(" ", true);
            }
        } catch (Throwable ignored) {}
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getNarrator() != null) {
                mc.getNarrator().clear();
            }
        } catch (Throwable ignored) {}
    }

    public static void stopAll() {
        for (BlockPos pos : activeSessions.keySet()) {
            stopInternal(pos);
        }
        for (BlockPos pos : activeStreamThreads.keySet()) {
            stopInternal(pos);
        }
        for (BlockPos pos : activeTtsThreads.keySet()) {
            stopInternal(pos);
        }
        activeSessions.clear();
        activeStreamThreads.clear();
        activeClips.clear();
        activeLines.clear();
        activeTtsThreads.clear();
        streamBaseVolumes.clear();
        streamPitches.clear();
        currentPans.clear();
        currentVolumes.clear();
        stopNarrator();
    }

    public static void stop(BlockPos pos) {
        stopInternal(pos);
    }

    private static void stopInternal(BlockPos pos) {
        java.util.concurrent.atomic.AtomicBoolean stopFlag = activeStopFlags.remove(pos);
        if (stopFlag != null) {
            stopFlag.set(true);
        }

        CustomSoundInstance sound = activeSessions.remove(pos);
        if (sound != null) {
            sound.stopSound();
            try { Minecraft.getInstance().getSoundManager().stop(sound); } catch (Throwable ignored) {}
        }

        Thread streamThread = activeStreamThreads.remove(pos);
        if (streamThread != null) {
            streamThread.interrupt();
        }

        javax.sound.sampled.Clip clip = activeClips.remove(pos);
        if (clip != null) {
            try { clip.stop(); clip.close(); } catch (Throwable ignored) {}
        }

        javax.sound.sampled.SourceDataLine line = activeLines.remove(pos);
        if (line != null) {
            try { line.stop(); line.flush(); line.close(); } catch (Throwable ignored) {}
        }
        streamBaseVolumes.remove(pos);
        streamPitches.remove(pos);
        currentPans.remove(pos);
        currentVolumes.remove(pos);

        Thread ttsThread = activeTtsThreads.remove(pos);
        if (ttsThread != null) {
            ttsThread.interrupt();
            stopNarrator();
        }

        activeStreamUrls.remove(pos);
        helmetAudioPositions.remove(pos);
    }

    public static void playTTS(BlockPos pos, String text, double volume, double pitch) {
        playTTS(pos, text, volume, pitch, false);
    }

    public static void playTTS(BlockPos pos, String text, double volume, double pitch, boolean isHelmet) {
        pitch = Math.max(0.1, Math.min(3.0, pitch));
        stop(pos);
        if (isHelmet) {
            helmetAudioPositions.add(pos);
        }

        String textToSpeak = text;
        int idx = text.indexOf('|');
        if (idx != -1) {
            textToSpeak = text.substring(idx + 1);
        }

        if (textToSpeak.isEmpty()) {
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new AudioFinishedPacket(pos));
            return;
        }

        final String finalText = textToSpeak;
        final BlockPos finalPos = pos;

        try {
            com.mojang.text2speech.Narrator narrator = com.mojang.text2speech.Narrator.getNarrator();
            if (narrator != null && narrator.active()) {
                narrator.clear();
                narrator.say(finalText, true);
            }
        } catch (Throwable t) {
            Radiologistics.LOGGER.error("Failed to speak TTS on main thread", t);
        }

        Thread task = new Thread(() -> {
            try {
                int durationMs = Math.max(1000, finalText.length() * 80);
                Thread.sleep(durationMs);

                final Thread currentThread = Thread.currentThread();
                Minecraft mc = Minecraft.getInstance();
                mc.execute(() -> {
                    if (mc.level != null && !currentThread.isInterrupted()) {

                        if (activeTtsThreads.remove(finalPos, currentThread)) {
                            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new AudioFinishedPacket(finalPos));
                        }
                    }
                });
            } catch (InterruptedException ignored) {
                activeTtsThreads.remove(finalPos, Thread.currentThread());
            }
        });
        task.setName("radiologistics-tts-" + pos.toShortString());
        task.setDaemon(true);
        activeTtsThreads.put(pos, task);
        task.start();
    }

    public static void playURL(BlockPos pos, String urlStr, double volume, double pitch, double seekSeconds) {
        playURL(pos, urlStr, volume, pitch, seekSeconds, false);
    }

    public static void playURL(BlockPos pos, String urlStr, double volume, double pitch, double seekSeconds, boolean isHelmet) {
        pitch = Math.max(0.05, Math.min(3.0, pitch));
        String finalUrlStr = com.radiologistics.create.Radiologistics.rewriteUrl(urlStr);

        boolean isWeb = finalUrlStr.startsWith("http://") || finalUrlStr.startsWith("https://") || finalUrlStr.startsWith("file://");

        if (isWeb) {
            String currentUrl = activeStreamUrls.get(pos);
            Thread activeThread = activeStreamThreads.get(pos);
            if (activeThread != null && finalUrlStr.equals(currentUrl) && seekSeconds > 0.0) {
                double currentPlayTime = getPlaybackTime(pos);
                if (Math.abs(currentPlayTime - seekSeconds) < 2.0) {
                    streamBaseVolumes.put(pos, volume);
                    streamPitches.put(pos, pitch);

                    javax.sound.sampled.Clip clip = activeClips.get(pos);
                    if (clip != null) {
                        setClipVolume(clip, volume);
                        setClipPitch(clip, pitch);
                    }
                    return;
                }
            }
        } else {
            CustomSoundInstance existing = activeSessions.get(pos);
            if (existing != null && finalUrlStr.equals(existing.getUrlStr()) && seekSeconds > 0.0) {
                existing.setVolume(volume);
                existing.setPitch(pitch);
                return;
            }
        }

        stop(pos);
        if (isHelmet) {
            helmetAudioPositions.add(pos);
        }

        if (isWeb) {
            activeStreamUrls.put(pos, finalUrlStr);
            playHttpUrl(pos, finalUrlStr, volume, pitch, seekSeconds);
            return;
        }

        SoundEvent soundEvent = null;
        ResourceLocation rl = ResourceLocation.tryParse(finalUrlStr);
        if (rl != null && BuiltInRegistries.SOUND_EVENT.containsKey(rl)) {
            soundEvent = BuiltInRegistries.SOUND_EVENT.get(rl);
        }
        if (soundEvent == null) {

            Radiologistics.LOGGER.warn("[ClientAudioPlayer] Unknown sound '{}' — using fallback bell", urlStr);
            soundEvent = SoundEvents.NOTE_BLOCK_BELL.value();
        }

        SoundSource source = isHelmet ? SoundSource.PLAYERS : SoundSource.RECORDS;
        CustomSoundInstance sound = new CustomSoundInstance(soundEvent, source, pos, urlStr, volume, pitch, isHelmet);
        activeSessions.put(pos, sound);
        Minecraft.getInstance().getSoundManager().play(sound);

        double durationSec = estimateDurationMs(urlStr, pitch) / 1000.0;
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new AudioDurationPacket(pos, durationSec));
    }

    private static void playHttpUrl(BlockPos pos, String urlStr, double volume, double pitch, double seekSeconds) {
        streamBaseVolumes.put(pos, volume);
        streamPitches.put(pos, pitch);

        String lower = urlStr.toLowerCase(java.util.Locale.ROOT);
        String unsupportedDomain = null;
        if (lower.contains("spotify.com")) unsupportedDomain = "Spotify";
        else if (lower.contains("music.apple.com")) unsupportedDomain = "Apple Music";
        else if (lower.contains("tidal.com")) unsupportedDomain = "Tidal";
        else if (lower.contains("deezer.com")) unsupportedDomain = "Deezer";
        else if (lower.contains("bandcamp.com") && !lower.endsWith(".mp3") && !lower.endsWith(".ogg")) unsupportedDomain = "Bandcamp";
        if (unsupportedDomain != null) {
            final String platform = unsupportedDomain;
            Minecraft.getInstance().execute(() -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null) {
                    mc.player.displayClientMessage(
                        net.minecraft.network.chat.Component.literal(
                            "[Audio Module] " + platform + " links are not supported. Use a direct audio file URL (.mp3 / .wav)."
                        ).withStyle(net.minecraft.ChatFormatting.RED), false);
                }
            });
            return;
        }

        java.util.concurrent.atomic.AtomicBoolean stopFlag = new java.util.concurrent.atomic.AtomicBoolean(false);
        activeStopFlags.put(pos, stopFlag);

        Thread streamThread = new Thread(() -> {
            try {
                String targetUrlStr = urlStr;
                String lowerUrl = urlStr.toLowerCase(java.util.Locale.ROOT);
                if (lowerUrl.contains("youtube.com") || lowerUrl.contains("youtu.be")
                        || lowerUrl.contains("soundcloud.com") || lowerUrl.contains("music.youtube.com")) {
                    String resolved = resolveCobaltUrl(urlStr);
                    if (resolved == null) {
                        throw new java.io.IOException("Could not resolve media stream URL via Cobalt API.");
                    }
                    targetUrlStr = resolved;
                }

                java.net.URL url = new java.net.URL(targetUrlStr);

                boolean isWav = targetUrlStr.toLowerCase(java.util.Locale.ROOT).endsWith(".wav");
                if (isWav) {
                    playWavStream(url, pos, volume, pitch, seekSeconds, stopFlag);
                    return;
                }

                playMp3Stream(url, pos, volume, pitch, seekSeconds, stopFlag);
            } catch (InterruptedException ignored) {
            } catch (Throwable t) {
                Radiologistics.LOGGER.warn("[AudioModule] Failed to stream URL '{}': {}", urlStr, t.getMessage());
                Minecraft.getInstance().execute(() -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player != null) {
                        mc.player.displayClientMessage(
                            net.minecraft.network.chat.Component.literal(
                                "[Audio Module] Could not play audio: " + t.getMessage()
                            ).withStyle(net.minecraft.ChatFormatting.RED), false);
                    }
                });
            } finally {
                activeStopFlags.remove(pos, stopFlag);
                activeStreamThreads.remove(pos, Thread.currentThread());
                streamBaseVolumes.remove(pos);
                streamPitches.remove(pos);
            }
        });
        streamThread.setName("radiologistics-stream-" + pos.toShortString());
        streamThread.setDaemon(true);
        activeStreamThreads.put(pos, streamThread);
        streamThread.start();
    }

    private static void playWavStream(java.net.URL url, BlockPos pos, double volume, double pitch, double seekSeconds, java.util.concurrent.atomic.AtomicBoolean stopFlag) throws Exception {
        java.net.URLConnection conn = url.openConnection();
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (compatible; Minecraft-AudioModule/1.0)");
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(15000);
        conn.connect();

        String contentType = conn.getContentType();
        if (contentType != null && (contentType.startsWith("text/html") || contentType.startsWith("text/plain"))) {
            final String ct = contentType;
            Minecraft.getInstance().execute(() -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null) {
                    mc.player.displayClientMessage(
                        net.minecraft.network.chat.Component.literal(
                            "[Audio Module] URL returned '" + ct + "' — not a playable audio file."
                        ).withStyle(net.minecraft.ChatFormatting.RED), false);
                }
            });
            return;
        }

        javax.sound.sampled.AudioInputStream audioIn = null;
        javax.sound.sampled.Clip clip = null;
        try {
            audioIn = javax.sound.sampled.AudioSystem.getAudioInputStream(new java.io.BufferedInputStream(conn.getInputStream()));

            javax.sound.sampled.AudioFormat baseFormat = audioIn.getFormat();
            javax.sound.sampled.AudioFormat decodeFormat = new javax.sound.sampled.AudioFormat(
                    javax.sound.sampled.AudioFormat.Encoding.PCM_SIGNED,
                    baseFormat.getSampleRate(),
                    16,
                    baseFormat.getChannels(),
                    baseFormat.getChannels() * 2,
                    baseFormat.getSampleRate(),
                    false
            );

            javax.sound.sampled.AudioInputStream decoded = javax.sound.sampled.AudioSystem.getAudioInputStream(decodeFormat, audioIn);

            clip = javax.sound.sampled.AudioSystem.getClip();
            clip.open(decoded);

            if (seekSeconds > 0) {
                long seekFrames = (long)(seekSeconds * decodeFormat.getSampleRate());
                if (seekFrames < clip.getFrameLength()) {
                    clip.setFramePosition((int) seekFrames);
                }
            }
            if (isHelmetAudio(pos)) {
                boolean onHead = isLocalPlayerWearingHelmetLinkedTo(pos);
                double wearFactor = onHead ? 1.0 : 0.0;
                setClipVolume(clip, volume * wearFactor);
                setClipPan(clip, 0.0f);
            } else {
                setClipVolume(clip, volume);
            }
            setClipPitch(clip, pitch);

            activeClips.put(pos, clip);
            clip.start();

            double wavDurSec = clip.getMicrosecondLength() / 1_000_000.0;
            streamPositions.put(pos, seekSeconds);
            streamLastUpdateTimes.put(pos, System.currentTimeMillis());
            streamDurations.put(pos, wavDurSec);
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new AudioDurationPacket(pos, wavDurSec));

            Thread.sleep(80);

            while (!Thread.currentThread().isInterrupted() && !stopFlag.get() && clip.isRunning()) {
                Thread.sleep(50);
            }

            if (!Thread.currentThread().isInterrupted() && !stopFlag.get()) {
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new AudioFinishedPacket(pos));
            }
        } finally {
            if (clip != null) {
                activeClips.remove(pos, clip);
                try { clip.stop(); clip.close(); } catch (Throwable ignored) {}
            }
            if (audioIn != null) {
                try { audioIn.close(); } catch (Throwable ignored) {}
            }
        }
    }

    private static void playMp3Stream(java.net.URL url, BlockPos pos, double volume, double pitch, double seekSeconds, java.util.concurrent.atomic.AtomicBoolean stopFlag) throws Exception {
        long byteOffset = -1;
        long totalBytes = -1;

        if (seekSeconds > 0) {
            try {
                java.net.URLConnection headConn = url.openConnection();
                headConn.setRequestProperty("User-Agent", "Mozilla/5.0 (compatible; Minecraft-AudioModule/1.0)");
                headConn.setConnectTimeout(4000);
                headConn.setReadTimeout(4000);
                if (headConn instanceof java.net.HttpURLConnection httpHead) {
                    httpHead.setRequestMethod("HEAD");
                    totalBytes = httpHead.getContentLengthLong();
                }
            } catch (Throwable ignored) {}

            double estimatedDuration = streamDurations.getOrDefault(pos, AudioDurationHelper.estimateDurationSeconds(url.toString(), 1.0));
            if (totalBytes > 0 && estimatedDuration > 0) {
                byteOffset = (long) ((seekSeconds / estimatedDuration) * totalBytes);
            }
        }

        java.net.URLConnection conn = url.openConnection();
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (compatible; Minecraft-AudioModule/1.0)");
        boolean rangeRequested = false;
        if (byteOffset > 0) {
            conn.setRequestProperty("Range", "bytes=" + byteOffset + "-");
            rangeRequested = true;
        }
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(15000);
        conn.connect();

        String contentType = conn.getContentType();
        if (contentType != null && (contentType.startsWith("text/html") || contentType.startsWith("text/plain"))) {
            final String ct = contentType;
            Minecraft.getInstance().execute(() -> {
                Minecraft mc = Minecraft.getInstance();
                if (mc.player != null) {
                    mc.player.displayClientMessage(
                        net.minecraft.network.chat.Component.literal(
                            "[Audio Module] URL returned '" + ct + "' — not a playable audio file."
                        ).withStyle(net.minecraft.ChatFormatting.RED), false);
                }
            });
            return;
        }

        boolean rangeApplied = false;
        if (rangeRequested && conn instanceof java.net.HttpURLConnection httpConn) {
            try {
                if (httpConn.getResponseCode() == 206) {
                    rangeApplied = true;
                }
            } catch (Throwable ignored) {}
        }

        try (java.io.InputStream rawIn = conn.getInputStream();
             java.io.BufferedInputStream bufIn = new java.io.BufferedInputStream(rawIn, 65536)) {

            Bitstream bitstream = new Bitstream(bufIn);
            Decoder decoder = new Decoder();
            javax.sound.sampled.SourceDataLine line = null;

            try {
                Header header = null;
                int initialRetries = 0;
                while (header == null && initialRetries < 20 && !Thread.currentThread().isInterrupted() && !stopFlag.get()) {
                    try {
                        header = bitstream.readFrame();
                    } catch (Throwable t) {
                        initialRetries++;
                        try { bitstream.closeFrame(); } catch (Throwable ignored) {}
                    }
                }

                if (seekSeconds > 0 && header != null && !rangeApplied) {
                    double frameDuration = (header.ms_per_frame() > 0) ? (header.ms_per_frame() / 1000.0) : 0.026;
                    int framesToSkip = (int)(seekSeconds / frameDuration);
                    for (int i = 0; i < framesToSkip && header != null && !stopFlag.get(); i++) {
                        try { bitstream.closeFrame(); } catch (Throwable ignored) {}
                        try { header = bitstream.readFrame(); } catch (Throwable t) { header = null; }
                    }
                }

                if (header != null) {
                    long fileBytes = conn.getContentLengthLong();
                    double durationSec;
                    if (totalBytes > 0 && header.bitrate() > 0) {
                        durationSec = (totalBytes * 8.0) / header.bitrate();
                    } else if (fileBytes > 0 && header.bitrate() > 0) {
                        durationSec = (fileBytes * 8.0) / header.bitrate();
                    } else {
                        durationSec = AudioDurationHelper.estimateDurationSeconds(url.toString(), 1.0);
                    }
                    streamPositions.put(pos, seekSeconds);
                    streamLastUpdateTimes.put(pos, System.currentTimeMillis());
                    streamDurations.put(pos, durationSec);
                    net.neoforged.neoforge.network.PacketDistributor.sendToServer(new AudioDurationPacket(pos, durationSec));
                }

                boolean isHelmet = isHelmetAudio(pos);

                while (header != null && !Thread.currentThread().isInterrupted() && !stopFlag.get()) {
                    try {
                        SampleBuffer output = (SampleBuffer) decoder.decodeFrame(header, bitstream);
                        if (output != null) {
                            short[] pcm = output.getBuffer();
                            int len = output.getBufferLength();
                            int channels = output.getChannelCount();

                            int sampleFreq = output.getSampleFrequency();

                            if (line == null) {
                                javax.sound.sampled.AudioFormat format = new javax.sound.sampled.AudioFormat(
                                        (float) sampleFreq, 16, 2, true, false);
                                line = javax.sound.sampled.AudioSystem.getSourceDataLine(format);
                                try {
                                    line.open(format, 16384);
                                } catch (Throwable t) {
                                    line.open(format);
                                }
                                line.start();
                                activeLines.put(pos, line);
                            }

                            double currentPitch = Math.max(0.05, Math.min(3.0, streamPitches.getOrDefault(pos, 1.0)));
                            double baseVol = streamBaseVolumes.getOrDefault(pos, volume);
                            double effVol;
                            float effPan;

                            if (isHelmet) {
                                boolean onHead = isLocalPlayerWearingHelmetLinkedTo(pos);
                                effVol = onHead ? baseVol : 0.0;
                                effPan = 0.0f;
                            } else {
                                effVol = currentVolumes.getOrDefault(pos, baseVol);
                                effPan = currentPans.getOrDefault(pos, 0.0f);
                            }

                            float panL = effPan <= 0.0f ? 1.0f : Math.max(0.0f, 1.0f - effPan);
                            float panR = effPan >= 0.0f ? 1.0f : Math.max(0.0f, 1.0f + effPan);
                            float volL = (float)(effVol * panL);
                            float volR = (float)(effVol * panR);

                            if (channels == 2) {
                                int inFrames = len / 2;
                                if (Math.abs(currentPitch - 1.0) < 0.001) {
                                    byte[] bytes = new byte[inFrames * 4];
                                    for (int i = 0; i < inFrames; i++) {
                                        int inL = pcm[i * 2];
                                        int inR = pcm[i * 2 + 1];
                                        int sL = (int) (inL * volL);
                                        int sR = (int) (inR * volR);
                                        if (sL > 32767) sL = 32767; else if (sL < -32768) sL = -32768;
                                        if (sR > 32767) sR = 32767; else if (sR < -32768) sR = -32768;

                                        bytes[i * 4] = (byte) (sL & 0xFF);
                                        bytes[i * 4 + 1] = (byte) ((sL >> 8) & 0xFF);
                                        bytes[i * 4 + 2] = (byte) (sR & 0xFF);
                                        bytes[i * 4 + 3] = (byte) ((sR >> 8) & 0xFF);
                                    }
                                    line.write(bytes, 0, bytes.length);
                                } else {
                                    int outFrames = (int) (inFrames / currentPitch);
                                    if (outFrames > 0) {
                                        byte[] bytes = new byte[outFrames * 4];
                                        for (int i = 0; i < outFrames; i++) {
                                            double srcPos = i * currentPitch;
                                            int srcIdx = (int) srcPos;
                                            double frac = srcPos - srcIdx;

                                            int inL1 = (srcIdx < inFrames) ? pcm[srcIdx * 2] : 0;
                                            int inR1 = (srcIdx < inFrames) ? pcm[srcIdx * 2 + 1] : 0;
                                            int inL2 = (srcIdx + 1 < inFrames) ? pcm[(srcIdx + 1) * 2] : inL1;
                                            int inR2 = (srcIdx + 1 < inFrames) ? pcm[(srcIdx + 1) * 2 + 1] : inR1;

                                            int inL = (int) (inL1 + frac * (inL2 - inL1));
                                            int inR = (int) (inR1 + frac * (inR2 - inR1));

                                            int sL = (int) (inL * volL);
                                            int sR = (int) (inR * volR);
                                            if (sL > 32767) sL = 32767; else if (sL < -32768) sL = -32768;
                                            if (sR > 32767) sR = 32767; else if (sR < -32768) sR = -32768;

                                            bytes[i * 4] = (byte) (sL & 0xFF);
                                            bytes[i * 4 + 1] = (byte) ((sL >> 8) & 0xFF);
                                            bytes[i * 4 + 2] = (byte) (sR & 0xFF);
                                            bytes[i * 4 + 3] = (byte) ((sR >> 8) & 0xFF);
                                        }
                                        line.write(bytes, 0, bytes.length);
                                    }
                                }
                            } else {
                                int inFrames = len;
                                if (Math.abs(currentPitch - 1.0) < 0.001) {
                                    byte[] bytes = new byte[inFrames * 4];
                                    for (int i = 0; i < inFrames; i++) {
                                        int in = pcm[i];
                                        int sL = (int) (in * volL);
                                        int sR = (int) (in * volR);
                                        if (sL > 32767) sL = 32767; else if (sL < -32768) sL = -32768;
                                        if (sR > 32767) sR = 32767; else if (sR < -32768) sR = -32768;

                                        bytes[i * 4] = (byte) (sL & 0xFF);
                                        bytes[i * 4 + 1] = (byte) ((sL >> 8) & 0xFF);
                                        bytes[i * 4 + 2] = (byte) (sR & 0xFF);
                                        bytes[i * 4 + 3] = (byte) ((sR >> 8) & 0xFF);
                                    }
                                    line.write(bytes, 0, bytes.length);
                                } else {
                                    int outFrames = (int) (inFrames / currentPitch);
                                    if (outFrames > 0) {
                                        byte[] bytes = new byte[outFrames * 4];
                                        for (int i = 0; i < outFrames; i++) {
                                            double srcPos = i * currentPitch;
                                            int srcIdx = (int) srcPos;
                                            double frac = srcPos - srcIdx;

                                            int in1 = (srcIdx < inFrames) ? pcm[srcIdx] : 0;
                                            int in2 = (srcIdx + 1 < inFrames) ? pcm[srcIdx + 1] : in1;
                                            int in = (int) (in1 + frac * (in2 - in1));

                                            int sL = (int) (in * volL);
                                            int sR = (int) (in * volR);
                                            if (sL > 32767) sL = 32767; else if (sL < -32768) sL = -32768;
                                            if (sR > 32767) sR = 32767; else if (sR < -32768) sR = -32768;

                                            bytes[i * 4] = (byte) (sL & 0xFF);
                                            bytes[i * 4 + 1] = (byte) ((sL >> 8) & 0xFF);
                                            bytes[i * 4 + 2] = (byte) (sR & 0xFF);
                                            bytes[i * 4 + 3] = (byte) ((sR >> 8) & 0xFF);
                                        }
                                        line.write(bytes, 0, bytes.length);
                                    }
                                }
                            }
                        }
                    } catch (Throwable frameErr) {
                    }

                    try {
                        bitstream.closeFrame();
                    } catch (Throwable ignored) {}

                    header = null;
                    int frameRetries = 0;
                    while (header == null && frameRetries < 15 && !Thread.currentThread().isInterrupted() && !stopFlag.get()) {
                        try {
                            header = bitstream.readFrame();
                        } catch (Throwable t) {
                            frameRetries++;
                            try { bitstream.closeFrame(); } catch (Throwable ignored) {}
                        }
                    }
                    if (header == null) break;
                }

                if (!Thread.currentThread().isInterrupted() && !stopFlag.get()) {
                    activeStreamThreads.remove(pos, Thread.currentThread());
                    if (line != null) {
                        activeLines.remove(pos, line);
                        try { line.drain(); line.stop(); line.flush(); line.close(); } catch (Throwable ignored) {}
                    }
                    net.neoforged.neoforge.network.PacketDistributor.sendToServer(new AudioFinishedPacket(pos));
                }
            } finally {
                try { bitstream.close(); } catch (Throwable ignored) {}
                if (line != null) {
                    activeLines.remove(pos, line);
                    try { line.stop(); line.flush(); line.close(); } catch (Throwable ignored) {}
                }
            }
        }
    }

    private static int estimateDurationMs(String urlStr, double pitch) {
        String lower = urlStr.toLowerCase();
        int durationMs;
        if (lower.contains("music_disc") || lower.contains("record")) {
            durationMs = 180_000;
        } else if (lower.contains("music") || lower.contains("ambient")) {
            durationMs = 60_000;
        } else if (lower.contains("explode") || lower.contains("blast") || lower.contains("thunder")) {
            durationMs = 2_000;
        } else if (lower.contains("click") || lower.contains("button") || lower.contains("ui") || lower.contains("hit")) {
            durationMs = 500;
        } else {
            durationMs = 3_000;
        }
        if (pitch > 0.1) {
            durationMs = (int)(durationMs / pitch);
        }
        return durationMs;
    }

    private static class CustomSoundInstance extends net.minecraft.client.resources.sounds.AbstractTickableSoundInstance {
        private final BlockPos pos;
        private final String urlStr;
        private final boolean isHelmet;
        private volatile double customVolume;
        private volatile double customPitch;
        private double playbackPositionSeconds = 0.0;
        private long lastUpdateTime;
        private final int durationMs;
        private boolean done = false;

        public CustomSoundInstance(SoundEvent sound, SoundSource source, BlockPos pos, String urlStr, double volume, double pitch, boolean isHelmet) {
            super(sound, source, net.minecraft.util.RandomSource.create());
            this.pos = pos;
            this.urlStr = urlStr;
            this.customVolume = volume;
            this.customPitch = pitch;
            this.isHelmet = isHelmet;
            this.lastUpdateTime = System.currentTimeMillis();
            this.durationMs = (int) (AudioDurationHelper.estimateDurationSeconds(urlStr) * 1000.0);

            if (isHelmet) {
                this.x = 0;
                this.y = 0;
                this.z = 0;
                this.attenuation = net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE;
                this.relative = true;
                boolean onHead = isLocalPlayerWearingHelmetLinkedTo(pos);
                this.volume = (float) (volume * (onHead ? 1.0 : 0.0));
            } else {
                this.x = pos.getX() + 0.5;
                this.y = pos.getY() + 0.5;
                this.z = pos.getZ() + 0.5;
                this.attenuation = net.minecraft.client.resources.sounds.SoundInstance.Attenuation.LINEAR;
                this.relative = false;
                this.volume = (float) volume;
            }

            this.pitch = (float) pitch;
            this.looping = false;
            this.delay = 0;
        }

        public String getUrlStr() { return urlStr; }
        public int getDurationMs() { return durationMs; }

        public double getPlaybackPositionSeconds() {
            if (this.done) return this.durationMs / 1000.0;
            long now = System.currentTimeMillis();
            long deltaMs = Math.max(0, now - this.lastUpdateTime);
            return this.playbackPositionSeconds + (deltaMs / 1000.0) * Math.max(0.0, this.customPitch);
        }

        public void setVolume(double volume) {
            this.customVolume = volume;
            this.volume = (float) volume;
        }

        public void setPitch(double pitch) {
            this.customPitch = pitch;
            this.pitch = (float) pitch;
        }

        public void stopSound() { this.done = true; }

        @Override
        public boolean isStopped() { return this.done; }

        @Override
        public void tick() {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null) {
                this.done = true;
                return;
            }

            long now = System.currentTimeMillis();
            long deltaMs = Math.max(0, now - this.lastUpdateTime);
            this.lastUpdateTime = now;
            this.playbackPositionSeconds += (deltaMs / 1000.0) * Math.max(0.0, this.customPitch);

            if (this.playbackPositionSeconds * 1000.0 >= this.durationMs) {
                this.done = true;
                return;
            }

            if (this.isHelmet) {
                this.x = 0;
                this.y = 0;
                this.z = 0;
                this.relative = true;
                this.attenuation = net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE;
                boolean onHead = isLocalPlayerWearingHelmetLinkedTo(pos);
                double wearFactor = onHead ? 1.0 : 0.0;
                this.volume = (float) (this.customVolume * wearFactor);
                this.pitch = (float) this.customPitch;
                return;
            }

            boolean foundAudioModule = mc.level.getBlockState(pos).getBlock()
                    instanceof com.radiologistics.create.block.AudioModuleBlock;

            if (!foundAudioModule && com.radiologistics.create.compat.SableIntegrationHelper.isInSubLevel(mc.level, pos)) {
                foundAudioModule = true;
            }

            if (!foundAudioModule) {
                this.done = true;
                return;
            }

            this.volume = (float) this.customVolume;
            net.minecraft.util.RandomSource rnd = mc.level.getRandom();
            if (rnd.nextInt(5) == 0) {
                double px = pos.getX() + 0.5 + (rnd.nextDouble() - 0.5) * 0.4;
                double py = pos.getY() + 0.5 + (rnd.nextDouble() - 0.5) * 0.4;
                double pz = pos.getZ() + 0.5 + (rnd.nextDouble() - 0.5) * 0.4;
                mc.level.addParticle(net.minecraft.core.particles.ParticleTypes.NOTE, px, py, pz, rnd.nextDouble(), 0.0, 0.0);
            }

            this.pitch = (float) this.customPitch;
        }
    }

    private static String resolveCobaltUrl(String originalUrl) {
        String[] instances = {
            "https://nuko-c.meowing.de/",
            "https://api.cobalt.blackcat.sweeux.org/",
            "https://cobalt.alpha.wolfy.love/",
            "https://cobalt.omega.wolfy.love/",
            "https://api.qwkuns.me/",
            "https://grapefruit.clxxped.lol/"
        };

        for (String instanceUrl : instances) {
            try {
                java.net.URL url = new java.net.URL(instanceUrl);
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Accept", "application/json");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");
                conn.setDoOutput(true);
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(8000);

                com.google.gson.JsonObject requestJson = new com.google.gson.JsonObject();
                requestJson.addProperty("url", originalUrl);
                requestJson.addProperty("downloadMode", "audio");
                requestJson.addProperty("audioFormat", "mp3");

                try (java.io.OutputStream os = conn.getOutputStream()) {
                    byte[] input = requestJson.toString().getBytes("utf-8");
                    os.write(input, 0, input.length);
                }

                int code = conn.getResponseCode();
                if (code == 200) {
                    try (java.io.InputStreamReader reader = new java.io.InputStreamReader(conn.getInputStream(), "utf-8")) {
                        com.google.gson.JsonObject responseJson = com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
                        if (responseJson.has("url")) {
                            return responseJson.get("url").getAsString();
                        }
                    }
                } else {
                    Radiologistics.LOGGER.debug("[AudioModule] Cobalt instance '{}' returned HTTP response code {}", instanceUrl, code);
                }
            } catch (Throwable t) {
                Radiologistics.LOGGER.debug("[AudioModule] Failed to resolve URL via Cobalt instance '{}': {}", instanceUrl, t.getMessage());
            }
        }
        return null;
    }
}
