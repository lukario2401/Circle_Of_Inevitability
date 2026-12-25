package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Cleansing;
import net.lukario.circleofinevitability.status.Rot;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

/**
 * Everyone who is ill with somebody's Strain, and the course of it: Incubation, Symptoms, Crisis, over.
 *
 *   Cases.infect(victim, owner, true)       // on purpose: a spell, a spit. false if it cannot catch it
 *   Cases.infect(victim, owner, false)      // by itself: a touch, the air. Harmless creatures are left alone if the owner says so
 *   Cases.of(victim, owner)                 // its case of this owner's Strain, or null
 *   Cases.near(owner, sl, at, 48)           // the cases of this owner's Strain round a point
 *   Cases.all(owner)                        // every one, in every dimension
 *   Cases.isIll(entity)                     // with anyone's
 *   Cases.toCrisis(c)  Cases.sleep(c, ticks)  Cases.makePatientZero(c, ticks)  Cases.finish(c)
 *   Cases.remake(owner)  Cases.reshape(owner)   // its Strain has changed: all of it begins again, or only what is new
 *   Cases.cure(victim)                      // what a cleanse does   Cases.end(c, why)
 *   Cases.addPace(c -> 3)                   // a rule: how fast the disease runs its course in this one
 *   Cases.addListener(...)                  // caught, stage, ended, victimDied
 *
 * One creature can have one case of each owner's Strain. Not saved: a restart cures everyone.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Cases {

    /** How long each stage lasts (ticks of the disease). */
    static final int INCUBATION = 160, SYMPTOMS = 320, CRISIS = 200;
    /** Rot each second: half a point while the symptoms show, one in Crisis, times Strain.strength. */
    static final float SYMPTOMS_ROT = 0.5f, CRISIS_ROT = 1f;
    /** In Crisis everything this near catches it. */
    static final double CRISIS_REACH = 4;
    /** How long whoever had it is safe from the same Strain, and from any once the Strain changes by itself (ticks). */
    static final int IMMUNE = 1200, IMMUNE_SHORT = 60;
    /** From this Sequence nobody is ever immune. */
    static final int NEVER_IMMUNE = 5;
    /** Burning this long ends it during Incubation (ticks). */
    static final int BURNS_OUT = 60;
    /** How near two bodies must be to touch, and how often it is looked at (ticks). */
    private static final double TOUCH = 0.35;
    private static final int TOUCH_EVERY = 10;
    /**
     * From this Sequence the disease alone can kill anyone. Before it, whoever is as strong as its owner or stronger, and every
     * boss, is left with this share of its health: someone has to finish them.
     */
    static final int KILLS_ANYONE = 4;
    static final float SPARED = 0.3f;
    /** From this Sequence the symptoms show in the undead, in golems and in spirits too. */
    static final int TAKES_ALL = 4;
    /** At most so many ill with one owner's Strain at once. */
    public static final int MOST = 80;

    public enum End { OVER, CURED, BURNED, DIED, GONE, RELEASED }

    /** Every method is optional. */
    public interface Listener {
        default void caught(Case c) {}
        default void stage(Case c, Case.Stage now) {}
        /** Right before the traits stop and the case is forgotten. */
        default void ended(Case c, End why) {}
        /** The victim died of anything while it was ill. */
        default void victimDied(Case c, DamageSource source) {}
    }

    /** By victim, then by owner. */
    private static final Map<UUID, Map<UUID, Case>> CASES = new LinkedHashMap<>();
    private record Immunity(int generation, long until) {}
    private static final Map<UUID, Map<UUID, Immunity>> IMMUNITY = new HashMap<>();
    private static final List<ToDoubleFunction<Case>> PACES = new ArrayList<>();
    private static final List<Predicate<LivingEntity>> SAFE = new ArrayList<>();
    private static final List<Listener> LISTENERS = new ArrayList<>();
    private static @Nullable MinecraftServer server;

    static {
        Cleansing.addListener(Cases::cure);
        Rot.addListener(new Rot.Listener() {
            @Override public void purified(LivingEntity target, @Nullable LivingEntity purifier, float taken) {
                for (Case c : List.copyOf(of(target))) end(c, End.CURED);                // purity cures Patient Zero too
            }
        });
    }

    private Cases() {}

    // =========================
    // Who can catch it
    // =========================

    /**
     * Everything can catch it. In the living the symptoms always show. The undead, golems and spirits only carry it and pass
     * it on, until its owner is of Sequence TAKES_ALL or stronger, or a Strain.Rule says so: then it shows in them like in anyone.
     */
    static boolean showsIn(LivingEntity victim, @Nullable LivingEntity owner) {
        return isLiving(victim) || owner != null && (SecondLaw.sequenceOf(owner) <= TAKES_ALL || Strain.showsInAll(owner));
    }

    static boolean isLiving(LivingEntity victim) {
        return BodyKind.of(victim) == BodyKind.LIVING;
    }

    /** Someone no Strain can take (Disease Constitution): once, in a static block. */
    public static void addSafe(Predicate<LivingEntity> safe) {
        SAFE.add(safe);
    }

    /** Whether this Strain could take this one now. */
    public static boolean canCatch(LivingEntity victim, LivingEntity owner) {
        owner = SecondLawBodies.mindOf(owner);
        if (!victim.isAlive() || victim == owner || victim instanceof ArmorStand || victim.isSpectator()) return false;
        if (victim instanceof Player player && player.getAbilities().instabuild) return false;
        // a player's Strain takes everyone who is not on their side; a mob's only whom it really fights
        if (!Spells.isEnemy(owner, victim)) return false;
        for (Predicate<LivingEntity> safe : SAFE) if (safe.test(victim)) return false;
        return of(victim, owner) == null && !isImmune(victim, owner);
    }

    static boolean isImmune(LivingEntity victim, LivingEntity owner) {
        Immunity immunity = IMMUNITY.getOrDefault(victim.getUUID(), Map.of()).get(owner.getUUID());
        if (immunity == null || immunity.until < victim.level().getGameTime()) return false;
        return immunity.generation == Strain.of(owner).generation();
    }

    /** Animals, villagers and the like, as long as they do not fight the owner. */
    static boolean isHarmless(LivingEntity victim, LivingEntity owner) {
        if (victim instanceof Player || victim instanceof Enemy || Beyonders.isBeyonder(victim)) return false;
        return !(victim instanceof Mob mob) || mob.getTarget() != owner;
    }

    // =========================
    // Falling ill
    // =========================

    /** 'deliberate': put on it on purpose, so a harmless creature catches it too. False if it did not catch it. */
    public static boolean infect(LivingEntity victim, @Nullable LivingEntity owner, boolean deliberate) {
        if (owner == null || !(victim.level() instanceof ServerLevel sl)) return false;
        owner = SecondLawBodies.mindOf(owner);
        if (!canCatch(victim, owner)) return false;
        Strain strain = Strain.of(owner);
        if (!deliberate && (strain.sparesHarmless && isHarmless(victim, owner) || Strain.spares(owner, victim))) return false;
        if (all(owner).size() >= MOST) return false;
        server = sl.getServer();
        Case c = new Case(victim, owner);
        c.fill(strain);
        CASES.computeIfAbsent(victim.getUUID(), id -> new LinkedHashMap<>()).put(owner.getUUID(), c);
        for (Trait trait : c.traits()) if (trait.isCarrier()) trait.start(c);
        tell(listener -> listener.caught(c));
        if (strain.sudden && !c.isAsleep() && SecondLaw.sequenceOf(owner) <= SecondLaw.LEFT_HAND) enter(c, Case.Stage.SYMPTOMS);
        return true;
    }

    /** Everything within reach of a point catches it, seen or not. Returns how many did. */
    public static int infectAround(LivingEntity owner, ServerLevel sl, Vec3 at, double radius, boolean deliberate) {
        int caught = 0;
        for (LivingEntity one : Spells.livingAround(owner, sl, at, radius)) if (infect(one, owner, deliberate)) caught++;
        return caught;
    }

    // =========================
    // Asking
    // =========================

    public static @Nullable Case of(LivingEntity victim, LivingEntity owner) {
        owner = SecondLawBodies.mindOf(owner);
        return CASES.getOrDefault(victim.getUUID(), Map.of()).get(owner.getUUID());
    }

    /** Every Strain this one is ill with. */
    public static Collection<Case> of(LivingEntity victim) {
        return CASES.getOrDefault(victim.getUUID(), Map.of()).values();
    }

    public static boolean isIll(LivingEntity entity) {
        return CASES.containsKey(entity.getUUID());
    }

    public static List<Case> all(LivingEntity owner) {
        owner = SecondLawBodies.mindOf(owner);
        List<Case> found = new ArrayList<>();
        for (Map<UUID, Case> cases : CASES.values()) {
            Case c = cases.get(owner.getUUID());
            if (c != null) found.add(c);
        }
        return found;
    }

    public static List<Case> near(LivingEntity owner, ServerLevel sl, Vec3 at, double radius) {
        List<Case> found = all(owner);
        found.removeIf(c -> c.victim.level() != sl || Spells.distanceToBody(c.victim, at) > radius);
        return found;
    }

    static @Nullable LivingEntity ownerOf(Case c) {
        if (server == null) return null;
        ServerPlayer player = server.getPlayerList().getPlayer(c.owner);
        if (player != null) return player;
        return c.level().getEntity(c.owner) instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    // =========================
    // Its course
    // =========================

    private static void enter(Case c, Case.Stage stage) {
        c.stage = stage;
        c.inStage = 0;
        if (stage != Case.Stage.INCUBATION) show(c);
        tell(listener -> listener.stage(c, stage));
        LivingEntity owner = c.owner();
        if (stage == Case.Stage.CRISIS && owner != null) infectAround(owner, c.level(), c.victim.position(), CRISIS_REACH, false);
    }

    private static void show(Case c) {
        if (c.showing || c.silent) return;
        c.showing = true;
        for (Trait trait : c.traits()) if (!trait.isCarrier()) trait.start(c);
    }

    private static void hide(Case c) {
        if (!c.showing) return;
        c.showing = false;
        for (Trait trait : c.traits()) if (!trait.isCarrier()) trait.end(c);
    }

    /** Straight to Crisis, awake or asleep. */
    public static void toCrisis(Case c) {
        c.asleep = 0;
        if (c.stage != Case.Stage.CRISIS) enter(c, Case.Stage.CRISIS);
        else c.inStage = 0;
    }

    /** It stays in Incubation this long. Only for one that has not broken out yet. */
    public static void sleep(Case c, int ticks) {
        if (c.stage == Case.Stage.INCUBATION) c.asleep = Math.max(c.asleep, ticks);
    }

    /** It stays in Crisis this long, and only purity cures it. */
    public static void makePatientZero(Case c, int ticks) {
        toCrisis(c);
        c.zero = Math.max(c.zero, ticks);
    }

    /** The owner's Strain has changed: every case of it is of the new one from now on. */
    public static void remake(LivingEntity owner) {
        Strain strain = Strain.of(owner);
        for (Case c : all(owner)) {
            boolean showing = c.showing;
            hide(c);
            for (Trait trait : c.traits()) if (trait.isCarrier()) trait.end(c);
            c.fill(strain);
            for (Trait trait : c.traits()) if (trait.isCarrier()) trait.start(c);
            if (showing) show(c);
        }
    }

    /**
     * As remake, gently: what the old Strain and the new one share goes on undisturbed (a hold, a growth, the ability a
     * Failing Mind forgot). Only what is gone ends, and only what is new begins. For a Strain that changes in a fight.
     */
    public static void reshape(LivingEntity owner) {
        List<Case> cases = all(owner);
        if (cases.isEmpty()) return;                                        // nobody to change, and no Strain rolled for the asking
        Strain strain = Strain.of(owner);
        List<Trait> now = Case.traitsOf(strain);
        for (Case c : cases) {
            List<Trait> before = c.traits();
            for (Trait trait : before) if (!now.contains(trait) && (trait.isCarrier() || c.showing)) trait.end(c);
            c.fill(strain);
            for (Trait trait : now) if (!before.contains(trait) && (trait.isCarrier() || c.showing)) trait.start(c);
        }
    }

    /** What is left of its course all happens now (Cut the Moment: No process). */
    public static void finish(Case c) {
        c.asleep = 0;
        if (c.stage == Case.Stage.INCUBATION) enter(c, Case.Stage.SYMPTOMS);
        for (int i = 0; i < 60 && c.victim.isAlive() && isRunning(c) && c.zero <= 20; i++) step(c, 20);
        for (int i = 0; i < 60 && c.victim.isAlive() && isRunning(c) && c.zero > 0; i++) step(c, 20);
    }

    private static boolean isRunning(Case c) {
        return CASES.getOrDefault(c.victim.getUUID(), Map.of()).get(c.owner) == c;
    }

    /** What a cleanse does: every Strain is gone, except a Patient Zero's. The Rot stays. */
    public static void cure(LivingEntity victim) {
        for (Case c : List.copyOf(of(victim))) if (!c.isPatientZero()) end(c, End.CURED);
    }

    public static void end(Case c, End why) {
        if (!isRunning(c) || why == End.CURED && net.lukario.circleofinevitability.combat.OneWay.stops(c.victim, null)) return;
        tell(listener -> listener.ended(c, why));
        hide(c);
        for (Trait trait : c.traits()) if (trait.isCarrier()) trait.end(c);
        Map<UUID, Case> cases = CASES.get(c.victim.getUUID());
        if (cases == null) return;
        cases.remove(c.owner);
        if (cases.isEmpty()) CASES.remove(c.victim.getUUID());
        if (why == End.DIED || why == End.GONE || why == End.RELEASED) return;
        LivingEntity owner = c.owner();
        boolean never = owner != null && SecondLaw.sequenceOf(owner) <= NEVER_IMMUNE;
        IMMUNITY.computeIfAbsent(c.victim.getUUID(), id -> new HashMap<>())
                .put(c.owner, new Immunity(c.generation, c.victim.level().getGameTime() + (never ? IMMUNE_SHORT : IMMUNE)));
    }

    /** Nobody is immune to this owner's Strain any more. */
    public static void forgetImmunity(LivingEntity owner) {
        UUID mind = SecondLawBodies.mindOf(owner).getUUID();
        IMMUNITY.values().forEach(map -> map.remove(mind));
    }

    /** This one is not immune to this owner's Strain any more (Relapse). */
    static void forgetImmunity(LivingEntity owner, LivingEntity victim) {
        owner = SecondLawBodies.mindOf(owner);
        Map<UUID, Immunity> its = IMMUNITY.get(victim.getUUID());
        if (its != null) its.remove(owner.getUUID());
    }

    /** How fast the disease runs its course in this one: every rule multiplies. */
    public static void addPace(ToDoubleFunction<Case> pace) {
        PACES.add(pace);
    }

    public static void addListener(Listener listener) {
        LISTENERS.add(listener);
    }

    private static void tell(Consumer<Listener> what) {
        for (Listener listener : List.copyOf(LISTENERS)) {
            try {
                what.accept(listener);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("A Strain listener failed", e);
            }
        }
    }

    // =========================
    // Its damage
    // =========================

    /** Magic of the disease's owner, whose message says what the victim died of. */
    private static final class StrainDamage extends DamageSource {
        private final String strain;

        StrainDamage(DamageSource like, @Nullable LivingEntity owner, String strain) {
            super(like.typeHolder(), null, owner);
            this.strain = strain;
        }

        @Override public Component getLocalizedDeathMessage(LivingEntity victim) {
            return Component.empty().append(victim.getDisplayName()).append(" died of " + strain);
        }
    }

    public static boolean isStrainDamage(DamageSource source) {
        return source instanceof StrainDamage;
    }

    private static boolean lashing;                                     // true while strike runs

    /** Whether this damage is a disease's work: its own (isStrainDamage), or a blow it deals in its owner's name (a growth that bursts). */
    public static boolean isOfADisease(DamageSource source) {
        return lashing || isStrainDamage(source);
    }

    /** A blow a disease deals to others in its owner's name. It is not the owner's own hit: isOfADisease tells. */
    static void strike(LivingEntity owner, LivingEntity foe, float amount) {
        boolean before = lashing;
        lashing = true;
        try {
            Spells.strike(owner, foe, bearable(owner, foe, amount));
        } finally {
            lashing = before;
        }
    }

    static void hurt(Case c, float amount) {
        LivingEntity owner = c.owner();
        amount = bearable(owner, c.victim, amount);
        if (!c.victim.isAlive() || amount <= 0f) return;
        if (c.victim instanceof Player && !(owner instanceof Player)) amount *= BeyonderMobRules.DAMAGE_TO_PLAYERS;
        // the disease neither waits for the moment of grace after a blow nor gives one: a sword right after it still bites
        int grace = c.victim.invulnerableTime;
        c.victim.invulnerableTime = 0;
        c.victim.hurt(new StrainDamage(c.level().damageSources().indirectMagic(c.victim, owner), owner, c.name), amount);
        c.victim.invulnerableTime = grace;
    }

    /** Whether this owner's disease may be the death of this one (KILLS_ANYONE). */
    static boolean mayKill(@Nullable LivingEntity owner, LivingEntity victim) {
        if (owner == null || SecondLaw.sequenceOf(owner) <= KILLS_ANYONE) return true;
        return !Spells.isBoss(victim) && SequenceGap.of(owner, victim) > 0;
    }

    /** As much of this damage as leaves alive whom it may not kill. */
    static float bearable(@Nullable LivingEntity owner, LivingEntity victim, float amount) {
        return mayKill(owner, victim) ? amount : Math.min(amount, Math.max(0f, victim.getHealth() - victim.getMaxHealth() * SPARED));
    }

    /** Health that is simply gone: nothing softens it, and it can kill. */
    static void drain(Case c, float amount) {
        boolean spares = !mayKill(c.owner(), c.victim);
        amount = bearable(c.owner(), c.victim, amount);
        if (!c.victim.isAlive() || amount <= 0f) return;
        if (spares || c.victim.getHealth() > amount + 1f) c.victim.setHealth(c.victim.getHealth() - amount);
        else hurt(c, amount + 1000f);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onCasesTick(TickEvent.ServerTickEvent.Post event) {
        if (CASES.isEmpty()) return;
        server = event.server();
        for (Map<UUID, Case> cases : List.copyOf(CASES.values())) {
            for (Case c : List.copyOf(cases.values())) {
                if (!isRunning(c)) continue;
                if (c.victim.isRemoved() || !c.victim.isAlive()) end(c, c.victim.isRemoved() ? End.GONE : End.DIED);
                else step(c, 1);
            }
        }
    }

    /** For the tests: so many ticks of its course pass now, one by one. */
    static void pass(Case c, int ticks) {
        for (int i = 0; i < ticks && c.victim.isAlive() && isRunning(c); i++) step(c, 1);
    }

    /** 'ticks' of world time pass for one case. */
    private static void step(Case c, int ticks) {
        LivingEntity victim = c.victim;
        c.pace = 1;
        for (ToDoubleFunction<Case> rule : PACES) c.pace *= rule.applyAsDouble(c);
        double pace = c.pace * ticks;
        if (c.stage == Case.Stage.INCUBATION && !c.has("burning_blood")) {
            c.burning = victim.isOnFire() ? c.burning + ticks : 0;
            if (c.burning >= BURNS_OUT) {
                end(c, End.BURNED);
                return;
            }
        }
        for (Trait trait : c.traits()) if (trait.isCarrier() || c.showing) trait.ticked(c);
        if (ticks == 1 && victim.tickCount % TOUCH_EVERY == 0) touch(c);
        c.clock += pace;
        while (c.clock >= 20 && victim.isAlive() && isRunning(c)) {
            c.clock -= 20;
            second(c);
        }
        if (!victim.isAlive() || !isRunning(c)) return;
        if (c.asleep > 0) {
            c.asleep -= ticks;
            return;
        }
        if (c.zero > 0) {
            c.zero -= (int) Math.max(1, Math.round(pace));
            if (c.zero <= 0) end(c, End.OVER);
            return;
        }
        c.inStage += pace;
        switch (c.stage) {
            case INCUBATION -> { if (c.inStage >= INCUBATION) enter(c, Case.Stage.SYMPTOMS); }
            case SYMPTOMS -> { if (c.inStage >= SYMPTOMS) enter(c, Case.Stage.CRISIS); }
            case CRISIS -> { if (c.inStage >= CRISIS) end(c, End.OVER); }
        }
    }

    private static void second(Case c) {
        LivingEntity owner = c.owner();
        for (Trait trait : c.traits()) if ((trait.isCarrier() || c.showing) && c.victim.isAlive()) trait.secondPassed(c);
        if (!c.victim.isAlive() || !isRunning(c) || c.stage == Case.Stage.INCUBATION) return;
        Rot.add(c.victim, owner, (c.stage == Case.Stage.CRISIS ? CRISIS_ROT : SYMPTOMS_ROT) * rotOf(c, owner));
        if (c.stage == Case.Stage.CRISIS && owner != null && c.victim.isAlive()) {
            infectAround(owner, c.level(), c.victim.position(), CRISIS_REACH, false);
        }
    }

    /** The Rot grows with the owner's Sequence too. The strong and bosses are Rot's own business (Rot.scaled). */
    private static float rotOf(Case c, @Nullable LivingEntity owner) {
        if (owner == null) return 1f;
        return (c.victim instanceof Player && !(owner instanceof Player) ? 1f : Strain.strength(SecondLaw.sequenceOf(owner))) * Strain.boost(owner);
    }

    /** Contact: bodies that touch pass it on, from the first moment. */
    private static void touch(Case c) {
        LivingEntity owner = c.owner();
        if (owner == null) return;
        for (LivingEntity near : c.level().getEntitiesOfClass(LivingEntity.class, c.victim.getBoundingBox().inflate(TOUCH))) {
            if (near != c.victim) infect(near, owner, false);
        }
    }

    @SubscribeEvent
    public static void onCasesHurt(LivingHurtEvent event) {
        if (CASES.isEmpty() || event.getEntity().level().isClientSide() || isStrainDamage(event.getSource())) return;
        for (Case c : List.copyOf(of(event.getEntity()))) {
            for (Trait trait : c.traits()) if (trait.isCarrier() || c.showing) trait.wasStruck(c, event);
        }
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != event.getEntity()) {
            for (Case c : List.copyOf(of(attacker))) {
                for (Trait trait : c.traits()) if (trait.isCarrier() || c.showing) trait.struckOther(c, event);
                // contact: the sick pass it on with their blows
                if (Spells.isMelee(event.getSource(), event.getEntity())) infect(event.getEntity(), c.owner(), false);
            }
        }
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onCasesDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide()) return;
        for (Case c : List.copyOf(of(dead))) {
            for (Trait trait : c.traits()) if (trait.isCarrier() || c.showing) trait.victimDied(c);
            tell(listener -> listener.victimDied(c, event.getSource()));
            end(c, End.DIED);
        }
        IMMUNITY.remove(dead.getUUID());
    }

    @SubscribeEvent
    public static void onCasesServerStops(ServerStoppingEvent event) {
        for (Map<UUID, Case> cases : List.copyOf(CASES.values())) for (Case c : List.copyOf(cases.values())) end(c, End.GONE);
        CASES.clear();
        IMMUNITY.clear();
        server = null;
    }
}
