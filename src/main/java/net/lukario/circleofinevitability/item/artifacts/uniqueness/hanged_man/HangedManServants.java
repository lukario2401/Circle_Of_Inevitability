package net.lukario.circleofinevitability.item.artifacts.uniqueness.hanged_man;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Projection;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * The Hanged Man's servants: a soul let out of the glove walks beside its owner as a spectral copy of the Beyonder it
 * was. It is the same kind of mob, made a Beyonder of the same Pathway and Sequence again (BeyonderMobs.make), so it
 * fights with its own body and casts its own Pathway's abilities (MobCasting), but see-through, silent and dropping
 * nothing (Projection), and on its owner's side (a Marionette summon underneath: it never targets or hurts them).
 *
 *   Mob servant = HangedManServants.release(player, soulId, type, "Hand Of Order", 7, Mode.ATTACK);
 *   HangedManServants.setMode(player, soulId, Mode.GUARD);   // stays within GUARD_RADIUS, fights only what threatens the owner
 *   HangedManServants.recall(player, soulId);                // back into the glove (its soul is kept)
 *   HangedManServants.recallAll(player);
 *   HangedManServants.servant(player, soulId) / of(player) / isOut(player, soulId)
 *   HangedManServants.isServant(entity) / soulOf(entity) / ownerOf(entity) / mode(entity)
 *
 * Attack mode is the Marionette's own targeting (what the owner hits, what hits the owner, its own fight, the nearest
 * monster). Guard mode is Marionette.guard(mob, GUARD_RADIUS).
 *
 * It dies: its soul is lost for good (the owner hears "<name>'s soul is lost", then ON_LOST runs). It is gone without
 * dying (recalled, the owner logged out, changed worlds or died, or the glove left their inventory): its soul is back
 * in the glove (ON_BACK runs). The soul list itself lives in HangedManSouls (part 1); the three hooks connect them:
 *
 *   HangedManServants.ON_LOST  = (player, soul) -> HangedManSouls.lose(...);
 *   HangedManServants.ON_BACK  = (player, soul) -> HangedManSouls.recall(...);
 *   HangedManServants.HAS_GLOVE = player -> ...;  // false: every servant goes back in
 *
 * A soul is named by a UUID that stays the same while other souls are added or lost (indices shift; ids do not).
 *
 * Its tests: HangedManServantsGameTests.
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID)
public final class HangedManServants {

    public enum Mode { ATTACK, GUARD }

    /** How close a guarding servant keeps to its owner. */
    public static double GUARD_RADIUS = 4.0;
    /** Most servants out at once for one owner (all 33 by default). */
    public static int MAX_OUT = 33;
    /** How long a servant may stay out: as good as forever (it leaves when it is recalled or its owner leaves). */
    public static final int FOREVER = Integer.MAX_VALUE / 2;
    /** Ticks between checks that every servant out is still there. */
    public static final int CHECK_EVERY = 10;

    /** Its soul is lost (the servant died). Set by the glove's core (HangedManSouls). */
    public static BiConsumer<ServerPlayer, UUID> ON_LOST = (player, soul) -> {};
    /** Its soul is back in the glove (recalled, or gone without dying). Set by the glove's core. */
    public static BiConsumer<ServerPlayer, UUID> ON_BACK = (player, soul) -> {};
    /** The player still carries the glove; false sends every servant back in. Set by the glove's core. */
    public static Predicate<Player> HAS_GLOVE = player -> true;

    private static final String TAG = "circle_of_inevitability_hanged_servant";
    private static final String OWNER = "Owner";
    private static final String SOUL = "Soul";
    private static final String MODE = "Mode";
    private static final String NAME = "Name";

    /** owner -> (soul -> servant), in the order they were let out */
    private static final Map<UUID, Map<UUID, UUID>> OUT = new HashMap<>();

    private HangedManServants() {}

    // =========================
    // API
    // =========================

