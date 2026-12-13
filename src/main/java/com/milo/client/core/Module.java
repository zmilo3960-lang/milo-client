package com.milo.client.core;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public abstract class Module {
    protected static final Minecraft mc = Minecraft.getInstance();

    public final String name;
    public final String description;
    public final Category category;
    public final List<Setting> settings = new ArrayList<>();
    /** GLFW-Tastencode, -1 = keine Taste. */
    public int key = -1;
    private boolean enabled;

    protected Module(String name, Category category, String description) {
        this.name = name;
        this.category = category;
        this.description = description;
    }

    protected <T extends Setting> T add(T setting) {
        settings.add(setting);
        return setting;
    }

    /** true = nur in einer eigenen, nicht im LAN geoeffneten Einzelspielerwelt. */
    public boolean singleplayerOnly() { return false; }
    /** false = wird nicht als "an" gespeichert. */
    public boolean persistent() { return true; }

    public static boolean inOwnWorld() {
        return mc.getSingleplayerServer() != null && !mc.getSingleplayerServer().isPublished();
    }

    public boolean isEnabled() { return enabled; }

    public void toggle() { setEnabled(!enabled); }

    public void setEnabled(boolean value) {
        if (value == enabled) return;
        if (value && singleplayerOnly() && mc.level != null && !inOwnWorld()) {
            Notifier.push(name + ": nur im Einzelspieler");
            return;
        }
        enabled = value;
        if (value) onEnable(); else onDisable();
        Notifier.push(name + (value ? " aktiviert" : " deaktiviert"));
    }

    protected void onEnable() { }
    protected void onDisable() { }
    public void onTick() { }
    /** Wird waehrend der Gizmo-Sammlung aufgerufen (Zeichnen in der Welt). */
    public void onWorldRender() { }
    /** Zeichnet ab Hoehe y und gibt die naechste freie Hoehe zurueck. */
    public int onHud(GuiGraphicsExtractor g, int x, int y) { return y; }
}
