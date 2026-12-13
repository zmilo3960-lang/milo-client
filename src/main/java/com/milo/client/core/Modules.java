package com.milo.client.core;

import com.milo.client.modules.Combat;
import com.milo.client.modules.Misc;
import com.milo.client.modules.Movement;
import com.milo.client.modules.Player;
import com.milo.client.modules.Render;
import com.milo.client.modules.World;
import java.util.ArrayList;
import java.util.List;

public final class Modules {
    public static final List<Module> ALL = new ArrayList<>();

    private Modules() { }

    public static void init() {
        Combat.register(ALL);
        Render.register(ALL);
        World.register(ALL);
        Movement.register(ALL);
        Player.register(ALL);
        Misc.register(ALL);
    }
}
