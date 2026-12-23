package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathwayFx.SerpentStage;
import net.lukario.circleofinevitability.combat.Gaze;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Tellings;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Corrosion;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Unreadable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * Key 5, the Body wheel (docs/pathways/death/DEATH.md, "Key 5 wheel"): Zombie Disguise (Spirit Medium 7),
 * Spirit Body, Reincarnation and Feathered Serpent (Undying 4). Each body is a status/Form, so one at a time: casting
 * another replaces the first. Reincarnation is a DeathWard, not a body.
 */
final class DeathPathwayBody {

    private DeathPathwayBody() {}

    // =========================
    // Zombie Disguise (Spirit Medium 7): ZOMBIE_TICKS; the undead and spirits ignore you (DeathPathwayEvents.onTarget),
    // and Decay and Corrosion do not take (Gloom already keeps off wither and freezing)
    // =========================
    static final int ZOMBIE_SEQUENCE = DeathPathway.SPIRIT_MEDIUM;
    static final int ZOMBIE_COST = 900;
    static final int ZOMBIE_TICKS = 1800;
    static final String ZOMBIE_FORM = "pale_emperor_zombie_disguise";

    // =========================
    // Spirit Body (Undying 4): SPIRIT_TICKS, SPIRIT_UPKEEP a second; SPIRIT_CUT less physical damage, no fall damage,
    // Speed I, Unreadable beyond SPIRIT_UNREADABLE
    // =========================
    static final int SPIRIT_SEQUENCE = DeathPathway.UNDYING;
    static final int SPIRIT_COST = 5000;
    static final int SPIRIT_TICKS = 600;
    static final float SPIRIT_UPKEEP = 100f;
    static final float SPIRIT_CUT = 0.6f;
    static final double SPIRIT_UNREADABLE = 8.0;
    static final String SPIRIT_FORM = "pale_emperor_spirit_body";
    static final int SPIRIT_TICKS_FERRYMAN = 1200;         // Ferryman (3): longer...
    static final float SPIRIT_UPKEEP_FERRYMAN = 50f;       // ...and cheaper

    // =========================
    // Reincarnation (Undying 4): a DeathWard for REBIRTH_TICKS; you rise at REBIRTH_HEALTH, cleansed, the Legion stowed.
    // Each rising is a death imprint (Tellings): with REBIRTH_IMPRINTS within REBIRTH_TICKS, no new ward takes.
    // =========================
    static final int REBIRTH_SEQUENCE = DeathPathway.UNDYING;
    static final int REBIRTH_COST = 6000;
    static final int REBIRTH_TICKS = 12000;
    static final float REBIRTH_HEALTH = 0.6f;
    static final int REBIRTH_IMPRINTS = 3;
    static final String REBIRTH_IMPRINT = "pale_emperor_death_imprint";
    static final int REBIRTH_IMPRINTS_FERRYMAN = 4;        // Ferryman (3)
    static final int REBIRTH_IMPRINTS_CONSUL = 5;          // Death Consul (2), who also rises hidden REBIRTH_HIDDEN
    static final int REBIRTH_HIDDEN = 60;

    // =========================
    // Feathered Serpent (Undying 4): SERPENT_TICKS, GiantForm SERPENT_SIZE, Strength II, Resistance I, SERPENT_REACH more
    // reach; enemies looking at you within SERPENT_GAZE rot SERPENT_ROT more each second; Weak and Slow SERPENT_AFTER after
    // =========================
    static final int SERPENT_SEQUENCE = DeathPathway.UNDYING;
    static final int SERPENT_COST = 6000;
    static final int SERPENT_TICKS = 800;
    static final double SERPENT_SIZE = 1.5;
    static final double SERPENT_REACH = 1.5;
    static final double SERPENT_GAZE = 8.0;
    static final float SERPENT_ROT = 0.05f;
    static final int SERPENT_AFTER = 200;
    static final String SERPENT_FORM = "pale_emperor_feathered_serpent";
    static final double SERPENT_SIZE_FERRYMAN = 2.8;       // Ferryman (3): about 5 blocks tall...
    static final int SERPENT_TICKS_FERRYMAN = 1200;        // ...for 60 s
    static final double SERPENT_SIZE_CONSUL = 4.4;         // Death Consul (2), complete: about 8 blocks tall, flying, no aftermath
    static final double SERPENT_REACH_GROWN = 3.0;

