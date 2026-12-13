package com.milo.client.core;

public enum Category {
    COMBAT("Combat"), RENDER("Render"), WORLD("World"), MOVEMENT("Movement"), PLAYER("Player"), MISC("Misc");

    public final String title;

    Category(String title) { this.title = title; }
}
