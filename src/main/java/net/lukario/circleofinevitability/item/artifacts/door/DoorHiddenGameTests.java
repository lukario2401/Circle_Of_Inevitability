package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Decree;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/** Real-server checks for the Door's Spirit World (DoorHidden). Run with -PdoorHiddenTests. */
public final class DoorHiddenGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("door_hidden_toggle", () -> DoorHiddenGameTests::toggle);
        FUNCTIONS.register("door_hidden_untouchable", () -> DoorHiddenGameTests::untouchable);
        FUNCTIONS.register("door_hidden_touches_nothing", () -> DoorHiddenGameTests::touchesNothing);
        FUNCTIONS.register("door_hidden_out_of_the_wall", () -> DoorHiddenGameTests::outOfTheWall);
        FUNCTIONS.register("door_hidden_needs_the_door", () -> DoorHiddenGameTests::needsTheDoor);
        FUNCTIONS.register("door_hidden_decree", () -> DoorHiddenGameTests::decree);
    }
    private DoorHiddenGameTests() {}

    /** The test players who count as carrying the Door (the item itself is the core task's). */
    private static final Set<UUID> BEARERS = ConcurrentHashMap.newKeySet();

    private static ServerPlayer player(GameTestHelper h, boolean bearer) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(UUID.randomUUID(), "door-hidden-test"), false);
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
            @Override public boolean isClientAuthoritative() { return false; }
        };
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, .5));
        p.setPos(at.x, at.y, at.z);
        p.setNoGravity(true);
        DoorHidden.BEARER = who -> BEARERS.contains(who.getUUID());
        if (bearer) BEARERS.add(p.getUUID());
        h.addCleanup(ok -> {
            DoorHidden.forceExit(p);
            BEARERS.remove(p.getUUID());
            p.discard();
        });
        return p;
    }

    /** In: unseen, silent, Concealment counts it. Too soon again: nothing. Out: where they walked to, as before. */
    private static void toggle(GameTestHelper h) {
        DoorHidden.initialize();
        ServerPlayer p = player(h, true);
        h.assertTrue(!DoorHidden.isHidden(p), "Not hidden to begin with");
        h.assertTrue(DoorHidden.toggle(p), "R steps into the Spirit World");
        h.assertTrue(DoorHidden.isHidden(p) && Concealment.isHidden(p), "Hidden, and every concealment check sees it");
        h.assertTrue(p.hasEffect(MobEffects.INVISIBILITY) && p.isSilent(), "Invisible and silent");
        h.assertTrue(DoorHidden.hiddenSince(p) >= 0, "It knows when they stepped in");
        h.assertTrue(!DoorHidden.toggle(p) && DoorHidden.isHidden(p), "A second press right away does nothing");

        Vec3 walked = h.absoluteVec(new Vec3(1.5, 1, 2.5));
        p.setPos(walked.x, walked.y, walked.z);                  // they walk two blocks while hidden
        DoorHidden.tick(p);
        h.assertTrue(DoorHidden.isHidden(p), "Walking with the Door keeps them in");
        DoorHidden.clearGap(p);
        h.assertTrue(DoorHidden.toggle(p), "R again steps back out");
        h.assertTrue(!DoorHidden.isHidden(p) && !Concealment.isHidden(p), "Out of hiding");
        h.assertTrue(!p.hasEffect(MobEffects.INVISIBILITY) && !p.isSilent(), "Seen and heard again");
        h.assertTrue(p.position().distanceTo(walked) < 1e-3, "They come out where they walked to");
        h.succeed();
    }

    /** Blows, effects and targeting all miss a walker; the void still takes them. */
    private static void untouchable(GameTestHelper h) {
        DoorHidden.initialize();
        ServerPlayer p = player(h, true);
        ServerLevel sl = h.getLevel();
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 2.5));
        DoorHidden.toggle(p);

        float health = p.getHealth();
        p.hurtServer(sl, p.damageSources().mobAttack(husk), 10f);
        h.assertTrue(p.getHealth() == health, "A husk's blow passes through");
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
        h.assertTrue(!p.hasEffect(MobEffects.POISON), "Poison doesn't take");
        p.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 0));
        h.assertTrue(p.hasEffect(MobEffects.SPEED), "Their own good effects still do");
        husk.setTarget(p);
        h.assertTrue(husk.getTarget() != p, "Mobs cannot take them as a target");
        h.assertTrue(!Spells.isEnemy(husk, p), "Spells pass over them");

        p.hurtServer(sl, p.damageSources().fellOutOfWorld(), 4f);
        h.assertTrue(p.getHealth() < health, "The void still reaches them");
        husk.discard();
        h.succeed();
    }

    /** A walker's blows and spells reach nobody; back out, they do again. */
    private static void touchesNothing(GameTestHelper h) {
        DoorHidden.initialize();
        ServerPlayer p = player(h, true);
        ServerLevel sl = h.getLevel();
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 2.5));
        DoorHidden.toggle(p);

        float health = husk.getHealth();
        husk.hurtServer(sl, p.damageSources().playerAttack(p), 6f);
        h.assertTrue(husk.getHealth() == health, "Their blow touches nothing");
        h.assertTrue(!Spells.isEnemy(p, husk), "Their spells find no enemy");

        DoorHidden.forceExit(p);
        h.assertTrue(Spells.isEnemy(p, husk), "Out again, the husk is an enemy");
        husk.hurtServer(sl, p.damageSources().playerAttack(p), 6f);
        h.assertTrue(husk.getHealth() < health, "And their blows land");
        husk.discard();
        h.succeed();
    }

    /** Ending inside a wall, they come out at the nearest spot where they fit. */
    private static void outOfTheWall(GameTestHelper h) {
        DoorHidden.initialize();
        ServerPlayer p = player(h, true);
        ServerLevel sl = h.getLevel();
        DoorHidden.toggle(p);
        BlockPos wall = new BlockPos(1, 1, 1);
        h.setBlock(wall, Blocks.STONE);
        h.setBlock(wall.above(), Blocks.STONE);
        Vec3 inside = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        p.setPos(inside.x, inside.y, inside.z);
        h.assertTrue(!Teleport.fits(p, sl, p.position()), "They stand inside the stone");
        DoorHidden.forceExit(p);
        h.assertTrue(!DoorHidden.isHidden(p), "Out");
        h.assertTrue(Teleport.fits(p, sl, p.position()), "Out where they fit, not in the wall");
        h.assertTrue(p.position().distanceTo(inside) <= DoorHidden.WALL_SEARCH + 2.5, "Close to where they were");
        h.succeed();
    }

    /** Without the Door, the Spirit World lets them go at once. */
    private static void needsTheDoor(GameTestHelper h) {
        DoorHidden.initialize();
        ServerPlayer p = player(h, true);
        DoorHidden.toggle(p);
        BEARERS.remove(p.getUUID());                              // the Door is dropped
        DoorHidden.tick(p);
        h.assertTrue(!DoorHidden.isHidden(p), "Losing the Door brings them out");
        h.succeed();
    }

    /** A Decree against Concealment keeps them out, and pulls a walker out who stands in it. */
    private static void decree(GameTestHelper h) {
        DoorHidden.initialize();
        ServerPlayer p = player(h, true);
        ServerLevel sl = h.getLevel();
        DoorHidden.toggle(p);
        h.assertTrue(DoorHidden.isHidden(p), "In, before the Decree");

        Husk judge = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(.5, 1, 2.5));
        Decree.at(p.position(), 3).forbid(Decree.Rule.CONCEALMENT).lasts(100).write(judge, sl, "door_hidden_test");
        DoorHidden.tick(p);
        h.assertTrue(!DoorHidden.isHidden(p), "The Decree pulls them out");
        DoorHidden.clearGap(p);
        h.assertTrue(!DoorHidden.toggle(p) && !DoorHidden.isHidden(p), "And they cannot step back in under it");
        Decree.close(judge, "door_hidden_test");
        judge.discard();
        h.succeed();
    }
}
