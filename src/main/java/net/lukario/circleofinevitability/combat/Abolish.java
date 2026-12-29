package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.Result;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * An abolished rule: for a while, round its owner (or a spot), one rule of the world stops holding for one side. The
 * Black Emperor's Abolish a Rule; any "this no longer applies here" power:
 *
 *   Abolish.around(player, 12)                     // follows them (Abolish.at(spot, 12): stays where it is)
 *           .rule(Abolish.Rule.FIRE)
 *           .side(Abolish.Side.THEIRS)             // OURS (default): the owner and their side are freed of the rule;
 *                                                  // THEIRS: the owner's enemies lose it (the rule turned on them)
 *           .lasts(600)                            // ticks (default 600)
 *           .onEnter(entity -> ...)                // one it now holds came in (also those inside when it opens)
 *           .onPulse(ticksLeft -> ...)             // every second, once: the look of it
 *           .onEnd(() -> ...)
 *           .open(player, sl, "my_class_abolish");
 *
 * WHAT EACH RULE MEANS                 OURS (freed of it)                      THEIRS (it is turned on them)
 *   GRAVITY      no fall damage                          weightless: they drift up (to 5 blocks) and hang there
 *   KNOCKBACK    nothing knocks them back                nothing holds them down: knocked back 3 times as far
 *   FIRE         fire and lava do not hurt them          they burn, and nothing puts them out
 *   HEALING      wounds close by themselves (1 a second) no healing at all
 *   PROJECTILES  shots pass through them                 their shots end as they are fired
 *   EFFECTS      harmful effects fall away, none take    helpful effects fall away, none take
 *
 * Asking from anywhere: Abolish.holds(entity, Rule.FIRE, Side.OURS) (is it under one now), Abolish.isOpen(owner, name),
 * Abolish.close(owner, name). Opening one with a name the owner already has closes the old one. It ends when its
 * owner dies or leaves the level. Not saved.
 *
 * A NEW RULE: add it to Rule (its title and the two lines) and give it its meaning: an event handler below that asks
 * holds(...), or a line in tick(...) for what happens every tick to those under it.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Abolish implements Works.Work {

    public enum Side { OURS, THEIRS }

    public enum Rule {
        GRAVITY("Gravity", "You and yours take no fall damage.", "Your enemies float up, weightless and helpless."),
        KNOCKBACK("Knockback", "Nothing can knock you or yours back.", "Your enemies are thrown three times as far."),
        FIRE("Fire", "Fire and lava cannot hurt you or yours.", "Your enemies burn, and nothing puts it out."),
        HEALING("Healing", "Your wounds close by themselves.", "Your enemies cannot heal at all."),
        PROJECTILES("Projectiles", "Shots pass through you and yours.", "Your enemies' shots end as they are fired."),
        EFFECTS("Effects", "Harmful effects fall away from you and yours.", "Your enemies' helpful effects fall away.");

        private final String title, ours, theirs;

        Rule(String title, String ours, String theirs) {
            this.title = title;
            this.ours = ours;
            this.theirs = theirs;
        }

        public String title() { return title; }

        /** What abolishing it means for that side. */
        public String meaning(Side side) { return side == Side.OURS ? ours : theirs; }

        /** Lower-case id ("projectiles"), for picture names. */
        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    /** How high a weightless enemy drifts above the ground beneath it. */
    public static double WEIGHTLESS_HEIGHT = 5.0;
    /** How much farther knockback throws one whose footing is abolished. */
    public static float FOOTLESS_KNOCKBACK = 3f;

    private static final List<Abolish> OPEN = new ArrayList<>();

    private final Vec3 spot;
    private final Entity follows;
    private final double radius;
    private Rule rule = Rule.GRAVITY;
    private Side side = Side.OURS;
    private int ticksLeft = 600;
    private Consumer<LivingEntity> onEnter;
    private IntConsumer onPulse;
    private Runnable onEnd;

    private LivingEntity owner;
    private ServerLevel level;
    private String name;
    private boolean closed = true;
    private int age;
    private final Set<UUID> under = new HashSet<>();

    private Abolish(Vec3 spot, Entity follows, double radius) {
        this.spot = spot;
        this.follows = follows;
        this.radius = Math.max(1, radius);
    }

    public static Abolish around(Entity entity, double radius) { return new Abolish(null, entity, radius); }

    public static Abolish at(Vec3 spot, double radius) { return new Abolish(spot, null, radius); }

    public Abolish rule(Rule rule) { this.rule = rule; return this; }

    public Abolish side(Side side) { this.side = side; return this; }

    public Abolish lasts(int ticks) { this.ticksLeft = Math.max(1, ticks); return this; }

    public Abolish onEnter(Consumer<LivingEntity> action) { this.onEnter = action; return this; }

    public Abolish onPulse(IntConsumer action) { this.onPulse = action; return this; }

    public Abolish onEnd(Runnable action) { this.onEnd = action; return this; }

    public void open(LivingEntity owner, ServerLevel level, String name) {
        close(owner, name);
        this.owner = owner;
        this.level = level;
        this.name = name;
        this.closed = false;
        OPEN.add(this);
    }

    // ---------- asking ----------

    public static boolean isOpen(LivingEntity owner, String name) { return find(owner, name) != null; }

    public static void close(LivingEntity owner, String name) {
        Abolish found = find(owner, name);
        if (found != null) found.end();
    }

    /** Every abolition of this owner ends now. How many there were. */
    public static int closeAll(LivingEntity owner) {
        List<Abolish> its = OPEN.stream().filter(a -> a.owner.getUUID().equals(owner.getUUID())).toList();
        its.forEach(Abolish::end);
        return its.size();
    }

    /** Is this entity under an abolition of 'rule' for 'side' where it stands now. */
    public static boolean holds(LivingEntity entity, Rule rule, Side side) {
        if (entity == null || OPEN.isEmpty()) return false;
        for (Abolish a : OPEN) if (a.rule == rule && a.side == side && a.covers(entity)) return true;
        return false;
    }

    public Vec3 center() { return follows != null ? follows.position() : spot; }

    public double radius() { return radius; }

    // ---------- as a work (combat/Works) ----------

    private final Works.Reading reading = new Works.Reading();

    static List<Abolish> standing(ServerLevel sl) { return OPEN.stream().filter(a -> !a.closed && a.level == sl).toList(); }

    @Override public String kind() { return "law"; }
    @Override public LivingEntity owner() { return owner; }
    @Override public String name() { return name; }
    @Override public boolean covers(Vec3 at) { return at.distanceToSqr(center()) <= radius * radius; }
    @Override public Works.Reading reading() { return reading; }
    @Override public void endWork() { end(); }

    // ---------- internals ----------

    private static Abolish find(LivingEntity owner, String name) {
        for (Abolish a : OPEN) if (!a.closed && a.name.equals(name) && a.owner.getUUID().equals(owner.getUUID())) return a;
        return null;
    }

    /** Does it hold this one: in reach, and on the side it was opened for. */
    private boolean covers(LivingEntity entity) {
        if (closed || entity.level() != level || !entity.isAlive() || entity.isSpectator() || reading.spares(entity)) return false;
        if (entity.position().distanceToSqr(center()) > radius * radius) return false;
        return reading.during(owner, () -> {
            boolean ours = Spells.isFriend(owner, entity);
            return side == Side.OURS ? ours : !ours && Spells.isEnemy(owner, entity) && !Zone.escapes(owner, entity);
        });
    }

    private void tick() {
        if (!owner.isAlive() || owner.level() != level || (follows != null && (!follows.isAlive() || follows.level() != level))) {
            end();
            return;
        }
        if (--ticksLeft <= 0) {
            end();
            return;
        }
        Vec3 c = center();
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(radius), this::covers)) {
            if (under.add(entity.getUUID()) && onEnter != null) onEnter.accept(entity);
            effect(entity);
        }
        under.removeIf(id -> !(level.getEntity(id) instanceof LivingEntity e) || !covers(e));
        if (age++ % 20 == 0 && onPulse != null) {
            try {
                onPulse.accept(ticksLeft);
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.error("An abolition's pulse failed", e);
            }
        }
    }

    /** What happens every tick to one under it (the rest is in the event handlers). */
    private void effect(LivingEntity entity) {
        switch (rule) {
            case GRAVITY -> {
                if (side == Side.OURS) {
                    entity.fallDistance = 0;
                    return;
                }
                if (entity instanceof Player player && player.isCreative()) return;
                int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, entity.getBlockX(), entity.getBlockZ());
                Vec3 v = entity.getDeltaMovement();
                double up = entity.getY() - ground < WEIGHTLESS_HEIGHT ? 0.06 : 0.0;
                entity.setDeltaMovement(v.x * 0.9, up > 0 ? Math.min(0.12, Math.max(v.y, 0) + up) : v.y * 0.3, v.z * 0.9);
                entity.hurtMarked = true;
            }
            case FIRE -> {
                if (side == Side.OURS) {
                    if (entity.isOnFire()) entity.clearFire();
                } else if (entity.getRemainingFireTicks() < 30) {
                    entity.igniteForSeconds(3);
                }
            }
            case HEALING -> {
                if (side == Side.OURS && age % 40 == 0 && entity.getHealth() < entity.getMaxHealth()) entity.heal(2f);
            }
            case EFFECTS -> {
                if (age % 10 != 0) return;
                boolean dropHelpful = side == Side.THEIRS;
                for (MobEffectInstance effect : List.copyOf(entity.getActiveEffects())) {
                    if (effect.getEffect().value().isBeneficial() == dropHelpful) entity.removeEffect(effect.getEffect());
                }
            }
            default -> { }
        }
    }

    private void end() {
        if (closed) return;
        closed = true;
        OPEN.remove(this);
        under.clear();
        if (onEnd == null) return;
        try {
            onEnd.run();
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("An abolition failed while ending", e);
        }
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onAbolishLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (OPEN.isEmpty() || !(event.level() instanceof ServerLevel sl)) return;
        for (Abolish a : new ArrayList<>(OPEN)) if (a.level == sl && !a.closed) a.tick();
    }

    @SubscribeEvent
    public static boolean onAbolishFall(LivingFallEvent event) {
        return !event.getEntity().level().isClientSide() && holds(event.getEntity(), Rule.GRAVITY, Side.OURS);
    }

    @SubscribeEvent
    public static boolean onAbolishKnockback(LivingKnockBackEvent event) {
        LivingEntity entity = event.getEntity();
        if (OPEN.isEmpty() || entity.level().isClientSide()) return false;
        if (holds(entity, Rule.KNOCKBACK, Side.OURS)) return true;
        if (holds(entity, Rule.KNOCKBACK, Side.THEIRS)) event.setStrength(event.getStrength() * FOOTLESS_KNOCKBACK);
        return false;
    }

    @SubscribeEvent
    public static boolean onAbolishAttack(LivingAttackEvent event) {
        LivingEntity entity = event.getEntity();
        if (OPEN.isEmpty() || entity.level().isClientSide()) return false;
        if (event.getSource().is(DamageTypeTags.IS_FIRE) && holds(entity, Rule.FIRE, Side.OURS)) return true;
        return event.getSource().is(DamageTypeTags.IS_PROJECTILE) && holds(entity, Rule.PROJECTILES, Side.OURS);
    }

    @SubscribeEvent
    public static boolean onAbolishHeal(LivingHealEvent event) {
        return !OPEN.isEmpty() && !event.getEntity().level().isClientSide() && holds(event.getEntity(), Rule.HEALING, Side.THEIRS);
    }

    @SubscribeEvent
    public static void onAbolishShotLands(ProjectileImpactEvent event) {
        if (OPEN.isEmpty() || event.getProjectile().level().isClientSide()
                || !(event.getRayTraceResult() instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity living)) return;
        if (holds(living, Rule.PROJECTILES, Side.OURS)) event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
    }

    @SubscribeEvent
    public static void onAbolishShot(EntityJoinLevelEvent event) {
        if (OPEN.isEmpty() || !(event.getEntity() instanceof Projectile shot) || !(event.getLevel() instanceof ServerLevel sl)) return;
        if (shot.getOwner() instanceof LivingEntity shooter && holds(shooter, Rule.PROJECTILES, Side.THEIRS))
            Later.run(sl, 1, shot::discard);
    }

    @SubscribeEvent
    public static void onAbolishEffect(MobEffectEvent.Applicable event) {
        LivingEntity entity = event.getEntity();
        if (OPEN.isEmpty() || entity.level().isClientSide()) return;
        boolean helpful = event.getEffectInstance().getEffect().value().isBeneficial();
        if (holds(entity, Rule.EFFECTS, helpful ? Side.THEIRS : Side.OURS)) event.setResult(Result.DENY);
    }

    @SubscribeEvent
    public static void onAbolishLevelUnload(LevelEvent.Unload event) {
        OPEN.removeIf(a -> a.level == event.getLevel());
    }
}
