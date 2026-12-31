package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.menu.GrowthList;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Blind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Keep a Secret: nobody finds out about it. People, and at Sequence 0 a chest, and what has happened. */
final class KeptSecrets {

    static final int LASTS = 12000, DOME = 300, BLINDS = 100, AGAIN = 200;
    static final double HEARD = 16, AIMS = 24, DOME_WIDE = 3;
    static final GrowthList.Numbers MOST = GrowthList.from(4, 1, 5, 5, 5, 5);

    private record Secret(UUID owner, long until) {}
    /** People by who they are. The oldest goes when there are too many. */
    private static final Map<UUID, Secret> PEOPLE = new LinkedHashMap<>();
    private static final Map<GlobalPos, Secret> THINGS = new LinkedHashMap<>();
    private static final Map<UUID, Long> DOMES = new HashMap<>(), BLINDED = new HashMap<>();

    private KeptSecrets() {}

    static void init() {
        Information.addMisreading((reader, target) -> {
            if (!(target instanceof LivingEntity one) || !isSecret(one) || reader != null && !hiddenFrom(reader, one)) return false;
            if (reader instanceof LivingEntity who) asks(who, one);
            return true;
        });
        Voice.addDeafRule(KeptSecrets::inDome);
        Zone.addShelter((owner, one) -> owner != one && inDome(one));
    }

    private static long now(Entity one) { return one.level().getServer().overworld().getGameTime(); }

    static boolean isSecret(LivingEntity one) {
        Secret secret = PEOPLE.isEmpty() || one.level().isClientSide() ? null : PEOPLE.get(one.getUUID());
        return secret != null && secret.until > now(one);
    }

