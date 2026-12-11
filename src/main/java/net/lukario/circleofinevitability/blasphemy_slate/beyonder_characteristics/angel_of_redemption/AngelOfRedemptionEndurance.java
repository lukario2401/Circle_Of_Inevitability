package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Countdown;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.Suppression;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Key 4, Endurance (Ascetic 6): Endure, Mental Compression, Strength Compression, Erupt. Endurance, accumulation,
 * eruption: what you swallow goes into Pent-up (0 to PENT_MAX, a counter by the hotbar) and comes out as an Erupt.
 *
 * Pent-up fills from damage taken while you Endure (ENDURE_PENT a point) and from every Fear, Taunt or Madness that
 * Mental Compression swallows. It empties on an Erupt, on Strength Compression (each 10 makes the giant last longer),
 * and by venting (a melee kill vents VENT). At PENT_MAX for SNAP_AFTER seconds you snap and lash out.
 *
 * Other code can feed it: AngelOfRedemptionEndurance.addPent(player, amount). The Mythical Creature Form (Sequence 4 and up)
 * comes with batch 3 on this wheel.
 */
final class AngelOfRedemptionEndurance {

    private AngelOfRedemptionEndurance() {}

    // Pent-up
    static final int PENT_MAX = 100;
    static final int VENT = 25;                              // a melee kill vents this much
    static final int SNAP_AFTER = 30;                        // seconds at PENT_MAX before you snap
    static final int SNAP_LEFT = 60;                         // what stays after a snap
    static final float SNAP_DAMAGE = 6f;
    static final String PENT = "eternal_aeon_pent_up";
    static final String PENT_FULL = "eternal_aeon_pent_full_for";
    static final String PENT_COUNTER = "eternal_aeon_pent_up";

    // Endure
    static final int ENDURE_SEQUENCE = AngelOfRedemption.ASCETIC;
    static final int ENDURE_COST = 800;
    static final int ENDURE_TICKS = 100;
    static final float ENDURE_CUT = 0.7f;                    // 30% less damage
    static final int ENDURE_PENT = 2;                        // Pent-up per point of damage taken
    static final String ENDURE_UNTIL = "eternal_aeon_endure_until";

    // Mental Compression
    static final int MENTAL_SEQUENCE = AngelOfRedemption.ASCETIC;
    static final int MENTAL_COST = 600;
    static final int MENTAL_PENT = 10;                       // a Fear or a Taunt swallowed
    static final int MENTAL_MADNESS_PENT = 5;                // a point of Madness swallowed
    static final double MENTAL_SUPPRESSION = 0.3;            // burdens and artifact downsides 30% weaker
    static final String MENTAL = "eternal_aeon_mental_compression";

    // Strength Compression
    static final int STRENGTH_SEQUENCE = AngelOfRedemption.ASCETIC;
    static final int STRENGTH_COST = 2500;
    static final int STRENGTH_HOLD = 2;                      // seconds you compress before you let go
    static final float STRENGTH_REFILL = 0.25f;              // this share of your max spirituality floods back
    static final double GIANT_SCALE = 1.6;
    static final double GIANT_REACH = 2;
    static final int GIANT_TICKS = 1800;                     // 90 seconds...
    static final int GIANT_TICKS_PER_10_PENT = 100;          // ...and 5 more for each 10 Pent-up used
    static final int AFTERMATH_TICKS = 200;

    // Erupt
    static final int ERUPT_SEQUENCE = AngelOfRedemption.ASCETIC;
    static final int ERUPT_COST = 1000;
    static final double ERUPT_RADIUS = 4, ERUPT_RADIUS_PER_PENT = 1.0 / 20;
    static final float ERUPT_DAMAGE = 4f, ERUPT_DAMAGE_PER_PENT = 0.3f;
    static final float ERUPT_REFUND_PER_PENT = 0.01f;        // 1% of max spirituality back per Pent-up

    // Ascetic's Endurance (passive)
    static final double ASCETIC_FEAR = 0.5;                  // Fear lasts half as long

    private static final ThreadLocal<Boolean> ASKING = ThreadLocal.withInitial(() -> false);

    static {
        // Mental Compression swallows Fear and Madness before they take; each swallowed one is stored as Pent-up.
        Fear.addImmunity(entity -> entity instanceof ServerPlayer player && compressing(player) && swallow(player, MENTAL_PENT));
        Madness.addImmunity(entity -> entity instanceof ServerPlayer player && compressing(player) && swallow(player, MENTAL_MADNESS_PENT));
        Fear.addDurationScale(entity -> AngelOfRedemption.isAngelOfRedemption(entity, AngelOfRedemption.ASCETIC) ? ASCETIC_FEAR : 1);
        // Burdens and sealed artifact downsides weigh less while you compress.
        Suppression.source((player, artifact) -> compressing(player) ? MENTAL_SUPPRESSION : 0);
    }

