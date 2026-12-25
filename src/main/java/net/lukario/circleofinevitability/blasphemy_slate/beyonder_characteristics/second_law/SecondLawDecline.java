package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.BlockAging;
import net.lukario.circleofinevitability.combat.Companion;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.FalseBody;
import net.lukario.circleofinevitability.combat.FireSpots;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Wall;
import net.lukario.circleofinevitability.combat.Weathering;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Decline (key 6, Sequence 4): a field around the caster in which enemies, their powers and the world itself fall apart.
 *
 * Every second enemies gain Rot, their fields, domes, walls, summons and absorption hearts wear, and flames that have burned
 * for FLAMES_LAST seconds go out. Blows from afar do less the further they come. The blocks age a few at a time
 * (combat/BlockAging) and grow back. Where the light of the Sun or the Dawn lies, all of it works half as well.
 */
final class SecondLawDecline implements SecondLawPart {

    static final int DECLINE_COST = 10000, DECLINE_UPKEEP = 500;

    /** Rot a second, within NEAR blocks of the caster and further off. */
    static final float ROT_NEAR = 1f, ROT_FAR = 0.5f;
    static final double NEAR = 16;
    /** What an enemy's power loses each second of all it had when it first came into the field. */
    static final float WEAR = 0.05f;
    /** The same for fields, domes and walls, as extra ticks of age a second: 5% of one that lasts 20 seconds. */
    /** A blow from afar loses this much for each block it comes, down to SHOT_LEAST of it. */
    static final float SHOT_LOSS = 0.02f, SHOT_LEAST = 0.25f;
    /** Seconds a flame lasts, and how far round the caster burning blocks are looked for. */
    static final int FLAMES_LAST = 3;
    private static final int FLAMES_REACH = 16, FLAMES_HEIGHT = 6;
    /** The world: so many blocks every WORLD_EVERY ticks, looked for in so many places, and how long they stay aged. */
    static final int WORLD_BLOCKS = 3, WORLD_EVERY = 2, WORLD_BACK = 6000;
    private static final int WORLD_TRIES = 40;
    /** How well it all works in purifying light. */
    static final float IN_LIGHT = 0.5f;

    private static final String SUN = "Sun", TWILIGHT = "Twilight Giant", DEMONESS = "Demoness";
    /** The fields that are light: the Sun Pathway's and the Light of Dawn. */
    private static final List<String> LIGHTS = List.of("white_angel_halo", "white_angel_daytime", "white_angel_domain", "white_angel_justice",
            "white_angel_fire", "white_angel_afterglow", "white_angel_envoy", "white_angel_kingdom", "white_angel_sun", "hand_of_god_light_of_dawn");
    /** Widest light there is: how far off its middle may be. */
    static final double LIGHT_REACH = 128;
    /** Until when the Demoness's black flame burns on someone, and the tag of its look (Demoness.BURN_TAG). */
    private static final String BLACK_FLAME = "apocalypse_black_flame";

    static final class Field {
        final LivingEntity caster;
        final ServerLevel sl;
        final long opened, until;                               // until 0: as long as it is paid for
        final double fixed;                                     // 0: as wide as the caster's Sequence makes it
        /** Seconds each has been burning. */
        Map<UUID, Integer> burning = new HashMap<>();
        Map<BlockPos, Integer> flames = new HashMap<>();
        /** What each had when it came: ticks of a summon, absorption hearts. */
        final Map<UUID, Integer> time = new HashMap<>();
        final Map<UUID, Float> shield = new HashMap<>();
        /** What wearing down and going out look like. */
        Declining.Look look = SecondLawFxHighest::declineWears;

        Field(LivingEntity caster, ServerLevel sl, int ticks, double fixed) {
            this.fixed = fixed;
            this.caster = caster;
            this.sl = sl;
            this.opened = sl.getGameTime();
            this.until = ticks <= 0 ? 0 : opened + ticks;
        }

        double radius() {
            return fixed > 0 ? fixed : SecondLawDecline.radius(caster);
        }
    }

    private static final Map<UUID, Field> FIELDS = new HashMap<>();

    static double radius(LivingEntity caster) {
        return switch (SecondLaw.sequenceOf(caster)) {
            case 0, 1 -> 128;
            case 2 -> 96;
            case 3 -> 64;
            default -> 48;
        };
    }

    // =========================
    // Opening and closing
    // =========================

    static AbilityWheel.Result decline(ServerPlayer player, ServerLevel sl) {
        if (isOpen(player)) {
            close(player);
            return AbilityWheel.Result.FREE;
        }
        open(player, sl, 0);
        player.sendOverlayMessage(Component.literal("Everything around you declines."));
        return AbilityWheel.Result.DONE;
    }

    static boolean isOpen(LivingEntity caster) {
        return FIELDS.containsKey(caster.getUUID());
    }

    /** Opens it without paying (mobs use it too), for so many ticks (0: until it is closed, and then it costs upkeep). */
    static boolean open(LivingEntity caster, ServerLevel sl, int ticks) {
        return open(caster, sl, ticks, 0);
    }

