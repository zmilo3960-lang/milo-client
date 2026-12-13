package com.milo.client.modules;

import com.milo.client.core.Category;
import com.milo.client.core.Module;
import com.milo.client.gui.Hud;
import com.milo.client.gui.Theme;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class Player {
    private Player() { }

    public static void register(List<Module> list) {
        list.add(new ArmorHud());
        list.add(new InventoryHud());
        list.add(new PotionHud());
    }

    private static final class ArmorHud extends Module {
        ArmorHud() { super("Armor HUD", Category.PLAYER, "Ruestung mit Haltbarkeit"); }

        @Override
        public int onHud(GuiGraphicsExtractor g, int x, int y) {
            int ix = g.guiWidth() / 2 + 95, iy = g.guiHeight() - 20;
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack stack = mc.player.getItemBySlot(slot);
                if (stack.isEmpty()) continue;
                g.item(stack, ix, iy);
                if (stack.isDamageableItem()) {
                    int percent = 100 * (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage();
                    g.text(mc.font, percent + "%", ix, iy - 9, Theme.TEXT, true);
                }
                ix += 26;
            }
            return y;
        }
    }

    private static final class InventoryHud extends Module {
        InventoryHud() { super("Inventory HUD", Category.PLAYER, "Zeigt dein Inventar oben rechts"); }

        @Override
        public int onHud(GuiGraphicsExtractor g, int x, int y) {
            int left = g.guiWidth() - 9 * 18 - 6, top = 4;
            g.fill(left - 2, top - 2, left + 9 * 18, top + 3 * 18, Theme.panel());
            g.fill(left - 2, top - 3, left + 9 * 18, top - 2, Theme.accent());
            for (int i = 0; i < 27; i++) {
                ItemStack stack = mc.player.getInventory().getItem(i + 9);
                if (stack.isEmpty()) continue;
                int sx = left + i % 9 * 18, sy = top + i / 9 * 18;
                g.item(stack, sx, sy);
                g.itemDecorations(mc.font, stack, sx, sy);
            }
            return y;
        }
    }

    private static final class PotionHud extends Module {
        PotionHud() { super("Potion HUD", Category.PLAYER, "Aktive Effekte mit Restzeit"); }

        @Override
        public int onHud(GuiGraphicsExtractor g, int x, int y) {
            for (MobEffectInstance e : mc.player.getActiveEffects()) {
                int s = e.getDuration() / 20;
                String time = e.isInfiniteDuration() ? "--" : String.format("%d:%02d", s / 60, s % 60);
                y = Hud.line(g, e.getEffect().value().getDisplayName().getString()
                        + " " + (e.getAmplifier() + 1) + "  " + time, x, y);
            }
            return y;
        }
    }
}
