package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Keys 1 to 4 of the Chaos Primogenitor Pathway as a Beyonder mob casts them (MobKit), and how one of Sequence 9 to 6 fights. MobAbilities
 * calls register() once; from Sequence 5 on: PrimogenitorHigherMobs.
 *
 * What they teach:
 *   9 and 8   it glares, strikes the frightened, hides behind hedges and heals its friends with bottles. A bottle breaks when it is hit in time
 *   7         it stands in a circle among captive animals and casts from there. Free the captives, or drag it out
 *   6         it sows into you and your pets, then keeps away and waits. Milk, fire, or kill it before twenty seconds are over
 *   all       strike a child of theirs, and the parent comes for you and forgets everything else
 */
@EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = EventBusSubscriber.Bus.FORGE)
public final class PrimogenitorMobs {

    private static final String P = ChaosPrimogenitor.PATHWAY;

    // Bottles
    /** From the moment it uncorks one until it is drunk or thrown (ticks): time to hit it. */
    static final int UNCORKS = 30;
    /** A blow for at least this much breaks it. */
    static final float BREAKS_AT = 1;
    static final double BOTTLE_REACH = 16;
    private static final String POURING = "chaos_primogenitor_pouring";

    // The hedge
    private static final double HEDGE_BEFORE = 3, HEDGE_FROM = 5;

    // The circle
    static final double IN_CIRCLE = 1.8, COMES_BACK = 24;
    /** Animals it fetches into it, from this far. With none around it has brought this many of its own, once. */
    static final int LIVESTOCK = 3, BROUGHT = 2;
    static final double FETCHES = 16;
    private static final double AMONG_THEM = 1.3;
    private static final int GETS_READY = 100, STAYS = 1200, HOLDS = 10;
    private static final List<EntityType<? extends Animal>> FARM = List.of(EntityTypes.SHEEP, EntityTypes.PIG, EntityTypes.COW, EntityTypes.CHICKEN);
    private static final String STANDS = "chaos_primogenitor_stands_there";
    private static final String HAS_BROUGHT = "chaos_primogenitor_brought";

    // Sowing
    static final double SOWS_FROM = 24, PETS_REACH = 16;
    private static final int SEED_FLIES = 12;
    static final double KEEPS_AWAY = 12;
    private static final double RUNS = 1.2;

    // A child was struck
    static final int WRATH = 300;
    private static final double WRATH_REACH = 48;

    private static final int LOOKS_EVERY = 5;

    /** A bottle in its hands. */
    private record Poured(String bottle, LivingEntity goesTo) {}

    /** Where its circle is. */
    private record Home(Vec3 at, long since) {}

    /** Whom it goes for, and until when it thinks of nothing else. */
    private record Wrath(LivingEntity at, long until) {}

    private static final Map<UUID, Poured> POURS = PlayerMap.clearedOn(PlayerMap.Clear.DEATH);
    private static final Map<UUID, Home> HOMES = PlayerMap.clearedOn(PlayerMap.Clear.DEATH);
    private static final Map<UUID, Wrath> ANGRY = PlayerMap.clearedOn(PlayerMap.Clear.DEATH);

    private PrimogenitorMobs() {}

    /** Once, from MobAbilities. */
    public static void register() {
        villain();
        gardener();
        spellmaster();
        sower();
        PrimogenitorChildren.addHurtListener((child, parent, by, sl) -> {
            if (parent instanceof Mob mob) childStruck(mob, by);
        });
    }

    // =========================
    // 1: Villain
    // =========================

