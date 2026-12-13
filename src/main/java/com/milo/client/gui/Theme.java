package com.milo.client.gui;

import com.milo.client.modules.Misc;

/** Crimson-Farbschema, Werte aus dem Modul "ClickGUI". */
public final class Theme {
    public static final int TEXT = 0xFFF2E9EB;
    public static final int MUTED = 0xFF9C8A8E;

    private Theme() { }

    public static int accent() {
        return 0xFF000000 | Misc.GUI.red.i() << 16 | Misc.GUI.green.i() << 8 | Misc.GUI.blue.i();
    }

    private static int alpha(int rgb) {
        return (int) (Misc.GUI.opacity.value * 255) << 24 | rgb;
    }

    public static int panel() { return alpha(0x0E0B0D); }
    public static int header() { return alpha(0x3A0810); }
    public static int hover() { return alpha(0x241216); }
}
