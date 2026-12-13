package com.milo.client.gui;

import com.milo.client.core.Module;
import com.milo.client.core.Modules;
import com.milo.client.core.Notifier;
import com.milo.client.modules.Misc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class Hud {
    private Hud() { }

    public static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.gui.hud.isHidden()) return;
        int y = 4;
        for (Module m : Modules.ALL) {
            if (m.isEnabled()) y = m.onHud(g, 4, y);
        }
        if (Misc.NOTIFICATIONS.isEnabled()) notifications(g, mc.font);
    }

    /** Textzeile mit Hintergrund; gibt die naechste y-Position zurueck. */
    public static int line(GuiGraphicsExtractor g, String text, int x, int y) {
        Font font = Minecraft.getInstance().font;
        g.fill(x, y, x + font.width(text) + 8, y + 12, Theme.panel());
        g.fill(x, y, x + 2, y + 12, Theme.accent());
        g.text(font, text, x + 5, y + 2, Theme.TEXT, true);
        return y + 13;
    }

    private static void notifications(GuiGraphicsExtractor g, Font font) {
        long now = System.currentTimeMillis();
        Notifier.NOTES.removeIf(n -> now - n.created() > 2500);
        int y = g.guiHeight() - 40;
        for (Notifier.Note n : Notifier.NOTES) {
            long age = now - n.created();
            int width = font.width(n.text()) + 12;
            float slide = Math.min(1f, Math.min(age, 2500 - age) / 200f);
            int x = g.guiWidth() - Math.round(width * slide);
            g.fill(x, y, x + width, y + 16, Theme.panel());
            g.fill(x, y + 15, x + width, y + 16, Theme.accent());
            g.text(font, n.text(), x + 6, y + 4, Theme.TEXT, true);
            y -= 18;
        }
    }
}
