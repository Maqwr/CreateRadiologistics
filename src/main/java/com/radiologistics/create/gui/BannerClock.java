package com.radiologistics.create.gui;

public final class BannerClock {
    private final int frames;
    private final float frameMillis;
    private float position;

    public BannerClock(int frames, float frameMillis) {
        this.frames = frames;
        this.frameMillis = frameMillis;
    }

    public int advance(boolean hovered, long elapsedMillis) {
        if (hovered) {
            position = (position + Math.max(0, elapsedMillis) / frameMillis) % frames;
        }
        return frame();
    }

    public int frame() {
        return Math.floorMod((int) position, frames);
    }
}