    /** The same, only so wide (0: as wide as it is for them). */
    static boolean open(LivingEntity caster, ServerLevel sl, int ticks, double radius) {
        if (isOpen(caster) || !caster.isAlive()) return false;
        Field field = new Field(caster, sl, ticks, radius);
        FIELDS.put(caster.getUUID(), field);
        SecondLawFxHighest.decline(sl, caster, field.radius());
        return true;
    }

    static void close(LivingEntity caster) {
        Field field = FIELDS.remove(caster.getUUID());
        if (field == null) return;
        SecondLawFxHighest.declineEnd(field.sl, field.caster, field.radius());
        if (caster instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal("The decline stops."));
    }

    // =========================
    // One second of it
    // =========================

    private static void second(Field field) {
        LivingEntity caster = field.caster;
        ServerLevel sl = field.sl;
        if (field.until == 0 && !Spells.paySpirituality(caster, DECLINE_UPKEEP)) {
            close(caster);
            return;
        }
        double radius = field.radius();
        Set<LivingEntity> lights = lightsNear(sl, caster.position(), radius + LIGHT_REACH);
        for (LivingEntity one : Spells.enemiesAround(caster, sl, caster.position(), radius)) {
            if (isSpared(caster, one)) continue;
            float strength = isLit(lights, one.position()) ? IN_LIGHT : 1f;
            Rot.add(one, caster, (one.distanceToSqr(caster) <= NEAR * NEAR ? ROT_NEAR : ROT_FAR) * strength);
            if (one.isAlive()) wear(field, one, strength);
        }
        wearFields(field, radius, lights, 1f);
        flamesGoOut(field, radius);
        SecondLawFxHighest.declineBreathes(sl, caster, radius);
    }

    /** Animals and villagers are left alone for as long as the Strain spares them. */
    private static boolean isSpared(LivingEntity caster, LivingEntity one) {
        return Strain.own(caster).sparesHarmless && Cases.isHarmless(one, caster) && !isPower(one);
    }

    /** Made or called up by somebody's power. */
    static boolean isPower(LivingEntity one) {
        return Marionette.isSummoned(one) || isMade(one);
    }

    private static boolean isMade(LivingEntity one) {
        return Construct.isBuilt(one) || FalseBody.isFalse(one) || Companion.ownerOf(one) != null;
    }

    /** Summons run out sooner; what has no time left to lose falls to pieces; absorption hearts flake off. */
    static void wear(Field field, LivingEntity one, float strength) {
        boolean worn = false;
        float had = Math.max(field.shield.getOrDefault(one.getUUID(), 0f), one.getAbsorptionAmount());
        if (one.getAbsorptionAmount() > 0f) {
            field.shield.put(one.getUUID(), had);
            one.setAbsorptionAmount(Math.max(0f, one.getAbsorptionAmount() - had * WEAR * strength));
            worn = true;
        }
        if (isMade(one)) {
            Spells.strikeThrough(field.caster, one, one.getMaxHealth() * WEAR * strength);
            worn = true;
        } else if (Marionette.isSummoned(one)) {
            int all = field.time.merge(one.getUUID(), Marionette.ticksLeft(one), Math::max);
            Marionette.ageSummon(one, Math.max(1, Math.round(all * WEAR * strength)));
            worn = true;
        }
        if (worn) field.look.wears(field.sl, one.getBoundingBox().getCenter());
    }

    /** Every enemy field, dome and wall in it grows older than it is; one that is light itself only half as fast. */
    static void wearFields(Field field, double radius, Set<LivingEntity> lights, float strength) {
        LivingEntity caster = field.caster;
        ServerLevel sl = field.sl;
        Vec3 at = caster.position();
        Predicate<LivingEntity> enemy = owner -> owner != caster && Spells.isEnemy(caster, owner);
        for (Zone zone : Zone.near(sl, at, radius, enemy)) field.look.wears(sl, zone.center().add(0, 1, 0));
        Predicate<LivingEntity> dark = enemy.and(owner -> !lights.contains(owner)), light = enemy.and(lights::contains);
        Weathering.wear(sl, at, radius, dark, WEAR * strength);
        Weathering.wear(sl, at, radius, light, WEAR * IN_LIGHT * strength);
    }

    // =========================
    // Flames
    // =========================

