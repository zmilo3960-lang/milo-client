package com.milo.client.core;

import java.util.ArrayDeque;
import java.util.Deque;

public final class Notifier {
    public record Note(String text, long created) { }

    public static final Deque<Note> NOTES = new ArrayDeque<>();

    private Notifier() { }

    public static void push(String text) {
        NOTES.addLast(new Note(text, System.currentTimeMillis()));
        while (NOTES.size() > 5) NOTES.removeFirst();
    }
}
