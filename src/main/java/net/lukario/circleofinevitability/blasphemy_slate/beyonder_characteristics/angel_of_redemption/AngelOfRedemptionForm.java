package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.AngelOfRedemptionFx.Form;
import net.lukario.circleofinevitability.combat.Prediction;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Madness;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The Mythical Creature Form (key 4, from Circle Inhabitant 4): the Ascetic's compressed giant grows, Sequence by
 * Sequence, into the three-headed giant of the Past, the Present and the Future. One entry that changes with you;
 * picking it again ends it, free. Each shape is a Form (AngelOfRedemptionFx) with a row of numbers below.
 */
final class AngelOfRedemptionForm {

    private AngelOfRedemptionForm() {}

    static final int FORM_SEQUENCE = AngelOfRedemption.CIRCLE_INHABITANT;
    static final int FORM_COST = 8000;
    static final String WEARING = "eternal_aeon_mythical_form";
    static final String SECOND_BODY = "eternal_aeon_second_body";
    static final String HITS_TAKEN = "eternal_aeon_form_hits";
    static final String WORST = "eternal_aeon_form_worst";
    static final float SINNER_SECOND_ARM = 0.5f;              // every melee hit lands twice, the second at half
    static final int SINNER_FEAR = 40;
    static final double SINNER_FEAR_RANGE = 8;
    static final float FUTURE_MISS = 0.2f;                    // a fifth of attacks on you miss
    static final double SWEEP = 3;
    static final int UNDO_EVERY = 200;                        // the Past head undoes the worst wound of the last 10 s

    /** Size, and how long, by shape (0 ticks = until you end it). */
    static double scale(Form form) {
        return switch (form) { case INCOMPLETE -> 1.5; case SINNER -> 2.0; default -> 2.5; };
    }

    static int ticks(Form form) {
        return switch (form) { case INCOMPLETE -> 800; case SINNER -> 1200; case REDEMPTION -> 1800; case AEON -> 0; };
    }

    static String description(Player player) {
        Form form = player == null ? Form.INCOMPLETE : Form.forSequence(AngelOfRedemption.sequenceOf(player));
        return switch (form) {
            case INCOMPLETE -> "Become the incomplete Mythical Creature: a giant 1.5 times your size with one smoking head, Strength II and Resistance I for 40 seconds. Afterwards Weakness, Slowness and 2 Madness.";
            case SINNER -> "Become the Sinner: two heads, two bodies, four arms, twice your size, for 60 seconds. Every melee hit lands twice, a killing blow breaks the second body instead of you, and enemies within 8 blocks are frightened.";
            case REDEMPTION -> "Become the Angel of Redemption: three heads and six arms, 2.5 times your size, for 90 seconds. The Past undoes your worst wound every 10 seconds, the Present keeps your mind still, the Future makes a fifth of attacks miss, and your blows sweep.";
            case AEON -> "Become the Eternal Aeon: three bodies closed into a ring, until you end it. Everything the Angel of Redemption has, every third hit you take is undone, and your Circles cost nothing.";
        };
    }

    static Form wearing(LivingEntity entity) {
        String name = entity.getPersistentData().getStringOr(WEARING, "");
        if (name.isEmpty() || !GiantForm.isGiant(entity)) return null;
        try {
            return Form.valueOf(name);
        } catch (IllegalArgumentException broken) {
            return null;
        }
    }

    static boolean inForm(Player player) {
        return wearing(player) != null;
    }

