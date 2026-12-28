package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Statue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;

/** Key 7. Run: ./gradlew runGameTestServer -PonlyTests=patriarch_* */
public final class PatriarchHighestGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("patriarch_last_wheel", () -> PatriarchHighestGameTests::wheels);
        FUNCTIONS.register("patriarch_love", () -> PatriarchHighestGameTests::love);
        FUNCTIONS.register("patriarch_match", () -> PatriarchHighestGameTests::match);
        FUNCTIONS.register("patriarch_envy", () -> PatriarchHighestGameTests::envy);
        FUNCTIONS.register("patriarch_reason", () -> PatriarchHighestGameTests::reason);
        FUNCTIONS.register("patriarch_blather", () -> PatriarchHighestGameTests::blather);
        FUNCTIONS.register("patriarch_reborn", () -> PatriarchHighestGameTests::reborn);
        FUNCTIONS.register("patriarch_last_forms", () -> PatriarchHighestGameTests::forms);
        FUNCTIONS.register("patriarch_guide_mobs", () -> PatriarchHighestGameTests::guideAndMobs);
    }

    private PatriarchHighestGameTests() {}

    private static ServerPlayer player(GameTestHelper h, int sequence) {
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        ServerPlayer p = TestKit.player(h).namePrefix("patrz-").at(1.5, 1, 0.5).spawn();
        p.getAbilities().instabuild = false;
        SoulCore.setPathway(p, Patriarch.PATHWAY);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpirituality(p, 1000000);
        h.addCleanup(ok -> {
            Form.end(p);
            PatriarchFather.forget(p);
            PatriarchLeviathan.forget(p);
            PatriarchCupid.empty(p);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    private static Mob mob(GameTestHelper h, EntityType<? extends Mob> type, double z) {
        Mob mob = h.spawnWithNoFreeWill(type, new Vec3(1.5, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        for (InteractionHand hand : InteractionHand.values()) mob.setItemInHand(hand, ItemStack.EMPTY);
        if (mob.getAttribute(Attributes.ARMOR) != null) mob.getAttribute(Attributes.ARMOR).setBaseValue(0);
        TestKit.health(mob, 100, 100);
        h.addCleanup(ok -> {
            Craving.clear(mob);
            Match.forget(mob);
            PatriarchCupid.forget(mob);
            Statue.releaseAll(mob);
            mob.discard();
        });
        return mob;
    }

    private static void wheels(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        h.assertTrue(Patriarch.LOVE_KEY.showsAsList() && Patriarch.LOVE_KEY.entriesFor(p).size() == 13, "key 7 has 13");
        h.assertTrue(Patriarch.MATCH_KEY.entriesFor(p).size() == 13, "13 matches");
        h.assertTrue(Patriarch.THING_KEY.entriesFor(p).size() == 7, "7 envious things");
        for (Match match : Match.ALL) h.assertTrue(PatriarchModels.entry("match_" + match.id()) != null, "a picture for " + match.id());
        for (EnviousThing thing : EnviousThing.ALL) {
            String model = "envy_" + switch (thing.id()) {
                case "arrows" -> "wings";
                case "small" -> "scales";
                default -> thing.id();
            };
            h.assertTrue(PatriarchModels.entry(model) != null, "a picture for " + thing.id());
        }
        h.succeed();
    }

    private static void love(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        PatriarchCupid.strikeHeart(p, h.getLevel(), pig);
        h.assertTrue(PatriarchCupid.hearts(p).size() == 1, "its heart is on the shelf");
        h.assertTrue(PatriarchCupid.whisper(p, h.getLevel()) == AbilityWheel.Result.DONE && Craving.strongest(pig) != null, "it hears the whisper");
        h.assertTrue(PatriarchCupid.give(p, h.getLevel()) == AbilityWheel.Result.DONE, "given back");
        h.assertTrue(Marionette.isMarionetteOf(pig, p), "it loves you");
        h.assertTrue(PatriarchCupid.hearts(p).isEmpty(), "gone from the shelf");
        Mob other = mob(h, EntityTypes.PIG, 2.0);
        PatriarchCupid.strikeHeart(p, h.getLevel(), other);
        h.assertTrue(PatriarchCupid.crush(p, h.getLevel()) == AbilityWheel.Result.DONE && !other.isAlive(), "crushed");
        h.succeed();
    }

    private static void match(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        p.setXRot(30);
        PatriarchCupid.pick(p, Match.of("sky"));
        h.assertTrue(PatriarchCupid.makeAMatch(p, h.getLevel()) == AbilityWheel.Result.DONE, "matched");
        double from = pig.getY();
        h.runAfterDelay(30, () -> {
            h.assertTrue(pig.getY() > from + 1, "it rises: " + (pig.getY() - from));
            h.succeed();
        });
    }

    private static void envy(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob golem = mob(h, EntityTypes.IRON_GOLEM, 2.5);
        double before = p.getMaxHealth();
        PatriarchLeviathan.take(p, golem, 1);
        h.assertTrue(p.getMaxHealth() > before + 50, "you have what it had: " + p.getMaxHealth());
        h.assertTrue(golem.getMaxHealth() < 60, "it has the worse: " + golem.getMaxHealth());
        PatriarchLeviathan.forget(p);
        PatriarchLeviathan.forget(golem);
        h.assertTrue(p.getMaxHealth() == before, "given back");
        for (EnviousThing thing : EnviousThing.ALL) if (!thing.id().equals("shadow")) thing.act().on(p, h.getLevel(), golem);
        EnviousThing.forget(golem);
        h.succeed();
    }

    private static void reason(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        p.setXRot(30);
        h.assertTrue(PatriarchLeviathan.dominate(p, h.getLevel()) == AbilityWheel.Result.DONE, "kneels");
        h.assertTrue(Marionette.isMarionetteOf(pig, p), "it does as you say");
        Marionette.release(pig);
        h.assertTrue(PatriarchLeviathan.heartless(p, h.getLevel()) == AbilityWheel.Result.DONE, "heartless");
        h.succeed();
    }

    private static void blather(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        h.assertTrue(PatriarchFather.blather(p, h.getLevel()) == AbilityWheel.Result.DONE, "blathers");
        PatriarchFather.heard(h.getLevel(), pig.position(), pig, PatriarchFather.BLAST);
        h.assertTrue(Craving.strongest(pig) != null, "it wants");
        h.assertTrue(PatriarchFather.fatherOfAll(p, h.getLevel()) == AbilityWheel.Result.DONE && PatriarchFather.fatherOf(pig) == p, "your child");
        h.assertTrue(PatriarchFather.pursuit(p, h.getLevel()) == AbilityWheel.Result.DONE && PatriarchFather.CHASES.containsKey(pig.getUUID()), "led away");
        h.assertTrue(PatriarchFather.letItSpread(p, h.getLevel()) == AbilityWheel.Result.DONE, "spreads");
        h.succeed();
    }

    private static void reborn(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob pig = mob(h, EntityTypes.PIG, 2.5);
        Craving.give(p, pig, Desire.GLUTTONY, 60);
        p.hurtServer(h.getLevel(), p.damageSources().magic(), 100000);
        h.assertTrue(p.isAlive() && !pig.isAlive(), "born out of its shadow");
        h.succeed();
    }

    private static void forms(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        h.assertTrue(PatriarchPriest.mythicalForm(p, h.getLevel()) == AbilityWheel.Result.DONE && Form.isIn(p, PatriarchForms.PATRIARCH), "the Patriarch");
        h.assertTrue(PatriarchPriest.mythicalForm(p, h.getLevel()) == AbilityWheel.Result.FREE && !Form.isIn(p, PatriarchForms.PATRIARCH), "and back");
        SoulCore.setSequence(p, 2);
        PatriarchPriest.mythicalForm(p, h.getLevel());
        h.assertTrue(Form.isIn(p, PatriarchForms.CUPID), "the Cupid");
        h.runAfterDelay(70, h::succeed);
    }

    private static void guideAndMobs(GameTestHelper h) {
        for (var card : net.lukario.circleofinevitability.menu.AbilityGuide.PATHWAYS.get(Patriarch.PATHWAY).get().cards()) {
            h.assertTrue(PatriarchGuide.class.getResource("/assets/circle_of_inevitability/textures/gui/" + card.icon() + ".png") != null, "no icon " + card.icon());
            h.assertTrue(card.summary() != null && !card.summary().isBlank(), "no summary for " + card.name());
        }
        var missing = net.lukario.circleofinevitability.sounds.PathwaySounds.files("patriarch", net.lukario.circleofinevitability.sounds.ModSounds.PATRIARCH);
        h.assertTrue(missing.isEmpty(), "sounds: " + missing);
        ServerPlayer p = player(h, 9);
        Mob caster = mob(h, EntityTypes.ZOMBIE, 2.5);
        var all = net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities.of(Patriarch.PATHWAY);
        for (String entry : new String[]{"toss_a_coin", "table_scraps", "pay_up", "scents", "take_a_role", "final_bow", "adrenaline_rush",
                "host_tree", "call_treants", "pronounce_the_end", "page_of_light", "true_heart", "what_you_have", "the_blather"}) {
            var ability = all.stream().filter(one -> one.entry().equals(entry)).findFirst().orElse(null);
            h.assertTrue(ability != null, "no mob ability " + entry);
            ability.cast().run(caster, p, h.getLevel());
        }
        h.setBlock(new BlockPos(2, 1, 2), Blocks.OAK_LOG);
        h.setBlock(new BlockPos(2, 2, 2), Blocks.OAK_LEAVES);
        h.assertTrue(PatriarchMobs.claim(caster, h.getLevel()), "the tree takes it in");
        h.runAfterDelay(80, () -> {
            caster.hurtServer(h.getLevel(), h.getLevel().damageSources().genericKill(), 10000);
            h.assertTrue(caster.isAlive(), "it steps out of the trunk");
            PatriarchLeviathan.forget(p);
            Craving.clear(p);
            h.succeed();
        });
    }
}
