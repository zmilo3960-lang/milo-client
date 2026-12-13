package com.milo.client.modules;

import com.milo.client.core.Category;
import com.milo.client.core.Config;
import com.milo.client.core.Module;
import com.milo.client.core.Modules;
import com.milo.client.core.Notifier;
import com.milo.client.core.Setting;
import com.milo.client.gui.Hud;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.lwjgl.glfw.GLFW;

public final class Misc {
    public static final Gui GUI = new Gui();
    public static final Module NOTIFICATIONS = new Notifications();

    private Misc() { }

    public static void register(List<Module> list) {
        list.add(GUI);
        list.add(NOTIFICATIONS);
        list.add(new ModuleManager());
        list.add(new ConfigManager());
        list.add(new KeybindManager());
    }

    /** Aussehen des ClickGUI. */
    public static final class Gui extends Module {
        public final Setting.Num red = add(new Setting.Num("Rot", 220, 0, 255, 1));
        public final Setting.Num green = add(new Setting.Num("Gruen", 20, 0, 255, 1));
        public final Setting.Num blue = add(new Setting.Num("Blau", 60, 0, 255, 1));
        public final Setting.Num opacity = add(new Setting.Num("Deckkraft", 0.85, 0.2, 1, 0.05));
        public final Setting.Num animationMs = add(new Setting.Num("Animation ms", 200, 0, 600, 50));

        private Gui() { super("ClickGUI", Category.MISC, "Farben, Transparenz, Animation"); }
    }

    private static final class Notifications extends Module {
        Notifications() { super("Notifications", Category.MISC, "Meldungen unten rechts"); }
    }

    private static final class ModuleManager extends Module {
        ModuleManager() {
            super("Module Manager", Category.MISC, "Liste aktiver Module, alles ausschalten");
            add(new Setting.Action("Alle ausschalten", () -> Modules.ALL.forEach(m -> m.setEnabled(false))));
        }

        @Override
        public int onHud(GuiGraphicsExtractor g, int x, int y) {
            for (Module m : Modules.ALL) {
                if (m.isEnabled() && m != this) y = Hud.line(g, m.name, x, y);
            }
            return y;
        }
    }

    private static final class ConfigManager extends Module {
        private final Setting.Mode profile = add(new Setting.Mode("Profil", "profil-1", "profil-2", "profil-3"));

        ConfigManager() {
            super("Config Manager", Category.MISC, "Profile speichern und laden");
            add(new Setting.Action("Speichern", () -> {
                Config.save(profile.get());
                Notifier.push(profile.get() + " gespeichert");
            }));
            add(new Setting.Action("Laden", () -> {
                String name = profile.get();
                Config.load(name);
                Notifier.push(name + " geladen");
            }));
        }
    }

    private static final class KeybindManager extends Module {
        KeybindManager() {
            super("Keybind Manager", Category.MISC, "Zeigt alle belegten Tasten");
            add(new Setting.Action("Alle Tasten loeschen", () -> Modules.ALL.forEach(m -> m.key = -1)));
        }

        @Override
        public int onHud(GuiGraphicsExtractor g, int x, int y) {
            for (Module m : Modules.ALL) {
                if (m.key < 0) continue;
                String key = GLFW.glfwGetKeyName(m.key, 0);
                y = Hud.line(g, "[" + (key == null ? m.key : key.toUpperCase()) + "] " + m.name, x, y);
            }
            return y;
        }
    }
}