    static void flamesGoOut(Field field, double radius) {
        ServerLevel sl = field.sl;
        LivingEntity caster = field.caster;
        boolean blackLasts = isDemonessStronger(caster, sl, radius);
        Map<UUID, Integer> burning = new HashMap<>();
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.position(), caster.position()).inflate(radius), LivingEntity::isAlive)) {
            boolean black = !blackLasts && one.getPersistentData().getLongOr(BLACK_FLAME, 0L) > sl.getGameTime();
            if (!black && !one.isOnFire() || one.distanceToSqr(caster) > radius * radius) continue;
            int seconds = field.burning.getOrDefault(one.getUUID(), 0) + 1;
            if (seconds < FLAMES_LAST) {
                burning.put(one.getUUID(), seconds);
                continue;
            }
            one.clearFire();
            if (black) {
                one.getPersistentData().remove(BLACK_FLAME);
                ParticleShapes.clearModels(sl, one, BLACK_FLAME);
            }
            field.look.flameDies(sl, one.getBoundingBox().getCenter());
        }
        field.burning = burning;
        if (BlockAging.mayAge(caster, sl)) firesGoOut(field);
    }

    private static boolean isDemonessStronger(LivingEntity caster, ServerLevel sl, double radius) {
        for (LivingEntity one : Spells.enemiesAround(caster, sl, caster.position(), radius))
            if (DEMONESS.equals(Beyonders.pathwayOf(one)) && SequenceGap.stronger(one, caster)) return true;
        return false;
    }

    /** Burning blocks near the caster. A fire that is meant to burn for ever (netherrack, soul soil) stays. */
    private static void firesGoOut(Field field) {
        Map<BlockPos, Integer> flames = new HashMap<>();
        for (Vec3 spot : FireSpots.around(field.sl, field.caster.position(), FLAMES_REACH, FLAMES_HEIGHT)) {
            BlockPos pos = BlockPos.containing(spot);
            if (!field.sl.getBlockState(pos).is(Blocks.FIRE) || field.sl.getBlockState(pos.below()).is(BlockTags.INFINIBURN_NETHER)) continue;
            int seconds = field.flames.getOrDefault(pos, 0) + 1;
            if (seconds < FLAMES_LAST) flames.put(pos, seconds);
            else if (field.sl.removeBlock(pos, false)) field.look.fireDies(field.sl, spot);
        }
        field.flames = flames;
    }

    // =========================
    // Purifying light
    // =========================

    /** Whose light shines somewhere near. */
    static Set<LivingEntity> lightsNear(ServerLevel sl, Vec3 at, double reach) {
        Set<LivingEntity> owners = new HashSet<>();
        for (Zone zone : Zone.near(sl, at, reach, owner -> {
            String pathway = Beyonders.pathwayOf(owner);
            return SUN.equals(pathway) || TWILIGHT.equals(pathway);
        })) if (LIGHTS.stream().anyMatch(name -> Zone.isOpen(zone.owner(), name))) owners.add(zone.owner());
        return owners;
    }

    static boolean isLit(Set<LivingEntity> lights, Vec3 at) {
        for (LivingEntity owner : lights) for (String name : LIGHTS) if (Zone.covers(owner, name, at)) return true;
        return false;
    }

    /** Whether the light of the Sun or the Dawn lies on this spot. */
    static boolean isLit(ServerLevel sl, Vec3 at) {
        return isLit(lightsNear(sl, at, LIGHT_REACH), at);
    }

    // =========================
    // Moments
    // =========================

    /** What an enemy sends from afar has lost much of its force by the time it gets there. */
    @Override public void hurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (FIELDS.isEmpty() || !(event.getSource().getEntity() instanceof LivingEntity shooter) || shooter == victim || Spells.isPiercing(victim)) return;
        boolean shot = event.getSource().is(DamageTypeTags.IS_PROJECTILE);
        if (!shot && (!Spells.isSpellHit(victim) || shooter.distanceToSqr(victim) <= NEAR)) return;                  // 4 blocks: a blow by hand
        for (Field field : FIELDS.values()) {
            double radius = field.radius();
            if (field.sl != victim.level() || victim.distanceToSqr(field.caster) > radius * radius || !Spells.isEnemy(field.caster, shooter)) continue;
            float loss = SHOT_LOSS * (isLit(field.sl, victim.position()) ? IN_LIGHT : 1f);
            event.setAmount(event.getAmount() * Math.max(SHOT_LEAST, 1f - loss * shooter.distanceTo(victim)));
            return;
        }
    }

    @Override public void serverTick(long time) {
        for (Field field : List.copyOf(FIELDS.values())) {
            LivingEntity caster = field.caster;
            ServerLevel sl = field.sl;
            long now = sl.getGameTime(), age = now - field.opened;
            if (!Spells.casterStillHere(caster, sl) || field.until > 0 && now >= field.until) {
                close(caster);
                continue;
            }
            if (age > 0 && age % 20 == 0) second(field);
            if (age % WORLD_EVERY == 0 && isOpen(caster)) worldAges(field);
        }
    }

    private static void worldAges(Field field) {
        LivingEntity caster = field.caster;
        ServerLevel sl = field.sl;
        if (isLit(sl, caster.position()) && sl.getRandom().nextBoolean()) return;
        BlockAging.sprinkle(caster, sl, caster.position(), field.radius(), WORLD_BLOCKS, WORLD_TRIES, WORLD_BACK, pos -> SecondLawFxHighest.declineAges(sl, pos));
    }

    @Override public void clearState(Player player) {
        close(player);
    }

    @Override public void leaves(ServerPlayer player) {
        close(player);
    }

    @Override public void stops() {
        FIELDS.clear();
    }
}
