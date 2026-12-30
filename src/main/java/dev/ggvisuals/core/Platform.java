package dev.ggvisuals.core;

/** What the UI needs from the game. */
public interface Platform {
    String playerName();
    void openMultiplayer();
    void openSingleplayer();
    void openSettings();
    void quit();
    void closeUi();
    void openUrl(String url);
    boolean inWorld();
    /** Switches the game session; only allowed outside a world. */
    boolean setSession(String name, String uuid, String accessToken);
}
