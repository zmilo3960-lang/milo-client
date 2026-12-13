package com.milo.client.modules;

import com.milo.client.core.Category;
import com.milo.client.core.Module;
import com.milo.client.core.Notifier;
import com.milo.client.core.Setting;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

public final class Movement {
    public static final Zoom ZOOM = new Zoom();

    private Movement() { }

    public static void register(List<Module> list) {
        list.add(new Sprint());
        list.add(ZOOM);
        list.add(new Freecam());
        list.add(new CreativeFly());
    }

    private static final class Sprint extends Module {
        Sprint() { super("Sprint", Category.MOVEMENT, "Sprintet automatisch beim Vorwaertslaufen"); }

        @Override
        public void onTick() {
            var p = mc.player;
            if (mc.options.keyUp.isDown() && !p.isShiftKeyDown() && !p.horizontalCollision
                    && p.getFoodData().getFoodLevel() > 6) {
                p.setSprinting(true);
            }
        }
    }

    public static final class Zoom extends Module {
        private final Setting.Num factor = add(new Setting.Num("Faktor", 4, 1.5, 10, 0.5));

        private Zoom() {
            super("Zoom", Category.MOVEMENT, "Zoomt, solange das Modul an ist");
            key = org.lwjgl.glfw.GLFW.GLFW_KEY_C;
        }

        @Override public boolean persistent() { return false; }

        public float apply(float fov) {
            return isEnabled() ? (float) (fov / factor.value) : fov;
        }
    }

    /** Fuehrt eine Aktion auf dem integrierten Server fuer den eigenen Spieler aus. */
    private static void onServer(java.util.function.Consumer<ServerPlayer> action) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) return;
        var id = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) action.accept(player);
        });
    }

    /** Zuschauermodus; beim Ausschalten zurueck an den Startpunkt. */
    private static final class Freecam extends Module {
        private volatile GameType previous;
        private volatile Vec3 start;

        Freecam() { super("Freecam", Category.MOVEMENT, "Freie Kamera (Einzelspieler)"); }

        @Override public boolean singleplayerOnly() { return true; }
        @Override public boolean persistent() { return false; }

        @Override
        protected void onEnable() {
            onServer(p -> {
                previous = p.gameMode.getGameModeForPlayer();
                start = p.position();
                p.setGameMode(GameType.SPECTATOR);
            });
        }

        /** Vor dem Verlassen der Welt zurueckschalten, sonst bliebe man Zuschauer. */
        @Override
        public void onTick() {
            if (mc.gui.screen() instanceof net.minecraft.client.gui.screens.PauseScreen) setEnabled(false);
        }

        @Override
        protected void onDisable() {
            onServer(p -> {
                if (previous == null) return;
                p.teleportTo(start.x, start.y, start.z);
                p.setGameMode(previous);
                previous = null;
            });
        }
    }

    private static final class CreativeFly extends Module {
        CreativeFly() { super("Creative Fly", Category.MOVEMENT, "Fliegen wie im Kreativmodus (Einzelspieler)"); }

        @Override public boolean singleplayerOnly() { return true; }
        @Override public boolean persistent() { return false; }

        @Override
        protected void onEnable() {
            Notifier.push("Doppelt Leertaste zum Fliegen");
        }

        @Override
        public void onTick() {
            if (!mc.player.getAbilities().mayfly) {
                onServer(p -> {
                    p.getAbilities().mayfly = true;
                    p.onUpdateAbilities();
                });
            }
        }

        @Override
        protected void onDisable() {
            onServer(p -> {
                GameType mode = p.gameMode.getGameModeForPlayer();
                if (mode == GameType.CREATIVE || mode == GameType.SPECTATOR) return;
                p.getAbilities().mayfly = false;
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
            });
        }
    }
}
