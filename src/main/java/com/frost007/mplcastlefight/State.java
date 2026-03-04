package com.frost007.mplcastlefight;

public enum State {
    WAITING("&eОжидание"),
    LOADING_WORLD("&9Прогрузка мира"),
    STARTING("&aНачало игры"),
    INGAME("&c⌚"),
    ENDING("&3Завершение");

    private final String displayName;

    State(String displayName) {
        this.displayName = displayName;
    }

    public String scoreboardDisplayName() {
        return displayName;
    }

    public boolean isIngame() {
        return this == INGAME || this == ENDING;
    }

    public boolean preventAllInteractions() {
        return this != INGAME;
    }
}