    /** Runs the static setup above (the class is first touched here). */
    static void init() {}

    // =========================
    // Pent-up
    // =========================

    static int pent(Player player) {
        return player.getPersistentData().getIntOr(PENT, 0);
    }

    /** Adds (or with a negative amount takes) Pent-up, kept within 0..PENT_MAX, and shows the counter. */
    static void addPent(Player player, int amount) {
        int now = Math.clamp(pent(player) + amount, 0, PENT_MAX);
        player.getPersistentData().putInt(PENT, now);
        if (now <= 0) {
            HudCounter.hide(player, PENT_COUNTER);
            player.getPersistentData().remove(PENT_FULL);
        } else {
            HudCounter.show(player, PENT_COUNTER, AngelOfRedemptionFx.icon("mental_compression"), "Pent-up", now, PENT_MAX,
                    now >= PENT_MAX ? 0xC2324B : 0xA8916B);
        }
    }

    private static boolean swallow(ServerPlayer player, int amount) {
        if (ASKING.get()) return true;                       // a question only, nothing applied
        addPent(player, amount);
        if (player.level() instanceof ServerLevel sl) absorbLook(sl, player);
        return true;
    }

    // =========================
    // Endure
    // =========================

    static AbilityWheel.Result endure(ServerPlayer player, ServerLevel sl) {
        int ticks = Math.round(ENDURE_TICKS * AngelOfRedemption.power(player, ENDURE_SEQUENCE));
        player.getPersistentData().putLong(ENDURE_UNTIL, sl.getGameTime() + ticks);
        String tag = AngelOfRedemptionFx.tagFor("endure");
        AngelOfRedemptionFx.wear(sl, player, AngelOfRedemptionFx.COMPRESSION_CORE.scale(0.5f).fade(3, 6),
                new Vec3(0, player.getBbHeight() * 0.6, 0), ticks, tag);
        endureLook(sl, player);
        Spells.tell(player, Component.literal("You brace yourself and endure."));
        return AbilityWheel.Result.DONE;
    }

    static boolean enduring(LivingEntity entity) {
        return entity.getPersistentData().getLongOr(ENDURE_UNTIL, 0L) > entity.level().getGameTime();
    }

    // =========================
    // Mental Compression
    // =========================