    /** Whoever shares it, and whoever holds Position (Sequence 1), is told the truth. */
    static boolean hiddenFrom(Entity reader, LivingEntity one) {
        if (!isSecret(one) || reader == one) return false;
        UUID owner = PEOPLE.get(one.getUUID()).owner;
        return !reader.getUUID().equals(owner) && !(reader instanceof LivingEntity who && (Spells.isFriend(one, who) || DoorPathway.isDoor(who, 1)));
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player), most = MOST.intAt(sequence);
        Eye eye = Eye.of(player);
        LivingEntity aimed = eye.anybody(player, AIMS);
        long until = now(player) + DoorPathway.grownTime(player, 4, LASTS);
        BlockHitResult hit = sequence == 0 && aimed == null ? eye.block(player, 6) : null;
        if (hit != null && hit.getType() == HitResult.Type.BLOCK && eye.level().getBlockEntity(hit.getBlockPos()) != null) {
            GlobalPos at = GlobalPos.of(eye.level().dimension(), hit.getBlockPos().immutable());
            room(THINGS, player.getUUID(), most);
            THINGS.put(at, new Secret(player.getUUID(), until));
            ConcealmentFx.shuts(Eyes.all(sl), net.minecraft.world.phys.Vec3.atCenterOf(hit.getBlockPos()).add(0, .6, 0), .6f);
            hides(eye.level(), at.pos());
            return AbilityWheel.Result.DONE;
        }
        LivingEntity kept = aimed == null ? player : aimed;
        PEOPLE.remove(kept.getUUID());
        room(PEOPLE, player.getUUID(), most);
        PEOPLE.put(kept.getUUID(), new Secret(player.getUUID(), until));
        ConcealmentFx.secret(Eyes.all(sl), player, kept);
        if (sequence <= 2) {
            DOMES.put(player.getUUID(), sl.getGameTime() + DOME);
            ConcealmentFx.secretDome(Eyes.all(sl), player, DOME, Space.tag("dome", player));
            Spells.cleanse(player);
        }
        return AbilityWheel.Result.DONE;
    }

    private static <T> void room(Map<T, Secret> all, UUID owner, int most) {
        List<T> theirs = all.entrySet().stream().filter(one -> one.getValue().owner.equals(owner)).map(Map.Entry::getKey).toList();
        for (int i = 0; i <= theirs.size() - most; i++) all.remove(theirs.get(i));
    }

    /** From Sequence 1 on whoever tries to find out goes blind, and you know who it was. */
    private static void asks(LivingEntity reader, LivingEntity one) {
        Secret secret = PEOPLE.get(one.getUUID());
        if (one.level().getServer().getPlayerList().getPlayer(secret.owner) instanceof ServerPlayer keeper && Spells.isEnemy(keeper, reader)) net.lukario.circleofinevitability.advancing.Acting.did(keeper, "not_found");
        if (!(one.level().getServer().getPlayerList().getPlayer(secret.owner) instanceof ServerPlayer owner) || !DoorPathway.isDoor(owner, 1) || !Spells.isEnemy(owner, reader)) return;
        if (BLINDED.getOrDefault(reader.getUUID(), 0L) > now(one)) return;
        BLINDED.put(reader.getUUID(), now(one) + AGAIN);
        Blind.apply(reader, BLINDS);
        Spells.tell(owner, Component.literal(reader.getName().getString() + " tried to find out about " + (one == owner ? "you" : one.getName().getString()) + "."));
    }

    // ---------- the dome of dark glass ----------

    static boolean inDome(LivingEntity one) {
        if (DOMES.isEmpty() || !(one.level() instanceof ServerLevel sl)) return false;
        for (Map.Entry<UUID, Long> dome : DOMES.entrySet()) if (dome.getValue() > sl.getGameTime() && sl.getPlayerByUUID(dome.getKey()) instanceof Player owner && owner.distanceTo(one) <= DOME_WIDE && (one == owner || Spells.isFriend(owner, one))) return true;
        return false;
    }

    // ---------- what is said beside a secret ----------

    /** True: it has been said already, to those near enough, and to everybody else as small stars. */
    static boolean says(ServerPlayer speaker, Component message) {
        String written = net.lukario.circleofinevitability.combat.Written.as(message.getString(), speaker, speaker.level().getServer());
        boolean named = !written.equals(message.getString());
        if (named) message = Component.literal(written);
        if (PEOPLE.isEmpty() && !named) return false;
        boolean near = false;
        for (LivingEntity one : speaker.level().getEntitiesOfClass(LivingEntity.class, speaker.getBoundingBox().inflate(HEARD), one -> one.isAlive() && one.distanceTo(speaker) <= HEARD)) near |= isSecret(one);
        if (!near && !named) return false;
        if (!near) {
            Component starred = Component.translatable("chat.type.text", speaker.getDisplayName(), message);
            for (ServerPlayer one : speaker.level().getServer().getPlayerList().getPlayers()) one.sendSystemMessage(starred);
            return true;
        }
        Component said = Component.translatable("chat.type.text", speaker.getDisplayName(), message), stars = Component.translatable("chat.type.text", speaker.getDisplayName(), stars(message.getString()));
        for (ServerPlayer one : speaker.level().getServer().getPlayerList().getPlayers()) one.sendSystemMessage(one == speaker || one.level() == speaker.level() && one.distanceTo(speaker) <= HEARD ? said : stars);
        return true;
    }

    static String stars(String text) { return text.replaceAll("\\S", "✦"); }

    // ---------- what happened (Sequence 0) ----------

    /** Whoever a secret of a god kills has simply died. */
    static boolean quietly(LivingEntity killer) { return DoorPathway.isDoor(killer, 0) && isSecret(killer); }

    /** This chest is not there for them. */
    static boolean keeps(ServerLevel sl, BlockPos pos, @Nullable Entity who) {
        if (THINGS.isEmpty()) return false;
        Secret secret = THINGS.get(GlobalPos.of(sl.dimension(), pos));
        if (secret == null || secret.until <= sl.getServer().overworld().getGameTime()) return false;
        return who == null || !who.getUUID().equals(secret.owner) && !(who instanceof LivingEntity one && sl.getServer().getPlayerList().getPlayer(secret.owner) instanceof ServerPlayer owner && Spells.isFriend(owner, one));
    }

    private static void hides(ServerLevel sl, BlockPos pos) {
        for (ServerPlayer one : sl.players()) if (keeps(sl, pos, one) && one.position().distanceTo(net.minecraft.world.phys.Vec3.atCenterOf(pos)) < 96) one.connection.send(new ClientboundBlockUpdatePacket(pos, Blocks.AIR.defaultBlockState()));
    }

    // ---------- time ----------

    static void second(ServerPlayer player, ServerLevel sl) {
        long now = now(player);
        for (Map.Entry<UUID, Secret> one : PEOPLE.entrySet()) if (one.getValue().owner.equals(player.getUUID()) && one.getValue().until > now && sl.getEntity(one.getKey()) instanceof Entity kept && kept != player && kept.distanceTo(player) < 48) ConcealmentFx.secretMark(player, kept);
    }

    static void tick(net.minecraft.server.MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        long now = server.overworld().getGameTime();
        THINGS.entrySet().removeIf(one -> {
            ServerLevel sl = server.getLevel(one.getKey().dimension());
            boolean over = sl == null || one.getValue().until <= now || sl.isLoaded(one.getKey().pos()) && sl.getBlockEntity(one.getKey().pos()) == null;
            if (over && sl != null) sl.getChunkSource().blockChanged(one.getKey().pos());
            else if (!over && sl.isLoaded(one.getKey().pos())) hides(sl, one.getKey().pos());
            return over;
        });
        if (server.getTickCount() % 200 != 0) return;
        PEOPLE.values().removeIf(one -> one.until <= now);
        BLINDED.values().removeIf(until -> until <= now);
        DOMES.values().removeIf(until -> until <= now);
    }

    static void stops() {
        PEOPLE.clear();
        THINGS.clear();
        DOMES.clear();
        BLINDED.clear();
    }
}
