package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Darkness;
import net.lukario.circleofinevitability.item.artifacts.demands.Demand;
import net.lukario.circleofinevitability.item.artifacts.demands.Demands;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Wielder;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.EternalSlumberBoon;
import net.lukario.circleofinevitability.item.tooltip.HiddenTooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Real-server checks for The Unlit Road (and the helpers it added). Run with -PunlitRoadTests. */
public final class UnlitRoadGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("unlit_road_modes", () -> UnlitRoadGameTests::modes);
        FUNCTIONS.register("unlit_road_worn_only", () -> UnlitRoadGameTests::wornOnly);
        FUNCTIONS.register("unlit_road_demands", () -> UnlitRoadGameTests::demands);
        FUNCTIONS.register("unlit_road_slumber", () -> UnlitRoadGameTests::slumber);
        FUNCTIONS.register("unlit_road_dream", () -> UnlitRoadGameTests::dream);
        FUNCTIONS.register("unlit_road_tooltip", () -> UnlitRoadGameTests::tooltip);
    }
    private UnlitRoadGameTests() {}

    private static final Uniqueness U = UnlitRoad.UNIQUENESS;

    /** A test player; 'boots' goes on the feet ('worn') or into the inventory. */
    private static ServerPlayer player(GameTestHelper h, boolean worn) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "unlit-road-test"), false);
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
        ItemStack boots = new ItemStack(U.item());
        if (worn) p.setItemSlot(EquipmentSlot.FEET, boots);
        else p.getInventory().add(boots);
        h.addCleanup(ok -> p.discard());
        return p;
    }

    private static Wielder wielder(ServerPlayer p) {
        return U.wielder(p.level(), p, SealedArtifacts.carried(p, U.id()));
    }

    private static void modes(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        ItemStack boots = p.getItemBySlot(EquipmentSlot.FEET);
        h.assertTrue(U.hasModes() && U.mode(boots) == UnlitRoad.SLUMBERING, "It starts asleep");
        h.assertTrue(U.wornSlot() == EquipmentSlot.FEET && U.isWorn(), "Boots, worn on the feet");
        p.setItemSlot(EquipmentSlot.MAINHAND, boots.copy());
        p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        ItemStack held = p.getMainHandItem();
        boolean switched = ((UniquenessItem) held.getItem()).switchMode(p.level(), p, held, 1);
        h.assertTrue(switched && U.mode(held) == UnlitRoad.ACTIVE, "Right-click in hand wakes it");
        h.assertTrue(held.has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE), "Awake, it shimmers");
        h.assertTrue(!((UniquenessItem) held.getItem()).switchMode(p.level(), p, held, 1), "It cannot change again at once");
        h.assertTrue(U.corruption(p) == 0, "No meter grows");
        p.setItemSlot(EquipmentSlot.FEET, held.copy());
        p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        h.assertTrue(UnlitRoad.wornActive(p) && Darkness.of(p) == 1f, "Worn awake, it brings its own night");
        h.assertTrue(wielder(p).corruptionLevel() == UnlitRoad.ACTIVE, "Its mode is the wielder's level");
        h.succeed();
    }

    private static void wornOnly(GameTestHelper h) {
        ServerPlayer carried = player(h, false);
        Wielder w = wielder(carried);
        h.assertTrue(w.carried() && !w.worn() && !w.empowered(), "In the inventory its powers sleep");
        h.assertTrue(Math.abs(w.strength() - .4f) < 1e-6, "...but its price reaches you at 40%");
        ServerPlayer worn = player(h, true);
        Wielder v = wielder(worn);
        h.assertTrue(v.worn() && v.empowered() && v.strength() == 1f, "Worn, everything works");
        var modifiers = worn.getItemBySlot(EquipmentSlot.FEET).get(DataComponents.ATTRIBUTE_MODIFIERS);
        h.assertTrue(modifiers != null && modifiers.modifiers().stream().anyMatch(m -> m.attribute().equals(Attributes.ARMOR)
                && m.modifier().amount() >= 20 && m.slot().test(EquipmentSlot.FEET)), "Insane armour on the feet");
        h.assertTrue(modifiers.modifiers().stream().anyMatch(m -> m.attribute().equals(Attributes.ARMOR_TOUGHNESS)
                && m.modifier().amount() >= 20), "...and toughness");
        float before = worn.getHealth();
        worn.hurtServer(worn.level(), worn.damageSources().generic(), 8);
        float taken = before - worn.getHealth();
        float before2 = carried.getHealth();
        carried.hurtServer(carried.level(), carried.damageSources().generic(), 8);
        float taken2 = before2 - carried.getHealth();
        h.assertTrue(taken < taken2, "Worn it protects, carried it does not (" + taken + " vs " + taken2 + ")");
        h.succeed();
    }

    private static void demands(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        List<Boolean> results = new ArrayList<>();
        Demands.give(p, Demand.order(Demand.Kind.JUMP, 3, 8, "Jump three times."), (pl, kept) -> results.add(kept));
        Demands.did(p, Demand.Kind.JUMP);
        Demands.did(p, Demand.Kind.ATTACK);                       // another kind does not count
        Demands.did(p, Demand.Kind.JUMP);
        h.assertTrue(results.isEmpty() && Demands.busy(p), "Two of three: still running");
        Demands.did(p, Demand.Kind.JUMP);
        h.assertTrue(results.equals(List.of(true)) && !Demands.busy(p), "Three jumps keep the order");
        Demands.give(p, Demand.ban(Demand.Kind.USE, 15, "Touch nothing."), (pl, kept) -> results.add(kept));
        Demands.did(p, Demand.Kind.USE);
        h.assertTrue(results.equals(List.of(true, false)), "Using something breaks the ban");
        // The real drawback: a broken demand freezes them and hurts.
        float before = p.getHealth();
        Demands.give(p, Demand.ban(Demand.Kind.JUMP, 15, "Do not jump."), (pl, kept) -> {
            if (!kept) {
                Wielder w = wielder(pl);
                new net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.ParalysisBacklash(3, 8, 4, 16, UnlitRoad.VEIL).strike(w, 1);
            }
        });
        Demands.did(p, Demand.Kind.JUMP);
        h.assertTrue(p.getHealth() < before, "The backlash hurts");
        h.assertTrue(p.getAttributeValue(Attributes.MOVEMENT_SPEED) <= 1e-6, "...and freezes them");
        h.succeed();
    }

    private static void slumber(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        Mob zombie = h.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
        zombie.setNoAi(true);
        for (int i = 0; i < 5; i++) {
            zombie.invulnerableTime = 0;
            zombie.hurtServer(p.level(), p.damageSources().playerAttack(p), .01f);
        }
        h.runAfterDelay(3, () -> {
            h.assertTrue(!zombie.isAlive() && EternalSlumberBoon.ended(zombie), "Five blows: the eternal slumber (stacks "
                    + zombie.getPersistentData().getIntOr(EternalSlumberBoon.STACKS, -1) + ", health " + zombie.getHealth() + ")");
            h.succeed();
        });
    }

    private static void dream(GameTestHelper h) {
        ServerPlayer p = player(h, true);
        for (int i = 0; i < 3; i++) SealedArtifacts.tickCarried(p.level(), p);        // a little trail to wake on
        p.hurtServer(p.level(), p.damageSources().fellOutOfWorld(), 1000);
        h.assertTrue(p.isAlive() && p.getHealth() >= p.getMaxHealth() / 2 - .01f, "It was only a dream (" + p.getHealth() + ")");
        p.setHealth(p.getMaxHealth());
        p.invulnerableTime = 0;
        p.hurtServer(p.level(), p.damageSources().fellOutOfWorld(), 1000);
        h.assertTrue(!p.isAlive(), "...but only once every few minutes");
        h.succeed();
    }

    private static void tooltip(GameTestHelper h) {
        ItemStack boots = new ItemStack(U.item());
        List<Component> lines = new ArrayList<>();
        U.tooltip().append(boots, lines::add);
        String text = String.join("\n", lines.stream().map(Component::getString).toList());
        h.assertTrue(text.contains("Hold [Shift] for its powers") && text.contains("Hold [Alt] for its price")
                && text.contains("Hold [Ctrl] for the details"), "Its sections wait behind keys:\n" + text);
        h.assertTrue(!text.contains("Eternal Slumber"), "Nothing of its powers shows unasked");
        h.assertTrue(text.contains("Slumbering"), "Its mode shows");
        HiddenTooltip.reveal(boots, "SleeplessDrawback");
        HiddenTooltip.reveal(boots, "SleeplessDrawback");
        h.assertTrue(HiddenTooltip.revealed(boots).size() == 1 && HiddenTooltip.revealed(boots).contains("SleeplessDrawback"),
                "A paid price is revealed once");
        h.assertTrue(U.lore().isEmpty(), "No plain lore: the hidden tooltip draws it");
        h.succeed();
    }
}
