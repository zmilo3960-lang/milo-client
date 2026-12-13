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
    private static final int W = 92, ROW = 15, SIDE = 160;

    private static final class Panel {
        int x, y;
        boolean open = true;
        Panel(int x, int y) { this.x = x; this.y = y; }
    }

    private static final Map<Category, Panel> PANELS = new EnumMap<>(Category.class);
    static {
        for (Category c : Category.values()) {
            int i = c.ordinal();
            PANELS.put(c, new Panel(8 + (i % 3) * (W + 6), 30 + (i / 3) * 100));
        }
    }

    private final long opened = System.currentTimeMillis();
    private String search = "";
    private Module selected;
    private Panel dragging;
    private Setting.Num sliding;
    private boolean binding;
    private int dragX, dragY;

    public ClickGuiScreen() {
        super(Component.literal("MILO CLIENT"));
    }

    @Override
    public boolean isPauseScreen() { return false; }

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

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x90000000);
        g.text(font, "MILO CLIENT", 8, 8, Theme.accent(), true);
        g.fill(100, 4, 260, 20, Theme.panel());
        g.outline(100, 4, 160, 16, Theme.accent());
        g.text(font, search.isEmpty() ? "Suche ..." : search + "_", 105, 8, search.isEmpty() ? Theme.MUTED : Theme.TEXT, false);

        String tooltip = null;
        int off = slide();
        for (Category c : Category.values()) {
            Panel p = PANELS.get(c);
            int y = p.y + off;
            g.fill(p.x, y, p.x + W, y + ROW, Theme.header());
            g.fill(p.x, y + ROW - 1, p.x + W, y + ROW, Theme.accent());
            g.text(font, c.title, p.x + 5, y + 3, Theme.TEXT, true);
            g.text(font, p.open ? "-" : "+", p.x + W - 10, y + 3, Theme.MUTED, false);
            if (!p.open) continue;
            for (Module m : visible(c)) {
                y += ROW;
                boolean hover = inside(mouseX, mouseY, p.x, y, W, ROW);
                g.fill(p.x, y, p.x + W, y + ROW, hover ? Theme.hover() : Theme.panel());
                if (m.isEnabled()) g.fill(p.x, y, p.x + 2, y + ROW, Theme.accent());
                if (m == selected) g.outline(p.x, y, W, ROW, Theme.accent());
                g.text(font, m.name, p.x + 6, y + 4, m.isEnabled() ? Theme.accent() : Theme.TEXT, false);
                if (hover) tooltip = m.description;
            }
        }
        drawSettings(g);
        if (tooltip != null) g.text(font, tooltip, 8, height - 12, Theme.MUTED, true);
    }

    private void drawSettings(GuiGraphicsExtractor g) {
        if (selected == null) return;
        int x = width - SIDE - 6, y = 30;
        int rows = selected.settings.size() + 2;
        g.fill(x, y - 18, x + SIDE, y + rows * ROW, Theme.panel());
        g.fill(x, y - 18, x + SIDE, y - 2, Theme.header());
        g.text(font, selected.name, x + 6, y - 14, Theme.TEXT, true);
        row(g, x, y, "Aktiv", selected.isEnabled() ? "AN" : "AUS");
        y += ROW;
        row(g, x, y, "Taste", binding ? "..." : keyName(selected.key));
        for (Setting s : selected.settings) {
            y += ROW;
            if (s instanceof Setting.Num n) {
                int fill = (int) ((n.value - n.min) / (n.max - n.min) * (SIDE - 8));
                g.fill(x + 4, y + ROW - 3, x + SIDE - 4, y + ROW - 1, 0xFF33242A);
                g.fill(x + 4, y + ROW - 3, x + 4 + fill, y + ROW - 1, Theme.accent());
            }
            row(g, x, y, s.name, s.display());
        }
    }

    private void row(GuiGraphicsExtractor g, int x, int y, String label, String value) {
        g.text(font, label, x + 6, y + 3, Theme.MUTED, false);
        g.text(font, value, x + SIDE - 6 - font.width(value), y + 3, Theme.TEXT, false);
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
                    selected = m;
                    binding = false;
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private boolean clickSettings(double mx, double my) {
        int x = width - SIDE - 6, y = 30;
        if (!inside(mx, my, x, y - 18, SIDE, (selected.settings.size() + 2) * ROW + 18)) return false;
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
        double part = (mx - (width - SIDE - 2)) / (SIDE - 8);
        sliding.set(sliding.min + Math.max(0, Math.min(1, part)) * (sliding.max - sliding.min));
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging != null) {
            dragging.x = Math.max(0, Math.min(width - W, (int) event.x() - dragX));
            dragging.y = Math.max(0, Math.min(height - ROW, (int) event.y() - dragY));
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
        });
    }
}
