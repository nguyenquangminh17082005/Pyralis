package io.github.pyralis.model;


public enum Team {
    PLAYER,
    ENEMY;

    public boolean isHostile(Team other) {
        if (other == null) return false;
        return this != other;
    }

    public boolean isAlly(Team other) {
        if (other == null) return false;
        return this == other;
    }
}
