package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.CConcealPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * A place that is a world of its own for a while: who is inside and who is outside do not see, find, strike or hunt each other. Anybody can
 * walk over its edge, both ways, and belongs to the side they are on. For a wilderness somebody unfolds, a dream, a pocket of the world.
 *
 *   Seclusion.at(center, 32).lasts(800).open(caster, sl, "my_pathway_place");
 *   Seclusion.close(caster, "my_pathway_place")   Seclusion.isOpen(caster, name)   Seclusion.covers(caster, name, at)
 *   Seclusion.isApart(one, other)       // does the edge of any such place lie between them
 *
 *   Seclusion.at(center, 12).of(List.of(caster, friend)).follows(caster).lasts(600).open(caster, sl, name);
 *           // OF NAMED ONES: only they are inside, wherever in it anybody else stands. Everybody else walks through the empty half
 *           .knownTo(one -> one == caster)      // whoever knows of it sees and reaches in (nobody in there reaches out to them)
 *           .silent()                           // no sound of those inside is heard outside
 *   place.join(one)   place.drop(one)   place.has(one)   Seclusion.find(caster, name)   Seclusion.hides(level, at)
 *
 * Across the edge: no blow, shot or spell hurts (only the void and /kill), no ability picks anybody (Spells.isEnemy, aiming, combat/Zone),
 * no mob hunts anybody, flying shots end at it, and nobody's body, armour, name or worn models are drawn for those on the other side. Friends too.
 *
 * It reaches as far up and down as to the sides. It has no look (the place itself: combat/Scenery) and holds nobody (combat/Enclosure, combat/Dome).
 * Blocks can be broken and placed across it. Any number may be open; it ends when its owner dies, leaves or changes world. Not saved.
 * The guide with examples for all of these tools: docs/SPELL_KIT.md
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class Seclusion {

    /** Whoever is this near to the edge (blocks) is told who is hidden from them. */
    public static double NEAR = 96;
    private static final int HIDE_EVERY = 5, HIDE_TICKS = 20, FORGET_EVERY = 10;

    private static final List<Seclusion> OPEN = new ArrayList<>();
    private static boolean wired;

    private Vec3 center;
    private final double radius;
    private int lasts = 200, age;
    /** Named ones only, or null: whoever stands in it is inside. */
    private @Nullable Set<UUID> named;
    private @Nullable Entity follows;
    private Predicate<LivingEntity> knows = one -> false;
    private boolean silent, unmapped;
    private LivingEntity owner;
    private ServerLevel level;
    private String name = "";
    /** Whom each player's game does not draw because of this place. */
    private final Map<UUID, Set<Integer>> hidden = new HashMap<>();

    private Seclusion(Vec3 center, double radius) {
        this.center = center;
        this.radius = radius;
    }

    public static Seclusion at(Vec3 center, double radius) { return new Seclusion(center, radius); }

    public Seclusion lasts(int ticks) { this.lasts = Math.max(1, ticks); return this; }

    /** Only these are inside, for as long as they stay within its radius. Everybody else walks through it and notices nothing. */
    public Seclusion of(Collection<? extends LivingEntity> those) {
        named = new HashSet<>();
        for (LivingEntity one : those) named.add(one.getUUID());
        return this;
    }

    /** It goes wherever this one goes. */
    public Seclusion follows(Entity whom) { this.follows = whom; return this; }

    /** Whoever knows of it sees, aims and strikes over its edge. Those on the other side do not reach them. */
    public Seclusion knownTo(Predicate<LivingEntity> who) { this.knows = who; return this; }

    /** Nobody outside hears those inside, but for those who know of it. */
    public Seclusion silent() { this.silent = true; return this; }

    /** Maps stay blank where it lies (client/mixin/HiddenOnMapsMixin). */
    public Seclusion unmapped() { this.unmapped = true; return this; }
    public boolean isUnmapped() { return unmapped; }

    public void join(LivingEntity one) { if (named != null) named.add(one.getUUID()); }
    public void drop(LivingEntity one) { if (named != null) named.remove(one.getUUID()); }
    public Vec3 center() { return center; }
    public double radius() { return radius; }
    public int ticksLeft() { return OPEN.contains(this) ? Math.max(0, lasts - age) : 0; }

    /** Is this one inside. */
    public boolean has(Entity one) { return one.level() == level && (named == null || named.contains(one.getUUID())) && covers(one.position()); }

    /** Does this place's edge keep 'other' from 'one', who looks, aims or strikes. */
    private boolean parts(Entity one, Entity other) { return has(one) != has(other) && !(one instanceof LivingEntity who && knows.test(who)); }

    /** Does any place of named ones lie over that spot: what draws maps or tells of places asks this. */
    public static @Nullable Seclusion hides(net.minecraft.world.level.Level level, Vec3 at) {
        for (Seclusion one : OPEN) if (one.named != null && one.level == level && one.covers(at)) return one;
        return null;
    }

    /** All of them that are places of named ones. */
    public static List<Seclusion> hidden(net.minecraft.world.level.Level level) { return OPEN.stream().filter(one -> one.named != null && one.level == level).toList(); }

    /** From now on. One of that name the owner has already ends first. */
    public Seclusion open(LivingEntity owner, ServerLevel sl, String name) {
        wire();
        close(owner, name);
        this.owner = owner;
        this.level = sl;
        this.name = name;
        OPEN.add(this);
        forgetEachOther();
        hide();
        return this;
    }

    /** Once: what the shared rules have to ask from now on. */
    private static void wire() {
        if (wired) return;
        wired = true;
        Spells.addSeparationCheck(Seclusion::isApart);
        Spells.addUnchoosableCheck((chooser, target) -> chooser != null && isApart(chooser, target));
        Zone.addShelter((zoneOwner, one) -> isApart(zoneOwner, one));
        Support.addBlocker((provider, receiver) -> isApart(provider, receiver));
        net.lukario.circleofinevitability.status.NoPush.addRule(one -> {
            if (!(one.level() instanceof ServerLevel)) return false;
            for (Seclusion place : OPEN) if (place.named != null && place.has(one)) return true;
            return false;
        });
    }

    // =========================
    // Asking
    // =========================

    public boolean covers(Vec3 at) {
        double x = at.x - center.x, z = at.z - center.z;
        return x * x + z * z <= radius * radius && Math.abs(at.y - center.y) <= radius;
    }

    /** Does the edge of such a place lie between the two? 'one' is who looks or acts: whoever knows of a place reaches into it. */
    public static boolean isApart(@Nullable Entity one, @Nullable Entity other) {
        if (OPEN.isEmpty() || one == null || other == null || one == other || one.level() != other.level()) return false;
        for (Seclusion place : OPEN) if (place.level == one.level() && place.parts(one, other)) return true;
        return false;
    }

    public static boolean isOpen(LivingEntity owner, String name) { return find(owner, name) != null; }

    public static boolean covers(LivingEntity owner, String name, Vec3 at) {
        Seclusion open = find(owner, name);
        return open != null && open.covers(at);
    }

    public static @Nullable Seclusion find(LivingEntity owner, String name) {
        for (Seclusion one : OPEN) if (one.name.equals(name) && one.owner.getUUID().equals(owner.getUUID())) return one;
        return null;
    }

    public static void close(LivingEntity owner, String name) {
        Seclusion open = find(owner, name);
        if (open != null) open.end();
    }

    public void end() {
        if (!OPEN.remove(this)) return;
        for (ServerPlayer viewer : level.players()) for (int id : hidden.getOrDefault(viewer.getUUID(), Set.of())) draw(viewer, id);
        hidden.clear();
    }

    // =========================
    // Upkeep
    // =========================

    private void tick() {
        if (++age >= lasts || !Spells.casterStillHere(owner, level)) {
            end();
            return;
        }
        if (follows != null && follows.level() == level) center = follows.position();
        if (named == null) stopShots();
        if (age % FORGET_EVERY == 0) forgetEachOther();
        if (age % HIDE_EVERY == 0) hide();
    }

    private AABB box(double more) { return AABB.ofSize(center, (radius + more) * 2, (radius + more) * 2, (radius + more) * 2); }

    /** A shot whose next step goes over the edge ends there, whoever sent it. */
    private void stopShots() {
        for (Projectile shot : level.getEntitiesOfClass(Projectile.class, box(8), Entity::isAlive))
            if (covers(shot.position()) != covers(shot.position().add(shot.getDeltaMovement()))) shot.discard();
    }

    /** Mobs that were hunting somebody over the edge. */
    private void forgetEachOther() {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, box(48), one -> one.getTarget() != null)) if (isApart(mob, mob.getTarget())) mob.setTarget(null);
    }

    /** Tells every player near whom not to draw, again and again for as long as it holds, and whom to draw again. */
    private void hide() {
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, box(NEAR), LivingEntity::isAlive);
        for (ServerPlayer viewer : level.players()) {
            if (!box(NEAR).contains(viewer.position())) continue;
            Set<Integer> before = hidden.getOrDefault(viewer.getUUID(), Set.of()), now = new HashSet<>();
            for (LivingEntity one : near) {
                if (one == viewer || viewer.isSpectator() || !parts(viewer, one)) continue;
                now.add(one.getId());
                PacketHandler.sendToPlayer(new CConcealPacket(one.getId(), HIDE_TICKS), viewer);
            }
            for (int id : before) if (!now.contains(id)) draw(viewer, id);
            hidden.put(viewer.getUUID(), now);
        }
    }

    /** Drawn again, unless it hides in its own way. */
    private void draw(ServerPlayer viewer, int id) {
        Entity one = level.getEntity(id);
        if (one instanceof LivingEntity living && !Concealment.isHidden(living)) PacketHandler.sendToPlayer(new CConcealPacket(id, 0), viewer);
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onSeclusionLevelTick(TickEvent.LevelTickEvent.Post event) {
        if (OPEN.isEmpty() || !(event.level() instanceof ServerLevel sl)) return;
        for (Seclusion one : List.copyOf(OPEN)) if (one.level == sl) one.tick();
    }

    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onSeclusionAttacked(LivingAttackEvent event) {
        if (OPEN.isEmpty() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        Entity by = event.getSource().getEntity() != null ? event.getSource().getEntity() : event.getSource().getDirectEntity();
        return isApart(by, event.getEntity());
    }

    /** A shot flies through whoever is in the other half. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static void onSeclusionShot(ProjectileImpactEvent event) {
        if (OPEN.isEmpty() || !(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        Projectile shot = event.getProjectile();
        if (isApart(shot.getOwner() == null ? shot : shot.getOwner(), hit.getEntity())) event.setImpactResult(ProjectileImpactEvent.ImpactResult.SKIP_ENTITY);
    }

    /** What one of them does is heard only by those who are with them. */
    @SubscribeEvent
    public static boolean onSeclusionSound(PlayLevelSoundEvent.AtEntity event) { return event.getEntity() != null && quietly(event.getEntity(), event.getEntity().position(), event); }

    @SubscribeEvent
    public static boolean onSeclusionSoundAt(PlayLevelSoundEvent.AtPosition event) { return quietly(null, event.getPosition(), event); }

    private static boolean quietly(@Nullable Entity by, Vec3 at, PlayLevelSoundEvent event) {
        if (OPEN.isEmpty() || event.getSound() == null || !(event.getLevel() instanceof ServerLevel sl)) return false;
        for (Seclusion place : OPEN) {
            if (!place.silent || place.level != sl || !place.covers(at)) continue;
            Entity maker = by != null ? by : Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, 3, 4, 3), one -> true), at);
            if (maker == null || !place.has(maker)) continue;
            double far = event.getSound().value().getRange(event.getNewVolume());
            for (ServerPlayer one : sl.players()) if (!place.parts(one, maker) && one.position().distanceTo(at) <= far)
                one.connection.send(new ClientboundSoundPacket(event.getSound(), event.getSource(), at.x, at.y, at.z, event.getNewVolume(), event.getNewPitch(), sl.getRandom().nextLong()));
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public static boolean onSeclusionTarget(LivingChangeTargetEvent event) {
        return !OPEN.isEmpty() && event.getNewTarget() != null && isApart(event.getEntity(), event.getNewTarget());
    }

    @SubscribeEvent
    public static void onSeclusionLevelUnload(LevelEvent.Unload event) {
        OPEN.removeIf(one -> one.level == event.getLevel());
    }

    @SubscribeEvent
    public static void onSeclusionServerStopped(ServerStoppedEvent event) {
        OPEN.clear();
    }
}
