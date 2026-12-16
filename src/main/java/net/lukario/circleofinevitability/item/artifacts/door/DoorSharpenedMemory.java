package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.CastContext;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Echo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Sharpened Memory, the unsealed key's (KEY form) passive: what the Door remembers it now remembers sharply. A seen
 * ability cast through the key while it is in its key form hits MULTIPLIER times as hard (40% more damage).
 * Contract: /mnt/project-files/door-unsealed/CONTRACT.md.
 *
 *   DoorSharpenedMemory.cast(player, seen, strength)   // core's seen-power rows call this in place of DoorSeen.cast
 *   DoorSharpenedMemory.multiplier(player)              // MULTIPLIER in key form, 1 otherwise (for a tooltip)
 *
 * How the boost travels: cast() hands DoorSeen the strength times MULTIPLIER. DoorSeen runs the ability inside
 * Echo.weaker with that strength, and Echo carries it everywhere the ability's hits go: into what it schedules for
 * later (combat/Later), and, through this class, into the shots it fires. Echo itself only weakens hits (strength under
 * 1); this class's hurt handler is what lands a strength over 1 harder, and only for a bearer in the key form.
 *
 * So the 40% is on what the ability does with its strength: its damage, and the few powers that also scale their
 * marks or lengths by Echo's strength (God of Decay's marks, Snake of Mercury's readings) grow the same 40%. DoorSeen
 * caps a strength at 2, so a cast already at 2 cannot grow. Wild casts (strength under 1) are sharpened too: a wild
 * cast at 0.5 becomes 0.7.
 *
 * A seen cast that core started through DoorSeen.cast directly (not through here) is still caught by the fallback: a
 * hit the bearer makes while a recast runs (Casts.isCopying) of an ability the Door remembers (CastContext.id among
 * DoorSeen.seen) is sharpened on the spot. The fallback misses what that cast does later or by a shot, which is why
 * core's rows should call cast() here.
 *
 * Not sharpened: a hit outside the key form (the leggings form, a sealed key, while the form swaps), the bearer's own
 * swings and own pathway's powers, and anything at all from someone else.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DoorSharpenedMemory {

    private DoorSharpenedMemory() {}

    // =========================
    // Settings
    // =========================

    public static final float MULTIPLIER = 1.4f;           // a seen cast in the key form hits this much harder
    static final int SHARDS_EVERY = 6;                      // a victim shows the shards at most once in this many ticks
    static final String SHOT_TAG = "circle_of_inevitability_door_sharpened";

    /** Victim -> game time its shards last showed (so a ten-hit spell does not shower). */
    private static final Map<UUID, Long> SHOWN = new HashMap<>();

    // =========================
    // The cast
    // =========================

    /**
     * Casts the seen ability 's' through DoorSeen at 'strength', sharpened by MULTIPLIER while the key is in its key
     * form. Deliberate exactly as DoorSeen.cast(player, s, strength) would be (by the strength asked for, not the
     * sharpened one). True if it went off.
     */
    public static boolean cast(ServerPlayer player, DoorSeen.Seen s, float strength) {
        boolean deliberate = strength >= 1f;
        if (player == null || !DoorAmbush.keyForm(player)) return DoorSeen.cast(player, s, strength, deliberate);
        boolean went = DoorSeen.cast(player, s, sharpen(strength), deliberate);
        if (went && player.level() instanceof ServerLevel sl) DoorKeyAbilitiesFx.sharpenedCast(sl, player);
        return went;
    }

    /** The strength a seen cast at 'strength' gets in the key form. */
    static float sharpen(float strength) {
        if (!Float.isFinite(strength)) strength = 1f;
        return strength * MULTIPLIER;
    }

    /** MULTIPLIER while this player holds the key in its key form, 1 otherwise. */
    public static float multiplier(Player p) {
        return DoorAmbush.keyForm(p) ? MULTIPLIER : 1f;
    }

    // =========================
    // Events
    // =========================

    /** A shot fired by a sharpened cast keeps its sharpness (Echo only tags the weaker ones). */
    @SubscribeEvent
    public static void onDoorSharpenedMemoryShot(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Projectile shot)) return;
        float strength = Echo.strength(shot.getOwner());
        if (strength > 1f && shot.getOwner() instanceof Player) shot.getPersistentData().putFloat(SHOT_TAG, strength);
    }

    /** A sharpened cast's hits land harder. LOW: after the hits' own changes, before armour (the hurt event is pre-armour). */
    @SubscribeEvent(priority = Priority.LOW)
    public static void onDoorSharpenedMemoryHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !(victim.level() instanceof ServerLevel sl)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || p == victim) return;
        float factor = factor(p, event.getSource().getDirectEntity());
        if (factor <= 1f) return;
        event.setAmount(event.getAmount() * factor);
        long now = sl.getGameTime();
        Long last = SHOWN.get(victim.getUUID());
        if (last == null || now - last >= SHARDS_EVERY || now < last) {
            SHOWN.put(victim.getUUID(), now);
            DoorKeyAbilitiesFx.sharpened(sl, p, victim);
        }
    }

    /** How much harder this hit by p lands (1 = not at all). */
    static float factor(ServerPlayer p, Entity direct) {
        if (!DoorAmbush.keyForm(p)) return 1f;
        float strength = Echo.strength(p);
        if (direct != null && direct != p && direct.getPersistentData().contains(SHOT_TAG)) {
            strength = Math.max(strength, direct.getPersistentData().getFloatOr(SHOT_TAG, 1f));
        }
        if (strength > 1f) return Math.min(strength, DoorSeen.STRONGEST);
        // Fallback: a seen cast core ran through DoorSeen directly, sharpened while it runs.
        if (Echo.strength(p) <= 1f && rememberedRecast(p)) return MULTIPLIER;
        return 1f;
    }

    /** True while a recast of an ability the Door remembers runs for p. */
    static boolean rememberedRecast(ServerPlayer p) {
        if (!Casts.isCopying(p)) return false;
        String id = CastContext.id(p);
        if (id == null || id.isEmpty()) return false;
        try {
            for (DoorSeen.Seen s : DoorSeen.seen(p)) if (id.equals(s.abilityId())) return true;
        } catch (RuntimeException e) {
            return false;
        }
        return false;
    }

    @SubscribeEvent
    public static void onDoorSharpenedMemoryDeath(LivingDeathEvent event) {
        SHOWN.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onDoorSharpenedMemoryLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SHOWN.remove(event.getEntity().getUUID());
    }
}
