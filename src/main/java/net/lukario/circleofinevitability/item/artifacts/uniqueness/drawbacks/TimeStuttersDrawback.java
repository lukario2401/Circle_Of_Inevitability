package net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.OnlyInMode;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Time Stutters: in mode 'mode' (the Process) the Circle sometimes turns back a little too far. Every
 * 'minSeconds'..'maxSeconds' the wielder is pulled back to where they stood 'backSeconds' ago (when that is in the same
 * world, between 1.5 and 'maxDistance' blocks away, and they are on their feet, not gliding, riding or swimming),
 * with the loop's look and sound. Nothing is hurt; it only costs the ground they gained.
 */
public final class TimeStuttersDrawback implements UniquenessDrawback, OnlyInMode.Bound {
    static final String NEXT = "time_stutters_next", TRAIL = "time_stutters_trail";

    private final int mode, minSeconds, maxSeconds, backSeconds;
    private final double maxDistance;

    public TimeStuttersDrawback(int mode, int minSeconds, int maxSeconds, int backSeconds, double maxDistance) {
        this.mode = mode;
        this.minSeconds = minSeconds;
        this.maxSeconds = maxSeconds;
        this.backSeconds = Math.max(1, backSeconds);
        this.maxDistance = maxDistance;
    }

    @Override
    public boolean appliesAt(int level) { return OnlyInMode.at(level, mode); }

    @Override
    public int mode() { return mode; }

    @Override
    public Component describe() {
        return Component.literal("Time Stutters: " + (mode < 0 ? "in every phase" : "in the Process") + ", every so often the Circle turns back too far and pulls you "
                + "back to where you stood " + backSeconds + " s ago.");
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        // Where they stood each of the last seconds, newest first.
        CompoundTag trail = w.state().getCompoundOrEmpty(TRAIL);
        for (int i = backSeconds; i > 0; i--) {
            CompoundTag older = trail.getCompoundOrEmpty("s" + (i - 1));
            if (!older.isEmpty()) trail.put("s" + i, older);
        }
        CompoundTag now = new CompoundTag();
        now.putDouble("x", player.getX());
        now.putDouble("y", player.getY());
        now.putDouble("z", player.getZ());
        now.putString("dim", w.level().dimension().identifier().toString());
        trail.put("s0", now);
        w.state().put(TRAIL, trail);

        if (!UniquenessItem.bites(this, w)) return;
        long time = w.level().getGameTime();
        long next = w.state().getLongOr(NEXT, 0L);
        if (next == 0L || next > time + maxSeconds * 20L) {
            schedule(w, time);
            return;
        }
        if (time < next) return;
        schedule(w, time);
        CompoundTag then = trail.getCompoundOrEmpty("s" + backSeconds);
        if (then.isEmpty() || !then.getStringOr("dim", "").equals(w.level().dimension().identifier().toString())) return;
        if (!player.onGround() || player.isFallFlying() || player.isPassenger() || player.isSwimming() || player.isSleeping()) return;
        Vec3 back = new Vec3(then.getDoubleOr("x", player.getX()), then.getDoubleOr("y", player.getY()), then.getDoubleOr("z", player.getZ()));
        double distance = back.distanceTo(player.position());
        if (distance < 1.5 || distance > maxDistance) return;
        AngelOfRedemptionFx.loopLook(w.level(), player);
        if (!Teleport.of(player).go(w.level(), back)) return;
        AngelOfRedemptionFx.loopBack(player);
        player.sendOverlayMessage(Component.literal("Time stutters. You are where you were.")
                .withStyle(ChatFormatting.DARK_AQUA, ChatFormatting.ITALIC));
        w.reveal(this);
    }

    private void schedule(Wielder w, long now) {
        int seconds = minSeconds + w.player().getRandom().nextInt(Math.max(1, maxSeconds - minSeconds + 1));
        // From the inventory it comes rarer.
        seconds = Math.round(seconds / Math.max(.25f, w.strength()));
        w.state().putLong(NEXT, now + seconds * 20L);
    }
}
