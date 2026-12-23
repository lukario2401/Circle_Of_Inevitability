package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.PastSelves;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Echo;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.artifacts.Suppression;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Circle;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Invulnerable;
import net.lukario.circleofinevitability.status.Ledger;
import net.lukario.circleofinevitability.status.Luck;
import net.lukario.circleofinevitability.status.Madness;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Phase;
import net.lukario.circleofinevitability.status.Seal;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.StoredDamage;
import net.lukario.circleofinevitability.status.Sufferings;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Key 7, Past, Present, Future (Sufferer 3 to Eternal Aeon 0): a list of 10 entries in four groups. Present:
 * Reenactment. Past: Return to the Past, Sins Come Due, False Cause. Future: Fixed Fate, A New Possibility, Through the
 * River. Cycle: It Is Inevitable, The Great Cycle, Every Suffering. Also the passives of Sequences 3 to 0: The Present,
 * Depraved Nature, Redemption Instinct and Inevitability.
 *
 * The Sufferings ledger (status/Sufferings), the harm ledger (status/Ledger) and past selves (beyonder/PastSelves) are
 * generic: any pathway can read them.
 */
public final class AngelOfRedemptionTrinity {

    private AngelOfRedemptionTrinity() {}

    // Reenactment
    static final int REENACT_SEQUENCE = AngelOfRedemption.SUFFERER, REENACT_COST = 15000;
    static final double REENACT_RANGE = 32;
    // Return to the Past
    static final int PAST_SEQUENCE = AngelOfRedemption.SINNER, PAST_COST = 30000;
    static final int PAST_SELF_TICKS = 600;
    static final int[] MOMENTS = {5, 10, 20, 30};
    static final int AEON_MOMENT = 60;
    static final String TRUE_PATHWAY = "eternal_aeon_true_pathway", TRUE_SEQUENCE = "eternal_aeon_true_sequence";
    static final String PAST_SELF_UNTIL = "eternal_aeon_past_self_until";
    // Sins Come Due
    static final int SINS_SEQUENCE = AngelOfRedemption.SINNER, SINS_COST = 25000;
    static final float SINS_SHARE = 0.5f, SINS_PER_KILL = 10, SINS_PER_PLAYER = 20;
    // False Cause
    static final int FALSE_SEQUENCE = AngelOfRedemption.SINNER, FALSE_COST = 20000;
    static final int FALSE_EVERY = 600;
    static final String FALSE_READY = "eternal_aeon_false_cause_ready", DEBT_UNTIL = "eternal_aeon_debt_until";
    private static final Identifier OLD_WOUND = Physique.id("eternal_aeon_old_wound");
    // Fixed Fate
    static final int FIXED_SEQUENCE = AngelOfRedemption.ANGEL_OF_REDEMPTION, FIXED_COST = 40000;
    static final int FIXED_TARGETS = 3;
    static final String FIXED = "eternal_aeon_fixed_fate", FIXED_UNTIL = "eternal_aeon_fixed_until", FIXED_ANCHOR = "eternal_aeon_fixed_anchor";
    // A New Possibility
    static final int NEW_SEQUENCE = AngelOfRedemption.ANGEL_OF_REDEMPTION, NEW_COST = 50000;
    static final String SAFE = "eternal_aeon_safe_ground";
    // Through the River
    static final int RIVER_SEQUENCE = AngelOfRedemption.ANGEL_OF_REDEMPTION, RIVER_COST = 60000;
    static final int RIVER_DIVE = 60, RIVER_COOLDOWN = 3600, UNBURDENED_TICKS = 12000;
    static final String RIVER_READY = "eternal_aeon_river_ready", UNBURDENED_UNTIL = "eternal_aeon_unburdened_until";
    // It Is Inevitable, The Great Cycle, Every Suffering
    static final int CYCLE_SEQUENCE = AngelOfRedemption.ETERNAL_AEON, CYCLE_COST = 78400;
    static final int INEVITABLE_DELAY = 600, INEVITABLE_AGAIN = 3600;
    static final String INEVITABLE_READY = "eternal_aeon_inevitable_ready";
    static final int GREAT_CYCLE_TICKS = 540;
    static final double GREAT_CYCLE_RANGE = 64, EVERY_SUFFERING_RANGE = 32;
    // Passives
    static final float PRESENT_CUT = 0.8f;                      // The Present: 20% less damage
    static final float DEPRAVED = 1.2f;                         // Sins Come Due and Reenactment, while depraved
    static final float PURIFIED = 1.5f;                         // what purification does to a depraved Sinner
    static final Set<String> PURIFIERS = Set.of("Sun", "Twilight Giant");
    static final int REDEEM_EVERY = 6000, REDEEM_RANGE = 24;
    static final String REDEEM_READY = "eternal_aeon_redeem_ready";
    static final int INEVITABILITY_EVERY = 12000, INEVITABILITY_BACK = 10;
    static final String INEVITABILITY_READY = "eternal_aeon_inevitability_ready";

    /** Where each player was, once a second, for the last minute (Return to the Past, Inevitability). */
    record Moment(Vec3 place, float yRot, ResourceKey<Level> dimension, float spirituality, long time) {}

    private static final Map<UUID, Deque<Moment>> MOMENTS_KEPT = new HashMap<>();

    static void init() {}

    static {
        Sufferings.recordFor(player -> AngelOfRedemption.isAngelOfRedemption(player, AngelOfRedemption.SUFFERER));
        Spells.addCostScale(player -> player.getPersistentData().getLongOr(DEBT_UNTIL, 0L) > player.level().getGameTime() ? 2f : 1f);
        Suppression.source((player, artifact) -> player.getPersistentData().getLongOr(UNBURDENED_UNTIL, 0L) > player.level().getGameTime() ? 1 : 0);
    }

    // =========================
    // Present: Reenactment
    // =========================

    static float reenactStrength(Player player) {
        float base = Beyonder.hasSequence(player, AngelOfRedemption.ETERNAL_AEON) ? 1.5f : Beyonder.hasSequence(player, AngelOfRedemption.ANGEL_OF_REDEMPTION) ? 1.25f
                : Beyonder.hasSequence(player, AngelOfRedemption.SINNER) ? 1f : 0.75f;
        return depraved(player) ? base * DEPRAVED : base;
    }

    static AbilityWheel.Result reenactment(ServerPlayer player, ServerLevel sl) {
        List<Sufferings.Suffering> ledger = Sufferings.of(player);
        if (ledger.isEmpty()) {
            Spells.tell(player, Component.literal("You have suffered nothing worth giving back yet."));
            return AbilityWheel.Result.REFUSED;
        }
        LivingEntity target = Spells.aimLiving(player, sl, REENACT_RANGE, false, e -> e != player);
        if (target == null) {
            Spells.tell(player, Component.literal("Look at the creature that will suffer it."));
            return AbilityWheel.Result.REFUSED;
        }
        AbilityList list = AbilityList.create("eternal_aeon_reenactment").title("Which Suffering?").glyphs(true);
        for (Sufferings.Suffering one : ledger) list.row(AngelOfRedemptionFx.icon("reenactment"), one.describe(), one.usesLeft() + " uses");
        list.onPick((p, picks) -> {
            Sufferings.Suffering one = ledger.get(picks.getFirst());
            if (Sufferings.use(p, one)) reenact(p, sl, one, target, reenactStrength(p));
        });
        list.open(player);
        return AbilityWheel.Result.DONE;
    }

