package net.lukario.circleofinevitability.item.artifacts.death;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Spells;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Real-server checks for the Death servant that need no lantern: it leaves at once without one, it is its owner's
 * ally, it takes a guarded blow for a share of the damage, and casting pays the price and starts the cooldown.
 * Run with -PdeathServantTests.
 */
public final class DeathServantGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("death_servant_leaves", () -> DeathServantGameTests::leaves);
        FUNCTIONS.register("death_servant_guards", () -> DeathServantGameTests::guards);
        FUNCTIONS.register("death_servant_casts", () -> DeathServantGameTests::casts);
        FUNCTIONS.register("death_servant_favourites", () -> DeathServantGameTests::favourites);
        FUNCTIONS.register("death_servant_corruption", () -> DeathServantGameTests::corruption);
    }
    private DeathServantGameTests() {}

    private static ServerPlayer player(GameTestHelper h) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "death-servant-test"), false);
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

    private static void leaves(GameTestHelper h) {
        ServerPlayer p = player(h);
        DeathServant servant = DeathServants.summon(p);
        h.assertTrue(DeathServants.of(p) == servant, "It answers its summoner");
        h.assertTrue(Spells.isFriend(p, servant) && !Spells.isEnemy(p, servant), "It is on its owner's side");
        servant.tick();
        h.assertTrue(servant.isRemoved(), "Without the lantern it goes back in at once");
        h.assertTrue(DeathServants.of(p) == null && DeathServants.returnsIn(p) == 0, "Going back in costs nothing");
        h.succeed();
    }

    private static void guards(GameTestHelper h) {
        ServerPlayer p = player(h);
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 2.5));
        DeathServant servant = DeathServants.summon(p);
        servant.setMode(ServantMode.GUARD);
        float before = servant.getHealth();
        boolean took = servant.intercept(h.getLevel(), p, p.damageSources().mobAttack(husk), 10f);
        h.assertTrue(took, "Guarding, it takes the blow meant for its owner");
        float taken = before - servant.getHealth();
        h.assertTrue(taken > 0 && taken < 5.1f, "It takes at most half of it (its armour softens that)");
        h.assertTrue(!servant.intercept(h.getLevel(), p, p.damageSources().mobAttack(husk), 10f), "Then it must recover first");
        servant.discard();
        husk.discard();
        h.succeed();
    }

    private static void casts(GameTestHelper h) {
        ServerPlayer p = player(h);
        DeathServant servant = DeathServants.summon(p);
        int[] used = {0};
        ServantAbility test = new ServantAbility() {
            public String id() { return "test_reap"; }
            public int sequence() { return 9; }
            public Role role() { return Role.MELEE; }
            public int cooldownTicks() { return 100; }
            public boolean requiresAwake() { return false; }
            public boolean canUse(DeathServant s, Player o, @Nullable LivingEntity t) { return true; }
            public void use(DeathServant s, Player o, @Nullable LivingEntity t) { used[0]++; }
        };
        float food = exhaustion(p);
        h.assertTrue(servant.cast(h.getLevel(), p, null, test, h.getLevel().getGameTime()), "It casts");
        h.assertTrue(used[0] == 1, "The ability ran");
        h.assertTrue(servant.cooldownLeft(test) == Math.round(100 * DeathServant.ABILITY_COOLDOWN), "Its cooldown started (awake: x ABILITY_COOLDOWN)");
        h.assertTrue(exhaustion(p) > food, "Every cast tires its owner");
        servant.discard();
        h.succeed();
    }

    private static void favourites(GameTestHelper h) {
        ServerPlayer p = player(h);
        ServantAbility a = ServantAbilities.all().get(0), b = ServantAbilities.all().get(1);
        h.assertTrue(ServantFavourites.of(p).isEmpty(), "No favourites at first");
        h.assertTrue(ServantFavourites.toggle(p, a.id()) && ServantFavourites.toggle(p, b.id()), "Starred two");
        h.assertTrue(ServantFavourites.of(p).equals(new java.util.LinkedHashSet<>(java.util.List.of(a.id(), b.id()))), "Both are saved");
        h.assertTrue(!ServantFavourites.toggle(p, a.id()) && ServantFavourites.of(p).size() == 1, "Unstarred one");
        var random = net.minecraft.util.RandomSource.create(7);
        ServantAbility shallow = ServantAbilities.byId("spirit_vision"), deep = ServantAbilities.byId("eternal_sleep");
        int listened = 0, shallows = 0, tries = 6000;
        for (int i = 0; i < tries; i++) {
            ServantAbility pick = ServantFavourites.pick(random, true, 0f, java.util.List.of(shallow, deep));
            if (pick != null) listened++;
            if (pick == shallow) shallows++;
        }
        float rate = listened / (float) tries;
        h.assertTrue(Math.abs(rate - ServantFavourites.LISTENS) < .04f, "No flame: it listens about LISTENS of the time: " + rate);
        float share = ServantFavourites.weight(shallow.sequence())
                / (ServantFavourites.weight(shallow.sequence()) + ServantFavourites.weight(deep.sequence()));
        h.assertTrue(Math.abs(shallows / (float) listened - share) < .04f, "A deeper favourite comes less often");
        h.assertTrue(ServantFavourites.listens(true, 1f) > ServantFavourites.listens(true, 0f), "More flame, it listens more");
        h.assertTrue(ServantFavourites.pick(random, true, 0f, java.util.List.of()) == null, "No ready favourite: it picks for itself");
        h.assertTrue(ServantAbilities.all().stream().anyMatch(x -> x.id().startsWith("ferry_man_")), "It knows the Ferry Man's abilities");
        h.assertTrue(ServantFavourites.icon("spirit_vision").equals("ability_menus/pale_emperor/spirit_vision"),
                "Pale Emperor abilities show the Pale Emperor wheel's icon");
        h.assertTrue(ServantFavourites.name("ferry_man_bone_spikes").equals("Bone Spikes"), "Ferry Man names come from its mob kit");
        h.assertTrue(!ServantFavourites.name("spirit_vision").isEmpty(), "Names come from the English file");
        h.succeed();
    }

    private static void corruption(GameTestHelper h) {
        ServerPlayer p = player(h);
        DeathServant servant = DeathServants.summon(p);
        h.assertTrue(servant.might() == 1f && servant.haste() == 1f, "No flame: as written");
        servant.setFlame(100);
        h.assertTrue(Math.abs(servant.might() - (1 + DeathServant.CORRUPTION_MIGHT)) < 1e-4, "Full flame: mightier");
        h.assertTrue(Math.abs(servant.haste() - (1 - DeathServant.CORRUPTION_HASTE)) < 1e-4, "Full flame: faster");
        servant.discard();
        h.succeed();
    }

    /** FoodData has no getter for exhaustion on 26.2; the dev game runs with official names, so read the field. */
    private static float exhaustion(Player p) {
        try {
            java.lang.reflect.Field f = net.minecraft.world.food.FoodData.class.getDeclaredField("exhaustionLevel");
            f.setAccessible(true);
            return f.getFloat(p.getFoodData());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
