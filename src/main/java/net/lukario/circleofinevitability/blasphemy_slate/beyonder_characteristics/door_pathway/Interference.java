package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Unreadable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Interference: whoever asks the stars about you gets a wrong answer. */
final class Interference {

    static final int LASTS = 1200, DEMIGOD = 6000, FOUND_AGAIN = 100, UNSEEN = 1;
    static final double FRIENDS = 8, READ = 8;

    /** 'place': where the false trail leads, from Sequence 4 on. */
    private record Cover(ServerPlayer owner, long until, @Nullable Vec3 place) {}

    private static final Map<UUID, Cover> COVERED = new HashMap<>();
    private static final Map<UUID, Long> FOUND = new HashMap<>();

    private Interference() {}

    static void init() {
        Information.addMisreading((reader, target) -> {
            if (!(target instanceof LivingEntity one) || !covers(one) || reader instanceof LivingEntity friend && Spells.isFriend(one, friend)) return false;
            if (reader instanceof LivingEntity looker) looks(looker, one);
            return !(reader instanceof LivingEntity looker && DoorPathway.isDoor(looker, 1));                    // whoever holds Position is never wrong
        });
        Unreadable.addTurnedAwayListener((chooser, target) -> { if (chooser != null && target != null && covers(target)) looks(chooser, target); });
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player);
        int ticks = sequence <= 4 ? DEMIGOD : DoorPathway.grownTime(player, 7, LASTS);
        Vec3 place = sequence <= 4 ? Spells.aimGround(player, sl, 64) : null;
        if (place != null && place.distanceTo(player.position()) < 6) place = SafeSpots.randomStandSpot(sl, player.position(), 16, 32, sl.getRandom());
        covers(player, player, sl, ticks, place);
        if (sequence <= 5) for (LivingEntity friend : Spells.alliesAround(player, sl, player.position(), FRIENDS)) covers(friend, player, sl, ticks, place);
        if (place != null) {
            PositionFx.signpost(Eyes.only(player), place, player.getYRot(), Math.min(ticks, 1200), "door_signpost_" + player.getId());
            if (sequence <= 2) FalseBody.leave(player).stands().lasts(ticks).health(20).draws(32).most(24).onDestroyed(killer -> {
                if (killer != null && Spells.isEnemy(player, killer)) DoorLocks.open(player, killer, Authority.SPACE);
            }).at(sl, place);
        }
        return AbilityWheel.Result.DONE;
    }

    private static void covers(LivingEntity one, ServerPlayer owner, ServerLevel sl, int ticks, @Nullable Vec3 place) {
        COVERED.put(one.getUUID(), new Cover(owner, sl.getGameTime() + ticks, place));
        Unreadable.apply(one, ticks, Math.max(READ, 16));
        PositionFx.interference(Eyes.all(sl), one, Math.min(ticks, 100), "door_interference_" + one.getId());
    }

    static boolean covers(LivingEntity one) {
        Cover cover = COVERED.isEmpty() ? null : COVERED.get(one.getUUID());
        return cover != null && cover.until > one.level().getGameTime();
    }

    /** Where they seem to be for whoever asks: the end of the false trail, or somewhere. */
    static Vec3 seems(Entity one) {
        Cover cover = COVERED.get(one.getUUID());
        if (cover != null && cover.place != null) return cover.place;
        var random = one.level().getRandom();
        return one.position().add((random.nextDouble() - .5) * 600, 0, (random.nextDouble() - .5) * 600);
    }

    /** Somebody has looked for them: from Sequence 1 on whoever looks for you is found. */
    private static void looks(LivingEntity looker, LivingEntity one) {
        Cover cover = COVERED.get(one.getUUID());
        if (cover == null || looker == cover.owner || !(looker.level() instanceof ServerLevel sl) || !Spells.isEnemy(cover.owner, looker)) return;
        long now = sl.getGameTime();
        if (FOUND.getOrDefault(looker.getUUID(), 0L) > now) return;
        FOUND.put(looker.getUUID(), now + FOUND_AGAIN);
        net.lukario.circleofinevitability.advancing.Acting.did(cover.owner, "not_found");
        if (looker instanceof ServerPlayer player) PositionFx.misled(Eyes.only(player), player.getEyePosition().add(player.getLookAngle()));
        if (!DoorPathway.isDoor(cover.owner, 1)) return;
        PositionFx.foundOut(Eyes.only(cover.owner), looker, cover.owner);
        DoorLocks.open(cover.owner, looker, Authority.POSITION);
        Spells.tell(cover.owner, net.minecraft.network.chat.Component.literal(looker.getName().getString() + " is looking for you, at " + looker.blockPosition().toShortString() + "."));
    }

    /** Creatures forget you as soon as they do not see you. */
    static void second(ServerPlayer player, ServerLevel sl) {
        if (!COVERED.containsKey(player.getUUID())) return;
        if (!covers(player)) {
            COVERED.remove(player.getUUID());
            PositionFx.interferenceEnds(Eyes.all(sl), player, "door_interference_" + player.getId());
            return;
        }
        List<Mob> after = LoseTrack.chasing(player, 64);
        for (Mob mob : after) if (LoseTrack.countUnseen(player, mob) >= UNSEEN) {
            LoseTrack.forget(mob, player);
            Forgotten.apply(mob, player, 100);
        }
        LoseTrack.keepUnseen(player, after);
    }

    static void sweep(long now) {
        FOUND.values().removeIf(until -> until <= now);
        COVERED.values().removeIf(one -> one.until <= now - 40);
    }

    static void stops() {
        FOUND.clear();
        COVERED.clear();
    }
}