    /** A Suffering reproduced on a creature at 'strength'. */
    static void reenact(ServerPlayer player, ServerLevel sl, Sufferings.Suffering one, LivingEntity target, float strength) {
        if (!target.isAlive()) return;
        float damage = one.amount * strength;
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.SUFFERING_LEDGER, target.getEyePosition().add(0, 0.6, 0), player.getYRot(), AngelOfRedemptionFx.SEPIA, 0.6f, 24);
        if (one.cast != null && one.cast.copyable()) {
            float yRot = player.getYRot(), xRot = player.getXRot();
            Vec3 way = target.getEyePosition().subtract(player.getEyePosition());
            player.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
            player.setXRot((float) Math.toDegrees(-Math.atan2(way.y, Math.sqrt(way.x * way.x + way.z * way.z))));
            boolean done = Echo.weaker(player, strength, () -> Casts.recast(player, one.cast));
            player.setYRot(yRot);
            player.setXRot(xRot);
            if (done) return;
        }
        switch (one.kind) {
            case EXPLOSION -> {
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.EXPLOSION_EMITTER, target.getX(), target.getY() + 1, target.getZ(), 1, 0, 0, 0, 0);
                Spells.push(target, target.position().add(0, -1, 0), 1.0, 0.6);
            }
            case FALL -> target.push(0, 1.2, 0);
            case FIRE -> target.igniteForSeconds(6);
            case DROWNING -> target.setAirSupply(0);
            case FREEZING -> target.setTicksFrozen(target.getTicksRequiredToFreeze() + 200);
            case LIGHTNING -> {
                LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(sl, EntitySpawnReason.TRIGGERED);
                if (bolt != null) {
                    bolt.snapTo(target.position());
                    bolt.setVisualOnly(true);
                    sl.addFreshEntity(bolt);
                }
            }
            case WITHER -> target.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
            default -> { }
        }
        Spells.strike(player, target, damage);
        reenactLook(sl, target);
    }

    // =========================
    // Past
    // =========================

    static AbilityWheel.Result returnToThePast(ServerPlayer player, ServerLevel sl) {
        AbilityList list = AbilityList.create("eternal_aeon_return").title("Return to...").glyphs(true);
        List<Runnable> picks = new ArrayList<>();
        List<Integer> seconds = new ArrayList<>();
        for (int s : MOMENTS) seconds.add(s);
        if (Beyonder.hasSequence(player, AngelOfRedemption.ETERNAL_AEON)) seconds.add(AEON_MOMENT);
        for (int s : seconds) {
            list.row(AngelOfRedemptionFx.icon("return_to_the_past"), s + " seconds ago", "Where you stood, your body, your spirituality");
            picks.add(() -> back(player, sl, s));
        }
        String now = SoulCore.getPathway(player) + "|" + SoulCore.getSequence(player);
        for (PastSelves.Self self : PastSelves.of(player)) {
            if ((self.pathway() + "|" + self.sequence()).equals(now)) continue;
            list.row(AngelOfRedemptionFx.icon("return_to_the_past"), "Your past self", self.describe());
            picks.add(() -> wearPastSelf(player, sl, self));
        }
        list.onPick((p, chosen) -> picks.get(chosen.getFirst()).run());
        list.open(player);
        return AbilityWheel.Result.DONE;
    }

    /** Steps back 'seconds' into the past: place, body and spirituality. False if nothing that old is known. */
    static boolean back(ServerPlayer player, ServerLevel sl, int seconds) {
        return back(player, sl, seconds, "return_to_the_past");
    }

    /** The same, with its own sound (Inevitability has a bigger one). */
    static boolean back(ServerPlayer player, ServerLevel sl, int seconds, String sound) {
        Moment then = momentAgo(player, seconds);
        if (then == null || then.dimension() != sl.dimension()) {
            Spells.tell(player, Component.literal("That moment is out of your reach."));
            return false;
        }
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.PAST_SELF, player.position(), player.getYRot(), AngelOfRedemptionFx.SEPIA, 1f, 30);
        leftLook(sl, player);
        player.teleportTo(then.place().x, then.place().y, then.place().z);
        player.setYRot(then.yRot());
        player.fallDistance = 0;
        Rewind.restore(player, seconds);
        if (Beyonder.maxSpirituality(player) > 0) SoulCore.setSpirituality(player, Math.max(SoulCore.getSpirituality(player), then.spirituality()));
        AngelOfRedemptionFx.loopLook(sl, player);
        AngelOfRedemptionFx.memories(sl, AngelOfRedemption.chest(player), 6, 0.6);
        AngelOfRedemptionFx.sound(sl, player.position(), sound, 1f, 1f);
        return true;
    }

    static Moment momentAgo(Player player, int seconds) {
        Deque<Moment> kept = MOMENTS_KEPT.get(player.getUUID());
        if (kept == null || kept.isEmpty()) return null;
        long wanted = player.level().getGameTime() - seconds * 20L;
        Moment best = null;
        for (Moment moment : kept) if (moment.time() <= wanted + 10) best = moment;
        return best != null ? best : kept.peekFirst();
    }

    /** For 30 seconds you are one of your past selves: its Pathway and Sequence, and a Sinner's nature with them. */
    static void wearPastSelf(ServerPlayer player, ServerLevel sl, PastSelves.Self self) {
        var data = player.getPersistentData();
        if (!data.contains(TRUE_PATHWAY)) {
            data.putString(TRUE_PATHWAY, SoulCore.getPathway(player));
            data.putInt(TRUE_SEQUENCE, SoulCore.getSequence(player));
        }
        data.putBoolean(PastSelves.WEARING, true);
        data.putLong(PAST_SELF_UNTIL, sl.getGameTime() + PAST_SELF_TICKS);
        SoulCore.setPathway(player, self.pathway());
        SoulCore.setSequence(player, self.sequence());
        AngelOfRedemptionFx.wear(sl, player, AngelOfRedemptionFx.PAST_SELF.fade(6, 10), Vec3.ZERO, PAST_SELF_TICKS, "eternal_aeon_past_self");
        pastSelfLook(sl, player);
        Spells.tell(player, Component.literal("You are " + self.describe() + " again, for 30 seconds."));
    }

    /** Back to who you are (the past self wore off, or you died, logged in or were unburdened). */
    static void endPastSelf(Player player) {
        var data = player.getPersistentData();
        if (!data.contains(TRUE_PATHWAY)) return;
        SoulCore.setPathway(player, data.getStringOr(TRUE_PATHWAY, AngelOfRedemption.PATHWAY));
        SoulCore.setSequence(player, data.getIntOr(TRUE_SEQUENCE, AngelOfRedemption.SINNER));
        data.remove(TRUE_PATHWAY);
        data.remove(TRUE_SEQUENCE);
        data.remove(PAST_SELF_UNTIL);
        data.remove(PastSelves.WEARING);
        if (player instanceof ServerPlayer sp) Spells.tell(sp, Component.literal("You return to the present."));
    }

    static boolean inPastSelf(Player player) {
        return player.getPersistentData().contains(TRUE_PATHWAY);
    }

    static AbilityWheel.Result sinsComeDue(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimLiving(player, sl, REENACT_RANGE, false, e -> e != player);
        if (target == null) {
            Spells.tell(player, Component.literal("Look at the creature whose sins come due."));
            return AbilityWheel.Result.REFUSED;
        }
        float sins = sins(target);
        if (sins <= 0) {
            Spells.tell(player, Component.literal("It has no sins to answer for."));
            return AbilityWheel.Result.REFUSED;
        }
        Ledger.forget(target);
        float damage = sins * (depraved(player) ? DEPRAVED : 1f) * AngelOfRedemption.power(player, SINS_SEQUENCE);
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.FALSE_CAUSE, target.getEyePosition().add(0, 0.6, 0), player.getYRot(), AngelOfRedemptionFx.THORN_BLACK, 0.7f, 30);
        Spells.strikeTrue(player, target, damage);
        sinsLook(sl, target);
        return AbilityWheel.Result.DONE;
    }

    static float sins(LivingEntity target) {
        return Ledger.harm(target) * SINS_SHARE + Ledger.kills(target) * SINS_PER_KILL + Ledger.playerKills(target) * SINS_PER_PLAYER;
    }

    enum Cause {
        OLD_WOUND("An old wound", "30% less max health for 60 seconds."),
        SLEEPLESS("A sleepless week", "Slowness II, Weakness and Mining Fatigue for 20 seconds."),
        BROKEN_OATH("A broken oath", "Luck -50 and 6 more Misfortune."),
        DEBT("A debt", "Its abilities cost twice as much for 20 seconds; a creature cannot cast for 6.");

        final String title, words;

        Cause(String title, String words) {
            this.title = title;
            this.words = words;
        }
    }

    static AbilityWheel.Result falseCause(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimLiving(player, sl, REENACT_RANGE, false, e -> e != player);
        if (target == null) {
            Spells.tell(player, Component.literal("Look at the creature whose past you will plant."));
            return AbilityWheel.Result.REFUSED;
        }
        if (target.getPersistentData().getLongOr(FALSE_READY, 0L) > sl.getGameTime()) {
            Spells.tell(player, Component.literal("Its past still remembers the last false cause."));
            return AbilityWheel.Result.REFUSED;
        }
        AbilityList list = AbilityList.create("eternal_aeon_false_cause").title("Plant which cause?").glyphs(true);
        for (Cause cause : Cause.values()) list.row(AngelOfRedemptionFx.icon("false_cause"), cause.title, cause.words);
        list.onPick((p, picks) -> plant(p, sl, target, Cause.values()[picks.getFirst()]));
        list.open(player);
        return AbilityWheel.Result.DONE;
    }

    static void plant(ServerPlayer player, ServerLevel sl, LivingEntity target, Cause cause) {
        if (!target.isAlive()) return;
        target.getPersistentData().putLong(FALSE_READY, sl.getGameTime() + FALSE_EVERY);
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.MEMORY_GLIMPSE, target.getEyePosition().add(0, 0.5, 0), player.getYRot(), AngelOfRedemptionFx.SEPIA, 0.7f, 20);
        falseCauseLook(sl, target);
        switch (cause) {
            case OLD_WOUND -> {
                Physique.keep(target, Attributes.MAX_HEALTH, OLD_WOUND, -0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, true);
                Later.run(sl, 1200, () -> Physique.remove(target, Attributes.MAX_HEALTH, OLD_WOUND));
            }
            case SLEEPLESS -> {
                target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 400, 1));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 0));
                target.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 400, 0));
            }
            case BROKEN_OATH -> {
                net.lukario.circleofinevitability.fate.LuckUse.curse(target, 50);
                Misfortune.add(target, player, 6, Misfortune.MAX_LEVEL, 6000);
            }
            case DEBT -> {
                if (target instanceof Player) target.getPersistentData().putLong(DEBT_UNTIL, sl.getGameTime() + 400);
                else AbilityLock.apply(target, 120);
            }
        }
        Spells.tell(player, Component.literal(target.getName().getString() + " remembers " + cause.title.toLowerCase(java.util.Locale.ROOT) + " that never happened."));
    }

    // =========================
    // Future
    // =========================

    enum Current {
        LIVE("Will live", "Cannot drop below 1 heart for 2 minutes.", 2400),
        NO_ESCAPE("Will not escape", "No teleports, and no going more than 16 blocks from here, for 60 seconds.", 1200),
        FALL("Will fall", "No healing and 25% more damage taken for 30 seconds.", 600),
        MISS("Will miss", "Half its attacks miss for 20 seconds.", 400);

        final String title, words;
        final int ticks;

        Current(String title, String words, int ticks) {
            this.title = title;
            this.words = words;
            this.ticks = ticks;
        }
    }

    static AbilityWheel.Result fixedFate(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> near = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(REENACT_RANGE),
                e -> e.isAlive() && e.distanceTo(player) <= REENACT_RANGE);
        near.sort(Comparator.comparingDouble(player::distanceToSqr));
        if (near.size() > 12) near = new ArrayList<>(near.subList(0, 12));
        List<LivingEntity> shown = near;
        AbilityList currents = AbilityList.create("eternal_aeon_fixed_current").title("Fix them onto...").glyphs(true);
        for (Current current : Current.values()) currents.row(AngelOfRedemptionFx.icon("fixed_fate"), current.title, current.words);
        currents.onPick((p, picks) -> {
            Current current = Current.values()[picks.getFirst()];
            AbilityList who = AbilityList.create("eternal_aeon_fixed_who").title("Whose fate? (up to 3)").glyphs(true).maxPicks(FIXED_TARGETS);
            for (LivingEntity one : shown) who.row(AngelOfRedemptionFx.icon("fixed_fate"), one == p ? "Yourself" : one.getName().getString(),
                    Math.round(one.distanceTo(p)) + " blocks");
            who.onPick((p2, chosen) -> {
                for (int i : chosen) fix(p2, sl, shown.get(i), current);
            });
            who.open(p);
        });
        currents.open(player);
        return AbilityWheel.Result.DONE;
    }

    static void fix(ServerPlayer player, ServerLevel sl, LivingEntity target, Current current) {
        fix(player, sl, target, current, target != player && AngelOfRedemptionCircle.above(player, target) >= 1);
    }

    /** The same, with whether it lashes back decided by the caller (a lent Fixed Fate judges by its own rule). */
    static void fix(ServerPlayer player, ServerLevel sl, LivingEntity target, Current current, boolean lashesBack) {
        if (!target.isAlive()) return;
        int ticks = current.ticks;
        if (lashesBack) {
            ticks /= 2;
            Spells.strikeTrue(player, player, player.getMaxHealth() * 0.2f);
            Spells.tell(player, Component.literal("Fixing something greater than you lashes back."));
        }
        var data = target.getPersistentData();
        data.putString(FIXED, current.name());
        data.putLong(FIXED_UNTIL, sl.getGameTime() + ticks);
        switch (current) {
            case NO_ESCAPE -> {
                data.putString(FIXED_ANCHOR, target.getX() + "," + target.getY() + "," + target.getZ());
                Root.apply(target, ticks, RootRestriction.TELEPORT);
            }
            case FALL -> {
                NoHeal.apply(target, ticks);
                Vulnerable.add(target, 0.25f, 0.25f, ticks);
            }
            default -> { }
        }
        AngelOfRedemptionFx.fateLine(sl, player.getEyePosition(), target.getEyePosition(), 0.15f, AngelOfRedemptionFx.HOLY_GOLD, 20);
        fixedLook(sl, target);
    }

    static Current fixedOn(LivingEntity entity) {
        var data = entity.getPersistentData();
        String name = data.getStringOr(FIXED, "");
        if (name.isEmpty()) return null;
        if (data.getLongOr(FIXED_UNTIL, 0L) <= entity.level().getGameTime()) {
            data.remove(FIXED);
            return null;
        }
        try {
            return Current.valueOf(name);
        } catch (IllegalArgumentException broken) {
            return null;
        }
    }

    static AbilityWheel.Result aNewPossibility(ServerPlayer player, ServerLevel sl) {
        LivingEntity aimed = Spells.aimLiving(player, sl, REDEEM_RANGE, false, e -> e != player && Spells.isFriend(player, e));
        LivingEntity target = aimed == null ? player : aimed;
        int broken = possibility(player, sl, target);
        if (broken == 0) {
            for (LivingEntity enemy : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(REDEEM_RANGE),
                    e -> e != player && e.isAlive() && !Spells.isFriend(player, e)))
                enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 200, 1));
            Spells.tell(player, Component.literal("Nothing binds you, so the world around you slows."));
        } else {
            Spells.tell(player, Component.literal("A way out opens where there was none."));
        }
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.HOLY_PILLAR, target.position(), 0f, AngelOfRedemptionFx.HOLY_GOLD, 1f, 30);
        possibilityLook(sl, target);
        return AbilityWheel.Result.DONE;
    }

    /** Breaks every inescapable thing on the target. Returns how many. */
    static int possibility(ServerPlayer player, ServerLevel sl, LivingEntity target) {
        int broken = 0;
        if (Seal.isSealed(target)) { Seal.lift(target); broken++; }
        if (Exile.isExiled(target)) { Exile.bringBack(target); broken++; }
        if (AbilityLock.isLocked(target)) { AbilityLock.lift(target); broken++; }
        if (Silence.isSilenced(target)) { Silence.lift(target); broken++; }
        if (StoredDamage.isStoring(target)) { StoredDamage.cancel(target); broken++; }
        if (!target.getPersistentData().getStringOr(AngelOfRedemptionFate.DEATH_COMING, "").isEmpty()) {
            target.getPersistentData().remove(AngelOfRedemptionFate.DEATH_COMING);
            broken++;
        }
        Circle circle = Circle.on(target);
        if (circle != null && !circle.owner.equals(player.getUUID()) && !(circle.notes.get("owner") instanceof LivingEntity o && Spells.isFriend(player, o))) {
            circle.close();
            broken++;
        }
        boolean danger = target.isInLava() || target.getY() < sl.getMinY() + 2;
        String safe = target.getPersistentData().getStringOr(SAFE, "");
        if (danger && !safe.isEmpty()) {
            String[] at = safe.split(",");
            target.teleportTo(Double.parseDouble(at[0]), Double.parseDouble(at[1]), Double.parseDouble(at[2]));
            target.setDeltaMovement(Vec3.ZERO);
            target.fallDistance = 0;
            target.clearFire();
            broken++;
        }
        return broken;
    }

    enum Future {
        UNHARMED("Unharmed", "Full health, and every bad effect gone."),
        ELSEWHERE("Elsewhere", "Rise where you look, up to 64 blocks away."),
        UNBURDENED("Unburdened", "Madness gone, corruption -20, burdens and artifact downsides silent for 10 minutes.");

        final String title, words;

        Future(String title, String words) {
            this.title = title;
            this.words = words;
        }
    }

    static AbilityWheel.Result throughTheRiver(ServerPlayer player, ServerLevel sl) {
        long ready = player.getPersistentData().getLongOr(RIVER_READY, 0L);
        if (ready > sl.getGameTime()) {
            Spells.tell(player, Component.literal("The River will take you again in " + (ready - sl.getGameTime()) / 20 + " seconds."));
            return AbilityWheel.Result.REFUSED;
        }
        AbilityList list = AbilityList.create("eternal_aeon_river").title("Rise into which future?").glyphs(true);
        for (Future future : Future.values()) list.row(AngelOfRedemptionFx.icon("through_the_river"), future.title, future.words);
        list.onPick((p, picks) -> dive(p, sl, Future.values()[picks.getFirst()]));
        list.open(player);
        return AbilityWheel.Result.DONE;
    }

    static void dive(ServerPlayer player, ServerLevel sl, Future future) {
        player.getPersistentData().putLong(RIVER_READY, sl.getGameTime() + RIVER_COOLDOWN);
        Vec3 elsewhere = future == Future.ELSEWHERE ? Spells.blinkSpot(player, sl, 64) : null;
        Phase.enter(player, RIVER_DIVE, "eternal_aeon_river");
        Invulnerable.grant(player, RIVER_DIVE);
        AngelOfRedemptionFx.river(sl, player, RIVER_DIVE, "eternal_aeon_dive");
        diveLook(sl, player);
        Later.run(sl, RIVER_DIVE, () -> rise(player, sl, future, elsewhere));
    }

    static void rise(ServerPlayer player, ServerLevel sl, Future future, Vec3 elsewhere) {
        if (!player.isAlive()) return;
        Phase.leave(player);
        switch (future) {
            case UNHARMED -> {
                player.setHealth(player.getMaxHealth());
                AngelOfRedemptionCircle.cleanse(player);
            }
            case ELSEWHERE -> {
                if (elsewhere != null) player.teleportTo(elsewhere.x, elsewhere.y, elsewhere.z);
                player.fallDistance = 0;
            }
            case UNBURDENED -> {
                Madness.clear(player);
                SoulCore.setCorruption(player, Math.max(0, SoulCore.getCorruption(player) - 20));
                player.getPersistentData().putLong(UNBURDENED_UNTIL, sl.getGameTime() + UNBURDENED_TICKS);
                endPastSelf(player);
            }
        }
        AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.HOLY_PILLAR, player.position(), 0f, AngelOfRedemptionFx.HOLY_GOLD, 1.2f, 40);
        riseLook(sl, player);
    }

    // =========================
    // Cycle
    // =========================

    enum End {
        DEATH("Death", "It dies; a player or a boss falls to 1 heart."),
        DEFEAT("Defeat", "Every buff ends, Sealed for 15 seconds, Weakness III.");

        final String title, words;

        End(String title, String words) {
            this.title = title;
            this.words = words;
        }
    }

    static AbilityWheel.Result itIsInevitable(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> near = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(REENACT_RANGE),
                e -> e != player && e.isAlive() && e.distanceTo(player) <= REENACT_RANGE
                        && e.getPersistentData().getLongOr(INEVITABLE_READY, 0L) <= sl.getGameTime());
        if (near.isEmpty()) {
            Spells.tell(player, Component.literal("There is nothing here whose end you can name."));
            return AbilityWheel.Result.REFUSED;
        }
        near.sort(Comparator.comparingDouble(player::distanceToSqr));
        List<LivingEntity> shown = near.size() > 12 ? new ArrayList<>(near.subList(0, 12)) : near;
        AbilityList ends = AbilityList.create("eternal_aeon_inevitable_end").title("Name the end").glyphs(true);
        for (End end : End.values()) ends.row(AngelOfRedemptionFx.icon("it_is_inevitable"), end.title, end.words);
        ends.onPick((p, picks) -> {
            End end = End.values()[picks.getFirst()];
            AbilityList who = AbilityList.create("eternal_aeon_inevitable_who").title("Whose? (up to 3)").glyphs(true).maxPicks(3);
            for (LivingEntity one : shown) who.row(AngelOfRedemptionFx.icon("it_is_inevitable"), one.getName().getString(), Math.round(one.distanceTo(p)) + " blocks");
            who.onPick((p2, chosen) -> {
                for (int i : chosen) name(p2, sl, shown.get(i), end);
            });
            who.open(p);
        });
        ends.open(player);
        return AbilityWheel.Result.DONE;
    }

    /** The end is named: in 30 seconds it comes, unless the caster is dead by then. */
    static void name(ServerPlayer player, ServerLevel sl, LivingEntity target, End end) {
        target.getPersistentData().putLong(INEVITABLE_READY, sl.getGameTime() + INEVITABLE_AGAIN);
        AngelOfRedemptionFx.wear(sl, target, AngelOfRedemptionFx.INEVITABLE_SEAL.color(AngelOfRedemptionFx.TULIP_CRIMSON).scale(0.7f).fade(6, 10),
                new Vec3(0, target.getBbHeight() + 0.6, 0), INEVITABLE_DELAY, AngelOfRedemptionFx.tagFor("inevitable"));
        if (target instanceof ServerPlayer victim) Spells.tell(victim, Component.literal("Your end has been named. It comes in 30 seconds."));
        namedLook(sl, target);
        target.getPersistentData().putString(NAMED, player.getStringUUID());
        target.getPersistentData().putLong(NAMED_UNTIL, sl.getGameTime() + INEVITABLE_DELAY + 20);
        Later.run(sl, INEVITABLE_DELAY, () -> {
            if (!isNamed(target)) return;                               // an Uncertain Mist made it uncertain
            target.getPersistentData().remove(NAMED);
            if (!player.isAlive() || player.isRemoved()) return;
            land(player, target, end);
        });
    }

    private static final String NAMED = "eternal_aeon_end_named", NAMED_UNTIL = "eternal_aeon_end_until";

    /** Its end was named and has not come yet. (After a restart it never comes, so the name only counts for as long as it takes.) */
    public static boolean isNamed(LivingEntity target) {
        return target.getPersistentData().contains(NAMED) && target.level().getGameTime() <= namedUntil(target);
    }

    /** The game time by which a named end has come. */
    public static long namedUntil(LivingEntity target) {
        return target.getPersistentData().getLongOr(NAMED_UNTIL, 0L);
    }

    /** Whoever named its end (their UUID as text), or "". */
    public static String namedBy(LivingEntity target) {
        return target.getPersistentData().getStringOr(NAMED, "");
    }

    /** The named end does not come after all (the Chaos Mist Pathway's Nothing Is Certain). */
    public static void unname(LivingEntity target) {
        target.getPersistentData().remove(NAMED);
        if (target.level() instanceof ServerLevel sl) net.lukario.circleofinevitability.particles.fx.ParticleShapes.clearModels(sl, target, AngelOfRedemptionFx.tagFor("inevitable"));
    }

    static void land(ServerPlayer player, LivingEntity target, End end) {
        if (!target.isAlive() || !(target.level() instanceof ServerLevel tl)) return;
        DeathWard.disarm(target);
        Invulnerable.end(target);
        if (Phase.isPhased(target)) Phase.leave(target);
        target.getPersistentData().putBoolean("eternal_aeon_inevitable", true);
        if (end == End.DEATH) {
            if (target instanceof Player || Spells.isBoss(target)) target.setHealth(Math.min(target.getHealth(), 2f));
            else target.hurtServer(tl, tl.damageSources().genericKill(), Float.MAX_VALUE);
        } else {
            for (MobEffectInstance effect : new ArrayList<>(target.getActiveEffects()))
                if (effect.getEffect().value().isBeneficial()) target.removeEffect(effect.getEffect());
            Seal.apply(target, 300);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 2));
        }
        target.getPersistentData().remove("eternal_aeon_inevitable");
        endLook(tl, target);
    }

    static AbilityWheel.Result theGreatCycle(ServerPlayer player, ServerLevel sl) {
        List<AngelOfRedemptionCircle.Fate> fates = new ArrayList<>();
        AbilityList list = AbilityList.create("eternal_aeon_great_cycle").title("The fate that falls on them all").glyphs(true);
        for (AngelOfRedemptionCircle.Fate fate : AngelOfRedemptionCircle.Fate.values())
            if (fate.kinds.contains(AngelOfRedemptionCircle.Kind.ENEMY) || fate.kinds.contains(AngelOfRedemptionCircle.Kind.PLACE) && fate != AngelOfRedemptionCircle.Fate.SANCTUARY) {
                fates.add(fate);
                list.row(AngelOfRedemptionFx.icon("it_is_inevitable"), fate.title, fate.words);
            }
        list.onPick((p, picks) -> greatCycle(p, sl, fates.get(picks.getFirst())));
        list.open(player);
        return AbilityWheel.Result.DONE;
    }

    /** Every enemy within 64 blocks loops each time it acts, for 27 seconds; then the fate falls on them all. */
    static Circle greatCycle(ServerPlayer player, ServerLevel sl, AngelOfRedemptionCircle.Fate fate) {
        Circle old = Circle.ownedBy(player);
        if (old != null) AngelOfRedemptionCircle.ended(player, sl, old);
        Circle circle = Circle.draw(player, "great_cycle", java.util.EnumSet.of(Circle.Reset.BODY, Circle.Reset.PLACE), 1000,
                (c, members) -> {
                    for (LivingEntity one : members) AngelOfRedemptionCircle.befall(player, sl, one, fate);
                });
        circle.notes.put("triggers", java.util.EnumSet.of(AngelOfRedemptionCircle.Trigger.ATTACKS, AngelOfRedemptionCircle.Trigger.CASTS));
        circle.notes.put("owner", player);
        circle.onLoop(AngelOfRedemptionFx::loopBack);
        for (LivingEntity enemy : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(GREAT_CYCLE_RANGE),
                e -> e != player && e.isAlive() && !Spells.isFriend(player, e) && e.distanceTo(player) <= GREAT_CYCLE_RANGE))
            circle.add(enemy);
        AngelOfRedemptionFx.floor(sl, AngelOfRedemptionFx.GREAT_CYCLE, player.position(), 12, AngelOfRedemptionFx.PATHWAY_COLOR, GREAT_CYCLE_TICKS, 2f, null);
        greatCycleLook(sl, player, circle.members());
        Later.run(sl, GREAT_CYCLE_TICKS, circle::fulfil);
        return circle;
    }

    static AbilityWheel.Result everySuffering(ServerPlayer player, ServerLevel sl) {
        List<Sufferings.Suffering> ledger = Sufferings.of(player);
        if (ledger.isEmpty()) {
            Spells.tell(player, Component.literal("Your ledger of sufferings is empty."));
            return AbilityWheel.Result.REFUSED;
        }
        List<LivingEntity> enemies = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(EVERY_SUFFERING_RANGE),
                e -> e != player && e.isAlive() && !Spells.isFriend(player, e) && e.distanceTo(player) <= EVERY_SUFFERING_RANGE);
        for (Sufferings.Suffering one : ledger)
            for (LivingEntity enemy : enemies) reenact(player, sl, one.byKind(), enemy, 1.5f);
        Sufferings.clear(player);
        AngelOfRedemptionFx.floor(sl, AngelOfRedemptionFx.ERUPT_RING, player.position(), EVERY_SUFFERING_RANGE, AngelOfRedemptionFx.SEPIA, 30, 3f, null);
        everySufferingLook(sl, player);
        Spells.tell(player, Component.literal("The Calamity of the Aeon: every suffering, given back at once."));
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Looks and sounds (particles in AngelOfRedemptionFx, sounds in sounds/eternal_aeon/)
    // =========================

    private static final String REENACT_SOUND_AT = "eternal_aeon_reenact_sound_at";

    /** A Suffering given back: sepia memories and cracks burst off the one who suffers it. Mobs use it too. */
    static void reenactLook(ServerLevel sl, LivingEntity target) {
        Vec3 chest = AngelOfRedemption.chest(target);
        AngelOfRedemptionFx.memories(sl, chest, 5, 0.5);
        AngelOfRedemptionFx.cracks(sl, chest, AngelOfRedemptionFx.SEPIA, 4, 0.4);
        if (target.getPersistentData().getLongOr(REENACT_SOUND_AT, -1L) == sl.getGameTime()) return;    // one sound a tick (Every Suffering)
        target.getPersistentData().putLong(REENACT_SOUND_AT, sl.getGameTime());
        AngelOfRedemptionFx.sound(sl, target.position(), "reenactment", 1f, 1f);
    }

    /** Where you stood before stepping back: memories and loop arrows left behind. */
    static void leftLook(ServerLevel sl, LivingEntity who) {
        AngelOfRedemptionFx.memories(sl, AngelOfRedemption.chest(who), 8, 0.5);
        ParticleShapes.burst(sl, AngelOfRedemptionFx.LOOP, AngelOfRedemption.chest(who), 4, 0.02, 0.06);
    }

    /** Wearing a past self: sepia memories swirl round you. */
    static void pastSelfLook(ServerLevel sl, LivingEntity who) {
        Vec3 chest = AngelOfRedemption.chest(who);
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            ParticleShapes.spawn(sl, AngelOfRedemptionFx.MEMORY, chest.add(out.scale(1.1)).add(0, (i % 3 - 1) * 0.4, 0),
                    new Vec3(-out.z, 0.01, out.x).scale(0.1));
        }
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.MOTE.color(AngelOfRedemptionFx.SEPIA), chest, 10, 0.5, 0.03);
        AngelOfRedemptionFx.sound(sl, who.position(), "past_self", 1f, 1f);
    }

    /** Past sins anchored: black thorns and ash close in on the sinner. */
    static void sinsLook(ServerLevel sl, LivingEntity target) {
        Vec3 chest = AngelOfRedemption.chest(target);
        for (int i = 0; i < 16; i++) {
            Vec3 out = new Vec3(sl.getRandom().nextDouble() - 0.5, sl.getRandom().nextDouble() - 0.3, sl.getRandom().nextDouble() - 0.5).normalize().scale(1.6);
            ParticleShapes.spawn(sl, AngelOfRedemptionFx.THORN.gravity(0f), chest.add(out), out.scale(-0.09));
        }
        AngelOfRedemptionFx.cracks(sl, chest, AngelOfRedemptionFx.TULIP_CRIMSON, 4, 0.4);
        AngelOfRedemptionFx.motes(sl, AngelOfRedemptionFx.ASH, target.getEyePosition().add(0, 0.4, 0), 8, 0.4, 0.02);
        AngelOfRedemptionFx.sound(sl, target.position(), "sins_come_due", 1f, 1f);
    }

    /** A false cause planted: a memory that never was drifts into its head, and something cracks. */
    static void falseCauseLook(ServerLevel sl, LivingEntity target) {
        Vec3 head = target.getEyePosition();
        for (int i = 0; i < 6; i++) {
            Vec3 from = head.add((sl.getRandom().nextDouble() - 0.5) * 2, 0.8 + sl.getRandom().nextDouble() * 0.6, (sl.getRandom().nextDouble() - 0.5) * 2);
            ParticleShapes.spawn(sl, AngelOfRedemptionFx.MEMORY.gravity(0f), from, head.subtract(from).scale(0.07));
        }
        AngelOfRedemptionFx.cracks(sl, head, AngelOfRedemptionFx.SEPIA, 3, 0.3);
        AngelOfRedemptionFx.sound(sl, target.position(), "false_cause", 1f, 1f);
    }

    /** Fixed onto a current: threads of the River pulled taut round it. */
    static void fixedLook(ServerLevel sl, LivingEntity target) {
        Vec3 chest = AngelOfRedemption.chest(target);
        AngelOfRedemptionFx.fateStream(sl, chest.add(0, -1, 0), chest.add(0, 1.2, 0), AngelOfRedemptionFx.HOLY_GOLD, 6);
        ParticleShapes.ring(sl, AngelOfRedemptionFx.THREAD.color(AngelOfRedemptionFx.HOLY_GOLD), chest, 0.7, 8, 0);
        AngelOfRedemptionFx.sound(sl, target.position(), "fixed_fate", 1f, 1f);
    }

    /** A way out where there was none: holy light and petals, and its bonds falling away. */
    static void possibilityLook(ServerLevel sl, LivingEntity target) {
        AngelOfRedemptionFx.holyColumn(sl, target.position(), 1, 4, 40);
        AngelOfRedemptionFx.petals(sl, target.position(), 1.5, 3, 14);
        AngelOfRedemptionFx.ripples(sl, AngelOfRedemption.chest(target), AngelOfRedemptionFx.HOLY_GOLD, 2);
        AngelOfRedemptionFx.sound(sl, target.position(), "a_new_possibility", 1f, 1f);
    }

    /** Diving into the River of Fate: a splash of its drops and rings spreading where you went in. */
    static void diveLook(ServerLevel sl, LivingEntity who) {
        Vec3 feet = who.position().add(0, 0.2, 0);
        ParticleShapes.cone(sl, AngelOfRedemptionFx.DROP, feet, new Vec3(0, 1, 0), 70, 24, 0.15, 0.35);
        AngelOfRedemptionFx.ripples(sl, feet, AngelOfRedemptionFx.RIVER_BLUE, 3);
        AngelOfRedemptionFx.sound(sl, who.position(), "river_dive", 1f, 1f);
    }

    /** Rising out of it in holy light. */
    static void riseLook(ServerLevel sl, LivingEntity who) {
        AngelOfRedemptionFx.holyColumn(sl, who.position(), 1, 5, 40);
        ParticleShapes.cone(sl, AngelOfRedemptionFx.DROP, who.position().add(0, 0.3, 0), new Vec3(0, 1, 0), 50, 16, 0.1, 0.3);
        AngelOfRedemptionFx.sound(sl, who.position(), "river_rise", 1f, 1f);
    }

    /** An end named: the thorny end mark over it and thorns closing in. */
    static void namedLook(ServerLevel sl, LivingEntity target) {
        ParticleShapes.spawn(sl, AngelOfRedemptionFx.MARK.lifetime(50), target.getEyePosition().add(0, 1.1, 0));
        ParticleShapes.ring(sl, AngelOfRedemptionFx.THORN.gravity(0f), AngelOfRedemption.chest(target), 1.2, 12, -0.05);
        AngelOfRedemptionFx.sound(sl, target.position(), "it_is_inevitable", 1.2f, 1f);
    }

    /** The named end comes: a great burst of thorns and crimson. */
    static void endLook(ServerLevel sl, LivingEntity target) {
        Vec3 chest = AngelOfRedemption.chest(target);
        AngelOfRedemptionFx.thornBurst(sl, chest, 30, 0.5);
        AngelOfRedemptionFx.cracks(sl, chest, AngelOfRedemptionFx.TULIP_CRIMSON, 8, 0.6);
        AngelOfRedemptionFx.petals(sl, target.position(), 1.5, 2.5, 16);
        ParticleShapes.spawn(sl, AngelOfRedemptionFx.MARK.size(0.5f).endSize(0.8f), target.getEyePosition().add(0, 0.6, 0));
        AngelOfRedemptionFx.sound(sl, target.position(), "inevitable_end", 1.5f, 1f);
    }

    /** The Great Cycle turns: loop arrows round its edge and round everyone caught in it. */
    static void greatCycleLook(ServerLevel sl, ServerPlayer player, List<LivingEntity> caught) {
        ParticleShapes.ring(sl, AngelOfRedemptionFx.LOOP.lifetime(30, 10), player.position().add(0, 0.4, 0), 12, 48, 0);
        ParticleShapes.ring(sl, AngelOfRedemptionFx.MOTE.gravity(0f), player.position().add(0, 0.4, 0), 2, 40, 0.4);
        for (LivingEntity one : caught) AngelOfRedemptionFx.loopLook(sl, one);
        AngelOfRedemptionFx.sound(sl, player.position(), "great_cycle", 2f, 1f);
    }

    /** The Calamity of the Aeon: every suffering bursts out of you at once. */
    static void everySufferingLook(ServerLevel sl, ServerPlayer player) {
        Vec3 chest = AngelOfRedemption.chest(player);
        ParticleShapes.burst(sl, AngelOfRedemptionFx.MEMORY, chest, 30, 0.2, 0.6);
        AngelOfRedemptionFx.thornBurst(sl, chest, 30, 0.7);
        AngelOfRedemptionFx.ripples(sl, chest, AngelOfRedemptionFx.SEPIA, 4);
        AngelOfRedemptionFx.sound(sl, player.position(), "every_suffering", 2f, 1f);
    }

    /** An ally redeemed: a bell of light over them and holy light rising. */
    static void redeemLook(ServerLevel sl, LivingEntity saved) {
        AngelOfRedemptionFx.holyColumn(sl, saved.position(), 0.8, 4, 30);
        AngelOfRedemptionFx.bells(sl, saved.getEyePosition().add(0, 0.6, 0), 6, 0.4);
        AngelOfRedemptionFx.sound(sl, saved.position(), "redemption", 1.2f, 1f);
    }

    // =========================
    // Passives
    // =========================

    /** A Sinner (Sequence 2), or anyone wearing a past self: Depraved Nature. */
    static boolean depraved(Player player) {
        if (!SoulCore.getPathway(player).equals(AngelOfRedemption.PATHWAY) && !inPastSelf(player)) return false;
        if (inPastSelf(player)) return true;
        return Beyonder.hasSequence(player, AngelOfRedemption.SINNER) && !Beyonder.hasSequence(player, AngelOfRedemption.ANGEL_OF_REDEMPTION);
    }

    /** Redemption Instinct: an ally within 24 blocks of an Angel of Redemption who would die is redeemed instead. */
    static boolean redeem(LivingEntity dead, ServerLevel sl) {
        if (fixedOn(dead) == Current.LIVE) {
            dead.setHealth(2f);
            return true;
        }
        if (dead.getPersistentData().getBooleanOr("eternal_aeon_inevitable", false)) return false;
        for (ServerPlayer angel : sl.players()) {
            boolean instinct = AngelOfRedemption.isAngelOfRedemption(angel, AngelOfRedemption.ANGEL_OF_REDEMPTION) || AngelOfRedemptionLent.redemptionLent(angel);
            if (angel == dead || !instinct || angel.distanceTo(dead) > REDEEM_RANGE
                    || !Spells.isFriend(angel, dead) || angel.getPersistentData().getLongOr(REDEEM_READY, 0L) > sl.getGameTime()) continue;
            angel.getPersistentData().putLong(REDEEM_READY, sl.getGameTime() + REDEEM_EVERY);
            dead.setHealth(dead.getMaxHealth() * 0.3f);
            AngelOfRedemptionFx.flash(sl, AngelOfRedemptionFx.REDEMPTION_BELL, dead.getEyePosition().add(0, 0.8, 0), 0f, AngelOfRedemptionFx.HOLY_GOLD, 0.7f, 30);
            redeemLook(sl, dead);
            Spells.tell(angel, Component.literal(dead.getName().getString() + " is redeemed."));
            return true;
        }
        return false;
    }

    /** Inevitability: once every 10 minutes, an Eternal Aeon who dies returns to where and how they were 10 seconds before. */
    static boolean inevitability(LivingEntity dead, ServerLevel sl) {
        if (!(dead instanceof ServerPlayer player) || !AngelOfRedemption.isAngelOfRedemption(player, AngelOfRedemption.ETERNAL_AEON)) return false;
        if (player.getPersistentData().getLongOr(INEVITABILITY_READY, 0L) > sl.getGameTime()) return false;
        player.getPersistentData().putLong(INEVITABILITY_READY, sl.getGameTime() + INEVITABILITY_EVERY);
        player.setHealth(player.getMaxHealth() * 0.25f);
        back(player, sl, INEVITABILITY_BACK, "inevitability");
        if (player.getHealth() <= 0) player.setHealth(player.getMaxHealth() * 0.25f);
        Spells.tell(player, Component.literal("It is not yet your end. The Circle turns back."));
        return true;
    }

    /** Once a second for every player (whatever their Pathway: a past self must still wear off). */
    static void everySecond(ServerPlayer player, ServerLevel sl) {
        var data = player.getPersistentData();
        if (data.contains(PAST_SELF_UNTIL) && data.getLongOr(PAST_SELF_UNTIL, 0L) <= sl.getGameTime()) endPastSelf(player);
        boolean lent = AngelOfRedemptionLent.remembered(player);       // a Uniqueness lending Return to the Past
        if (!lent && !SoulCore.getPathway(player).equals(AngelOfRedemption.PATHWAY) && !inPastSelf(player)) return;
        if (!lent && !Beyonder.hasSequence(player, AngelOfRedemption.SINNER) && !inPastSelf(player)) {
            if (player.onGround()) data.putString(SAFE, player.getX() + "," + player.getY() + "," + player.getZ());
            return;
        }
        Deque<Moment> kept = MOMENTS_KEPT.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        kept.addLast(new Moment(player.position(), player.getYRot(), sl.dimension(), SoulCore.getSpirituality(player), sl.getGameTime()));
        while (kept.size() > AEON_MOMENT + 1) kept.removeFirst();
        Rewind.remember(player, AEON_MOMENT);
        if (player.onGround() && !player.isInLava()) data.putString(SAFE, player.getX() + "," + player.getY() + "," + player.getZ());
    }

    static void clearState(Player player) {
        MOMENTS_KEPT.remove(player.getUUID());
        endPastSelf(player);
    }

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class TrinityEvents {

        @SubscribeEvent
        public static void onTrinityTick(TickEvent.PlayerTickEvent.Post event) {
            if (event.player() instanceof ServerPlayer player && player.tickCount % 20 == 3 && player.level() instanceof ServerLevel sl)
                everySecond(player, sl);
        }

        @SubscribeEvent
        public static void onTrinityLivingTick(LivingEvent.LivingTickEvent event) {
            LivingEntity entity = event.getEntity();
            if (entity.level().isClientSide() || entity.tickCount % 10 != 0 || fixedOn(entity) != Current.NO_ESCAPE) return;
            String[] at = entity.getPersistentData().getStringOr(FIXED_ANCHOR, "").split(",");
            if (at.length != 3) return;
            Vec3 anchor = new Vec3(Double.parseDouble(at[0]), Double.parseDouble(at[1]), Double.parseDouble(at[2]));
            if (entity.position().distanceTo(anchor) > 16) entity.teleportTo(anchor.x, anchor.y, anchor.z);
        }

        @SubscribeEvent
        public static boolean onTrinityAttack(LivingAttackEvent event) {
            if (event.getEntity().level().isClientSide()) return false;
            return event.getSource().getEntity() instanceof LivingEntity attacker && fixedOn(attacker) == Current.MISS
                    && attacker.getRandom().nextBoolean();
        }

        @SubscribeEvent
        public static void onTrinityHurt(LivingHurtEvent event) {
            if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()) return;
            if (AngelOfRedemption.isAngelOfRedemption(player, AngelOfRedemption.SUFFERER) && event.getSource().getEntity() != null)
                event.setAmount(event.getAmount() * PRESENT_CUT);
            if (depraved(player) && event.getSource().getEntity() instanceof LivingEntity attacker
                    && PURIFIERS.contains(Beyonders.pathwayOf(attacker)))
                event.setAmount(event.getAmount() * PURIFIED);
        }

        @SubscribeEvent
        public static void onTrinityDamage(LivingDamageEvent event) {
            LivingEntity victim = event.getEntity();
            if (victim.level().isClientSide() || fixedOn(victim) != Current.LIVE) return;
            event.setAmount(Math.min(event.getAmount(), Math.max(0, victim.getHealth() - 2f)));
        }

        @SubscribeEvent
        public static void onTrinityLogin(PlayerEvent.PlayerLoggedInEvent event) {
            endPastSelf(event.getEntity());
        }

        @SubscribeEvent
        public static void onTrinityClone(PlayerEvent.Clone event) {
            var old = event.getOriginal().getPersistentData();
            if (!old.contains(TRUE_PATHWAY)) return;
            Player now = event.getEntity();
            SoulCore.setPathway(now, old.getStringOr(TRUE_PATHWAY, AngelOfRedemption.PATHWAY));
            SoulCore.setSequence(now, old.getIntOr(TRUE_SEQUENCE, AngelOfRedemption.SINNER));
            // in case the Pathway is copied over after this: the next second puts it right
            now.getPersistentData().putString(TRUE_PATHWAY, old.getStringOr(TRUE_PATHWAY, AngelOfRedemption.PATHWAY));
            now.getPersistentData().putInt(TRUE_SEQUENCE, old.getIntOr(TRUE_SEQUENCE, AngelOfRedemption.SINNER));
            now.getPersistentData().putLong(PAST_SELF_UNTIL, 0L);
        }
    }

    /** Kept so a mob kit can count a mob's sins too. */
    static float mobSins(Mob mob) {
        return sins(mob);
    }
}
