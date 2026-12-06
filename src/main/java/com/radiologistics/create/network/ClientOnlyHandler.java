package com.radiologistics.create.network;

import com.radiologistics.create.gui.NodeEditorScreen;
import com.radiologistics.create.gui.TransmitterScreen;
import com.radiologistics.create.node.NodeGraph;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

public class ClientOnlyHandler {
    public static void openComputerScreen(BlockPos pos, CompoundTag graphNBT) {
        NodeGraph graph = new NodeGraph();
        graph.loadNBT(graphNBT);
        Minecraft.getInstance().setScreen(new NodeEditorScreen(pos, graph, graphNBT));
    }

    public static void openTransmitterScreen(BlockPos pos, String channel, String message, int range) {
        Minecraft.getInstance().setScreen(new TransmitterScreen(pos, channel, message, range));
    }

    public static void handleSyncPendingLink(BlockPos pos) {
        PlayerLinkManager.setClientPendingLink(pos);
    }

    public static void handlePlayAudioModule(BlockPos pos, boolean play, String typeStr, String data, double volume, double pitch, double seekSeconds) {
        if (!play) {
            ClientAudioPlayer.stop(pos);
        } else if ("tts".equals(typeStr) || "helmet_tts".equals(typeStr)) {
            boolean isHelmet = "helmet_tts".equals(typeStr);
            ClientAudioPlayer.playTTS(pos, data, volume, pitch, isHelmet);
        } else if ("url".equals(typeStr) || "helmet_url".equals(typeStr)) {
            boolean isHelmet = "helmet_url".equals(typeStr);
            ClientAudioPlayer.playURL(pos, data, volume, pitch, seekSeconds, isHelmet);
        }
    }

    private static String activeHelmetGizmosJson = "[]";
    private static BlockPos activeHelmetComputerPos = null;

    public static void handleSyncHelmetGizmos(BlockPos pos, String json) {
        activeHelmetComputerPos = pos;
        activeHelmetGizmosJson = json != null ? json : "[]";
    }

    public static String getActiveHelmetGizmosJson() {
        return activeHelmetGizmosJson;
    }

    public static BlockPos getActiveHelmetComputerPos() {
        return activeHelmetComputerPos;
    }

    public static net.minecraft.world.entity.player.Player getLocalPlayer() {
        return Minecraft.getInstance().player;
    }

    public static double getPlaybackTime(BlockPos pos) {
        return ClientAudioPlayer.getPlaybackTime(pos);
    }

    public static double getPlaybackDuration(BlockPos pos) {
        return ClientAudioPlayer.getPlaybackDuration(pos);
    }

    public static String getLanguage() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.getLanguageManager() != null) {
                return mc.getLanguageManager().getSelected();
            }
        } catch (Throwable ignored) {}
        return null;
    }
}
