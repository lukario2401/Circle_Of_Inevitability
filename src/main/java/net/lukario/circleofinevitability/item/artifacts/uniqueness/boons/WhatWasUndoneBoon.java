package net.lukario.circleofinevitability.item.artifacts.uniqueness.boons;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * What Was Undone: in mode 'mode' (the Beginning, the past) the wielder's recent wounds are not final. Every
 * 'everySeconds' their health goes back to what it was 'backSeconds' ago, if it was higher then: the loop's look and
 * sound, the hurt simply never happened. Health only; nothing else is turned back.
 */
public final class WhatWasUndoneBoon implements UniquenessBoon {
    static final String CLOCK = "undone_clock", PAST = "undone_past";

    private final int mode, everySeconds, backSeconds;

    public WhatWasUndoneBoon(int mode, int everySeconds, int backSeconds) {
        this.mode = mode;
        this.everySeconds = Math.max(1, everySeconds);
        this.backSeconds = Math.max(1, backSeconds);
    }

    public int mode() { return mode; }

    @Override
    public Component describe() {
        return Component.literal("What Was Undone: every " + everySeconds + " s your health goes back to what it was "
                + backSeconds + " s before, if it was higher. The wounds simply never happened.");
    }

    @Override
    public void turned(Wielder w, int from, int to) {
        if (to == mode) {
            w.state().remove(PAST);
            w.state().putInt(CLOCK, 0);
        }
    }

    @Override
    public void second(Wielder w) {
        if (w.corruptionLevel() != mode) return;
        ServerPlayer player = w.player();
        // The health of each of the last seconds, newest first.
        CompoundTag past = w.state().getCompoundOrEmpty(PAST);
        for (int i = backSeconds; i > 0; i--) {
            if (past.contains("s" + (i - 1))) past.putFloat("s" + i, past.getFloatOr("s" + (i - 1), 0f));
        }
        float then = past.getFloatOr("s" + backSeconds, 0f);
        past.putFloat("s0", player.getHealth());
        w.state().put(PAST, past);
        int clock = w.state().getIntOr(CLOCK, 0) + 1;
        if (clock < everySeconds) {
            w.state().putInt(CLOCK, clock);
            return;
        }
        w.state().putInt(CLOCK, 0);
        if (then <= player.getHealth() + .5f || !player.isAlive()) return;
        float undone = Math.min(player.getMaxHealth(), then) - player.getHealth();
        player.setHealth(Math.min(player.getMaxHealth(), then));
        past.putFloat("s0", player.getHealth());
        AngelOfRedemptionFx.loopBack(player);
        AngelOfRedemptionFx.motes(w.level(), AngelOfRedemptionFx.MEMORY, player.position().add(0, 1, 0), 14, .6, .03);
        AngelOfRedemptionFx.sound(w.level(), player.position(), "loop", .8f, .8f);
        player.sendOverlayMessage(Component.literal("What was done is undone: " + Math.round(undone) / 2.0 + " hearts back.")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        w.reveal(this);
    }
}
