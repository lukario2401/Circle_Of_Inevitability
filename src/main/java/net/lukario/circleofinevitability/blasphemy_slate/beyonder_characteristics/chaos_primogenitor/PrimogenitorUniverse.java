package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Chaos Primogenitor, key 7: The Next Universe. A seed of light grows over its caster's head for 40 seconds, and everybody near sees it.
 *
 *   It is fed        by whatever dies within 64 blocks, by the children they send and by the Life they have left: they sneak for a second,
 *                    and as long as they do their nearest child (not one of the Cradle) and 20 Life go into it every second
 *   It can be broken it is a target of its own with 300 health. Put out, its caster loses half their health and nothing is born
 *   It is born       after 40 seconds or when it is cast again: the enemies in reach burn, a boss half as much, and they and their friends
 *                    are newborn: whole, with nothing foul on them, and for 10 seconds nothing of theirs can die
 *
 * Any creature can carry one (begin, born). Its dying() has to stand before every other answer to a killing blow (ChaosPrimogenitor.PARTS).
 */
final class PrimogenitorUniverse implements PrimogenitorPart {

    static final int GROWS_TICKS = 800;
    static final double REACH = 64;
    static final float HEALTH = 300;
    /** Broken: this share of the caster's health is gone. */
    static final float BROKEN_LOSES = 0.5f;

    /** Something that died feeds it with its max health, up to so much. A child that is sent counts twice. */
    static final int DEATH_FEEDS_MOST = 200, CHILD_COUNTS = 2;
    /** Sneaking: after so many ticks, and then every second, a child and so much Life. */
    static final int SENDS_AFTER = 20, LIFE_A_SECOND = 20;

    static final float DAMAGE = 100, DAMAGE_MOST = 350, BOSS_SHARE = 0.5f;
    static final int FED_FOR_ONE = 4;
    static final int NEWBORN_TICKS = 200;

    /** The hidden body: a pig, because a monster would vanish in a peaceful world. */
    private static final float SIZE = 1.7f;
    private static final double OVER_HEAD = 0.9;
    private static final int AIMED_AT = 60;
    private static final String GROUP = "chaos_primogenitor_universe", COUNTER = "chaos_primogenitor_universe", CLOCK = "chaos_primogenitor_universe_grows", LAW = "chaos_primogenitor_newborn";

    /** One that grows. Its body is a hidden creature that only stands there to be struck. */
    static final class Growing {
        final LivingEntity caster;
        final ServerLevel level;
        final Mob body;
        int age, fed, sneaks;

        Growing(LivingEntity caster, ServerLevel level, Mob body) {
            this.caster = caster;
            this.level = level;
            this.body = body;
        }

        void feed(int much, Vec3 from) {
            if (much <= 0) return;
            fed += much;
            PrimogenitorFxHighest.universeEats(caster, level, from);
            count();
        }

        void count() {
            if (caster instanceof Player player) HudCounter.show(player, COUNTER, PrimogenitorFx.SMALL + "universe", "Universe", fed, 0, 0xD9EE7A);
        }
    }

    private static final Map<UUID, Growing> GROWING = new HashMap<>();

    /** The one law of a new world: until then nothing of theirs can die. */
    private record Newborn(LivingEntity caster, ServerLevel level, long until) {}
    private static final Map<UUID, Newborn> NEWBORN = new HashMap<>();

    // =========================
    // Casting
    // =========================

    static AbilityWheel.Result theNextUniverse(ServerPlayer player, ServerLevel sl) {
        if (isUp(player)) {
            born(GROWING.get(player.getUUID()));
            return AbilityWheel.Result.FREE;
        }
        if (!begin(player, sl)) return ChaosPrimogenitor.refuse(player, "There is no room for a universe here.");
        Spells.tell(player, Component.literal("Whatever dies near you feeds it. Hold sneak to send it your children and your Life. Cast again and it is born."));
        return AbilityWheel.Result.DONE;
    }

    /** One grows over their head now. */
    static boolean isUp(LivingEntity one) { return GROWING.containsKey(one.getUUID()); }

    /** How much it was fed, 0 with none. */
    static int fed(LivingEntity one) { return isUp(one) ? GROWING.get(one.getUUID()).fed : 0; }

    /** What enemies strike to put it out, or null. */
    static @Nullable Mob bodyOf(LivingEntity one) { return isUp(one) ? GROWING.get(one.getUUID()).body : null; }

    /** It begins to grow over anybody's head. False: there is one already, or it cannot stand there. */
    static boolean begin(LivingEntity caster, ServerLevel sl) {
        if (isUp(caster)) return false;
        Mob body = Construct.of(EntityTypes.PIG).health(HEALTH).damage(0).scale(SIZE).steady().lasts(GROWS_TICKS + 100).limit(GROUP, 1).build(caster, sl, over(caster), 0);
        if (body == null) return false;
        body.setNoAi(true);
        body.setNoGravity(true);
        body.noPhysics = true;
        Growing one = new Growing(caster, sl, body);
        GROWING.put(caster.getUUID(), one);
        one.count();
        PrimogenitorFxHighest.universe(caster, sl, 0, 1, 0);
        if (caster instanceof Player player) HudTimer.show(player, CLOCK, "Next Universe", GROWS_TICKS, 0xD9EE7A);
        return true;
    }

