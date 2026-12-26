package com.radiologistics.create.devtest;

import com.radiologistics.create.registry.ModItems;
import net.createmod.ponder.foundation.PonderIndex;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@EventBusSubscriber(modid = "radiologistics", value = Dist.CLIENT)
public final class PonderCheck {
    private static final Logger LOG = LoggerFactory.getLogger("PONDERCHECK");
    private static final boolean ENABLED = Boolean.getBoolean("radiologistics.devtest.ponder");
    private static final String ONLY = System.getProperty("radiologistics.devtest.ponderOnly", "");
    private static final double[] MOMENTS = moments(System.getProperty("radiologistics.devtest.ponderMoments", ""));
    private static final Deque<Runnable> STEPS = new ArrayDeque<>();
    private static boolean worldRequested;
    private static boolean planned;
    private static int wait;
    private static int idle;
    private static int failures;
    private static PonderUI ui;

    private PonderCheck() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getInstance();
        if (!worldRequested && mc.level == null && mc.getOverlay() == null && mc.screen != null) {
            if (++idle < 40) return;
            worldRequested = true;
            LOG.info("[ponder] creating a world from {}", mc.screen.getClass().getSimpleName());
            createWorld(mc);
            return;
        }
        if (!planned && mc.level != null && mc.player != null) {
            planned = true;
            wait = 60;
            plan(mc);
            return;
        }
        if (!planned) return;
        if (wait > 0) {
            wait--;
            return;
        }
        Runnable step = STEPS.poll();
        if (step == null) return;
        try {
            step.run();
        } catch (Throwable t) {
            failures++;
            LOG.error("[ponder] FAIL step", t);
        }
    }

    private static void createWorld(Minecraft mc) {
        LevelSettings settings = new LevelSettings("ponder_check", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel("ponder_" + System.currentTimeMillis(), settings, new WorldOptions(0L, false, false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new net.minecraft.client.gui.screens.TitleScreen());
    }

    private static void plan(Minecraft mc) {
        List<ResourceLocation> items = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals("radiologistics") && PonderIndex.getSceneAccess().doScenesExistForId(id)) items.add(id);
        }
        STEPS.add(() -> {
            Set<String> seen = new HashSet<>();
            for (ResourceLocation id : items) {
                List<PonderScene> scenes;
                try {
                    scenes = PonderIndex.getSceneAccess().compile(id);
                } catch (Throwable t) {
                    failures++;
                    LOG.error("[ponder] FAIL compile {}", id, t);
                    continue;
                }
                for (PonderScene scene : scenes) {
                    if (!seen.add(scene.getId().toString())) continue;
                    try {
                        scene.seekToTime(scene.getTotalTime());
                        PonderWorldCheck.capture(scene, mc.level.registryAccess());
                        returning(scene);
                        LOG.info("[ponder] ok   {} ({} ticks, {} keyframes, \"{}\")", scene.getId(), scene.getTotalTime(), scene.getKeyframeCount(), scene.getTitle());
                    } catch (Throwable t) {
                        failures++;
                        LOG.error("[ponder] FAIL {}", scene.getId(), t);
                    }
                }
            }
            LOG.info("[ponder] {} scenes checked for {} items", seen.size(), items.size());
        });
        shoot(mc, ModItems.MAIN_COMPUTER.getId(), Integer.MAX_VALUE);
        for (ResourceLocation id : List.of(ModItems.RADIO_TRANSMITTER.getId(), ModItems.TRANSPARENT_SCREEN.getId(), ModItems.PILOT_HELMET.getId(),
                ModItems.SERVO_MOTOR.getId(), ModItems.SMART_OPTICAL_SENSOR.getId())) {
            shoot(mc, id, 1);
        }
        STEPS.add(() -> {
            mc.setScreen(null);
            PonderWorldCheck.plan(STEPS, ticks -> wait = ticks, PonderCheck::wanted);
            STEPS.add(() -> {
                LOG.info("[ponder] done, {} failures", failures + PonderWorldCheck.failures());
                mc.stop();
            });
        });
    }

    private static void shoot(Minecraft mc, ResourceLocation id, int limit) {
        int count = Math.min(limit, PonderIndex.getSceneAccess().compile(id).size());
        STEPS.add(() -> {
            ui = PonderUI.of(new ItemStack(BuiltInRegistries.ITEM.get(id)));
            mc.setScreen(ui);
            wait = 30;
        });
        for (int i = 0; i < count; i++) {
            int index = i;
            if (i > 0) {
                STEPS.add(() -> {
                    scroll(ui, true);
                    wait = 40;
                });
            }
            for (double moment : MOMENTS) {
                STEPS.add(() -> {
                    PonderScene scene = ui.getActiveScene();
                    if (skip(scene)) {
                        return;
                    }
                    int target = moment >= 1.0 ? scene.getTotalTime() - 45 : (int) (scene.getTotalTime() * moment);
                    if (target > scene.getCurrentTime()) {
                        ui.seekToTime(target);
                    }
                    wait = 12;
                });
                STEPS.add(() -> {
                    PonderScene scene = ui.getActiveScene();
                    if (skip(scene)) {
                        return;
                    }
                    String name = "ponder_" + id.getPath() + "_" + index + "_" + scene.getId().getPath() + "_" + Math.round(moment * 100) + ".png";
                    Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> LOG.info("[ponder] shot {}", name));
                    wait = 3;
                });
            }
        }
        if (count > 1) {
            revisit(mc, count);
        }
    }

    private static void revisit(Minecraft mc, int count) {
        for (int i = count - 1; i > 0; i--) {
            STEPS.add(() -> {
                scroll(ui, false);
                wait = 14;
            });
        }
        STEPS.add(() -> {
            scroll(ui, true);
            wait = 40;
        });
        STEPS.add(() -> {
            PonderScene scene = ui.getActiveScene();
            ui.seekToTime(Math.max(scene.getCurrentTime(), (int) (scene.getTotalTime() * 0.6)));
            wait = 12;
        });
        STEPS.add(() -> {
            String name = "ponder_again_" + ui.getActiveScene().getId().getPath() + ".png";
            Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), message -> LOG.info("[ponder] shot {}", name));
            wait = 3;
        });
    }

    private static void returning(PonderScene scene) {
        int time = (int) (scene.getTotalTime() * 0.6);
        scene.begin();
        scene.seekToTime(time);
        Map<String, Integer> before = visible(scene);
        for (int visit = 0; visit < 2; visit++) {
            scene.fadeOut();
            for (int i = 0; i < 12; i++) {
                scene.tick();
            }
            scene.begin();
            scene.seekToTime(time);
        }
        Map<String, Integer> after = visible(scene);
        if (!before.equals(after)) {
            failures++;
            LOG.error("[ponder] FAIL {} looks different after switching scenes back and forth: {} became {}", scene.getId(), before, after);
        }
    }

    private static Map<String, Integer> visible(PonderScene scene) {
        Map<String, Integer> count = new TreeMap<>();
        scene.forEach(element -> {
            if (element.isVisible()) {
                count.merge(element.getClass().getSimpleName(), 1, Integer::sum);
            }
        });
        return count;
    }

    private static double[] moments(String list) {
        if (list.isBlank()) {
            return new double[]{0.3, 0.55, 0.75, 0.9, 1.0};
        }
        return java.util.Arrays.stream(list.split(",")).map(String::trim).filter(v -> !v.isEmpty()).mapToDouble(Double::parseDouble).toArray();
    }

    private static boolean skip(PonderScene scene) {
        return !wanted(scene.getId().getPath());
    }

    static boolean wanted(String id) {
        if (ONLY.isEmpty()) {
            return true;
        }
        for (String part : ONLY.split(",")) {
            if (id.contains(part.trim())) {
                return true;
            }
        }
        return false;
    }

    private static void scroll(PonderUI screen, boolean forward) {
        try {
            Method method = PonderUI.class.getDeclaredMethod("scroll", boolean.class);
            method.setAccessible(true);
            method.invoke(screen, forward);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
