package net.lukario.circleofinevitability.item.artifacts.death;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** Real-server checks for the Death Lantern uniqueness. Run with -PdeathLanternTests. */
public final class DeathLanternGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("death_lantern_state", () -> DeathLanternGameTests::state);
        FUNCTIONS.register("death_lantern_potency", () -> DeathLanternGameTests::potency);
        FUNCTIONS.register("death_lantern_unshadowed", () -> DeathLanternGameTests::unshadowed);
        FUNCTIONS.register("death_lantern_colour", () -> DeathLanternGameTests::colour);
    }
    private DeathLanternGameTests() {}

    private static final Uniqueness U = DeathLantern.UNIQUENESS;

    private static ServerPlayer player(GameTestHelper h) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "lantern-test"), false);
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
        h.addCleanup(ok -> p.discard());
        return p;
    }

    private static Wielder wielder(ServerPlayer p) {
        return U.wielder(p.level(), p, SealedArtifacts.carried(p, U.id()));
    }

    private static <T> T drawback(Class<T> type) {
        return U.drawbacks().stream().filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }

    /** Off hand: awake at full power and the burning model. Elsewhere: sealed at half and the sealed model. None: 0. */
    private static void state(GameTestHelper h) {
        ServerPlayer p = player(h);
        h.assertTrue(DeathLantern.state(p) == DeathLantern.State.NONE && DeathLantern.power(p) == 0f, "No lantern: no power");
        p.getInventory().add(new ItemStack(ModItems.DEATH_LANTERN.get()));
        h.assertTrue(DeathLantern.state(p) == DeathLantern.State.SEALED, "In the inventory it is sealed");
        h.assertTrue(DeathLantern.power(p) == DeathLantern.SEALED_POWER, "Sealed is half power");
        SealedArtifacts.tickCarried(p.level(), p);
        ItemStack carried = SealedArtifacts.carried(p, U.id());
        h.assertTrue(DeathLantern.looksSealed(carried), "Sealed shows the chained model");

        p.getInventory().clearContent();
        ItemStack lantern = new ItemStack(ModItems.DEATH_LANTERN.get());
        DeathLantern.appearance(lantern, true, DeathLantern.colour(0));
        p.setItemInHand(InteractionHand.OFF_HAND, lantern);
        h.assertTrue(DeathLantern.state(p) == DeathLantern.State.AWAKE && DeathLantern.power(p) == DeathLantern.AWAKE_POWER,
                "In the off hand it is awake at full power");
        SealedArtifacts.tickCarried(p.level(), p);
        h.assertTrue(!DeathLantern.looksSealed(p.getOffhandItem()), "Awake shows the burning model");

        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.DEATH_LANTERN.get()));
        h.assertTrue(DeathLantern.state(p) == DeathLantern.State.SEALED, "In the main hand it is still sealed");
        U.reset(p);
        h.succeed();
    }

    /** Sealed weakens everything, it never switches it off. */
    private static void potency(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.DEATH_LANTERN.get()));
        float awakeStrength = wielder(p).strength();
        h.assertTrue(U.potency(p) == 1f && awakeStrength > 0, "Awake: full potency");
        ItemStack lantern = p.getOffhandItem().copy();
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.getInventory().add(lantern);
        float sealedStrength = wielder(p).strength();
        h.assertTrue(U.potency(p) == DeathLantern.SEALED_POWER, "Sealed: half potency");
        h.assertTrue(sealedStrength > 0 && Math.abs(sealedStrength - awakeStrength * DeathLantern.SEALED_POWER) < 1e-4,
                "Sealed downsides and boons act at half, not zero");
        h.assertTrue(Math.abs(Uniqueness.atPotency(1.75f, .5f) - 1.375f) < 1e-4, "Might halves its bonus when sealed");
        h.assertTrue(Math.abs(Uniqueness.atPotency(.2f, .5f) - .6f) < 1e-4, "Protection halves its cut when sealed");
        U.reset(p);
        h.succeed();
    }

    /** The Unshadowed helmet: no cold of the grave, the lantern's powers still work. */
    private static void unshadowed(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.DEATH_LANTERN.get()));
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.UNSHADOWED_HELMET.get()));
        float full = p.getMaxHealth();
        Wielder w = wielder(p);
        h.assertTrue(w.exempt() && !w.suffering() && w.empowered(), "Exempt from the downsides, the powers still work");
        DeathLanternDrawbacks.ColdOfTheGrave cold = drawback(DeathLanternDrawbacks.ColdOfTheGrave.class);
        cold.second(w);
        h.assertTrue(p.getMaxHealth() == full, "No cold of the grave under the helmet");
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        cold.second(wielder(p));
        h.assertTrue(p.getMaxHealth() < full, "Without the helmet, the cold takes hearts");
        cold.died(wielder(p));
        U.reset(p);
        h.succeed();
    }

    /** No number anywhere: the flame is read by colour, and the lantern's own flame takes that colour. */
    private static void colour(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.DEATH_LANTERN.get()));
        h.assertTrue(U.meterHidden(), "The flame is a hidden meter");
        h.assertTrue(DeathLantern.colour(0) == DeathLantern.FLAME_COLOURS[0] && DeathLantern.colour(100) == DeathLantern.FLAME_COLOURS[4],
                "It runs from the first colour to the last");
        h.assertTrue(DeathLantern.colour(26) == DeathLantern.colour(25) && DeathLantern.colour(30) != DeathLantern.colour(25),
                "It moves in steps of 5");
        int shades = (int) java.util.stream.IntStream.rangeClosed(0, 100).map(DeathLantern::colour).distinct().count();
        h.assertTrue(shades == 21, "21 shades from 0 to 100");
        SealedArtifacts.tickCarried(p.level(), p);
        h.assertTrue(DeathLantern.shownColour(p.getOffhandItem()) == DeathLantern.colour(p), "The lantern burns in the flame's colour");
        U.setCorruption(p, 60);
        SealedArtifacts.tickCarried(p.level(), p);
        h.assertTrue(DeathLantern.shownColour(p.getOffhandItem()) == DeathLantern.colour(p)
                && DeathLantern.colour(p) != DeathLantern.colour(0), "As the flame deepens, the lantern's colour follows it");
        U.reset(p);
        h.succeed();
    }
}
