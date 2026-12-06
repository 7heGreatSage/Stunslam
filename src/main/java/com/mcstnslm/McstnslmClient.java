package com.mcstnslm;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

public class McstnslmClient implements ClientModInitializer {

    public static McstnslmConfig config;
    private static final StunSlamManager STUN_SLAM_MANAGER = new StunSlamManager();

    @Override
    public void onInitializeClient() {
        config = McstnslmConfig.load();

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (!world.isClient() || hand != Hand.MAIN_HAND || !config.enabled) {
                return ActionResult.PASS;
            }
            if (STUN_SLAM_MANAGER.isActive()) {
                return ActionResult.PASS;
            }
            if (!isTargetShieldingPlayer(player, entity)) {
                return ActionResult.PASS;
            }
            if (!isHoldingAxeOrSpear(player.getMainHandStack())) {
                return ActionResult.PASS;
            }

            PlayerEntity targetPlayer = (PlayerEntity) entity;
            MaceSelector.Mode mode = determineMode(player);
            int maceSlot = MaceSelector.findBestMaceSlot(player, mode);

            // If no mace is in the hotbar, do nothing extra and let the axe/spear break the shield normally.
            if (maceSlot == -1) {
                return ActionResult.PASS;
            }

            int currentSlot = player.getInventory().getSelectedSlot();
            STUN_SLAM_MANAGER.start(currentSlot, maceSlot, targetPlayer, config);
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) {
                STUN_SLAM_MANAGER.reset();
                return;
            }
            STUN_SLAM_MANAGER.tick(client, config);
        });

        registerCommands();
    }

    private static boolean isHoldingAxeOrSpear(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.isIn(ItemTags.AXES)
                || stack.getItem() instanceof AxeItem
                || stack.isIn(ItemTags.SPEARS);
    }

    private static boolean isTargetShieldingPlayer(PlayerEntity attacker, Entity target) {
        if (!(target instanceof PlayerEntity targetPlayer) || targetPlayer == attacker || !targetPlayer.isAlive()) {
            return false;
        }
        boolean activelyBlocking = targetPlayer.isBlocking()
                || (targetPlayer.isUsingItem() && targetPlayer.getActiveItem().isOf(Items.SHIELD));
        if (config.requireActiveShieldBlock) {
            return activelyBlocking;
        }
        return activelyBlocking
                || targetPlayer.getMainHandStack().isOf(Items.SHIELD)
                || targetPlayer.getOffHandStack().isOf(Items.SHIELD);
    }

    private static MaceSelector.Mode determineMode(PlayerEntity player) {
        boolean isFalling = !player.isOnGround()
                && player.fallDistance > 0.0f
                && !player.isGliding()
                && !player.isTouchingWater();

        if (isFalling) {
            if (player.fallDistance < config.fallThresholdBlocks) {
                return MaceSelector.Mode.FALLING_UNDER_9;
            }
            return MaceSelector.Mode.FALLING_OVER_9;
        }
        return MaceSelector.Mode.NORMAL_PREFER_DENSITY;
    }

    private static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("mcstnslm")
                        .then(ClientCommandManager.literal("toggle")
                                .executes(ctx -> {
                                    config.enabled = !config.enabled;
                                    config.save();
                                    ctx.getSource().sendFeedback(Text.literal(
                                            "[mcstnslm] " + (config.enabled ? "Enabled" : "Disabled")));
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("status")
                                .executes(ctx -> {
                                    ctx.getSource().sendFeedback(Text.literal(
                                            String.format("[mcstnslm] enabled=%s, delays=%d/%d/%d ticks, fallThreshold=%.1f",
                                                    config.enabled,
                                                    config.ticksBeforeSwap,
                                                    config.ticksBeforeMaceHit,
                                                    config.ticksBeforeSwapBack,
                                                    config.fallThresholdBlocks)));
                                    return 1;
                                }))
                        .then(ClientCommandManager.literal("delay")
                                .then(ClientCommandManager.argument("beforeSwap", IntegerArgumentType.integer(1, 20))
                                        .then(ClientCommandManager.argument("beforeHit", IntegerArgumentType.integer(1, 20))
                                                .then(ClientCommandManager.argument("beforeSwapBack", IntegerArgumentType.integer(1, 20))
                                                        .executes(ctx -> {
                                                            config.ticksBeforeSwap = IntegerArgumentType.getInteger(ctx, "beforeSwap");
                                                            config.ticksBeforeMaceHit = IntegerArgumentType.getInteger(ctx, "beforeHit");
                                                            config.ticksBeforeSwapBack = IntegerArgumentType.getInteger(ctx, "beforeSwapBack");
                                                            config.save();
                                                            ctx.getSource().sendFeedback(Text.literal(
                                                                    String.format("[mcstnslm] Delays set to %d/%d/%d ticks",
                                                                            config.ticksBeforeSwap,
                                                                            config.ticksBeforeMaceHit,
                                                                            config.ticksBeforeSwapBack)));
                                                            return 1;
                                                        })))))));
    }
}
