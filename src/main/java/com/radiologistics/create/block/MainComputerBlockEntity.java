package com.radiologistics.create.block;

import com.radiologistics.create.registry.ModBlockEntities;
import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.NodeGraph;
import com.radiologistics.create.node.nodes.*;
import com.radiologistics.create.radio.RadioNetworkManager;
import com.radiologistics.create.item.PilotHelmetItem;
import com.radiologistics.create.network.SyncHelmetGizmosPacket;
import net.neoforged.neoforge.network.PacketDistributor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

public class MainComputerBlockEntity extends BlockEntity {
    private net.minecraft.world.item.ItemStack cassette = net.minecraft.world.item.ItemStack.EMPTY;
    private final List<Object> trackedTvMocks = new ArrayList<>();
    private final NodeGraph graph = new NodeGraph();
    private final Map<Direction, Integer> redstoneOutputs = new EnumMap<>(Direction.class);
    private final Set<String> registeredChannels = new HashSet<>();
    private final Map<String, BlockPos> linkedModules = new HashMap<>();
    private final Map<BlockPos, com.radiologistics.create.link.ModuleLink> physicalLinks = new HashMap<>();
    private final Map<BlockPos, Long> linkActivity = new java.util.concurrent.ConcurrentHashMap<>();
    public static final Set<MainComputerBlockEntity> CLIENT_COMPUTERS = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private final Map<String, VirtualLinkable> activeLinkables = new HashMap<>();
    private boolean isEvaluating = false;

    private double cachedTargetX = 0.0;
    private double cachedTargetY = 0.0;
    private double cachedTargetZ = 0.0;
    private String cachedTargetName = "";
    private int cachedTracksCount = 0;
    private final List<com.radiologistics.create.compat.RadarIntegration.TargetInfo> cachedTargets = new ArrayList<>();
    public List<com.radiologistics.create.compat.RadarIntegration.TargetInfo> getCachedTargets() { return cachedTargets; }
    private int jammedMaxChannel = 0;
    private final List<int[]> activeJammedRanges = new ArrayList<>();
    private String displayLinkText = "";
    private final Map<Integer, String> displayLinkTexts = new HashMap<>();
    private long lastDisplayLinkUpdate = 0;
    private BlockPos displayLinkPos = null;

    private boolean lastJammerConnected = false;
    private int lastJammersCount = 0;
    private final List<int[]> lastJammedRanges = new ArrayList<>();
    private String cameraGizmosJson = "[]";
    private boolean hadHelmetScreen = false;

    public String getCameraGizmosJson() {
        return cameraGizmosJson;
    }

    public void setCameraGizmosJson(String cameraGizmosJson) {
        if (cameraGizmosJson == null) cameraGizmosJson = "[]";
        if (!this.cameraGizmosJson.equals(cameraGizmosJson)) {
            this.cameraGizmosJson = cameraGizmosJson;
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
    }

    private final Set<Long> forcedChunks = new HashSet<>();
    private ResourceKey<Level> forcedLevelKey = null;

    public int getForcedChunksCount() { return forcedChunks.size(); }

    public void releaseAllForcedChunks() {
        if (forcedChunks.isEmpty() || forcedLevelKey == null) {
            forcedChunks.clear();
            forcedLevelKey = null;
            return;
        }

        net.minecraft.server.MinecraftServer mcServer = level != null ? level.getServer() : null;
        if (com.radiologistics.create.Radiologistics.isServerStopping
                || level == null || level.isClientSide()
                || (mcServer != null && !mcServer.isRunning())) {
            forcedChunks.clear();
            forcedLevelKey = null;
            return;
        }
        try {
            net.minecraft.server.level.ServerLevel serverLevel = null;
            if (level instanceof net.minecraft.server.level.ServerLevel sl) {
                serverLevel = sl;
            } else if (isSableSubLevel(level)) {
                Class<?> subLevelClass = Class.forName("dev.ryanhcode.sable.sublevel.SubLevel");
                java.lang.reflect.Method getLevelMethod = subLevelClass.getMethod("getLevel");
                net.minecraft.world.level.Level parentLevel = (net.minecraft.world.level.Level) getLevelMethod.invoke(level);
                if (parentLevel instanceof net.minecraft.server.level.ServerLevel sl) {
                    serverLevel = sl;
                }
            }
            if (serverLevel != null && serverLevel.getServer() != null && serverLevel.getServer().isRunning()) {
                net.minecraft.server.level.ServerLevel targetLevel = serverLevel.getServer().getLevel(forcedLevelKey);
                if (targetLevel != null) {
                    com.radiologistics.create.Radiologistics.LOGGER.info("Releasing {} forced chunks in dimension {} for computer at {}", forcedChunks.size(), forcedLevelKey.location(), worldPosition);
                    for (long chunkPosLong : forcedChunks) {
                        int cx = net.minecraft.world.level.ChunkPos.getX(chunkPosLong);
                        int cz = net.minecraft.world.level.ChunkPos.getZ(chunkPosLong);
                        targetLevel.setChunkForced(cx, cz, false);
                    }
                }
            }
        } catch (Exception ignored) {}
        forcedChunks.clear();
        forcedLevelKey = null;
    }

    private void updateForcedChunks(Set<Long> targets, net.minecraft.server.level.ServerLevel targetLevel) {
        if (level == null || level.isClientSide()) return;
        net.minecraft.server.MinecraftServer mcServer = level.getServer();
        if (com.radiologistics.create.Radiologistics.isServerStopping
                || (mcServer != null && !mcServer.isRunning())) {
            forcedChunks.clear();
            forcedLevelKey = null;
            return;
        }
        ResourceKey<Level> targetDim = targetLevel.dimension();

        if (forcedLevelKey != null && !forcedLevelKey.equals(targetDim)) {
            releaseAllForcedChunks();
        }

        forcedLevelKey = targetDim;

        for (long chunkPosLong : new ArrayList<>(forcedChunks)) {
            if (!targets.contains(chunkPosLong)) {
                int cx = net.minecraft.world.level.ChunkPos.getX(chunkPosLong);
                int cz = net.minecraft.world.level.ChunkPos.getZ(chunkPosLong);
                targetLevel.setChunkForced(cx, cz, false);
                forcedChunks.remove(chunkPosLong);
            }
        }

        for (long chunkPosLong : targets) {
            if (!forcedChunks.contains(chunkPosLong)) {
                int cx = net.minecraft.world.level.ChunkPos.getX(chunkPosLong);
                int cz = net.minecraft.world.level.ChunkPos.getZ(chunkPosLong);
                targetLevel.setChunkForced(cx, cz, true);
                forcedChunks.add(chunkPosLong);
            }
        }
        setChanged();
    }

    public String getDisplayLinkText(int index) {
        return displayLinkTexts.getOrDefault(index, index == 0 ? displayLinkText : "");
    }

    public String getDisplayLinkText() {
        return getDisplayLinkText(0);
    }

    public void setDisplayLinkText(int index, String text) {
        if (text == null) text = "";
        String old = displayLinkTexts.getOrDefault(index, "");
        if (!old.equals(text)) {
            displayLinkTexts.put(index, text);
            if (index == 0) {
                this.displayLinkText = text;
            }
            this.lastDisplayLinkUpdate = this.level != null ? this.level.getGameTime() : 0;
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                evaluateGraph();
            }
        }
    }

    public void setDisplayLinkText(String text) {
        setDisplayLinkText(0, text);
    }

