package net.lukario.circleofinevitability.item.artifacts.death;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathwayFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.DeathPathwayFx.SerpentStage;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.death.UpperDeathPathwayLent;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Fallen;
import net.lukario.circleofinevitability.combat.Gaze;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Ray;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.item.artifacts.death.ServantAbility.Role;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Corrosion;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Dispel;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Legion;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Nocturnality;
import net.lukario.circleofinevitability.status.Pallor;
import net.lukario.circleofinevitability.status.Seal;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Unreadable;
import net.lukario.circleofinevitability.combat.Timers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jspecify.annotations.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The Death Servant's upper abilities: everything the Death (the Death Pathway) holds from Undying (4) to Death (0),
 * cast by the servant on its own, and the abilities only Death's herald has (sequence -1). The lower half (9 to 5) is
 * ServantAbilitiesLower.
 *
 * The servant casts with its own body: it turns to look, and what it hits turns on it. Numbers are the Pathway's,
 * often lower (the servant never pays spirituality and has every Sequence at once), and scaled by servant.power():
 * 1 with the lantern awake in the off hand, 0.5 sealed. Lengths shrink to 75% while sealed (UpperDeathCast.ticks).
 * The strongest need the lantern awake. The ULTIMATE ones cost the owner a tenth of their life (DeathServant.cast);
 * Death Decree and the Cycle of Reincarnation, which are not ULTIMATE, take a share of the owner's spirituality, or
 * blood when they have too little of it (UpperDeathCast.canPay / pay).
 *
 *   Seq 4  Withering Wind, Sealing, Spirit Step, Spirit Body, Reincarnation, Feathered Serpent
 *   Seq 3  Ferryman's Gaze, Hands of the Ferryman, Ferry Across the Styx
 *   Seq 2  Absolute Death, Nation of the Dead*, Pale-White Flame, King of the Dead*
 *   Seq 1  Death Decree*, Pale World*, Soul Control*, Feather Seal*, Pale Death*
 *   Seq 0  Eternal Sleep*, Endpoint*, Cycle of Reincarnation*
 *   Extra  Reaper's Harvest, Soul Lances, Death's Bulwark, Styx Chains, Tolling Knell, Soul Harvest, The Last Hour*
 *   (* needs the lantern awake)
 */
public final class ServantAbilitiesUpper {

    private ServantAbilitiesUpper() {}

    @FunctionalInterface
    interface Check {
        boolean test(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl);
    }

    @FunctionalInterface
    interface Use {
        void run(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl);
    }

    /** One ability: the shared checks (alive, a server level, awake when it must be) wrap its own. */
    private static ServantAbility ability(String id, int sequence, Role role, int cooldownTicks, boolean requiresAwake,
                                          Check check, Use use) {
        return new ServantAbility() {
            @Override public String id() { return id; }
            @Override public int sequence() { return sequence; }
            @Override public Role role() { return role; }
            @Override public int cooldownTicks() { return cooldownTicks; }
            @Override public boolean requiresAwake() { return requiresAwake; }

            @Override
            public boolean canUse(DeathServant servant, Player owner, @Nullable LivingEntity target) {
                ServerLevel sl = UpperDeathCast.level(servant);
                if (sl == null || owner == null || !servant.isAlive() || !owner.isAlive() || owner.level() != sl) return false;
                if (requiresAwake && !servant.awake()) return false;
                if (servant.power() <= 0f) return false;
                return check.test(servant, owner, target, sl);
            }

            @Override
            public void use(DeathServant servant, Player owner, @Nullable LivingEntity target) {
                ServerLevel sl = UpperDeathCast.level(servant);
                if (sl == null || owner == null) return;
                use.run(servant, owner, target, sl);
            }
        };
    }

    public static void registerAll() {
        UpperDeathPathwayLent.wake();
        // Undying (4)
        ServantAbilities.register(ability("withering_wind", 4, Role.CONTROL, 240, false, ServantAbilitiesUpper::canWind, ServantAbilitiesUpper::witheringWind));
        ServantAbilities.register(ability("sealing", 4, Role.CONTROL, 400, false, ServantAbilitiesUpper::canSeal, ServantAbilitiesUpper::sealing));
        ServantAbilities.register(ability("spirit_step", 4, Role.MELEE, 120, false, ServantAbilitiesUpper::canStep, ServantAbilitiesUpper::spiritStep));
        ServantAbilities.register(ability("spirit_body", 4, Role.GUARD, 600, false, ServantAbilitiesUpper::canSpiritBody, ServantAbilitiesUpper::spiritBody));
        ServantAbilities.register(ability("reincarnation", 4, Role.SUPPORT, 2400, false, ServantAbilitiesUpper::canReincarnate, ServantAbilitiesUpper::reincarnation));
        ServantAbilities.register(ability("feathered_serpent", 4, Role.MELEE, 1800, false, ServantAbilitiesUpper::canSerpent, ServantAbilitiesUpper::featheredSerpent));
        // Ferryman (3)
        ServantAbilities.register(ability("ferrymans_gaze", 3, Role.CONTROL, 600, false, ServantAbilitiesUpper::canGaze, ServantAbilitiesUpper::ferrymansGaze));
        ServantAbilities.register(ability("hands_of_the_ferryman", 3, Role.MELEE, 100, false, ServantAbilitiesUpper::canHands, ServantAbilitiesUpper::handsOfTheFerryman));
        ServantAbilities.register(ability("ferry_across_the_styx", 3, Role.SUPPORT, 1200, false, ServantAbilitiesUpper::canFerry, ServantAbilitiesUpper::ferryAcrossTheStyx));
        // Death Consul (2)
        ServantAbilities.register(ability("absolute_death", 2, Role.CONTROL, 800, false, ServantAbilitiesUpper::canAbsolute, ServantAbilitiesUpper::absoluteDeath));
        ServantAbilities.register(ability("nation_of_the_dead", 2, Role.ULTIMATE, 2400, true, ServantAbilitiesUpper::canNation, ServantAbilitiesUpper::nationOfTheDead));
        ServantAbilities.register(ability("pale_white_flame", 2, Role.RANGED, 300, false, ServantAbilitiesUpper::canFlame, ServantAbilitiesUpper::paleWhiteFlame));
        ServantAbilities.register(ability("king_of_the_dead", 2, Role.SUPPORT, 1800, true, ServantAbilitiesUpper::canKing, ServantAbilitiesUpper::kingOfTheDead));
        // Pale Emperor (1)
        ServantAbilities.register(ability("death_decree", 1, Role.RANGED, 900, true, ServantAbilitiesUpper::canDecree, ServantAbilitiesUpper::deathDecree));
        ServantAbilities.register(ability("pale_world", 1, Role.CONTROL, 1800, true, ServantAbilitiesUpper::canPaleWorld, ServantAbilitiesUpper::paleWorld));
        ServantAbilities.register(ability("soul_control", 1, Role.CONTROL, 1200, true, ServantAbilitiesUpper::canSoulControl, ServantAbilitiesUpper::soulControl));
        ServantAbilities.register(ability("feather_seal", 1, Role.CONTROL, 1200, true, ServantAbilitiesUpper::canFeatherSeal, ServantAbilitiesUpper::featherSeal));
        ServantAbilities.register(ability("pale_death", 1, Role.CONTROL, 900, true, ServantAbilitiesUpper::canPaleDeath, ServantAbilitiesUpper::paleDeath));
        // Death (0)
        ServantAbilities.register(ability("eternal_sleep", 0, Role.ULTIMATE, 2400, true, ServantAbilitiesUpper::canSleep, ServantAbilitiesUpper::eternalSleep));
        ServantAbilities.register(ability("endpoint", 0, Role.ULTIMATE, 3000, true, ServantAbilitiesUpper::canEndpoint, ServantAbilitiesUpper::endpoint));
        ServantAbilities.register(ability("cycle_of_reincarnation", 0, Role.SUPPORT, 6000, true, ServantAbilitiesUpper::canCycle, ServantAbilitiesUpper::cycleOfReincarnation));
        // Death's herald, the servant's own
        ServantAbilities.register(ability("reapers_harvest", -1, Role.MELEE, 80, false, ServantAbilitiesUpper::canHarvest, ServantAbilitiesUpper::reapersHarvest));
        ServantAbilities.register(ability("soul_lances", -1, Role.RANGED, 50, false, ServantAbilitiesUpper::canLances, ServantAbilitiesUpper::soulLances));
        ServantAbilities.register(ability("deaths_bulwark", -1, Role.GUARD, 300, false, ServantAbilitiesUpper::canBulwark, ServantAbilitiesUpper::deathsBulwark));
        ServantAbilities.register(ability("styx_chains", -1, Role.CONTROL, 280, false, ServantAbilitiesUpper::canChains, ServantAbilitiesUpper::styxChains));
        ServantAbilities.register(ability("tolling_knell", -1, Role.CONTROL, 500, false, ServantAbilitiesUpper::canKnell, ServantAbilitiesUpper::tollingKnell));
        ServantAbilities.register(ability("soul_harvest", -1, Role.SUPPORT, 400, false, ServantAbilitiesUpper::canSoulHarvest, ServantAbilitiesUpper::soulHarvest));
        ServantAbilities.register(ability("the_last_hour", -1, Role.ULTIMATE, 3600, true, ServantAbilitiesUpper::canLastHour, ServantAbilitiesUpper::theLastHour));
    }

