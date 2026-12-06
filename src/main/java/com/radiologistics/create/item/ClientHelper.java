package com.radiologistics.create.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

import java.lang.reflect.Method;

public class ClientHelper {
    private static Method isShiftDownMethod;
    private static Method localPlayerMethod;
    private static Method playbackTimeMethod;
    private static Method playbackDurationMethod;
    private static Method languageMethod;

    private static boolean isClientDist() {
        try {
            return FMLEnvironment.dist == Dist.CLIENT;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isShiftDown() {
        if (!isClientDist()) {
            return false;
        }
        try {
            if (isShiftDownMethod == null) {
                Class<?> screenClass = Class.forName("net.minecraft.client.gui.screens.Screen");
                isShiftDownMethod = screenClass.getMethod("hasShiftDown");
            }
            return (boolean) isShiftDownMethod.invoke(null);
        } catch (Throwable t) {
            return false;
        }
    }

    public static Player getLocalPlayer() {
        if (!isClientDist()) {
            return null;
        }
        try {
            if (localPlayerMethod == null) {
                Class<?> handler = Class.forName("com.radiologistics.create.network.ClientOnlyHandler");
                localPlayerMethod = handler.getMethod("getLocalPlayer");
            }
            return (Player) localPlayerMethod.invoke(null);
        } catch (Throwable t) {
            return null;
        }
    }

    public static double getPlaybackTime(BlockPos pos) {
        if (!isClientDist()) {
            return 0.0;
        }
        try {
            if (playbackTimeMethod == null) {
                Class<?> handler = Class.forName("com.radiologistics.create.network.ClientOnlyHandler");
                playbackTimeMethod = handler.getMethod("getPlaybackTime", BlockPos.class);
            }
            return (double) playbackTimeMethod.invoke(null, pos);
        } catch (Throwable t) {
            return 0.0;
        }
    }

    public static double getPlaybackDuration(BlockPos pos) {
        if (!isClientDist()) {
            return 0.0;
        }
        try {
            if (playbackDurationMethod == null) {
                Class<?> handler = Class.forName("com.radiologistics.create.network.ClientOnlyHandler");
                playbackDurationMethod = handler.getMethod("getPlaybackDuration", BlockPos.class);
            }
            return (double) playbackDurationMethod.invoke(null, pos);
        } catch (Throwable t) {
            return 0.0;
        }
    }

    public static String getSelectedLanguage() {
        if (!isClientDist()) {
            return null;
        }
        try {
            if (languageMethod == null) {
                Class<?> handler = Class.forName("com.radiologistics.create.network.ClientOnlyHandler");
                languageMethod = handler.getMethod("getLanguage");
            }
            return (String) languageMethod.invoke(null);
        } catch (Throwable t) {
            return null;
        }
    }
}