    static AbilityWheel.Result mentalCompression(ServerPlayer player, ServerLevel sl) {
        if (compressing(player)) {
            player.getPersistentData().remove(MENTAL);
            Spells.tell(player, Component.literal("You let your feelings back up."));
            mentalLook(sl, player, false);
            return AbilityWheel.Result.FREE;
        }
        player.getPersistentData().putBoolean(MENTAL, true);
        if (Fear.isAfraid(player)) {
            Fear.end(player);
            addPent(player, MENTAL_PENT);
        }
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.THORN_SIGIL, AngelOfRedemption.chest(player).add(Spells.flatLook(player).scale(0.4)),
                player.getYRot(), AngelOfRedemptionFx.GRAY_AMBER, 0.6f, 20);
        mentalLook(sl, player, true);
        Spells.tell(player, Component.literal("You press your fear and your desires down. Vent often."));
        return AbilityWheel.Result.DONE;
    }

    static boolean compressing(Player player) {
        return player.getPersistentData().getBooleanOr(MENTAL, false)
                && SoulCore.getPathway(player).equals(AngelOfRedemption.PATHWAY) && Beyonder.hasSequence(player, MENTAL_SEQUENCE);
    }

    static boolean mentalOn(Player player) {
        return compressing(player);
    }

    // =========================
    // Strength Compression
    // =========================

    static AbilityWheel.Result strengthCompression(ServerPlayer player, ServerLevel sl) {
        if (GiantForm.isGiant(player) && player.getPersistentData().getBooleanOr(GIANT, false)) {
            GiantForm.end(player);
            return AbilityWheel.Result.FREE;
        }
        if (Countdown.isRunning(player)) {
            Spells.tell(player, Component.literal("You are already in the middle of something."));
            return AbilityWheel.Result.REFUSED;
        }
        String tag = AngelOfRedemptionFx.tagFor("compress");
        player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, STRENGTH_HOLD * 20 + 5, 3, false, false));
        AngelOfRedemptionFx.wear(sl, player, AngelOfRedemptionFx.COMPRESSION_CORE.scale(0.7f).fade(2, 4)
                .key(0, net.lukario.circleofinevitability.particles.fx.ModelFx.pose().frame(0f))
                .key(STRENGTH_HOLD * 20, net.lukario.circleofinevitability.particles.fx.ModelFx.pose().frame(2f)),
                new Vec3(0, player.getBbHeight() * 0.6, 0), STRENGTH_HOLD * 20 + 4, tag);
        AngelOfRedemptionFx.sound(sl, player.position(), "strength_compression", 1f, 1f);
        Countdown.seconds(STRENGTH_HOLD).colors(0xA8916B, 0xC2324B)
                .onTick(left -> compressLook(sl, player, left))
                .keepWhile(player::isAlive)
                .onFinish(() -> release(player, sl))
                .start(player);
        return AbilityWheel.Result.DONE;
    }

    static final String GIANT = "eternal_aeon_compressed_giant";

    /** You let go of what you held: spirituality floods back and you swell into a giant. */
    static void release(ServerPlayer player, ServerLevel sl) {
        float max = Beyonder.maxSpirituality(player);
        SoulCore.setSpirituality(player, Math.min(max, SoulCore.getSpirituality(player) + max * STRENGTH_REFILL));
        int used = pent(player);
        addPent(player, -used);
        int ticks = Math.round(GIANT_TICKS * AngelOfRedemption.power(player, STRENGTH_SEQUENCE)) + used / 10 * GIANT_TICKS_PER_10_PENT;
        player.getPersistentData().putBoolean(GIANT, true);
        GiantForm.of(GIANT_SCALE).reach(GIANT_REACH).stepHeight(0.6).lasts(ticks)
                .everySecond((giant, madness) -> {
                    giant.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 40, 1, false, false));
                    giant.addEffect(new MobEffectInstance(MobEffects.SPEED, 40, 0, false, false));
                    giant.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, 0, false, false));
                })
                .onEnd((giant, why) -> {
                    giant.getPersistentData().remove(GIANT);
                    if (why == GiantForm.Ending.REPLACED || why == GiantForm.Ending.DIED) return;
                    if (giant.level() instanceof ServerLevel gl) shrinkLook(gl, giant);
                    giant.removeEffect(MobEffects.STRENGTH);
                    giant.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, AFTERMATH_TICKS, 0));
                    giant.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, AFTERMATH_TICKS, 0));
                    if (giant instanceof ServerPlayer p) Spells.tell(p, Component.literal("The compressed strength leaves you spent."));
                })
                .grow(player);
        AngelOfRedemptionFx.floor(sl, AngelOfRedemptionFx.ERUPT_RING, player.position(), 3, AngelOfRedemptionFx.GRAY_AMBER, 20, 4f, null);
        swellLook(sl, player);
        Spells.tell(player, Component.literal("Your compressed strength bursts out: you swell into a giant."));
    }

    // =========================
    // Erupt
    // =========================

    static AbilityWheel.Result erupt(ServerPlayer player, ServerLevel sl) {
        int held = pent(player);
        float power = AngelOfRedemption.power(player, ERUPT_SEQUENCE);
        double radius = ERUPT_RADIUS + held * ERUPT_RADIUS_PER_PENT;
        float damage = (ERUPT_DAMAGE + held * ERUPT_DAMAGE_PER_PENT) * power;
        int hit = 0;
        for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(radius),
                e -> e != player && e.isAlive() && e.distanceTo(player) <= radius && !Spells.isFriend(player, e))) {
            Spells.strike(player, near, damage);
            Spells.push(near, player.position(), 1.2 + held / 60.0, 0.4);
            hit++;
        }
        addPent(player, -held);
        float max = Beyonder.maxSpirituality(player);
        SoulCore.setSpirituality(player, Math.min(max, SoulCore.getSpirituality(player) + max * ERUPT_REFUND_PER_PENT * held));
        AngelOfRedemptionFx.floor(sl, AngelOfRedemptionFx.ERUPT_RING, player.position(), radius, AngelOfRedemptionFx.GRAY_AMBER, 24, 6f, null);
        eruptLook(sl, player, radius, held);
        if (held == 0) Spells.tell(player, Component.literal("You had nothing pent up: a small shove."));
        player.getPersistentData().putInt("eternal_aeon_last_erupt_hit", hit);
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Ticks and events
    // =========================

    /** Once a second: Taunts swallowed, the snap at full Pent-up. */
    static void secondTick(ServerPlayer player, ServerLevel sl) {
        if (compressing(player) && Taunt.isTaunted(player)) {
            Taunt.remove(player);
            addPent(player, MENTAL_PENT);
        }
        if (Beyonder.hasSequence(player, AngelOfRedemption.ASCETIC)) player.setTicksFrozen(0);
        if (pent(player) < PENT_MAX) {
            player.getPersistentData().remove(PENT_FULL);
            return;
        }
        int full = player.getPersistentData().getIntOr(PENT_FULL, 0) + 1;
        player.getPersistentData().putInt(PENT_FULL, full);
        if (full == SNAP_AFTER - 5) Spells.tell(player, Component.literal("What you hold in is about to burst. Vent it."));
        if (full >= SNAP_AFTER) snap(player, sl);
    }

    /** Held in too long: you lash out at whatever is nearest, friend or not. */
    static void snap(ServerPlayer player, ServerLevel sl) {
        player.getPersistentData().remove(PENT_FULL);
        addPent(player, SNAP_LEFT - pent(player));
        player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 60, 1));
        LivingEntity nearest = null;
        for (LivingEntity near : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(6), e -> e != player && e.isAlive()))
            if (nearest == null || near.distanceToSqr(player) < nearest.distanceToSqr(player)) nearest = near;
        if (nearest != null) {
            Spells.strike(player, nearest, SNAP_DAMAGE);
            player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        }
        snapLook(sl, player, nearest);
        Spells.tell(player, Component.literal("You snap and lash out."));
    }

    // =========================
    // Looks and sounds (particles in AngelOfRedemptionFx, sounds in sounds/eternal_aeon/)
    // =========================

    private static final String ABSORB_AT = "eternal_aeon_absorb_sound_at";

    /** Gray-amber motes drawn in from all round to a spot (something pressed down into you). */
    private static void drawIn(ServerLevel sl, Vec3 to, int count, double from, int color) {
        RandomSource random = sl.getRandom();
        for (int i = 0; i < count; i++) {
            Vec3 out = new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5).normalize()
                    .scale(from * (0.6 + random.nextDouble() * 0.4));
            ParticleShapes.spawn(sl, AngelOfRedemptionFx.MOTE.color(color).gravity(0f), to.add(out), out.scale(-0.075));
        }
    }

    /** A hit or a feeling swallowed into Pent-up: motes sucked into the chest and a muffled thud (the thud at most twice a second). */
    static void absorbLook(ServerLevel sl, LivingEntity who) {
        drawIn(sl, AngelOfRedemption.chest(who), 8, 1.4, AngelOfRedemptionFx.GRAY_AMBER);
        long now = sl.getGameTime();
        if (now - who.getPersistentData().getLongOr(ABSORB_AT, 0L) < 10) return;
        who.getPersistentData().putLong(ABSORB_AT, now);
        AngelOfRedemptionFx.sound(sl, who.position(), "absorb", 0.7f, 1f);
    }

    /** Bracing: dust at the feet and a ring of amber settling in. */
    static void endureLook(ServerLevel sl, LivingEntity who) {
        ParticleShapes.ring(sl, AngelOfRedemptionFx.MOTE.color(AngelOfRedemptionFx.GRAY_AMBER).gravity(0f), who.position().add(0, 0.1, 0), 1.4, 24, -0.05);
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.ASH, who.position().add(0, 0.2, 0), 10, 0.6, 0.03);
        AngelOfRedemptionFx.sound(sl, who.position(), "endure", 1f, 1f);
    }

    /** Feelings pressed down (on) or let back up (off): motes pressed into the head, or let out of it. */
    static void mentalLook(ServerLevel sl, LivingEntity who, boolean on) {
        Vec3 head = who.getEyePosition();
        if (on) {
            drawIn(sl, head, 14, 1.6, AngelOfRedemptionFx.SLATE_LIGHT);
            drawIn(sl, head, 6, 1.2, AngelOfRedemptionFx.TULIP_CRIMSON);
        } else {
            AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.MOTE, head, 16, 0.3, 0.08);
            AngelOfRedemptionFx.ripples(sl, head, AngelOfRedemptionFx.SLATE_LIGHT, 1);
        }
        AngelOfRedemptionFx.sound(sl, who.position(), on ? "mental_compression" : "mental_release", 1f, 1f);
    }

    /** Each tick of Strength Compression: amber drawn into the core, cracks flashing as it fills up. */
    static void compressLook(ServerLevel sl, LivingEntity who, int ticksLeft) {
        if (ticksLeft % 2 == 0) drawIn(sl, AngelOfRedemption.chest(who), 3, 1.8, AngelOfRedemptionFx.GRAY_AMBER);
        if (ticksLeft % 10 == 0) AngelOfRedemptionFx.cracks(sl, AngelOfRedemption.chest(who), AngelOfRedemptionFx.GRAY_AMBER, 2, 0.5);
    }

    /** Swelling into a giant: a shockwave of amber, thorns and rings of light. */
    static void swellLook(ServerLevel sl, LivingEntity who) {
        ParticleShapes.ring(sl, AngelOfRedemptionFx.MOTE.color(AngelOfRedemptionFx.GRAY_AMBER).gravity(0f), who.position().add(0, 0.3, 0), 0.8, 40, 0.3);
        AngelOfRedemptionFx.thornBurst(sl, AngelOfRedemption.chest(who), 18, 0.6);
        AngelOfRedemptionFx.ripples(sl, AngelOfRedemption.chest(who), AngelOfRedemptionFx.GRAY_AMBER, 3);
        AngelOfRedemptionFx.sound(sl, who.position(), "giant_swell", 1.2f, 1f);
    }

    /** Shrinking back: amber leaking out and falling. */
    static void shrinkLook(ServerLevel sl, LivingEntity who) {
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.MOTE.color(AngelOfRedemptionFx.GRAY_AMBER).gravity(0.02f), AngelOfRedemption.chest(who), 20, 0.8, 0.05);
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.ASH, who.position().add(0, who.getBbHeight() * 0.6, 0), 10, 0.8, 0.02);
        AngelOfRedemptionFx.sound(sl, who.position(), "giant_shrink", 1f, 1f);
    }

    /**
     * Everything held in let out at once: a shockwave of amber, thorns, cracks and rings of light, bigger and deeper
     * the more was held ('held' Pent-up, PENT_MAX at most). Mobs use it too.
     */
    static void eruptLook(ServerLevel sl, LivingEntity who, double radius, int held) {
        float full = Math.min(1f, held / (float) PENT_MAX);
        Vec3 feet = who.position().add(0, 0.25, 0);
        ParticleShapes.ring(sl, AngelOfRedemptionFx.MOTE.color(AngelOfRedemptionFx.GRAY_AMBER).gravity(0f).size(0.12f), feet, 0.6,
                32 + held / 3, radius / 11);
        AngelOfRedemptionFx.thornBurst(sl, AngelOfRedemption.chest(who), 10 + held / 4, 0.4 + full * 0.5);
        AngelOfRedemptionFx.cracks(sl, feet, AngelOfRedemptionFx.GRAY_AMBER, 3 + held / 12, Math.min(radius, 5) * 0.5);
        AngelOfRedemptionFx.ripples(sl, AngelOfRedemption.chest(who), AngelOfRedemptionFx.GRAY_AMBER, 2 + Math.round(full * 2));
        AngelOfRedemptionFx.sound(sl, who.position(), "erupt", 0.7f + full * 0.6f, 1.15f - full * 0.25f);
    }

    /** You snap: red cracks over you and at whoever you lash out at. */
    static void snapLook(ServerLevel sl, LivingEntity who, LivingEntity at) {
        AngelOfRedemptionFx.cracks(sl, AngelOfRedemption.chest(who), AngelOfRedemptionFx.TULIP_CRIMSON, 8, 0.6);
        AngelOfRedemptionFx.thornBurst(sl, AngelOfRedemption.chest(who), 10, 0.4);
        if (at != null) AngelOfRedemptionFx.cracks(sl, AngelOfRedemption.chest(at), AngelOfRedemptionFx.TULIP_CRIMSON, 5, 0.4);
        AngelOfRedemptionFx.sound(sl, who.position(), "snap", 1f, 1f);
    }

    static void clearState(Player player) {
        player.getPersistentData().remove(ENDURE_UNTIL);
        player.getPersistentData().remove(PENT_FULL);
        player.getPersistentData().remove(GIANT);
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class EnduranceEvents {

        @SubscribeEvent
        public static void onEnduranceHurt(LivingHurtEvent event) {
            if (!(event.getEntity() instanceof ServerPlayer player) || !enduring(player)) return;
            event.setAmount(event.getAmount() * ENDURE_CUT);
            addPent(player, Math.round(event.getAmount() * ENDURE_PENT));
        }

        @SubscribeEvent
        public static boolean onEnduranceKnockback(LivingKnockBackEvent event) {
            return !event.getEntity().level().isClientSide() && enduring(event.getEntity());
        }

        /** Venting: a melee kill lets some of it out. */
        @SubscribeEvent
        public static void onEnduranceKill(LivingDeathEvent event) {
            var source = event.getSource();
            if (source.getEntity() instanceof ServerPlayer player && source.getDirectEntity() == player
                    && pent(player) > 0 && AngelOfRedemption.isAngelOfRedemption(player, AngelOfRedemption.ASCETIC))
                addPent(player, -VENT);
        }
    }
}
