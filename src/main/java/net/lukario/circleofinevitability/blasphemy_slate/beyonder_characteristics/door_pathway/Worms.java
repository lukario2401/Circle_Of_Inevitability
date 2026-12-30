package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Passages;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StandBack;
import net.lukario.circleofinevitability.menu.GrowthList;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Blind;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What a demigod's body is made of (Worms of Star), and what their eyes see (Starry eyes). */
final class Worms {

    /** Ticks until they can be killed for good no longer, and how much of them comes back. */
    static final GrowthList.Numbers RESTS = GrowthList.from(4, 12000, 9600, 7200, 4800, 2400), BACK = GrowthList.from(4, .3, .3, .5, .5, 1);
    static final float MIND = .25f;
    static final double GLIMMER = 24;
    private static final String RESTED = "door_worms_rest";
    private static final List<Holder<MobEffect>> VEILS = List.of(MobEffects.BLINDNESS, MobEffects.DARKNESS, MobEffects.NAUSEA);
    /** How long each has been unable to see. */
    private static final Map<UUID, Integer> VEILED = new HashMap<>();

    private Worms() {}

    /** Attacks on the mind are shared out among them: fear and hesitation. */
    static void init() {
        Fear.addDurationScale(one -> DoorPathway.isDoor(one, 4) ? MIND : 1);
        Falter.addDurationScale(one -> DoorPathway.isDoor(one, 4) ? MIND : 1);
    }

    private static long now(ServerPlayer player) { return player.level().getServer().overworld().getGameTime(); }

    static int rests(ServerPlayer player) { return (int) Math.max(0, Kept.of(player).getLongOr(RESTED, 0) - now(player)); }

    /** A blow that would have killed them: they are gone, and gather at the nearest standing Door. */
    static boolean saves(ServerPlayer player, DamageSource source, ServerLevel sl) {
        if (!DoorPathway.isDoor(player, 4) || rests(player) > 0) return false;
        Passages.Passage door = null;
        for (Passages.Passage one : StandingDoors.of(player)) if (one.level == sl && (door == null || one.at.distanceToSqr(player.position()) < door.at.distanceToSqr(player.position()))) door = one;
        if (door == null || !DeathSaves.allowed(player, source, true)) return false;
        Vec3 spot = StandBack.spotNear(player, door.at.add(door.front()));
        if (spot == null || !DeathSaves.spend(player)) return false;
        int sequence = DoorPathway.sequenceOf(player);
        Kept.of(player).putLong(RESTED, now(player) + RESTS.intAt(sequence));
        Eyes eyes = Eyes.all(sl);
        ConcealmentFx.worms(eyes, player);
        StandBack.up(player, BACK.floatAt(sequence), StandBack.GRACE);
        DoorLocks.moves(player, () -> Blink.blinks(player, sl, spot));
        Invulnerable.grant(player, ConcealmentFx.GATHERED + 10);
        HiddenBody.hide(player, ConcealmentFx.GATHERED);
        ConcealmentFx.wormsGather(eyes, spot, door.yaw);
        player.sendOverlayMessage(Component.literal("Your Worms of Star gather. They rest for " + RESTS.intAt(sequence) / 1200 + " minutes."));
        return true;
    }

    // ---------- Starry eyes ----------

    static void eyes(ServerPlayer player, ServerLevel sl, int sequence) {
        boolean veiled = Blind.isBlind(player) || VEILS.stream().anyMatch(player::hasEffect);
        int ticks = veiled ? VEILED.merge(player.getUUID(), 1, Integer::sum) : 0;
        if (!veiled) VEILED.remove(player.getUUID());
        else if (ticks > 20 || sequence <= 2) {
            Blind.remove(player);
            VEILS.forEach(player::removeEffect);
            VEILED.remove(player.getUUID());
        }
        if (sequence <= 2 && player.tickCount % 40 == 0) Spells.keepEffect(player, MobEffects.NIGHT_VISION, 0, 260);
        if (player.tickCount % 10 != 0) return;
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(GLIMMER), one -> one != player && one.isAlive() && !one.isSpectator() && (one.isInvisible() || Concealment.isHidden(one)))) {
            FormsFx.glimmers(player, one);
            if (one.isInvisible() && !Concealment.isHidden(one)) EntitySight.show(player, one, 15);
        }
    }

    static void forget(UUID who) { VEILED.remove(who); }
}
