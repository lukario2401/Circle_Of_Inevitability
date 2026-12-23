package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary.Bestiary;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary.ContractBurden;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.angel_of_redemption.bestiary.Creature;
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

/** The Eternal Aeon Pathway's seven keys (docs/pathways/angel_of_redemption/ANGEL_OF_REDEMPTION.md). Run: ./gradlew runGameTestServer -PangelOfRedemptionTests */
public final class AngelOfRedemptionGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("angel_of_redemption_descriptions", () -> AngelOfRedemptionGameTests::descriptions);
        FUNCTIONS.register("angel_of_redemption_contracts", () -> AngelOfRedemptionGameTests::contracts);
        FUNCTIONS.register("angel_of_redemption_beads", () -> AngelOfRedemptionGameTests::beads);
        FUNCTIONS.register("angel_of_redemption_dance", () -> AngelOfRedemptionGameTests::dance);
        FUNCTIONS.register("angel_of_redemption_rituals", () -> AngelOfRedemptionGameTests::rituals);
        FUNCTIONS.register("angel_of_redemption_endurance", () -> AngelOfRedemptionGameTests::endurance);
        FUNCTIONS.register("angel_of_redemption_fate", () -> AngelOfRedemptionGameTests::fate);
        FUNCTIONS.register("angel_of_redemption_circle", () -> AngelOfRedemptionGameTests::circle);
        FUNCTIONS.register("angel_of_redemption_form", () -> AngelOfRedemptionGameTests::form);
        FUNCTIONS.register("angel_of_redemption_trinity", () -> AngelOfRedemptionGameTests::trinity);
    }

    private AngelOfRedemptionGameTests() {}

    static ServerPlayer player(GameTestHelper h, int sequence) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(1.5, 1, 0.5));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, AngelOfRedemption.PATHWAY);
        SoulCore.setSequence(p, sequence);
        full(p);
        h.addCleanup(ok -> {
            AngelOfRedemptionContracts.clearAll(p);
            AngelOfRedemption.clearState(p);
            var circle = net.lukario.circleofinevitability.status.Circle.ownedBy(p);
            if (circle != null) circle.close();
            Zone.close(p, AngelOfRedemptionDance.WALL);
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
        for (AbilityWheel wheel : List.of(AngelOfRedemption.DANCE, AngelOfRedemption.RITUALS, AngelOfRedemption.ENDURANCE, AngelOfRedemption.FATE, AngelOfRedemption.CIRCLE, AngelOfRedemption.TRINITY)) {
            h.assertTrue(wheel.noCooldowns(p), wheel.id() + " has no cooldowns");
            for (AbilityWheel.Entry entry : wheel.entries())
                h.assertTrue(entry.described() && !entry.description(p).isBlank(), entry.name() + " has hover text");
            h.assertTrue(wheel.showsAsList() == (wheel.entries().size() > AbilityWheel.LIST_ABOVE), wheel.id() + " is a ring, or a list when it holds more than 6");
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
        AngelOfRedemptionDance.possess(p, sl, enderman, null);
        h.assertTrue(AngelOfRedemptionDance.possessed(p), "The Enderman's spirit is in");
        h.assertTrue(AngelOfRedemptionDance.possessionTicks(p) == 20 * (60 + 2 * 20), "A Contractee keeps a spirit 100 s");
        h.assertTrue(cast(p, AngelOfRedemption.DANCE, "summoning_dance") == AbilityWheel.Result.FREE && !AngelOfRedemptionDance.possessed(p),
                "Dancing again expels it");
        h.assertTrue(cast(p, AngelOfRedemption.DANCE, "borrowed_power") == AbilityWheel.Result.REFUSED, "No spirit, no borrowed power");
        AngelOfRedemptionDance.possess(p, sl, enderman, null);
        AngelOfRedemptionContracts.signContract(p);
        AbilityList terms = AbilityList.openFor(p);
        h.assertTrue(terms != null && terms.id().endsWith("_terms"), "The terms are open");
        float health = p.getHealth();
        h.assertTrue(AbilityList.handleChoice(p, terms.id(), List.of(0)), "Signed");
        h.assertTrue(AngelOfRedemptionContracts.contracts(p).size() == 1, "One Contract");
        h.assertTrue(!AngelOfRedemptionDance.possessed(p), "The spirit went into the book");
        h.assertTrue(p.getHealth() < health, "Three hearts of blood were paid");
        int pearls = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(Items.ENDER_PEARL)) pearls += p.getInventory().getItem(i).getCount();
        h.assertTrue(p.isCreative() || pearls == 1, "Two pearls were paid, " + pearls + " left");
        h.assertTrue(AngelOfRedemptionContracts.burdens(p).stream().anyMatch(b -> b.burden() == ContractBurden.WATER_SHY), "Water-shy holds");
        String uid = AngelOfRedemptionContracts.contracts(p).getFirst().uid();
        h.assertTrue(AngelOfRedemptionContracts.annul(p, uid) && AngelOfRedemptionContracts.contracts(p).isEmpty(), "Annulled");
        h.assertTrue(AngelOfRedemptionContracts.burdens(p).stream().anyMatch(b -> b.burden() == ContractBurden.WATER_SHY), "The burden lingers a day");
        // the Contractee's 4th Contract weighs twice
        for (int i = 0; i < 4; i++) {
            AngelOfRedemptionDance.possess(p, sl, Bestiary.byKey("minecraft:slime"), null);
            p.getInventory().add(new ItemStack(Items.SLIME_BALL, 3));
            AngelOfRedemptionContracts.signContract(p);
            AbilityList.handleChoice(p, AbilityList.openFor(p).id(), List.of(0));
        }
        h.assertTrue(AngelOfRedemptionContracts.contracts(p).size() == 4, "Four Contracts");
        h.assertTrue(AngelOfRedemptionContracts.burdens(p).stream().anyMatch(b -> b.burden() == ContractBurden.STICKY && b.weight() >= 2),
                "The 4th weighs twice");
        h.succeed();
    }

    /** Beginning, Process, End: the third cast within 20 seconds is the End: half the cost. */
    private static void beads(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        h.assertTrue(cast(p, AngelOfRedemption.DANCE, "wall_of_spirituality") == AbilityWheel.Result.DONE, "A wall");
        h.assertTrue(cast(p, AngelOfRedemption.DANCE, "wall_of_spirituality") == AbilityWheel.Result.FREE, "Ended, free");
        h.assertTrue(!AngelOfRedemption.isEnd(p), "Not yet the End after one cast");
        h.assertTrue(cast(p, AngelOfRedemption.DANCE, "wall_of_spirituality") == AbilityWheel.Result.DONE, "A second wall");
        h.assertTrue(AngelOfRedemption.isEnd(p), "The next cast is the End");
        h.assertTrue(AngelOfRedemption.cost(p, 10) == 5, "The End costs half");
        h.assertTrue(AngelOfRedemption.power(p, 9) > 1.3f, "The End lands a third stronger");
        AngelOfRedemption.counted(p, h.getLevel());
        h.assertTrue(!AngelOfRedemption.isEnd(p), "The beads start over");
        h.succeed();
    }

    /** The Summoning Dance: 3 seconds of dancing, then a spirit (the husk is no creature; a slime is). */
    private static void dance(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        h.spawnWithNoFreeWill(EntityTypes.SLIME, new Vec3(1.5, 1, 3.5));
        h.assertTrue(cast(p, AngelOfRedemption.DANCE, "summoning_dance") == AbilityWheel.Result.DONE && Countdown.isRunning(p), "Dancing");
        // Mock players never tick, so the dance's countdown is ended by hand and the answer taken directly.
        Countdown.cancel(p);
        AngelOfRedemptionDance.Answer answered = AngelOfRedemptionDance.answer(p, h.getLevel());
        h.assertTrue(answered != null && answered.creature().key().equals("minecraft:slime"),
                "The slime's spirit answered, not " + (answered == null ? "none" : answered.creature().key()));
        AngelOfRedemptionDance.possess(p, h.getLevel(), answered.creature(), answered.from());
        h.assertTrue(cast(p, AngelOfRedemption.DANCE, "borrowed_power") == AbilityWheel.Result.DONE, "Elastic Body, borrowed");
        h.succeed();
    }

    /** Ritual Spells: a gift moves bad luck, a hide makes a husk a pig and back, an exorcism unmakes a vex. */
    private static void rituals(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        var sl = h.getLevel();
        Luck.set(p, -40);
        p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(Items.STICK));
        p.getInventory().add(new ItemStack(Items.RESIN_CLUMP, 1));
        h.assertTrue(cast(p, AngelOfRedemption.RITUALS, "misfortune_gift") == AbilityWheel.Result.DONE, "The gift is prayed");
        h.assertTrue(Luck.balance(p) >= 0 && AngelOfRedemptionRituals.isGift(p.getOffhandItem()), "Your luck mends; the stick holds it");
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 3.5));
        AngelOfRedemptionRituals.taken(husk, p.getOffhandItem(), null);
        h.assertTrue(!AngelOfRedemptionRituals.isGift(p.getOffhandItem()), "Taken by the husk: the gift is spent");
        h.assertTrue(Transformed.into(husk, EntityTypes.PIG, 100) && husk.isInvisible() && Transformed.bodyOf(husk) != null, "A husk in a pig's hide");
        var pig = Transformed.bodyOf(husk);
        h.assertTrue(pig.isAlive(), "The pig body was not thrown away as it joined the level (it would never leave the screen)");
        Transformed.end(husk);
        h.assertTrue(!husk.isInvisible() && !Transformed.isTransformed(husk) && pig.isRemoved(), "Back again, the pig gone");
        Mob vex = h.spawnWithNoFreeWill(EntityTypes.VEX, new Vec3(0.5, 2, 2.5));
        h.assertTrue(AngelOfRedemptionRituals.exorcise(p, sl, 1f) >= 2 && !vex.isAlive() && !husk.isAlive(), "The vex and the weak husk are banished");
        for (int q = 0; q < 4; q++) h.assertTrue(!AngelOfRedemptionRituals.answer(p, sl, q).isBlank(), "The dead answer question " + q);
        h.succeed();
    }

    /** Endurance: Endure braces, Mental Compression swallows fear as Pent-up, Erupt lets it all out, the giant grows. */
    private static void endurance(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        var sl = h.getLevel();
        h.assertTrue(cast(p, AngelOfRedemption.ENDURANCE, "endure") == AbilityWheel.Result.DONE && AngelOfRedemptionEndurance.enduring(p), "Enduring");
        h.assertTrue(cast(p, AngelOfRedemption.ENDURANCE, "mental_compression") == AbilityWheel.Result.DONE && AngelOfRedemptionEndurance.compressing(p), "Compressing");
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 2.5));
        int before = AngelOfRedemptionEndurance.pent(p);
        // (mock players count as creative, which Fear never touches, so Madness stands in for it here)
        net.lukario.circleofinevitability.status.Madness.add(husk, p, 3);
        h.assertTrue(net.lukario.circleofinevitability.status.Madness.get(p) == 0, "Madness does not take");
        h.assertTrue(AngelOfRedemptionEndurance.pent(p) == before + AngelOfRedemptionEndurance.MENTAL_MADNESS_PENT, "The madness is stored as Pent-up");
        h.assertTrue(net.lukario.circleofinevitability.item.artifacts.Suppression.of(p, "angel_of_redemption_contracts") >= 0.3 - 1e-6,
                "Burdens weigh 30% less");
        h.assertTrue(cast(p, AngelOfRedemption.ENDURANCE, "mental_compression") == AbilityWheel.Result.FREE && !AngelOfRedemptionEndurance.compressing(p), "Let go, free");
        AngelOfRedemptionEndurance.addPent(p, 1000);
        h.assertTrue(AngelOfRedemptionEndurance.pent(p) == AngelOfRedemptionEndurance.PENT_MAX, "Pent-up stops at 100");
        h.assertTrue(cast(p, AngelOfRedemption.ENDURANCE, "erupt") == AbilityWheel.Result.DONE, "Erupt");
        h.assertTrue(AngelOfRedemptionEndurance.pent(p) == 0 && !husk.isAlive(), "Emptied, and the husk is gone (34 damage)");
        AngelOfRedemptionEndurance.addPent(p, 40);
        AngelOfRedemptionEndurance.release(p, sl);                 // mock players never tick: the 2 s hold is skipped
        h.assertTrue(net.lukario.circleofinevitability.status.GiantForm.isGiant(p) && AngelOfRedemptionEndurance.pent(p) == 0, "A giant, Pent-up used");
        int exorcism = AngelOfRedemptionRituals.EXORCISM_RITE;
        h.assertTrue(AngelOfRedemption.riteSeconds(p, exorcism) < exorcism, "A giant Ascetic prays its rites faster");
        h.assertTrue(cast(p, AngelOfRedemption.ENDURANCE, "strength_compression") == AbilityWheel.Result.FREE
                && !net.lukario.circleofinevitability.status.GiantForm.isGiant(p), "Shrunk back, free");
        h.assertTrue(AngelOfRedemption.riteSeconds(p, exorcism) == exorcism, "Untransformed at Sequence 6, rites take their full time");
        SoulCore.setSequence(p, AngelOfRedemption.SHORT_RITES_SEQUENCE);
        h.assertTrue(AngelOfRedemption.riteSeconds(p, exorcism) < exorcism, "From Sequence 5, rites are always shortened");
        h.succeed();
    }

    /** River of Fate: take Fortune and Vigor, give them back, a given Death comes 5 s later, a fate bent by a ritual. */
    private static void fate(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        var sl = h.getLevel();
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 2.5));
        Luck.set(husk, 30);
        AngelOfRedemptionFate.finishTake(p, sl, husk, new AngelOfRedemptionFate.Held(AngelOfRedemptionFx.Fragment.FORTUNE, 0, ""));
        h.assertTrue(AngelOfRedemptionFate.held(p).size() == 1 && Math.abs(Luck.balance(husk)) < 0.5, "Fortune taken, " + Luck.balance(husk) + " left");
        AngelOfRedemptionFate.finishTake(p, sl, husk, new AngelOfRedemptionFate.Held(AngelOfRedemptionFx.Fragment.VIGOR, 0, ""));
        h.assertTrue(husk.getMaxHealth() <= 16.01f, "A fifth of its life taken, max " + husk.getMaxHealth());
        h.assertTrue(AngelOfRedemptionFate.exchange(p, sl, husk, 0, null) && Luck.balance(husk) > 29, "Fortune given back");
        h.assertTrue(AngelOfRedemptionFate.held(p).size() == 1, "Vigor still held");
        AngelOfRedemptionFate.exchange(p, sl, p, 0, null);
        h.assertTrue(p.getMaxHealth() > 20.5f, "Vigor in your own body");
        AngelOfRedemptionFate.keep(p, new AngelOfRedemptionFate.Held(AngelOfRedemptionFx.Fragment.DEATH, 20, "fell from a high place"));
        h.assertTrue(AngelOfRedemptionFate.exchange(p, sl, husk, 0, null), "A death given");
        AngelOfRedemptionFate.bend(p, husk, AngelOfRedemptionFate.Direction.PERIL, 400);
        h.assertTrue(AngelOfRedemptionFate.bent(husk) == AngelOfRedemptionFate.Direction.PERIL, "Its fate is bent toward peril");
        h.assertTrue(net.lukario.circleofinevitability.combat.MagnifiedFates.pick(husk, sl) != null, "Magnified Fate has a rule for it");
        for (int i = 0; i < 4; i++) AngelOfRedemptionFate.keep(p, new AngelOfRedemptionFate.Held(AngelOfRedemptionFx.Fragment.YOUTH, 0, ""));
        // with full slots only stealing Luck or Hex is left (luka 2026-12-19): nothing to steal here, so it refuses
        for (net.minecraft.world.entity.LivingEntity e : sl.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(32)))
            if (e != p) net.lukario.circleofinevitability.fate.FortuneBars.clear(e);
        h.assertTrue(cast(p, AngelOfRedemption.FATE, "fate_appropriation") == AbilityWheel.Result.REFUSED, "No room for a fourth fragment");
        h.runAfterDelay(AngelOfRedemptionFate.DEATH_DELAY + 5, () -> {
            h.assertTrue(!husk.isAlive(), "The death came for it");
            h.succeed();
        });
    }

    /** The Circle: an enemy loops back each time, then its fate; a Circle of Self cheats a death; Present State. */
    private static void circle(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        var sl = h.getLevel();
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 2.5));
        var draft = new AngelOfRedemptionCircle.Draft(AngelOfRedemptionCircle.Kind.ENEMY, husk, java.util.EnumSet.of(AngelOfRedemptionCircle.Trigger.ATTACKS),
                java.util.EnumSet.of(net.lukario.circleofinevitability.status.Circle.Reset.BODY), 3, AngelOfRedemptionCircle.Fate.WEAKNESS, 0);
        var c = AngelOfRedemptionCircle.draw(p, sl, draft);
        h.assertTrue(net.lukario.circleofinevitability.status.Circle.on(husk) == c, "The husk is in the Circle");
        husk.setHealth(5);
        c.loop(husk);
        h.assertTrue(husk.getHealth() >= 19.9f && c.loopsLeft() == 2, "Looped back whole, 2 loops left");
        c.loop(husk);
        c.loop(husk);
        h.assertTrue(!c.isOpen() && husk.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "The last loop gave its fate");
        var self = new AngelOfRedemptionCircle.Draft(AngelOfRedemptionCircle.Kind.SELF, p, java.util.EnumSet.of(AngelOfRedemptionCircle.Trigger.WOULD_DIE),
                java.util.EnumSet.of(net.lukario.circleofinevitability.status.Circle.Reset.BODY), 3, AngelOfRedemptionCircle.Fate.SURVIVE, 0);
        var mine = AngelOfRedemptionCircle.draw(p, sl, self);
        p.hurtServer(sl, sl.damageSources().genericKill(), Float.MAX_VALUE);
        h.assertTrue(p.isAlive() && p.getHealth() > 0 && mine.loopsLeft() == 2, "I would die: I loop instead (" + p.getHealth() + ")");
        h.assertTrue(cast(p, AngelOfRedemption.CIRCLE, "close_the_circle") == AbilityWheel.Result.FREE && !mine.isOpen(), "Closed, free, no fate");
        SoulCore.setSequence(p, 3);
        h.assertTrue(cast(p, AngelOfRedemption.CIRCLE, "present_state") == AbilityWheel.Result.DONE, "Present State");
        net.lukario.circleofinevitability.status.Madness.add(husk, p, 3);
        h.assertTrue(net.lukario.circleofinevitability.status.Madness.get(p) == 0, "Madness slides off");
        h.succeed();
    }

    /** The Mythical Creature Form: a giant, ended free; the Sinner's second body takes a killing blow once. */
    private static void form(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        var sl = h.getLevel();
        h.assertTrue(cast(p, AngelOfRedemption.ENDURANCE, "mythical_form") == AbilityWheel.Result.DONE
                && AngelOfRedemptionForm.wearing(p) == AngelOfRedemptionFx.Form.INCOMPLETE
                && net.lukario.circleofinevitability.status.HiddenBody.isHidden(p), "The incomplete giant, only its model seen");
        h.assertTrue(cast(p, AngelOfRedemption.ENDURANCE, "mythical_form") == AbilityWheel.Result.FREE && AngelOfRedemptionForm.wearing(p) == null
                && !net.lukario.circleofinevitability.status.HiddenBody.isHidden(p), "Ended, free, body drawn again");
        SoulCore.setSequence(p, 2);
        cast(p, AngelOfRedemption.ENDURANCE, "mythical_form");
        h.assertTrue(AngelOfRedemptionForm.wearing(p) == AngelOfRedemptionFx.Form.SINNER, "The Sinner");
        h.assertTrue(AngelOfRedemptionForm.secondBody(p, sl) && !AngelOfRedemptionForm.secondBody(p, sl), "The second body breaks once");
        net.lukario.circleofinevitability.status.GiantForm.end(p);
        h.succeed();
    }

    /** Past, Present, Future: a Suffering given back, sins counted, fates fixed, a way out, the Cycle, a past self. */
    private static void trinity(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        var sl = h.getLevel();
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(1.5, 1, 2.5));
        Husk doomed = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(0.5, 1, 2.5));
        net.lukario.circleofinevitability.status.Sufferings.write(p, net.lukario.circleofinevitability.status.Sufferings.Kind.BLOW, 8, "a husk", null, null);
        var one = net.lukario.circleofinevitability.status.Sufferings.of(p).getFirst();
        AngelOfRedemptionTrinity.reenact(p, sl, one, husk, 1f);
        h.assertTrue(husk.getHealth() <= 12.5f, "The suffering came back on it (" + husk.getHealth() + ")");
        net.lukario.circleofinevitability.status.Ledger.write(husk, 20, 1, 0);
        h.assertTrue(Math.abs(AngelOfRedemptionTrinity.sins(husk) - 20) < 0.01f, "Its sins: half of 20, and 10 for a life");
        AngelOfRedemptionTrinity.fix(p, sl, husk, AngelOfRedemptionTrinity.Current.LIVE);
        net.lukario.circleofinevitability.combat.Spells.strikeTrue(p, husk, 100);
        h.assertTrue(husk.isAlive(), "It will live");
        net.lukario.circleofinevitability.status.Seal.apply(p, 200);
        h.assertTrue(AngelOfRedemptionTrinity.possibility(p, sl, p) >= 1 && !net.lukario.circleofinevitability.status.Seal.isSealed(p), "A way out");
        net.lukario.circleofinevitability.blasphemy_slate.beyonder.PastSelves.record(p);
        AngelOfRedemptionTrinity.wearPastSelf(p, sl, new net.lukario.circleofinevitability.blasphemy_slate.beyonder.PastSelves.Self("Hanged Man", 5));
        h.assertTrue(SoulCore.getPathway(p).equals("Hanged Man") && AngelOfRedemptionTrinity.depraved(p), "A past self, depraved");
        AngelOfRedemptionTrinity.endPastSelf(p);
        h.assertTrue(SoulCore.getPathway(p).equals(AngelOfRedemption.PATHWAY) && SoulCore.getSequence(p) == 0, "Back to the present");
        h.assertTrue(AngelOfRedemptionTrinity.inevitability(p, sl) && !AngelOfRedemptionTrinity.inevitability(p, sl), "Inevitability, once in 10 minutes");
        var cycle = AngelOfRedemptionTrinity.greatCycle(p, sl, AngelOfRedemptionCircle.Fate.WEAKNESS);
        h.assertTrue(cycle.has(doomed), "The Great Cycle holds them");
        cycle.fulfil();
        h.assertTrue(doomed.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "Its fate fell on them");
        h.assertTrue(cast(p, AngelOfRedemption.TRINITY, "every_suffering") == AbilityWheel.Result.DONE
                && net.lukario.circleofinevitability.status.Sufferings.of(p).isEmpty(), "Every Suffering, and the ledger empties");
        AngelOfRedemptionTrinity.name(p, sl, doomed, AngelOfRedemptionTrinity.End.DEATH);
        h.runAfterDelay(AngelOfRedemptionTrinity.INEVITABLE_DELAY + 5, () -> {
            h.assertTrue(!doomed.isAlive(), "It is inevitable");
            h.succeed();
        });
    }
}
