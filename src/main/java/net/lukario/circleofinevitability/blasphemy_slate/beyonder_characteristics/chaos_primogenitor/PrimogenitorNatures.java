package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorConception.Little;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor.PrimogenitorConception.Sample;
import net.lukario.circleofinevitability.combat.Executions;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.KeyTaps;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.Rewind;
import net.lukario.circleofinevitability.combat.ShotTurn;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.combat.WhatHit;
import net.lukario.circleofinevitability.network.CConcealPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Phase;
import net.lukario.circleofinevitability.status.Seal;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.Unbound;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Which god the little god is (PrimogenitorConception): one entry in ALL for each. An entry says what feeds it (a kind of damage, and the
 * Pathways whose attacks do), what it gives while it is carried, and what happens when it cries. To add one: a class below, a line in
 * ALL, its picture (nature_ID) and its look in PrimogenitorFxHigher. An attack of a Beyonder counts by their Pathway; one that is on
 * no list goes by its damage, and what nothing knows is for the Stars.
 */
final class PrimogenitorNatures {

    /** How far a cry reaches, unless the nature says otherwise. */
    private static final double CRY = 32;

    // Sun
    static final double SUN_NEAR = 6, NOON_REACH = 48;
    static final float SUN_BURNS = 4, NOON_BURNS = 20, NOON_HEALS = 4;
    static final int NOON_TICKS = 300;
    // Storm
    static final int LIGHTNINGS = 12;
    static final float LIGHTNING = 50;
    // Winter
    static final int CHILL = 20, FROZEN = 80;
    static final float WINTER = 40;
    // Night
    static final double NIGHT_SEEN = 8, NIGHT_FORGETS = 64;
    static final int SLEEPS = 100;
    // Grave
    static final float GRAVE_HEALS = 0.1f, GRAVE_LINE = 0.3f, GRAVE_LINE_PLAYERS = 0.15f, GRAVE_TAKES = 0.2f, GRAVE_TAKES_BOSS = 0.05f;
    // War
    static final float WAR_STRENGTH = 1.25f, WAR = 45;
    static final int WEAPON_GONE = 120;
    // Stars
    static final double STEP = 12, SKY = 12;
    static final float FALL = 40;
    private static final int SNEAKS_WITHIN = 10, FALLS_AT_MOST = 60, MOB_STEPS_EVERY = 100;
    private static final double MOB_STEPS_FROM = 6;
    // Fate
    static final float FATE_MISSES = 0.2f;
    static final int FATE_BACK = 120;
    static final double FATE_REACH = 48;
    // Mind
    static final int WEEPS = 120;

    // =========================
    // What a nature is
    // =========================

    abstract static class Nature {
        final String id, name;
        /** What it does while it is carried, for whoever has just got it. */
        final String gives;
        final int rgb;
        /** How far its cry goes. */
        final double reach;
        private final Predicate<DamageSource> feeds;
        private final Set<String> pathways;
        /** What the damage of the one who carries it, and of their children, is multiplied by. */
        float strength = 1;

        Nature(String id, String name, int rgb, double reach, String gives, Predicate<DamageSource> feeds, String... pathways) {
            this.id = id;
            this.name = name;
            this.rgb = rgb;
            this.reach = reach;
            this.gives = gives;
            this.feeds = feeds;
            this.pathways = Set.of(pathways);
        }

        /** Every tick, and every second, while it is carried. */
        void tick(Little little, ServerLevel sl) {}
        void second(Little little, ServerLevel sl) {}
        /** A blow is about to land on them. True: it does not. */
        boolean wards(Little little, DamageSource source, ServerLevel sl) { return false; }
        /** Somebody who is no friend has struck them. */
        void struck(Little little, LivingEntity by, ServerLevel sl) {}
        /** They did that much damage to somebody. */
        void dealt(Little little, LivingEntity target, float damage, ServerLevel sl) {}
        /** It is not carried any more. */
        void ends(Little little) {}
        /** The First Cry. */
        abstract void cries(Little little, ServerLevel sl);

        /** The look of what it does by itself, to that one. */
        void works(Little little, LivingEntity target, ServerLevel sl) { PrimogenitorFxHigher.natureWorks(little.owner, target, sl, id); }

