package com.example.melonplanter;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/**
 * Melon Planter: while toggled on, plants melon seeds from your hand or hotbar
 * onto empty farmland within your normal reach, one block at a time.
 */
public class MelonPlanterClient implements ClientModInitializer {

    /** Ticks to wait between plantings (20 ticks = 1 second). Raise this if your server's anti-cheat complains. */
    private static final int TICKS_BETWEEN_PLANTS = 2;

    /** How long to skip a block after trying it, so a rejected spot isn't spammed. */
    private static final int RETRY_COOLDOWN_TICKS = 40;

    private static KeyBinding toggleKey;
    private static boolean enabled = false;
    private static int cooldown = 0;
    private static long tickCounter = 0;
    private static final Map<BlockPos, Long> recentlyTried = new HashMap<>();

    @Override
    public void onInitializeClient() {
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.melonplanter.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "category.melonplanter"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(MelonPlanterClient::onTick);
    }

    private static void onTick(MinecraftClient client) {
        tickCounter++;

        while (toggleKey.wasPressed()) {
            enabled = !enabled;
            if (client.player != null) {
                client.player.sendMessage(
                        Text.literal("Melon Planter: ").append(enabled
                                ? Text.literal("ON").formatted(Formatting.GREEN)
                                : Text.literal("OFF").formatted(Formatting.RED)),
                        true);
            }
        }

        if (!enabled) return;

        ClientPlayerEntity player = client.player;
        ClientWorld world = client.world;
        if (player == null || world == null || client.interactionManager == null) return;
        if (client.currentScreen != null || player.isSpectator()) return;

        if (cooldown > 0) {
            cooldown--;
            return;
        }

        recentlyTried.values().removeIf(t -> tickCounter - t > RETRY_COOLDOWN_TICKS);

        // Find melon seeds: main hand, then offhand, then anywhere in the hotbar.
        PlayerInventory inventory = player.getInventory();
        Hand hand;
        int hotbarSlot = -1;
        if (player.getMainHandStack().isOf(Items.MELON_SEEDS)) {
            hand = Hand.MAIN_HAND;
        } else if (player.getOffHandStack().isOf(Items.MELON_SEEDS)) {
            hand = Hand.OFF_HAND;
        } else {
            for (int i = 0; i < 9; i++) {
                if (inventory.getStack(i).isOf(Items.MELON_SEEDS)) {
                    hotbarSlot = i;
                    break;
                }
            }
            if (hotbarSlot == -1) return;
            hand = Hand.MAIN_HAND;
        }

        BlockPos target = findTarget(player, world);
        if (target == null) return;

        // Briefly switch to the seeds' hotbar slot if needed, plant, then switch back.
        int previousSlot = inventory.getSelectedSlot();
        if (hotbarSlot != -1) inventory.setSelectedSlot(hotbarSlot);

        BlockHitResult hit = new BlockHitResult(
                new Vec3d(target.getX() + 0.5, target.getY() + 1.0, target.getZ() + 0.5),
                Direction.UP, target, false);
        ActionResult result = client.interactionManager.interactBlock(player, hand, hit);

        if (hotbarSlot != -1) inventory.setSelectedSlot(previousSlot);

        if (result.isAccepted()) player.swingHand(hand);

        recentlyTried.put(target, tickCounter);
        cooldown = TICKS_BETWEEN_PLANTS;
    }

    /** Closest farmland with air above whose top face is within the player's block reach. */
    private static BlockPos findTarget(ClientPlayerEntity player, ClientWorld world) {
        double reach = player.getBlockInteractionRange();
        double reachSq = reach * reach;
        Vec3d eye = player.getEyePos();
        int r = MathHelper.ceil(reach);
        BlockPos center = player.getBlockPos();

        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);

                    if (!world.getBlockState(pos).isOf(Blocks.FARMLAND)) continue;
                    if (!world.getBlockState(pos.up()).isAir()) continue;
                    if (recentlyTried.containsKey(pos)) continue;

                    double dist = eye.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
                    if (dist > reachSq || dist >= bestDist) continue;

                    bestDist = dist;
                    best = pos.toImmutable();
                }
            }
        }
        return best;
    }
}
