package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.SafeSpots;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.StructureFinder;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.SeenBySome;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The spirits that wander at night, one or two at a time and each in its own places (Spirits says where). Only whoever is at Sequence 6 sees them
 * (status/SeenBySome), everybody else feels cold when one walks past. They leave alone whoever leaves them alone. Here is also what a creature's spirit
 * becomes in a tooth, and the souls that a Knell leaves standing.
 */
final class WildSpirits {

    /** On a mob: which of the ten it is. */
    static final String KIND = "darkness_spirit";
    static final int SEEN = 6, COMES = 200, NEAR = 48, MOST = 2, STAYS = 3600, SPEAKS = 1200, COLD = 600;
    static final float HEALTH = 24, STRIKES = 4;
    private static final double DRIFTS = .06;

    static final class Wild {
        final Mob mob;
        final SpiritsFx.Spirit spirit;
        final long until;
        /** A soul that a bell has called out of a body: it stands there asleep. */
        final boolean soul;
        Vec3 goal;

        Wild(Mob mob, SpiritsFx.Spirit spirit, long until, boolean soul) {
            this.mob = mob;
            this.spirit = spirit;
            this.until = until;
            this.soul = soul;
            this.goal = mob.position();
        }
    }

    private static final Map<UUID, Wild> WILD = new HashMap<>();
    private static final Map<UUID, Long> SPOKE = new HashMap<>(), FELT = new HashMap<>();

    /** What the spirit of a creature is like in a tooth. One more is one line; the undead are Wraiths, everything else a Shadow. */
    private static final Map<EntityType<?>, SpiritsFx.Spirit> LIKE = Map.ofEntries(Map.entry(EntityTypes.VEX, SpiritsFx.Spirit.SEVERED_HANDS), Map.entry(EntityTypes.ALLAY, SpiritsFx.Spirit.FEATHER_SPIRIT),
            Map.entry(EntityTypes.BREEZE, SpiritsFx.Spirit.FEATHER_SPIRIT), Map.entry(EntityTypes.PHANTOM, SpiritsFx.Spirit.FEATHER_SPIRIT), Map.entry(EntityTypes.BLAZE, SpiritsFx.Spirit.LAMPLIGHTER), Map.entry(EntityTypes.DROWNED, SpiritsFx.Spirit.MUD_SPIRIT),
            Map.entry(EntityTypes.BOGGED, SpiritsFx.Spirit.MUD_SPIRIT), Map.entry(EntityTypes.STRAY, SpiritsFx.Spirit.INTANGIBLE_SPIRIT), Map.entry(EntityTypes.WITHER_SKELETON, SpiritsFx.Spirit.EVIL_SPIRIT), Map.entry(EntityTypes.WITCH, SpiritsFx.Spirit.TERROR_BANSHEE),
            Map.entry(EntityTypes.ENDERMAN, SpiritsFx.Spirit.SHAPESHIFTING_SPIRIT), Map.entry(EntityTypes.VILLAGER, SpiritsFx.Spirit.LAMPLIGHTER));

    static {
        SeenBySome.kind(KIND, 20, player -> DarknessPathway.isDarkness(player, SEEN), (eyes, one) -> {
            SpiritsFx.Spirit spirit = kindOf(one);
            if (spirit != null) SpiritsFx.spirit(eyes, one, spirit, 32, DarknessPathway.tag("wild", one));
        });
        BodyKind.addRule(one -> spiritOf(one) != null ? BodyKind.SPIRIT : null);
    }

    private WildSpirits() {}

    static void init() {}

    /** Neither a Beyonder by chance, nor anything it could drop. */
    static void plain(Mob mob) {
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
    }

    /** Which of the ten this creature is, or null: it is none of them. */
    static @Nullable SpiritsFx.Spirit spiritOf(Entity one) {
        String id = one.getPersistentData().getStringOr(KIND, "");
        if (!id.isEmpty()) for (SpiritsFx.Spirit spirit : SpiritsFx.Spirit.values()) if (spirit.id.equals(id)) return spirit;
        return null;
    }

    /** What its spirit is like once it sits in a tooth. */
    static SpiritsFx.Spirit kindOf(LivingEntity one) {
        SpiritsFx.Spirit own = spiritOf(one);
        if (own != null) return own;
        SpiritsFx.Spirit like = LIKE.get(one.getType());
        return like != null ? like : BodyKind.of(one) == BodyKind.UNDEAD ? SpiritsFx.Spirit.WRAITH : SpiritsFx.Spirit.SHADOW;
    }

    static boolean isWild(Entity one) { return WILD.containsKey(one.getUUID()); }