    static void rules() {
        // the Zombie Disguise: what the dead carry does not hurt one of them
        Decay.addImmunity(entity -> entity instanceof Player player && inForm(player, ZOMBIE_FORM));
        Corrosion.addImmunity(entity -> entity instanceof Player player && inForm(player, ZOMBIE_FORM));
    }

    static boolean inForm(Player player, String form) {
        return Form.isIn(player, form);
    }

    // =========================
    // Zombie Disguise
    // =========================

    static AbilityWheel.Result zombieDisguise(ServerPlayer player, ServerLevel sl) {
        if (inForm(player, ZOMBIE_FORM)) {
            Form.end(player);
            return AbilityWheel.Result.FREE;
        }
        String tag = DeathPathwayFx.tagFor("zombie_disguise");
        DeathPathwayFx.zombieDisguise(sl, player, ZOMBIE_TICKS, tag);
        Form.of(ZOMBIE_FORM)
                .lasts(ZOMBIE_TICKS)
                .everySecond(wearer -> {
                    if (Decay.isDecaying(wearer)) Decay.cure(wearer);
                })
                .onEnd((wearer, why) -> DeathPathwayFx.zombieDisguiseEnd(sl, wearer, tag))
                .take(player);
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Spirit Body
    // =========================

    static AbilityWheel.Result spiritBody(ServerPlayer player, ServerLevel sl) {
        if (inForm(player, SPIRIT_FORM)) {
            Form.end(player);
            return AbilityWheel.Result.FREE;
        }
        String tag = DeathPathwayFx.tagFor("spirit_body");
        boolean ferryman = DeathPathway.grown(player, DeathPathway.FERRYMAN);
        int ticks = ferryman ? SPIRIT_TICKS_FERRYMAN : SPIRIT_TICKS;
        float upkeep = ferryman ? SPIRIT_UPKEEP_FERRYMAN : SPIRIT_UPKEEP;
        DeathPathwayFx.spiritBody(sl, player, ticks, tag);
        Form.of(SPIRIT_FORM)
                .lasts(ticks)
                .effect(MobEffects.SPEED, 0)
                .everySecond(wearer -> {
                    if (!wearer.isCreative()) {
                        float left = SoulCore.getSpirituality(wearer);
                        if (left < upkeep) {
                            Spells.tell(wearer, Component.literal("Your spirituality runs dry: your body is flesh again."));
                            Form.end(wearer);
                            return;
                        }
                        SoulCore.setSpirituality(wearer, left - upkeep);
                    }
                    FallGuard.protect(wearer, 30);
                    Unreadable.apply(wearer, 30, SPIRIT_UNREADABLE);
                })
                .onEnd((wearer, why) -> {
                    DeathPathwayFx.spiritBodyEnd(sl, wearer, tag);
                    Unreadable.end(wearer);
                })
                .take(player);
        FallGuard.protect(player, 30);
        Unreadable.apply(player, 30, SPIRIT_UNREADABLE);
        return AbilityWheel.Result.DONE;
    }

    /** Physical damage: blows, shots, falls, crushing and blasts. Magic, fire, wither and the like are not. */
    static boolean isPhysical(DamageSource source) {
        return source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION)
                || (source.getDirectEntity() instanceof LivingEntity && !source.is(DamageTypeTags.WITCH_RESISTANT_TO));
    }

