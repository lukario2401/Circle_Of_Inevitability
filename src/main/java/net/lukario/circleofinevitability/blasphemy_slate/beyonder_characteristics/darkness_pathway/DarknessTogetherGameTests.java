package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway;

import net.lukario.circleofinevitability.advancing.Acting;
import net.lukario.circleofinevitability.advancing.AdvancementRitual;
import net.lukario.circleofinevitability.advancing.Milestones;
import net.lukario.circleofinevitability.advancing.RitualCondition;
import net.lukario.circleofinevitability.advancing.SequencePotion;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.EntitySight;
import net.lukario.circleofinevitability.combat.Information;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.Moonless;
import net.lukario.circleofinevitability.combat.Permissions;
import net.lukario.circleofinevitability.combat.Provoked;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.BeyonderCharacteristicItem;
import net.lukario.circleofinevitability.menu.Asked;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Misfortune;
import net.lukario.circleofinevitability.status.Slumber;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.darkness_pathway.DarknessKeysGameTests.*;

/** The Permissions, the passives, potions, rituals, acting and other Pathways. Run: ./gradlew runGameTestServer -PonlyTests=darkness_pathway_together_* */
public final class DarknessTogetherGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        test("lamp", DarknessTogetherGameTests::lamp);
        test("sleeps_longer", DarknessTogetherGameTests::sleepsLonger);
        test("spirit", DarknessTogetherGameTests::spirit);
        test("spirit_dead", DarknessTogetherGameTests::spiritDead);
        test("not_found", DarknessTogetherGameTests::notFound);
        test("scribble", DarknessTogetherGameTests::scribble);
        test("luckless", DarknessTogetherGameTests::luckless);
        test("horror", DarknessTogetherGameTests::horror);
        test("boosts", DarknessTogetherGameTests::boosts);
        test("stronger", DarknessTogetherGameTests::stronger);
        test("half_a_god", DarknessTogetherGameTests::halfAGod);
        test("knight", DarknessTogetherGameTests::knight);
        test("peace", DarknessTogetherGameTests::peace);
        test("sleepless", DarknessTogetherGameTests::sleepless);
        test("prayer", DarknessTogetherGameTests::prayer);
        test("prayer_friend", DarknessTogetherGameTests::prayerFriend);
        test("returns", DarknessTogetherGameTests::returns);
        test("returns_light", DarknessTogetherGameTests::returnsLight);
        test("returns_last", DarknessTogetherGameTests::returnsLast);
        test("cannot_die", DarknessTogetherGameTests::cannotDie);
        test("returns_mob", DarknessTogetherGameTests::returnsMob);
        test("form_goes", DarknessTogetherGameTests::formGoes);
        test("files", DarknessTogetherGameTests::files);
        test("last_death", DarknessTogetherGameTests::lastDeath);
        test("bloodline", DarknessTogetherGameTests::bloodline);
        test("deepest_fear", DarknessTogetherGameTests::deepestFear);
        test("solitude", DarknessTogetherGameTests::solitude);
        test("misfortune_done", DarknessTogetherGameTests::misfortuneDone);
        test("god_asleep", DarknessTogetherGameTests::godAsleep);
        test("acting", DarknessTogetherGameTests::acting);
        test("sunrise", DarknessTogetherGameTests::sunrise);
        test("becomes", DarknessTogetherGameTests::becomes);
        test("matchups", DarknessTogetherGameTests::matchups);
        test("stolen", DarknessTogetherGameTests::stolen);
        test("copied", DarknessTogetherGameTests::copied);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("darkness_pathway_together_" + name, () -> what); }

    private DarknessTogetherGameTests() {}

    private static ServerPlayer holds(GameTestHelper h, int sequence, Permissions.Permission one) {
        ServerPlayer p = player(h, sequence);
        Permissions.turn(p, one, true);
        return p;
    }

    private static ServerPlayer enemy(GameTestHelper h, double x, double z, String pathway, int sequence) {
        ServerPlayer other = someone(h, x, z);
        SoulCore.setPathway(other, pathway);
        SoulCore.setSequence(other, sequence);
        SoulCore.setSpirituality(other, 100);
        ticks(h, other);
        return other;
    }

    private static ServerPlayer friend(GameTestHelper h, ServerPlayer p, double x, double z) {
        ServerPlayer other = enemy(h, x, z, "Sun", 7);
        var teams = h.getLevel().getScoreboard();
        var team = teams.addPlayerTeam("darkt" + p.getId());
        teams.addPlayerToTeam(p.getScoreboardName(), team);
        teams.addPlayerToTeam(other.getScoreboardName(), team);
        h.addCleanup(ok -> teams.removePlayerTeam(team));
        return other;
    }

    // ---------- the five Permissions ----------

    private static void lamp(GameTestHelper h) {
        ServerPlayer p = holds(h, 1, DarknessPermissions.DARKNESS), other = enemy(h, 5.5, 5.5, "Fool", 5);
        BlockPos torch = new BlockPos(5, 1, 7), mine = new BlockPos(3, 1, 3);
        h.setBlock(torch, Blocks.LANTERN);
        h.setBlock(mine, Blocks.LANTERN);
        DarknessPermissions.lights(other, h.getLevel(), h.absolutePos(torch));
        DarknessPermissions.lights(p, h.getLevel(), h.absolutePos(mine));
        h.assertTrue(h.getBlockState(torch).getLightEmission() > 0, "it burns at first");
        h.runAfterDelay(50, () -> {
            h.assertTrue(h.getBlockState(torch).getLightEmission() == 0, "and goes out after 2 seconds");
            h.assertTrue(h.getBlockState(mine).getLightEmission() > 0, "yours burns on");
            net.lukario.circleofinevitability.combat.LightsOut.relight(h.getLevel(), h.absolutePos(torch));
            h.succeed();
        });
    }

    private static void sleepsLonger(GameTestHelper h) {
        ServerPlayer p = holds(h, 1, DarknessPermissions.DARKNESS), other = enemy(h, 8.5, 8.5, "Fool", 5);
        Mob mob = mob(h, 1.5, 6.5);
        Sleepers.Sleep sleep = Sleepers.put(p, mob, 60, false);
        h.assertTrue(sleep != null && sleep.left() == 120, "twice as long: " + (sleep == null ? "awake" : sleep.left()));
        h.assertTrue(DarknessPermissions.keepsAsleep(mob, other) && !DarknessPermissions.keepsAsleep(mob, p), "only you wake them");
        mob.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(other), 60);
        h.assertTrue(Sleepers.isAsleep(mob), "nobody else does");
        h.runAfterDelay(125, () -> {
            h.assertTrue(!Sleepers.isAsleep(mob), "and it ends");
            h.succeed();
        });
    }

    private static void spirit(GameTestHelper h) {
        ServerPlayer p = holds(h, 0, DarknessPermissions.SPIRIT), other = enemy(h, 5.5, 5.5, "Fool", 5);
        SoulCore.setSpirituality(p, 0);
        SoulCore.setSpirituality(other, 1000);
        h.assertTrue(Spells.paySpirituality(other, 100), "they can still pay");
        near(h, SoulCore.getSpirituality(other), 800, "double");
        h.assertTrue(SoulCore.getSpirituality(p) >= 99, "and half of it is yours: " + SoulCore.getSpirituality(p));
        h.runAfterDelay(40, () -> {
            h.assertTrue(SoulCore.getSpirituality(other) <= 800, "nothing comes back: " + SoulCore.getSpirituality(other));
            h.succeed();
        });
    }

    private static void spiritDead(GameTestHelper h) {
        ServerPlayer p = holds(h, 0, DarknessPermissions.SPIRIT);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5, 40), living = mob(h, EntityTypes.VINDICATOR, 5.5, 6.5, 1000);
        husk.setTarget(p);
        living.setTarget(p);
        h.assertTrue(husk.getTarget() == null && living.getTarget() == p, "the dead do not touch you");
        h.succeed();
    }

    private static void notFound(GameTestHelper h) {
        ServerPlayer p = holds(h, 2, DarknessPermissions.CONCEALMENT), friend = friend(h, p, 3.5, 3.5), other = enemy(h, 8.5, 8.5, "Miracle Invoker", 5);
        h.assertTrue(Information.blocked(other, p) && Information.blocked(other, friend), "nothing finds you or your friends");
        h.assertTrue(!Information.blocked(p, other), "you find them");
        EntitySight.show(other, p, 100);
        h.assertTrue(EntitySight.left(other, p) == 0, "no outline either");
        Permissions.turn(p, DarknessPermissions.CONCEALMENT, false);
        h.assertTrue(!Information.blocked(other, p), "a switch");
        h.succeed();
    }

    private static void scribble(GameTestHelper h) {
        ServerPlayer p = holds(h, 0, DarknessPermissions.CONCEALMENT), other = enemy(h, 5.5, 5.5, "Fool", 5);
        String name = p.getGameProfile().name(), text = name + " is at " + p.getBlockX() + " 64 " + p.getBlockZ() + ", not at 900000 64 900000";
        String seen = DarknessPermissions.written(text, other, h.getLevel().getServer());
        h.assertTrue(!seen.contains(name) && !seen.contains(" " + p.getBlockX() + " 64") && seen.contains("900000"), seen);
        h.assertTrue(DarknessPermissions.written(p.getBlockX() + " 64 " + p.getBlockZ(), p, h.getLevel().getServer()).startsWith("" + p.getBlockX()), "what you tell yourself stays");
        h.succeed();
    }

    private static void luckless(GameTestHelper h) {
        ServerPlayer p = holds(h, 1, DarknessPermissions.MISFORTUNE), other = enemy(h, 5.5, 5.5, "Fool", 5), friend = friend(h, p, 3.5, 3.5);
        h.assertTrue(Leaning.isLuckless(other) && !Leaning.isLuckless(friend) && !Leaning.isLuckless(p), "no enemy has luck");
        int[] most = {0};
        h.onEachTick(() -> most[0] = Math.max(most[0], Misfortune.level(other)));                                 // a mishap uses it up
        h.runAfterDelay(45, () -> {
            h.assertTrue(most[0] >= 2 && Misfortune.level(friend) == 0, "at least 2: " + most[0]);
            h.succeed();
        });
    }

    private static void horror(GameTestHelper h) {
        ServerPlayer p = holds(h, 3, DarknessPermissions.HORROR), other = enemy(h, 1.5, 6.5, "Fool", 5);
        look(other, 90, 0);
        other.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
        other.getFoodData().setFoodLevel(4);
        other.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
        h.assertTrue(DarknessPermissions.takesLong(other, h.getLevel()), "eating takes long");
        h.runAfterDelay(12, () -> {
            h.assertTrue(!other.isUsingItem(), "you look at them, and they stop");
            h.succeed();
        });
    }

    private static void boosts(GameTestHelper h) {
        ServerPlayer p = holds(h, 0, DarknessPermissions.HORROR), other = enemy(h, 5.5, 5.5, "Fool", 5);
        other.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 6000, 1));
        other.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 6000, 0));
        h.assertTrue(!Fear.apply(p, other, 60) && !Fear.isAfraid(p), "nobody frightens you");
        h.runAfterDelay(65, () -> {
            h.assertTrue(!other.hasEffect(MobEffects.STRENGTH) && other.hasEffect(MobEffects.SLOWNESS), "a boost ends after 2 seconds, the rest stays");
            h.succeed();
        });
    }

    private static void stronger(GameTestHelper h) {
        ServerPlayer p = holds(h, 1, DarknessPermissions.DARKNESS), other = enemy(h, 5.5, 5.5, "Sun", 0);
        h.assertTrue(DarknessPermissions.DARKNESS.over(other) == null, "nobody stronger is bound");
        SoulCore.setSequence(other, 4);
        h.assertTrue(DarknessPermissions.DARKNESS.over(other) == p, "whoever is weaker is");
        SoulCore.setSequence(p, 2);
        h.assertTrue(DarknessPermissions.DARKNESS.over(other) == null, "from Sequence 1 on");
        h.succeed();
    }

    // ---------- passives ----------

    private static void halfAGod(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        h.assertTrue(DarknessPassives.hearts(5) == 10 && DarknessPassives.hearts(4) == 18 && DarknessPassives.hearts(3) == 22 && DarknessPassives.hearts(1) == 42, "hearts");
        near(h, Presence.softens(p, null, 10), 8, "a fifth does not get through");
        SoulCore.setSequence(p, 5);
        near(h, Presence.softens(p, null, 10), 10, "from 4 on");
        h.succeed();
    }

    private static void knight(GameTestHelper h) {
        ServerPlayer p = player(h, 1), dark = enemy(h, 5.5, 5.5, "Darkness", 4), sun = enemy(h, 7.5, 5.5, "Sun", 4);
        near(h, Presence.softens(p, dark, 10), 4, "half of what is made of darkness");
        near(h, Presence.softens(p, sun, 10), 8, "not of light");
        SoulCore.setSequence(p, 0);
        near(h, Presence.softens(p, dark, 10), 0, "nothing at all");
        h.runAfterDelay(25, () -> {
            h.assertTrue(p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE) >= 1, "nothing knocks you over");
            h.succeed();
        });
    }

    private static void peace(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob mob = mob(h, 1.5, 6.5), boss = mob(h, EntityTypes.VINDICATOR, 3.5, 6.5, 1000);
        mob.setTarget(p);
        boss.setTarget(p);
        h.assertTrue(mob.getTarget() == null && boss.getTarget() == p, "creatures do not begin, bosses do");
        Provoked.by(mob, p);
        mob.setTarget(p);
        h.assertTrue(mob.getTarget() == p, "you have begun");
        h.succeed();
    }

    private static void sleepless(GameTestHelper h) {
        ServerPlayer p = player(h, 0), other = enemy(h, 5.5, 5.5, "Fool", 5);
        net.lukario.circleofinevitability.combat.WhatHit.during(net.lukario.circleofinevitability.combat.WhatHit.cast(other, "test", "Lullaby"), () -> h.assertTrue(!Slumber.put(p, 100, Slumber.Kind.ETERNAL), "you do not sleep"));
        h.assertTrue(!Slumber.isAsleep(p) && Sleepers.isAsleep(other), "others do");
        h.succeed();
    }

    private static void prayer(GameTestHelper h) {
        ServerPlayer p = player(h, 3), other = enemy(h, 7.5, 7.5, "Fool", 5);
        Prayers.says(other, "Hello there");
        Prayers.says(other, Prayers.LINES.get(0).toUpperCase(java.util.Locale.ROOT) + "!");
        Prayers.says(other, Prayers.LINES.get(1));
        h.assertTrue(Asked.waiting(p) == 0, "two lines are not enough");
        Prayers.says(other, Prayers.LINES.get(2));
        h.assertTrue(Asked.waiting(p) == 1 && Prayers.praying(p).contains(other), "three are");
        SoulCore.setSpirituality(p, 1000000);
        float before = SoulCore.getSpirituality(p);
        h.assertTrue(Asked.answer(p, "prayer_" + other.getGameProfile().name(), "Yourself"), "you answer");
        h.assertTrue(p.distanceTo(other) < 6 && SoulCore.getSpirituality(p) < before, "and stand before them: " + p.distanceTo(other));
        h.assertTrue(Asked.waiting(p) == 0 && Prayers.praying(p).isEmpty(), "once");
        h.succeed();
    }

    private static void prayerFriend(GameTestHelper h) {
        ServerPlayer p = player(h, 3), other = friend(h, p, 7.5, 7.5);
        other.setHealth(20);
        Prayers.says(other, "help me, " + p.getGameProfile().name());
        h.assertTrue(Asked.waiting(p) == 1, "a friend only needs your name");
        Asked.answer(p, "prayer_" + other.getGameProfile().name(), "Calm");
        h.runAfterDelay(45, () -> {
            h.assertTrue(other.getHealth() > 20, "Calm heals them");
            h.succeed();
        });
    }

    private static void kill(GameTestHelper h, LivingEntity one) { one.hurtServer(h.getLevel(), h.getLevel().damageSources().generic(), 100000); }

    private static void returns(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        float full = p.getMaxHealth();
        h.runAfterDelay(10, () -> {
        kill(h, p);
        h.assertTrue(p.isAlive() && OutOfTheDark.returns(p) == 1 && net.lukario.circleofinevitability.status.Phase.isPhased(p), "gone into the dark");
        h.runAfterDelay(OutOfTheDark.GONE + 3, () -> {
            h.assertTrue(p.isAlive() && !net.lukario.circleofinevitability.status.Phase.isPhased(p), "and back");
            near(h, p.getMaxHealth(), full * .9, "a tenth stays there");
            h.assertTrue(p.getHealth() <= p.getMaxHealth() * .55f && p.getHealth() > p.getMaxHealth() * .45f, "half your health: " + p.getHealth());
            h.succeed();
        });
        });
    }

    private static void returnsLight(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        h.setBlock(new BlockPos(2, 1, 1), Blocks.GLOWSTONE);
        h.runAfterDelay(10, () -> {
            kill(h, p);
            h.assertTrue(!p.isAlive(), "in the light a death is a death");
            h.succeed();
        });
    }

    private static void returnsLast(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        h.runAfterDelay(10, () -> {
        Kept.of(p).putInt("darkness_returns", OutOfTheDark.MOST);
        kill(h, p);
        h.assertTrue(!p.isAlive() && OutOfTheDark.returns(p) == 0, "the tenth time is the last");
        h.succeed();
        });
    }

    private static void cannotDie(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        h.runAfterDelay(10, () -> {
        kill(h, p);
        h.assertTrue(p.isAlive() && p.getHealth() >= 1 && OutOfTheDark.returns(p) == 0, "you cannot die in the dark");
        h.setBlock(new BlockPos(2, 1, 1), Blocks.GLOWSTONE);
        h.runAfterDelay(20, () -> {
            kill(h, p);
            h.assertTrue(!p.isAlive(), "until somebody brings light");
            h.succeed();
        });
        });
    }

    private static void returnsMob(GameTestHelper h) {
        player(h, 9);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5, 100);
        BeyonderMobs.make(husk, DarknessPathway.PATHWAY, 1);
        husk.setNoAi(true);
        husk.getPersistentData().putInt("darkness_returns", OutOfTheDark.MOST_CREATURE - 1);
        h.runAfterDelay(10, () -> {
        kill(h, husk);
        h.assertTrue(husk.isAlive(), "it comes back");
        h.runAfterDelay(OutOfTheDark.GONE + OutOfTheDark.GRACE + 10, () -> {
            h.assertTrue(husk.isAlive() && husk.getHealth() > 1, "with half its health");
            kill(h, husk);
            h.assertTrue(!husk.isAlive(), "three times, and no more");
            h.succeed();
        });
        });
    }

    private static void formGoes(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        DemonicWolf.grows(p, h.getLevel());
        h.runAfterDelay(FormsFx.CHANGES + 5, () -> {
            look(p, 0, 30);
            Vec3 from = p.position();
            h.assertTrue(DemonicWolf.goes(p) && p.position().distanceTo(from) > 1.5, "you are where the dark is: " + p.position().distanceTo(from));
            net.lukario.circleofinevitability.status.GiantForm.end(p);
            h.succeed();
        });
    }

    // ---------- potions, rituals, acting ----------

    private static void files(GameTestHelper h) {
        for (int sequence = 8; sequence >= 0; sequence--) h.assertTrue(SequencePotion.find(h.getLevel(), DarknessPathway.PATHWAY, sequence) != null, "a potion for " + sequence);
        for (int sequence = 5; sequence >= 0; sequence--) {
            AdvancementRitual ritual = AdvancementRitual.find(h.getLevel(), DarknessPathway.PATHWAY, sequence);
            h.assertTrue(ritual != null && ritual.pathway().equals(DarknessPathway.PATHWAY), "a ritual for " + sequence);
            for (RitualCondition one : ritual.conditions()) h.assertTrue(!one.text().getString().contains("Nobody has registered"), one.text().getString());
        }
        h.succeed();
    }

    private static RitualCondition condition(GameTestHelper h, int sequence, String type) {
        for (RitualCondition one : AdvancementRitual.find(h.getLevel(), DarknessPathway.PATHWAY, sequence).conditions()) if (one.type().equals(type)) return one;
        throw h.assertionException("no " + type);
    }

    private static void lastDeath(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        RitualCondition one = condition(h, 5, "last_death");
        h.assertTrue(!one.isMet(p, null), "you never died, and this is no soul sand valley");
        p.setLastDeathLocation(java.util.Optional.of(net.minecraft.core.GlobalPos.of(h.getLevel().dimension(), p.blockPosition().offset(3, 0, 0))));
        h.assertTrue(one.isMet(p, null), "here");
        p.setLastDeathLocation(java.util.Optional.of(net.minecraft.core.GlobalPos.of(h.getLevel().dimension(), p.blockPosition().offset(30, 0, 0))));
        h.assertTrue(!one.isMet(p, null), "not here");
        h.succeed();
    }

    private static void bloodline(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        RitualCondition one = condition(h, 4, "characteristic");
        p.getInventory().add(BeyonderCharacteristicItem.of("Fool", 5));
        h.assertTrue(!one.isMet(p, null), "not one of the eight");
        for (int i = 0; i < 3; i++) p.getInventory().add(BeyonderCharacteristicItem.of("Sun", 5));
        p.getInventory().add(BeyonderCharacteristicItem.of("Death", 7));
        h.assertTrue(one.isMet(p, null), "a god's characteristic");
        one.spend(p);
        h.assertTrue(Bloodlines.isSettled(p) && Bloodlines.of(p) == SpiritsFx.Blood.ETERNAL_BLAZING_SUN, "it decides your blood: " + Bloodlines.of(p));
        near(h, Bloodlines.power(p), 1.4, "three of them make it stronger");
        h.assertTrue(p.getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty()).count() == 2, "only those are gone");
        h.succeed();
    }

    private static void deepestFear(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        RitualCondition one = condition(h, 3, "now");
        p.setHealth(5);
        mob(h, EntityTypes.HUSK, 1.5, 6.5, 40);
        h.assertTrue(!one.isMet(p, null), "nothing has killed you yet");
        p.getStats().setValue(p, Stats.ENTITY_KILLED_BY.get(EntityTypes.HUSK), 3);
        h.assertTrue(one.isMet(p, null), "face to face");
        p.setHealth(20);
        h.assertTrue(!one.isMet(p, null), "it has to be able to kill you");
        h.succeed();
    }

    private static void solitude(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        RitualCondition one = condition(h, 2, "now");
        int whole = net.lukario.circleofinevitability.Config.darknessSolitudeMinutes * 60;
        DarknessDeeds.solitude(p, whole - 1);
        h.assertTrue(!one.isMet(p, null), "not yet");
        DarknessDeeds.solitude(p, whole);
        h.assertTrue(one.isMet(p, null), "long enough");
        DarknessDeeds.solitude(p, 40);
        enemy(h, 5.5, 5.5, "Fool", 5);
        h.runAfterDelay(25, () -> {
            h.assertTrue(Kept.of(p).getIntOr("darkness_solitude", -1) == 0, "company ends it");
            h.succeed();
        });
    }

    private static void misfortuneDone(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        RitualCondition one = condition(h, 1, "done");
        h.assertTrue(!one.isMet(p, null), "nothing yet");
        Milestones.done(p, DarknessRituals.MISFORTUNE);
        h.assertTrue(one.isMet(p, null), "their misfortune is you");
        h.succeed();
    }

    private static void godAsleep(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        RitualCondition one = condition(h, 0, "now");
        Mob mob = mob(h, 1.5, 6.5), boss = mob(h, EntityTypes.VINDICATOR, 4.5, 6.5, 1000);
        Sleepers.put(p, mob, 100, false);
        h.assertTrue(!one.isMet(p, null), "that is no god");
        Sleepers.put(p, boss, 100, false);
        h.assertTrue(one.isMet(p, null), "a boss is asleep because of you");
        h.succeed();
    }

    private static void acting(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        for (int sequence = 9; sequence >= 1; sequence--) {
            SoulCore.setSequence(p, sequence);
            SoulCore.setDigestion(p, 0);
            boolean any = false;
            for (var rule : Acting.rulesOf(h.getLevel(), DarknessPathway.PATHWAY)) if (rule.isFor(p)) any |= Acting.did(p, rule.deed());
            h.assertTrue(any && SoulCore.getDigestion(p) > 0, "a deed of Sequence " + sequence + " is acting");
        }
        SoulCore.setSequence(p, 5);
        SoulCore.setDigestion(p, 0);
        Teeth.add(p, SpiritsFx.Spirit.WRAITH);
        float once = SoulCore.getDigestion(p);
        Teeth.add(p, SpiritsFx.Spirit.WRAITH);
        h.assertTrue(once > 0 && SoulCore.getDigestion(p) == once, "a new kind of spirit counts once");
        h.succeed();
    }

    private static void sunrise(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        SoulCore.setDigestion(p, 0);
        DarknessDeeds.nightIsOver(p, 300, 0, false);
        h.assertTrue(SoulCore.getDigestion(p) == 0, "a night in which you did nothing");
        DarknessDeeds.nightIsOver(p, 300, 0, true);
        h.assertTrue(SoulCore.getDigestion(p) > 0, "a night worth staying up for");
        h.succeed();
    }

    private static void becomes(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        var server = h.getLevel().getServer();
        Moonless.forNights(server, 8);
        boolean dark = Moonless.is(server) && !Spells.isFullMoonNight(h.getLevel());
        Moonless.ends(server);
        h.assertTrue(dark && !Moonless.is(server), "no moon");
        FormsFx.ascension(net.lukario.circleofinevitability.particles.fx.Eyes.all(h.getLevel()), p, "test");
        h.succeed();
    }

    // ---------- other Pathways ----------

    private static void matchups(GameTestHelper h) {
        ServerPlayer p = player(h, 4), visionary = enemy(h, 5.5, 5.5, "Visionary", 5), edict = enemy(h, 7.5, 7.5, "Eternal Edict", 7), moon = enemy(h, 3.5, 7.5, "Moon", 5);
        h.assertTrue(DarknessMatchups.fails(visionary, DreamsFx.Dream.HOME) && !DarknessMatchups.fails(visionary, DreamsFx.Dream.THE_CHASE) && !DarknessMatchups.fails(moon, DreamsFx.Dream.HOME), "a master of dreams");
        near(h, DarknessMatchups.cruel(visionary), 1.5, "but nightmares hurt more");
        Tide.raise(p, edict, 30);
        h.assertTrue(!Sleepers.isUnder(edict), "a Dreamless never goes under");
        h.assertTrue(DarknessMatchups.seesInTheDark(moon) && !DarknessMatchups.seesInTheDark(edict), "the Moon sees");
        h.succeed();
    }

    private static void stolen(GameTestHelper h) {
        ServerPlayer p = player(h, 0), thief = enemy(h, 5.5, 5.5, "Error", 5);
        h.assertTrue(Night.of(p) == 10, "ten");
        DarknessMatchups.stolen(thief, p);
        h.assertTrue(Night.of(p) == 9, "one is gone");
        h.succeed();
    }

    private static void copied(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob image = mob(h, 5.5, 6.5);
        net.lukario.circleofinevitability.combat.Likeness.wear(image, p);
        h.runAfterDelay(25, () -> {
            h.assertTrue(Asked.answer(p, "copy_" + image.getId(), "It vanishes"), "you feel it");
            h.assertTrue(!image.isAlive() || image.isRemoved(), "and it is gone");
            h.succeed();
        });
    }
}
