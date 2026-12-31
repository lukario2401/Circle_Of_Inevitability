package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.advancing.Acting;
import net.lukario.circleofinevitability.advancing.Milestones;
import net.lukario.circleofinevitability.combat.Guise;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What a Fool has done that counts: for acting (data/.../acting/fool.json) and for the rituals (FoolRituals). What happens in one moment and needs no
 * looking says Acting.did where it happens.
 */
final class FoolDeeds {

    static final double BESIDE = 5, WATCH = 32, AUDIENCE = 16, ELSEWHERE = 32, LIE = 16;
    static final int TOWN = 12, WHOLE_DAY = 1200, WATCHING = 8, SOMEBODY = 3, DAY = 24000;
    static final String PERFORMED = "fool_performed", FOOLED = "fool_fooled", ONCE = "fool_fooled_once", TOWN_DAY = "fool_town_seconds", FACE_DAYS = "fool_face_days";

    private static final Map<UUID, Integer> FELT = new HashMap<>();

    private FoolDeeds() {}

    static void init() {
        Information.addFailedListener((reader, target) -> { if (target instanceof ServerPlayer you && FoolPathway.isFool(you, 1) && reader instanceof LivingEntity who && who != you && !Spells.isFriend(you, who)) Acting.did(you, "divination_failed"); });
    }

    // ---------- 9 and 8 ----------

    /** Somebody stands beside them while the coin falls. */
    static void asked(ServerPlayer you) {
        if (!you.level().getEntitiesOfClass(LivingEntity.class, you.getBoundingBox().inflate(BESIDE), one -> one != you && one.isAlive() && !one.isSpectator() && (one instanceof Player || one instanceof AbstractVillager) && !Puppets.is(one)).isEmpty()) Acting.did(you, "asked_for_somebody");
    }

    /** They were warned of a blow: two seconds later nothing has hurt them. */
    static void warned(ServerPlayer you) {
        if (FELT.containsKey(you.getUUID())) return;
        FELT.put(you.getUUID(), you.tickCount);
        int invulnerable = you.getLastHurtByMobTimestamp();
        float health = you.getHealth();
        Later.run(you.level(), 40, () -> {
            FELT.remove(you.getUUID());
            if (you.isAlive() && you.getHealth() >= health && you.getLastHurtByMobTimestamp() == invulnerable) Acting.did(you, "danger_felt");
        });
    }

    static void smiles(LivingEntity you) { if (you instanceof ServerPlayer player && player.getHealth() < player.getMaxHealth() / 3) Acting.did(player, "smiled_hurt"); }

    static void imageStruck(LivingEntity you) { if (you instanceof ServerPlayer player) Acting.did(player, "image_struck"); }

    // ---------- 7 to 4 ----------

    /** Everybody who can see it and is neither the target nor held on your threads. */
    static int watching(LivingEntity you, ServerLevel sl, Entity what, double blocks, boolean people) {
        return sl.getEntitiesOfClass(LivingEntity.class, what.getBoundingBox().inflate(blocks), one -> one != you && one != what && one.isAlive() && !one.isSpectator() && !Puppets.is(one) && Lies.is(one) == null
                && (!people || one instanceof Player || one instanceof AbstractVillager) && one.hasLineOfSight(what)).size();
    }

    static void reveals(LivingEntity you, ServerLevel sl, LivingEntity target) {
        if (!(you instanceof ServerPlayer player) || watching(you, sl, target, AUDIENCE, false) < SOMEBODY) return;
        Acting.did(player, "watched_reveal");
        if (Figurines.inSleeve(player) > 0) Acting.did(player, "prepared_reveal");
    }

    /** They were taken for whoever they look like. Each face counts once a day. */
    static void taken(ServerPlayer you) {
        if (!FoolPathway.isFool(you, 6) || !TakeAFace.wears(you) || !(Guise.of(you) instanceof Guise.Look look)) return;
        CompoundTag kept = Kept.of(you).getCompoundOrEmpty(FACE_DAYS).copy();
        long today = you.level().getServer().overworld().getGameTime() / DAY;
        for (String key : List.copyOf(kept.keySet())) if (kept.getLongOr(key, 0) != today) kept.remove(key);
        if (kept.contains(look.key())) return;
        kept.putLong(look.key(), today);
        Kept.of(you).put(FACE_DAYS, kept);
        Acting.did(you, "taken_for_another");
    }

