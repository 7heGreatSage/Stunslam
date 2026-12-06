package com.mcstnslm;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

/**
 * Executes a multi-tick, legit-paced stun slam sequence rather than a 1-tick instant swap.
 * Sequence:
 * 1. Wait ticksBeforeSwap after the initial axe/spear shield-break hit.
 * 2. Swap hotbar slot to the selected mace.
 * 3. Wait ticksBeforeMaceHit so the slot switch settles naturally on the server.
 * 4. Swing and attack the target player with the mace.
 * 5. Wait ticksBeforeSwapBack, then swap back to the original weapon slot.
 */
public final class StunSlamManager {

    private enum State {
        IDLE,
        WAITING_TO_SWAP,
        WAITING_TO_HIT,
        WAITING_TO_SWAP_BACK
    }

    private State state = State.IDLE;
    private int ticksRemaining = 0;
    private int originalSlot = -1;
    private int maceSlot = -1;
    private PlayerEntity target = null;
    private boolean swappedToMace = false;

    public boolean isActive() {
        return state != State.IDLE;
    }

    public void start(int originalSlot, int maceSlot, PlayerEntity target, McstnslmConfig config) {
        if (originalSlot < 0 || originalSlot > 8 || maceSlot < 0 || maceSlot > 8 || target == null) {
            return;
        }
        this.originalSlot = originalSlot;
        this.maceSlot = maceSlot;
        this.target = target;
        this.swappedToMace = false;
        this.ticksRemaining = Math.max(1, config.ticksBeforeSwap);
        this.state = State.WAITING_TO_SWAP;
    }

    public void tick(MinecraftClient client, McstnslmConfig config) {
        if (state == State.IDLE) {
            return;
        }

        ClientPlayerEntity player = client.player;
        if (player == null || client.world == null || client.interactionManager == null) {
            reset();
            return;
        }

        if (ticksRemaining > 0) {
            ticksRemaining--;
            if (ticksRemaining > 0) {
                return;
            }
        }

        switch (state) {
            case WAITING_TO_SWAP -> {
                if (!isTargetValid(player, target)) {
                    reset();
                    return;
                }
                if (!player.getInventory().getStack(maceSlot).isOf(Items.MACE)) {
                    reset();
                    return;
                }
                player.getInventory().setSelectedSlot(maceSlot);
                swappedToMace = true;
                ticksRemaining = Math.max(1, config.ticksBeforeMaceHit);
                state = State.WAITING_TO_HIT;
            }
            case WAITING_TO_HIT -> {
                if (isTargetValid(player, target)
                        && player.getMainHandStack().isOf(Items.MACE)) {
                    client.interactionManager.attackEntity(player, target);
                    player.swingHand(Hand.MAIN_HAND);
                }
                ticksRemaining = Math.max(1, config.ticksBeforeSwapBack);
                state = State.WAITING_TO_SWAP_BACK;
            }
            case WAITING_TO_SWAP_BACK -> {
                if (swappedToMace && originalSlot >= 0 && originalSlot <= 8) {
                    player.getInventory().setSelectedSlot(originalSlot);
                }
                reset();
            }
            case IDLE -> reset();
        }
    }

    private static boolean isTargetValid(ClientPlayerEntity player, PlayerEntity target) {
        if (target == null || !target.isAlive() || target.isRemoved()) {
            return false;
        }
        return player.canInteractWithEntityIn(target.getBoundingBox(), 0.5);
    }

    public void reset() {
        state = State.IDLE;
        ticksRemaining = 0;
        originalSlot = -1;
        maceSlot = -1;
        target = null;
        swappedToMace = false;
    }
}
