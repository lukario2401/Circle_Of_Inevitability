package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Statue;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import java.util.*;

/** Key 7, Envy and Reason (Sequence 1): Envy, What You Have, the Envious Things, Heartless, Dominate. */
final class PatriarchLeviathan {

    static final int ENVY_TICKS = 300, HAVE_TICKS = 400;

    private record Envy(LivingEntity caster, long until) {}

    private static final List<Envy> ENVIES = new ArrayList<>();
    private static final Map<LivingEntity, Long> HAVING = new HashMap<>();
    private static final Identifier HAVE = Identifier.fromNamespaceAndPath("circle_of_inevitability", "patriarch_have");
    private static final Identifier HOLLOW = Identifier.fromNamespaceAndPath("circle_of_inevitability", "patriarch_heartless");
    private static final List<Holder<Attribute>> COVETED = List.of(Attributes.MAX_HEALTH, Attributes.ARMOR, Attributes.ATTACK_DAMAGE, Attributes.MOVEMENT_SPEED);

    record Hollow(boolean friend, long until, LivingEntity who) {}

    static final Map<UUID, Hollow> HEARTLESS = new HashMap<>();

    /** A contest of eyes: whoever is struck first loses. */
    static final class Contest {
        final LivingEntity caster, other;
        LivingEntity loser;

        Contest(LivingEntity caster, LivingEntity other) {
            this.caster = caster;
            this.other = other;
        }
    }

    static final List<Contest> CONTESTS = new ArrayList<>();

    private PatriarchLeviathan() {}

    // ---- Envy

    static AbilityWheel.Result envy(ServerPlayer player, ServerLevel sl) {
        if (hostiles(player, sl).isEmpty()) return Patriarch.refuse(player, "There is nobody to envy anybody.");
        ENVIES.removeIf(one -> one.caster == player);
        ENVIES.add(new Envy(player, sl.getGameTime() + ENVY_TICKS));
        PatriarchFx.on(sl, "envy_eye", player, 1.6, 40);
        Spells.sound(sl, player.position(), SoundEvents.ELDER_GUARDIAN_CURSE, 0.6f, 0.6f);
        return AbilityWheel.Result.DONE;
    }

    private static List<LivingEntity> hostiles(LivingEntity caster, ServerLevel sl) {
        return Spells.enemiesAround(caster, sl, caster.position(), 48);
    }

    /** A player under Envy does 40% less while somebody near them has more health. */
    static float envious(LivingEntity attacker) {
        if (!(attacker instanceof Player) || ENVIES.isEmpty()) return 1f;
        for (Envy one : ENVIES) {
            if (one.until <= attacker.level().getGameTime() || !Spells.isEnemy(one.caster, attacker) || attacker.distanceToSqr(one.caster) > 48 * 48) continue;
            if (!attacker.level().getEntitiesOfClass(LivingEntity.class, attacker.getBoundingBox().inflate(16),
                    other -> other != attacker && other.isAlive() && other.getHealth() > attacker.getHealth()).isEmpty()) return 0.6f;
        }
        return 1f;
    }

    private static void envySecond() {
        for (Envy one : List.copyOf(ENVIES)) {
            if (!(one.caster.level() instanceof ServerLevel sl) || !one.caster.isAlive() || one.until <= sl.getGameTime()) {
                ENVIES.remove(one);
                continue;
            }
            List<LivingEntity> all = new ArrayList<>(hostiles(one.caster, sl));
            all.sort(Comparator.comparingDouble((LivingEntity e) -> e.getHealth()).reversed());
            for (LivingEntity each : all) {
                NoHeal.apply(each, 25);
                if (!(each instanceof Mob mob) || all.size() < 2) continue;
                LivingEntity envied = all.get(0) == each ? all.get(1) : all.get(0);
                Taunt.apply(mob, envied, 25);
            }
            if (!all.isEmpty()) PatriarchFx.on(sl, "envy_eye", all.get(0), 1.3, 22);
        }
    }

    // ---- What You Have

