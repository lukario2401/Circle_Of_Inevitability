package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.conqueror;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Shot;
import net.lukario.circleofinevitability.combat.SpellFx;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel.Result;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.particles.fx.SlashFx;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Marks;
import net.lukario.circleofinevitability.status.WeaponCoat;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The Pyromaniac's flames (Sequence 7), wheel 2 (Pyromancy). Each one is a line of the wiki's Pyrokinesis:
 *
 *   Compressed Fireball  Compression: the longer flames are compressed, the more potent the strike. Two presses.
 *   Fire Infusion        flames injected into the enemy through melee, then detonated. Two presses.
 *   Wall of Fire         a pair of flaming serpents erect a scorching barrier around the enemy.
 *   Blazing Spear        a spear of blazing-white fire; a direct hit nails the target and burns it from inside.
 *   Giant Fireball       many fireballs compressed into one: a devastating blast over a wide area.
 *   Fire Enchant         melee weapons burn and harm Spirit Bodies (the undead and spirits) far more.
 *   Flame Bomb           Delay Explosions: a bomb that goes off at a set time, not on impact.
 *
 * Nothing here breaks blocks or lights real fire: Conqueror.fireBlast is the explosion all of them share.
 */
public final class ConquerorPyromancy {

    static final int PYROMANIAC = 7;

    // Compressed Fireball
    static final int COMPRESS_COST = 500;
    static final int COMPRESS_FULL = 60;                    // ticks of compressing for the full blast
    static final int COMPRESS_MOST = 160;                   // held this long, it is thrown by itself
    static final double COMPRESS_RADIUS_LEAST = 2.5, COMPRESS_RADIUS_MOST = 6.0;
    static final float COMPRESS_DAMAGE_LEAST = 30f, COMPRESS_DAMAGE_MOST = 110f;
    static final double COMPRESS_SPEED = 1.6, COMPRESS_RANGE = 48;
    static final String COMPRESS_SINCE = "conqueror_compress_since";   // game time it started

    // Fire Infusion
    static final int INFUSION_COST = 400;
    static final int INFUSION_TICKS = 20 * 15;              // hits within this long leave flames; then they go off by themselves
    static final int INFUSION_MOST = 10;                    // flames one enemy can hold
    static final float INFUSION_PER_FLAME = 9f;             // each flame's share of the blast
    static final double INFUSION_REACH = 32;                // infused enemies this close go off on the second press
    static final String INFUSION_COAT = "conqueror_fire_infusion", INFUSED = "conqueror_infused";
    static final String INFUSION_UNTIL = "conqueror_infusion_until";

    // Wall of Fire
    static final int WALL_COST = 700;
    static final double WALL_RANGE = 24, WALL_RADIUS = 4.5, WALL_RIM = 1.3;
    static final int WALL_SLITHER = 14, WALL_TICKS = 20 * 8;
    static final float WALL_DAMAGE = 6f;
    static final String WALL_ZONE = "conqueror_wall_of_fire";

    // Blazing Spear
    static final int SPEAR_COST = 600;
    static final double SPEAR_SPEED = 2.2, SPEAR_RANGE = 40;
    static final float SPEAR_DAMAGE = 45f, SPEAR_INNER_DAMAGE = 6f;
    static final int SPEAR_PIN_TICKS = 50, SPEAR_INNER_BURSTS = 3, SPEAR_INNER_EVERY = 15;

    // Giant Fireball
    static final int GIANT_COST = 1200;
    static final double GIANT_SPEED = 0.8, GIANT_RANGE = 48, GIANT_RADIUS = 7.0;
    static final float GIANT_DAMAGE = 90f;

    // Fire Enchant
    static final int ENCHANT_COST = 300;
    static final int ENCHANT_HITS = 30, ENCHANT_TICKS = 20 * 30;
    static final float ENCHANT_EXTRA = 8f, ENCHANT_SPIRIT_EXTRA = 18f;   // the undead and spirits take the second
    static final String ENCHANT_COAT = "conqueror_fire_enchant";

    // Flame Bomb
    static final int BOMB_COST = 450;
    static final double BOMB_SPEED = 1.3, BOMB_RANGE = 32, BOMB_RADIUS = 3.5;
    static final int BOMB_FUSE = 40;
    static final float BOMB_DAMAGE = 55f;

