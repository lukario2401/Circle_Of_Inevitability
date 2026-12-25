package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Lingering;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Hatchery: an egg somebody lays somewhere, for themselves or for somebody else, and comes back out of when they are killed. A phoenix
 * nest, a cocoon, a spare body in a tank, a phylactery. It lies in the world, has health, and enemies can break it. For players and mobs:
 *
 *   static final Hatchery EGG = Hatchery.of("my_pathway_egg")          // once, in a static field: its name is saved with whoever is on the way
 *           .health(40)                                       // what it takes to break it
 *           .lasts(12000)                                     // it waits for ten minutes
 *           .hatchesIn(100).returnsWith(0.5f)                 // five seconds after the death, with half their health
 *           .waits("Hatching", 0xD9EE7A)                      // the clock by the hotbar meanwhile
 *           .onShown(egg -> MyFx.egg(egg.level(), egg.position(), egg.cracked(), egg.id()))   // every 5 seconds, and whenever it was struck
 *           .onStirs((egg, who) -> ...)                       // its owner has died
 *           .onHatched((egg, who) -> ...)                     // and stands beside it again
 *           .onGone(egg -> ...)                               // broken, too old, or another one was laid
 *           .register();
 *
 *   Hatchery.Egg egg = EGG.lay(player, friend, sl, feet);     // null: it could not lie there
 *   return EGG.takes(event.getEntity(), event.getSource());   // in your LivingDeathEvent listener. True: cancel the death
 *
 *   EGG.of(friend)      EGG.laidBy(player)      EGG.remove(egg)      Hatchery.isEgg(entity)
 *   egg.health()   egg.cracked()   egg.ticksLeft()   egg.isStirring()   egg.whoseName()
 *
 * One egg of a kind for each: a new one replaces the old one, wherever it lay. It works from any distance and out of another dimension.
 * Between the death and the hatching its owner is a spirit that nobody sees or touches and that does nothing (status/Lingering). The egg
 * can still be broken in that time, and then they are really dead. The one who laid it, its owner and their friends do it no harm.
 *
 * What it does not do: it saves from nothing that DeathSaves refuses (/kill, the void, a strike that no ward stops, a Decree against
 * resurrection). It does not ask whether another save goes first: call takes(...) last. It has no look of its own, its body is hidden.
 * Not saved: a restart forgets every egg, and whoever was on the way then comes back where they fell.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Hatchery {

    /** How often it is looked after, and shown (ticks). */
    private static final int LOOKS = 20, SHOWN = 100, HIDDEN = 60;

    private static final Map<String, Hatchery> KINDS = new HashMap<>();

    static {
        BodyKind.addRule(one -> one instanceof Shell ? BodyKind.CONSTRUCT : null);
        Spells.addAllyCheck((caster, other) -> other instanceof Shell shell && shell.egg.isSideOf(caster));
        Fallen.addBodiless(one -> one instanceof Shell);
    }

    @FunctionalInterface public interface Moment { void happens(Egg egg, LivingEntity who); }

    private final String name;
    private float health = 40, share = 0.5f;
    private int lasts = 12000, hatchesIn = 100;
    private String words = "";
    private int rgb = 0xFFFFFF;
    private Consumer<Egg> onShown = egg -> {}, onGone = egg -> {};
    private Moment onStirs = (egg, who) -> {}, onHatched = (egg, who) -> {};
    private @Nullable Lingering way;

    /** By whom they are for. */
    private final Map<UUID, Egg> eggs = new HashMap<>();

    private Hatchery(String name) {
        this.name = name;
    }

    // =========================
    // Making a kind (once, in a static field)
    // =========================

    public static Hatchery of(String name) { return new Hatchery(name); }

    public Hatchery health(float health) { this.health = Math.max(1, health); return this; }
    public Hatchery lasts(int ticks) { lasts = Math.max(1, ticks); return this; }
    public Hatchery hatchesIn(int ticks) { hatchesIn = Math.max(1, ticks); return this; }
    /** The share of their full health they come back with. */
    public Hatchery returnsWith(float share) { this.share = Math.clamp(share, 0, 1); return this; }
    /** What the clock of a player on their way says. */
    public Hatchery waits(String words, int rgb) { this.words = words; this.rgb = rgb; return this; }
    public Hatchery onShown(Consumer<Egg> look) { onShown = look; return this; }
    public Hatchery onStirs(Moment look) { onStirs = look; return this; }
    public Hatchery onHatched(Moment look) { onHatched = look; return this; }
    /** Broken, too old, removed, or replaced by a new one. Not when somebody hatched. */
    public Hatchery onGone(Consumer<Egg> look) { onGone = look; return this; }

    public Hatchery register() {
        way = Lingering.of(name).lasts(hatchesIn).returnsWith(share).shows(words, rgb)
                .only(who -> of(who) != null)
                .beside(this::shellOf)
                .onReturn((back, beside) -> hatched(back))
                .register();
        KINDS.put(name, this);
        return this;
    }

    // =========================
    // An egg
    // =========================

    /** One of them, lying somewhere. */
    public static final class Egg {
        private final Hatchery kind;
        private final UUID id = UUID.randomUUID(), layer, whose;
        private final String whoseName;
        private final ServerLevel level;
        private final Vec3 at;
        private final long until;
        private float health;
        private boolean stirring, gone;
        private @Nullable Shell shell;

        private Egg(Hatchery kind, LivingEntity layer, LivingEntity whose, ServerLevel level, Vec3 at) {
            this.kind = kind;
            this.layer = layer.getUUID();
            this.whose = whose.getUUID();
            this.whoseName = whose.getName().getString();
            this.level = level;
            this.at = at;
            this.until = level.getGameTime() + kind.lasts;
            this.health = kind.health;
        }

        public UUID id() { return id; }
        /** Who laid it, and who comes out of it. */
        public UUID layer() { return layer; }
        public UUID whose() { return whose; }
        public String whoseName() { return whoseName; }
        public ServerLevel level() { return level; }
        public Vec3 position() { return at; }
        public float health() { return health; }
        public float maxHealth() { return kind.health; }
        /** 0 (whole) to 1 (almost broken). */
        public float cracked() { return Math.clamp(1 - health / kind.health, 0, 1); }
        public int ticksLeft() { return (int) Math.max(0, until - level.getGameTime()); }
        /** Its owner has died and is on the way. */
        public boolean isStirring() { return stirring; }
        /** What a blow lands on. Null while nobody is near enough for its place to be loaded. */
        public @Nullable LivingEntity body() { return shell; }

        private boolean isSideOf(LivingEntity one) {
            if (one.getUUID().equals(layer) || one.getUUID().equals(whose)) return true;
            return isFriendOf(one, layer) || isFriendOf(one, whose);
        }

        private boolean isFriendOf(LivingEntity one, UUID other) {
            LivingEntity there = find(level, other);
            return there != null && Spells.isFriend(one, there);
        }

        /** The body stands, if anybody can see it. It is made again when its place is loaded again. */
        private void stand() {
            if (shell != null && !shell.isRemoved()) return;
            shell = null;
            if (!level.isLoaded(BlockPos.containing(at))) return;
            Shell body = new Shell(this);
            if (!level.addFreshEntity(body)) return;
            BeyonderMobs.roll(body);                            // never one of them
            BeyonderMobs.clear(body);
            body.fill(health);
            shell = body;
        }
    }

    /** Lays one there for this one. Their last one is gone. Null: nothing can lie there. */
    public @Nullable Egg lay(LivingEntity layer, LivingEntity whose, ServerLevel sl, Vec3 feet) {
        if (way == null) throw new IllegalStateException("Hatchery " + name + " was never registered");
        Egg before = eggs.get(whose.getUUID());
        if (before != null && before.stirring) return null;
        Egg egg = new Egg(this, layer, whose, sl, feet);
        egg.stand();
        if (egg.shell == null) return null;
        if (before != null) remove(before);
        eggs.put(whose.getUUID(), egg);
        safely(() -> onShown.accept(egg));
        return egg;
    }

    /** The egg that waits for this one, or null. */
    public @Nullable Egg of(Entity whose) { return eggs.get(whose.getUUID()); }

    /** Those this one has laid, for whomever. */
    public List<Egg> laidBy(Entity layer) {
        return eggs.values().stream().filter(egg -> egg.layer.equals(layer.getUUID())).toList();
    }

    public static boolean isEgg(@Nullable Entity entity) { return entity instanceof Shell; }

    /** It is gone. Whoever was on their way to it is really dead. */
    public void remove(Egg egg) {
        if (!eggs.remove(egg.whose, egg)) return;
        end(egg);
        safely(() -> onGone.accept(egg));
        if (egg.stirring && find(egg.level, egg.whose) instanceof LivingEntity spirit && way != null && way.holds(spirit) && spirit.level() instanceof ServerLevel sl) spirit.kill(sl);
    }

    private static void end(Egg egg) {
        egg.gone = true;
        if (egg.shell != null) egg.shell.discard();
        egg.shell = null;
    }

    // =========================
    // Dying, and coming out of it
    // =========================

    /** Call it from a LivingDeathEvent listener. True: they are on their way to their egg, so cancel the death. */
    public boolean takes(LivingEntity dying, @Nullable DamageSource source) {
        Egg egg = eggs.isEmpty() ? null : of(dying);
        if (egg == null || egg.stirring || way == null || !way.begin(dying, source)) return false;
        egg.stirring = true;
        safely(() -> onStirs.happens(egg, dying));
        return true;
    }

    /** Where Lingering stands them up. Its place is loaded first. */
    private @Nullable LivingEntity shellOf(LivingEntity spirit) {
        Egg egg = of(spirit);
        if (egg == null) return null;
        SafeSpots.load(egg.level, egg.at);
        egg.stand();
        return egg.shell;
    }

    private void hatched(LivingEntity back) {
        Egg egg = eggs.remove(back.getUUID());
        if (egg == null) return;
        end(egg);
        safely(() -> onHatched.happens(egg, back));
    }

    private static @Nullable LivingEntity find(ServerLevel near, UUID id) {
        ServerPlayer player = near.getServer().getPlayerList().getPlayer(id);
        if (player != null) return player;
        for (ServerLevel level : near.getServer().getAllLevels()) if (level.getEntity(id) instanceof LivingEntity one) return one;
        return null;
    }

    // =========================
    // The body
    // =========================

    /** What lies there: about as big as a barrel, never seen itself, and does nothing but take blows. */
    private static final class Shell extends PathfinderMob {
        private final Egg egg;

        Shell(Egg egg) {
            super(EntityTypes.PIG, egg.level);
            this.egg = egg;
            snapTo(egg.at.x, egg.at.y, egg.at.z, 0, 0);
            xpReward = 0;
            setNoAi(true);
            setNoGravity(true);
            setSilent(true);
            setInvisible(true);
        }

        private void fill(float health) {
            AttributeInstance most = getAttribute(Attributes.MAX_HEALTH);
            if (most != null) {
                most.removeModifiers();
                most.setBaseValue(egg.kind.health);
            }
            setHealth(health);
            HiddenBody.hide(this, HIDDEN);
        }

        @Override public void tick() {
            super.tick();
            setDeltaMovement(Vec3.ZERO);
            if (!position().equals(egg.at)) setPos(egg.at);     // thrown or pulled: it stays where it was laid
            if (egg.gone && !isRemoved()) discard();
        }

        @Override public boolean hurtServer(ServerLevel sl, DamageSource source, float amount) {
            if (egg.gone || source.getEntity() instanceof LivingEntity by && egg.isSideOf(by)) return false;
            if (!super.hurtServer(sl, source, amount)) return false;
            if (egg.gone) return true;
            egg.health = Math.max(0, getHealth());
            safely(() -> egg.kind.onShown.accept(egg));
            return true;
        }

        /** Broken. */
        @Override public void die(DamageSource source) {
            if (!egg.gone) egg.kind.remove(egg);
        }

        @Override public boolean isPushable() { return false; }
        @Override protected void pushEntities() {}
        @Override public boolean canBeLeashed() { return false; }
        @Override public void checkDespawn() {}
        @Override public boolean shouldBeSaved() { return false; }
        @Override public void heal(float amount) {}
    }

    // =========================
    // Time
    // =========================

    @SubscribeEvent
    public static void onHatcheryServerTick(TickEvent.ServerTickEvent.Post event) {
        for (Hatchery kind : KINDS.values()) if (!kind.eggs.isEmpty()) for (Egg egg : List.copyOf(kind.eggs.values())) kind.tend(egg);
    }

    private void tend(Egg egg) {
        long age = lasts - (egg.until - egg.level.getGameTime());
        if (age % LOOKS != 0) return;
        if (age >= lasts && !egg.stirring) {
            remove(egg);
            return;
        }
        egg.stand();
        if (egg.shell == null) return;
        HiddenBody.hide(egg.shell, HIDDEN);
        if (age % SHOWN == 0) safely(() -> onShown.accept(egg));
    }

    @SubscribeEvent
    public static void onHatcheryServerStops(ServerStoppingEvent event) {
        for (Hatchery kind : KINDS.values()) {
            for (Egg egg : new ArrayList<>(kind.eggs.values())) end(egg);
            kind.eggs.clear();
        }
    }

    private static void safely(Runnable run) {
        try {
            run.run();
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("The hook of an egg failed", e);
        }
    }
}
