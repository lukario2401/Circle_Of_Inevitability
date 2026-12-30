package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.DamageWard;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Absence: a rule of the world is missing, in a round place or for one being alone, for everyone but whoever took it and their side.
 * Fire that does not burn, wounds that do not close, shots that never arrive. For a mouth that eats laws, a grey field, a curse that
 * makes one man forget how to fall. For players and mobs, from any class.
 *
 * Say once what it means that the rule is missing, in a constant. Every line is optional, and every line gets the running Absence first:
 *
 *   private static final Absence.Law EDGES = Absence.law("my_class_edges")
 *           .weighs((gone, blow) -> gone.holds(blow.by()) && blow.melee() ? 0.25f : 1)   // damage is multiplied; 0: it does not land at all
 *           .bares((gone, blow) -> gone.holds(blow.to()))              // nothing it wears or hides behind softens this blow
 *           .noHealing()                                               // nothing heals whoever is held, not even their health put back up
 *           .denies((gone, one, effect) -> ...)                        // this potion effect does not take (asked for friends inside as well)
 *           .forgets((gone, mob, target) -> gone.holds(mob))           // this mob may not pick this target
 *           .forEverybody()                                            // whoever took it and their side are held too
 *           .binds(RootRestriction.TELEPORT)                           // as a root that lasts as long as it does (TELEPORT: portals too)
 *           .onShot((gone, shot) -> ...)                               // every tick, for each flying shot of someone held
 *           .stopsBlast((gone, explosion) -> true)                     // an explosion that begins inside
 *           .onBlock((gone, pos, state) -> ...)                        // a block was set inside (a flame that spreads)
 *           .onEnter((gone, one) -> ...).onLeave((gone, one) -> ...)   // held from now on, and no longer: once each
 *           .onTick((gone, one) -> ...).onBeat((gone, one) -> ...)     // every tick, every second: for each one held
 *           .onOurs((gone, one) -> ...)                                // every second: for whoever took it and their side inside
 *           .onPulse(gone -> ...)                                      // every second, once: its look
 *           .onEnd((gone, why) -> ...);
 *
 * Then take it away:
 *   Absence gone = Absence.at(EDGES, caster, sl, spot, 48, 1200);      // within 48 blocks of a spot, for a minute
 *   Absence gone = Absence.of(EDGES, caster, target, 2400);            // for this one alone, wherever they go
 *   gone.ticksLeft()   gone.lengthen(1200)   gone.end()   gone.isOver()
 *   gone.memo("name", ArrayList::new)                                  // something this one Absence remembers
 *
 * Asking from anywhere:
 *   Absence.isMissing(EDGES, entity)       // for this one, where it stands
 *   Absence.isMissing(EDGES, sl, spot)     // at a place, for anyone who is not on the side of whoever took it
 *   Absence.find(EDGES, caster)            // the one this caster has taken, or null
 *
 * WHO IS HELD. In a place: everyone who is not on the side of whoever took it, animals too (gone.isFoe(one) tells an enemy worth the name,
 * for what should not fall on a cow). Alone: that one being. Creative players and spectators never. One Law at a time for each caster: taking
 * it again ends the old one (Why.REPLACED).
 *
 * It ends when its time is up, when whoever took it dies or leaves, and for one being alone when that being dies (a player who leaves the
 * game finds it still missing when they are back in time). Not saved, and no look of its own.
 *
 * Neighbours: Abolish turns six rules against one side or frees one side of them; Creed changes what is true for everybody in an area; Decree
 * forbids, and counts who disobeys.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Absence {

    /** How often those inside are counted, and how often the once-a-second lines run (ticks). */
    private static final int COUNTS = 5, BEAT = 20;

    /** Why it came back. */
    public enum Why { OVER, ENDED, REPLACED, OWNER_GONE }

    /** by: may be null (a fire, a blast that nobody owns). melee: struck by hand, claw or weapon. spell: an ability's strike (combat/Spells). */
    public record Blow(@Nullable LivingEntity by, LivingEntity to, DamageSource source, float amount, boolean melee, boolean spell) {}

    @FunctionalInterface public interface Weighs { float of(Absence gone, Blow blow); }
    @FunctionalInterface public interface Denies { boolean effect(Absence gone, LivingEntity one, MobEffectInstance effect); }
    @FunctionalInterface public interface Forgets { boolean target(Absence gone, LivingEntity mob, LivingEntity target); }
    @FunctionalInterface public interface Blocks { void set(Absence gone, BlockPos pos, BlockState state); }

    // =========================
    // A rule that can go missing
    // =========================

    public static final class Law {
        private final String id;
        private @Nullable Weighs weighs;
        private @Nullable BiPredicate<Absence, Blow> bares;
        private @Nullable Denies denies;
        private @Nullable Forgets forgets;
        private @Nullable BiPredicate<Absence, Explosion> stopsBlast;
        private @Nullable Blocks onBlock;
        private @Nullable BiConsumer<Absence, Projectile> onShot;
        private @Nullable BiConsumer<Absence, LivingEntity> onEnter, onLeave, onTick, onBeat, onOurs;
        private @Nullable Consumer<Absence> onPulse;
        private @Nullable BiConsumer<Absence, Why> onEnd;
        private boolean noHealing, everybody;
        private final Set<RootRestriction> binds = EnumSet.noneOf(RootRestriction.class);

        private Law(String id) { this.id = id; }

        public String id() { return id; }
        public Law weighs(Weighs rule) { weighs = rule; return this; }
        public Law bares(BiPredicate<Absence, Blow> rule) { bares = rule; return this; }
        public Law noHealing() { noHealing = true; return this; }
        public Law denies(Denies rule) { denies = rule; return this; }
        public Law forgets(Forgets rule) { forgets = rule; return this; }
        /** Missing for whoever took it and their side as well: a law of the world, and not a weapon. (onOurs has nobody left then.) */
        public Law forEverybody() { everybody = true; return this; }
        public Law binds(RootRestriction... restrictions) { binds.addAll(List.of(restrictions)); return this; }
        public Law onShot(BiConsumer<Absence, Projectile> action) { onShot = action; return this; }
        public Law stopsBlast(BiPredicate<Absence, Explosion> rule) { stopsBlast = rule; return this; }
        public Law onBlock(Blocks action) { onBlock = action; return this; }
        public Law onEnter(BiConsumer<Absence, LivingEntity> action) { onEnter = action; return this; }
        public Law onLeave(BiConsumer<Absence, LivingEntity> action) { onLeave = action; return this; }
        public Law onTick(BiConsumer<Absence, LivingEntity> action) { onTick = action; return this; }
        public Law onBeat(BiConsumer<Absence, LivingEntity> action) { onBeat = action; return this; }
        public Law onOurs(BiConsumer<Absence, LivingEntity> action) { onOurs = action; return this; }
        public Law onPulse(Consumer<Absence> action) { onPulse = action; return this; }
        public Law onEnd(BiConsumer<Absence, Why> action) { onEnd = action; return this; }
    }

    /** Keep it in a constant; start the id with your class. */
    public static Law law(String id) { return new Law(id); }

    private static final List<Absence> GONE = new ArrayList<>();
    /** What a blow that nothing may soften comes to before armour, by who takes it. */
    private static final Map<UUID, Float> BARE = new HashMap<>();

    static {
        Root.addHold((entity, restriction) -> !GONE.isEmpty() && entity instanceof LivingEntity one && isBound(one, restriction));
        Support.addBlocker((provider, receiver) -> !GONE.isEmpty() && isUnhealable(receiver));
        Substitute.addSuppression(one -> !BARE.isEmpty() && BARE.containsKey(one.getUUID()));
    }

    // =========================
    // Taking it away
    // =========================

    private final Law law;
    private final LivingEntity owner;
    private final ServerLevel sl;
    private final Vec3 centre;
    private final double radius;
    /** The one being that lost it, or null: a place did. */
    private @Nullable LivingEntity only;
    private final long began;
    private long until;
    private boolean over;
    private Map<UUID, LivingEntity> held = new LinkedHashMap<>();
    private List<LivingEntity> ours = List.of();
    private final Map<UUID, Float> health = new HashMap<>();
    private final Map<String, Object> memo = new HashMap<>();

    private Absence(Law law, LivingEntity owner, ServerLevel sl, Vec3 centre, double radius, @Nullable LivingEntity only, int ticks) {
        this.law = law;
        this.owner = owner;
        this.sl = sl;
        this.centre = centre;
        this.radius = Math.max(1, radius);
        this.only = only;
        this.began = now();
        this.until = began + Math.max(1, ticks);
    }

    /** Missing within 'radius' blocks of a spot (a ball), for everyone who is not on the owner's side. */
    public static Absence at(Law law, LivingEntity owner, ServerLevel sl, Vec3 spot, double radius, int ticks) {
        return begin(new Absence(law, owner, sl, spot, radius, null, ticks));
    }

    /** Missing for this one being, wherever it goes. */
    public static Absence of(Law law, LivingEntity owner, LivingEntity only, int ticks) {
        return begin(new Absence(law, owner, (ServerLevel) only.level(), only.position(), 1, only, ticks));
    }

    private static Absence begin(Absence gone) {
        Absence old = find(gone.law, gone.owner);
        if (old != null) old.end(Why.REPLACED);
        GONE.add(gone);
        gone.guarded(() -> {
            gone.count();
            gone.beat();
        });
        return gone;
    }

    // =========================
    // Asking
    // =========================

    /** The one of this Law that this owner has taken away, or null. */
    public static @Nullable Absence find(Law law, LivingEntity owner) {
        for (Absence gone : GONE) if (gone.law == law && gone.owner.getUUID().equals(owner.getUUID())) return gone;
        return null;
    }

    /** Everything this owner has taken away. */
    public static List<Absence> takenBy(LivingEntity owner) {
        return GONE.stream().filter(gone -> gone.owner.getUUID().equals(owner.getUUID())).toList();
    }

    public static boolean isMissing(Law law, @Nullable Entity one) {
        if (GONE.isEmpty() || !(one instanceof LivingEntity living)) return false;
        for (Absence gone : GONE) if (gone.law == law && gone.holds(living)) return true;
        return false;
    }

    /** At a place (never true for what one being alone has lost). */
    public static boolean isMissing(Law law, Level level, Vec3 spot) {
        for (Absence gone : GONE) if (gone.law == law && gone.covers(level, spot)) return true;
        return false;
    }

    public Law law() { return law; }
    public LivingEntity owner() { return owner; }
    public ServerLevel sl() { return only != null && only.level() instanceof ServerLevel there ? there : sl; }
    /** The one being that lost it, or null when a place did. */
    public @Nullable LivingEntity only() { return only; }
    /** The middle of the place, or where the one being stands. */
    public Vec3 centre() { return only != null ? only.position() : centre; }
    public double radius() { return radius; }
    public int ticksLeft() { return over ? 0 : (int) Math.max(0, until - now()); }
    public int age() { return (int) (now() - began); }
    public boolean isOver() { return over; }
    /** Everyone held now, as counted a moment ago. */
    public List<LivingEntity> held() { return held.values().stream().filter(one -> one.isAlive() && !one.isRemoved()).toList(); }

    /** The rule is missing for this one, where it stands. */
    public boolean holds(@Nullable Entity entity) {
        if (over || !(entity instanceof LivingEntity one) || one.isSpectator() || one instanceof Player player && player.getAbilities().instabuild) return false;
        if (only != null) return one.getUUID().equals(only.getUUID());
        return covers(one.level(), one.position()) && !(one instanceof ArmorStand) && (law.everybody || !isOurs(one));
    }

    public boolean covers(Level level, Vec3 spot) {
        return !over && only == null && level == sl && spot.distanceToSqr(centre) <= radius * radius;
    }

    /** Whoever took it away, or somebody on their side. */
    public boolean isOurs(@Nullable LivingEntity one) { return one != null && Spells.isFriend(owner, one); }

    /** An enemy of the owner worth the name (Creed.isFoe): players, monsters, what hunts them. The one being that alone lost it always is. */
    public boolean isFoe(@Nullable LivingEntity one) { return one != null && (only != null && one == only || Creed.isFoe(owner, one)); }

    /** Something this one Absence remembers, made the first time it is asked for. */
    @SuppressWarnings("unchecked")
    public <T> T memo(String name, Supplier<T> fresh) { return (T) memo.computeIfAbsent(name, key -> fresh.get()); }

    /** It stays away so many ticks longer. */
    public void lengthen(int ticks) { if (!over) until += ticks; }

    /** The world has it back now. */
    public void end() { end(Why.ENDED); }

    // =========================
    // Internals
    // =========================

    private long now() { return sl.getServer().overworld().getGameTime(); }

    private void end(Why why) {
        if (over) return;
        Collection<LivingEntity> left = held.values();
        held = new LinkedHashMap<>();
        over = true;
        GONE.remove(this);
        for (LivingEntity one : left) leaves(one);
        if (law.onEnd != null) guarded(() -> law.onEnd.accept(this, why));
    }

    private void leaves(LivingEntity one) {
        health.remove(one.getUUID());
        if (law.onLeave != null) guarded(() -> law.onLeave.accept(this, one));
    }

    private void tick() {
        if (now() >= until) end(Why.OVER);
        else if (!owner.isAlive() || owner.isRemoved()) end(Why.OWNER_GONE);
        else if (only != null && !(only instanceof Player) && (!only.isAlive() || only.isRemoved())) end(Why.OVER);
        else guarded(() -> {
            if (only instanceof Player) findAgain();
            int age = age();
            if (age % COUNTS == 0) count();
            if (law.noHealing) keepWounds();
            if (law.onTick != null) for (LivingEntity one : held()) if (!over && holds(one)) law.onTick.accept(this, one);
            if (law.onShot != null) for (Projectile shot : shots()) law.onShot.accept(this, shot);
            if (age > 0 && age % BEAT == 0) beat();
        });
    }

    /** A player has a new body after a death or a new login. */
    private void findAgain() {
        Player now = sl.getServer().getPlayerList().getPlayer(only.getUUID());
        if (now == null || now == only) return;
        only = now;
        health.remove(now.getUUID());                                           // a new body owes nothing to the wounds of the old one
    }

    private void count() {
        Map<UUID, LivingEntity> before = held, now = new LinkedHashMap<>();
        List<LivingEntity> side = new ArrayList<>();
        if (only != null) {
            if (only.isAlive() && !only.isRemoved() && holds(only)) now.put(only.getUUID(), only);
        } else for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new AABB(centre, centre).inflate(radius), LivingEntity::isAlive)) {
            if (holds(one)) now.put(one.getUUID(), one);
            else if (covers(one.level(), one.position()) && !one.isSpectator() && isOurs(one)) side.add(one);
        }
        held = now;
        ours = side;
        for (Map.Entry<UUID, LivingEntity> old : before.entrySet()) if (!now.containsKey(old.getKey())) leaves(old.getValue());
        if (law.onEnter != null) for (LivingEntity one : now.values()) if (!before.containsKey(one.getUUID()) && !over) law.onEnter.accept(this, one);
    }

    /** One second of it. */
    private void beat() {
        if (law.onBeat != null) for (LivingEntity one : held()) if (!over) law.onBeat.accept(this, one);
        if (law.onOurs != null) for (LivingEntity one : ours) if (!over && one.isAlive()) law.onOurs.accept(this, one);
        if (law.onPulse != null && !over) law.onPulse.accept(this);
    }

    private List<Projectile> shots() {
        AABB area = only != null ? only.getBoundingBox().inflate(48) : new AABB(centre, centre).inflate(radius);
        return sl().getEntitiesOfClass(Projectile.class, area, shot -> shot.isAlive() && (shot.getOwner() instanceof LivingEntity ? holds(shot.getOwner()) : law.everybody) || shot.isAlive() && law.everybody && covers(shot.level(), shot.position()));
    }

    /** Health that somebody puts back up without healing is no way round it. */
    private void keepWounds() {
        for (LivingEntity one : held()) {
            Float before = health.get(one.getUUID());
            if (before != null && one.getHealth() > before + 0.01f) one.setHealth(before);
            health.put(one.getUUID(), one.getHealth());
        }
    }

    private boolean concerns(Blow blow) {
        return holds(blow.to) || holds(blow.by) || covers(blow.to.level(), blow.to.position());
    }

    /** What is wrong with it is written down, and the world has its rule back. */
    private void guarded(Runnable action) {
        try {
            action.run();
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("The absence of {} failed", law.id, e);
            if (!over) end(Why.ENDED);
        }
    }

    private static boolean isBound(LivingEntity one, RootRestriction restriction) {
        for (Absence gone : GONE) if (gone.law.binds.contains(restriction) && gone.holds(one)) return true;
        return false;
    }

    private static boolean isUnhealable(LivingEntity one) {
        for (Absence gone : GONE) if (gone.law.noHealing && gone.holds(one)) return true;
        return false;
    }

    private static float weigh(Blow blow) {
        float left = 1;
        for (Absence gone : List.copyOf(GONE)) if (gone.law.weighs != null && gone.concerns(blow)) left *= Math.max(0, gone.law.weighs.of(gone, blow));
        return left;
    }

    private static boolean isBare(Blow blow) {
        for (Absence gone : GONE) if (gone.law.bares != null && gone.concerns(blow) && gone.law.bares.test(gone, blow)) return true;
        return false;
    }

    /** Null for what no missing rule touches: /kill, the void, the client. */
    private static @Nullable Blow blowOf(LivingEntity victim, DamageSource source, float amount) {
        if (GONE.isEmpty() || victim.level().isClientSide() || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return null;
        LivingEntity by = source.getEntity() instanceof LivingEntity living ? living : null;
        boolean spell = Spells.isSpellHit(victim);
        return new Blow(by, victim, source, amount, !spell && Spells.isMelee(source, victim), spell);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onAbsenceServerTick(TickEvent.ServerTickEvent.Post event) {
        BARE.clear();
        for (Absence gone : List.copyOf(GONE)) if (!gone.over) gone.tick();
    }

    // HIGH: before a stand-in or a ward uses itself up on it
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onAbsenceAttack(LivingAttackEvent event) {
        Blow blow = blowOf(event.getEntity(), event.getSource(), event.getAmount());
        if (blow == null) return false;
        if (weigh(blow) <= 0) return true;
        if (isBare(blow)) {
            BARE.put(blow.to.getUUID(), -1f);
            blow.to.stopUsingItem();
            DamageWard.clear(blow.to);
        }
        return false;
    }

    // LOW: after what makes blows stronger
    @SubscribeEvent(priority = Priority.LOW)
    public static void onAbsenceHurt(LivingHurtEvent event) {
        Blow blow = blowOf(event.getEntity(), event.getSource(), event.getAmount());
        if (blow == null) return;
        float left = weigh(blow);
        if (left != 1) event.setAmount(event.getAmount() * left);
    }

    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onAbsenceBareHurt(LivingHurtEvent event) {
        BARE.computeIfPresent(event.getEntity().getUUID(), (id, before) -> event.getAmount());
    }

    @SubscribeEvent(priority = Priority.LOW)
    public static void onAbsenceBareDamage(LivingDamageEvent event) {
        Float whole = BARE.isEmpty() ? null : BARE.remove(event.getEntity().getUUID());
        if (whole != null && whole >= 0) event.setAmount(whole);
    }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onAbsenceHeal(LivingHealEvent event) {
        return !GONE.isEmpty() && !event.getEntity().level().isClientSide() && isUnhealable(event.getEntity());
    }

    @SubscribeEvent
    public static void onAbsenceEffect(MobEffectEvent.Applicable event) {
        LivingEntity one = event.getEntity();
        if (GONE.isEmpty() || one.level().isClientSide()) return;
        for (Absence gone : GONE)
            if (gone.law.denies != null && (gone.holds(one) || gone.covers(one.level(), one.position())) && gone.law.denies.effect(gone, one, event.getEffectInstance())) event.setResult(Result.DENY);
    }

    @SubscribeEvent
    public static boolean onAbsenceTarget(LivingChangeTargetEvent event) {
        if (GONE.isEmpty() || event.getNewTarget() == null || !(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return false;
        for (Absence gone : GONE) if (gone.law.forgets != null && gone.law.forgets.target(gone, mob, event.getNewTarget())) return true;
        return false;
    }

    @SubscribeEvent
    public static boolean onAbsenceTravel(EntityTravelToDimensionEvent event) {
        return !GONE.isEmpty() && event.getEntity() instanceof LivingEntity one && !one.level().isClientSide() && isBound(one, RootRestriction.TELEPORT);
    }

    /** A shot too fast to be found in the air a tick later. */
    @SubscribeEvent
    public static void onAbsenceShot(EntityJoinLevelEvent event) {
        if (GONE.isEmpty() || !(event.getEntity() instanceof Projectile shot) || !(event.getLevel() instanceof ServerLevel) || !(shot.getOwner() instanceof LivingEntity by)) return;
        for (Absence gone : List.copyOf(GONE)) if (gone.law.onShot != null && gone.holds(by)) gone.guarded(() -> gone.law.onShot.accept(gone, shot));
    }

    @SubscribeEvent
    public static boolean onAbsenceBlast(ExplosionEvent.Start event) {
        if (GONE.isEmpty() || event.getLevel().isClientSide()) return false;
        Explosion blast = event.getExplosion();
        for (Absence gone : GONE)
            if (gone.law.stopsBlast != null && (gone.covers(event.getLevel(), blast.center()) || gone.holds(blast.getIndirectSourceEntity())) && gone.law.stopsBlast.test(gone, blast)) return true;
        return false;
    }

    @SubscribeEvent
    public static void onAbsenceBlock(BlockEvent.NeighborNotifyEvent event) {
        if (GONE.isEmpty() || !(event.getLevel() instanceof ServerLevel level)) return;
        for (Absence gone : List.copyOf(GONE))
            if (gone.law.onBlock != null && gone.covers(level, Vec3.atCenterOf(event.getPos()))) gone.guarded(() -> gone.law.onBlock.set(gone, event.getPos(), event.getState()));
    }

    @SubscribeEvent
    public static void onAbsenceLevelUnload(LevelEvent.Unload event) {
        for (Absence gone : List.copyOf(GONE)) if (gone.sl == event.getLevel()) gone.end(Why.OWNER_GONE);
    }

    @SubscribeEvent
    public static void onAbsenceServerStops(ServerStoppingEvent event) {
        for (Absence gone : List.copyOf(GONE)) gone.end();
        BARE.clear();
    }
}
