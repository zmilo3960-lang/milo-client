package com.milo.client.modules;

import com.milo.client.core.Category;
import com.milo.client.core.Module;
import com.milo.client.core.Setting;
import com.milo.client.gui.Hud;
import com.milo.client.gui.Theme;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;

public final class World {
    private World() { }

    public static void register(List<Module> list) {
        list.add(new XRay());
        list.add(new BlockFinder());
        list.add(new WorldInfo());
    }

    /** Sucht Bloecke schrittweise (begrenzt pro Tick, damit nichts ruckelt). */
    private abstract static class Scanner extends Module {
        private final Setting.Num radius = add(new Setting.Num("Radius", 16, 8, 32, 4));
        private List<BlockPos> found = new ArrayList<>(), building = new ArrayList<>();
        private BlockPos center;
        private int index;

        Scanner(String name, String description) { super(name, Category.WORLD, description); }

        @Override public boolean singleplayerOnly() { return true; }

        protected abstract Predicate<String> matcher();

        @Override
        protected void onEnable() {
            found = new ArrayList<>();
            center = null;
        }

        @Override
        public void onTick() {
            int r = radius.i(), side = 2 * r + 1;
            if (center == null) {
                center = mc.player.blockPosition();
                building = new ArrayList<>();
                index = 0;
            }
            Predicate<String> match = matcher();
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            int total = side * side * side;
            for (int n = 0; n < 12000 && index < total; n++, index++) {
                pos.set(center.getX() + index % side - r,
                        center.getY() + index / (side * side) - r,
                        center.getZ() + index / side % side - r);
                var state = mc.level.getBlockState(pos);
                if (!state.isAir() && building.size() < 600
                        && match.test(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath())) {
                    building.add(pos.immutable());
                }
            }
            if (index >= total) {
                found = building;
                center = null;
            }
        }

        @Override
        public void onWorldRender() {
            for (BlockPos p : found) {
                Gizmos.cuboid(new AABB(p), GizmoStyle.stroke(Theme.accent(), 2f)).setAlwaysOnTop();
            }
        }

        @Override
        public int onHud(GuiGraphicsExtractor g, int x, int y) {
            return Hud.line(g, name + ": " + found.size() + " Bloecke", x, y);
        }
    }

    /** Hebt Erze durch Waende hervor. */
    private static final class XRay extends Scanner {
        private final Setting.Mode ore = add(new Setting.Mode("Erz",
                "alle", "diamond", "iron", "gold", "emerald", "redstone", "lapis", "coal", "copper", "debris"));

        XRay() { super("X-Ray", "Erze durch Waende markieren (Einzelspieler)"); }

        @Override
        protected Predicate<String> matcher() {
            String want = ore.get();
            return id -> {
                boolean isOre = id.endsWith("_ore") || id.equals("ancient_debris");
                return isOre && (want.equals("alle") || id.contains(want));
            };
        }
    }

    private static final class BlockFinder extends Scanner {
        private final Setting.Mode block = add(new Setting.Mode("Block",
                "chest", "spawner", "nether_portal", "end_portal_frame", "furnace", "crafting_table", "obsidian", "amethyst_cluster"));

        BlockFinder() { super("Block Finder", "Findet einen Blocktyp (Einzelspieler)"); }

        @Override
        protected Predicate<String> matcher() {
            String want = block.get();
            return id -> id.equals(want);
        }
    }

    private static final class WorldInfo extends Module {
        WorldInfo() { super("World Information", Category.WORLD, "Dimension, Biom, Tag, FPS"); }

        @Override
        public int onHud(GuiGraphicsExtractor g, int x, int y) {
            y = Hud.line(g, "Dimension: " + mc.level.dimension().identifier().getPath(), x, y);
            y = Hud.line(g, "Biom: " + mc.level.getBiome(mc.player.blockPosition()).unwrapKey()
                    .map(k -> k.identifier().getPath()).orElse("?"), x, y);
            return Hud.line(g, "Tag " + mc.level.getGameTime() / 24000 + " | FPS " + mc.getFps(), x, y);
        }
    }
}
