package net.lukario.circleofinevitability.combat;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.network.CConcealPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.lukario.circleofinevitability.status.Concealment;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * A place that is a world of its own for a while: who is inside and who is outside do not see, find, strike or hunt each other. Anybody can
 * walk over its edge, both ways, and belongs to the side they are on. For a wilderness somebody unfolds, a dream, a pocket of the world.
 *
 *   Seclusion.at(center, 32).lasts(800).open(caster, sl, "my_pathway_place");
 *   Seclusion.close(caster, "my_pathway_place")   Seclusion.isOpen(caster, name)   Seclusion.covers(caster, name, at)
 *   Seclusion.isApart(one, other)       // does the edge of any such place lie between them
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

    private final Vec3 center;
    private final double radius;
    private int lasts = 200, age;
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
    }

    // =========================
    // Asking
    // =========================

    public boolean covers(Vec3 at) {
        double x = at.x - center.x, z = at.z - center.z;
        return x * x + z * z <= radius * radius && Math.abs(at.y - center.y) <= radius;
    }

    /** Does the edge of such a place lie between the two? */
    public static boolean isApart(@Nullable Entity one, @Nullable Entity other) {
        if (OPEN.isEmpty() || one == null || other == null || one == other || one.level() != other.level()) return false;
        for (Seclusion place : OPEN) if (place.level == one.level() && place.covers(one.position()) != place.covers(other.position())) return true;
        return false;
    }

    public static boolean isOpen(LivingEntity owner, String name) { return find(owner, name) != null; }

    public static boolean covers(LivingEntity owner, String name, Vec3 at) {
        Seclusion open = find(owner, name);
        return open != null && open.covers(at);
    }

    private static @Nullable Seclusion find(LivingEntity owner, String name) {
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
        stopShots();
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
            boolean inside = covers(viewer.position());
            Set<Integer> before = hidden.getOrDefault(viewer.getUUID(), Set.of()), now = new HashSet<>();
            for (LivingEntity one : near) {
                if (one == viewer || viewer.isSpectator() || covers(one.position()) == inside) continue;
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
