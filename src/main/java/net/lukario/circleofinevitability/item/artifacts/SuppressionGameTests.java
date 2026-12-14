package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.knight_of_misfortune.KnightOfMisfortune;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperor;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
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

/** Real-server checks for Suppression: Darkness and Death Beyonders and The Unlit Road hold back sealed artifacts' downsides. */
public final class SuppressionGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("artifact_suppression_values", () -> SuppressionGameTests::values);
        FUNCTIONS.register("artifact_suppression_monocle", () -> SuppressionGameTests::monocle);
        FUNCTIONS.register("artifact_suppression_corruption", () -> SuppressionGameTests::corruption);
        FUNCTIONS.register("artifact_suppression_unshadowed_helmet", () -> SuppressionGameTests::unshadowedHelmet);
    }
    private SuppressionGameTests() {}

    private static ServerPlayer player(GameTestHelper h) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "suppression-test"), false);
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

    private static void beyonder(ServerPlayer p, String pathway, int sequence) {
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 1e-6;
    }

    private static void values(GameTestHelper h) {
        ServerPlayer p = player(h);
        h.assertTrue(Suppression.of(p, MonocleItem.ID) == 0, "No Pathway: nothing suppressed");
        Suppression.forget(p.getUUID());
        beyonder(p, KnightOfMisfortune.PATHWAY, 9);
        h.assertTrue(near(Suppression.fromPathway(p), .10), "Darkness Sequence 9: 10%");
        beyonder(p, KnightOfMisfortune.PATHWAY, 0);
        h.assertTrue(near(Suppression.fromPathway(p), .55), "Darkness Sequence 0: 55%");
        beyonder(p, PaleEmperor.PATHWAY, 4);
        h.assertTrue(near(Suppression.fromPathway(p), .35), "Death Sequence 4: 35%");
        beyonder(p, "Conqueror", 0);
        h.assertTrue(Suppression.fromPathway(p) == 0, "Other Pathways suppress nothing");

        Uniqueness road = UnlitRoad.UNIQUENESS;
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(road.item()));
        Suppression.forget(p.getUUID());                // the value is cached for the game tick
        h.assertTrue(near(Suppression.of(p, MonocleItem.ID), .30), "The Unlit Road worn: 30%");
        h.assertTrue(Suppression.of(p, road.id()) == 0, "It never suppresses its own downsides");
        ItemStack boots = p.getItemBySlot(EquipmentSlot.FEET);
        p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        p.getInventory().add(boots);
        Suppression.forget(p.getUUID());                // the value is cached for the game tick
        h.assertTrue(near(Suppression.of(p, MonocleItem.ID), .12), "The Unlit Road carried: 12%");
        p.getInventory().clearContent();                // Inventory.add moved the boots out of 'boots'
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(road.item()));
        beyonder(p, KnightOfMisfortune.PATHWAY, 0);
        Suppression.forget(p.getUUID());
        h.assertTrue(near(Suppression.of(p, MonocleItem.ID), 1 - .45 * .70), "Both stack: 1 - 45% x 70% = 68.5%");
        h.succeed();
    }

    private static void monocle(GameTestHelper h) {
        ServerPlayer plain = player(h), knight = player(h);
        beyonder(knight, KnightOfMisfortune.PATHWAY, 0);
        plain.setItemSlot(EquipmentSlot.HEAD, new ItemStack(MonocleItem.item()));
        knight.setItemSlot(EquipmentSlot.HEAD, new ItemStack(MonocleItem.item()));
        for (int i = 0; i < 20; i++) {
            SealedArtifacts.tickCarried(plain.level(), plain);
            SealedArtifacts.tickCarried(knight.level(), knight);
        }
        h.assertTrue(MonocleItem.lost(plain) == 20, "Unsuppressed: 20 s worn are 20 s lost (was " + MonocleItem.lost(plain) + ")");
        h.assertTrue(MonocleItem.lost(knight) == 9, "Darkness Sequence 0 (55%): 9 s lost (was " + MonocleItem.lost(knight) + ")");
        h.succeed();
    }

    private static void corruption(GameTestHelper h) {
        Uniqueness priest = RedPriest.UNIQUENESS;
        ServerPlayer plain = player(h), emperor = player(h);
        beyonder(emperor, PaleEmperor.PATHWAY, 0);
        ItemStack a = new ItemStack(priest.item()), b = new ItemStack(priest.item());
        plain.setItemInHand(InteractionHand.MAIN_HAND, a);
        emperor.setItemInHand(InteractionHand.MAIN_HAND, b);
        for (int i = 0; i < 10; i++) {
            priest.second(h.getLevel(), plain, a);
            priest.second(h.getLevel(), emperor, b);
        }
        double full = priest.corruption(plain), held = priest.corruption(emperor);
        h.assertTrue(near(full, 10 * priest.gainPerSecond()), "Unsuppressed corruption grows at full speed (" + full + ")");
        h.assertTrue(near(held, 10 * priest.gainPerSecond() * .45), "Death Sequence 0 (55%): corruption grows at 45% (" + held + ")");
        h.succeed();
    }

    /** The Unshadowed helmet spares its wearer every downside completely; the powers stay. */
    private static void unshadowedHelmet(GameTestHelper h) {
        ServerPlayer p = player(h);
        Uniqueness circle = UnbrokenCircle.UNIQUENESS;
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(circle.item()));
        p.setHealth(4);
        p.heal(4);
        h.assertTrue(Math.abs(p.getHealth() - 6) < .01f, "Bare-headed, Made to Endure halves the healing (" + p.getHealth() + ")");
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(net.lukario.circleofinevitability.item.ModItems.UNSHADOWED_HELMET.get()));
        h.assertTrue(Suppression.complete(p), "The helmet is worn");
        var wielder = circle.wielder(h.getLevel(), p, p.getItemBySlot(EquipmentSlot.CHEST));
        h.assertTrue(wielder.exempt() && !wielder.suffering(), "...so no downside acts on them");
        h.assertTrue(wielder.empowered(), "...while the powers still work");
        p.setHealth(4);
        p.heal(4);
        h.assertTrue(Math.abs(p.getHealth() - 8) < .01f, "With the helmet, healing is whole (" + p.getHealth() + ")");
        h.succeed();
    }
}
