package com.milo.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.milo.client.core.Category;
import com.milo.client.core.Config;
import com.milo.client.core.Module;
import com.milo.client.core.Modules;
import com.milo.client.core.Setting;
import com.milo.client.modules.Misc;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** ClickGUI: verschiebbare Kategorie-Panels, Suche, Einstellungsfenster rechts. */
public final class ClickGuiScreen extends Screen {
    private static final int W = 84, ROW = 15, SIDE = 200, GAP = 4;

    private static final class Panel {
        int x, y;
        boolean open = true, moved;
        Panel(int x, int y) { this.x = x; this.y = y; }
    }

    private static final Map<Category, Panel> PANELS = new EnumMap<>(Category.class);
    static {
        for (Category c : Category.values()) PANELS.put(c, new Panel(0, 0));
    }

    private final long opened = System.currentTimeMillis();
    private String search = "";
    private Module selected;
    private Panel dragging;
    private Setting.Num sliding;
    private boolean binding, draggingWindow;
    private int dragX, dragY;
    /** Fensterposition, -1 = zentriert. */
    private int winX = -1, winY = -1;
    private static final Map<Module, Float> HOVER = new HashMap<>();

    public ClickGuiScreen() {
        super(Component.literal("MILO CLIENT"));
    }

    @Override
    public boolean isPauseScreen() { return false; }

    /** Nicht verschobene Panels stehen mittig in einer Reihe (bei wenig Platz in zwei). */
    @Override
    protected void init() {
        int perRow = Math.max(1, Math.min(6, (width - GAP) / (W + GAP)));
        int left = (width - perRow * (W + GAP) + GAP) / 2;
        for (Category c : Category.values()) {
            Panel p = PANELS.get(c);
            if (p.moved) continue;
            p.x = left + c.ordinal() % perRow * (W + GAP);
            p.y = 30 + c.ordinal() / perRow * 100;
        }
    }

    @Override
    public void onClose() {
        Config.save("default");
        super.onClose();
    }

    private List<Module> visible(Category c) {
        String q = search.toLowerCase();
        return Modules.ALL.stream()
                .filter(m -> m.category == c && m.name.toLowerCase().contains(q))
                .toList();
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Einblend-Versatz: Panels gleiten von oben herein. */
    private int slide() {
        double speed = Misc.GUI.animationMs.value;
        double t = speed <= 0 ? 1 : Math.min(1, (System.currentTimeMillis() - opened) / speed);
        return (int) (-20 * Math.pow(1 - t, 3));
    }

    private static final String[] TABS = {"Module", "Design", "Config"};

    private int tabX(int i) { return width / 2 - 90 + i * 60; }

    private Module tabModule(int i) {
        return i == 1 ? Misc.GUI : i == 2 ? find("Config Manager") : null;
    }

    private static Module find(String name) {
        return Modules.ALL.stream().filter(m -> m.name.equals(name)).findFirst().orElse(null);
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int from = a >>> shift & 255, to = b >>> shift & 255;
            out |= (int) (from + (to - from) * t) << shift;
        }
        return out;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x90000000);
        g.text(font, "MILO CLIENT", 6, 8, Theme.accent(), true);
        for (int i = 0; i < TABS.length; i++) {
            boolean active = tabModule(i) == selected;
            g.fill(tabX(i), 4, tabX(i) + 60, 20, active ? Theme.header() : Theme.panel());
            if (active) g.fill(tabX(i), 19, tabX(i) + 60, 20, Theme.accent());
            g.text(font, TABS[i], tabX(i) + 30 - font.width(TABS[i]) / 2, 8, active ? Theme.TEXT : Theme.MUTED, false);
        }
        int sx = width - 116;
        g.fill(sx, height - 24, width - 6, height - 8, Theme.panel());
        g.outline(sx, height - 24, 110, 16, Theme.accent());
        g.text(font, search.isEmpty() ? "Suche ..." : search + "_", sx + 5, height - 20,
                search.isEmpty() ? Theme.MUTED : Theme.TEXT, false);