    private static final SlashFx WHITE_STREAK = SlashFx.line("slash/smooth")
            .color(0xC0FFE8B0).core(0xF0FFFFFF).width(0.3f).taper(SlashFx.Taper.COMET);
    private static final ModelFx WHITE_SPEAR = Conqueror.LANCE_MODEL.color(0xFFFFF4DC);
    private static final Shot BLAZING_SPEAR = Shot.of(WHITE_SPEAR).speed(SPEAR_SPEED).range(SPEAR_RANGE).width(0.6).trail(WHITE_STREAK);
    private static final Shot GIANT = Shot.of(Conqueror.FIREBALL_MODEL.scale(3f)).speed(GIANT_SPEED).range(GIANT_RANGE).width(1.4)
            .trail(Conqueror.FIREBALL_STREAK);
    private static final Shot BOMB = Shot.of(Conqueror.FIREBALL_MODEL.scale(0.6f)).speed(BOMB_SPEED).range(BOMB_RANGE).width(0.5);

    private ConquerorPyromancy() {}

    // =========================
    // Compressed Fireball
    // =========================

    static boolean isCompressing(ServerPlayer player) {
        return player.getPersistentData().contains(COMPRESS_SINCE);
    }

    static Result compressedFireball(ServerPlayer player, ServerLevel sl) {
        if (isCompressing(player)) {
            throwCompressed(player, sl);
            return Result.FREE;
        }
        long since = sl.getGameTime();
        player.getPersistentData().putLong(COMPRESS_SINCE, since);
        Spells.sound(sl, player.position(), SoundEvents.FIRECHARGE_USE, 0.8f, 0.6f);
        compressing(player, sl, since);
        return Result.DONE;
    }

    /** 0 just started .. 1 fully compressed. */
    static float compression(ServerPlayer player, ServerLevel sl) {
        long since = player.getPersistentData().getLongOr(COMPRESS_SINCE, sl.getGameTime());
        return Math.min(1f, (sl.getGameTime() - since) / (float) COMPRESS_FULL);
    }

    private static void compressing(ServerPlayer player, ServerLevel sl, long since) {
        if (player.getPersistentData().getLongOr(COMPRESS_SINCE, -1L) != since) return;   // thrown, or a new one
        if (!Spells.casterStillHere(player, sl)) {
            player.getPersistentData().remove(COMPRESS_SINCE);
            return;
        }
        long held = sl.getGameTime() - since;
        if (held >= COMPRESS_MOST) {
            throwCompressed(player, sl);
            return;
        }
        float p = compression(player, sl);
        Vec3 hand = SpellFx.handOf(player, sl);
        for (int i = 0; i < 4; i++) {                      // flames drawn in toward the hand
            double a = player.getRandom().nextDouble() * Math.PI * 2, r = 0.9 - p * 0.4;
            Vec3 from = hand.add(Math.cos(a) * r, (player.getRandom().nextDouble() - 0.5) * r, Math.sin(a) * r);
            Vec3 v = hand.subtract(from).scale(0.25);
            sl.sendParticles(p >= 1f ? ParticleTypes.END_ROD : ParticleTypes.FLAME, from.x, from.y, from.z, 0, v.x, v.y, v.z, 1);
        }
        if (held % 10 == 0) Spells.sound(sl, hand, SoundEvents.BLAZE_BURN, 0.5f, 0.6f + p);
        if (held == COMPRESS_FULL) {
            Spells.sound(sl, hand, SoundEvents.BEACON_POWER_SELECT, 0.7f, 1.8f);
            player.sendOverlayMessage(Component.literal("The flame is white: fully compressed."));
        }
        Later.run(sl, 2, () -> compressing(player, sl, since));
    }

    private static void throwCompressed(ServerPlayer player, ServerLevel sl) {
        float p = compression(player, sl);
        player.getPersistentData().remove(COMPRESS_SINCE);
        double radius = COMPRESS_RADIUS_LEAST + (COMPRESS_RADIUS_MOST - COMPRESS_RADIUS_LEAST) * p;
        float damage = COMPRESS_DAMAGE_LEAST + (COMPRESS_DAMAGE_MOST - COMPRESS_DAMAGE_LEAST) * p;
        ModelFx look = Conqueror.FIREBALL_MODEL.scale(0.6f + p);
        if (p >= 1f) look = look.color(0xFFFFF8E8);
        Vec3 dir = player.getLookAngle().normalize();
        Vec3 from = Spells.clearStart(player, sl, player.getEyePosition().add(dir.scale(0.9)).add(0, -0.2, 0));
        Shot.of(look).speed(COMPRESS_SPEED).range(COMPRESS_RANGE).width(0.4 + p * 0.6)
                .trail(p >= 1f ? WHITE_STREAK : Conqueror.FIREBALL_STREAK)
                .onEnd((at, hitBlock) -> {
                    Conqueror.fireBlast(player, sl, at, radius, damage);
                    if (p >= 1f) SpellFx.shockRing(sl, at.add(0, -0.4, 0), radius * 1.3, 0xD0FFF0D0, 12, 0);
                })
                .fire(player, sl, from, dir);
        Spells.sound(sl, from, SoundEvents.BLAZE_SHOOT, 1f, 1.2f - p * 0.6f);
    }

