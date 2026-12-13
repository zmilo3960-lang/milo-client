package com.milo.client.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Eine Einstellung eines Moduls. */
public abstract class Setting {
    public final String name;

    protected Setting(String name) { this.name = name; }

    public abstract String display();
    public JsonElement save() { return null; }
    public void load(JsonElement json) { }

    public static final class Bool extends Setting {
        public boolean value;
        public Bool(String name, boolean value) { super(name); this.value = value; }
        @Override public String display() { return value ? "AN" : "AUS"; }
        @Override public JsonElement save() { return new JsonPrimitive(value); }
        @Override public void load(JsonElement j) { value = j.getAsBoolean(); }
    }

    public static final class Num extends Setting {
        public final double min, max, step;
        public double value;
        public Num(String name, double value, double min, double max, double step) {
            super(name); this.value = value; this.min = min; this.max = max; this.step = step;
        }
        public int i() { return (int) Math.round(value); }
        public void set(double v) { value = Math.max(min, Math.min(max, Math.round(v / step) * step)); }
        @Override public String display() { return step >= 1 ? Integer.toString(i()) : String.format("%.2f", value); }
        @Override public JsonElement save() { return new JsonPrimitive(value); }
        @Override public void load(JsonElement j) { set(j.getAsDouble()); }
    }

    public static final class Mode extends Setting {
        private final String[] options;
        private int index;
        public Mode(String name, String... options) { super(name); this.options = options; }
        public String get() { return options[index]; }
        public void next() { index = (index + 1) % options.length; }
        @Override public String display() { return get(); }
        @Override public JsonElement save() { return new JsonPrimitive(get()); }
        @Override public void load(JsonElement j) {
            for (int i = 0; i < options.length; i++) if (options[i].equals(j.getAsString())) index = i;
        }
    }

    public static final class Action extends Setting {
        private final Runnable run;
        public Action(String name, Runnable run) { super(name); this.run = run; }
        public void run() { run.run(); }
        @Override public String display() { return ">"; }
    }
}