    public void receiveDisplayLinkText(BlockPos dlPos, String text) {
        if (text == null) text = "";
        int targetIndex = -1;
        for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
            if (entry.getKey().startsWith("display_link_") && entry.getValue().equals(dlPos)) {
                try {
                    targetIndex = Integer.parseInt(entry.getKey().substring("display_link_".length()));
                } catch (NumberFormatException ignored) {}
                break;
            }
        }
        if (targetIndex == -1) {
            int index = 0;
            while (linkedModules.containsKey("display_link_" + index)) {
                index++;
            }
            linkedModules.put("display_link_" + index, dlPos);
            reindexDisplayLinks();
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if (entry.getKey().startsWith("display_link_") && entry.getValue().equals(dlPos)) {
                    try {
                        targetIndex = Integer.parseInt(entry.getKey().substring("display_link_".length()));
                    } catch (NumberFormatException ignored) {}
                    break;
                }
            }
            if (targetIndex == -1) targetIndex = index;
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            }
        }
        setDisplayLinkText(targetIndex, text);
    }

    public void reindexDisplayLinks() {
        Map<Integer, BlockPos> currentLinks = new TreeMap<>();
        for (Map.Entry<String, BlockPos> entry : new ArrayList<>(linkedModules.entrySet())) {
            String key = entry.getKey();
            if (key.startsWith("display_link_")) {
                try {
                    int idx = Integer.parseInt(key.substring("display_link_".length()));
                    currentLinks.put(idx, entry.getValue());
                } catch (NumberFormatException ignored) {}
                linkedModules.remove(key);
            } else if (key.equals("display_link")) {
                currentLinks.put(0, entry.getValue());
                linkedModules.remove(key);
            }
        }

        Map<Integer, String> newTexts = new HashMap<>();
        int newIndex = 0;
        for (Map.Entry<Integer, BlockPos> entry : currentLinks.entrySet()) {
            int oldIdx = entry.getKey();
            BlockPos pos = entry.getValue();
            linkedModules.put("display_link_" + newIndex, pos);
            if (displayLinkTexts.containsKey(oldIdx)) {
                newTexts.put(newIndex, displayLinkTexts.get(oldIdx));
            }
            newIndex++;
        }

        displayLinkTexts.clear();
        displayLinkTexts.putAll(newTexts);
        displayLinkText = displayLinkTexts.getOrDefault(0, "");
    }

    public void reindexCameras() {
        Map<Integer, BlockPos> currentCams = new TreeMap<>();
        for (Map.Entry<String, BlockPos> entry : new ArrayList<>(linkedModules.entrySet())) {
            String key = entry.getKey();
            if (key.startsWith("camera_")) {
                try {
                    int idx = Integer.parseInt(key.substring("camera_".length()));
                    currentCams.put(idx, entry.getValue());
                } catch (NumberFormatException ignored) {}
                linkedModules.remove(key);
            } else if (key.equals("camera")) {
                currentCams.put(0, entry.getValue());
                linkedModules.remove(key);
            }
        }

        int newIndex = 0;
        for (Map.Entry<Integer, BlockPos> entry : currentCams.entrySet()) {
            linkedModules.put("camera_" + newIndex, entry.getValue());
            newIndex++;
        }
    }
    public void reindexCannons() {
        Map<Integer, BlockPos> currentCannons = new TreeMap<>();
        for (Map.Entry<String, BlockPos> entry : new ArrayList<>(linkedModules.entrySet())) {
            String key = entry.getKey();
            if (key.startsWith("cannon_mount_")) {
                try {
                    int idx = Integer.parseInt(key.substring("cannon_mount_".length()));
                    currentCannons.put(idx, entry.getValue());
                } catch (NumberFormatException ignored) {}
                linkedModules.remove(key);
            } else if (key.equals("cannon_mount")) {
                currentCannons.put(0, entry.getValue());
                linkedModules.remove(key);
            }
        }

        int newIndex = 0;
        for (Map.Entry<Integer, BlockPos> entry : currentCannons.entrySet()) {
            linkedModules.put("cannon_mount_" + newIndex, entry.getValue());
            newIndex++;
        }
    }

    public void reindexServoBearings() {
        Map<Integer, BlockPos> currentBearings = new TreeMap<>();
        for (Map.Entry<String, BlockPos> entry : new ArrayList<>(linkedModules.entrySet())) {
            String key = entry.getKey();
            if (key.startsWith("servo_bearing_")) {
                try {
                    int idx = Integer.parseInt(key.substring("servo_bearing_".length()));
                    currentBearings.put(idx, entry.getValue());
                } catch (NumberFormatException ignored) {}
                linkedModules.remove(key);
            } else if (key.equals("servo_bearing")) {
                currentBearings.put(0, entry.getValue());
                linkedModules.remove(key);
            }
        }

        int newIndex = 0;
        for (Map.Entry<Integer, BlockPos> entry : currentBearings.entrySet()) {
            linkedModules.put("servo_bearing_" + newIndex, entry.getValue());
            newIndex++;
        }
    }

    public void registerDisplayLinkUpdate(BlockPos dlPos) {
        this.displayLinkPos = dlPos;
        registerDisplayLinkUpdate();
    }

    public void registerDisplayLinkUpdate() {
        if (this.level != null) {
            long prev = this.lastDisplayLinkUpdate;
            this.lastDisplayLinkUpdate = this.level.getGameTime();
            if (this.level.getGameTime() - prev >= 40) {
                setChanged();
                if (!this.level.isClientSide()) {
                    this.level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                }
            }
        }
    }

    public static boolean isOutputDisplayLink(BlockPos computerPos, BlockPos source) {
        return source != null && source.equals(computerPos);
    }

    public static boolean shouldClaimDisplayLink(BlockPos computerPos, BlockPos linkPos, BlockPos source, BlockPos target,
                                                 java.util.function.Predicate<BlockPos> isForeignDisplayTarget) {
        if (isOutputDisplayLink(computerPos, source)) return false;
        if (target == null || target.equals(computerPos) || target.equals(linkPos)) return true;
        return !isForeignDisplayTarget.test(target);
    }

    public boolean isOutputDisplayLink(com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity dl) {
        return isOutputDisplayLink(worldPosition, dl.getSourcePosition());
    }

    public boolean shouldClaimAdjacentDisplayLink(com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity dl) {
        if (level == null) return false;
        return shouldClaimDisplayLink(worldPosition, dl.getBlockPos(), dl.getSourcePosition(), dl.getTargetPosition(),
            target -> !level.isLoaded(target) || com.simibubi.create.api.behaviour.display.DisplayTarget.get(level, target) != null);
    }

    private boolean isAdjacentToComputer(BlockPos pos) {
        return pos != null && worldPosition.distManhattan(pos) == 1;
    }

    public boolean isDisplayLinkConnected() {
        if (level == null) return false;
        for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
            if (entry.getKey().startsWith("display_link_") || entry.getKey().equals("display_link")) {
                BlockPos pos = entry.getValue();
                if (level.isLoaded(pos)) {
                    BlockEntity be = resolveBlockEntity(level, pos);
                    if (be instanceof com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity dl && !dl.isRemoved()) {
                        return true;
                    }
                    if (be instanceof SmartOpticalSensorBlockEntity sensor && !sensor.isRemoved()) {
                        return true;
                    }
                }
            }
        }
        if (displayLinkPos != null && level.isLoaded(displayLinkPos)) {
            BlockEntity be = resolveBlockEntity(level, displayLinkPos);
            if (be instanceof com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity dl && !dl.isRemoved()) {
                return true;
            }
        }
        for (Direction dir : Direction.values()) {
            BlockPos adjPos = worldPosition.relative(dir);
            if (level.isLoaded(adjPos)) {
                BlockEntity adjBe = resolveBlockEntity(level, adjPos);
                if (adjBe instanceof com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity dl && !dl.isRemoved() && shouldClaimAdjacentDisplayLink(dl)) {
                    return true;
                }
            }
        }
        return false;
    }

    public Set<Integer> getConnectedDisplayLinkIndices() {
        Set<Integer> set = new TreeSet<>();
        if (level == null) return set;
        for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
            if (entry.getKey().startsWith("display_link_")) {
                try {
                    int idx = Integer.parseInt(entry.getKey().substring("display_link_".length()));
                    BlockPos pos = entry.getValue();
                    if (level.isLoaded(pos)) {
                        BlockEntity be = resolveBlockEntity(level, pos);
                        if (be instanceof com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity dl && !dl.isRemoved()) {
                            set.add(idx);
                        }
                    } else {
                        set.add(idx);
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
        if (isDisplayLinkConnected() && set.isEmpty()) {
            set.add(0);
        }
        return set;
    }

    public List<int[]> getActiveJammedRanges() {
        return activeJammedRanges;
    }

    public void clearActiveJammedRanges() {
        activeJammedRanges.clear();
    }

    public void addActiveJammedRange(int start, int end) {
        activeJammedRanges.add(new int[]{start, end});
    }

    public int getJammedMaxChannel() { return jammedMaxChannel; }
    public void setJammedMaxChannel(int val) {
        this.jammedMaxChannel = val;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public double getCachedTargetX() { return cachedTargetX; }
    public double getCachedTargetY() { return cachedTargetY; }
    public double getCachedTargetZ() { return cachedTargetZ; }
    public String getCachedTargetName() { return cachedTargetName; }
    public int getCachedTracksCount() { return cachedTracksCount; }

    public void setCachedTargetX(double val) { this.cachedTargetX = val; }
    public void setCachedTargetY(double val) { this.cachedTargetY = val; }
    public void setCachedTargetZ(double val) { this.cachedTargetZ = val; }
    public void setCachedTargetName(String val) { this.cachedTargetName = val; }
    public void setCachedTracksCount(int val) { this.cachedTracksCount = val; }

    public MainComputerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MAIN_COMPUTER.get(), pos, state);
        for (Direction dir : Direction.values()) {
            redstoneOutputs.put(dir, 0);
        }
    }

    public boolean linkModule(String type, BlockPos pos) {
        if (type.equals("jammer")) {
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if (entry.getKey().startsWith("jammer_") && entry.getValue().equals(pos)) {
                    return true;
                }
            }
            int index = 0;
            while (linkedModules.containsKey("jammer_" + index)) {
                index++;
            }
            linkedModules.put("jammer_" + index, pos);
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                evaluateGraph();
            }
            return true;
        }

if (type.equals("servo_motor")) {
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if (entry.getKey().startsWith("servo_motor_") && entry.getValue().equals(pos)) {
                    return true;
                }
            }
            int index = 0;
            while (linkedModules.containsKey("servo_motor_" + index)) {
                index++;
            }
            linkedModules.put("servo_motor_" + index, pos);
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                updateListeners();
                evaluateGraph();
            }
            return true;
        }

        if (type.equals("gyroscope")) {
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if (entry.getKey().startsWith("gyroscope_") && entry.getValue().equals(pos)) {
                    return true;
                }
            }
            int index = 0;
            while (linkedModules.containsKey("gyroscope_" + index)) {
                index++;
            }
            linkedModules.put("gyroscope_" + index, pos);
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                evaluateGraph();
            }
            return true;
        }

        if (type.equals("screen")) {
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if (entry.getKey().startsWith("screen_") && entry.getValue().equals(pos)) {
                    return true;
                }
            }
            int index = 0;
            while (linkedModules.containsKey("screen_" + index)) {
                index++;
            }
            linkedModules.put("screen_" + index, pos);
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                updateListeners();
                trackCassette();
                evaluateGraph();
            }
            return true;
        }

        if (type.equals("camera")) {
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if (entry.getKey().startsWith("camera_") && entry.getValue().equals(pos)) {
                    return true;
                }
            }
            int index = 0;
            while (linkedModules.containsKey("camera_" + index)) {
                index++;
            }
            linkedModules.put("camera_" + index, pos);
            reindexCameras();
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                trackCassette();
                evaluateGraph();
            }
            return true;
        }

                if (type.equals("cannon_mount")) {
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if ((entry.getKey().startsWith("cannon_mount_") || entry.getKey().equals("cannon_mount")) && entry.getValue().equals(pos)) {
                    return true;
                }
            }
            int index = 0;
            while (linkedModules.containsKey("cannon_mount_" + index)) {
                index++;
            }
            linkedModules.put("cannon_mount_" + index, pos);
            reindexCannons();
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                evaluateGraph();
            }
            return true;
        }

        if (type.equals("servo_bearing")) {
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if ((entry.getKey().startsWith("servo_bearing_") || entry.getKey().equals("servo_bearing")) && entry.getValue().equals(pos)) {
                    return true;
                }
            }
            int index = 0;
            while (linkedModules.containsKey("servo_bearing_" + index)) {
                index++;
            }
            linkedModules.put("servo_bearing_" + index, pos);
            reindexServoBearings();
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                evaluateGraph();
            }
            return true;
        }

