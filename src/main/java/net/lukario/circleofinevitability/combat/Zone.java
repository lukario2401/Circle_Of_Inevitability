package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Predicate;

/**
 * A zone: a round piece of ground that keeps doing something to whoever stands in it, and knows how long each
 * of them has been there. For cursed land, a healing circle, a storm, a slowing field, an aura around a player:
 *
 *   Zone.at(ground, 8)                              // its middle on the ground, and how far it reaches (blocks)
 *           .height(5)                              // how far above the ground it still catches someone (default 4)
 *           .depth(3)                               // and how far below it (default 1.5)
 *           .lasts(300)                             // ticks (default 200)
 *           .every(10)                              // how often it acts, in ticks (default 10)
 *           .onEnter(enemy -> ...)                  // someone stepped in
 *           .onInside((enemy, ticksInside) -> ...)  // every 10 ticks, for each one in it
 *           .onLeave(enemy -> ...)                  // someone stepped out, or the zone ended with them in it
 *           .onPulse(ticksLeft -> ...)              // every 10 ticks, once: the look and the sound of it
 *           .onEnd(() -> ...)                       // its time is up, or it was closed
 *           .open(player, sl, "my_class_land");
 *
 * Every part after at(...) is optional. Build a new one for every cast (it keeps its own count), so don't
 * store one in a constant.
 *
 * WHO IT ACTS ON. The owner's enemies (Spells.isEnemy), as every other spell. For something else:
 *   .affects(entity -> !Spells.isEnemy(player, entity))     // a zone for allies. The owner is never in it;
 *                                                           // do the owner's part in onPulse if you want one
 *
 * HOW LONG THEY HAVE BEEN IN IT. 'ticksInside' starts at 0 when someone steps in and grows while they stay, so
 * a zone can get worse (or better) the longer they stay:   int step = 1 + ticksInside / 40;
 * Stepping out does not wipe it: it falls back as fast as it grew, so someone who hops out and in again is
 * where they were. .countsTo(200) stops the count at 200, so it starts falling from there.
 *
 * A ZONE THAT MOVES. Zone.around(entity, 6) has its middle at that entity's feet and goes where it goes (an
 * aura). It ends when the entity dies.
 *
 *   Zone.isOpen(player, "my_class_land")       Zone.ticksLeft(player, "my_class_land")
 *   Zone.close(player, "my_class_land");       // ends it now (its onLeave and onEnd run)
 *   Zone.ticksInside(player, "my_class_land", enemy)
 *
 * Asking from outside its beat: Zone.covers(player, name, spot) (is a spot in it), centerOf, radiusOf, ticksOpen.
 * Zone.extend(player, name, 100) makes it last 100 ticks more; Zone.closeNear(sl, spot, 24, owner -> ...) ends every
 * zone near a spot whose owner the test names (combat/Decree is a zone too, so it ends with them).
 * Zone.addShelter((zoneOwner, entity) -> ...) keeps some entities out of other players' zones altogether.
 * Zone.addEscape((owner, entity) -> ...) lets some slip a domain that has just caught them (see addEscape).
 *
 * The name tells one player's zones apart: opening one with a name that player already has open closes the old
 * one first. Start the name with your class.
 *
 * A zone ends by itself when its owner dies, logs out or goes to another dimension. It is not saved: if the
 * server stops, the zones are gone.
 *
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Zone implements Works.Work {

    /** What a zone does to one of those inside it. ticksInside: how long it has been in the zone (0 = just came in). */
    @FunctionalInterface
    public interface Inside {
        void run(LivingEntity entity, int ticksInside);
    }

    private static final class Stay {
        LivingEntity entity;
        int ticks;
        boolean inside;
    }

    /** Says whether 'entity' is sheltered from a zone 'zoneOwner' opened (see addShelter). */
    @FunctionalInterface
    public interface Shelter {
        boolean shelters(Player zoneOwner, LivingEntity entity);
    }

    private static final List<Zone> OPEN = new ArrayList<>();
    private static final List<Shelter> SHELTERS = new ArrayList<>();

    // ---------- what it is ----------

    private Vec3 spot;                      // where it lies (a zone that does not move)
    private final Entity follows;           // or the entity it goes with
    private final double radius;
    private double above = 4.0;
    private double below = 1.5;
    private int lasts = 200;
    private int every = 10;
    private int countsTo = Integer.MAX_VALUE;
    private Predicate<LivingEntity> affects = null;
    private Consumer<LivingEntity> onEnter = null;
    private Inside onInside = null;
    private Consumer<LivingEntity> onLeave = null;
    private IntConsumer onPulse = null;
    private Runnable onEnd = null;

    // ---------- while it is open ----------

    private LivingEntity owner;
    private ServerLevel level;
    private String name;
    private int age;
    private boolean closed = true;
    private final Map<UUID, Stay> stays = new HashMap<>();
    /** The cast that opened it (null: none of its owner's): what it does is that cast's doing. */
    private WhatHit.Use use;

    private Zone(Vec3 spot, Entity follows, double radius) {
        this.spot = spot;
        this.follows = follows;
        this.radius = Math.max(0.5, radius);
    }

    /** A zone lying on the ground: 'ground' is its middle, 'radius' how far it reaches. Nothing happens until .open(...). */
    public static Zone at(Vec3 ground, double radius) {
        return new Zone(ground, null, radius);
    }

    /** A zone that goes with an entity: its middle is always at that entity's feet. */
    public static Zone around(Entity entity, double radius) {
        return new Zone(entity.position(), entity, radius);
    }

    // ---------- setting it up ----------

    /** How far above its ground it still catches someone, in blocks. (It reaches 1.5 blocks below, for slopes: depth.) */
    public Zone height(double blocks) {
        this.above = Math.max(0.5, blocks);
        return this;
    }

    /** How far below its ground it still catches someone, in blocks (default 1.5): for a wide aura that goes over hills. */
    public Zone depth(double blocks) {
        this.below = Math.max(0, blocks);
        return this;
    }

    /** How long it stays, in ticks. */
    public Zone lasts(int ticks) {
        this.lasts = Math.max(1, ticks);
        return this;
    }

    /** How often it acts, in ticks: onInside for each one in it, then onPulse. */
    public Zone every(int ticks) {
        this.every = Math.max(1, ticks);
        return this;
    }

    /** The time someone has been inside is not counted past this many ticks. */
    public Zone countsTo(int ticks) {
        this.countsTo = Math.max(0, ticks);
        return this;
    }

    /** Who the zone acts on, instead of the owner's enemies. The owner themself is never one of them. */
    public Zone affects(Predicate<LivingEntity> who) {
        this.affects = who;
        return this;
    }

    /** Runs when someone steps into the zone (also for those in it when it opens). */
    public Zone onEnter(Consumer<LivingEntity> action) {
        this.onEnter = action;
        return this;
    }

    /** Runs every 'every' ticks for each one in the zone, with how long it has been there. */
    public Zone onInside(Inside action) {
        this.onInside = action;
        return this;
    }

    /** Runs when someone steps out of the zone, and for everyone still in it when it ends. */
    public Zone onLeave(Consumer<LivingEntity> action) {
        this.onLeave = action;
        return this;
    }

    /** Runs every 'every' ticks, once, with the ticks the zone has left: particles, rings, sounds. The first time at once. */
    public Zone onPulse(IntConsumer action) {
        this.onPulse = action;
        return this;
    }

    /** Runs when the zone is over, however it ended. */
    public Zone onEnd(Runnable action) {
        this.onEnd = action;
        return this;
    }

    /** Opens the zone. If this player already has one open with this name, that one is closed first. */
    public void open(LivingEntity owner, ServerLevel level, String name) {
        close(owner, name);
        this.owner = owner;
        this.level = level;
        this.name = name;
        this.age = 0;
        this.closed = false;
        WhatHit.Use now = WhatHit.now();
        this.use = now != null && now.caster().getUUID().equals(owner.getUUID()) ? now : null;
        this.stays.clear();
        OPEN.add(this);
        actSafely();                        // those standing in it are caught at once
    }

    /** Where its middle is right now. */
    public Vec3 center() {
        return follows != null ? follows.position() : spot;
    }

    /**
     * Lies somewhere else from now on, in the same world, with all it does and the time it has left. False: it goes with an entity and
     * stays there. Its look is its owner's: what onPulse draws at a fixed spot stays behind. To make it serve whoever moved it:
     * zone.reading().favour(player).
     */
    public boolean moveTo(Vec3 ground) {
        if (follows != null || closed) return false;
        spot = ground;
        return true;
    }

    // ---------- asking / stopping ----------

    public static boolean isOpen(LivingEntity owner, String name) {
        return find(owner, name) != null;
    }

    /** Ticks until the zone ends (0 = this player has no zone with this name). */
    public static int ticksLeft(LivingEntity owner, String name) {
        Zone zone = find(owner, name);
        return zone == null ? 0 : Math.max(1, zone.lasts - zone.age);
    }

    /** How long this entity has been in the zone, in ticks (0 = it is not in it, or there is no such zone). */
    public static int ticksInside(LivingEntity owner, String name, Entity entity) {
        Zone zone = find(owner, name);
        if (zone == null || entity == null) return 0;
        Stay stay = zone.stays.get(entity.getUUID());
        return stay == null || !stay.inside ? 0 : stay.ticks;
    }

    /** Where the middle of this player's zone is right now (an aura moves with its entity), or null. */
    public static Vec3 centerOf(LivingEntity owner, String name) {
        Zone zone = find(owner, name);
        return zone == null ? null : zone.center();
    }

    /** How far this player's zone reaches (0 = there is none). */
    public static double radiusOf(LivingEntity owner, String name) {
        Zone zone = find(owner, name);
        return zone == null ? 0.0 : zone.radius;
    }

    /** How long this player's zone has been open, in ticks (0 = there is none). */
    public static int ticksOpen(LivingEntity owner, String name) {
        Zone zone = find(owner, name);
        return zone == null ? 0 : zone.age;
    }

    /**
     * True if 'at' lies in this player's zone: within its radius across, and between its depth (1.5 blocks) under its
     * ground and its height above. For "is this one standing in my field" outside the zone's own beat (a hurt event, a cost).
     */
    public static boolean covers(LivingEntity owner, String name, Vec3 at) {
        Zone zone = find(owner, name);
        if (zone == null || at == null) return false;
        return zone.covers(at);
    }

    /**
     * Some entities are sheltered from other players' zones: no zone acts on them while this says true (they are
     * skipped as if they stood outside). For a pocket out of the world, a sanctuary no field can reach:
     *   Zone.addShelter((zoneOwner, entity) -> insideMyPocket(entity) && !insideMyPocket(zoneOwner));
     * Call it once (a static block). The zone's own owner is never acted on anyway.
     */
    public static void addShelter(Shelter shelter) {
        SHELTERS.add(shelter);
    }

    /** For whatever else holds a piece of ground: does a shelter keep this one out of what 'owner' does to it there. */
    public static boolean isSheltered(LivingEntity owner, LivingEntity entity) {
        if (owner instanceof Player player && owner != entity) for (Shelter shelter : SHELTERS) if (shelter.shelters(player, entity)) return true;
        return false;
    }

    /** A zone smaller than this (blocks) is a puddle, not a domain: nobody needs to escape it. */
    public static double DOMAIN = 6;

    private static final List<java.util.function.BiPredicate<LivingEntity, LivingEntity>> ESCAPES = new ArrayList<>();

    /**
     * Some slip out of a domain that has caught them (a loophole, a key to every cage): while this says true, no zone of
     * DOMAIN blocks or more, no Decree, no Enclosure and no abolished rule of that owner holds the entity. The owner may be a
     * mob. Unlike addShelter it is asked last, only for someone who stands inside and would really be held now, so a
     * rule may use itself up when it says true:
     *   Zone.addEscape((owner, entity) -> Spells.isEnemy(owner, entity) && spendMyKey(entity));
     * Call it once (a static block).
     */
    public static void addEscape(java.util.function.BiPredicate<LivingEntity, LivingEntity> escape) {
        ESCAPES.add(escape);
    }

    /** For whatever else holds a piece of ground: does this one slip out of what 'owner' does to it here. Ask it last. */
    public static boolean escapes(LivingEntity owner, LivingEntity entity) {
        if (owner == null || owner == entity) return false;
        for (var escape : ESCAPES) if (escape.test(owner, entity)) return true;
        return false;
    }

    /** The zone lasts 'ticks' longer. False if there is none. */
    public static boolean extend(LivingEntity owner, String name, int ticks) {
        Zone zone = find(owner, name);
        if (zone == null || ticks <= 0) return false;
        zone.lasts += ticks;
        return true;
    }

    /**
     * Ends every zone in 'level' whose middle lies within 'radius' of 'point' and whose owner 'whose' says true for
     * (a Quell: Order restores itself, the enemies' fields end). Returns how many ended.
     */
    public static int closeNear(ServerLevel level, Vec3 point, double radius, Predicate<LivingEntity> whose) {
        int ended = 0;
        for (Zone zone : new ArrayList<>(OPEN)) {
            if (zone.closed || zone.level != level || !whose.test(zone.owner)) continue;
            if (zone.center().distanceToSqr(point) > radius * radius) continue;
            zone.end();
            ended++;
        }
        return ended;
    }

    /** The zones closeNear would end with the same question. Ends nothing: zone.owner() says whose, zone.close() ends one. */
    public static List<Zone> near(ServerLevel level, Vec3 point, double radius, Predicate<LivingEntity> whose) {
        List<Zone> near = new ArrayList<>();
        for (Zone zone : OPEN) {
            if (!zone.closed && zone.level == level && whose.test(zone.owner) && zone.center().distanceToSqr(point) <= radius * radius) near.add(zone);
        }
        return near;
    }

    /** Whoever opened it. */
    public LivingEntity owner() {
        return owner;
    }

    /** Ends this one. False: it had ended already. */
    public boolean close() {
        if (closed) return false;
        end();
        return true;
    }

    /** Ends the zone now (its onLeave and onEnd run). Does nothing if there is none. */
    public static void close(LivingEntity owner, String name) {
        Zone zone = find(owner, name);
        if (zone != null) zone.end();
    }

    /** Advance enemy lifetimes in a weathering field; normal end callbacks run immediately on expiry. */
    /** Whatever time these owners' zones near a point have left counts 'times' over. How many there were. */
    public static int lengthenNear(ServerLevel level, Vec3 point, double radius, Predicate<LivingEntity> whose, int times) {
        List<Zone> found = near(level, point, radius, whose);
        for (Zone zone : found) zone.lasts += Math.max(0, zone.lasts - zone.age) * (times - 1);
        return found.size();
    }

    public static void ageNear(ServerLevel level, Vec3 point, double radius, java.util.function.Predicate<LivingEntity> whose, int ticks) {
        if (ticks <= 0) return;
        for (Zone zone : new ArrayList<>(OPEN)) {
            if (zone.closed || zone.level != level || !whose.test(zone.owner) || zone.center().distanceToSqr(point) > radius * radius) continue;
            zone.age += ticks;
            if (zone.age >= zone.lasts) zone.end();
        }
    }

    /** Enemy fields, walls or domes near a point lose this share (0.05 = a twentieth) of their whole time. Weathering.wear does all kinds at once. */
    public static void wearNear(ServerLevel level, Vec3 point, double radius, java.util.function.Predicate<LivingEntity> whose, float share) {
        if (share <= 0f) return;
        for (Zone zone : new ArrayList<>(OPEN)) {
            if (zone.closed || zone.level != level || !whose.test(zone.owner) || zone.center().distanceToSqr(point) > radius * radius) continue;
            zone.age += Math.max(1, Math.round(zone.lasts * share));
            if (zone.age >= zone.lasts) zone.end();
        }
    }

    private static Zone find(LivingEntity owner, String name) {
        for (Zone zone : OPEN) {
            if (!zone.closed && zone.name.equals(name) && zone.owner.getUUID().equals(owner.getUUID())) return zone;
        }
        return null;
    }

    // ---------- internals ----------

    private boolean isAffected(LivingEntity entity) {
        if ((entity == owner || entity.getUUID().equals(owner.getUUID())) && !reading.isTurned() || reading.spares(entity)) return false;
        if (!entity.isAlive() || entity.isSpectator()) return false;
        if (isSheltered(reading.side(owner), entity)) return false;
        return affects != null ? affects.test(entity) : Spells.isEnemy(owner, entity);
    }

    private void tick() {
        boolean goesOn = Spells.casterStillHere(owner, level)
                && (follows == null || (follows.isAlive() && !follows.isRemoved() && follows.level() == level));
        if (!goesOn) {
            end();
            return;
        }
        age++;
        if (age >= lasts) {
            end();
            return;
        }
        if (age % every == 0) act();
    }

    // ---------- as a work (combat/Works) ----------

    private final Works.Reading reading = new Works.Reading();

    static List<Zone> standing(ServerLevel sl) { return OPEN.stream().filter(zone -> !zone.closed && zone.level == sl).toList(); }

    @Override public String kind() { return "field"; }
    @Override public String name() { return name; }
    @Override public double radius() { return radius; }
    @Override public Works.Reading reading() { return reading; }
    @Override public void endWork() { end(); }
    /** The body of a Decree is not a field of its own, and what is smaller than DOMAIN and goes with somebody is no place. */
    @Override public boolean counts() { return !name.startsWith("decree:"); }

    @Override public boolean covers(Vec3 at) {
        Vec3 center = center();
        double dx = at.x - center.x, dz = at.z - center.z;
        return dx * dx + dz * dz <= radius * radius && at.y >= center.y - below && at.y <= center.y + above;
    }

    /** One beat of the zone: who is in it, what happens to them, then the pulse. */
    private void act() { reading.during(owner, this::beat); }

    private void beat() {
        Vec3 center = center();
        AABB box = new AABB(center.x - radius, center.y - below, center.z - radius,
                center.x + radius, center.y + above, center.z + radius);

        Set<UUID> here = new HashSet<>();
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box, this::isAffected)) {
            double dx = entity.getX() - center.x;
            double dz = entity.getZ() - center.z;
            double reach = radius + entity.getBbWidth() * 0.5;          // the edge of its body counts
            if (dx * dx + dz * dz > reach * reach) continue;
            if (radius >= DOMAIN && escapes(owner, entity)) continue;

            UUID id = entity.getUUID();
            here.add(id);
            Stay stay = stays.get(id);
            if (stay == null) {
                stay = new Stay();
                stays.put(id, stay);
            }
            stay.entity = entity;
            if (!stay.inside) {
                stay.inside = true;
                if (onEnter != null) onEnter.accept(entity);
                if (closed) return;                                     // what just ran closed the zone
            }
            if (onInside != null) onInside.run(entity, stay.ticks);
            if (closed) return;
            stay.ticks = Math.min(countsTo, stay.ticks + every);
        }

        // those who are not in it (any more): their time falls back as fast as it grew
        Iterator<Map.Entry<UUID, Stay>> iterator = stays.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Stay> entry = iterator.next();
            if (here.contains(entry.getKey())) continue;
            Stay stay = entry.getValue();
            if (stay.inside) {
                stay.inside = false;
                if (onLeave != null) onLeave.accept(stay.entity);
                if (closed) return;
            }
            stay.ticks -= every;
            if (stay.ticks <= 0) iterator.remove();
        }

        if (onPulse != null) onPulse.accept(lasts - age);
    }

    private void end() {
        if (closed) return;
        closed = true;
        OPEN.remove(this);
        try {
            if (onLeave != null) {
                for (Stay stay : stays.values()) {
                    if (stay.inside) onLeave.accept(stay.entity);
                }
            }
            if (onEnd != null) onEnd.run();
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("A zone failed while ending", e);
        }
        stays.clear();
    }

    /** One beat. If one of its parts fails, it is logged and the zone ends (the game goes on). */
    private void actSafely() {
        try {
            act();
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("A zone failed", e);
            end();
        }
    }

    private void tickSafely() {
        try {
            tick();
        } catch (Exception e) {
            CircleOfInevitability.LOGGER.error("A zone failed", e);
            end();
        }
    }

    @SubscribeEvent
    public static void onZoneLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (!(event.level() instanceof ServerLevel level)) return;
        if (OPEN.isEmpty()) return;
        // a copy: what a zone does may open or close zones
        for (Zone zone : new ArrayList<>(OPEN)) {
            if (zone.level == level && !zone.closed) WhatHit.during(zone.use, zone::tickSafely);
        }
    }

    @SubscribeEvent
    public static void onZoneLevelUnload(LevelEvent.Unload event) {
        OPEN.removeIf(zone -> zone.level == event.getLevel());
    }
}
