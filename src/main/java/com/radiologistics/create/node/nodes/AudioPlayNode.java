package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.network.PlayAudioModulePacket;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class AudioPlayNode extends AlgoNode {
    public static class PlayingSoundState {
        private final String url;
        private volatile double volume;
        private volatile double pitch;
        private final long startTick;
        private volatile long lastTick;
        private volatile double currentPositionSeconds;
        private final Set<UUID> sentPlayers = ConcurrentHashMap.newKeySet();
        private boolean finished = false;

        public PlayingSoundState(String url, double volume, double pitch, long startTick) {
            this.url = url;
            this.volume = volume;
            this.pitch = pitch;
            this.startTick = startTick;
            this.lastTick = startTick;
            this.currentPositionSeconds = 0.0;
        }

        public String url() { return url; }
        public double volume() { return volume; }
        public double pitch() { return pitch; }
        public long startTick() { return startTick; }
        public Set<UUID> getSentPlayers() { return sentPlayers; }
        public boolean isFinished() { return finished; }
        public void setFinished(boolean finished) { this.finished = finished; }

        public void update(double volume, double pitch, long currentTick) {
            this.volume = volume;
            if (currentTick > this.lastTick && !this.finished) {
                long deltaTicks = currentTick - this.lastTick;
                this.currentPositionSeconds += (deltaTicks / 20.0) * Math.max(0.0, this.pitch);
            }
            this.lastTick = currentTick;
            this.pitch = pitch;
        }

        public double getPositionSeconds(long currentTick) {
            if (this.finished) return this.currentPositionSeconds;
            long deltaTicks = Math.max(0, currentTick - this.lastTick);
            return this.currentPositionSeconds + (deltaTicks / 20.0) * Math.max(0.0, this.pitch);
        }
    }
    public static final Map<BlockPos, PlayingSoundState> activeSounds = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Long> lastParticleTicks = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Long> finishedTicks = new ConcurrentHashMap<>();

    public static void stopPlaying(BlockPos pos) {
        stopPlaying(pos, null);
    }

    public static void stopPlaying(BlockPos pos, net.minecraft.world.level.Level level) {
        PlayingSoundState state = activeSounds.remove(pos);
        lastParticleTicks.remove(pos);
        if (state == null) {
            return;
        }
        if (level != null && level.getServer() != null) {
            net.minecraft.world.level.Level parentLevel = com.radiologistics.create.compat.SableIntegrationHelper.getParentLevel(level);
            for (UUID uuid : state.getSentPlayers()) {
                net.minecraft.server.level.ServerPlayer sp = parentLevel.getServer().getPlayerList().getPlayer(uuid);
                if (sp != null) {
                    PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(pos, false, "url", "", 1.0, 1.0, 0.0));
                    PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(pos, false, "tts", "", 1.0, 1.0, 0.0));
                }
            }
        }
    }

    static boolean loops(Object value) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value instanceof Number n) {
            return n.doubleValue() != 0.0;
        }
        if (value == null) {
            return true;
        }
        String text = String.valueOf(value).trim().toLowerCase(java.util.Locale.ROOT);
        return !(text.equals("false") || text.equals("0") || text.equals("0.0"));
    }

    public static void recordFinished(BlockPos pos, long gameTime) {
        finishedTicks.put(pos, gameTime);
        PlayingSoundState current = activeSounds.get(pos);
        if (current != null) {
            current.setFinished(true);
        }
    }

    public AudioPlayNode(String id, double x, double y) {
        super(id, x, y);
    }

    @Override
    public String getType() {
        return "audio_play";
    }

    @Override
    public List<String> getInputPorts() {
        return List.of("event", "stream", "loop");
    }

    @Override
    public List<String> getOutputPorts() {
        return List.of("current_time", "end_time");
    }

    @Override
    public CompoundTag saveProperties() {
        return new CompoundTag();
    }

    @Override
    public void loadProperties(CompoundTag tag) {
    }

    @Override
    public Object evaluate(String outputPort, Map<String, Object> inputValues, EvaluationContext context) {
        if (context.getLevel() == null || context.getComputer() == null || com.radiologistics.create.Radiologistics.isServerStopping) {
            return 0.0;
        }

        BlockPos targetPos = context.getComputer().getModulePos("audio");
        if (targetPos == null) {
            targetPos = context.getComputer().getBlockPos();
        }

        long currentTick = context.getLevel().getGameTime();
        boolean isFinishedEvent = false;
        Long finishedTick = finishedTicks.get(targetPos);
        if (finishedTick != null) {
            if (currentTick <= finishedTick + 1) {
                isFinishedEvent = true;
            }
            if (currentTick > finishedTick + 1) {
                finishedTicks.remove(targetPos);
            }
        }

        String normPort = outputPort != null ? outputPort.trim().toLowerCase(java.util.Locale.ROOT).replace(" ", "_") : "";

        if (!normPort.isEmpty()) {
            if (context.getLevel().isClientSide()) {
                double clientTime = com.radiologistics.create.item.ClientHelper.getPlaybackTime(targetPos);
                double clientDuration = com.radiologistics.create.item.ClientHelper.getPlaybackDuration(targetPos);
                if (clientDuration <= 0.0) {
                    Object streamVal = inputValues.get("stream");
                    String streamStr = streamVal != null ? String.valueOf(streamVal).trim() : "";
                    if (!streamStr.isEmpty()) {
                        String type = "sound";
                        String url = streamStr;
                        double pitch = 1.0;
                        if (streamStr.startsWith("{")) {
                            try {
                                com.google.gson.JsonObject obj = com.google.gson.JsonParser.parseString(streamStr).getAsJsonObject();
                                if (obj.has("audio_type")) type = obj.get("audio_type").getAsString();
                                if ("sound".equals(type) && obj.has("url")) url = obj.get("url").getAsString();
                                if (obj.has("pitch")) pitch = Math.max(0.05, Math.min(3.0, obj.get("pitch").getAsDouble()));
                            } catch (Exception ignored) {}
                        }
                        clientDuration = com.radiologistics.create.network.AudioDurationHelper.getDuration(targetPos, url, type, "", pitch);
                    }
                }

                if (normPort.contains("current") || normPort.equals("time")) {
                    return clientTime;
                }
                if (normPort.contains("end") || normPort.equals("duration") || normPort.contains("total") || normPort.equals("length")) {
                    return clientDuration;
                }
                if (normPort.contains("finish") || normPort.contains("event")) {
                    return isFinishedEvent;
                }
                if (normPort.contains("playing") || normPort.contains("play")) {
                    return clientTime > 0.0;
                }
                return 0.0;
            }

            double currentTime = 0.0;
            double endTime = 0.0;
            boolean isPlaying = false;
            PlayingSoundState currentSound = activeSounds.get(targetPos);
            if (currentSound != null) {
                endTime = com.radiologistics.create.network.AudioDurationHelper.getDuration(targetPos, currentSound.url(), "sound", "", 1.0);
                if (!currentSound.isFinished()) {
                    currentTime = currentSound.getPositionSeconds(currentTick);
                    if (endTime > 0 && currentTime > endTime) {
                        currentTime = endTime;
                    }
                    isPlaying = true;
                } else {
                    currentTime = endTime;
                }
            } else {
                Object streamVal = inputValues.get("stream");
                String streamStr = streamVal != null ? String.valueOf(streamVal).trim() : "";
                if (!streamStr.isEmpty()) {
                    String type = "sound";
                    String url = streamStr;
                    if (streamStr.startsWith("{")) {
                        try {
                            com.google.gson.JsonObject obj = com.google.gson.JsonParser.parseString(streamStr).getAsJsonObject();
                            if (obj.has("audio_type")) type = obj.get("audio_type").getAsString();
                            if ("sound".equals(type) && obj.has("url")) url = obj.get("url").getAsString();
                        } catch (Exception ignored) {}
                    }
                    endTime = com.radiologistics.create.network.AudioDurationHelper.getDuration(targetPos, url, type, "", 1.0);
                }
            }

            if (normPort.contains("current") || normPort.equals("time")) {
                return currentTime;
            }
            if (normPort.contains("end") || normPort.equals("duration") || normPort.contains("total") || normPort.equals("length")) {
                return endTime;
            }
            if (normPort.contains("finish") || normPort.contains("event")) {
                return isFinishedEvent;
            }
            if (normPort.contains("playing") || normPort.contains("play")) {
                return isPlaying;
            }
            return 0.0;
        }

        if (context.getLevel().isClientSide()) {
            return 0.0;
        }

        Object streamVal = inputValues.get("stream");
        String streamStr = streamVal != null ? String.valueOf(streamVal).trim() : "";

        boolean isEventConnected = false;
        if (context.getComputer() != null && context.getComputer().getGraph() != null) {
            for (com.radiologistics.create.node.NodeGraph.NodeLink link : context.getComputer().getGraph().getLinks()) {
                if (link.toNode().equals(getId()) && link.toPort().equals("event")) {
                    isEventConnected = true;
                    break;
                }
            }
        }

        boolean currentEvent = false;
        if (!isEventConnected) {
            currentEvent = true;
        } else {
            Object eventVal = inputValues.get("event");
            if (eventVal instanceof Boolean b) {
                currentEvent = b;
            } else if (eventVal instanceof Number num) {
                currentEvent = num.doubleValue() != 0.0;
            } else if (eventVal != null) {
                String str = String.valueOf(eventVal).trim().toLowerCase(java.util.Locale.ROOT);
                currentEvent = str.equals("true") || str.equals("1") || str.equals("1.0");
            }
        }

        if (currentEvent && !streamStr.isEmpty()) {
            try {
                String type = "sound";
                String url = streamStr;
                double volume = 1.0;
                double pitch = 1.0;
                String text = "";
                String language = "en";
                UUID playerUUID = null;

                if (streamStr.startsWith("{")) {
                    com.google.gson.JsonObject obj = com.google.gson.JsonParser.parseString(streamStr).getAsJsonObject();
                    if (obj.has("audio_type")) {
                        type = obj.get("audio_type").getAsString();
                    }
                    if ("sound".equals(type)) {
                        url = obj.has("url") ? obj.get("url").getAsString() : streamStr;
                    } else if ("tts".equals(type)) {
                        text = obj.has("text") ? obj.get("text").getAsString() : "";
                        language = obj.has("language") ? obj.get("language").getAsString() : "en";
                    } else if ("voice".equals(type)) {
                        if (obj.has("player_uuid")) {
                            playerUUID = UUID.fromString(obj.get("player_uuid").getAsString());
                        }
                    }
                    if (obj.has("volume")) volume = Math.max(0.0, Math.min(10.0, obj.get("volume").getAsDouble()));
                    if (obj.has("pitch")) pitch = Math.max(0.05, Math.min(3.0, obj.get("pitch").getAsDouble()));
                }

                if ("sound".equals(type) || "url".equals(type)) {
                    PlayingSoundState current = activeSounds.get(targetPos);
                    boolean isSameUrl = current != null && url.equals(current.url());

                    if (!isSameUrl) {
                        if (current != null) {
                            net.minecraft.world.level.Level level = context.getLevel();
                            net.minecraft.world.level.Level parentLevel = com.radiologistics.create.compat.SableIntegrationHelper.getParentLevel(level);
                            for (UUID uuid : current.getSentPlayers()) {
                                net.minecraft.server.level.ServerPlayer sp = parentLevel.getServer().getPlayerList().getPlayer(uuid);
                                if (sp != null) {
                                    PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(targetPos, false, "url", "", 1.0, 1.0, 0.0));
                                    PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(targetPos, false, "tts", "", 1.0, 1.0, 0.0));
                                }
                            }
                        }
                        current = new PlayingSoundState(url, volume, pitch, currentTick);
                        activeSounds.put(targetPos, current);
                    } else if (current.isFinished() && loops(inputValues.get("loop"))) {
                        Long finishTick = finishedTicks.get(targetPos);
                        if (finishTick == null || currentTick > finishTick + 1) {
                            current = new PlayingSoundState(url, volume, pitch, currentTick);
                            activeSounds.put(targetPos, current);
                            current.getSentPlayers().clear();
                        }
                    } else {
                        boolean pitchOrVolChanged = Math.abs(volume - current.volume()) >= 0.01 || Math.abs(pitch - current.pitch()) >= 0.01;
                        current.update(volume, pitch, currentTick);
                        if (pitchOrVolChanged) {
                            double seek = current.getPositionSeconds(currentTick);
                            net.minecraft.world.level.Level level = context.getLevel();
                            net.minecraft.world.level.Level parentLevel = com.radiologistics.create.compat.SableIntegrationHelper.getParentLevel(level);
                            for (UUID uuid : current.getSentPlayers()) {
                                net.minecraft.server.level.ServerPlayer sp = parentLevel.getServer().getPlayerList().getPlayer(uuid);
                                if (sp != null) {
                                    PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(targetPos, true, "url", url, volume, pitch, seek));
                                }
                            }
                        }
                    }

                    if (!current.isFinished()) {
                        double seekSeconds = current.getPositionSeconds(currentTick);

                        net.minecraft.world.level.Level level = context.getLevel();
                        net.minecraft.world.level.Level parentLevel = com.radiologistics.create.compat.SableIntegrationHelper.getParentLevel(level);

                        Vec3 center = new Vec3(targetPos.getX() + 0.5, targetPos.getY() + 0.5, targetPos.getZ() + 0.5);
                        center = com.radiologistics.create.compat.SableIntegrationHelper.projectOutOfSubLevel(level, center);

                        double r = 24.0;
                        Set<UUID> currentInVolumeRange = new HashSet<>();
                        for (Player player : parentLevel.players()) {
                            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                                if (serverPlayer.distanceToSqr(center) <= r * r) {
                                    UUID uuid = serverPlayer.getUUID();
                                    currentInVolumeRange.add(uuid);
                                    if (!current.getSentPlayers().contains(uuid)) {
                                        current.getSentPlayers().add(uuid);
                                        PacketDistributor.sendToPlayer(serverPlayer, new PlayAudioModulePacket(targetPos, true, "url", url, volume, pitch, seekSeconds));
                                    }
                                }
                            }
                        }

                        Set<UUID> exitedPlayers = new HashSet<>(current.getSentPlayers());
                        exitedPlayers.removeAll(currentInVolumeRange);
                        for (UUID uuid : exitedPlayers) {
                            net.minecraft.server.level.ServerPlayer player = parentLevel.getServer().getPlayerList().getPlayer(uuid);
                            if (player != null) {
                                PacketDistributor.sendToPlayer(player, new PlayAudioModulePacket(targetPos, false, "url", "", 1.0, 1.0, 0.0));
                            }
                        }

                        current.getSentPlayers().retainAll(currentInVolumeRange);

                        long currentTickForParticle = context.getLevel().getGameTime();
                        Long lastPt = lastParticleTicks.get(targetPos);
                        if (lastPt == null || currentTickForParticle - lastPt >= 4) {
                            lastParticleTicks.put(targetPos, currentTickForParticle);
                            net.minecraft.world.level.Level particleLevel = com.radiologistics.create.compat.SableIntegrationHelper.getParentLevel(context.getLevel());
                            if (particleLevel instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                                java.util.Random rand = new java.util.Random();
                                for (int i = 0; i < 3; i++) {
                                    double px = targetPos.getX() + 0.5 + (rand.nextDouble() - 0.5) * 0.7;
                                    double py = targetPos.getY() + 0.3;
                                    double pz = targetPos.getZ() + 0.5 + (rand.nextDouble() - 0.5) * 0.7;
                                    serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.NOTE,
                                            px, py, pz, 0, rand.nextDouble(), 0.0, 0.0, 1.0);
                                }
                            }
                        }
                    }
                } else if ("tts".equals(type)) {
                    if (!text.isEmpty()) {
                        String ttsKey = "tts:" + text + ":" + language;
                        PlayingSoundState current = activeSounds.get(targetPos);
                        boolean isSame = current != null && ttsKey.equals(current.url()) && Math.abs(volume - current.volume()) < 0.001 && Math.abs(pitch - current.pitch()) < 0.001;

                        if (!isSame) {
                            if (current != null) {
                                net.minecraft.world.level.Level level = context.getLevel();
                                net.minecraft.world.level.Level parentLevel = com.radiologistics.create.compat.SableIntegrationHelper.getParentLevel(level);
                                for (UUID uuid : current.getSentPlayers()) {
                                    net.minecraft.server.level.ServerPlayer sp = parentLevel.getServer().getPlayerList().getPlayer(uuid);
                                    if (sp != null) {
                                        PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(targetPos, false, "url", "", 1.0, 1.0, 0.0));
                                        PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(targetPos, false, "tts", "", 1.0, 1.0, 0.0));
                                    }
                                }
                            }
                            current = new PlayingSoundState(ttsKey, volume, pitch, context.getLevel().getGameTime());
                            activeSounds.put(targetPos, current);
                        } else if (current.isFinished() && loops(inputValues.get("loop"))) {
                            Long finishTick = finishedTicks.get(targetPos);
                            if (finishTick == null || currentTick > finishTick + 1) {
                                current = new PlayingSoundState(ttsKey, volume, pitch, context.getLevel().getGameTime());
                                activeSounds.put(targetPos, current);
                                current.getSentPlayers().clear();
                            }
                        }

                        if (!current.isFinished()) {
                            net.minecraft.world.level.Level level = context.getLevel();
                            net.minecraft.world.level.Level parentLevel = com.radiologistics.create.compat.SableIntegrationHelper.getParentLevel(level);

                            Vec3 center = new Vec3(targetPos.getX() + 0.5, targetPos.getY() + 0.5, targetPos.getZ() + 0.5);
                            center = com.radiologistics.create.compat.SableIntegrationHelper.projectOutOfSubLevel(level, center);

                            String packetData = language + "|" + text;
                            double r = 24.0;
                            Set<UUID> currentInVolumeRange = new HashSet<>();
                            for (Player player : parentLevel.players()) {
                                if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                                    if (serverPlayer.distanceToSqr(center) <= r * r) {
                                        UUID uuid = serverPlayer.getUUID();
                                        currentInVolumeRange.add(uuid);
                                        if (!current.getSentPlayers().contains(uuid)) {
                                            current.getSentPlayers().add(uuid);
                                            PacketDistributor.sendToPlayer(serverPlayer,
                                                new PlayAudioModulePacket(targetPos, true, "tts", packetData, volume, pitch, 0.0));
                                        }
                                    }
                                }
                            }

                            Set<UUID> exitedPlayers = new HashSet<>(current.getSentPlayers());
                            exitedPlayers.removeAll(currentInVolumeRange);
                            for (UUID uuid : exitedPlayers) {
                                net.minecraft.server.level.ServerPlayer player = parentLevel.getServer().getPlayerList().getPlayer(uuid);
                                if (player != null) {
                                    PacketDistributor.sendToPlayer(player, new PlayAudioModulePacket(targetPos, false, "tts", "", 1.0, 1.0, 0.0));
                                }
                            }

                            current.getSentPlayers().retainAll(currentInVolumeRange);

                            long currentTickForParticle = context.getLevel().getGameTime();
                            Long lastPt = lastParticleTicks.get(targetPos);
                            if (lastPt == null || currentTickForParticle - lastPt >= 4) {
                                lastParticleTicks.put(targetPos, currentTickForParticle);
                                net.minecraft.world.level.Level particleLevel = com.radiologistics.create.compat.SableIntegrationHelper.getParentLevel(context.getLevel());
                                if (particleLevel instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                                    java.util.Random rand = new java.util.Random();
                                    for (int i = 0; i < 3; i++) {
                                        double px = targetPos.getX() + 0.5 + (rand.nextDouble() - 0.5) * 0.7;
                                        double py = targetPos.getY() + 0.3;
                                        double pz = targetPos.getZ() + 0.5 + (rand.nextDouble() - 0.5) * 0.7;
                                        serverLevel.sendParticles(net.minecraft.core.particles.ParticleTypes.NOTE,
                                                px, py, pz, 0, rand.nextDouble(), 0.0, 0.0, 1.0);
                                    }
                                }
                            }
                        }
                    }
                } else if ("voice".equals(type) && playerUUID != null) {
                    if (net.neoforged.fml.ModList.get().isLoaded("voicechat")) {
                        com.radiologistics.create.compat.VoiceChatPluginImpl.addOrUpdateRelay(
                            playerUUID, targetPos, context.getLevel().dimension(), 24, currentTick
                        );
                    }
                }
            } catch (Exception ignored) {}
        } else {
            PlayingSoundState state = activeSounds.remove(targetPos);
            lastParticleTicks.remove(targetPos);

            if (state != null) {
                net.minecraft.world.level.Level level = context.getLevel();
                net.minecraft.world.level.Level parentLevel = com.radiologistics.create.compat.SableIntegrationHelper.getParentLevel(level);

                for (UUID uuid : state.getSentPlayers()) {
                    net.minecraft.server.level.ServerPlayer serverPlayer = parentLevel.getServer().getPlayerList().getPlayer(uuid);
                    if (serverPlayer != null) {
                        PacketDistributor.sendToPlayer(serverPlayer, new PlayAudioModulePacket(targetPos, false, "url", "", 1.0, 1.0, 0.0));
                        PacketDistributor.sendToPlayer(serverPlayer, new PlayAudioModulePacket(targetPos, false, "tts", "", 1.0, 1.0, 0.0));
                    }
                }
            }
        }

        return 0.0;
    }
}
