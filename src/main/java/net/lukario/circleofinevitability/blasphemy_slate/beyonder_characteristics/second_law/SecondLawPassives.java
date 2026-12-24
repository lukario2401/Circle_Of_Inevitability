package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.SidePrompt;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.network.CSunLabelPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.ritual.Worship;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.EffectDuration;
import net.lukario.circleofinevitability.status.Falter;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What a Second Law Beyonder is without casting anything.
 *
 *   9 Disease Constitution   poison and hunger do not take, nor any Strain in a player, two more hearts, rotten food feeds the Colonies
 *   9 Contagious             whoever hits them by hand may catch the Strain (SecondLawCore)
 *   8 Eloquence              cheaper trades (SequencePassives); healing given to others is weaker (SecondLawOffice)
 *   7 Corruption Aura        SecondLawCorruption
 *   6 Nose for Sickness      every sick creature near shows through walls, with its stage and its Rot
 *   5 Embodiment             a killing blow costs Colonies instead (SecondLawBodies)
 *   4 Partial Godhood        more health, Resistance, and arrows and thrown things hit them weaker
 *   3 Prayers                whoever prays to the Monarch of Decay near is heard, and can be answered
 *   3 Sudden Onset           the Strain may skip Incubation (Cases)
 *   2 Out of Step            enemies near are slow, and what is put on them runs out in half the time
 *   1 Most Terrible Pathogen only an equal purifier lowers the Rot they caused (SecondLawCore); nothing slows them
 *   0 Entropy                whatever an enemy does near them adds to its Rot
 *   0 Virus Incarnation      SecondLawBodies
 *
 * The Rot of whoever they look at shows by the hotbar from Sequence 9. The plain effects are in SequencePassives.
 */
final class SecondLawPassives implements SecondLawPart {

    static final int CONSTITUTION_HEALTH = 4, GODHOOD_HEALTH = 8;
    private static final Identifier CONSTITUTION_ID = Physique.id("second_law_constitution"), GODHOOD_ID = Physique.id("second_law_godhood");

    private static final double LOOK_RANGE = 48, LOOK_ANGLE = 6;
    private static final int LOOK_EVERY = 10, ROT_RGB = 0xB06A3A;
    private static final String ROT_HUD = "second_law_rot";

    static final double NOSE = 48;
    private static final int NOSE_SHOWN = 30;

    static final float SHOTS_LEFT = 0.75f;                      // of an arrow's or a thrown thing's damage

    static final double PRAYER_HEARING = 256;
    static final int PRAYER_COST = 1500, PRAYER_LEVELS = 5, PRAYER_TICKS = 1200;

    static final double OUT_OF_STEP = 12;
    static final float OUT_OF_STEP_HOLDS = 0.5f;

    static final double ENTROPY = 64;
    static final float ENTROPY_ROT = 1f;

    /** Twilight Giants from Glory on: only their equals can decay them, and a God of Decay at half speed. */
    private static final String TWILIGHT = "Twilight Giant";
    private static final int GLORY = 2;
    private static final float EVEN_MATCH = 0.5f;

    /** The Rot each player's counter shows now. */
    private static final Map<UUID, Integer> SHOWN = PlayerMap.untilLogout();

    @Override public void setUp() {
        EffectDuration.addRule((entity, effect) -> !effect.getEffect().value().isBeneficial() && isOutOfStep(entity) ? OUT_OF_STEP_HOLDS : 1);
        Root.addDurationScale((target, restriction) -> isOutOfStep(target) ? OUT_OF_STEP_HOLDS : 1f);
        Fear.addDurationScale(target -> isOutOfStep(target) ? OUT_OF_STEP_HOLDS : 1.0);
        Falter.addDurationScale(target -> isOutOfStep(target) ? OUT_OF_STEP_HOLDS : 1.0);
        Rot.addGainRule((target, source, amount) -> {
            if (!TWILIGHT.equals(Beyonders.pathwayOf(target)) || SequenceGap.sequenceOf(target) > GLORY) return amount;
            if (source == null || SequenceGap.sequenceOf(source) > SequenceGap.sequenceOf(target)) return 0;
            return SecondLaw.isSecondLaw(source, SecondLaw.GOD_OF_DECAY) ? amount * EVEN_MATCH : amount;
        });
        Casts.addAnyCasterListener((caster, sl, cast) -> {
            if (caster instanceof LivingEntity living) entropy(living, sl);
        });
        Worship.onPrayer(SecondLawPassives::prayed);
    }