        /** The cry takes everyone hostile in reach. */
        List<LivingEntity> criedAt(Little little, ServerLevel sl) {
            List<LivingEntity> all = hostile(little.owner, sl, little.owner.position(), reach);
            for (LivingEntity one : all) PrimogenitorFxHigher.cryTakes(little.owner, one, sl, id);
            return all;
        }
    }

    private static final Nature STARS = new Stars();

    /** The first whose list knows the Pathway, or else the damage, is fed. The order matters for damage only: a fireball is fire before it is a shot. */
    static final List<Nature> ALL = List.of(new Sun(), new Storm(), new Winter(), new Night(), new Grave(), new Fate(), new Mind(), new War(), STARS);

    static @Nullable Nature byId(String id) {
        for (Nature one : ALL) if (one.id.equals(id)) return one;
        return null;
    }

    /** Which nature this harm feeds. Null: it is no food (a sword, a fist, a fall, hunger, the void). */
    static @Nullable Nature foodOf(DamageSource source, LivingEntity victim) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.THORNS) || source.getEntity() == victim) return null;
        if (!(source.getEntity() instanceof LivingEntity by)) {
            Nature known = byDamage(source);
            return known != null ? known : isSpell(source) ? STARS : null;
        }
        WhatHit.Use use = WhatHit.by(source, victim);
        if (use == null || use.kind() == WhatHit.Kind.BLOW || source.is(DamageTypes.MACE_SMASH) || source.is(DamageTypes.SPEAR)) return null;
        String pathway = Beyonders.pathwayOf(by);
        for (Nature one : ALL) if (one.pathways.contains(pathway)) return one;
        Nature known = byDamage(source);
        return known != null ? known : STARS;
    }

    private static @Nullable Nature byDamage(DamageSource source) {
        for (Nature one : ALL) if (one.feeds.test(source)) return one;
        return null;
    }

    /** Harm with nobody behind it that is still somebody's work: a potion, a breath, a shot. */
    private static boolean isSpell(DamageSource source) {
        return source.is(DamageTypes.MAGIC) || source.is(DamageTypes.INDIRECT_MAGIC) || source.is(DamageTypes.DRAGON_BREATH) || source.getDirectEntity() instanceof Projectile;
    }

    // =========================
    // The nine
    // =========================

    private static final class Sun extends Nature {
        Sun() {
            super("sun", "Sun", 0xFFC34A, NOON_REACH, "you do not burn, and enemies near you do.",
                    source -> source.is(DamageTypeTags.IS_FIRE), "Sun");
        }

        @Override boolean wards(Little little, DamageSource source, ServerLevel sl) { return source.is(DamageTypeTags.IS_FIRE); }

        @Override void second(Little little, ServerLevel sl) {
            LivingEntity owner = little.owner;
            owner.clearFire();
            for (LivingEntity one : hostile(owner, sl, owner.position(), SUN_NEAR)) {
                works(little, one, sl);
                ChaosPrimogenitor.strike(owner, one, SUN_BURNS * might(owner));
            }
        }

        /** Noon, where it cried. */
        @Override void cries(Little little, ServerLevel sl) {
            LivingEntity owner = little.owner;
            Vec3 at = owner.position();
            Later.repeat(sl, 20, NOON_TICKS, tick -> {
                if (!Spells.casterStillHere(owner, sl)) return false;
                noon(owner, sl, at);
                return true;
            });
        }

        private void noon(LivingEntity owner, ServerLevel sl, Vec3 at) {
            for (LivingEntity one : Spells.livingAround(owner, sl, at, reach)) if (!Spells.isFriend(owner, one)) unveil(one);
            for (LivingEntity one : hostile(owner, sl, at, reach)) {
                if (!Spells.isEvil(one) && BodyKind.of(one) != BodyKind.UNDEAD) continue;
                PrimogenitorFxHigher.cryTakes(owner, one, sl, id);
                ChaosPrimogenitor.strike(owner, one, NOON_BURNS * might(owner));
            }
            for (LivingEntity one : PrimogenitorMadame.friendsAround(owner, sl, at, reach)) Healing.apply(owner, one, NOON_HEALS);
        }

        private static void unveil(LivingEntity one) {
            if (Exile.isExiled(one)) return;                                             // that one is not hiding, it is not here
            if (Phase.isPhased(one)) Phase.leave(one);
            if (Concealment.isHidden(one)) Concealment.reveal(one);
            Unnoticed.end(one);
            one.removeEffect(MobEffects.INVISIBILITY);
        }
    }

    private static final class Storm extends Nature {
        Storm() {
            super("storm", "Storm", 0x7FB7FF, CRY, "shots are blown aside before they reach you.",
                    source -> source.is(DamageTypeTags.IS_LIGHTNING) || source.is(DamageTypes.WIND_CHARGE), "Tyrant");
        }

        @Override void cries(Little little, ServerLevel sl) {
            LivingEntity owner = little.owner;
            List<LivingEntity> all = hostile(owner, sl, owner.position(), reach);
            all.sort(Comparator.comparingDouble(one -> one.distanceToSqr(owner)));
            for (LivingEntity one : all.subList(0, Math.min(LIGHTNINGS, all.size()))) {
                PrimogenitorFxHigher.cryTakes(owner, one, sl, id);
                ChaosPrimogenitor.strike(owner, one, LIGHTNING * might(owner));
            }
        }
    }

    private static final class Winter extends Nature {
        Winter() {
            super("winter", "Winter", 0xBFE8FF, CRY, "whoever strikes you is frozen for a second.",
                    source -> source.is(DamageTypeTags.IS_FREEZING));
        }

        @Override void struck(Little little, LivingEntity by, ServerLevel sl) {
            if (Freeze.isFrozen(by)) return;
            works(little, by, sl);
            Freeze.apply(by, Spells.holdLength(by, CHILL));
        }

        @Override void cries(Little little, ServerLevel sl) {
            for (LivingEntity one : criedAt(little, sl)) {
                ChaosPrimogenitor.strike(little.owner, one, WINTER * might(little.owner));
                if (one.isAlive()) Freeze.apply(one, Spells.holdLength(one, FROZEN));
            }
        }
    }

    private static final class Night extends Nature {
        private static final int EVERY = 10, UNSEEN = 20;

        Night() {
            super("night", "Night", 0x3B2E5A, CRY, "nobody sees you from more than 8 blocks away.",
                    source -> false, "Darkness", "Servant Of Concealment", "Moon", "Demoness", "Hanged Man");
        }

        @Override void tick(Little little, ServerLevel sl) {
            if (little.age % EVERY != 1) return;
            LivingEntity owner = little.owner;
            for (Mob mob : sl.getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(NIGHT_FORGETS), mob -> mob.getTarget() == owner && tooFar(mob, owner))) {
                mob.setTarget(null);
                mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            }
            shown(owner, sl, UNSEEN);
        }

        /** Every player sees them or does not, by how far away they stand. */
        private static void shown(LivingEntity owner, ServerLevel sl, int ticks) {
            if (Concealment.isHidden(owner)) return;                                     // nobody at all does
            for (ServerPlayer viewer : sl.players())
                if (viewer != owner) PacketHandler.sendToPlayer(new CConcealPacket(owner.getId(), tooFar(viewer, owner) ? ticks : 0), viewer);
        }

        static boolean tooFar(LivingEntity viewer, LivingEntity owner) {
            return viewer != owner && viewer.distanceToSqr(owner) > NIGHT_SEEN * NIGHT_SEEN;
        }

        @Override void ends(Little little) {
            if (little.owner.level() instanceof ServerLevel sl) shown(little.owner, sl, 0);
        }

        @Override void cries(Little little, ServerLevel sl) {
            for (LivingEntity one : criedAt(little, sl)) Slumber.put(one, Spells.holdLength(one, SLEEPS), Slumber.Kind.SLEEP);
        }
    }

    private static final class Grave extends Nature {
        Grave() {
            super("grave", "Grave", 0x8A9A7B, CRY, "a tenth of the damage you do heals you.",
                    source -> source.is(DamageTypes.WITHER) || source.is(DamageTypes.WITHER_SKULL), "Death", "Second Law", "Chained");
        }

        @Override void dealt(Little little, LivingEntity target, float damage, ServerLevel sl) {
            if (damage <= 0 || little.owner.getHealth() >= little.owner.getMaxHealth()) return;
            works(little, target, sl);
            Healing.apply(little.owner, damage * GRAVE_HEALS);
        }

        @Override void cries(Little little, ServerLevel sl) {
            for (LivingEntity one : criedAt(little, sl)) {
                float before = one.getHealth();
                judge(little.owner, one);
                PrimogenitorLife.taken(little.owner, one, before - one.getHealth());
            }
        }

        /** Little health left: it dies. Else a fifth of it is gone, and that alone kills nobody. */
        private static void judge(LivingEntity owner, LivingEntity one) {
            if (Executions.isBoss(one)) Executions.stroke(owner, one, one.getMaxHealth() * GRAVE_TAKES_BOSS, GRAVE_TAKES_BOSS);
            else if (Executions.finish(owner, one, one instanceof Player ? GRAVE_LINE_PLAYERS : GRAVE_LINE, 0) == Executions.Outcome.SPARED)
                Executions.stroke(owner, one, Math.min(one.getMaxHealth() * GRAVE_TAKES, one.getHealth() - 1), 0);
        }
    }

    private static final class War extends Nature {
        War() {
            super("war", "War", 0xD0402B, CRY, "you and your children do a quarter more damage.",
                    source -> source.is(DamageTypeTags.IS_PROJECTILE) || source.is(DamageTypeTags.IS_EXPLOSION), "Red Priest", "Twilight Giant", "Paragon");
            strength = WAR_STRENGTH;
        }

        @Override void cries(Little little, ServerLevel sl) {
            for (LivingEntity one : criedAt(little, sl)) {
                ChaosPrimogenitor.strike(little.owner, one, WAR * might(little.owner));
                if (one.isAlive()) takeWeapon(one);
            }
        }
    }

    private static final class Stars extends Nature {
        Stars() {
            super("stars", "Stars", 0xB9A6FF, CRY, "sneak twice, quickly, to step 12 blocks to where you look.",
                    source -> false, "Door", "Planeswalker", "Condenser", "Sublunary Eye");
        }

        @Override void tick(Little little, ServerLevel sl) {
            if (little.owner instanceof ServerPlayer player) {
                boolean sneaks = player.isShiftKeyDown();
                if (sneaks && !little.sneaked) KeyTaps.tap(player, "chaos_primogenitor_stars", SNEAKS_WITHIN, () -> {}, () -> step(little, sl));
                little.sneaked = sneaks;
            } else if (little.age % MOB_STEPS_EVERY == 0 && little.owner instanceof Mob mob && mob.getTarget() instanceof LivingEntity target && mob.distanceTo(target) > MOB_STEPS_FROM) {
                Spells.faceNow(mob, target.getEyePosition());
                step(little, sl);
            }
        }

        private void step(Little little, ServerLevel sl) {
            Vec3 there = Spells.blinkSpot(little.owner, sl, STEP);
            if (there != null && Teleport.of(little.owner).fallGuard(40).go(sl, there)) works(little, little.owner, sl);
        }

        @Override void cries(Little little, ServerLevel sl) {
            for (LivingEntity one : criedAt(little, sl)) fallsFromTheSky(little.owner, one, sl);
        }

        /** A door opens under it, and it comes out as high above as there is room. What cannot be moved is struck by the sky instead. */
        private static void fallsFromTheSky(LivingEntity owner, LivingEntity one, ServerLevel sl) {
            Vec3 feet = one.position();
            double up = 0;
            while (up < SKY && Teleport.fits(one, sl, feet.add(0, up + 1, 0))) up++;
            if (up > 0 && !Spells.cannotBeMoved(one)) Teleport.of(one).fallGuard(FALLS_AT_MOST + 20).go(sl, feet.add(0, up, 0));
            Later.repeat(sl, 2, FALLS_AT_MOST, tick -> one.isAlive() && one.level() == sl && (tick < 10 || !one.onGround() && !one.isInWater()), () -> {
                if (one.isAlive() && one.level() == sl) ChaosPrimogenitor.strike(owner, one, FALL * might(owner));
            });
        }
    }

    private static final class Fate extends Nature {
        Fate() {
            super("fate", "Fate", 0xE8D9A0, FATE_REACH, "one blow in five misses you.",
                    source -> false, "Wheel Of Fortune", "Eternal Edict", "Eternal Aeon", "Error");
        }

        @Override boolean wards(Little little, DamageSource source, ServerLevel sl) {
            if (!(source.getEntity() instanceof LivingEntity by) || by == little.owner || Spells.isPiercing(little.owner)
                    || little.owner.getRandom().nextFloat() >= FATE_MISSES) return false;
            works(little, by, sl);
            return true;
        }

        /** It remembers where and how everybody on their side is. */
        @Override void second(Little little, ServerLevel sl) {
            long now = sl.getGameTime();
            for (LivingEntity one : PrimogenitorMadame.friendsAround(little.owner, sl, little.owner.position(), reach)) {
                Deque<Sample> its = little.past.computeIfAbsent(one.getUUID(), id -> new ArrayDeque<>());
                its.addLast(new Sample(now, one, sl, one.position(), Rewind.now(one)));
            }
            for (Deque<Sample> its : little.past.values()) while (its.size() > 1 && now - its.peekFirst().time() > FATE_BACK + 20) its.removeFirst();
            little.past.values().removeIf(its -> now - its.peekLast().time() > FATE_BACK + 20);
        }

        /** They are where and how they were 6 seconds ago, or when it began to remember them. Those who died since stand there too. */
        @Override void cries(Little little, ServerLevel sl) {
            LivingEntity owner = little.owner;
            for (PrimogenitorDead.Friend dead : PrimogenitorDead.near(owner, sl, owner.position(), reach, FATE_BACK)) {
                LivingEntity back = PrimogenitorDead.stand(dead, owner, 1);
                if (back != null) turnBack(owner, back, sampleOf(little, dead.id()), sl);
            }
            for (UUID id : List.copyOf(little.past.keySet())) {
                Sample then = sampleOf(little, id);
                if (then != null && then.who().isAlive() && !then.who().isRemoved() && !OneWay.stops(then.who(), owner)) turnBack(owner, then.who(), then, sl);
            }
        }

        private static @Nullable Sample sampleOf(Little little, UUID id) {
            Deque<Sample> its = little.past.get(id);
            if (its == null) return null;
            Sample best = its.peekFirst();
            long wanted = little.owner.level().getGameTime() - FATE_BACK;
            for (Sample one : its) if (one.time() <= wanted) best = one;
            return best;
        }

        private void turnBack(LivingEntity owner, LivingEntity one, @Nullable Sample then, ServerLevel sl) {
            if (then != null) {
                if (one.level() == then.level()) Teleport.of(one).ignoringTeleportRoots().fallGuard(40).go(then.level(), then.at());
                Rewind.put(one, then.how());
            }
            PrimogenitorFxHigher.cryTakes(owner, one, sl, id);
        }
    }

    private static final class Mind extends Nature {
        Mind() {
            super("mind", "Mind", 0xF2F2F2, CRY, "nothing can hold, silence or frighten you.",
                    source -> source.is(DamageTypes.SONIC_BOOM), "Visionary", "Everlasting", "Fool", "Miracle Invoker", "Abyss");
        }

        /** What is an immunity stands in setUp. The rest does not last a moment. */
        @Override void tick(Little little, ServerLevel sl) {
            LivingEntity owner = little.owner;
            if (little.age == 1) Unbound.free(owner, 1, true);
            if (Silence.isSilenced(owner)) Silence.lift(owner);
            if (AbilityLock.isLocked(owner)) AbilityLock.lift(owner);
            if (Seal.isSealed(owner)) Seal.lift(owner);
            if (little.age % 5 == 0) Unbound.breakControl(owner);
        }

        @Override void cries(Little little, ServerLevel sl) {
            for (LivingEntity one : criedAt(little, sl)) {
                int ticks = Spells.holdLength(one, WEEPS);
                Slumber.put(one, ticks, Slumber.Kind.LIMP);
                if (one instanceof Mob mob) mob.setTarget(null);
            }
        }
    }

    // =========================
    // Shared
    // =========================

    private static float might(LivingEntity caster) { return ChaosPrimogenitor.might(caster, ChaosPrimogenitor.MOTHER); }

    /** Monsters, players who are no friends, and whatever hunts them or somebody on their side. Not every cow around. */
    static List<LivingEntity> hostile(LivingEntity caster, ServerLevel sl, Vec3 at, double radius) {
        List<LivingEntity> all = Spells.enemiesAround(caster, sl, at, radius);
        if (caster instanceof Player player) all.removeIf(one -> !Spells.isFoe(player, one) && !huntsOneOf(player, one));
        return all;
    }

    private static boolean huntsOneOf(Player player, LivingEntity one) {
        return one instanceof Mob mob && mob.getTarget() != null && Spells.isFriend(player, mob.getTarget());
    }

    /** A weapon that is not in its hand for a while. */
    private record Taken(Mob from, ItemStack weapon, long until) {}

    private static final Map<UUID, Taken> TAKEN = new HashMap<>();

    /** Its weapon is gone for 6 seconds. A player's stays where it is and does nothing, so that nothing is ever lost. */
    private static void takeWeapon(LivingEntity one) {
        if (!(one instanceof Mob mob)) {
            Root.apply(one, WEAPON_GONE, RootRestriction.ATTACK, RootRestriction.USE_ITEMS);
            return;
        }
        if (mob.getMainHandItem().isEmpty() || TAKEN.containsKey(mob.getUUID())) return;
        TAKEN.put(mob.getUUID(), new Taken(mob, mob.getMainHandItem(), mob.level().getGameTime() + WEAPON_GONE));
        mob.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void giveBack(Taken taken) {
        Mob mob = taken.from;
        TAKEN.remove(mob.getUUID());
        if (mob.getMainHandItem().isEmpty()) mob.setItemInHand(InteractionHand.MAIN_HAND, taken.weapon);
        else if (mob.level() instanceof ServerLevel sl) mob.spawnAtLocation(sl, taken.weapon);
    }

    static void tick() {
        if (TAKEN.isEmpty()) return;
        for (Taken taken : List.copyOf(TAKEN.values()))
            if (taken.from.isRemoved() || taken.from.level().getGameTime() >= taken.until) giveBack(taken);
    }

    /** Before it drops what it carries. */
    static void died(LivingEntity one) {
        Taken taken = TAKEN.get(one.getUUID());
        if (taken != null) giveBack(taken);
    }

    static void stops() {
        for (Taken taken : List.copyOf(TAKEN.values())) giveBack(taken);
    }

    static void setUp() {
        Predicate<LivingEntity> steady = one -> PrimogenitorConception.has(one, "mind");
        Fear.addImmunity(steady);
        Slumber.addImmunity(steady);
        Freeze.addImmunity(steady);
        AbilityLock.addImmunity(steady);
        Root.addImmunity((one, what) -> steady.test(one));
        Spells.addUnchoosableCheck((chooser, target) -> chooser != null && PrimogenitorConception.has(target, "night") && Night.tooFar(chooser, target));
    }

    // =========================
    // Moments no PrimogenitorPart hears of
    // =========================

    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class Events {
        private Events() {}

        /** Storm: the shot goes by. */
        @SubscribeEvent
        public static void onPrimogenitorStormShot(ProjectileImpactEvent event) {
            Projectile shot = event.getProjectile();
            if (shot.level().isClientSide() || !(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity one)
                    || !PrimogenitorConception.has(one, "storm")) return;
            Entity by = shot.getOwner();
            if (by == one || by instanceof LivingEntity friend && Spells.isFriend(one, friend)) return;
            if (!ShotTurn.turnedFrom(shot, one)) {
                if (!ShotTurn.send(shot, one, ShotTurn.randomAway(one, shot, one.getRandom()))) return;
                PrimogenitorFxHigher.natureWorks(one, one, (ServerLevel) one.level(), "storm");
            }
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
        }

        /** Night: a mob that is too far away finds nobody there. */
        @SubscribeEvent
        public static boolean onPrimogenitorNightTarget(LivingChangeTargetEvent event) {
            LivingEntity target = event.getNewTarget();
            return target != null && !target.level().isClientSide() && PrimogenitorConception.has(target, "night") && Night.tooFar(event.getEntity(), target);
        }
    }

    private PrimogenitorNatures() {}
}
