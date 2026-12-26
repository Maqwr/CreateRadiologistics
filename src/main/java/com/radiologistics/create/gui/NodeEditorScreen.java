package com.radiologistics.create.gui;

import com.radiologistics.create.node.AlgoNode;
import com.radiologistics.create.node.NodeGraph;
import com.radiologistics.create.node.NodeGraph.NodeLink;
import com.radiologistics.create.node.nodes.*;
import com.radiologistics.create.network.SaveComputerGraphPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

public class NodeEditorScreen extends Screen {

    private static final int SIDEBAR_W  = 128;
    private static final int NODE_W     = 130;
    private static final int HDR_H      = 16;
    private static final int LABEL_LINE_H = 7;
    private static final int CAPTION_MAX_LINES = 2;
    private static final float CAPTION_SCALE = 0.75f;
    private final Map<String, List<String>> captionCache = new HashMap<>();
    private static final int ROW_H      = 14;
    private static final int PROP_H     = 18;

    private static class MaterialTheme {
        final int primary;
        final int highlight;
        final int shadow;
        final int bodyBg;
        final int headerBg;
        final int insetBg;

        MaterialTheme(int primary, int highlight, int shadow, int bodyBg, int headerBg, int insetBg) {
            this.primary = primary;
            this.highlight = highlight;
            this.shadow = shadow;
            this.bodyBg = bodyBg;
            this.headerBg = headerBg;
            this.insetBg = insetBg;
        }
    }

    private static final MaterialTheme THEME_ANDESITE = new MaterialTheme(0xFF7F8485, 0xFFACAFB0, 0xFF4A4D4E, 0xFF2A2C2D, 0xFF3E4041, 0xFF181A1B);
    private static final MaterialTheme THEME_COPPER   = new MaterialTheme(0xFFB76D55, 0xFFDCA28E, 0xFF85412A, 0xFF35201B, 0xFF512F25, 0xFF1D100D);
    private static final MaterialTheme THEME_BRASS    = new MaterialTheme(0xFFC8963E, 0xFFE9C583, 0xFF8C5F1C, 0xFF332617, 0xFF533F25, 0xFF1D150B);
    private static final MaterialTheme THEME_ZINC     = new MaterialTheme(0xFF4F6E80, 0xFF7CA0B5, 0xFF2C4452, 0xFF1A262E, 0xFF2B3E4B, 0xFF0E161B);
    private static final MaterialTheme THEME_OBSIDIAN = new MaterialTheme(0xFF5C3C6B, 0xFF8E659E, 0xFF3D214A, 0xFF1A111F, 0xFF2B1B34, 0xFF0F0914);
    private static final MaterialTheme THEME_ROSE     = new MaterialTheme(0xFFC97C8E, 0xFFECACBC, 0xFF964E5E, 0xFF3B2127, 0xFF58333D, 0xFF1F1014);
    private static final MaterialTheme THEME_REDSTONE = new MaterialTheme(0xFF9E2A2B, 0xFFC94A4C, 0xFF6B1516, 0xFF2D1415, 0xFF4A1E20, 0xFF1A0A0A);
    private static final MaterialTheme THEME_COMMENT  = new MaterialTheme(0xFF5F5A57, 0xFF85807D, 0xFF3C3836, 0xFF22201F, 0xFF3A3634, 0xFF141312);

    private MaterialTheme getThemeForType(String type) {
        return switch (type) {
            case "signal"                   -> THEME_ZINC;
            case "bool"                     -> THEME_COPPER;
            case "number"                   -> THEME_ANDESITE;
            case "text"                     -> THEME_BRASS;
            case "comment"                  -> THEME_COMMENT;
            case "equal","not","not_equal" -> THEME_COPPER;
            case "greater_than","less_than" -> THEME_COPPER;
            case "or","and"               -> THEME_COPPER;
            case "add","subtract","multiply","divide" -> THEME_ANDESITE;
            case "floor","sqrt","square"  -> THEME_ANDESITE;
            case "atan2"                  -> THEME_ANDESITE;
            case "invert","abs"           -> THEME_ANDESITE;
            case "sin","cos","tan","ctg","pos_to_rot","rot_to_pos","distance","random","degree_vector","pid"  -> THEME_ANDESITE;
            case "if"                     -> THEME_COPPER;
            case "redstone_output"        -> THEME_REDSTONE;
            case "jammer"                 -> THEME_REDSTONE;
            case "link_input","link_output" -> THEME_BRASS;
            case "gyroscope","gyroscope_position","gyroscope_target" -> THEME_OBSIDIAN;
            case "antenna_output" -> THEME_ZINC;
            case "variable","set_variable","get_list","set_list"-> THEME_ROSE;
            case "active_target","detected_objects","custom_target" -> THEME_OBSIDIAN;
            case "bool_viewer"            -> THEME_COPPER;
            case "number_viewer"          -> THEME_ANDESITE;
            case "text_viewer"            -> THEME_BRASS;
            case "display_link"           -> THEME_BRASS;
            case "text_split","text_join" -> THEME_BRASS;
            case "text_speak","sound_play","microphone","audio_play" -> THEME_BRASS;
            case "helmet_pos","helmet_rotation","helmet_screen","helmet_audioset","helmet_audio" -> THEME_BRASS;
            case "camera","screen","display_board","camera_screen","servo_rotation","servo_control","servo_angle","servo_bearing" -> THEME_BRASS;
            case "cannon_rot","cannon_info","cannon_ballistics" -> THEME_OBSIDIAN;
            case "gizmos_2d","gizmos_3d","gizmos_combine","gizmos_view" -> THEME_COPPER;
            default                       -> THEME_COMMENT;
        };
    }

    private static final String[][] CONSTANT_CARDS = {
        {"Bool",       "bool",            "T/F"},
        {"Comment",    "comment",         "//"},
        {"Number",     "number",          "#"},
        {"Text",       "text",            "\"\""},
    };

    private static final String[][] LOGIC_CARDS = {
        {"Equal",      "equal",           "="},
        {"Not",        "not",             "!"},
        {">",          "greater_than",    ">"},
        {"<",          "less_than",       "<"},
        {"And",        "and",             "&&"},
        {"Or",         "or",              "||"},
        {"If",         "if",              "?"},
    };

    private static final String[][] MATH_CARDS = {
        {"Add",        "add",             "+"},
        {"Subtract",   "subtract",        "−"},
        {"Multiply",   "multiply",        "×"},
        {"Divide",     "divide",          "÷"},
        {"Abs",        "abs",             "|x|"},
        {"Invert",     "invert",          "−x"},
        {"Floor",      "floor",           "⌊⌋"},
        {"Square",     "square",          "x²"},
        {"Sqrt",       "sqrt",            "√"},
        {"Sin",        "sin",             "sin"},
        {"Cos",        "cos",             "cos"},
        {"Tan",        "tan",             "tan"},
        {"Ctg",        "ctg",             "ctg"},
        {"Atan2",      "atan2",           "atan2"},
        {"Random",     "random",          "🎲"},
        {"Deg Vector", "degree_vector",   "∠"},
        {"Pos to rot", "pos_to_rot",      "⇄"},
        {"Rot to pos", "rot_to_pos",      "⇆"},
        {"Distance",   "distance",        "📏"},
        {"PID",        "pid",             "PID"},
        {"Custom Node", "custom",         "f(x)"},
    };

    private static final String[][] TEXT_CARDS = {
        {"Text Join",  "text_join",       "⧉"},
        {"Text Split", "text_split",      "✂"},
    };

    private static final String[][] VIEWER_CARDS = {
        {"Bool View",  "bool_viewer",     "👁B"},
        {"Num View",   "number_viewer",   "👁#"},
        {"Text View",  "text_viewer",     "👁T"},
    };

    private List<String[]> getSignalsCards() {
        List<String[]> list = new ArrayList<>();
        list.add(new String[]{"Signal", "signal", "📡"});
        if (connectedModules.contains("antenna")) {
            list.add(new String[]{"Send Signal", "antenna_output", "→"});
        }
        if (connectedModules.contains("jammer")) {
            list.add(new String[]{"Jammer", "jammer", "⚡"});
        }
        if (connectedModules.contains("network_controller")) {
            list.add(new String[]{"Active Target", "active_target", "⌖"});
            list.add(new String[]{"Detected Objects", "detected_objects", "⌖"});
            list.add(new String[]{"Custom Target", "custom_target", "🎯"});
        }
        return list;
    }

    private List<String[]> getLinkControllerCards() {
        List<String[]> list = new ArrayList<>();
        list.add(new String[]{"RS Output", "redstone_output", "RS"});
        if (connectedModules.contains("redstone_link")) {
            list.add(new String[]{"Link In", "link_input", "↓"});
            list.add(new String[]{"Link Out", "link_output", "↑"});
        }
        return list;
    }

    private List<String[]> getGyroscopeCards() {
        List<String[]> list = new ArrayList<>();
        if (connectedModules.contains("gyroscope")) {
            list.add(new String[]{"Gyroscope", "gyroscope", "⊕"});
            list.add(new String[]{"Gyro Position", "gyroscope_position", "⛖"});
            list.add(new String[]{"Gyro Target", "gyroscope_target", "◎"});
        }
        return list;
    }

    private List<String[]> getServoCards() {
        List<String[]> list = new ArrayList<>();
        if (connectedModules.contains("servo_motor")) {
            list.add(new String[]{"Servo rotation", "servo_rotation", "⟳"});
            list.add(new String[]{"Servo angle", "servo_angle", "∠"});
        }
        if (connectedModules.contains("servo_bearing")) {
            list.add(new String[]{"Servo Bearing", "servo_bearing", "↻"});
        }
        return list;
    }

    private List<String[]> getHelmetCards() {
        List<String[]> list = new ArrayList<>();
        if (connectedModules.contains("helmet")) {
            list.add(new String[]{"Helmet Pos", "helmet_pos", "⛗"});
            list.add(new String[]{"Helmet Rot", "helmet_rotation", "⚙"});
            list.add(new String[]{"Helmet Audio", "helmet_audioset", "🎧"});
            list.add(new String[]{"Helmet Screen", "helmet_screen", "☠"});
        }
        return list;
    }

    private List<String[]> getAudioCards() {
        List<String[]> list = new ArrayList<>();
        if (connectedModules.contains("audio")) {
            list.add(new String[]{"Audio Play", "audio_play", "🔊"});
            list.add(new String[]{"Microphone", "microphone", "🎙"});
            list.add(new String[]{"Link Stream", "sound_play", "🔗"});
            list.add(new String[]{"Text Stream", "text_speak", "📝"});
        }
        return list;
    }

    private List<String[]> getMediaCards() {
        List<String[]> list = new ArrayList<>();
        list.add(new String[]{"Display Link", "display_link", "DL"});
        if (connectedModules.contains("screen")) {
            list.add(new String[]{"Screen Node", "screen", "☐"});
        }
        if (connectedModules.contains("cassette_reader") || connectedModules.contains("camera")) {
            list.add(new String[]{"Cassette Reader", "camera", "📼"});
        }
        if (connectedModules.contains("screen") && (connectedModules.contains("cassette_reader") || connectedModules.contains("camera"))) {
            list.add(new String[]{"Camera Screen", "camera_screen", "📹"});
        }
        List<String> sortedDisplayBoards = connectedModules.stream()
                .filter(m -> m.startsWith("display_board_"))
                .sorted()
                .toList();
        for (String m : sortedDisplayBoards) {
            String coords = m.substring("display_board_".length()).replace('_', ',');
            String label = "Display Board " + coords;
            if (label.length() > 18) label = label.substring(0, 16) + "..";
            list.add(new String[]{label, m, "☐"});
        }
        return list;
    }

    private List<String[]> getCannonCards() {
        List<String[]> list = new ArrayList<>();
        if (connectedModules.contains("cannon_mount")) {
            list.add(new String[]{"Cannon Rot", "cannon_rot", "⚙"});
            list.add(new String[]{"Cannon Info", "cannon_info", "ℹ"});
            list.add(new String[]{"Cannon Ballistics", "cannon_ballistics", "🎯"});
        }
        return list;
    }

    private List<String[]> getGizmosCards() {
        List<String[]> list = new ArrayList<>();
        if (connectedModules.contains("helmet") || connectedModules.contains("screen")) {
            list.add(new String[]{"Shape", "shape", "■"});
            list.add(new String[]{"Color RGB", "color_rgb", "🎨"});
            list.add(new String[]{"Gizmos 2D", "gizmos_2d", "2D"});
            list.add(new String[]{"Gizmos 3D", "gizmos_3d", "3D"});
            list.add(new String[]{"Gizmos Comb", "gizmos_combine", "⧉"});
            list.add(new String[]{"Gizmos View", "gizmos_view", "👁"});
        }
        return list;
    }

    private final BlockPos   pos;
    public final NodeGraph  graph;
    private final Set<String> connectedModules = new HashSet<>();
    private final Set<String> visibleFallbackPorts = new HashSet<>();
    private final Map<String, Float> fallbackAnimWidths = new HashMap<>();
    private int jammerCount = 0;
    private final List<String> nodeOrder = new ArrayList<>();

    private double panX = 0, panY = 0, zoom = 1.0;

    private static final net.minecraft.resources.ResourceLocation BACKGROUND_TEX = net.minecraft.resources.ResourceLocation.parse("radiologistics:textures/gui/background.png");

    private String errorMessage = "";
    private long errorMessageExpiry = 0;

    private void showErrorMessage(String msg) {
        this.errorMessage = msg;
        this.errorMessageExpiry = System.currentTimeMillis() + 3000;
    }

    private int getJammerCount() {
        if (this.activeComputer != null) {
            int count = 0;
            for (String key : this.activeComputer.getLinkedModules().keySet()) {
                if (key.startsWith("jammer_")) {
                    count++;
                }
            }
            return count;
        }
        int count = 0;
        for (String key : this.connectedModules) {
            if (key.startsWith("jammer_")) {
                count++;
            }
        }
        return count > 0 ? count : this.jammerCount;
    }