    private static boolean isOutOfStep(LivingEntity one) {
        return SecondLaw.isSecondLaw(one, SecondLaw.TIME_GIANT);
    }

    // =========================
    // Every tick and every second
    // =========================

    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        EntitySight.tick(player);
        if (player.tickCount % LOOK_EVERY == 0) showRot(player, sl);
        if (SecondLaw.isSecondLaw(player, SecondLaw.GOD_OF_DECAY)) {
            player.removeEffect(MobEffects.SLOWNESS);
            player.setTicksFrozen(0);
        }
    }

    @Override public void second(ServerPlayer player, ServerLevel sl) {
        if (SecondLaw.isSecondLaw(player, SecondLaw.DISEASE_ENVOY)) smell(player, sl);
        if (isOutOfStep(player)) {
            for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), OUT_OF_STEP)) Spells.keepEffect(one, MobEffects.SLOWNESS, 0, 40);
        }
    }

    /** The Rot of whoever they look at. */
    private static void showRot(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = AimCreature.pick(player, sl, LOOK_RANGE, LOOK_ANGLE);
        int rot = target == null ? 0 : (int) Math.ceil(Rot.of(target));
        if (rot == SHOWN.getOrDefault(player.getUUID(), 0)) return;
        SHOWN.put(player.getUUID(), rot);
        if (rot > 0) HudCounter.show(player, ROT_HUD, SecondLawFx.SMALL + "rot", "Rot", rot, (int) Rot.FULL, ROT_RGB);
        else HudCounter.hide(player, ROT_HUD);
    }

    /** Nose for Sickness: the sick show through walls, with how far along they are. */
    private static void smell(ServerPlayer player, ServerLevel sl) {
        for (Case c : Cases.near(player, sl, player.position(), NOSE)) {
            EntitySight.show(player, c.victim, NOSE_SHOWN);
            String stage = c.isPatientZero() ? "Patient Zero" : c.isAsleep() ? "Asleep" : switch (c.stage()) {
                case INCUBATION -> "Incubation";
                case SYMPTOMS -> "Symptoms";
                case CRISIS -> "Crisis";
            };
            int rot = Math.round(Rot.of(c.victim));
            PacketHandler.sendToPlayer(new CSunLabelPacket(c.victim.getId(), rot > 0 ? stage + ", Rot " + rot : stage, NOSE_SHOWN), player);
        }
    }

    /** Entropy: whatever an enemy does near a Second Law costs it a little of itself. */
    private static void entropy(LivingEntity actor, ServerLevel sl) {
        for (ServerPlayer player : sl.players()) {
            if (player != actor && SecondLaw.isSecondLaw(player, SecondLaw.SECOND_LAW) && player.isAlive()
                    && player.distanceToSqr(actor) <= ENTROPY * ENTROPY && Spells.isEnemy(player, actor)) {
                Rot.add(actor, player, ENTROPY_ROT);
                return;
            }
        }
    }

    // =========================
    // Blows
    // =========================

    @Override public void hurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (event.getSource().is(DamageTypeTags.IS_PROJECTILE) && SecondLaw.isSecondLaw(victim, SecondLaw.DOOMED_ONE)) {
            event.setAmount(event.getAmount() * SHOTS_LEFT);
        }
        if (event.getSource().getEntity() instanceof LivingEntity striker && striker != victim && !Cases.isStrainDamage(event.getSource())
                && victim.level() instanceof ServerLevel sl) entropy(striker, sl);
    }

    // =========================
    // 3: Prayers
    // =========================

    /** Someone prayed at a Ritual Table: every Left Hand of Decay near hears it, if it was meant for the Monarch of Decay. */
    private static void prayed(ServerPlayer worshipper, String deity) {
        if (!deity.endsWith(":the_monarch_of_decay") || !(worshipper.level() instanceof ServerLevel sl)) return;
        boolean[] answered = {false};
        for (ServerPlayer monarch : List.copyOf(sl.players())) {
            if (monarch == worshipper || !SecondLaw.isSecondLaw(monarch, SecondLaw.LEFT_HAND)
                    || monarch.distanceToSqr(worshipper) > PRAYER_HEARING * PRAYER_HEARING) continue;
            SidePrompt.ask(monarch, "A prayer to the Monarch of Decay", List.of(worshipper.getDisplayName().getString() + " prays, "
                    + Math.round(monarch.distanceTo(worshipper)) + " blocks from you.", "Answer? You give " + PRAYER_COST
                    + " spirituality. Their diseases and Rot leave them and they get a minute of Resistance, and you get " + PRAYER_LEVELS + " levels of theirs."), null, 200, answer -> {
                if (!answer.yes()) return;
                if (answered[0]) SecondLaw.refuse(monarch, "Someone else has answered it.");
                else answered[0] = answerPrayer(monarch, worshipper);
            });
        }
    }

    static boolean answerPrayer(ServerPlayer monarch, ServerPlayer worshipper) {
        if (!worshipper.isAlive() || worshipper.isRemoved()) {
            SecondLaw.refuse(monarch, "The prayer has ended.");
            return false;
        }
        if (!Spells.paySpirituality(monarch, PRAYER_COST)) return false;
        int levels = Math.min(PRAYER_LEVELS, worshipper.experienceLevel);
        worshipper.giveExperienceLevels(-levels);
        monarch.giveExperienceLevels(levels);
        Cases.cure(worshipper);
        Rot.clear(worshipper);
        worshipper.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, PRAYER_TICKS, 0), monarch);
        Spells.tell(worshipper, Component.literal("What was eating you has been told to stop."));
        return true;
    }

    // =========================
    // State
    // =========================

    @Override public void clearState(Player player) {
        SHOWN.remove(player.getUUID());
        HudCounter.hide(player, ROT_HUD);
        EntitySight.clear(player);
    }

    /** What also has to stop when they leave the Pathway, and what no part hears of. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class PassiveEvents {
        private PassiveEvents() {}

        @SubscribeEvent
        public static void onSecondLawBody(TickEvent.PlayerTickEvent.Post event) {
            if (!(event.player() instanceof ServerPlayer player) || player.tickCount % 20 != 0) return;
            boolean mine = SecondLaw.PATHWAY.equals(SoulCore.getPathway(player));
            Physique.keep(player, Attributes.MAX_HEALTH, CONSTITUTION_ID, CONSTITUTION_HEALTH, AttributeModifier.Operation.ADD_VALUE, mine);
            Physique.keep(player, Attributes.MAX_HEALTH, GODHOOD_ID, godhoodHealth(player), AttributeModifier.Operation.ADD_VALUE,
                    mine && SecondLaw.isSecondLaw(player, SecondLaw.DOOMED_ONE));
        }

        /** Disease Constitution: what sickens others is home to them. */
        @SubscribeEvent
        public static void onSecondLawEffect(MobEffectEvent.Applicable event) {
            Holder<MobEffect> effect = event.getEffectInstance().getEffect();
            LivingEntity entity = event.getEntity();
            if (entity.level().isClientSide()) return;
            if ((effect.is(MobEffects.POISON) || effect.is(MobEffects.HUNGER)) && SecondLaw.isSecondLaw(entity, SecondLaw.PATIENT)
                    || effect.is(MobEffects.SLOWNESS) && SecondLaw.isSecondLaw(entity, SecondLaw.GOD_OF_DECAY)) event.setResult(Result.DENY);
        }
    }

    /** The hand took two hearts (exactly at Sequence 3); from Sequence 2 they are back. */
    static int godhoodHealth(Player player) {
        return SecondLaw.sequenceOf(player) == SecondLaw.LEFT_HAND ? GODHOOD_HEALTH - 4 : GODHOOD_HEALTH;
    }
}
