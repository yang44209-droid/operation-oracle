package com.ee5805.oracle.application;

public final class FortuneNotFoundException extends RuntimeException {
    private final int fortuneId;

    public FortuneNotFoundException(int fortuneId) {
        super("Fortune " + fortuneId + " was not found");
        this.fortuneId = fortuneId;
    }

    public int getFortuneId() {
        return fortuneId;
    }
}
