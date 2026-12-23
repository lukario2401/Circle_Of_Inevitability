package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.red_priest;

import net.lukario.circleofinevitability.combat.ChainLightning;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.SkyStrike;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TidalWave;
import net.lukario.circleofinevitability.menu.AbilityWheel.Result;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The Weather Warlock (Sequence 2), wheel 6 (Weather), beside the spear's Storm of War, Hailstorm and War Cyclone:
 *
 *   Lightning Tree   "colossal lightning bolts forming a silver-white divine tree that connects the sky and earth":
 *                    one trunk where you aim, a branch to every enemy around it.
 *   Meteor Shower    "They cannot form meteors directly, but can through the precise trigger of other weather":
 *                    burning stones rain on a wide area.
 *   Tidal Hurricane  "a hurricane over the sea that sweeps in towering waves": a wall of water rolls out the way you
 *                    face, carrying everyone in front of it.
 */
public final class RedPriestPathwayWeather {

    static final int WARLOCK = 2;

    // Lightning Tree
    static final int TREE_COST = 16000;
    static final double TREE_RANGE = 64, TREE_TRUNK_RADIUS = 3, TREE_REACH = 14;
    static final float TREE_TRUNK_DAMAGE = 90f, TREE_BRANCH_DAMAGE = 45f;
    static final int TREE_BRANCHES = 12;

    // Meteor Shower
    static final int METEOR_COST = 22000;
    static final double METEOR_RANGE = 64, METEOR_AREA = 10, METEOR_HEIGHT = 32, METEOR_RADIUS = 3;
    static final int METEORS = 18, METEOR_EVERY = 3;
    static final float METEOR_DAMAGE = 45f;

    // Tidal Hurricane
    static final int TIDE_COST = 18000;
    static final double TIDE_LENGTH = 28, TIDE_HALF_WIDTH = 6, TIDE_SPEED = 1.0;
    static final float TIDE_DAMAGE = 40f;
    static final int TIDE_SLOW_TICKS = 80;

    private static final int TREE_SILVER = 0xE0D8E4FF;

    private RedPriestPathwayWeather() {}

    // =========================
    // Lightning Tree
    // =========================

    static Result lightningTree(ServerPlayer player, ServerLevel sl) {
        LivingEntity aimed = Spells.aimEnemy(player, sl, TREE_RANGE);
        Vec3 root = aimed != null ? Spells.groundUnder(player, sl, aimed) : Spells.aimGround(player, sl, TREE_RANGE);
        if (root == null) {
            player.sendOverlayMessage(Component.literal("There is no ground there for the lightning."));
            return Result.REFUSED;
        }
        RandomSource random = player.getRandom();
        Vec3 crown = root.add(0, 24, 0);
        trunk(sl, crown, root, 10);
        Spells.sound(sl, root, SoundEvents.LIGHTNING_BOLT_IMPACT, 3f, .8f);
        for (LivingEntity hit : Spells.enemiesAround(player, sl, root, TREE_TRUNK_RADIUS)) {
            Spells.strike(player, hit, TREE_TRUNK_DAMAGE);
            hit.igniteForSeconds(4);
        }
        ChainLightning.around(root, TREE_REACH).most(TREE_BRANCHES).skipWithin(TREE_TRUNK_RADIUS).damage(TREE_BRANCH_DAMAGE)
                .tint(TREE_SILVER).onHit((enemy, at) -> ParticleShapes.burst(sl, RedPriestPathwayLooks.BOLT_SPARK, at, 14, 0.15, 0.4))
                .strike(player, sl);
        for (int i = 0; i < 4; i++) {                        // bare branches into the empty air round the crown
            double a = random.nextDouble() * Math.PI * 2;
            RedPriestPathwayLooks.boltBetween(sl, root.add(0, 10 + i * 3, 0), root.add(Math.cos(a) * 8, 16 + i * 2, Math.sin(a) * 8), TREE_SILVER, 10);
        }
        SpellFx.shockRing(sl, root.add(0, 0.1, 0), TREE_REACH, 0xC0E0E8FF, 10, 0);
        RedPriestPathwayLooks.say(sl, root, "lightning_tree", 4f, 1f);
        ParticleShapes.burst(sl, RedPriestPathwayLooks.BOLT_SPARK, root.add(0, 0.5, 0), 40, 0.2, 0.6);
        ParticleShapes.ring(sl, RedPriestPathwayLooks.BOLT_SPARK, root.add(0, 0.2, 0), 1.0, 24, 0.5);
        for (int i = 0; i < 5; i++) {                        // the tree's afterglow: the trunk flickers again
            Later.run(sl, 3 + i * 3, () -> trunk(sl, crown, root, 4));
        }
        return Result.DONE;
    }