    // =========================================================================================================
    // Undying (4)
    // =========================================================================================================

    // Withering Wind: a cone WIND_LENGTH long, WIND_ANGLE each side, toward the target. Non-boss mobs of up to
    // WIND_KILLS * power max health, and summons, crumble; the rest rot (WIND_DECAY) and cannot heal for WIND_TICKS.
    static final double WIND_LENGTH = 10.0;
    static final double WIND_ANGLE = 35.0;
    static final float WIND_DECAY = 0.15f;
    static final int WIND_TICKS = 200;
    static final float WIND_KILLS = 60f;

    private static boolean canWind(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        return UpperDeathCast.inReach(servant, owner, target, WIND_LENGTH) != null;
    }

    private static void witheringWind(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (target == null) return;
        UpperDeathCast.face(servant, target);
        DeathPathwayFx.witheringWind(sl, servant, WIND_LENGTH, WIND_ANGLE);
        int ticks = UpperDeathCast.ticks(servant, WIND_TICKS);
        for (LivingEntity enemy : UpperDeathCast.foesInCone(servant, owner, sl, servant.getEyePosition(),
                UpperDeathCast.toward(servant, target), WIND_LENGTH, WIND_ANGLE)) {
            boolean summoned = Marionette.isSummoned(enemy) || Construct.isBuilt(enemy);
            if (UpperDeathCast.weakMob(enemy, WIND_KILLS * servant.power()) || summoned) {
                DeathPathwayFx.crumble(sl, enemy);
                UpperDeathCast.kill(servant, enemy);
                if (enemy.isAlive() && summoned && enemy instanceof Mob mob) Marionette.collapse(mob);
                continue;
            }
            Decay.apply(enemy, ticks, WIND_DECAY);
            NoHeal.apply(enemy, ticks);
            DeathPathwayFx.withering(sl, enemy);
            DeathPathwayFx.status(enemy, DeathPathwayFx.Status.WITHERING, ticks);
        }
    }

    // Sealing: the target can use no abilities and cannot teleport for SEAL_TICKS (nothing that cleanses opens it).
    static final double SEAL_RANGE = 24.0;
    static final int SEAL_TICKS = 160;

    private static boolean canSeal(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        LivingEntity aim = UpperDeathCast.inReach(servant, owner, target, SEAL_RANGE);
        return aim != null && !Seal.isSealed(aim);
    }

    private static void sealing(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (target == null) return;
        UpperDeathCast.face(servant, target);
        int ticks = UpperDeathCast.ticks(servant, SEAL_TICKS);
        String tag = DeathPathwayFx.tagFor("servant_sealing");
        Seal.apply(target, ticks);
        DeathPathwayFx.sealing(sl, target, ticks, tag);
        Later.run(sl, ticks, () -> DeathPathwayFx.sealingEnd(sl, target, tag));
    }

    // Spirit Step: across the Spirit World to just behind the target, hidden STEP_HIDDEN, and a blow from there.
    static final double STEP_MIN = 6.0;
    static final double STEP_RANGE = 32.0;
    static final int STEP_HIDDEN = 30;
    static final float STEP_DAMAGE = 10f;

    private static boolean canStep(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (target == null || !UpperDeathCast.foe(owner, servant, target) || !Teleport.canGo(servant)) return false;
        double distance = target.distanceTo(servant);
        return distance <= STEP_RANGE && (distance > STEP_MIN || !servant.hasLineOfSight(target));
    }

    private static void spiritStep(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (target == null) return;
        Vec3 behind = target.position().subtract(Spells.flatLook(target).scale(1.8)).add(0, 0.5, 0);
        Vec3 spot = Teleport.standNear(servant, sl, behind, 3.0);
        if (spot == null) return;
        Vec3 from = servant.position();
        if (!Teleport.of(servant).go(sl, spot)) return;
        DeathPathwayFx.spiritStep(sl, servant, from, spot);
        Concealment.hide(servant, STEP_HIDDEN);
        UpperDeathCast.face(servant, target);
        UpperDeathCast.hit(servant, target, STEP_DAMAGE * servant.power());
    }

    // Spirit Body: half spirit for SPIRIT_TICKS: far less hurt (Resistance III, 60%), and mobs lose it beyond
    // SPIRIT_UNREADABLE. Taken when it is hurt or hunted.
    static final int SPIRIT_TICKS = 200;
    static final double SPIRIT_UNREADABLE = 8.0;
    static final String SPIRIT_UNTIL = "coi_death_servant_spirit_body_until";

    private static boolean canSpiritBody(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (Timers.active(servant, SPIRIT_UNTIL)) return false;
        if (servant.getHealth() < servant.getMaxHealth() * 0.7f) return true;
        int hunting = 0;
        for (LivingEntity one : UpperDeathCast.foesAround(servant, owner, sl, servant.position(), 12)) {
            if (one instanceof Mob mob && mob.getTarget() == servant) hunting++;
        }
        return hunting >= 2;
    }

