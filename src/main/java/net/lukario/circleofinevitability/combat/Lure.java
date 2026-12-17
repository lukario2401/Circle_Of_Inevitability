package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * A stand-in that draws the mobs hunting its owner: an illusion, a decoy, a scapegoat, a straw man. It is a Construct
 * (an invisible, silent body that belongs to the owner) and every mob within 'radius' that is after the owner is
 * taunted onto it (status/Taunt), at once and again every second, so mobs that join the fight late are drawn too.
 * When it ends, only the taunts it gave are released (a newer taunt from someone else stays) and the mobs may choose
 * again, usually the owner.
 *
 *   Mob copy = Lure.of(EntityTypes.HUSK)
 *           .health(40).lasts(160).radius(16)            // 40 health, 8 seconds, mobs within 16 blocks of it
 *           .group("fool_illusion", 1)                   // one at a time: a new one ends the old one
 *           .onEnd((made, why) -> MyFx.pop(...))         // Construct.End: DIED, TIME, REPLACED, LEASH, OWNER_GONE, ENDED
 *           .spawn(player, sl, feet, player.getYRot());  // null if it could not stand there
 *   MyFx.body(sl, copy, 160);                            // the look is yours (ModelFx on the body)
 *
 *   Lure.isLure(entity)    Lure.drawn(copy)    Lure.ownerOf(entity)    Construct.end(copy)
 *
 * By default it stands still (no AI, no gravity) where it was made; .walks() leaves its AI on, so it wanders and
 * fights back with .damage(...). Which mobs it draws: those whose target is the owner, or .alsoDraw(rule) for more
 * (any foe of the owner nearby, say). Mobs are drawn for TAUNT_TICKS at a time and topped up every DRAW_EVERY ticks,
 * so a lure that disappears without its end running (a restart) lets them go within two seconds.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
public final class Lure {
    /** Ticks between the moments it draws again (newcomers, and the taunts topped up). */
    public static final int DRAW_EVERY = 20;
    /** How long one draw holds a mob (longer than DRAW_EVERY, so the hold never lapses while it stands). */
    public static final int TAUNT_TICKS = 40;

    /** What each live lure holds: its owner, how far it draws, and the taunts it gave (mob -> Taunt.snapshot). */
    private static final class Held {
        final UUID owner;
        final double radius;
        final Predicate<Mob> also;
        final Map<UUID, String> taunts = new HashMap<>();

        Held(UUID owner, double radius, Predicate<Mob> also) {
            this.owner = owner;
            this.radius = radius;
            this.also = also;
        }
    }

    private static final Map<UUID, Held> LURES = new LinkedHashMap<>();

    private final EntityType<? extends Mob> type;
    private float health = 20f;
    private float damage = 0f;
    private int lasts = 160;
    private double radius = 16;
    private double leash = 32;
    private String group = "lure";
    private int limit = 1;
    private boolean walks = false;
    private Predicate<Mob> also = mob -> false;
    private Construct.Ended onEnd = null;

    private Lure(EntityType<? extends Mob> type) {
        this.type = type;
    }

    /** A lure built on this vanilla mob (its size is the lure's: a husk is a person's size). */
    public static Lure of(EntityType<? extends Mob> type) {
        return new Lure(type);
    }

    public Lure health(float health) { this.health = Math.max(1f, health); return this; }
    /** What it hits for when it walks and fights back (default 0: it never hurts anyone). */
    public Lure damage(float damage) { this.damage = Math.max(0f, damage); return this; }
    /** Ticks it lasts (default 160 = 8 s). */
    public Lure lasts(int ticks) { this.lasts = Math.max(1, ticks); return this; }
    /** How far from it (blocks) mobs are drawn (default 16). */
    public Lure radius(double blocks) { this.radius = Math.max(1.0, blocks); return this; }
    /** It ends when its owner is further than this (default 32; 0: never). */
    public Lure leash(double blocks) { this.leash = Math.max(0.0, blocks); return this; }
    /** Its group and how many of them the owner may have at once (default "lure", 1). */
    public Lure group(String group, int max) { this.group = group; this.limit = Math.max(1, max); return this; }
    /** It keeps its AI and gravity: it moves, and fights back if it has damage. */
    public Lure walks() { this.walks = true; return this; }
    /** Mobs it draws besides those hunting its owner. */
    public Lure alsoDraw(Predicate<Mob> rule) { this.also = rule; return this; }
    /** Runs once when it ends, after its taunts are released. */
    public Lure onEnd(Construct.Ended action) { this.onEnd = action; return this; }

