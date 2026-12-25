package net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Case;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Cases;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.SecondLaw;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.second_law.Strain;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessTestKit.Hold;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.last_hourglass.Hours.Hour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Changing Sand (part 2 of The Last Hourglass): how many symptoms the unsealed disease has and when, immunity, the wind,
 * whom it spares, and that nothing of it outlives the broken glass. Run with -PonlyTests=last_hourglass_changing.
 */
public final class ChangingSandGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("last_hourglass_changing_unsealed", () -> ChangingSandGameTests::unsealed);
        FUNCTIONS.register("last_hourglass_changing_hours", () -> ChangingSandGameTests::hours);
        FUNCTIONS.register("last_hourglass_changing_growth", () -> ChangingSandGameTests::growth);
        FUNCTIONS.register("last_hourglass_changing_immunity", () -> ChangingSandGameTests::immunity);
        FUNCTIONS.register("last_hourglass_changing_goes_on", () -> ChangingSandGameTests::goesOn);
        FUNCTIONS.register("last_hourglass_changing_own", () -> ChangingSandGameTests::own);
        FUNCTIONS.register("last_hourglass_changing_ends", () -> ChangingSandGameTests::ends);
        FUNCTIONS.register("last_hourglass_changing_wind", () -> ChangingSandGameTests::wind);
        FUNCTIONS.register("last_hourglass_changing_dormant", () -> ChangingSandGameTests::dormant);
        FUNCTIONS.register("last_hourglass_changing_spares", () -> ChangingSandGameTests::spares);
    }
    private ChangingSandGameTests() {}

    private static final Uniqueness U = LastHourglass.UNIQUENESS;
    private static final int NOON = Hour.NOON.start(), DUSK = Hour.DUSK.start(), MIDNIGHT = Hour.MIDNIGHT.start();
    private static final BlockPos NEAR = new BlockPos(1, 1, 1), FAR = new BlockPos(1, 1, 2);

    // =========================
    // Set-up
    // =========================

    private static ServerPlayer bearer(GameTestHelper h, String pathway, Hold hold, int mode) {
        ServerPlayer p = UniquenessTestKit.bearer(h, U, hold, mode, "changing-test");
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, 9);
        h.addCleanup(ok -> {
            LivingSand.release(p);
            for (Case c : Cases.all(p)) Cases.end(c, Cases.End.GONE);
            Hours.ended(p, LastHourglass.End.DEATH);
            ChangingSand.bind(p);
            SoulCore.setPathway(p, "none");
        });
        second(p);
        return p;
    }

    /** What happens once a second in play: the watch over the glass, then the sand. */
    private static void second(ServerPlayer p) {
        LastHourglass.watch(p);
        ChangingSand.second(p);
    }

    /** A plain creature with 100 health: no Beyonder, whatever the dice said. */
    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, BlockPos at) {
        T mob = TestKit.dummy(h, type, at);
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        TestKit.health(mob, 100, 100);
        return mob;
    }

    private static Case infect(GameTestHelper h, ServerPlayer p, LivingEntity victim) {
        h.assertTrue(LivingSand.infect(p, victim), "It catches it");
        return LivingSand.caseOf(p, victim);
    }

    private static List<String> traits(Case c) {
        return c.traits().stream().map(trait -> trait.id).toList();
    }

    private static List<String> sand(int symptoms) {
        return HourglassTuning.SAND_ORDER.subList(0, symptoms);
    }

    // =========================
    // Its symptoms
    // =========================

    /** Four sealed; broken, the one who is ill has eight at once. Through the glass's own second, as in play. */
    private static void unsealed(GameTestHelper h) {
        ServerPlayer p = bearer(h, "none", Hold.HAND, LastHourglass.SEALED);
        Case c = infect(h, p, mob(h, EntityTypes.HUSK, NEAR));
        h.assertTrue(!ChangingSand.isLoose(p) && ChangingSand.hours(p) == -1 && traits(c).equals(sand(4)), "Sealed: four, " + traits(c));
        U.setMode(p.getMainHandItem(), LastHourglass.UNSEALED);
        UniquenessTestKit.seconds(p, U, 1);
        h.assertTrue(ChangingSand.isLoose(p) && ChangingSand.hours(p) == 0, "Within a second the sand is loose");
        h.assertTrue(traits(c).equals(sand(8)) && c.isLent(), "Eight: " + traits(c));
        h.assertTrue(traits(infect(h, p, mob(h, EntityTypes.COW, FAR))).equals(sand(8)), "Who catches it now has them too");
        h.succeed();
    }

    /** One more at Noon, Dusk and Midnight, for who is ill and for who falls ill; the fight over, eight again. */
    private static void hours(GameTestHelper h) {
        ServerPlayer p = bearer(h, "none", Hold.HAND, LastHourglass.UNSEALED);
        Case c = infect(h, p, mob(h, EntityTypes.HUSK, NEAR));
        Hours.skip(p, NOON - 1);
        h.assertTrue(traits(c).equals(sand(8)), "Morning: " + traits(c));
        Hours.skip(p, 1);
        h.assertTrue(ChangingSand.hours(p) == 1 && traits(c).equals(sand(9)), "Noon: " + traits(c));
        Hours.skip(p, DUSK - NOON);
        h.assertTrue(traits(c).equals(sand(10)), "Dusk: " + traits(c));
        Hours.skip(p, MIDNIGHT - DUSK);
        h.assertTrue(traits(c).equals(sand(11)), "Midnight: " + traits(c));
        h.assertTrue(traits(infect(h, p, mob(h, EntityTypes.COW, FAR))).equals(sand(11)), "A new one has all of them");
        Hours.rest(p, HourglassTuning.HOURS_FORGET_SECONDS * 20);
        h.assertTrue(!Hours.inFight(p) && ChangingSand.hours(p) == 0 && traits(c).equals(sand(8)), "The fight is over: " + traits(c));
        h.succeed();
    }

    /** How a disease is filled up. */
    private static void growth(GameTestHelper h) {
        h.assertTrue(ChangingSand.growth(List.of(), 0).equals(sand(8)), "From nothing");
        List<String> own = List.of("short_course", "cough", "senescence");
        List<String> more = ChangingSand.growth(own, 1);
        h.assertTrue(more.size() == 6 && !more.contains("cough") && more.getFirst().equals("fever"), "Three of its own, five and one: " + more);
        List<String> ten = new ArrayList<>(sand(7));
        ten.addAll(List.of("short_course", "senescence", "tumours"));
        h.assertTrue(ChangingSand.growth(ten, 0).isEmpty(), "Ten are never cut");
        for (int hour = 1; hour <= 3; hour++) h.assertTrue(ChangingSand.growth(ten, hour).size() == hour, "And each Hour still brings one");
        h.assertTrue(ChangingSand.growth(HourglassTuning.SAND_ORDER, 3).isEmpty(), "Unless it has everything there is");
        h.succeed();
    }

    /** Whoever had it is immune, until it changes. */
    private static void immunity(GameTestHelper h) {
        ServerPlayer p = bearer(h, "none", Hold.HAND, LastHourglass.UNSEALED);
        Mob husk = mob(h, EntityTypes.HUSK, NEAR);
        Cases.end(infect(h, p, husk), Cases.End.OVER);
        h.assertTrue(!LivingSand.infect(p, husk), "Immune");
        Hours.skip(p, NOON);
        h.assertTrue(LivingSand.infect(p, husk), "Not to what it is at Noon");
        U.setMode(p.getMainHandItem(), LastHourglass.SEALED);
        LastHourglass.watch(p);
        Cases.end(LivingSand.caseOf(p, husk), Cases.End.OVER);
        h.assertTrue(!LivingSand.infect(p, husk), "Immune to the sealed one");
        U.setMode(p.getMainHandItem(), LastHourglass.UNSEALED);
        second(p);
        h.assertTrue(LivingSand.infect(p, husk), "Not once the glass is broken");
        h.succeed();
    }

    /** A change is no new illness: its stage goes on, and what it had is not begun again. */
    private static void goesOn(GameTestHelper h) {
        ServerPlayer p = bearer(h, "none", Hold.HAND, LastHourglass.UNSEALED);
        Mob husk = mob(h, EntityTypes.HUSK, NEAR);
        Case c = infect(h, p, husk);
        LivingSand.toCrisis(p, husk);
        double swollen = husk.getAttributeValue(Attributes.SCALE);
        h.assertTrue(swollen > 1, "Obesity shows: " + swollen);
        c.number("mark", 3);
        Hours.skip(p, NOON);
        h.assertTrue(LivingSand.caseOf(p, husk) == c && c.stage() == Case.Stage.CRISIS && c.number("mark") == 3, "The same case, still in Crisis");
        h.assertTrue(TestKit.near(husk.getAttributeValue(Attributes.SCALE), swollen), "Still swollen");
        U.setMode(p.getMainHandItem(), LastHourglass.SEALED);
        LastHourglass.watch(p);
        h.assertTrue(traits(c).equals(sand(4)) && TestKit.near(husk.getAttributeValue(Attributes.SCALE), 1), "Sealed: four, and it is thin again");
        h.succeed();
    }

    /** A Second Law player's own symptoms come first, the sand fills them up, and their Strain is what it was afterwards. */
    private static void own(GameTestHelper h) {
        ServerPlayer p = bearer(h, SecondLaw.PATHWAY, Hold.HAND, LastHourglass.UNSEALED);
        Strain strain = Strain.own(p);
        strain.name = "Test Pox";
        strain.setSymptoms(List.of("cough"));
        strain.save(p);
        Case c = infect(h, p, mob(h, EntityTypes.HUSK, NEAR));
        List<String> eight = List.of("cough", "fever", "sores", "delirium", "fatigue", "necrosis", "laziness", "obesity");
        h.assertTrue(!c.isLent() && c.name().equals("Test Pox") && traits(c).equals(eight), "Their own, filled up: " + traits(c));
        Hours.skip(p, NOON);
        h.assertTrue(traits(c).size() == 9 && c.has("brittle_blood"), "And one more at Noon: " + traits(c));
        Strain.of(p).save(p);
        h.assertTrue(Strain.own(p).symptoms().equals(List.of("cough")), "Their Strain is untouched");
        LastHourglass.end(p, LastHourglass.End.DIMENSION);
        h.assertTrue(LivingSand.caseOf(p, c.victim) == c && traits(c).equals(List.of("cough")), "In another world: only theirs, " + traits(c));
        h.assertTrue(Strain.of(p).symptoms().equals(List.of("cough")) && Strain.of(p).sparesHarmless, "As if there had been no sand");
        h.succeed();
    }

    /** Sealed or gone: the sealed form, or none at all, and nothing saved with the player. */
    private static void ends(GameTestHelper h) {
        ServerPlayer p = bearer(h, "none", Hold.HAND, LastHourglass.UNSEALED);
        Mob husk = mob(h, EntityTypes.HUSK, NEAR);
        Case c = infect(h, p, husk);
        Hours.skip(p, DUSK);
        h.assertTrue(traits(c).size() == 10, "Dusk: " + traits(c));
        U.setMode(p.getMainHandItem(), LastHourglass.SEALED);
        LastHourglass.watch(p);
        h.assertTrue(!ChangingSand.isLoose(p) && traits(c).equals(sand(4)), "Sealed: " + traits(c));
        h.assertTrue(Strain.of(p).sparesHarmless, "And it spares the harmless");
        ItemStack glass = p.getMainHandItem();
        U.setMode(glass, LastHourglass.UNSEALED);
        second(p);
        h.assertTrue(ChangingSand.hours(p) == 0 && traits(c).equals(sand(8)), "Broken again it begins at Morning");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        second(p);
        h.assertTrue(!ChangingSand.isLoose(p) && traits(c).equals(sand(4)) && c.scale() == 0, "Put away: harmless, until it is gone");
        p.setItemInHand(InteractionHand.MAIN_HAND, glass);
        second(p);
        LastHourglass.end(p, LastHourglass.End.DEATH);
        h.assertTrue(!ChangingSand.isLoose(p) && !Cases.isIll(husk), "Their death ends it");
        var saved = p.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        h.assertTrue(!saved.contains("coi_second_law_strain") && !saved.contains("coi_second_law_colonies"), "Nothing was saved with them");
        h.succeed();
    }

    // =========================
    // The wind
    // =========================

    /** Within four blocks, in sight, one link at a time. The test needs room: its instance has a padding. */
    private static void wind(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = bearer(h, "none", Hold.HAND, LastHourglass.SEALED);
        Mob sick = mob(h, EntityTypes.HUSK, NEAR), near = mob(h, EntityTypes.HUSK, new BlockPos(1, 1, 5)), beyond = mob(h, EntityTypes.HUSK, new BlockPos(1, 1, 6));
        Mob hidden = mob(h, EntityTypes.HUSK, new BlockPos(-2, 1, 1));
        TestKit.setBlock(h, new BlockPos(-1, 1, 1), Blocks.STONE.defaultBlockState());
        TestKit.setBlock(h, new BlockPos(-1, 2, 1), Blocks.STONE.defaultBlockState());
        infect(h, p, sick);
        second(p);
        h.assertTrue(!Cases.isIll(near), "Sealed there is no wind");
        U.setMode(p.getMainHandItem(), LastHourglass.UNSEALED);
        second(p);
        h.assertTrue(LivingSand.isSick(p, near), "Within four blocks it is carried over");
        h.assertTrue(!Cases.isIll(beyond), "Not further");
        h.assertTrue(!Cases.isIll(hidden), "Nor through a wall");
        h.assertTrue(ChangingSand.blow(p) == 1 && LivingSand.isSick(p, beyond), "A second later the next one has it");
        h.assertTrue(ChangingSand.blow(p) == 0 && !Cases.isIll(hidden), "And nobody else");
        h.succeed();
    }

    /** Unsealed in the bag: the same symptoms, half as strong, half as far; what an Hour has grown stays grown. */
    private static void dormant(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = bearer(h, "none", Hold.NONE, 0);
        ItemStack glass = new ItemStack(U.item());
        U.setMode(glass, LastHourglass.UNSEALED);
        p.getInventory().setItem(20, glass);
        Mob sick = mob(h, EntityTypes.HUSK, NEAR), three = mob(h, EntityTypes.HUSK, new BlockPos(1, 1, 4)), two = mob(h, EntityTypes.HUSK, new BlockPos(2, 1, 2));
        Case c = infect(h, p, sick);
        second(p);
        h.assertTrue(ChangingSand.isLoose(p) && traits(c).equals(sand(8)), "Eight: " + traits(c));
        h.assertTrue(TestKit.near(c.scale(), HourglassTuning.CARRIED_POWER), "Half as strong: " + c.scale());
        h.assertTrue(LivingSand.isSick(p, two) && !Cases.isIll(three), "The wind reaches two blocks");
        p.getInventory().setItem(20, ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.MAIN_HAND, glass);
        Hours.skip(p, NOON);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.getInventory().setItem(20, glass);
        second(p);
        h.assertTrue(Hours.of(p) == Hour.MORNING && ChangingSand.hours(p) == 1 && traits(c).equals(sand(9)), "In the bag again it keeps what Noon gave it");
        h.succeed();
    }

    /** Animals and villagers catch it; pets, whoever's, and those on the bearer's side do not. */
    private static void spares(GameTestHelper h) {
        ServerPlayer p = bearer(h, "none", Hold.HAND, LastHourglass.SEALED);
        ServerPlayer ally = TestKit.player(h, "changing-ally", new Vec3(.5, 1, .5)), stranger = TestKit.player(h, "changing-other", new Vec3(2.5, 1, 2.5));
        var board = h.getLevel().getScoreboard();
        var team = board.addPlayerTeam("sand_" + UUID.randomUUID().toString().substring(0, 8));
        h.addCleanup(ok -> board.removePlayerTeam(team));
        board.addPlayerToTeam(p.getScoreboardName(), team);
        board.addPlayerToTeam(ally.getScoreboardName(), team);
        Mob cow = mob(h, EntityTypes.COW, FAR), villager = mob(h, EntityTypes.VILLAGER, new BlockPos(2, 1, 1));
        var mine = mob(h, EntityTypes.WOLF, new BlockPos(0, 1, 1));
        var allys = mob(h, EntityTypes.WOLF, new BlockPos(0, 1, 2));
        var strangers = mob(h, EntityTypes.WOLF, new BlockPos(0, 1, 2));
        mine.tame(p);
        allys.tame(ally);
        strangers.tame(stranger);
        infect(h, p, mob(h, EntityTypes.HUSK, NEAR));
        h.assertTrue(!Cases.infect(cow, p, false) && !Cases.infect(strangers, p, false), "Sealed it spares them by itself");
        U.setMode(p.getMainHandItem(), LastHourglass.UNSEALED);
        second(p);
        h.assertTrue(LivingSand.isSick(p, cow) && LivingSand.isSick(p, villager), "It spares no animal and no villager");
        h.assertTrue(LivingSand.isSick(p, stranger), "Nor a stranger");
        h.assertTrue(!Cases.isIll(ally) && !Cases.isIll(p), "Neither the bearer nor a teammate");
        h.assertTrue(!Cases.isIll(mine) && !Cases.isIll(allys) && !Cases.isIll(strangers), "No pet, whoever's it is");
        strangers.setTarget(p);
        h.assertTrue(Cases.infect(strangers, p, false), "Unless it hunts them");
        h.succeed();
    }
}
