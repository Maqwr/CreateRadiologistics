package com.radiologistics.create.gui;

import com.radiologistics.create.Radiologistics;
import com.radiologistics.create.registry.ModCreativeModeTabs;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;

import java.lang.reflect.Field;

@EventBusSubscriber(modid = Radiologistics.MODID, value = Dist.CLIENT)
public final class CreativeTabBanner {
    public static final int WIDTH = 162;
    public static final int HEIGHT = 18;
    public static final int FRAMES = 16;
    private static final int FRAME_MILLIS = 110;
    private static final int GRID_X = 8;
    private static final int GRID_Y = 17;
    private static final int VISIBLE_ROWS = 5;
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(Radiologistics.MODID, "textures/gui/creative_banner.png");
    private static final int LABEL_BACKGROUND = 0xBB001E3C;
    private static final int LABEL_COLOR = 0xFFFFFFFF;
    private static final int LABEL_SHADE = 0xFFCCCCCC;
    private static final int LABEL_LIGHT_ROWS = 5;
    private static final BannerClock CLOCK = new BannerClock(FRAMES, FRAME_MILLIS);
    private static Field selectedTabField;
    private static Field scrollField;
    private static boolean lookupFailed;
    private static long lastMillis;

    private CreativeTabBanner() {}

    @SubscribeEvent
    public static void onForeground(ContainerScreenEvent.Render.Foreground event) {
        if (!(event.getContainerScreen() instanceof CreativeModeInventoryScreen screen)) {
            return;
        }
        if (selectedTab() != ModCreativeModeTabs.MAIN_TAB.get()) {
            return;
        }
        long now = Util.getMillis();
        long elapsed = lastMillis == 0 ? 0 : Math.min(now - lastMillis, 250);
        lastMillis = now;
        int row = -firstVisibleRow(screen);
        if (row < 0 || row >= VISIBLE_ROWS) {
            CLOCK.advance(false, elapsed);
            return;
        }
        int x = GRID_X;
        int y = GRID_Y + row * HEIGHT;
        int mouseX = event.getMouseX() - screen.getGuiLeft();
        int mouseY = event.getMouseY() - screen.getGuiTop();
        boolean hovered = mouseX >= x && mouseX < x + WIDTH && mouseY >= y && mouseY < y + HEIGHT;
        int frame = CLOCK.advance(hovered, elapsed);
        GuiGraphics graphics = event.getGuiGraphics();
        graphics.blit(TEXTURE, x, y, 0, frame * HEIGHT, WIDTH, HEIGHT, WIDTH, HEIGHT * FRAMES);
        Font font = Minecraft.getInstance().font;
        Component label = Component.translatable("gui.radiologistics.creative_banner");
        graphics.fill(x + 2, y + 2, x + font.width(label) + 8, y + HEIGHT - 2, LABEL_BACKGROUND);
        drawLabel(graphics, font, label, x + 5, y + 5, screen.getGuiLeft(), screen.getGuiTop());
    }

    private static void drawLabel(GuiGraphics graphics, Font font, Component text, int x, int y, int guiLeft, int guiTop) {
        graphics.drawString(font, text, x, y, LABEL_SHADE, true);
        graphics.pose().pushPose();
        graphics.pose().translate(0.0f, 0.0f, 1.0f);
        graphics.enableScissor(guiLeft + x, guiTop + y, guiLeft + x + font.width(text), guiTop + y + LABEL_LIGHT_ROWS);
        graphics.drawString(font, text, x, y, LABEL_COLOR, false);
        graphics.disableScissor();
        graphics.pose().popPose();
    }

    private static int firstVisibleRow(CreativeModeInventoryScreen screen) {
        CreativeModeInventoryScreen.ItemPickerMenu menu = screen.getMenu();
        int hiddenRows = (menu.items.size() + 8) / 9 - VISIBLE_ROWS;
        if (hiddenRows <= 0) {
            return 0;
        }
        float scroll = scrollOffset(screen);
        return Math.max((int) (scroll * hiddenRows + 0.5), 0);
    }

    private static float scrollOffset(CreativeModeInventoryScreen screen) {
        if (lookupFailed) {
            return 0;
        }
        try {
            if (scrollField == null) {
                scrollField = CreativeModeInventoryScreen.class.getDeclaredField("scrollOffs");
                scrollField.setAccessible(true);
            }
            return scrollField.getFloat(screen);
        } catch (ReflectiveOperationException | RuntimeException e) {
            lookupFailed = true;
            return 0;
        }
    }

    private static CreativeModeTab selectedTab() {
        try {
            if (selectedTabField == null) {
                selectedTabField = CreativeModeInventoryScreen.class.getDeclaredField("selectedTab");
                selectedTabField.setAccessible(true);
            }
            return (CreativeModeTab) selectedTabField.get(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }
}