    // =========================
    // Fire Infusion
    // =========================

    static boolean isInfusing(ServerPlayer player) {
        return player.getPersistentData().getLongOr(INFUSION_UNTIL, 0L) > player.level().getGameTime();
    }

    static Result fireInfusion(ServerPlayer player, ServerLevel sl) {
        if (isInfusing(player)) {
            if (detonate(player, sl) == 0) player.sendOverlayMessage(Component.literal("No flame of yours burns in anyone near."));
            return Result.FREE;
        }
        long until = sl.getGameTime() + INFUSION_TICKS;
        player.getPersistentData().putLong(INFUSION_UNTIL, until);
        WeaponCoat.arm(player, INFUSION_COAT, 999, INFUSION_TICKS, (attacker, target, amount, level) -> {
            int flames = Marks.add(target, attacker, INFUSED, INFUSION_MOST, INFUSION_TICKS + 40);
            Vec3 at = target.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 4 + flames, 0.2, 0.3, 0.2, 0.01);
            Spells.sound(level, at, SoundEvents.FIRECHARGE_USE, 0.4f, 1.4f + flames * 0.05f);
            return amount;
        });
        Vec3 hand = SpellFx.handOf(player, sl);
        sl.sendParticles(ParticleTypes.FLAME, hand.x, hand.y, hand.z, 12, 0.1, 0.1, 0.1, 0.02);
        Spells.sound(sl, player.position(), SoundEvents.BLAZE_AMBIENT, 0.8f, 1.2f);
        Later.run(sl, INFUSION_TICKS, () -> {                // not set off: they go off by themselves
            if (player.getPersistentData().getLongOr(INFUSION_UNTIL, 0L) == until && Spells.casterStillHere(player, sl)) detonate(player, sl);
        });
        return Result.DONE;
    }

    /** Every infused enemy near goes off, harder for each flame in it. Returns how many went off. */
    private static int detonate(ServerPlayer player, ServerLevel sl) {
        player.getPersistentData().remove(INFUSION_UNTIL);
        WeaponCoat.disarm(player, INFUSION_COAT);
        int count = 0;
        for (LivingEntity enemy : Spells.enemiesAround(player, sl, player.position(), INFUSION_REACH)) {
            int flames = Marks.count(enemy, player, INFUSED);
            if (flames <= 0) continue;
            Marks.clear(enemy, player, INFUSED);
            count++;
            Vec3 at = enemy.getBoundingBox().getCenter();
            Spells.strike(player, enemy, INFUSION_PER_FLAME * flames);
            enemy.setRemainingFireTicks(Conqueror.BLAST_BURN_TICKS);
            SpellFx.fireBurst(sl, at, 1.2 + flames * 0.25);
            sl.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 10 + flames * 4, 0.3, 0.5, 0.3, 0.08);
            Spells.sound(sl, at, SoundEvents.GENERIC_EXPLODE.value(), 0.6f + flames * 0.04f, 1.3f);
        }
        return count;
    }

    // =========================
    // Wall of Fire
    // =========================

    static Result wallOfFire(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, WALL_RANGE);
        Vec3 center = target != null ? Spells.groundUnder(player, sl, target) : Spells.aimGround(player, sl, WALL_RANGE);
        if (center == null) {
            player.sendOverlayMessage(Component.literal("There is no ground there for the fire."));
            return Result.REFUSED;
        }
        Vec3 start = player.position();
        Spells.sound(sl, start, SoundEvents.BLAZE_SHOOT, 0.8f, 0.5f);
        for (int side = -1; side <= 1; side += 2) slither(sl, start, center, side, 0);
        Later.run(sl, WALL_SLITHER, () -> raiseRing(player, sl, center));
        return Result.DONE;
    }

    /** One serpent of fire, a tick at a time along a wavy line to the ring, then round half of it. */
    private static void slither(ServerLevel sl, Vec3 from, Vec3 to, int side, int tick) {
        if (tick > WALL_SLITHER) return;
        double t = tick / (double) WALL_SLITHER;
        Vec3 line = to.subtract(from);
        Vec3 across = new Vec3(-line.z, 0, line.x).normalize().scale(side * Math.sin(t * Math.PI * 3) * 1.2 + side * t * WALL_RADIUS);
        Vec3 at = from.add(line.scale(t)).add(across).add(0, 0.2, 0);
        sl.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 6, 0.12, 0.05, 0.12, 0.01);
        sl.sendParticles(ParticleTypes.SMALL_FLAME, at.x, at.y + 0.2, at.z, 3, 0.1, 0.1, 0.1, 0.01);
        Later.run(sl, 1, () -> slither(sl, from, to, side, tick + 1));
    }

    private static void raiseRing(ServerPlayer player, ServerLevel sl, Vec3 center) {
        if (!Spells.casterStillHere(player, sl)) return;
        Spells.sound(sl, center, SoundEvents.FIRECHARGE_USE, 1.2f, 0.5f);
        Spells.sound(sl, center, SoundEvents.BLAZE_SHOOT, 1f, 0.6f);
        SpellFx.steadyRing(sl, center, WALL_RADIUS, 0xC0FF6A1A, WALL_TICKS, 0);
        if (Zone.isOpen(player, WALL_ZONE)) Zone.close(player, WALL_ZONE);
        Zone.at(center, WALL_RADIUS + WALL_RIM + 0.5)
                .height(4)
                .lasts(WALL_TICKS)
                .every(4)
                .onInside((enemy, ticksInside) -> {
                    Vec3 flat = enemy.position().subtract(center).multiply(1, 0, 1);
                    double d = flat.length();
                    if (Math.abs(d - WALL_RADIUS) > WALL_RIM) return;
                    Spells.strike(player, enemy, WALL_DAMAGE);
                    enemy.setRemainingFireTicks(Math.max(enemy.getRemainingFireTicks(), 60));
                    Vec3 out = d < 0.01 ? new Vec3(1, 0, 0) : flat.normalize();
                    // inside the ring: thrown back in; outside: thrown back out
                    Vec3 pushFrom = d < WALL_RADIUS ? enemy.position().add(out) : enemy.position().subtract(out);
                    Spells.push(enemy, pushFrom, 0.6, 0.2);
                })
                .onPulse(ticksLeft -> {
                    int points = 40;
                    for (int i = 0; i < points; i++) {
                        double a = i * Math.PI * 2 / points + ticksLeft * 0.02;
                        double x = center.x + Math.cos(a) * WALL_RADIUS, z = center.z + Math.sin(a) * WALL_RADIUS;
                        sl.sendParticles(ParticleTypes.FLAME, x, center.y + 0.1, z, 2, 0.05, 0.5, 0.05, 0.01);
                    }
                    if (ticksLeft % 20 == 0) Spells.sound(sl, center, SoundEvents.FIRE_AMBIENT, 1f, 0.8f);
                })
                .open(player, sl, WALL_ZONE);
    }

    // =========================
    // Blazing Spear
    // =========================

    static Result blazingSpear(ServerPlayer player, ServerLevel sl) {
        Vec3 dir = player.getLookAngle().normalize();
        Vec3 from = Spells.clearStart(player, sl, player.getEyePosition().add(Spells.rightOf(player).scale(0.35)).add(0, -0.2, 0));
        BLAZING_SPEAR.onHit((target, at) -> {
                    Spells.strike(player, target, SPEAR_DAMAGE);
                    Root.apply(target, SPEAR_PIN_TICKS, RootRestriction.MOVEMENT);
                    target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), SPEAR_INNER_BURSTS * SPEAR_INNER_EVERY + 40));
                    SpellFx.risingRings(sl, target.position(), 0.8, 2.0, 3, 0xD0FFF0C0);
                    Spells.sound(sl, at, SoundEvents.TRIDENT_HIT, 1f, 0.8f);
                    for (int i = 1; i <= SPEAR_INNER_BURSTS; i++) {
                        Later.run(sl, i * SPEAR_INNER_EVERY, () -> {
                            if (!target.isAlive() || target.level() != sl) return;
                            Spells.strike(player, target, SPEAR_INNER_DAMAGE);
                            Vec3 c = target.getBoundingBox().getCenter();
                            sl.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, 14, 0.2, 0.4, 0.2, 0.05);
                            sl.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 4, 0.2, 0.3, 0.2, 0.02);
                            Spells.sound(sl, c, SoundEvents.FIRECHARGE_USE, 0.5f, 1.6f);
                        });
                    }
                })
                .onEnd((at, hitBlock) -> sl.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 16, 0.2, 0.2, 0.2, 0.05))
                .fire(player, sl, from, dir);
        Spells.sound(sl, from, SoundEvents.TRIDENT_THROW.value(), 1f, 0.8f);
        Spells.sound(sl, from, SoundEvents.BLAZE_SHOOT, 0.8f, 1.4f);
        return Result.DONE;
    }

    // =========================
    // Giant Fireball
    // =========================

    static Result giantFireball(ServerPlayer player, ServerLevel sl) {
        Vec3 dir = player.getLookAngle().normalize();
        Vec3 from = Spells.clearStart(player, sl, player.getEyePosition().add(dir.scale(2.0)).add(0, 0.6, 0));
        GIANT.onEnd((at, hitBlock) -> {
                    Conqueror.fireBlast(player, sl, at, GIANT_RADIUS, GIANT_DAMAGE);
                    SpellFx.shockRing(sl, at.add(0, -0.5, 0), GIANT_RADIUS * 1.4, 0xD0FF6A1A, 16, 0);
                    sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
                    Spells.sound(sl, at, SoundEvents.GENERIC_EXPLODE.value(), 2f, 0.6f);
                })
                .fire(player, sl, from, dir);
        Spells.sound(sl, from, SoundEvents.BLAZE_SHOOT, 1.5f, 0.4f);
        Spells.sound(sl, from, SoundEvents.FIRECHARGE_USE, 1f, 0.5f);
        return Result.DONE;
    }

    // =========================
    // Fire Enchant
    // =========================

    /** The undead and spirits (the Spirit Bodies the wiki says these flames burn). */
    static boolean spiritual(LivingEntity target) {
        return target.is(EntityTypeTags.UNDEAD) || target instanceof net.minecraft.world.entity.monster.Vex
                || target instanceof net.minecraft.world.entity.monster.Phantom;
    }

    static Result fireEnchant(ServerPlayer player, ServerLevel sl) {
        WeaponCoat.arm(player, ENCHANT_COAT, ENCHANT_HITS, ENCHANT_TICKS, (attacker, target, amount, level) -> {
            boolean spirit = spiritual(target);
            target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), 80));
            Vec3 at = target.getBoundingBox().getCenter();
            level.sendParticles(spirit ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME, at.x, at.y, at.z, 8, 0.2, 0.3, 0.2, 0.03);
            return amount + (spirit ? ENCHANT_SPIRIT_EXTRA : ENCHANT_EXTRA);
        });
        Vec3 hand = SpellFx.handOf(player, sl);
        sl.sendParticles(ParticleTypes.FLAME, hand.x, hand.y, hand.z, 20, 0.15, 0.3, 0.15, 0.02);
        Spells.sound(sl, player.position(), SoundEvents.FIRECHARGE_USE, 0.9f, 1.1f);
        player.sendOverlayMessage(Component.literal("Your weapon burns: " + ENCHANT_HITS + " hits."));
        return Result.DONE;
    }

    // =========================
    // Flame Bomb
    // =========================

    static Result flameBomb(ServerPlayer player, ServerLevel sl) {
        Vec3 dir = player.getLookAngle().normalize();
        Vec3 from = Spells.clearStart(player, sl, player.getEyePosition().add(dir.scale(0.8)).add(0, -0.2, 0));
        BOMB.onHit((target, at) -> {
                    Spells.sound(sl, at, SoundEvents.SLIME_ATTACK, 0.8f, 0.6f);
                    stuck(player, sl, target, BOMB_FUSE);
                })
                .onEnd((at, hitBlock) -> {
                    if (hitBlock) Conqueror.fuseBlast(player, sl, at, BOMB_FUSE, BOMB_RADIUS, BOMB_DAMAGE);
                })
                .fire(player, sl, from, dir);
        Spells.sound(sl, from, SoundEvents.SNOWBALL_THROW, 1f, 0.6f);
        return Result.DONE;
    }

    /** The bomb rides the enemy it stuck to, ticking, then goes off wherever it has got to. */
    private static void stuck(ServerPlayer player, ServerLevel sl, LivingEntity target, int ticksLeft) {
        if (!Spells.casterStillHere(player, sl)) return;
        Vec3 at = target.getBoundingBox().getCenter();
        if (ticksLeft <= 0 || !target.isAlive() || target.level() != sl) {
            Conqueror.fireBlast(player, sl, at, BOMB_RADIUS, BOMB_DAMAGE);
            return;
        }
        if (ticksLeft % 5 == 0) {
            sl.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.3, at.z, 3, 0.1, 0.1, 0.1, 0.01);
            Spells.sound(sl, at, SoundEvents.AMETHYST_BLOCK_CHIME, 0.6f, 2f - ticksLeft / (float) BOMB_FUSE);
        }
        Later.run(sl, 1, () -> stuck(player, sl, target, ticksLeft - 1));
    }
}
