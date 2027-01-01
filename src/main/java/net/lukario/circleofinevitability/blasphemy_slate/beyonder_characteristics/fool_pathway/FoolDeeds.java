package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.advancing.Acting;
import net.lukario.circleofinevitability.combat.Guise;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.Fear;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Acting: what a Fool does that digests the potion. The numbers are in data/.../acting/fool.json; each method here says one of its deeds (Acting.did), from the code that sees it happen. */
final class FoolDeeds {

    static final double BESIDE = 4, FAR = 32, HEARS = 16;
    static final int DAY = 24000, TOWN = 12, LOOKS = 200, WATCHERS = 3;
    private static final Until FELT = new Until();
    /** How long the town of somebody has gone about its life already. Not saved. */
    private static final Map<UUID, Integer> QUIET = new HashMap<>();

    private FoolDeeds() {}

    private static boolean person(LivingEntity one) { return one instanceof ServerPlayer player ? !player.isSpectator() : one instanceof AbstractVillager; }

    /** 9: for somebody who stands beside you. */
    static void asks(ServerPlayer you) { if (!you.level().getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(BESIDE), one -> one != you && one.isAlive() && person(one)).isEmpty()) Acting.did(you, "asked_for_another"); }

    /** 9: it was about to hit you, and it did not. */
    static void warned(ServerPlayer you, ServerLevel sl, int ticks) {
        if (FELT.is(you)) return;
        FELT.set(you, ticks + 40);
        int hurt = you.getLastHurtByMobTimestamp();
        float health = you.getHealth();
        Later.run(sl, ticks + 10, () -> { if (you.isAlive() && you.getLastHurtByMobTimestamp() == hurt && you.getHealth() >= health) Acting.did(you, "danger_in_time"); });
    }

    /** 8. */
    static void smiles(ServerPlayer you) { if (you.getHealth() < you.getMaxHealth() / 3) Acting.did(you, "smiled_hurt"); }

    /** 8: somebody strikes what they take for you. */
    static void imageStruck(Lies.Lie lie, LivingEntity attacker) { if (lie.you instanceof ServerPlayer you && lie.body != null && lie.body != you && !Puppets.is(lie.body) && Spells.isEnemy(you, attacker)) Acting.did(you, "image_struck"); }

    /** 7: never perform unprepared. */
    static void reveals(ServerPlayer you, LivingEntity target) {
        long watch = you.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(Reveal.WATCH), one -> one != you && one != target && one.isAlive() && one.hasLineOfSight(target)).size();
        if (watch < WATCHERS) return;
        Acting.did(you, "reveal_watched");
        if (Figurines.inSleeve(you) > 0) Acting.did(you, "reveal_prepared");
    }

    /** 6: a trade, a talk, a night in their house. Each face counts once a day. */
    static void takenForAnother(ServerPlayer you) {
        if (!TakeAFace.wears(you) || !(Guise.of(you) instanceof Guise.Look look)) return;
        String key = "fool_face_day_" + look.key();
        long day = you.level().getServer().overworld().getGameTime() / DAY;
        if (Kept.of(you).getLongOr(key, -1) == day) return;
        Kept.of(you).putLong(key, day);
        Acting.did(you, "taken_for_another");
    }

    /** 6: you say something, and somebody hears it. */
    static void talks(ServerPlayer you) { if (TakeAFace.wears(you)) for (ServerPlayer one : you.level().players()) if (one != you && one.distanceTo(you) <= HEARS) takenForAnother(you); }

    /** 5: one of your puppets has defeated an enemy, and you were far away. */
    static void died(LivingEntity victim, @Nullable LivingEntity killer) { if (Puppets.master(killer) instanceof ServerPlayer you && victim != you && Spells.isEnemy(you, victim) && (you.level() != victim.level() || you.distanceTo(victim) > FAR)) Acting.did(you, "puppet_far_kill"); }

    /** 4: it is afraid and runs, and it does not know that it is you. */
    private static void runs(ServerPlayer you, ServerLevel sl) {
        for (Mob one : sl.getEntitiesOfClass(Mob.class, you.getBoundingBox().inflate(FAR), one -> one.isAlive() && Spells.isEnemy(you, one) && (Fear.isAfraid(one) || FalseThought.thinksNow(one) != null))) {
            if (one.getTarget() == you || one.getKnownMovement().horizontalDistanceSqr() < .005 || Fear.isAfraid(one) && Fear.sourceOf(one) == you && one.hasLineOfSight(you) && Guise.of(you) == null && !GoUnseen.is(you)) continue;
            Acting.did(you, "ran_unknowing");
            return;
        }
    }

    /** 2. */
    static void fulfils(ServerPlayer you, LivingEntity one, int worth) { if (one != you) for (int i = 0; i < worth; i++) Acting.did(you, "wish_fulfilled"); }

    /** 1: the town goes about its life, and nobody has noticed anything. */
    private static void town(ServerPlayer you) {
        long peace = Puppets.of(you).stream().filter(one -> Orders.of(one) == ThreadsFx.Order.WORK && one.getLastHurtByMob() == null).count();
        if (peace < TOWN) QUIET.remove(you.getUUID());
        else if (QUIET.merge(you.getUUID(), LOOKS, Integer::sum) >= DAY) {
            QUIET.remove(you.getUUID());
            Acting.did(you, "puppet_town_day");
        }
    }

    /** 1: somebody wanted to know something about you and learnt nothing. */
    static void misread(ServerPlayer you) { if (FoolPathway.sequenceOf(you) == 1) Acting.did(you, "divination_failed"); }

    static void tick(ServerPlayer you, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(you);
        if (sequence == 4 && you.tickCount % 20 == 7) runs(you, sl);
        if (sequence == 1 && you.tickCount % LOOKS == 7) town(you);
    }

    /** Something has come out of the ground under somebody's brush: an egg that nobody has seen for ages, or a pottery sherd. */
    static void dugUp(ItemEntity item, ServerLevel sl) {
        boolean sherd = item.getItem().is(net.minecraft.tags.ItemTags.DECORATED_POT_SHERDS), egg = item.getItem().is(Items.SNIFFER_EGG);
        if (!sherd && !egg || item.tickCount > 1) return;
        for (ServerPlayer one : sl.getEntitiesOfClass(ServerPlayer.class, new AABB(item.blockPosition()).inflate(6), one -> one.isUsingItem() && one.getUseItem().is(Items.BRUSH))) {
            if (sherd) Acting.did(one, "sherd_dug_up");
            else item.setItem(FoolRituals.dugUp(item.getItem().copy(), one));
            return;
        }
    }

    static void forget(UUID who) { QUIET.remove(who); }

    static void stops() {
        QUIET.clear();
        FELT.clear();
    }
}
