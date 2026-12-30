package dev.ggvisuals.core;

import java.util.ArrayList;
import java.util.List;

/** Per-frame snapshot of the game, filled by the platform. */
public final class GameState {
    public record Item(String name, String itemId, String slot, float durability) {}
    public record InvSlot(String itemId, String name, int count) {}
    public record Effect(String name, int level, int seconds) {}
    public record Cooldown(String name, String itemId, float left) {}
    public record Target(String name, float health, float maxHealth, int armor, int ping) {}
    /** Feet position and size of an entity in world coordinates. */
    public record Body(double x, double y, double z, float height, float width, float yaw, float hurt) {
        public Body(double x, double y, double z, float height, float width, float yaw) {
            this(x, y, z, height, width, yaw, 0f);
        }
    }

    public int fps, ping;
    public String name = "Player";
    public final List<Item> armor = new ArrayList<>();
    public final List<Effect> effects = new ArrayList<>();
    public final List<Cooldown> cooldowns = new ArrayList<>();
    public final List<InvSlot> inventory = new ArrayList<>();
    public Target target;
    public boolean w, a, s, d, space, lmb, rmb;
    public int lcps, rcps;

    public boolean world, thirdPerson, onGround;
    public double camX, camY, camZ;
    public float camYaw, camPitch, fov = 70;
    public Body self, targetBody;
    public final List<Body> visiblePlayers = new ArrayList<>();
}
