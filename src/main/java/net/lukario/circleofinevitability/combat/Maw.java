package net.lukario.circleofinevitability.combat;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobRules;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobCasting;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Maw: somebody holds a mouth open, and whatever flies at them goes in and does nothing to them: arrows and fireballs, blasts and lightning,
 * breath and beams, and the abilities of any Pathway that strike from a distance. For a mouth, a black hole in a palm, a mirror that takes
 * light, a jar for storms. It says what it took, so that the caller can keep it, count it or throw it back:
 *
 *   Maw.of(player).ticks(50)                              // how long (default 50)
 *          .allSides()                                    // default: only from the front, within ANGLE degrees of the look
 *          .takes(taken -> taken.power() < 40)            // optional: what goes in; the rest hits as ever
 *          .onTaken(taken -> ...)                         // once for each attack
 *          .onMore(taken -> ...)                          // the same attack goes on (a beam, a volley): taken.power() has grown
 *          .onClose(() -> ...)                            // however it ended
 *          .open();                                       // a new one takes the place of an old one
 *   Maw.isOpen(player)     Maw.close(player)
 *
 *   Maw.Taken what = Maw.recognise(victim, source, amount);   // for others: is this blow something that flew here? null: no
 *   Maw.Taken what = Maw.recognise(shot);                     // the same for a projectile in the air
 *   Maw.takeOut(shot);                                        // out of the world, without losing anybody's trident
 *   Maw.addUnseen(cast -> ...);                               // once: an ability that crosses no space between (a curse, a voice)
 *
 * Taken: kind SHOT (a projectile that is a thing), ENERGY (fire, lightning, light, a blast, magic) or ABILITY (it came from an ability that
 * can be cast again: cast() is it), element() ("fire", "lightning"... "" unknown), power() (what it would have done, before armour), by() (who
 * sent it, may be null), shot() (the projectile, taken out of the world), from() and name().
 *
 * How it knows: an ability strikes through combat/Spells and is known by that, not by its look, so Shot, AnimatedShot, Ray, SkyStrike and all
 * the rest are recognised alike. Whose ability it was is what is being cast at that moment, or what they cast last (combat/Casts).
 *
 * What it never takes: a blow by hand or with a weapon, an ability from closer than NEAR blocks (that is a blow), a fall, standing in fire,
 * poison, thorns, a sonic boom, and abilities that are curses or voices (UNSEEN). An ability that does no damage (a hold, a mark) is not seen
 * either; but whatever harmful effect and push comes along with a swallowed hit goes down with it.
 *
 * Players and mobs. Not saved. The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Maw {

    /** Degrees off the look that still go into a mouth that is open to the front. */
    public static double ANGLE = 75;
    /** An ability that strikes from closer than this (body to body) is a blow, not something thrown. */
    public static double NEAR = 4;
    /** How near a shot must be to be drawn in, and how many ticks ahead its path is looked at. */
    private static final double REACH = 3.5;
    private static final int AHEAD = 3;
    /** A hit counts as part of what its caster cast within so many ticks. */
    private static final int ATTRIBUTED = 200;
    /** Energy of one kind from one source within so many ticks is one attack. */
    private static final int SAME = 20;

    /** Words in an ability's name that mean it crosses no space between, and Pathways whose power is a voice. */
    private static final Set<String> UNSEEN = Set.of("curse", "cursed", "hex", "voice", "song", "whisper", "whispers", "word", "words", "speech", "sermon", "decree", "command",
            "verdict", "nightmare", "dream", "mind", "memory", "fate", "misfortune", "persuade", "prophecy", "disease", "plague");
    private static final Set<String> VOICES = Set.of("Everlasting");
    private static final List<Predicate<Casts.Cast>> UNSEEN_RULES = new ArrayList<>();

    /** The elements, the first that fits: how the words that name them begin, and their colour. */
    private record Element(String id, int rgb, List<String> words) {}

    private static final List<Element> ELEMENTS = List.of(
            new Element("lightning", 0xFF9FD0FF, List.of("lightning", "thunder", "storm", "electr", "spark")),
            new Element("fire", 0xFFFF8030, List.of("fire", "flame", "flare", "lava", "magma", "blaze", "burn", "meteor", "inferno", "ember", "pyro", "scorch")),
            new Element("light", 0xFFFFF0A0, List.of("light", "sun", "holy", "ray", "beam", "radian", "dawn", "laser", "guardian")),
            new Element("blast", 0xFFFFC060, List.of("explo", "blast", "bomb", "shell", "skull", "tnt", "creeper", "cannon", "crystal")),
            new Element("breath", 0xFFC070E0, List.of("breath")),
            new Element("cold", 0xFFBFE8F8, List.of("ice", "frost", "snow", "cold", "freez", "hail")),
            new Element("wind", 0xFFD8F0F0, List.of("wind", "gale", "gust", "tornado", "hurricane")),
            new Element("water", 0xFF5090E0, List.of("water", "wave", "tide", "rain")),
            new Element("dark", 0xFF604878, List.of("dark", "shadow", "night", "void", "abyss")));

    public enum Kind { SHOT, ENERGY, ABILITY }

    /** One thing that flew at somebody. */
    public static final class Taken {
        private final Kind kind;
        private final String element, name;
        private float power;
        private final @Nullable LivingEntity by;
        private final @Nullable Projectile shot;
        private final Casts.@Nullable Cast cast;
        private final Vec3 from;
        private long last;

        private Taken(Kind kind, String element, String name, float power, @Nullable LivingEntity by, @Nullable Projectile shot, Casts.@Nullable Cast cast, Vec3 from) {
            this.kind = kind;
            this.element = element;
            this.name = name;
            this.power = power;
            this.by = by;
            this.shot = shot;
            this.cast = cast;
            this.from = from;
        }

        public Kind kind() { return kind; }
        /** fire lightning light blast breath cold wind water dark, or "" when nothing says. */
        public String element() { return element; }
        public String name() { return name; }
        /** What it would have done to anyone, before armour; grows while the same attack goes on. */
        public float power() { return power; }
        public @Nullable LivingEntity by() { return by; }
        public @Nullable Projectile shot() { return shot; }
        public Casts.@Nullable Cast cast() { return cast; }
        public Vec3 from() { return from; }

        /** Another hit of the same attack: the same cast, or the same energy from the same one a moment ago. */
        private boolean isPartOf(Taken before, long now) {
            if (kind != before.kind || shot != null) return false;
            if (cast != null && before.cast != null) return cast.time() == before.cast.time() && cast.name().equals(before.cast.name()) && by == before.by;
            return by == before.by && element.equals(before.element) && now - before.last <= SAME;
        }
    }

    private static final Map<UUID, Maw> OPEN = new HashMap<>();
    /** What a Beyonder mob casts right now: its hits land before anyone is told of the cast. */
    private static final Map<UUID, MobAbility> CASTING = new HashMap<>();

    static {
        Spells.addMoveImmunity(one -> {
            Maw maw = OPEN.get(one.getUUID());
            return maw != null && maw.justAte();
        });
        MobCasting.addWatcher(new MobCasting.CastWatcher() {
            @Override public void before(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl) { CASTING.put(mob.getUUID(), ability); }
            @Override public void after(Mob mob, MobAbility ability, LivingEntity target, ServerLevel sl, boolean wentOff) { CASTING.remove(mob.getUUID()); }
        });
    }

    private final LivingEntity owner;
    private int ticks = 50;
    private boolean allSides;
    private Predicate<Taken> takes = taken -> true;
    private Consumer<Taken> onTaken = taken -> {}, onMore = taken -> {};
    private Runnable onClose = () -> {};

    private @Nullable ServerLevel level;
    private long until, ate = Long.MIN_VALUE / 2;
    private boolean wasBurning;
    private final Map<Taken, Taken> eaten = new LinkedHashMap<>();

    private Maw(LivingEntity owner) {
        this.owner = owner;
    }

    // =========================
    // Opening one
    // =========================

    public static Maw of(LivingEntity owner) { return new Maw(owner); }
    public Maw ticks(int ticks) { this.ticks = Math.max(1, ticks); return this; }
    public Maw allSides() { return allSides(true); }
    public Maw allSides(boolean on) { this.allSides = on; return this; }
    /** What goes in. What is refused here hits as if there were no mouth. */
    public Maw takes(Predicate<Taken> rule) { this.takes = rule; return this; }
    public Maw onTaken(Consumer<Taken> action) { this.onTaken = action; return this; }
    public Maw onMore(Consumer<Taken> action) { this.onMore = action; return this; }
    public Maw onClose(Runnable action) { this.onClose = action; return this; }

    /** False when the owner is dead or this is the client's side. */
    public boolean open() {
        if (!(owner.level() instanceof ServerLevel sl) || !owner.isAlive()) return false;
        close(owner);
        level = sl;
        until = sl.getGameTime() + ticks;
        wasBurning = owner.isOnFire();
        OPEN.put(owner.getUUID(), this);
        return true;
    }

    public static boolean isOpen(Entity entity) { return OPEN.containsKey(entity.getUUID()); }

    /** It shuts now (onClose runs). */
    public static void close(Entity entity) {
        Maw maw = OPEN.remove(entity.getUUID());
        if (maw != null) maw.onClose.run();
    }

    /** Once: abilities this says true for reach their target without crossing the space between. */
    public static void addUnseen(Predicate<Casts.Cast> rule) { UNSEEN_RULES.add(rule); }

    // =========================
    // Recognising
    // =========================

    /** A projectile, wherever it is. */
    public static Taken recognise(Projectile shot) {
        LivingEntity by = shot.getOwner() instanceof LivingEntity living ? living : null;
        String type = shot.getType().toShortString(), element = elementOf(type);
        boolean thing = shot instanceof AbstractArrow || element.isEmpty() || element.equals("cold") || element.equals("wind") || type.contains("potion");
        return new Taken(thing ? Kind.SHOT : Kind.ENERGY, thing && shot instanceof AbstractArrow ? "" : element, shot.getName().getString(), powerOf(shot), by, shot, null, shot.position());
    }

    /**
     * This shot is gone. A thrown trident is somebody's weapon: it falls to the ground here and only whoever threw it can pick it up, so a copy
     * of the shot that is sent back must not be one that can be picked up.
     */
    public static void takeOut(Projectile shot) {
        if (shot instanceof ThrownTrident trident && trident.pickup == AbstractArrow.Pickup.ALLOWED && trident.level() instanceof ServerLevel sl && !trident.isRemoved()) {
            ItemEntity falls = new ItemEntity(sl, trident.getX(), trident.getY(), trident.getZ(), trident.getWeaponItem().copy());
            if (trident.getOwner() instanceof Player owner) falls.setTarget(owner.getUUID());
            falls.setUnlimitedLifetime();
            falls.setDefaultPickUpDelay();
            sl.addFreshEntity(falls);
        }
        shot.discard();
    }

    /** Roughly what it does when it lands. */
    private static float powerOf(Projectile shot) {
        String type = shot.getType().toShortString();
        if (shot instanceof AbstractArrow) return type.contains("trident") ? 8 : Math.clamp((float) shot.getDeltaMovement().length() * 2.5f, 3, 10);
        if (type.contains("skull")) return 8;
        if (type.contains("fireball")) return type.contains("small") ? 5 : 8;
        return type.contains("snowball") || type.contains("egg") ? 1 : 4;
    }

    /** What this blow was, when it is something that flew at 'victim' from somewhere; null for a sword, a fall, a curse... */
    public static @Nullable Taken recognise(LivingEntity victim, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.THORNS) || source.is(DamageTypes.SONIC_BOOM) || !(victim.level() instanceof ServerLevel sl)) return null;
        Entity direct = source.getDirectEntity();
        LivingEntity by = source.getEntity() instanceof LivingEntity living ? living : null;
        if (by == null) by = DamageFx.abilityDealerOf(victim, source, sl);
        if (by == victim) return null;
        if (direct instanceof Projectile shot) return recognise(shot);
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            Vec3 from = source.getSourcePosition() != null ? source.getSourcePosition() : direct != null ? direct.position() : victim.position();
            Taken ability = by == null || by == direct ? null : fromAbility(by, amount, from, sl);
            return ability != null ? ability : energy("blast", "A blast", amount, by, from);
        }
        if (source.is(DamageTypeTags.IS_LIGHTNING)) return energy("lightning", "Lightning", amount, by, victim.position().add(0, 8, 0));
        if (source.is(DamageTypes.DRAGON_BREATH)) return energy("breath", "Breath", amount, by, direct != null ? direct.position() : victim.position());
        if (by == null || distance(by, victim) < NEAR) return null;
        if (Spells.isSpellHit(victim) || Spells.isPiercing(victim)) return fromAbility(by, throughRules(by, victim, amount), by.getEyePosition(), sl);
        if (!source.is(DamageTypes.INDIRECT_MAGIC) && !source.is(DamageTypes.MAGIC)) return null;
        if (direct == null && victim.hasEffect(MobEffects.POISON) && amount <= 1) return null;                    // that is the poison
        if (direct != null && direct != by) return energy("", direct.getName().getString(), amount, by, by.getEyePosition());
        Taken ability = fromAbility(by, amount, by.getEyePosition(), sl);
        if (ability != null) return ability;
        String element = elementOf(by.getType().toShortString());
        return energy(element, element.equals("light") ? "A beam" : "Magic", amount, by, by.getEyePosition());
    }

    private static Taken energy(String element, String name, float power, @Nullable LivingEntity by, Vec3 from) {
        return new Taken(Kind.ENERGY, element, name, power, by, null, null, from);
    }

    /** An ability's hit, by the ability it belongs to; null for a curse or a voice. */
    private static @Nullable Taken fromAbility(LivingEntity by, float power, Vec3 from, ServerLevel sl) {
        Casts.Cast cast = castOf(by, sl);
        if (cast == null) return energy("", "Magic", power, by, from);
        if (isUnseen(cast)) return null;
        String element = elementOf(cast.name());
        return new Taken(cast.copyable() ? Kind.ABILITY : Kind.ENERGY, element, cast.name(), power, by, null, cast.copyable() ? cast : null, from);
    }

    /** A mob's abilities do less to players (Spells.strike): what it would do to anyone else. */
    private static float throughRules(LivingEntity by, LivingEntity victim, float amount) {
        return !(by instanceof Player) && victim instanceof Player && BeyonderMobRules.DAMAGE_TO_PLAYERS > 0 ? amount / BeyonderMobRules.DAMAGE_TO_PLAYERS : amount;
    }

    private static double distance(Entity one, Entity other) {
        return Math.sqrt(one.getBoundingBox().distanceToSqr(other.getBoundingBox()));
    }

    /** Whether this ability reaches its target without anything flying there. */
    public static boolean isUnseen(Casts.Cast cast) {
        if (VOICES.contains(cast.pathway())) return true;
        for (String word : cast.name().toLowerCase(Locale.ROOT).split("[^a-z]+")) if (UNSEEN.contains(word)) return true;
        for (Predicate<Casts.Cast> rule : UNSEEN_RULES) if (rule.test(cast)) return true;
        return false;
    }

    /** "fire" for "Fireball", "" when no word says anything. */
    public static String elementOf(String text) {
        String[] words = text.toLowerCase(Locale.ROOT).split("[^a-z]+");
        for (Element element : ELEMENTS) for (String word : words) for (String begins : element.words) if (word.startsWith(begins)) return element.id;
        return "";
    }

    /** The colour of an element, or 'otherwise'. */
    public static int rgbOf(String element, int otherwise) {
        for (Element one : ELEMENTS) if (one.id.equals(element)) return one.rgb;
        return otherwise;
    }

    /** What this one is casting right now, else what they cast last (also as a copy); null when that is too long ago. */
    public static Casts.@Nullable Cast castOf(LivingEntity by, ServerLevel sl) {
        MobAbility casting = CASTING.get(by.getUUID());
        if (casting != null) return castOf(by, sl, casting);
        if (by instanceof Player player) {
            Casts.Cast now = named(player, sl, CastContext.id(player));
            if (now != null) return now;
        }
        Casts.Cast last = Casts.last(by), performed = Casts.lastPerformed(by);
        if (last == null || performed != null && performed.time() > last.time()) last = performed;
        return last == null || sl.getGameTime() - last.time() > ATTRIBUTED ? null : Devoured.original(last);
    }

    private static Casts.@Nullable Cast castOf(LivingEntity mob, ServerLevel sl, MobAbility ability) {
        AbilityWheel wheel = ability.entry().isEmpty() ? null : AbilityCatalog.wheelFor(ability.pathway(), ability.entry());
        if (wheel == null && ability.ability() == null) return null;
        return new Casts.Cast(mob.getUUID(), mob.getName().getString(), ability.pathway(), ability.key(), ability.sneak(), wheel, wheel == null ? null : wheel.entry(ability.entry()),
                ability.ability(), sl.dimension().toString(), mob.position(), sl.getGameTime());
    }

    /** The cast that CastContext names. */
    private static Casts.@Nullable Cast named(Player player, ServerLevel sl, String id) {
        String[] parts = id.split("/", 4);
        AbilityWheel wheel = null;
        AbilityWheel.Entry entry = null;
        PathwayAbilities.Ability ability = null;
        String pathway;
        int key = 0;
        boolean sneak = false;
        if (parts.length >= 3 && parts[0].equals("wheel")) {
            wheel = AbilityWheel.find(parts[1]);
            entry = wheel == null ? null : wheel.entry(id.substring(parts[0].length() + parts[1].length() + 2));
            if (entry == null) return null;
            pathway = wheel.pathway();
        } else if (parts.length == 4 && parts[0].equals("key")) {
            pathway = parts[1];
            key = Integer.parseInt(parts[2]);
            sneak = Boolean.parseBoolean(parts[3]);
            ability = PathwayAbilities.of(pathway, key);
            if (ability == null) return null;
        } else return null;
        return new Casts.Cast(player.getUUID(), player.getName().getString(), pathway, key, sneak, wheel, entry, ability, sl.dimension().toString(), player.position(), sl.getGameTime());
    }

    // =========================
    // Swallowing
    // =========================

    /** From the front (or this mouth has no back). What comes down from above falls into it as well. */
    private boolean faces(Vec3 from) {
        if (allSides) return true;
        Vec3 to = from.subtract(owner.getEyePosition());
        if (to.horizontalDistance() < 1.5 || to.y > to.horizontalDistance() * 1.5) return true;
        return Math.toDegrees(Math.acos(Math.clamp(owner.getLookAngle().normalize().dot(to.normalize()), -1, 1))) <= ANGLE;
    }

    private boolean justAte() {
        return level != null && level.getGameTime() - ate <= 1;
    }

    /** True when it went in. */
    private boolean swallow(@Nullable Taken taken) {
        if (taken == null || !faces(taken.from) || !takes.test(taken)) return false;
        long now = level.getGameTime();
        ate = now;
        taken.last = now;
        if (taken.shot != null) takeOut(taken.shot);
        for (Taken before : eaten.keySet()) {
            if (!taken.isPartOf(before, now)) continue;
            before.power += taken.power;
            before.last = now;
            onMore.accept(before);
            return true;
        }
        eaten.put(taken, taken);
        onTaken.accept(taken);
        return true;
    }

    private void tick(ServerLevel sl) {
        Vec3 middle = owner.getBoundingBox().getCenter();
        for (Projectile shot : Spells.hostileShotsAround(owner, sl, middle, REACH + owner.getBbWidth())) {
            if (Threats.shotTicks(shot.position(), shot.getDeltaMovement(), middle, AHEAD) >= 0) swallow(recognise(shot));
            if (!owner.isAlive()) return;
        }
        if (justAte() && !wasBurning && owner.isOnFire()) owner.clearFire();                      // the flames that came with it
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onMawServerTick(TickEvent.ServerTickEvent.Post event) {
        if (OPEN.isEmpty()) return;
        for (Maw maw : List.copyOf(OPEN.values())) {
            LivingEntity owner = maw.owner;
            try {
                if (!owner.isAlive() || owner.isRemoved() || owner.level() != maw.level || maw.level.getGameTime() >= maw.until) close(owner);
                else maw.tick(maw.level);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("An open maw failed", e);
                OPEN.remove(owner.getUUID(), maw);
            }
        }
    }

    /** A shot too fast to be seen coming. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onMawShotLands(ProjectileImpactEvent event) {
        if (OPEN.isEmpty() || event.getProjectile().level().isClientSide() || !(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        Maw maw = OPEN.get(hit.getEntity().getUUID());
        if (maw == null || event.getProjectile().getOwner() == maw.owner) return;
        Projectile shot = event.getProjectile();
        Taken taken = recognise(shot);
        Vec3 way = shot.getDeltaMovement();                                       // it may be past them already
        Taken came = new Taken(taken.kind, taken.element, taken.name, taken.power, taken.by, shot, null, maw.owner.getEyePosition().subtract(way.lengthSqr() < 1.0E-6 ? Vec3.ZERO : way.normalize().scale(4)));
        if (maw.swallow(came)) event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
    }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onMawAttack(LivingAttackEvent event) {
        if (OPEN.isEmpty() || event.getEntity().level().isClientSide()) return false;
        Maw maw = OPEN.get(event.getEntity().getUUID());
        if (maw == null || maw.owner != event.getEntity()) return false;
        return maw.swallow(recognise(maw.owner, event.getSource(), event.getAmount()));
    }

    /** What an attack brings along is swallowed with it. */
    @SubscribeEvent
    public static void onMawEffect(MobEffectEvent.Applicable event) {
        if (OPEN.isEmpty() || event.getEffectInstance().getEffect().value().isBeneficial()) return;
        Maw maw = OPEN.get(event.getEntity().getUUID());
        if (maw != null && maw.justAte()) event.setResult(Result.DENY);
    }

    @SubscribeEvent
    public static void onMawServerStops(ServerStoppingEvent event) {
        OPEN.clear();
        CASTING.clear();
    }
}
