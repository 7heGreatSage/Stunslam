package com.mcstnslm;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;

public final class MaceSelector {

    public enum Mode {
        /**
         * Grounded / normal hit: prefer Density, otherwise Breach, otherwise any mace.
         */
        NORMAL_PREFER_DENSITY,
        /**
         * Falling < 9 blocks: prefer Breach, otherwise any mace.
         */
        FALLING_UNDER_9,
        /**
         * Falling >= 9 blocks: prefer Density, otherwise any mace.
         */
        FALLING_OVER_9
    }

    private MaceSelector() {
    }

    /**
     * Searches the player's hotbar (slots 0..8) for the best mace matching the given mode.
     *
     * @return hotbar slot index (0..8), or -1 if no mace is present in the hotbar.
     */
    public static int findBestMaceSlot(PlayerEntity player, Mode mode) {
        Registry<Enchantment> enchantmentRegistry =
                player.getEntityWorld().getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);

        RegistryEntry<Enchantment> densityEntry =
                enchantmentRegistry.getOptional(Enchantments.DENSITY).orElse(null);
        RegistryEntry<Enchantment> breachEntry =
                enchantmentRegistry.getOptional(Enchantments.BREACH).orElse(null);

        int bestSlot = -1;
        int bestScore = Integer.MIN_VALUE;

        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (!stack.isOf(Items.MACE)) {
                continue;
            }

            int densityLevel = densityEntry != null ? EnchantmentHelper.getLevel(densityEntry, stack) : 0;
            int breachLevel = breachEntry != null ? EnchantmentHelper.getLevel(breachEntry, stack) : 0;

            int score = scoreMace(mode, densityLevel, breachLevel);
            if (score > bestScore) {
                bestScore = score;
                bestSlot = slot;
            }
        }

        return bestSlot;
    }

    private static int scoreMace(Mode mode, int densityLevel, int breachLevel) {
        return switch (mode) {
            case NORMAL_PREFER_DENSITY, FALLING_OVER_9 -> {
                if (densityLevel > 0) {
                    yield 1000 + densityLevel * 10 + breachLevel;
                }
                if (breachLevel > 0) {
                    yield 100 + breachLevel;
                }
                yield 1;
            }
            case FALLING_UNDER_9 -> {
                if (breachLevel > 0) {
                    yield 1000 + breachLevel * 10 + densityLevel;
                }
                if (densityLevel > 0) {
                    yield 100 + densityLevel;
                }
                yield 1;
            }
        };
    }
}