    static boolean isSoul(Entity one) { return WILD.get(one.getUUID()) instanceof Wild wild && wild.soul; }

    static List<Mob> around(ServerLevel sl, Vec3 at, double radius) {
        List<Mob> all = new ArrayList<>();
        for (Wild one : WILD.values()) if (one.mob.level() == sl && one.mob.isAlive() && one.mob.position().distanceTo(at) <= radius) all.add(one.mob);
        return all;
    }

    // ---------- coming and going ----------

    static @Nullable Mob comes(ServerLevel sl, Vec3 at, SpiritsFx.Spirit spirit, int ticks, boolean soul) {
        Mob mob = EntityTypes.VEX.create(sl, EntitySpawnReason.EVENT);
        if (mob == null) return null;
        mob.snapTo(at.x, at.y, at.z, sl.getRandom().nextInt(360), 0);
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.getPersistentData().putString(KIND, spirit.id);
        plain(mob);
        if (mob.getAttribute(Attributes.SCALE) != null) mob.getAttribute(Attributes.SCALE).setBaseValue(2);
        if (mob.getAttribute(Attributes.MAX_HEALTH) != null) mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH + 12 * (5 - spirit.from));
        mob.setHealth(mob.getMaxHealth());
        SeenBySome.make(mob, KIND);
        if (!sl.addFreshEntity(mob)) return null;
        WILD.put(mob.getUUID(), new Wild(mob, spirit, sl.getGameTime() + ticks, soul));
        return mob;
    }

    static boolean isRuin(ServerLevel sl, BlockPos at) {
        for (var structure : sl.structureManager().getAllStructuresAt(at).keySet()) {
            var id = sl.registryAccess().lookupOrThrow(Registries.STRUCTURE).getKey(structure);
            if (id != null && !id.getPath().startsWith("village") && !id.getPath().startsWith("mineshaft")) return true;
        }
        return false;
    }

    /** Around somebody who can see them, at night: one or two at a time. */
    private static void wanders(ServerPlayer player, ServerLevel sl) {
        if (!net.lukario.circleofinevitability.Config.darknessSpiritsWander || around(sl, player.position(), NEAR + 16).size() >= MOST) return;
        Vec3 spot = SafeSpots.randomStandSpot(sl, player.position(), 14, 30, sl.getRandom());
        if (spot == null) return;
        BlockPos at = BlockPos.containing(spot);
        List<Spirits.One> here = new ArrayList<>();
        boolean night = Night.hour(sl) > 0;
        for (Spirits.One one : Spirits.ALL.values()) if ((night || one.always) && DarknessPathway.isDarkness(player, one.look.from + 1) && one.lives.test(sl, at)) here.add(one);
        if (here.isEmpty()) return;
        comes(sl, spot.add(0, .2, 0), here.get(sl.getRandom().nextInt(here.size())).look, STAYS, false);
    }

    static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        if (now % 20 == 0) for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (now % COMES == 0 && DarknessPathway.isDarkness(player, SEEN) && !player.isSpectator()) wanders(player, player.level());
            if (!WILD.isEmpty()) meets(player, player.level());
        }
        if (WILD.isEmpty()) return;
        for (Wild one : List.copyOf(WILD.values())) {
            Mob mob = one.mob;
            if (!mob.isAlive() || mob.isRemoved()) {
                WILD.remove(mob.getUUID());
                continue;
            }
            ServerLevel sl = (ServerLevel) mob.level();
            if (sl.getGameTime() >= one.until || now % 100 == 0 && sl.getNearestPlayer(mob, 96) == null) {
                goes(mob);
                continue;
            }
            if (!one.soul && !Sleepers.isAsleep(mob)) drifts(one, sl, now);
        }
    }

    static void goes(Mob mob) {
        WILD.remove(mob.getUUID());
        List<ServerPlayer> seers = SeenBySome.seers(mob, 64);
        if (!seers.isEmpty()) SpiritsFx.spiritFades(Eyes.only((ServerLevel) mob.level(), seers), mob.position().add(0, 1, 0));
        mob.discard();
    }

    /** It walks from here to there. Struck, it strikes back; before a Knight of Misfortune it stands still and bows. */
    private static void drifts(Wild one, ServerLevel sl, int now) {
        Mob mob = one.mob;
        for (ServerPlayer player : sl.players()) {
            if (player.distanceTo(mob) > 16) continue;
            if (Provoked.within(mob, player, 300) && !Requiem.atPeace(mob, player)) {
                Vec3 way = player.position().subtract(mob.position());
                Spells.faceNow(mob, player.getEyePosition());
                if (way.length() > 1.6) mob.setPos(mob.position().add(way.normalize().scale(DRIFTS * 3)));
                else if (now % 30 == 0) {
                    player.hurtServer(sl, sl.damageSources().mobAttack(mob), STRIKES);
                    SpiritsFx.spiritSounds(Eyes.all(sl), mob.position(), one.spirit, 1);
                    if (one.spirit == SpiritsFx.Spirit.TERROR_BANSHEE) Moods.horror(mob, player, 40);
                }
                return;
            }
            if (DarknessPathway.isDarkness(player, 1) && player.distanceTo(mob) < 8) {
                Spells.faceNow(mob, player.position());
                return;
            }
        }
        Vec3 way = one.goal.subtract(mob.position());
        if (way.length() < .5 || now % 300 == 0) {
            Vec3 spot = SafeSpots.randomStandSpot(sl, mob.position(), 3, 10, sl.getRandom());
            one.goal = spot == null ? mob.position() : spot.add(0, .2, 0);
            return;
        }
        Vec3 step = way.normalize().scale(DRIFTS);
        Spells.faceNow(mob, mob.getEyePosition().add(step.scale(20)));
        mob.setPos(mob.position().add(step));
    }

    /** Whoever does not see it feels cold. Whoever does, from Sequence 4 on hears what it says. */
    private static void meets(ServerPlayer player, ServerLevel sl) {
        List<Mob> near = around(sl, player.position(), 5);
        if (near.isEmpty()) return;
        long now = sl.getGameTime();
        if (!DarknessPathway.isDarkness(player, SEEN)) {
            if (FELT.getOrDefault(player.getUUID(), 0L) > now) return;
            FELT.put(player.getUUID(), now + COLD);
            player.sendOverlayMessage(Component.literal("You feel cold."));
            return;
        }
        if (!DarknessPathway.isDarkness(player, 4) || SPOKE.getOrDefault(player.getUUID(), 0L) > now || isSoul(near.getFirst())) return;
        SPOKE.put(player.getUUID(), now + SPEAKS);
        BlockEntity hidden = hidden(player, sl);
        SpiritsFx.spiritSounds(Eyes.only(player), near.getFirst().position(), kindOf(near.getFirst()), .6f);
        String name = kindOf(near.getFirst()).title;
        if (hidden == null) {
            player.sendSystemMessage(Component.literal(name + ": \"Nothing lies hidden here.\""));
            return;
        }
        Vec3 at = Vec3.atCenterOf(hidden.getBlockPos());
        int down = (int) Math.round(player.getY() - at.y);
        player.sendSystemMessage(Component.literal(name + ": \"" + (hidden instanceof SpawnerBlockEntity ? "Something is born again and again" : "Something lies in the dark") + ", " + Math.round(at.subtract(player.position()).horizontalDistance()) + " steps to the "
                + StructureFinder.direction(player.position(), at) + (Math.abs(down) < 3 ? "" : ", " + Math.abs(down) + (down > 0 ? " below you" : " above you")) + ".\""));
    }

    /** The nearest chest, barrel or spawner in the dark within 64 blocks. */
    private static @Nullable BlockEntity hidden(ServerPlayer player, ServerLevel sl) {
        BlockEntity best = null;
        int cx = player.blockPosition().getX() >> 4, cz = player.blockPosition().getZ() >> 4;
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            var chunk = sl.getChunkSource().getChunkNow(cx + x, cz + z);
            if (chunk == null) continue;
            for (BlockEntity one : chunk.getBlockEntities().values()) {
                if (!(one instanceof ChestBlockEntity || one instanceof BarrelBlockEntity || one instanceof SpawnerBlockEntity)) continue;
                double far = one.getBlockPos().distToCenterSqr(player.position());
                if (far < 64 * 64 && sl.getBrightness(net.minecraft.world.level.LightLayer.SKY, one.getBlockPos().above()) < 4 && (best == null || far < best.getBlockPos().distToCenterSqr(player.position()))) best = one;
            }
        }
        return best;
    }

    /** One that was loaded from the disk has lost its way: it fades. */
    static void loaded(Entity one) {
        if (one instanceof Mob mob && SeenBySome.is(mob) && spiritOf(mob) != null && !isWild(mob) && mob.tickCount > 5) mob.discard();
    }

    static void forget(UUID who) {
        SPOKE.remove(who);
        FELT.remove(who);
    }

    static void stops() {
        WILD.values().forEach(one -> one.mob.discard());
        WILD.clear();
        SPOKE.clear();
        FELT.clear();
    }
}
