package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Deafened;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Misfortune;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Requiem: you hum, and they are laid to rest. From Sequence 4 on a ball of the deepest darkness in which voices recite. */
final class Requiem {

    static final double REACH = 24, WIDE = 3, PRESENCE = 8, GLANCE = 48;
    static final int RESTS = 80, DEAD = 160, BALL = 160, HEALS = 200;
    private static final String PEACE = "darkness_at_peace";

    private Requiem() {}

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DarknessPathway.sequenceOf(player);
        double reach = DarknessPathway.grownReach(player, 6, REACH);
        LivingEntity target = Spells.aimEnemy(player, sl, reach);
        if (target == null && Spells.aimAlly(player, sl, reach) instanceof LivingEntity friend && friend != player) {
            soothes(player, sl, friend);
            return AbilityWheel.Result.DONE;
        }
        if (target == null && sequence > 4) return DarknessPathway.refuse(player, "Look at an enemy within " + (int) reach + " blocks, or at a friend.");
        if (sequence > 4) {
            SpiritsFx.requiem(Eyes.all(sl), player, target, WIDE);
            for (LivingEntity one : Spells.enemiesAround(player, sl, target.position(), WIDE)) rests(player, sl, one);
            return AbilityWheel.Result.DONE;
        }
        ball(player, sl, sequence == 0 ? player.position() : target != null ? target.position() : Spells.aimGround(player, sl, reach), sequence);
        return AbilityWheel.Result.DONE;
    }

    /** You put out a point of light. Whoever is in it is laid to rest once, and the water rises on everybody. */
    static void ball(LivingEntity you, ServerLevel sl, Vec3 at, int sequence) {
        double radius = sequence == 0 ? GLANCE : sequence <= 3 ? 16 : 8;
        SpiritsFx.requiemBall(Eyes.all(sl), you, at.add(0, 1, 0), radius, BALL, DarknessPathway.tag("requiem", you));
        Set<UUID> laid = new HashSet<>();
        Later.run(sl, SpiritsFx.POINT_OUT, () -> Later.repeat(sl, 10, BALL, tick -> {
            if (!you.isAlive() || you.level() != sl) return false;
            for (LivingEntity one : Spells.enemiesAround(you, sl, at, radius)) {
                if (laid.add(one.getUUID())) rests(you, sl, one);
                if (tick % 20 == 0) Tide.raise(you, one, 1);
            }
            return true;
        }));
    }

    /** They stand still, are Calm and sense nothing. The undead and spirits rest twice as long, and leave you alone afterwards. */
    static boolean rests(LivingEntity you, ServerLevel sl, LivingEntity one) {
        int sequence = DarknessPathway.sequenceOf(you);
        BodyKind kind = BodyKind.of(one);
        boolean dead = kind == BodyKind.UNDEAD || kind == BodyKind.SPIRIT;
        int ticks = dead ? DEAD : RESTS;
        if (sequence <= 5) ticks += 20 * Spirits.out(you).size();
        ticks = DarknessPathway.hold(you, one, "requiem", 6, ticks);
        if (ticks == 0) return false;
        int rests = ticks;
        SpiritsFx.atRest(Eyes.all(sl), one, ticks, DarknessPathway.tag("rests", one));
        Root.applyOwned(one, "darkness_requiem", ticks, Set.of(RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK, RootRestriction.ABILITIES));
        Moods.calm(you, one, DarknessPathway.great(one) ? ticks * 2 : ticks);                                              // the half for players and bosses is in 'ticks' already
        Blind.apply(one, ticks);
        Deafened.apply(one, ticks);
        if (one instanceof Mob mob) {
            mob.setTarget(null);
            mob.setLastHurtByMob(null);
            if (dead) {
                if (you instanceof ServerPlayer player && mob.getPersistentData().getStringOr(PEACE, "").isEmpty()) net.lukario.circleofinevitability.advancing.Acting.did(player, "laid_to_rest");
                Provoked.forgive(mob, you);
                mob.getPersistentData().putString(PEACE, sequence <= 4 && kind == BodyKind.SPIRIT ? "all" : you.getUUID().toString());
            }
        }
        if (sequence <= 1) for (int i = 0; i < Math.min(4, rests / 20); i++) Later.run(sl, 20 * i + 1, () -> { if (one.isAlive()) Curse.gives(you, one, 1, Misfortune.MAX_LEVEL); });
        return true;
    }

    /** It has been laid to rest: it leaves you alone until you strike it, and from Sequence 4 on everybody. */
    static boolean atPeace(LivingEntity mob, LivingEntity who) {
        String peace = mob.getPersistentData().getStringOr(PEACE, "");
        return !peace.isEmpty() && (peace.equals("all") || peace.equals(who.getUUID().toString()) && !Provoked.within(mob, who, 72000));
    }

    static void soothes(LivingEntity you, ServerLevel sl, LivingEntity friend) {
        if (you instanceof ServerPlayer player && (friend.getHealth() < friend.getMaxHealth() || Madness.get(friend) > 0 || Fear.isAfraid(friend))) net.lukario.circleofinevitability.advancing.Acting.did(player, "friend_soothed");
        SpiritsFx.requiem(Eyes.all(sl), you, friend, WIDE);
        Fear.end(friend);
        Moods.ends(friend);
        Madness.reduce(friend, 1);
        net.lukario.circleofinevitability.status.Taunt.remove(friend);
        if (friend instanceof Mob mob) mob.setTarget(null);
        Later.repeat(sl, 20, HEALS, tick -> {
            if (!friend.isAlive()) return false;
            Healing.apply(you, friend, DarknessPathway.grown(you, 6, 1));
            return true;
        });
    }

    /** From Sequence 2 on your presence is enough: whoever comes near and has not struck you is laid to rest. */
    static void presence(ServerPlayer you, ServerLevel sl) {
        if (DarknessPathway.sequenceOf(you) > 2 || you.isSpectator() || DreamWalk.walks(you)) return;
        for (LivingEntity one : Spells.enemiesAround(you, sl, you.position(), PRESENCE)) if (!Provoked.within(one, you, 600) && !Provoked.within(you, one, 600) && !Moods.isMoved(one)) rests(you, sl, one);
    }
}
