package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.SandBody;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.sounds.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * Real-server checks for The Last Hourglass's looks in the world (part 9: HourglassFx, HourglassSky, combat/SandBody). No moment
 * throws, whatever it is handed; every sound it asks for is there; a body of sand is told to the clients, and is itself again when
 * it is taken off or falls in; what goes on for a while ends when it is told to; a sky comes with the Hours and Ragnarok and goes
 * with their end, sealing, death and an hourglass put away. Named last_hourglass_fx_* (run with -PonlyTests=last_hourglass); each
 * has a test_instance JSON named after it.
 */
public final class HourglassFxGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("last_hourglass_fx_nulls", () -> HourglassFxGameTests::nulls);
        FUNCTIONS.register("last_hourglass_fx_never_throws", () -> HourglassFxGameTests::neverThrows);
        FUNCTIONS.register("last_hourglass_fx_sounds", () -> HourglassFxGameTests::sounds);
        FUNCTIONS.register("last_hourglass_fx_sand_body", () -> HourglassFxGameTests::sandBody);
        FUNCTIONS.register("last_hourglass_fx_sand_dressed", () -> HourglassFxGameTests::sandDressed);
        FUNCTIONS.register("last_hourglass_fx_cleaned_up", () -> HourglassFxGameTests::cleanedUp);
        FUNCTIONS.register("last_hourglass_fx_clock_hand", () -> HourglassFxGameTests::clockHand);
        FUNCTIONS.register("last_hourglass_fx_sky_hours", () -> HourglassFxGameTests::skyHours);
        FUNCTIONS.register("last_hourglass_fx_sky_ragnarok", () -> HourglassFxGameTests::skyRagnarok);
        FUNCTIONS.register("last_hourglass_fx_sky_death", () -> HourglassFxGameTests::skyDeath);
        FUNCTIONS.register("last_hourglass_fx_sky_put_away", () -> HourglassFxGameTests::skyPutAway);
        FUNCTIONS.register("last_hourglass_look_painted", () -> HourglassFxGameTests::lookPainted);
    }

    private HourglassFxGameTests() {}

    private static Zombie zombie(GameTestHelper h) {
        return TestKit.dummy(h, EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
    }

    /** A test player whose glass counts as open: the sky asks for that (HourglassSky.Hooks.UNSEALED). */
    private static ServerPlayer opened(GameTestHelper h, String name) {
        ServerPlayer p = TestKit.player(h, name);
        HourglassSky.TESTED.put(p.getUUID(), true);
        h.addCleanup(ok -> HourglassSky.TESTED.remove(p.getUUID()));
        return p;
    }

    /** What the stack tells every client: the Hour and the broken glass, nothing of the Hours while sealed. */
    private static void lookPainted(GameTestHelper h) {
        ServerPlayer p = UniquenessTestKit.bearer(h, LastHourglass.UNIQUENESS, UniquenessTestKit.Hold.HAND, LastHourglass.UNSEALED, "glass-look");
        HourglassLook.mark(p);
        ItemStack glass = p.getMainHandItem();
        h.assertTrue(HourglassLook.isHourglass(glass) && HourglassLook.unsealed(glass) && HourglassLook.hour(glass) == 0, "Open, in the Morning");
        HourglassLook.paint(glass, 3, true, false, false);
        h.assertTrue(HourglassLook.hour(glass) == 3 && HourglassLook.burning(glass) && !HourglassLook.running(glass), "Midnight burns");
        HourglassLook.paint(glass, 1, false, true, true);
        h.assertTrue(!HourglassLook.unsealed(glass) && HourglassLook.hour(glass) == 0 && HourglassLook.running(glass) && !HourglassLook.sealing(glass), "Sealed: no Hour, but Ragnarok shows");
        LastHourglass.UNIQUENESS.setMode(glass, LastHourglass.SEALED);
        HourglassLook.mark(p);
        h.assertTrue(!HourglassLook.unsealed(glass) && !HourglassLook.running(glass), "The hooks have the last word");
        h.succeed();
    }

    /** Every moment takes null for everything. */
    private static void nulls(GameTestHelper h) {
        every(null, null, null, null);
        HourglassFx.ashSpreads(null, null);
        HourglassFx.ashFireDies(null, null);
        HourglassFx.ashCrumbles(null, null);
        HourglassFx.sound(null, null, null, 1, 1);
        HourglassFx.soundFor(null, null, null, 1, 1);
        SandBody.wear(null, null);
        SandBody.takeOff(null);
        SandBody.crumble(null, 0);
        h.assertTrue(SandBody.kindOf(null) == null && !SandBody.isSand(null), "Nobody is not sand");
        h.assertTrue(HourglassSky.hourOver(null) == 0 && !HourglassSky.ragnarokOver(null) && HourglassSky.shownTo(null) == null && !HourglassSky.isUp(null), "Nobody has no sky");
        h.succeed();
    }

    /** ... and real creatures, and half of each, while the steps that come later run too. */
    private static void neverThrows(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "glass-fx-safe");
        Zombie zombie = zombie(h);
        every(p, null, null, null);
        every(null, zombie, zombie.position(), List.of(zombie));
        every(p, zombie, zombie.position(), Arrays.asList(zombie, null, p));
        every(p, p, p.position(), List.of());
        HourglassFx.ashSpreads(h.getLevel(), p.position());
        HourglassFx.ashFireDies(h.getLevel(), p.position());
        HourglassFx.ashCrumbles(h.getLevel(), p.position());
        h.runAfterDelay(120, () -> {
            HourglassFx.hoursEnd(p);
            SandBody.takeOff(p);
            h.succeed();
        });
    }

    /** Every method of HourglassFx that is about someone, once (the great ones twice). */
    private static void every(Player p, LivingEntity foe, Vec3 at, List<LivingEntity> foes) {
        HourglassFx.unsealed(p);
        HourglassFx.sealingBegins(p, 40);
        HourglassFx.sealingBroken(p);
        for (int hour = -1; hour < 5; hour++) HourglassFx.hourTurns(p, hour);
        HourglassFx.hoursEnd(p);
        HourglassFx.infected(p, foe);
        HourglassFx.windCarries(foe, p);
        HourglassFx.sandChanges(p, foe);
        HourglassFx.outbreak(p, foes);
        HourglassFx.collapse(p, at, foes);
        HourglassFx.hollowed(p, foe, 40);
        HourglassFx.hollowEnds(foe);
        HourglassFx.huskRises(p, foe);
        HourglassFx.huskCrumbles(foe);
        HourglassFx.longFightSlows(p, foe);
        HourglassFx.longFightRusts(p, foe);
        HourglassFx.longFightOldAge(p, foe, 40);
        HourglassFx.noOutcome(p, foe);
        HourglassFx.noOutcome(p, null);
        HourglassFx.riverJumps(p, foe);
        HourglassFx.shotSinks(foe);
        HourglassFx.obsolete(p, foe);
        HourglassFx.obsoleteHit(p, foe);
        HourglassFx.entropy(foe);
        HourglassFx.oneWay(foe);
        for (int i = 0; i < 6; i++) HourglassFx.filed(p, 30);
        HourglassFx.filedLands(p);
        HourglassFx.filedDropped(p);
        HourglassFx.passedDown(p, foe);
        HourglassFx.equilibrium(p, foes, false);
        HourglassFx.equilibrium(p, foes, true);
        HourglassFx.oneVirus(p, at, foe);
        HourglassFx.selfRises(p, foe);
        HourglassFx.selfTakesBlow(p, foe);
        HourglassFx.selfRises(p, foe);
        HourglassFx.selfCrumbles(foe);
        HourglassFx.heartLost(p);
        HourglassFx.ragnarokBegins(p, 16, 30, false);
        HourglassFx.ragnarokEnds(p, 16, false);
        HourglassFx.ragnarokBegins(p, 48, 40, true);
        for (int horn = -1; horn < 4; horn++) HourglassFx.ragnarokHorn(p, horn);
        HourglassFx.ragnarokTakes(foe, false);
        HourglassFx.ragnarokTakes(foe, true);
        HourglassFx.ragnarokEnds(p, 48, true);
        HourglassFx.ragnarokStops(p, 48);
        HourglassFx.certainDeathReady(p);
        HourglassFx.certainDeath(p, foe);
        HourglassFx.slowStart(p);
        HourglassFx.slowStartOver(p);
        HourglassFx.ages(p);
        HourglassFx.noHealing(p);
        HourglassFx.spoils(p);
        HourglassFx.rested(p);
        HourglassFx.sealed(p);
    }

    /** Every sound of the hourglass is registered, and a name that is not there plays nothing. */
    private static void sounds(GameTestHelper h) {
        h.assertTrue(!ModSounds.LAST_HOURGLASS.isEmpty(), "The hourglass has sounds");
        for (String name : ModSounds.LAST_HOURGLASS.keySet()) h.assertTrue(HourglassFx.soundEvent(name) != null, "Sound last_hourglass." + name + " is registered");
        for (String name : List.of("glass_cracks", "hour_noon", "hour_dusk", "hour_midnight", "outbreak", "collapse", "one_virus", "horn_begin", "horn_middle", "horn_end", "ragnarok_wind", "rested"))
            h.assertTrue(HourglassFx.soundEvent(name) != null, "The looks play last_hourglass." + name);
        h.assertTrue(HourglassFx.soundEvent("no_such_sound") == null && HourglassFx.soundEvent(null) == null, "An unknown name plays nothing");
        h.succeed();
    }

    /** Someone is sand until it is taken off; another kind takes the place of the first; falling in ends it too. */
    private static void sandBody(GameTestHelper h) {
        Zombie zombie = zombie(h);
        h.assertTrue(!SandBody.isSand(zombie), "Flesh at first");
        SandBody.wear(zombie, SandBody.Kind.HUSK);
        h.assertTrue(SandBody.kindOf(zombie) == SandBody.Kind.HUSK, "It is a husk");
        SandBody.wear(zombie, SandBody.Kind.SELF);
        h.assertTrue(SandBody.kindOf(zombie) == SandBody.Kind.SELF, "Now it is a self");
        h.runAfterDelay(SandBody.REMIND_EVERY + 5, () -> {
            h.assertTrue(SandBody.kindOf(zombie) == SandBody.Kind.SELF, "It lasts until it is taken off");
            SandBody.takeOff(zombie);
            h.assertTrue(!SandBody.isSand(zombie), "Flesh again");
            SandBody.wear(zombie, SandBody.Kind.HUSK);
            SandBody.crumble(zombie, 10);
            h.assertTrue(!SandBody.isSand(zombie) && zombie.isAlive(), "It fell in for the eye only");
            h.succeed();
        });
    }

    /** Husks and selves are dressed when they rise and not any more when they fall. */
    private static void sandDressed(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "glass-fx-sand");
        Zombie zombie = zombie(h);
        HourglassFx.huskRises(p, zombie);
        h.assertTrue(SandBody.kindOf(zombie) == SandBody.Kind.HUSK, "A husk is ash");
        HourglassFx.huskCrumbles(zombie);
        h.assertTrue(!SandBody.isSand(zombie), "...until it crumbles");
        HourglassFx.selfRises(p, zombie);
        h.assertTrue(SandBody.kindOf(zombie) == SandBody.Kind.SELF, "A self is sand");
        HourglassFx.selfTakesBlow(p, zombie);
        h.assertTrue(!SandBody.isSand(zombie) && !SandBody.isSand(p), "...until it takes a blow, and its player never is");
        h.succeed();
    }

    /** What is shown for as long as something lasts stops when that ends, and by itself when its creature is gone. */
    private static void cleanedUp(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "glass-fx-ends");
        Zombie zombie = zombie(h);
        HourglassFx.sealingBegins(p, 600);
        HourglassFx.hollowed(p, zombie, 600);
        h.assertTrue(HourglassFx.isGoing(p) && HourglassFx.isGoing(zombie), "Both go on");
        HourglassFx.sealingBroken(p);
        HourglassFx.hollowEnds(zombie);
        h.assertTrue(!HourglassFx.isGoing(p) && !HourglassFx.isGoing(zombie), "Both were ended");
        HourglassFx.longFightOldAge(p, zombie, 600);
        h.assertTrue(HourglassFx.isGoing(zombie), "It ages");
        HourglassFx.filed(p, 400);
        HourglassFx.sealingBegins(p, 600);
        HourglassFx.ended(p);
        h.assertTrue(!HourglassFx.isGoing(p) && !HourglassSky.isUp(p), "An hourglass that is put away leaves nothing on its bearer");
        zombie.discard();
        h.runAfterDelay(30, () -> {
            h.assertTrue(!HourglassFx.isGoing(zombie), "A creature that is gone takes its look with it");
            h.succeed();
        });
    }

    /** The hand goes a quarter to the right each Hour and never back. */
    private static void clockHand(GameTestHelper h) {
        for (int hour = 1; hour < 4; hour++) h.assertTrue(HourglassFx.handAt(hour) - HourglassFx.handAt(hour - 1) == 90, "A quarter each Hour");
        h.assertTrue(HourglassFx.handAt(1) == 0, "Noon is straight ahead");
        h.assertTrue(HourglassFx.handAt(-3) == HourglassFx.handAt(0) && HourglassFx.handAt(9) == HourglassFx.handAt(3), "Nothing before Morning or after Midnight");
        h.succeed();
    }

    /** Morning has no sky of its own; Noon, Dusk and Midnight have; the end of the fight and sealing lift it. */
    private static void skyHours(GameTestHelper h) {
        ServerPlayer p = opened(h, "glass-fx-hours");
        HourglassFx.hourTurns(p, 0);
        h.assertTrue(!HourglassSky.isUp(p), "Morning is the sky as it is");
        for (int hour = 1; hour <= 3; hour++) {
            HourglassFx.hourTurns(p, hour);
            h.assertTrue(HourglassSky.isUp(p) && HourglassSky.hourOver(p) == hour, "The sky of Hour " + hour);
            h.assertTrue(HourglassSky.shownTo(p) != null, "...is shown to its holder");
        }
        HourglassFx.hoursEnd(p);
        h.assertTrue(!HourglassSky.isUp(p) && HourglassSky.hourOver(p) == 0, "The end of the fight clears it");
        HourglassFx.hourTurns(p, 2);
        HourglassFx.sealed(p);
        h.assertTrue(!HourglassSky.isUp(p), "Sealing clears it");
        h.succeed();
    }

    /** Ragnarok's sky lies over the Hour's and gives it back; without an Hour it runs out by itself. */
    private static void skyRagnarok(GameTestHelper h) {
        ServerPlayer p = opened(h, "glass-fx-end");
        HourglassFx.hourTurns(p, 3);
        HourglassFx.ragnarokBegins(p, 48, 400, true);
        h.assertTrue(HourglassSky.ragnarokOver(p), "Ragnarok is over them");
        h.assertTrue(HourglassSky.shownTo(p) == HourglassSky.RAGNAROK_GREAT, "...and nothing is darker");
        HourglassFx.ragnarokStops(p, 48);
        h.assertTrue(!HourglassSky.ragnarokOver(p) && HourglassSky.hourOver(p) == 3, "It is Midnight again");
        HourglassFx.hoursEnd(p);
        HourglassFx.ragnarokBegins(p, 16, 20, false);
        h.assertTrue(HourglassSky.isUp(p), "A sealed glass has Ragnarok's sky too");
        h.runAfterDelay(45, () -> {
            h.assertTrue(!HourglassSky.isUp(p), "...and it runs out by itself");
            h.succeed();
        });
    }

    /** A holder who dies takes the sky with them within a second or so. */
    private static void skyDeath(GameTestHelper h) {
        ServerPlayer p = opened(h, "glass-fx-dead");
        HourglassFx.hourTurns(p, 3);
        h.assertTrue(HourglassSky.isUp(p), "Midnight");
        p.discard();
        h.runAfterDelay(25, () -> {
            h.assertTrue(!HourglassSky.isUp(p) && HourglassSky.shownTo(p) == null, "Nobody holds it up, nobody sees it");
            h.succeed();
        });
    }

    /** An hourglass that is whole again or put away (Hooks.UNSEALED) loses its sky though nobody said so. */
    private static void skyPutAway(GameTestHelper h) {
        ServerPlayer p = opened(h, "glass-fx-away");
        HourglassFx.hourTurns(p, 2);
        h.assertTrue(HourglassSky.isUp(p), "Dusk");
        HourglassSky.TESTED.put(p.getUUID(), false);
        h.runAfterDelay(25, () -> {
            h.assertTrue(!HourglassSky.isUp(p), "It is gone");
            h.succeed();
        });
    }
}
