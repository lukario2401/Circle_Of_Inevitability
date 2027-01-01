package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.advancing.Acting;
import net.lukario.circleofinevitability.advancing.AdvancementRitual;
import net.lukario.circleofinevitability.advancing.Milestones;
import net.lukario.circleofinevitability.advancing.RitualCondition;
import net.lukario.circleofinevitability.advancing.SequencePotion;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Guise;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Permissions;
import net.lukario.circleofinevitability.status.Rot;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FormsFx;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.ThreadsFx;
import net.lukario.circleofinevitability.status.Marionette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolKeysGameTests.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolShapesGameTests.strikes;

/** What holds the keys together: the nine Permissions, the Mythical Forms, what works by itself, potions, rituals, acting, and other Pathways. */
public final class FoolTogetherGameTests {

    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        test("held", FoolTogetherGameTests::held);
        test("miracles", FoolTogetherGameTests::miracles);
        test("wakes", FoolTogetherGameTests::wakes);
        test("grafting", FoolTogetherGameTests::grafting);
        test("fifth_blow", FoolTogetherGameTests::fifthBlow);
        test("shapes", FoolTogetherGameTests::shapes);
        test("obeys", FoolTogetherGameTests::obeys);
        test("luck", FoolTogetherGameTests::luck);
        test("last_eye", FoolTogetherGameTests::lastEye);
        test("hidden", FoolTogetherGameTests::hidden);
        test("history", FoolTogetherGameTests::history);
        test("form", FoolTogetherGameTests::form);
        test("form_heaps", FoolTogetherGameTests::formHeaps);
        test("form_goes", FoolTogetherGameTests::formGoes);
        test("form_zero", FoolTogetherGameTests::formZero);
        test("memory", FoolTogetherGameTests::memory);
        test("behind", FoolTogetherGameTests::behind);
        test("half_a_god", FoolTogetherGameTests::halfAGod);
        test("prayer", FoolTogetherGameTests::prayer);
        test("prayer_friend", FoolTogetherGameTests::prayerFriend);
        test("words", FoolTogetherGameTests::words);
        test("gets_up", FoolTogetherGameTests::getsUp);
        test("stays_down", FoolTogetherGameTests::staysDown);
        test("mob_gets_up", FoolTogetherGameTests::mobGetsUp);
        test("files", FoolTogetherGameTests::files);
        test("song", FoolTogetherGameTests::song);
        test("performance", FoolTogetherGameTests::performance);
        test("signed", FoolTogetherGameTests::signed);
        test("sniffer", FoolTogetherGameTests::sniffer);
        test("town", FoolTogetherGameTests::town);
        test("fooled", FoolTogetherGameTests::fooled);
        test("acting", FoolTogetherGameTests::acting);
        test("becomes", FoolTogetherGameTests::becomes);
        test("mother", FoolTogetherGameTests::mother);
        test("second_law", FoolTogetherGameTests::secondLaw);
        test("everlasting", FoolTogetherGameTests::everlasting);
        test("curses", FoolTogetherGameTests::curses);
        test("death", FoolTogetherGameTests::death);
        test("minds", FoolTogetherGameTests::minds);
        test("fates", FoolTogetherGameTests::fates);
        test("sun", FoolTogetherGameTests::sun);
        test("hall", FoolTogetherGameTests::hall);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("fool_pathway_together_" + name, () -> what); }

    private FoolTogetherGameTests() {}

    private static ServerPlayer holds(GameTestHelper h, int sequence, Permissions.Permission... all) {
        ServerPlayer p = player(h, sequence);
        for (Permissions.Permission one : all) Permissions.turn(p, one, true);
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
        var team = teams.addPlayerTeam("foolt" + p.getId());
        teams.addPlayerToTeam(p.getScoreboardName(), team);
        teams.addPlayerToTeam(other.getScoreboardName(), team);
        h.addCleanup(ok -> teams.removePlayerTeam(team));
        return other;
    }

    /** The one in your chest that catches what kills outright (Figurines.heart) is not what these tests are about. */
    private static void noPaperHeart(ServerPlayer p) { Kept.of(p).putLong("fool_heart", Long.MAX_VALUE); }

    private static Mob puppet(GameTestHelper h, ServerPlayer p, double x, double z) {
        Mob mob = mob(h, EntityTypes.HUSK, x, z, 100);
        h.assertTrue(Puppets.takes(p, mob), "it is yours");
        return mob;
    }

    private static Lies.Lie image(GameTestHelper h, ServerPlayer p, double x, double z) {
        Lies.Lie lie = Images.stands(p, h.getLevel(), at(h, x, z), 0, "test", 3, 400, 60, false, null);
        h.assertTrue(lie != null, "an image of you");
        lie.free().onEnd(one -> Images.gone(one.body)).put();
        return lie;
    }

    // ---------- the nine Permissions ----------

    private static void held(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        int[] at = {0, 0, 0, 0};
        for (int sequence = 3; sequence >= 0; sequence--) {
            SoulCore.setSequence(p, sequence);
            at[sequence] = Permissions.of(p).size();
        }
        h.assertTrue(at[3] == 0 && at[2] == 1 && at[1] == 3 && at[0] == 9, "one, three, nine: " + at[2] + ", " + at[1] + ", " + at[0]);
        Permissions.turn(p, FoolPermissions.MIRACLES, true);
        h.assertTrue(FoolPermissions.MIRACLES.holds(p, 0), "in full");
        Permissions.turn(p, FoolPermissions.MIRACLES, false);
        h.assertTrue(!FoolPermissions.MIRACLES.holds(p), "you can switch it off");
        h.succeed();
    }

    /** At Sequence 2 half a heart is left of a totem, at Sequence 0 nothing. */
    private static void miracles(GameTestHelper h) {
        ServerPlayer p = holds(h, 2, FoolPermissions.MIRACLES), other = enemy(h, 5.5, 5.5, "Fool", 7);
        other.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        strikes(p, other, 100000);
        h.runAfterDelay(4, () -> {
            h.assertTrue(other.isAlive() && other.getHealth() <= 2 && other.getAbsorptionAmount() == 0 && !other.hasEffect(MobEffects.REGENERATION), "half a heart and nothing else: " + other.getHealth() + ", " + other.getAbsorptionAmount() + ", " + other.getActiveEffects());
            SoulCore.setSequence(p, 0);
            other.setHealth(other.getMaxHealth());
            h.runAfterDelay(30, () -> {
                other.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
                other.setHealth(1);
                strikes(p, other, 100000);
                h.runAfterDelay(6, () -> {
                    h.assertTrue(!other.isAlive(), "no miracle without your permission");
                    h.succeed();
                });
            });
        });
    }

    private static void wakes(GameTestHelper h) {
        ServerPlayer p = holds(h, 0, FoolPermissions.MIRACLES), other = friend(h, p, 3.5, 3.5);
        Mob mob = mob(h, 5.5, 6.5);
        strikes(mob, other, 100000);
        h.assertTrue(other.isAlive() && other.getHealth() >= other.getMaxHealth() / 2 - .1, "a friend beside you gets up");
        h.runAfterDelay(60, () -> {
            strikes(mob, other, 100000);
            h.assertTrue(!other.isAlive(), "once a day");
            h.succeed();
        });
    }

    private static void grafting(GameTestHelper h) {
        holds(h, 1, FoolPermissions.GRAFTING);
        Mob one = mob(h, 4.5, 6.5), two = mob(h, 6.5, 6.5);
        net.lukario.circleofinevitability.status.DamageLink.redirect(one, two, 1, 400);
        h.runAfterDelay(25, () -> {
            h.assertTrue(net.lukario.circleofinevitability.status.DamageLink.redirectTarget(one) == null, "what they have tied together comes apart");
            h.succeed();
        });
    }

    private static void fifthBlow(GameTestHelper h) {
        ServerPlayer p = holds(h, 0, FoolPermissions.GRAFTING);
        Mob by = mob(h, 1.5, 4.5), other = mob(h, 6.5, 8.5);
        for (int i = 0; i < 10; i++) {
            p.setHealth(p.getMaxHealth());
            FiveEyes.open(by, 5);
            strikes(by, p, 10);
        }
        h.assertTrue(lost(other) > 5, "every fifth blow lands on somebody else: " + lost(other));
        h.succeed();
    }

    private static void shapes(GameTestHelper h) {
        ServerPlayer p = holds(h, 0, FoolPermissions.SHAPESHIFTING), other = enemy(h, 5.5, 5.5, "Fool", 6);
        Guise.wear(other, Guise.Look.nobody("Somebody"));
        h.assertTrue(Guise.of(other) != null, "in a disguise");
        h.runAfterDelay(30, () -> {
            h.assertTrue(Guise.of(other) == null, "it falls off");
            h.assertTrue(Guise.of(p) == null, "and you wear none");
            h.succeed();
        });
    }

    private static void obeys(GameTestHelper h) {
        ServerPlayer p = holds(h, 0, FoolPermissions.PUPPETRY), other = enemy(h, 8.5, 8.5, "Death", 5);
        Mob servant = mob(h, EntityTypes.HUSK, 5.5, 6.5, 100);
        h.assertTrue(Marionette.summon(servant, other, 2000), "it obeys them");
        h.runAfterDelay(30, () -> {
            h.assertTrue(FoolPermissions.idle(servant) && servant.getTarget() == null, "nothing obeys an enemy");
            Permissions.turn(p, FoolPermissions.PUPPETRY, false);
            h.runAfterDelay(110, () -> {
                h.assertTrue(!FoolPermissions.idle(servant), "until you let it");
                h.succeed();
            });
        });
    }

    private static void luck(GameTestHelper h) {
        ServerPlayer p = holds(h, 0, FoolPermissions.DESTINY), other = enemy(h, 5.5, 5.5, "Wheel Of Fortune", 5);
        var bar = net.lukario.circleofinevitability.fate.FortuneBars.Bar.LUCK;
        net.lukario.circleofinevitability.fate.FortuneBars.set(other, bar, 40);
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.UNLUCK, 2000));
        h.runAfterDelay(25, () -> {
            h.assertTrue(net.lukario.circleofinevitability.fate.FortuneBars.get(other, bar) == 0, "no enemy is luckier than anybody else");
            h.assertTrue(!p.hasEffect(MobEffects.UNLUCK), "and misfortune does not reach you");
            h.succeed();
        });
    }

    private static void lastEye(GameTestHelper h) {
        ServerPlayer p = holds(h, 0, FoolPermissions.FOOLING);
        Mob mob = mob(h, 5.5, 6.5);
        mob.setTarget(p);
        h.runAfterDelay(50, () -> {
            h.assertTrue(FiveEyes.of(mob) >= 1, "one eye is closed before you do anything");
            h.succeed();
        });
    }

    private static void hidden(GameTestHelper h) {
        ServerPlayer p = holds(h, 1, FoolPermissions.MYSTERIES), other = enemy(h, 5.5, 5.5, "Visionary", 5), stronger = enemy(h, 7.5, 7.5, "Visionary", 0);
        h.assertTrue(FoolPermissions.hides(p, other) && !FoolPermissions.hides(p, stronger), "kept from the weaker one, not from the stronger one");
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.GLOWING, 2000));
        h.runAfterDelay(25, () -> {
            h.assertTrue(!p.hasEffect(MobEffects.GLOWING), "nothing points at you");
            h.succeed();
        });
    }

    private static void history(GameTestHelper h) {
        ServerPlayer p = holds(h, 1, FoolPermissions.HISTORY);
        Mob mob = mob(h, 5.5, 6.5);
        h.assertTrue(!FoolPermissions.HISTORY.holds(p) && FoolPermissions.HISTORY.over(mob) == null, "not yet");
        SoulCore.setSequence(p, 0);
        h.assertTrue(FoolPermissions.HISTORY.over(mob) == p, "what happened stays happened");
        h.succeed();
    }

    // ---------- the Mythical Forms ----------

    private static void form(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        done(h, p, "mythical_form");
        h.runAfterDelay(FormsFx.changes(4) + 5, () -> {
            h.assertTrue(FoolForms.is(p) && FoolForms.heaps(p) == 0, "worms");
            Mob mob = mob(h, 1.5, 5.5);
            FiveEyes.open(mob, 5);
            noPaperHeart(p);
            float before = p.getHealth();
            strikes(mob, p, 10);
            h.assertTrue(before - p.getHealth() < 6, "most of it goes through you: " + (before - p.getHealth()));
            cast(p, "mythical_form");
            h.runAfterDelay(5, () -> {
                h.assertTrue(!FoolForms.is(p), "and you are yourself again");
                h.succeed();
            });
        });
    }

    private static void formHeaps(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        done(h, p, "mythical_form");
        h.runAfterDelay(FormsFx.changes(3) + 5, () -> {
            h.assertTrue(FoolForms.heaps(p) == 2, "three of you: " + FoolForms.heaps(p));
            Mob mob = mob(h, 1.5, 6.5);
            Vec3 was = p.position();
            noPaperHeart(p);
            p.hurtServer(h.getLevel(), p.damageSources().mobAttack(mob), 100000);
            h.assertTrue(p.isAlive() && FoolForms.heaps(p) == 1, "one of them is left behind");
            h.assertTrue(p.position().distanceTo(was) > 1, "and you are another");
            h.succeed();
        });
    }

    /** Walks out of the range of the form: it ends with the Pathway. */
    private static void formGoes(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        done(h, p, "mythical_form");
        h.runAfterDelay(FormsFx.changes(2) + 5, () -> {
            h.assertTrue(FoolForms.has(p, 2) && !FoolForms.has(p, 1), "a form of Sequence 2");
            SoulCore.setSequence(p, 7);
            h.runAfterDelay(5, () -> {
                h.assertTrue(!FoolForms.is(p), "no demigod, no form");
                h.succeed();
            });
        });
    }

    private static void formZero(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob near = mob(h, 1.5, 5.5), far = mob(h, 1.5, 17.5);
        done(h, p, "mythical_form");
        h.runAfterDelay(FormsFx.changes(0) + 5, () -> {
            h.assertTrue(FoolForms.has(p, 0), "the form of the Fool");
            h.assertTrue(FoolForms.behind(far, p) && !FoolForms.behind(near, p), "from far away there is only velvet");
            h.assertTrue(FoolForms.strikes(p, near) > 1, "and near you everything is worse");
            h.succeed();
        });
    }

    // ---------- what works by itself ----------

    private static void memory(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        BlockPos spot = new BlockPos(1, 1, 3);
        h.setBlock(spot, Blocks.CHEST);
        ChestBlockEntity chest = (ChestBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(spot));
        chest.setItem(0, new ItemStack(Items.DIAMOND, 7));
        chest.setItem(5, new ItemStack(Items.DIRT, 64));
        FoolMemory.opens(p, h.absolutePos(spot));
        FoolMemory.shuts(p);
        var all = FoolMemory.of(p, FoolMemory.Kind.CHEST);
        h.assertTrue(all.size() == 1 && all.getCompoundOrEmpty(0).getStringOr("says", "").equals("64 Dirt, 7 Diamond"), "what lies in it: " + all);
        chest.setItem(5, ItemStack.EMPTY);
        FoolMemory.opens(p, h.absolutePos(spot));
        FoolMemory.shuts(p);
        all = FoolMemory.of(p, FoolMemory.Kind.CHEST);
        h.assertTrue(all.size() == 1 && all.getCompoundOrEmpty(0).getStringOr("says", "").equals("7 Diamond"), "the last time counts");
        h.succeed();
    }

    private static void behind(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        for (int x = -2; x <= 5; x++) for (int y = 1; y <= 4; y++) h.setBlock(new BlockPos(x, y, 3), Blocks.STONE);
        Mob near = mob(h, 1.5, 6), far = mob(h, 1.5, 14);
        h.assertTrue(FoolMemory.behindIt(p, h.getLevel()).equals(List.of(near)), "four blocks");
        SoulCore.setSequence(p, 5);
        h.assertTrue(FoolMemory.behindIt(p, h.getLevel()).contains(far), "sixteen");
        h.succeed();
    }

    private static void halfAGod(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        var by = p.damageSources().magic();
        near(h, FoolPassives.takes(p, by, 10), 10, "nothing yet");
        SoulCore.setSequence(p, 4);
        near(h, FoolPassives.takes(p, by, 10), 8, "a fifth less");
        near(h, FoolPassives.heads(p), .2, "many heads");
        SoulCore.setSequence(p, 0);
        near(h, FoolPassives.takes(p, p.damageSources().lightningBolt(), 10), 10, "the weakest body among the gods");
        near(h, FoolPassives.heads(p), 0, "fifty heads");
        p.setHealth(10);
        h.runAfterDelay(45, () -> {
            h.assertTrue(p.getHealth() >= 14, "everything grows back: " + p.getHealth());
            h.succeed();
        });
    }

    private static void prayer(GameTestHelper h) {
        ServerPlayer p = player(h, 3), other = enemy(h, 5.5, 5.5, "Sun", 8);
        for (int i = 0; i < 2; i++) FoolPrayers.says(other, FoolPrayers.LINES.get(i));
        h.assertTrue(!FoolPrayers.praying(p).contains(other), "two lines are no prayer");
        FoolPrayers.says(other, FoolPrayers.LINES.get(2).toUpperCase() + "!!");
        h.assertTrue(FoolPrayers.praying(p).contains(other), "all three are");
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.GOLDEN_APPLE, 3));
        FoolPrayers.thing(p, other);
        h.assertTrue(p.getMainHandItem().isEmpty() && other.getInventory().countItem(Items.GOLDEN_APPLE) == 3, "what was in your hand is in theirs");
        h.assertTrue(!FoolPrayers.praying(p).contains(other), "answered");
        h.succeed();
    }

    private static void prayerFriend(GameTestHelper h) {
        ServerPlayer p = player(h, 3), other = friend(h, p, 9.5, 15.5), stranger = enemy(h, 5.5, 5.5, "Sun", 8);
        FoolPrayers.says(stranger, "hello " + p.getGameProfile().name());
        h.assertTrue(FoolPrayers.praying(p).isEmpty(), "a stranger needs the whole prayer");
        FoolPrayers.says(other, "help me, " + p.getGameProfile().name() + "!");
        h.assertTrue(FoolPrayers.praying(p).contains(other), "a friend only your name");
        SoulCore.setSpirituality(p, 1000000);
        FoolPrayers.comes(p, other);
        h.assertTrue(p.distanceTo(other) < 6, "and there you are: " + p.distanceTo(other));
        h.succeed();
    }

    private static void words(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        FoolPrayers.words(p, false);
        FoolPrayers.says(p, "I am hungry");
        h.runAfterDelay(25, () -> {
            h.assertTrue(p.getInventory().countItem(Items.BREAD) == 0, "only words");
            FoolPrayers.words(p, true);
            FoolPrayers.says(p, "I am hungry");
            h.runAfterDelay(60, () -> {
                int bread = p.getInventory().countItem(Items.BREAD) + h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(4)).stream().mapToInt(one -> one.getItem().is(Items.BREAD) ? one.getItem().getCount() : 0).sum();
                h.assertTrue(bread == 2, "careful what you say: " + bread);
                h.succeed();
            });
        });
    }

    private static void getsUp(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob mob = mob(h, 1.5, 6.5);
        FiveEyes.open(mob, 5);
        Vec3 was = p.position();
        h.assertTrue(GettingUp.left(p) == 4, "four times");
        noPaperHeart(p);
        p.hurtServer(h.getLevel(), p.damageSources().mobAttack(mob), 100000);
        h.assertTrue(p.isAlive() && GettingUp.isGone(p) && GettingUp.left(p) == 3, "you are dead, for now");
        h.runAfterDelay(GettingUp.GONE + 5, () -> {
            h.assertTrue(!GettingUp.isGone(p) && p.getHealth() >= p.getMaxHealth() / 2 - .1, "and up again");
            h.assertTrue(p.position().distanceTo(was) < 60, "near your body");
            h.succeed();
        });
    }

    private static void staysDown(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Kept.of(p).putInt("fool_lives_used", 4);
        Kept.of(p).putLong("fool_lives_since", h.getLevel().getServer().overworld().getGameTime() - 24000);
        h.assertTrue(GettingUp.left(p) == 0, "all used up");
        GettingUp.second(p);
        h.assertTrue(GettingUp.left(p) == 1, "one comes back with every day");
        Kept.of(p).putInt("fool_lives_used", 4);
        Mob mob = mob(h, 1.5, 6.5);
        FiveEyes.open(mob, 5);
        p.setHealth(1);
        for (int i = 0; i < 12 && p.isAlive(); i++) p.hurtServer(h.getLevel(), p.damageSources().genericKill(), 100000);
        h.assertTrue(!p.isAlive(), "you stay down");
        h.succeed();
    }

    private static void mobGetsUp(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob mob = mob(h, 5.5, 8.5);
        BeyonderMobs.make(mob, FoolPathway.PATHWAY, 2);
        h.assertTrue(GettingUp.left(mob) == 4, "it gets up four times");
        mob.hurtServer(h.getLevel(), h.getLevel().damageSources().playerAttack(p), 1000000);
        h.assertTrue(mob.isAlive() && GettingUp.isGone(mob) && GettingUp.left(mob) == 3, "it dies");
        h.runAfterDelay(GettingUp.GONE + 5, () -> {
            h.assertTrue(mob.isAlive() && !GettingUp.isGone(mob), "it gets up");
            mob.getPersistentData().putInt("fool_lives_used", 4);
            h.assertTrue(GettingUp.left(mob) == 0, "the fifth time it stays down");
                h.succeed();
        });
    }

    // ---------- becoming stronger ----------

    private static void files(GameTestHelper h) {
        for (int sequence = 8; sequence >= 0; sequence--) {
            SequencePotion potion = SequencePotion.find(h.getLevel(), FoolPathway.PATHWAY, sequence);
            h.assertTrue(potion != null, "a potion for " + sequence);
        }
        for (int sequence = 5; sequence >= 0; sequence--) {
            AdvancementRitual ritual = AdvancementRitual.find(h.getLevel(), FoolPathway.PATHWAY, sequence);
            h.assertTrue(ritual != null && ritual.pathway().equals(FoolPathway.PATHWAY), "a ritual for " + sequence);
            for (RitualCondition one : ritual.conditions()) h.assertTrue(!one.text().getString().contains("Nobody has registered") && !one.text().getString().contains("ritual."), one.text().getString());
        }
        h.succeed();
    }

    private static RitualCondition condition(GameTestHelper h, int sequence, String type) {
        for (RitualCondition one : AdvancementRitual.find(h.getLevel(), FoolPathway.PATHWAY, sequence).conditions()) if (one.type().equals(type)) return one;
        throw h.assertionException("no " + type);
    }

    private static void song(GameTestHelper h) {
        ServerPlayer p = player(h, 6), other = enemy(h, 5.5, 5.5, "Tyrant", 7);
        RitualCondition one = condition(h, 5, "now");
        h.assertTrue(!one.isMet(p, null), "it is quiet");
        h.assertTrue(net.lukario.circleofinevitability.combat.Song.of(other, "test").start(), "a song");
        h.assertTrue(one.isMet(p, null), "somebody sings");
        h.succeed();
    }

    private static void performance(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        RitualCondition one = condition(h, 4, "now");
        Mob puppet = puppet(h, p, 3.5, 6.5), boss = mob(h, EntityTypes.VINDICATOR, 4.5, 6.5, 1000);
        FoolDeeds.dies(boss, puppet, h.getLevel());
        h.assertTrue(!one.isMet(p, null), "nobody was watching");
        for (int i = 0; i < 8; i++) {
            Villager villager = h.spawnWithNoFreeWill(EntityTypes.VILLAGER, new Vec3(-1.5 + i, 1, 9.5));
            h.addCleanup(ok -> villager.discard());
        }
        h.runAfterDelay(2, () -> {
            FoolDeeds.dies(mob(h, 5.5, 6.5), puppet, h.getLevel());
            h.assertTrue(!one.isMet(p, null), "that was no demigod");
            FoolDeeds.dies(boss, puppet, h.getLevel());
            h.assertTrue(one.isMet(p, null), "a grand performance");
            h.succeed();
        });
    }

    private static ItemStack book(String author) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Mine"), author, 0, List.of(Filterable.passThrough(Component.literal("Once"))), true));
        return book;
    }

    private static void signed(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        RitualCondition one = condition(h, 3, "signed_long_ago");
        p.getInventory().add(book(p.getGameProfile().name()));
        h.runAfterDelay(45, () -> {
            h.assertTrue(!one.isMet(p, null), "signed today");
            for (ItemStack stack : p.getInventory()) if (stack.is(Items.WRITTEN_BOOK)) {
                h.assertTrue(stack.has(DataComponents.CUSTOM_DATA), "the day is in it");
                net.minecraft.world.item.component.CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putLong("circle_of_inevitability_signed", h.getLevel().getServer().overworld().getGameTime() - 10 * 24000 - 5));
            }
            h.assertTrue(one.isMet(p, null), "ten days ago");
            one.spend(p);
            h.assertTrue(p.getInventory().countItem(Items.WRITTEN_BOOK) == 0, "and it is gone");
            h.succeed();
        });
    }

    private static void sniffer(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        RitualCondition one = condition(h, 2, "now");
        BlockPos spot = new BlockPos(3, 1, 3);
        h.setBlock(spot, Blocks.SNIFFER_EGG);
        FoolRituals.lays(p, h.getLevel(), h.absolutePos(spot));
        var first = h.spawnWithNoFreeWill(EntityTypes.SNIFFER, new Vec3(3.5, 1, 3.5));
        first.setBaby(true);
        FoolRituals.hatches(first, h.getLevel());
        h.assertTrue(!one.isMet(p, null), "you have not dug this one up");
        first.discard();
        Milestones.digsUp(p, new ItemStack(Items.SNIFFER_EGG));
        FoolRituals.lays(p, h.getLevel(), h.absolutePos(spot));
        var second = h.spawnWithNoFreeWill(EntityTypes.SNIFFER, new Vec3(3.5, 1, 3.5));
        second.setBaby(true);
        FoolRituals.hatches(second, h.getLevel());
        h.addCleanup(ok -> second.discard());
        h.assertTrue(one.isMet(p, null), "a piece of history is back");
        h.succeed();
    }

    private static void town(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        String no = FoolRituals.why(p, p.blockPosition());
        h.assertTrue(no != null, "a town of nobody");
        for (int i = 0; i < 12; i++) {
            Mob one = puppet(h, p, -5.5 + i, 8.5);
            Orders.set(p, one, ThreadsFx.Order.WORK, one.position());
            one.setCustomName(Component.literal("Citizen " + i));
        }
        no = FoolRituals.why(p, p.blockPosition());
        h.assertTrue("Not every one of them has a bed".equals(no), "names and trades: " + no);
        for (int i = 0; i < 12; i++) {
            BlockPos foot = new BlockPos(-6 + i, 1, 11);
            h.setBlock(foot, Blocks.BED.red().defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, net.minecraft.core.Direction.SOUTH));
            h.setBlock(foot.south(), Blocks.BED.red().defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, net.minecraft.core.Direction.SOUTH).setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        }
        h.runAfterDelay(2, () -> {
            String now = FoolRituals.why(p, p.blockPosition());
            h.assertTrue("There is no bell".equals(now), "beds: " + now);
            h.setBlock(new BlockPos(9, 1, 3), Blocks.BELL);
            h.runAfterDelay(2, () -> {
                h.assertTrue(condition(h, 1, "now").isMet(p, null), "a town of puppets: " + FoolRituals.why(p, p.blockPosition()));
                h.succeed();
            });
        });
    }

    private static void fooled(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        RitualCondition one = condition(h, 0, "done");
        h.assertTrue(!one.isMet(p, null), "not once");
        Mob mob = mob(h, 5.5, 6.5);
        FoolDeeds.instead(p, mob, 1000000, () -> FoolPathway.strikeFlat(p, mob, 1000000, FoolPathway.How.PLAIN));
        h.assertTrue(one.isMet(p, null) && FoolDeeds.chose(p, "fate"), "you have fooled fate");
        FoolDeeds.fooled(p, "time");
        h.assertTrue(FoolDeeds.chose(p, "fate"), "the first one counts");
        SoulCore.setSequence(p, 0);
        SoulCore.setSpirituality(p, 1000000);
        int fate = FoolPathway.price(p, "fool_fate", 1000000), time = FoolPathway.price(p, "fool_time", 1000000);
        h.assertTrue(fate * 2 == time, "it costs half: " + fate + " and " + time);
        h.succeed();
    }

    private static void acting(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        for (int sequence = 9; sequence >= 1; sequence--) {
            SoulCore.setSequence(p, sequence);
            SoulCore.setDigestion(p, 0);
            boolean any = false;
            for (var rule : Acting.rulesOf(h.getLevel(), FoolPathway.PATHWAY)) if (rule.isFor(p)) any |= Acting.did(p, rule.deed());
            h.assertTrue(any && SoulCore.getDigestion(p) > 0, "a deed of Sequence " + sequence + " is acting");
        }
        SoulCore.setSequence(p, 6);
        SoulCore.setDigestion(p, 0);
        TakeAFace.puts(p, h.getLevel(), Guise.Look.nobody("Somebody"));
        h.runAfterDelay(10, () -> {
            FoolDeeds.taken(p);
            float once = SoulCore.getDigestion(p);
            FoolDeeds.taken(p);
            h.assertTrue(once > 0 && SoulCore.getDigestion(p) == once, "each face once a day: " + once);
            h.succeed();
        });
    }

    private static void becomes(GameTestHelper h) {
        ServerPlayer p = player(h, 0), other = enemy(h, 5.5, 5.5, "Sun", 5);
        Mob mob = mob(h, 7.5, 7.5);
        FoolAscension.reaches = one -> one == other || one == mob;
        try {
            FoolAscension.becomes(p);
        } finally {
            FoolAscension.reaches = one -> true;
        }
        h.assertTrue(FoolAscension.handsAreEmpty(other) && !FoolAscension.handsAreEmpty(p), "for a moment nobody knows what they are doing");
        h.runAfterDelay(40, () -> {
            h.assertTrue(!FoolAscension.handsAreEmpty(other) && mob.isAlive(), "a moment, no longer");
            h.succeed();
        });
    }

    // ---------- other Pathways ----------

    private static void mother(GameTestHelper h) {
        ServerPlayer p = player(h, 4), mother = enemy(h, 7.5, 7.5, "Mother", 5);
        Mob puppet = puppet(h, p, 4.5, 6.5), fooled = mob(h, 2.5, 7.5);
        puppet.setHealth(20);
        FiveEyes.shut(p, fooled, 2);
        int shut = FiveEyes.of(fooled);
        Healing.apply(mother, fooled, 5);
        h.assertTrue(shut == 2 && FiveEyes.of(fooled) == 1, "its healing opens an eye: " + shut + ", " + FiveEyes.of(fooled));
        Healing.apply(mother, puppet, 5);
        h.runAfterDelay(4, () -> {
            h.assertTrue(puppet.isAlive() && !Puppets.is(puppet) && Puppets.of(p).isEmpty(), "alive, and nobody's puppet");
            h.succeed();
        });
    }

    private static void secondLaw(GameTestHelper h) {
        ServerPlayer p = player(h, 6), other = enemy(h, 7.5, 7.5, "Second Law", 5);
        Lies.Lie lie = image(h, p, 4.5, 5.5);
        Rot.add(lie.body, other, 30);
        h.assertTrue(Rot.of(p) > 0, "when an image of you rots, you rot along");
        h.succeed();
    }

    private static void everlasting(GameTestHelper h) {
        ServerPlayer p = player(h, 5), other = enemy(h, 7.5, 7.5, "Everlasting", 5), plain = enemy(h, 7.5, 4.5, "Moon", 5);
        Mob puppet = puppet(h, p, 4.5, 6.5);
        strikes(plain, puppet, 10);
        h.assertTrue(lost(p) < .1, "others only strike the puppet");
        strikes(other, puppet, 10);
        h.assertTrue(lost(p) > 1, "its voice finds the real you");
        h.succeed();
    }

    private static void curses(GameTestHelper h) {
        ServerPlayer p = player(h, 5), other = enemy(h, 7.5, 7.5, "Chained", 5);
        Mob puppet = puppet(h, p, 4.5, 6.5);
        puppet.addEffect(new net.minecraft.world.effect.MobEffectInstance(MobEffects.SLOWNESS, 400));
        strikes(other, puppet, 10);
        h.assertTrue(lost(p) > 1 && lost(p) < 9, "half of it climbs up the thread: " + lost(p));
        h.assertTrue(p.hasEffect(MobEffects.SLOWNESS), "and so does the curse");
        h.succeed();
    }

    private static void death(GameTestHelper h) {
        ServerPlayer p = player(h, 4), other = enemy(h, 7.5, 7.5, "Death", 5);
        Mob puppet = puppet(h, p, 4.5, 6.5), kept = puppet(h, p, 2.5, 8.5);
        kept.getPersistentData().putBoolean(Puppets.WORM, true);
        strikes(other, puppet, 5);
        strikes(other, kept, 5);
        h.runAfterDelay(4, () -> {
            h.assertTrue(!Puppets.is(puppet) && Marionette.isMarionetteOf(puppet, other), "it belongs to Death");
            h.assertTrue(Puppets.isOf(kept, p), "but not the one with a worm in it");
            h.succeed();
        });
    }

    private static void minds(GameTestHelper h) {
        ServerPlayer p = player(h, 4), visionary = enemy(h, 5.5, 5.5, "Visionary", 5), justiciar = enemy(h, 7.5, 7.5, "Justiciar", 5), wheel = enemy(h, 3.5, 7.5, "Wheel Of Fortune", 5);
        h.assertTrue(FoolMatchups.cancelsThoughts(p, visionary) && !FoolMatchups.cancelsThoughts(p, justiciar), "it knows every thought in its head");
        h.assertTrue(FoolPathway.keepsTheirThoughts(p) && !FoolPathway.keepsTheirThoughts(visionary), "and you keep yours");
        h.assertTrue(FoolMatchups.knowsYou(justiciar) && !FoolMatchups.knowsYou(wheel), "a contract can't be fooled");
        h.assertTrue(FoolMatchups.seesNoLife(wheel, "puppet") && !FoolMatchups.seesNoLife(wheel, "image"), "the fate of a puppet is eerily still");
        h.succeed();
    }

    private static void fates(GameTestHelper h) {
        ServerPlayer p = player(h, 2), weaker = enemy(h, 5.5, 5.5, "Wheel Of Fortune", 3), stronger = enemy(h, 7.5, 7.5, "Wheel Of Fortune", 1), same = enemy(h, 3.5, 7.5, "Eternal Edict", 2);
        h.assertTrue(!FoolMatchups.cannotJam(p, weaker) && FoolMatchups.cannotJam(p, stronger) && FoolMatchups.cannotJam(p, same), "the stronger one wins");
        h.succeed();
    }

    private static void sun(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Lies.Lie lie = image(h, p, 4.5, 5.5);
        h.assertTrue(!FoolMatchups.inItsLight(lie), "nobody shines");
        enemy(h, 7.5, 7.5, "Sun", 7);
        h.assertTrue(FoolMatchups.inItsLight(lie), "in its light your Lies last half as long");
        h.succeed();
    }

    // ---------- creatures ----------

    private static void hall(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        p.setPos(at(h, 1.5, 6.5));
        Mob fool = mob(h, 1.5, 12.5);
        BeyonderMobs.make(fool, FoolPathway.PATHWAY, 0);
        h.assertTrue(HallOfPeople.fills(fool, p, h.getLevel()), "a hall full of people");
        h.assertTrue(HallOfPeople.stands(fool) && HallOfPeople.people(fool).size() >= 4, "all around you: " + HallOfPeople.people(fool).size());
        List<LivingEntity> people = HallOfPeople.people(fool).stream().map(one -> one.body).toList();
        h.runAfterDelay(5, () -> {
            HallOfPeople.struck(fool);
            h.assertTrue(!HallOfPeople.stands(fool) && people.stream().noneMatch(LivingEntity::isAlive), "you have found the one who does nothing");
            h.succeed();
        });
    }
}
