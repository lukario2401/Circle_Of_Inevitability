package net.lukario.circleofinevitability.item.artifacts.door;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.artifacts.SealedArtifacts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for The Key With No Door. Run with -PdoorTests.
 *
 * Shared by the seven parts of the key: each part adds its own tests here (a FUNCTIONS.register line in the static
 * block, a method, and a test_instance JSON named door_*.json), and only adds lines, never changes another part's.
 */
public final class DoorGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        // the core (DoorUniqueness)
        FUNCTIONS.register("door_uniqueness_entries", () -> DoorGameTests::entries);
        FUNCTIONS.register("door_uniqueness_carried", () -> DoorGameTests::carriedAnywhere);
        FUNCTIONS.register("door_uniqueness_no_meter", () -> DoorGameTests::noMeter);
        FUNCTIONS.register("door_uniqueness_prices", () -> DoorGameTests::prices);
        FUNCTIONS.register("door_uniqueness_exempt", () -> DoorGameTests::exempt);
        FUNCTIONS.register("door_uniqueness_seen_rows", () -> DoorGameTests::seenRows);
        FUNCTIONS.register("door_uniqueness_redirect", () -> DoorGameTests::redirect);
        // the Wild Door (DoorWildCasting; its tests live in DoorWildCastingTests)
        FUNCTIONS.register("door_wild_weights", () -> DoorWildCastingTests::weights);
        FUNCTIONS.register("door_wild_tell_then_cast", () -> DoorWildCastingTests::tellThenCast);
        FUNCTIONS.register("door_wild_strong_is_slow_and_locked", () -> DoorWildCastingTests::strongIsSlowAndLocked);
        FUNCTIONS.register("door_wild_never_hidden", () -> DoorWildCastingTests::neverHidden);
        FUNCTIONS.register("door_wild_exempt", () -> DoorWildCastingTests::exempt);
        FUNCTIONS.register("door_wild_never_kills", () -> DoorWildCastingTests::neverKills);
        // standing still (DoorStillness; its tests live in DoorStillnessTests)
        FUNCTIONS.register("door_stillness_clock", () -> DoorStillnessTests::clock);
        FUNCTIONS.register("door_stillness_jiggle", () -> DoorStillnessTests::jiggle);
        FUNCTIONS.register("door_stillness_inactive", () -> DoorStillnessTests::inactive);
        FUNCTIONS.register("door_stillness_held_shut", () -> DoorStillnessTests::heldShut);
        FUNCTIONS.register("door_stillness_drop_and_escape", () -> DoorStillnessTests::dropAndEscape);
        FUNCTIONS.register("door_stillness_hold_breaks", () -> DoorStillnessTests::holdBreaks);
        FUNCTIONS.register("door_stillness_freed_otherwise", () -> DoorStillnessTests::freedOtherwise);
        // Open a Door (DoorTeleport; its tests live in DoorTeleportGameTests)
        FUNCTIONS.register("door_teleport_coordinates", () -> DoorTeleportGameTests::coordinates);
        FUNCTIONS.register("door_teleport_places", () -> DoorTeleportGameTests::places);
        FUNCTIONS.register("door_teleport_to", () -> DoorTeleportGameTests::to);
        FUNCTIONS.register("door_teleport_safe_landing", () -> DoorTeleportGameTests::safeLanding);
        FUNCTIONS.register("door_teleport_go", () -> DoorTeleportGameTests::go);
        FUNCTIONS.register("door_teleport_rooted", () -> DoorTeleportGameTests::rooted);
        // Lost Coordinates and Someone Is Watching (DoorLostCoordinates, DoorWatcher; their tests live in DoorDownsideTests)
        FUNCTIONS.register("door_lost_harmful", () -> DoorDownsideTests::harmful);
        FUNCTIONS.register("door_lost_lands_safe", () -> DoorDownsideTests::landsSafe);
        FUNCTIONS.register("door_lost_nowhere_to_go", () -> DoorDownsideTests::nowhereToGo);
        FUNCTIONS.register("door_lost_skew_rules", () -> DoorDownsideTests::skewRules);
        FUNCTIONS.register("door_lost_scrambled", () -> DoorDownsideTests::scrambled);
        FUNCTIONS.register("door_watch_attention", () -> DoorDownsideTests::attention);
        FUNCTIONS.register("door_watch_manifest_and_banish", () -> DoorDownsideTests::manifestAndBanish);
        FUNCTIONS.register("door_watch_stray_closes", () -> DoorDownsideTests::strayCloses);
        FUNCTIONS.register("door_watch_worms", () -> DoorDownsideTests::worms);

        FUNCTIONS.register("door_key_ambush_behind", () -> DoorKeyAbilitiesTests::ambushBehind);
        FUNCTIONS.register("door_key_ambush_double_blow", () -> DoorKeyAbilitiesTests::ambushDoubleBlow);
        FUNCTIONS.register("door_key_ambush_refused", () -> DoorKeyAbilitiesTests::ambushRefused);
        FUNCTIONS.register("door_key_ambush_wall", () -> DoorKeyAbilitiesTests::ambushWall);
        FUNCTIONS.register("door_key_swap_trades", () -> DoorKeyAbilitiesTests::swapTrades);
        FUNCTIONS.register("door_key_swap_refused", () -> DoorKeyAbilitiesTests::swapRefused);
        FUNCTIONS.register("door_key_sharpened", () -> DoorKeyAbilitiesTests::sharpened);
    }
    private DoorGameTests() {}

    static final Uniqueness U = DoorUniqueness.UNIQUENESS;

    /** A real survival player on the test's level, standing still in the air, removed when the test ends. */
    static ServerPlayer player(GameTestHelper h) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "door-test"), false);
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

    static ItemStack key() {
        return new ItemStack(ModItems.DOOR.get());
    }

    // ---------- the core

    /** R reaches Open a Door and the Spirit World on every key, and the list a player sees starts with them. */
    private static void entries(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.getInventory().add(key());
        List<UniquePower> own = U.ownPowers();
        h.assertTrue(own.contains(DoorUniqueness.OPEN_A_DOOR) && own.contains(DoorUniqueness.SPIRIT_WORLD),
                "The key's own powers are Open a Door and the Spirit World");
        List<UniquePower> list = U.powers(p);
        h.assertTrue(list.size() >= 2 && list.contains(DoorUniqueness.OPEN_A_DOOR) && list.contains(DoorUniqueness.SPIRIT_WORLD),
                "A player's list holds both, before anything is seen");
        h.assertTrue(U.power(p, DoorUniqueness.OPEN_A_DOOR.id()) == DoorUniqueness.OPEN_A_DOOR, "Looked up by id");
        h.assertTrue(U.answersKeyFromInventory(), "R answers from anywhere in the inventory");
        U.reset(p);
        h.succeed();
    }

    /** Carried means anywhere on the player: either hand, armour, the inventory, the cursor. */
    private static void carriedAnywhere(GameTestHelper h) {
        ServerPlayer p = player(h);
        h.assertTrue(!DoorUniqueness.carried(p), "No key: not carried");
        p.setItemInHand(InteractionHand.OFF_HAND, key());
        h.assertTrue(DoorUniqueness.carried(p), "Off hand");
        p.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        p.getInventory().setItem(20, key());
        h.assertTrue(DoorUniqueness.carried(p), "Deep in the inventory");
        h.assertTrue(DoorUniqueness.isKey(p.getInventory().getItem(20)) && !DoorUniqueness.isKey(new ItemStack(ModItems.DEATH_LANTERN.get())),
                "isKey knows the key and only the key");
        p.getInventory().clearContent();
        h.assertTrue(!DoorUniqueness.carried(p), "Gone again");
        h.succeed();
    }

    /** No corruption and no meter: carrying the key for a while never binds or fills anything. */
    private static void noMeter(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.getInventory().add(key());
        h.assertTrue(U.hasNoMeter() && !U.noMeterHint().isEmpty(), "The key has no meter, only a hint for its list");
        for (int i = 0; i < 40; i++) SealedArtifacts.tickCarried(p.level(), p);
        h.assertTrue(U.corruption(p) == 0 && !U.bound(p), "Carrying it adds no corruption and never binds");
        h.assertTrue(U.perCast(0) == 0 && U.perCast(9) == 0, "Casting costs no corruption at any Sequence");
        h.assertTrue(U.damageTaken() == 1 && U.damageDealt() == 1, "No hidden damage changes");
        U.reset(p);
        h.succeed();
    }

    /** The four prices are wired in: stillness, lost coordinates, the watcher, wild casting. */
    private static void prices(GameTestHelper h) {
        var list = U.drawbacks();
        h.assertTrue(list.contains(DoorStillness.DRAWBACK), "Standing still is a price");
        h.assertTrue(list.contains(DoorLostCoordinates.DRAWBACK), "Lost coordinates is a price");
        h.assertTrue(list.contains(DoorWatcher.DRAWBACK), "Someone watching is a price");
        h.assertTrue(list.contains(DoorWildCasting.DRAWBACK), "Seen abilities going off by themselves is a price");
        h.assertTrue(list.size() == 4, "And nothing else");
        h.succeed();
    }

    /** The Unshadowed helmet and creative are exempt from the prices; the powers still work for them. */
    private static void exempt(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.getInventory().add(key());
        h.assertTrue(!DoorUniqueness.exempt(p), "A survival player pays the prices");
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.UNSHADOWED_HELMET.get()));
        h.assertTrue(DoorUniqueness.exempt(p), "Under the Unshadowed helmet, no prices");
        p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        p.setGameMode(GameType.CREATIVE);
        h.assertTrue(DoorUniqueness.exempt(p), "Creative pays nothing");
        p.setGameMode(GameType.SURVIVAL);
        h.assertTrue(DoorUniqueness.exempt(null), "No player: nothing to charge");
        U.reset(p);
        h.succeed();
    }

    /** A seen ability's row: its own id, Sequence and name, and only one wait: DoorSeen's recovery, none of the row's own. */
    private static void seenRows(GameTestHelper h) {
        DoorSeen.Seen seen = new DoorSeen.Seen("test:ability", "Key Of Stars", 7, Component.literal("Test Step"));
        UniquePower row = DoorUniqueness.seenPower(seen, DoorUniqueness.SEEN_PREFIX + seen.abilityId());
        h.assertTrue(row.id().equals("door/seen/test:ability") && row.sequence() == 7 && row.name().equals("Test Step"),
                "The row keeps the ability's id, Sequence and name");
        h.assertTrue(row.ownCooldown() == 0, "The row adds no cooldown: DoorSeen.cast starts the one recovery");
        h.assertTrue(DoorUniqueness.seenCooldownSeconds(7) * 20 == DoorSeen.recovery(7), "What the key shows is DoorSeen's recovery");
        for (int s = 1; s <= 9 && DoorSeen.RECOVERY_ON; s++)
            h.assertTrue(DoorSeen.recovery(s - 1) > DoorSeen.recovery(s),
                    "Higher Sequences (lower numbers) wait longer: " + (s - 1) + " vs " + s);
        ServerPlayer p = player(h);
        p.getInventory().add(key());
        List<UniquePower> list = U.powers(p);
        h.assertTrue(list.stream().map(UniquePower::id).distinct().count() == list.size(), "No row twice in the list");
        U.reset(p);
        h.succeed();
    }

    /** R casts what is picked, in the spirit world too: Open a Door still works there (travel unseen), nothing is redirected. */
    private static void redirect(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.getInventory().add(key());
        h.assertTrue(!DoorHidden.isHidden(p), "Starts in the world");
        h.assertTrue(U.redirected(p, DoorUniqueness.OPEN_A_DOOR) == DoorUniqueness.OPEN_A_DOOR, "Open a Door stays Open a Door");
        h.assertTrue(U.redirected(p, DoorUniqueness.SPIRIT_WORLD) == DoorUniqueness.SPIRIT_WORLD, "The Spirit World stays itself");
        DoorHidden.toggle(p);
        if (DoorHidden.isHidden(p)) {
            h.assertTrue(U.redirected(p, DoorUniqueness.OPEN_A_DOOR) == DoorUniqueness.OPEN_A_DOOR,
                    "In the spirit world, Open a Door is still Open a Door");
            DoorHidden.forceExit(p);
            h.assertTrue(!DoorHidden.isHidden(p), "Forced out");
        }
        h.assertTrue(DoorUniqueness.OPEN_A_DOOR.ownCooldown() == 0 && DoorUniqueness.SPIRIT_WORLD.ownCooldown() == 0,
                "The key adds no wait of its own to Open a Door or the Spirit World");
        U.reset(p);
        h.succeed();
    }
}
