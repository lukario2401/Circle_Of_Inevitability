package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Dispel;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/**
 * Creed: what everybody in a wide area takes for true, for a while. Not ground that harms (that is a Zone) and not a law somebody can break
 * and be punished for (that is a Decree): a creed changes how the world itself works for whoever is there. Nobody strikes without being struck;
 * nobody has allies; armour is only cloth; nobody dies twice. For players and mobs, from any class.
 *
 * Say once what is believed, in a constant. Every line is optional, and every line gets the running belief as its first argument:
 *
 *   private static final Creed MERCY = Creed.create("my_class_mercy")
 *           .weighs((belief, by, to) -> belief.isFoe(by) ? 0.5f : 1)              // damage is multiplied: foes do half
 *           .onBlow((belief, blow) -> { if (blow.to() == belief.owner()) blow.turnBack(); })   // a blow is about to land: see Blow
 *           .onDeath((belief, one, source) -> belief.first(one) ? 0.25f : 0)      // it stands again with a quarter of its health (0: it dies)
 *           .sideless((belief, one) -> belief.isFoe(one))                         // two for whom this holds are never friends
 *           .bare((belief, one) -> belief.isFoe(one))                             // its armour, enchantments and blessings count for nothing
 *           .onEnter((belief, one) -> ...)     // somebody is inside: those who were when it began, and whoever comes later
 *           .onBeat((belief, one) -> ...)      // every second, for each one inside, from the first moment on
 *           .onLeave((belief, one) -> ...)     // it walked out, died, or the creed ended: take back what you gave. Once for each onEnter
 *           .onBegin(belief -> ...).onPulse(40, belief -> ...).onEnd((belief, why) -> ...);      // its look
 *
 * Then let somebody preach it:
 *
 *   Creed.Belief now = MERCY.proclaim(player, sl, player.position(), 96, 1200);     // 96 blocks round here, one minute
 *   now.ticksLeft()   now.inside()   now.holds(entity)   now.end()
 *   Creed.of(player)                           // the belief they preach, or null
 *   Creed.holding(entity)                      // every belief that holds for this one where it stands, the oldest first
 *
 * One creed at a time: a new one of the same owner replaces the old one (Why.REPLACED). Creeds of different owners hold side by side.
 *
 * WHOM IT CONCERNS. Everyone inside, the owner too: in each line you say for whom it means something. belief.isFoe(one) is an enemy of
 * the owner that is worth calling one (a cow in the same valley is not: see isFoe), belief.isFriend(one) is their side, themselves included.
 *
 * WHAT A BLOW IS (onBlow): one living creature is about to hurt another, by hand, shot or ability, and at least one of the two is inside.
 * Asked last of all, so what misses or is dodged is no blow. It is the raw blow; if you pass it on, the armour of the other one counts.
 *   blow.by()  blow.to()  blow.amount()        // who, whom, how hard
 *   blow.stop()                                // it does nothing
 *   blow.turnBack()                            // whoever strikes takes it (the owner gets the kill)
 *   blow.passTo(another)                       // another one takes it, from the same hand
 * What was passed on is never passed on again, by no creed. Falls, fire and hunger are nobody's blow. /kill, the void and what nothing can
 * stop (combat/CertainDamage) are left alone everywhere.
 *
 * WHAT 'BARE' TAKES. While inside: armour and toughness (transient: back the moment it is out), what enchantments on the armour keep off
 * and what those on the weapon add to a blow. For good: beneficial potion effects, absorption hearts and every ward that status/Dispel takes
 * off; new ones last a second at most.
 *
 * WHEN IT ENDS (Creed.Why). Its time is OVER, somebody took it back (ENDED), it was REPLACED, or the owner died, left the game or went to another
 * world (OWNER_GONE). onLeave runs for everyone inside, then onEnd, however it ends, also when the server stops.
 *
 * It stays where it was proclaimed. Who is inside is counted once a second, so somebody who comes running may be under it up to a second
 * late; blows, damage and deaths ask where the creature stands at that moment. Kept in memory only.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Creed {

    /** How often those inside are counted, and onBeat runs (ticks). */
    public static final int BEAT = 20;
    /** How long nothing hurts someone who was saved by onDeath (ticks). */
    public static final int SAVED_GRACE = 40;
    /** Enchantments never keep off more than this many of FULL parts of a blow (the game's own rule). */
    private static final float WARDED_MOST = 20, WARDED_FULL = 25;
    private static final Identifier NO_ARMOUR = Physique.id("creed_no_armour"), NO_TOUGHNESS = Physique.id("creed_no_toughness");

    /** Why a belief ended. */
    public enum Why { OVER, ENDED, REPLACED, OWNER_GONE }

    /** How much of the damage 'by' does to 'to' is left: 1 is all of it. */
    @FunctionalInterface public interface Weighs { float of(Belief belief, LivingEntity by, LivingEntity to); }
    /** The share of its maximum health it stands again with; 0: it dies. */
    @FunctionalInterface public interface Dies { float health(Belief belief, LivingEntity one, DamageSource source); }

    private static final List<Belief> HELD = new ArrayList<>();
    /** A blow that was turned back or passed on is landing now. */
    private static boolean passing;

    static {
        Spells.addSidelessCheck(one -> isSideless(one));
        Support.addBlocker((provider, receiver) -> !HELD.isEmpty() && isSideless(provider) && isSideless(receiver));
    }

    // =========================
    // What is believed
    // =========================

    private final String id;
    private @Nullable Weighs weighs;
    private @Nullable BiConsumer<Belief, Blow> onBlow;
    private @Nullable Dies onDeath;
    private @Nullable BiPredicate<Belief, LivingEntity> sideless, bare;
    private @Nullable BiConsumer<Belief, LivingEntity> onEnter, onBeat, onLeave;
    private @Nullable Consumer<Belief> onBegin, onPulse;
    private @Nullable BiConsumer<Belief, Why> onEnd;
    private int pulse = 40;

    private Creed(String id) { this.id = id; }

    /** A new creed. Keep it in a constant; start the id with your class. */
    public static Creed create(String id) { return new Creed(id); }

    public String id() { return id; }

    public Creed weighs(Weighs rule) { weighs = rule; return this; }
    public Creed onBlow(BiConsumer<Belief, Blow> action) { onBlow = action; return this; }
    public Creed onDeath(Dies rule) { onDeath = rule; return this; }
    /** Asked once a second. It must not ask Spells.isFriend about anyone but the owner and 'one'. */
    public Creed sideless(BiPredicate<Belief, LivingEntity> who) { sideless = who; return this; }
    /** Asked once a second. */
    public Creed bare(BiPredicate<Belief, LivingEntity> who) { bare = who; return this; }
    public Creed onEnter(BiConsumer<Belief, LivingEntity> action) { onEnter = action; return this; }
    public Creed onBeat(BiConsumer<Belief, LivingEntity> action) { onBeat = action; return this; }
    public Creed onLeave(BiConsumer<Belief, LivingEntity> action) { onLeave = action; return this; }
    public Creed onBegin(Consumer<Belief> action) { onBegin = action; return this; }
    /** Every so many ticks, the first time at once. */
    public Creed onPulse(int ticks, Consumer<Belief> action) { pulse = Math.max(1, ticks); onPulse = action; return this; }
    public Creed onEnd(BiConsumer<Belief, Why> action) { onEnd = action; return this; }

    /** From now on this holds for everyone within 'radius' blocks of 'centre' (a ball), for so many ticks. */
    public Belief proclaim(LivingEntity owner, ServerLevel sl, Vec3 centre, double radius, int ticks) {
        Belief old = of(owner);
        if (old != null) old.end(Why.REPLACED);
        Belief belief = new Belief(this, owner, sl, centre, radius, ticks);
        HELD.add(belief);
        belief.guarded(() -> {
            if (onBegin != null) onBegin.accept(belief);
            belief.count();
            if (onPulse != null) onPulse.accept(belief);
        });
        return belief;
    }

    // =========================
    // Asking
    // =========================

    /** What this one preaches now, or null. */
    public static @Nullable Belief of(@Nullable Entity owner) {
        if (owner != null) for (Belief belief : HELD) if (belief.owner.getUUID().equals(owner.getUUID())) return belief;
        return null;
    }

    /** Every belief that holds for this one where it stands, the oldest first. */
    public static List<Belief> holding(@Nullable Entity one) {
        if (one == null || HELD.isEmpty()) return List.of();
        List<Belief> found = new ArrayList<>();
        for (Belief belief : HELD) if (belief.holds(one)) found.add(belief);
        return found;
    }

    /** Nobody here is its friend, unless it is one who still has a side. */
    public static boolean isSideless(@Nullable Entity one) {
        if (one != null) for (Belief belief : HELD) if (belief.sidelessNow.contains(one.getUUID())) return true;
        return false;
    }

    /** Its armour, enchantments and blessings count for nothing now. */
    public static boolean isBare(@Nullable Entity one) {
        if (one != null) for (Belief belief : HELD) if (belief.bareNow.contains(one.getUUID()) && belief.holds(one)) return true;
        return false;
    }

    // =========================
    // A creed that is held now
    // =========================

    static List<Belief> standing(ServerLevel sl) { return HELD.stream().filter(belief -> !belief.over && belief.sl == sl).toList(); }

    public static final class Belief implements Works.Work {
        private final Works.Reading reading = new Works.Reading();

        private final Creed creed;
        private final LivingEntity owner;
        private final ServerLevel sl;
        private final Vec3 centre;
        private final double radius;
        private final long began;
        private final int ticks;
        private Map<UUID, LivingEntity> inside = new LinkedHashMap<>();
        private final Set<UUID> sidelessNow = new HashSet<>(), bareNow = new HashSet<>(), marked = new HashSet<>();
        private boolean over;

        private Belief(Creed creed, LivingEntity owner, ServerLevel sl, Vec3 centre, double radius, int ticks) {
            this.creed = creed;
            this.owner = owner;
            this.sl = sl;
            this.centre = centre;
            this.radius = Math.max(1, radius);
            this.ticks = Math.max(1, ticks);
            this.began = sl.getGameTime();
        }

        public Creed creed() { return creed; }
        /** Whose creed it is; if somebody has read it another way, whoever has the good of it now. */
        public LivingEntity owner() { return reading.side(owner); }
        @Override public String kind() { return "creed"; }
        @Override public String name() { return creed.id; }
        @Override public Vec3 center() { return centre; }
        @Override public boolean covers(Vec3 at) { return at.distanceToSqr(centre) <= radius * radius; }
        @Override public Works.Reading reading() { return reading; }
        @Override public void endWork() { end(); }
        public ServerLevel sl() { return sl; }
        public Vec3 centre() { return centre; }
        public double radius() { return radius; }
        public int age() { return (int) (sl.getGameTime() - began); }
        public int ticksLeft() { return over ? 0 : Math.max(0, ticks - age()); }
        public boolean isOver() { return over; }

        /** Does it hold where this one stands. */
        public boolean holds(@Nullable Entity one) {
            return !over && one != null && !reading.spares(one) && one.level() == sl && one.distanceToSqr(centre) <= radius * radius;
        }

        /** Everyone inside, as counted within the last second (only those still alive). */
        public List<LivingEntity> inside() {
            return inside.values().stream().filter(one -> one.isAlive() && !one.isRemoved()).toList();
        }

        /** The owner, or somebody on their side. */
        public boolean isFriend(LivingEntity one) { return reading.during(owner, () -> Spells.isFriend(owner, one)); }

        /** An enemy of the owner worth the name (see Creed.isFoe). */
        public boolean isFoe(@Nullable LivingEntity one) { return reading.isTurned() ? one != null && reading.during(owner, () -> Spells.isEnemy(owner, one)) : Creed.isFoe(owner, one); }

        /** True the first time it is asked about this one, false ever after: for what happens to each of them once. */
        public boolean first(Entity one) { return marked.add(one.getUUID()); }

        /** Nobody believes it any more. */
        public void end() { end(Why.ENDED); }

        private void end(Why why) {
            if (over) return;
            over = true;
            HELD.remove(this);
            Collection<LivingEntity> left = inside.values();
            inside = new LinkedHashMap<>();
            sidelessNow.clear();
            for (LivingEntity one : left) guarded(() -> leaves(one));
            bareNow.clear();
            if (creed.onEnd != null) guarded(() -> creed.onEnd.accept(this, why));
        }

        private void leaves(LivingEntity one) {
            sidelessNow.remove(one.getUUID());
            if (bareNow.remove(one.getUUID()) && !isBare(one)) armour(one, false);
            if (creed.onLeave != null) creed.onLeave.accept(this, one);
        }

        private void tick() {
            int age = age();
            if (age >= ticks) end(Why.OVER);
            else if (!owner.isAlive() || owner.isRemoved() || owner.level() != sl) end(Why.OWNER_GONE);
            else if (age > 0) guarded(() -> {
                if (age % BEAT == 0) count();
                if (!over && creed.onPulse != null && age % creed.pulse == 0) creed.onPulse.accept(this);
            });
        }

        /** Who is here now, who has come, who has gone; then a second of it for each. */
        private void count() {
            Map<UUID, LivingEntity> now = new LinkedHashMap<>();
            for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new AABB(centre, centre).inflate(radius),
                    one -> one.isAlive() && !one.isSpectator() && !(one instanceof ArmorStand) && holds(one))) now.put(one.getUUID(), one);
            Map<UUID, LivingEntity> before = inside;
            inside = now;
            for (Map.Entry<UUID, LivingEntity> old : before.entrySet()) if (!now.containsKey(old.getKey())) leaves(old.getValue());
            for (LivingEntity one : now.values()) {
                mark(sidelessNow, creed.sideless, one);
                mark(bareNow, creed.bare, one);
            }
            for (LivingEntity one : now.values()) {
                if (over) return;
                if (bareNow.contains(one.getUUID())) strip(one);
                else if (creed.bare != null && !isBare(one)) armour(one, false);
                if (creed.onEnter != null && !before.containsKey(one.getUUID())) creed.onEnter.accept(this, one);
                if (creed.onBeat != null && one.isAlive() && !over) creed.onBeat.accept(this, one);
            }
        }

        private void mark(Set<UUID> marks, @Nullable BiPredicate<Belief, LivingEntity> rule, LivingEntity one) {
            if (rule == null) return;
            if (rule.test(this, one)) marks.add(one.getUUID());
            else marks.remove(one.getUUID());
        }

        /** A creed that breaks is no reason for the server to stop: it is written down and over. */
        private void guarded(Runnable action) {
            try {
                action.run();
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("The creed {} failed", creed.id, e);
                end(Why.ENDED);
            }
        }
    }

    /**
     * An enemy worth the name. For a player it is not every creature that happens to stand in a wide area, only: other players who are not on
     * their side, monsters, whatever hunts them or a friend of theirs, and what serves one of those. For a mob: what it is fighting.
     */
    public static boolean isFoe(LivingEntity owner, @Nullable LivingEntity one) {
        if (one == null || !Spells.isEnemy(owner, one)) return false;
        if (!(owner instanceof Player player)) return true;
        if (Spells.isFoe(player, one)) return true;
        if (one instanceof Mob mob && mob.getTarget() != null && Spells.isFriend(player, mob.getTarget())) return true;
        return one instanceof OwnableEntity owned && owned.getOwner() != null && owned.getOwner() != one
                && Spells.isEnemy(player, owned.getOwner()) && Spells.isFoe(player, owned.getOwner());
    }

    // =========================
    // A blow
    // =========================

    /** One living creature is about to hurt another. See the class comment. */
    public static final class Blow {
        private final Belief belief;
        private final LivingEntity by, to;
        private final DamageSource source;
        private final float amount;
        private boolean stopped;

        private Blow(Belief belief, LivingEntity by, LivingEntity to, DamageSource source, float amount) {
            this.belief = belief;
            this.by = by;
            this.to = to;
            this.source = source;
            this.amount = amount;
        }

        public LivingEntity by() { return by; }
        public LivingEntity to() { return to; }
        public DamageSource source() { return source; }
        /** Before armour, and before anything that makes blows stronger or weaker has had its say. */
        public float amount() { return amount; }
        public boolean isStopped() { return stopped; }

        /** It does nothing. */
        public void stop() { stopped = true; }

        /** Whoever strikes takes it themselves. The kill is the owner's, unless it is the owner who struck. */
        public void turnBack() {
            stopped = true;
            boolean own = by == belief.owner;
            land(by, own ? by.damageSources().magic() : by.damageSources().thorns(belief.owner));
        }

        /** Another one takes it, from the same hand. */
        public void passTo(LivingEntity another) {
            if (another == by) {
                turnBack();
                return;
            }
            stopped = true;
            if (another.isAlive() && another != to) land(another, source);
        }

        private void land(LivingEntity on, DamageSource from) {
            if (Spells.isSpellHit(to)) on.invulnerableTime = 0;                      // each strike of an ability counts, also where it was not meant to land
            passing = true;
            try {
                on.hurt(from, amount);
            } finally {
                passing = false;
            }
        }
    }

    // =========================
    // Bare
    // =========================

    private static void strip(LivingEntity one) {
        armour(one, true);
        Dispel.boons(one);
        Dispel.statuses(one);
        if (one.getAbsorptionAmount() > 0) one.setAbsorptionAmount(0);
    }

    private static void armour(LivingEntity one, boolean gone) {
        Physique.keep(one, Attributes.ARMOR, NO_ARMOUR, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, gone);
        Physique.keep(one, Attributes.ARMOR_TOUGHNESS, NO_TOUGHNESS, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, gone);
    }

    /** What the enchantments of this one's armour would keep off a moment later is put on top now. */
    private static float unwarded(LivingEntity victim, DamageSource source, float amount, ServerLevel sl) {
        if (source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS) || source.is(DamageTypeTags.BYPASSES_EFFECTS)) return amount;
        float kept = Math.clamp(EnchantmentHelper.getDamageProtection(sl, victim, source), 0, WARDED_MOST) / WARDED_FULL;
        return amount / (1 - kept);
    }

    /** Without what the enchantments of the weapon added. */
    private static float plain(LivingEntity victim, DamageSource source, float amount, ServerLevel sl) {
        ItemStack weapon = source.getWeaponItem();
        if (weapon == null || weapon.isEmpty() || Spells.isSpellHit(victim)) return amount;
        return Math.max(0, amount - Math.max(0, EnchantmentHelper.modifyDamage(sl, weapon, victim, source, 0)));
    }

    // =========================
    // Events
    // =========================

    private static boolean isBeyond(DamageSource source) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(CertainDamage.TYPE);
    }

    @SubscribeEvent
    public static void onCreedLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (HELD.isEmpty() || !(event.level() instanceof ServerLevel sl)) return;
        for (Belief belief : List.copyOf(HELD)) if (belief.sl == sl && !belief.over) belief.tick();
    }

    // LOWEST: what misses, is dodged or hits nobody is no blow
    @SubscribeEvent(priority = Priority.LOWEST)
    public static boolean onCreedAttack(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (HELD.isEmpty() || passing || !(victim.level() instanceof ServerLevel sl) || event.getAmount() <= 0 || victim instanceof ArmorStand) return false;
        if (isBeyond(event.getSource()) || !(event.getSource().getEntity() instanceof LivingEntity by) || by == victim) return false;
        if (!victim.isAlive() || victim.isInvulnerableTo(sl, event.getSource()) || victim instanceof Player player && player.getAbilities().invulnerable) return false;
        for (Belief belief : List.copyOf(HELD)) {
            if (belief.creed.onBlow == null || !belief.holds(victim) && !belief.holds(by)) continue;
            Blow blow = new Blow(belief, by, victim, event.getSource(), event.getAmount());
            belief.guarded(() -> belief.creed.onBlow.accept(belief, blow));
            if (blow.stopped) return true;
        }
        return false;
    }

    // HIGHEST: enchantments come off the blow itself, before anything multiplies it
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onCreedBareHurt(LivingHurtEvent event) {
        if (HELD.isEmpty() || !(event.getEntity().level() instanceof ServerLevel sl) || isBeyond(event.getSource())) return;
        LivingEntity victim = event.getEntity();
        if (isBare(event.getSource().getEntity())) event.setAmount(plain(victim, event.getSource(), event.getAmount(), sl));
        if (isBare(victim)) event.setAmount(unwarded(victim, event.getSource(), event.getAmount(), sl));
    }

    // LOW: after what makes blows stronger, before Spells.strikeTrue writes down what it comes to
    @SubscribeEvent(priority = Priority.LOW)
    public static void onCreedHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (HELD.isEmpty() || victim.level().isClientSide() || isBeyond(event.getSource())) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity by) || by == victim) return;
        for (Belief belief : List.copyOf(HELD)) {
            if (belief.creed.weighs == null || !belief.holds(victim) && !belief.holds(by)) continue;
            belief.guarded(() -> event.setAmount(event.getAmount() * Math.max(0, belief.creed.weighs.of(belief, by, victim))));
        }
    }

    // HIGH: after a DeathWard of its own, before anything that counts the dead
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onCreedDeath(LivingDeathEvent event) {
        LivingEntity one = event.getEntity();
        if (HELD.isEmpty() || one.level().isClientSide()) return false;
        for (Belief belief : List.copyOf(HELD)) {
            if (belief.creed.onDeath == null || !belief.holds(one)) continue;
            DeathSaves.Check save = DeathSaves.check(one, event.getSource()).rules(Decree.Rule.RESURRECTION);
            if (!save.ok()) continue;
            float[] health = {0};
            one.setHealth(Math.max(1, one.getHealth()));                             // so that whoever asks finds somebody there
            belief.guarded(() -> health[0] = belief.creed.onDeath.health(belief, one, event.getSource()));
            if (health[0] <= 0 || !save.claim()) {
                one.setHealth(0);
                continue;
            }
            one.setHealth(Math.max(1, one.getMaxHealth() * Math.min(1, health[0])));
            one.clearFire();
            DeathSaves.grace(one, SAVED_GRACE);
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onCreedLevelUnload(LevelEvent.Unload event) {
        for (Belief belief : List.copyOf(HELD)) if (belief.sl == event.getLevel()) belief.end(Why.OWNER_GONE);
    }

    @SubscribeEvent
    public static void onCreedServerStops(ServerStoppingEvent event) {
        for (Belief belief : List.copyOf(HELD)) belief.end(Why.ENDED);
    }
}
