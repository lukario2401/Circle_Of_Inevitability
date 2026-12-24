package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.Level;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Devoured;
import net.lukario.circleofinevitability.combat.Dome;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.item.BeyonderCharacteristic;
import net.lukario.circleofinevitability.item.BeyonderCharacteristicItem;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Exile;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** Key 6 of the Tail Devourer Pathway: the Sea Monster, the Hydra and what grows from an eaten characteristic. */
public final class TailDevourerHydraGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("tail_devourer_sea_maelstrom", () -> TailDevourerHydraGameTests::maelstrom);
        FUNCTIONS.register("tail_devourer_sea_whole", () -> TailDevourerHydraGameTests::whole);
        FUNCTIONS.register("tail_devourer_sea_thrown", () -> TailDevourerHydraGameTests::thrown);
        FUNCTIONS.register("tail_devourer_sea_cut_free", () -> TailDevourerHydraGameTests::cutFree);
        FUNCTIONS.register("tail_devourer_sea_dimension", () -> TailDevourerHydraGameTests::dimension);
        FUNCTIONS.register("tail_devourer_sea_breach", () -> TailDevourerHydraGameTests::breach);
        FUNCTIONS.register("tail_devourer_hydra_seal", () -> TailDevourerHydraGameTests::seal);
        FUNCTIONS.register("tail_devourer_hydra_heads", () -> TailDevourerHydraGameTests::heads);
        FUNCTIONS.register("tail_devourer_hydra_eating", () -> TailDevourerHydraGameTests::eating);
        FUNCTIONS.register("tail_devourer_hydra_artifact", () -> TailDevourerHydraGameTests::artifact);
        FUNCTIONS.register("tail_devourer_hydra_drops", () -> TailDevourerHydraGameTests::drops);
    }

    private TailDevourerHydraGameTests() {}

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence, double x, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(x, 1, z));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.getFoodData().setFoodLevel(10);
        p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        p.setHealth(100);
        h.addCleanup(ok -> {
            TailDevourer.clearState(p);
            Stomach.empty(p);
            SoulCore.setPathway(p, "none");
            p.discard();
        });
        return p;
    }

    private static ServerPlayer eater(GameTestHelper h, int sequence) {
        return player(h, TailDevourer.PATHWAY, sequence, 1.5, 0.5);
    }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        return mob;
    }

    private static boolean near(double a, double b) {
        return Math.abs(a - b) < 0.01;
    }

    /** It grinds what is strong and digests what is weak: 2 food and a heart. */
    private static void maelstrom(GameTestHelper h) {
        ServerPlayer p = eater(h, 4);
        ServerLevel sl = h.getLevel();
        LivingEntity well = mob(h, EntityTypes.HUSK, 1.5, 1.5), weak = mob(h, EntityTypes.HUSK, 0.5, 1.5);
        weak.setHealth(9);
        p.setHealth(50);
        TailDevourerSeaMonster.dragsDown(p, well, sl, p.position(), 8, 4);
        h.assertTrue(near(well.getHealth(), 20), "It bites once a second");
        TailDevourerSeaMonster.dragsDown(p, weak, sl, p.position(), 8, 4);
        h.assertFalse(weak.isAlive(), "Digested at once");
        h.assertTrue(p.getFoodData().getFoodLevel() == 12 && near(p.getHealth(), 52), "2 food and a heart");
        TailDevourerSeaMonster.dragsDown(p, well, sl, p.position(), 8, 0);
        h.assertTrue(well.getHealth() < 6, "20 at the mouth: " + well.getHealth());
        h.succeed();
    }

    /** Down alive, slowly digested, then food. No boss fits. */
    private static void whole(GameTestHelper h) {
        ServerPlayer p = eater(h, 4);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5), boss = mob(h, EntityTypes.HUSK, 0.5, 2.5);
        boss.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
        p.setHealth(50);
        h.assertFalse(TailDevourerSeaMonster.swallowWhole(p, boss, sl), "More than one mouthful");
        h.assertTrue(TailDevourerSeaMonster.swallowWhole(p, husk, sl), "Swallowed");
        h.assertTrue(Exile.isExiled(husk) && Stomach.of(p).size() == 1 && Stomach.of(p).getFirst().kind == Morsels.CREATURE, "Alive, in there");
        h.runAfterDelay(90, () -> {
            h.assertTrue(!husk.isAlive() && Stomach.of(p).isEmpty(), "Digested");
            h.assertTrue(p.getFoodData().getFoodLevel() == 16 && near(p.getHealth(), 58), "6 food, 4 hearts: " + p.getFoodData().getFoodLevel() + ", " + p.getHealth());
            h.succeed();
        });
    }

    /** Spat at somebody: both take the health it had left. */
    private static void thrown(GameTestHelper h) {
        ServerPlayer p = eater(h, 4);
        ServerLevel sl = h.getLevel();
        Mob small = mob(h, EntityTypes.CHICKEN, 0.5, 1.5), husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        small.setHealth(3);
        h.assertTrue(TailDevourerSeaMonster.swallowWhole(p, small, sl), "Swallowed");
        h.assertTrue(Stomach.spit(p, sl, Stomach.newest(p), husk, husk.getEyePosition(), 1), "Spat");
        h.runAfterDelay(20, () -> {
            h.assertTrue(husk.getHealth() < 20 && husk.getHealth() >= 17, "It hits for what it had left: " + husk.getHealth());
            h.assertFalse(small.isAlive(), "And that was all it had");
            h.succeed();
        });
    }

    /** 30 damage from inside. Nobody outside reaches them meanwhile. */
    private static void cutFree(GameTestHelper h) {
        ServerPlayer p = eater(h, 4), other = player(h, "Sun", 9, 1.5, 2.5);
        ServerLevel sl = h.getLevel();
        LivingEntity husk = mob(h, EntityTypes.HUSK, 0.5, 2.5);
        h.assertTrue(TailDevourerSeaMonster.swallowWhole(p, other, sl) && TailDevourerSeaMonster.isSwallowed(other), "Swallowed");
        other.hurtServer(sl, sl.damageSources().mobAttack(husk), 10);
        h.assertTrue(near(other.getHealth(), 100), "Out of reach");
        p.hurtServer(sl, sl.damageSources().playerAttack(other), 40);
        h.assertTrue(p.getHealth() < 75, "It hurts");
        h.runAfterDelay(3, () -> {
            h.assertFalse(TailDevourerSeaMonster.isSwallowed(other), "Cut free");
            h.assertTrue(Stomach.of(p).isEmpty() && other.isAlive(), "And out of it");
            h.succeed();
        });
    }

    /** Whoever leaves for another dimension takes a swallowed creature along; a swallowed player stays where they are. */
    private static void dimension(GameTestHelper h) {
        ServerPlayer p = eater(h, 4), other = player(h, "Sun", 9, 1.5, 2.5);
        ServerLevel sl = h.getLevel(), nether = sl.getServer().getLevel(Level.NETHER);
        Mob husk = mob(h, EntityTypes.HUSK, 0.5, 2.5);
        Vec3 stood = p.position();
        h.assertTrue(TailDevourerSeaMonster.swallowWhole(p, husk, sl) && TailDevourerSeaMonster.swallowWhole(p, other, sl), "Both swallowed");
        p.teleport(new TeleportTransition(nether, new Vec3(0.5, 100, 0.5), Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
        h.assertTrue(p.level() == nether && husk.isRemoved(), "The creature came along");
        h.assertTrue(Stomach.of(p).getFirst().thing instanceof TailDevourerSeaMonster.Swallowed, "Still in there");
        LivingEntity inside = ((TailDevourerSeaMonster.Swallowed) Stomach.of(p).getFirst().thing).one();
        h.assertTrue(inside != husk && inside.level() == nether && Exile.isExiled(inside), "With a new body");
        h.runAfterDelay(3, () -> {
            h.assertTrue(!TailDevourerSeaMonster.isSwallowed(other) && other.level() == sl && other.position().distanceTo(stood) < 5, "The player is out, where they were");
            Stomach.empty(p);
            h.assertTrue(!Exile.isExiled(inside) && inside.distanceTo(p) < 5, "And the creature is out beside its eater");
            inside.discard();
            h.succeed();
        });
    }

    /** Untouchable on the way, then mouth first. */
    private static void breach(GameTestHelper h) {
        ServerPlayer p = eater(h, 4);
        ServerLevel sl = h.getLevel();
        LivingEntity husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        husk.setNoGravity(true);
        h.assertTrue(TailDevourerSeaMonster.breach(p, sl, husk.position()), "Down it goes");
        h.assertFalse(TailDevourerSeaMonster.breach(p, sl, husk.position()), "Only once at a time");
        p.hurtServer(sl, sl.damageSources().mobAttack(husk), 10);
        h.assertTrue(TailDevourerSeaMonster.isUnder(p) && near(p.getHealth(), 100), "Only a fin");
        h.runAfterDelay(20, () -> {
            h.assertFalse(TailDevourerSeaMonster.isUnder(p), "Up again");
            h.assertFalse(husk.isAlive(), "24 damage");
            h.succeed();
        });
    }

    /** Somebody else's dome goes down, and stands again as its eater's own. A friend is freed the same way. */
    private static void seal(GameTestHelper h) {
        ServerPlayer p = eater(h, 3);
        ServerLevel sl = h.getLevel();
        LivingEntity husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        h.assertFalse(TailDevourerHydra.devourTheSeal((LivingEntity) p, sl), "Nothing there");
        Dome.at(husk.position(), 5).lasts(400).raise(husk, sl, "test_dome");
        Spells.faceNow(p, husk.position().add(0, 6, 0));
        h.assertTrue(TailDevourerHydra.devourTheSeal((LivingEntity) p, sl), "Eaten");
        h.assertFalse(Dome.isRaised(husk, "test_dome"), "It is gone");
        Stomach.Morsel morsel = Stomach.newest(p);
        h.assertTrue(morsel != null && morsel.kind == Morsels.SEAL, "And in the Stomach");
        Vec3 there = husk.position();                           // whoever stands in the way of a dome is put out of it
        h.assertTrue(Stomach.spit(p, sl, morsel, null, there, 1) && Dome.raisedAt(sl, there).stream().anyMatch(one -> one.owner() == p), "It stands again, and it is theirs");
        AbilityLock.apply(husk, 200);
        h.assertTrue(Seals.isHeld(husk) && Seals.freed(husk, sl, one -> false) && !AbilityLock.isLocked(husk), "A lock is food too");
        h.succeed();
    }

    /** A killing blow takes a head, two small ones strike for it, and the next one has to wait. */
    private static void heads(GameTestHelper h) {
        ServerPlayer p = eater(h, 3);
        ServerLevel sl = h.getLevel();
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 2.5);
        h.assertFalse(TailDevourerHydra.headCanFall(p), "It has no heads yet");
        h.assertTrue(Heads.grow(p, "Sun", 5, "") && Heads.grow(p, "Red Priest", 6, ""), "Two heads");
        h.assertTrue(TailDevourerHydra.nineStrikes((LivingEntity) p, sl) == 3, "And its own");
        p.hurtServer(sl, sl.damageSources().magic(), 1000);
        h.assertTrue(p.isAlive() && near(p.getHealth(), 100), "A head died instead");
        List<TailDevourerHydra.Head> all = TailDevourerHydra.heads(p);
        h.assertTrue(all.get(0).fallenFor() == 0 && all.get(1).fallenFor() > 5900 && TailDevourerHydra.isTwin(all.get(1)), "The youngest one");
        h.assertFalse(TailDevourerHydra.headCanFall(p), "Not again so soon");
        h.assertTrue(TailDevourerHydra.strikeWith(p, husk, sl, 1, 1), "Two small ones stand in for it");
        DeathSaves.endGrace(p);
        TailDevourerHydra.regrow(p);
        h.assertTrue(TailDevourerHydra.heads(p).stream().allMatch(one -> one.fallenFor() == 0) && TailDevourerHydra.headCanFall(p), "All back");
        h.runAfterDelay(30, () -> {
            h.assertFalse(husk.isAlive(), "Struck");
            h.succeed();
        });
    }

    /** No gamble: 3 minutes, one ability for good, a head at Sequence 3. Their own Pathway still advances them. */
    private static void eating(GameTestHelper h) {
        ServerPlayer p = eater(h, 4);
        ServerLevel sl = h.getLevel();
        ItemStack sun = BeyonderCharacteristicItem.of("Sun", 7);
        sun.setCount(2);
        h.assertFalse(Eating.eats(p, sl, sun, new BeyonderCharacteristic(TailDevourer.PATHWAY, 3)), "Their own is no food");
        h.assertTrue(Eating.eats(p, sl, sun, new BeyonderCharacteristic("Sun", 7)) && sun.getCount() == 1, "Eaten");
        h.assertTrue(Eating.eats(p, sl, sun, new BeyonderCharacteristic("Sun", 7)) && sun.getCount() == 1, "One at a time");
        var choices = Eating.choices(p);
        h.assertTrue(!choices.isEmpty() && choices.stream().allMatch(one -> one.sequence() >= 7), "Up to its Sequence");
        h.assertFalse(Eating.keep(p, choices.getFirst()), "Not digested yet");
        Eating.digest(p, Eating.DIGESTS);
        h.assertTrue(Eating.keep(p, choices.getFirst()) && !Eating.isDigesting(p), "Kept");
        h.assertTrue(Devoured.of(p).stream().anyMatch(one -> one.id().equals(choices.getFirst().id())), "It is theirs");
        h.assertTrue(TailDevourerHunger.appetite(p) == 1, "It has its price");
        h.assertTrue(TailDevourerHydra.heads(p).isEmpty(), "No head at Sequence 4");
        SoulCore.setSequence(p, 3);
        h.assertTrue(TailDevourerHydra.heads(p).size() == 1 && TailDevourerHydra.heads(p).getFirst().id().equals(choices.getFirst().id()), "It grows at 3");
        for (int i = 1; i < Heads.ROOM; i++) h.assertTrue(Heads.grow(p, "Moon", 5, ""), "There is room for eight");
        h.assertFalse(Heads.grow(p, "Door", 5, ""), "And no more");
        Eating.replaceHead(p, 0, "Door", 5, "");
        h.assertTrue(TailDevourerHydra.heads(p).size() == 8 && TailDevourerHydra.heads(p).getLast().pathway().equals("Door"), "One gives way");
        h.assertTrue(Devoured.of(p).size() == 1, "Its ability stays");
        h.succeed();
    }

    /** The Brooch is gone, its light is not. */
    private static void artifact(GameTestHelper h) {
        ServerPlayer p = eater(h, 4);
        ServerLevel sl = h.getLevel();
        ItemStack brooch = new ItemStack(ModItems.SUN_BROOCH.get());
        h.assertTrue(Eating.eatsArtifact(p, sl, brooch) && brooch.isEmpty(), "Eaten");
        Eating.digest(p, Eating.DIGESTS);
        Eating.choose(p);
        h.assertTrue(Devoured.of(p).stream().anyMatch(one -> one.id().equals("wheel/tail_devourer_eaten/purification")), "Its power stays");
        h.assertTrue(Devoured.keyOf(Devoured.of(p).getFirst().power()) == 6, "On key 6");
        h.assertTrue(Heads.of(p).size() == 1 && Heads.of(p).getFirst().pathway().equals("Sun"), "And it is a head");
        h.succeed();
    }

    /** A head comes apart from the dead, for a player and for a mob; its ability goes with it. */
    private static void drops(GameTestHelper h) {
        ServerPlayer p = eater(h, 3), winner = player(h, "Sun", 5, 1.5, 2.5);
        ServerLevel sl = h.getLevel();
        Heads.grow(p, "Sun", 5, "");
        Heads.grow(p, "Moon", 6, "");
        TailDevourerHunger.addAppetite(p, 2);
        h.assertTrue(TailDevourerHydra.dropHeads(p, winner, sl) == 1 && Heads.of(p).size() == 1 && TailDevourerHunger.appetite(p) == 1, "One of a player's");
        Mob husk = mob(h, EntityTypes.HUSK, 0.5, 1.5);
        BeyonderMobs.make(husk, TailDevourer.PATHWAY, 3);
        int count = TailDevourerHydra.heads(husk).size();
        h.assertTrue(count >= 3 && count <= 8 && TailDevourerHydra.heads(husk).equals(TailDevourerHydra.heads(husk)), "3 to 8, always the same");
        h.assertTrue(TailDevourerHydra.headCanFall(husk), "Each killing blow costs it one");
        h.assertTrue(TailDevourerHydra.dropHeads(husk, winner, sl) == 1, "One of a mob's");
        SoulCore.setPathway(winner, TailDevourer.PATHWAY);
        h.assertTrue(TailDevourerHydra.dropHeads(husk, winner, sl) == count, "Another Tail Devourer gets them all");
        h.assertFalse(sl.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(3), one -> one.getItem().is(ModItems.BEYONDER_CHARACTERISTIC.get())).isEmpty(), "They lie there");
        h.succeed();
    }
}