    private static void spiritBody(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        int ticks = UpperDeathCast.ticks(servant, SPIRIT_TICKS);
        String tag = DeathPathwayFx.tagFor("servant_spirit_body");
        Timers.start(servant, SPIRIT_UNTIL, ticks);
        servant.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, ticks, 2));
        Unreadable.apply(servant, ticks, SPIRIT_UNREADABLE);
        DeathPathwayFx.spiritBody(sl, servant, ticks, tag);
        Later.run(sl, ticks, () -> {
            DeathPathwayFx.spiritBodyEnd(sl, servant, tag);
            Timers.clear(servant, SPIRIT_UNTIL);
        });
    }

    // Reincarnation: the servant keeps a second life for REBIRTH_TICKS: when it would fall it rises on the spot at
    // REBIRTH_HEALTH, cleansed and hidden a moment.
    static final int REBIRTH_TICKS = 6000;
    static final float REBIRTH_HEALTH = 0.6f;

    private static boolean canReincarnate(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        return !DeathWard.isArmed(servant);
    }

    private static void reincarnation(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        int ticks = UpperDeathCast.ticks(servant, REBIRTH_TICKS);
        DeathWard.arm(servant, ticks, REBIRTH_HEALTH, (saved, source, level) -> {
            Spells.cleanse(saved);
            DeathPathwayFx.statusEnd(saved, DeathPathwayFx.Status.REINCARNATION);
            DeathPathwayFx.dieAndRise(level, saved, 1);
            Concealment.hide(saved, 40);
        });
        DeathPathwayFx.reincarnation(sl, servant, ticks);
    }

    // Feathered Serpent: a half-formed serpent coils round the servant for SERPENT_TICKS (SERPENT_TICKS_AWAKE awake):
    // bigger (SERPENT_SIZE), longer reach, Strength II and Resistance I; foes looking at it within SERPENT_GAZE rot each
    // second. Sealed, it is left weak after (Weakness and Slowness SERPENT_AFTER).
    static final int SERPENT_TICKS = 300;
    static final int SERPENT_TICKS_AWAKE = 600;
    static final double SERPENT_REACH = 1.5;
    static final double SERPENT_GAZE = 8.0;
    static final float SERPENT_ROT = 0.05f;
    static final int SERPENT_AFTER = 200;

    private static boolean canSerpent(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (GiantForm.isGiant(servant) || UpperDeathCast.inReach(servant, owner, target, 16) == null) return false;
        return target.getMaxHealth() >= 40f || UpperDeathCast.foesAround(servant, owner, sl, servant.position(), 10).size() >= 3;
    }

    private static void featheredSerpent(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        boolean awake = servant.awake();
        int ticks = awake ? SERPENT_TICKS_AWAKE : SERPENT_TICKS;
        String tag = DeathPathwayFx.tagFor("servant_serpent");
        GiantForm.of(UpperDeathPathwayLent.serpentSize()).reach(SERPENT_REACH).lasts(ticks).grow(servant);
        servant.addEffect(new MobEffectInstance(MobEffects.STRENGTH, ticks, 1));
        servant.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, ticks, 0));
        DeathPathwayFx.featheredSerpent(sl, servant, awake ? SerpentStage.GROWN : SerpentStage.HALF, ticks, tag);
        Later.repeat(sl, 20, ticks, tick -> serpentBeat(servant, owner, sl, tick), () -> serpentEnd(servant, sl, awake, tag));
    }

    /** One beat of the serpent, every second; false once the servant falls or shrinks back. */
    private static boolean serpentBeat(DeathServant servant, Player owner, ServerLevel sl, int tick) {
        if (!servant.isAlive() || !GiantForm.isGiant(servant)) return false;
        for (LivingEntity enemy : UpperDeathCast.foesAround(servant, owner, sl, servant.position(), SERPENT_GAZE)) {
            if (!Gaze.lookingAt(enemy, servant, 40, SERPENT_GAZE + 2)) continue;
            Decay.apply(enemy, 60, Math.min(Decay.MAX_DEPTH, Decay.depth(enemy) + SERPENT_ROT));
            DeathPathwayFx.serpentGaze(sl, enemy);
        }
        if (tick % 100 == 0) DeathPathwayFx.serpentHiss(sl, servant);
        return true;
    }

    private static void serpentEnd(DeathServant servant, ServerLevel sl, boolean awake, String tag) {
        if (GiantForm.isGiant(servant)) GiantForm.end(servant);
        DeathPathwayFx.featheredSerpentEnd(sl, servant, !awake && servant.isAlive(), SERPENT_AFTER, tag);
        if (!awake && servant.isAlive()) {
            servant.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, SERPENT_AFTER, 0));
            servant.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SERPENT_AFTER, 0));
        }
    }

    // =========================================================================================================
    // Ferryman (3)
    // =========================================================================================================

    // Ferryman's Gaze: bottomless eyes for GAZE_TICKS. Each second the foes it looks at rot deeper; foes that look back
    // meet Death's eyes: a weak mob dies, anything else loses a share of its max health (MET_*), all by power.
    static final int GAZE_TICKS = 120;
    static final double GAZE_RANGE = 24.0;
    static final double GAZE_ANGLE = 20.0;
    static final float GAZE_ROT = 0.08f;
    static final double MET_RANGE = 20.0;
    static final double MET_ANGLE = 25.0;
    static final float MET_KILLS = 80f;
    static final float MET_PLAYER = 0.10f;
    static final float MET_OTHER = 0.20f;
    static final float MET_BOSS = 0.03f;
    static final String GAZE_UNTIL = "coi_death_servant_gaze_until";

    private static boolean canGaze(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (Timers.active(servant, GAZE_UNTIL)) return false;
        return UpperDeathCast.nearestFoe(servant, owner, sl, MET_RANGE) != null;
    }

    private static void ferrymansGaze(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        int ticks = UpperDeathCast.ticks(servant, GAZE_TICKS);
        String tag = DeathPathwayFx.tagFor("servant_gaze");
        Timers.start(servant, GAZE_UNTIL, ticks);
        DeathPathwayFx.ferrymansGaze(sl, servant, ticks, tag);
        Later.repeat(sl, 20, ticks, tick -> gazeBeat(servant, owner, sl), () -> {
            Timers.clear(servant, GAZE_UNTIL);
            DeathPathwayFx.ferrymansGazeEnd(sl, servant, tag);
        });
    }

    /** One beat of the gaze, every second; false once the servant or its owner falls. */
    private static boolean gazeBeat(DeathServant servant, Player owner, ServerLevel sl) {
        if (!servant.isAlive() || !owner.isAlive()) return false;
        LivingEntity focus = servant.getTarget();
        if (focus != null && focus.isAlive()) UpperDeathCast.face(servant, focus);
        float power = servant.power();
        for (LivingEntity enemy : UpperDeathCast.foesAround(servant, owner, sl, servant.position(), GAZE_RANGE)) {
            if (Gaze.lookingAt(servant, enemy, GAZE_ANGLE, GAZE_RANGE) && servant.hasLineOfSight(enemy)) {
                Decay.apply(enemy, 60, Math.min(Decay.MAX_DEPTH, Decay.depth(enemy) + GAZE_ROT * power));
                DeathPathwayFx.gazeWithers(sl, servant, enemy);
            }
            if (enemy.distanceTo(servant) <= MET_RANGE && Gaze.lookingAt(enemy, servant, MET_ANGLE, MET_RANGE) && enemy.hasLineOfSight(servant)) {
                DeathPathwayFx.gazeMet(sl, servant, enemy);
                if (UpperDeathCast.weakMob(enemy, MET_KILLS * power)) {
                    UpperDeathCast.kill(servant, enemy);
                } else {
                    float share = enemy instanceof Player ? MET_PLAYER : Spells.isBoss(enemy) ? MET_BOSS : MET_OTHER;
                    UpperDeathCast.hitThrough(servant, enemy, enemy.getMaxHealth() * share * power);
                }
            }
        }
        return true;
    }

    // Hands of the Ferryman: the left hand on a foe within HANDS_REACH: it rots and cannot heal, and the HANDS_CLAIM-th
    // touch (an awake touch counts twice) claims it: a non-boss dies, anything else loses HANDS_TOLL (a boss
    // HANDS_BOSS_TOLL). The right hand, once every RIGHT_REST, reverses Death on an owner under RIGHT_BELOW: half the
    // missing health back (by power) and the rot, corrosion, pallor and wither gone.
    static final double HANDS_REACH = 6.0;
    static final float HANDS_ROT = 0.20f;
    static final int HANDS_TICKS = 300;
    static final int HANDS_CLAIM = 3;
    static final float HANDS_TOLL = 0.30f;
    static final float HANDS_BOSS_TOLL = 0.10f;
    static final double RIGHT_REACH = 12.0;
    static final float RIGHT_BELOW = 0.4f;
    static final int RIGHT_REST = 600;
    static final String TOUCHES = "coi_death_servant_touches";
    static final String TOUCHED_UNTIL = "coi_death_servant_touched_until";
    static final String RIGHT_READY = "coi_death_servant_right_hand_ready";

    private static boolean rightHandWanted(DeathServant servant, Player owner, ServerLevel sl) {
        return owner.getHealth() < owner.getMaxHealth() * RIGHT_BELOW && owner.distanceTo(servant) <= RIGHT_REACH
                && servant.getPersistentData().getLongOr(RIGHT_READY, 0L) <= sl.getGameTime();
    }

    private static boolean canHands(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        return rightHandWanted(servant, owner, sl) || UpperDeathCast.inReach(servant, owner, target, HANDS_REACH) != null;
    }

    private static void handsOfTheFerryman(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (rightHandWanted(servant, owner, sl)) {
            servant.getPersistentData().putLong(RIGHT_READY, sl.getGameTime() + RIGHT_REST);
            UpperDeathCast.face(servant, owner);
            owner.heal((owner.getMaxHealth() - owner.getHealth()) * 0.5f * Math.min(1f, servant.power()));
            Decay.cure(owner);
            Corrosion.remove(owner);
            Pallor.end(owner);
            owner.removeEffect(MobEffects.WITHER);
            DeathPathwayFx.handRight(sl, owner);
            return;
        }
        if (target == null) return;
        UpperDeathCast.face(servant, target);
        long now = sl.getGameTime();
        boolean holding = Timers.of(target.getPersistentData(), now).active(TOUCHED_UNTIL);
        int touches = (holding ? target.getPersistentData().getIntOr(TOUCHES, 0) : 0) + (servant.awake() ? 2 : 1);
        target.getPersistentData().putInt(TOUCHES, touches);
        Timers.of(target.getPersistentData(), now).start(TOUCHED_UNTIL, HANDS_TICKS);
        Decay.apply(target, HANDS_TICKS, Math.min(Decay.MAX_DEPTH, Decay.depth(target) + HANDS_ROT));
        NoHeal.apply(target, HANDS_TICKS);
        DeathPathwayFx.handLeft(sl, servant, target, Math.min(HANDS_CLAIM, touches), HANDS_TICKS);
        if (touches < HANDS_CLAIM) return;
        target.getPersistentData().remove(TOUCHES);
        Timers.clear(target, TOUCHED_UNTIL);
        DeathPathwayFx.claimed(sl, target);
        if (UpperDeathCast.weakMob(target, Float.MAX_VALUE)) UpperDeathCast.kill(servant, target);
        else UpperDeathCast.hitThrough(servant, target, target.getMaxHealth() * (Spells.isBoss(target) ? HANDS_BOSS_TOLL : HANDS_TOLL) * servant.power());
    }

    // Ferry Across the Styx: an owner under FERRY_BELOW with foes close is carried, with the servant and up to
    // FERRY_ALLIES of their own near them, FERRY_DISTANCE away from the foes, hidden on the way. The shore they left
    // keeps a pool of the Styx (Slowness III, no healing) for the ones who chase.
    static final float FERRY_BELOW = 0.35f;
    static final double FERRY_DANGER = 8.0;
    static final double FERRY_DISTANCE = 20.0;
    static final double FERRY_GATHER = 8.0;
    static final int FERRY_ALLIES = 6;
    static final int FERRY_HIDDEN = 40;
    static final double POOL_RADIUS = 3.0;
    static final int POOL_TICKS = 120;

    private static boolean canFerry(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (owner.getHealth() >= owner.getMaxHealth() * FERRY_BELOW || owner.distanceTo(servant) > 16) return false;
        if (!Teleport.canGo(owner)) return false;
        return !UpperDeathCast.foesAround(servant, owner, sl, owner.position(), FERRY_DANGER).isEmpty();
    }

    private static void ferryAcrossTheStyx(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        List<LivingEntity> danger = UpperDeathCast.foesAround(servant, owner, sl, owner.position(), FERRY_DANGER * 2);
        Vec3 middle = owner.position();
        if (!danger.isEmpty()) {
            Vec3 sum = Vec3.ZERO;
            for (LivingEntity one : danger) sum = sum.add(one.position());
            middle = sum.scale(1.0 / danger.size());
        }
        Vec3 away = owner.position().subtract(middle).multiply(1, 0, 1);
        if (away.lengthSqr() < 1.0E-4) away = Spells.flatLook(owner).scale(-1);
        Vec3 wanted = owner.position().add(away.normalize().scale(FERRY_DISTANCE));
        Vec3 to = Teleport.standNear(owner, sl, wanted, 6.0);
        if (to == null) to = Teleport.standNear(owner, sl, owner.position().add(away.normalize().scale(FERRY_DISTANCE / 2)), 6.0);
        if (to == null) return;
        List<LivingEntity> passengers = new ArrayList<>();
        passengers.add(owner);
        passengers.add(servant);
        for (Mob own : Marionette.of(owner)) {
            if (passengers.size() >= FERRY_ALLIES + 2) break;
            if (own != servant && own.distanceTo(owner) <= FERRY_GATHER && Teleport.canGo(own)) passengers.add(own);
        }
        Vec3 from = owner.position();
        Vec3 shore = to;
        String tag = DeathPathwayFx.tagFor("servant_ferry");
        DeathPathwayFx.ferryAcrossTheStyx(sl, from, shore, passengers, POOL_TICKS, tag);
        styxPool(servant, owner, sl, from, tag);
        Later.run(sl, DeathPathwayFx.FERRY_LEAVES, () -> {
            for (LivingEntity one : passengers) if (one.isAlive()) Concealment.hide(one, DeathPathwayFx.FERRY_ARRIVES - DeathPathwayFx.FERRY_LEAVES + 4);
        });
        Later.run(sl, DeathPathwayFx.FERRY_ARRIVES, () -> {
            int i = 0;
            for (LivingEntity one : passengers) {
                if (!one.isAlive() || one.level() != sl || !Teleport.canGo(one)) continue;
                double angle = Math.toRadians(i++ * 137.5);
                Vec3 spot = i == 1 ? shore : Teleport.standNear(one, sl, shore.add(Math.sin(angle) * 1.5, 0, Math.cos(angle) * 1.5), 3.0);
                if (spot != null && Teleport.of(one).fallGuard(40).go(sl, spot)) Concealment.hide(one, FERRY_HIDDEN);
            }
        });
    }

    private static void styxPool(DeathServant servant, Player owner, ServerLevel sl, Vec3 ground, String tag) {
        Zone.at(ground, POOL_RADIUS)
                .lasts(POOL_TICKS).every(10)
                .affects(one -> UpperDeathCast.foe(owner, servant, one))
                .onInside((enemy, inside) -> {
                    enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 2));
                    NoHeal.apply(enemy, 30);
                    if (inside == 0) DeathPathwayFx.status(enemy, DeathPathwayFx.Status.STYX_WATER, 30);
                })
                .onEnd(() -> DeathPathwayFx.styxPoolEnd(sl, ground, tag))
                .open(owner, sl, "coi_death_servant_styx_pool");
    }

    // =========================================================================================================
    // Death Consul (2)
    // =========================================================================================================

    // Absolute Death: all vitality leaves a sphere ABSOLUTE_RADIUS (by power) round the target for ABSOLUTE_TICKS: foes
    // in it cannot heal, be revived or leave a stand-in, and lose ABSOLUTE_TOLL of their max health a second.
    // Unlike the Pathway's, the servant's spares no undead: Death's herald claims them too.
    static final double ABSOLUTE_RANGE = 24.0;
    static final double ABSOLUTE_RADIUS = 7.0;
    static final int ABSOLUTE_TICKS = 120;
    static final float ABSOLUTE_TOLL = 0.03f;
    static final float ABSOLUTE_BOSS_TOLL = 0.01f;
    static final String ABSOLUTE = "coi_death_servant_absolute_death";

    private static boolean canAbsolute(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        LivingEntity aim = UpperDeathCast.inReach(servant, owner, target, ABSOLUTE_RANGE);
        if (aim == null) return false;
        return aim.getMaxHealth() >= 60f || UpperDeathCast.foesAround(servant, owner, sl, aim.position(), ABSOLUTE_RADIUS).size() >= 2;
    }

    private static void absoluteDeath(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (target == null) return;
        UpperDeathCast.face(servant, target);
        double radius = ABSOLUTE_RADIUS * (0.5 + 0.5 * servant.power());
        int ticks = UpperDeathCast.ticks(servant, ABSOLUTE_TICKS);
        float power = servant.power();
        Vec3 ground = Spells.groundUnder(servant, sl, target);
        Vec3 center = ground.add(0, 1.5, 0);
        String tag = DeathPathwayFx.tagFor("servant_absolute_death");
        DeathPathwayFx.absoluteDeath(sl, center, ground, radius, ticks, tag);
        Decree.at(ground, radius)
                .height(radius + 1.5)
                .forbid(Decree.Rule.HEALING, Decree.Rule.RESURRECTION, Decree.Rule.STAND_INS)
                .lasts(ticks)
                .binds(one -> UpperDeathCast.foe(owner, servant, one))
                .write(owner, sl, ABSOLUTE);
        Zone.at(ground, radius)
                .height(radius + 1.5)
                .lasts(ticks).every(20)
                .affects(one -> UpperDeathCast.foe(owner, servant, one))
                .onEnter(one -> DeathPathwayFx.status(one, DeathPathwayFx.Status.ABSOLUTE_DEATH, ticks))
                .onInside((one, inside) -> {
                    if (servant.isAlive()) UpperDeathCast.hitThrough(servant, one,
                            one.getMaxHealth() * (Spells.isBoss(one) ? ABSOLUTE_BOSS_TOLL : ABSOLUTE_TOLL) * power);
                })
                .onLeave(one -> DeathPathwayFx.statusEnd(one, DeathPathwayFx.Status.ABSOLUTE_DEATH))
                .onPulse(left -> DeathPathwayFx.absoluteDeathPulse(sl, center, radius))
                .onEnd(() -> DeathPathwayFx.absoluteDeathEnd(sl, ground, tag))
                .open(owner, sl, ABSOLUTE + "_zone");
    }

    // Nation of the Dead (awake): a city of the dead NATION_RADIUS round the servant for NATION_TICKS. Weak mobs in it
    // die and rise for the owner (up to UpperDeathCast.MAX_RAISED standing); the rest rot and grow pale; the servant and
    // the owner's own heal NATION_HEAL a second.
    static final double NATION_RADIUS = 20.0;
    static final int NATION_TICKS = 400;
    static final float NATION_KILLS = 40f;
    static final float NATION_ROT = 0.10f;
    static final int NATION_PALLOR_EVERY = 40;
    static final int NATION_PALLOR_MOST = 3;
    static final float NATION_HEAL = 0.02f;
    static final int RAISED_TICKS = 2400;
    static final String NATION = "coi_death_servant_nation";

    private static boolean canNation(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (Zone.isOpen(owner, NATION)) return false;
        return UpperDeathCast.foesAround(servant, owner, sl, servant.position(), NATION_RADIUS).size() >= 3;
    }

    private static void nationOfTheDead(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        Vec3 center = servant.position();
        int ticks = UpperDeathCast.ticks(servant, NATION_TICKS);
        String tag = DeathPathwayFx.tagFor("servant_nation");
        DeathPathwayFx.nationOfTheDead(sl, center, NATION_RADIUS, ticks, tag);
        Zone.at(center, NATION_RADIUS)
                .height(12).lasts(ticks).every(20)
                .affects(one -> UpperDeathCast.foe(owner, servant, one))
                .onInside((one, inside) -> {
                    if (!servant.isAlive()) return;
                    if (UpperDeathCast.weakMob(one, NATION_KILLS) && !Legion.isServant(one) && one instanceof Mob mob) {
                        killAndRaise(servant, owner, sl, mob, DeathPathwayFx::nationRise);
                        return;
                    }
                    float growing = 1f + inside / 200f;
                    Decay.apply(one, 40, Math.min(Decay.MAX_DEPTH, Decay.depth(one) + NATION_ROT * growing));
                    Pallor.gather(one, inside % NATION_PALLOR_EVERY == 0 ? 1 : 0, NATION_PALLOR_MOST, 60);
                })
                .onPulse(left -> {
                    if (servant.isAlive() && servant.position().distanceTo(center) <= NATION_RADIUS) servant.heal(servant.getMaxHealth() * NATION_HEAL);
                    for (Mob own : Marionette.of(owner)) {
                        if (own != servant && own.position().distanceTo(center) <= NATION_RADIUS) own.heal(own.getMaxHealth() * NATION_HEAL);
                    }
                })
                .onEnd(() -> DeathPathwayFx.nationEnd(sl, center, NATION_RADIUS, tag))
                .open(owner, sl, NATION);
    }

    private static void killAndRaise(DeathServant servant, Player owner, ServerLevel sl, Mob one,
                                     java.util.function.BiConsumer<ServerLevel, LivingEntity> look) {
        UUID id = one.getUUID();
        Vec3 where = one.position();
        UpperDeathCast.kill(servant, one);
        if (!one.isAlive()) UpperDeathCast.raiseWhenFallen(owner, sl, id, where, RAISED_TICKS, look);
    }

    // Pale-White Flame: a cone FLAME_LENGTH long, FLAME_ANGLE each side, toward the target: FLAME_DAMAGE (by power) past
    // wards, rot and Pallor; a pale fire stays at its end (FIRE_RADIUS, FIRE_TICKS, FIRE_DAMAGE a second). Wider and
    // farther from the Feathered Serpent's jaws.
    static final double FLAME_LENGTH = 20.0;
    static final double FLAME_ANGLE = 40.0;
    static final float FLAME_DAMAGE = 60f;
    static final double SERPENT_FLAME_LENGTH = 32.0;
    static final double SERPENT_FLAME_ANGLE = 55.0;
    static final float SERPENT_FLAME_DAMAGE = 90f;
    static final int FLAME_DECAY_TICKS = 160;
    static final float FLAME_DECAY = 0.2f;
    static final int FLAME_PALLOR = 2;
    static final double FIRE_RADIUS = 3.0;
    static final int FIRE_TICKS = 120;
    static final float FIRE_DAMAGE = 8f;

    private static boolean canFlame(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        LivingEntity aim = UpperDeathCast.inReach(servant, owner, target, FLAME_LENGTH);
        return aim != null && aim.distanceTo(servant) >= 4.0;
    }

    private static void paleWhiteFlame(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (target == null) return;
        UpperDeathCast.face(servant, target);
        boolean serpent = GiantForm.isGiant(servant);
        double length = serpent ? SERPENT_FLAME_LENGTH : FLAME_LENGTH;
        double angle = serpent ? SERPENT_FLAME_ANGLE : FLAME_ANGLE;
        float damage = (serpent ? SERPENT_FLAME_DAMAGE : FLAME_DAMAGE) * servant.power();
        Vec3 eye = servant.getEyePosition();
        Vec3 look = UpperDeathCast.toward(servant, target);
        Vec3 end = Spells.groundUnder(servant, sl, target);
        DeathPathwayFx.paleWhiteFlame(sl, servant, length, angle, serpent);
        Later.run(sl, DeathPathwayFx.FLAME_REACHES, () -> {
            if (!servant.isAlive()) return;
            for (LivingEntity enemy : UpperDeathCast.foesInCone(servant, owner, sl, eye, look, length, angle)) {
                UpperDeathCast.hitThrough(servant, enemy, damage);
                if (!enemy.isAlive()) continue;
                Decay.apply(enemy, FLAME_DECAY_TICKS, Math.max(Decay.depth(enemy), FLAME_DECAY));
                Pallor.apply(enemy, FLAME_PALLOR, FLAME_DECAY_TICKS);
                DeathPathwayFx.flameStruck(sl, enemy);
            }
            String tag = DeathPathwayFx.tagFor("servant_pale_fire");
            DeathPathwayFx.paleFire(sl, end, FIRE_RADIUS, FIRE_TICKS, tag);
            float fire = FIRE_DAMAGE * servant.power();
            Zone.at(end, FIRE_RADIUS)
                    .lasts(FIRE_TICKS).every(20)
                    .affects(one -> UpperDeathCast.foe(owner, servant, one))
                    .onInside((enemy, inside) -> {
                        if (!servant.isAlive()) return;
                        UpperDeathCast.hitThrough(servant, enemy, fire);
                        Pallor.gather(enemy, 1, FLAME_PALLOR + 1, 60);
                        DeathPathwayFx.status(enemy, DeathPathwayFx.Status.PALE_FIRE, 30);
                    })
                    .onEnd(() -> DeathPathwayFx.paleFireEnd(sl, end, tag))
                    .open(owner, sl, "coi_death_servant_pale_fire");
        });
    }

    // King of the Dead (awake): the fresh dead within KING_RANGE stand up for the owner and a Death Knight climbs out
    // (while fewer than UpperDeathCast.MAX_RAISED stand). For KING_TICKS the owner's own hit harder and regenerate.
    static final double KING_RANGE = 30.0;
    static final int KING_FRESH = 1200;
    static final int KING_TICKS = 600;

    private static boolean canKing(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (UpperDeathCast.roomToRaise(owner) <= 0) return false;
        return !Fallen.near(sl, servant.position(), KING_RANGE, KING_FRESH).isEmpty()
                || UpperDeathCast.foesAround(servant, owner, sl, servant.position(), 20).size() >= 3;
    }

    private static void kingOfTheDead(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        int ticks = UpperDeathCast.ticks(servant, KING_TICKS);
        String tag = DeathPathwayFx.tagFor("servant_king");
        DeathPathwayFx.kingOfTheDead(sl, servant, ticks, tag);
        int room = UpperDeathCast.roomToRaise(owner);
        int raised = 0;
        for (Fallen.Body body : Fallen.near(sl, servant.position(), KING_RANGE, KING_FRESH)) {
            if (raised >= room - 1) break;                                  // the knight keeps one place
            if (!Fallen.take(body)) continue;
            raised++;
            DeathPathwayFx.resurrection(sl, body.where());
            Later.run(sl, DeathPathwayFx.RESURRECTION_RISES, () -> {
                if (!servant.isAlive()) return;
                Mob risen = UpperDeathCast.raise(owner, sl, body, RAISED_TICKS);
                if (risen != null) DeathPathwayFx.kingMark(sl, risen, ticks, tag + "_mark");
            });
        }
        float yaw = servant.getYRot();
        Vec3 at = servant.position().add(Spells.flatLook(servant).scale(2.5));
        Vec3 feet = Spells.groundAt(servant, sl, at);
        DeathPathwayFx.deathKnightRises(sl, feet, yaw);
        Later.run(sl, DeathPathwayFx.KNIGHT_RISES, () -> {
            if (!servant.isAlive() || UpperDeathCast.roomToRaise(owner) <= 0) return;
            Mob knight = UpperDeathPathwayLent.deathKnight(owner, sl, feet, yaw, RAISED_TICKS);
            if (knight != null) knight.getPersistentData().putBoolean(UpperDeathCast.RAISED, true);
        });
        for (Mob own : Marionette.of(owner)) {
            if (own == servant) continue;
            own.addEffect(new MobEffectInstance(MobEffects.STRENGTH, ticks, 0));
            own.addEffect(new MobEffectInstance(MobEffects.REGENERATION, ticks, 0));
            DeathPathwayFx.kingMark(sl, own, ticks, tag + "_mark");
        }
    }

    // =========================================================================================================
    // Pale Emperor (1)
    // =========================================================================================================

    // Death Decree (awake): a pale line toward the target that nothing on it dodges, stopped by walls. A non-boss of up to
    // DECREE_KILLS (by power) max health dies; anything else loses DECREE_TOLL of max health (a boss DECREE_BOSS_TOLL)
    // as true damage. Saved for the strong. Toll: DECREE_SHARE spirituality or DECREE_BLOOD health.
    static final double DECREE_RANGE = 48.0;
    static final float DECREE_KILLS = 300f;
    static final float DECREE_TOLL = 0.50f;
    static final float DECREE_BOSS_TOLL = 0.15f;
    static final float DECREE_SHARE = 0.10f;
    static final float DECREE_BLOOD = 3f;

    private static boolean strong(LivingEntity one) {
        return one instanceof Player || Spells.isBoss(one) || one.getMaxHealth() >= 80f;
    }

    private static boolean canDecree(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        LivingEntity aim = UpperDeathCast.inReach(servant, owner, target, DECREE_RANGE);
        return aim != null && strong(aim) && UpperDeathCast.canPay(owner, DECREE_SHARE, DECREE_BLOOD);
    }

    private static void deathDecree(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (target == null) return;
        UpperDeathCast.pay(owner, DECREE_SHARE, DECREE_BLOOD);
        UpperDeathCast.face(servant, target);
        float power = servant.power();
        Ray.from(servant.getEyePosition(), UpperDeathCast.toward(servant, target))
                .range(DECREE_RANGE).width(0.8).pierces()
                .warning(DeathPathwayFx.DECREE_WARN)
                .onWarn((from, to) -> DeathPathwayFx.decreeWarn(sl, from, to))
                .onFire((from, to) -> DeathPathwayFx.decree(sl, from, to))
                .onHit((hit, at) -> {
                    if (!servant.isAlive() || !UpperDeathCast.foe(owner, servant, hit)) return;
                    DeathPathwayFx.decreeStruck(sl, hit);
                    if (UpperDeathCast.weakMob(hit, DECREE_KILLS * power)) UpperDeathCast.kill(servant, hit);
                    else UpperDeathCast.hitTrue(servant, hit, hit.getMaxHealth() * (Spells.isBoss(hit) ? DECREE_BOSS_TOLL : DECREE_TOLL) * power);
                })
                .fire(owner, sl);
    }

    // Pale World (awake): a world without color WORLD_RADIUS round the servant for WORLD_TICKS. The zones and domes of
    // foes in it end at once; foes inside grow a level paler every second, to dead color.
    static final double WORLD_RADIUS = 15.0;
    static final int WORLD_TICKS = 400;
    static final String PALE_WORLD = "coi_death_servant_pale_world";

    private static boolean canPaleWorld(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        return !Zone.isOpen(owner, PALE_WORLD) && UpperDeathCast.foesAround(servant, owner, sl, servant.position(), WORLD_RADIUS).size() >= 2;
    }

    private static void paleWorld(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        Vec3 center = servant.position();
        int ticks = UpperDeathCast.ticks(servant, WORLD_TICKS);
        String tag = DeathPathwayFx.tagFor("servant_pale_world");
        Zone.closeNear(sl, center, WORLD_RADIUS, zoneOwner -> zoneOwner != owner && UpperDeathCast.foe(owner, servant, zoneOwner));
        Dome.closeNear(sl, center, WORLD_RADIUS, domeOwner -> domeOwner != owner && UpperDeathCast.foe(owner, servant, domeOwner));
        DeathPathwayFx.paleWorld(sl, center, WORLD_RADIUS, ticks, tag);
        Zone.at(center, WORLD_RADIUS)
                .height(WORLD_RADIUS).lasts(ticks).every(20)
                .affects(one -> UpperDeathCast.foe(owner, servant, one))
                .onInside((enemy, inside) -> Pallor.gather(enemy, 1, Pallor.MAX_LEVEL, 60))
                .onEnd(() -> DeathPathwayFx.paleWorldEnd(sl, center, tag))
                .open(owner, sl, PALE_WORLD);
    }

    // Soul Control (awake): the target's spirit is drawn out. A non-boss mob of up to SOUL_TAKES (by power) max health
    // becomes the owner's marionette for SOUL_TICKS; anything else collapses: held and silenced SOUL_HOLD and loses
    // SOUL_TOLL (a boss SOUL_BOSS_TOLL). Either way: Weakness II and Slowness II for SOUL_CHAOS.
    static final double SOUL_RANGE = 24.0;
    static final float SOUL_TAKES = 400f;
    static final int SOUL_TICKS = 2400;
    static final int SOUL_HOLD = 120;
    static final float SOUL_TOLL = 0.40f;
    static final float SOUL_BOSS_TOLL = 0.15f;
    static final int SOUL_CHAOS = 80;

    private static boolean canSoulControl(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        LivingEntity aim = UpperDeathCast.inReach(servant, owner, target, SOUL_RANGE);
        return aim != null && !Marionette.isMarionette(aim) && aim.getMaxHealth() >= 20f;
    }

    private static void soulControl(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (target == null) return;
        UpperDeathCast.face(servant, target);
        float power = servant.power();
        boolean taken = target instanceof Mob mob && !Spells.isBoss(mob) && mob.getMaxHealth() <= SOUL_TAKES * power;
        DeathPathwayFx.soulControl(sl, servant, target, taken);
        Later.run(sl, DeathPathwayFx.SOUL_TAKEN, () -> {
            if (!target.isAlive() || !servant.isAlive()) return;
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, SOUL_CHAOS, 1));
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, SOUL_CHAOS, 1));
            if (taken && target instanceof Mob mob && Marionette.control(mob, owner, SOUL_TICKS)) {
                mob.setTarget(null);
                return;
            }
            Root.apply(target, Spells.holdLength(target, SOUL_HOLD), RootRestriction.EVERYTHING);
            Silence.apply(target, SOUL_HOLD);
            UpperDeathCast.hitThrough(servant, target, target.getMaxHealth() * (Spells.isBoss(target) ? SOUL_BOSS_TOLL : SOUL_TOLL) * power);
        });
    }

    // Feather Seal (awake): up to SEAL_TARGETS foes the servant sees within FEATHER_RANGE are sealed (held, Sealed, in
    // the dark) while it stays within SEAL_LEASH, FEATHER_TICKS at most, a level paler each second. At dead color the
    // Death's own rule claims them: a non-boss dies, anything else loses a quarter of its life.
    static final double FEATHER_RANGE = 30.0;
    static final int SEAL_TARGETS = 3;
    static final double SEAL_LEASH = 40.0;
    static final int FEATHER_TICKS = 400;

    private static List<LivingEntity> featherTargets(DeathServant servant, Player owner, ServerLevel sl) {
        List<LivingEntity> targets = new ArrayList<>();
        for (LivingEntity enemy : UpperDeathCast.foesAround(servant, owner, sl, servant.position(), FEATHER_RANGE)) {
            if (servant.hasLineOfSight(enemy) && !enemy.getPersistentData().contains(UpperDeathPathwayLent.FEATHER_HOLD)) targets.add(enemy);
        }
        targets.sort(Comparator.comparingDouble(enemy -> enemy.distanceToSqr(servant)));
        return targets;
    }

    private static boolean canFeatherSeal(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        List<LivingEntity> targets = featherTargets(servant, owner, sl);
        return targets.size() >= 2 || (!targets.isEmpty() && strong(targets.get(0)));
    }

    private static void featherSeal(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        List<LivingEntity> targets = featherTargets(servant, owner, sl);
        if (targets.isEmpty()) return;
        List<LivingEntity> sealed = List.copyOf(targets.subList(0, Math.min(SEAL_TARGETS, targets.size())));
        boolean bird = !GiantForm.isGiant(servant);
        int ticks = UpperDeathCast.ticks(servant, FEATHER_TICKS);
        UpperDeathCast.face(servant, sealed.get(0));
        DeathPathwayFx.featherSeal(sl, servant, sealed, bird);
        for (LivingEntity one : sealed) {
            Later.run(sl, DeathPathwayFx.FEATHER_SEAL_FUSES, () -> {
                if (!one.isAlive() || !servant.isAlive()) return;
                String tag = DeathPathwayFx.tagFor("servant_feather_seal");
                one.getPersistentData().putString(UpperDeathPathwayLent.FEATHER_HOLD, tag);
                Nocturnality.forceNight(one, ticks);
                Root.applyOwned(one, UpperDeathPathwayLent.FEATHER_HOLD, ticks, RootRestriction.EVERYTHING);
                Seal.apply(one, ticks);
                DeathPathwayFx.featherSealed(sl, one, bird, ticks, tag);
                Later.repeat(sl, 20, ticks, tick -> featherBeat(servant, one), () -> {
                    if (one.getPersistentData().contains(UpperDeathPathwayLent.FEATHER_HOLD)) unseal(sl, one);  // unless dead color opened it
                });
            });
        }
    }

    /** One beat of a feather seal, every second; false once it is opened or should break. */
    private static boolean featherBeat(DeathServant servant, LivingEntity one) {
        if (!one.getPersistentData().contains(UpperDeathPathwayLent.FEATHER_HOLD)) return false;    // dead color already opened it
        if (!one.isAlive() || !servant.isAlive() || servant.distanceTo(one) > SEAL_LEASH) return false;
        Pallor.gather(one, 1, Pallor.MAX_LEVEL, 60);
        return true;
    }

    private static void unseal(ServerLevel sl, LivingEntity one) {
        String tag = one.getPersistentData().getStringOr(UpperDeathPathwayLent.FEATHER_HOLD, "");
        one.getPersistentData().remove(UpperDeathPathwayLent.FEATHER_HOLD);
        Root.removeOwned(one, UpperDeathPathwayLent.FEATHER_HOLD);
        Seal.lift(one);
        Nocturnality.endNight(one);
        DeathPathwayFx.featherSealEnd(sl, one, tag);
    }

    // Pale Death (awake): everything borrowed ends: the target loses its boons, wards and forms, everything it summoned
    // or controls within PALE_DEATH_REACH dies, and its gear wears PALE_DEATH_WEAR (by power).
    static final double PALE_DEATH_RANGE = 30.0;
    static final double PALE_DEATH_REACH = 24.0;
    static final float PALE_DEATH_WEAR = 0.30f;

    private static boolean borrows(LivingEntity one) {
        if (GiantForm.isGiant(one) || !Marionette.of(one).isEmpty()) return true;
        if (one instanceof Player player && !Form.current(player).isEmpty()) return true;
        for (MobEffectInstance effect : one.getActiveEffects()) if (effect.getEffect().value().isBeneficial()) return true;
        return false;
    }

    private static boolean canPaleDeath(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        LivingEntity aim = UpperDeathCast.inReach(servant, owner, target, PALE_DEATH_RANGE);
        return aim != null && borrows(aim);
    }

    private static void paleDeath(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (target == null) return;
        UpperDeathCast.face(servant, target);
        DeathPathwayFx.paleDeath(sl, target);
        Dispel.boons(target);
        Dispel.statuses(target);
        if (target instanceof Player victim && !Form.current(victim).isEmpty()) Form.end(victim);
        if (GiantForm.isGiant(target)) GiantForm.end(target);
        unmakeItsOwn(sl, target);
        float wearShare = PALE_DEATH_WEAR * Math.min(1f, servant.power());
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = target.getItemBySlot(slot);
            if (stack.isEmpty() || !stack.isDamageableItem()) continue;
            int wear = Math.max(1, (int) (stack.getMaxDamage() * wearShare));
            stack.setDamageValue(Math.min(stack.getMaxDamage() - 1, stack.getDamageValue() + wear));
        }
    }

    /** Every summon, marionette and construct of 'master' within PALE_DEATH_REACH dies. */
    private static void unmakeItsOwn(ServerLevel sl, LivingEntity master) {
        for (Mob made : sl.getEntitiesOfClass(Mob.class, master.getBoundingBox().inflate(PALE_DEATH_REACH),
                mob -> mob.isAlive() && (Marionette.isMarionetteOf(mob, master)
                        || (Construct.isBuilt(mob) && master.getUUID().equals(Construct.ownerOf(mob)))))) {
            DeathPathwayFx.unmade(sl, made);
            if (Dispel.isConjured(made) || Marionette.isSummoned(made) || Construct.isBuilt(made)) Dispel.unmake(made);
            if (made.isAlive()) made.kill(sl);
        }
    }

    // =========================================================================================================
    // Death (0)
    // =========================================================================================================

    // Eternal Sleep (awake): the target loses its wards and everything it made. A mob dies; a player or a boss falls into
    // eternal sleep and is Sealed SLEEP_TICKS (a boss SLEEP_BOSS_TICKS).
    static final double SLEEP_RANGE = 40.0;
    static final int SLEEP_TICKS = 300;
    static final int SLEEP_BOSS_TICKS = 160;

    private static boolean canSleep(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        LivingEntity aim = UpperDeathCast.inReach(servant, owner, target, SLEEP_RANGE);
        return aim != null && strong(aim) && !Slumber.isAsleep(aim);
    }

    private static void eternalSleep(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (target == null) return;
        UpperDeathCast.face(servant, target);
        Dispel.statuses(target);
        unmakeItsOwn(sl, target);
        if (UpperDeathCast.weakMob(target, Float.MAX_VALUE)) {
            DeathPathwayFx.crumble(sl, target);
            UpperDeathCast.kill(servant, target);
            return;
        }
        int ticks = UpperDeathCast.ticks(servant, Spells.isBoss(target) ? SLEEP_BOSS_TICKS : SLEEP_TICKS);
        String tag = DeathPathwayFx.tagFor("servant_sleep");
        Slumber.put(target, ticks, Slumber.Kind.ETERNAL);
        Seal.apply(target, ticks);
        DeathPathwayFx.eternalSleep(sl, target, ticks, tag);
        Later.run(sl, ticks, () -> DeathPathwayFx.eternalSleepEnd(sl, target, tag));
    }

    // Endpoint (awake): the servant is where all things end. ENDPOINT_RADIUS round it for ENDPOINT_TICKS foes cannot heal,
    // be revived or leave a stand-in; every mob that dies there rises for the owner (while there is room) and gives the
    // owner ENDPOINT_REFUND of their max spirituality (a boss ENDPOINT_BOSS_REFUND), or a heart when they have none.
    static final double ENDPOINT_RADIUS = 15.0;
    static final int ENDPOINT_TICKS = 600;
    static final float ENDPOINT_REFUND = 0.02f;
    static final float ENDPOINT_BOSS_REFUND = 0.05f;
    static final String ENDPOINT = "coi_death_servant_endpoint";

    private static boolean canEndpoint(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (Zone.isOpen(owner, ENDPOINT)) return false;
        return UpperDeathCast.foesAround(servant, owner, sl, servant.position(), ENDPOINT_RADIUS).size() >= 3;
    }

    private static void endpoint(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        Vec3 center = servant.position();
        int ticks = UpperDeathCast.ticks(servant, ENDPOINT_TICKS);
        String tag = DeathPathwayFx.tagFor("servant_endpoint");
        DeathPathwayFx.endpoint(sl, center, ENDPOINT_RADIUS, ticks, tag);
        Decree.at(center, ENDPOINT_RADIUS)
                .height(ENDPOINT_RADIUS)
                .forbid(Decree.Rule.HEALING, Decree.Rule.RESURRECTION, Decree.Rule.STAND_INS)
                .lasts(ticks)
                .binds(one -> UpperDeathCast.foe(owner, servant, one))
                .write(owner, sl, ENDPOINT + "_decree");
        Zone.at(center, ENDPOINT_RADIUS)
                .height(ENDPOINT_RADIUS).lasts(ticks).every(20)
                .affects(one -> UpperDeathCast.foe(owner, servant, one))
                .onPulse(left -> DeathPathwayFx.endpointPulse(sl, center, ENDPOINT_RADIUS))
                .onEnd(() -> DeathPathwayFx.endpointEnd(sl, center, tag))
                .open(owner, sl, ENDPOINT);
    }

    /** Something died: inside a servant's Endpoint it rises for the owner and feeds them. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Events {
        private Events() {}

        @SubscribeEvent
        public static void onDeathServantEndpointDeath(LivingDeathEvent event) {
            LivingEntity dead = event.getEntity();
            if (!(dead.level() instanceof ServerLevel sl) || dead instanceof Player) return;
            for (ServerPlayer owner : sl.players()) {
                if (!Zone.covers(owner, ENDPOINT, dead.position())) continue;
                if (Marionette.isMarionetteOf(dead, owner)) return;                   // its own fallen feed nothing
                float max = Spells.maxSpiritualityOf(owner);
                if (max > 0f) Spells.giveSpirituality(owner, max * (Spells.isBoss(dead) ? ENDPOINT_BOSS_REFUND : ENDPOINT_REFUND));
                else owner.heal(2f);
                if (dead instanceof Mob && !Legion.isServant(dead)) {
                    UpperDeathCast.raiseWhenFallen(owner, sl, dead.getUUID(), dead.position(), RAISED_TICKS, DeathPathwayFx::endpointRise);
                }
                return;
            }
        }
    }

    // Cycle of Reincarnation (awake): the owner and up to CYCLE_ALLIES of their side within CYCLE_RANGE (players and the
    // owner's own) carry a second life for CYCLE_TICKS: one who would die is carried back through the Underworld and
    // rises at the Door where the servant stood, at CYCLE_HEALTH. Each is saved once. Taken when the owner is in danger.
    // Toll: CYCLE_SHARE spirituality or CYCLE_BLOOD health.
    static final double CYCLE_RANGE = 48.0;
    static final int CYCLE_ALLIES = 8;
    static final int CYCLE_TICKS = 6000;
    static final float CYCLE_HEALTH = 0.5f;
    static final float CYCLE_SHARE = 0.20f;
    static final float CYCLE_BLOOD = 5f;

    private static boolean canCycle(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (DeathWard.isArmed(owner) || !UpperDeathCast.canPay(owner, CYCLE_SHARE, CYCLE_BLOOD)) return false;
        return owner.getHealth() < owner.getMaxHealth() * 0.6f
                || UpperDeathCast.foesAround(servant, owner, sl, owner.position(), 16).size() >= 3;
    }

    private static void cycleOfReincarnation(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        UpperDeathCast.pay(owner, CYCLE_SHARE, CYCLE_BLOOD);
        List<LivingEntity> allies = new ArrayList<>();
        allies.add(owner);
        for (LivingEntity ally : Spells.alliesAround(owner, sl, owner.position(), CYCLE_RANGE)) {
            if (allies.size() >= CYCLE_ALLIES + 1) break;
            if (ally == servant || DeathWard.isArmed(ally)) continue;
            if (ally instanceof Player || Marionette.isMarionetteOf(ally, owner)) allies.add(ally);
        }
        Vec3 door = servant.position();
        float yaw = servant.getYRot() + 180f;
        int ticks = UpperDeathCast.ticks(servant, CYCLE_TICKS);
        String tag = DeathPathwayFx.tagFor("servant_cycle");
        DeathPathwayFx.cycleOfReincarnation(sl, servant, allies, ticks, tag);
        for (LivingEntity ally : allies) {
            DeathWard.arm(ally, ticks, CYCLE_HEALTH, (saved, source, level) -> {
                DeathPathwayFx.statusEnd(saved, DeathPathwayFx.Status.CYCLE);
                DeathPathwayFx.cycleReturn(level, saved, door, yaw);
                Exile.banish(saved, DeathPathwayFx.CYCLE_RISES, door, (who, back) -> DeathPathwayFx.cycleRise(back, who));
            });
        }
    }

    // =========================================================================================================
    // Death's herald: the servant's own (sequence -1)
    // =========================================================================================================

    // Reaper's Harvest: a sweep of the scythe round the servant (HARVEST_RADIUS): HARVEST_DAMAGE (by power) and a breath
    // of rot to each foe; a non-boss under HARVEST_EXECUTE of its life is reaped outright, and each one reaped gives the
    // servant HARVEST_HEAL of its own life back.
    static final double HARVEST_RADIUS = 4.5;
    static final float HARVEST_DAMAGE = 14f;
    static final float HARVEST_EXECUTE = 0.2f;
    static final float HARVEST_HEAL = 0.10f;

    private static boolean canHarvest(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        return !UpperDeathCast.foesAround(servant, owner, sl, servant.position(), HARVEST_RADIUS).isEmpty();
    }

    private static void reapersHarvest(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (target != null && target.isAlive()) UpperDeathCast.face(servant, target);
        float damage = HARVEST_DAMAGE * servant.power();
        for (LivingEntity enemy : UpperDeathCast.foesAround(servant, owner, sl, servant.position(), HARVEST_RADIUS)) {
            if (UpperDeathCast.weakMob(enemy, Float.MAX_VALUE) && enemy.getHealth() <= enemy.getMaxHealth() * HARVEST_EXECUTE) {
                DeathPathwayFx.crumble(sl, enemy);
                UpperDeathCast.kill(servant, enemy);
                if (!enemy.isAlive()) servant.heal(servant.getMaxHealth() * HARVEST_HEAL);
                continue;
            }
            UpperDeathCast.hit(servant, enemy, damage);
            if (!enemy.isAlive()) continue;
            Decay.apply(enemy, 60, Math.max(Decay.depth(enemy), 0.05f));
            DeathPathwayFx.withering(sl, enemy);
        }
    }

    // Soul Lances: illusory hands of the dead reach from the servant to up to LANCES foes it sees within LANCE_RANGE
    // (its target first): LANCE_DAMAGE each (by power) and a level of Pallor. Its blow from afar.
    static final double LANCE_RANGE = 28.0;
    static final int LANCES = 3;
    static final float LANCE_DAMAGE = 9f;

    private static boolean canLances(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        LivingEntity aim = UpperDeathCast.inReach(servant, owner, target, LANCE_RANGE);
        return aim != null && aim.distanceTo(servant) > 3.0;
    }

    private static void soulLances(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        List<LivingEntity> struck = new ArrayList<>();
        if (target != null && target.isAlive()) struck.add(target);
        List<LivingEntity> others = UpperDeathCast.foesAround(servant, owner, sl, servant.position(), LANCE_RANGE);
        others.sort(Comparator.comparingDouble(one -> one.distanceToSqr(servant)));
        for (LivingEntity one : others) {
            if (struck.size() >= LANCES) break;
            if (!struck.contains(one) && servant.hasLineOfSight(one)) struck.add(one);
        }
        if (struck.isEmpty()) return;
        UpperDeathCast.face(servant, struck.get(0));
        float damage = LANCE_DAMAGE * servant.power();
        for (LivingEntity one : struck) {
            DeathPathwayFx.deathEnvoy(sl, servant, one);
            Later.run(sl, DeathPathwayFx.ENVOY_REACHES, () -> {
                if (!one.isAlive() || !servant.isAlive() || !servant.hasLineOfSight(one)) return;
                UpperDeathCast.hit(servant, one, damage);
                if (one.isAlive()) Pallor.gather(one, 1, 2, 80);
            });
        }
    }

    // Death's Bulwark: when something goes after the owner, the servant steps through the Spirit World between them:
    // every mob within BULWARK_TAUNT of the owner that hunts them turns on the servant, shots in flight near the owner
    // fade, and the servant takes the blows with Resistance III and Absorption II for BULWARK_TICKS.
    static final double BULWARK_REACH = 16.0;
    static final double BULWARK_TAUNT = 12.0;
    static final int BULWARK_TICKS = 100;

    @Nullable
    private static LivingEntity ownersAttacker(DeathServant servant, Player owner, ServerLevel sl) {
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity one : UpperDeathCast.foesAround(servant, owner, sl, owner.position(), BULWARK_REACH)) {
            boolean hunting = (one instanceof Mob mob && mob.getTarget() == owner) || owner.getLastHurtByMob() == one;
            if (!hunting) continue;
            double distance = one.distanceToSqr(owner);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = one;
            }
        }
        return best;
    }

    private static boolean canBulwark(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        return owner.distanceTo(servant) <= 32 && ownersAttacker(servant, owner, sl) != null;
    }

    private static void deathsBulwark(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        LivingEntity attacker = ownersAttacker(servant, owner, sl);
        if (attacker == null) return;
        Vec3 between = attacker.position().subtract(owner.position());
        Vec3 wanted = owner.position().add(between.normalize().scale(Math.min(1.8, between.length() / 2))).add(0, 0.5, 0);
        Vec3 spot = Teleport.standNear(servant, sl, wanted, 2.0);
        Vec3 from = servant.position();
        if (spot != null && Teleport.canGo(servant) && Teleport.of(servant).go(sl, spot)) DeathPathwayFx.spiritStep(sl, servant, from, spot);
        UpperDeathCast.face(servant, attacker);
        for (LivingEntity one : UpperDeathCast.foesAround(servant, owner, sl, owner.position(), BULWARK_TAUNT)) {
            if (one instanceof Mob mob && (mob.getTarget() == owner || one == attacker)) mob.setTarget(servant);
        }
        for (Projectile shot : Spells.hostileShotsAround(owner, sl, owner.position(), 5.0)) {
            DeathPathwayFx.spiritFade(sl, shot.position());
            shot.discard();
        }
        int ticks = UpperDeathCast.ticks(servant, BULWARK_TICKS);
        servant.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, ticks, 2));
        servant.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, ticks, 1));
    }

    // Styx Chains: the drowned of the Styx seize a foe that keeps away (beyond CHAINS_MIN, within CHAINS_RANGE), drag it
    // to the servant and hold it there CHAINS_HOLD.
    static final double CHAINS_MIN = 7.0;
    static final double CHAINS_RANGE = 20.0;
    static final int CHAINS_HOLD = 40;

    private static boolean canChains(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        LivingEntity aim = UpperDeathCast.inReach(servant, owner, target, CHAINS_RANGE);
        return aim != null && aim.distanceTo(servant) > CHAINS_MIN && !Spells.cannotBeMoved(aim);
    }

    private static void styxChains(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (target == null) return;
        UpperDeathCast.face(servant, target);
        DeathPathwayFx.graspingSpirits(sl, target, 3);
        DeathPathwayFx.status(target, DeathPathwayFx.Status.GRASPED, CHAINS_HOLD + 20);
        Spells.pull(target, servant.position(), 1.6, 0.3);
        Later.run(sl, 8, () -> {
            if (!target.isAlive() || !servant.isAlive()) return;
            Root.apply(target, Spells.holdLength(target, UpperDeathCast.ticks(servant, CHAINS_HOLD)), RootRestriction.MOVE, RootRestriction.JUMP);
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1));
        });
    }

    // Tolling Knell: a funeral bell tolls from the servant: non-boss foes within KNELL_RADIUS flee in fear KNELL_FEAR,
    // all are slowed and grow paler, and those already pale take KNELL_DAMAGE (by power) for each level.
    static final double KNELL_RADIUS = 10.0;
    static final int KNELL_FEAR = 60;
    static final float KNELL_DAMAGE = 5f;

    private static boolean canKnell(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        return UpperDeathCast.foesAround(servant, owner, sl, servant.position(), KNELL_RADIUS).size() >= 3;
    }

    private static void tollingKnell(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        Vec3 center = servant.position();
        DeathPathwayFx.absoluteDeathPulse(sl, center.add(0, 1, 0), KNELL_RADIUS);
        float damage = KNELL_DAMAGE * servant.power();
        int fear = UpperDeathCast.ticks(servant, KNELL_FEAR);
        for (LivingEntity enemy : UpperDeathCast.foesAround(servant, owner, sl, center, KNELL_RADIUS)) {
            int pale = Pallor.level(enemy);
            if (pale > 0) UpperDeathCast.hit(servant, enemy, damage * pale);
            if (!enemy.isAlive()) continue;
            if (!Spells.isBoss(enemy)) Fear.apply(enemy, servant, fear);
            enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 0));
            Pallor.gather(enemy, 1, 3, 100);
        }
    }

    // Soul Harvest: the servant gathers the spirits of the fresh dead near it (up to HARVEST_SOULS bodies that fell in the
    // last SOUL_FRESH): each heals the owner HARVEST_SOUL_HEAL (by power) and the servant a tenth of its life, and gives
    // the owner a sliver of spirituality. A body gathered can no longer be raised.
    static final double SOUL_REACH = 16.0;
    static final int SOUL_FRESH = 200;
    static final int HARVEST_SOULS = 3;
    static final float HARVEST_SOUL_HEAL = 4f;

    private static boolean canSoulHarvest(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        boolean hurt = owner.getHealth() < owner.getMaxHealth() * 0.8f || servant.getHealth() < servant.getMaxHealth() * 0.6f;
        return hurt && !Fallen.near(sl, servant.position(), SOUL_REACH, SOUL_FRESH).isEmpty();
    }

    private static void soulHarvest(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        int gathered = 0;
        for (Fallen.Body body : Fallen.near(sl, servant.position(), SOUL_REACH, SOUL_FRESH)) {
            if (gathered >= HARVEST_SOULS) break;
            if (!Fallen.take(body)) continue;
            gathered++;
            DeathPathwayFx.spiritFade(sl, body.where().add(0, 0.8, 0));
            owner.heal(HARVEST_SOUL_HEAL * servant.power());
            servant.heal(servant.getMaxHealth() * 0.1f);
            float max = Spells.maxSpiritualityOf(owner);
            if (max > 0f) Spells.giveSpirituality(owner, max * 0.01f);
        }
        if (gathered > 0) DeathPathwayFx.handRight(sl, owner);
    }

    // The Last Hour (awake): the servant names the target's hour. For HOUR_TICKS it cannot heal and Death reads it; when
    // the hour strikes, a non-boss at or under HOUR_EXECUTE of its life dies, anything else loses HOUR_TOLL (a boss
    // HOUR_BOSS_TOLL) of its max health as true damage.
    static final double HOUR_RANGE = 24.0;
    static final int HOUR_TICKS = 200;
    static final float HOUR_EXECUTE = 0.5f;
    static final float HOUR_TOLL = 0.35f;
    static final float HOUR_BOSS_TOLL = 0.12f;
    static final String HOUR = "coi_death_servant_last_hour";

    private static boolean canLastHour(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        LivingEntity aim = UpperDeathCast.inReach(servant, owner, target, HOUR_RANGE);
        return aim != null && strong(aim) && aim.getPersistentData().getLongOr(HOUR, 0L) <= sl.getGameTime();
    }

    private static void theLastHour(DeathServant servant, Player owner, @Nullable LivingEntity target, ServerLevel sl) {
        if (target == null) return;
        UpperDeathCast.face(servant, target);
        long strikes = sl.getGameTime() + HOUR_TICKS;
        target.getPersistentData().putLong(HOUR, strikes);
        NoHeal.apply(target, HOUR_TICKS);
        DeathPathwayFx.status(target, DeathPathwayFx.Status.DEATH_NEAR, HOUR_TICKS);
        if (owner instanceof ServerPlayer viewer) DeathPathwayFx.deathRead(viewer, target, HOUR_TICKS);
        float power = servant.power();
        Later.run(sl, HOUR_TICKS, () -> {
            if (!target.isAlive() || target.getPersistentData().getLongOr(HOUR, 0L) != strikes) return;
            target.getPersistentData().remove(HOUR);
            DeathPathwayFx.statusEnd(target, DeathPathwayFx.Status.DEATH_NEAR);
            if (!servant.isAlive()) return;                                       // the herald fell: the hour passes
            DeathPathwayFx.claimed(sl, target);
            if (UpperDeathCast.weakMob(target, Float.MAX_VALUE) && target.getHealth() <= target.getMaxHealth() * HOUR_EXECUTE) {
                UpperDeathCast.kill(servant, target);
            } else {
                UpperDeathCast.hitTrue(servant, target, target.getMaxHealth() * (Spells.isBoss(target) ? HOUR_BOSS_TOLL : HOUR_TOLL) * power);
            }
        });
    }
}