        Module hovered = null;
        int off = slide();
        for (Category c : Category.values()) {
            Panel p = PANELS.get(c);
            int y = p.y + off;
            g.fill(p.x, y, p.x + W, y + ROW, Theme.header());
            g.fill(p.x, y + ROW - 1, p.x + W, y + ROW, Theme.accent());
            g.text(font, c.title, p.x + W / 2 - font.width(c.title) / 2, y + 3, Theme.TEXT, true);
            g.text(font, p.open ? "-" : "+", p.x + W - 8, y + 3, Theme.MUTED, false);
            if (!p.open) continue;
            for (Module m : visible(c)) {
                y += ROW;
                boolean hover = inside(mouseX, mouseY, p.x, y, W, ROW)
                        && !(selected != null && inWindow(mouseX, mouseY));
                float h = HOVER.getOrDefault(m, 0f);
                h += ((hover ? 1f : 0f) - h) * (Misc.GUI.animationMs.value <= 0 ? 1f : 0.25f);
                HOVER.put(m, h);
                g.fill(p.x, y, p.x + W, y + ROW, m.isEnabled() ? Theme.header() : mix(Theme.panel(), Theme.hover(), h));
                if (m.isEnabled()) g.fill(p.x, y, p.x + 2, y + ROW, Theme.accent());
                label(g, m.name, p.x + W / 2 - Math.min(W - 6, font.width(m.name)) / 2, y + 4, W - 6,
                        m.isEnabled() ? Theme.TEXT : Theme.MUTED);
                if (hover) hovered = m;
            }
        }
        drawSettings(g);
        if (hovered != null) {
            int w = font.width(hovered.description) + 8;
            int tx = Math.max(0, Math.min(mouseX + 10, width - w)), ty = Math.min(mouseY + 10, height - 14);
            g.fill(tx, ty, tx + w, ty + 13, 0xF0100A0C);
            g.outline(tx, ty, w, 13, Theme.accent());
            g.text(font, hovered.description, tx + 4, ty + 3, Theme.TEXT, false);
        }
    }

    /** Text, bei Platzmangel abgeschnitten. */
    private void label(GuiGraphicsExtractor g, String text, int x, int y, int max, int color) {
        g.enableScissor(x, y - 1, x + max, y + 10);
        g.text(font, text, x, y, color, false);
        g.disableScissor();
    }

    private int windowHeight() { return (selected.settings.size() + 2) * ROW + 34; }

    private int windowX() {
        return Math.max(0, Math.min(width - SIDE, winX < 0 ? (width - SIDE) / 2 : winX));
    }

    private int windowY() {
        return Math.max(0, Math.min(height - windowHeight(), winY < 0 ? (height - windowHeight()) / 2 : winY));
    }

    private boolean inWindow(double mx, double my) {
        return inside(mx, my, windowX(), windowY(), SIDE, windowHeight());
    }

    private void drawSettings(GuiGraphicsExtractor g) {
        if (selected == null) return;
        int x = windowX(), y = windowY(), h = windowHeight();
        g.fill(x, y, x + SIDE, y + h, 0xF20E0B0D);
        g.fill(x, y, x + SIDE, y + 16, Theme.header());
        g.outline(x, y, SIDE, h, Theme.accent());
        g.text(font, selected.name, x + 6, y + 4, Theme.TEXT, true);
        g.text(font, "x", x + SIDE - 11, y + 4, Theme.TEXT, false);
        label(g, selected.description, x + 6, y + 20, SIDE - 12, Theme.MUTED);
        y += 32;
        row(g, x, y, "Aktiv", null);
        toggle(g, x, y, selected.isEnabled());
        y += ROW;
        row(g, x, y, "Taste", binding ? "..." : keyName(selected.key));
        for (Setting s : selected.settings) {
            y += ROW;
            if (s instanceof Setting.Num n) {
                int fill = (int) ((n.value - n.min) / (n.max - n.min) * (SIDE - 12));
                g.fill(x + 6, y + ROW - 3, x + SIDE - 6, y + ROW - 1, 0xFF33242A);
                g.fill(x + 6, y + ROW - 3, x + 6 + fill, y + ROW - 1, Theme.accent());
                g.fill(x + 5 + fill, y + ROW - 5, x + 8 + fill, y + ROW + 1, Theme.TEXT);
            }
            row(g, x, y, s.name, s instanceof Setting.Bool || s instanceof Setting.Action ? null : s.display());
            if (s instanceof Setting.Bool b) toggle(g, x, y, b.value);
            if (s instanceof Setting.Action) g.text(font, ">", x + SIDE - 12, y + 3, Theme.accent(), false);
        }
    }

    private void toggle(GuiGraphicsExtractor g, int x, int y, boolean on) {
        int sx = x + SIDE - 26;
        g.fill(sx, y + 3, sx + 20, y + 11, on ? Theme.accent() : 0xFF33242A);
        g.fill(sx + (on ? 12 : 0), y + 3, sx + (on ? 20 : 8), y + 11, Theme.TEXT);
    }

    private void row(GuiGraphicsExtractor g, int x, int y, String label, String value) {
        g.text(font, label, x + 6, y + 3, Theme.MUTED, false);
        if (value != null) g.text(font, value, x + SIDE - 6 - font.width(value), y + 3, Theme.TEXT, false);
    }

    private void open(Module m) {
        selected = m;
        binding = false;
    }

    private static String keyName(int key) {
        if (key < 0) return "keine";
        String name = GLFW.glfwGetKeyName(key, 0);
        return name != null ? name.toUpperCase() : "Code " + key;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int button = event.button();
        if (selected != null && clickSettings(mx, my)) return true;
        for (int i = 0; i < TABS.length; i++) {
            if (inside(mx, my, tabX(i), 4, 60, 16)) {
                open(tabModule(i));
                return true;
            }
        }
        for (Category c : Category.values()) {
            Panel p = PANELS.get(c);
            if (inside(mx, my, p.x, p.y, W, ROW)) {
                if (button == 1) p.open = !p.open;
                else {
                    dragging = p;
                    dragX = (int) mx - p.x;
                    dragY = (int) my - p.y;
                }
                return true;
            }
            if (!p.open) continue;
            int y = p.y;
            for (Module m : visible(c)) {
                y += ROW;
                if (inside(mx, my, p.x, y, W, ROW)) {
                    if (button == 0) m.toggle();
                    else if (button == 1) open(m);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private boolean clickSettings(double mx, double my) {
        if (!inWindow(mx, my)) return false;
        int x = windowX(), y = windowY();
        if (my < y + 16) {
            if (mx > x + SIDE - 16) open(null);
            else {
                draggingWindow = true;
                dragX = (int) mx - x;
                dragY = (int) my - y;
            }
            return true;
        }
        y += 32;
        if (inside(mx, my, x, y, SIDE, ROW)) selected.toggle();
        y += ROW;
        if (inside(mx, my, x, y, SIDE, ROW)) binding = true;
        for (Setting s : selected.settings) {
            y += ROW;
            if (!inside(mx, my, x, y, SIDE, ROW)) continue;
            if (s instanceof Setting.Bool b) b.value = !b.value;
            else if (s instanceof Setting.Mode m) m.next();
            else if (s instanceof Setting.Action a) a.run();
            else if (s instanceof Setting.Num n) {
                sliding = n;
                slideTo(mx);
            }
        }
        return true;
    }

    private void slideTo(double mx) {
        double part = (mx - (windowX() + 6)) / (SIDE - 12);
        sliding.set(sliding.min + Math.max(0, Math.min(1, part)) * (sliding.max - sliding.min));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (draggingWindow) {
            winX = Math.max(0, (int) event.x() - dragX);
            winY = Math.max(0, (int) event.y() - dragY);
            return true;
        }
        if (dragging != null) {
            dragging.x = Math.max(0, Math.min(width - W, (int) event.x() - dragX));
            dragging.y = Math.max(0, Math.min(height - ROW, (int) event.y() - dragY));
            dragging.moved = true;
            return true;
        }
        if (sliding != null) {
            slideTo(event.x());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        sliding = null;
        draggingWindow = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        for (Panel p : PANELS.values()) p.y += (int) (sy * 12);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (binding && selected != null) {
            boolean clear = key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_DELETE;
            selected.key = clear || key == GLFW.GLFW_KEY_RIGHT_SHIFT ? -1 : key;
            binding = false;
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && selected != null) {
            open(null);
            return true;
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (!binding && search.length() < 24) search += event.codepointAsString();
        return true;
    }

    public static JsonObject savePanels() {
        JsonObject o = new JsonObject();
        PANELS.forEach((c, p) -> {
            JsonArray a = new JsonArray();
            a.add(p.x);
            a.add(p.y);
            a.add(p.open);
            a.add(p.moved);
            o.add(c.name(), a);
        });
        return o;
    }

    public static void loadPanels(JsonObject o) {
        PANELS.forEach((c, p) -> {
            if (!o.has(c.name())) return;
            JsonArray a = o.getAsJsonArray(c.name());
            p.x = a.get(0).getAsInt();
            p.y = a.get(1).getAsInt();
            p.open = a.get(2).getAsBoolean();
            p.moved = a.size() > 3 && a.get(3).getAsBoolean();
        });
    }
}
