package com.radiologistics.create.node.nodes;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.EvaluationContext;
import com.radiologistics.create.item.PilotHelmetItem;
import com.radiologistics.create.network.PlayAudioModulePacket;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class HelmetAudiosetNode extends AlgoNode {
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
    private static final Map<BlockPos, Long> finishedTicks = new ConcurrentHashMap<>();

    public static void stopPlaying(BlockPos pos) {
        stopPlaying(pos, null);
    }

    public static void stopPlaying(BlockPos computerPos, net.minecraft.world.level.Level level) {
        PlayingSoundState state = activeSounds.remove(computerPos);
        if (state == null) {
            return;
        }
        if (level != null && level.getServer() != null) {
            for (UUID uuid : state.getSentPlayers()) {
                net.minecraft.server.level.ServerPlayer sp = level.getServer().getPlayerList().getPlayer(uuid);
                if (sp != null) {
                    PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(computerPos, false, "helmet_url", "", 1.0, 1.0, 0.0));
                    PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(computerPos, false, "helmet_tts", "", 1.0, 1.0, 0.0));
                }
            }
        }
    }

    public static void recordFinished(BlockPos pos, long gameTime) {
        finishedTicks.put(pos, gameTime);
        PlayingSoundState current = activeSounds.get(pos);
        if (current != null) {
            current.setFinished(true);
        }
    }

    public HelmetAudiosetNode(String id, double x, double y) {
        super(id, x, y);
    }

    @Override
    public String getType() { return "helmet_audioset"; }

    @Override
    public List<String> getInputPorts() { return List.of("event", "stream", "loop"); }

    @Override
    public List<String> getOutputPorts() { return List.of("current_time", "end_time"); }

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

        BlockPos computerPos = context.getComputer().getBlockPos();

        long currentTick = context.getLevel().getGameTime();
        boolean isFinishedEvent = false;
        Long finishedTick = finishedTicks.get(computerPos);
        if (finishedTick != null) {
            if (currentTick <= finishedTick + 1) {
                isFinishedEvent = true;
            }
            if (currentTick > finishedTick + 1) {
                finishedTicks.remove(computerPos);
            }
        }

        String normPort = outputPort != null ? outputPort.trim().toLowerCase(java.util.Locale.ROOT).replace(" ", "_") : "";

        if (!normPort.isEmpty()) {
            if (context.getLevel().isClientSide()) {
                double clientTime = com.radiologistics.create.item.ClientHelper.getPlaybackTime(computerPos);
                double clientDuration = com.radiologistics.create.item.ClientHelper.getPlaybackDuration(computerPos);
                if (clientDuration <= 0.0) {
                    Object streamVal = inputValues.get("stream");
                    String streamStr = (streamVal != null) ? String.valueOf(streamVal).trim() : "";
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
                        clientDuration = com.radiologistics.create.network.AudioDurationHelper.getDuration(computerPos, url, type, "", pitch);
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
            PlayingSoundState currentSound = activeSounds.get(computerPos);
            if (currentSound != null) {
                endTime = com.radiologistics.create.network.AudioDurationHelper.getDuration(computerPos, currentSound.url(), "sound", "", 1.0);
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
                String streamStr = (streamVal != null) ? String.valueOf(streamVal).trim() : "";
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
                    endTime = com.radiologistics.create.network.AudioDurationHelper.getDuration(computerPos, url, type, "", 1.0);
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
        String streamStr = (streamVal != null) ? String.valueOf(streamVal).trim() : "";

        boolean isEventConnected = false;
        if (context.getComputer().getGraph() != null) {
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

        Player wearer = getLinkedWearer(context.getLevel(), computerPos);

        if (currentEvent && !streamStr.isEmpty() && wearer instanceof ServerPlayer sp) {
            UUID uuid = sp.getUUID();
            try {
                String type = "url";
                String url = streamStr;
                double volume = 1.0;
                double pitch = 1.0;
                String language = "en";
                String text = "";

                if (streamStr.startsWith("{")) {
                    JsonObject obj = JsonParser.parseString(streamStr).getAsJsonObject();
                    if (obj.has("audio_type")) {
                        type = obj.get("audio_type").getAsString();
                    }
                    if ("sound".equals(type)) {
                        url = obj.has("url") ? obj.get("url").getAsString() : streamStr;
                    } else if ("tts".equals(type)) {
                        text = obj.has("text") ? obj.get("text").getAsString() : "";
                        language = obj.has("language") ? obj.get("language").getAsString() : "en";
                    }
                    if (obj.has("volume")) volume = Math.max(0.0, Math.min(10.0, obj.get("volume").getAsDouble()));
                    if (obj.has("pitch")) pitch = Math.max(0.05, Math.min(3.0, obj.get("pitch").getAsDouble()));
                }

                if ("sound".equals(type) || "url".equals(type)) {
                    PlayingSoundState current = activeSounds.get(computerPos);
                    boolean isSameUrl = current != null && url.equals(current.url());

                    if (!isSameUrl) {
                        if (current != null) {
                            PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(computerPos, false, "helmet_url", "", 1.0, 1.0, 0.0));
                            PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(computerPos, false, "helmet_tts", "", 1.0, 1.0, 0.0));
                        }
                        current = new PlayingSoundState(url, volume, pitch, currentTick);
                        activeSounds.put(computerPos, current);
                    } else if (current.isFinished() && AudioPlayNode.loops(inputValues.get("loop"))) {
                        Long finishTick = finishedTicks.get(computerPos);
                        if (finishTick == null || currentTick > finishTick + 1) {
                            current = new PlayingSoundState(url, volume, pitch, currentTick);
                            activeSounds.put(computerPos, current);
                            current.getSentPlayers().clear();
                        }
                    } else {
                        boolean pitchOrVolChanged = Math.abs(volume - current.volume()) >= 0.01 || Math.abs(pitch - current.pitch()) >= 0.01;
                        current.update(volume, pitch, currentTick);
                        if (pitchOrVolChanged) {
                            double seek = current.getPositionSeconds(currentTick);
                            PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(computerPos, true, "helmet_url", url, volume, pitch, seek));
                        }
                    }

                    if (!current.isFinished()) {
                        double seekSeconds = current.getPositionSeconds(currentTick);

                        if (!current.getSentPlayers().contains(uuid)) {
                            current.getSentPlayers().clear();
                            current.getSentPlayers().add(uuid);
                            PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(computerPos, true, "helmet_url", url, volume, pitch, seekSeconds));
                        }
                    }
                } else if ("tts".equals(type)) {
                    if (!text.isEmpty()) {
                        String ttsKey = "tts:" + text + ":" + language;
                        PlayingSoundState current = activeSounds.get(computerPos);
                        boolean isSame = current != null && ttsKey.equals(current.url()) && Math.abs(volume - current.volume()) < 0.001 && Math.abs(pitch - current.pitch()) < 0.001;

                        if (!isSame) {
                            if (current != null) {
                                PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(computerPos, false, "helmet_url", "", 1.0, 1.0, 0.0));
                                PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(computerPos, false, "helmet_tts", "", 1.0, 1.0, 0.0));
                            }
                            current = new PlayingSoundState(ttsKey, volume, pitch, context.getLevel().getGameTime());
                            activeSounds.put(computerPos, current);
                        } else if (current.isFinished() && AudioPlayNode.loops(inputValues.get("loop"))) {
                            Long finishTick = finishedTicks.get(computerPos);
                            if (finishTick == null || currentTick > finishTick + 1) {
                                current = new PlayingSoundState(ttsKey, volume, pitch, context.getLevel().getGameTime());
                                activeSounds.put(computerPos, current);
                                current.getSentPlayers().clear();
                            }
                        }

                        if (!current.isFinished()) {
                            if (!current.getSentPlayers().contains(uuid)) {
                                current.getSentPlayers().clear();
                                current.getSentPlayers().add(uuid);
                                String packetData = language + "|" + text;
                                PacketDistributor.sendToPlayer(sp, new PlayAudioModulePacket(computerPos, true, "helmet_tts", packetData, volume, pitch, 0.0));
                            }
                        }
                    }
                } else if ("voice".equals(type)) {
                    if (streamStr.startsWith("{")) {
                        JsonObject obj = JsonParser.parseString(streamStr).getAsJsonObject();
                        if (obj.has("player_uuid")) {
                            String playerUuidStr = obj.get("player_uuid").getAsString();
                            UUID playerUUID = UUID.fromString(playerUuidStr);
                            if (net.neoforged.fml.ModList.get().isLoaded("voicechat")) {
                                com.radiologistics.create.compat.VoiceChatPluginImpl.addOrUpdateRelay(
                                    playerUUID, computerPos, context.getLevel().dimension(), 24, currentTick
                                );
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
        } else if (!currentEvent || streamStr.isEmpty()) {
            PlayingSoundState state = activeSounds.remove(computerPos);
            if (state != null) {
                if (context.getLevel().getServer() != null) {
                    for (UUID uuid : state.getSentPlayers()) {
                        ServerPlayer serverPlayer = context.getLevel().getServer().getPlayerList().getPlayer(uuid);
                        if (serverPlayer != null) {
                            PacketDistributor.sendToPlayer(serverPlayer, new PlayAudioModulePacket(computerPos, false, "helmet_url", "", 1.0, 1.0, 0.0));
                            PacketDistributor.sendToPlayer(serverPlayer, new PlayAudioModulePacket(computerPos, false, "helmet_tts", "", 1.0, 1.0, 0.0));
                        }
                    }
                }
            }
        }

        return 0.0;
    }

    private Player getLinkedWearer(net.minecraft.world.level.Level level, BlockPos computerPos) {
        if (level == null || computerPos == null) return null;
        net.minecraft.server.MinecraftServer server = level.getServer();
        if (server != null) {
            for (net.minecraft.server.level.ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (isPlayerLinked(p, computerPos)) {
                    return p;
                }
            }
        }
        return null;
    }

    private boolean isHelmetOnHead(Player p, BlockPos computerPos) {
        if (p == null || computerPos == null) return false;
        ItemStack head = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
        if (head.isEmpty() || !(head.getItem() instanceof PilotHelmetItem)) return false;
        return isHelmetLinkedTo(head, computerPos);
    }

    private boolean isPlayerLinked(Player p, BlockPos computerPos) {
        if (p == null || computerPos == null) return false;
        ItemStack head = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
        return isHelmetLinkedTo(head, computerPos);
    }

    private boolean isHelmetLinkedTo(ItemStack stack, BlockPos computerPos) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof PilotHelmetItem)) return false;
        net.minecraft.world.item.component.CustomData customData = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag tag = customData.copyTag();
            if (tag.contains("LinkedComputer")) {
                return BlockPos.of(tag.getLong("LinkedComputer")).equals(computerPos);
            }
        }
        return false;
    }
}