    /** For a mob that will not wait: it is born now. */
    static void bornNow(LivingEntity caster) {
        if (isUp(caster)) born(GROWING.get(caster.getUUID()));
    }

    private static Vec3 over(LivingEntity caster) {
        return caster.position().add(0, caster.getBbHeight() + OVER_HEAD, 0);
    }

    // =========================
    // It grows
    // =========================

    @Override public void serverTick(long time) {
        if (!GROWING.isEmpty()) for (Growing one : List.copyOf(GROWING.values())) grow(one);
        if (!NEWBORN.isEmpty()) NEWBORN.values().removeIf(law -> law.caster.isRemoved() && !(law.caster instanceof Player) || law.level.getGameTime() >= law.until);
    }

    private static void grow(Growing one) {
        LivingEntity caster = one.caster;
        if (!caster.isAlive() || caster.isRemoved() || caster.level() != one.level) {
            PrimogenitorFxHighest.universeDies(caster, one.level);
            end(one);
            return;
        }
        if (!one.body.isAlive() || one.body.isRemoved()) {
            broken(one);
            return;
        }
        float radius = PrimogenitorFxUniverse.radius((float) one.age / GROWS_TICKS, one.fed);
        if (one.age % 20 == 0) resize(one.body, radius);
        Vec3 heart = caster.position().add(0, PrimogenitorFxUniverse.high(caster, radius) - one.body.getBbHeight() / 2, 0);
        one.body.setPos(heart.x, heart.y, heart.z);
        one.body.setDeltaMovement(Vec3.ZERO);
        one.sneaks = caster.isShiftKeyDown() ? one.sneaks + 1 : 0;
        if (one.sneaks >= SENDS_AFTER && one.sneaks % 20 == 0) send(one);
        if (++one.age >= GROWS_TICKS) {
            born(one);
            return;
        }
        if (one.age % 20 != 0) return;
        PrimogenitorFxHighest.universe(caster, one.level, (float) one.age / GROWS_TICKS, one.body.getHealth() / one.body.getMaxHealth(), one.fed);
        drawFire(one);
    }

    /** What can be struck is as large as what one sees (a pig is 0.9 wide and high). */
    private static void resize(Mob body, float radius) {
        net.minecraft.world.entity.ai.attributes.AttributeInstance scale = body.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
        if (scale != null) scale.setBaseValue(2 * radius);
        body.refreshDimensions();
    }

    /** Whoever shoots at its caster shoots at it in every second round: it is hard to miss. */
    private static void drawFire(Growing one) {
        if (one.age % (AIMED_AT * 2) != 0) return;
        for (Mob mob : one.level.getEntitiesOfClass(Mob.class, one.caster.getBoundingBox().inflate(32), mob -> mob instanceof RangedAttackMob && mob.getTarget() == one.caster))
            Taunt.apply(mob, one.body, AIMED_AT);
    }

    /** Their nearest child in reach goes into it, and Life. */
    static void send(Growing one) {
        PrimogenitorChildren.family(one.caster).stream()
                .filter(child -> !child.isKept() && child.body() != null && child.body().isAlive() && inReach(one, child.body()))
                .min(Comparator.comparingDouble(child -> child.body().distanceToSqr(one.caster)))
                .ifPresent(child -> {
                    Mob body = child.body();
                    Vec3 from = body.getBoundingBox().getCenter();
                    int worth = worth(body) * CHILD_COUNTS;
                    Offspring.letGo(child);
                    if (!body.isRemoved()) body.discard();
                    one.feed(worth, from);
                });
        int life = Math.min(LIFE_A_SECOND, PrimogenitorLife.amount(one.caster));
        if (life > 0 && PrimogenitorLife.feed(one.caster, life)) one.feed(life, one.caster.position());
    }

    static @Nullable Growing of(LivingEntity caster) { return GROWING.get(caster.getUUID()); }

    private static boolean inReach(Growing one, LivingEntity other) {
        return other.level() == one.level && other.distanceToSqr(one.caster) <= REACH * REACH;
    }

    private static int worth(LivingEntity one) {
        return Math.round(Math.min(DEATH_FEEDS_MOST, one.getMaxHealth()));
    }

    // =========================
    // It ends
    // =========================

    private static void end(Growing one) {
        GROWING.remove(one.caster.getUUID(), one);
        Construct.end(one.body);
        if (!one.body.isRemoved()) one.body.discard();
        if (!(one.caster instanceof Player player)) return;
        HudCounter.hide(player, COUNTER);
        HudTimer.hide(player, CLOCK);
    }

