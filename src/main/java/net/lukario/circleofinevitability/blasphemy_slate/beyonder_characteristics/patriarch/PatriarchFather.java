package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Deafened;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Key 7, Blathering (Sequence 0): Father of All, The Blather, Illusory Pursuit, Let It Spread; and Another Patriarch, who is born
 * when this one dies. How much each sound is worth to the Blather is in the constants below: a new sound is one call to heard().
 */
final class PatriarchFather {

    static final int FATHER_TICKS = 600, BLATHER_TICKS = 800, PURSUIT_TICKS = 240, SPREAD_TICKS = 400, REBIRTH_LOCKOUT = 3600;
    /** The Blather: what each sound gives. */
    static final float STEP = 1, DOOR = 3, BLOW = 5, ABILITY = 10, BLAST = 20;
    private static final String REBORN = "patriarch_reborn_until", FREE = "patriarch_free_ability";

    private record Reign(LivingEntity caster, long until) {
        boolean over() {
            return !caster.isAlive() || caster.isRemoved() || caster.level().getGameTime() >= until;
        }
    }

    static final class Chase {
        final LivingEntity who, caster;
        Vec3 spot;
        long until;

        Chase(LivingEntity who, LivingEntity caster, Vec3 spot, long until) {
            this.who = who;
            this.caster = caster;
            this.spot = spot;
            this.until = until;
        }
    }

    private static final Map<UUID, Reign> FATHERS = new HashMap<>(), BLATHERS = new HashMap<>(), SPREADS = new HashMap<>();
    static final Map<UUID, Chase> CHASES = new HashMap<>();
    private static final Map<UUID, Vec3> LAST_STEP = new HashMap<>();

    private PatriarchFather() {}

    private static boolean reigning(Map<UUID, Reign> map, LivingEntity caster) {
        Reign reign = map.get(caster.getUUID());
        return reign != null && !reign.over();
    }

    static boolean fatherOfAll(LivingEntity caster) {
        return reigning(FATHERS, caster);
    }

    /** The Patriarch whose child this one is, or null. */
    static LivingEntity fatherOf(LivingEntity one) {
        if (FATHERS.isEmpty()) return null;
        for (Reign reign : FATHERS.values())
            if (!reign.over() && reign.caster != one && reign.caster.level() == one.level() && one.distanceToSqr(reign.caster) <= 64 * 64
                    && !Spells.isFriend(reign.caster, one)) return reign.caster;
        return null;
    }