    static void hurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player) || !inForm(player, SPIRIT_FORM)) return;
        if (isPhysical(event.getSource())) event.setAmount(event.getAmount() * (1f - SPIRIT_CUT));
    }

    // =========================
    // Reincarnation
    // =========================

    static AbilityWheel.Result reincarnation(ServerPlayer player, ServerLevel sl) {
        int imprints = Tellings.count(player, REBIRTH_IMPRINT, REBIRTH_TICKS);
        if (imprints >= imprintLimit(player)) {
            Spells.tell(player, Component.literal("Too many death imprints lie on you (" + imprints
                    + "): no second life would take now."));
            return AbilityWheel.Result.REFUSED;
        }
        DeathWard.arm(player, REBIRTH_TICKS, REBIRTH_HEALTH, (saved, source, level) -> rise(saved, level));
        DeathPathwayFx.reincarnation(sl, player, REBIRTH_TICKS);
        return AbilityWheel.Result.DONE;
    }

    static int imprintLimit(LivingEntity player) {
        return DeathPathway.grown(player, DeathPathway.DEATH_CONSUL) ? REBIRTH_IMPRINTS_CONSUL
                : DeathPathway.grown(player, DeathPathway.FERRYMAN) ? REBIRTH_IMPRINTS_FERRYMAN : REBIRTH_IMPRINTS;
    }

    /** The Undying dies and rises on the spot: cleansed, sane, the Legion inside them, one more imprint. */
    private static void rise(LivingEntity saved, ServerLevel sl) {
        Spells.cleanse(saved);
        Madness.clear(saved);
        DeathPathwayFx.statusEnd(saved, DeathPathwayFx.Status.REINCARNATION);
        Tellings.tell(saved, REBIRTH_IMPRINT);
        if (saved instanceof Player player) DeathPathwayUnderworld.stowAll(player, sl, 512);
        DeathPathwayFx.dieAndRise(sl, saved, Tellings.count(saved, REBIRTH_IMPRINT, REBIRTH_TICKS));
        if (DeathPathway.grown(saved, DeathPathway.DEATH_CONSUL)) net.lukario.circleofinevitability.status.Concealment.hide(saved, REBIRTH_HIDDEN);
    }

    // =========================
    // Feathered Serpent
    // =========================

    static AbilityWheel.Result featheredSerpent(ServerPlayer player, ServerLevel sl) {
        if (inForm(player, SERPENT_FORM)) {
            Form.end(player);
            return AbilityWheel.Result.FREE;
        }
        String tag = DeathPathwayFx.tagFor("serpent");
        boolean ferryman = DeathPathway.grown(player, DeathPathway.FERRYMAN);
        boolean complete = DeathPathway.grown(player, DeathPathway.DEATH_CONSUL);
        SerpentStage stage = DeathPathway.grown(player, DeathPathway.PALE_EMPEROR) ? SerpentStage.CROWNED
                : complete ? SerpentStage.COMPLETE : ferryman ? SerpentStage.GROWN : SerpentStage.HALF;
        int ticks = ferryman ? SERPENT_TICKS_FERRYMAN : SERPENT_TICKS;
        double size = complete ? SERPENT_SIZE_CONSUL : ferryman ? SERPENT_SIZE_FERRYMAN : SERPENT_SIZE;
        Form form = Form.of(SERPENT_FORM)
                .lasts(ticks)
                .effect(MobEffects.STRENGTH, 1)
                .effect(MobEffects.RESISTANCE, 0);
        if (complete) form.flies();
        else form.aftermath(SERPENT_AFTER);
        form
                .everySecond(serpent -> gaze(serpent, sl))
                .onEnd((serpent, why) -> {
                    GiantForm.end(serpent);
                    boolean spent = !complete && (why == Form.Ending.TIME || why == Form.Ending.ENDED);
                    DeathPathwayFx.featheredSerpentEnd(sl, serpent, spent, SERPENT_AFTER, tag);
                })
                .take(player);
        GiantForm.of(size).reach(ferryman ? SERPENT_REACH_GROWN : SERPENT_REACH).lasts(ticks).grow(player);
        DeathPathwayFx.featheredSerpent(sl, player, stage, ticks, tag);                       // sized to the grown body
        return AbilityWheel.Result.DONE;
    }

    /** Once a second: the enemies within SERPENT_GAZE that look at the serpent rot deeper. */
    private static void gaze(Player serpent, ServerLevel sl) {
        for (LivingEntity enemy : Spells.enemiesAround(serpent, sl, serpent.position(), SERPENT_GAZE)) {
            if (!Gaze.lookingAt(enemy, serpent, 40, SERPENT_GAZE + 2)) continue;
            Decay.apply(enemy, 60, Math.min(Decay.MAX_DEPTH, Decay.depth(enemy) + SERPENT_ROT));
            DeathPathwayFx.serpentGaze(sl, enemy);
        }
        if (serpent.tickCount % 100 < 20) DeathPathwayFx.serpentHiss(sl, serpent);
    }
}
