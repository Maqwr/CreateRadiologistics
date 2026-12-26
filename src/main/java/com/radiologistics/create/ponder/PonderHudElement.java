package com.radiologistics.create.ponder;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.radiologistics.create.gui.HelmetOverlayRenderer;
import net.createmod.ponder.api.element.PonderOverlayElement;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.PonderElementBase;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

final class PonderHudElement extends PonderElementBase implements PonderOverlayElement {
    private static final int WIDTH = 144;
    private static final int TITLE = 13;
    private static final int LEFT = 18;
    private static final int TOP = 90;
    private static final int SLIDE_TICKS = 10;
    private static final double MARGIN = 8.0;
    private final PonderScheme scheme;
    private final int height;
    private final BiConsumer<PonderScheme, PonderScene> feed;
    private List<JsonObject> gizmos = List.of();
    private int age;
    private float shown;
    private float shownBefore;

    PonderHudElement(PonderScheme scheme, int height, BiConsumer<PonderScheme, PonderScene> feed) {
        this.scheme = scheme;
        this.height = height;
        this.feed = feed;
        this.shown = height;
        this.shownBefore = height;
        setVisible(true);
    }

    private void show(String json) {
        List<JsonObject> parsed = new ArrayList<>();
        try {
            JsonElement root = JsonParser.parseString(json);
            if (root.isJsonArray()) {
                JsonArray array = root.getAsJsonArray();
                for (JsonElement element : array) {
                    if (element.isJsonObject()) {
                        JsonObject obj = element.getAsJsonObject();
                        String type = obj.has("type") ? obj.get("type").getAsString() : "2d";
                        if (type.equals("2d")) {
                            parsed.add(obj);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        parsed.sort((a, b) -> Integer.compare(layer(a), layer(b)));
        gizmos = parsed;
    }

    private static int layer(JsonObject obj) {
        return obj.has("layer") && obj.get("layer").isJsonPrimitive() ? obj.get("layer").getAsInt() : 0;
    }

    @Override
    public void tick(PonderScene scene) {
        age++;
        feed.accept(scheme, scene);
        scheme.tick();
        show(scheme.text("visor", "gizmos"));
        shownBefore = shown;
        shown += (neededHeight() - shown) * 0.3f;
    }

    private float neededHeight() {
        double needed = height;
        for (JsonObject obj : gizmos) {
            if (obj.has("shape") && obj.get("shape").getAsString().equals("rect") && obj.has("y") && obj.has("h")) {
                needed = Math.max(needed, obj.get("y").getAsDouble() + obj.get("h").getAsDouble() / 2.0 + MARGIN);
            }
        }
        return (float) needed;
    }

    @Override
    public void reset(PonderScene scene) {
        age = 0;
        shown = height;
        shownBefore = height;
    }

    @Override
    public void render(PonderScene scene, PonderUI screen, GuiGraphics graphics, float partialTicks) {
        Font font = Minecraft.getInstance().font;
        float slide = Math.min(1.0f, (age + partialTicks) / SLIDE_TICKS);
        slide = 1.0f - (1.0f - slide) * (1.0f - slide);
        int x = Math.round(LEFT - (1.0f - slide) * (WIDTH + 40));
        int y = TOP;
        int right = x + WIDTH;
        int bottom = y + Math.round(shownBefore + (shown - shownBefore) * partialTicks);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 500);
        graphics.fill(x - 2, y - TITLE - 2, right + 2, bottom + 2, 0xFF2B6F8F);
        graphics.fill(x - 1, y - TITLE - 1, right + 1, y - 1, 0xFF0C1A24);
        graphics.fillGradient(x - 1, y, right + 1, bottom + 1, 0xFF33526A, 0xFF1D3344);
        graphics.drawString(font, Component.translatable("item.radiologistics.pilot_helmet"), x + 4, y - TITLE + 1, 0xFF9FE8FF, false);
        graphics.enableScissor(x, y, right, bottom);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 1);
        for (JsonObject obj : gizmos) {
            try {
                HelmetOverlayRenderer.render2D(graphics, font, obj, 0.0, WIDTH, 0.0, bottom - y);
            } catch (Exception ignored) {
            }
        }
        graphics.flush();
        graphics.pose().popPose();
        graphics.disableScissor();
        graphics.pose().popPose();
    }
}
