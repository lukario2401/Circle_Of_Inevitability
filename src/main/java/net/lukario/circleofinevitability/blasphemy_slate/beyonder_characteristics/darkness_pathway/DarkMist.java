package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.FalseName;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Taunt;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Dark Mist: nobody knows who is in it. The first blow out of it does double. From Sequence 2 on it stays behind as a lure, and you are not in it any more. */
final class DarkMist {

    static final double REACH = 16, FRIENDS = 32, WALKS_IN = 2.5, LURES = 24;
    static final int LASTS = 240, HORROR = 40;
    private static final String NAME = "?????";

    private static final class Mist {
        final LivingEntity by, who;
        final int sequence;
        final long until;
        @Nullable Mob lure;

        Mist(LivingEntity by, LivingEntity who, int sequence, long until) {
            this.by = by;
            this.who = who;
            this.sequence = sequence;
            this.until = until;
        }
    }

    private static final Map<UUID, Mist> MISTS = new HashMap<>();

    private DarkMist() {}

    static boolean isIn(LivingEntity who) { return MISTS.containsKey(who.getUUID()); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(player);
        LivingEntity friend = Spells.aimAlly(player, sl, REACH);
        closes(player, sl, friend != null ? friend : player, sequence);
        if (sequence == 0) {
            closes(player, sl, player, sequence);
            for (LivingEntity one : Spells.alliesAround(player, sl, player.position(), FRIENDS)) if (one != player && Spells.isFriend(player, one)) closes(player, sl, one, sequence);
        }
        return AbilityWheel.Result.DONE;
    }

    static void closes(LivingEntity by, ServerLevel sl, LivingEntity who, int sequence) {
        lifts(who);
        int ticks = DarknessPathway.grownTime(by, 4, LASTS);
        Mist mist = new Mist(by, who, sequence, sl.getGameTime() + ticks);
        MISTS.put(who.getUUID(), mist);
        for (Mob mob : LoseTrack.chasing(who, 32)) LoseTrack.forget(mob, who);
        if (sequence <= 2) {
            Concealment.hide(who, ticks);
            Mob lure = Construct.of(EntityTypes.ZOMBIE).health(20 + 10 * (2 - sequence)).lasts(ticks).steady().build(by, sl, who.position(), who.getYRot());
            if (lure != null) {
                WildSpirits.plain(lure);
                lure.setNoAi(true);
                mist.lure = lure;
            }
        } else {
            HiddenBody.hide(who, ticks);
            Unnoticed.hide(who, ticks);
            if (who instanceof ServerPlayer player) FalseName.show(player, NAME, ticks);
        }
        ConcealmentFx.mist(Eyes.all(sl), who, mist.lure == null ? ticks : 24, tag(who));
        if (mist.lure != null) {
            ConcealmentFx.mistStands(Eyes.all(sl), mist.lure, ticks, 0, tag(mist.lure));
            for (LivingEntity one : Spells.enemiesAround(by, sl, who.position(), LURES)) if (one instanceof Mob mob && !DarknessPathway.great(mob)) Taunt.apply(mob, mist.lure, 100);
        }
    }

    private static String tag(net.minecraft.world.entity.Entity who) { return DarknessPathway.tag("mist", who); }

    static void lifts(LivingEntity who) {
        Mist mist = MISTS.remove(who.getUUID());
        if (mist == null) return;
        HiddenBody.show(who);
        Unnoticed.end(who);
        if (Concealment.isHidden(who)) Concealment.reveal(who);
        if (who instanceof ServerPlayer player) FalseName.clear(player);
        if (!(who.level() instanceof ServerLevel sl)) return;
        ConcealmentFx.mistLifts(Eyes.all(sl), who, tag(who));
        if (mist.lure == null || !mist.lure.isAlive()) return;
        ConcealmentFx.mistLifts(Eyes.all(sl), mist.lure, tag(mist.lure));
        Construct.end(mist.lure);
    }

    /** The first blow out of it: twice as hard, three times from Sequence 2 on, 2 Tide, and it is over. */
    static float strikes(LivingEntity attacker, LivingEntity victim, float amount) {
        if (MISTS.isEmpty() || !(MISTS.get(attacker.getUUID()) instanceof Mist mist) || !(victim.level() instanceof ServerLevel sl)) return amount;
        ConcealmentFx.mistStrikes(Eyes.all(sl), attacker, victim, tag(attacker));
        Later.run(sl, 1, () -> {
            lifts(attacker);
            if (victim.isAlive()) Tide.raise(mist.by, victim, 2);
        });
        MISTS.put(attacker.getUUID(), new Mist(mist.by, attacker, 9, mist.until));                                        // one blow, even if it hits several times this tick
        MISTS.get(attacker.getUUID()).lure = mist.lure;
        return mist.sequence == 9 ? amount : amount * (mist.sequence <= 2 ? 3 : 2);
    }

    /** From Sequence 1 on whoever strikes at the mist has bad luck. */
    static void struck(LivingEntity victim, LivingEntity attacker) {
        if (MISTS.isEmpty()) return;
        for (Mist mist : MISTS.values()) if ((mist.lure == victim || mist.who == victim) && mist.sequence <= 1 && Spells.isEnemy(mist.by, attacker)) {
            Misfortune.add(attacker, mist.by, 2, Misfortune.MAX_LEVEL, 600);
            return;
        }
    }

    static void tick(long tick) {
        if (MISTS.isEmpty()) return;
        for (Mist mist : List.copyOf(MISTS.values())) {
            if (!mist.who.isAlive() || mist.who.isRemoved() || mist.who.level().getGameTime() >= mist.until) {
                lifts(mist.who);
                continue;
            }
            if (mist.sequence > 3 || tick % 10 != 0) continue;
            LivingEntity in = mist.lure != null && mist.lure.isAlive() ? mist.lure : mist.who;
            Vec3 at = in.position();
            for (LivingEntity one : Spells.enemiesAround(mist.by, (ServerLevel) in.level(), at, WALKS_IN)) {
                int ticks = DarknessPathway.holdFor(one, "mist", DarknessPathway.great(one) ? HORROR / 2 : HORROR);
                if (ticks > 0) Moods.horror(mist.by, one, HORROR);
            }
        }
    }

    static void stops() { MISTS.clear(); }
}
