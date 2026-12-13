package com.milo.client.modules;

import com.milo.client.core.Category;
import com.milo.client.core.Module;
import com.milo.client.core.Setting;
import com.milo.client.gui.Hud;
import com.milo.client.gui.Theme;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

public final class Combat {
    private static LivingEntity target;
    private static long lastHit;
    private static int combo;

    private Combat() { }

    public static void register(List<Module> list) {
        list.add(new CpsCounter());
        list.add(new AimTrainer());
        list.add(HIT);
        list.add(new CombatHud());
    }

    private static final HitIndicators HIT = new HitIndicators();

    public static void onAttack(Entity entity) {
        long now = System.currentTimeMillis();
        combo = now - lastHit < 2000 ? combo + 1 : 1;
        lastHit = now;
        if (entity instanceof LivingEntity living) target = living;
    }

    private static boolean mouseDown(int button) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        return mc.gui.screen() == null
                && GLFW.glfwGetMouseButton(mc.getWindow().handle(), button) == GLFW.GLFW_PRESS;
    }

    /** Zaehlt Klicks pro Sekunde (Abtastung pro HUD-Bild, klickt nie selbst). */
    private static final class CpsCounter extends Module {
        private final Deque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
        private boolean leftWas, rightWas;

        CpsCounter() { super("CPS Counter", Category.COMBAT, "Zeigt deine Klicks pro Sekunde"); }

        @Override
        public int onHud(GuiGraphicsExtractor g, int x, int y) {
            long now = System.currentTimeMillis();
            boolean l = mouseDown(GLFW.GLFW_MOUSE_BUTTON_LEFT), r = mouseDown(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            if (l && !leftWas) left.add(now);
            if (r && !rightWas) right.add(now);
            leftWas = l;
            rightWas = r;
            left.removeIf(t -> now - t > 1000);
            right.removeIf(t -> now - t > 1000);
            return Hud.line(g, "CPS " + left.size() + " | " + right.size(), x, y);
        }
    }

    /** Virtuelle Ziele in der Welt; du zielst und klickst selbst. */
    private static final class AimTrainer extends Module {
        private final Setting.Num count = add(new Setting.Num("Ziele", 3, 1, 8, 1));
        private final Setting.Num size = add(new Setting.Num("Groesse", 0.6, 0.2, 1.5, 0.05));
        private final Setting.Num distance = add(new Setting.Num("Distanz", 8, 4, 20, 1));
        private final List<Vec3> targets = new ArrayList<>();
        private final Random random = new Random();
        private boolean was;
        private int hits, misses;

        AimTrainer() { super("Aim Trainer", Category.COMBAT, "Zieluebung, nur im Einzelspieler"); }

        @Override public boolean singleplayerOnly() { return true; }
        @Override public boolean persistent() { return false; }

        @Override
        protected void onEnable() {
            targets.clear();
            hits = 0;
            misses = 0;
        }

        private Vec3 spawn() {
            double yaw = Math.toRadians(mc.player.getYRot() + random.nextDouble() * 90 - 45);
            double d = distance.value;
            return mc.player.getEyePosition().add(-Math.sin(yaw) * d, random.nextDouble() * 4 - 1, Math.cos(yaw) * d);
        }

        private AABB box(Vec3 center) {
            double r = size.value / 2;
            return new AABB(center.x - r, center.y - r, center.z - r, center.x + r, center.y + r, center.z + r);
        }

        @Override
        public void onTick() {
            while (targets.size() < count.i()) targets.add(spawn());
            while (targets.size() > count.i()) targets.remove(targets.size() - 1);
        }

        @Override
        public void onWorldRender() {
            for (Vec3 t : targets) Gizmos.cuboid(box(t), GizmoStyle.stroke(Theme.accent(), 3f)).setAlwaysOnTop();
        }

        @Override
        public int onHud(GuiGraphicsExtractor g, int x, int y) {
            boolean down = mouseDown(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            if (down && !was && mc.player != null) {
                Vec3 eye = mc.player.getEyePosition();
                Vec3 end = eye.add(mc.player.getViewVector(1f).scale(64));
                boolean hit = false;
                for (int i = 0; i < targets.size() && !hit; i++) {
                    if (box(targets.get(i)).clip(eye, end).isPresent()) {
                        targets.set(i, spawn());
                        hit = true;
                    }
                }
                if (hit) hits++; else misses++;
            }
            was = down;
            int total = hits + misses;
            return Hud.line(g, "Aim: " + hits + " Treffer, " + (total == 0 ? 0 : 100 * hits / total) + " %", x, y);
        }
    }

    private static final class HitIndicators extends Module {
        private final Setting.Num duration = add(new Setting.Num("Dauer ms", 250, 50, 1000, 50));

        HitIndicators() { super("Hit Indicators", Category.COMBAT, "Markiert deine Treffer am Fadenkreuz"); }

        @Override
        public int onHud(GuiGraphicsExtractor g, int x, int y) {
            if (System.currentTimeMillis() - lastHit < duration.value) {
                int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
                for (int i = 4; i < 8; i++) {
                    for (int sx = -1; sx <= 1; sx += 2) {
                        for (int sy = -1; sy <= 1; sy += 2) {
                            g.fill(cx + sx * i, cy + sy * i, cx + sx * i + 1, cy + sy * i + 1, Theme.accent());
                        }
                    }
                }
            }
            return y;
        }
    }

    private static final class CombatHud extends Module {
        CombatHud() { super("Combat HUD", Category.COMBAT, "Ziel, Leben, Distanz und Combo"); }

        @Override
        public int onHud(GuiGraphicsExtractor g, int x, int y) {
            if (target == null || !target.isAlive() || System.currentTimeMillis() - lastHit > 5000) return y;
            y = Hud.line(g, target.getName().getString(), x, y);
            y = Hud.line(g, String.format("HP %.1f / %.1f", target.getHealth(), target.getMaxHealth()), x, y);
            return Hud.line(g, String.format("Distanz %.1f | Combo %d", mc.player.distanceTo(target), combo), x, y);
        }
    }
}