    private List<Integer> getConnectedServoIndices() {
        List<Integer> list = new ArrayList<>();
        if (this.activeComputer != null) {
            for (String key : this.activeComputer.getLinkedModules().keySet()) {
                if (key.startsWith("servo_motor_")) {
                    try {
                        list.add(Integer.parseInt(key.substring("servo_motor_".length())));
                    } catch (NumberFormatException ignored) {}
                }
            }
        } else {
            for (String key : this.connectedModules) {
                if (key.startsWith("servo_motor_")) {
                    try {
                        list.add(Integer.parseInt(key.substring("servo_motor_".length())));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        Collections.sort(list);
        return list;
    }

    private List<Integer> getConnectedGyroIndices() {
        List<Integer> list = new ArrayList<>();
        if (this.activeComputer != null) {
            for (String key : this.activeComputer.getLinkedModules().keySet()) {
                if (key.startsWith("gyroscope_")) {
                    try {
                        list.add(Integer.parseInt(key.substring("gyroscope_".length())));
                    } catch (NumberFormatException ignored) {}
                }
            }
        } else {
            for (String key : this.connectedModules) {
                if (key.startsWith("gyroscope_")) {
                    try {
                        list.add(Integer.parseInt(key.substring("gyroscope_".length())));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        Collections.sort(list);
        return list;
    }

    private List<Integer> getConnectedScreenIndices() {
        List<Integer> list = new ArrayList<>();
        if (this.activeComputer != null) {
            for (String key : this.activeComputer.getLinkedModules().keySet()) {
                if (key.startsWith("screen_")) {
                    try {
                        list.add(Integer.parseInt(key.substring("screen_".length())));
                    } catch (NumberFormatException ignored) {}
                }
            }
        } else {
            for (String key : this.connectedModules) {
                if (key.startsWith("screen_")) {
                    try {
                        list.add(Integer.parseInt(key.substring("screen_".length())));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        Collections.sort(list);
        return list;
    }

    private List<Integer> getConnectedDisplayLinkIndices() {
        List<Integer> list = new ArrayList<>();
        if (this.activeComputer != null) {
            for (String key : this.activeComputer.getLinkedModules().keySet()) {
                if (key.startsWith("display_link_")) {
                    try {
                        list.add(Integer.parseInt(key.substring("display_link_".length())));
                    } catch (NumberFormatException ignored) {}
                }
            }
        } else {
            for (String key : this.connectedModules) {
                if (key.startsWith("display_link_")) {
                    try {
                        list.add(Integer.parseInt(key.substring("display_link_".length())));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        if (list.isEmpty() && (this.connectedModules.contains("display_link") || (this.activeComputer != null && this.activeComputer.isDisplayLinkConnected()))) {
            list.add(0);
        }
        Collections.sort(list);
        return list;
    }

    private List<Integer> getConnectedCameraIndices() {
        List<Integer> list = new ArrayList<>();
        if (this.activeComputer != null) {
            for (String key : this.activeComputer.getLinkedModules().keySet()) {
                if (key.startsWith("camera_")) {
                    try {
                        list.add(Integer.parseInt(key.substring("camera_".length())));
                    } catch (NumberFormatException ignored) {}
                }
            }
        } else {
            for (String key : this.connectedModules) {
                if (key.startsWith("camera_")) {
                    try {
                        list.add(Integer.parseInt(key.substring("camera_".length())));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        if (list.isEmpty() && (this.connectedModules.contains("camera") || this.connectedModules.contains("cassette_reader"))) {
            list.add(0);
        }
        Collections.sort(list);
        return list;
    }

    private List<Integer> getConnectedCannonIndices() {
        List<Integer> list = new ArrayList<>();
        if (this.activeComputer != null) {
            for (String key : this.activeComputer.getLinkedModules().keySet()) {
                if (key.startsWith("cannon_mount_")) {
                    try {
                        list.add(Integer.parseInt(key.substring("cannon_mount_".length())));
                    } catch (NumberFormatException ignored) {}
                }
            }
        } else {
            for (String key : this.connectedModules) {
                if (key.startsWith("cannon_mount_")) {
                    try {
                        list.add(Integer.parseInt(key.substring("cannon_mount_".length())));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        if (list.isEmpty() && (this.connectedModules.contains("cannon_mount") || (this.activeComputer != null && this.activeComputer.getCannonMountPos(0) != null))) {
            list.add(0);
        }
        Collections.sort(list);
        return list;
    }

    private List<Integer> getConnectedServoBearingIndices() {
        List<Integer> list = new ArrayList<>();
        if (this.activeComputer != null) {
            for (String key : this.activeComputer.getLinkedModules().keySet()) {
                if (key.startsWith("servo_bearing_")) {
                    try {
                        list.add(Integer.parseInt(key.substring("servo_bearing_".length())));
                    } catch (NumberFormatException ignored) {}
                }
            }
        } else {
            for (String key : this.connectedModules) {
                if (key.startsWith("servo_bearing_")) {
                    try {
                        list.add(Integer.parseInt(key.substring("servo_bearing_".length())));
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        if (list.isEmpty() && (this.connectedModules.contains("servo_bearing") || (this.activeComputer != null && this.activeComputer.getServoBearingPos(0) != null))) {
            list.add(0);
        }
        Collections.sort(list);
        return list;
    }

    private boolean isBooleanPort(AlgoNode node, String port) {
        String lowerPort = port.toLowerCase();
        if (lowerPort.equals("cond") || lowerPort.equals("active") || lowerPort.equals("enable")
            || lowerPort.equals("enabled") || lowerPort.equals("play") || lowerPort.equals("stop")
            || lowerPort.equals("trigger") || lowerPort.equals("loop") || lowerPort.equals("is_assembled") || lowerPort.equals("is_loaded") || lowerPort.equals("in_range")) {
            return true;
        }
        if (node instanceof com.radiologistics.create.node.nodes.PidNode
            && (lowerPort.equals("angle") || lowerPort.equals("reset"))) {
            return true;
        }
        if (node instanceof com.radiologistics.create.node.nodes.AndNode
            || node instanceof com.radiologistics.create.node.nodes.OrNode
            || node instanceof com.radiologistics.create.node.nodes.InvertNode) {
            return true;
        }
        String val = node.getDefaultPortValues().getOrDefault(port, "").toLowerCase();
        return val.equals("true") || val.equals("false");
    }

    private void hideEmptyFallbackPorts(String exemptKey) {
        List<String> toRemove = new ArrayList<>();
        for (String key : visibleFallbackPorts) {
            if (key.equals(exemptKey)) continue;
            int colon = key.indexOf(':');
            if (colon != -1) {
                String nid = key.substring(0, colon);
                String pn = key.substring(colon + 1);

                boolean editingPort = nid.equals(inlineNodeId) && inlineActive && ("port_val:" + pn).equals(inlineField);
                if (!editingPort) {
                    AlgoNode node = graph.getNodes().get(nid);
                    if (node != null) {
                        String val = node.getDefaultPortValues().getOrDefault(pn, "");
                        if (val.isEmpty()) {
                            toRemove.add(key);
                        }
                    } else {
                        toRemove.add(key);
                    }
                }
            }
        }
        visibleFallbackPorts.removeAll(toRemove);
    }

    private void clampPan() {
        int viewportW = this.width - SIDEBAR_W;
        int viewportH = this.height - 28;
        double bgW = 5120.0;
        double bgH = 3200.0;

        double minPanX = -bgW * zoom + viewportW;
        double maxPanX = 0;
        if (minPanX > maxPanX) {
            panX = (viewportW - bgW * zoom) / 2.0;
        } else {
            panX = Math.max(minPanX, Math.min(maxPanX, panX));
        }

        double minPanY = -bgH * zoom + viewportH;
        double maxPanY = 0;
        if (minPanY > maxPanY) {
            panY = (viewportH - bgH * zoom) / 2.0;
        } else {
            panY = Math.max(minPanY, Math.min(maxPanY, panY));
        }
    }

    private AlgoNode selectedNode = null;
    private NodeLink  selectedLink = null;
    private String    selectedVar  = null;
    private final Set<String> selectedNodeIds = new HashSet<>();

    private final List<CompoundTag> undoHistory = new ArrayList<>();
    private final List<CompoundTag> redoHistory = new ArrayList<>();
    private static final int MAX_UNDO_STATES = 50;
    private boolean isDirty = false;
    private int autosaveTimer = 0;

    private CompoundTag clipboardTag = null;
    private int pasteOffsetCount = 0;

    private boolean isBoxSelecting = false;
    private double boxSelectStartX = 0, boxSelectStartY = 0;
    private double boxSelectEndX = 0, boxSelectEndY = 0;

    private boolean showQuickSearch = false;
    private double quickSearchX = 0, quickSearchY = 0;
    private EditBox quickSearchBox;
    private final List<String[]> quickSearchMatches = new ArrayList<>();

    private static class SearchableNode {
        final String name;
        final String type;
        final String icon;
        SearchableNode(String name, String type, String icon) {
            this.name = name;
            this.type = type;
            this.icon = icon;
        }
    }

    private boolean showHelpOverlay = false;

    private AlgoNode dragging   = null;
    private double   dragOffX, dragOffY;
    private CompoundTag dragStartState = null;

    private boolean isPanning  = false;
    private double  panStartX, panStartY;

    private String  wireSrcId  = null;
    private String  wireSrcPort = null;
    private boolean wireSrcOut = false;
    private double  wireDragCX, wireDragCY;

    private double leftScrollY = 0;

    private EditBox inlineBox;
    private String  inlineNodeId = null;
    private String  inlineField  = null;
    private String  inlineVarName = null;
    private boolean inlineActive = false;
    private long lastNodeClickTime = 0;
    private double lastNodeClickX = 0;
    private double lastNodeClickY = 0;
    private final java.util.Set<String> expandedTextNodes = new java.util.HashSet<>();
    private com.radiologistics.create.block.MainComputerBlockEntity activeComputer = null;

    private boolean  wKeyDown                 = false;
    private boolean  wKeyReleasedSinceLastClose = true;
    private long     ponderOpenTime           = 0;
    private AlgoNode ponderHoveredNode        = null;
    private String   ponderHoveredType        = null;
    private long     ponderHoldStart          = 0;
    private int      ponderHoveredCardY       = -1;

    private boolean  ponderOpen               = false;
    private String   ponderOpenType           = null;
    private double   ponderTimelineElapsedTime = 0.0;
    private long     ponderLastUpdateNano     = 0;
    private boolean  ponderPaused             = false;
    private boolean  isScrubberDragging       = false;

    private boolean  renderingPonderScene     = false;
    private List<PonderWire> currentPonderWires = new ArrayList<>();
    private final List<PonderChapter> currentPonderChapters = new ArrayList<>();
    private double   lastMouseX               = 0;
    private double   lastMouseY               = 0;
    private String   lastHoveredSidebarType   = null;
    private int      lastHoveredSidebarY      = -1;
    private AlgoNode ponderOpenNode           = null;

    private String   hoveredPortNodeId        = null;
    private String   hoveredPortName          = null;
    private boolean  hoveredPortIsOutput      = false;
    private long     hoveredPortStartTime     = 0L;

    private static final double TOTAL_TIMELINE_DURATION_MS = 24000.0;

    private boolean showFileDialog = false;
    private boolean fileDialogExport = true;
    private String fileDialogError = "";
    private final List<String> availableSchemes = new ArrayList<>();
    private int selectedSchemeIndex = -1;
    private double schemeScrollOffset = 0;
    private long lastClickTime = 0;
    private int lastClickedIndex = -1;
    private boolean draggingSchemeScrollbar = false;
    private static final String EXAMPLE_PREFIX = "example:";
    private boolean draggingSidebarScrollbar = false;

    private int activeFreqSlot = 0;
    private boolean initializedPan = false;

    public NodeEditorScreen(BlockPos pos, NodeGraph graph, CompoundTag graphNBT) {
        super(Component.literal("Node Editor"));
        this.pos   = pos;
        this.graph = graph;
        if (graphNBT.contains("connectedModules")) {
            var list = graphNBT.getList("connectedModules", 8);
            for (int i = 0; i < list.size(); i++) connectedModules.add(list.getString(i));
        }
        if (graphNBT.contains("jammerCount")) {
            this.jammerCount = graphNBT.getInt("jammerCount");
        }
        if (graphNBT.contains("displayLinkTexts")) {
            CompoundTag dlTexts = graphNBT.getCompound("displayLinkTexts");
            for (AlgoNode node : graph.getNodes().values()) {
                if (node instanceof com.radiologistics.create.node.nodes.DisplayLinkNode dln) {
                    String key = String.valueOf(dln.getLinkIndex());
                    if (dlTexts.contains(key)) {
                        dln.setLastText(dlTexts.getString(key));
                    } else if (dln.getLinkIndex() == 0 && graphNBT.contains("displayLinkText")) {
                        dln.setLastText(graphNBT.getString("displayLinkText"));
                    }
                }
            }
        } else if (graphNBT.contains("displayLinkText")) {
            String dlText = graphNBT.getString("displayLinkText");
            for (AlgoNode node : graph.getNodes().values()) {
                if (node instanceof com.radiologistics.create.node.nodes.DisplayLinkNode dln) {
                    dln.setLastText(dlText);
                }
            }
        }

        double maxX = 0;
        double maxY = 0;
        for (AlgoNode node : graph.getNodes().values()) {
            if (node.getX() > maxX) maxX = node.getX();
            if (node.getY() > maxY) maxY = node.getY();
        }
        if (!graph.getNodes().isEmpty() && maxX < 2000 && maxY < 1500) {
            for (AlgoNode node : graph.getNodes().values()) {
                node.setPos(node.getX() + 2560, node.getY() + 1600);
            }
        }
    }

    @Override
    protected void init() {
        super.init();
        if (nodeOrder.isEmpty()) {
            nodeOrder.addAll(graph.getNodes().keySet());
        }
        if (!initializedPan) {
            int viewportW = this.width - SIDEBAR_W;
            int viewportH = this.height - 28;
            panX = viewportW / 2.0 - 2560.0 * zoom;
            panY = viewportH / 2.0 - 1600.0 * zoom;
            initializedPan = true;
        }
        clampPan();

        inlineBox = new EditBox(this.font, -600, -600, 110, 12, Component.empty());
        inlineBox.setMaxLength(256);
        inlineBox.visible = false;
        inlineBox.setBordered(false);
        inlineBox.setResponder(this::onInlineChange);
        this.addRenderableWidget(inlineBox);

        quickSearchBox = new EditBox(this.font, -600, -600, 120, 12, Component.empty());
        quickSearchBox.setMaxLength(32);
        quickSearchBox.visible = false;
        quickSearchBox.setBordered(false);
        quickSearchBox.setTextColor(0x00000000);
        quickSearchBox.setResponder(this::onQuickSearchChange);
        this.addRenderableWidget(quickSearchBox);
    }

    @Override
    public void tick() {
        super.tick();
        if (isDirty && dragging == null && isPanning == false && !isBoxSelecting) {
            autosaveTimer++;
            if (autosaveTimer >= 40) {
                autosave();
            }
        }
    }

    private void autosave() {
        if (isDirty) {
            PacketDistributor.sendToServer(new SaveComputerGraphPacket(pos, graph.toNBT()));
            isDirty = false;
            autosaveTimer = 0;
        }
    }

    @Override
    public void onClose() {
        autosave();
        hoveredPortNodeId = null;
        hoveredPortName = null;
        hoveredPortStartTime = 0L;
        super.onClose();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {

    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        lastMouseX = mx;
        lastMouseY = my;

        long windowHandle = net.minecraft.client.Minecraft.getInstance().getWindow().getWindow();
        boolean wPhysicallyDown = com.mojang.blaze3d.platform.InputConstants.isKeyDown(windowHandle, 87);
        try {
            int boundKey = net.minecraft.client.Minecraft.getInstance().options.keyUp.getKey().getValue();
            if (boundKey > 0 && boundKey < 500) {
                wPhysicallyDown |= com.mojang.blaze3d.platform.InputConstants.isKeyDown(windowHandle, boundKey);
            }
        } catch (Exception ignored) {}

        if (!wPhysicallyDown) {
            wKeyReleasedSinceLastClose = true;
        }

        wKeyDown = wPhysicallyDown && !inlineActive && !showFileDialog && wKeyReleasedSinceLastClose;

        if (ponderOpen) {
            long now = System.nanoTime();
            if (ponderLastUpdateNano == 0) {
                ponderLastUpdateNano = now;
            }
            if (!ponderPaused && !isScrubberDragging) {
                double deltaMs = (now - ponderLastUpdateNano) / 1_000_000.0;
                ponderTimelineElapsedTime += deltaMs;
                if (ponderTimelineElapsedTime >= TOTAL_TIMELINE_DURATION_MS) {
                    ponderTimelineElapsedTime = 0.0;
                }
            }
            ponderLastUpdateNano = now;
        } else {
            ponderLastUpdateNano = 0;
        }

        if (wKeyDown && !ponderOpen) {

            if (ponderHoveredNode == null && ponderHoveredType == null) {
                detectPonderHover(mx, my);
            }

            boolean valid = false;
            if (ponderHoveredNode != null) {
                double cmx = toCanvasX(mx);
                double cmy = toCanvasY(my);
                int nh = nodeHeight(ponderHoveredNode);
                if (cmx >= ponderHoveredNode.getX() && cmx <= ponderHoveredNode.getX() + NODE_W
                 && cmy >= ponderHoveredNode.getY() && cmy <= ponderHoveredNode.getY() + nh) {
                    valid = true;
                }
            } else if (ponderHoveredType != null) {
                if (mx < SIDEBAR_W && lastHoveredSidebarType != null && lastHoveredSidebarType.equals(ponderHoveredType)) {
                    valid = true;
                }
            }
            if (!valid) {
                ponderHoveredNode = null;
                ponderHoveredType = null;
                ponderHoldStart = 0;
                ponderHoveredCardY = -1;
            }
        } else if (!wKeyDown) {
            ponderHoveredNode = null;
            ponderHoveredType = null;
            ponderHoldStart = 0;
            ponderHoveredCardY = -1;
        }

        if (ponderHoldStart > 0 && !ponderOpen) {
            double elapsed = System.currentTimeMillis() - ponderHoldStart;
            if (elapsed >= 1000.0) {
                ponderOpen = true;
                ponderOpenTime = System.currentTimeMillis();
                ponderOpenType = (ponderHoveredNode != null) ? ponderHoveredNode.getType() : ponderHoveredType;
                ponderTimelineElapsedTime = 0.0;
                ponderLastUpdateNano = System.nanoTime();
                ponderPaused = false;
                ponderOpenNode = ponderHoveredNode;
                initPonderChapters(ponderOpenType, ponderHoveredNode);
                ponderHoveredNode = null;
                ponderHoveredType = null;
                ponderHoldStart = 0;
                ponderHoveredCardY = -1;

                wKeyDown = false;
            }
        }

        g.fill(0, 0, this.width, this.height, 0xFF0C0C0C);

        try {
            net.minecraft.client.player.LocalPlayer player = net.minecraft.client.Minecraft.getInstance().player;
            net.minecraft.world.level.Level level = player != null ? player.level() : net.minecraft.client.Minecraft.getInstance().level;

            net.minecraft.world.level.block.entity.BlockEntity be = null;
            if (level != null && this.pos != null) {
                be = com.radiologistics.create.block.MainComputerBlockEntity.resolveBlockEntity(level, this.pos);
            }

            com.radiologistics.create.block.MainComputerBlockEntity computer =
                (be instanceof com.radiologistics.create.block.MainComputerBlockEntity mc) ? mc : null;
            this.activeComputer = computer;

            this.graph.evaluate(new com.radiologistics.create.node.EvaluationContext(
                level,
                this.pos,
                computer,
                this.graph
            ));
        } catch (Exception ignored) {}

        int cx0 = SIDEBAR_W, cy0 = 0, cx1 = this.width, cy1 = this.height;
        g.fill(cx0, cy0, cx1, cy1, 0xFF0D141C);
        g.flush();

        double minCX = -panX / zoom;
        double maxCX = (this.width - SIDEBAR_W - panX) / zoom;
        double minCY = -panY / zoom;
        double maxCY = (this.height - 28 - panY) / zoom;

        g.pose().pushPose();
        g.pose().translate(panX + SIDEBAR_W, panY, 0);
        g.pose().scale((float)zoom, (float)zoom, 1.0f);

        g.pose().pushPose();
        g.pose().translate(0, 0, 0.5f);
        g.fill(0, 0, 5120, 3200, 0xFF2A2826);
        drawCreateGridAndRivetPatterns(g);
        g.flush();
        g.pose().popPose();

        g.pose().pushPose();
        g.pose().translate(0, 0, 5.0f);
        for (NodeLink link : graph.getLinks()) {
            AlgoNode from = graph.getNodes().get(link.fromNode());
            AlgoNode to   = graph.getNodes().get(link.toNode());
            if (from == null || to == null) continue;
            double[] op = portCanvasPos(from, link.fromPort(), true);
            double[] ip = portCanvasPos(to,   link.toPort(),   false);

            double wx1 = Math.min(op[0], ip[0]) - 10;
            double wx2 = Math.max(op[0], ip[0]) + 10;
            double wy1 = Math.min(op[1], ip[1]) - 10;
            double wy2 = Math.max(op[1], ip[1]) + 10;
            if (wx2 >= minCX && wx1 <= maxCX && wy2 >= minCY && wy1 <= maxCY) {
                boolean sel = link.equals(selectedLink);
                if (sel) drawBezierCanvas(g, op[0], op[1], ip[0], ip[1], 0xFFFFA500);
                else     drawRsWireCanvas(g, op[0], op[1], ip[0], ip[1]);
            }
        }
        g.flush();
        g.pose().popPose();

        String foundPortNodeId = null;
        String foundPortName = null;
        boolean foundPortIsOutput = false;

        if (mx >= SIDEBAR_W && mx <= this.width && my >= 0 && my < this.height - 28
                && !ponderOpen && !showFileDialog && !showHelpOverlay && !showQuickSearch
                && wireSrcId == null && dragging == null && !isPanning && !isBoxSelecting) {

            double cmx = toCanvasX(mx);
            double cmy = toCanvasY(my);

            for (int idx = nodeOrder.size() - 1; idx >= 0; idx--) {
                String id = nodeOrder.get(idx);
                AlgoNode node = graph.getNodes().get(id);
                if (node == null || node instanceof com.radiologistics.create.node.nodes.CommentNode) continue;

                double nx = node.getX();
                double ny = node.getY();
                double nw = NODE_W;
                double nh = nodeHeight(node);

                if (cmx < nx - 8 || cmx > nx + nw + 8 || cmy < ny || cmy > ny + nh) {
                    continue;
                }

                List<String> ins = node.getInputPorts();
                for (int i = 0; i < ins.size(); i++) {
                    String pn = ins.get(i);
                    double[] pp = portCanvasPos(node, pn, false);
                    double sx = toSX(pp[0]);
                    double sy = toSY(pp[1]);
                    double sDist2 = (mx - sx) * (mx - sx) + (my - sy) * (my - sy);

                    double rowY0 = ny + headerH(node) + 3 + i * ROW_H;
                    double rowY1 = rowY0 + ROW_H;
                    boolean inRow = (cmx >= nx - 6 && cmx < nx + nw / 2.0 && cmy >= rowY0 && cmy < rowY1);

                    if (sDist2 <= 64 || inRow) {
                        foundPortNodeId = node.getId();
                        foundPortName = pn;
                        foundPortIsOutput = false;
                        break;
                    }
                }
                if (foundPortNodeId != null) break;

                List<String> outs = node.getOutputPorts();
                for (int i = 0; i < outs.size(); i++) {
                    String pn = outs.get(i);
                    double[] pp = portCanvasPos(node, pn, true);
                    double sx = toSX(pp[0]);
                    double sy = toSY(pp[1]);
                    double sDist2 = (mx - sx) * (mx - sx) + (my - sy) * (my - sy);

                    double rowY0 = ny + headerH(node) + 3 + i * ROW_H;
                    double rowY1 = rowY0 + ROW_H;
                    boolean inRow = (cmx >= nx + nw / 2.0 && cmx <= nx + nw + 6 && cmy >= rowY0 && cmy < rowY1);

                    if (sDist2 <= 64 || inRow) {
                        foundPortNodeId = node.getId();
                        foundPortName = pn;
                        foundPortIsOutput = true;
                        break;
                    }
                }
                if (foundPortNodeId != null) break;

                if (cmx >= nx && cmx <= nx + nw && cmy >= ny && cmy <= ny + nh) {
                    break;
                }
            }
        }

        if (foundPortNodeId != null) {
            if (!foundPortNodeId.equals(hoveredPortNodeId) || !foundPortName.equals(hoveredPortName) || foundPortIsOutput != hoveredPortIsOutput) {
                hoveredPortNodeId = foundPortNodeId;
                hoveredPortName = foundPortName;
                hoveredPortIsOutput = foundPortIsOutput;
                hoveredPortStartTime = System.currentTimeMillis();
            }
        } else {
            hoveredPortNodeId = null;
            hoveredPortName = null;
            hoveredPortStartTime = 0L;
        }

        float z = 10.0f;
        for (String id : nodeOrder) {
            AlgoNode node = graph.getNodes().get(id);
            if (node != null) {
                int nh = nodeHeight(node);

                if (node.getX() + NODE_W >= minCX && node.getX() <= maxCX &&
                    node.getY() + nh >= minCY && node.getY() <= maxCY) {
                    renderNode(g, node, z);
                }
                z += 0.1f;
            }
        }

        if (wireSrcId != null) {
            AlgoNode src = graph.getNodes().get(wireSrcId);
            if (src != null) {
                g.pose().pushPose();
                g.pose().translate(0, 0, z + 2.0f);
                com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
                double[] sp = portCanvasPos(src, wireSrcPort, wireSrcOut);
                if (wireSrcOut) {
                    drawBezierCanvas(g, sp[0], sp[1], wireDragCX, wireDragCY, 0xFFFFA500);
                } else {
                    drawBezierCanvas(g, wireDragCX, wireDragCY, sp[0], sp[1], 0xFFFFA500);
                }
                g.flush();
                com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
                g.pose().popPose();
            }
        }

        if (isBoxSelecting) {
            g.pose().pushPose();
            g.pose().translate(0, 0, z + 5.0f);
            com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
            double minX = Math.min(boxSelectStartX, boxSelectEndX);
            double maxX = Math.max(boxSelectStartX, boxSelectEndX);
            double minY = Math.min(boxSelectStartY, boxSelectEndY);
            double maxY = Math.max(boxSelectStartY, boxSelectEndY);
            g.fill((int)minX, (int)minY, (int)maxX, (int)maxY, 0x224F85C8);
            int border = 0x884F85C8;
            g.fill((int)minX, (int)minY, (int)maxX, (int)minY + 1, border);
            g.fill((int)minX, (int)maxY - 1, (int)maxX, (int)maxY, border);
            g.fill((int)minX, (int)minY, (int)minX + 1, (int)maxY, border);
            g.fill((int)maxX - 1, (int)minY, (int)maxX, (int)maxY, border);
            g.flush();
            com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();
            g.pose().popPose();
        }

        g.flush();
        g.pose().popPose();

        g.pose().pushPose();
        g.pose().translate(0, 0, 4000.0f);
        g.fill(0, 0, SIDEBAR_W - 4, this.height, 0xFF2E2A28);
        g.fill(SIDEBAR_W - 3, 0, SIDEBAR_W, this.height, 0xFFC8963E);
        g.fill(SIDEBAR_W - 4, 0, SIDEBAR_W - 3, this.height, 0xFFE5B869);
        g.fill(SIDEBAR_W, 0, SIDEBAR_W + 1, this.height, 0xFF84581C);
        renderSidebarCards(g, mx, my);
        g.flush();
        g.pose().popPose();

        g.pose().pushPose();
        g.pose().translate(0, 0, 4500.0f);
        g.fill(0, 0, SIDEBAR_W - 3, 22, 0xFFC8963E);
        g.fill(0, 0, SIDEBAR_W - 3, 1, 0xFFE5B869);
        g.fill(0, 21, SIDEBAR_W - 3, 22, 0xFF84581C);
        g.drawString(this.font, tr("radiologistics.gui.blocks", "§6§lБЛОКИ", "§6§lБЛОКИ", "§6§lBLOCKS"), 8, 7, 0xFFFFEAA0);
        g.flush();
        g.pose().popPose();

        g.pose().pushPose();
        g.pose().translate(0, 0, 4000.0f);
        int by0 = this.height - 28;

        g.fill(SIDEBAR_W, by0, this.width, this.height, 0xFF2A2C2D);

        g.fill(SIDEBAR_W, by0, this.width, by0 + 1, 0xFF141312);
        g.fill(SIDEBAR_W, by0 + 1, this.width, by0 + 2, 0xFFE9C583);
        g.fill(SIDEBAR_W, by0 + 2, this.width, by0 + 3, 0xFFC8963E);
        g.fill(SIDEBAR_W, by0 + 3, this.width, by0 + 4, 0xFF8C5F1C);

        if (selectedNode != null) {
            g.drawString(this.font, tr("radiologistics.gui.delete_node", "§c[X] Видалити ноду", "§c[X] Удалить ноду", "§c[X] Delete node"), cx0 + 6, this.height - 22, 0xFFFF6666);
            g.drawString(this.font, tr("radiologistics.gui.to_ponder", "§6[W] Довідник", "§6[W] Справка", "§6[W] to ponder"), cx0 + 6, this.height - 11, 0xFFFFD700);
        } else if (selectedLink != null) {
            g.drawString(this.font, tr("radiologistics.gui.delete_wire", "§c[X] Видалити дріт", "§c[X] Удалить провод", "§c[X] Delete wire"), cx0 + 6, this.height - 17, 0xFFFF6666);
        } else {
            g.drawString(this.font, tr("radiologistics.gui.to_ponder", "§6[W] Довідник", "§6[W] Справка", "§6[W] to ponder"), cx0 + 6, this.height - 17, 0xFFFFD700);
        }

        drawCreateButton(g, tr("radiologistics.gui.btn_export", "Експорт", "Экспорт", "Export"), this.width - 250, this.height - 23, 54, 18, mx, my, false);
        drawCreateButton(g, tr("radiologistics.gui.btn_import", "Імпорт", "Импорт", "Import"), this.width - 190, this.height - 23, 54, 18, mx, my, false);
        drawCreateButton(g, tr("radiologistics.gui.btn_save", "Зберегти", "Сохранить", "Save"),   this.width - 130, this.height - 23, 54, 18, mx, my, true);
        drawCreateButton(g, tr("radiologistics.gui.btn_cancel", "Скасувати", "Отмена", "Cancel"), this.width - 70,  this.height - 23, 54, 18, mx, my, false);

        g.flush();
        g.pose().popPose();

        if (selectedNode instanceof LinkInputNode || selectedNode instanceof LinkOutputNode) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 4300.0f);
            renderHotbar(g);
            g.flush();
            g.pose().popPose();
        }

        if (showFileDialog) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 5800.0f);
            int w = 250;
            int h = 200;
            int x = (this.width - w) / 2;
            int y = (this.height - h) / 2;

            drawBeveledPlate(g, x, y, w, h, THEME_BRASS, false);

            drawRivet(g, x + 5, y + 5);
            drawRivet(g, x + w - 7, y + 5);
            drawRivet(g, x + 5, y + h - 7);
            drawRivet(g, x + w - 7, y + h - 7);

            String title = fileDialogExport
                ? tr("radiologistics.gui.export_scheme", "Експорт схеми", "Экспорт схемы", "Export Scheme")
                : tr("radiologistics.gui.import_scheme", "Імпорт схеми", "Импорт схемы", "Import Scheme");
            int twTitle = this.font.width(title);
            g.drawString(this.font, title, x + (w - twTitle) / 2, y + 6, 0xFFFFD700);

            int insetX = x + 8;
            int insetY = y + 18;
            int insetW = w - 16;
            int insetH = h - 52;
            drawInsetPanel(g, insetX, insetY, insetW, insetH, THEME_ANDESITE);

            if (fileDialogExport) {
                g.drawString(this.font, tr("radiologistics.gui.enter_name", "Введіть назву:", "Введите название:", "Enter name:"), insetX + 6, insetY + 6, 0xFFACAFB0);

                g.fill(insetX + 6, insetY + 16, insetX + insetW - 6, insetY + 30, 0xFF141312);
                g.fill(insetX + 7, insetY + 17, insetX + insetW - 7, insetY + 29, 0xFF0D0C0B);
            }

            int[] list = schemeListArea();
            int lx = list[0];
            int ly = list[1];
            int lw = list[2];
            int lh = list[3];
            int maxVisible = schemeListRows();

            g.fill(lx, ly, lx + lw, ly + lh, 0xFF141312);
            g.fill(lx + 1, ly + 1, lx + lw - 1, ly + lh - 1, 0xFF080706);

            if (availableSchemes.isEmpty()) {
                String noSchemes = tr("radiologistics.gui.no_schemes", "Схем не знайдено", "Схем не найдено", "No schemes found");
                int tw = this.font.width(noSchemes);
                g.drawString(this.font, noSchemes, lx + (lw - tw) / 2, ly + (lh - 9) / 2, 0xFF5F5A57);
            } else {
                int startIdx = (int) schemeScrollOffset;
                for (int i = 0; i < maxVisible; i++) {
                    int idx = startIdx + i;
                    if (idx >= availableSchemes.size()) break;

                    String name = availableSchemes.get(idx);
                    boolean example = name.startsWith(EXAMPLE_PREFIX);
                    int itemY = ly + 2 + i * 14;
                    boolean isSelected = idx == selectedSchemeIndex;
                    boolean isHover = mx >= lx + 2 && mx < lx + lw - 12 && my >= itemY && my < itemY + 14;

                    if (isSelected) {
                        g.fill(lx + 2, itemY, lx + lw - 12, itemY + 14, 0xFF35201B);
                        g.fill(lx + 2, itemY, lx + lw - 12, itemY + 1, 0xFFB76D55);
                        g.fill(lx + 2, itemY + 13, lx + lw - 12, itemY + 14, 0xFF5E2E1F);
                    } else if (isHover) {
                        g.fill(lx + 2, itemY, lx + lw - 12, itemY + 14, 0xFF1A1A1A);
                    }

                    String shown = example ? "\u2605 " + exampleTitle(name) : name;
                    int color = isSelected ? 0xFFFFEAA0 : (example ? 0xFFE9C583 : 0xFFCCCCCC);
                    g.drawString(this.font, this.font.plainSubstrByWidth(shown, lw - 22), lx + 6, itemY + 3, color);
                }

                if (availableSchemes.size() > maxVisible) {
                    int sbX = lx + lw - 10;
                    int sbY = ly + 2;
                    int sbH = lh - 4;

                    g.fill(sbX, sbY, sbX + 8, sbY + sbH, 0xFF141312);
                    g.fill(sbX + 3, sbY, sbX + 5, sbY + sbH, 0xFF3A3D3E);

                    double viewRatio = (double) maxVisible / availableSchemes.size();
                    int thumbH = (int) (sbH * viewRatio);
                    if (thumbH < 10) thumbH = 10;
                    int thumbY = sbY + (int) ((sbH - thumbH) * (schemeScrollOffset / (availableSchemes.size() - maxVisible)));

                    g.fill(sbX + 1, thumbY, sbX + 7, thumbY + thumbH, 0xFF141312);
                    g.fill(sbX + 2, thumbY + 1, sbX + 6, thumbY + thumbH - 1, 0xFFC8963E);
                    g.fill(sbX + 2, thumbY + 1, sbX + 6, thumbY + 2, 0xFFE9C583);
                    g.fill(sbX + 2, thumbY + thumbH - 2, sbX + 7, thumbY + thumbH - 1, 0xFF8C5F1C);
                }
            }

            String defaultDesc = fileDialogExport
                ? tr("radiologistics.gui.enter_name_export", "Введіть назву та натисніть Експорт", "Введите название и нажмите Экспорт", "Enter name & click Export")
                : tr("radiologistics.gui.select_scheme_import", "Виберіть схему для імпорту", "Выберите схему для импорта", "Select a scheme to import");
            if (!fileDialogExport && selectedSchemeIndex >= 0 && selectedSchemeIndex < availableSchemes.size()) {
                defaultDesc = availableSchemes.get(selectedSchemeIndex).startsWith(EXAMPLE_PREFIX)
                    ? Component.translatable("gui.radiologistics.import.examples").getString()
                    : Component.translatable("gui.radiologistics.import.your_schemes").getString();
            }
            String desc = fileDialogError.isEmpty() ? defaultDesc : fileDialogError;
            int descColor = fileDialogError.isEmpty() ? 0xFF8C5F1C : 0xFFFF5555;
            g.drawString(this.font, trunc(desc, 36), x + 12, y + h - 30, descColor);

            String actLabel = fileDialogExport
                ? tr("radiologistics.gui.btn_export", "Експорт", "Экспорт", "Export")
                : tr("radiologistics.gui.btn_import", "Імпорт", "Импорт", "Import");
            drawDialogButton(g, actLabel, x + 10, y + h - 23, 70, 18, mx, my);
            drawDialogButton(g, tr("radiologistics.gui.btn_cancel", "Скасувати", "Отмена", "Cancel"), x + 85, y + h - 23, 65, 18, mx, my);
            drawDialogButton(g, tr("radiologistics.gui.folder", "Папка 📂", "Папка 📂", "Folder 📂"), x + 155, y + h - 23, 85, 18, mx, my);

            g.flush();
            g.pose().popPose();
        }

        if (System.currentTimeMillis() < errorMessageExpiry) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 7000.0f);
            String displayMsg = "⚠ " + errorMessage;
            int ew = this.font.width(displayMsg) + 30;
            int eh = 22;
            int ex = SIDEBAR_W + (this.width - SIDEBAR_W - ew) / 2;
            int ey = 10;

            drawBeveledPlate(g, ex, ey, ew, eh, THEME_REDSTONE, false);

            g.fill(ex + 4, ey + 4, ex + 8, ey + eh - 4, 0xFFFFA500);
            g.fill(ex + 4, ey + 4, ex + 6, ey + eh - 4, 0xFF141312);
            g.fill(ex + ew - 8, ey + 4, ex + ew - 4, ey + eh - 4, 0xFFFFA500);
            g.fill(ex + ew - 6, ey + 4, ex + ew - 4, ey + eh - 4, 0xFF141312);

            int lampX = ex + 14;
            int lampY = ey + 7;
            g.fill(lampX, lampY, lampX + 8, lampY + 8, 0xFF141312);
            int lampCol = (System.currentTimeMillis() % 500 < 250) ? 0xFFFF3333 : 0xFF881111;
            g.fill(lampX + 1, lampY + 1, lampX + 7, lampY + 7, lampCol);
            g.fill(lampX + 1, lampY + 1, lampX + 3, lampY + 3, 0xFFFFFFFF);

            g.drawString(this.font, errorMessage, ex + 28, ey + 7, 0xFFFFFFFF);

            g.flush();
            g.pose().popPose();
        }

        if (ponderOpen) {
            g.flush();
            g.pose().pushPose();
            g.pose().translate(0, 0, 8000.0f);
            renderPonderOverlay(g, mx, my);
            g.flush();
            g.pose().popPose();
        }

        g.pose().pushPose();
        g.pose().translate(0, 0, 7000.0f);
        drawCreateButton(g, "?", this.width - 24, 6, 18, 18, mx, my, false);
        g.flush();
        g.pose().popPose();

        if (showQuickSearch) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 7500.0f);

            int qx = (int) quickSearchX;
            int qy = (int) quickSearchY;
            int qw = 140;
            int qh = 24 + quickSearchMatches.size() * 16;

            drawBeveledPlate(g, qx, qy, qw, qh, THEME_ANDESITE, false);
            g.fill(qx + 6, qy + 6, qx + qw - 6, qy + 18, 0xFF141312);
            g.fill(qx + 7, qy + 7, qx + qw - 7, qy + 17, 0xFF0D0C0B);

            String val = quickSearchBox.getValue();
            g.drawString(this.font, val, qx + 10, qy + 8, 0xFFFFFFFF);
            if (quickSearchBox.isFocused() && (System.currentTimeMillis() / 500) % 2 == 0) {
                int cursorX = qx + 10 + this.font.width(val);
                g.fill(cursorX, qy + 8, cursorX + 1, qy + 17, 0xFFFFFFFF);
            }

            int insetY = (int)qy + 22;
            for (int i = 0; i < quickSearchMatches.size(); i++) {
                String[] match = quickSearchMatches.get(i);
                int rowY = insetY + i * 16;
                boolean hovered = mx >= qx && mx <= qx + qw && my >= rowY && my <= rowY + 16;
                if (hovered) {
                    g.fill((int)qx + 2, rowY, (int)qx + (int)qw - 2, rowY + 16, 0x44E9C583);
                }
                g.drawString(this.font, match[2] + " " + trunc(match[0], 12), (int)qx + 8, rowY + 4, hovered ? 0xFFFFD700 : 0xFFACAFB0);
            }
            g.flush();
            g.pose().popPose();
        }

        if (showHelpOverlay) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 9000.0f);

            g.fill(0, 0, this.width, this.height, 0xAA000000);

            int pw = 360;
            int ph = 260;
            int px = (this.width - pw) / 2;
            int py = (this.height - ph) / 2;

            drawBeveledPlate(g, px, py, pw, ph, THEME_BRASS, false);
            drawRivet(g, px + 5, py + 5);
            drawRivet(g, px + pw - 7, py + 5);
            drawRivet(g, px + 5, py + ph - 7);
            drawRivet(g, px + pw - 7, py + ph - 7);

            String helpTitle = tr("radiologistics.gui.help_title", "КЕРУВАННЯ ТА ГАРЯЧІ КЛАВІШІ", "УПРАВЛЕНИЕ И ГОРЯЧИЕ КЛАВИШИ", "EDITOR CONTROLS & KEYBINDS");
            int tx = px + (pw - this.font.width(helpTitle)) / 2;
            g.drawString(this.font, helpTitle, tx, py + 10, 0xFFFFD700);

            int innerX = px + 10;
            int innerY = py + 24;
            int innerW = pw - 20;
            int innerH = ph - 34;
            drawInsetPanel(g, innerX, innerY, innerW, innerH, THEME_ANDESITE);

            int ly = innerY + 8;
            String[][] keys = {
                {"Ctrl + Z", tr("radiologistics.gui.key_undo", "Скасувати останню дію", "Отменить последнее действие", "Undo last action")},
                {"Ctrl + Y / Ctrl+Shift+Z", tr("radiologistics.gui.key_redo", "Повторити скасовану дію", "Повторить отменённое действие", "Redo last undone action")},
                {"Ctrl + C / Ctrl + V", tr("radiologistics.gui.key_copy_paste", "Копіювати / Вставити ноди", "Копировать / Вставить ноды", "Copy / Paste selected nodes")},
                {"Shift + Left Click drag", tr("radiologistics.gui.key_box_select", "Рамка виділення кількох нод", "Рамка выделения нескольких нод", "Box select multiple nodes")},
                {"Shift + Left Click node", tr("radiologistics.gui.key_toggle_select", "Перемкнути виділення ноди", "Переключить выделение ноды", "Toggle node selection")},
                {"Double Click node title", tr("radiologistics.gui.key_caption", "Підпис під назвою ноди", "Подпись под названием ноды", "Caption under the node name")},
                {"Shift + A", tr("radiologistics.gui.key_quick_search", "Швидкий пошук та додавання нод", "Быстрый поиск и добавление нод", "Open Quick Search node menu")},
                {"F1 / H", tr("radiologistics.gui.key_help", "Відкрити/закрити це вікно підказок", "Открыть/закрыть окно подсказок", "Toggle this Controls overlay")},
                {"Esc", tr("radiologistics.gui.key_esc", "Закрити меню / Скасувати", "Закрыть меню / Отмена", "Cancel / Close menu")},
                {"A", tr("radiologistics.gui.key_select_all", "Виділити всі ноди", "Выделить все ноды", "Select all nodes")},
                {"X / Delete", tr("radiologistics.gui.key_delete", "Видалити вибрані ноди/дроти", "Удалить выбранные ноды/провода", "Delete selected nodes/wires")},
                {"Left Click drag", tr("radiologistics.gui.key_pan", "Переміщення робочої області", "Перемещение рабочей области", "Pan the editor canvas")},
                {"Mouse Scroll", tr("radiologistics.gui.key_zoom", "Масштабування (Zoom +/-)", "Масштабирование (Zoom +/-)", "Zoom in / Zoom out")}
            };

            for (String[] k : keys) {
                g.drawString(this.font, "§6" + k[0], innerX + 8, ly, 0xFFFFFFFF);
                g.drawString(this.font, "§7- " + k[1], innerX + 150, ly, 0xFFFFFFFF);
                ly += 16;
            }

            g.flush();
            g.pose().popPose();
        }

        g.pose().pushPose();
        g.pose().translate(0, 0, 9500.0f);

        int prevSearchX = quickSearchBox.getX();
        int prevSearchY = quickSearchBox.getY();
        if (showQuickSearch) {
            quickSearchBox.setX(-600);
            quickSearchBox.setY(-600);
        }

        super.render(g, mx, my, pt);

        if (showQuickSearch) {
            quickSearchBox.setX(prevSearchX);
            quickSearchBox.setY(prevSearchY);
        }

        g.flush();
        g.pose().popPose();

        if (hoveredPortNodeId != null && hoveredPortStartTime > 0L) {
            long elapsed = System.currentTimeMillis() - hoveredPortStartTime;
            if (elapsed >= 400L) {
                renderPortTooltip(g, mx, my);
            }
        }
    }

    private void renderPortTooltip(GuiGraphics g, int mx, int my) {
        if (hoveredPortNodeId == null || hoveredPortName == null) return;
        AlgoNode node = graph.getNodes().get(hoveredPortNodeId);
        if (node == null) return;

        String lang = null;
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc != null && mc.getLanguageManager() != null) {
                lang = mc.getLanguageManager().getSelected();
            }
        } catch (Throwable ignored) {}

        com.radiologistics.create.node.NodePortDocs.PortDoc doc =
            com.radiologistics.create.node.NodePortDocs.getDoc(node.getType(), hoveredPortName, hoveredPortIsOutput, lang);
        if (doc == null) return;

        int maxContentW = Math.max(120, Math.min(190, this.width - SIDEBAR_W - 32));
        List<String> descLines = splitComment(doc.description(), maxContentW);

        String inBadge = net.minecraft.network.chat.Component.translatable("radiologistics.gui.port.in").getString();
        if (inBadge.startsWith("radiologistics.")) inBadge = "[IN]";
        String outBadge = net.minecraft.network.chat.Component.translatable("radiologistics.gui.port.out").getString();
        if (outBadge.startsWith("radiologistics.")) outBadge = "[OUT]";

        String badge = hoveredPortIsOutput ? ("§6" + outBadge + " §f§l") : ("§b" + inBadge + " §f§l");
        String titleStr = badge + doc.displayName();
        String idStr = " §8(" + hoveredPortName + ")";
        int titleW = this.font.width(titleStr + idStr);

        String outPrefix = net.minecraft.network.chat.Component.translatable("radiologistics.gui.port.outputs").getString();
        if (outPrefix.startsWith("radiologistics.")) outPrefix = "Outputs: ";
        String inPrefix = net.minecraft.network.chat.Component.translatable("radiologistics.gui.port.accepts").getString();
        if (inPrefix.startsWith("radiologistics.")) inPrefix = "Accepts: ";

        String typePrefix = hoveredPortIsOutput ? ("§a" + outPrefix + "§f") : ("§e" + inPrefix + "§f");
        String typeStr = typePrefix + doc.dataType();
        int typeW = this.font.width(typeStr);

        int maxLineW = Math.max(titleW, typeW);
        for (String line : descLines) {
            maxLineW = Math.max(maxLineW, this.font.width(line));
        }

        int bw = Math.min(this.width - SIDEBAR_W - 16, Math.max(150, maxLineW + 16));
        int bh = 34 + descLines.size() * 10;

        int bx = mx + 12;
        int by = my + 8;

        if (bx + bw > this.width - 4) {
            bx = this.width - bw - 4;
        }
        if (bx < SIDEBAR_W + 4) {
            bx = SIDEBAR_W + 4;
        }
        if (by + bh > this.height - 4) {
            by = this.height - bh - 4;
        }
        if (by < 4) {
            by = 4;
        }

        g.pose().pushPose();
        g.pose().translate(0, 0, 9600.0f);

        g.fill(bx, by, bx + bw, by + bh, 0xFF141312);
        g.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, 0xFF1F1E1D);

        int hiColor = hoveredPortIsOutput ? 0xFFFFD700 : 0xFF5DB3E0;
        int loColor = hoveredPortIsOutput ? 0xFF8C5F1C : 0xFF2A5770;
        g.fill(bx + 1, by + 1, bx + bw - 1, by + 2, hiColor);
        g.fill(bx + 1, by + 1, bx + 2, by + bh - 1, hiColor);
        g.fill(bx + bw - 2, by + 2, bx + bw - 1, by + bh - 1, loColor);
        g.fill(bx + 2, by + bh - 2, bx + bw - 1, by + bh - 1, loColor);

        drawRivet(g, bx + 3, by + 3);
        drawRivet(g, bx + bw - 5, by + 3);
        drawRivet(g, bx + 3, by + bh - 5);
        drawRivet(g, bx + bw - 5, by + bh - 5);

        int curY = by + 6;
        g.drawString(this.font, titleStr, bx + 8, curY, 0xFFFFFFFF);
        int baseTitleW = this.font.width(titleStr);
        if (bx + 8 + baseTitleW + this.font.width(idStr) <= bx + bw - 6) {
            g.drawString(this.font, idStr, bx + 8 + baseTitleW, curY, 0xFF888888);
        }
        curY += 12;

        g.drawString(this.font, typeStr, bx + 8, curY, 0xFFFFFFFF);
        curY += 12;

        g.fill(bx + 6, curY, bx + bw - 6, curY + 1, 0xFF3D3A37);
        g.fill(bx + 6, curY + 1, bx + bw - 6, curY + 2, 0xFF181716);
        curY += 4;

        for (String line : descLines) {
            g.drawString(this.font, line, bx + 8, curY, 0xFFCCCCCC);
            curY += 10;
        }

        g.flush();
        g.pose().popPose();
    }

    private void drawTechnicalSchematics(GuiGraphics g) {

        g.drawString(this.font, "CREATE CO. CONSOLE SCHEMATIC", 30, 30, 0x22C8963E);
        g.drawString(this.font, "MODULE: RADIOLOGISTICS COMPUTER BOARD", 30, 42, 0x15C8963E);
        g.drawString(this.font, "DESIGN SECTION: IV // RL-COMP-V1", 30, 54, 0x15C8963E);

        g.fill(20, 20, 25, 21, 0x22C8963E);
        g.fill(20, 20, 21, 25, 0x22C8963E);

        g.fill(5100, 20, 5105, 21, 0x22C8963E);
        g.fill(5104, 20, 5105, 25, 0x22C8963E);

        g.fill(20, 3180, 25, 3181, 0x22C8963E);
        g.fill(20, 3176, 21, 3181, 0x22C8963E);

        g.fill(5100, 3180, 5105, 3181, 0x22C8963E);
        g.fill(5104, 3176, 5105, 3181, 0x22C8963E);
    }

    private void drawCreateGridAndRivetPatterns(GuiGraphics g) {
        int gs = 20;
        int cx0 = SIDEBAR_W, cy0 = 0, cx1 = this.width, cy1 = this.height - 28;
        double minCX = (cx0 - panX - SIDEBAR_W) / zoom;
        double maxCX = (cx1 - panX - SIDEBAR_W) / zoom;
        double minCY = (cy0 - panY)              / zoom;
        double maxCY = (cy1 - panY)              / zoom;

        int xStart = Math.max(0, (int) Math.floor(minCX / gs) * gs);
        int xEnd = Math.min(5120, (int) Math.ceil(maxCX / gs) * gs);
        int yStart = Math.max(0, (int) Math.floor(minCY / gs) * gs);
        int yEnd = Math.min(3200, (int) Math.ceil(maxCY / gs) * gs);

        for (int cx = xStart; cx <= xEnd; cx += gs) {
            int col = (cx % 100 == 0) ? 0x228C5F1C : 0x12141312;
            g.fill(cx, yStart, cx + 1, yEnd, col);
        }
        for (int cy = yStart; cy <= yEnd; cy += gs) {
            int col = (cy % 100 == 0) ? 0x228C5F1C : 0x12141312;
            g.fill(xStart, cy, xEnd, cy + 1, col);
        }

        int rxStart = Math.max(100, ((xStart + 99) / 100) * 100);
        int rxEnd = Math.min(5000, (xEnd / 100) * 100);
        int ryStart = Math.max(100, ((yStart + 99) / 100) * 100);
        int ryEnd = Math.min(3100, (yEnd / 100) * 100);

        for (int rx = rxStart; rx <= rxEnd; rx += 100) {
            for (int ry = ryStart; ry <= ryEnd; ry += 100) {
                g.fill(rx - 1, ry - 1, rx + 1, ry + 1, 0xFF141312);
                g.fill(rx - 1, ry - 1, rx, ry, 0xFF85807D);
            }
        }

        drawTechnicalSchematics(g);
    }

    private int getSidebarContentHeight() {
        int h = 24;
        h += 22 + CONSTANT_CARDS.length * 30;
        h += 22 + LOGIC_CARDS.length * 30;
        h += 22 + MATH_CARDS.length * 30;
        h += 22 + TEXT_CARDS.length * 30;

        List<String[]> signalsCards = getSignalsCards();
        if (!signalsCards.isEmpty()) h += 22 + signalsCards.size() * 30;

        List<String[]> linkControllerCards = getLinkControllerCards();
        if (!linkControllerCards.isEmpty()) h += 22 + linkControllerCards.size() * 30;

        List<String[]> gyroscopeCards = getGyroscopeCards();
        if (!gyroscopeCards.isEmpty()) h += 22 + gyroscopeCards.size() * 30;

        List<String[]> servoCards = getServoCards();
        if (!servoCards.isEmpty()) h += 22 + servoCards.size() * 30;

        List<String[]> helmetCards = getHelmetCards();
        if (!helmetCards.isEmpty()) h += 22 + helmetCards.size() * 30;

        List<String[]> audioCards = getAudioCards();
        if (!audioCards.isEmpty()) h += 22 + audioCards.size() * 30;

        List<String[]> mediaCards = getMediaCards();
        if (!mediaCards.isEmpty()) h += 22 + mediaCards.size() * 30;

        List<String[]> gizmosCards = getGizmosCards();
        if (!gizmosCards.isEmpty()) h += 22 + gizmosCards.size() * 30;

        List<String[]> cannonCards = getCannonCards();
        if (!cannonCards.isEmpty()) h += 22 + cannonCards.size() * 30;

        h += 22 + VIEWER_CARDS.length * 30;

        if (connectedModules.contains("memory")) {
            h += 22 + 20 + graph.getVariables().size() * 26;
        }
        return h;
    }

    private void updateSidebarScrollFromMouse(double my, int sbY, int sbH, int totalHeight) {
        double relativeY = my - sbY;
        double viewRatio = (double) sbH / totalHeight;
        int thumbH = (int) (sbH * viewRatio);
        if (thumbH < 15) thumbH = 15;
        double scrollPercent = (relativeY - thumbH / 2.0) / (sbH - thumbH);
        scrollPercent = Math.max(0.0, Math.min(1.0, scrollPercent));
        leftScrollY = -scrollPercent * (totalHeight - sbH);
    }

    private void drawSectionHeader(GuiGraphics g, String title, int y) {
        if (y + 22 < 0 || y > this.height) return;
        int x = 4;
        int w = SIDEBAR_W - 14;
        int h = 14;
        int py = y + 4;

        g.fill(x, py, x + w, py + h, 0xFF141312);

        g.fill(x + 1, py + 1, x + w - 1, py + h - 1, 0xFF7A5828);

        g.fill(x + 1, py + 1, x + w - 1, py + 2, 0xFFA67C3E);
        g.fill(x + 1, py + 1, x + 2, py + h - 1, 0xFFA67C3E);
        g.fill(x + w - 2, py + 1, x + w - 1, py + h - 1, 0xFF4A3212);
        g.fill(x + 1, py + h - 2, x + w - 1, py + h - 1, 0xFF4A3212);

        g.fill(x + 3, py + 5, x + 5, py + 7, 0xFF141312);
        g.fill(x + 3, py + 5, x + 4, py + 6, 0xFFACAFB0);
        g.fill(x + w - 5, py + 5, x + w - 3, py + 7, 0xFF141312);
        g.fill(x + w - 5, py + 5, x + w - 4, py + 6, 0xFFACAFB0);

        String localizedTitle = getSectionHeaderTitle(title);
        int tw = this.font.width(localizedTitle);
        g.drawString(this.font, localizedTitle, x + (w - tw) / 2, py + 3, 0xFFFFD700);
    }

    private void renderSidebarCards(GuiGraphics g, double mx, double my) {
        lastHoveredSidebarType = null;
        lastHoveredSidebarY = -1;
        int totalHeight = getSidebarContentHeight();
        int sbH = this.height - 22;
        double maxScroll = Math.min(0, sbH - totalHeight - 10);
        leftScrollY = Math.max(maxScroll, Math.min(0, leftScrollY));

        int y = 24 + (int) leftScrollY;

        drawSectionHeader(g, "CONSTANTS", y); y += 22;
        for (String[] card : CONSTANT_CARDS) {
            drawNodeCard(g, card[0], card[1], card[2], y, mx, my);
            y += 30;
        }

        drawSectionHeader(g, "LOGIC", y); y += 22;
        for (String[] card : LOGIC_CARDS) {
            drawNodeCard(g, card[0], card[1], card[2], y, mx, my);
            y += 30;
        }

        drawSectionHeader(g, "MATHEMATICS", y); y += 22;
        for (String[] card : MATH_CARDS) {
            drawNodeCard(g, card[0], card[1], card[2], y, mx, my);
            y += 30;
        }

        drawSectionHeader(g, "TEXT OPS", y); y += 22;
        for (String[] card : TEXT_CARDS) {
            drawNodeCard(g, card[0], card[1], card[2], y, mx, my);
            y += 30;
        }

        List<String[]> signalsCards = getSignalsCards();
        if (!signalsCards.isEmpty()) {
            drawSectionHeader(g, "SIGNALS", y); y += 22;
            for (String[] card : signalsCards) {
                drawNodeCard(g, card[0], card[1], card[2], y, mx, my);
                y += 30;
            }
        }

        List<String[]> linkControllerCards = getLinkControllerCards();
        if (!linkControllerCards.isEmpty()) {
            drawSectionHeader(g, "LINK CONTROLLER", y); y += 22;
            for (String[] card : linkControllerCards) {
                drawNodeCard(g, card[0], card[1], card[2], y, mx, my);
                y += 30;
            }
        }

        List<String[]> gyroscopeCards = getGyroscopeCards();
        if (!gyroscopeCards.isEmpty()) {
            drawSectionHeader(g, "GYROSCOPE", y); y += 22;
            for (String[] card : gyroscopeCards) {
                drawNodeCard(g, card[0], card[1], card[2], y, mx, my);
                y += 30;
            }
        }

        List<String[]> servoCards = getServoCards();
        if (!servoCards.isEmpty()) {
            drawSectionHeader(g, "SERVO MOTOR", y); y += 22;
            for (String[] card : servoCards) {
                drawNodeCard(g, card[0], card[1], card[2], y, mx, my);
                y += 30;
            }
        }

        List<String[]> helmetCards = getHelmetCards();
        if (!helmetCards.isEmpty()) {
            drawSectionHeader(g, "HELMET", y); y += 22;
            for (String[] card : helmetCards) {
                drawNodeCard(g, card[0], card[1], card[2], y, mx, my);
                y += 30;
            }
        }

        List<String[]> audioCards = getAudioCards();
        if (!audioCards.isEmpty()) {
            drawSectionHeader(g, "AUDIO", y); y += 22;
            for (String[] card : audioCards) {
                drawNodeCard(g, card[0], card[1], card[2], y, mx, my);
                y += 30;
            }
        }

        List<String[]> mediaCards = getMediaCards();
        if (!mediaCards.isEmpty()) {
            drawSectionHeader(g, "MEDIA", y); y += 22;
            for (String[] card : mediaCards) {
                drawNodeCard(g, card[0], card[1], card[2], y, mx, my);
                y += 30;
            }
        }

        List<String[]> gizmosCards = getGizmosCards();
        if (!gizmosCards.isEmpty()) {
            drawSectionHeader(g, "GIZMOS", y); y += 22;
            for (String[] card : gizmosCards) {
                drawNodeCard(g, card[0], card[1], card[2], y, mx, my);
                y += 30;
            }
        }

        List<String[]> cannonCards = getCannonCards();
        if (!cannonCards.isEmpty()) {
            drawSectionHeader(g, "CANNON", y); y += 22;
            for (String[] card : cannonCards) {
                drawNodeCard(g, card[0], card[1], card[2], y, mx, my);
                y += 30;
            }
        }

        drawSectionHeader(g, "VIEWERS", y); y += 22;
        for (String[] card : VIEWER_CARDS) {
            drawNodeCard(g, card[0], card[1], card[2], y, mx, my);
            y += 30;
        }

        if (connectedModules.contains("memory")) {
            drawSectionHeader(g, "VARS", y); y += 22;

            drawSmallBtn(g, 4,  y, 25, "+T", 0xFF3B7A57, mx, my);
            drawSmallBtn(g, 32, y, 25, "+#", 0xFF225588, mx, my);
            drawSmallBtn(g, 60, y, 25, "+B", 0xFF886622, mx, my);
            drawSmallBtn(g, 88, y, 25, "+L", 0xFF882288, mx, my);
            y += 20;

            for (String vn : new ArrayList<>(graph.getVariables().keySet())) {
                if (y + 24 < 0 || y > this.height) {
                    if (inlineActive && vn.equals(inlineVarName)) {
                        inlineBox.setY(-600);
                    }
                    y += 26;
                    continue;
                }
                String type = graph.getVariableTypes().getOrDefault(vn, "text");
                boolean sel = vn.equals(selectedVar);
                int w = SIDEBAR_W - 14;
                boolean hoverVar = mx >= 4 && mx < 4 + w && my >= y && my < y + 22;

                MaterialTheme varTheme = THEME_ROSE;
                int borderCol = sel ? 0xFFFFD700 : (hoverVar ? 0xFFC97C8E : 0xFF141312);
                g.fill(4, y, 4 + w, y + 22, borderCol);

                int varBg = sel ? varTheme.headerBg : (hoverVar ? varTheme.bodyBg : 0xFF2A1C1F);
                g.fill(5, y + 1, 4 + w - 1, y + 21, varBg);

                int tc = varTypeColor(type);
                String tl = switch (type) { case "number" -> "#"; case "bool" -> "B"; case "list" -> "L"; default -> "T"; };
                g.fill(7, y + 3, 17, y + 19, 0xFF141312);
                g.fill(8, y + 4, 16, y + 18, tc);
                g.drawString(this.font, tl, 10, y + 6, 0xFFFFFFFF);

                if (inlineActive && vn.equals(inlineVarName)) {
                    inlineBox.setY(y + 5);
                    if ("var_rename".equals(inlineField)) {
                        String val = String.valueOf(graph.getVariables().getOrDefault(vn, ""));
                        g.drawString(this.font, trunc("=" + val, 6), 52, y + 7, 0xFF888888);
                    } else if ("var_value".equals(inlineField)) {
                        g.drawString(this.font, vn + "=", 22, y + 7, 0xFFCCCCCC);
                    } else {
                        String valStr = String.valueOf(graph.getVariables().getOrDefault(vn, ""));
                        String sn = trunc(vn + "=" + valStr, 8);
                        g.drawString(this.font, sn, 22, y + 7, 0xFFCCCCCC);
                    }
                } else {
                    String valStr = String.valueOf(graph.getVariables().getOrDefault(vn, ""));
                    String sn = trunc(vn + "=" + valStr, 8);
                    g.drawString(this.font, sn, 22, y + 7, 0xFFCCCCCC);
                }

                int gxBtn = 4 + w - 46;
                boolean hoverG = mx >= gxBtn      && mx < gxBtn + 13 && my >= y + 4 && my < y + 18;
                boolean hoverS = mx >= gxBtn + 15 && mx < gxBtn + 28 && my >= y + 4 && my < y + 18;
                boolean hoverX = mx >= gxBtn + 30 && mx < gxBtn + 43 && my >= y + 4 && my < y + 18;

                int gBg = hoverG ? 0xFFD8A64E : 0xFFC8963E;
                g.fill(gxBtn, y + 4, gxBtn + 13, y + 18, 0xFF141312);
                g.fill(gxBtn + 1, y + 5, gxBtn + 12, y + 17, gBg);
                g.drawString(this.font, "G", gxBtn + 4, y + 6, hoverG ? 0xFFFFFFFF : 0xFFFFEAA0);

                int sBg = hoverS ? 0xFFD8A64E : 0xFFC8963E;
                g.fill(gxBtn + 15, y + 4, gxBtn + 28, y + 18, 0xFF141312);
                g.fill(gxBtn + 16, y + 5, gxBtn + 27, y + 17, sBg);
                g.drawString(this.font, "S", gxBtn + 19, y + 6, hoverS ? 0xFFFFFFFF : 0xFFFFEAA0);

                int xBg = hoverX ? 0xFFC94A4C : 0xFF9E2A2B;
                g.fill(gxBtn + 30, y + 4, gxBtn + 43, y + 18, 0xFF141312);
                g.fill(gxBtn + 31, y + 5, gxBtn + 42, y + 17, xBg);
                g.drawString(this.font, "x", gxBtn + 34, y + 5, hoverX ? 0xFFFFFFFF : 0xFFFFD2D2);

                y += 26;
            }
        }

        if (totalHeight > sbH) {
            int sbX = SIDEBAR_W - 8;
            int sbY = 22;

            g.fill(sbX, sbY, sbX + 4, sbY + sbH, 0xFF141312);
            g.fill(sbX + 1, sbY, sbX + 3, sbY + sbH, 0xFF3E3A36);

            double viewRatio = (double) sbH / totalHeight;
            int thumbH = (int) (sbH * viewRatio);
            if (thumbH < 15) thumbH = 15;
            int thumbY = sbY + (int) ((sbH - thumbH) * (-leftScrollY / (totalHeight - sbH)));

            boolean hoverThumb = mx >= sbX - 2 && mx <= sbX + 6 && my >= thumbY && my <= thumbY + thumbH;
            int thumbBg = (hoverThumb || draggingSidebarScrollbar) ? 0xFFE9C583 : 0xFFC8963E;

            g.fill(sbX - 1, thumbY, sbX + 5, thumbY + thumbH, 0xFF141312);
            g.fill(sbX, thumbY + 1, sbX + 4, thumbY + thumbH - 1, thumbBg);
            g.fill(sbX, thumbY + 1, sbX + 4, thumbY + 2, 0xFFFFFFFF);
        }
    }

    private String elide(String text, int maxWidth) {
        if (text == null) return "";
        if (this.font.width(text) <= maxWidth) {
            return text;
        }
        String suffix = "...";
        int suffixW = this.font.width(suffix);
        if (suffixW >= maxWidth) {
            return "";
        }
        int len = text.length();
        for (int i = len - 1; i >= 0; i--) {
            String sub = text.substring(0, i) + suffix;
            if (this.font.width(sub) <= maxWidth) {
                return sub;
            }
        }
        return suffix;
    }

    private void drawNodeCard(GuiGraphics g, String label, String type, String sym, int y, double mx, double my) {
        if (y + 28 < 0 || y > this.height) return;
        int x = 4;
        int w = SIDEBAR_W - 14;
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 28;

        if (hover && !ponderOpen) {
            lastHoveredSidebarType = type;
            lastHoveredSidebarY = y;
        }

        MaterialTheme theme = getThemeForType(type);

        int outlineCol = hover ? 0xFFFFD700 : 0xFF141312;
        g.fill(x, y, x + w, y + 28, outlineCol);

        int frameHighlight = hover ? 0xFFFFA500 : theme.highlight;
        int frameShadow = hover ? 0xFFCC6600 : theme.shadow;
        int bg = hover ? theme.headerBg : theme.bodyBg;

        g.fill(x + 1, y + 1, x + w - 1, y + 27, bg);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, frameHighlight);
        g.fill(x + 1, y + 2, x + 2, y + 27, frameHighlight);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 27, frameShadow);
        g.fill(x + 1, y + 26, x + w - 1, y + 27, frameShadow);

        g.fill(x + 3, y + 3, x + 6, y + 25, theme.primary);

        int textShift = hover ? 1 : 0;
        int textCol = hover ? 0xFFFFFFFF : 0xFFCCCCCC;

        int symW = this.font.width(sym);
        int symX = x + 8 + (24 - symW) / 2 + textShift;
        g.drawString(this.font, "§e" + sym, symX, y + 9, 0xFFFFD700);

        int maxLabelW = w - 40;
        String cardLabel = getCardTitle(type, label);
        String elidedLabel = elide(cardLabel, maxLabelW);
        g.drawString(this.font, elidedLabel, x + 36 + textShift, y + 10, textCol);

        if (ponderOpenType == null && type.equals(ponderHoveredType) && ponderHoldStart > 0) {
            double elapsed = System.currentTimeMillis() - ponderHoldStart;
            float progress = (float)(elapsed / 1000.0);
            if (progress > 0 && progress < 1.0f) {
                int barW = w - 8;
                int barH = 3;
                int bx = x + 4;
                int by = y + 23;
                g.fill(bx, by, bx + barW, by + barH, 0xFF141312);
                int fillW = (int) (barW * progress);
                if (fillW > 0) {
                    g.fill(bx, by, bx + fillW, by + barH, 0xFFC8963E);
                    g.fill(bx, by, bx + fillW, by + 1, 0xFFE9C583);
                }
            }
        }

        g.fill(x + 2, y + 2, x + 3, y + 3, 0xFF141312);
        g.fill(x + w - 3, y + 2, x + w - 2, y + 3, 0xFF141312);
        g.fill(x + 2, y + 25, x + 3, y + 26, 0xFF141312);
        g.fill(x + w - 3, y + 25, x + w - 2, y + 26, 0xFF141312);
    }

    private void drawSmallBtn(GuiGraphics g, int x, int y, int w, String label, int accent, double mx, double my) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 14;
        int border = hover ? 0xFFFFD700 : 0xFF141312;
        int bg = hover ? 0xFF4E4B48 : 0xFF2A2826;

        g.fill(x, y, x + w, y + 14, border);
        g.fill(x + 1, y + 1, x + w - 1, y + 13, bg);

        g.fill(x + 1, y + 1, x + w - 1, y + 2, hover ? 0xFFFFA500 : 0xFF5A5856);
        g.fill(x + 1, y + 1, x + 2, y + 13, hover ? 0xFFFFA500 : 0xFF5A5856);

        int tw = this.font.width(label);
        g.drawString(this.font, label, x + (w - tw) / 2, y + 3, accent);
    }

    private void renderNode(GuiGraphics g, AlgoNode node, float zLevel) {
        int nw = NODE_W;
        int nh = nodeHeight(node);
        MaterialTheme theme = getThemeForType(node.getType());
        boolean isSelected = selectedNodeIds.contains(node.getId()) || (node == selectedNode);

        g.pose().pushPose();
        g.pose().translate(node.getX(), node.getY(), zLevel);

        if (ponderOpenType == null && node == ponderHoveredNode && ponderHoldStart > 0) {
            double elapsed = System.currentTimeMillis() - ponderHoldStart;
            float progress = (float)(elapsed / 1000.0);
            if (progress > 0 && progress < 1.0f) {
                int barW = nw;
                int barH = 4;
                int bx = 0;
                int by = -8;
                g.fill(bx, by, bx + barW, by + barH, 0xFF141312);
                int fillW = (int) (barW * progress);
                if (fillW > 0) {
                    g.fill(bx, by, bx + fillW, by + barH, 0xFFC8963E);
                    g.fill(bx, by, bx + fillW, by + 1, 0xFFE9C583);
                }
            }
        }

        drawBeveledPlate(g, 0, 0, nw, nh, theme, isSelected);

        boolean isMock = false;
        int insetY;
        if (isMock) {
            insetY = 3;
        } else {

            int hh = headerH(node);
            int headerBg = isSelected ? 0xFF533F25 : theme.headerBg;
            g.fill(3, 3, nw - 3, hh, headerBg);

            g.fill(3, hh - 1, nw - 3, hh, 0x40000000);
            g.fill(3, hh, nw - 3, hh + 1, theme.highlight);

            drawRivet(g, 5, 4);
            drawRivet(g, nw - 7, 4);
            drawRivet(g, 5, hh - 4);
            drawRivet(g, nw - 7, hh - 4);

            List<String> captionLines = captionLines(node);
            for (int li = 0; li < captionLines.size(); li++) {
                String line = captionLines.get(li);
                int cw = this.font.width(line);
                g.pose().pushPose();
                g.pose().translate((nw - cw * CAPTION_SCALE) / 2.0f, HDR_H - 1.5f + li * LABEL_LINE_H, 0);
                g.pose().scale(CAPTION_SCALE, CAPTION_SCALE, 1);
                g.drawString(this.font, line, 0, 0, isSelected ? 0xFFF2D9A6 : 0xFFD9C9A3, false);
                g.pose().popPose();
            }

            String title = nodeTitle(node.getType());
            int maxTitleW = isIndexedNode(node) ? nw - 36 : nw - 24;
            String elidedTitle = elide(title, maxTitleW);
            int tw = this.font.width(elidedTitle);
            int titleY = 4;

            if (isIndexedNode(node)) {
                int val = getIndexedNodeValue(node);
                int btnW = 12;
                int gw = tw + 4 + btnW;
                int gx = (nw - gw) / 2;
                int titleX = gx;

                g.drawString(this.font, elidedTitle, titleX, titleY, isSelected ? 0xFFFFEAA0 : 0xFFFFFFFF);

                int bx = gx + tw + 4;
                int by = 3;
                int bw = btnW;
                int bh = 10;

                g.fill(bx, by, bx + bw, by + bh, 0xFF141312);
                g.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, 0xFF5A5A5A);
                g.fill(bx + 1, by + 1, bx + bw - 1, by + 2, 0xFF7A7A7A);
                g.fill(bx + 1, by + 1, bx + 2, by + bh - 1, 0xFF7A7A7A);
                g.fill(bx + bw - 2, by + 1, bx + bw - 1, by + bh - 1, 0xFF3A3A3A);
                g.fill(bx + 1, by + bh - 2, bx + bw - 1, by + bh - 1, 0xFF3A3A3A);

                String valStr = String.valueOf(val);
                int vtw = this.font.width(valStr);
                g.drawString(this.font, valStr, bx + (bw - vtw) / 2, by + 1, 0xFFFFFFFF);
            } else {
                int titleX = (nw - tw) / 2;
                g.drawString(this.font, elidedTitle, titleX, titleY, isSelected ? 0xFFFFEAA0 : 0xFFFFFFFF);
            }

            insetY = hh + 3;
        }

        int insetH = nh - insetY - 4;
        drawInsetPanel(g, 4, insetY, nw - 8, insetH, theme);

        if (node instanceof com.radiologistics.create.node.nodes.CommentNode cn) {
            String fullText = (cn.getId().equals(inlineNodeId) && inlineActive && "comment".equals(inlineField))
                ? inlineBox.getValue() + "_" : cn.getComment();
            List<String> lines = splitComment(fullText, nw - 16);
            int py = insetY + 4;
            for (String line : lines) {
                g.drawString(this.font, line, 8, py, 0xFFCCCCCC);
                py += 10;
            }
        } else {
            List<String> ins  = node.getInputPorts();
            List<String> outs = node.getOutputPorts();
            int maxP  = Math.max(ins.size(), outs.size());

            for (int i = 0; i < ins.size(); i++) {
                String pn = ins.get(i);
                int py = insetY + i * ROW_H + 2;
                int px = 3;
                boolean conn = isInputConnected(node.getId(), pn);
                int pcol = getPortColor(node, pn, false);
                boolean isPortHovered = hoveredPortNodeId != null
                    && hoveredPortNodeId.equals(node.getId())
                    && hoveredPortName != null
                    && hoveredPortName.equals(pn)
                    && !hoveredPortIsOutput;
                if (isPortHovered) {
                    g.fill(px - 4, py + 2, px + 5, py + 11, 0x44FFFFFF);
                }
                drawPort(g, px, py + 6, pcol, !conn, false);
                int maxPortW = nw / 2 - 14;
                String elidedPn = elide(pn, maxPortW);
                g.drawString(this.font, elidedPn, px + 9, py + 2, isPortHovered ? 0xFFFFFFFF : 0xFFACAFB0);
                String range = com.radiologistics.create.node.NodePortDocs.inputRange(node.getType(), pn);
                if (!range.isEmpty()) {
                    int rangeX = px + 13 + this.font.width(elidedPn);
                    int rightEdge = i < outs.size() ? nw - 14 - this.font.width(elide(outs.get(i), maxPortW)) : nw - 6;
                    if (rangeX + this.font.width(range) <= rightEdge) {
                        g.drawString(this.font, range, rangeX, py + 2, 0xFF7A8C94);
                    }
                }

                if (!conn) {
                    String key = node.getId() + ":" + pn;
                    boolean isBool = isBooleanPort(node, pn);
                    boolean isEditing = node.getId().equals(inlineNodeId) && inlineActive && ("port_val:" + pn).equals(inlineField);

                    String valStr = node.getDefaultPortValues().getOrDefault(pn, "");
                    boolean shouldBeVisible = isEditing || !valStr.isEmpty() || visibleFallbackPorts.contains(key);

                    float currentProgress = fallbackAnimWidths.getOrDefault(key, valStr.isEmpty() ? 0.0f : 1.0f);
                    float targetProgress = shouldBeVisible ? 1.0f : 0.0f;

                    if (currentProgress < targetProgress) {
                        currentProgress = Math.min(targetProgress, currentProgress + 0.12f);
                        fallbackAnimWidths.put(key, currentProgress);
                    } else if (currentProgress > targetProgress) {
                        currentProgress = Math.max(targetProgress, currentProgress - 0.12f);
                        fallbackAnimWidths.put(key, currentProgress);
                    }

                    if (currentProgress > 0.01f) {
                        int maxW = isBool ? 24 : 32;
                        int bw = (int) (currentProgress * maxW);
                        if (bw > 0) {
                            int bh = 9;
                            int bx = -bw - 1;
                            int by = py + 2;

                            int copperCol = 0xFFB35E38;
                            int bgCol = 0xFF0D0C0B;

                            if (isBool) {
                                boolean isTrue = valStr.equalsIgnoreCase("true");
                                int pillCol = isTrue ? 0xFF388E3C : 0xFF333333;

                                g.fill(bx, by + 1, bx + bw, by + bh - 1, copperCol);
                                g.fill(bx + 1, by, bx + bw - 1, by + bh, copperCol);

                                g.fill(bx + 1, by + 2, bx + bw - 1, by + bh - 2, pillCol);
                                g.fill(bx + 2, by + 1, bx + bw - 2, by + bh - 1, pillCol);

                                int knobW = 8;
                                int knobX = isTrue ? (bx + bw - knobW - 2) : (bx + 2);
                                int knobCol = isTrue ? 0xFFFFFFFF : 0xFFAAAAAA;
                                g.fill(knobX, by + 2, knobX + knobW, by + bh - 2, knobCol);
                            } else {

                                g.fill(bx, by, bx + bw, by + bh, copperCol);
                                g.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, bgCol);

                                if (isEditing) {

                                    int focusCol = 0xFFFFA500;
                                    g.fill(bx, by, bx + bw, by + 1, focusCol);
                                    g.fill(bx, by + bh - 1, bx + bw, by + bh, focusCol);
                                    g.fill(bx, by, bx + 1, by + bh, focusCol);
                                    g.fill(bx + bw - 1, by, bx + bw, by + bh, focusCol);
                                }

                                String textToDraw = valStr;
                                if (isEditing) {
                                    textToDraw += "_";
                                }
                                String elidedText = elide(textToDraw, bw - 4);
                                g.drawString(this.font, elidedText, bx + 2, by + 1, isEditing ? 0xFFFFFFFF : 0xFF88AA88);
                            }
                        }
                    }
                }
            }

            for (int i = 0; i < outs.size(); i++) {
                String pn = outs.get(i);
                int py = insetY + i * ROW_H + 2;
                int px = nw - 3;
                boolean conn = isOutputConnected(node.getId(), pn);
                int pcol = getPortColor(node, pn, true);
                boolean isPortHovered = hoveredPortNodeId != null
                    && hoveredPortNodeId.equals(node.getId())
                    && hoveredPortName != null
                    && hoveredPortName.equals(pn)
                    && hoveredPortIsOutput;
                if (isPortHovered) {
                    g.fill(px - 4, py + 2, px + 5, py + 11, 0x44FFFFFF);
                }
                drawPort(g, px, py + 6, pcol, !conn, true);
                int maxPortW = nw / 2 - 14;
                String elidedPn = elide(pn, maxPortW);
                int pw = this.font.width(elidedPn);
                g.drawString(this.font, elidedPn, px - 9 - pw, py + 2, isPortHovered ? 0xFFFFFFFF : 0xFFACAFB0);
            }

            int propSY = insetY + maxP * ROW_H + 2;
            renderNodeProps(g, node, 4, nw - 8, propSY);
        }

        g.flush();
        g.pose().popPose();
    }

    private void renderNodeProps(GuiGraphics g, AlgoNode node, int sx, int sw, int py) {
        boolean editing = node.getId().equals(inlineNodeId) && inlineActive;

        if (node instanceof TextNode tn) {
            String val = editing && "text".equals(inlineField) ? inlineBox.getValue() + "_" : tn.getText();
            if (expandedTextNodes.contains(node.getId())) {
                List<String> lines = splitComment("\"" + val + "\"", sw - 16);
                int multilineH = lines.size() * 10 + 6;
                drawPropRowMultiline(g, sx, sw, py, multilineH, lines, 0xFF88AA88, editing);
            } else {
                if (val.length() > 13) val = val.substring(0, 11) + "…";
                drawPropRow(g, sx, sw, py, "\"" + val + "\"", 0xFF88AA88, editing);
            }

        } else if (node instanceof NumberNode nn) {
            String val = editing && "number".equals(inlineField) ? inlineBox.getValue() + "_" : nn.getValueString();
            drawPropRow(g, sx, sw, py, val, 0xFF88AACC, editing);

        } else if (node instanceof BoolNode bn) {
            boolean val = bn.getValue();
            int ph = PROP_H;
            int bx = sx + 4;
            int bw = sw - 8;

            int btnBg = val ? 0xFFC8963E : 0xFF5A5D5E;
            int btnHighlight = val ? 0xFFE9C583 : 0xFF808284;
            int btnShadow = val ? 0xFF8C5F1C : 0xFF383A3B;

            g.fill(bx, py + 2, bx + bw, py + ph - 2, 0xFF141312);

            g.fill(bx + 1, py + 3, bx + bw - 1, py + ph - 3, btnBg);

            g.fill(bx + 1, py + 3, bx + bw - 1, py + 4, btnHighlight);
            g.fill(bx + 1, py + 3, bx + 2, py + ph - 3, btnHighlight);

            g.fill(bx + bw - 2, py + 3, bx + bw - 1, py + ph - 3, btnShadow);
            g.fill(bx + 1, py + ph - 4, bx + bw - 1, py + ph - 3, btnShadow);

            String label = val ? "TRUE" : "FALSE";
            int textCol = val ? 0xFF88FF88 : 0xFFFF8888;
            int tw = this.font.width(label);
            g.drawString(this.font, label, bx + (bw - tw) / 2, py + 5, textCol);

        } else if (node instanceof RedstoneOutputNode ron) {
            String side;
            if (isLanguageUa()) {
                side = switch (ron.getSide().toLowerCase(Locale.ROOT)) {
                    case "north" -> "▲ ПІВНІЧ"; case "south" -> "▼ ПІВДЕНЬ";
                    case "east"  -> "► СХІД";   case "west"  -> "◄ ЗАХІД";
                    case "up"    -> "↑ ВЕРХ";   case "down"  -> "↓ НИЗ";
                    default -> ron.getSide().toUpperCase(Locale.ROOT);
                };
            } else if (isLanguageRu()) {
                side = switch (ron.getSide().toLowerCase(Locale.ROOT)) {
                    case "north" -> "▲ СЕВЕР";  case "south" -> "▼ ЮГ";
                    case "east"  -> "► ВОСТОК"; case "west"  -> "◄ ЗАПАД";
                    case "up"    -> "↑ ВВЕРХ";  case "down"  -> "↓ ВНИЗ";
                    default -> ron.getSide().toUpperCase(Locale.ROOT);
                };
            } else {
                side = switch (ron.getSide().toLowerCase(Locale.ROOT)) {
                    case "north" -> "▲ NORTH"; case "south" -> "▼ SOUTH";
                    case "east"  -> "► EAST";  case "west"  -> "◄ WEST";
                    case "up"    -> "↑ UP";    case "down"  -> "↓ DOWN";
                    default -> ron.getSide().toUpperCase(Locale.ROOT);
                };
            }
            drawPropRow(g, sx, sw, py, side, 0xFFCC8888, false);

        } else if (node instanceof SignalNode sn) {
            String l = sn.getLegacyChannel();
            g.drawString(this.font, (l != null && !l.isBlank()) ? "ch: " + l : "ch: (wired)",
                    sx + 8, py + 4, 0xFF666666);

        } else if (node instanceof VariableNode vn) {
            g.drawString(this.font, "get: " + trunc(vn.getVariableName(), 12), sx + 8, py + 4, 0xFF888888);
        } else if (node instanceof SetVariableNode svn) {
            g.drawString(this.font, "set: " + trunc(svn.getVariableName(), 12), sx + 8, py + 4, 0xFF888888);
        } else if (node instanceof com.radiologistics.create.node.nodes.GetListNode gln) {
            g.drawString(this.font, "get list: " + trunc(gln.getVariableName(), 12), sx + 8, py + 4, 0xFF888888);
        } else if (node instanceof com.radiologistics.create.node.nodes.SetListNode sln) {
            g.drawString(this.font, "set list: " + trunc(sln.getVariableName(), 12), sx + 8, py + 4, 0xFF888888);
        } else if (node instanceof com.radiologistics.create.node.nodes.CustomNode cn) {
            int ph = PROP_H;
            int bx = sx + 4;
            int bw = sw - 8;
            g.fill(bx, py + 2, bx + bw, py + ph - 2, 0xFF141312);
            int btnBg = 0xFFC8963E;
            int btnHighlight = 0xFFE9C583;
            int btnShadow = 0xFF8C5F1C;
            g.fill(bx + 1, py + 3, bx + bw - 1, py + ph - 3, btnBg);
            g.fill(bx + 1, py + 3, bx + bw - 1, py + 4, btnHighlight);
            g.fill(bx + 1, py + 3, bx + 2, py + ph - 3, btnHighlight);
            g.fill(bx + bw - 2, py + 3, bx + bw - 1, py + ph - 3, btnShadow);
            g.fill(bx + 1, py + ph - 4, bx + bw - 1, py + ph - 3, btnShadow);
            String label = tr("radiologistics.gui.btn_open", "ВІДКРИТИ", "ОТКРЫТЬ", "OPEN");
            int tw = this.font.width(label);
            g.drawString(this.font, label, bx + (bw - tw) / 2, py + 5, 0xFFFFEAA0);
        } else if (node instanceof LinkInputNode lin) {
            boolean active1 = activeFreqSlot == 0 && node == selectedNode;
            boolean active2 = activeFreqSlot == 1 && node == selectedNode;

            int cx = sx + sw / 2;
            g.fill(cx - 28, py, cx + 28, py + 18, 0xFF141312);
            g.fill(cx - 27, py + 1, cx + 27, py + 17, THEME_REDSTONE.insetBg);

            int border1 = active1 ? 0xFFFFD700 : 0xFFC00000;
            g.fill(cx - 22, py + 1, cx - 4, py + 17, border1);
            g.fill(cx - 21, py + 2, cx - 5, py + 16, 0xFF0D0C0B);

            ItemStack stk1 = getItemStackFromId(lin.getFreq1(), lin.getFreqColor1());
            if (!stk1.isEmpty()) {
                g.renderFakeItem(stk1, cx - 21, py + 1);
            } else {
                int tw = this.font.width("—");
                g.drawString(this.font, "—", cx - 21 + (16 - tw) / 2, py + 5, 0xFF888888);
            }

            int border2 = active2 ? 0xFFFFD700 : 0xFF2F5597;
            g.fill(cx + 4, py + 1, cx + 22, py + 17, border2);
            g.fill(cx + 5, py + 2, cx + 21, py + 16, 0xFF0D0C0B);

            ItemStack stk2 = getItemStackFromId(lin.getFreq2(), lin.getFreqColor2());
            if (!stk2.isEmpty()) {
                g.renderFakeItem(stk2, cx + 5, py + 1);
            } else {
                int tw = this.font.width("—");
                g.drawString(this.font, "—", cx + 5 + (16 - tw) / 2, py + 5, 0xFF888888);
            }

        } else if (node instanceof LinkOutputNode lon) {
            boolean active1 = activeFreqSlot == 0 && node == selectedNode;
            boolean active2 = activeFreqSlot == 1 && node == selectedNode;

            int cx = sx + sw / 2;
            g.fill(cx - 28, py, cx + 28, py + 18, 0xFF141312);
            g.fill(cx - 27, py + 1, cx + 27, py + 17, THEME_REDSTONE.insetBg);

            int border1 = active1 ? 0xFFFFD700 : 0xFFC00000;
            g.fill(cx - 22, py + 1, cx - 4, py + 17, border1);
            g.fill(cx - 21, py + 2, cx - 5, py + 16, 0xFF0D0C0B);

            ItemStack stk1 = getItemStackFromId(lon.getFreq1(), lon.getFreqColor1());
            if (!stk1.isEmpty()) {
                g.renderFakeItem(stk1, cx - 21, py + 1);
            } else {
                int tw = this.font.width("—");
                g.drawString(this.font, "—", cx - 21 + (16 - tw) / 2, py + 5, 0xFF888888);
            }

            int border2 = active2 ? 0xFFFFD700 : 0xFF2F5597;
            g.fill(cx + 4, py + 1, cx + 22, py + 17, border2);
            g.fill(cx + 5, py + 2, cx + 21, py + 16, 0xFF0D0C0B);

            ItemStack stk2 = getItemStackFromId(lon.getFreq2(), lon.getFreqColor2());
            if (!stk2.isEmpty()) {
                g.renderFakeItem(stk2, cx + 5, py + 1);
            } else {
                int tw = this.font.width("—");
                g.drawString(this.font, "—", cx + 5 + (16 - tw) / 2, py + 5, 0xFF888888);
            }
        } else if (node instanceof GyroscopeNode) {

        } else if (node instanceof GyroscopePositionNode) {

        } else if (node instanceof GyroscopeTargetNode) {

        } else if (node instanceof AntennaOutputNode) {
            g.drawString(this.font, "ch + msg  →  wired", sx + 8, py + 4, 0xFF666666);
        } else if (node instanceof BoolViewerNode bvn) {
            int ph = PROP_H;
            g.fill(sx + 4, py + 2, sx + sw - 4, py + ph - 2, 0xFF141312);

            if (!bvn.hasValue()) {
                g.fill(sx + 5, py + 3, sx + sw - 5, py + ph - 3, 0xFF222222);
                String offlineStr = tr("radiologistics.gui.offline", "ОФЛАЙН", "ОФФЛАЙН", "OFFLINE");
                int lw = this.font.width(offlineStr);
                g.drawString(this.font, offlineStr, sx + (sw - lw) / 2, py + 5, 0xFF5F5A57);
            } else {
                boolean val = bvn.getLastValue();
                int bg = val ? 0xFF1E3A1E : 0xFF3A1E1E;
                int fg = val ? 0xFF88FF88 : 0xFFFF8888;
                g.fill(sx + 5, py + 3, sx + sw - 5, py + ph - 3, bg);

                String lbl = val
                    ? tr("radiologistics.gui.active", "● АКТИВНО", "● АКТИВНО", "● ACTIVE")
                    : tr("radiologistics.gui.inactive", "○ НЕАКТИВНО", "○ НЕАКТИВНО", "○ INACTIVE");
                int lw = this.font.width(lbl);
                g.drawString(this.font, lbl, sx + (sw - lw) / 2, py + 5, fg);
            }
        } else if (node instanceof NumberViewerNode nvn) {
            int ph = PROP_H;
            g.fill(sx + 4, py + 2, sx + sw - 4, py + ph - 2, 0xFF141312);
            g.fill(sx + 5, py + 3, sx + sw - 5, py + ph - 3, 0xFF110F0E);

            if (!nvn.hasValue()) {
                int lw = this.font.width("—");
                g.drawString(this.font, "—", sx + (sw - lw) / 2, py + 5, 0xFF5F5A57);
            } else {
                double val = nvn.getLastValue();
                String lbl;
                if (val == (long) val) {
                    lbl = String.format(Locale.ROOT, "%d", (long) val);
                } else {
                    lbl = String.format(Locale.ROOT, "%.4f", val);
                    if (lbl.indexOf('.') > 0) {
                        lbl = lbl.replaceAll("0*$", "").replaceAll("\\.$", "");
                    }
                }
                if (lbl.length() > 14) lbl = lbl.substring(0, 12) + "…";

                int lw = this.font.width(lbl);
                g.drawString(this.font, lbl, sx + (sw - lw) / 2, py + 5, 0xFFFF8400);
            }
        } else if (node instanceof com.radiologistics.create.node.nodes.ShapeNode sn) {
            String shapeRaw = sn.getShape().toLowerCase(Locale.ROOT);
            String val;
            if (isLanguageUa()) {
                val = switch (shapeRaw) {
                    case "rect", "rectangle" -> "ПРЯМОКУТНИК";
                    case "circle"            -> "КОЛО";
                    case "line"              -> "ЛІНІЯ";
                    case "text"              -> "ТЕКСТ";
                    default                  -> sn.getShape().toUpperCase(Locale.ROOT);
                };
            } else if (isLanguageRu()) {
                val = switch (shapeRaw) {
                    case "rect", "rectangle" -> "ПРЯМОУГОЛЬНИК";
                    case "circle"            -> "КРУГ";
                    case "line"              -> "ЛИНИЯ";
                    case "text"              -> "ТЕКСТ";
                    default                  -> sn.getShape().toUpperCase(Locale.ROOT);
                };
            } else {
                val = sn.getShape().toUpperCase(Locale.ROOT);
            }
            int ph = PROP_H;
            int bx = sx + 4;
            int bw = sw - 8;
            int btnBg = 0xFF5A5D5E;
            int btnHighlight = 0xFF808284;
            int btnShadow = 0xFF383A3B;
            g.fill(bx, py + 2, bx + bw, py + ph - 2, 0xFF141312);
            g.fill(bx + 1, py + 3, bx + bw - 1, py + ph - 3, btnBg);
            g.fill(bx + 1, py + 3, bx + bw - 1, py + 4, btnHighlight);
            g.fill(bx + 1, py + 3, bx + 2, py + ph - 3, btnHighlight);
            g.fill(bx + bw - 2, py + 3, bx + bw - 1, py + ph - 3, btnShadow);
            g.fill(bx + 1, py + ph - 4, bx + bw - 1, py + ph - 3, btnShadow);
            int textCol = 0xFFACAFB0;
            int tw = this.font.width(val);
            g.drawString(this.font, val, bx + (bw - tw) / 2, py + 5, textCol);
        } else if (node instanceof TextViewerNode tvn) {
            if (expandedTextNodes.contains(node.getId())) {
                String val = tvn.hasValue() ? tvn.getLastValue() : "—";
                List<String> lines = splitComment(val, sw - 16);
                int multilineH = lines.size() * 10 + 6;
                drawPropRowMultiline(g, sx, sw, py, multilineH, lines, 0xFF88AA88, false);
            } else {
                int ph = PROP_H;
                g.fill(sx + 4, py + 2, sx + sw - 4, py + ph - 2, 0xFF141312);
                g.fill(sx + 5, py + 3, sx + sw - 5, py + ph - 3, 0xFF0D0C0B);

                if (!tvn.hasValue()) {
                    int lw = this.font.width("—");
                    g.drawString(this.font, "—", sx + (sw - lw) / 2, py + 5, 0xFF5F5A57);
                } else {
                    String lbl = tvn.getLastValue();
                    if (lbl.length() > 14) lbl = lbl.substring(0, 12) + "…";
                    int lw = this.font.width(lbl);
                    g.drawString(this.font, lbl, sx + (sw - lw) / 2, py + 5, 0xFF88AA88);
                }
            }
        } else if (node instanceof com.radiologistics.create.node.nodes.GizmosViewNode gvn) {

            int canvasX = sx + 4;
            int canvasY = py;
            int canvasW = sw - 8;
            int canvasH = 80;

            g.fill(canvasX,     canvasY,     canvasX + canvasW, canvasY + canvasH, 0xFF141312);
            g.fill(canvasX + 1, canvasY + 1, canvasX + canvasW - 1, canvasY + canvasH - 1, 0xFF0A0908);
            if (gvn.getLastCount() == 0) {

                String lbl = tr("radiologistics.gui.no_signal", "немає сигналу", "нет сигнала", "no signal");
                int lw = this.font.width(lbl);
                g.drawString(this.font, lbl, canvasX + (canvasW - lw) / 2, canvasY + canvasH / 2 - 4, 0xFF444444);
            } else {

                for (long[] rect : gvn.getPreviewRects()) {
                    int rx = canvasX + 1 + (int)(rect[0] * (canvasW - 2) / 1000);
                    int ry = canvasY + 1 + (int)(rect[1] * (canvasH - 2) / 1000);
                    int rw = Math.max(1, (int)(rect[2] * (canvasW - 2) / 1000));
                    int rh = Math.max(1, (int)(rect[3] * (canvasH - 2) / 1000));
                    int col = (int) rect[4];
                    g.fill(rx, ry, rx + rw, ry + rh, col);
                }

                String cnt = gvn.getLastCount() + "x";
                g.drawString(this.font, cnt, canvasX + canvasW - this.font.width(cnt) - 3, canvasY + 2, 0xAAB76D55);
            }
        } else if (node instanceof com.radiologistics.create.node.nodes.JammerNode jn) {
            int ph = PROP_H;
            g.fill(sx + 4, py + 2, sx + sw - 4, py + ph - 2, 0xFF141312);
            g.fill(sx + 5, py + 3, sx + sw - 5, py + ph - 3, 0xFF0D0C0B);

            int jamCount = getJammerCount();
            int dist = 150 * jamCount;
            int chans = 5 * jamCount;

            String text = isLanguageUa()
                ? "Радіус: " + dist + "м | Канали: " + chans
                : (isLanguageRu()
                    ? "Радиус: " + dist + "м | Каналы: " + chans
                    : "Radius: " + dist + "m | Chans: " + chans);

            int tw = this.font.width(text);
            if (tw > sw - 12) {
                text = dist + "m | " + chans + " ch";
                tw = this.font.width(text);
            }
            g.drawString(this.font, text, sx + (sw - tw) / 2, py + 5, 0xFFFF5555);
        }
    }

    private void drawPropRow(GuiGraphics g, int sx, int sw, int py,
                              String label, int textColor, boolean isActive) {
        int ph = PROP_H;
        int borderCol = isActive ? 0xFFFFA500 : 0xFF141312;
        g.fill(sx + 4, py + 2, sx + sw - 4, py + ph - 2, borderCol);

        int bg = isActive ? 0xFF2A2826 : 0xFF0D0C0B;
        g.fill(sx + 5, py + 3, sx + sw - 5, py + ph - 3, bg);

        if (!isActive) {
            g.drawString(this.font, "⚙", sx + sw - 14, py + 4, 0xFF6E655E);
        }
        g.drawString(this.font, label, sx + 8, py + 5, textColor);
    }

    private void drawPropRowMultiline(GuiGraphics g, int sx, int sw, int py, int height,
                                       List<String> lines, int textColor, boolean isActive) {
        int borderCol = isActive ? 0xFFFFA500 : 0xFF141312;
        g.fill(sx + 4, py + 2, sx + sw - 4, py + height - 2, borderCol);

        int bg = isActive ? 0xFF2A2826 : 0xFF0D0C0B;
        g.fill(sx + 5, py + 3, sx + sw - 5, py + height - 3, bg);

        int lineY = py + 5;
        for (String line : lines) {
            g.drawString(this.font, line, sx + 8, lineY, textColor);
            lineY += 10;
        }
    }

    private void renderHotbar(GuiGraphics g) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        int hx = SIDEBAR_W + (this.width - SIDEBAR_W - 180) / 2;
        int hy = this.height - 54;
        g.fill(hx - 4, hy - 18, hx + 184, hy + 22, 0xDD1F1F1F);
        g.fill(hx - 4, hy - 18, hx + 184, hy - 17, 0xFF3C3C3C);
        String slotPrompt = isLanguageUa()
            ? "Клікніть слот → част. " + (activeFreqSlot == 0 ? "1" : "2")
            : (isLanguageRu()
                ? "Кликните слот → част. " + (activeFreqSlot == 0 ? "1" : "2")
                : "Click slot → freq " + (activeFreqSlot == 0 ? "1" : "2"));
        g.drawString(this.font, slotPrompt, hx, hy - 14, 0xFF888888);
        for (int i = 0; i < 9; i++) {
            int sx = hx + i * 20;
            boolean selSlot = (i == activeFreqSlot);
            g.fill(sx, hy, sx + 18, hy + 18, selSlot ? 0xFF2A3A2A : 0xFF1E1E1E);
            g.fill(sx, hy, sx + 18, hy + 1,  selSlot ? 0xFF4CAF50 : 0xFF333333);
            ItemStack stk = player.getInventory().getItem(i);
            if (!stk.isEmpty()) {
                g.renderFakeItem(stk, sx + 1, hy + 1);
                g.renderItemDecorations(this.font, stk, sx + 1, hy + 1);
            } else {
                g.drawString(this.font, "−", sx + 6, hy + 5, 0xFF555555);
            }
        }
    }

    private void openInlineEdit(AlgoNode node, String field, String value) {
        if (!"export".equals(field) && !"import".equals(field)) {
            pushUndoState();
        }
        inlineNodeId = node != null ? node.getId() : null;
        inlineField  = field;
        inlineActive = true;
        positionInlineBox(node);
        inlineBox.visible = true;

        this.setFocused(inlineBox);
        inlineBox.setFocused(true);
        inlineBox.setMaxLength("label".equals(field) ? AlgoNode.MAX_LABEL_LENGTH : 256);
        inlineBox.setValue(value);
        inlineBox.setCursorPosition(value.length());
        inlineBox.setHighlightPos(value.length());
    }

    private void positionInlineBox(AlgoNode node) {
        if (showFileDialog && fileDialogExport) {
            int x = (this.width - 250) / 2;
            int y = (this.height - 200) / 2;
            inlineBox.setX(x + 16);
            inlineBox.setY(y + 36);
            inlineBox.setWidth(218);
        } else {
            inlineBox.setX(-600);
            inlineBox.setY(-600);
            inlineBox.setWidth(10);
        }
    }

    private void closeInlineEdit() {
        if (inlineActive && "var_rename".equals(inlineField) && inlineVarName != null) {
            String newName = inlineBox.getValue().trim();
            if (!newName.isEmpty() && !newName.equals(inlineVarName)) {
                if (!graph.getVariables().containsKey(newName)) {
                    pushUndoState();
                    Object val = graph.getVariables().remove(inlineVarName);
                    graph.getVariables().put(newName, val != null ? val : "");
                    String type = graph.getVariableTypes().remove(inlineVarName);
                    graph.getVariableTypes().put(newName, type != null ? type : "text");
                    for (AlgoNode n : graph.getNodes().values()) {
                        if (n instanceof VariableNode vn && vn.getVariableName().equals(inlineVarName)) {
                            vn.setVariableName(newName);
                        }
                        if (n instanceof SetVariableNode sv && sv.getVariableName().equals(inlineVarName)) {
                            sv.setVariableName(newName);
                        }
                        if (n instanceof com.radiologistics.create.node.nodes.GetListNode gl && gl.getVariableName().equals(inlineVarName)) {
                            gl.setVariableName(newName);
                        }
                        if (n instanceof com.radiologistics.create.node.nodes.SetListNode sl && sl.getVariableName().equals(inlineVarName)) {
                            sl.setVariableName(newName);
                        }
                    }
                    if (inlineVarName.equals(selectedVar)) {
                        selectedVar = newName;
                    }
                }
            }
        }
        if (inlineActive && "label".equals(inlineField) && inlineNodeId != null) {
            AlgoNode labelled = graph.getNodes().get(inlineNodeId);
            if (labelled != null) {
                labelled.setLabel(inlineBox.getValue().strip());
                isDirty = true;
            }
        }
        if (inlineActive && inlineField != null && inlineField.startsWith("port_val:") && inlineNodeId != null) {
            String pn = inlineField.substring("port_val:".length());
            String val = inlineBox.getValue().trim();
            if (val.isEmpty()) {
                visibleFallbackPorts.remove(inlineNodeId + ":" + pn);
            }
        }
        inlineActive = false;
        inlineNodeId = null;
        inlineField  = null;
        inlineVarName = null;
        inlineBox.visible = false;
        inlineBox.setFocused(false);
        inlineBox.setX(-600);
        inlineBox.setY(-600);
        inlineBox.setWidth(10);
        this.setFocused(null);
    }

    private void onInlineChange(String text) {
        if (!inlineActive) return;
        if (showFileDialog) return;
        if ("var_rename".equals(inlineField)) return;
        if (inlineVarName != null) {
            graph.getVariables().put(inlineVarName, text);
            return;
        }
        if (inlineNodeId == null) return;
        AlgoNode node = graph.getNodes().get(inlineNodeId);
        if (node == null) return;

        if (inlineField != null && inlineField.startsWith("port_val:")) {
            String portName = inlineField.substring("port_val:".length());
            if (text.isEmpty()) {
                node.getDefaultPortValues().remove(portName);
            } else {
                node.getDefaultPortValues().put(portName, text);
            }
            return;
        }

        switch (inlineField) {
            case "text"    -> { if (node instanceof TextNode tn)          tn.setText(text); }
            case "number"  -> { if (node instanceof NumberNode nn) {
                try { nn.setValue(Double.parseDouble(text.replace(",", "."))); }
                catch (NumberFormatException ignored) {}
            }}
            case "comment" -> { if (node instanceof com.radiologistics.create.node.nodes.CommentNode cn) cn.setComment(text); }
            case "label"   -> node.setLabel(text);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        long currentTime = System.currentTimeMillis();
        boolean isDoubleClick = (button == 0) && (currentTime - lastNodeClickTime < 250) && (Math.abs(mx - lastNodeClickX) < 5) && (Math.abs(my - lastNodeClickY) < 5);
        lastNodeClickTime = currentTime;
        lastNodeClickX = mx;
        lastNodeClickY = my;

        if (showHelpOverlay) {
            showHelpOverlay = false;
            return true;
        }

        if (showQuickSearch) {
            int qx = (int) quickSearchX;
            int qy = (int) quickSearchY;
            int qw = 140;
            int qh = 24 + quickSearchMatches.size() * 16;

            boolean inPopup = mx >= qx && mx <= qx + qw && my >= qy && my <= qy + qh;
            if (inPopup) {
                if (my < qy + 22) {
                    super.mouseClicked(mx, my, button);
                } else {
                    int idx = (int)((my - (qy + 22)) / 16);
                    if (idx >= 0 && idx < quickSearchMatches.size()) {
                        spawnSearchedNode(quickSearchMatches.get(idx)[1]);
                    }
                    closeQuickSearch();
                }
                return true;
            } else {
                closeQuickSearch();
                return true;
            }
        }

        if (ponderOpen) {
            handlePonderClick((int)mx, (int)my);
            return true;
        }

        if (showFileDialog) {
            int w = 250;
            int h = 200;
            int x = (this.width - w) / 2;
            int y = (this.height - h) / 2;
            boolean inDialog = mx >= x && mx <= x + w && my >= y && my <= y + h;
            if (!inDialog) {
                closeFileDialog();
                return true;
            }

            int[] list = schemeListArea();
            int lx = list[0];
            int ly = list[1];
            int lw = list[2];
            int lh = list[3];

            if (mx >= lx + 2 && mx < lx + lw - 12 && my >= ly + 2 && my < ly + 2 + schemeListRows() * 14) {
                int clickedRow = (int) ((my - ly - 2) / 14);
                int startIdx = (int) schemeScrollOffset;
                int idx = startIdx + clickedRow;
                if (idx >= 0 && idx < availableSchemes.size()) {
                    selectedSchemeIndex = idx;
                    String name = availableSchemes.get(idx);
                    inlineBox.setValue(name);

                    long now = System.currentTimeMillis();
                    if (idx == lastClickedIndex && now - lastClickTime < 300) {
                        handleFileDialogSubmit();
                    } else {
                        lastClickTime = now;
                        lastClickedIndex = idx;
                    }
                    return true;
                }
            }

            int maxVisible = schemeListRows();
            if (availableSchemes.size() > maxVisible) {
                int sbX = lx + lw - 10;
                int sbY = ly + 2;
                int sbH = lh - 4;
                if (mx >= sbX && mx <= sbX + 8 && my >= sbY && my <= sbY + sbH) {
                    draggingSchemeScrollbar = true;
                    updateSchemeScrollFromMouse(my, sbY, sbH, maxVisible);
                    return true;
                }
            }

            if (fileDialogExport) {
                int bx = inlineBox.getX(), by = inlineBox.getY();
                boolean inBox = mx >= bx && mx <= bx + inlineBox.getWidth()
                             && my >= by && my <= by + 14;
                if (inBox) {
                    inlineBox.setFocused(true);
                    this.setFocused(inlineBox);
                    return true;
                }
            }

            int b1x = x + 10, b1y = y + h - 23, b1w = 70, b1h = 18;
            if (mx >= b1x && mx < b1x + b1w && my >= b1y && my < b1y + b1h) {
                handleFileDialogSubmit();
                return true;
            }

            int b2x = x + 85, b2y = y + h - 23, b2w = 65, b2h = 18;
            if (mx >= b2x && mx < b2x + b2w && my >= b2y && my < b2y + b2h) {
                closeFileDialog();
                return true;
            }

            int b3x = x + 155, b3y = y + h - 23, b3w = 85, b3h = 18;
            if (mx >= b3x && mx < b3x + b3w && my >= b3y && my < b3y + b3h) {
                java.io.File dir = new java.io.File(net.minecraft.client.Minecraft.getInstance().gameDirectory, "radiologistics_schemes");
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                net.minecraft.Util.getPlatform().openFile(dir);
                return true;
            }

            return true;
        }

        if (inlineActive) {
            int bx = inlineBox.getX(), by = inlineBox.getY();
            boolean inBox = mx >= bx && mx <= bx + inlineBox.getWidth()
                         && my >= by && my <= by + 14;
            if (!inBox) closeInlineEdit();
        }

        if (mx >= this.width - 24 && mx <= this.width - 6 && my >= 6 && my <= 24) {
            showHelpOverlay = !showHelpOverlay;
            playClickSound();
            return true;
        }

        int by0 = this.height - 28;
        if (my >= by0 && mx >= SIDEBAR_W) {
            if (mx >= this.width - 250 && mx < this.width - 250 + 54 && my >= this.height - 23 && my < this.height - 23 + 18) {
                startExport();
                playClickSound();
                return true;
            }
            if (mx >= this.width - 190 && mx < this.width - 190 + 54 && my >= this.height - 23 && my < this.height - 23 + 18) {
                startImport();
                playClickSound();
                return true;
            }
            if (mx >= this.width - 130 && mx < this.width - 130 + 54 && my >= this.height - 23 && my < this.height - 23 + 18) {
                saveAndClose();
                playClickSound();
                return true;
            }
            if (mx >= this.width - 70 && mx < this.width - 70 + 54 && my >= this.height - 23 && my < this.height - 23 + 18) {
                this.onClose();
                playClickSound();
                return true;
            }
        }

        if (mx < SIDEBAR_W) {
            int totalHeight = getSidebarContentHeight();
            int sbH = this.height - 22;
            if (totalHeight > sbH && mx >= SIDEBAR_W - 10 && mx <= SIDEBAR_W - 3 && my >= 22) {
                draggingSidebarScrollbar = true;
                updateSidebarScrollFromMouse(my, 22, sbH, totalHeight);
                return true;
            }
            handleSidebarClick(mx, my);
            return true;
        }

        if ((selectedNode instanceof LinkInputNode || selectedNode instanceof LinkOutputNode)
                && handleHotbarClick(mx, my)) {
            return true;
        }

        double cmx = toCanvasX(mx);
        double cmy = toCanvasY(my);

        String exemptKey = null;
        for (AlgoNode node : graph.getNodes().values()) {
            for (String pn : node.getInputPorts()) {
                double[] pp = portCanvasPos(node, pn, false);
                if (dist2(cmx, cmy, pp[0], pp[1]) < 36) {
                    exemptKey = node.getId() + ":" + pn;
                    break;
                }
            }
            if (exemptKey != null) break;

            if (!(node instanceof com.radiologistics.create.node.nodes.CommentNode)) {
                double nx = node.getX(), ny = node.getY();
                int insetY = headerH(node) + 3;
                List<String> ins = node.getInputPorts();
                for (int j = 0; j < ins.size(); j++) {
                    String pn = ins.get(j);
                    boolean conn = isInputConnected(node.getId(), pn);
                    if (!conn) {
                        String key = node.getId() + ":" + pn;
                        String val = node.getDefaultPortValues().getOrDefault(pn, "");
                        boolean isVisible = !val.isEmpty() || visibleFallbackPorts.contains(key);
                        if (isVisible) {
                            int py = insetY + j * ROW_H + 2;
                            boolean isBool = isBooleanPort(node, pn);
                            int bw = isBool ? 24 : 32;
                            double bx = nx - bw - 1;
                            double by = ny + py + 2;
                            if (cmx >= bx && cmx <= bx + bw && cmy >= by && cmy <= by + 9) {
                                exemptKey = key;
                                break;
                            }
                        }
                    }
                }
            }
            if (exemptKey != null) break;
        }

        hideEmptyFallbackPorts(exemptKey);

        for (AlgoNode node : graph.getNodes().values()) {
            for (String pn : node.getInputPorts()) {
                double[] pp = portCanvasPos(node, pn, false);
                if (dist2(cmx, cmy, pp[0], pp[1]) < 36) {
                    boolean conn = isInputConnected(node.getId(), pn);
                    if (!conn) {
                        String key = node.getId() + ":" + pn;
                        if (visibleFallbackPorts.contains(key)) {
                            String val = node.getDefaultPortValues().getOrDefault(pn, "");
                            if (val.isEmpty()) {
                                visibleFallbackPorts.remove(key);
                            }
                        } else {
                            visibleFallbackPorts.add(key);
                        }
                    }
                    wireSrcId = node.getId(); wireSrcPort = pn;
                    wireSrcOut = false; wireDragCX = cmx; wireDragCY = cmy;
                    return true;
                }
            }
            for (String pn : node.getOutputPorts()) {
                double[] pp = portCanvasPos(node, pn, true);
                if (dist2(cmx, cmy, pp[0], pp[1]) < 36) {
                    wireSrcId = node.getId(); wireSrcPort = pn;
                    wireSrcOut = true; wireDragCX = cmx; wireDragCY = cmy;
                    return true;
                }
            }
        }

        for (AlgoNode node : graph.getNodes().values()) {
            if (!(node instanceof com.radiologistics.create.node.nodes.CommentNode)) {
                double nx = node.getX(), ny = node.getY();
                int insetY = headerH(node) + 3;
                List<String> ins = node.getInputPorts();
                for (int j = 0; j < ins.size(); j++) {
                    String pn = ins.get(j);
                    boolean conn = isInputConnected(node.getId(), pn);
                    if (!conn) {
                        String key = node.getId() + ":" + pn;
                        String val = node.getDefaultPortValues().getOrDefault(pn, "");
                        boolean isVisible = !val.isEmpty() || visibleFallbackPorts.contains(key);
                        if (isVisible) {
                            int py = insetY + j * ROW_H + 2;
                            boolean isBool = isBooleanPort(node, pn);
                            int bw = isBool ? 24 : 32;
                            double bx = nx - bw - 1;
                            double by = ny + py + 2;
                            if (cmx >= bx && cmx <= bx + bw && cmy >= by && cmy <= by + 9) {
                                pushUndoState();
                                String currentVal = node.getDefaultPortValues().getOrDefault(pn, "");
                                if (isBool) {
                                    boolean nextVal = !currentVal.equalsIgnoreCase("true");
                                    node.getDefaultPortValues().put(pn, String.valueOf(nextVal));
                                    Minecraft.getInstance().getSoundManager().play(
                                            net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                                                    net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
                                } else {
                                    openInlineEdit(node, "port_val:" + pn, currentVal);
                                    visibleFallbackPorts.add(key);
                                }
                                return true;
                            }
                        }
                    }
                }
            }
        }

        for (int i = nodeOrder.size() - 1; i >= 0; i--) {
            String id = nodeOrder.get(i);
            AlgoNode node = graph.getNodes().get(id);
            if (node == null) continue;
            double nx = node.getX(), ny = node.getY();
            double totalH = nodeHeight(node);
            if (cmx >= nx && cmx <= nx + NODE_W && cmy >= ny && cmy <= ny + totalH) {
                if (isIndexedNode(node)) {
                    String title = nodeTitle(node.getType());
                    int maxTitleW = NODE_W - 36;
                    String elidedTitle = elide(title, maxTitleW);
                    int tw = this.font.width(elidedTitle);
                    int btnW = 12;
                    int gw = tw + 4 + btnW;
                    int gx = (NODE_W - gw) / 2;
                    int bx = gx + tw + 4;

                    double relX = cmx - nx;
                    double relY = cmy - ny;
                    if (relY >= 1 && relY <= HDR_H && relX >= bx - 3 && relX <= bx + btnW + 3) {
                        cycleNodeIndex(node);
                        return true;
                    }
                }

                nodeOrder.remove(id);
                nodeOrder.add(id);

                if (isDoubleClick && !(node instanceof com.radiologistics.create.node.nodes.CommentNode) && cmy <= ny + headerH(node)) {
                    selectedNode = node; selectedLink = null; selectedVar = null;
                    selectedNodeIds.clear();
                    selectedNodeIds.add(node.getId());
                    openInlineEdit(node, "label", node.getLabel());
                    return true;
                }

                if (node instanceof com.radiologistics.create.node.nodes.CommentNode cn) {
                    if (cmy >= ny + HDR_H) {
                        openInlineEdit(cn, "comment", cn.getComment());
                    }
                } else {
                    int maxP = Math.max(node.getInputPorts().size(), node.getOutputPorts().size());
                    double propCY = ny + headerH(node) + maxP * ROW_H + 3;
                    double propH;
                    if (node instanceof TextNode tn && expandedTextNodes.contains(node.getId())) {
                        boolean editing = node.getId().equals(inlineNodeId) && inlineActive;
                        String val = editing && "text".equals(inlineField) ? inlineBox.getValue() + "_" : tn.getText();
                        List<String> lines = splitComment("\"" + val + "\"", NODE_W - 16);
                        propH = lines.size() * 10 + 6;
                    } else if (node instanceof TextViewerNode tvn && expandedTextNodes.contains(node.getId())) {
                        String val = tvn.hasValue() ? tvn.getLastValue() : "—";
                        List<String> lines = splitComment(val, NODE_W - 16);
                        propH = lines.size() * 10 + 6;
                    } else {
                        propH = propRowCount(node) * PROP_H;
                    }
                    if (cmy >= propCY && cmy <= propCY + propH) {
                        handleNodePropClick(node, cmx - nx, isDoubleClick);
                    }
                }
                selectedNode = node; selectedLink = null; selectedVar = null;
                if (hasShiftDown()) {
                    if (selectedNodeIds.contains(node.getId())) {
                        selectedNodeIds.remove(node.getId());
                        if (selectedNode == node) {
                            selectedNode = selectedNodeIds.isEmpty() ? null : graph.getNodes().get(selectedNodeIds.iterator().next());
                        }
                    } else {
                        selectedNodeIds.add(node.getId());
                    }
                } else {
                    if (!selectedNodeIds.contains(node.getId())) {
                        selectedNodeIds.clear();
                        selectedNodeIds.add(node.getId());
                    }
                }
                dragging = node; dragOffX = cmx - nx; dragOffY = cmy - ny;
                dragStartState = graph.toNBT();
                return true;
            }
        }

        NodeLink hit = hitTestWire(cmx, cmy);
        if (hit != null) {
            selectedLink = hit; selectedNode = null; selectedVar = null;
            selectedNodeIds.clear();
            closeInlineEdit();
            return true;
        }

        selectedNode = null; selectedLink = null; selectedVar = null;
        selectedNodeIds.clear();
        closeInlineEdit();
        if (button == 0) {
            if (hasShiftDown()) {
                isBoxSelecting = true;
                boxSelectStartX = cmx;
                boxSelectStartY = cmy;
                boxSelectEndX = cmx;
                boxSelectEndY = cmy;
            } else {
                isPanning = true;
                panStartX = mx - panX;
                panStartY = my - panY;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private void handleNodePropClick(AlgoNode node, double relX, boolean isDoubleClick) {
        if (node instanceof BoolNode bn) {
            pushUndoState();
            bn.toggle();
        } else if (node instanceof com.radiologistics.create.node.nodes.ShapeNode sn) {
            pushUndoState();
            sn.cycle();
        } else if (node instanceof RedstoneOutputNode ron) {
            pushUndoState();
            List<String> sides = List.of("north", "south", "east", "west", "up", "down");
            int idx = sides.indexOf(ron.getSide().toLowerCase());
            ron.setSide(sides.get((idx + 1) % sides.size()));
        } else if (node instanceof TextNode tn) {
            if (isDoubleClick) {
                if (expandedTextNodes.contains(node.getId())) {
                    expandedTextNodes.remove(node.getId());
                } else {
                    expandedTextNodes.add(node.getId());
                }
            } else {
                openInlineEdit(node, "text", tn.getText());
            }
        } else if (node instanceof TextViewerNode tvn) {
            if (isDoubleClick) {
                if (expandedTextNodes.contains(node.getId())) {
                    expandedTextNodes.remove(node.getId());
                } else {
                    expandedTextNodes.add(node.getId());
                }
            }
        } else if (node instanceof NumberNode nn) {
            openInlineEdit(node, "number", nn.getValueString());
        } else if (node instanceof com.radiologistics.create.node.nodes.CustomNode cn) {
            net.minecraft.client.Minecraft.getInstance().setScreen(new com.radiologistics.create.gui.CustomNodeEditorScreen(this, cn));
        } else if (node instanceof LinkInputNode || node instanceof LinkOutputNode) {
            if (relX < NODE_W / 2.0) {
                activeFreqSlot = 0;
            } else {
                activeFreqSlot = 1;
            }
            Minecraft.getInstance().getSoundManager().play(
                    net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                            net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    private void handleSidebarClick(double mx, double my) {
        int y = 24 + (int) leftScrollY;

        y += 22;
        for (String[] card : CONSTANT_CARDS) {
            if (my >= y && my < y + 28) { addNewNode(card[1]); return; }
            y += 30;
        }

        y += 22;
        for (String[] card : LOGIC_CARDS) {
            if (my >= y && my < y + 28) { addNewNode(card[1]); return; }
            y += 30;
        }

        y += 22;
        for (String[] card : MATH_CARDS) {
            if (my >= y && my < y + 28) { addNewNode(card[1]); return; }
            y += 30;
        }

        y += 22;
        for (String[] card : TEXT_CARDS) {
            if (my >= y && my < y + 28) { addNewNode(card[1]); return; }
            y += 30;
        }

        List<String[]> signalsCards = getSignalsCards();
        if (!signalsCards.isEmpty()) {
            y += 22;
            for (String[] card : signalsCards) {
                if (my >= y && my < y + 28) { addNewNode(card[1]); return; }
                y += 30;
            }
        }

        List<String[]> linkControllerCards = getLinkControllerCards();
        if (!linkControllerCards.isEmpty()) {
            y += 22;
            for (String[] card : linkControllerCards) {
                if (my >= y && my < y + 28) { addNewNode(card[1]); return; }
                y += 30;
            }
        }

        List<String[]> gyroscopeCards = getGyroscopeCards();
        if (!gyroscopeCards.isEmpty()) {
            y += 22;
            for (String[] card : gyroscopeCards) {
                if (my >= y && my < y + 28) { addNewNode(card[1]); return; }
                y += 30;
            }
        }

        List<String[]> servoCards = getServoCards();
        if (!servoCards.isEmpty()) {
            y += 22;
            for (String[] card : servoCards) {
                if (my >= y && my < y + 28) { addNewNode(card[1]); return; }
                y += 30;
            }
        }

        List<String[]> helmetCards = getHelmetCards();
        if (!helmetCards.isEmpty()) {
            y += 22;
            for (String[] card : helmetCards) {
                if (my >= y && my < y + 28) { addNewNode(card[1]); return; }
                y += 30;
            }
        }

        List<String[]> audioCards = getAudioCards();
        if (!audioCards.isEmpty()) {
            y += 22;
            for (String[] card : audioCards) {
                if (my >= y && my < y + 28) { addNewNode(card[1]); return; }
                y += 30;
            }
        }

        List<String[]> mediaCards = getMediaCards();
        if (!mediaCards.isEmpty()) {
            y += 22;
            for (String[] card : mediaCards) {
                if (my >= y && my < y + 28) { addNewNode(card[1]); return; }
                y += 30;
            }
        }

        List<String[]> gizmosCards = getGizmosCards();
        if (!gizmosCards.isEmpty()) {
            y += 22;
            for (String[] card : gizmosCards) {
                if (my >= y && my < y + 28) { addNewNode(card[1]); return; }
                y += 30;
            }
        }

        List<String[]> cannonCards = getCannonCards();
        if (!cannonCards.isEmpty()) {
            y += 22;
            for (String[] card : cannonCards) {
                if (my >= y && my < y + 28) { addNewNode(card[1]); return; }
                y += 30;
            }
        }

        y += 22;
        for (String[] card : VIEWER_CARDS) {
            if (my >= y && my < y + 28) { addNewNode(card[1]); return; }
            y += 30;
        }

        if (connectedModules.contains("memory")) {
            y += 22;

            if (my >= y && my < y + 14) {
                if (mx >= 4  && mx < 29)  { addVariable("text");   return; }
                if (mx >= 32 && mx < 57)  { addVariable("number"); return; }
                if (mx >= 60 && mx < 85)  { addVariable("bool");   return; }
                if (mx >= 88 && mx < 113) { addVariable("list");   return; }
            }
            y += 20;
            for (String vn : new ArrayList<>(graph.getVariables().keySet())) {
                if (my >= y && my < y + 22) {
                    int w = SIDEBAR_W - 14;
                    int gxBtn = 4 + w - 46;
                    String type = graph.getVariableTypes().getOrDefault(vn, "text");
                    if (mx >= gxBtn      && mx < gxBtn + 13) {
                        if ("list".equals(type)) { spawnGetList(vn); } else { spawnGetVar(vn); }
                        return;
                    }
                    if (mx >= gxBtn + 15 && mx < gxBtn + 28) {
                        if ("list".equals(type)) { spawnSetList(vn); } else { spawnSetVar(vn); }
                        return;
                    }
                    if (mx >= gxBtn + 30 && mx < gxBtn + 43) {
                        deleteVar(vn);
                        Minecraft.getInstance().getSoundManager().play(
                            net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                                net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
                        return;
                    }
                    if (mx >= 5          && mx < 19)         { cycleVarType(vn); return; }
                    if (mx >= 19         && mx < 52)         { startVarRename(vn, y); return; }
                    if (mx >= 52         && mx < gxBtn)      { handleVarClick(vn, y); return; }
                    selectedVar = vn; selectedNode = null;
                    return;
                }
                y += 26;
            }
        }
    }

    private void handleVarClick(String varName, int cardY) {
        String type = graph.getVariableTypes().getOrDefault(varName, "text");
        if (type.equals("bool")) {
            pushUndoState();
            String val = String.valueOf(graph.getVariables().getOrDefault(varName, "false"));
            boolean nextVal = !Boolean.parseBoolean(val);
            graph.getVariables().put(varName, String.valueOf(nextVal));
            Minecraft.getInstance().getSoundManager().play(
                net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                    net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
        } else {
            pushUndoState();
            inlineVarName = varName;
            inlineNodeId = null;
            inlineField = "var_value";
            inlineActive = true;
            String val = String.valueOf(graph.getVariables().getOrDefault(varName, ""));
            inlineBox.visible = true;
            this.setFocused(inlineBox);
            inlineBox.setFocused(true);
            inlineBox.setValue(val);
            inlineBox.setCursorPosition(val.length());
            inlineBox.setHighlightPos(val.length());
            inlineBox.setX(52);
            inlineBox.setY(cardY + 5);
            inlineBox.setWidth(20);
        }
    }

    private void startVarRename(String varName, int cardY) {
        pushUndoState();
        inlineVarName = varName;
        inlineNodeId = null;
        inlineField = "var_rename";
        inlineActive = true;
        inlineBox.visible = true;
        this.setFocused(inlineBox);
        inlineBox.setFocused(true);
        inlineBox.setValue(varName);
        inlineBox.setCursorPosition(varName.length());
        inlineBox.setHighlightPos(varName.length());
        inlineBox.setX(22);
        inlineBox.setY(cardY + 5);
        inlineBox.setWidth(50);
    }

    private boolean handleHotbarClick(double mx, double my) {
        Player player = Minecraft.getInstance().player;
        if (player == null) return false;
        int hx = SIDEBAR_W + (this.width - SIDEBAR_W - 180) / 2;
        int hy = this.height - 54;
        if (my >= hy && my <= hy + 18) {
            for (int i = 0; i < 9; i++) {
                int sx = hx + i * 20;
                if (mx >= sx && mx <= sx + 18) {
                    ItemStack stk = player.getInventory().getItem(i);
                    String id = stk.isEmpty() ? "minecraft:air"
                                              : BuiltInRegistries.ITEM.getKey(stk.getItem()).toString();
                    int color = (!stk.isEmpty() && stk.has(net.minecraft.core.component.DataComponents.DYED_COLOR))
                            ? stk.get(net.minecraft.core.component.DataComponents.DYED_COLOR).rgb()
                            : -1;
                    pushUndoState();
                    if (selectedNode instanceof LinkInputNode lin) {
                        if (activeFreqSlot == 0) { lin.setFreq1(id); lin.setFreqColor1(color); }
                        else { lin.setFreq2(id); lin.setFreqColor2(color); }
                    } else if (selectedNode instanceof LinkOutputNode lon) {
                        if (activeFreqSlot == 0) { lon.setFreq1(id); lon.setFreqColor1(color); }
                        else { lon.setFreq2(id); lon.setFreqColor2(color); }
                    }
                    activeFreqSlot = (activeFreqSlot + 1) % 2;
                    Minecraft.getInstance().getSoundManager().play(
                            net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                                    net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (isBoxSelecting) {
            boxSelectEndX = toCanvasX(mx);
            boxSelectEndY = toCanvasY(my);
            return true;
        }

        if (ponderOpen || ponderHoldStart > 0) {
            if (ponderOpen) {
                handlePonderDrag((int)mx, (int)my);
            }
            return true;
        }

        if (draggingSidebarScrollbar) {
            int totalHeight = getSidebarContentHeight();
            int sbH = this.height - 22;
            updateSidebarScrollFromMouse(my, 22, sbH, totalHeight);
            return true;
        }
        if (showFileDialog && draggingSchemeScrollbar) {
            int w = 250;
            int h = 200;
            int x = (this.width - w) / 2;
            int y = (this.height - h) / 2;
            int[] list = schemeListArea();
            int ly = list[1];
            int lh = list[3];
            int maxVisible = schemeListRows();
            int sbY = ly + 2;
            int sbH = lh - 4;
            updateSchemeScrollFromMouse(my, sbY, sbH, maxVisible);
            return true;
        }
        if (isPanning) {
            panX = mx - panStartX;
            panY = my - panStartY;
            clampPan();
            if (inlineActive && inlineNodeId != null) {
                AlgoNode n = graph.getNodes().get(inlineNodeId);
                if (n != null) positionInlineBox(n);
            }
            return true;
        }
        if (dragging != null) {
            double cmx = toCanvasX(mx), cmy = toCanvasY(my);
            double targetX = cmx - dragOffX;
            double targetY = cmy - dragOffY;
            int nh = nodeHeight(dragging);
            double clampedX = Math.max(0.0, Math.min(5120.0 - NODE_W, targetX));
            double clampedY = Math.max(0.0, Math.min(3200.0 - nh, targetY));

            double shiftX = clampedX - dragging.getX();
            double shiftY = clampedY - dragging.getY();

            if (selectedNodeIds.contains(dragging.getId())) {
                for (String id : selectedNodeIds) {
                    AlgoNode n = graph.getNodes().get(id);
                    if (n != null) {
                        double nx = n.getX() + shiftX;
                        double ny = n.getY() + shiftY;
                        int nHeight = nodeHeight(n);
                        nx = Math.max(0.0, Math.min(5120.0 - NODE_W, nx));
                        ny = Math.max(0.0, Math.min(3200.0 - nHeight, ny));
                        n.setPos(nx, ny);
                        if (inlineActive && inlineNodeId != null && inlineNodeId.equals(id)) {
                            positionInlineBox(n);
                        }
                    }
                }
            } else {
                dragging.setPos(clampedX, clampedY);
                if (inlineActive && inlineNodeId != null && inlineNodeId.equals(dragging.getId())) {
                    positionInlineBox(dragging);
                }
            }
            return true;
        }
        if (wireSrcId != null) {
            wireDragCX = toCanvasX(mx);
            wireDragCY = toCanvasY(my);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (isBoxSelecting) {
            isBoxSelecting = false;
            double minX = Math.min(boxSelectStartX, boxSelectEndX);
            double maxX = Math.max(boxSelectStartX, boxSelectEndX);
            double minY = Math.min(boxSelectStartY, boxSelectEndY);
            double maxY = Math.max(boxSelectStartY, boxSelectEndY);

            selectedNodeIds.clear();
            for (AlgoNode node : graph.getNodes().values()) {
                double nx = node.getX();
                double ny = node.getY();
                double nw = NODE_W;
                double nh = nodeHeight(node);
                boolean overlaps = !(nx + nw < minX || nx > maxX || ny + nh < minY || ny > maxY);
                if (overlaps) {
                    selectedNodeIds.add(node.getId());
                }
            }
            if (!selectedNodeIds.isEmpty()) {
                selectedNode = graph.getNodes().get(selectedNodeIds.iterator().next());
            } else {
                selectedNode = null;
            }
            selectedLink = null;
            selectedVar = null;
            return true;
        }

        if (ponderOpen) {
            isScrubberDragging = false;
            return true;
        }

        if (draggingSidebarScrollbar) {
            draggingSidebarScrollbar = false;
            return true;
        }
        if (showFileDialog && draggingSchemeScrollbar) {
            draggingSchemeScrollbar = false;
            return true;
        }
        if (isPanning) { isPanning = false; return true; }
        if (dragging  != null) {
            CompoundTag current = graph.toNBT();
            if (dragStartState != null && !dragStartState.equals(current)) {
                pushUndoStateDirect(dragStartState);
            }
            dragStartState = null;
            dragging = null;
            return true;
        }
        if (wireSrcId != null) {
            double cmx = toCanvasX(mx), cmy = toCanvasY(my);
            tryConnectWire(cmx, cmy);
            wireSrcId = null; wireSrcPort = null;
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    private void tryConnectWire(double cmx, double cmy) {
        for (AlgoNode node : graph.getNodes().values()) {
            if (node.getId().equals(wireSrcId)) continue;
            if (wireSrcOut) {
                for (String pn : node.getInputPorts()) {
                    double[] pp = portCanvasPos(node, pn, false);
                    if (dist2(cmx, cmy, pp[0], pp[1]) < 36) {
                        AlgoNode srcNode = graph.getNodes().get(wireSrcId);
                        if (srcNode != null) {
                            String srcType = getPortType(srcNode, wireSrcPort, true);
                            String destType = getPortType(node, pn, false);
                            if (!portsAreCompatible(srcType, destType)) {
                                showErrorMessage(net.minecraft.network.chat.Component.translatable("gui.radiologistics.incompatible_ports").getString());
                                return;
                            }
                        }
                        pushUndoState();
                        graph.addLink(wireSrcId, wireSrcPort, node.getId(), pn); return;
                    }
                }
            } else {
                for (String pn : node.getOutputPorts()) {
                    double[] pp = portCanvasPos(node, pn, true);
                    if (dist2(cmx, cmy, pp[0], pp[1]) < 36) {
                        AlgoNode destNode = graph.getNodes().get(wireSrcId);
                        if (destNode != null) {
                            String srcType = getPortType(node, pn, true);
                            String destType = getPortType(destNode, wireSrcPort, false);
                            if (!portsAreCompatible(srcType, destType)) {
                                showErrorMessage(net.minecraft.network.chat.Component.translatable("gui.radiologistics.incompatible_ports").getString());
                                return;
                            }
                        }
                        pushUndoState();
                        graph.addLink(node.getId(), pn, wireSrcId, wireSrcPort); return;
                    }
                }
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (ponderOpen) {
            return true;
        }

        if (showFileDialog) {
            int maxVisible = schemeListRows();
            schemeScrollOffset = Math.max(0, Math.min(availableSchemes.size() - maxVisible, schemeScrollOffset - sy));
            return true;
        }
        if (mx < SIDEBAR_W) {
            int totalHeight = getSidebarContentHeight();
            int sbH = this.height - 22;
            double maxScroll = Math.min(0, sbH - totalHeight - 10);
            leftScrollY = Math.max(maxScroll, Math.min(0, leftScrollY + sy * 15));
            return true;
        }
        double minZoom = Math.min((double)(this.width - SIDEBAR_W) / 5120.0, (double)(this.height - 28) / 3200.0);
        double pz = zoom;
        zoom = Math.max(minZoom, Math.min(2.5, zoom + sy * 0.1));

        double cmx = (mx - SIDEBAR_W - panX) / pz;
        double cmy = (my - panY) / pz;
        panX = mx - SIDEBAR_W - cmx * zoom;
        panY = my           - cmy * zoom;
        clampPan();
        if (inlineActive && inlineNodeId != null) {
            AlgoNode n = graph.getNodes().get(inlineNodeId);
            if (n != null) positionInlineBox(n);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (showHelpOverlay) {
            if (keyCode == 256 || keyCode == 290) {
                showHelpOverlay = false;
                return true;
            }
            return true;
        }

        if (showQuickSearch) {
            if (keyCode == 256) {
                closeQuickSearch();
                return true;
            }
            if (keyCode == 257 || keyCode == 335) {
                if (!quickSearchMatches.isEmpty()) {
                    spawnSearchedNode(quickSearchMatches.get(0)[1]);
                }
                closeQuickSearch();
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        if (ponderOpen) {
            if (keyCode == 256) {
                closePonder();
            }
            return true;
        }

        if (showFileDialog) {
            if (keyCode == 257 || keyCode == 335) {
                handleFileDialogSubmit();
                return true;
            }
            if (keyCode == 256) {
                closeFileDialog();
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        if (inlineActive && inlineBox.isFocused()) {
            if (keyCode == 257 || keyCode == 335) { closeInlineEdit(); return true; }
            if (keyCode == 256) { closeInlineEdit(); return true; }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }

        if (keyCode == 90 && hasControlDown() && !hasShiftDown()) {
            performUndo();
            return true;
        }

        if (keyCode == 89 && hasControlDown()) {
            performRedo();
            return true;
        }

        if (keyCode == 90 && hasControlDown() && hasShiftDown()) {
            performRedo();
            return true;
        }

        if (keyCode == 67 && hasControlDown()) {
            performCopy();
            return true;
        }

        if (keyCode == 86 && hasControlDown()) {
            performPaste();
            return true;
        }

        if (keyCode == 65 && hasShiftDown() && !hasControlDown()) {
            openQuickSearch();
            return true;
        }

        if (keyCode == 290 || (keyCode == 72 && !inlineActive)) {
            showHelpOverlay = !showHelpOverlay;
            return true;
        }

        if (keyCode == 65 && !hasShiftDown() && !hasControlDown()) {
            selectedNodeIds.clear();
            selectedNodeIds.addAll(graph.getNodes().keySet());
            if (!selectedNodeIds.isEmpty()) {
                selectedNode = graph.getNodes().get(nodeOrder.get(0));
            } else {
                selectedNode = null;
            }
            selectedLink = null;
            selectedVar = null;
            return true;
        }

        if (keyCode == 88) {
            deleteSelection(); return true;
        }

        if (keyCode == 261) {
            deleteSelection(); return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    private void deleteSelection() {
        if (selectedNodeIds.isEmpty() && selectedNode == null && selectedLink == null && selectedVar == null) {
            return;
        }
        pushUndoState();
        if (!selectedNodeIds.isEmpty()) {
            for (String id : new ArrayList<>(selectedNodeIds)) {
                graph.removeNode(id);
                nodeOrder.remove(id);
            }
            selectedNodeIds.clear();
            selectedNode = null;
            closeInlineEdit();
        } else if (selectedNode != null) {
            String id = selectedNode.getId();
            graph.removeNode(id);
            nodeOrder.remove(id);
            selectedNode = null;
            closeInlineEdit();
        } else if (selectedLink != null) {
            graph.removeLink(selectedLink.fromNode(), selectedLink.fromPort(),
                    selectedLink.toNode(), selectedLink.toPort());
            selectedLink = null;
        } else if (selectedVar != null) {
            deleteVar(selectedVar);
        }
    }

    private void addNewNode(String type) {
        if (type.equals("jammer")) {
            long jammerCount = graph.getNodes().values().stream()
                .filter(n -> n.getType().equals("jammer"))
                .count();
            if (jammerCount >= 1) {
                showErrorMessage(tr("gui.radiologistics.jammer_limit", "Можна встановити лише один Jammer!", "Можно установить только один Jammer!", "Only one Jammer can be placed!"));
                return;
            }
        }
        pushUndoState();
        String id = type + "_" + System.currentTimeMillis();
        double cx = ((this.width - SIDEBAR_W) / 2.0 - panX) / zoom - NODE_W / 2.0;
        double cy = (this.height / 2.0           - panY) / zoom - 30;

        cx = Math.max(10.0, Math.min(5120.0 - NODE_W - 10, cx));
        cy = Math.max(10.0, Math.min(3200.0 - 80.0, cy));

        AlgoNode node;
        if (type.startsWith("display_board_")) {
            String[] parts = type.split("_");
            int bx = Integer.parseInt(parts[2]);
            int by = Integer.parseInt(parts[3]);
            int bz = Integer.parseInt(parts[4]);
            com.radiologistics.create.node.nodes.DisplayBoardNode dbn = new com.radiologistics.create.node.nodes.DisplayBoardNode(id, cx, cy);
            dbn.setBoardPos(new BlockPos(bx, by, bz));
            node = dbn;
        } else {
            node = AlgoNode.createNode(type, id, cx, cy);
        }
        if (node != null) {
            graph.addNode(node);
            nodeOrder.add(id);
            selectedNode = node;
            selectedLink = null;
        }
    }

    private void addVariable(String type) {
        pushUndoState();
        String base = "var"; int i = 1;
        while (graph.getVariables().containsKey(base + i)) i++;
        String name = base + i;
        graph.getVariables().put(name, switch (type) { case "bool" -> "false"; case "number" -> "0"; case "list" -> "{}"; default -> ""; });
        graph.getVariableTypes().put(name, type);
        selectedVar = name; selectedNode = null;
    }

    private void spawnGetVar(String name) {
        pushUndoState();
        String id = "variable_" + System.currentTimeMillis();
        double cx = ((this.width - SIDEBAR_W) / 2.0 - panX) / zoom - NODE_W / 2.0;
        double cy = (this.height / 2.0           - panY) / zoom - 30;
        cx = Math.max(10.0, Math.min(5120.0 - NODE_W - 10, cx));
        cy = Math.max(10.0, Math.min(3200.0 - 80.0, cy));
        VariableNode node = new VariableNode(id, cx, cy);
        node.setVariableName(name);
        graph.addNode(node);
        nodeOrder.add(id);
        selectedNode = node;
    }

    private void spawnSetVar(String name) {
        pushUndoState();
        String id = "set_variable_" + System.currentTimeMillis();
        double cx = ((this.width - SIDEBAR_W) / 2.0 - panX) / zoom - NODE_W / 2.0;
        double cy = (this.height / 2.0           - panY) / zoom - 30;
        cx = Math.max(10.0, Math.min(5120.0 - NODE_W - 10, cx));
        cy = Math.max(10.0, Math.min(3200.0 - 80.0, cy));
        SetVariableNode node = new SetVariableNode(id, cx, cy);
        node.setVariableName(name);
        graph.addNode(node);
        nodeOrder.add(id);
        selectedNode = node;
    }

    private void spawnGetList(String name) {
        pushUndoState();
        String id = "get_list_" + System.currentTimeMillis();
        double cx = ((this.width - SIDEBAR_W) / 2.0 - panX) / zoom - NODE_W / 2.0;
        double cy = (this.height / 2.0           - panY) / zoom - 30;
        cx = Math.max(10.0, Math.min(5120.0 - NODE_W - 10, cx));
        cy = Math.max(10.0, Math.min(3200.0 - 80.0, cy));
        com.radiologistics.create.node.nodes.GetListNode node = new com.radiologistics.create.node.nodes.GetListNode(id, cx, cy);
        node.setVariableName(name);
        graph.addNode(node);
        nodeOrder.add(id);
        selectedNode = node;
    }

    private void spawnSetList(String name) {
        pushUndoState();
        String id = "set_list_" + System.currentTimeMillis();
        double cx = ((this.width - SIDEBAR_W) / 2.0 - panX) / zoom - NODE_W / 2.0;
        double cy = (this.height / 2.0           - panY) / zoom - 30;
        cx = Math.max(10.0, Math.min(5120.0 - NODE_W - 10, cx));
        cy = Math.max(10.0, Math.min(3200.0 - 80.0, cy));
        com.radiologistics.create.node.nodes.SetListNode node = new com.radiologistics.create.node.nodes.SetListNode(id, cx, cy);
        node.setVariableName(name);
        graph.addNode(node);
        nodeOrder.add(id);
        selectedNode = node;
    }

    private void cycleVarType(String name) {
        pushUndoState();
        String cur  = graph.getVariableTypes().getOrDefault(name, "text");
        String next = switch (cur) { case "text" -> "number"; case "number" -> "bool"; case "bool" -> "list"; default -> "text"; };
        graph.getVariableTypes().put(name, next);
        graph.getVariables().put(name, switch (next) { case "bool" -> "false"; case "number" -> "0"; case "list" -> "{}"; default -> ""; });
    }

    private void deleteVar(String name) {
        pushUndoState();
        graph.getVariables().remove(name);
        graph.getVariableTypes().remove(name);
        for (AlgoNode n : graph.getNodes().values()) {
            if (n instanceof VariableNode vn    && vn.getVariableName().equals(name))  vn.setVariableName("");
            if (n instanceof SetVariableNode sv && sv.getVariableName().equals(name))  sv.setVariableName("");
            if (n instanceof com.radiologistics.create.node.nodes.GetListNode gl && gl.getVariableName().equals(name)) gl.setVariableName("");
            if (n instanceof com.radiologistics.create.node.nodes.SetListNode sl && sl.getVariableName().equals(name)) sl.setVariableName("");
        }
        if (name.equals(selectedVar)) selectedVar = null;
    }

    private void saveAndClose() {
        PacketDistributor.sendToServer(new SaveComputerGraphPacket(pos, graph.toNBT()));
        this.onClose();
    }

    private void pushUndoStateDirect(CompoundTag tag) {
        if (!undoHistory.isEmpty()) {
            CompoundTag top = undoHistory.get(undoHistory.size() - 1);
            if (top.equals(tag)) {
                return;
            }
        }
        if (undoHistory.size() >= MAX_UNDO_STATES) {
            undoHistory.remove(0);
        }
        undoHistory.add(tag);
        isDirty = true;
        autosaveTimer = 0;
        redoHistory.clear();
    }

    public void pushUndoState() {
        pushUndoStateDirect(graph.toNBT());
    }

    private void performUndo() {
        if (!undoHistory.isEmpty()) {
            CompoundTag lastState = undoHistory.remove(undoHistory.size() - 1);
            redoHistory.add(graph.toNBT());
            graph.loadNBT(lastState);
            nodeOrder.clear();
            nodeOrder.addAll(graph.getNodes().keySet());
            selectedNode = null;
            selectedLink = null;
            selectedVar = null;
            selectedNodeIds.clear();
            closeInlineEdit();
            isDirty = true;
            autosaveTimer = 0;
        }
    }

    private void performRedo() {
        if (!redoHistory.isEmpty()) {
            CompoundTag nextState = redoHistory.remove(redoHistory.size() - 1);

            if (!undoHistory.isEmpty()) {
                CompoundTag top = undoHistory.get(undoHistory.size() - 1);
                CompoundTag current = graph.toNBT();
                if (!top.equals(current)) {
                    if (undoHistory.size() >= MAX_UNDO_STATES) {
                        undoHistory.remove(0);
                    }
                    undoHistory.add(current);
                }
            } else {
                undoHistory.add(graph.toNBT());
            }
            graph.loadNBT(nextState);
            nodeOrder.clear();
            nodeOrder.addAll(graph.getNodes().keySet());
            selectedNode = null;
            selectedLink = null;
            selectedVar = null;
            selectedNodeIds.clear();
            closeInlineEdit();
            isDirty = true;
            autosaveTimer = 0;
        }
    }

    private void performCopy() {
        if (selectedNodeIds.isEmpty()) return;
        CompoundTag tag = new CompoundTag();
        net.minecraft.nbt.ListTag nodesList = new net.minecraft.nbt.ListTag();
        for (String id : selectedNodeIds) {
            AlgoNode node = graph.getNodes().get(id);
            if (node != null) {
                nodesList.add(node.toNBT());
            }
        }
        tag.put("nodes", nodesList);

        net.minecraft.nbt.ListTag linksList = new net.minecraft.nbt.ListTag();
        for (NodeLink link : graph.getLinks()) {
            if (selectedNodeIds.contains(link.fromNode()) && selectedNodeIds.contains(link.toNode())) {
                linksList.add(link.toNBT());
            }
        }
        tag.put("links", linksList);

        clipboardTag = tag;
        pasteOffsetCount = 1;
    }

    private void performPaste() {
        if (clipboardTag == null) return;
        pushUndoState();

        net.minecraft.nbt.ListTag nodesList = clipboardTag.getList("nodes", 10);
        net.minecraft.nbt.ListTag linksList = clipboardTag.getList("links", 10);

        Map<String, String> idMap = new HashMap<>();
        List<AlgoNode> pastedNodes = new ArrayList<>();
        double offset = 20 * pasteOffsetCount;
        pasteOffsetCount++;

        Random rand = new Random();
        for (int i = 0; i < nodesList.size(); i++) {
            CompoundTag nodeTag = nodesList.getCompound(i).copy();
            String oldId = nodeTag.getString("id");
            String type = nodeTag.getString("type");
            double oldX = nodeTag.getDouble("x");
            double oldY = nodeTag.getDouble("y");

            double newX = oldX + offset;
            double newY = oldY + offset;
            newX = Math.max(10.0, Math.min(5120.0 - NODE_W - 10, newX));
            newY = Math.max(10.0, Math.min(3200.0 - 80.0, newY));

            String newId = type + "_" + System.currentTimeMillis() + "_" + rand.nextInt(1000);
            idMap.put(oldId, newId);

            nodeTag.putString("id", newId);
            nodeTag.putDouble("x", newX);
            nodeTag.putDouble("y", newY);

            AlgoNode node = AlgoNode.fromNBT(nodeTag);
            if (node != null) {
                graph.addNode(node);
                nodeOrder.add(newId);
                pastedNodes.add(node);
            }
        }

        for (int i = 0; i < linksList.size(); i++) {
            CompoundTag linkTag = linksList.getCompound(i).copy();
            String oldSrc = linkTag.getString("fromNode");
            String oldDest = linkTag.getString("toNode");
            String newSrc = idMap.get(oldSrc);
            String newDest = idMap.get(oldDest);
            if (newSrc != null && newDest != null) {
                linkTag.putString("fromNode", newSrc);
                linkTag.putString("toNode", newDest);
                NodeLink link = NodeLink.fromNBT(linkTag);
                if (link != null) {
                    graph.getLinks().add(link);
                }
            }
        }

        selectedNodeIds.clear();
        for (AlgoNode node : pastedNodes) {
            selectedNodeIds.add(node.getId());
        }
        if (!pastedNodes.isEmpty()) {
            selectedNode = pastedNodes.get(pastedNodes.size() - 1);
        } else {
            selectedNode = null;
        }
        selectedLink = null;
        selectedVar = null;
        isDirty = true;
        autosaveTimer = 0;
    }

    private List<SearchableNode> getSearchableNodes() {
        List<SearchableNode> list = new ArrayList<>();
        for (String[] c : CONSTANT_CARDS) list.add(new SearchableNode(getCardTitle(c[1], c[0]), c[1], c[2]));
        for (String[] c : LOGIC_CARDS) list.add(new SearchableNode(getCardTitle(c[1], c[0]), c[1], c[2]));
        for (String[] c : MATH_CARDS) list.add(new SearchableNode(getCardTitle(c[1], c[0]), c[1], c[2]));
        for (String[] c : TEXT_CARDS) list.add(new SearchableNode(getCardTitle(c[1], c[0]), c[1], c[2]));
        for (String[] c : getSignalsCards()) list.add(new SearchableNode(getCardTitle(c[1], c[0]), c[1], c[2]));
        for (String[] c : getLinkControllerCards()) list.add(new SearchableNode(getCardTitle(c[1], c[0]), c[1], c[2]));
        for (String[] c : getGyroscopeCards()) list.add(new SearchableNode(getCardTitle(c[1], c[0]), c[1], c[2]));
        for (String[] c : getServoCards()) list.add(new SearchableNode(getCardTitle(c[1], c[0]), c[1], c[2]));
        for (String[] c : getHelmetCards()) list.add(new SearchableNode(getCardTitle(c[1], c[0]), c[1], c[2]));
        for (String[] c : getAudioCards()) list.add(new SearchableNode(getCardTitle(c[1], c[0]), c[1], c[2]));
        for (String[] c : getMediaCards()) list.add(new SearchableNode(getCardTitle(c[1], c[0]), c[1], c[2]));
        for (String[] c : getGizmosCards()) list.add(new SearchableNode(getCardTitle(c[1], c[0]), c[1], c[2]));
        for (String[] c : getCannonCards()) list.add(new SearchableNode(getCardTitle(c[1], c[0]), c[1], c[2]));
        for (String[] c : VIEWER_CARDS) list.add(new SearchableNode(getCardTitle(c[1], c[0]), c[1], c[2]));
        return list;
    }

    private void openQuickSearch() {
        if (showQuickSearch) return;
        showQuickSearch = true;
        quickSearchX = Math.max(SIDEBAR_W + 10, Math.min(this.width - 150, lastMouseX));
        quickSearchY = Math.max(10, Math.min(this.height - 180, lastMouseY));
        quickSearchBox.setValue("");
        quickSearchBox.setX((int)quickSearchX + 8);
        quickSearchBox.setY((int)quickSearchY + 8);
        quickSearchBox.setWidth(124);
        quickSearchBox.visible = true;
        quickSearchBox.setFocused(true);
        this.setFocused(quickSearchBox);
        updateQuickSearchMatches("");
    }

    private void closeQuickSearch() {
        showQuickSearch = false;
        quickSearchBox.visible = false;
        quickSearchBox.setFocused(false);
        quickSearchBox.setX(-600);
        quickSearchBox.setY(-600);
        quickSearchBox.setWidth(10);
    }

    private void onQuickSearchChange(String val) {
        updateQuickSearchMatches(val);
    }

    private void updateQuickSearchMatches(String query) {
        quickSearchMatches.clear();
        String q = query.toLowerCase().trim();
        List<SearchableNode> all = getSearchableNodes();
        int count = 0;
        for (SearchableNode node : all) {
            String title = nodeTitle(node.type).toLowerCase();
            if (q.isEmpty() || node.name.toLowerCase().contains(q) || node.type.toLowerCase().contains(q) || title.contains(q)) {
                quickSearchMatches.add(new String[]{node.name, node.type, node.icon});
                count++;
                if (count >= 5) break;
            }
        }
    }

    private void spawnSearchedNode(String type) {
        if (type.equals("jammer")) {
            long jammerCount = graph.getNodes().values().stream()
                .filter(n -> n.getType().equals("jammer"))
                .count();
            if (jammerCount >= 1) {
                showErrorMessage(tr("gui.radiologistics.jammer_limit", "Можна встановити лише один Jammer!", "Можно установить только один Jammer!", "Only one Jammer can be placed!"));
                closeQuickSearch();
                return;
            }
        }
        pushUndoState();
        double cx = toCanvasX(quickSearchX);
        double cy = toCanvasY(quickSearchY);
        cx = Math.max(10.0, Math.min(5120.0 - NODE_W - 10, cx));
        cy = Math.max(10.0, Math.min(3200.0 - 80.0, cy));

        String id = type + "_" + System.currentTimeMillis() + "_" + new Random().nextInt(1000);
        AlgoNode node = null;
        if ("display_board".equals(type)) {
            com.radiologistics.create.node.nodes.DisplayBoardNode dbn = new com.radiologistics.create.node.nodes.DisplayBoardNode(id, cx, cy);
            dbn.setBoardPos(BlockPos.ZERO);
            node = dbn;
        } else {
            node = AlgoNode.createNode(type, id, cx, cy);
        }

        if (node != null) {
            graph.addNode(node);
            nodeOrder.add(id);
            selectedNode = node;
            selectedLink = null;
            selectedNodeIds.clear();
            selectedNodeIds.add(id);
            isDirty = true;
            autosaveTimer = 0;
        }
    }

    private int toSX(double cx) { return (int)(cx * zoom + panX + SIDEBAR_W); }

    private int toSY(double cy) { return (int)(cy * zoom + panY); }

    private int sD(double d)    { return Math.max(1, (int)(d * zoom)); }

    private double toCanvasX(double sx) { return (sx - panX - SIDEBAR_W) / zoom; }

    private double toCanvasY(double sy) { return (sy - panY) / zoom; }

    private boolean portsAreCompatible(String srcType, String destType) {
        if (srcType.equals("any") || destType.equals("any")) return true;
        if (srcType.equals(destType)) return true;

        if ((srcType.equals("bool") && destType.equals("number"))
                || (srcType.equals("number") && destType.equals("bool"))) return true;

        if (srcType.equals("bool") && destType.equals("text")) return true;

        if (srcType.equals("number") && destType.equals("text")) return true;

        if (srcType.equals("text") && (destType.equals("number") || destType.equals("bool"))) return true;
        return false;
    }

    private String getPortType(AlgoNode node, String port, boolean isOutput) {
        String type = node.getType();
        if (isOutput) {
            if (type.equals("bool") || type.equals("equal") || type.equals("not") || type.equals("not_equal")
                    || type.equals("greater_than") || type.equals("less_than")
                    || type.equals("or") || type.equals("and")) {
                return "bool";
            }
            if (type.equals("audio_play") || type.equals("helmet_audioset") || type.equals("helmet_audio")) {
                if (port.equals("finished") || port.equals("is_playing") || port.equals("event")) {
                    return "bool";
                }
                return "number";
            }
            if (type.equals("number") || type.equals("add") || type.equals("subtract")
                    || type.equals("multiply") || type.equals("divide")
                    || type.equals("floor") || type.equals("sqrt") || type.equals("square")
                    || type.equals("atan2") || type.equals("invert") || type.equals("abs")
                    || type.equals("sin") || type.equals("cos") || type.equals("tan") || type.equals("ctg")
                    || type.equals("random") || type.equals("degree_vector")
                    || type.equals("pos_to_rot") || type.equals("rot_to_pos") || type.equals("distance") || type.equals("pid")
                    || type.equals("gyroscope") || type.equals("gyroscope_position") || type.equals("gyroscope_target") || type.equals("link_input")
                    || type.equals("helmet_pos") || type.equals("helmet_rotation")) {
                return "number";
            }
            if (type.equals("text") || type.equals("active_target") || type.equals("detected_objects") || type.equals("display_link")
                    || type.equals("text_split") || type.equals("text_join")
                    || type.equals("microphone") || type.equals("signal")
                    || type.equals("sound_play") || type.equals("text_speak")) {
                if ((type.equals("active_target") || type.equals("detected_objects")) && !port.equals("name")) return "number";
                return "text";
            }
            if (type.equals("color_rgb")) {
                return "color";
            }
            if (type.equals("shape")) {
                return "shape";
            }
            if (type.equals("gizmos_2d") || type.equals("gizmos_3d")
                    || type.equals("gizmos_combine") || type.equals("gizmos_view")) {
                return "gizmos";
            }
            if (type.equals("variable") && node instanceof VariableNode vn) {
                return graph.getVariableTypes().getOrDefault(vn.getVariableName(), "text");
            }
            return "any";
        } else {

            if (type.equals("audio_play") || type.equals("helmet_audioset") || type.equals("helmet_audio")) {
                if (port.equals("event") || port.equals("loop")) return "bool";
                if (port.equals("stream")) return "text";
                return "any";
            }
            if (type.equals("custom_target")) {
                if (port.equals("event")) return "bool";
                if (port.equals("name")) return "text";
                if (port.equals("x") || port.equals("y") || port.equals("z")) return "number";
                return "any";
            }
            if (type.equals("antenna_output")) {
                if (port.equals("event")) return "bool";
                if (port.equals("message")) return "text";
                if (port.equals("channel")) return "number";
                return "any";
            }
            if (type.equals("signal")) {
                if (port.equals("channel")) return "number";
                return "any";
            }
            if (type.equals("shape")) return "number";
            if (type.equals("sound_play")) {

                if (port.equals("link")) return "text";
                return "number";
            }
            if (type.equals("text_speak")) {

                if (port.equals("text")) return "text";
                return "number";
            }
            if (type.equals("bool_viewer")) return "bool";
            if (type.equals("number_viewer")) return "number";
            if (type.equals("text_viewer")) return "text";
            if (type.equals("if")) {
                if (port.equals("condition")) return "bool";
                return "any";
            }
            if (type.equals("or") || type.equals("and")) return "bool";
            if (type.equals("greater_than") || type.equals("less_than")
                    || type.equals("add") || type.equals("subtract")
                    || type.equals("multiply") || type.equals("divide")
                    || type.equals("floor") || type.equals("sqrt") || type.equals("square")
                    || type.equals("atan2") || type.equals("invert") || type.equals("abs")
                    || type.equals("cos") || type.equals("sin") || type.equals("tan") || type.equals("ctg")
                    || type.equals("random") || type.equals("degree_vector")
                    || type.equals("pos_to_rot") || type.equals("rot_to_pos") || type.equals("distance")
                    || type.equals("gyroscope_target") || type.equals("color_rgb")) {
                return "number";
            }
            if (type.equals("pid")) {
                if (port.equals("angle") || port.equals("reset")) return "bool";
                return "number";
            }

            if (type.equals("redstone_output") || type.equals("link_output")) {
                return "any";
            }
            if (type.equals("set_variable") && node instanceof SetVariableNode svn) {
                if (port.equals("event")) return "bool";
                return graph.getVariableTypes().getOrDefault(svn.getVariableName(), "text");
            }
            if (type.equals("display_link") || type.equals("display_board")) return "text";
            if (type.equals("text_split")) {
                if (port.equals("index")) return "number";
                return "text";
            }
            if (type.equals("text_join")) return "text";
            if (type.equals("detected_objects")) {
                if (port.equals("index")) return "number";
                if (port.equals("name")) return "text";
                return "any";
            }
            if (port.equals("gizmos")) return "gizmos";
            if (type.equals("gizmos_combine") && port.startsWith("g")) return "gizmos";
            if (type.equals("gizmos_2d") || type.equals("gizmos_3d") || type.equals("camera_screen")) {
                if (port.equals("shape")) return "shape";
                if (port.equals("color")) return "color";
                if (port.equals("text")) return "text";
                if (port.equals("gizmos_3d") || port.equals("gizmos")) return "gizmos";
                return "number";
            }
            return "any";
        }
    }

    private int getPortColor(AlgoNode node, String port, boolean isOutput) {
        String type = getPortType(node, port, isOutput);
        return switch (type) {
            case "bool" -> 0xFFCC8822;
            case "number" -> 0xFF5090D0;
            case "text" -> 0xFF4CAF50;
            case "color" -> 0xFFE91E63;
            case "shape" -> 0xFF9C27B0;
            case "gizmos" -> 0xFF00FFFF;
            default -> 0xFFCCCCCC;
        };
    }

    private void drawRivet(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 2, y + 2, 0xFF141312);
        g.fill(x, y, x + 1, y + 1, 0xFF888481);
    }

    private void drawBeveledPlate(GuiGraphics g, int x, int y, int w, int h, MaterialTheme theme, boolean selected) {

        int outlineCol = selected ? 0xFFFFA500 : 0xFF141312;
        g.fill(x, y, x + w, y + h, outlineCol);

        int frameHighlight = selected ? 0xFFFFD700 : theme.highlight;
        int frameShadow = selected ? 0xFFCC6600 : theme.shadow;
        int primary = selected ? 0xFFFFA500 : theme.primary;

        g.fill(x + 1, y + 1, x + w - 1, y + 2, frameHighlight);
        g.fill(x + 1, y + 2, x + 2, y + h - 1, frameHighlight);

        g.fill(x + w - 2, y + 2, x + w - 1, y + h - 2, frameShadow);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, frameShadow);

        g.fill(x + 2, y + 2, x + w - 2, y + 3, primary);
        g.fill(x + 2, y + 3, x + 3, y + h - 3, primary);
        g.fill(x + w - 3, y + 3, x + w - 2, y + h - 3, primary);
        g.fill(x + 2, y + h - 3, x + w - 2, y + h - 2, primary);

        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, theme.bodyBg);
    }

    private void drawInsetPanel(GuiGraphics g, int x, int y, int w, int h, MaterialTheme theme) {

        g.fill(x, y, x + w, y + h, theme.shadow);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF141312);

        g.fill(x + 1, y + h - 1, x + w, y + h, theme.highlight);
        g.fill(x + w - 1, y + 1, x + w, y + h, theme.highlight);

        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, theme.insetBg);
    }

    private static int findPortIndex(AlgoNode node, List<String> ports, String portName, boolean isOutput) {
        int idx = ports.indexOf(portName);
        if (idx >= 0) return idx;
        if (isOutput && node instanceof GyroscopeNode) {
            idx = ports.indexOf(GyroscopeNode.canonicalizePort(portName));
            if (idx >= 0) return idx;
        }
        return 0;
    }

    private static boolean samePortName(AlgoNode node, String linkPort, String targetPort, boolean isOutput) {
        if (linkPort.equals(targetPort)) return true;
        return isOutput && node instanceof GyroscopeNode
                && GyroscopeNode.canonicalizePort(linkPort).equals(GyroscopeNode.canonicalizePort(targetPort));
    }

    private double[] portCanvasPos(AlgoNode node, String portName, boolean isOutput) {
        List<String> ports = isOutput ? node.getOutputPorts() : node.getInputPorts();
        int idx = findPortIndex(node, ports, portName, isOutput);
        double px = isOutput ? node.getX() + NODE_W - 3 : node.getX() + 3;
        int hdr = headerH(node);
        double py = node.getY() + hdr + idx * ROW_H + 11;
        return new double[]{px, py};
    }

    private boolean isInputConnected(String nodeId, String port) {
        if (renderingPonderScene) {
            return currentPonderWires.stream().anyMatch(w -> w.toNode.equals(nodeId) && w.toPort.equals(port));
        }
        return graph.getLinks().stream().anyMatch(l -> l.toNode().equals(nodeId) && l.toPort().equals(port));
    }

    private boolean isOutputConnected(String nodeId, String port) {
        if (renderingPonderScene) {
            return currentPonderWires.stream().anyMatch(w -> w.fromNode.equals(nodeId)
                    && (w.fromPort.equals(port) || GyroscopeNode.canonicalizePort(w.fromPort).equals(port)));
        }
        AlgoNode node = graph.getNodes().get(nodeId);
        return graph.getLinks().stream().anyMatch(l -> l.fromNode().equals(nodeId) && samePortName(node, l.fromPort(), port, true));
    }

    private double dist2(double x1, double y1, double x2, double y2) {
        return (x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2);
    }

    private NodeLink hitTestWire(double cmx, double cmy) {
        for (NodeLink link : graph.getLinks()) {
            AlgoNode from = graph.getNodes().get(link.fromNode());
            AlgoNode to   = graph.getNodes().get(link.toNode());
            if (from == null || to == null) continue;
            double[] op = portCanvasPos(from, link.fromPort(), true);
            double[] ip = portCanvasPos(to,   link.toPort(),   false);
            if (nearBezierCanvas(cmx, cmy, op[0], op[1], ip[0], ip[1], Math.max(4.5, 3.5 / zoom))) return link;
        }
        return null;
    }

    private boolean nearBezierCanvas(double mx, double my,
                                      double x1, double y1, double x2, double y2,
                                      double thr) {
        double dx = Math.abs(x2 - x1), co = Math.max(30, dx / 2);
        double cx1 = x1 + co, cy1 = y1, cx2 = x2 - co, cy2 = y2;
        double thrSq = thr * thr;
        double prevPx = x1, prevPy = y1;
        for (int i = 1; i <= 32; i++) {
            double t = i / 32.0, mt = 1.0 - t;
            double px = mt*mt*mt*x1 + 3*mt*mt*t*cx1 + 3*mt*t*t*cx2 + t*t*t*x2;
            double py = mt*mt*mt*y1 + 3*mt*mt*t*cy1 + 3*mt*t*t*cy2 + t*t*t*y2;
            double segDx = px - prevPx;
            double segDy = py - prevPy;
            double segLenSq = segDx * segDx + segDy * segDy;
            if (segLenSq > 1e-6) {
                double u = Math.max(0.0, Math.min(1.0, ((mx - prevPx) * segDx + (my - prevPy) * segDy) / segLenSq));
                double closeX = prevPx + u * segDx;
                double closeY = prevPy + u * segDy;
                double distSq = (mx - closeX) * (mx - closeX) + (my - closeY) * (my - closeY);
                if (distSq <= thrSq) return true;
            } else {
                double distSq = (mx - px) * (mx - px) + (my - py) * (my - py);
                if (distSq <= thrSq) return true;
            }
            prevPx = px;
            prevPy = py;
        }
        return false;
    }

    private void drawPort(GuiGraphics g, int cx, int cy, int color, boolean hollow, boolean isOutput) {
        int ringColor = isOutput ? 0xFFC8963E : 0xFFB76D55;

        g.fill(cx - 3, cy - 2, cx + 4, cy + 3, 0xFF141312);
        g.fill(cx - 2, cy - 3, cx + 3, cy + 4, 0xFF141312);

        g.fill(cx - 2, cy - 2, cx + 3, cy + 3, ringColor);
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFF110F0E);

        if (!hollow) {

            g.fill(cx - 1, cy - 1, cx + 2, cy + 2, color);
            g.fill(cx - 1, cy - 1, cx, cy, 0xFFFFFFFF);
        }
    }

    private static void emitQuad(com.mojang.blaze3d.vertex.VertexConsumer consumer, org.joml.Matrix4f mat,
                                 double x1, double y1, double x2, double y2,
                                 double x3, double y3, double x4, double y4, int color) {
        consumer.addVertex(mat, (float) x1, (float) y1, 0.0f).setColor(color);
        consumer.addVertex(mat, (float) x2, (float) y2, 0.0f).setColor(color);
        consumer.addVertex(mat, (float) x3, (float) y3, 0.0f).setColor(color);
        consumer.addVertex(mat, (float) x4, (float) y4, 0.0f).setColor(color);
    }

    private void drawCreatePipe(GuiGraphics g, double cx1, double cy1,
                                double cx2, double cy2, boolean selected) {
        drawCreatePipeGrow(g, cx1, cy1, cx2, cy2, selected, 1.0);
    }

    private void drawCreatePipeGrow(GuiGraphics g, double cx1, double cy1,
                                    double cx2, double cy2, boolean selected, double growPct) {
        if (growPct <= 0.001) return;

        double startX = cx1 + 3;
        double endX = cx2 - 3;

        double dx = Math.abs(endX - startX);
        double dy = Math.abs(cy2 - cy1);
        double dist = Math.sqrt(dx * dx + dy * dy);
        double estLength = dist + (startX > endX ? Math.max(60, dx) : 0);

        double screenLength = estLength * zoom;
        int steps = (int) Math.max(12, Math.min(48, screenLength / 10.0));

        double co = Math.max(30, dx / 2);
        double ccx1 = startX + co, ccy1 = cy1;
        double ccx2 = endX - co, ccy2 = cy2;

        int outlineCol = selected ? 0xFF4A3212 : 0xFF35201B;
        int coreCol = selected ? 0xFFC8963E : 0xFFB76D55;
        int highlightCol = selected ? 0xFFE9C583 : 0xFFDCA28E;

        double[] nxs = new double[steps + 1];
        double[] nys = new double[steps + 1];
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            double mt = 1.0 - t;
            nxs[i] = mt*mt*mt*startX + 3*mt*mt*t*ccx1 + 3*mt*t*t*ccx2 + t*t*t*endX;
            nys[i] = mt*mt*mt*cy1 + 3*mt*mt*t*ccy1 + 3*mt*t*t*ccy2 + t*t*t*cy2;
        }

        double[] normX = new double[steps + 1];
        double[] normY = new double[steps + 1];
        for (int i = 0; i <= steps; i++) {
            double tx, ty;
            if (i == 0) {
                tx = nxs[1] - nxs[0];
                ty = nys[1] - nys[0];
            } else if (i == steps) {
                tx = nxs[steps] - nxs[steps - 1];
                ty = nys[steps] - nys[steps - 1];
            } else {
                tx = nxs[i + 1] - nxs[i - 1];
                ty = nys[i + 1] - nys[i - 1];
            }
            double len = Math.sqrt(tx * tx + ty * ty);
            if (len > 1e-6) {
                normX[i] = -ty / len;
                normY[i] = tx / len;
            } else {
                normX[i] = 0.0;
                normY[i] = 1.0;
            }
        }

        double wOut = selected ? Math.max(2.5, 0.55 / zoom) : Math.max(2.1, 0.45 / zoom);
        double wCore = selected ? Math.max(1.4, 0.30 / zoom) : Math.max(1.1, 0.25 / zoom);
        double wHl = Math.max(0.45, 0.10 / zoom);

        int activeSegments = (int) Math.round(steps * growPct);
        if (activeSegments > steps) activeSegments = steps;
        if (activeSegments <= 0) return;

        com.mojang.blaze3d.vertex.VertexConsumer consumer = g.bufferSource().getBuffer(net.minecraft.client.renderer.RenderType.gui());
        org.joml.Matrix4f mat = g.pose().last().pose();

        for (int i = 0; i < activeSegments; i++) {
            double lx1 = nxs[i] + normX[i] * wOut, ly1 = nys[i] + normY[i] * wOut;
            double rx1 = nxs[i] - normX[i] * wOut, ry1 = nys[i] - normY[i] * wOut;
            double lx2 = nxs[i + 1] + normX[i + 1] * wOut, ly2 = nys[i + 1] + normY[i + 1] * wOut;
            double rx2 = nxs[i + 1] - normX[i + 1] * wOut, ry2 = nys[i + 1] - normY[i + 1] * wOut;
            emitQuad(consumer, mat, lx1, ly1, lx2, ly2, rx2, ry2, rx1, ry1, outlineCol);
        }

        for (int i = 0; i < activeSegments; i++) {
            double lx1 = nxs[i] + normX[i] * wCore, ly1 = nys[i] + normY[i] * wCore;
            double rx1 = nxs[i] - normX[i] * wCore, ry1 = nys[i] - normY[i] * wCore;
            double lx2 = nxs[i + 1] + normX[i + 1] * wCore, ly2 = nys[i + 1] + normY[i + 1] * wCore;
            double rx2 = nxs[i + 1] - normX[i + 1] * wCore, ry2 = nys[i + 1] - normY[i + 1] * wCore;
            emitQuad(consumer, mat, lx1, ly1, lx2, ly2, rx2, ry2, rx1, ry1, coreCol);
        }

        if (zoom >= 0.4) {
            for (int i = 0; i < activeSegments; i++) {
                double ox1 = nxs[i] + normX[i] * (wCore * 0.45);
                double oy1 = nys[i] + normY[i] * (wCore * 0.45);
                double ox2 = nxs[i + 1] + normX[i + 1] * (wCore * 0.45);
                double oy2 = nys[i + 1] + normY[i + 1] * (wCore * 0.45);

                double lx1 = ox1 + normX[i] * wHl, ly1 = oy1 + normY[i] * wHl;
                double rx1 = ox1 - normX[i] * wHl, ry1 = oy1 - normY[i] * wHl;
                double lx2 = ox2 + normX[i + 1] * wHl, ly2 = oy2 + normY[i + 1] * wHl;
                double rx2 = ox2 - normX[i + 1] * wHl, ry2 = oy2 - normY[i + 1] * wHl;
                emitQuad(consumer, mat, lx1, ly1, lx2, ly2, rx2, ry2, rx1, ry1, highlightCol);
            }
        }
    }

    private void drawBezierCanvas(GuiGraphics g, double cx1, double cy1,
                                   double cx2, double cy2, int color) {
        drawCreatePipe(g, cx1, cy1, cx2, cy2, true);
    }

    private void drawRsWireCanvas(GuiGraphics g, double cx1, double cy1,
                                   double cx2, double cy2) {
        drawCreatePipe(g, cx1, cy1, cx2, cy2, false);
    }

    private boolean isIndexedNode(AlgoNode node) {
        return node instanceof com.radiologistics.create.node.nodes.ServoRotationNode
            || node instanceof com.radiologistics.create.node.nodes.ServoAngleNode
            || node instanceof com.radiologistics.create.node.nodes.ServoBearingNode
            || node instanceof com.radiologistics.create.node.nodes.CannonRotNode
            || node instanceof com.radiologistics.create.node.nodes.CannonInfoNode
            || node instanceof com.radiologistics.create.node.nodes.CannonBallisticsNode
            || node instanceof com.radiologistics.create.node.nodes.GyroscopeNode
            || node instanceof com.radiologistics.create.node.nodes.GyroscopePositionNode
            || node instanceof com.radiologistics.create.node.nodes.GyroscopeTargetNode
            || node instanceof com.radiologistics.create.node.nodes.ScreenNode
            || node instanceof com.radiologistics.create.node.nodes.CameraNode
            || node instanceof com.radiologistics.create.node.nodes.CameraScreenNode
            || node instanceof com.radiologistics.create.node.nodes.DisplayLinkNode;
    }

    private int getIndexedNodeValue(AlgoNode node) {
        if (node instanceof com.radiologistics.create.node.nodes.ServoRotationNode srn) return srn.getServoIndex();
        if (node instanceof com.radiologistics.create.node.nodes.ServoAngleNode san) return san.getServoIndex();
        if (node instanceof com.radiologistics.create.node.nodes.ServoBearingNode sbn) return sbn.getBearingIndex();
        if (node instanceof com.radiologistics.create.node.nodes.CannonRotNode crn) return crn.getCannonIndex();
        if (node instanceof com.radiologistics.create.node.nodes.CannonInfoNode cin) return cin.getCannonIndex();
        if (node instanceof com.radiologistics.create.node.nodes.CannonBallisticsNode cbn) return cbn.getCannonIndex();
        if (node instanceof com.radiologistics.create.node.nodes.GyroscopeNode gn) return gn.getGyroIndex();
        if (node instanceof com.radiologistics.create.node.nodes.GyroscopePositionNode gpn) return gpn.getGyroIndex();
        if (node instanceof com.radiologistics.create.node.nodes.GyroscopeTargetNode gtn) return gtn.getGyroIndex();
        if (node instanceof com.radiologistics.create.node.nodes.ScreenNode sn) return sn.getScreenIndex();
        if (node instanceof com.radiologistics.create.node.nodes.CameraNode cn) return cn.getCameraIndex();
        if (node instanceof com.radiologistics.create.node.nodes.CameraScreenNode csn) return csn.getScreenIndex();
        if (node instanceof com.radiologistics.create.node.nodes.DisplayLinkNode dln) return dln.getLinkIndex();
        return 0;
    }

    private void setIndexedNodeValue(AlgoNode node, int val) {
        if (node instanceof com.radiologistics.create.node.nodes.ServoRotationNode srn) srn.setServoIndex(val);
        if (node instanceof com.radiologistics.create.node.nodes.ServoAngleNode san) san.setServoIndex(val);
        if (node instanceof com.radiologistics.create.node.nodes.ServoBearingNode sbn) sbn.setBearingIndex(val);
        if (node instanceof com.radiologistics.create.node.nodes.CannonRotNode crn) crn.setCannonIndex(val);
        if (node instanceof com.radiologistics.create.node.nodes.CannonInfoNode cin) cin.setCannonIndex(val);
        if (node instanceof com.radiologistics.create.node.nodes.CannonBallisticsNode cbn) cbn.setCannonIndex(val);
        if (node instanceof com.radiologistics.create.node.nodes.GyroscopeNode gn) gn.setGyroIndex(val);
        if (node instanceof com.radiologistics.create.node.nodes.GyroscopePositionNode gpn) gpn.setGyroIndex(val);
        if (node instanceof com.radiologistics.create.node.nodes.GyroscopeTargetNode gtn) gtn.setGyroIndex(val);
        if (node instanceof com.radiologistics.create.node.nodes.ScreenNode sn) sn.setScreenIndex(val);
        if (node instanceof com.radiologistics.create.node.nodes.CameraNode cn) cn.setCameraIndex(val);
        if (node instanceof com.radiologistics.create.node.nodes.CameraScreenNode csn) csn.setScreenIndex(val);
        if (node instanceof com.radiologistics.create.node.nodes.DisplayLinkNode dln) dln.setLinkIndex(val);
    }

    private void cycleNodeIndex(AlgoNode node) {
        if (node instanceof com.radiologistics.create.node.nodes.ServoRotationNode srn) {
            pushUndoState();
            List<Integer> indices = getConnectedServoIndices();
            if (indices.isEmpty()) {
                srn.setServoIndex(0);
            } else {
                int current = srn.getServoIndex();
                int idx = indices.indexOf(current);
                if (idx == -1) {
                    srn.setServoIndex(indices.get(0));
                } else {
                    srn.setServoIndex(indices.get((idx + 1) % indices.size()));
                }
            }
            playClickSound();
        } else if (node instanceof com.radiologistics.create.node.nodes.ServoAngleNode san) {
            pushUndoState();
            List<Integer> indices = getConnectedServoIndices();
            if (indices.isEmpty()) {
                san.setServoIndex(0);
            } else {
                int current = san.getServoIndex();
                int idx = indices.indexOf(current);
                if (idx == -1) {
                    san.setServoIndex(indices.get(0));
                } else {
                    san.setServoIndex(indices.get((idx + 1) % indices.size()));
                }
            }
            playClickSound();
        } else if (node instanceof com.radiologistics.create.node.nodes.ServoBearingNode sbn) {
            pushUndoState();
            List<Integer> indices = getConnectedServoBearingIndices();
            if (indices.isEmpty()) {
                sbn.setBearingIndex(0);
            } else {
                int current = sbn.getBearingIndex();
                int idx = indices.indexOf(current);
                if (idx == -1) {
                    sbn.setBearingIndex(indices.get(0));
                } else {
                    sbn.setBearingIndex(indices.get((idx + 1) % indices.size()));
                }
            }
            playClickSound();
        } else if (node instanceof com.radiologistics.create.node.nodes.CannonRotNode crn) {
            pushUndoState();
            List<Integer> indices = getConnectedCannonIndices();
            if (indices.isEmpty()) {
                crn.setCannonIndex(0);
            } else {
                int current = crn.getCannonIndex();
                int idx = indices.indexOf(current);
                if (idx == -1) {
                    crn.setCannonIndex(indices.get(0));
                } else {
                    crn.setCannonIndex(indices.get((idx + 1) % indices.size()));
                }
            }
            playClickSound();
        } else if (node instanceof com.radiologistics.create.node.nodes.CannonInfoNode cin) {
            pushUndoState();
            List<Integer> indices = getConnectedCannonIndices();
            if (indices.isEmpty()) {
                cin.setCannonIndex(0);
            } else {
                int current = cin.getCannonIndex();
                int idx = indices.indexOf(current);
                if (idx == -1) {
                    cin.setCannonIndex(indices.get(0));
                } else {
                    cin.setCannonIndex(indices.get((idx + 1) % indices.size()));
                }
            }
            playClickSound();
        } else if (node instanceof com.radiologistics.create.node.nodes.CannonBallisticsNode cbn) {
            pushUndoState();
            List<Integer> indices = getConnectedCannonIndices();
            if (indices.isEmpty()) {
                cbn.setCannonIndex(0);
            } else {
                int current = cbn.getCannonIndex();
                int idx = indices.indexOf(current);
                if (idx == -1) {
                    cbn.setCannonIndex(indices.get(0));
                } else {
                    cbn.setCannonIndex(indices.get((idx + 1) % indices.size()));
                }
            }
            playClickSound();
        } else if (node instanceof com.radiologistics.create.node.nodes.GyroscopeNode gn) {
            pushUndoState();
            List<Integer> indices = getConnectedGyroIndices();
            if (indices.isEmpty()) {
                gn.setGyroIndex(0);
            } else {
                int current = gn.getGyroIndex();
                int idx = indices.indexOf(current);
                if (idx == -1) {
                    gn.setGyroIndex(indices.get(0));
                } else {
                    gn.setGyroIndex(indices.get((idx + 1) % indices.size()));
                }
            }
            playClickSound();
        } else if (node instanceof com.radiologistics.create.node.nodes.GyroscopePositionNode gpn) {
            pushUndoState();
            List<Integer> indices = getConnectedGyroIndices();
            if (indices.isEmpty()) {
                gpn.setGyroIndex(0);
            } else {
                int current = gpn.getGyroIndex();
                int idx = indices.indexOf(current);
                if (idx == -1) {
                    gpn.setGyroIndex(indices.get(0));
                } else {
                    gpn.setGyroIndex(indices.get((idx + 1) % indices.size()));
                }
            }
            playClickSound();
        } else if (node instanceof com.radiologistics.create.node.nodes.GyroscopeTargetNode gtn) {
            pushUndoState();
            List<Integer> indices = getConnectedGyroIndices();
            if (indices.isEmpty()) {
                gtn.setGyroIndex(0);
            } else {
                int current = gtn.getGyroIndex();
                int idx = indices.indexOf(current);
                if (idx == -1) {
                    gtn.setGyroIndex(indices.get(0));
                } else {
                    gtn.setGyroIndex(indices.get((idx + 1) % indices.size()));
                }
            }
            playClickSound();
        } else if (node instanceof com.radiologistics.create.node.nodes.ScreenNode sn) {
            pushUndoState();
            List<Integer> indices = getConnectedScreenIndices();
            if (indices.isEmpty()) {
                sn.setScreenIndex(0);
            } else {
                int current = sn.getScreenIndex();
                int idx = indices.indexOf(current);
                if (idx == -1) {
                    sn.setScreenIndex(indices.get(0));
                } else {
                    sn.setScreenIndex(indices.get((idx + 1) % indices.size()));
                }
            }
            playClickSound();
        } else if (node instanceof com.radiologistics.create.node.nodes.CameraNode cn) {
            pushUndoState();
            List<Integer> indices = getConnectedCameraIndices();
            if (indices.isEmpty()) {
                cn.setCameraIndex(0);
            } else {
                int current = cn.getCameraIndex();
                int idx = indices.indexOf(current);
                if (idx == -1) {
                    cn.setCameraIndex(indices.get(0));
                } else {
                    cn.setCameraIndex(indices.get((idx + 1) % indices.size()));
                }
            }
            playClickSound();
        } else if (node instanceof com.radiologistics.create.node.nodes.CameraScreenNode csn) {
            pushUndoState();
            List<Integer> indices = getConnectedScreenIndices();
            if (indices.isEmpty()) {
                csn.setScreenIndex(0);
            } else {
                int current = csn.getScreenIndex();
                int idx = indices.indexOf(current);
                if (idx == -1) {
                    csn.setScreenIndex(indices.get(0));
                } else {
                    csn.setScreenIndex(indices.get((idx + 1) % indices.size()));
                }
            }
            playClickSound();
        } else if (node instanceof com.radiologistics.create.node.nodes.DisplayLinkNode dln) {
            pushUndoState();
            List<Integer> indices = getConnectedDisplayLinkIndices();
            if (indices.isEmpty()) {
                dln.setLinkIndex((dln.getLinkIndex() + 1) % 8);
            } else {
                int current = dln.getLinkIndex();
                int idx = indices.indexOf(current);
                if (idx == -1) {
                    dln.setLinkIndex(indices.get(0));
                } else {
                    dln.setLinkIndex(indices.get((idx + 1) % indices.size()));
                }
            }
            playClickSound();
        }
    }

    private int propRowCount(AlgoNode node) {
        if (isIndexedNode(node)) return 0;
        if (node instanceof com.radiologistics.create.node.nodes.CommentNode
                || node instanceof HelmetScreenNode
                || node instanceof com.radiologistics.create.node.nodes.HelmetAudiosetNode) return 0;

        if (node instanceof EqualNode || node instanceof NotEqualNode
                || node instanceof GreaterThanNode || node instanceof LessThanNode
                || node instanceof AddNode || node instanceof SubtractNode
                || node instanceof MultiplyNode || node instanceof DivideNode
                || node instanceof IfNode || node instanceof OrNode || node instanceof AndNode
                || node instanceof FloorNode || node instanceof SqrtNode || node instanceof SquareNode
                || node instanceof Atan2Node || node instanceof InvertNode || node instanceof AbsNode
                || node instanceof SinNode || node instanceof CosNode || node instanceof TanNode || node instanceof CtgNode
                || node instanceof ActiveTargetNode
                || node instanceof com.radiologistics.create.node.nodes.RandomNode
                || node instanceof com.radiologistics.create.node.nodes.DegreeVectorNode
                || node instanceof com.radiologistics.create.node.nodes.PosToRotNode
                || node instanceof com.radiologistics.create.node.nodes.RotToPosNode
                || node instanceof com.radiologistics.create.node.nodes.DistanceNode
                || node instanceof DisplayLinkNode
                || node instanceof TextSplitNode
                || node instanceof TextJoinNode
                || node instanceof TextSpeakNode
                || node instanceof SoundPlayNode
                || node instanceof com.radiologistics.create.node.nodes.MicrophoneNode
                || node instanceof com.radiologistics.create.node.nodes.AudioPlayNode
                || node instanceof HelmetPosNode
                || node instanceof HelmetRotationNode
                || node instanceof Gizmos2DNode
                || node instanceof Gizmos3DNode
                || node instanceof GizmosCombineNode
                || node instanceof CameraNode
                || node instanceof ScreenNode
                || node instanceof DisplayBoardNode
                || node instanceof com.radiologistics.create.node.nodes.CannonRotNode
                || node instanceof com.radiologistics.create.node.nodes.GizmosViewNode
                || node instanceof com.radiologistics.create.node.nodes.CameraScreenNode) return 0;
        return 1;
    }

    private int nodeHeaderColor(String type) {
        return switch (type) {
            case "signal"                 -> 0xFF4F6E80;
            case "bool"                   -> 0xFFB76D55;
            case "number"                 -> 0xFF7F8485;
            case "text"                   -> 0xFFC8963E;
            case "comment"                -> 0xFF5F5A57;
            case "equal","not","not_equal" -> 0xFFB76D55;
            case "greater_than","less_than" -> 0xFFB76D55;
            case "or","and"               -> 0xFFB76D55;
            case "add","subtract","multiply","divide" -> 0xFF7F8485;
            case "floor","sqrt","square"  -> 0xFF7F8485;
            case "atan2"                  -> 0xFF7F8485;
            case "invert","abs"           -> 0xFF7F8485;
            case "sin","cos","tan","ctg","random","degree_vector","pos_to_rot","rot_to_pos","distance","pid" -> 0xFF7F8485;
            case "if"                     -> 0xFFB76D55;
            case "redstone_output"        -> 0xFF9E2A2B;
            case "jammer"                 -> 0xFF9E2A2B;
            case "link_input","link_output" -> 0xFFD2691E;
            case "gyroscope","gyroscope_position","gyroscope_target" -> 0xFF5C3C6B;
            case "antenna_output" -> 0xFF4F6E80;
            case "variable","set_variable","get_list","set_list"-> 0xFFC97C8E;
            case "active_target","detected_objects","custom_target" -> 0xFF5C3C6B;
            case "bool_viewer"            -> 0xFFB76D55;
            case "number_viewer"          -> 0xFF7F8485;
            case "text_viewer"            -> 0xFFC8963E;
            case "display_link"           -> 0xFFC8963E;
            case "text_split","text_join","text_speak","sound_play","microphone","audio_play" -> 0xFFC8963E;
            case "camera","screen","display_board","camera_screen","servo_rotation","servo_control","servo_angle","servo_bearing" -> 0xFFC8963E;
            case "cannon_rot"             -> 0xFF5C3C6B;
            case "gizmos_2d","gizmos_3d","gizmos_combine","gizmos_view" -> 0xFFB76D55;
            default                       -> 0xFF5F5A57;
        };
    }

    public static String getClientLanguage() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.getLanguageManager() != null) {
                String sel = mc.getLanguageManager().getSelected();
                if (sel != null) return sel.toLowerCase(Locale.ROOT);
            }
        } catch (Throwable ignored) {}
        return "en_us";
    }

    public static boolean isLanguageUa() {
        String l = getClientLanguage();
        return l.contains("uk") || l.contains("ua");
    }

    public static boolean isLanguageRu() {
        String l = getClientLanguage();
        return l.contains("ru");
    }

    public static String tr(String key, String ua, String ru, String en) {
        try {
            String val = Component.translatable(key).getString();
            if (val != null && !val.equals(key) && !val.startsWith("radiologistics.") && !val.startsWith("gui.radiologistics.")) {
                return val;
            }
        } catch (Throwable ignored) {}
        if (isLanguageUa()) return ua;
        if (isLanguageRu()) return ru;
        return en;
    }

    private String getSectionHeaderTitle(String title) {
        return switch (title) {
            case "CONSTANTS"       -> tr("radiologistics.gui.section.constants", "КОНСТАНТИ", "КОНСТАНТЫ", "CONSTANTS");
            case "LOGIC"           -> tr("radiologistics.gui.section.logic", "ЛОГІКА", "ЛОГИКА", "LOGIC");
            case "MATHEMATICS"     -> tr("radiologistics.gui.section.math", "МАТЕМАТИКА", "МАТЕМАТИКА", "MATHEMATICS");
            case "TEXT OPS"        -> tr("radiologistics.gui.section.text", "ТЕКСТ", "ТЕКСТ", "TEXT OPS");
            case "SIGNALS"         -> tr("radiologistics.gui.section.signals", "СИГНАЛИ", "СИГНАЛЫ", "SIGNALS");
            case "LINK CONTROLLER" -> tr("radiologistics.gui.section.link", "РЕДСТОУН ЛІНКИ", "РЕДСТОУН ЛИНКИ", "LINK CONTROLLER");
            case "GYROSCOPE"       -> tr("radiologistics.gui.section.gyro", "ГІРОСКОП", "ГИРОСКОП", "GYROSCOPE");
            case "SERVO MOTOR"     -> tr("radiologistics.gui.section.servo", "СЕРВОМОТОР", "СЕРВОМОТОР", "SERVO MOTOR");
            case "HELMET"          -> tr("radiologistics.gui.section.helmet", "ШОЛОМ", "ШЛЕМ", "HELMET");
            case "AUDIO"           -> tr("radiologistics.gui.section.audio", "АУДІО", "АУДИО", "AUDIO");
            case "MEDIA"           -> tr("radiologistics.gui.section.media", "МЕДІА ТА ЕКРАНИ", "МЕДИА И ЭКРАНЫ", "MEDIA");
            case "GIZMOS"          -> tr("radiologistics.gui.section.gizmos", "ГІЗМОС", "ГИЗМОС", "GIZMOS");
            case "CANNON"          -> tr("radiologistics.gui.section.cannon", "ГАРМАТИ", "ПУШКИ", "CANNON");
            case "VIEWERS"         -> tr("radiologistics.gui.section.viewers", "ДИСПЛЕЇ", "ДИСПЛЕИ", "VIEWERS");
            case "VARS"            -> tr("radiologistics.gui.section.vars", "ЗМІННІ", "ПЕРЕМЕННЫЕ", "VARS");
            default                -> title;
        };
    }

    private String getCardTitle(String type, String defaultLabel) {
        if (defaultLabel != null && defaultLabel.startsWith("Display Board ")) {
            String coords = defaultLabel.substring("Display Board ".length());
            return isLanguageUa() ? "Табло " + coords : (isLanguageRu() ? "Табло " + coords : defaultLabel);
        }
        return switch (type) {
            case "bool"                     -> "Bool";
            case "comment"                  -> tr("radiologistics.card.comment", "Коментар", "Комментарий", "Comment");
            case "number"                   -> tr("radiologistics.card.number", "Число", "Число", "Number");
            case "text"                     -> tr("radiologistics.card.text", "Текст", "Текст", "Text");
            case "equal"                    -> tr("radiologistics.card.equal", "Рівно", "Равно", "Equal");
            case "not"                      -> tr("radiologistics.card.not", "Не (!)", "Не (!)", "Not");
            case "greater_than"             -> ">";
            case "less_than"                -> "<";
            case "and"                      -> tr("radiologistics.card.and", "І (And)", "И (And)", "And");
            case "or"                       -> tr("radiologistics.card.or", "Або (Or)", "Или (Or)", "Or");
            case "if"                       -> tr("radiologistics.card.if", "Якщо (If)", "Если (If)", "If");
            case "add"                      -> tr("radiologistics.card.add", "Додати (+)", "Сложить (+)", "Add");
            case "subtract"                 -> tr("radiologistics.card.subtract", "Відняти (−)", "Вычесть (−)", "Subtract");
            case "multiply"                 -> tr("radiologistics.card.multiply", "Помножити (×)", "Умножить (×)", "Multiply");
            case "divide"                   -> tr("radiologistics.card.divide", "Поділити (÷)", "Разделить (÷)", "Divide");
            case "abs"                      -> tr("radiologistics.card.abs", "Модуль |x|", "Модуль |x|", "Abs");
            case "invert"                   -> tr("radiologistics.card.invert", "Інверсія −x", "Инверсия −x", "Invert");
            case "floor"                    -> tr("radiologistics.card.floor", "Округлення", "Округление", "Floor");
            case "square"                   -> tr("radiologistics.card.square", "Квадрат x²", "Квадрат x²", "Square");
            case "sqrt"                     -> tr("radiologistics.card.sqrt", "Корінь √", "Корень √", "Sqrt");
            case "sin"                      -> "Sin";
            case "cos"                      -> "Cos";
            case "tan"                      -> "Tan";
            case "ctg"                      -> "Ctg";
            case "atan2"                    -> "Atan2";
            case "random"                   -> tr("radiologistics.card.random", "Випадкове", "Случайное", "Random");
            case "degree_vector"            -> tr("radiologistics.card.degree_vector", "Різниця кутів", "Разность углов", "Deg Vector");
            case "pos_to_rot"               -> tr("radiologistics.card.pos_to_rot", "Поз. в кут", "Поз. в угол", "Pos to rot");
            case "rot_to_pos"               -> tr("radiologistics.card.rot_to_pos", "Кут у поз.", "Угол в поз.", "Rot to pos");
            case "distance"                 -> tr("radiologistics.card.distance", "Відстань", "Расстояние", "Distance");
            case "pid"                      -> tr("radiologistics.card.pid", "PID-регулятор", "PID-регулятор", "PID Controller");
            case "custom"                   -> tr("radiologistics.card.custom", "Кастомна нода", "Кастомная нода", "Custom Node");
            case "text_join"                -> tr("radiologistics.card.text_join", "З'єднати текст", "Объединить", "Text Join");
            case "text_split"               -> tr("radiologistics.card.text_split", "Розділити текст", "Разделить", "Text Split");
            case "bool_viewer"              -> tr("radiologistics.card.bool_viewer", "Bool екран", "Bool экран", "Bool View");
            case "number_viewer"            -> tr("radiologistics.card.number_viewer", "Число екран", "Число экран", "Num View");
            case "text_viewer"              -> tr("radiologistics.card.text_viewer", "Текст екран", "Текст экран", "Text View");
            case "signal"                   -> tr("radiologistics.card.signal", "Радіосигнал", "Радиосигнал", "Signal");
            case "antenna_output"           -> tr("radiologistics.card.antenna_output", "Відправити", "Отправить", "Send Signal");
            case "jammer"                   -> tr("radiologistics.card.jammer", "Глушник", "Глушитель", "Jammer");
            case "active_target"            -> tr("radiologistics.card.active_target", "Активна ціль", "Активная цель", "Active Target");
            case "detected_objects"         -> tr("radiologistics.card.detected_objects", "Всі об'єкти", "Все объекты", "Detected Objects");
            case "custom_target"            -> tr("radiologistics.card.custom_target", "Власна ціль", "Своя цель", "Custom Target");
            case "redstone_output"          -> tr("radiologistics.card.redstone_output", "Редстоун вихід", "Редстоун выход", "RS Output");
            case "link_input"               -> tr("radiologistics.card.link_input", "Лінк вхід", "Линк вход", "Link In");
            case "link_output"              -> tr("radiologistics.card.link_output", "Лінк вихід", "Линк выход", "Link Out");
            case "gyroscope"                -> tr("radiologistics.card.gyroscope", "Гіроскоп", "Гироскоп", "Gyroscope");
            case "gyroscope_position"       -> tr("radiologistics.card.gyroscope_position", "Гіро позиція", "Гиро позиция", "Gyro Position");
            case "gyroscope_target"         -> tr("radiologistics.card.gyroscope_target", "Гіро ціль", "Гиро цель", "Gyro Target");
            case "servo_rotation"           -> tr("radiologistics.card.servo_rotation", "Швидкість серво", "Скорость серво", "Servo rotation");
            case "servo_angle"              -> tr("radiologistics.card.servo_angle", "Кут серво", "Угол серво", "Servo angle");
            case "servo_bearing"            -> tr("radiologistics.card.servo_bearing", "Сервопідшипник", "Сервоподшипник", "Servo Bearing");
            case "helmet_pos"               -> tr("radiologistics.card.helmet_pos", "Позиція шолома", "Позиция шлема", "Helmet Pos");
            case "helmet_rotation"          -> tr("radiologistics.card.helmet_rotation", "Кут шолома", "Угол шлема", "Helmet Rot");
            case "helmet_audioset", "helmet_audio" -> tr("radiologistics.card.helmet_audio", "Аудіо шолома", "Аудио шлема", "Helmet Audio");
            case "helmet_screen"            -> tr("radiologistics.card.helmet_screen", "Екран шолома", "Экран шлема", "Helmet Screen");
            case "audio_play"               -> tr("radiologistics.card.audio_play", "Аудіо блок", "Аудио блок", "Audio Play");
            case "microphone"               -> tr("radiologistics.card.microphone", "Мікрофон", "Микрофон", "Microphone");
            case "sound_play"               -> tr("radiologistics.card.sound_play", "Аудіопотік", "Аудиопоток", "Link Stream");
            case "text_speak"               -> tr("radiologistics.card.text_speak", "Синтез мови", "Синтез речи", "Text Stream");
            case "display_link"             -> "Display Link";
            case "screen"                   -> tr("radiologistics.card.screen", "Прозорий екран", "Прозрачный экран", "Screen Node");
            case "camera"                   -> tr("radiologistics.card.camera", "Зчитувач касет", "Считыватель кассет", "Cassette Reader");
            case "camera_screen"            -> tr("radiologistics.card.camera_screen", "Екран камери", "Экран камеры", "Camera Screen");
            case "cannon_rot"               -> tr("radiologistics.card.cannon_rot", "Кут гармати", "Угол пушки", "Cannon Rot");
            case "cannon_info"              -> tr("radiologistics.card.cannon_info", "Інфо гармати", "Инфо пушки", "Cannon Info");
            case "cannon_ballistics"        -> tr("radiologistics.card.cannon_ballistics", "Балістика", "Баллистика", "Cannon Ballistics");
            case "shape"                    -> tr("radiologistics.card.shape", "Фігура", "Фигура", "Shape");
            case "color_rgb"                -> tr("radiologistics.card.color_rgb", "Колір RGB", "Цвет RGB", "Color RGB");
            case "gizmos_2d"                -> "Gizmos 2D";
            case "gizmos_3d"                -> "Gizmos 3D";
            case "gizmos_combine"           -> tr("radiologistics.card.gizmos_combine", "Злиття гізмос", "Слияние гизмос", "Gizmos Comb");
            case "gizmos_view"              -> tr("radiologistics.card.gizmos_view", "Огляд гізмос", "Обзор гизмос", "Gizmos View");
            case "display_board"            -> tr("radiologistics.card.display_board", "Табло", "Табло", "Display Board");
            default                         -> defaultLabel != null ? defaultLabel : type;
        };
    }

    private String nodeTitle(String type) {
        if (type != null && type.startsWith("display_board_")) {
            String coords = type.substring("display_board_".length()).replace('_', ',');
            return isLanguageUa() ? "Табло " + coords : (isLanguageRu() ? "Табло " + coords : "Display Board " + coords);
        }
        return switch (type) {
            case "signal"          -> tr("radiologistics.node.signal", "Сигнал", "Сигнал", "Signal");
            case "bool"            -> "Bool";
            case "number"          -> tr("radiologistics.node.number", "Число", "Число", "Number");
            case "text"            -> tr("radiologistics.node.text", "Текст", "Текст", "Text");
            case "comment"         -> tr("radiologistics.node.comment", "Коментар", "Комментарий", "Comment");
            case "equal"           -> tr("radiologistics.node.equal", "= Рівно", "= Равно", "Equal");
            case "not"             -> tr("radiologistics.node.not", "! Не", "! Не", "! Not");
            case "not_equal"       -> tr("radiologistics.node.not_equal", "≠ Не рівно", "≠ Не равно", "≠ Not Equal");
            case "greater_than"    -> tr("radiologistics.node.greater_than", "> Більше", "> Больше", "> Greater");
            case "less_than"       -> tr("radiologistics.node.less_than", "< Менше", "< Меньше", "< Less");
            case "or"              -> tr("radiologistics.node.or", "Або (Or)", "Или (Or)", "Or");
            case "and"             -> tr("radiologistics.node.and", "І (And)", "И (And)", "And");
            case "add"             -> tr("radiologistics.node.add", "+ Додавання", "+ Сложение", "+ Add");
            case "subtract"        -> tr("radiologistics.node.subtract", "− Віднімання", "− Вычитание", "− Subtract");
            case "multiply"        -> tr("radiologistics.node.multiply", "× Множення", "× Умножение", "× Multiply");
            case "divide"          -> tr("radiologistics.node.divide", "÷ Ділення", "÷ Деление", "÷ Divide");
            case "floor"           -> tr("radiologistics.node.floor", "Округлення", "Округление", "Floor");
            case "sqrt"            -> tr("radiologistics.node.sqrt", "√ Корінь", "√ Корень", "√ Sqrt");
            case "square"          -> tr("radiologistics.node.square", "x² Квадрат", "x² Квадрат", "x² Square");
            case "atan2"           -> "Atan2";
            case "invert"          -> tr("radiologistics.node.invert", "Інверсія", "Инверсия", "Invert");
            case "abs"             -> tr("radiologistics.node.abs", "Модуль (Abs)", "Модуль (Abs)", "Abs");
            case "sin"             -> "Sin";
            case "cos"             -> "Cos";
            case "tan"             -> "Tan";
            case "ctg"             -> "Ctg";
            case "random"          -> tr("radiologistics.node.random", "Випадкове", "Случайное", "Random");
            case "degree_vector"   -> tr("radiologistics.node.degree_vector", "∠ Різниця кутів", "∠ Разность углов", "∠ Deg Vector");
            case "distance"        -> tr("radiologistics.node.distance", "Відстань", "Расстояние", "Distance");
            case "pid"             -> tr("radiologistics.node.pid", "PID-регулятор", "PID-регулятор", "PID Controller");
            case "pos_to_rot"      -> tr("radiologistics.node.pos_to_rot", "Поз. в кут", "Поз. в угол", "Pos to rot");
            case "rot_to_pos"      -> tr("radiologistics.node.rot_to_pos", "Кут у поз.", "Угол в поз.", "Rot to pos");
            case "if"              -> tr("radiologistics.node.if", "Якщо (If)", "Если (If)", "If");
            case "custom"          -> tr("radiologistics.node.custom", "Кастомна нода", "Кастомная нода", "Custom Node");
            case "redstone_output" -> tr("radiologistics.node.redstone_output", "Редстоун вихід", "Редстоун выход", "RS Output");
            case "link_input"      -> tr("radiologistics.node.link_input", "Лінк вхід", "Линк вход", "Link Input");
            case "link_output"     -> tr("radiologistics.node.link_output", "Лінк вихід", "Линк выход", "Link Output");
            case "gyroscope"       -> tr("radiologistics.node.gyroscope", "Гіроскоп", "Гироскоп", "Gyroscope");
            case "gyroscope_position" -> tr("radiologistics.node.gyroscope_position", "Гіро позиція", "Гиро позиция", "Gyro Position");
            case "gyroscope_target" -> tr("radiologistics.node.gyroscope_target", "Гіро ціль", "Гиро цель", "Gyro Target");
            case "antenna_output"  -> {
                int range = 100;
                if (this.activeComputer != null) {
                    int antHeight = this.activeComputer.getComputerAntennaHeight();
                    range = antHeight == 0 ? 100 : 100 + antHeight * 150;
                    if (range > 3000) range = 3000;
                }
                yield isLanguageUa() ? "Сигнал (" + range + "м)" : (isLanguageRu() ? "Сигнал (" + range + "м)" : "Send Signal (" + range + "m)");
            }
            case "jammer"          -> tr("radiologistics.node.jammer", "Глушник", "Глушитель", "Jammer");
            case "variable"        -> tr("radiologistics.node.variable", "Змінна (Get)", "Переменная (Get)", "Get Var");
            case "set_variable"    -> tr("radiologistics.node.set_variable", "Змінна (Set)", "Переменная (Set)", "Set Var");
            case "get_list"        -> tr("radiologistics.node.get_list", "Список (Get)", "Список (Get)", "Get List");
            case "set_list"        -> tr("radiologistics.node.set_list", "Список (Set)", "Список (Set)", "Set List");
            case "active_target"   -> tr("radiologistics.node.active_target", "Активна ціль", "Активная цель", "Active Target");
            case "custom_target"   -> tr("radiologistics.node.custom_target", "Власна ціль", "Своя цель", "Custom Target");
            case "detected_objects" -> tr("radiologistics.node.detected_objects", "Виявлені об'єкти", "Обнаруж. объекты", "Detected Objects");
            case "bool_viewer"     -> tr("radiologistics.node.bool_viewer", "Bool дисплей", "Bool дисплей", "Bool View");
            case "number_viewer"   -> tr("radiologistics.node.number_viewer", "Числовий дисплей", "Числовой дисплей", "Num View");
            case "text_viewer"     -> tr("radiologistics.node.text_viewer", "Текст дисплей", "Текст дисплей", "Text View");
            case "display_link"    -> "Display Link";
            case "text_split"      -> tr("radiologistics.node.text_split", "Розділити текст", "Разделить текст", "Text Split");
            case "text_join"       -> tr("radiologistics.node.text_join", "З'єднати текст", "Объединить текст", "Text Join");
            case "text_speak"      -> tr("radiologistics.node.text_speak", "Синтез мови", "Синтез речи", "Text Stream");
            case "sound_play"      -> tr("radiologistics.node.sound_play", "Аудіопотік", "Аудиопоток", "Link Stream");
            case "microphone"      -> tr("radiologistics.node.microphone", "Мікрофон", "Микрофон", "Microphone");
            case "audio_play"      -> tr("radiologistics.node.audio_play", "Аудіо блок", "Аудио блок", "Audio Play");
            case "helmet_pos"      -> tr("radiologistics.node.helmet_pos", "Позиція шолома", "Позиция шлема", "Helmet Pos");
            case "helmet_rotation" -> tr("radiologistics.node.helmet_rotation", "Кут шолома", "Угол шлема", "Helmet Rot");
            case "helmet_audioset", "helmet_audio" -> tr("radiologistics.node.helmet_audio", "Аудіо шолома", "Аудио шлема", "Helmet Audio");
            case "gizmos_2d"       -> "Gizmos 2D";
            case "gizmos_3d"       -> "Gizmos 3D";
            case "gizmos_combine"  -> tr("radiologistics.node.gizmos_combine", "Злиття гізмос", "Слияние гизмос", "Gizmos Combine");
            case "gizmos_view"     -> tr("radiologistics.node.gizmos_view", "Перегляд гізмос", "Просмотр гизмос", "Gizmos View");
            case "helmet_screen"   -> tr("radiologistics.node.helmet_screen", "Екран шолома", "Экран шлема", "Helmet Screen");
            case "camera"          -> tr("radiologistics.node.camera", "Зчитувач касет", "Считыватель кассет", "Cassette Reader");
            case "cannon_rot"      -> tr("radiologistics.node.cannon_rot", "Кут гармати", "Угол пушки", "Cannon Rot");
            case "cannon_info"     -> tr("radiologistics.node.cannon_info", "Інфо гармати", "Инфо пушки", "Cannon Info");
            case "cannon_ballistics" -> tr("radiologistics.node.cannon_ballistics", "Балістика", "Баллистика", "Cannon Ballistics");
            case "servo_bearing"   -> tr("radiologistics.node.servo_bearing", "Сервопідшипник", "Сервоподшипник", "Servo Bearing");
            case "screen"          -> tr("radiologistics.node.screen", "Прозорий екран", "Прозрачный экран", "Screen Node");
            case "camera_screen"   -> tr("radiologistics.node.camera_screen", "Екран камери", "Экран камеры", "Camera Screen");
            case "servo_rotation"  -> tr("radiologistics.node.servo_rotation", "Швидкість серво", "Скорость серво", "Servo rotation");
            case "servo_control"   -> tr("radiologistics.node.servo_control", "Керування серво", "Управление серво", "Servo Ctrl");
            case "servo_angle"     -> tr("radiologistics.node.servo_angle", "Кут сервомотора", "Угол сервомотора", "Servo Angle");
            case "display_board"   -> tr("radiologistics.node.display_board", "Табло", "Табло", "Display Board");
            case "shape"           -> tr("radiologistics.node.shape", "Фігура", "Фигура", "Shape");
            case "color_rgb"       -> tr("radiologistics.node.color_rgb", "Колір RGB", "Цвет RGB", "Color RGB");
            default                -> type;
        };
    }

    private int varTypeColor(String type) {
        return switch (type) { case "number" -> 0xFF1A3A5A; case "bool" -> 0xFF3A2A1A; case "list" -> 0xFF3A1A3A; default -> 0xFF1A2A1A; };
    }

    private String shortItem(String id) {
        if (id == null || id.equals("minecraft:air")) return "—";
        int c = id.indexOf(':'); return c >= 0 ? id.substring(c + 1) : id;
    }

    private ItemStack getItemStackFromId(String id) {
        return getItemStackFromId(id, -1);
    }

    private ItemStack getItemStackFromId(String id, int color) {
        if (id == null || id.equals("minecraft:air") || id.isBlank()) return ItemStack.EMPTY;
        try {
            net.minecraft.resources.ResourceLocation rl = net.minecraft.resources.ResourceLocation.parse(id);
            if (BuiltInRegistries.ITEM.containsKey(rl)) {
                net.minecraft.world.item.Item item = BuiltInRegistries.ITEM.get(rl);
                ItemStack stack = new ItemStack(item);
                if (color != -1) {
                    stack.set(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(color, true));
                }
                return stack;
            }
        } catch (Exception ignored) {}
        return ItemStack.EMPTY;
    }

    private String trunc(String s, int max) {
        if (s == null) return ""; return s.length() > max ? s.substring(0, max - 1) + "…" : s;
    }

    private void startExport() {
        showFileDialog = true;
        fileDialogExport = true;
        fileDialogError = "";
        refreshAvailableSchemes();
        openInlineEdit(null, "export", "scheme1");
        positionInlineBox(null);
    }

    private void startImport() {
        showFileDialog = true;
        fileDialogExport = false;
        fileDialogError = "";
        refreshAvailableSchemes();
        if (!availableSchemes.isEmpty()) {
            selectedSchemeIndex = 0;
            openInlineEdit(null, "import", availableSchemes.get(0));
        } else {
            openInlineEdit(null, "import", "");
        }
        positionInlineBox(null);
    }

    private int[] schemeListArea() {
        int x = (this.width - 250) / 2;
        int y = (this.height - 200) / 2;
        int insetX = x + 8;
        int insetY = y + 18;
        return new int[] {insetX + 6, insetY + (fileDialogExport ? 34 : 6), 250 - 16 - 12, fileDialogExport ? 90 : 118};
    }

    private int schemeListRows() {
        return fileDialogExport ? 6 : 8;
    }

    private static String exampleTitle(String entry) {
        String scheme = entry.substring(EXAMPLE_PREFIX.length());
        return Component.translatable(com.radiologistics.create.node.SchemeExamples.titleKey(scheme)).getString();
    }

    private static CompoundTag loadExample(String scheme) throws Exception {
        net.minecraft.resources.ResourceLocation location = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
            com.radiologistics.create.Radiologistics.MODID, com.radiologistics.create.node.SchemeExamples.resourcePath(scheme));
        Optional<net.minecraft.server.packs.resources.Resource> resource = Minecraft.getInstance().getResourceManager().getResource(location);
        if (resource.isEmpty()) {
            throw new java.io.FileNotFoundException(location.toString());
        }
        try (java.io.InputStream in = resource.get().open()) {
            return net.minecraft.nbt.TagParser.parseTag(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
        }
    }

    private void refreshAvailableSchemes() {
        availableSchemes.clear();
        selectedSchemeIndex = -1;
        schemeScrollOffset = 0;
        if (!fileDialogExport) {
            for (String scheme : com.radiologistics.create.node.SchemeExamples.schemes()) {
                availableSchemes.add(EXAMPLE_PREFIX + scheme);
            }
        }
        List<String> userSchemes = new ArrayList<>();
        try {
            java.io.File dir = new java.io.File(net.minecraft.client.Minecraft.getInstance().gameDirectory, "radiologistics_schemes");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            java.io.File[] files = dir.listFiles((d, name) -> name.endsWith(".json"));
            if (files != null) {
                for (java.io.File file : files) {
                    String name = file.getName();
                    if (name.endsWith(".json")) {
                        userSchemes.add(name.substring(0, name.length() - 5));
                    }
                }
            }
            userSchemes.sort(String.CASE_INSENSITIVE_ORDER);
        } catch (Exception ignored) {}
        availableSchemes.addAll(userSchemes);
    }

    private void closeFileDialog() {
        showFileDialog = false;
        fileDialogError = "";
        draggingSchemeScrollbar = false;
        closeInlineEdit();
    }

    private void drawDialogButton(GuiGraphics g, String label, int bx, int by, int bw, int bh, double mx, double my) {
        drawCreateButton(g, label, bx, by, bw, bh, mx, my, label.equals("Export") || label.equals("Import"));
    }

    private void drawCreateButton(GuiGraphics g, String label, int x, int y, int w, int h, double mx, double my, boolean brassStyle) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;

        g.fill(x, y, x + w, y + h, 0xFF141312);

        int bg = brassStyle ? (hover ? 0xFFD8A64E : 0xFFC8963E) : (hover ? 0xFF6A6D6E : 0xFF5A5D5E);
        int highlight = brassStyle ? 0xFFE9C583 : 0xFF808284;
        int shadow = brassStyle ? 0xFF8C5F1C : 0xFF383A3B;

        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, bg);

        g.fill(x + 1, y + 1, x + w - 1, y + 2, highlight);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, highlight);

        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, shadow);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, shadow);

        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFF141312);
        int faceBg = brassStyle ? (hover ? 0xFFB8860B : 0xFF996515) : (hover ? 0xFF4E5152 : 0xFF3A3D3E);
        g.fill(x + 4, y + 4, x + w - 4, y + h - 4, faceBg);

        int tw = this.font.width(label);
        int tx = x + (w - tw) / 2;
        int ty = y + (h - 9) / 2;

        g.drawString(this.font, label, tx + 1, ty + 1, 0x80000000);
        int textColor = hover ? 0xFFFFFFFF : (brassStyle ? 0xFFFFEAA0 : 0xFFE0E0E0);
        g.drawString(this.font, label, tx, ty, textColor);
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play(
            net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private void handleFileDialogSubmit() {
        String filename = inlineBox.getValue().trim();
        if (!fileDialogExport && filename.startsWith(EXAMPLE_PREFIX)) {
            try {
                importScheme(loadExample(filename.substring(EXAMPLE_PREFIX.length())));
                closeFileDialog();
            } catch (Exception e) {
                fileDialogError = tr("radiologistics.gui.import_failed", "Помилка імпорту: ", "Ошибка импорта: ", "Failed to import: ") + e.getMessage();
            }
            return;
        }
        if (filename.isEmpty()) {
            fileDialogError = tr("radiologistics.gui.name_empty", "Назва не може бути порожньою", "Название не может быть пустым", "Name cannot be empty");
            return;
        }
        filename = filename.replaceAll("[^a-zA-Z0-9_\\-]", "");
        if (filename.isEmpty()) {
            fileDialogError = tr("radiologistics.gui.invalid_name", "Неприпустима назва", "Недопустимое название", "Invalid name");
            return;
        }

        java.io.File dir = new java.io.File(Minecraft.getInstance().gameDirectory, "radiologistics_schemes");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        java.io.File file = new java.io.File(dir, filename + ".json");

        if (fileDialogExport) {
            try {
                CompoundTag nbt = graph.toNBT();
                String snbt = nbt.toString();
                java.nio.file.Files.writeString(file.toPath(), snbt, java.nio.charset.StandardCharsets.UTF_8);
                closeFileDialog();
            } catch (Exception e) {
                fileDialogError = tr("radiologistics.gui.export_failed", "Помилка експорту: ", "Ошибка экспорта: ", "Failed to export: ") + e.getMessage();
            }
        } else {
            try {
                if (!file.exists()) {
                    fileDialogError = tr("radiologistics.gui.file_not_found", "Файл не знайдено", "Файл не найден", "File not found");
                    return;
                }
                String snbt = java.nio.file.Files.readString(file.toPath(), java.nio.charset.StandardCharsets.UTF_8);
                importScheme(net.minecraft.nbt.TagParser.parseTag(snbt));
                closeFileDialog();
            } catch (Exception e) {
                fileDialogError = tr("radiologistics.gui.import_failed", "Помилка імпорту: ", "Ошибка импорта: ", "Failed to import: ") + e.getMessage();
            }
        }
    }

    private List<com.radiologistics.create.node.CanvasPlacement.Box> canvasBoxes(java.util.Collection<String> ids) {
        List<com.radiologistics.create.node.CanvasPlacement.Box> boxes = new ArrayList<>();
        for (String id : ids) {
            AlgoNode node = graph.getNodes().get(id);
            if (node != null) {
                boxes.add(new com.radiologistics.create.node.CanvasPlacement.Box(node.getX(), node.getY(), NODE_W, nodeHeight(node)));
            }
        }
        return boxes;
    }

    private void importScheme(CompoundTag nbt) {
        pushUndoState();
        Set<String> oldIds = new HashSet<>(graph.getNodes().keySet());
        graph.mergeNBT(nbt);

        List<String> newImportedIds = new ArrayList<>();
        for (String id : graph.getNodes().keySet()) {
            if (!oldIds.contains(id)) {
                newImportedIds.add(id);
            }
        }

        double maxX = 0;
        double maxY = 0;
        for (String id : newImportedIds) {
            AlgoNode node = graph.getNodes().get(id);
            if (node != null) {
                if (node.getX() > maxX) maxX = node.getX();
                if (node.getY() > maxY) maxY = node.getY();
            }
        }
        if (maxX < 2000 && maxY < 1500) {
            for (String id : newImportedIds) {
                AlgoNode node = graph.getNodes().get(id);
                if (node != null) {
                    node.setPos(node.getX() + 2560, node.getY() + 1600);
                }
            }
        }
        if (!newImportedIds.isEmpty()) {
            com.radiologistics.create.node.CanvasPlacement.Box wanted = com.radiologistics.create.node.CanvasPlacement.bounds(canvasBoxes(newImportedIds));
            com.radiologistics.create.node.CanvasPlacement.Box placed = com.radiologistics.create.node.CanvasPlacement.place(wanted, canvasBoxes(oldIds));
            for (String id : newImportedIds) {
                AlgoNode node = graph.getNodes().get(id);
                node.setPos(node.getX() + placed.x() - wanted.x(), node.getY() + placed.y() - wanted.y());
            }
            panX = 20.0 - placed.x() * zoom;
            panY = 20.0 - placed.y() * zoom;
            clampPan();
        }

        nodeOrder.addAll(newImportedIds);
        selectedNode = null;
        selectedLink = null;
        selectedVar = null;
        selectedNodeIds.clear();
    }

    private void updateSchemeScrollFromMouse(double my, int sbY, int sbH, int maxVisible) {
        double relativeY = my - sbY;
        double viewRatio = (double) maxVisible / availableSchemes.size();
        int thumbH = (int) (sbH * viewRatio);
        double scrollPercent = (relativeY - thumbH / 2.0) / (sbH - thumbH);
        scrollPercent = Math.max(0.0, Math.min(1.0, scrollPercent));
        schemeScrollOffset = Math.max(0.0, scrollPercent * (availableSchemes.size() - maxVisible));
    }

    private List<String> splitComment(String text, int maxWidth) {
        if (text == null || text.isEmpty()) return List.of("");
        List<String> lines = new ArrayList<>();
        String[] words = text.split(" ", -1);
        StringBuilder currentLine = new StringBuilder();
        for (String word : words) {
            if (word.contains("\n") || word.contains("|")) {
                String[] parts = word.split("\n|\\|", -1);
                for (int i = 0; i < parts.length; i++) {
                    if (i > 0) {
                        lines.add(currentLine.toString());
                        currentLine = new StringBuilder();
                    }
                    appendWord(currentLine, parts[i], maxWidth, lines);
                }
            } else {
                appendWord(currentLine, word, maxWidth, lines);
            }
        }
        if (currentLine.length() > 0) {
            lines.add(currentLine.toString());
        }
        return lines;
    }

    private void appendWord(StringBuilder currentLine, String word, int maxWidth, List<String> lines) {
        String testString = currentLine.length() == 0 ? word : currentLine + " " + word;
        if (this.font.width(testString) <= maxWidth) {
            if (currentLine.length() > 0) currentLine.append(" ");
            currentLine.append(word);
        } else {
            if (currentLine.length() > 0) {
                lines.add(currentLine.toString());
                currentLine.setLength(0);
            }
            if (this.font.width(word) > maxWidth) {
                StringBuilder temp = new StringBuilder();
                for (int i = 0; i < word.length(); i++) {
                    char c = word.charAt(i);
                    if (this.font.width(temp.toString() + c) <= maxWidth) {
                        temp.append(c);
                    } else {
                        lines.add(temp.toString());
                        temp = new StringBuilder();
                        temp.append(c);
                    }
                }
                if (temp.length() > 0) {
                    currentLine.append(temp);
                }
            } else {
                currentLine.append(word);
            }
        }
    }

    private String labelText(AlgoNode node) {
        if (node instanceof com.radiologistics.create.node.nodes.CommentNode) return null;
        if (node.getId().equals(inlineNodeId) && inlineActive && "label".equals(inlineField)) {
            return inlineBox.getValue() + "_";
        }
        String label = node.getLabel();
        return label == null || label.isBlank() ? null : label;
    }

    private List<String> captionLines(AlgoNode node) {
        String caption = labelText(node);
        if (caption == null) return List.of();
        return captionCache.computeIfAbsent(caption, text -> {
            int maxW = (int) ((NODE_W - 20) / CAPTION_SCALE);
            List<String> lines = new ArrayList<>();
            String line = "";
            for (String word : text.split(" ")) {
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (line.isEmpty() || this.font.width(candidate) <= maxW) {
                    line = candidate;
                } else {
                    lines.add(line);
                    line = word;
                }
            }
            lines.add(line);
            if (lines.size() > CAPTION_MAX_LINES) {
                String rest = String.join(" ", lines.subList(CAPTION_MAX_LINES - 1, lines.size()));
                lines = new ArrayList<>(lines.subList(0, CAPTION_MAX_LINES - 1));
                lines.add(rest);
            }
            lines.replaceAll(l -> elide(l, maxW));
            return lines;
        });
    }

    private int headerH(AlgoNode node) {
        int lines = captionLines(node).size();
        return lines == 0 ? HDR_H : HDR_H + lines * LABEL_LINE_H + 1;
    }

    private int nodeHeight(AlgoNode node) {
        int nhH = headerH(node);
        if (node instanceof com.radiologistics.create.node.nodes.CommentNode cn) {
            String fullText = (cn.getId().equals(inlineNodeId) && inlineActive && "comment".equals(inlineField))
                ? inlineBox.getValue() + "_" : cn.getComment();
            List<String> lines = splitComment(fullText, NODE_W - 16);
            return nhH + lines.size() * 10 + 13;
        } else if (node instanceof com.radiologistics.create.node.nodes.GizmosViewNode) {

            int maxP = Math.max(node.getInputPorts().size(), node.getOutputPorts().size());
            return nhH + 4 + maxP * ROW_H + 84;
        } else {
            List<String> ins  = node.getInputPorts();
            List<String> outs = node.getOutputPorts();
            int maxP  = Math.max(ins.size(), outs.size());
            int prCnt = propRowCount(node);

            if (node instanceof TextNode tn && expandedTextNodes.contains(node.getId())) {
                boolean editing = node.getId().equals(inlineNodeId) && inlineActive;
                String val = editing && "text".equals(inlineField) ? inlineBox.getValue() + "_" : tn.getText();
                List<String> lines = splitComment("\"" + val + "\"", NODE_W - 16);
                int multilineH = lines.size() * 10 + 6;
                return nhH + 4 + maxP * ROW_H + multilineH + 6;
            } else if (node instanceof TextViewerNode tvn && expandedTextNodes.contains(node.getId())) {
                String val = tvn.hasValue() ? tvn.getLastValue() : "—";
                List<String> lines = splitComment(val, NODE_W - 16);
                int multilineH = lines.size() * 10 + 6;
                return nhH + 4 + maxP * ROW_H + multilineH + 6;
            }

            return nhH + 4 + maxP * ROW_H + (prCnt > 0 ? (prCnt * PROP_H + 2) : 0) + 6;
        }
    }

    public static class PonderNode {
        public String type;
        public String id;
        public String valueLabel;
        public int x, y;
        public boolean active = false;
        public float alpha = 1.0f;
        public List<String> inputs = new ArrayList<>();
        public List<String> outputs = new ArrayList<>();

        public PonderNode(String type, String id, String valueLabel, int x, int y) {
            this.type = type;
            this.id = id;
            this.valueLabel = valueLabel;
            this.x = x;
            this.y = y;
            AlgoNode dummy = AlgoNode.createNode(type, id, 0, 0);
            if (dummy != null) {
                this.inputs.addAll(dummy.getInputPorts());
                this.outputs.addAll(dummy.getOutputPorts());
            }
        }
    }

    public static class PonderWire {
        public String fromNode, fromPort;
        public String toNode, toPort;
        public boolean pulse = false;
        public int color;

        public PonderWire(String fromNode, String fromPort, String toNode, String toPort, int color, boolean pulse) {
            this.fromNode = fromNode;
            this.fromPort = fromPort;
            this.toNode = toNode;
            this.toPort = toPort;
            this.color = color;
            this.pulse = pulse;
        }
    }

    public static class PonderBubble {
        public String text;
        public int targetX = -1, targetY = -1;
        public String targetNodeId = null;
        public String targetPort = null;
        public boolean isOutputPort = false;
        public double startPct, endPct;

        public PonderBubble(String text, int targetX, int targetY, double startPct, double endPct) {
            this.text = text;
            this.targetX = targetX;
            this.targetY = targetY;
            this.startPct = startPct;
            this.endPct = endPct;
        }

        public PonderBubble(String text, String targetNodeId, double startPct, double endPct) {
            this.text = text;
            this.targetNodeId = targetNodeId;
            this.startPct = startPct;
            this.endPct = endPct;
        }

        public PonderBubble(String text, String targetNodeId, String targetPort, boolean isOutputPort, double startPct, double endPct) {
            this.text = text;
            this.targetNodeId = targetNodeId;
            this.targetPort = targetPort;
            this.isOutputPort = isOutputPort;
            this.startPct = startPct;
            this.endPct = endPct;
        }
    }

    public static class PonderChapter {
        public String title;
        public String description;
        public List<PonderNode> nodes = new ArrayList<>();
        public List<PonderWire> wires = new ArrayList<>();
        public List<PonderBubble> bubbles = new ArrayList<>();

        public PonderChapter(String title, String description) {
            this.title = title;
            this.description = description;
        }
    }

    private void initPonderChapters(String type, AlgoNode openNode) {
        currentPonderChapters.clear();

        String lang = null;
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc != null && mc.getLanguageManager() != null) {
                lang = mc.getLanguageManager().getSelected();
            }
        } catch (Throwable ignored) {}

        AlgoNode dummy = AlgoNode.createNode(type, "main", 0, 0);
        if (dummy == null) return;

        if (openNode != null) {
            if (dummy instanceof com.radiologistics.create.node.nodes.TextNode tn && openNode instanceof com.radiologistics.create.node.nodes.TextNode otn) {
                tn.setText(otn.getText());
            } else if (dummy instanceof com.radiologistics.create.node.nodes.NumberNode nn && openNode instanceof com.radiologistics.create.node.nodes.NumberNode onn) {
                nn.setValue(onn.getValue());
            } else if (dummy instanceof com.radiologistics.create.node.nodes.BoolNode bn && openNode instanceof com.radiologistics.create.node.nodes.BoolNode obn) {
                bn.setValue(obn.getValue());
            } else if (dummy instanceof com.radiologistics.create.node.nodes.VariableNode vn && openNode instanceof com.radiologistics.create.node.nodes.VariableNode ovn) {
                vn.setVariableName(ovn.getVariableName());
            } else if (dummy instanceof com.radiologistics.create.node.nodes.SetVariableNode svn && openNode instanceof com.radiologistics.create.node.nodes.SetVariableNode osvn) {
                svn.setVariableName(osvn.getVariableName());
            } else if (dummy instanceof com.radiologistics.create.node.nodes.GetListNode gl && openNode instanceof com.radiologistics.create.node.nodes.GetListNode ogl) {
                gl.setVariableName(ogl.getVariableName());
            } else if (dummy instanceof com.radiologistics.create.node.nodes.SetListNode sl && openNode instanceof com.radiologistics.create.node.nodes.SetListNode osl) {
                sl.setVariableName(osl.getVariableName());
            } else if (dummy instanceof com.radiologistics.create.node.nodes.CustomNode cn && openNode instanceof com.radiologistics.create.node.nodes.CustomNode ocn) {
                cn.setSchema(new ArrayList<>(ocn.getInputsList()), new ArrayList<>(ocn.getOutputsList()), ocn.getCodeScript());
            }
        } else {
            if (dummy instanceof com.radiologistics.create.node.nodes.TextNode tn) tn.setText("Hello");
            else if (dummy instanceof com.radiologistics.create.node.nodes.NumberNode nn) nn.setValue(5.0);
            else if (dummy instanceof com.radiologistics.create.node.nodes.BoolNode bn) bn.setValue(false);
            else if (dummy instanceof com.radiologistics.create.node.nodes.VariableNode vn) vn.setVariableName("speed");
            else if (dummy instanceof com.radiologistics.create.node.nodes.SetVariableNode svn) svn.setVariableName("speed");
            else if (dummy instanceof com.radiologistics.create.node.nodes.GetListNode gl) gl.setVariableName("mylist");
            else if (dummy instanceof com.radiologistics.create.node.nodes.SetListNode sl) sl.setVariableName("mylist");
            else if (dummy instanceof com.radiologistics.create.node.nodes.CustomNode cn) cn.setSchema(List.of("x", "y"), List.of("sum", "diff"), "double temp = x * y;\nsum = temp;\ndiff = x - y;");
        }

        int nh = nodeHeight(dummy);
        int mainX = 185;
        int mainY = 95 - nh/2;

        List<String> ins = dummy.getInputPorts();
        List<String> outs = dummy.getOutputPorts();

        String ch1Title = tr("radiologistics.gui.ponder.chapter_1", "Огляд", "Обзор", "Overview");
        String ch2Title = tr("radiologistics.gui.ponder.chapter_2", "Підключення", "Подключение", "Connections");
        String ch3Title = tr("radiologistics.gui.ponder.chapter_3", "Робота блоку", "Работа блока", "Node Operation");
        String ch4Title = tr("radiologistics.gui.ponder.chapter_4", "Застосування", "Применение", "Applications");

        PonderChapter ch1 = new PonderChapter(ch1Title, "");
        PonderChapter ch2 = new PonderChapter(ch2Title, "");
        PonderChapter ch3 = new PonderChapter(ch3Title, "");
        PonderChapter ch4 = new PonderChapter(ch4Title, "");

        PonderNode mNode = new PonderNode(type, "main", getValLabel(dummy), mainX, mainY);
        ch1.nodes.add(mNode);

        int inSpacing = ins.size() > 3 ? 42 : 44;
        for (int i = 0; i < ins.size(); i++) {
            String portName = ins.get(i);
            int py = 95 - (ins.size() * inSpacing)/2 + i * inSpacing + 10;
            String inType = getInputNodeType(dummy, portName);
            PonderNode inNode = new PonderNode(inType, "in_" + i, getValLabelForType(inType, true), 12, py);
            ch1.nodes.add(inNode);
            ch1.wires.add(new PonderWire("in_" + i, "value", "main", portName, getPortColor(dummy, portName, false), true));
        }

        int outSpacing = outs.size() > 3 ? 42 : 44;
        for (int j = 0; j < outs.size(); j++) {
            String portName = outs.get(j);
            int py = 95 - (outs.size() * outSpacing)/2 + j * outSpacing + 10;
            String outType = getOutputNodeType(dummy, portName);
            PonderNode outNode = new PonderNode(outType, "out_" + j, getValLabelForType(outType, false), 358, py);
            ch1.nodes.add(outNode);
            ch1.wires.add(new PonderWire("main", portName, "out_" + j, "value", getPortColor(dummy, portName, true), true));
        }

        com.radiologistics.create.node.NodePonderDocs.PonderDoc pDoc =
            com.radiologistics.create.node.NodePonderDocs.getDoc(type, lang);

        ch1.bubbles.add(new PonderBubble(pDoc.overview(), "main", 0.0, 0.25));

        if (!ins.isEmpty()) {
            ch1.bubbles.add(new PonderBubble(pDoc.connections(), "main", ins.get(0), false, 0.25, 0.50));
        } else if (!outs.isEmpty()) {
            ch1.bubbles.add(new PonderBubble(pDoc.connections(), "main", outs.get(0), true, 0.25, 0.50));
        } else {
            ch1.bubbles.add(new PonderBubble(pDoc.connections(), "main", 0.25, 0.50));
        }

        ch1.bubbles.add(new PonderBubble(pDoc.action(), "main", 0.50, 0.75));

        ch1.bubbles.add(new PonderBubble(pDoc.application(), "main", 0.75, 1.00));

        currentPonderChapters.add(ch1);
        currentPonderChapters.add(ch2);
        currentPonderChapters.add(ch3);
        currentPonderChapters.add(ch4);
    }

    private String getValLabel(AlgoNode node) {
        if (node instanceof com.radiologistics.create.node.nodes.TextNode tn) return "\"" + tn.getText() + "\"";
        if (node instanceof com.radiologistics.create.node.nodes.NumberNode nn) return nn.getValueString();
        if (node instanceof com.radiologistics.create.node.nodes.BoolNode bn) return bn.getValue() ? "TRUE" : "FALSE";
        if (node instanceof com.radiologistics.create.node.nodes.VariableNode vn) return vn.getVariableName();
        if (node instanceof com.radiologistics.create.node.nodes.SetVariableNode svn) return svn.getVariableName();
        return "";
    }

    private String getValLabelForType(String type, boolean isSource) {
        if (type.equals("number")) return isSource ? "5.0" : "0.0";
        if (type.equals("bool")) return isSource ? "TRUE" : "FALSE";
        if (type.equals("text")) return "\"A\"";
        return "";
    }

    private String getInputNodeType(AlgoNode main, String portName) {
        int color = getPortColor(main, portName, false);
        if (color == 0xFFCC8822) return "bool";
        if (color == 0xFF4CAF50) return "text";
        if (color == 0xFFE91E63) return "color_rgb";
        if (color == 0xFF9C27B0) return "shape";
        if (color == 0xFF00FFFF) return "gizmos_2d";
        return "number";
    }

    private String getOutputNodeType(AlgoNode main, String portName) {
        int color = getPortColor(main, portName, true);
        if (color == 0xFFCC8822) return "bool_viewer";
        if (color == 0xFF4CAF50) return "text_viewer";
        if (color == 0xFF00FFFF) return "screen";
        return "number_viewer";
    }

    private void animateChapterNodes(PonderChapter masterChapter, float t) {
        PonderNode main = null;
        for (PonderNode pn : masterChapter.nodes) {
            if (pn.id.equals("main")) {
                main = pn;
                break;
            }
        }
        if (main == null) return;

        main.active = false;
        for (PonderNode pn : masterChapter.nodes) {
            if (pn.id.startsWith("out_")) pn.active = false;
        }

        AlgoNode mainAlgoNode = AlgoNode.createNode(main.type, "main", 0, 0);
        if (mainAlgoNode != null && ponderOpenNode != null) {
            if (mainAlgoNode instanceof com.radiologistics.create.node.nodes.TextNode tn && ponderOpenNode instanceof com.radiologistics.create.node.nodes.TextNode otn) {
                tn.setText(otn.getText());
            } else if (mainAlgoNode instanceof com.radiologistics.create.node.nodes.NumberNode nn && ponderOpenNode instanceof com.radiologistics.create.node.nodes.NumberNode onn) {
                nn.setValue(onn.getValue());
            } else if (mainAlgoNode instanceof com.radiologistics.create.node.nodes.BoolNode bn && ponderOpenNode instanceof com.radiologistics.create.node.nodes.BoolNode obn) {
                bn.setValue(obn.getValue());
            } else if (mainAlgoNode instanceof com.radiologistics.create.node.nodes.VariableNode vn && ponderOpenNode instanceof com.radiologistics.create.node.nodes.VariableNode ovn) {
                vn.setVariableName(ovn.getVariableName());
            } else if (mainAlgoNode instanceof com.radiologistics.create.node.nodes.SetVariableNode svn && ponderOpenNode instanceof com.radiologistics.create.node.nodes.SetVariableNode osvn) {
                svn.setVariableName(osvn.getVariableName());
            }
        } else if (mainAlgoNode != null) {
            if (mainAlgoNode instanceof com.radiologistics.create.node.nodes.TextNode tn) tn.setText("Hello");
            else if (mainAlgoNode instanceof com.radiologistics.create.node.nodes.NumberNode nn) nn.setValue(5.0);
            else if (mainAlgoNode instanceof com.radiologistics.create.node.nodes.BoolNode bn) bn.setValue(false);
            else if (mainAlgoNode instanceof com.radiologistics.create.node.nodes.VariableNode vn) vn.setVariableName("speed");
            else if (mainAlgoNode instanceof com.radiologistics.create.node.nodes.SetVariableNode svn) svn.setVariableName("speed");
        }

        if (t < 0.25f) {
            for (PonderNode pn : masterChapter.nodes) {
                if (pn.id.startsWith("in_")) {
                    pn.valueLabel = getValLabelForType(pn.type, true);
                }
                if (pn.id.startsWith("out_")) {
                    pn.valueLabel = getValLabelForType(pn.type, false);
                }
            }
        } else if (t >= 0.25f && t < 0.50f) {
            for (PonderNode pn : masterChapter.nodes) {
                if (pn.id.startsWith("in_")) {
                    pn.valueLabel = getValLabelForType(pn.type, true);
                }
                if (pn.id.startsWith("out_")) {
                    pn.valueLabel = getValLabelForType(pn.type, false);
                }
            }
        } else if (t >= 0.50f && t < 0.75f) {
            float t_local = (t - 0.50f) / 0.25f;
            if (t_local < 0.35f) {
                for (PonderNode pn : masterChapter.nodes) {
                    if (pn.id.startsWith("in_")) {
                        pn.valueLabel = getValLabelForType(pn.type, true);
                    }
                    if (pn.id.startsWith("out_")) {
                        pn.valueLabel = getValLabelForType(pn.type, false);
                    }
                }
            } else if (t_local >= 0.35f && t_local < 0.7f) {
                main.active = true;
                for (PonderNode pn : masterChapter.nodes) {
                    if (pn.id.startsWith("in_")) {
                        if (pn.id.equals("in_0")) {
                            if (pn.type.equals("number")) pn.valueLabel = "8.0";
                            else if (pn.type.equals("bool")) pn.valueLabel = "FALSE";
                            else if (pn.type.equals("text")) pn.valueLabel = "\"B\"";
                        } else {
                            pn.valueLabel = getValLabelForType(pn.type, true);
                        }
                    }
                    if (pn.id.startsWith("out_")) {
                        pn.valueLabel = getValLabelForType(pn.type, false);
                    }
                }
            } else {
                for (PonderNode pn : masterChapter.nodes) {
                    if (pn.id.startsWith("in_")) {
                        if (pn.id.equals("in_0")) {
                            if (pn.type.equals("number")) pn.valueLabel = "8.0";
                            else if (pn.type.equals("bool")) pn.valueLabel = "FALSE";
                            else if (pn.type.equals("text")) pn.valueLabel = "\"B\"";
                        } else {
                            pn.valueLabel = getValLabelForType(pn.type, true);
                        }
                    }
                }
                Map<String, Object> inputValues = new HashMap<>();
                if (mainAlgoNode != null) {
                    List<String> ins = mainAlgoNode.getInputPorts();
                    for (int i = 0; i < ins.size(); i++) {
                        String portName = ins.get(i);
                        PonderNode inNode = null;
                        for (PonderNode pn : masterChapter.nodes) {
                            if (pn.id.equals("in_" + i)) {
                                inNode = pn;
                                break;
                            }
                        }
                        if (inNode != null) {
                            Object val = parseValueLabel(inNode.valueLabel);
                            if (val != null) inputValues.put(portName, val);
                        }
                    }
                }
                for (PonderNode pn : masterChapter.nodes) {
                    if (pn.id.startsWith("out_")) {
                        pn.active = true;
                        if (mainAlgoNode != null) {
                            try {
                                int outIdx = Integer.parseInt(pn.id.substring(4));
                                List<String> outs = mainAlgoNode.getOutputPorts();
                                if (outIdx >= 0 && outIdx < outs.size()) {
                                    String outPort = outs.get(outIdx);
                                    Object res = mainAlgoNode.evaluate(outPort, inputValues, null);
                                    pn.valueLabel = valueToString(res);
                                }
                            } catch (Exception e) {
                                if (pn.type.equals("number_viewer")) pn.valueLabel = "8.0";
                                else if (pn.type.equals("bool_viewer")) pn.valueLabel = "TRUE";
                                else if (pn.type.equals("text_viewer")) pn.valueLabel = "\"B\"";
                            }
                        } else {
                            if (pn.type.equals("number_viewer")) pn.valueLabel = "8.0";
                            else if (pn.type.equals("bool_viewer")) pn.valueLabel = "TRUE";
                            else if (pn.type.equals("text_viewer")) pn.valueLabel = "\"B\"";
                        }
                    }
                }
            }
        } else {

            main.active = false;
            for (PonderNode pn : masterChapter.nodes) {
                if (pn.id.startsWith("in_")) {
                    if (pn.id.equals("in_0")) {
                        if (pn.type.equals("number")) pn.valueLabel = "8.0";
                        else if (pn.type.equals("bool")) pn.valueLabel = "FALSE";
                        else if (pn.type.equals("text")) pn.valueLabel = "\"B\"";
                    } else {
                        pn.valueLabel = getValLabelForType(pn.type, true);
                    }
                }
            }
            Map<String, Object> inputValues = new HashMap<>();
            if (mainAlgoNode != null) {
                List<String> ins = mainAlgoNode.getInputPorts();
                for (int i = 0; i < ins.size(); i++) {
                    String portName = ins.get(i);
                    PonderNode inNode = null;
                    for (PonderNode pn : masterChapter.nodes) {
                        if (pn.id.equals("in_" + i)) {
                            inNode = pn;
                            break;
                        }
                    }
                    if (inNode != null) {
                        Object val = parseValueLabel(inNode.valueLabel);
                        if (val != null) inputValues.put(portName, val);
                    }
                }
            }
            for (PonderNode pn : masterChapter.nodes) {
                if (pn.id.startsWith("out_")) {
                    pn.active = false;
                    if (mainAlgoNode != null) {
                        try {
                            int outIdx = Integer.parseInt(pn.id.substring(4));
                            List<String> outs = mainAlgoNode.getOutputPorts();
                            if (outIdx >= 0 && outIdx < outs.size()) {
                                String outPort = outs.get(outIdx);
                                Object res = mainAlgoNode.evaluate(outPort, inputValues, null);
                                pn.valueLabel = valueToString(res);
                            }
                        } catch (Exception e) {
                            if (pn.type.equals("number_viewer")) pn.valueLabel = "8.0";
                            else if (pn.type.equals("bool_viewer")) pn.valueLabel = "TRUE";
                            else if (pn.type.equals("text_viewer")) pn.valueLabel = "\"B\"";
                        }
                    } else {
                        if (pn.type.equals("number_viewer")) pn.valueLabel = "8.0";
                        else if (pn.type.equals("bool_viewer")) pn.valueLabel = "TRUE";
                        else if (pn.type.equals("text_viewer")) pn.valueLabel = "\"B\"";
                    }
                }
            }
        }
    }

    private Object parseValueLabel(String label) {
        if (label == null || label.isEmpty()) return null;
        if (label.startsWith("\"") && label.endsWith("\"") && label.length() >= 2) {
            return label.substring(1, label.length() - 1);
        }
        if ("TRUE".equalsIgnoreCase(label)) return Boolean.TRUE;
        if ("FALSE".equalsIgnoreCase(label)) return Boolean.FALSE;
        try {
            return Double.parseDouble(label);
        } catch (NumberFormatException e) {
            return label;
        }
    }

    private String valueToString(Object val) {
        if (val == null) return "";
        if (val instanceof Boolean b) return b ? "TRUE" : "FALSE";
        if (val instanceof Number num) {
            double d = num.doubleValue();
            if (d == (long) d) {
                return String.valueOf((long) d);
            }
            return String.valueOf(d);
        }
        if (val instanceof String s) {
            return "\"" + s + "\"";
        }
        return String.valueOf(val);
    }

    private void renderPonderNode(GuiGraphics g, PonderNode pn, float parentAlpha, float zLevel) {
        if (pn.alpha <= 0.0f) return;
        AlgoNode dummy = AlgoNode.createNode(pn.type, pn.id, pn.x, pn.y);
        if (dummy == null) return;

        if (dummy instanceof com.radiologistics.create.node.nodes.TextNode tn) {
            String label = pn.valueLabel;
            if (label.startsWith("\"") && label.endsWith("\"") && label.length() >= 2) {
                label = label.substring(1, label.length() - 1);
            }
            tn.setText(label);
        } else if (dummy instanceof com.radiologistics.create.node.nodes.NumberNode nn) {
            try {
                nn.setValue(Double.parseDouble(pn.valueLabel));
            } catch (Exception e) {}
        } else if (dummy instanceof com.radiologistics.create.node.nodes.BoolNode bn) {
            bn.setValue("TRUE".equalsIgnoreCase(pn.valueLabel));
        } else if (dummy instanceof com.radiologistics.create.node.nodes.VariableNode vn) {
            vn.setVariableName(pn.valueLabel);
        } else if (dummy instanceof com.radiologistics.create.node.nodes.SetVariableNode svn) {
            svn.setVariableName(pn.valueLabel);
        } else if (dummy instanceof com.radiologistics.create.node.nodes.BoolViewerNode bvn) {
            String label = pn.valueLabel;
            if (label != null && !label.isEmpty()) {
                bvn.evaluate("value", Map.of("value", "TRUE".equalsIgnoreCase(label)), null);
            }
        } else if (dummy instanceof com.radiologistics.create.node.nodes.NumberViewerNode nvn) {
            String label = pn.valueLabel;
            if (label != null && !label.isEmpty()) {
                nvn.evaluate("value", Map.of("value", label), null);
            }
        } else if (dummy instanceof com.radiologistics.create.node.nodes.TextViewerNode tvn) {
            String label = pn.valueLabel;
            if (label != null && !label.isEmpty()) {
                if (label.startsWith("\"") && label.endsWith("\"") && label.length() >= 2) {
                    label = label.substring(1, label.length() - 1);
                }
                tvn.evaluate("value", Map.of("value", label), null);
            }
        }

        renderingPonderScene = true;

        boolean oldSelected = selectedNodeIds.contains(dummy.getId());
        if (pn.active) {
            selectedNodeIds.add(dummy.getId());
        }

        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        renderNode(g, dummy, zLevel);

        float effectiveAlpha = pn.alpha * parentAlpha;
        if (effectiveAlpha < 0.99f) {
            g.flush();
            int fadeAlpha = (int)((1.0f - effectiveAlpha) * 208);
            if (fadeAlpha > 0) {
                int nh2 = nodeHeight(dummy);

                g.pose().pushPose();
                g.pose().translate(pn.x, pn.y, zLevel + 0.5f);
                g.fill(0, 0, NODE_W, nh2, (fadeAlpha << 24) | 0x101114);
                g.flush();
                g.pose().popPose();
            }
        }

        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        if (pn.active && !oldSelected) {
            selectedNodeIds.remove(dummy.getId());
        }

        renderingPonderScene = false;
    }

    private void renderPonderWires(GuiGraphics g, PonderChapter masterChapter, float t, float t_local, double growPct, float alpha, float zLevel) {
        currentPonderWires = masterChapter.wires;
        renderingPonderScene = true;

        g.pose().pushPose();
        g.pose().translate(0, 0, zLevel);

        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha);

        for (PonderWire w : masterChapter.wires) {
            PonderNode from = null, to = null;
            for (PonderNode pn : masterChapter.nodes) {
                if (pn.id.equals(w.fromNode)) from = pn;
                if (pn.id.equals(w.toNode)) to = pn;
            }
            if (from == null || to == null) continue;

            AlgoNode dummyFrom = AlgoNode.createNode(from.type, from.id, from.x, from.y);
            AlgoNode dummyTo = AlgoNode.createNode(to.type, to.id, to.x, to.y);
            if (dummyFrom == null || dummyTo == null) continue;

            double[] start = portCanvasPos(dummyFrom, w.fromPort, true);
            double[] end = portCanvasPos(dummyTo, w.toPort, false);

            boolean isRs = w.color == 0xFFCCCCCC || dummyFrom instanceof com.radiologistics.create.node.nodes.SignalNode || dummyTo instanceof com.radiologistics.create.node.nodes.SignalNode;
            if (isRs) {
                drawCreatePipeGrow(g, start[0], start[1], end[0], end[1], false, growPct);
            } else {
                drawCreatePipeGrow(g, start[0], start[1], end[0], end[1], w.pulse, growPct);
            }

            if (w.pulse && (t >= 0.50f && t < 0.75f) && growPct >= 1.0) {
                drawWireParticle(g, start[0], start[1], end[0], end[1], t_local, w.color);
            }
        }

        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        g.pose().popPose();
        renderingPonderScene = false;
    }

    private void renderPonderOverlay(GuiGraphics g, int mx, int my) {
        if (currentPonderChapters.isEmpty()) return;
        PonderChapter masterChapter = currentPonderChapters.get(0);

        double elapsedFromOpen = System.currentTimeMillis() - ponderOpenTime;
        double bgAlphaPct = Math.min(1.0, elapsedFromOpen / 300.0);
        int bgAlpha = (int)(0xD0 * bgAlphaPct);
        g.fill(0, 0, this.width, this.height, (bgAlpha << 24) | 0x101114);

        float overlayAlpha = (float)bgAlphaPct;

        int pw = 500;
        int vh = 190;

        float scale = 1.0f;
        int minMargin = 20;
        if (this.width < pw + minMargin * 2) {
            scale = (float)(this.width - minMargin * 2) / pw;
        }
        int scaledPw = (int)(pw * scale);
        int scaledVh = (int)(vh * scale);
        int px = (this.width - scaledPw) / 2;
        int py = (this.height - (scaledVh + (int)(35 * scale))) / 2;
        if (py < 16) py = 16;

        int localMx = (int)((mx - px) / scale);
        int localMy = (int)((my - py) / scale);

        String headerTitle = net.minecraft.network.chat.Component.translatable("radiologistics.node_ponder." + ponderOpenType + ".title").getString();
        if (headerTitle.startsWith("radiologistics.")) headerTitle = nodeTitle(ponderOpenType);

        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, overlayAlpha);

        g.pose().pushPose();
        g.pose().translate(px, py, 0);
        g.pose().scale(scale, scale, 1.0f);

        g.drawString(this.font, tr("radiologistics.gui.ponder_prefix", "📖 Довідник: ", "📖 Справка: ", "📖 Ponder: ") + headerTitle, 2, -12, 0xFFFFD700);

        boolean hoverClose = localMx >= pw - 15 && localMx < pw && localMy >= -15 && localMy < 0;
        g.drawString(this.font, "✕", pw - 12, -12, hoverClose ? 0xFFFF5555 : 0xFFACAFB0);

        drawInsetPanel(g, 0, 0, pw, vh, THEME_ANDESITE);

        g.fill(1, 1, pw - 1, vh - 1, 0xFF111214);
        for (int gx = 15; gx < pw - 1; gx += 15) {
            g.fill(gx, 1, gx + 1, vh - 1, 0xFF1C1D20);
        }
        for (int gy = 15; gy < vh - 1; gy += 15) {
            g.fill(1, gy, pw - 1, gy + 1, 0xFF1C1D20);
        }

        float t = (float)(ponderTimelineElapsedTime / TOTAL_TIMELINE_DURATION_MS);
        t = Math.max(0.0f, Math.min(1.0f, t));
        double t_ms = ponderTimelineElapsedTime;

        AlgoNode mainDummy = AlgoNode.createNode(ponderOpenType, "main", 0, 0);
        int nh = mainDummy != null ? nodeHeight(mainDummy) : 40;
        int mainX = 185;
        int mainY = 95 - nh/2;

        int currentMainY = mainY;
        float mainAlpha = 1.0f;
        if (t_ms < 1000.0) {
            double progress = t_ms / 1000.0;
            double ease = 1.0 - Math.pow(1.0 - progress, 3);
            currentMainY = (int)(mainY + 40 * (1.0 - ease));
            mainAlpha = (float)progress;
        }

        int currentInX = 12;
        int currentOutX = 358;
        float sideAlpha = 1.0f;
        if (t_ms >= 6000.0 && t_ms < 7000.0) {
            double progress = (t_ms - 6000.0) / 1000.0;
            double ease = 1.0 - Math.pow(1.0 - progress, 3);
            currentInX = (int)(-140 + (12 - (-140)) * ease);
            currentOutX = (int)(510 + (358 - 510) * ease);
            sideAlpha = (float)progress;
        } else if (t_ms < 6000.0) {
            currentInX = -140;
            currentOutX = 510;
            sideAlpha = 0.0f;
        } else {
            currentInX = 12;
            currentOutX = 358;
            sideAlpha = 1.0f;
        }

        for (PonderNode pn : masterChapter.nodes) {
            if (pn.id.equals("main")) {
                pn.y = currentMainY;
                pn.alpha = mainAlpha;
            } else if (pn.id.startsWith("in_")) {
                pn.x = currentInX;
                pn.alpha = sideAlpha;
            } else if (pn.id.startsWith("out_")) {
                pn.x = currentOutX;
                pn.alpha = sideAlpha;
            }
        }

        double growPct = 1.0;
        if (t_ms < 6000.0) {
            growPct = 0.0;
        } else if (t_ms >= 6000.0 && t_ms < 12000.0) {
            if (t_ms < 7000.0) {
                growPct = 0.0;
            } else if (t_ms < 8500.0) {
                double linearPct = (t_ms - 7000.0) / 1500.0;
                growPct = 1.0 - Math.pow(1.0 - linearPct, 3);
            }
        }

        float t_local = 0.0f;
        if (t >= 0.50f && t < 0.75f) {
            t_local = (t - 0.50f) / 0.25f;
        } else if (t >= 0.75f) {
            t_local = 1.0f;
        }

        animateChapterNodes(masterChapter, t);

        com.mojang.blaze3d.systems.RenderSystem.disableDepthTest();
        g.enableScissor(px, py, px + (int)(pw * scale), py + (int)(vh * scale));
        g.flush();

        if (t_ms >= 6000.0) {
            renderPonderWires(g, masterChapter, t, t_local, growPct, overlayAlpha, 5.0f);
        }

        for (PonderNode pn : masterChapter.nodes) {
            if (pn.id.equals("main")) continue;
            if (t_ms < 6000.0) continue;
            renderPonderNode(g, pn, overlayAlpha, 10.0f);
        }
        for (PonderNode pn : masterChapter.nodes) {
            if (!pn.id.equals("main")) continue;
            renderPonderNode(g, pn, overlayAlpha, 20.0f);
        }

        class BubbleLayout {
            final PonderBubble bubble;
            int bx, by, bw, bh;
            BubbleLayout(PonderBubble bubble, int bx, int by, int bw, int bh) {
                this.bubble = bubble;
                this.bx = bx;
                this.by = by;
                this.bw = bw;
                this.bh = bh;
            }
        }

        List<BubbleLayout> activeLayouts = new ArrayList<>();
        for (PonderBubble b : masterChapter.bubbles) {
            if (t >= b.startPct && t <= b.endPct) {
                int tx = b.targetX;
                int ty = b.targetY;
                if (b.targetNodeId != null) {
                    PonderNode targetNode = null;
                    for (PonderNode pn : masterChapter.nodes) {
                        if (pn.id.equals(b.targetNodeId)) {
                            targetNode = pn;
                            break;
                        }
                    }
                    if (targetNode != null) {
                        AlgoNode dummy = AlgoNode.createNode(targetNode.type, targetNode.id, targetNode.x, targetNode.y);
                        int nhNode = dummy != null ? nodeHeight(dummy) : 40;
                        if (b.targetPort != null) {
                            double[] pp = portCanvasPos(dummy, b.targetPort, b.isOutputPort);
                            tx = (int)pp[0];
                            ty = (int)pp[1];
                        } else {
                            tx = targetNode.x + NODE_W / 2;
                            ty = targetNode.y + nhNode / 2;
                        }
                    }
                }
                if (tx == -1 || ty == -1) continue;

                int maxW = 125;
                List<String> lines = splitComment(b.text, maxW - 12);
                int bwVal = maxW;
                int bhVal = lines.size() * 10 + 10;

                int bxVal;
                if (tx > 250) {
                    bxVal = tx - bwVal - 50;
                } else {
                    bxVal = tx + 50;
                }
                int byVal = ty - bhVal / 2;

                bxVal = Math.max(10, Math.min(500 - bwVal - 10, bxVal));
                byVal = Math.max(10, Math.min(190 - bhVal - 10, byVal));

                activeLayouts.add(new BubbleLayout(b, bxVal, byVal, bwVal, bhVal));
            }
        }

        activeLayouts.sort(Comparator.comparingInt(l -> l.by));
        for (int i = 0; i < activeLayouts.size(); i++) {
            BubbleLayout current = activeLayouts.get(i);
            boolean hasOverlap;
            int attempts = 0;
            do {
                hasOverlap = false;
                for (int j = 0; j < i; j++) {
                    BubbleLayout other = activeLayouts.get(j);
                    boolean xOverlap = current.bx < other.bx + other.bw && current.bx + current.bw > other.bx;
                    boolean yOverlap = current.by < other.by + other.bh && current.by + current.bh > other.by;
                    if (xOverlap && yOverlap) {
                        current.by = other.by + other.bh + 4;
                        hasOverlap = true;
                    }
                }
                attempts++;
            } while (hasOverlap && attempts < 10);

            if (current.by + current.bh > 180) {
                current.by = 180 - current.bh;
                for (int j = i - 1; j >= 0; j--) {
                    BubbleLayout other = activeLayouts.get(j);
                    boolean xOverlap = current.bx < other.bx + other.bw && current.bx + current.bw > other.bx;
                    boolean yOverlap = current.by < other.by + other.bh && current.by + current.bh > other.by;
                    if (xOverlap && yOverlap) {
                        current.by = other.by - current.bh - 4;
                    }
                }
                if (current.by < 10) current.by = 10;
            }
        }

        for (BubbleLayout layout : activeLayouts) {
            renderPonderBubble(g, masterChapter, layout.bubble, layout.bx, layout.by, t, overlayAlpha);
        }

        g.flush();
        g.disableScissor();
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();

        int cy = vh + 6;

        int sx = 8;
        int sw = 484;
        g.fill(sx, cy + 4, sx + sw, cy + 6, 0xFF141312);

        g.fill(sx + sw/4 - 1, cy + 3, sx + sw/4 + 1, cy + 7, 0xFF5F5A57);
        g.fill(sx + sw/2 - 1, cy + 3, sx + sw/2 + 1, cy + 7, 0xFF5F5A57);
        g.fill(sx + 3*sw/4 - 1, cy + 3, sx + 3*sw/4 + 1, cy + 7, 0xFF5F5A57);

        int progressW = (int) (sw * t);
        g.fill(sx, cy + 4, sx + progressW, cy + 6, 0xFFC8963E);

        int kx = sx + progressW;
        g.fill(kx - 2, cy + 2, kx + 2, cy + 8, 0xFFFFD700);

        int cy2 = cy + 13;

        boolean hoverPlay = localMx >= 8 && localMx < 20 && localMy >= cy2 && localMy < cy2 + 12;
        String playIcon = ponderPaused ? "▶" : "‖";
        g.drawString(this.font, playIcon, 8, cy2 + 1, hoverPlay ? 0xFFFFFFFF : 0xFFACAFB0);

        boolean hoverRewind = localMx >= 24 && localMx < 36 && localMy >= cy2 && localMy < cy2 + 12;
        g.drawString(this.font, "⏪", 24, cy2 + 1, hoverRewind ? 0xFFFFFFFF : 0xFFACAFB0);

        int activeSec = Math.max(0, Math.min(3, (int)(t * 4)));
        PonderChapter currentSec = currentPonderChapters.get(activeSec);
        String chLabel = (activeSec + 1) + "/4: " + currentSec.title;
        int lblW = this.font.width(chLabel);

        int switcherW = lblW + 34;
        int switcherX = (pw - switcherW) / 2;

        boolean hoverPrev = localMx >= switcherX && localMx < switcherX + 12 && localMy >= cy2 && localMy < cy2 + 12;
        g.drawString(this.font, "◀", switcherX + 2, cy2 + 1, hoverPrev ? 0xFFFFFFFF : 0xFFACAFB0);

        g.drawString(this.font, chLabel, switcherX + 16, cy2 + 1, 0xFFE9C583);

        boolean hoverNext = localMx >= switcherX + 16 + lblW + 6 && localMx < switcherX + 16 + lblW + 18 && localMy >= cy2 && localMy < cy2 + 12;
        g.drawString(this.font, "▶", switcherX + 16 + lblW + 6, cy2 + 1, hoverNext ? 0xFFFFFFFF : 0xFFACAFB0);

        g.pose().popPose();
        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    private void drawWireParticle(GuiGraphics g, double x1, double y1, double x2, double y2, float t_local, int color) {
        boolean isInput = x2 > 100 && x2 < 260;
        float progress = 0.0f;
        boolean draw = false;

        if (isInput) {
            if (t_local <= 0.5f) {
                progress = t_local / 0.5f;
                draw = true;
            }
        } else {
            if (t_local >= 0.5f) {
                progress = (t_local - 0.5f) / 0.5f;
                draw = true;
            }
        }

        if (draw) {
            double dx = Math.abs(x2 - x1), co = Math.max(30, dx / 2);
            double cx1 = x1 + co, cy1 = y1, cx2 = x2 - co, cy2 = y2;

            double mt = 1.0 - progress;
            double px = mt*mt*mt*x1 + 3*mt*mt*progress*cx1 + 3*mt*progress*progress*cx2 + progress*progress*progress*x2;
            double py = mt*mt*mt*y1 + 3*mt*mt*progress*cy1 + 3*mt*progress*progress*cy2 + progress*progress*progress*y2;

            g.fill((int)px - 3, (int)py - 3, (int)px + 3, (int)py + 3, color);
            g.fill((int)px - 1, (int)py - 1, (int)px + 1, (int)py + 1, 0xFFFFFFFF);
        }
    }

    private void renderPonderBubble(GuiGraphics g, PonderChapter masterChapter, PonderBubble bubble, int bx, int by, float t, float parentAlpha) {
        int tx = bubble.targetX;
        int ty = bubble.targetY;

        if (bubble.targetNodeId != null) {
            PonderNode targetNode = null;
            for (PonderNode pn : masterChapter.nodes) {
                if (pn.id.equals(bubble.targetNodeId)) {
                    targetNode = pn;
                    break;
                }
            }
            if (targetNode != null) {
                AlgoNode dummy = AlgoNode.createNode(targetNode.type, targetNode.id, targetNode.x, targetNode.y);
                int nh = dummy != null ? nodeHeight(dummy) : 40;

                if (bubble.targetPort != null) {
                    double[] pp = portCanvasPos(dummy, bubble.targetPort, bubble.isOutputPort);
                    tx = (int)pp[0];
                    ty = (int)pp[1];
                } else {
                    tx = targetNode.x + NODE_W / 2;
                    ty = targetNode.y + nh / 2;
                }
            }
        }

        if (tx == -1 || ty == -1) return;

        int maxW = 125;
        List<String> lines = splitComment(bubble.text, maxW - 12);
        int bw = maxW;
        int bh = lines.size() * 10 + 10;

        double bubbleStartPct = bubble.startPct;
        double bubbleStartMs = bubbleStartPct * 24000.0;
        double elapsedBubble = (t * 24000.0) - bubbleStartMs;

        double bubbleEndMs = bubble.endPct * 24000.0;
        double remainingMs = bubbleEndMs - (t * 24000.0);

        double fadeInProgress = Math.min(1.0, elapsedBubble / 500.0);
        double fadeOutProgress = Math.min(1.0, remainingMs / 300.0);
        float alpha = (float) Math.max(0.0, Math.min(fadeInProgress, fadeOutProgress));

        if (alpha <= 0.0f) return;

        double slideProgress = Math.min(1.0, elapsedBubble / 500.0);
        double slideEase = 1.0 - Math.pow(1.0 - slideProgress, 3);

        int finalBx = bx;
        if (slideEase < 1.0) {
            if (tx > 250) {
                finalBx = (int)(bx - 20 * (1.0 - slideEase));
            } else {
                finalBx = (int)(bx + 20 * (1.0 - slideEase));
            }
        }

        int lx = (tx > 205) ? finalBx + bw : finalBx;

        g.pose().pushPose();
        g.pose().translate(0, 0, 30.0f);

        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, alpha * parentAlpha);

        g.fill(Math.min(lx, tx), ty, Math.max(lx, tx), ty + 1, 0x80C8963E);

        int bubbleCenterY = by + bh / 2;
        if (ty != bubbleCenterY) {
            g.fill(lx, Math.min(ty, bubbleCenterY), lx + 1, Math.max(ty, bubbleCenterY), 0x80C8963E);
        }

        g.fill(tx - 2, ty - 2, tx + 3, ty + 3, 0xFF141312);
        g.fill(tx - 1, ty - 1, tx + 2, ty + 2, 0xFFFFD700);
        g.fill(tx, ty, tx + 1, ty + 1, 0xFF110F0E);

        g.fill(finalBx, by, finalBx + bw, by + bh, 0xFF141312);
        g.fill(finalBx + 1, by + 1, finalBx + bw - 1, by + bh - 1, 0xFF2C2D2F);

        g.fill(finalBx + 1, by + 1, finalBx + bw - 1, by + 2, 0xFFFFD700);
        g.fill(finalBx + 1, by + 1, finalBx + 2, by + bh - 1, 0xFFFFD700);
        g.fill(finalBx + bw - 2, by + 2, finalBx + bw - 1, by + bh - 2, 0xFF8C5F1C);
        g.fill(finalBx + 1, by + bh - 2, finalBx + bw - 1, by + bh - 1, 0xFF8C5F1C);

        int textY = by + 5;
        for (String line : lines) {
            g.drawString(this.font, line, finalBx + 6, textY, 0xFFEEEEEE);
            textY += 10;
        }

        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        g.pose().popPose();
    }

    private void handlePonderClick(int mx, int my) {
        if (currentPonderChapters.isEmpty()) return;

        int pw = 500;
        int vh = 190;

        float scale = 1.0f;
        int minMargin = 20;
        if (this.width < pw + minMargin * 2) {
            scale = (float)(this.width - minMargin * 2) / pw;
        }
        int scaledPw = (int)(pw * scale);
        int scaledVh = (int)(vh * scale);
        int px = (this.width - scaledPw) / 2;
        int py = (this.height - (scaledVh + (int)(35 * scale))) / 2;
        if (py < 16) py = 16;

        int localMx = (int)((mx - px) / scale);
        int localMy = (int)((my - py) / scale);

        boolean inClose = localMx >= pw - 15 && localMx < pw && localMy >= -15 && localMy < 0;
        boolean inWindow = localMx >= 0 && localMx < pw && localMy >= 0 && localMy < vh + 35;

        if (inClose || !inWindow) {
            closePonder();
            return;
        }

        int cy = vh + 6;
        int cy2 = cy + 13;

        if (localMx >= 8 && localMx < 20 && localMy >= cy2 && localMy < cy2 + 12) {
            ponderPaused = !ponderPaused;
            if (!ponderPaused) {
                ponderLastUpdateNano = System.nanoTime();
            }
            return;
        }

        if (localMx >= 24 && localMx < 36 && localMy >= cy2 && localMy < cy2 + 12) {
            ponderTimelineElapsedTime = 0.0;
            return;
        }

        int sx = 8;
        int sw = 484;
        if (localMx >= sx && localMx < sx + sw && localMy >= cy + 1 && localMy < cy + 11) {
            isScrubberDragging = true;
            handlePonderDrag(mx, my);
            return;
        }

        float t = (float)(ponderTimelineElapsedTime / TOTAL_TIMELINE_DURATION_MS);
        int activeSec = Math.max(0, Math.min(3, (int)(t * 4)));
        PonderChapter currentSec = currentPonderChapters.get(activeSec);
        String chLabel = (activeSec + 1) + "/4: " + currentSec.title;
        int lblW = this.font.width(chLabel);
        int switcherW = lblW + 34;
        int switcherX = (pw - switcherW) / 2;

        if (localMx >= switcherX && localMx < switcherX + 12 && localMy >= cy2 && localMy < cy2 + 12) {
            double secStart = activeSec * 6000.0;
            if (ponderTimelineElapsedTime - secStart < 500.0) {
                activeSec = (activeSec - 1 + 4) % 4;
            }
            ponderTimelineElapsedTime = activeSec * 6000.0;
            ponderPaused = false;
            ponderLastUpdateNano = System.nanoTime();
            return;
        }

        if (localMx >= switcherX + 16 + lblW + 6 && localMx < switcherX + 16 + lblW + 18 && localMy >= cy2 && localMy < cy2 + 12) {
            activeSec = (activeSec + 1) % 4;
            ponderTimelineElapsedTime = activeSec * 6000.0;
            ponderPaused = false;
            ponderLastUpdateNano = System.nanoTime();
            return;
        }
    }

    private void handlePonderDrag(int mx, int my) {
        if (!isScrubberDragging || currentPonderChapters.isEmpty()) return;

        int pw = 500;
        int vh = 190;

        float scale = 1.0f;
        int minMargin = 20;
        if (this.width < pw + minMargin * 2) {
            scale = (float)(this.width - minMargin * 2) / pw;
        }
        int scaledPw = (int)(pw * scale);
        int scaledVh = (int)(vh * scale);
        int px = (this.width - scaledPw) / 2;
        int py = (this.height - (scaledVh + (int)(35 * scale))) / 2;
        if (py < 16) py = 16;

        int localMx = (int)((mx - px) / scale);

        int sx = 8;
        int sw = 484;

        double progress = (double)(localMx - sx) / sw;
        progress = Math.max(0.0, Math.min(1.0, progress));

        ponderTimelineElapsedTime = progress * TOTAL_TIMELINE_DURATION_MS;
        ponderPaused = true;
    }

    private void detectPonderHover(double mx, double my) {
        if (mx >= SIDEBAR_W) {
            double cmx = toCanvasX(mx);
            double cmy = toCanvasY(my);
            AlgoNode target = null;
            for (int i = nodeOrder.size() - 1; i >= 0; i--) {
                String nid = nodeOrder.get(i);
                AlgoNode n = graph.getNodes().get(nid);
                if (n == null) continue;
                int nh = nodeHeight(n);
                if (cmx >= n.getX() && cmx <= n.getX() + NODE_W
                 && cmy >= n.getY() && cmy <= n.getY() + nh) {
                    target = n;
                    break;
                }
            }
            if (target != null) {
                ponderHoveredNode = target;
                ponderHoldStart = System.currentTimeMillis();
                isPanning = false;
                dragging = null;
            }
        } else if (lastHoveredSidebarType != null) {
            ponderHoveredType = lastHoveredSidebarType;
            ponderHoldStart = System.currentTimeMillis();
            ponderHoveredCardY = lastHoveredSidebarY;
        }
    }

    private void closePonder() {
        ponderOpen = false;
        ponderOpenNode = null;
        ponderOpenType = null;
        wKeyDown = false;
        wKeyReleasedSinceLastClose = false;
        ponderHoveredNode = null;
        ponderHoveredType = null;
        ponderHoldStart = 0;
        ponderHoveredCardY = -1;
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