    /** The tree's trunk: a great bolt from the crown to the root, a wide silver one round a white-hot core. */
    private static void trunk(ServerLevel sl, Vec3 crown, Vec3 root, int ticks) {
        float h = (float) (crown.y - root.y) / 3f;
        float yaw = sl.getRandom().nextFloat() * 360f;
        ParticleShapes.model(sl, RedPriestPathwayLooks.WAR_BOLT.scale(h * 0.55f, h, h * 0.55f).color(TREE_SILVER).lifetime(ticks).fade(0, 4),
                root, yaw, 0f, 0f);
        ParticleShapes.model(sl, RedPriestPathwayLooks.WAR_BOLT.scale(h * 0.3f, h, h * 0.3f).lifetime(ticks).fade(0, 4),
                root, yaw + 40f, 0f, 0f);
    }

    // =========================
    // Meteor Shower
    // =========================

    static Result meteorShower(ServerPlayer player, ServerLevel sl) {
        Vec3 center = Spells.aimGround(player, sl, METEOR_RANGE);
        if (center == null) {
            player.sendOverlayMessage(Component.literal("There is no ground there for the meteors."));
            return Result.REFUSED;
        }
        SpellFx.warningCircle(sl, center.add(0, 0.05, 0), METEOR_AREA, 0xA0FF5A1A, METEORS * METEOR_EVERY + 20);
        RedPriestPathwayLooks.say(sl, center, "meteor_call", 3f, 1f);
        RedPriestPathwayLooks.say(sl, player.position(), "meteor_call", 1f, 1.1f);
        Vec3 slant = Spells.flatLook(player).scale(-0.35);   // they come in from behind you, over your head
        Vec3 sky = center.add(slant.scale(METEOR_HEIGHT * 0.95)).add(0, METEOR_HEIGHT * 0.95, 0);
        for (int i = 0; i < METEORS; i++) {
            int index = i;
            Later.run(sl, 10 + i * METEOR_EVERY, () -> {
                if (!Spells.casterStillHere(player, sl)) return;
                Vec3 land = landing(player, sl, center, index);
                if (land == null) return;
                SkyStrike.at(land).slant(new Vec3(-slant.x, -1, -slant.z)).height(METEOR_HEIGHT).speed(1.8).size(1.6f)
                        .trail(RedPriestPathway.FIREBALL_STREAK)
                        .blast((caster, level, at) -> {
                            RedPriestPathway.fireBlast(caster, level, at, METEOR_RADIUS, METEOR_DAMAGE);
                            level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 6, 0.4, 0.2, 0.4, 0.1);
                            RedPriestPathwayLooks.blast(level, at, METEOR_RADIUS, RedPriestPathwayLooks.FLAME, RedPriestPathwayLooks.EMBER);
                            RedPriestPathwayLooks.say(level, at, "meteor_impact", 2f, 0.8f + level.getRandom().nextFloat() * 0.4f);
                        })
                        .call(player, sl);
                RedPriestPathwayLooks.say(sl, land, "meteor_fall", 1.5f, 0.8f + sl.getRandom().nextFloat() * 0.4f);
            });
        }
        return Result.DONE;
    }

    /** Every other stone falls on an enemy in the area (when there is one), the rest anywhere in it. */
    private static Vec3 landing(ServerPlayer player, ServerLevel sl, Vec3 center, int index) {
        List<LivingEntity> enemies = Spells.enemiesAround(player, sl, center, METEOR_AREA);
        if (index % 2 == 0 && !enemies.isEmpty()) return enemies.get((index / 2) % enemies.size()).position();
        RandomSource random = player.getRandom();
        double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * METEOR_AREA;
        return Spells.groundAt(player, sl, center.add(Math.cos(a) * r, 4, Math.sin(a) * r));
    }

    // =========================
    // Tidal Hurricane
    // =========================

    static Result tidalHurricane(ServerPlayer player, ServerLevel sl) {
        Vec3 dir = Spells.flatLook(player);
        Vec3 start = player.position().add(dir.scale(1.5));
        RedPriestPathwayLooks.say(sl, player.position(), "hurricane", 2f, 1f);
        RedPriestPathwayLooks.whirlwind(sl, player.position(), 5f, 30, 0xFFB0D0E8, 0xFF5080A8);   // the hurricane round you
        TidalWave.from(start, dir).length(TIDE_LENGTH).halfWidth(TIDE_HALF_WIDTH).speed(TIDE_SPEED).damage(TIDE_DAMAGE)
                .slow(TIDE_SLOW_TICKS).foam(RedPriestPathwayLooks.FOAM)
                .roll(player, sl);
        return Result.DONE;
    }
}