    /**
     * Lets a soul out as a servant beside its owner: a spectral 'type' that is a Beyonder of 'pathway' at 'sequence'.
     * 'name' is what the owner hears it called ("Zombie", or the name the soul kept). Null if it could not come out
     * (it is already out, MAX_OUT are out, the kind is no mob, there is no room, or summons are barred here).
     */
    public static Mob release(ServerPlayer player, UUID soul, EntityType<?> type, String pathway, int sequence,
                              Component name, Mode mode) {
        if (player == null || soul == null || type == null || !(player.level() instanceof ServerLevel sl)) return null;
        if (isOut(player, soul) || of(player).size() >= MAX_OUT) return null;
        Vec3 feet = spotFor(player, sl, OUT.getOrDefault(player.getUUID(), Map.of()).size());
        float yaw = player.getYRot() + 180f;
        Mob mob = Projection.summon(sl, player, type, feet, yaw, FOREVER);
        if (mob == null) return null;
        if (pathway != null) BeyonderMobs.make(mob, pathway, sequence);   // false (no such Pathway now): it comes out as the mob it was
        CompoundTag tag = new CompoundTag();
        tag.store(OWNER, UUIDUtil.CODEC, player.getUUID());
        tag.store(SOUL, UUIDUtil.CODEC, soul);
        tag.putString(MODE, (mode == null ? Mode.ATTACK : mode).name());
        tag.putString(NAME, name == null ? type.getDescription().getString() : name.getString());
        mob.getPersistentData().put(TAG, tag);
        if (mode == Mode.GUARD) Marionette.guard(mob, GUARD_RADIUS);
        OUT.computeIfAbsent(player.getUUID(), id -> new LinkedHashMap<>()).put(soul, mob.getUUID());

        ParticleShapes.line(sl, ParticleTypes.SOUL, player.position().add(0, 1.1, 0), mob.position().add(0, mob.getBbHeight() * 0.5, 0), 4);
        sl.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY(0.5), mob.getZ(), 14, mob.getBbWidth() * 0.4, mob.getBbHeight() * 0.3, mob.getBbWidth() * 0.4, 0.02);
        sl.playSound(null, mob.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1f, 0.8f);
        return mob;
    }

    /** Sends it back into the glove; its soul is kept. False if that soul has no servant out. */
    public static boolean recall(ServerPlayer player, UUID soul) {
        Map<UUID, UUID> mine = OUT.get(player.getUUID());
        if (mine == null || !mine.containsKey(soul)) return false;
        Mob mob = servant(player, soul);
        mine.remove(soul);
        if (mine.isEmpty()) OUT.remove(player.getUUID());
        if (mob != null && mob.level() instanceof ServerLevel sl) {
            ParticleShapes.line(sl, ParticleTypes.SOUL, mob.position().add(0, mob.getBbHeight() * 0.5, 0), player.position().add(0, 1.1, 0), 4);
            sl.playSound(null, mob.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.8f, 1.3f);
            mob.getPersistentData().remove(TAG);              // gone on purpose: no death, no second "back"
            Projection.fade(mob);
            if (!mob.isRemoved()) mob.discard();
        }
        ON_BACK.accept(player, soul);
        return true;
    }

    /** Sends every servant back. Returns how many went. */
    public static int recallAll(ServerPlayer player) {
        Map<UUID, UUID> mine = OUT.get(player.getUUID());
        if (mine == null) return 0;
        int count = 0;
        for (UUID soul : new ArrayList<>(mine.keySet())) {
            if (recall(player, soul)) count++;
        }
        return count;
    }

    /** Attack or Guard. False if that soul has no servant out. */
    public static boolean setMode(ServerPlayer player, UUID soul, Mode mode) {
        Mob mob = servant(player, soul);
        if (mob == null || mode == null) return false;
        tag(mob).putString(MODE, mode.name());
        Marionette.guard(mob, mode == Mode.GUARD ? GUARD_RADIUS : 0);
        return true;
    }

    /** True while that soul has a servant out (it may be in an unloaded spot for a moment). */
    public static boolean isOut(Player player, UUID soul) {
        Map<UUID, UUID> mine = OUT.get(player.getUUID());
        return mine != null && mine.containsKey(soul);
    }

    /** The souls out right now, in the order they were let out. */
    public static List<UUID> soulsOut(Player player) {
        Map<UUID, UUID> mine = OUT.get(player.getUUID());
        return mine == null ? List.of() : List.copyOf(mine.keySet());
    }

    /** Its servant, if it is out and loaded; else null. */
    public static Mob servant(Player player, UUID soul) {
        Map<UUID, UUID> mine = OUT.get(player.getUUID());
        if (mine == null || !(player.level() instanceof ServerLevel here)) return null;
        UUID id = mine.get(soul);
        if (id == null) return null;
        for (ServerLevel sl : here.getServer().getAllLevels()) {
            if (sl.getEntity(id) instanceof Mob mob && mob.isAlive()) return mob;
        }
        return null;
    }

    /** Every servant of this player that is out and loaded. */
    public static List<Mob> of(Player player) {
        List<Mob> found = new ArrayList<>();
        for (UUID soul : soulsOut(player)) {
            Mob mob = servant(player, soul);
            if (mob != null) found.add(mob);
        }
        return found;
    }

    public static boolean isServant(Entity entity) {
        return entity != null && entity.getPersistentData().contains(TAG);
    }

    public static UUID soulOf(Entity entity) {
        return isServant(entity) ? tag(entity).read(SOUL, UUIDUtil.CODEC).orElse(null) : null;
    }

    public static UUID ownerOf(Entity entity) {
        return isServant(entity) ? tag(entity).read(OWNER, UUIDUtil.CODEC).orElse(null) : null;
    }

    public static Mode mode(Entity entity) {
        if (!isServant(entity)) return Mode.ATTACK;
        try {
            return Mode.valueOf(tag(entity).getStringOr(MODE, Mode.ATTACK.name()));
        } catch (IllegalArgumentException e) {
            return Mode.ATTACK;
        }
    }

    // =========================
    // Internals
    // =========================

    private static CompoundTag tag(Entity entity) {
        return entity.getPersistentData().getCompoundOrEmpty(TAG);
    }

    /** A fan of spots around the owner, two blocks out: the first in front, then left and right of it. */
    private static Vec3 spotFor(ServerPlayer player, ServerLevel sl, int index) {
        int side = (index % 2 == 0 ? 1 : -1) * ((index + 1) / 2);
        float yaw = player.getYRot() + side * 35f;
        double rad = Math.toRadians(yaw);
        double out = 2.0 + (index / 10) * 1.2;
        Vec3 spot = player.position().add(-Math.sin(rad) * out, 0.5, Math.cos(rad) * out);
        return Spells.groundAt(player, sl, spot);
    }

    /** It is gone without dying (or its owner is): forget it and give its soul back. */
    private static void back(ServerPlayer player, UUID soul) {
        Map<UUID, UUID> mine = OUT.get(player.getUUID());
        if (mine == null || mine.remove(soul) == null) return;
        if (mine.isEmpty()) OUT.remove(player.getUUID());
        ON_BACK.accept(player, soul);
    }

    // =========================
    // Events
    // =========================

    /** It died: its soul is lost. LOW, so a death ward (which runs first) can still undo it. */
    @SubscribeEvent(priority = Priority.LOW)
    public static void onHangedServantDeath(LivingDeathEvent event) {
        LivingEntity body = event.getEntity();
        if (!(body.level() instanceof ServerLevel sl) || !isServant(body) || body.getHealth() > 0f) return;
        UUID owner = ownerOf(body);
        UUID soul = soulOf(body);
        String name = tag(body).getStringOr(NAME, body.getType().getDescription().getString());
        body.getPersistentData().remove(TAG);
        if (owner == null || soul == null) return;
        Map<UUID, UUID> mine = OUT.get(owner);
        if (mine != null && body.getUUID().equals(mine.get(soul))) {
            mine.remove(soul);
            if (mine.isEmpty()) OUT.remove(owner);
        }
        sl.sendParticles(ParticleTypes.SOUL, body.getX(), body.getY(0.5), body.getZ(), 24, body.getBbWidth() * 0.5, body.getBbHeight() * 0.4, body.getBbWidth() * 0.5, 0.06);
        sl.playSound(null, body.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.2f, 0.5f);
        ServerPlayer player = sl.getServer().getPlayerList().getPlayer(owner);
        if (player == null) return;
        player.sendSystemMessage(Component.literal(name + "'s soul is lost"));
        ON_LOST.accept(player, soul);
    }

    /** A servant nobody counts as out any more (its owner is gone, or it was replaced) fades. Soul wisps on the rest. */
    @SubscribeEvent
    public static void onHangedServantTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl) || !isServant(mob)) return;
        if (mob.tickCount % CHECK_EVERY != 0) return;
        UUID owner = ownerOf(mob);
        UUID soul = soulOf(mob);
        Map<UUID, UUID> mine = owner == null ? null : OUT.get(owner);
        if (soul == null || mine == null || !mob.getUUID().equals(mine.get(soul))) {
            mob.getPersistentData().remove(TAG);
            Projection.fade(mob);
            if (!mob.isRemoved()) mob.discard();
            return;
        }
        if (mob.tickCount % 40 == 0) {
            sl.sendParticles(ParticleTypes.SOUL, mob.getX(), mob.getY(0.7), mob.getZ(), 1, mob.getBbWidth() * 0.3, mob.getBbHeight() * 0.2, mob.getBbWidth() * 0.3, 0.01);
        }
    }

    /** Every half second: a servant that vanished without dying gives its soul back; no glove, no servants. */
    @SubscribeEvent
    public static void onHangedServantOwnerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || OUT.isEmpty() || player.tickCount % CHECK_EVERY != 0) return;
        Map<UUID, UUID> mine = OUT.get(player.getUUID());
        if (mine == null) return;
        if (!player.isAlive() || !HAS_GLOVE.test(player)) {
            recallAll(player);
            return;
        }
        for (UUID soul : new ArrayList<>(mine.keySet())) {
            Mob mob = servant(player, soul);
            if (mob == null || !Marionette.isSummoned(mob)) {
                if (mob != null) {
                    mob.getPersistentData().remove(TAG);
                    Projection.fade(mob);
                }
                back(player, soul);
            }
        }
    }

    @SubscribeEvent
    public static void onHangedServantOwnerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) recallAll(player);
    }

    @SubscribeEvent
    public static void onHangedServantOwnerChangedWorld(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) recallAll(player);
    }

    @SubscribeEvent
    public static void onHangedServantOwnerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getHealth() <= 0f) recallAll(player);
    }
}