    static AbilityWheel.Result whatYouHave(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 32);
        if (target == null) return Patriarch.refuse(player, "There is nobody who has anything.");
        take(player, target, Spells.isBoss(target) ? 0.5 : 1.0);
        PatriarchFx.on(sl, "swap", player, 1.0, 30);
        PatriarchFx.on(sl, "swap", target, 1.0, 30);
        Spells.sound(sl, player.position(), SoundEvents.ILLUSIONER_CAST_SPELL, 1f, 0.6f);
        return AbilityWheel.Result.DONE;
    }

    /** For 20 seconds you have the better of the two, it has the worse. */
    static void take(LivingEntity caster, LivingEntity target, double share) {
        restore(caster);
        restore(target);
        for (Holder<Attribute> attribute : COVETED) {
            AttributeInstance mine = caster.getAttribute(attribute), theirs = target.getAttribute(attribute);
            if (mine == null || theirs == null) continue;
            double difference = (theirs.getValue() - mine.getValue()) * share;
            if (difference <= 0) continue;
            mine.addOrUpdateTransientModifier(new AttributeModifier(HAVE, difference, AttributeModifier.Operation.ADD_VALUE));
            theirs.addOrUpdateTransientModifier(new AttributeModifier(HAVE, -difference, AttributeModifier.Operation.ADD_VALUE));
        }
        if (target.getHealth() > target.getMaxHealth()) target.setHealth(target.getMaxHealth());
        MobEffectInstance best = null;
        for (MobEffectInstance effect : target.getActiveEffects())
            if (effect.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL && (best == null || effect.getAmplifier() > best.getAmplifier())) best = effect;
        if (best != null) {
            caster.addEffect(new MobEffectInstance(best.getEffect(), Math.min(HAVE_TICKS, Math.max(1, best.getDuration())), best.getAmplifier()));
            target.removeEffect(best.getEffect());
        }
        HAVING.put(caster, caster.level().getGameTime() + HAVE_TICKS);
        HAVING.put(target, target.level().getGameTime() + HAVE_TICKS);
    }

    private static void restore(LivingEntity one) {
        for (Holder<Attribute> attribute : COVETED) {
            AttributeInstance instance = one.getAttribute(attribute);
            if (instance != null) instance.removeModifier(HAVE);
        }
        if (one.getHealth() > one.getMaxHealth()) one.setHealth(one.getMaxHealth());
    }

    // ---- Envious Things

    static AbilityWheel.Result openThings(ServerPlayer player, ServerLevel sl) {
        Patriarch.THING_KEY.open(player);
        return AbilityWheel.Result.FREE;
    }

    static AbilityWheel.Result thing(ServerPlayer player, ServerLevel sl, EnviousThing thing) {
        LivingEntity target = Spells.aimEnemy(player, sl, 32);
        if (target == null && thing.id().equals("hourglass")) {
            target = Spells.aimAlly(player, sl, 32);
            if (target == null) target = player;
        }
        if (target == null) return Patriarch.refuse(player, "There is nothing to envy.");
        if (!thing.act().on(player, sl, target)) return Patriarch.refuse(player, "There is nothing there that envies.");
        Spells.sound(sl, target.position(), SoundEvents.EVOKER_PREPARE_WOLOLO, 1f, 0.7f);
        return AbilityWheel.Result.DONE;
    }

    // ---- Heartless

    static AbilityWheel.Result heartless(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 32);
        boolean friend = target == null;
        if (friend) {
            target = Spells.aimAlly(player, sl, 32);
            if (target == null) target = player;
        }
        int ticks = friend ? 600 : Spells.isBoss(target) ? 80 : target instanceof Player ? 100 : 240;
        hollow(target, friend, ticks);
        PatriarchFx.on(sl, "heartless", target, 0.8, 40);
        Spells.sound(sl, target.position(), SoundEvents.BEACON_DEACTIVATE, 1f, 0.5f);
        return AbilityWheel.Result.DONE;
    }

    static void hollow(LivingEntity one, boolean friend, int ticks) {
        HEARTLESS.put(one.getUUID(), new Hollow(friend, one.level().getGameTime() + ticks, one));
        Craving.clear(one);
        AttributeInstance armor = one.getAttribute(Attributes.ARMOR);
        if (armor != null && !friend) armor.addOrUpdateTransientModifier(new AttributeModifier(HOLLOW, -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    static boolean feelsNothing(LivingEntity one) {
        Hollow hollow = HEARTLESS.get(one.getUUID());
        return hollow != null && hollow.friend && hollow.until > one.level().getGameTime();
    }

    private static void heartlessSecond() {
        for (Iterator<Hollow> all = HEARTLESS.values().iterator(); all.hasNext(); ) {
            Hollow one = all.next();
            if (one.who.isRemoved() || !one.who.isAlive() || one.who.level().getGameTime() >= one.until) {
                AttributeInstance armor = one.who.getAttribute(Attributes.ARMOR);
                if (armor != null) armor.removeModifier(HOLLOW);
                all.remove();
                continue;
            }
            if (one.friend) {
                for (Holder<net.minecraft.world.effect.MobEffect> fear : List.of(MobEffects.NAUSEA, MobEffects.DARKNESS, MobEffects.BLINDNESS))
                    one.who.removeEffect(fear);
                Craving.clear(one.who);
            } else NoHeal.apply(one.who, 25);
        }
    }

    // ---- Dominate

    static AbilityWheel.Result dominate(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 32);
        if (target == null) return Patriarch.refuse(player, "There is nobody to kneel.");
        boolean beyonder = target instanceof Mob mob ? Beyonders.isBeyonder(mob) : SequenceGap.sequenceOf(target) < SequenceGap.NO_PATHWAY;
        int gap = SequenceGap.of(player, target);                               // above 0: you are the stronger
        if (!beyonder && !Spells.isBoss(target) && target instanceof Mob mob) {
            if (!Marionette.controlInGroup(mob, player, PatriarchCupid.FOREVER, PatriarchCupid.LOVE_GROUP, PatriarchCupid.LOVE_SLOTS))
                return Patriarch.refuse(player, "You have as many who serve you as you can keep.");
            PatriarchFx.on(sl, "dominate", mob, 1.2, 40);
        } else if (gap > 0 && !Spells.isBoss(target)) {
            if (target instanceof Mob mob) {
                if (!Marionette.controlInGroup(mob, player, 640, PatriarchCupid.LOVE_GROUP, PatriarchCupid.LOVE_SLOTS))
                    return Patriarch.refuse(player, "You have as many who serve you as you can keep.");
                Later.run(sl, 600, () -> {
                    if (Marionette.isMarionetteOf(mob, player)) Marionette.release(mob);
                });
                PatriarchFx.on(sl, "dominate", mob, 1.2, 40);
            } else kneel(sl, target, 100);
            OwnDesire.feed(player, Patriarch.LEVIATHAN, 60);
        } else {
            Contest contest = new Contest(player, target);
            CONTESTS.add(contest);
            Spells.face(target, player.getEyePosition());
            Spells.tell(player, Component.literal("A contest of eyes. Whoever is struck first kneels."));
            Spells.tell(target, Component.literal("A contest of eyes. Whoever is struck first kneels."));
            Later.run(sl, 60, () -> {
                CONTESTS.remove(contest);
                if (contest.loser != null && contest.loser.isAlive()) kneel(sl, contest.loser, 100);
            });
        }
        Spells.sound(sl, target.position(), SoundEvents.BELL_RESONATE, 1.5f, 0.5f);
        return AbilityWheel.Result.DONE;
    }

    static void kneel(ServerLevel sl, LivingEntity one, int ticks) {
        if (!Statue.hold(one, "patriarch_kneel", ticks, 0f)) return;
        if (one instanceof Mob mob) mob.setTarget(null);
        PatriarchFx.on(sl, "kneel_ring", one, 0.0, ticks);
    }

    static void struck(LivingEntity victim) {
        for (Contest contest : CONTESTS)
            if (contest.loser == null && (contest.caster == victim || contest.other == victim)) contest.loser = victim;
    }

    static void second() {
        envySecond();
        heartlessSecond();
        for (Iterator<Map.Entry<LivingEntity, Long>> all = HAVING.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<LivingEntity, Long> one = all.next();
            if (!one.getKey().isRemoved() && one.getKey().isAlive() && one.getKey().level().getGameTime() < one.getValue()) continue;
            restore(one.getKey());
            all.remove();
        }
    }

    static void forget(LivingEntity one) {
        ENVIES.removeIf(envy -> envy.caster == one);
        if (HAVING.remove(one) != null) restore(one);
        Hollow hollow = HEARTLESS.remove(one.getUUID());
        AttributeInstance armor = one.getAttribute(Attributes.ARMOR);
        if (hollow != null && armor != null) armor.removeModifier(HOLLOW);
        CONTESTS.removeIf(contest -> contest.caster == one || contest.other == one);
    }

    static void stops() {
        HAVING.keySet().forEach(PatriarchLeviathan::restore);
        HAVING.clear();
        ENVIES.clear();
        HEARTLESS.clear();
        CONTESTS.clear();
    }
}
