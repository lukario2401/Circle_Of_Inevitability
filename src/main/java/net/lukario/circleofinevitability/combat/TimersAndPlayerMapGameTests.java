package net.lukario.circleofinevitability.combat;

import com.mojang.authlib.GameProfile;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.PlayerMap.Clear;
import net.lukario.circleofinevitability.item.artifacts.death.DeathServant;
import net.lukario.circleofinevitability.item.artifacts.death.DeathServants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** The shared Timers and PlayerMap / PlayerSet helpers, on a real server, and the Death servant's record that now goes on logout. */
public final class TimersAndPlayerMapGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("helpers_timers_entity", () -> TimersAndPlayerMapGameTests::timersOnEntity);
        FUNCTIONS.register("helpers_timers_item", () -> TimersAndPlayerMapGameTests::timersOnItem);
        FUNCTIONS.register("helpers_timers_kept", () -> TimersAndPlayerMapGameTests::timersKept);
        FUNCTIONS.register("helpers_player_map_logout", () -> TimersAndPlayerMapGameTests::forgottenOnLogout);
        FUNCTIONS.register("helpers_player_map_death", () -> TimersAndPlayerMapGameTests::forgottenOnDeath);
        FUNCTIONS.register("helpers_player_map_events", () -> TimersAndPlayerMapGameTests::eachEvent);
        FUNCTIONS.register("helpers_death_servant_logout", () -> TimersAndPlayerMapGameTests::servantForgottenOnLogout);
    }

    // Maps live in static fields in real code; these do too, so every test run uses the same few.
    private static final Map<UUID, Integer> UNTIL_LOGOUT = PlayerMap.untilLogout();
    private static final Map<UUID, Integer> UNTIL_DEATH = PlayerMap.clearedOn(Clear.LOGOUT, Clear.DEATH);
    private static final Map<UUID, Integer> UNTIL_WORLD = PlayerMap.concurrent(Clear.DIMENSION);
    private static final Map<UUID, Integer> UNTIL_RESPAWN = PlayerMap.clearedOn(Clear.RESPAWN, Clear.CLONE);
    private static final Set<UUID> SET_UNTIL_LOGOUT = PlayerSet.untilLogout();

    private static final String KEY = "circle_of_inevitability_test_until";

    private TimersAndPlayerMapGameTests() {}

    private static ServerPlayer player(GameTestHelper h) {
        String name = "helpers-" + UUID.randomUUID().toString().substring(0, 6);
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), name), false);
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        p.setPos(at.x, at.y, at.z);
        p.setNoGravity(true);
        h.addCleanup(ok -> logOut(h, p));
        return p;
    }

    /** Leaves the server (fires the logout event), once. */
    private static void logOut(GameTestHelper h, ServerPlayer p) {
        var list = h.getLevel().getServer().getPlayerList();
        if (list.getPlayer(p.getUUID()) != null) list.remove(p);
    }

    private static Mob mob(GameTestHelper h) {
        Mob mob = h.spawn(EntityTypes.HUSK, new BlockPos(1, 1, 1));
        mob.setNoAi(true);
        mob.setNoGravity(true);
        h.addCleanup(ok -> mob.discard());
        return mob;
    }

    // =========================
    // Timers
    // =========================

    private static void timersOnEntity(GameTestHelper h) {
        Mob mob = mob(h);
        ServerLevel sl = h.getLevel();
        long now = sl.getGameTime();
        h.assertTrue(!Timers.active(mob, KEY) && Timers.left(mob, KEY) == 0 && !Timers.ranOut(mob, KEY), "Nothing runs at first");
        Timers.start(mob, KEY, 40);
        h.assertTrue(mob.getPersistentData().getLongOr(KEY, 0L) == now + 40, "Kept as one long under its key, as before");
        h.assertTrue(Timers.active(mob, KEY) && Timers.left(mob, KEY) == 40, "It runs, 40 ticks left");
        Timers.extend(mob, KEY, 10);
        h.assertTrue(Timers.left(mob, KEY) == 40, "Extending to less leaves it as it was");
        Timers.extend(mob, KEY, 80);
        h.assertTrue(Timers.left(mob, KEY) == 80, "Extending to more lengthens it");
        Timers.startUntil(mob, KEY, now);
        h.assertTrue(!Timers.active(mob, KEY) && Timers.ranOut(mob, KEY), "Ending now: over, and it ran out");
        Timers.clear(mob, KEY);
        h.assertTrue(!mob.getPersistentData().contains(KEY) && !Timers.ranOut(mob, KEY), "Cleared: gone");
        h.succeed();
    }

    private static void timersOnItem(GameTestHelper h) {
        ItemStack stack = new ItemStack(Items.STICK);
        ServerLevel sl = h.getLevel();
        long now = sl.getGameTime();
        Timers.of(stack, sl).start(KEY, 20);
        long saved = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getLongOr(KEY, 0L);
        h.assertTrue(saved == now + 20, "Written into the stack's custom data");
        h.assertTrue(Timers.of(stack, sl).active(KEY) && Timers.of(stack, sl).left(KEY) == 20, "Read back from the stack");
        Timers.of(stack, sl).clear(KEY);
        h.assertTrue(!Timers.of(stack, sl).has(KEY), "Cleared from the stack");
        h.succeed();
    }

    private static void timersKept(GameTestHelper h) {
        ServerPlayer p = player(h);
        Timers.kept(p).start(KEY, 100);
        h.assertTrue(p.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG).getLongOr(KEY, 0L) > 0,
                "Kept in the part of their data that goes with them through death");
        h.assertTrue(!p.getPersistentData().contains(KEY), "Not on the plain persistent data");
        h.assertTrue(Timers.kept(p).active(KEY) && Timers.kept(p).left(KEY) == 100, "It runs");
        Timers.kept(p).clear(KEY);
        h.assertTrue(!Timers.kept(p).has(KEY), "Cleared");
        h.succeed();
    }

    // =========================
    // PlayerMap / PlayerSet
    // =========================

    private static void forgottenOnLogout(GameTestHelper h) {
        ServerPlayer p = player(h);
        ServerPlayer other = player(h);
        UNTIL_LOGOUT.put(p.getUUID(), 1);
        UNTIL_LOGOUT.put(other.getUUID(), 2);
        UNTIL_DEATH.put(p.getUUID(), 3);
        UNTIL_WORLD.put(p.getUUID(), 4);
        SET_UNTIL_LOGOUT.add(p.getUUID());
        logOut(h, p);
        h.assertTrue(!UNTIL_LOGOUT.containsKey(p.getUUID()) && !UNTIL_DEATH.containsKey(p.getUUID()), "Their entries went with them");
        h.assertTrue(!SET_UNTIL_LOGOUT.contains(p.getUUID()), "The set forgot them too");
        h.assertTrue(UNTIL_LOGOUT.get(other.getUUID()) == 2, "Nobody else was forgotten");
        h.assertTrue(UNTIL_WORLD.get(p.getUUID()) == 4, "A map that does not clear on logout kept it");
        UNTIL_LOGOUT.remove(other.getUUID());
        UNTIL_WORLD.remove(p.getUUID());
        h.succeed();
    }

    private static void forgottenOnDeath(GameTestHelper h) {
        ServerPlayer p = player(h);
        Mob mob = mob(h);
        UNTIL_DEATH.put(p.getUUID(), 1);
        UNTIL_DEATH.put(mob.getUUID(), 2);
        UNTIL_LOGOUT.put(p.getUUID(), 3);
        p.kill(h.getLevel());
        mob.kill(h.getLevel());
        h.assertTrue(!UNTIL_DEATH.containsKey(p.getUUID()), "A player's entry goes when they die");
        h.assertTrue(!UNTIL_DEATH.containsKey(mob.getUUID()), "So does a mob's");
        h.assertTrue(UNTIL_LOGOUT.get(p.getUUID()) == 3, "A map that clears only on logout keeps it");
        UNTIL_LOGOUT.remove(p.getUUID());
        h.succeed();
    }

    private static void eachEvent(GameTestHelper h) {
        UUID id = UUID.randomUUID();
        UNTIL_WORLD.put(id, 1);
        UNTIL_RESPAWN.put(id, 2);
        PlayerMap.forget(Clear.LOGIN, id);
        h.assertTrue(UNTIL_WORLD.containsKey(id) && UNTIL_RESPAWN.containsKey(id), "Neither clears on login");
        PlayerMap.forget(Clear.DIMENSION, id);
        h.assertTrue(!UNTIL_WORLD.containsKey(id) && UNTIL_RESPAWN.containsKey(id), "A change of worlds clears only the map that asked");
        PlayerMap.forget(Clear.CLONE, id);
        h.assertTrue(!UNTIL_RESPAWN.containsKey(id), "A new body clears the map that asked");
        h.succeed();
    }

    /** The bug this fixed: the record of a player's servant stayed after they left. */
    private static void servantForgottenOnLogout(GameTestHelper h) {
        ServerPlayer p = player(h);
        DeathServant servant = DeathServants.summon(p);
        h.addCleanup(ok -> servant.discard());
        h.assertTrue(DeathServants.of(p) == servant, "It serves its owner");
        logOut(h, p);
        h.assertTrue(DeathServants.of(p) == null, "Once they leave, nothing remembers it as theirs");
        h.succeed();
    }
}