    /** Makes it at 'feet' and draws at once. Null if it could not be made there (no room, a rule refused). */
    public Mob spawn(LivingEntity owner, ServerLevel sl, Vec3 feet, float yaw) {
        Construct.Ended ended = onEnd;
        Mob made = Construct.of(type).health(health).damage(damage).lasts(lasts).leash(leash)
                .limit(group, limit)
                .onEnd((construct, why) -> {
                    release(construct);
                    if (ended != null) ended.run(construct, why);
                })
                .build(owner, sl, feet, yaw);
        if (made == null) return null;
        if (!walks) {
            made.setNoAi(true);
            made.setNoGravity(true);
            made.setDeltaMovement(Vec3.ZERO);
        }
        LURES.put(made.getUUID(), new Held(owner.getUUID(), radius, also));
        Later.repeat(sl, DRAW_EVERY, lasts + DRAW_EVERY, tick -> {
            if (!made.isAlive() || made.isRemoved() || !LURES.containsKey(made.getUUID())) return false;
            draw(sl, made);
            return true;
        });
        return made;
    }

    /** True for a live lure. */
    public static boolean isLure(Entity entity) {
        return entity != null && LURES.containsKey(entity.getUUID()) && entity.isAlive();
    }

    /** Who made it (null: not a lure). */
    public static UUID ownerOf(Entity entity) {
        Held held = entity == null ? null : LURES.get(entity.getUUID());
        return held == null ? null : held.owner;
    }

    /** The mobs it holds right now (taunted onto it and still alive). */
    public static List<Mob> drawn(Entity lure) {
        List<Mob> mobs = new ArrayList<>();
        Held held = lure == null ? null : LURES.get(lure.getUUID());
        if (held == null || !(lure.level() instanceof ServerLevel sl)) return mobs;
        for (UUID id : held.taunts.keySet())
            if (sl.getEntity(id) instanceof Mob mob && mob.isAlive() && Taunt.targetOf(mob) == lure) mobs.add(mob);
        return mobs;
    }

    /** Draws every mob around it that hunts its owner (or that alsoDraw names). How many it holds afterwards. */
    public static int draw(ServerLevel sl, Mob lure) {
        Held held = LURES.get(lure.getUUID());
        if (held == null) return 0;
        Entity owner = sl.getEntity(held.owner);
        Vec3 at = lure.position();
        double r2 = held.radius * held.radius;
        List<Mob> near = sl.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(held.radius),
                mob -> mob != lure && mob.isAlive() && mob.distanceToSqr(at) <= r2 && !Construct.isBuilt(mob));
        int holding = 0;
        for (Mob mob : near) {
            boolean ours = held.taunts.containsKey(mob.getUUID()) && Taunt.targetOf(mob) == lure;
            boolean hunts = owner != null && (mob.getTarget() == owner || Taunt.targetOf(mob) == owner);
            if (!ours && !hunts && !held.also.test(mob)) continue;
            if (Taunt.apply(mob, lure, TAUNT_TICKS)) {
                held.taunts.put(mob.getUUID(), Taunt.snapshot(mob));
                holding++;
            }
        }
        return holding;
    }

    /** Lets go of every mob it drew (only the taunts it gave) and forgets it. Its end does this by itself. */
    public static void release(LivingEntity lure) {
        Held held = LURES.remove(lure.getUUID());
        if (held == null || !(lure.level() instanceof ServerLevel sl)) return;
        for (Map.Entry<UUID, String> taunt : held.taunts.entrySet())
            if (sl.getEntity(taunt.getKey()) instanceof Mob mob) {
                Taunt.removeIf(mob, taunt.getValue());
                if (mob.getTarget() == lure) mob.setTarget(null);
            }
    }
}
