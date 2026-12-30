package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.AbilityCatalog;
import net.lukario.circleofinevitability.combat.Echo;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.MobTricks;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * What ordinary creatures do, the worst of it, done by somebody else: read from a page, or by the creature itself when a Door Beyonder calls it
 * back out of memory (Replicate a Person). One more creature is one line in ALL. What is not in this list but in the Bestiary (combat/MobTricks)
 * can be recorded and read all the same.
 */
final class Deeds {

    /** 'from': the eyes of whoever does it. 'target' may be null. */
    interface Does { void does(LivingEntity you, ServerLevel sl, Vec3 from, Vec3 look, @Nullable LivingEntity target, float strength); }

    /** 'great': it takes a brown page. */
    record Deed(EntityType<?> type, String name, boolean great, Does does) {
        String id() { return MobTricks.PREFIX + BuiltInRegistries.ENTITY_TYPE.getKey(type); }
    }

    static final int GREAT = 4, COMMON = 8, GREAT_PRICE = 9000, PRICE = 300;

    static final List<Deed> ALL = List.of(
            new Deed(EntityTypes.CREEPER, "Blast", false, Deeds::blast),
            new Deed(EntityTypes.GHAST, "Fireball", false, (you, sl, from, look, target, strength) -> flies(you, sl, from, look, 48, 1.4, ParticleTypes.LARGE_SMOKE, at -> bursts(you, sl, at, 3.5, 15 * strength, 4))),
            new Deed(EntityTypes.BLAZE, "Three flames", false, (you, sl, from, look, target, strength) -> Later.times(sl, 0, 4, 3, i -> flies(you, sl, from, look, 32, 1.6, ParticleTypes.FLAME, at -> bursts(you, sl, at, 1.4, 6 * strength, 5)))),
            new Deed(EntityTypes.SHULKER, "Bullet", false, Deeds::bullet),
            new Deed(EntityTypes.EVOKER, "Fangs", false, Deeds::fangs),
            new Deed(EntityTypes.IRON_GOLEM, "Throw", false, Deeds::golem),
            new Deed(EntityTypes.WARDEN, "Boom", true, Deeds::boom),
            new Deed(EntityTypes.WITHER, "Volley", true, (you, sl, from, look, target, strength) -> Later.times(sl, 0, 4, 6, i -> flies(you, sl, from, Spells.turned(look, (i % 3 - 1) * 5), 48, 1.6, ParticleTypes.SMOKE, at -> {
                bursts(you, sl, at, 2.5, 12 * strength, 0);
                for (LivingEntity one : Spells.enemiesAround(you, sl, at, 2.5)) one.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1), you);
            }))),
            new Deed(EntityTypes.ENDER_DRAGON, "Breath", true, Deeds::breath));

    private Deeds() {}

    static @Nullable Deed of(EntityType<?> type) {
        for (Deed one : ALL) if (one.type == type) return one;
        return null;
    }

    static Book.@Nullable What what(String id) {
        for (Deed one : ALL) if (one.id().equals(id)) return new Book.What(id, one.type.getDescription().getString() + ": " + one.name, icon(one.type), one.great ? GREAT : COMMON, one.great ? GREAT_PRICE : PRICE, null);
        AbilityCatalog.Power trick = MobTricks.byId(id);
        return trick == null ? null : new Book.What(id, trick.name(), trick.icon(), COMMON, PRICE, null);
    }

    /** What this creature has that can be written down, or null. */
    static Book.@Nullable What what(LivingEntity one) {
        return one instanceof Player ? null : Book.what(MobTricks.PREFIX + BuiltInRegistries.ENTITY_TYPE.getKey(one.getType()));
    }

    static String icon(EntityType<?> type) { return "minecraft:textures/item/" + BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath() + "_spawn_egg.png"; }

    /** A page is read: you do it. */
    static boolean reads(ServerPlayer you, ServerLevel sl, String id, float strength) {
        for (Deed one : ALL) if (one.id().equals(id)) {
            Eye eye = Eye.of(you);
            one.does.does(you, eye.level(), eye.at(), eye.look(), eye.enemy(you, 48), strength);
            return true;
        }
        return MobTricks.use(you, id, 0, strength);
    }

    /** It stands there itself, and does its worst. */
    static void itself(LivingEntity you, ServerLevel sl, EntityType<?> type, Vec3 from, Vec3 look, @Nullable LivingEntity target, float strength) {
        Deed deed = of(type);
        if (deed != null) deed.does.does(you, sl, from, look, target, strength);
        else if (target != null) {                                                          // it knows nothing but to strike
            Later.run(sl, 4, () -> { if (target.isAlive() && you.isAlive()) DoorPathway.strike(you, target, blow(type) * strength, false); });
            Eyes.all(sl).burst(DoorLook.CRACK, target.getBoundingBox().getCenter(), 8, .05, .2);
        }
    }

    private static float blow(EntityType<?> type) {
        try {
            @SuppressWarnings("unchecked") var values = net.minecraft.world.entity.ai.attributes.DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type);
            return values != null && values.hasAttribute(Attributes.ATTACK_DAMAGE) ? (float) Math.max(3, values.getValue(Attributes.ATTACK_DAMAGE)) : 3;
        } catch (RuntimeException e) {
            return 3;
        }
    }

    // ---------- how ----------

    private static void blast(LivingEntity you, ServerLevel sl, Vec3 from, Vec3 look, @Nullable LivingEntity target, float strength) {
        Vec3 at = from.add(look.scale(1.5));
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        bursts(you, sl, at, 5, 20 * strength, 0);
    }

    private static void bursts(LivingEntity you, ServerLevel sl, Vec3 at, double radius, float damage, int burns) {
        sl.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, .4, .4, .4, 0);
        Spells.sound(sl, at, SoundEvents.GENERIC_EXPLODE.value(), .9f, 1.1f);
        for (LivingEntity one : Spells.enemiesAround(you, sl, at, radius)) {
            DoorPathway.strike(you, one, damage, false);
            Spells.push(one, at, .7, .3);
            if (burns > 0) one.igniteForSeconds(burns);
        }
    }

    /** Something flies until it meets an enemy or a wall. */
    static void flies(LivingEntity you, ServerLevel sl, Vec3 from, Vec3 look, double range, double speed, ParticleOptions trail, Consumer<Vec3> ends) {
        Vec3 way = look.normalize(), wall = sl.clip(new ClipContext(from, from.add(way.scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, you)).getLocation();
        double far = from.distanceTo(wall);
        Later.repeat(sl, 1, (int) (far / speed) + 2, tick -> {
            Vec3 at = from.add(way.scale(Math.min(far, speed * tick))), next = from.add(way.scale(Math.min(far, speed * (tick + 1))));
            LivingEntity met = Spells.firstEnemyOnLine(you, sl, at, next, .5);
            sl.sendParticles(trail, at.x, at.y, at.z, 4, .1, .1, .1, .01);
            if (met == null && speed * (tick + 1) < far) return true;
            ends.accept(met != null ? met.getBoundingBox().getCenter() : next);
            return false;
        });
    }

    private static void bullet(LivingEntity you, ServerLevel sl, Vec3 from, Vec3 look, @Nullable LivingEntity target, float strength) {
        LivingEntity one = target != null ? target : Spells.nearest(Spells.enemiesAround(you, sl, from, 24), from);
        if (one == null) return;
        Spells.sound(sl, from, SoundEvents.SHULKER_SHOOT, 1, 1);
        int[] ticks = {0};
        Vec3[] at = {from.add(look)};
        Later.repeat(sl, 1, 100, tick -> {                                                  // it follows, round corners too
            if (!one.isAlive() || one.level() != sl) return false;
            Vec3 to = one.getBoundingBox().getCenter().subtract(at[0]);
            sl.sendParticles(ParticleTypes.END_ROD, at[0].x, at[0].y, at[0].z, 2, .05, .05, .05, .01);
            if (to.length() < 1 || ++ticks[0] > 90) {
                DoorPathway.strike(you, one, 8 * strength, false);
                one.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 0), you);
                return false;
            }
            at[0] = at[0].add(to.normalize().scale(Math.min(.8, to.length())));
            return true;
        });
    }

    private static void fangs(LivingEntity you, ServerLevel sl, Vec3 from, Vec3 look, @Nullable LivingEntity target, float strength) {
        Vec3 way = (target != null ? target.position().subtract(from) : look).multiply(1, 0, 1).normalize();
        Echo.weaker(you, strength, () -> {
            for (int i = 1; i <= 14; i++) {
                Vec3 ground = Spells.groundNear(you, sl, from.add(way.scale(i)).subtract(0, 1.4, 0), 4);
                if (ground != null) sl.addFreshEntity(new EvokerFangs(sl, ground.x, ground.y, ground.z, (float) Math.atan2(way.z, way.x), i, you));
            }
            return true;
        });
        Spells.sound(sl, from, SoundEvents.EVOKER_CAST_SPELL, 1, 1);
    }

    private static void golem(LivingEntity you, ServerLevel sl, Vec3 from, Vec3 look, @Nullable LivingEntity target, float strength) {
        LivingEntity one = target != null && target.position().distanceTo(from) < 8 ? target : Spells.nearest(Spells.enemiesAround(you, sl, from, 5), from);
        if (one == null) return;
        DoorPathway.strike(you, one, 15 * strength, false);
        if (!Spells.cannotBeMoved(one)) {
            one.setDeltaMovement(look.x * .5, 1.1, look.z * .5);
            one.hurtMarked = true;
        }
        Spells.sound(sl, from, SoundEvents.IRON_GOLEM_ATTACK, 1, 1);
    }

    private static void boom(LivingEntity you, ServerLevel sl, Vec3 from, Vec3 look, @Nullable LivingEntity target, float strength) {
        Vec3 way = target != null ? target.getBoundingBox().getCenter().subtract(from).normalize() : look, to = from.add(way.scale(24));
        for (double d = 1; d < 24; d += 1.4) {
            Vec3 at = from.add(way.scale(d));
            sl.sendParticles(ParticleTypes.SONIC_BOOM, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        Spells.sound(sl, from, SoundEvents.WARDEN_SONIC_BOOM, 2, 1);
        for (LivingEntity one : Spells.enemiesOnLine(you, sl, from, to, 1.2)) {
            DoorPathway.strike(you, one, 30 * strength, true);
            Spells.push(one, from, 1.4, .4);
        }
    }

    private static void breath(LivingEntity you, ServerLevel sl, Vec3 from, Vec3 look, @Nullable LivingEntity target, float strength) {
        Vec3 wall = sl.clip(new ClipContext(from, from.add(look.scale(24)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, you)).getLocation();
        Vec3 at = Spells.groundAt(you, sl, target != null ? target.position() : wall);
        Spells.sound(sl, from, SoundEvents.ENDER_DRAGON_GROWL, 1.6f, 1);
        Later.repeat(sl, 10, 100, tick -> {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.WITCH, at.x, at.y + .4, at.z, 60, 2.6, .3, 2.6, .02);
            if (tick % 20 == 0) for (LivingEntity one : Spells.enemiesAround(you, sl, at, 5)) DoorPathway.strike(you, one, 9 * strength, false);
            return you.isAlive();
        });
    }
}