    static AbilityWheel.Result mythicalForm(ServerPlayer player, ServerLevel sl) {
        if (wearing(player) != null) {
            GiantForm.end(player);
            return AbilityWheel.Result.FREE;
        }
        Form form = Form.forSequence(AngelOfRedemption.sequenceOf(player));
        int ticks = ticks(form);
        String tag = AngelOfRedemptionFx.tagFor("form");
        player.getPersistentData().putString(WEARING, form.name());
        player.getPersistentData().putBoolean(SECOND_BODY, form.ordinal() >= Form.SINNER.ordinal());
        player.getPersistentData().putInt(HITS_TAKEN, 0);
        player.getPersistentData().putFloat(WORST, 0);
        GiantForm.of(scale(form)).reach(scale(form)).stepHeight(1.0).lasts(ticks).hidesBody()   // only the form's model is seen
                .everySecond((giant, madness) -> {
                    giant.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 40, 1, false, false));
                    giant.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 0, false, false));
                    if (form.ordinal() >= Form.REDEMPTION.ordinal()) {
                        Prediction.grant(giant, 40);
                        if (giant.tickCount % UNDO_EVERY < 20) undoWorst(giant);
                    }
                })
                .onEnd((giant, why) -> {
                    giant.getPersistentData().remove(WEARING);
                    giant.getPersistentData().remove(SECOND_BODY);
                    if (giant.level() instanceof ServerLevel level) {
                        ParticleShapes.clearModels(level, giant, tag);
                        if (why != GiantForm.Ending.DIED && why != GiantForm.Ending.REPLACED) formEndLook(level, giant);
                    }
                    if (form == Form.INCOMPLETE && why != GiantForm.Ending.DIED && why != GiantForm.Ending.REPLACED) {
                        giant.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
                        giant.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 0));
                        Madness.add(giant, giant, 2);
                    }
                })
                .grow(player);
        AngelOfRedemptionFx.giant(sl, player, form, ticks == 0 ? 20 * 60 * 60 : ticks, tag);
        if (form.ordinal() >= Form.SINNER.ordinal())
            for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(SINNER_FEAR_RANGE),
                    e -> e != player && e.isAlive() && !Spells.isFriend(player, e)))
                Fear.apply(near, player, SINNER_FEAR);
        formLook(sl, player, form);
        Spells.tell(player, Component.literal(switch (form) {
            case INCOMPLETE -> "Your body swells into an unfinished giant.";
            case SINNER -> "Two heads, two bodies: the Sinner rises.";
            case REDEMPTION -> "Past, Present and Future: three heads turn to look.";
            case AEON -> "The three bodies close into a ring. You have no back.";
        }));
        return AbilityWheel.Result.DONE;
    }

    /** The Past head: health lost to the worst wound since the last undoing comes back. */
    private static void undoWorst(LivingEntity giant) {
        float worst = giant.getPersistentData().getFloatOr(WORST, 0f);
        if (worst > 0) giant.heal(worst);
        giant.getPersistentData().putFloat(WORST, 0f);
    }

    /** The Eternal Aeon's form: Circles cost nothing. */
    static boolean circlesFree(Player player) {
        return wearing(player) == Form.AEON;
    }

    /** The Angel of Redemption's Present head keeps Present State on. */
    static boolean presentAlways(Player player) {
        Form form = wearing(player);
        return form == Form.REDEMPTION || form == Form.AEON;
    }

    /** The Sinner's second body takes a killing blow once. */
    static boolean secondBody(LivingEntity dead, ServerLevel sl) {
        if (!dead.getPersistentData().getBooleanOr(SECOND_BODY, false) || wearing(dead) == null) return false;
        dead.getPersistentData().putBoolean(SECOND_BODY, false);
        dead.setHealth(dead.getMaxHealth() * 0.3f);
        secondBodyLook(sl, dead);
        if (dead instanceof ServerPlayer p) Spells.tell(p, Component.literal("Your second body breaks in your place."));
        return true;
    }

    // =========================
    // Looks and sounds (particles in AngelOfRedemptionFx, sounds in sounds/eternal_aeon/)
    // =========================

    /** The form rises: thorns burst out, petals rain, and from the Angel of Redemption on holy light climbs round it. */
    static void formLook(ServerLevel sl, LivingEntity who, Form form) {
        double size = scale(form);
        Vec3 middle = who.position().add(0, size * 0.9, 0);
        AngelOfRedemptionFx.thornBurst(sl, middle, 24 + form.ordinal() * 8, 0.5 + size * 0.08);
        AngelOfRedemptionFx.petals(sl, who.position(), size * 1.2, size * 2.2, 30 + form.ordinal() * 10);
        ParticleShapes.ring(sl, AngelOfRedemptionFx.MOTE.color(AngelOfRedemptionFx.PATHWAY_COLOR).gravity(0f), who.position().add(0, 0.3, 0), 0.8, 36, size * 0.08);
        if (form.ordinal() >= Form.REDEMPTION.ordinal()) AngelOfRedemptionFx.holyColumn(sl, who.position(), size * 0.8, size * 3, 50);
        AngelOfRedemptionFx.sound(sl, who.position(), "mythical_form", 1.5f, 1.05f - form.ordinal() * 0.05f);
    }

    /** The form unravels: its thorns fall away and ash drifts down. */
    static void formEndLook(ServerLevel sl, LivingEntity who) {
        Vec3 middle = who.position().add(0, who.getBbHeight() * 0.6, 0);
        ParticleShapes.burst(sl, AngelOfRedemptionFx.THORN, middle, 20, 0.1, 0.3);
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.ASH, middle, 24, who.getBbWidth(), 0.03);
        AngelOfRedemptionFx.sound(sl, who.position(), "mythical_form_end", 1.2f, 1f);
    }

    /** The Sinner's second body breaks in your place: slate shards and red cracks burst off you. */
    static void secondBodyLook(ServerLevel sl, LivingEntity who) {
        Vec3 chest = who.position().add(0, who.getBbHeight() * 0.55, 0);
        AngelOfRedemptionFx.shards(sl, chest, AngelOfRedemptionFx.PATHWAY_COLOR, 30, 0.45);
        AngelOfRedemptionFx.cracks(sl, chest, AngelOfRedemptionFx.TULIP_CRIMSON, 10, who.getBbWidth() * 0.6);
        AngelOfRedemptionFx.ripples(sl, chest, AngelOfRedemptionFx.SLATE_LIGHT, 2);
        AngelOfRedemptionFx.sound(sl, who.position(), "second_body", 1.2f, 1f);
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class FormEvents {

        /** The Future head: a fifth of attacks miss. The Aeon: every third hit is undone. */
        @SubscribeEvent
        public static boolean onFormAttacked(LivingAttackEvent event) {
            LivingEntity victim = event.getEntity();
            if (victim.level().isClientSide()) return false;
            Form form = wearing(victim);
            if (form == null || form.ordinal() < Form.REDEMPTION.ordinal()) return false;
            if (victim.getRandom().nextFloat() < FUTURE_MISS) return true;
            if (form == Form.AEON) {
                int hits = victim.getPersistentData().getIntOr(HITS_TAKEN, 0) + 1;
                victim.getPersistentData().putInt(HITS_TAKEN, hits);
                return hits % 3 == 0;
            }
            return false;
        }

        @SubscribeEvent
        public static void onFormHurt(LivingHurtEvent event) {
            LivingEntity victim = event.getEntity();
            if (victim.level().isClientSide()) return;
            Form taken = wearing(victim);
            if (taken != null && taken.ordinal() >= Form.REDEMPTION.ordinal())
                victim.getPersistentData().putFloat(WORST, Math.max(victim.getPersistentData().getFloatOr(WORST, 0f), event.getAmount()));
            if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || event.getSource().getDirectEntity() != attacker) return;
            Form form = wearing(attacker);
            if (form == null) return;
            if (form.ordinal() >= Form.SINNER.ordinal()) event.setAmount(event.getAmount() * (1 + SINNER_SECOND_ARM));
            if (form.ordinal() >= Form.REDEMPTION.ordinal() && attacker.level() instanceof ServerLevel sl && !attacker.getPersistentData().getBooleanOr("eternal_aeon_sweeping", false)) {
                attacker.getPersistentData().putBoolean("eternal_aeon_sweeping", true);
                try {
                    for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(SWEEP),
                            e -> e != attacker && e != victim && e.isAlive() && !Spells.isFriend(attacker, e)))
                        Spells.strike(attacker, near, event.getAmount() * 0.5f);
                } finally {
                    attacker.getPersistentData().remove("eternal_aeon_sweeping");
                }
            }
        }
    }

    static boolean grown(Player player) {
        return Beyonder.hasSequence(player, FORM_SEQUENCE);
    }
}
