package net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SequenceCommands;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.profane_presbyter.ProfanePresbyterGrazing;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** Beyonder mobs (docs/BEYONDER_MOBS.md). Run: ./gradlew runGameTestServer -PbeyonderMobTests */
public final class BeyonderMobGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("beyonder_mob_every_pathway", () -> BeyonderMobGameTests::everyPathway);
        FUNCTIONS.register("beyonder_mob_kits_cast", () -> BeyonderMobGameTests::kitsCast);
        FUNCTIONS.register("beyonder_mob_friend", () -> BeyonderMobGameTests::friend);
        FUNCTIONS.register("beyonder_mob_dummy", () -> BeyonderMobGameTests::dummy);
    }

    private BeyonderMobGameTests() {}

    /** Every Pathway can be rolled for hostile mobs and bosses, and a mob of one with stealable powers has a soul worth grazing. */
    private static void everyPathway(GameTestHelper h) {
        java.util.List<String> empty = new java.util.ArrayList<>();
        for (String pathway : SequenceCommands.PATHWAYS) {
            h.assertTrue(BeyonderMobRules.HOSTILE.pathways().contains(pathway), "Hostile mobs can be " + pathway);
            h.assertTrue(BeyonderMobRules.BOSS.pathways().contains(pathway), "Bosses can be " + pathway);
            Husk mob = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 1.5));
            h.assertTrue(BeyonderMobs.make(mob, pathway, 5), "A Husk can be a " + pathway + " Beyonder");
            h.assertTrue(pathway.equals(BeyonderMobs.pathway(mob)) && BeyonderMobs.sequence(mob) == 5, pathway + " is saved on it");
            boolean takeable = net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.PathwayAbilities.of(pathway)
                    .stream().anyMatch(a -> a.stealable() && a.sequence() >= 5);   // (all-own-Pathway ones, like Author, have none)
            if (takeable && ProfanePresbyterGrazing.soulOf(mob).abilities().isEmpty()) empty.add(pathway);
            mob.discard();
        }
        h.assertTrue(empty.isEmpty(), "These Pathways' mobs have nothing to graze: " + empty);
        h.succeed();
    }

    /**
     * Every Pathway has mob abilities, and each of them goes off (a Sequence 0 Husk at another Husk) without an error.
     * Its cast may refuse (when() aside, some need room or a hurt friend), but never throw.
     */
    private static void kitsCast(GameTestHelper h) {
        java.util.List<String> none = new java.util.ArrayList<>();
        java.util.List<String> broken = new java.util.ArrayList<>();
        java.util.List<net.minecraft.world.entity.Entity> spawned = new java.util.ArrayList<>();
        for (String pathway : SequenceCommands.PATHWAYS) {
            java.util.List<MobAbility> kit = MobAbilities.of(pathway);
            if (kit.isEmpty()) {
                none.add(pathway);
                continue;
            }
            for (MobAbility ability : kit) {
                Husk mob = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(0.5, 1, 0.5));
                Husk target = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(2.5, 1, 2.5));
                BeyonderMobs.make(mob, pathway, 0);
                mob.setTarget(target);
                try {
                    ability.cast().run(mob, target, h.getLevel());
                } catch (RuntimeException e) {
                    broken.add(ability.id() + ": " + e);
                }
                spawned.add(mob);
                spawned.add(target);
            }
        }
        h.assertTrue(broken.isEmpty(), "Mob abilities that threw: " + broken);
        h.assertTrue(none.isEmpty(), "Pathways whose mobs cast nothing: " + none);
        // the delayed parts (storms, zones, prophecies) run out while they all still stand
        h.runAfterDelay(140, () -> {
            for (net.minecraft.world.entity.Entity one : spawned) one.discard();
            h.succeed();
        });
    }

    private static net.minecraft.server.level.ServerPlayer player(GameTestHelper h) {
        String name = "cmd" + java.util.UUID.randomUUID().toString().substring(0, 6);
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), name), false);
        var p = new net.minecraft.server.level.ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 1.5));
        p.setPos(at.x, at.y, at.z);
        p.setNoGravity(true);
        h.addCleanup(ok -> h.getLevel().getServer().getPlayerList().remove(p));
        return p;
    }

    /** A friend never targets its friend, sides with them, is on their Friends list, and lets go when sent away. */
    private static void friend(GameTestHelper h) {
        var p = player(h);
        Husk mob = h.spawn(EntityTypes.HUSK, new Vec3(0.5, 1, 0.5));
        Husk other = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(2.5, 1, 0.5));
        h.addCleanup(ok -> { mob.discard(); other.discard(); });
        BeyonderMobs.make(mob, "Hand Of Order", 5);
        h.assertTrue(MobFriends.befriend(mob, p), "It befriends the player");
        h.assertTrue(MobFriends.isFriendOf(mob, p) && net.lukario.circleofinevitability.combat.Friends.contains(p, mob), "Saved both ways");
        mob.setTarget(p);
        h.assertTrue(mob.getTarget() == null, "It cannot target its friend");
        h.assertTrue(!MobSpells.isEnemy(mob, p) && MobSpells.isFriend(mob, p), "Its spells spare its friend");
        h.assertTrue(net.lukario.circleofinevitability.combat.Spells.isFriend(p, mob), "Its friend's spells spare it");
        h.assertTrue(MobSpells.isEnemy(mob, other), "Monsters are its enemies");
        MobFriends.setOrder(mob, MobFriends.Order.STAY);
        h.assertTrue(MobFriends.order(mob) == MobFriends.Order.STAY, "It takes orders");
        MobCommand.openMenu(p, mob);
        var list = net.lukario.circleofinevitability.menu.AbilityList.openFor(p);
        h.assertTrue(list != null && list.rows().size() == MobAbilities.knownBy(mob).size(), "The menu lists its abilities");
        MobFriends.unfriend(mob);
        h.assertTrue(!MobFriends.isFriendMob(mob) && !net.lukario.circleofinevitability.combat.Friends.contains(p, mob), "Sent away");
        h.succeed();
    }

    /** A dummy (every lock on) does not walk, target or turn, and still casts what it is told to. */
    private static void dummy(GameTestHelper h) {
        var p = player(h);
        Husk mob = h.spawn(EntityTypes.HUSK, new Vec3(0.5, 1, 2.5));
        h.addCleanup(ok -> mob.discard());
        BeyonderMobs.make(mob, "Hand Of Order", 0);
        for (MobCommand.Lock lock : MobCommand.Lock.values()) MobCommand.lock(mob, lock, true, null);
        MobCommand.setFreeCasts(mob, true);
        Vec3 start = mob.position();
        float yaw = mob.getYHeadRot();
        mob.setTarget(p);
        h.assertTrue(mob.getTarget() == null, "Attacks locked: no target");
        h.runAfterDelay(60, () -> {
            h.assertTrue(mob.getTarget() == null, "Still no target");
            h.assertTrue(mob.position().subtract(start).horizontalDistance() < 0.3, "It did not walk: " + mob.position().subtract(start));
            h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(mob.getYHeadRot() - yaw)) < 1f, "It did not turn");
            boolean cast = false;
            for (MobAbility ability : MobAbilities.knownBy(mob)) {
                if (MobCommand.order(p, mob, ability).getString().contains(" casts ")) { cast = true; break; }
            }
            h.assertTrue(cast, "It casts on order");
            Husk shown = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(2.5, 1, 0.5));
            h.addCleanup(ok -> shown.discard());
            BeyonderMobs.make(shown, "Hand Of Order", 7);
            MobCommand.lock(shown, MobCommand.Lock.MOVEMENT, true, null);
            MobStats.show(shown, true);
            shown.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 3f);
            String stats = MobStats.text(shown);
            h.assertTrue(stats.contains("❤") && stats.contains("Last hit ") && stats.contains("Locked"), "Stats readout: " + stats.replace("\n", " / "));
            MobCommand.unlockAll(mob);
            h.assertTrue(!MobCommand.movementLocked(mob) && !MobCommand.attacksLocked(mob), "Unlocked");
            h.succeed();
        });
    }
}