if (type.equals("display_link")) {
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if (entry.getKey().startsWith("display_link_") && entry.getValue().equals(pos)) {
                    BlockEntity dlBe = resolveBlockEntity(level, pos);
                    if (dlBe instanceof com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity dl) {
                        if (!isOutputDisplayLink(dl) && !worldPosition.equals(dl.getTargetPosition())) {
                            dl.target(worldPosition);
                            dl.setChanged();
                        }
                        DisplayLinkHelper.initAndGather(level, dl);
                    }
                    setChanged();
                    if (level != null && !level.isClientSide()) {
                        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                        evaluateGraph();
                    }
                    return true;
                }
            }
            int index = 0;
            while (linkedModules.containsKey("display_link_" + index)) {
                index++;
            }
            linkedModules.put("display_link_" + index, pos);
            BlockEntity dlBe = resolveBlockEntity(level, pos);
            if (dlBe instanceof com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity dl) {
                if (!isOutputDisplayLink(dl) && !worldPosition.equals(dl.getTargetPosition())) {
                    dl.target(worldPosition);
                    dl.setChanged();
                }
                DisplayLinkHelper.initAndGather(level, dl);
            }
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                evaluateGraph();
            }
            return true;
        }

        if (linkedModules.containsKey(type)) {
            BlockPos oldPos = linkedModules.get(type);
            if (!pos.equals(oldPos)) {
                if (level != null && level.hasChunkAt(oldPos)) {
                    net.minecraft.world.level.block.state.BlockState oldState = level.getBlockState(oldPos);
                    if (oldState.getBlock() instanceof BaseModuleBlock b && b.getModuleType().equals(type)) {
                        return false;
                    }
                }
            }
        }
        linkedModules.put(type, pos);
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            updateListeners();
            if (type.equals("screen")) {
                trackCassette();
            }
            evaluateGraph();
        }
        return true;
    }

    public void unlinkModule(String type) {
        BlockPos oldPos = linkedModules.remove(type);
        if (oldPos != null) {
            if (level != null && !level.isClientSide()) {
                BlockEntity moduleBE = resolveBlockEntity(level, oldPos);
                if (moduleBE instanceof IComputerLinkable module) {
                    if (worldPosition.equals(module.getComputerPos())) {
                        module.setComputerPos(null);
                        if (module instanceof ScreenBlockEntity screen) {
                            screen.setGizmosJson("[]");
                        }
                        module.setChanged();
                        level.sendBlockUpdated(oldPos, moduleBE.getBlockState(), moduleBE.getBlockState(), 3);
                    }
                }
            }
            if (type.equals("display_link")) {
                displayLinkPos = null;
                displayLinkText = "";
                displayLinkTexts.clear();
            }
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                updateListeners();
                if (type.equals("screen") || type.equals("camera")) {
                    if (type.equals("camera")) {
                        reindexCameras();
                    }
                    trackCassette();
                }
                if (type.startsWith("cannon_mount_") || type.equals("cannon_mount")) {
                    reindexCannons();
                }
                if (type.startsWith("servo_bearing_") || type.equals("servo_bearing")) {
                    reindexServoBearings();
                }
                evaluateGraph();
            }
        }
    }

    public void unlinkModule(String type, BlockPos pos) {
        if (type.equals("jammer")) {
            String keyToRemove = null;
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if (entry.getKey().startsWith("jammer_") && entry.getValue().equals(pos)) {
                    keyToRemove = entry.getKey();
                    break;
                }
            }
            if (keyToRemove != null) {
                linkedModules.remove(keyToRemove);
                setChanged();
                if (level != null && !level.isClientSide()) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                    evaluateGraph();
                }
            }
            return;
        }
                if (type.equals("cannon_mount") || type.startsWith("cannon_mount_")) {
            String keyToRemove = null;
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if ((entry.getKey().startsWith("cannon_mount_") || entry.getKey().equals("cannon_mount")) && entry.getValue().equals(pos)) {
                    keyToRemove = entry.getKey();
                    break;
                }
            }
            if (keyToRemove != null) {
                linkedModules.remove(keyToRemove);
                reindexCannons();
                setChanged();
                if (level != null && !level.isClientSide()) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                    evaluateGraph();
                }
            }
            return;
        }
        if (type.equals("servo_bearing")) {
            String keyToRemove = null;
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if ((entry.getKey().startsWith("servo_bearing_") || entry.getKey().equals("servo_bearing")) && entry.getValue().equals(pos)) {
                    keyToRemove = entry.getKey();
                    break;
                }
            }
            if (keyToRemove != null) {
                linkedModules.remove(keyToRemove);
                reindexServoBearings();
                setChanged();
                if (level != null && !level.isClientSide()) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                    evaluateGraph();
                }
            }
            return;
        }
        if (type.equals("servo_motor")) {
            String keyToRemove = null;
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if (entry.getKey().startsWith("servo_motor_") && entry.getValue().equals(pos)) {
                    keyToRemove = entry.getKey();
                    break;
                }
            }
            if (keyToRemove != null) {
                linkedModules.remove(keyToRemove);
                setChanged();
                if (level != null && !level.isClientSide()) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                    updateListeners();
                    evaluateGraph();
                }
            }
            return;
        }
        if (type.equals("camera")) {
            String keyToRemove = null;
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if ((entry.getKey().startsWith("camera_") || entry.getKey().equals("camera")) && entry.getValue().equals(pos)) {
                    keyToRemove = entry.getKey();
                    break;
                }
            }
            if (keyToRemove != null) {
                linkedModules.remove(keyToRemove);
                setChanged();
                if (level != null && !level.isClientSide()) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                    evaluateGraph();
                }
            }
            return;
        }
        if (type.equals("gyroscope")) {
            String keyToRemove = null;
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if (entry.getKey().startsWith("gyroscope_") && entry.getValue().equals(pos)) {
                    keyToRemove = entry.getKey();
                    break;
                }
            }
            if (keyToRemove != null) {
                linkedModules.remove(keyToRemove);
                if (level != null && !level.isClientSide()) {
                    BlockEntity moduleBE = resolveBlockEntity(level, pos);
                    if (moduleBE instanceof GyroscopeSensorBlockEntity gyro) {
                        if (worldPosition.equals(gyro.getComputerPos())) {
                            gyro.setComputerPos(null);
                            gyro.setChanged();
                            level.sendBlockUpdated(pos, moduleBE.getBlockState(), moduleBE.getBlockState(), 3);
                        }
                    }
                }
                setChanged();
                if (level != null && !level.isClientSide()) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                    updateListeners();
                    evaluateGraph();
                }
            }
            return;
        }
        if (type.equals("screen")) {
            String keyToRemove = null;
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if (entry.getKey().startsWith("screen_") && entry.getValue().equals(pos)) {
                    keyToRemove = entry.getKey();
                    break;
                }
            }
            if (keyToRemove != null) {
                linkedModules.remove(keyToRemove);
                if (level != null && !level.isClientSide()) {
                    BlockEntity moduleBE = resolveBlockEntity(level, pos);
                    if (moduleBE instanceof ScreenBlockEntity screen) {
                        if (worldPosition.equals(screen.getComputerPos())) {
                            screen.setComputerPos(null);
                            screen.setGizmosJson("[]");
                            screen.setChanged();
                            level.sendBlockUpdated(pos, moduleBE.getBlockState(), moduleBE.getBlockState(), 3);
                        }
                    }
                }
                setChanged();
                if (level != null && !level.isClientSide()) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                    updateListeners();
                    trackCassette();
                    evaluateGraph();
                }
            }
            return;
        }
        if (type.equals("display_link")) {
            String keyToRemove = null;
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if ((entry.getKey().startsWith("display_link_") || entry.getKey().equals("display_link")) && entry.getValue().equals(pos)) {
                    keyToRemove = entry.getKey();
                    break;
                }
            }
            boolean changed = false;
            if (keyToRemove != null) {
                linkedModules.remove(keyToRemove);
                if (keyToRemove.startsWith("display_link_")) {
                    try {
                        int idx = Integer.parseInt(keyToRemove.substring("display_link_".length()));
                        displayLinkTexts.remove(idx);
                    } catch (NumberFormatException ignored) {}
                } else {
                    displayLinkTexts.remove(0);
                    displayLinkText = "";
                }
                changed = true;
            }
            if (pos.equals(displayLinkPos)) {
                displayLinkPos = null;
                displayLinkText = "";
                displayLinkTexts.remove(0);
                changed = true;
            }
            if (changed) {
                reindexDisplayLinks();
                setChanged();
                if (level != null && !level.isClientSide()) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                    evaluateGraph();
                }
            }
            return;
        }

        if (type.equals("camera")) {
            String keyToRemove = null;
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if ((entry.getKey().startsWith("camera_") || entry.getKey().equals("camera")) && entry.getValue().equals(pos)) {
                    keyToRemove = entry.getKey();
                    break;
                }
            }
            if (keyToRemove != null) {
                linkedModules.remove(keyToRemove);
                reindexCameras();
                setChanged();
                if (level != null && !level.isClientSide()) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                    trackCassette();
                    evaluateGraph();
                }
            }
            return;
        }
        unlinkModule(type);
    }

    public boolean isModuleConnected(String type) {
        if (type.equals("cannon_mount")) {
            return !getCannons().isEmpty();
        }
        if (type.equals("servo_bearing")) {
            return !getServoBearings().isEmpty();
        }

        if (type.equals("jammer")) {
            return !getJammers().isEmpty();
        }
        if (type.equals("servo_motor")) {
            return !getServos().isEmpty();
        }
        if (type.equals("gyroscope")) {
            return !getGyroscopes().isEmpty();
        }
        if (type.equals("screen")) {
            return !getScreens().isEmpty();
        }
        if (type.equals("camera")) {
            return !getCameras().isEmpty() || !getCassette().isEmpty();
        }
        if (type.equals("cassette_reader")) {
            return !getCassette().isEmpty() || !getCameras().isEmpty();
        }
        if (type.equals("display_link")) {
            return isDisplayLinkConnected();
        }

        BlockPos pos = linkedModules.get(type);
        if (pos == null) return false;

        BlockEntity be = resolveBlockEntity(level, pos);
        if (type.equals("network_controller")) {
            if (be != null && be.getClass().getName().equals("com.happysg.radar.block.controller.networkcontroller.NetworkFiltererBlockEntity")) {
                return true;
            }
            if (level != null && level.isLoaded(pos)) {
                net.minecraft.resources.ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
                if (id.getNamespace().equals("create_radar") && id.getPath().equals("network_filterer")) {
                    return true;
                }
            }
            return false;
        }
        if (type.equals("cannon_mount")) {
            if (be != null && be.getClass().getName().equals("rbasamoyai.createbigcannons.cannon_control.cannon_mount.CannonMountBlockEntity")) {
                return true;
            }
            return false;
        }

        if (be instanceof IComputerLinkable module) {
            net.minecraft.world.level.block.state.BlockState state = be.getBlockState();
            if (state.getBlock() instanceof BaseModuleBlock b && b.getModuleType().equals(type)) {
                return true;
            }
            if (type.startsWith("servo_motor") && state.getBlock() instanceof ServoMotorBlock) {
                return true;
            }
            if (type.startsWith("servo_bearing") && state.is(com.radiologistics.create.registry.ModBlocks.SERVO_BEARING.get())) {
                return true;
            }
        }
        return false;
    }

    public List<BlockPos> getJammers() {
        List<BlockPos> list = new ArrayList<>();
        for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
            if (entry.getKey().startsWith("jammer_")) {
                BlockPos pos = entry.getValue();
                BlockEntity be = resolveBlockEntity(level, pos);
                if (be instanceof IComputerLinkable module) {
                    net.minecraft.world.level.block.state.BlockState state = be.getBlockState();
                    if (state.getBlock() instanceof BaseModuleBlock b && b.getModuleType().equals("jammer")) {
                        list.add(pos);
                    }
                }
            }
        }
        return trackModules(list);
    }

    
    public List<BlockPos> getCannons() {
        List<Integer> indices = new ArrayList<>();
        for (String key : linkedModules.keySet()) {
            if (key.startsWith("cannon_mount_")) {
                try {
                    indices.add(Integer.parseInt(key.substring("cannon_mount_".length())));
                } catch (NumberFormatException ignored) {}
            }
        }
        Collections.sort(indices);
        List<BlockPos> result = new ArrayList<>();
        for (int idx : indices) {
            BlockPos p = linkedModules.get("cannon_mount_" + idx);
            if (p != null) result.add(p);
        }
        if (result.isEmpty() && linkedModules.containsKey("cannon_mount")) {
            result.add(linkedModules.get("cannon_mount"));
        }
        return result;
    }

    public BlockPos getCannonMountPos(int index) {
        BlockPos p = linkedModules.get("cannon_mount_" + index);
        if (p == null && index == 0) {
            p = linkedModules.get("cannon_mount");
        }
        return trackModule(p);
    }

    public List<BlockPos> getServoBearings() {
        List<Integer> indices = new ArrayList<>();
        for (String key : linkedModules.keySet()) {
            if (key.startsWith("servo_bearing_")) {
                try {
                    indices.add(Integer.parseInt(key.substring("servo_bearing_".length())));
                } catch (NumberFormatException ignored) {}
            }
        }
        Collections.sort(indices);
        List<BlockPos> result = new ArrayList<>();
        for (int idx : indices) {
            BlockPos p = linkedModules.get("servo_bearing_" + idx);
            if (p != null) result.add(p);
        }
        if (result.isEmpty() && linkedModules.containsKey("servo_bearing")) {
            result.add(linkedModules.get("servo_bearing"));
        }
        return result;
    }

    public BlockPos getServoBearingPos(int index) {
        BlockPos p = linkedModules.get("servo_bearing_" + index);
        if (p == null && index == 0) {
            p = linkedModules.get("servo_bearing");
        }
        return trackModule(p);
    }

    public BlockPos getGyroscopePos(int index) {
        BlockPos p = linkedModules.get("gyroscope_" + index);
        if (p == null && index == 0) {
            p = linkedModules.get("gyroscope");
        }
        return trackModule(p);
    }

    public List<BlockPos> getServos() {
        List<BlockPos> list = new ArrayList<>();
        for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
            if (entry.getKey().startsWith("servo_motor_")) {
                BlockPos pos = entry.getValue();
                BlockEntity be = resolveBlockEntity(level, pos);
                if (be instanceof ServoMotorBlockEntity) {
                    list.add(pos);
                }
            }
        }
        return list;
    }

    public List<BlockPos> getGyroscopes() {
        List<BlockPos> list = new ArrayList<>();
        for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
            if (entry.getKey().startsWith("gyroscope_")) {
                BlockPos pos = entry.getValue();
                BlockEntity be = resolveBlockEntity(level, pos);
                if (be instanceof GyroscopeSensorBlockEntity) {
                    list.add(pos);
                }
            }
        }
        return list;
    }

    public List<BlockPos> getScreens() {
        List<BlockPos> list = new ArrayList<>();
        for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
            if (entry.getKey().startsWith("screen_")) {
                BlockPos pos = entry.getValue();
                BlockEntity be = resolveBlockEntity(level, pos);
                if (be instanceof ScreenBlockEntity) {
                    list.add(pos);
                }
            }
        }
        return list;
    }

    private static boolean reflectionChecked = false;
    private static Class<?> subLevelClass = null;
    private static java.lang.reflect.Method getLevelMethod = null;
    private static Class<?> companionClass = null;
    private static Object companionInstance = null;
    private static java.lang.reflect.Method getContainingMethod = null;

    private static void initReflection() {
        if (reflectionChecked) return;
        reflectionChecked = true;
        try {
            subLevelClass = Class.forName("dev.ryanhcode.sable.sublevel.SubLevel");
            getLevelMethod = subLevelClass.getMethod("getLevel");
        } catch (Throwable ignored) {}
        try {
            companionClass = Class.forName("dev.ryanhcode.sable.companion.SableCompanion");
            companionInstance = companionClass.getField("INSTANCE").get(null);
            getContainingMethod = companionClass.getMethod("getContaining", net.minecraft.world.level.Level.class, net.minecraft.core.Vec3i.class);
        } catch (Throwable ignored) {}
    }

    public static boolean isSableSubLevel(net.minecraft.world.level.Level level) {
        return isSableObject(level);
    }

    public static net.minecraft.world.phys.Vec3 getWorldPos(net.minecraft.world.level.Level level, BlockPos pos) {
        if (level == null || pos == null) return net.minecraft.world.phys.Vec3.ZERO;
        BlockEntity be = resolveBlockEntity(level, pos);
        net.minecraft.world.level.Level activeLevel = (be != null && be.getLevel() != null) ? be.getLevel() : level;
        BlockPos activePos = (be != null) ? be.getBlockPos() : pos;
        net.minecraft.world.phys.Vec3 vec = new net.minecraft.world.phys.Vec3(activePos.getX() + 0.5, activePos.getY() + 0.5, activePos.getZ() + 0.5);
        return com.radiologistics.create.compat.SableIntegrationHelper.projectOutOfSubLevel(activeLevel, vec);
    }

    public static boolean isSableObject(Object obj) {
        if (obj == null) return false;
        initReflection();
        if (subLevelClass != null && subLevelClass.isInstance(obj)) {
            return true;
        }

        Class<?> curr = obj.getClass();
        while (curr != null) {
            String name = curr.getName();
            if (name.equals("dev.ryanhcode.sable.sublevel.SubLevel")
                || name.equals("dev.ryanhcode.sable.sublevel.ClientSubLevel")
                || name.equals("dev.ryanhcode.sable.sublevel.ServerSubLevel")
                || name.equals("dev.ryanhcode.sable.companion.SubLevelAccess")) {
                return true;
            }
            curr = curr.getSuperclass();
        }
        return false;
    }

    public static BlockEntity resolveBlockEntity(net.minecraft.world.level.Level level, BlockPos pos) {
        if (level == null || pos == null) return null;

        try {
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null) return be;
        } catch (Throwable ignored) {}

        if (com.radiologistics.create.Radiologistics.isServerStopping) {
            return null;
        }

        initReflection();

        if (getLevelMethod != null && isSableSubLevel(level)) {
            try {
                net.minecraft.world.level.Level parentLevel = (net.minecraft.world.level.Level) getLevelMethod.invoke(level);
                if (parentLevel != null) {
                    BlockEntity be = parentLevel.getBlockEntity(pos);
                    if (be != null) return be;
                }
            } catch (Throwable ignored) {}
        }

        if (companionInstance != null && getContainingMethod != null) {
            try {
                Object subLevel = getContainingMethod.invoke(companionInstance, level, pos);
                if (subLevel != null) {
                    try {
                        Object plot = subLevel.getClass().getMethod("getPlot").invoke(subLevel);
                        if (plot != null) {
                            net.minecraft.world.level.ChunkPos chunkPos = new net.minecraft.world.level.ChunkPos(pos);
                            java.lang.reflect.Method getChunkMethod = plot.getClass().getMethod("getChunk", net.minecraft.world.level.ChunkPos.class);
                            net.minecraft.world.level.chunk.LevelChunk chunk = (net.minecraft.world.level.chunk.LevelChunk) getChunkMethod.invoke(plot, chunkPos);
                            if (chunk != null) {
                                BlockEntity be = chunk.getBlockEntity(pos);
                                if (be != null) return be;
                            }
                        }
                    } catch (Throwable ignored) {}
                }
            } catch (Throwable ignored) {}
        }

        return null;
    }

    public net.minecraft.world.item.ItemStack getCassette() {
        return cassette;
    }

    public void setCassette(net.minecraft.world.item.ItemStack cassette) {
        this.cassette = cassette == null ? net.minecraft.world.item.ItemStack.EMPTY : cassette;
        setChanged();
        if (level != null) {
            if (!level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                trackCassette();
                evaluateGraph();
            }
        }
    }

    public void trackCassette() {
        if (level == null || level.isClientSide()) return;
        for (Object mock : trackedTvMocks) {
            com.radiologistics.create.compat.VistaIntegrationHelper.untrackTv(mock);
        }
        trackedTvMocks.clear();

        if (isSableSubLevel(level) || (worldPosition != null && com.radiologistics.create.compat.SableIntegrationHelper.isInSubLevel(level, worldPosition))) {
            return;
        }

        List<net.minecraft.world.item.ItemStack> cassettesToTrack = new ArrayList<>();
        if (!cassette.isEmpty()) {
            cassettesToTrack.add(cassette);
        }

        for (BlockPos camPos : getCameras()) {
            if (camPos != null && level.isLoaded(camPos)) {
                BlockEntity camBe = level.getBlockEntity(camPos);
                if (camBe != null) {
                    com.radiologistics.create.compat.VistaIntegrationHelper.ensureCameraLinked(level, camBe);
                    java.util.UUID camUuid = com.radiologistics.create.compat.VistaIntegrationHelper.getCameraUUID(camBe);
                    if (camUuid != null) {
                        net.minecraft.world.item.ItemStack synthCassette = com.radiologistics.create.compat.VistaIntegrationHelper.createSyntheticCassette(camUuid);
                        if (!synthCassette.isEmpty()) {
                            cassettesToTrack.add(synthCassette);
                        }
                    }
                }
            }
        }

        for (net.minecraft.world.item.ItemStack c : cassettesToTrack) {
            Object computerMock = com.radiologistics.create.compat.VistaIntegrationHelper.createMockTv(level, worldPosition, getBlockState(), c);
            if (computerMock != null) {
                com.radiologistics.create.compat.VistaIntegrationHelper.trackTv(computerMock);
                trackedTvMocks.add(computerMock);
            }

            for (BlockPos screenPos : getScreens()) {
                if (com.radiologistics.create.compat.SableIntegrationHelper.isInSubLevel(level, screenPos)) {
                    continue;
                }
                Object screenMock = com.radiologistics.create.compat.VistaIntegrationHelper.createMockTv(level, screenPos, getBlockState(), c);
                if (screenMock != null) {
                    com.radiologistics.create.compat.VistaIntegrationHelper.trackTv(screenMock);
                    trackedTvMocks.add(screenMock);
                }
            }
        }
    }

    public void untrackCassette() {
        for (Object mock : trackedTvMocks) {
            com.radiologistics.create.compat.VistaIntegrationHelper.untrackTv(mock);
        }
        trackedTvMocks.clear();
    }

    public BlockPos getDisplayLinkPos() {
        return displayLinkPos;
    }

    public List<BlockPos> getCameras() {
        List<BlockPos> cameras = new ArrayList<>();
        List<Integer> indices = new ArrayList<>();
        for (String key : linkedModules.keySet()) {
            if (key.startsWith("camera_")) {
                try {
                    indices.add(Integer.parseInt(key.substring("camera_".length())));
                } catch (NumberFormatException ignored) {}
            }
        }
        Collections.sort(indices);
        for (int idx : indices) {
            BlockPos p = linkedModules.get("camera_" + idx);
            if (p != null && !cameras.contains(p)) {
                cameras.add(p);
            }
        }
        if (linkedModules.containsKey("camera")) {
            BlockPos p = linkedModules.get("camera");
            if (p != null && !cameras.contains(p)) {
                cameras.add(0, p);
            }
        }
        return trackModules(cameras);
    }

    public java.util.Set<String> getConnectedModuleTypes() {
        java.util.Set<String> connected = new HashSet<>();
        for (String type : new String[]{"redstone_link", "memory", "gyroscope", "antenna", "network_controller", "jammer", "audio", "screen", "cannon_mount", "servo_motor", "servo_bearing"}) {
            if (isModuleConnected(type)) {
                connected.add(type);
            }
        }
        if (!getCameras().isEmpty() || !getCassette().isEmpty()) {
            connected.add("camera");
            connected.add("cassette_reader");
        }
        if (isDisplayLinkConnected()) {
            connected.add("display_link");
        }
        for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
            String key = entry.getKey();
            BlockPos pos = entry.getValue();
            if (level != null && level.isLoaded(pos)) {
                BlockEntity be = resolveBlockEntity(level, pos);
                if (key.startsWith("display_link_")) {
                    if (be instanceof com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity dl && !dl.isRemoved()) {
                        connected.add(key);
                    }
                } else if (key.startsWith("display_board_")) {
                    if (!level.getBlockState(pos).isAir()) {
                        connected.add(key);
                    }
                } else if (key.startsWith("jammer_")) {
                    if (be instanceof IComputerLinkable && be.getBlockState().getBlock() instanceof BaseModuleBlock b && b.getModuleType().equals("jammer")) {
                        connected.add(key);
                    }
                } else if (key.startsWith("servo_motor_")) {
                    if (be instanceof ServoMotorBlockEntity) {
                        connected.add(key);
                    }
                } else if (key.startsWith("servo_bearing_")) {
                    if (be instanceof IServoBearing) {
                        connected.add(key);
                    }
                } else if (key.startsWith("cannon_mount_")) {
                    if (be != null && be.getClass().getName().contains("CannonMountBlockEntity")) {
                        connected.add(key);
                    }
                } else if (key.startsWith("gyroscope_")) {
                    if (be instanceof IComputerLinkable && be.getBlockState().getBlock() instanceof BaseModuleBlock b && b.getModuleType().equals("gyroscope")) {
                        connected.add(key);
                    }
                } else if (key.startsWith("screen_")) {
                    if (be instanceof ScreenBlockEntity) {
                        connected.add(key);
                    }
                } else if (key.startsWith("camera_")) {
                    if (be != null && be.getClass().getName().equals("net.mehvahdjukaar.vista.common.view_finder.ViewFinderBlockEntity")) {
                        connected.add(key);
                    }
                }
            } else if (level == null || !level.isLoaded(pos)) {
                connected.add(key);
            }
        }
        boolean helmetLinked = false;
        if (level != null) {
            if (level.isClientSide()) {
                net.minecraft.world.entity.player.Player lp = com.radiologistics.create.item.ClientHelper.getLocalPlayer();
                if (lp != null && isPlayerHelmetLinked(lp, worldPosition)) {
                    helmetLinked = true;
                }
            } else {
                net.minecraft.server.MinecraftServer server = level.getServer();
                if (server != null) {
                    for (net.minecraft.server.level.ServerPlayer p : server.getPlayerList().getPlayers()) {
                        if (isPlayerHelmetLinked(p, worldPosition)) {
                            helmetLinked = true;
                            break;
                        }
                    }
                }
            }
        }
        if (helmetLinked) {
            connected.add("helmet");
        }
        return connected;
    }

    public com.radiologistics.create.link.ModuleLink getPhysicalLink(BlockPos modulePos) {
        return physicalLinks.getOrDefault(modulePos, com.radiologistics.create.link.ModuleLink.radio());
    }

    public Map<BlockPos, com.radiologistics.create.link.ModuleLink> getPhysicalLinks() {
        Map<BlockPos, com.radiologistics.create.link.ModuleLink> result = new LinkedHashMap<>();
        for (BlockPos pos : linkedModules.values()) {
            if (pos != null) {
                result.put(pos, getPhysicalLink(pos));
            }
        }
        return result;
    }

    public boolean isModuleLinked(BlockPos modulePos) {
        return modulePos != null && linkedModules.containsValue(modulePos);
    }

    public void setPhysicalLink(BlockPos modulePos, com.radiologistics.create.link.ModuleLink link) {
        physicalLinks.put(modulePos.immutable(), link);
        syncLinks();
    }

    public com.radiologistics.create.link.ModuleLink removePhysicalLink(BlockPos modulePos) {
        com.radiologistics.create.link.ModuleLink removed = physicalLinks.remove(modulePos);
        if (removed != null) {
            syncLinks();
        }
        return removed;
    }

    public void dropCable(BlockPos at, com.radiologistics.create.link.ModuleLink link) {
        if (level == null || level.isClientSide() || link == null || !link.isCable() || link.cableItems() <= 0) {
            return;
        }
        net.minecraft.world.level.block.Block.popResource(level, at, com.radiologistics.create.link.CableItems.stack(link.color(), link.cableItems()));
    }

    public void dropAllCables() {
        for (Map.Entry<BlockPos, com.radiologistics.create.link.ModuleLink> entry : new ArrayList<>(physicalLinks.entrySet())) {
            dropCable(worldPosition, entry.getValue());
        }
        physicalLinks.clear();
    }

    private boolean lostTube(BlockPos modulePos, com.radiologistics.create.link.ModuleLink link) {
        if (link.isCable() || link.isLegacy()) {
            return false;
        }
        if (!com.radiologistics.create.link.PortSocket.canUseRadio(getBlockState())) {
            return true;
        }
        BlockEntity be = resolveBlockEntity(level, modulePos);
        return be != null && !be.isRemoved() && !com.radiologistics.create.link.PortSocket.canUseRadio(be.getBlockState());
    }

    private void prunePhysicalLinks() {
        Set<BlockPos> linked = new HashSet<>(linkedModules.values());
        boolean changed = false;
        Iterator<Map.Entry<BlockPos, com.radiologistics.create.link.ModuleLink>> it = physicalLinks.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, com.radiologistics.create.link.ModuleLink> entry = it.next();
            if (!linked.contains(entry.getKey())) {
                dropCable(entry.getKey(), entry.getValue());
                it.remove();
                changed = true;
            }
        }
        if (changed) {
            syncLinks();
        }
    }

    public void relocateLinks(BlockPos oldSelf, Map<BlockPos, BlockPos> moved) {
        BlockPos self = worldPosition;
        boolean changed = false;
        for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
            BlockPos stored = entry.getValue();
            BlockPos target = com.radiologistics.create.link.LinkRelocation.relocate(stored, oldSelf, self, moved);
            if (target != null && !target.equals(stored)) {
                entry.setValue(target);
                changed = true;
            }
        }
        if (displayLinkPos != null) {
            BlockPos target = com.radiologistics.create.link.LinkRelocation.relocate(displayLinkPos, oldSelf, self, moved);
            if (!target.equals(displayLinkPos)) {
                displayLinkPos = target;
                changed = true;
            }
        }
        Map<BlockPos, com.radiologistics.create.link.ModuleLink> links = new java.util.LinkedHashMap<>();
        for (Map.Entry<BlockPos, com.radiologistics.create.link.ModuleLink> entry : physicalLinks.entrySet()) {
            BlockPos key = com.radiologistics.create.link.LinkRelocation.relocate(entry.getKey(), oldSelf, self, moved);
            com.radiologistics.create.link.ModuleLink link = entry.getValue().relocated(pos -> com.radiologistics.create.link.LinkRelocation.relocate(pos, oldSelf, self, moved));
            if (!key.equals(entry.getKey()) || link != entry.getValue()) {
                changed = true;
            }
            links.put(key, link);
        }
        if (changed) {
            physicalLinks.clear();
            physicalLinks.putAll(links);
        }
        if (!oldSelf.equals(self)) {
            for (BlockPos pos : new ArrayList<>(linkedModules.values())) {
                if (pos != null && resolveBlockEntity(level, pos) instanceof IComputerLinkable module && oldSelf.equals(module.getComputerPos())) {
                    module.setComputerPos(self);
                    module.setChanged();
                }
            }
        }
        if (changed) {
            updateListeners();
            syncLinks();
        }
    }

    private void syncLinks() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, 3);
        }
    }

    public Map<String, BlockPos> getLinkedModules() {
        return linkedModules;
    }

    public void linkDisplayBoard(BlockPos boardPos) {
        String key = "display_board_" + boardPos.getX() + "_" + boardPos.getY() + "_" + boardPos.getZ();
        linkedModules.put(key, boardPos);
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            evaluateGraph();
        }
    }

    public boolean isDisplayBoardLinked(BlockPos boardPos) {
        String key = "display_board_" + boardPos.getX() + "_" + boardPos.getY() + "_" + boardPos.getZ();
        return linkedModules.containsKey(key);
    }

    public void unlinkDisplayBoard(BlockPos boardPos) {
        String key = "display_board_" + boardPos.getX() + "_" + boardPos.getY() + "_" + boardPos.getZ();
        if (linkedModules.remove(key) != null) {
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                evaluateGraph();
            }
        }
    }

    private boolean isPlayerHelmetLinked(net.minecraft.world.entity.player.Player p, BlockPos computerPos) {
        if (p == null || computerPos == null) return false;
        net.minecraft.world.item.ItemStack head = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
        if (isHelmetLinked(head, computerPos)) return true;
        if (isHelmetLinked(p.getMainHandItem(), computerPos)) return true;
        if (isHelmetLinked(p.getOffhandItem(), computerPos)) return true;
        for (net.minecraft.world.item.ItemStack stack : p.getInventory().items) {
            if (isHelmetLinked(stack, computerPos)) return true;
        }
        for (net.minecraft.world.item.ItemStack stack : p.getInventory().armor) {
            if (isHelmetLinked(stack, computerPos)) return true;
        }
        return false;
    }

    private boolean isHelmetLinked(net.minecraft.world.item.ItemStack head, BlockPos computerPos) {
        if (head == null || head.isEmpty() || !(head.getItem() instanceof com.radiologistics.create.item.PilotHelmetItem)) return false;
        net.minecraft.world.item.component.CustomData customData = head.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag tag = customData.copyTag();
            if (tag.contains("LinkedComputer")) {
                return BlockPos.of(tag.getLong("LinkedComputer")).equals(computerPos);
            }
        }
        return false;
    }

    public int getComputerAntennaHeight() {
        BlockPos pos = getModulePos("antenna");
        if (pos != null && level != null) {
            BlockEntity be = resolveBlockEntity(level, pos);
            if (be instanceof AntennaBlockEntity antenna) {
                return antenna.getAntennaHeight();
            }
        }
        return 0;
    }

    public BlockPos getModulePos(String type) {
        return trackModule(findModulePos(type));
    }

    private BlockPos trackModule(BlockPos pos) {
        if (pos != null && graph.getActivity().isTracking()) {
            graph.getActivity().touch(pos);
        }
        return pos;
    }

    private List<BlockPos> trackModules(List<BlockPos> list) {
        if (graph.getActivity().isTracking()) {
            for (BlockPos pos : list) {
                graph.getActivity().touch(pos);
            }
        }
        return list;
    }

    public void markLinkActivity(List<BlockPos> modules, long gameTime) {
        for (BlockPos pos : modules) {
            linkActivity.put(pos.immutable(), gameTime);
        }
    }

    public long getLinkActivityTime(BlockPos modulePos) {
        Long time = linkActivity.get(modulePos);
        return time != null ? time : Long.MIN_VALUE / 2;
    }

    private void sendLinkActivity() {
        java.util.Set<BlockPos> changed = graph.getActivity().drainChanged();
        if (changed.isEmpty() || !(level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return;
        }
        List<BlockPos> modules = new ArrayList<>();
        for (BlockPos pos : changed) {
            if (physicalLinks.containsKey(pos) && modules.size() < 256) {
                modules.add(pos);
            }
        }
        if (!modules.isEmpty()) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingChunk(serverLevel, new net.minecraft.world.level.ChunkPos(worldPosition),
                new com.radiologistics.create.network.LinkActivityPacket(worldPosition, modules));
        }
    }

    private BlockPos findModulePos(String type) {
        if (type.equals("cannon_mount")) {
            List<BlockPos> list = getCannons();
            return list.isEmpty() ? null : list.get(0);
        }
        if (type.equals("servo_bearing")) {
            List<BlockPos> list = getServoBearings();
            return list.isEmpty() ? null : list.get(0);
        }

        if (type.equals("gyroscope")) {
            List<BlockPos> list = getGyroscopes();
            return list.isEmpty() ? null : list.get(0);
        }
        if (type.equals("screen")) {
            List<BlockPos> list = getScreens();
            return list.isEmpty() ? null : list.get(0);
        }
        if (type.equals("jammer")) {
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if (entry.getKey().startsWith("jammer_")) {
                    return entry.getValue();
                }
            }
            return null;
        }
        if (type.equals("servo_motor")) {
            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                if (entry.getKey().startsWith("servo_motor_")) {
                    return entry.getValue();
                }
            }
            return null;
        }
        if (linkedModules.containsKey(type)) {
            return linkedModules.get(type);
        }
        return null;
    }

    public NodeGraph getGraph() { return graph; }

    public int getRedstoneOutput(Direction side) {
        return redstoneOutputs.getOrDefault(side, 0);
    }

    public VirtualLinkable getVirtualLinkable(String nodeId) {
        return activeLinkables.get(nodeId);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && level.isClientSide()) {
            CLIENT_COMPUTERS.add(this);
        }
        if (level != null && !level.isClientSide()) {
            RadioNetworkManager.activeComputers.add(this);
            updateListeners();
            trackCassette();
            evaluateGraph();
            if (!forcedChunks.isEmpty()) {
                releaseAllForcedChunks();
            }
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        RadioNetworkManager.activeComputers.remove(this);
        CLIENT_COMPUTERS.remove(this);
        if (level != null && !level.isClientSide()) {
            if (com.radiologistics.create.Radiologistics.isServerStopping) {
                untrackCassette();
                forcedChunks.clear();
                forcedLevelKey = null;
                return;
            }
            untrackCassette();
            releaseAllForcedChunks();
            for (VirtualLinkable linkable : activeLinkables.values()) {
                com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level, linkable);
            }
            activeLinkables.clear();
            for (String channel : registeredChannels) {
                RadioNetworkManager.unregisterListener(channel, level, worldPosition);
            }
            registeredChannels.clear();

            for (BlockPos modulePos : new ArrayList<>(linkedModules.values())) {
                BlockEntity moduleBE = resolveBlockEntity(level, modulePos);
                if (moduleBE instanceof IComputerLinkable module) {
                    if (worldPosition.equals(module.getComputerPos())) {
                        module.setComputerPos(null);
                        if (module instanceof ScreenBlockEntity screen) {
                            screen.setGizmosJson("[]");
                        }
                        module.setChanged();
                        level.sendBlockUpdated(modulePos, moduleBE.getBlockState(), moduleBE.getBlockState(), 3);
                    }
                }
            }

            BlockPos audioPos = getModulePos("audio");
            if (audioPos != null) {
                com.radiologistics.create.node.nodes.AudioPlayNode.stopPlaying(audioPos, level);
            }
            com.radiologistics.create.node.nodes.AudioPlayNode.stopPlaying(worldPosition, level);
            com.radiologistics.create.node.nodes.HelmetAudiosetNode.stopPlaying(worldPosition, level);
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        RadioNetworkManager.activeComputers.remove(this);
        CLIENT_COMPUTERS.remove(this);

        net.minecraft.server.MinecraftServer mcServer = level != null ? level.getServer() : null;
        boolean serverStopping = com.radiologistics.create.Radiologistics.isServerStopping
                || (mcServer != null && !mcServer.isRunning());

        if (serverStopping) {
            untrackCassette();
            forcedChunks.clear();
            forcedLevelKey = null;
            return;
        }

        untrackCassette();

        if (level != null && !level.isClientSide() && !forcedChunks.isEmpty() && forcedLevelKey != null) {
            final net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> levelKey = forcedLevelKey;
            final java.util.List<Long> chunksToRelease = new java.util.ArrayList<>(forcedChunks);
            if (mcServer != null) {
                try {
                    mcServer.execute(() -> {
                        try {
                            net.minecraft.server.level.ServerLevel targetLevel = mcServer.getLevel(levelKey);
                            if (targetLevel != null) {
                                for (long chunkPosLong : chunksToRelease) {
                                    int cx = net.minecraft.world.level.ChunkPos.getX(chunkPosLong);
                                    int cz = net.minecraft.world.level.ChunkPos.getZ(chunkPosLong);
                                    try { targetLevel.setChunkForced(cx, cz, false); } catch (Throwable ignored) {}
                                }
                            }
                        } catch (Throwable ignored) {}
                    });
                } catch (Throwable ignored) {}
            }
        }

        forcedChunks.clear();
        forcedLevelKey = null;

        if (level != null && !level.isClientSide()) {
            for (VirtualLinkable linkable : activeLinkables.values()) {
                com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level, linkable);
            }
            activeLinkables.clear();
            for (String channel : registeredChannels) {
                RadioNetworkManager.unregisterListener(channel, level, worldPosition);
            }
            registeredChannels.clear();
        }
    }

    public void onSignalReceived(String channel, String value) {
        if (level != null && !level.isClientSide()) {
            evaluateGraph();
        }
    }

    public void updateListeners() {
        if (level == null || level.isClientSide()) return;

        for (VirtualLinkable linkable : activeLinkables.values()) {
            com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level, linkable);
        }
        activeLinkables.clear();

        for (String ch : registeredChannels) {
            RadioNetworkManager.unregisterListener(ch, level, worldPosition);
        }
        registeredChannels.clear();

        for (AlgoNode node : graph.getNodes().values()) {
            if (node instanceof SignalNode sigNode) {

                String ch = null;
                for (com.radiologistics.create.node.NodeGraph.NodeLink link : graph.getLinks()) {
                    if (link.toNode().equals(sigNode.getId()) && link.toPort().equals("channel")) {
                        AlgoNode src = graph.getNodes().get(link.fromNode());
                        ch = resolveStaticChannel(src);
                        break;
                    }
                }
                if (ch == null) {
                    String legacy = sigNode.getLegacyChannel();
                    ch = RadioNetworkManager.sanitizeChannel(legacy != null ? legacy : "0");
                }
                RadioNetworkManager.registerListener(ch, level, worldPosition);
                registeredChannels.add(ch);
            }
        }

        for (AlgoNode node : graph.getNodes().values()) {
            if (node instanceof LinkInputNode lin) {
                VirtualLinkable linkable = new VirtualLinkable(this, lin.getId(), lin.getFreq1(), lin.getFreqColor1(), lin.getFreq2(), lin.getFreqColor2(), true);
                activeLinkables.put(lin.getId(), linkable);
                com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level, linkable);
                linkable.updatePowerFromNetwork();
                lin.setReceivedStrength(linkable.getReceivedStrength());
            } else if (node instanceof LinkOutputNode lon) {
                VirtualLinkable linkable = new VirtualLinkable(this, lon.getId(), lon.getFreq1(), lon.getFreqColor1(), lon.getFreq2(), lon.getFreqColor2(), false);
                activeLinkables.put(lon.getId(), linkable);
                com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level, linkable);
            }
        }
    }

    public void evaluateGraph() {
        if (level == null || level.isClientSide()) return;
        if (isEvaluating) return;
        isEvaluating = true;
        try {
            clearActiveJammedRanges();
            com.radiologistics.create.node.EvaluationContext context = new com.radiologistics.create.node.EvaluationContext(level, worldPosition, this, graph);
            graph.evaluate(context);

            Map<Direction, Integer> newOutputs = new EnumMap<>(Direction.class);
            for (Direction dir : Direction.values()) {
                newOutputs.put(dir, 0);
            }

            for (AlgoNode node : graph.getNodes().values()) {
                if (node instanceof RedstoneOutputNode outNode) {
                    Direction dir = parseDirection(outNode.getSide());
                    if (dir != null) {
                        int currentMax = newOutputs.getOrDefault(dir, 0);
                        newOutputs.put(dir, Math.max(currentMax, outNode.getPowerLevel()));
                    }
                }
            }

            if (!activeLinkables.isEmpty()) {
                for (AlgoNode node : graph.getNodes().values()) {
                    if (node instanceof LinkOutputNode lon) {
                        VirtualLinkable linkable = activeLinkables.get(lon.getId());
                        if (linkable != null) {
                            int oldStrength = linkable.getTransmittedStrength();
                            int newStrength = lon.getPowerLevel();
                            if (oldStrength != newStrength) {
                                linkable.setTransmittedStrength(newStrength);
                                com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER.updateNetworkOf(level, linkable);
                            }
                        }
                    }
                }

                boolean linkActive = false;
                for (VirtualLinkable linkable : activeLinkables.values()) {
                    if (linkable.isListening() && linkable.getReceivedStrength() > 0) {
                        linkActive = true;
                        break;
                    }
                    if (!linkable.isListening() && linkable.getTransmittedStrength() > 0) {
                        linkActive = true;
                        break;
                    }
                }
                BlockPos linkPos = getModulePos("redstone_link");
                if (linkPos != null && level != null) {
                    BlockState linkState = level.getBlockState(linkPos);
                    if (linkState.getBlock() instanceof RedstoneLinkModuleBlock) {
                        boolean currentlyActive = linkState.getValue(RedstoneLinkModuleBlock.ACTIVE);
                        if (currentlyActive != linkActive) {
                            level.setBlock(linkPos, linkState.setValue(RedstoneLinkModuleBlock.ACTIVE, linkActive), 3);
                        }
                    }
                }
            }

            updateRedstoneOutputs(newOutputs);

            boolean hasScreenNode = false;
            boolean hasHelmetScreenNode = false;
            boolean hasAudioPlayNode = false;
            boolean hasHelmetAudiosetNode = false;
            for (AlgoNode node : graph.getNodes().values()) {
                if (node instanceof ScreenNode) {
                    hasScreenNode = true;
                } else if (node instanceof HelmetScreenNode) {
                    hasHelmetScreenNode = true;
                } else if (node instanceof AudioPlayNode) {
                    hasAudioPlayNode = true;
                } else if (node instanceof HelmetAudiosetNode) {
                    hasHelmetAudiosetNode = true;
                }
            }

            if (!hasScreenNode && isModuleConnected("screen")) {
                BlockPos screenPos = getModulePos("screen");
                if (screenPos != null) {
                    BlockEntity be = resolveBlockEntity(level, screenPos);
                    if (be instanceof ScreenBlockEntity screen) {
                        screen.setGizmosJson("[]");
                    }
                }
            }

            if (!hasAudioPlayNode) {
                BlockPos audioPos = getModulePos("audio");
                if (audioPos != null) {
                    AudioPlayNode.stopPlaying(audioPos, level);
                }
            }

            if (!hasHelmetAudiosetNode) {
                HelmetAudiosetNode.stopPlaying(worldPosition, level);
            }

            if (hasHelmetScreenNode) {
                hadHelmetScreen = true;
            } else if (hadHelmetScreen) {
                hadHelmetScreen = false;
                net.minecraft.server.MinecraftServer server = level.getServer();
                if (server != null) {
                    for (net.minecraft.server.level.ServerPlayer p : server.getPlayerList().getPlayers()) {
                        net.minecraft.world.item.ItemStack head = p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD);
                        if (head.getItem() instanceof PilotHelmetItem) {
                            net.minecraft.world.item.component.CustomData customData = head.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
                            if (customData != null) {
                                CompoundTag tag = customData.copyTag();
                                if (tag.contains("LinkedComputer") && BlockPos.of(tag.getLong("LinkedComputer")).equals(worldPosition)) {
                                    PacketDistributor.sendToPlayer(p, new SyncHelmetGizmosPacket(worldPosition, "[]"));
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            isEvaluating = false;
        }
    }

    private void updateRedstoneOutputs(Map<Direction, Integer> newOutputs) {
        boolean changed = false;
        List<Direction> changedDirs = new ArrayList<>();
        for (Direction dir : Direction.values()) {
            int oldVal = redstoneOutputs.getOrDefault(dir, 0);
            int newVal = newOutputs.getOrDefault(dir, 0);
            if (oldVal != newVal) {
                redstoneOutputs.put(dir, newVal);
                changed = true;
                changedDirs.add(dir);
            }
        }
        if (changed) {
            setChanged();
            if (level != null) {

                level.updateNeighborsAt(worldPosition, getBlockState().getBlock());

                for (Direction dir : changedDirs) {
                    level.updateNeighborsAt(worldPosition.relative(dir), getBlockState().getBlock());
                }
                if (!level.isClientSide()) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                }
            }
        }
    }

    private Direction parseDirection(String side) {
        if (side == null) return null;
        return switch (side.toLowerCase()) {
            case "north" -> Direction.NORTH;
            case "south" -> Direction.SOUTH;
            case "east" -> Direction.EAST;
            case "west" -> Direction.WEST;
            case "up" -> Direction.UP;
            case "down" -> Direction.DOWN;
            default -> null;
        };
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        try {
            tag.put("graph", graph.toNBT());
            if (!cassette.isEmpty()) {
                tag.put("cassette", cassette.save(registries));
            }

            CompoundTag outputsTag = new CompoundTag();
            for (Direction dir : Direction.values()) {
                outputsTag.putInt(dir.name(), redstoneOutputs.getOrDefault(dir, 0));
            }
            tag.put("outputs", outputsTag);

            if (worldPosition != null) {
                CompoundTag modulesTag = new CompoundTag();
                for (Map.Entry<String, BlockPos> entry : new ArrayList<>(linkedModules.entrySet())) {
                    BlockPos modulePos = entry.getValue();
                    if (modulePos != null) {
                        CompoundTag offsetTag = new CompoundTag();
                        offsetTag.putInt("dx", modulePos.getX() - worldPosition.getX());
                        offsetTag.putInt("dy", modulePos.getY() - worldPosition.getY());
                        offsetTag.putInt("dz", modulePos.getZ() - worldPosition.getZ());
                        modulesTag.put(entry.getKey(), offsetTag);
                    }
                }
                tag.put("linkedModules", modulesTag);

                tag.put(com.radiologistics.create.link.ModuleLink.LIST_KEY, com.radiologistics.create.link.ModuleLink.saveAll(linkedModules.values(), this::getPhysicalLink, worldPosition));
            }

            tag.putDouble("cachedTargetX", cachedTargetX);
            tag.putDouble("cachedTargetY", cachedTargetY);
            tag.putDouble("cachedTargetZ", cachedTargetZ);
            tag.putString("cachedTargetName", cachedTargetName != null ? cachedTargetName : "");
            tag.putInt("cachedTracksCount", cachedTracksCount);
            net.minecraft.nbt.ListTag targetsTag = new net.minecraft.nbt.ListTag();
            for (com.radiologistics.create.compat.RadarIntegration.TargetInfo target : new ArrayList<>(cachedTargets)) {
                if (target != null) {
                    CompoundTag tTag = new CompoundTag();
                    tTag.putDouble("x", target.x());
                    tTag.putDouble("y", target.y());
                    tTag.putDouble("z", target.z());
                    tTag.putString("name", target.name() != null ? target.name() : "");
                    targetsTag.add(tTag);
                }
            }
            tag.put("cachedTargets", targetsTag);
            tag.putInt("jammedMaxChannel", jammedMaxChannel);
            CompoundTag dlTextsTag = new CompoundTag();
            for (Map.Entry<Integer, String> entry : new ArrayList<>(displayLinkTexts.entrySet())) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    dlTextsTag.putString(String.valueOf(entry.getKey()), entry.getValue());
                }
            }
            tag.put("displayLinkTexts", dlTextsTag);
            tag.putString("displayLinkText", getDisplayLinkText(0));
            tag.putLong("lastDisplayLinkUpdate", lastDisplayLinkUpdate);
            if (displayLinkPos != null && worldPosition != null) {
                tag.putInt("displayLinkDx", displayLinkPos.getX() - worldPosition.getX());
                tag.putInt("displayLinkDy", displayLinkPos.getY() - worldPosition.getY());
                tag.putInt("displayLinkDz", displayLinkPos.getZ() - worldPosition.getZ());
            }

            boolean inSubLevel = level != null && (isSableSubLevel(level) || (worldPosition != null && com.radiologistics.create.compat.SableIntegrationHelper.isInSubLevel(level, worldPosition)));
            if (!inSubLevel) {
                CompoundTag forcedChunksTag = new CompoundTag();
                long[] forcedLongs;
                synchronized (forcedChunks) {
                    forcedLongs = forcedChunks.stream().mapToLong(Long::longValue).toArray();
                }
                forcedChunksTag.putLongArray("chunks", forcedLongs);
                if (forcedLevelKey != null) {
                    forcedChunksTag.putString("level", forcedLevelKey.location().toString());
                }
                tag.put("forcedChunksData", forcedChunksTag);
            }
            tag.putString("cameraGizmosJson", cameraGizmosJson != null ? cameraGizmosJson : "[]");
        } catch (Throwable t) {
            com.radiologistics.create.Radiologistics.LOGGER.error("Error saving computer data at " + worldPosition, t);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("graph")) {
            graph.loadNBT(tag.getCompound("graph"));
        }
        if (tag.contains("cassette")) {
            this.cassette = net.minecraft.world.item.ItemStack.parse(registries, tag.getCompound("cassette")).orElse(net.minecraft.world.item.ItemStack.EMPTY);
        } else {
            this.cassette = net.minecraft.world.item.ItemStack.EMPTY;
        }

        if (tag.contains("outputs")) {
            CompoundTag outputsTag = tag.getCompound("outputs");
            for (Direction dir : Direction.values()) {
                if (outputsTag.contains(dir.name())) {
                    redstoneOutputs.put(dir, outputsTag.getInt(dir.name()));
                }
            }
        }

        linkedModules.clear();
        if (tag.contains("linkedModules")) {
            CompoundTag modulesTag = tag.getCompound("linkedModules");
            for (String key : modulesTag.getAllKeys()) {
                if (modulesTag.getTagType(key) == net.minecraft.nbt.Tag.TAG_COMPOUND) {
                    CompoundTag offsetTag = modulesTag.getCompound(key);
                    int dx = offsetTag.getInt("dx");
                    int dy = offsetTag.getInt("dy");
                    int dz = offsetTag.getInt("dz");
                    linkedModules.put(key, new BlockPos(worldPosition.getX() + dx, worldPosition.getY() + dy, worldPosition.getZ() + dz));
                } else {
                    linkedModules.put(key, BlockPos.of(modulesTag.getLong(key)));
                }
            }
        }

        physicalLinks.clear();
        physicalLinks.putAll(com.radiologistics.create.link.ModuleLink.loadAll(tag, worldPosition, linkedModules.values()));

        cachedTargetX = tag.getDouble("cachedTargetX");
        cachedTargetY = tag.getDouble("cachedTargetY");
        cachedTargetZ = tag.getDouble("cachedTargetZ");
        cachedTargetName = tag.getString("cachedTargetName");
        cachedTracksCount = tag.getInt("cachedTracksCount");
        cachedTargets.clear();
        if (tag.contains("cachedTargets", net.minecraft.nbt.Tag.TAG_LIST)) {
            net.minecraft.nbt.ListTag targetsTag = tag.getList("cachedTargets", net.minecraft.nbt.Tag.TAG_COMPOUND);
            for (int i = 0; i < targetsTag.size(); i++) {
                CompoundTag tTag = targetsTag.getCompound(i);
                cachedTargets.add(new com.radiologistics.create.compat.RadarIntegration.TargetInfo(
                    tTag.getDouble("x"),
                    tTag.getDouble("y"),
                    tTag.getDouble("z"),
                    tTag.getString("name")
                ));
            }
        }
        jammedMaxChannel = tag.getInt("jammedMaxChannel");
        displayLinkTexts.clear();
        if (tag.contains("displayLinkTexts")) {
            CompoundTag dlTexts = tag.getCompound("displayLinkTexts");
            for (String key : dlTexts.getAllKeys()) {
                try {
                    displayLinkTexts.put(Integer.parseInt(key), dlTexts.getString(key));
                } catch (NumberFormatException ignored) {}
            }
        }
        if (tag.contains("displayLinkText")) {
            displayLinkText = tag.getString("displayLinkText");
            if (!displayLinkTexts.containsKey(0)) {
                displayLinkTexts.put(0, displayLinkText);
            }
        } else {
            displayLinkText = getDisplayLinkText(0);
        }
        lastDisplayLinkUpdate = tag.getLong("lastDisplayLinkUpdate");
        if (tag.contains("displayLinkDx") && tag.contains("displayLinkDy") && tag.contains("displayLinkDz")) {
            int dx = tag.getInt("displayLinkDx");
            int dy = tag.getInt("displayLinkDy");
            int dz = tag.getInt("displayLinkDz");
            displayLinkPos = new BlockPos(worldPosition.getX() + dx, worldPosition.getY() + dy, worldPosition.getZ() + dz);
        } else {
            displayLinkPos = null;
        }

        if (tag.contains("forcedChunksData")) {
            CompoundTag forcedChunksTag = tag.getCompound("forcedChunksData");
            long[] forcedLongs = forcedChunksTag.getLongArray("chunks");
            forcedChunks.clear();
            for (long l : forcedLongs) {
                forcedChunks.add(l);
            }
            if (forcedChunksTag.contains("level")) {
                String levelLoc = forcedChunksTag.getString("level");
                forcedLevelKey = ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, ResourceLocation.parse(levelLoc));
            }
        }

        if (tag.contains("cameraGizmosJson")) {
            cameraGizmosJson = tag.getString("cameraGizmosJson");
        } else {
            cameraGizmosJson = "[]";
        }

        if (level != null && !level.isClientSide()) {
            updateListeners();
        }
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection, net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet, HolderLookup.Provider lookupProvider) {
        CompoundTag tag = packet.getTag();
        if (tag != null) {
            loadAdditional(tag, lookupProvider);
        }
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider lookupProvider) {
        loadAdditional(tag, lookupProvider);
    }

    public void tick() {
        if (level != null && !level.isClientSide()) {
            if (level instanceof net.minecraft.server.level.ServerLevel sl && !sl.getServer().isRunning()) {
                return;
            }
            updateCachedTarget();

            if (level.getGameTime() % 10 == 0) {
                net.minecraft.world.phys.Vec3 computerWorldPos = getWorldPos(level, worldPosition);
                List<Map.Entry<String, BlockPos>> toUnlink = new ArrayList<>();
                for (Map.Entry<String, BlockPos> entry : new ArrayList<>(linkedModules.entrySet())) {
                    BlockPos mPos = entry.getValue();
                    net.minecraft.world.phys.Vec3 moduleWorldPos = getWorldPos(level, mPos);
                    com.radiologistics.create.link.ModuleLink physical = getPhysicalLink(mPos);
                    if (physical.isOverstretched(computerWorldPos.distanceTo(moduleWorldPos)) || lostTube(mPos, physical)) {
                        toUnlink.add(entry);
                    }
                }
                for (Map.Entry<String, BlockPos> entry : toUnlink) {
                    if (entry.getKey().startsWith("jammer_")) {
                        unlinkModule("jammer", entry.getValue());
                    } else {
                        unlinkModule(entry.getKey());
                    }
                }
                prunePhysicalLinks();
                sendLinkActivity();
            }

            if (level.getGameTime() % 5 == 0) {
                List<Map.Entry<String, BlockPos>> deadModules = new ArrayList<>();
                for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                    String key = entry.getKey();
                    BlockPos pos = entry.getValue();
                    if (level.isLoaded(pos)) {
                        BlockEntity be = resolveBlockEntity(level, pos);
                        if (key.startsWith("display_link_") || key.equals("display_link")) {
                            boolean liveLink = be instanceof com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity dl && !dl.isRemoved();
                            boolean liveSensor = be instanceof SmartOpticalSensorBlockEntity sensor && !sensor.isRemoved();
                            if (!liveLink && !liveSensor) {
                                deadModules.add(entry);
                            }
                        } else if (key.startsWith("jammer_") || key.equals("jammer")) {
                            if (!(be instanceof IComputerLinkable && be.getBlockState().getBlock() instanceof BaseModuleBlock b && b.getModuleType().equals("jammer"))) {
                                deadModules.add(entry);
                            }
                        } else if (key.startsWith("servo_motor_") || key.equals("servo_motor")) {
                            if (!(be instanceof ServoMotorBlockEntity)) {
                                deadModules.add(entry);
                            }
                        } else if (key.startsWith("gyroscope_") || key.equals("gyroscope")) {
                            if (!(be instanceof IComputerLinkable && be.getBlockState().getBlock() instanceof BaseModuleBlock b && b.getModuleType().equals("gyroscope"))) {
                                deadModules.add(entry);
                            }
                        } else if (key.startsWith("screen_") || key.equals("screen")) {
                            if (!(be instanceof ScreenBlockEntity)) {
                                deadModules.add(entry);
                            }
                        } else if (key.startsWith("camera_") || key.equals("camera")) {
                            if (be == null || !be.getClass().getName().equals("net.mehvahdjukaar.vista.common.view_finder.ViewFinderBlockEntity")) {
                                deadModules.add(entry);
                            }
                        } else if (key.equals("network_controller")) {
                            boolean valid = be != null && be.getClass().getName().equals("com.happysg.radar.block.controller.networkcontroller.NetworkFiltererBlockEntity");
                            if (!valid && level != null && level.isLoaded(pos)) {
                                net.minecraft.resources.ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
                                valid = id.getNamespace().equals("create_radar") && id.getPath().equals("network_filterer");
                            }
                            if (!valid) {
                                deadModules.add(entry);
                            }
                        } else if (key.startsWith("cannon_mount_") || key.equals("cannon_mount")) {
                            if (be == null || be.isRemoved() || !be.getClass().getName().equals("rbasamoyai.createbigcannons.cannon_control.cannon_mount.CannonMountBlockEntity")) {
                                deadModules.add(entry);
                            }
                        } else if (key.startsWith("servo_bearing_") || key.equals("servo_bearing")) {
                            if (!(be instanceof IServoBearing sbe) || sbe.isRemoved()) {
                                deadModules.add(entry);
                            }
                        } else if (key.startsWith("display_board_")) {
                            if (level.getBlockState(pos).isAir()) {
                                deadModules.add(entry);
                            }
                        }
                    }
                }
                if (!deadModules.isEmpty()) {
                    for (Map.Entry<String, BlockPos> dead : deadModules) {
                        String key = dead.getKey();
                        BlockPos pos = dead.getValue();
                        if (key.startsWith("display_link_") || key.equals("display_link")) {
                            unlinkModule("display_link", pos);
                        } else if (key.startsWith("jammer_") || key.equals("jammer")) {
                            unlinkModule("jammer", pos);
                        } else if (key.startsWith("servo_motor_") || key.equals("servo_motor")) {
                            unlinkModule("servo_motor", pos);
                        } else if (key.startsWith("servo_bearing_") || key.equals("servo_bearing")) {
                            unlinkModule("servo_bearing", pos);
                        } else if (key.startsWith("cannon_mount_") || key.equals("cannon_mount")) {
                            unlinkModule("cannon_mount", pos);
                        } else if (key.startsWith("gyroscope_") || key.equals("gyroscope")) {
                            unlinkModule("gyroscope", pos);
                        } else if (key.startsWith("screen_") || key.equals("screen")) {
                            unlinkModule("screen", pos);
                        } else if (key.startsWith("camera_") || key.equals("camera")) {
                            unlinkModule("camera", pos);
                        } else if (key.startsWith("display_board_")) {
                            unlinkDisplayBoard(pos);
                        } else {
                            unlinkModule(key);
                        }
                    }
                }

                if (displayLinkPos != null && level.isLoaded(displayLinkPos)) {
                    BlockEntity dlBe = resolveBlockEntity(level, displayLinkPos);
                    if (!(dlBe instanceof com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity dl) || dl.isRemoved()) {
                        displayLinkPos = null;
                        displayLinkText = "";
                        displayLinkTexts.remove(0);
                        setChanged();
                        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
                    }
                }

                for (Map.Entry<String, BlockPos> entry : new ArrayList<>(linkedModules.entrySet())) {
                    if (entry.getKey().startsWith("display_link_") || entry.getKey().equals("display_link")) {
                        BlockPos dlPos = entry.getValue();
                        BlockEntity dlBe = resolveBlockEntity(level, dlPos);
                        if (dlBe instanceof SmartOpticalSensorBlockEntity sensor && !sensor.isRemoved()) {
                            receiveDisplayLinkText(dlPos, sensor.getLookedAtName());
                            continue;
                        }
                        if (dlBe instanceof com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity dl && !dl.isRemoved()) {
                            if (isOutputDisplayLink(dl) || (isAdjacentToComputer(dlPos) && !shouldClaimAdjacentDisplayLink(dl))) {
                                unlinkModule("display_link", dlPos);
                                continue;
                            }
                            if (!worldPosition.equals(dl.getTargetPosition())) {
                                dl.target(worldPosition);
                                dl.setChanged();
                            }
                            DisplayLinkHelper.initAndGather(level, dl);
                            if (dl.activeSource == null) {
                                if (entry.getKey().startsWith("display_link_")) {
                                    try {
                                        int idx = Integer.parseInt(entry.getKey().substring("display_link_".length()));
                                        displayLinkTexts.put(idx, "");
                                    } catch (NumberFormatException ignored) {}
                                } else {
                                    displayLinkText = "";
                                    displayLinkTexts.put(0, "");
                                }
                            }
                        }
                    }
                }
                for (Direction dir : Direction.values()) {
                    BlockPos adjPos = worldPosition.relative(dir);
                    if (level.isLoaded(adjPos)) {
                        BlockEntity adjBe = resolveBlockEntity(level, adjPos);
                        if (adjBe instanceof com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity dl && !dl.isRemoved() && shouldClaimAdjacentDisplayLink(dl)) {
                            boolean isLinked = false;
                            for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                                if (entry.getKey().startsWith("display_link_") && entry.getValue().equals(adjPos)) {
                                    isLinked = true;
                                    break;
                                }
                            }
                            if (!isLinked) {
                                linkModule("display_link", adjPos);
                            }
                            if (!worldPosition.equals(dl.getTargetPosition())) {
                                dl.target(worldPosition);
                                dl.setChanged();
                            }
                            DisplayLinkHelper.initAndGather(level, dl);
                            if (dl.activeSource == null) {
                                for (Map.Entry<String, BlockPos> entry : linkedModules.entrySet()) {
                                    if (entry.getKey().startsWith("display_link_") && entry.getValue().equals(adjPos)) {
                                        try {
                                            int idx = Integer.parseInt(entry.getKey().substring("display_link_".length()));
                                            displayLinkTexts.put(idx, "");
                                        } catch (NumberFormatException ignored) {}
                                    }
                                }
                            }
                        }
                    }
                }
            }

            boolean wasConnected = isModuleConnected("jammer");
            int wasJammersCount = getJammers().size();
            List<int[]> wasRanges = new ArrayList<>();
            for (int[] r : activeJammedRanges) {
                wasRanges.add(new int[]{r[0], r[1]});
            }

            evaluateGraph();

            boolean nowConnected = isModuleConnected("jammer");
            int nowJammersCount = getJammers().size();
            List<int[]> nowRanges = activeJammedRanges;

            boolean changed = (wasConnected != nowConnected)
                    || (wasJammersCount != nowJammersCount)
                    || !rangesEqual(wasRanges, nowRanges);

            if (changed) {
                com.radiologistics.create.radio.RadioNetworkManager.updateAllRedstoneLinks(level);
            }
            if (level.getGameTime() % 20 == 0) {

                if (!forcedChunks.isEmpty()) {
                    releaseAllForcedChunks();
                }
            }
        }
    }

    private void updateCachedTarget() {
        boolean targetChanged = false;
        if (isModuleConnected("network_controller")) {
            BlockPos pos = getModulePos("network_controller");
            BlockEntity be = resolveBlockEntity(level, pos);
            if (be != null && net.neoforged.fml.ModList.get().isLoaded("create_radar")) {
                try {
                    List<com.radiologistics.create.compat.RadarIntegration.TargetInfo> targets = com.radiologistics.create.compat.RadarIntegration.getDetectedTargets(be);
                    int count = targets != null ? targets.size() : 0;
                    double tx = 0.0;
                    double ty = 0.0;
                    double tz = 0.0;
                    String tname = "";

                    if (count > 0) {
                        com.radiologistics.create.compat.RadarIntegration.TargetInfo first = targets.get(0);
                        tx = first.x();
                        ty = first.y();
                        tz = first.z();
                        tname = first.name() != null ? first.name() : "";
                    }

                    List<com.radiologistics.create.compat.RadarIntegration.TargetInfo> newTargets = new ArrayList<>();
                    if (targets != null) {
                        int limit = Math.min(count, 16);
                        for (int i = 0; i < limit; i++) {
                            newTargets.add(targets.get(i));
                        }
                    }

                    boolean listChanged = false;
                    if (newTargets.size() != cachedTargets.size()) {
                        listChanged = true;
                    } else {
                        for (int i = 0; i < newTargets.size(); i++) {
                            com.radiologistics.create.compat.RadarIntegration.TargetInfo oldT = cachedTargets.get(i);
                            com.radiologistics.create.compat.RadarIntegration.TargetInfo newT = newTargets.get(i);
                            if (oldT.x() != newT.x() || oldT.y() != newT.y() || oldT.z() != newT.z() || !oldT.name().equals(newT.name())) {
                                listChanged = true;
                                break;
                            }
                        }
                    }

                    if (tx != cachedTargetX || ty != cachedTargetY || tz != cachedTargetZ || !tname.equals(cachedTargetName) || count != cachedTracksCount || listChanged) {
                        cachedTargetX = tx;
                        cachedTargetY = ty;
                        cachedTargetZ = tz;
                        cachedTargetName = tname;
                        cachedTracksCount = count;
                        cachedTargets.clear();
                        cachedTargets.addAll(newTargets);
                        targetChanged = true;
                    }
                } catch (Exception ignored) {}
            } else {
                if (cachedTargetX != 0.0 || cachedTargetY != 0.0 || cachedTargetZ != 0.0 || !cachedTargetName.isEmpty() || cachedTracksCount != 0 || !cachedTargets.isEmpty()) {
                    cachedTargetX = 0.0;
                    cachedTargetY = 0.0;
                    cachedTargetZ = 0.0;
                    cachedTargetName = "";
                    cachedTracksCount = 0;
                    cachedTargets.clear();
                    targetChanged = true;
                }
            }
        } else {
            if (cachedTargetX != 0.0 || cachedTargetY != 0.0 || cachedTargetZ != 0.0 || !cachedTargetName.isEmpty() || cachedTracksCount != 0 || !cachedTargets.isEmpty()) {
                cachedTargetX = 0.0;
                cachedTargetY = 0.0;
                cachedTargetZ = 0.0;
                cachedTargetName = "";
                cachedTracksCount = 0;
                cachedTargets.clear();
                targetChanged = true;
            }
        }
        if (targetChanged) {
            setChanged();
            if (level != null && !level.isClientSide()) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            }
        }
    }

    private String resolveStaticChannel(AlgoNode node) {
        if (node == null) return null;
        if (node instanceof TextNode tn) {
            return RadioNetworkManager.sanitizeChannel(tn.getText());
        }
        if (node instanceof NumberNode nn) {
            return RadioNetworkManager.sanitizeChannel(nn.getValueString());
        }
        if (node instanceof BoolNode bn) {
            return RadioNetworkManager.sanitizeChannel(bn.getValue() ? "1" : "0");
        }
        if (node instanceof VariableNode vn) {
            return RadioNetworkManager.sanitizeChannel(String.valueOf(graph.getVariables().getOrDefault(vn.getVariableName(), "")));
        }
        return null;
    }

    private boolean rangesEqual(List<int[]> a, List<int[]> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) {
            if (a.get(i)[0] != b.get(i)[0] || a.get(i)[1] != b.get(i)[1]) return false;
        }
        return true;
    }
}
