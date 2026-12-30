package dev.ggvisuals.mc;

import dev.ggvisuals.core.GameState;
import dev.ggvisuals.mixin.CameraAccessor;
import dev.ggvisuals.mixin.GameRendererAccessor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Copies what the UI shows out of the game. */
final class Snapshot {
    private final Minecraft mc = Minecraft.getInstance();
    private final List<Long> left = new ArrayList<>(), right = new ArrayList<>();
    private LivingEntity target;
    private long targetAt;

    void clicked(boolean leftButton) { (leftButton ? left : right).add(System.currentTimeMillis()); }

    private GameState.Body body(LivingEntity e, float pt) {
        Vec3 v = e.getPosition(pt);
        return new GameState.Body(v.x, v.y, v.z, e.getBbHeight(), e.getBbWidth(), Mth.rotLerp(pt, e.yBodyRotO, e.yBodyRot), Math.min(1f, e.hurtTime / 10f));
    }

    private int ping(java.util.UUID id) {
        var connection = mc.getConnection();
        var info = connection == null ? null : connection.getPlayerInfo(id);
        return info == null ? 0 : info.getLatency();
    }

    GameState take(boolean lmb, boolean rmb) {
        GameState s = new GameState();
        long now = System.currentTimeMillis();
        left.removeIf(t -> now - t > 1000);
        right.removeIf(t -> now - t > 1000);
        s.lcps = left.size();
        s.rcps = right.size();
        s.lmb = lmb;
        s.rmb = rmb;
        s.fps = mc.getFps();
        s.name = mc.getUser().getName();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            target = null;
            return s;
        }
        float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        s.world = true;
        s.ping = ping(p.getUUID());
        s.w = mc.options.keyUp.isDown();
        s.a = mc.options.keyLeft.isDown();
        s.s = mc.options.keyDown.isDown();
        s.d = mc.options.keyRight.isDown();
        s.space = mc.options.keyJump.isDown();
        s.onGround = p.onGround();
        s.thirdPerson = !mc.options.getCameraType().isFirstPerson();

        Camera camera = mc.gameRenderer.getMainCamera();
        CameraAccessor c = (CameraAccessor) camera;
        s.camX = c.ggvisuals$position().x;
        s.camY = c.ggvisuals$position().y;
        s.camZ = c.ggvisuals$position().z;
        s.camYaw = c.ggvisuals$yRot();
        s.camPitch = c.ggvisuals$xRot();
        s.fov = ((GameRendererAccessor) mc.gameRenderer).ggvisuals$fov(camera, pt, true);
        s.self = body(p, pt);

        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = p.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            float leftDur = stack.isDamageableItem() ? 1 - stack.getDamageValue() / (float) stack.getMaxDamage() : 1;
            String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            s.armor.add(new GameState.Item(stack.getHoverName().getString(), itemId, slot.name(), leftDur));
        }
        for (MobEffectInstance e : p.getActiveEffects())
            s.effects.add(new GameState.Effect(e.getEffect().value().getDisplayName().getString(), e.getAmplifier() + 1,
                    e.isInfiniteDuration() ? -1 : e.getDuration() / 20));
        for (int i = 9; i < 36; i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.isEmpty()) s.inventory.add(new GameState.InvSlot("", "", 0));
            else s.inventory.add(new GameState.InvSlot(BuiltInRegistries.ITEM.getKey(st.getItem()).getPath(), st.getHoverName().getString(), st.getCount()));
        }
        for (int i = 0; i < 9; i++) {
            ItemStack stack = p.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            float cd = p.getCooldowns().getCooldownPercent(stack, pt);
            String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            String name = stack.getHoverName().getString();
            if (cd > 0 && s.cooldowns.stream().noneMatch(x -> x.itemId().equals(itemId)))
                s.cooldowns.add(new GameState.Cooldown(name, itemId, cd));
        }

        if (mc.crosshairPickEntity instanceof LivingEntity e) {
            target = e;
            targetAt = now;
        }
        if (target != null && (now - targetAt > 2000 || !target.isAlive())) target = null;
        if (target != null && p.hasLineOfSight(target)) {
            s.target = new GameState.Target(target.getName().getString(), target.getHealth(), target.getMaxHealth(),
                    target.getArmorValue(), ping(target.getUUID()));
            s.targetBody = body(target, pt);
        }
        for (var other : mc.level.players())
            if (other != p && !other.isInvisible() && p.distanceTo(other) < 48 && p.hasLineOfSight(other))
                s.visiblePlayers.add(body(other, pt));
        return s;
    }
}
