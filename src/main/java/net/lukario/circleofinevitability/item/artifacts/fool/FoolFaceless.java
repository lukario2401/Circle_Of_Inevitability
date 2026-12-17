package net.lukario.circleofinevitability.item.artifacts.fool;

import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;

import java.util.List;

/**
 * Faceless (Sequence 6): out of sight, the wearer has no face to remember. A mob chasing them that cannot see them for
 * FORGET_SECONDS in a row forgets them (LoseTrack.forget: no target, no anger, its path dropped) and for FORGOTTEN_TICKS
 * does not know them: it will not pick them again unless they hurt it or walk up within RECOGNIZE_WITHIN blocks in its
 * sight. Bosses (Spells.isBoss) are not fooled.
 */
public final class FoolFaceless extends FoolPassive {
    public static final int SEQUENCE = 6;
    /** Seconds out of a chasing mob's sight before it forgets you. */
    public static final int FORGET_SECONDS = 3;
    /** How long a mob that forgot you does not know you. */
    public static final int FORGOTTEN_TICKS = 20 * 10;
    /** Within this many blocks, in its sight, it knows you again. */
    public static final double RECOGNIZE_WITHIN = 3;
    /** Blocks within which chasing mobs are watched. */
    public static final double RADIUS = 48;
    /** Bosses are never fooled. */
    public static final boolean FOOLS_BOSSES = false;

    FoolFaceless() {
        super(SEQUENCE);
    }

    @Override
    public Component describe() {
        return Component.literal("Faceless: a mob that loses sight of you for " + FORGET_SECONDS
                + " s forgets who you are and stops chasing you" + (FOOLS_BOSSES ? "." : " (bosses are not fooled)."));
    }

    @Override
    public void second(Wielder w) {
        ServerPlayer player = w.player();
        List<Mob> chasing = LoseTrack.chasing(player, RADIUS);
        LoseTrack.keepUnseen(player, chasing);
        boolean forgotOne = false;
        for (Mob mob : chasing) {
            if (!FOOLS_BOSSES && Spells.isBoss(mob)) continue;
            if (LoseTrack.countUnseen(player, mob) < FORGET_SECONDS) continue;
            forget(player, mob);
            forgotOne = true;
        }
        if (forgotOne) w.reveal(this);
    }

    @Override
    public void idle(Wielder w) {
        LoseTrack.resetUnseen(w.player());
    }

    /** 'mob' forgets 'player' and does not know them for FORGOTTEN_TICKS, with a puff where its eyes are. */
    static void forget(ServerPlayer player, Mob mob) {
        LoseTrack.forget(mob, player);
        LoseTrack.ignore(mob, player, FORGOTTEN_TICKS, RECOGNIZE_WITHIN);
        player.level().sendParticles(ParticleTypes.POOF, mob.getX(), mob.getEyeY() + .3, mob.getZ(), 3, .15, .1, .15, .005);
        Spells.sound(player.level(), mob.position(), SoundEvents.ITEM_PICKUP, .25f, .5f);
    }
}
