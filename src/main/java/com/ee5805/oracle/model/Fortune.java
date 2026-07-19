package com.ee5805.oracle.model;

public final class Fortune {
    public enum Level { GOOD, MEDIUM, BAD }
    private final int number;
    private final Level level;
    private final String text;

    public Fortune(int number, Level level, String text) {
        if (number < 1 || number > 96) throw new IllegalArgumentException("Fortune number must be between 1 and 96");
        if (level == null) throw new IllegalArgumentException("Fortune level is required");
        if (text == null || text.trim().isEmpty()) throw new IllegalArgumentException("Fortune text is required");
        this.number = number; this.level = level; this.text = text.trim();
    }
    public int getNumber() { return number; }
    public Level getLevel() { return level; }
    public String getText() { return text; }
}
