package com.milo.client.modules;

import com.milo.client.core.Category;
import com.milo.client.core.Module;
import com.milo.client.core.Setting;
import com.milo.client.gui.Hud;
import com.milo.client.gui.Theme;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class Render {
    private Render() { }

    public static void register(List<Module> list) {
        list.add(new Fullbright());
        list.add(new Tracers());
        list.add(new EntityVisualizer());
        list.add(new Coordinates());
    }

    /** Lebewesen in Reichweite, ohne den eigenen Spieler. */
    private static List<Entity> nearby(double range) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        return mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(range), e -> e instanceof LivingEntity);
    }

    /** Clientseitige Nachtsicht. */
    private static final class Fullbright extends Module {
        Fullbright() { super("Fullbright", Category.RENDER, "Helle Sicht (Einzelspieler)"); }

        @Override public boolean singleplayerOnly() { return true; }

        @Override
        public void onTick() {
            mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 420, 0, false, false, false));
        }

        @Override
        protected void onDisable() {
            if (mc.player != null) mc.player.removeEffect(MobEffects.NIGHT_VISION);
        }
    }

    private static final class Tracers extends Module {
        private final Setting.Num range = add(new Setting.Num("Reichweite", 48, 8, 128, 8));

        Tracers() { super("Tracers", Category.RENDER, "Linien zu Lebewesen (Einzelspieler)"); }

        @Override public boolean singleplayerOnly() { return true; }

        @Override
        public void onWorldRender() {
            if (mc.player == null || mc.level == null) return;
            Vec3 start = mc.player.getEyePosition().add(mc.player.getViewVector(1f));
            for (Entity e : nearby(range.value)) {
                Gizmos.line(start, e.getBoundingBox().getCenter(), Theme.accent()).setAlwaysOnTop();
            }
        }
    }

    private static final class EntityVisualizer extends Module {
        private final Setting.Num range = add(new Setting.Num("Reichweite", 48, 8, 128, 8));
        private final Setting.Bool throughWalls = add(new Setting.Bool("Durch Waende", true));

        EntityVisualizer() { super("Entity Visualizer", Category.RENDER, "Boxen um Lebewesen (Einzelspieler)"); }

        @Override public boolean singleplayerOnly() { return true; }

        @Override
        public void onWorldRender() {
            if (mc.player == null || mc.level == null) return;
            for (Entity e : nearby(range.value)) {
                var box = Gizmos.cuboid(e.getBoundingBox(), GizmoStyle.stroke(Theme.accent(), 2f));
                if (throughWalls.value) box.setAlwaysOnTop();
            }
        }
    }

    private static final class Coordinates extends Module {
        private final Setting.Bool nether = add(new Setting.Bool("Nether-Umrechnung", true));

        Coordinates() { super("Coordinates HUD", Category.RENDER, "Position und Blickrichtung"); }

        @Override
        public int onHud(GuiGraphicsExtractor g, int x, int y) {
            var p = mc.player;
            y = Hud.line(g, String.format("XYZ %.1f %.1f %.1f  %s", p.getX(), p.getY(), p.getZ(),
                    p.getDirection().getName()), x, y);
            if (!nether.value) return y;
            boolean inNether = mc.level.dimension().identifier().getPath().equals("the_nether");
            double f = inNether ? 8 : 0.125;
            return Hud.line(g, String.format("%s %.0f %.0f", inNether ? "Oberwelt" : "Nether",
                    p.getX() * f, p.getZ() * f), x, y);
        }
    }
}
