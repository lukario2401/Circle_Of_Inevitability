package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.bestiary.Bestiary;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.bestiary.ContractBurden;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.eternal_aeon.bestiary.Creature;
import net.lukario.circleofinevitability.combat.Countdown;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Luck;
import net.lukario.circleofinevitability.status.Transformed;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** The Eternal Aeon's keys 1 to 3 (docs/pathways/eternal_aeon/ETERNAL_AEON.md). Run: ./gradlew runGameTestServer -PeternalAeonTests */
public final class EternalAeonGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("eternal_aeon_descriptions", () -> EternalAeonGameTests::descriptions);
        FUNCTIONS.register("eternal_aeon_contracts", () -> EternalAeonGameTests::contracts);
        FUNCTIONS.register("eternal_aeon_beads", () -> EternalAeonGameTests::beads);
        FUNCTIONS.register("eternal_aeon_dance", () -> EternalAeonGameTests::dance);
        FUNCTIONS.register("eternal_aeon_rituals", () -> EternalAeonGameTests::rituals);
    }

    private EternalAeonGameTests() {}

    static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, EternalAeon.PATHWAY);
        SoulCore.setSequence(p, sequence);
        full(p);
        h.addCleanup(ok -> {
            EternalAeonContracts.clearAll(p);
            EternalAeon.clearState(p);
            Zone.close(p, EternalAeonDance.WALL);
            Countdown.cancel(p);
            if (Transformed.isTransformed(p)) Transformed.end(p);
            p.discard();
        });
        return p;
    }

    private static void full(ServerPlayer p) {
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
    }

    private static AbilityWheel.Result cast(ServerPlayer p, AbilityWheel wheel, String key) {
        full(p);
        return wheel.cast(p, wheel.entry(key), true);
    }

    /** Every entry says what it does; neither wheel has cooldowns; the Bestiary holds its 14 creatures. */
    private static void descriptions(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        for (AbilityWheel wheel : List.of(EternalAeon.DANCE, EternalAeon.RITUALS)) {
            h.assertTrue(wheel.noCooldowns(p), wheel.id() + " has no cooldowns");
            for (AbilityWheel.Entry entry : wheel.entries())
                h.assertTrue(entry.described() && !entry.description(p).isBlank(), entry.name() + " has hover text");
            h.assertTrue(wheel.entries().size() <= 6 && !wheel.showsAsList(), wheel.id() + " is a ring");
        }
        h.assertTrue(Bestiary.all().size() == 14, "14 creatures in the Bestiary, not " + Bestiary.all().size());
        for (Creature creature : Bestiary.all())
            h.assertTrue(creature.power() != null && Bestiary.byKey(creature.key()) == creature, creature.name() + " is whole");
        h.assertTrue(Beyonder.castAs(p, 7, () -> !Beyonder.hasSequence(p, 6) && Beyonder.hasSequence(p, 7)),
                "A borrowed power is held at its creature's Sequence");
        h.succeed();
    }

    /** Sign a possessing spirit: the price is paid, its burden comes; annulled, the burden lingers. */
    private static void contracts(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        var sl = h.getLevel();
        p.getInventory().add(new ItemStack(Items.ENDER_PEARL, 3));
        Creature enderman = Bestiary.byKey("minecraft:enderman");
        EternalAeonDance.possess(p, sl, enderman, null);
        h.assertTrue(EternalAeonDance.possessed(p), "The Enderman's spirit is in");
        EternalAeonContracts.signContract(p);
        AbilityList terms = AbilityList.openFor(p);
        h.assertTrue(terms != null && terms.id().endsWith("_terms"), "The terms are open");
        float health = p.getHealth();
        h.assertTrue(AbilityList.handleChoice(p, terms.id(), List.of(0)), "Signed");
        h.assertTrue(EternalAeonContracts.contracts(p).size() == 1, "One Contract");
        h.assertTrue(!EternalAeonDance.possessed(p), "The spirit went into the book");
        h.assertTrue(p.getHealth() < health, "Three hearts of blood were paid");
        int pearls = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(Items.ENDER_PEARL)) pearls += p.getInventory().getItem(i).getCount();
        h.assertTrue(p.isCreative() || pearls == 1, "Two pearls were paid, " + pearls + " left");
        h.assertTrue(EternalAeonContracts.burdens(p).stream().anyMatch(b -> b.burden() == ContractBurden.WATER_SHY), "Water-shy holds");
        String uid = EternalAeonContracts.contracts(p).getFirst().uid();
        h.assertTrue(EternalAeonContracts.annul(p, uid) && EternalAeonContracts.contracts(p).isEmpty(), "Annulled");
        h.assertTrue(EternalAeonContracts.burdens(p).stream().anyMatch(b -> b.burden() == ContractBurden.WATER_SHY), "The burden lingers a day");
        // the Contractee's 4th Contract weighs twice
        for (int i = 0; i < 4; i++) {
            EternalAeonDance.possess(p, sl, Bestiary.byKey("minecraft:slime"), null);
            p.getInventory().add(new ItemStack(Items.SLIME_BALL, 3));
            EternalAeonContracts.signContract(p);
            AbilityList.handleChoice(p, AbilityList.openFor(p).id(), List.of(0));
        }
        h.assertTrue(EternalAeonContracts.contracts(p).size() == 4, "Four Contracts");
        h.assertTrue(EternalAeonContracts.burdens(p).stream().anyMatch(b -> b.burden() == ContractBurden.STICKY && b.weight() >= 2),
                "The 4th weighs twice");
        h.succeed();
    }

    /** Beginning, Process, End: the third cast within 20 seconds is the End: half the cost. */
    private static void beads(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        h.assertTrue(cast(p, EternalAeon.DANCE, "wall_of_spirituality") == AbilityWheel.Result.DONE, "A wall");
        h.assertTrue(cast(p, EternalAeon.DANCE, "wall_of_spirituality") == AbilityWheel.Result.FREE, "Ended, free");
        h.assertTrue(!EternalAeon.isEnd(p), "Not yet the End after one cast");
        h.assertTrue(cast(p, EternalAeon.DANCE, "wall_of_spirituality") == AbilityWheel.Result.DONE, "A second wall");
        h.assertTrue(EternalAeon.isEnd(p), "The next cast is the End");
        h.assertTrue(EternalAeon.cost(p, 10) == 5, "The End costs half");
        h.assertTrue(EternalAeon.power(p, 9) > 1.3f, "The End lands a third stronger");
        EternalAeon.counted(p, h.getLevel());
        h.assertTrue(!EternalAeon.isEnd(p), "The beads start over");
        h.succeed();
    }

    /** The Summoning Dance: 3 seconds of dancing, then a spirit (the husk is no creature; a slime is). */
    private static void dance(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        h.spawnWithNoFreeWill(EntityTypes.SLIME, new Vec3(1.5, 1, 3.5));
        h.assertTrue(cast(p, EternalAeon.DANCE, "summoning_dance") == AbilityWheel.Result.DONE && Countdown.isRunning(p), "Dancing");
        // Mock players never tick, so the dance's countdown is ended by hand and the answer taken directly.
        Countdown.cancel(p);
        EternalAeonDance.Answer answered = EternalAeonDance.answer(p, h.getLevel());
        h.assertTrue(answered != null && answered.creature().key().equals("minecraft:slime"),
                "The slime's spirit answered, not " + (answered == null ? "none" : answered.creature().key()));
        EternalAeonDance.possess(p, h.getLevel(), answered.creature(), answered.from());
        h.assertTrue(cast(p, EternalAeon.DANCE, "summoning_dance") == AbilityWheel.Result.DONE, "Elastic Body, borrowed");
        h.succeed();
    }

    /** Ritual Spells: a gift moves bad luck, a hide makes a husk a pig and back, an exorcism unmakes a vex. */
    private static void rituals(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        var sl = h.getLevel();
        Luck.set(p, -40);
        p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(Items.STICK));
        p.getInventory().add(new ItemStack(Items.RESIN_CLUMP, 1));
        h.assertTrue(cast(p, EternalAeon.RITUALS, "misfortune_gift") == AbilityWheel.Result.DONE, "The gift is prayed");
        h.assertTrue(Luck.balance(p) >= 0 && EternalAeonRituals.isGift(p.getOffhandItem()), "Your luck mends; the stick holds it");
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 3.5));
        EternalAeonRituals.taken(husk, p.getOffhandItem(), null);
        h.assertTrue(!EternalAeonRituals.isGift(p.getOffhandItem()), "Taken by the husk: the gift is spent");
        h.assertTrue(Transformed.into(husk, EntityTypes.PIG, 100) && husk.isInvisible() && Transformed.bodyOf(husk) != null, "A husk in a pig's hide");
        Transformed.end(husk);
        h.assertTrue(!husk.isInvisible() && !Transformed.isTransformed(husk), "Back again");
        Mob vex = h.spawnWithNoFreeWill(EntityTypes.VEX, new Vec3(0.5, 2, 2.5));
        h.assertTrue(EternalAeonRituals.exorcise(p, sl, 1f) >= 2 && !vex.isAlive() && !husk.isAlive(), "The vex and the weak husk are banished");
        for (int q = 0; q < 4; q++) h.assertTrue(!EternalAeonRituals.answer(p, sl, q).isBlank(), "The dead answer question " + q);
        h.succeed();
    }
}
