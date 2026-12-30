package dev.ggvisuals.mc;

import dev.ggvisuals.core.App;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class Tools {
    private final Minecraft mc = Minecraft.getInstance();
    private final App app;
    private long lastMessage;
    private boolean appliedNightVision;

    // Legit multi-tick pearl throw state machine
    private int pearlStage;
    private int pearlTimer;
    private int pearlPrevSlot;
    private int pearlSlot;

    Tools(App app) { this.app = app; }

    void tick() {
        LocalPlayer p = mc.player;
        if (p == null || mc.gameMode == null) {
            appliedNightVision = false;
            pearlStage = 0;
            return;
        }
        // Lume: client-side Night Vision in darkness
        if (app.on("lume")) {
            var existing = p.getEffect(MobEffects.NIGHT_VISION);
            if (existing == null || existing.getDuration() < 220) {
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, false, false, false));
                appliedNightVision = true;
            }
        } else if (appliedNightVision) {
            p.removeEffect(MobEffects.NIGHT_VISION);
            appliedNightVision = false;
        }

        if (app.on("autosprint") && mc.screen == null) sprint(p);

        if (app.on("bow") && p.isUsingItem() && p.getUseItem().is(Items.BOW)) {
            int[] ticks = {20, 14, 8};
            if (p.getTicksUsingItem() >= ticks[app.choice("bow", "mode")]) mc.gameMode.releaseUsingItem(p);
        }

        tickPearl(p);
    }

    private void tickPearl(LocalPlayer p) {
        if (pearlStage == 0) return;
        if (pearlTimer > 0) {
            pearlTimer--;
            return;
        }
        if (pearlStage == 1) {
            ItemStack stack = p.getInventory().getItem(pearlSlot);
            if (stack.is(Items.ENDER_PEARL) && !p.getCooldowns().isOnCooldown(stack)) {
                mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
                p.swing(InteractionHand.MAIN_HAND);
            }
            pearlStage = 2;
            pearlTimer = 2;
        } else if (pearlStage == 2) {
            if (pearlPrevSlot >= 0 && pearlPrevSlot < 9) {
                p.getInventory().setSelectedSlot(pearlPrevSlot);
            }
            pearlStage = 0;
        }
    }

    private void sprint(LocalPlayer p) {
        boolean moving = mc.options.keyUp.isDown();
        if (app.choice("autosprint", "mode") == 1)
            moving |= mc.options.keyLeft.isDown() || mc.options.keyRight.isDown();
        if (moving && !p.isShiftKeyDown() && !p.isUsingItem() && !p.horizontalCollision
                && p.getFoodData().getFoodLevel() > 6) p.setSprinting(true);
    }

    /** Sends directly through the chat packet path without opening the chat screen. */
    void send(String text) {
        String s = text.trim();
        if (s.isEmpty() || mc.player == null || System.currentTimeMillis() - lastMessage < 250) return;
        lastMessage = System.currentTimeMillis();
        if (s.length() > 256) s = s.substring(0, 256);
        if (s.startsWith("/")) mc.player.connection.sendCommand(s.substring(1));
        else mc.player.connection.sendChat(s);
    }

    void throwPearl() {
        LocalPlayer p = mc.player;
        if (p == null || pearlStage != 0) return;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = p.getInventory().getItem(i);
            if (!stack.is(Items.ENDER_PEARL)) continue;
            if (p.getCooldowns().isOnCooldown(stack)) return;
            pearlPrevSlot = p.getInventory().getSelectedSlot();
            pearlSlot = i;
            if (pearlPrevSlot == i) {
                mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
                p.swing(InteractionHand.MAIN_HAND);
                return;
            }
            p.getInventory().setSelectedSlot(i);
            pearlStage = 1;
            pearlTimer = 2;
            return;
        }
        app.toast(app.tr("Немає перлів у хотбарі", "Нет перлов в хотбаре", "No pearl in the hotbar"));
    }

    /** Single-key instant toggle between Elytra and Chestplate, preserving held hotbar slot. */
    void toggleElytra() {
        LocalPlayer p = mc.player;
        if (p == null) return;
        int prevSlot = p.getInventory().getSelectedSlot();
        boolean wearingElytra = p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
        boolean ok;
        if (wearingElytra) {
            Predicate<ItemStack> chestplate = s -> {
                var equippable = s.get(DataComponents.EQUIPPABLE);
                return equippable != null && equippable.slot() == EquipmentSlot.CHEST && !s.is(Items.ELYTRA);
            };
            ok = swapChest(chestplate);
            if (ok) app.toast(app.tr("Нагрудник ✓", "Нагрудник ✓", "Chestplate ✓"));
        } else {
            ok = swapChest(s -> s.is(Items.ELYTRA));
            if (ok) app.toast(app.tr("Елітри ✓", "Элитры ✓", "Elytra ✓"));
        }
        p.getInventory().setSelectedSlot(prevSlot);
    }

    private boolean swapChest(Predicate<ItemStack> wanted) {
        LocalPlayer p = mc.player;
        if (p.containerMenu != p.inventoryMenu || !p.containerMenu.getCarried().isEmpty()) return false;
        int id = p.inventoryMenu.containerId;
        for (int i = 0; i < 36; i++) {
            if (!wanted.test(p.getInventory().getItem(i))) continue;
            if (i < 9) {
                // Single-packet instant hotbar <-> chestplate swap
                mc.gameMode.handleInventoryMouseClick(id, 6, i, ClickType.SWAP, p);
            } else {
                for (int target : new int[]{i, 6, i})
                    mc.gameMode.handleInventoryMouseClick(id, target, 0, ClickType.PICKUP, p);
            }
            return true;
        }
        app.toast(app.tr("Предмет не знайдено", "Предмет не найден", "Item not found"));
        return false;
    }
}