    static AbilityWheel.Result fatherOfAll(ServerPlayer player, ServerLevel sl) {
        FATHERS.put(player.getUUID(), new Reign(player, sl.getGameTime() + FATHER_TICKS));
        PatriarchFx.on(sl, "father_sign", player, 1.6, 60);
        for (LivingEntity one : Spells.enemiesAround(player, sl, player.position(), 64)) PatriarchFx.on(sl, "child_mark", one, 1.2, 60);
        Spells.sound(sl, player.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("murmur"), 4f, 0.5f);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result blather(ServerPlayer player, ServerLevel sl) {
        BLATHERS.put(player.getUUID(), new Reign(player, sl.getGameTime() + BLATHER_TICKS));
        PatriarchFx.on(sl, "blather_wave", player, 1.0, 60);
        Spells.sound(sl, player.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("murmur"), 3f, 1.6f);
        return AbilityWheel.Result.DONE;
    }

    /** A sound at 'at', made by 'source' (null: by nobody). Whoever hostile hears it within 16 blocks wants more. */
    static void heard(ServerLevel sl, Vec3 at, LivingEntity source, float craving) {
        if (BLATHERS.isEmpty()) return;
        for (Reign reign : BLATHERS.values()) {
            LivingEntity caster = reign.caster;
            if (reign.over() || caster.level() != sl || caster.position().distanceToSqr(at) > 64 * 64) continue;
            for (LivingEntity one : Spells.enemiesAround(caster, sl, at, 16)) {
                if (Deafened.isDeaf(one)) continue;
                Craving.Want most = Craving.strongest(one);
                Desire desire = most != null ? most.desire : Desire.natureOf(one);
                if (Craving.add(caster, one, desire, craving, Patriarch.FATHER) <= 0) continue;
                if (Craving.of(one, desire) >= Craving.LOST) madness(sl, caster, one);
            }
        }
    }

    /** Not Lost but mad: for 5 seconds they strike what is nearest. */
    private static void madness(ServerLevel sl, LivingEntity caster, LivingEntity one) {
        Craving.calm(one, 40);
        if (one instanceof Mob mob) {
            LivingEntity near = Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(10),
                    other -> other != mob && other != caster && other.isAlive()), mob);
            if (near != null) Taunt.apply(mob, near, 100);
        } else one.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100, 0));
        PatriarchFx.on(sl, "blather_wave", one, 1.1, 30);
    }

    static AbilityWheel.Result pursuit(ServerPlayer player, ServerLevel sl) {
        List<LivingEntity> enemies = Spells.enemiesAround(player, sl, player.position(), 64);
        if (enemies.isEmpty()) return Patriarch.refuse(player, "There is nobody to lead away.");
        for (LivingEntity one : enemies) {
            CHASES.put(one.getUUID(), new Chase(one, player, elsewhere(sl, one, player), sl.getGameTime() + (Spells.isBoss(one) ? 80 : PURSUIT_TICKS)));
            PatriarchFx.on(sl, "pursuit_halo", one, 1.2, PURSUIT_TICKS);
        }
        Spells.sound(sl, player.position(), SoundEvents.ILLUSIONER_MIRROR_MOVE, 3f, 0.7f);
        return AbilityWheel.Result.DONE;
    }

    private static Vec3 elsewhere(ServerLevel sl, LivingEntity one, LivingEntity caster) {
        double angle = one.getRandom().nextDouble() * Math.PI * 2;
        Vec3 at = one.position().add(Math.cos(angle) * 14, 0, Math.sin(angle) * 14);
        return Spells.groundAt(caster, sl, at);
    }

    /** A blow does not end it but halves the time that is left. */
    static void struck(LivingEntity victim) {
        Chase chase = CHASES.get(victim.getUUID());
        if (chase != null) {
            long now = victim.level().getGameTime();
            chase.until = now + (chase.until - now) / 2;
        }
    }

    private static void chaseTick() {
        for (Chase chase : List.copyOf(CHASES.values())) {
            LivingEntity who = chase.who;
            if (who.isRemoved() || !who.isAlive() || !(who.level() instanceof ServerLevel sl) || chase.caster.level() != sl) {
                CHASES.remove(who.getUUID());
                continue;
            }
            if (sl.getGameTime() >= chase.until) {
                CHASES.remove(who.getUUID());
                // whoever still runs at the end is worn out
                if (who.position().distanceToSqr(chase.spot) > 4) {
                    who.invulnerableTime = 0;
                    Spells.strike(chase.caster, who, 100f);
                    Craving.endless(chase.caster, who, Desire.natureOf(who), 100);
                }
                continue;
            }
            if (who.position().distanceToSqr(chase.spot) <= 6) chase.spot = elsewhere(sl, who, chase.caster);
            if (who instanceof Mob mob) {
                mob.setTarget(null);
                if (sl.getGameTime() % 5 == 0) mob.getNavigation().moveTo(chase.spot.x, chase.spot.y, chase.spot.z, 1.3);
            } else Spells.pull(who, chase.spot, 0.12, 0);
            if (sl.getGameTime() % 20 == 0 && who instanceof ServerPlayer player)
                ParticleShapes.modelFor(player, PatriarchModels.of("pursuit_halo").glow().seeThrough().lifetime(20), chase.spot.add(0, 1, 0), 0f, 0f, 0f);
        }
    }

    static AbilityWheel.Result letItSpread(ServerPlayer player, ServerLevel sl) {
        SPREADS.put(player.getUUID(), new Reign(player, sl.getGameTime() + SPREAD_TICKS));
        PatriarchFx.on(sl, "spread_seed", player, 1.4, 40);
        Spells.sound(sl, player.position(), SoundEvents.AZALEA_LEAVES_FALL, 3f, 0.6f);
        return AbilityWheel.Result.DONE;
    }

    /** Desires are catching: a fifth weaker each time. */
    private static void spread(LivingEntity caster, ServerLevel sl, LivingEntity from, int most) {
        List<Craving.Want> wants = Craving.all(from);
        Match.Running match = null;
        for (Match.Running one : Match.RUNNING) if (one.who == from) { match = one; break; }
        if (wants.isEmpty() && match == null) return;
        List<LivingEntity> near = new ArrayList<>(Spells.enemiesAround(caster, sl, from.position(), 16));
        near.remove(from);
        near.sort(Comparator.comparingDouble(from::distanceToSqr));
        for (LivingEntity to : near.stream().limit(most).toList()) {
            for (Craving.Want want : wants) {
                float amount = want.amount * 0.8f, has = Craving.of(to, want.desire);
                if (amount - has >= 5) {
                    Craving.give(caster, to, want.desire, amount - has);
                    PatriarchFx.on(sl, "spread_seed", to, 1.3, 20);
                }
            }
            if (match != null && !match.match.id().equals("somebody") && !Match.has(to, match.match.id()))
                Match.start(match.match, caster, to, null, (int) Math.max(20, (match.until - sl.getGameTime()) * 4 / 5));
            Cue.spread(from, to);
        }
    }

    static void died(LivingEntity dead) {
        if (!(dead.level() instanceof ServerLevel sl)) return;
        for (Reign reign : SPREADS.values()) if (!reign.over() && reign.caster.level() == sl && reign.caster.distanceToSqr(dead) <= 64 * 64)
            spread(reign.caster, sl, dead, 3);
    }

    // ---- Another Patriarch

    /** True: a creature that wanted something knelt, and you stood up out of its shadow. */
    static boolean reborn(ServerPlayer player) {
        if (!Patriarch.isPatriarch(player, Patriarch.FATHER) || !(player.level() instanceof ServerLevel sl)) return false;
        long now = sl.getGameTime();
        if (player.getPersistentData().getLongOr(REBORN, 0L) > now) return false;
        LivingEntity mother = Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(128),
                one -> one != player && one.isAlive() && Craving.strongest(one) != null && Craving.strongest(one).amount >= Craving.PULL), player.position());
        if (mother == null) return false;
        player.getPersistentData().putLong(REBORN, now + REBIRTH_LOCKOUT);
        PatriarchFx.on(sl, "kneel_ring", mother, 0.0, 30);
        Vec3 at = mother.position().add(1, 0, 0);
        player.setHealth(player.getMaxHealth());
        player.clearFire();
        player.removeAllEffects();
        player.teleportTo(at.x, at.y, at.z);
        player.fallDistance = 0;
        mother.invulnerableTime = 0;
        Craving.clear(mother);
        if (mother instanceof Player) Spells.strikeTrue(player, mother, mother.getMaxHealth() / 3);
        else Spells.execute(player, mother);
        // not the one you were
        PatriarchCupid.empty(player);
        ServerLevel level = sl;
        PatriarchActor.drop(player, level);
        PatriarchActor.ROLES.data(player).putString("selected", "nobody");
        List<AbilityWheel.Entry> all = Patriarch.abilities();
        AbilityWheel.Entry free = all.get(player.getRandom().nextInt(all.size()));
        player.getPersistentData().putString(FREE, free.key());
        Spells.tell(player, Component.literal("You are another Patriarch. " + free.name() + " costs you nothing until you die again."));
        PatriarchFx.on(sl, "rebirth", player, 0.5, 60);
        Spells.sound(sl, at, SoundEvents.TOTEM_USE, 1f, 0.5f);
        return true;
    }

    static boolean free(Player player, String key) {
        return player.getPersistentData().getStringOr(FREE, "").equals(key);
    }

    /** A real death: the free ability is gone. */
    static void dead(Player player) {
        player.getPersistentData().remove(FREE);
    }

    // ---- ticking

    static void tick() {
        chaseTick();
    }

    static void second() {
        for (Iterator<Reign> all = FATHERS.values().iterator(); all.hasNext(); ) {
            Reign reign = all.next();
            if (reign.over() || !(reign.caster.level() instanceof ServerLevel sl)) {
                all.remove();
                continue;
            }
            // they get up and stand before you
            for (LivingEntity one : Spells.enemiesAround(reign.caster, sl, reign.caster.position(), 64)) {
                if (!(one instanceof Mob mob) || Beyonders.isBeyonder(mob) || Spells.isBoss(mob)) continue;
                mob.setTarget(null);
                if (mob.distanceToSqr(reign.caster) > 36) mob.getNavigation().moveTo(reign.caster, 1.0);
                else {
                    mob.getNavigation().stop();
                    Spells.face(mob, reign.caster.getEyePosition());
                }
            }
        }
        BLATHERS.values().removeIf(Reign::over);
        for (Reign reign : List.copyOf(SPREADS.values())) {
            if (reign.over() || !(reign.caster.level() instanceof ServerLevel sl)) {
                SPREADS.values().remove(reign);
                continue;
            }
            for (LivingEntity one : Spells.enemiesAround(reign.caster, sl, reign.caster.position(), 64)) spread(reign.caster, sl, one, 8);
        }
    }

    /** Every half second for each player near a Blather: a step is a sound, unless they sneak or stand. */
    static void steps(ServerLevel sl) {
        if (BLATHERS.isEmpty()) {
            LAST_STEP.clear();
            return;
        }
        Set<LivingEntity> walkers = new HashSet<>();
        for (Reign reign : BLATHERS.values()) if (reign.caster.level() == sl)
            walkers.addAll(Spells.enemiesAround(reign.caster, sl, reign.caster.position(), 64));
        for (LivingEntity one : walkers) {
            Vec3 before = LAST_STEP.put(one.getUUID(), one.position());
            if (before != null && !one.isShiftKeyDown() && one.onGround() && before.distanceToSqr(one.position()) > 0.25)
                heard(sl, one.position(), one, STEP);
        }
    }

    static void forget(LivingEntity one) {
        FATHERS.remove(one.getUUID());
        BLATHERS.remove(one.getUUID());
        SPREADS.remove(one.getUUID());
        CHASES.remove(one.getUUID());
        LAST_STEP.remove(one.getUUID());
    }

    static void stops() {
        FATHERS.clear();
        BLATHERS.clear();
        SPREADS.clear();
        CHASES.clear();
        LAST_STEP.clear();
    }
}
