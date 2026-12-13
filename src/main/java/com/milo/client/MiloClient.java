package com.milo.client;

import com.milo.client.core.Config;
import com.milo.client.core.Module;
import com.milo.client.core.Modules;
import com.milo.client.gui.ClickGuiScreen;
import com.milo.client.gui.Hud;
import com.milo.client.modules.Combat;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;

public final class MiloClient implements ClientModInitializer {
    private final Set<Integer> held = new HashSet<>();

    @Override
    public void onInitializeClient() {
        Modules.init();

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("milo", "main"));
        KeyMapping openGui = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.milo.gui", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> Config.load("default"));
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Config.save("default"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGui.consumeClick()) {
                if (client.gui.screen() == null) client.gui.setScreen(new ClickGuiScreen());
            }
            if (client.player == null || client.level == null) return;
            pollKeys(client);
            for (Module m : Modules.ALL) {
                if (!m.isEnabled()) continue;
                if (m.singleplayerOnly() && !Module.inOwnWorld()) m.setEnabled(false);
                else m.onTick();
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            for (Module m : Modules.ALL) {
                if (!m.persistent()) m.setEnabled(false);
            }
        });

        LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
            for (Module m : Modules.ALL) {
                if (m.isEnabled() && (!m.singleplayerOnly() || Module.inOwnWorld())) m.onWorldRender();
            }
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("milo", "hud"), (graphics, delta) -> Hud.render(graphics));

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide()) Combat.onAttack(entity);
            return InteractionResult.PASS;
        });
    }

    /** Modul-Tasten: einmal pro Tastendruck, nur ohne offenes Menue. */
    private void pollKeys(Minecraft client) {
        for (Module m : Modules.ALL) {
            if (m.key < 0) continue;
            boolean down = GLFW.glfwGetKey(client.getWindow().handle(), m.key) == GLFW.GLFW_PRESS;
            if (!down) held.remove(m.key);
            else if (!held.contains(m.key) && client.gui.screen() == null) m.toggle();
        }
        for (Module m : Modules.ALL) {
            if (m.key >= 0 && GLFW.glfwGetKey(client.getWindow().handle(), m.key) == GLFW.GLFW_PRESS) held.add(m.key);
        }
    }
}
