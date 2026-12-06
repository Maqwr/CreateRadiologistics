package com.radiologistics.create.network;

import net.minecraft.core.BlockPos;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AudioDurationHelper {
    private static final Map<BlockPos, Double> knownDurations = new ConcurrentHashMap<>();

    public static void setDuration(BlockPos pos, double durationSeconds) {
        if (pos != null && durationSeconds > 0) {
            knownDurations.put(pos, durationSeconds);
        }
    }

    public static void clearDuration(BlockPos pos) {
        if (pos != null) {
            knownDurations.remove(pos);
        }
    }

    public static double getDuration(BlockPos pos, String url, String type, String text, double pitch) {
        if (pos != null && knownDurations.containsKey(pos)) {
            return knownDurations.get(pos);
        }
        if ("tts".equals(type)) {
            return Math.max(1.0, text.length() * 0.08);
        }
        return estimateDurationSeconds(url);
    }

    public static double estimateDurationSeconds(String urlStr) {
        return estimateDurationSeconds(urlStr, 1.0);
    }

    public static double estimateDurationSeconds(String urlStr, double pitch) {
        if (urlStr == null || urlStr.isEmpty()) return 0.0;
        String lower = urlStr.toLowerCase(Locale.ROOT);
        double dur = 180.0;
        if (lower.contains("music_disc.13") || lower.contains("13.ogg")) dur = 178.0;
        else if (lower.contains("music_disc.cat") || lower.contains("cat.ogg")) dur = 185.0;
        else if (lower.contains("music_disc.blocks") || lower.contains("blocks.ogg")) dur = 345.0;
        else if (lower.contains("music_disc.chirp") || lower.contains("chirp.ogg")) dur = 185.0;
        else if (lower.contains("music_disc.far") || lower.contains("far.ogg")) dur = 174.0;
        else if (lower.contains("music_disc.mall") || lower.contains("mall.ogg")) dur = 197.0;
        else if (lower.contains("music_disc.mellohi") || lower.contains("mellohi.ogg")) dur = 96.0;
        else if (lower.contains("music_disc.stal") || lower.contains("stal.ogg")) dur = 150.0;
        else if (lower.contains("music_disc.strad") || lower.contains("strad.ogg")) dur = 188.0;
        else if (lower.contains("music_disc.ward") || lower.contains("ward.ogg")) dur = 251.0;
        else if (lower.contains("music_disc.11") || lower.contains("11.ogg")) dur = 71.0;
        else if (lower.contains("music_disc.wait") || lower.contains("wait.ogg")) dur = 238.0;
        else if (lower.contains("music_disc.otherside") || lower.contains("otherside.ogg")) dur = 195.0;
        else if (lower.contains("music_disc.5") || lower.contains("5.ogg")) dur = 178.0;
        else if (lower.contains("music_disc.pigstep") || lower.contains("pigstep.ogg")) dur = 148.0;
        else if (lower.contains("music_disc.relic") || lower.contains("relic.ogg")) dur = 218.0;
        else if (lower.contains("music_disc.creator_music_box")) dur = 73.0;
        else if (lower.contains("music_disc.creator")) dur = 177.0;
        else if (lower.contains("music_disc.precipice")) dur = 299.0;
        else if (lower.contains("music_disc") || lower.contains("record")) dur = 180.0;
        else if (lower.contains("music") || lower.contains("ambient")) dur = 60.0;
        else if (lower.contains("explode") || lower.contains("blast") || lower.contains("thunder")) dur = 2.0;
        else if (lower.contains("click") || lower.contains("button") || lower.contains("ui") || lower.contains("hit")) dur = 0.5;
        else dur = 180.0;

        return dur;
    }
}