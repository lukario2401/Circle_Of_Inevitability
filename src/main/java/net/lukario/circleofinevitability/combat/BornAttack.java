package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.particles.fx.ModelFx;
import net.lukario.circleofinevitability.status.Construct;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.util.Result;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * BornAttack: an attack comes to life and changes sides. For a god of births, a mirror with a will, a forest that defends itself. What it
 * becomes goes by what it was:
 *
 *   a shot (arrow, trident, potion...)     stops in the air, turns round and follows whoever sent it wherever they run
 *   an ability that names no element       the same: it turns and hunts its caster (only with a model: thrown(...))
 *   a flame, bolt, beam, blast, magic      a small creature of that element, with as much health as it would have done damage
 *   a blow with a weapon or a claw         does not land, and bites the hand it is in for as much
 *
 *   private static final BornAttack BORN = BornAttack.named("my_class_born")
 *           .lives(200)                                           // ticks a creature stays (default 200)
 *           .most(8)                                              // creatures one owner has at once: the oldest goes (default 8)
 *           .thrown(MY_MODEL)                                     // the look of an ability that hunts its caster (optional)
 *           .strikes((owner, target, damage) -> ...)              // how it does damage in its owner's name (default Spells.strike)
 *           .onBorn((owner, by, sl, at, rgb) -> ...)              // each attack that is born, once: a beam of ten hits is one ('by' may be null)
 *           .onCreature((creature, sl, element, ticks) -> ...)    // the creature's look: its body cannot be seen
 *           .onBite((attacker, sl) -> ...);
 *
 *   if (BORN.bear(victim, event.getSource(), event.getAmount())) return true;     // in LivingAttackEvent, cancelled when true
 *   static { BORN.whenever(one -> isAwake(one)); }                 // once: for whoever this says true, shots stop before they arrive (potions too)
 *
 * bear(...) answers false, and the attack lands, for: falls, fire underfoot, poison and other harm nobody is behind that did not fly here;
 * a friend's blow; thorns, /kill and what pierces every ward; a shot that was turned round before; harm that is an echo (PassedOn). What it does
 * is an echo itself, so two who both have this never throw one attack back and forth.
 * What an attack brings along (an effect, a push) does not come through in the tick it is born. Elements are the list ELEMENTS: one line adds
 * one. Neighbours: Maw swallows what flies, Graft sends a shot straight back once, UseWard makes a use come to nothing.
 * Not saved: after a restart a creature that is left runs out like any summon. The guide with examples: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BornAttack {

    // =========================
    // Numbers
    // =========================

    /** A shot hangs in the air for so long, then hunts for so long, at a speed (blocks a tick) between these. */
    private static final int HANGS = 10, HUNTS = 100;
    private static final double SLOWEST = 0.9, FASTEST = 4;
    /** How far before the body it stops. */
    private static final double BEFORE = 0.9;
    /** ...and so far from the body of whoever sent it at least. */
    private static final double OUTSIDE = 0.4;
    /** A creature's health is the damage, within these. It strikes for this share of it, within these. */
    private static final float LEAST_HEALTH = 2, MOST_HEALTH = 300, STRIKES_FOR = 0.25f, LEAST_BLOW = 2, MOST_BLOW = 12;
    private static final float SMALL = 0.7f, QUICK = 1.2f;
    private static final double LEASH = 64;
    private static final Identifier FED = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "born_attack_fed");

    /** The elements a creature can be of: which of Maw's elements it takes in, its colour, and what its touch does. The last is for all the rest. */
    public record Element(String id, int rgb, Set<String> from, BiConsumer<LivingEntity, ServerLevel> touch) {}

    public static final List<Element> ELEMENTS = List.of(
            new Element("fire", 0xFF8030, Set.of("fire"), (one, sl) -> one.igniteForSeconds(3)),
            new Element("lightning", 0x9FD0FF, Set.of("lightning"), (one, sl) -> one.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60))),
            new Element("frost", 0xBFE8F8, Set.of("cold", "water"), (one, sl) -> one.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1))),
            new Element("dark", 0x604878, Set.of("dark", "breath"), (one, sl) -> one.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60))),
            new Element("light", 0xFFF0A0, Set.of("light"), (one, sl) -> one.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60))),
            new Element("force", 0xF1E6CF, Set.of(), (one, sl) -> one.setDeltaMovement(one.getDeltaMovement().add(0, 0.25, 0))));

    // =========================
    // What it is like
    // =========================

    @FunctionalInterface public interface Strikes { void strike(LivingEntity owner, LivingEntity target, float damage); }
    @FunctionalInterface public interface Born { void born(LivingEntity owner, @Nullable LivingEntity by, ServerLevel sl, Vec3 at, int rgb); }
    @FunctionalInterface public interface Look { void show(Mob creature, ServerLevel sl, String element, int ticks); }

    private final String name;
    private int lives = 200, most = 8;
    private @Nullable ModelFx thrown;
    private Strikes strikes = Spells::strike;
    private Born onBorn = (owner, by, sl, at, rgb) -> {};
    private Look onCreature = (creature, sl, element, ticks) -> {};
    private BiConsumer<LivingEntity, ServerLevel> onBite = (attacker, sl) -> {};

    private BornAttack(String name) { this.name = name; }

    /** The name keeps its creatures apart from those of others. */
    public static BornAttack named(String name) { return new BornAttack(name); }
    public BornAttack lives(int ticks) { lives = Math.max(1, ticks); return this; }
    public BornAttack most(int creatures) { most = Math.max(1, creatures); return this; }
    public BornAttack thrown(ModelFx model) { thrown = model; return this; }
    public BornAttack strikes(Strikes how) { strikes = how; return this; }
    public BornAttack onBorn(Born action) { onBorn = action; return this; }
    public BornAttack onCreature(Look look) { onCreature = look; return this; }
    public BornAttack onBite(BiConsumer<LivingEntity, ServerLevel> look) { onBite = look; return this; }

    private record Always(BornAttack how, Predicate<LivingEntity> who) {}
    private static final List<Always> ALWAYS = new ArrayList<>();

    /** Once: while this says true for somebody, shots at them are born as they arrive. Blows and abilities still need bear(...) in the attack event. */
    public void whenever(Predicate<LivingEntity> who) { ALWAYS.add(new Always(this, who)); }

    // =========================
    // Bearing
    // =========================

    /** The attack that is about to land on 'owner' is born instead. False: nothing can be born of it, and it lands. */
    public boolean bear(LivingEntity owner, DamageSource source, float amount) {
        if (!(owner.level() instanceof ServerLevel sl) || !owner.isAlive() || amount <= 0 || PassedOn.now() || Spells.isPiercing(owner)) return false;
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.THORNS)) return false;
        LivingEntity by = source.getEntity() instanceof LivingEntity living ? living : null;
        if (by == owner || by != null && Spells.isFriend(owner, by)) return false;
        if (source.getDirectEntity() instanceof Projectile shot) return bear(owner, shot, amount);
        Maw.Taken taken = Maw.recognise(owner, source, amount);
        if (taken != null && taken.by() != null) by = taken.by();
        if (by != null && Spells.isFriend(owner, by)) return false;
        if (taken == null) {
            if (by == null) return false;
            if (!Spells.isSpellHit(owner) && Spells.isMelee(source, owner)) return bites(owner, by, sl, amount);
        }
        String element = taken != null ? taken.element() : elementOf(by, source, owner, sl);
        if (element.isEmpty() && thrown != null && by != null && taken != null && taken.kind() == Maw.Kind.ABILITY) return turns(owner, by, sl, source, amount);
        return creature(owner, by, sl, element, amount, WhatHit.by(source, owner), taken != null ? taken.from() : by.getEyePosition());
    }

    /** The same for a shot that is about to reach them. */
    public boolean bear(LivingEntity owner, Projectile shot) { return bear(owner, shot, Maw.recognise(shot).power()); }

    private boolean bear(LivingEntity owner, Projectile shot, float amount) {
        if (!(owner.level() instanceof ServerLevel sl) || shot.isRemoved() || Graft.grafted(shot) || shot.getOwner() == owner) return false;
        LivingEntity by = shot.getOwner() instanceof LivingEntity living ? living : null;
        if (by != null && Spells.isFriend(owner, by)) return false;
        Maw.Taken taken = Maw.recognise(shot);
        Vec3 stops = stopsAt(owner, shot);
        if (taken.kind() == Maw.Kind.SHOT && by != null && by.isAlive() && by.level() == sl) {
            if (!hunts(owner, by, sl, shot, stops)) return false;
            onBorn.born(owner, by, sl, stops, rgbOf(taken.element()));
            quiet(owner);
            return true;
        }
        WhatHit.Use use = WhatHit.of(shot);
        Maw.takeOut(shot);
        return creature(owner, by, sl, taken.element(), amount, use, stops);
    }

    /** What an ability from close by, or harm without a name, is made of. */
    private static String elementOf(LivingEntity by, DamageSource source, LivingEntity owner, ServerLevel sl) {
        Casts.Cast cast = Spells.isSpellHit(owner) ? Maw.castOf(by, sl) : null;
        return Maw.elementOf(cast != null ? cast.name() : source.getMsgId().replaceAll("([A-Z])", " $1"));
    }

    // ---------- a weapon

    private boolean bites(LivingEntity owner, LivingEntity attacker, ServerLevel sl, float amount) {
        onBorn.born(owner, attacker, sl, Graft.aimAt(attacker), ELEMENTS.getLast().rgb);
        onBite.accept(attacker, sl);
        quiet(owner);
        PassedOn.run(() -> strikes.strike(owner, attacker, amount));
        return true;
    }

    // ---------- an ability that flew here

    private boolean turns(LivingEntity owner, LivingEntity by, ServerLevel sl, DamageSource source, float amount) {
        Vec3 way = Graft.aimAt(by).subtract(Graft.aimAt(owner)).normalize(), at = Graft.aimAt(owner).add(way.scale(BEFORE + owner.getBbWidth() / 2));
        if (isFirst(owner, WhatHit.by(source, owner))) onBorn.born(owner, by, sl, at, rgbOf(""));
        quiet(owner);
        Seeker.of(thrown).windup(HANGS).life(HUNTS).burst(ParticleTypes.CRIT, 8)
                .onHit((target, where) -> PassedOn.run(() -> strikes.strike(owner, target, amount)))
                .launch(owner, sl, at, null, by);
        return true;
    }

    // ---------- a shot

    /** One shot on its way back. */
    private static final class Hunter {
        final Projectile shot;
        final LivingEntity prey;
        final double speed;
        int age;
        Vec3 last = Vec3.ZERO;

        Hunter(Projectile shot, LivingEntity prey, double speed) {
            this.shot = shot;
            this.prey = prey;
            this.speed = speed;
        }

        /** False: it is over. */
        boolean tick() {
            if (shot.isRemoved()) return false;
            boolean lost = !prey.isAlive() || prey.isRemoved() || prey.level() != shot.level() || ++age > HANGS + HUNTS;
            if (lost) {
                shot.setNoGravity(false);
                return false;
            }
            Vec3 way = Graft.aimAt(prey).subtract(shot.position());
            if (age <= HANGS || way.lengthSqr() < 1.0E-6) {
                shot.setDeltaMovement(Vec3.ZERO);
                return true;
            }
            if (age > HANGS + 2 && shot.position().distanceToSqr(last) < 1.0E-4) {                      // stuck in a wall
                shot.setNoGravity(false);
                return false;
            }
            last = shot.position();
            shot.setDeltaMovement(way.normalize().scale(speed));
            shot.hurtMarked = true;
            return true;
        }
    }

    private static final List<Hunter> HUNTERS = new ArrayList<>();

    private static Vec3 stopsAt(LivingEntity owner, Projectile shot) {
        Vec3 body = Graft.aimAt(owner), way = shot.getDeltaMovement().scale(-1);
        if (way.lengthSqr() < 1.0E-6) way = shot.position().subtract(body);
        return body.add(way.lengthSqr() < 1.0E-6 ? new Vec3(0, 1, 0) : way.normalize().scale(BEFORE + owner.getBbWidth() / 2));
    }

    /** A shot that begins inside a body never strikes it: sent from close by, it stops between the two. */
    private static Vec3 outside(LivingEntity prey, Vec3 at, LivingEntity owner) {
        AABB body = prey.getBoundingBox().inflate(OUTSIDE);
        return body.contains(at) ? body.clip(Graft.aimAt(owner), Graft.aimAt(prey)).orElse(at) : at;
    }

    private boolean hunts(LivingEntity owner, LivingEntity prey, ServerLevel sl, Projectile shot, Vec3 stops) {
        Vec3 at = outside(prey, stops, owner);
        Projectile turned = Graft.copy(sl, shot);
        if (turned == null) return false;
        double speed = Math.clamp(shot.getDeltaMovement().length(), SLOWEST, FASTEST);
        Maw.takeOut(shot);
        turned.getPersistentData().putBoolean(Graft.GRAFTED, true);
        turned.setOwner(owner);
        if (turned instanceof AbstractArrow arrow) arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        turned.setNoGravity(true);
        turned.setPos(at.x, at.y - turned.getBbHeight() / 2, at.z);
        Vec3 look = Graft.aimAt(prey).subtract(at);
        turned.shoot(look.x, look.y, look.z, (float) speed, 0);                  // it looks at whoever sent it
        turned.setDeltaMovement(Vec3.ZERO);
        if (!sl.addFreshEntity(turned)) return false;
        HUNTERS.add(new Hunter(turned, prey, speed));
        return true;
    }

    // ---------- an element

    /** A creature that is out, the use it was born of, and what its touch does. */
    private record Creature(UUID owner, long use, Mob body, Element element) {}
    private static final Map<UUID, Creature> CREATURES = new HashMap<>();

    private boolean creature(LivingEntity owner, @Nullable LivingEntity by, ServerLevel sl, String from, float amount, WhatHit.@Nullable Use use, Vec3 at) {
        quiet(owner);
        long number = use == null ? -1 : use.number();
        for (Creature one : CREATURES.values()) {
            if (number < 0 || one.use != number || !one.owner.equals(owner.getUUID()) || !one.body.isAlive()) continue;
            feed(one.body, amount);                                               // the same beam goes on
            return true;
        }
        Element element = elementNamed(from);
        Vec3 way = at.subtract(owner.position());
        Vec3 feet = Spells.freeSpotNear(owner, sl, owner.position(), way.horizontalDistanceSqr() < 1.0E-4 ? Spells.flatLook(owner) : way.multiply(1, 0, 1).normalize(), 1.5);
        if (feet == null) feet = owner.position();
        float health = Math.clamp(amount, LEAST_HEALTH, MOST_HEALTH);
        Mob body = Construct.of(EntityTypes.WOLF).health(health).damage(Math.clamp(health * STRIKES_FOR, LEAST_BLOW, MOST_BLOW)).scale(SMALL).speed(QUICK)
                .lasts(lives).leash(LEASH).limit(name, most).onEnd((made, why) -> CREATURES.remove(made.getUUID())).build(owner, sl, feet, owner.getYRot());
        onBorn.born(owner, by, sl, feet.add(0, 0.5, 0), element.rgb);
        if (body == null) return true;                                            // no room for it: it is gone all the same
        CREATURES.put(body.getUUID(), new Creature(owner.getUUID(), number, body, element));
        onCreature.show(body, sl, element.id, lives);
        if (by instanceof LivingEntity foe && foe.isAlive() && !Spells.isFriend(owner, foe)) body.setTarget(foe);
        return true;
    }

    /** The rest of the same attack makes it stronger. */
    private static void feed(Mob body, float amount) {
        AttributeInstance most = body.getAttribute(Attributes.MAX_HEALTH);
        if (most == null) return;
        AttributeModifier had = most.getModifier(FED);
        double more = Math.min(amount, MOST_HEALTH - body.getMaxHealth());
        if (more <= 0) return;
        most.removeModifier(FED);
        most.addTransientModifier(new AttributeModifier(FED, more + (had == null ? 0 : had.amount()), AttributeModifier.Operation.ADD_VALUE));
        body.setHealth(body.getHealth() + (float) more);
    }

    private static Element elementNamed(String from) {
        for (Element element : ELEMENTS) if (element.from.contains(from)) return element;
        return ELEMENTS.getLast();
    }

    private static int rgbOf(String from) { return elementNamed(from).rgb; }

    /** Which element this creature is of ("" for everybody else). */
    public static String elementOf(@Nullable LivingEntity one) {
        Creature creature = one == null ? null : CREATURES.get(one.getUUID());
        return creature == null ? "" : creature.element.id;
    }

    // ---------- once for each use

    private static final Map<UUID, Long> LAST = new HashMap<>();

    private static boolean isFirst(LivingEntity owner, WhatHit.@Nullable Use use) {
        if (use == null) return true;
        Long before = LAST.put(owner.getUUID(), use.number());
        return before == null || before != use.number();
    }

    // ---------- what comes along with it

    private static final Map<UUID, Long> QUIET = new HashMap<>();

    static {
        Spells.addMoveImmunity(BornAttack::isQuiet);
    }

    private static void quiet(LivingEntity owner) { QUIET.put(owner.getUUID(), owner.level().getGameTime()); }

    private static boolean isQuiet(LivingEntity one) {
        Long at = QUIET.isEmpty() ? null : QUIET.get(one.getUUID());
        return at != null && one.level().getGameTime() == at;
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent(priority = Priority.HIGH)
    public static void onBornShotLands(ProjectileImpactEvent event) {
        Projectile shot = event.getProjectile();
        if (ALWAYS.isEmpty() && HUNTERS.isEmpty() || shot.level().isClientSide() || shot.isRemoved() || !(event.getRayTraceResult() instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity one)) return;
        for (Hunter hunter : HUNTERS) if (hunter.shot == shot && one == shot.getOwner()) {            // it goes round whoever it serves
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
            return;
        }
        for (Always always : ALWAYS) {
            if (!always.who.test(one) || !always.how.bear(one, shot)) continue;
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
            return;
        }
    }

    @SubscribeEvent
    public static void onBornEffect(MobEffectEvent.Applicable event) {
        if (!event.getEffectInstance().getEffect().value().isBeneficial() && isQuiet(event.getEntity())) event.setResult(Result.DENY);
    }

    @SubscribeEvent
    public static void onBornTouch(LivingDamageEvent event) {
        if (CREATURES.isEmpty() || event.getAmount() <= 0 || !(event.getSource().getEntity() instanceof Mob mob) || !(event.getEntity().level() instanceof ServerLevel sl)) return;
        Creature creature = CREATURES.get(mob.getUUID());
        if (creature != null) creature.element.touch.accept(event.getEntity(), sl);
    }

    @SubscribeEvent
    public static void onBornServerTick(TickEvent.ServerTickEvent.Post event) {
        if (!HUNTERS.isEmpty()) HUNTERS.removeIf(hunter -> !hunter.tick());
        if (event.server().getTickCount() % 100 != 0) return;
        CREATURES.values().removeIf(creature -> creature.body.isRemoved() || !creature.body.isAlive());
        QUIET.clear();
        LAST.clear();
    }

    @SubscribeEvent
    public static void onBornServerStopped(ServerStoppedEvent event) {
        HUNTERS.clear();
        CREATURES.clear();
        QUIET.clear();
        LAST.clear();
    }
}