    private static void broken(Growing one) {
        end(one);
        PrimogenitorFxHighest.universeDies(one.caster, one.level);
        one.caster.setHealth(Math.max(1, one.caster.getHealth() * (1 - BROKEN_LOSES)));
        Spells.tell(one.caster, Component.literal("They have put it out. Nothing is born."));
    }

    /** What it does to an enemy that is no boss, by how much it was fed. */
    static float damage(int fed) {
        return Math.min(DAMAGE_MOST, DAMAGE + (float) (fed / FED_FOR_ONE));
    }

    private static void born(Growing one) {
        LivingEntity caster = one.caster;
        ServerLevel sl = one.level;
        end(one);
        NEWBORN.put(caster.getUUID(), new Newborn(caster, sl, sl.getGameTime() + NEWBORN_TICKS));
        PrimogenitorFxHighest.universeBorn(caster, sl, REACH);
        List<LivingEntity> friends = new ArrayList<>(Spells.alliesAround(caster, sl, caster.position(), REACH));
        friends.add(caster);
        for (LivingEntity friend : friends) newborn(friend, caster, sl);
        float damage = damage(one.fed) * ChaosPrimogenitor.might(caster, ChaosPrimogenitor.PRIMOGENITOR);
        for (LivingEntity enemy : Spells.enemiesAround(caster, sl, caster.position(), REACH))
            if (isHostile(caster, enemy)) ChaosPrimogenitor.strike(caster, enemy, damage * (Spells.isBoss(enemy) ? BOSS_SHARE : 1));
    }

    /** Not the cows and the villagers of the whole valley: monsters, other players, and whoever fights them or theirs. */
    private static boolean isHostile(LivingEntity caster, LivingEntity one) {
        if (!(caster instanceof Player player) || Spells.isFoe(player, one)) return true;
        return one instanceof Mob mob && mob.getTarget() != null && Spells.isFriend(caster, mob.getTarget());
    }

    private static void newborn(LivingEntity one, LivingEntity caster, ServerLevel sl) {
        PrimogenitorCurses.shed(one, caster, sl);
        Spells.cleanse(one);
        Healing.apply(caster, one, one.getMaxHealth());
        if (one.getHealth() < one.getMaxHealth()) one.setHealth(one.getMaxHealth());          // no wound of the old world counts
        Spells.giveSpirituality(one, Spells.maxSpiritualityOf(one));
        PrimogenitorFxHighest.newborn(one, sl, NEWBORN_TICKS);
        if (one instanceof Player player) HudTimer.show(player, LAW, "Nothing can die", NEWBORN_TICKS, 0xD9EE7A);
    }

    // =========================
    // Events
    // =========================

    /** Only enemies can strike it, and nothing else in the world does. */
    @Override public boolean attacked(LivingAttackEvent event) {
        if (GROWING.isEmpty()) return false;
        for (Growing one : GROWING.values()) if (one.body == event.getEntity()) return !canStrike(one, event.getSource());
        return false;
    }

    private static boolean canStrike(Growing one, DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.getEntity() instanceof LivingEntity by && by != one.body && !Spells.isFriend(one.caster, by);
    }

    @Override public void damaged(LivingDamageEvent event) {
        if (GROWING.isEmpty()) return;
        for (Growing one : GROWING.values()) if (one.body == event.getEntity()) PrimogenitorFxHighest.universeHurt(one.caster, one.level);
    }

    /** While the new world is young nothing of theirs dies: it stays at half a heart. */
    @Override public boolean dying(LivingDeathEvent event) {
        if (NEWBORN.isEmpty()) return false;
        LivingEntity one = event.getEntity();
        for (Newborn law : NEWBORN.values()) {
            if (law.level != one.level() || law.level.getGameTime() >= law.until || !Spells.isFriend(law.caster, one)) continue;
            if (!DeathSaves.check(one, event.getSource()).ok()) return false;
            one.setHealth(1);
            return true;
        }
        return false;
    }

    @Override public void died(LivingDeathEvent event) {
        if (GROWING.isEmpty()) return;
        LivingEntity dead = event.getEntity();
        for (Growing one : GROWING.values())
            if (dead != one.body && dead != one.caster && inReach(one, dead)) one.feed(worth(dead), dead.getBoundingBox().getCenter());
    }

    @Override public void clearState(Player player) {
        Growing one = GROWING.get(player.getUUID());
        if (one != null) end(one);
        NEWBORN.remove(player.getUUID());
        HudTimer.hide(player, LAW);
    }

    @Override public void leaves(ServerPlayer player) {
        clearState(player);
    }

    @Override public void stops() {
        List.copyOf(GROWING.values()).forEach(PrimogenitorUniverse::end);
        NEWBORN.clear();
    }
}