    private static void villain() {
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Intimidate", 9, 200, PrimogenitorVillain.INTIMIDATE_RANGE).entry("intimidate").weight(14).sight()
                .when((mob, target, sl) -> !PrimogenitorVillain.isCowed(target, mob))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return PrimogenitorVillain.frighten(mob, sl);
                }));
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, "Merciless", 9, 100, PrimogenitorVillain.ARM + PrimogenitorVillain.LUNGE).entry("merciless").weight(18).sight()
                .when((mob, target, sl) -> PrimogenitorVillain.isCowed(target, mob) || mob.distanceTo(target) <= PrimogenitorVillain.ARM)
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return PrimogenitorVillain.strikeAt(mob, target, sl);
                }));
    }

    // =========================
    // 2: Gardener
    // =========================

    private static void gardener() {
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Prune", 8, 200, 5).entry("prune").weight(12).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return PrimogenitorGardener.pruneOne(mob, target, sl);
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.SNEAK, "Mow", 8, 240, 4.5).entry("mow").weight(12).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return PrimogenitorGardener.swing(mob, sl);
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Hedge", 8, 500, 20).entry("hedge").weight(10).sight()
                .when((mob, target, sl) -> mob.distanceTo(target) >= HEDGE_FROM && mob.onGround() && !isAngry(mob))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Vec3 way = target.position().subtract(mob.position()).multiply(1, 0, 1).normalize();
                    Vec3 at = Spells.groundNear(mob, sl, mob.position().add(way.scale(HEDGE_BEFORE)), 2);
                    return at != null && PrimogenitorGardener.raiseHedge(mob, at, Spells.yawOf(way), sl);
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.SNEAK, "Concoct", 8, 300, 32).entry("concoct").weight(18)
                .when((mob, target, sl) -> !POURS.containsKey(mob.getUUID()) && bottleFor(mob, target, sl) != null)
                .cast((mob, target, sl) -> {
                    Poured pour = bottleFor(mob, target, sl);
                    return pour != null && uncorks(mob, target, pour, sl);
                }));
    }

    @FunctionalInterface
    private interface Needs {
        /** Who should have it now, or null. */
        @Nullable LivingEntity who(Mob mob, LivingEntity target, ServerLevel sl);
    }

    /** A bottle it knows, from which Sequence, and when it reaches for it. */
    private record Bottle(String id, int sequence, Needs needs) {}

    /** The first that somebody needs. */
    private static final List<Bottle> BOTTLES = List.of(
            new Bottle("nest_tonic", ChaosPrimogenitor.SOWER, (mob, target, sl) -> MobSpells.hurt(mob, 0.4f) ? mob : null),
            new Bottle("healing_agent", ChaosPrimogenitor.GARDENER, (mob, target, sl) -> MobSpells.hurtFriend(mob, sl, BOTTLE_REACH, 0.7f)),
            new Bottle("berserk_agent", ChaosPrimogenitor.GARDENER, (mob, target, sl) -> Herbs.isBerserk(mob) || !PrimogenitorVillain.isCowed(target, mob) ? null : mob));

    private static @Nullable Poured bottleFor(Mob mob, LivingEntity target, ServerLevel sl) {
        for (Bottle bottle : BOTTLES) {
            if (!MobSpells.hasSequence(mob, bottle.sequence)) continue;
            LivingEntity who = bottle.needs.who(mob, target, sl);
            if (who != null) return new Poured(bottle.id, who);
        }
        return null;
    }

    /** It stands there with an open bottle for a second and a half. Hit it now, and the bottle breaks in its hands. */
    static boolean uncorks(Mob mob, @Nullable LivingEntity target, String bottle, LivingEntity goesTo, ServerLevel sl) {
        return uncorks(mob, target, new Poured(bottle, goesTo), sl);
    }

    private static boolean uncorks(Mob mob, @Nullable LivingEntity target, Poured pour, ServerLevel sl) {
        if (POURS.putIfAbsent(mob.getUUID(), pour) != null) return false;
        PrimogenitorFx.concoct(mob, sl, pour.bottle);
        Root.applyOwned(mob, POURING, UNCORKS, Set.of(RootRestriction.MOVE, RootRestriction.JUMP));
        if (target != null) Spells.tell(target, Component.literal("It uncorks a bottle. Hit it now, and the bottle breaks."));
        Later.run(sl, UNCORKS, () -> {
            if (!POURS.remove(mob.getUUID(), pour) || !MobSpells.casterStillHere(mob, sl)) return;
            LivingEntity who = pour.goesTo;
            if (who == mob || !who.isAlive() || who.level() != sl) Herbs.drink(mob, pour.bottle, sl);
            else Herbs.breaks(mob, who.position(), pour.bottle, sl);
        });
        return true;
    }

    static boolean isPouring(LivingEntity mob) {
        return POURS.containsKey(mob.getUUID());
    }

    /** What it comes to after armour, so a tap does nothing. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPrimogenitorMobHit(LivingDamageEvent event) {
        if (POURS.isEmpty() || event.getAmount() < BREAKS_AT || !(event.getEntity().level() instanceof ServerLevel sl)) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity by) || by == event.getEntity()) return;
        Poured pour = POURS.remove(event.getEntity().getUUID());
        if (pour == null) return;
        Root.removeOwned(event.getEntity(), POURING);
        PrimogenitorFx.bottleBreaks(sl, event.getEntity().getBoundingBox().getCenter(), pour.bottle, 1);
        Spells.tell(by, Component.literal("The bottle breaks in its hands."));
    }

    // =========================
    // 3: Heretic Spellmaster
    // =========================

    private static void spellmaster() {
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Magic Circle", 7, 1200, 32).entry("magic_circle").weight(30)
                .when((mob, target, sl) -> mob.onGround() && !HOMES.containsKey(mob.getUUID()) && !isAngry(mob) && Beyonders.sequenceOf(mob) >= ChaosPrimogenitor.SOWER)       // the stronger ones do not wait in one
                .cast((mob, target, sl) -> settles(mob, sl)));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.SNEAK, "Undying Lands", 7, 900, 24).entry("undying_lands").weight(20)
                .when((mob, target, sl) -> isHome(mob) && PrimogenitorLands.captives(mob) > 0 && !PrimogenitorLands.onGround(mob))
                .cast((mob, target, sl) -> {
                    if (!PrimogenitorLands.wake(mob, sl)) return false;
                    Spells.tell(target, Component.literal("Its captives feed the ground. Free them, or drag it out of its circle."));
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Evil Word", 7, 300, 14).entry("evil_word").weight(12)
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return PrimogenitorCurses.speak(mob, sl);
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.SNEAK, "Black Flame", 7, 260, 20).entry("black_flame").weight(12).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return PrimogenitorCurses.throwFlame(mob, target, sl);
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Blood Spirit", 7, 400, 20).entry("blood_spirit").weight(16).sight()
                .when((mob, target, sl) -> PrimogenitorBlood.isOpen(target))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return PrimogenitorBlood.raiseBlood(mob, target, sl);
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.SNEAK, "Life Burning", 7, 360, 20).entry("life_burning").weight(16).sight()
                .when((mob, target, sl) -> PrimogenitorBlood.isOpen(target))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    return PrimogenitorBlood.light(mob, target, sl);
                }));
    }

    /** It draws a circle where it stands, fetches the animals around into it, and does not leave them. */
    static boolean settles(Mob mob, ServerLevel sl) {
        Vec3 at = mob.position();
        if (!PrimogenitorLands.drawCircle(mob, at, sl)) return false;
        HOMES.put(mob.getUUID(), new Home(at, sl.getGameTime()));
        List<Animal> herd = new ArrayList<>(sl.getEntitiesOfClass(Animal.class, mob.getBoundingBox().inflate(FETCHES),
                one -> one.isAlive() && one != mob && one != mob.getTarget() && !one.isPassenger() && !Beyonders.isBeyonder(one) && BodyKind.isLiving(one)));
        herd.sort(Comparator.comparingDouble(mob::distanceToSqr));
        if (herd.isEmpty()) herd = brings(mob, sl, at);
        for (int i = 0; i < Math.min(LIVESTOCK, herd.size()); i++) {
            Vec3 spot = Teleport.standNear(herd.get(i), sl, Spells.spotAround(at, i * 360f / LIVESTOCK, AMONG_THEM), 1);
            if (spot != null) Teleport.of(herd.get(i)).go(sl, spot);
        }
        return true;
    }

    /** No animal around: it has come with a few of its own. Once, and a child of somebody's never does. */
    private static List<Animal> brings(Mob mob, ServerLevel sl, Vec3 at) {
        if (mob.getPersistentData().getBooleanOr(HAS_BROUGHT, false) || Marionette.isMarionette(mob) || PrimogenitorChildren.isChild(mob)) return List.of();
        mob.getPersistentData().putBoolean(HAS_BROUGHT, true);
        List<Animal> own = new ArrayList<>();
        for (int i = 0; i < BROUGHT; i++) {
            Animal one = FARM.get(sl.getRandom().nextInt(FARM.size())).spawn(sl, BlockPos.containing(at), EntitySpawnReason.MOB_SUMMONED);
            if (one != null) own.add(one);
        }
        return own;
    }

    /** It stands in its circle. */
    static boolean isHome(Mob mob) {
        Home home = HOMES.get(mob.getUUID());
        return home != null && mob.position().distanceTo(home.at) <= IN_CIRCLE;
    }

    /** In the circle it stands still. Dragged out it walks back, and forgets it once nobody is captive there any more. */
    private static boolean keepsToCircle(Mob mob, ServerLevel sl) {
        Home home = HOMES.get(mob.getUUID());
        if (home == null) return false;
        long age = sl.getGameTime() - home.since;
        double away = mob.position().distanceTo(home.at);
        if (age > STAYS || away > COMES_BACK || age > GETS_READY && PrimogenitorLands.captives(mob) == 0) {
            HOMES.remove(mob.getUUID());
            return false;
        }
        if (away <= IN_CIRCLE) Root.applyOwned(mob, STANDS, HOLDS, Set.of(RootRestriction.MOVE));
        else mob.getNavigation().moveTo(home.at.x, home.at.y, home.at.z, RUNS);
        return true;
    }

    // =========================
    // 4: Sower
    // =========================

    private static void sower() {
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Sow", 6, 160, SOWS_FROM).entry("sow").weight(24).sight()
                .when((mob, target, sl) -> !isAngry(mob) && hostFor(mob, target, sl) != null)
                .cast((mob, target, sl) -> {
                    LivingEntity host = hostFor(mob, target, sl);
                    if (host == null) return false;
                    MobSpells.face(mob, host);
                    sows(mob, host, target, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.SNEAK, "Teem", 6, 600, 20).entry("teem").weight(8).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    PrimogenitorBestow.teemUnder(mob, target, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 4, MobAbility.NORMAL, "Bestow Life", 6, 500, 32).entry("bestow_life").weight(12)
                .when((mob, target, sl) -> inNeed(mob, sl) != null)
                .cast((mob, target, sl) -> {
                    LivingEntity one = inNeed(mob, sl);
                    return one != null && PrimogenitorBestow.bestowOn(mob, one, sl);
                }));
    }

    /** Its target, else a pet or a friend of its target: whoever carries nothing of its yet. */
    static @Nullable LivingEntity hostFor(Mob mob, LivingEntity target, ServerLevel sl) {
        if (PrimogenitorSeeds.out(mob) >= PrimogenitorSeeds.room(mob)) return null;
        if (canCarry(mob, target)) return target;
        return Spells.nearest(Spells.livingAround(mob, sl, target.position(), PETS_REACH).stream()
                .filter(one -> one != target && Spells.isFriend(target, one) && !Spells.isFriend(mob, one) && canCarry(mob, one) && mob.hasLineOfSight(one)).toList(), target.position());
    }

    private static boolean canCarry(Mob mob, LivingEntity one) {
        return PrimogenitorSeeds.rootsIn(mob, one) && !PrimogenitorSeeds.carries(one);
    }

    private static void sows(Mob mob, LivingEntity host, LivingEntity target, ServerLevel sl) {
        PrimogenitorFx.seedFlies(mob, sl, host.getBoundingBox().getCenter(), SEED_FLIES);
        Later.run(sl, SEED_FLIES, () -> {
            if (!MobSpells.casterStillHere(mob, sl) || !host.isAlive() || host.level() != sl || PrimogenitorSeeds.plant(mob, host) == null) return;
            String who = host == target ? "Something of its takes root in you." : "Something of its takes root in your " + host.getDisplayName().getString() + ".";
            Spells.tell(target, Component.literal(who + " Milk, fire, or its death, before twenty seconds are over."));
        });
    }

    /** A child that is hurt, else a hurt friend, else itself. */
    private static @Nullable LivingEntity inNeed(Mob mob, ServerLevel sl) {
        for (Mob child : PrimogenitorChildren.of(mob)) if (child.isAlive() && child.distanceTo(mob) <= PrimogenitorBestow.BESTOW_RANGE && MobSpells.hurt(child, 0.6f)) return child;
        LivingEntity friend = MobSpells.hurtFriend(mob, sl, PrimogenitorBestow.BESTOW_RANGE, 0.5f);
        return friend != null && PrimogenitorBestow.giftFor(mob, friend) != null ? friend : null;
    }

    /** As long as something of its grows it is in no hurry. */
    private static void keepsAway(Mob mob, ServerLevel sl) {
        LivingEntity target = MobSpells.fightTarget(mob);
        if (target != null && !PrimogenitorSeeds.of(mob).isEmpty()) hangsBack(mob, target);
    }

    /** Away from whoever is close, and no farther than it must: something else does the work. */
    static void hangsBack(Mob mob, LivingEntity target) {
        double distance = mob.distanceTo(target);
        if (distance >= KEEPS_AWAY * 2) return;
        if (distance >= KEEPS_AWAY) {
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(target);
            return;
        }
        Vec3 away = mob.position().subtract(target.position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 0.01) away = Spells.flatLook(mob).scale(-1);
        Vec3 to = mob.position().add(away.normalize().scale(KEEPS_AWAY));
        mob.getNavigation().moveTo(to.x, to.y, to.z, RUNS);
    }

    // =========================
    // They protect their children
    // =========================

    /** A child of this one was struck by somebody: it drops what it does, its circle and its patience, and goes for them. */
    static void childStruck(Mob parent, LivingEntity by) {
        if (!(parent.level() instanceof ServerLevel sl) || !parent.isAlive() || by == parent || by.level() != sl || !ChaosPrimogenitor.isPrimogenitor(parent, ChaosPrimogenitor.VILLAIN)) return;
        if (Spells.isFriend(parent, by) || parent.distanceTo(by) > WRATH_REACH) return;
        boolean known = isAngry(parent);
        ANGRY.put(parent.getUUID(), new Wrath(by, sl.getGameTime() + WRATH));
        HOMES.remove(parent.getUUID());
        Root.removeOwned(parent, STANDS);
        PrimogenitorHigherMobs.breaksOff(parent);
        parent.setTarget(by);
        MobKit.effect(parent, MobEffects.SPEED, WRATH, 1);
        if (!known) Spells.tell(by, Component.literal("You struck its child. It forgets everything else."));
    }

    static boolean isAngry(LivingEntity mob) {
        Wrath wrath = ANGRY.get(mob.getUUID());
        return wrath != null && wrath.until > mob.level().getGameTime();
    }

    private static boolean avenges(Mob mob) {
        Wrath wrath = ANGRY.get(mob.getUUID());
        if (wrath == null) return false;
        if (!isAngry(mob) || !wrath.at.isAlive() || wrath.at.level() != mob.level()) {
            ANGRY.remove(mob.getUUID());
            return false;
        }
        if (mob.getTarget() != wrath.at) mob.setTarget(wrath.at);
        return true;
    }

    // =========================
    // Moments
    // =========================

    @SubscribeEvent
    public static void onPrimogenitorMobTick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity().tickCount % LOOKS_EVERY != 0 || !(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
        if (P.equals(Beyonders.pathwayOf(mob)) && mob.isAlive() && !Marionette.isMarionette(mob)) moves(mob, sl);
    }

    /** What it does with its feet: revenge first, then its circle, then patience. From Sequence 5 on: PrimogenitorHigherMobs. */
    static void moves(Mob mob, ServerLevel sl) {
        boolean angry = avenges(mob);
        if (Beyonders.sequenceOf(mob) < ChaosPrimogenitor.SOWER) {
            PrimogenitorHigherMobs.moves(mob, sl, angry);
            return;
        }
        if (angry) return;
        if (!keepsToCircle(mob, sl)) keepsAway(mob, sl);
    }

    /** A nest falls beside its characteristic. LOWEST: it is really dead. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onPrimogenitorMobDies(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl) || !P.equals(Beyonders.pathwayOf(mob))) return;
        if (Marionette.isSummoned(mob) || Projection.is(mob) || PrimogenitorChildren.isChild(mob)) return;
        PrimogenitorSeeds.dropNest(sl, mob.position());
    }
}