    /** They run, and do not know from what. */
    static void ran(LivingEntity you, LivingEntity who) { if (you instanceof ServerPlayer player && who.isAlive() && who.getLastHurtByMob() != you) Acting.did(player, "ran_from_nothing"); }

    // ---------- somebody dies ----------

    static void dies(LivingEntity victim, @Nullable LivingEntity killer, ServerLevel sl) {
        if (killer == null) return;
        if (Puppets.master(killer) instanceof ServerPlayer you) {
            if (Spells.isEnemy(you, victim) && (you.level() != sl || you.distanceTo(victim) > ELSEWHERE)) Acting.did(you, "puppet_won");
            performs(you, victim, sl);
        } else if (Lies.is(killer) instanceof Lies.Lie lie && lie.body != lie.you && lie.you instanceof ServerPlayer you) performs(you, victim, sl);
        else if (killer instanceof ServerPlayer you && FoolPathway.isFool(you, 5) && Lies.of(you).stream().anyMatch(lie -> lie.isTrueFor(victim) && lie.sl == sl && lie.at().distanceTo(victim.position()) <= LIE)) performs(you, victim, sl);
    }

    /** A demigod dies before an audience. */
    private static void performs(ServerPlayer you, LivingEntity victim, ServerLevel sl) {
        if (!FoolPathway.isFool(you, 5) || !Spells.isBoss(victim) && SequenceGap.sequenceOf(victim) > 4) return;
        int watched = watching(you, sl, victim, WATCH, true);
        if (watched < WATCHING) {
            you.sendSystemMessage(Component.literal("A demigod has died in your performance, but only " + watched + " of " + WATCHING + " villagers and players were watching."));
            return;
        }
        Kept.of(you).putLong(PERFORMED, sl.getServer().overworld().getGameTime());
        if (FoolPathway.sequenceOf(you) == 5) you.sendSystemMessage(Component.literal("The curtain falls, and they applaud. For the next ten minutes this was your grand performance."));
    }

    // ---------- 3 and stronger ----------

    static void wish(ServerPlayer you, LivingEntity one, int worth) { if (one != you) for (int i = 0; i < worth; i++) Acting.did(you, "wish_fulfilled"); }

    /** Once a second: a town of puppets that lives. Whoever strikes one of them has noticed. */
    static void second(ServerPlayer you) {
        if (FoolPathway.sequenceOf(you) != 1) return;
        List<Mob> town = Puppets.of(you).stream().filter(one -> Orders.of(one) == ThreadsFx.Order.WORK).toList();
        CompoundTag kept = Kept.of(you);
        boolean noticed = town.size() < TOWN || town.stream().anyMatch(one -> one.hurtTime > 0 && one.getLastHurtByMob() != null);
        int seconds = noticed ? 0 : kept.getIntOr(TOWN_DAY, 0) + 1;
        if (seconds >= WHOLE_DAY) {
            seconds = 0;
            Acting.did(you, "puppet_town_day");
        }
        kept.putInt(TOWN_DAY, seconds);
    }

    // ---------- fooling the world once ----------

    /** Time, history or fate: 'what' is "time", "history" or "fate". The first one an Attendant fools is the one they will be strongest in. */
    static void fooled(@Nullable LivingEntity who, String what) {
        if (!(who instanceof ServerPlayer you) || FoolPathway.sequenceOf(you) != 1 || !FoolPathway.isFool(you, 1) || Milestones.has(you, ONCE)) return;
        Milestones.done(you, ONCE);
        Kept.of(you).putString(FOOLED, what);
        you.sendSystemMessage(Component.literal("You have fooled " + what + ". It has not noticed yet."));
    }

    /** What a Fool chose for the last ritual costs half and lasts half as long again. */
    static boolean chose(@Nullable LivingEntity who, String what) { return who instanceof Player you && what.equals(Kept.of(you).getStringOr(FOOLED, "")); }

    /** Runs 'lands', a blow of 'amount' that was meant for them and lands on 'other': did it kill in their place? */
    static void instead(LivingEntity you, LivingEntity other, float amount, Runnable lands) {
        boolean lethal = amount >= you.getHealth() + you.getAbsorptionAmount() && other != you && other.isAlive();
        lands.run();
        if (lethal && !other.isAlive()) fooled(you, "fate");
    }

    static void forget(UUID who) { FELT.remove(who); }

    static void stops() { FELT.clear(); }
}
