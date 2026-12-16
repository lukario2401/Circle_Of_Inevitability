package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The unsealed Door's PANTS form, worn as leggings and built for defense: its stats (part 5 of the unsealed Door,
 * /mnt/project-files/door-unsealed/CONTRACT.md).
 *
 *   16 armor, 10 armor toughness, 80% knockback resistance, 8 extra hearts (16 health)
 *
 * They are on only while DoorUnsealed.form(player) is PANTS (and the Door is on them), and come off the tick the form
 * changes. The modifiers are transient (Physique): never saved, so a relog, a lost Door or a new form can't leave them
 * behind. Taking the hearts off clamps health to the new top, never below one heart's worth of being alive: it cannot
 * kill. Putting them on never heals: the extra hearts start empty, so swapping back and forth gains nothing.
 *
 * A relog would otherwise cost the extra hearts' health (the game loads health before the transient hearts return),
 * so on logout the health above 20 is written down and given back when the hearts come back on the first tick after
 * login. That note is only ever read once, on that first tick, so it can't turn into a free heal later.
 *
 * Also the shared gate for the other PANTS passives in this part (DoorSlipped, DoorSteadySpirit):
 *   DoorPantsStats.wearing(player)   PANTS form, the Door on them
 *   DoorPantsStats.swapping(player)  the 1.5 s form swap (DoorUnsealed.swapping): passives rest
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DoorPantsStats {

    // ---------- the numbers (the tooltip and docs read these)
    public static final double ARMOR = 16.0;
    public static final double TOUGHNESS = 10.0;
    public static final double KNOCKBACK_RESISTANCE = 0.8;
    /** 8 hearts. */
    public static final double EXTRA_HEALTH = 16.0;
    /** Every this many ticks the stats are put right even with no change seen (a respawn, an attribute reset). */
    public static final int RECHECK_EVERY = 20;

    // ---------- one fixed id per stat (contract: AttributeModifiers keyed by a fixed id, removed when the form changes)
    public static final Identifier ARMOR_ID = Physique.id("door_unsealed_pants_armor");
    public static final Identifier TOUGHNESS_ID = Physique.id("door_unsealed_pants_toughness");
    public static final Identifier KNOCKBACK_ID = Physique.id("door_unsealed_pants_knockback");
    public static final Identifier HEALTH_ID = Physique.id("door_unsealed_pants_health");

    /** Health above the hearts-less top, written at logout and given back once at the next login. */
    static final String RELOG_HEALTH = "circle_of_inevitability_door_pants_health";

    /** Players whose stats are on now (so a change of form is caught the same tick). */
    private static final Set<UUID> APPLIED = ConcurrentHashMap.newKeySet();
    /** Players who logged in and haven't had their first tick yet. */
    private static final Set<UUID> JUST_LOGGED_IN = ConcurrentHashMap.newKeySet();

    // ---------- test hooks: players who count as wearing PANTS / as swapping, whatever DoorUnsealed says
    static final Set<UUID> TEST_PANTS = ConcurrentHashMap.newKeySet();
    static final Set<UUID> TEST_SWAPPING = ConcurrentHashMap.newKeySet();

    private DoorPantsStats() {}

    // =========================
    // The PANTS gate (shared by this part's passives)
    // =========================

    /** True while this player wears the Door in its PANTS form. */
    public static boolean wearing(Player p) {
        if (p == null) return false;
        if (TEST_PANTS.contains(p.getUUID())) return true;
        return DoorUnsealed.form(p) == DoorUnsealed.Form.PANTS && DoorUniqueness.carried(p);
    }

    /** True during the 1.5 s form swap: no passive fires then. */
    public static boolean swapping(Player p) {
        if (p == null) return false;
        if (TEST_SWAPPING.contains(p.getUUID())) return true;
        return DoorUnsealed.swapping(p);
    }

    // =========================
    // The stats
    // =========================

    /** True while the stats should be on: PANTS form and alive. */
    public static boolean active(Player p) {
        return p != null && p.isAlive() && wearing(p);
    }

    /** True if this player has the PANTS stats on right now. */
    public static boolean applied(Player p) {
        return p != null && Physique.has(p, Attributes.MAX_HEALTH, HEALTH_ID);
    }

    /**
     * Puts the stats on or takes them off to match the form now. Safe to call any time; only touches an attribute
     * when it has to change. Core may call it the moment the form changes; the tick calls it anyway.
     */
    public static void refresh(Player p) {
        if (p == null || p.level().isClientSide()) return;
        boolean want = active(p);
        keep(p, Attributes.ARMOR, ARMOR_ID, ARMOR, want);
        keep(p, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_ID, TOUGHNESS, want);
        keep(p, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_ID, KNOCKBACK_RESISTANCE, want);
        keepHealth(p, want);
        if (want) APPLIED.add(p.getUUID());
        else APPLIED.remove(p.getUUID());
    }

    /** Takes every PANTS stat off now (core can call it when the Door is sealed again or lost). */
    public static void clear(Player p) {
        if (p == null || p.level().isClientSide()) return;
        Physique.remove(p, Attributes.ARMOR, ARMOR_ID);
        Physique.remove(p, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_ID);
        Physique.remove(p, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_ID);
        keepHealth(p, false);
        APPLIED.remove(p.getUUID());
    }

    private static void keep(Player p, Holder<Attribute> attribute, Identifier id, double amount, boolean want) {
        Physique.keep(p, attribute, id, amount, AttributeModifier.Operation.ADD_VALUE, want);
    }

    /**
     * The hearts: on without healing; off with health clamped to the new top. A living player is never left at 0
     * (the top never drops below what the game itself gives, and a clamp only lowers health to that top).
     */
    private static void keepHealth(Player p, boolean want) {
        boolean had = Physique.has(p, Attributes.MAX_HEALTH, HEALTH_ID);
        Physique.keep(p, Attributes.MAX_HEALTH, HEALTH_ID, EXTRA_HEALTH, AttributeModifier.Operation.ADD_VALUE, want);
        if (!want && had && p.isAlive()) {
            float top = p.getMaxHealth();
            if (p.getHealth() > top) p.setHealth(top);
            if (p.getHealth() <= 0f) p.setHealth(Math.min(1f, top));          // never killed by losing hearts
        }
    }

    // =========================
    // Every tick
    // =========================

    /** One tick of a player (the tick event calls it; tests may too). */
    static void tick(ServerPlayer p, long now) {
        UUID id = p.getUUID();
        boolean first = JUST_LOGGED_IN.remove(id);
        boolean want = active(p);
        boolean on = APPLIED.contains(id);
        if (want != on || now % RECHECK_EVERY == 0 || first) refresh(p);
        if (first || p.getPersistentData().contains(RELOG_HEALTH)) giveBackRelogHealth(p);
    }

    /**
     * The first tick after login: if the hearts are back, give back the health they held at logout. Read once and
     * thrown away either way, so it can never heal anyone later.
     */
    static void giveBackRelogHealth(Player p) {
        CompoundTag data = p.getPersistentData();
        if (!data.contains(RELOG_HEALTH)) return;
        float saved = data.getFloatOr(RELOG_HEALTH, 0f);
        data.remove(RELOG_HEALTH);
        if (!p.isAlive() || !applied(p) || saved <= p.getHealth()) return;
        p.setHealth(Math.min(saved, p.getMaxHealth()));
    }

    /** At logout: write down health above the hearts-less top, so the next login can give it back. */
    static void rememberHealth(Player p) {
        if (!applied(p) || !p.isAlive()) return;
        float withoutHearts = (float) (p.getMaxHealth() - EXTRA_HEALTH);
        if (p.getHealth() > withoutHearts) p.getPersistentData().putFloat(RELOG_HEALTH, p.getHealth());
    }

    /** Tests: as if the player had just logged in. */
    static void markLoggedIn(Player p) {
        JUST_LOGGED_IN.add(p.getUUID());
    }

    // =========================
    // Events
    // =========================

    @SubscribeEvent
    public static void onDoorPantsTick(TickEvent.PlayerTickEvent.Post event) {
        if (event.player() instanceof ServerPlayer p) tick(p, p.level().getGameTime());
    }

    @SubscribeEvent
    public static void onDoorPantsLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            APPLIED.remove(p.getUUID());                             // transient: nothing came back with them
            JUST_LOGGED_IN.add(p.getUUID());
        }
    }

    @SubscribeEvent
    public static void onDoorPantsLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            rememberHealth(p);
            APPLIED.remove(p.getUUID());
            JUST_LOGGED_IN.remove(p.getUUID());
        }
    }

    /** A respawned player is a new body with no modifiers: the next tick puts them back if the form says so. */
    @SubscribeEvent
    public static void onDoorPantsRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            APPLIED.remove(p.getUUID());
            p.getPersistentData().remove(RELOG_HEALTH);
        }
    }

    @SubscribeEvent
    public static void onDoorPantsClone(PlayerEvent.Clone event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            APPLIED.remove(p.getUUID());
            p.getPersistentData().remove(RELOG_HEALTH);
        }
    }
}
