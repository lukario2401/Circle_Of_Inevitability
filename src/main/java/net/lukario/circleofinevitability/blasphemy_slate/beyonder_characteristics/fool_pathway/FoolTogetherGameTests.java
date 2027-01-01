package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.advancing.Acting;
import net.lukario.circleofinevitability.advancing.AdvancementRitual;
import net.lukario.circleofinevitability.advancing.PathwayFiles;
import net.lukario.circleofinevitability.advancing.SequencePotion;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Friends;
import net.lukario.circleofinevitability.combat.Permissions;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.Asked;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.LentForm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolKeysGameTests.*;
import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway.FoolShapesGameTests.strikes;

/** What ties the Pathway together: the Permissions, the Mythical Forms, the passives from Sequence 6 on, becoming stronger, and the other Pathways. */
public final class FoolTogetherGameTests {

    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);

    static {
        test("luck", FoolTogetherGameTests::luck);
        test("switches", FoolTogetherGameTests::switches);
        test("eyes", FoolTogetherGameTests::eyes);
        test("fifth", FoolTogetherGameTests::fifth);
        test("servants", FoolTogetherGameTests::servants);
        test("friend_gets_up", FoolTogetherGameTests::friendGetsUp);
        test("history", FoolTogetherGameTests::history);
        test("form", FoolTogetherGameTests::form);
        test("heaps", FoolTogetherGameTests::heaps);
        test("curtain", FoolTogetherGameTests::curtain);
        test("cloak", FoolTogetherGameTests::cloak);
        test("lent", FoolTogetherGameTests::lent);
        test("returns", FoolTogetherGameTests::returns);
        test("returns_mob", FoolTogetherGameTests::returnsMob);
        test("god", FoolTogetherGameTests::god);
        test("heads", FoolTogetherGameTests::heads);
        test("memory", FoolTogetherGameTests::memory);
        test("door", FoolTogetherGameTests::door);
        test("everybody", FoolTogetherGameTests::everybody);
        test("prayers", FoolTogetherGameTests::prayers);
        test("careful", FoolTogetherGameTests::careful);
        test("potions", FoolTogetherGameTests::potions);
        test("rituals", FoolTogetherGameTests::rituals);
        test("book", FoolTogetherGameTests::book);
        test("performance", FoolTogetherGameTests::performance);
        test("sniffer", FoolTogetherGameTests::sniffer);
        test("fooled", FoolTogetherGameTests::fooled);
        test("fate", FoolTogetherGameTests::fate);
        test("acting", FoolTogetherGameTests::acting);
        test("ascension", FoolTogetherGameTests::ascension);
        test("matchups", FoolTogetherGameTests::matchups);
        test("death", FoolTogetherGameTests::death);
        test("finds", FoolTogetherGameTests::finds);
        test("eaten", FoolTogetherGameTests::eaten);
        test("hall", FoolTogetherGameTests::hall);
        test("guide", FoolTogetherGameTests::guide);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("fool_pathway_together_" + name, () -> what); }

    private FoolTogetherGameTests() {}

    private static ServerPlayer fool(GameTestHelper h, int sequence) {
        ServerPlayer p = player(h, sequence);
        h.addCleanup(ok -> {
            FoolForms.forget(p);
            CallItUp.forget(p);
            SoulCore.setPathway(p, "none");
        });
        return p;
    }

    /** The paper heart in their chest has saved them already. */
    private static void noHeart(ServerPlayer p) { Kept.of(p).putLong("fool_heart", Long.MAX_VALUE); }

    /** The first of these blows that is not wasted on a closed eye. */
    private static float lands(LivingEntity by, LivingEntity whom, float amount) {
        for (int i = 0; i < 60; i++) {
            whom.setHealth(whom.getMaxHealth());
            float did = strikes(by, whom, amount);
            if (did > 0) return did;
        }
        return 0;
    }

    /** Somebody of another Pathway who is no friend of theirs. */
    private static Mob of(GameTestHelper h, String pathway, int sequence, double x, double z) {
        Mob mob = mob(h, x, z);
        BeyonderMobs.make(mob, pathway, sequence);
        mob.setNoAi(true);
        mob.setHealth(mob.getMaxHealth());
        return mob;
    }

    private static void kills(LivingEntity who, LivingEntity by) {
        who.invulnerableTime = 0;
        net.lukario.circleofinevitability.combat.DeathSaves.endGrace(who);
        who.hurtServer((net.minecraft.server.level.ServerLevel) who.level(), by.damageSources().mobAttack(by), 100000);
    }

    // ---------- the Permissions ----------

    private static void luck(GameTestHelper h) {
        ServerPlayer p = fool(h, 0);
        Mob mob = mob(h, 1.5, 6.5);
        mob.addEffect(new MobEffectInstance(MobEffects.LUCK, 200));
        p.addEffect(new MobEffectInstance(MobEffects.UNLUCK, 200));
        p.addEffect(new MobEffectInstance(MobEffects.LUCK, 200));
        h.assertTrue(!mob.hasEffect(MobEffects.LUCK) && !p.hasEffect(MobEffects.UNLUCK) && p.hasEffect(MobEffects.LUCK), "luck is yours alone");
        Permissions.turn(p, FoolPermissions.DESTINY, false);
        mob.addEffect(new MobEffectInstance(MobEffects.LUCK, 200));
        h.assertTrue(mob.hasEffect(MobEffects.LUCK), "unless you switch it off");
        Permissions.turn(p, FoolPermissions.DESTINY, true);
        h.succeed();
    }

    private static void switches(GameTestHelper h) {
        ServerPlayer p = fool(h, 2);
        for (Authority one : Authority.values()) h.assertTrue(FoolPermissions.of(one).isTheirs(p) == one.heldAt(2), one.id + " at Sequence 2");
        SoulCore.setSequence(p, 1);
        for (Authority one : Authority.values()) h.assertTrue(FoolPermissions.of(one).isTheirs(p) == one.heldAt(1), one.id + " at Sequence 1");
        SoulCore.setSequence(p, 0);
        for (Authority one : Authority.values()) h.assertTrue(FoolPermissions.of(one).isTheirs(p) && !FoolPermissions.of(one).text().isBlank(), one.id + " at Sequence 0");
        h.succeed();
    }

    private static void eyes(GameTestHelper h) {
        ServerPlayer p = fool(h, 0);
        Mob mob = mob(h, 1.5, 8.5);
        h.runAfterDelay(45, () -> {
            h.assertTrue(FiveEyes.of(mob, p) >= 1, "one eye is always closed");
            FiveEyes.open(mob, 5);
            h.assertTrue(FiveEyes.of(mob, p) >= 1, "and no thinking opens it");
            h.succeed();
        });
    }

    private static void fifth(GameTestHelper h) {
        ServerPlayer p = fool(h, 0);
        Mob mob = mob(h, 1.5, 3.5), other = mob(h, 3.5, 3.5);
        for (int i = 0; i < 60; i++) {
            p.setHealth(p.getMaxHealth());
            strikes(mob, p, 4);
        }
        h.assertTrue(lost(other) + lost(mob) > 4, "every fifth blow lands on somebody else: " + lost(other));
        h.succeed();
    }

    private static void servants(GameTestHelper h) {
        ServerPlayer p = fool(h, 0), enemy = someone(h, 6.5, 12.5);
        Wolf wolf = (Wolf) mob(h, EntityTypes.WOLF, 4.5, 10.5, 20);
        wolf.setNoAi(false);
        wolf.tame(enemy);
        net.lukario.circleofinevitability.combat.Provoked.by(enemy, p);
        enemy.setLastHurtByMob(p);
        p.setLastHurtByMob(enemy);
        h.runAfterDelay(45, () -> {
            if (!FoolPermissions.PUPPETRY.binds(p, enemy)) {
                h.succeed();                                                                              // on this server players are no enemies
                return;
            }
            h.assertTrue(Root.isRooted(wolf), "it stands still");
            h.succeed();
        });
    }

    private static void friendGetsUp(GameTestHelper h) {
        ServerPlayer p = fool(h, 0), friend = someone(h, 4.5, 3.5);
        Friends.add(p, friend.getUUID(), "friend", true);
        Friends.add(friend, p.getUUID(), "p", true);
        Mob mob = mob(h, 4.5, 6.5);
        kills(friend, mob);
        h.assertTrue(friend.isAlive(), "a friend gets up again");
        h.runAfterDelay(50, () -> {
            kills(friend, mob);
            h.assertTrue(!friend.isAlive(), "once in a day");
            h.succeed();
        });
    }

    private static void history(GameTestHelper h) {
        ServerPlayer p = fool(h, 0), other = someone(h, 4.5, 3.5);
        h.assertTrue(FoolPermissions.HISTORY.over(p) == null, "nobody is above you");
        h.assertTrue(FoolPermissions.CALLS_BACK.stream().allMatch(id -> java.util.Arrays.stream(FoolPathway.keys()).anyMatch(wheel -> wheel.entry(id) != null)), "every name is an ability");
        h.assertTrue(FoolPermissions.point(p, Authority.HISTORY) == FoolHud.Point.FULL && FoolPermissions.point(other, Authority.HISTORY) != FoolHud.Point.FULL, "the emblem knows");
        h.succeed();
    }

    // ---------- the Mythical Forms ----------

    private static void form(GameTestHelper h) {
        ServerPlayer p = fool(h, 4);
        Mob mob = mob(h, 1.5, 6.5);
        float before = strikes(mob, p, 20);
        p.setHealth(p.getMaxHealth());
        done(h, p, "mythical_form");
        h.runAfterDelay(60, () -> {
            h.assertTrue(FoolForms.is(p) && GiantForm.isGiant(p) && SomethingIsWrong.has(p), "fifty worms, and something is wrong around them");
            h.assertTrue(lost(mob) > 0, "they bite: " + lost(mob));
            near(h, lands(mob, p, 20) / before, .6, "40% less gets through");
            cast(p, "mythical_form");
            h.assertTrue(!FoolForms.is(p) && p.hasEffect(MobEffects.WEAKNESS), "and afterwards you are weak");
            h.succeed();
        });
    }

    private static void heaps(GameTestHelper h) {
        ServerPlayer p = fool(h, 3);
        Mob mob = mob(h, 1.5, 14.5);
        done(h, p, "mythical_form");
        h.runAfterDelay(40, () -> {
            h.assertTrue(FoolForms.heaps(p).size() == 2, "three heaps: " + FoolForms.heaps(p).size());
            Vec3 first = p.position();
            h.assertTrue(FoolForms.goes(p) && p.position().distanceTo(first) > 2, "you go to the next one");
            p.setHealth(1);
            noHeart(p);
            kills(p, mob);
            h.assertTrue(p.isAlive() && FoolForms.heaps(p).size() == 1, "as long as one is left you do not die");
            h.succeed();
        });
    }

    private static void curtain(GameTestHelper h) {
        ServerPlayer p = fool(h, 1);
        Mob near = mob(h, 1.5, 6.5), far = mob(h, 1.5, 17.5);
        done(h, p, "mythical_form");
        h.runAfterDelay(60, () -> {
            h.assertTrue(!FoolForms.isBehind(p, near) && FoolForms.isBehind(p, far), "nobody from outside can aim at you");
            h.assertTrue(near.distanceTo(p) < 4.8, "and it drags them closer: " + near.distanceTo(p));
            h.succeed();
        });
    }

    private static void cloak(GameTestHelper h) {
        ServerPlayer p = fool(h, 0);
        Mob mob = mob(h, 1.5, 14.5);
        done(h, p, "mythical_form");
        h.runAfterDelay(120, () -> {
            h.assertTrue(FoolForms.is(p, 0) && lost(mob) > 5, "the hems do tricks by themselves: " + lost(mob));
            h.succeed();
        });
    }

    private static void lent(GameTestHelper h) {
        ServerPlayer p = someone(h, 1.5, 1.5);
        ticks(h, p);
        h.assertTrue(LentForm.pathways().contains(FoolPathway.PATHWAY) && LentForm.lend(p, FoolPathway.PATHWAY, 60), "somebody else can wear it");
        h.runAfterDelay(30, () -> h.assertTrue(FoolForms.is(p), "and does"));
        h.runAfterDelay(80, () -> {
            h.assertTrue(!FoolForms.is(p), "for a while");
            h.succeed();
        });
    }

    // ---------- the passives ----------

    private static void returns(GameTestHelper h) {
        ServerPlayer p = fool(h, 2);
        Mob mob = mob(h, 1.5, 6.5);
        Vec3 body = p.position();
        noHeart(p);
        h.assertTrue(Returns.left(p) == Config.foolReturnsFromTheDead, "four times");
        kills(p, mob);
        h.assertTrue(p.isAlive() && Returns.isDead(p) && Returns.left(p) == Config.foolReturnsFromTheDead - 1, "dead, but not for good: " + Returns.left(p));
        h.runAfterDelay(Returns.AWAY + 5, () -> {
            h.assertTrue(!Returns.isDead(p) && p.isAlive() && p.position().distanceTo(body) <= Returns.NEAR + 1, "you stand up near your body");
            h.assertTrue(p.getHealth() < p.getMaxHealth() * .7f, "with half of your health: " + p.getHealth());
            p.setHealth(p.getMaxHealth() / 2);
            h.runAfterDelay(45, () -> {
                h.assertTrue(p.getHealth() > p.getMaxHealth() * .52f, "and everything grows back: " + p.getHealth());
                h.succeed();
            });
        });
    }

    private static void returnsMob(GameTestHelper h) {
        Mob fool = of(h, FoolPathway.PATHWAY, 2, 1.5, 6.5), by = mob(h, 1.5, 9.5);
        int[] times = {0};
        for (int i = 0; i < 6; i++) h.runAfterDelay(10 + i * 60, () -> {
            if (!fool.isAlive()) return;
            kills(fool, by);
            if (fool.isAlive()) times[0]++;
        });
        h.runAfterDelay(340, () -> {
            h.assertTrue(times[0] == FoolMobs.GETS_UP && !fool.isAlive(), "the fifth time it stays down: " + times[0]);
            h.succeed();
        });
    }

    private static void god(GameTestHelper h) {
        ServerPlayer p = fool(h, 5);
        Mob mob = mob(h, 1.5, 6.5);
        FiveEyes.open(mob, 5);
        float whole = strikes(mob, p, 20);
        SoulCore.setSequence(p, 4);
        near(h, strikes(mob, p, 20) / whole, FoolPassives.HALF_A_GOD, "a fifth does not get through");
        h.assertTrue(FoolPassives.hearts(4) == 14 && FoolPassives.hearts(1) == 26 && FoolPassives.hearts(0) == 26, "four more hearts, and two with every Sequence");
        SoulCore.setSequence(p, 0);
        var blast = p.damageSources().explosion(null, null);
        h.assertTrue(FoolPassives.takes(p, blast) > FoolPassives.takes(p, p.damageSources().mobAttack(mob)), "a weak body");
        h.succeed();
    }

    private static void heads(GameTestHelper h) {
        ServerPlayer p = fool(h, 4);
        Mob mob = mob(h, 1.5, 6.5);
        Fear.apply(p, mob, 200);
        h.assertTrue(Fear.ticksLeft(p) <= 41, "a fifth as long: " + Fear.ticksLeft(p));
        Fear.end(p);
        SoulCore.setSequence(p, 2);
        h.assertTrue(!Fear.apply(p, mob, 200) && !Fear.isAfraid(p), "and then nothing takes hold");
        h.succeed();
    }

    private static void memory(GameTestHelper h) {
        ServerPlayer p = fool(h, 9);
        BlockPos chest = h.absolutePos(new BlockPos(2, 1, 3));
        GoodMemory.remembers(p, p.level(), chest, new SimpleContainer(new ItemStack(Items.BREAD, 7), new ItemStack(Items.BREAD, 3), new ItemStack(Items.CLOCK)));
        h.assertTrue(GoodMemory.all(p, GoodMemory.Kind.CHESTS).getFirst().contains("10 Bread"), "what lies in it: " + GoodMemory.all(p, GoodMemory.Kind.CHESTS));
        GoodMemory.remembers(p, p.level(), chest, new SimpleContainer(1));
        h.assertTrue(GoodMemory.all(p, GoodMemory.Kind.CHESTS).size() == 1, "the same chest only once");
        h.runAfterDelay(110, () -> {
            h.assertTrue(!GoodMemory.all(p, GoodMemory.Kind.PLACES).isEmpty(), "and where you have been");
            AbilityGuide.Notes notes = AbilityGuide.notes(FoolPathway.PATHWAY, p);
            h.assertTrue(notes.cards().containsKey("Chests") && !notes.cards().containsKey("Faces"), "the guide shows it");
            h.succeed();
        });
    }

    private static void door(GameTestHelper h) {
        ServerPlayer p = fool(h, 8);
        for (int x = -2; x <= 5; x++) for (int y = 1; y <= 4; y++) h.setBlock(new BlockPos(x, y, 3), Blocks.STONE);
        Mob near = mob(h, 1.5, 6.5), far = mob(h, 1.5, 12.5);
        h.assertTrue(Seeing.behind(p, p.level()).equals(List.of(near)), "who is behind it, 4 blocks deep: " + Seeing.behind(p, p.level()));
        SoulCore.setSequence(p, 5);
        h.assertTrue(Seeing.behind(p, p.level()).contains(far), "16 from Sequence 5 on");
        SoulCore.setSequence(p, 3);
        ServerPlayer guest = someone(h, 1.5, 6.5);
        Seeing.wasHere(guest, p.level());
        guest.setPos(at(h, 8.5, 1.5));
        h.assertTrue(Seeing.last(p, p.level()) instanceof Seeing.Last last && last.who().equals(guest.getUUID()), "and who was there last");
        h.succeed();
    }

    private static void everybody(GameTestHelper h) {
        ServerPlayer p = fool(h, 6), other = someone(h, 1.5, 6.5);
        h.assertTrue(Seeing.truth(p, other) == null, "an honest face");
        SoulCore.setPathway(other, FoolPathway.PATHWAY);
        SoulCore.setSequence(other, 6);
        net.lukario.circleofinevitability.combat.Guise.wear(other, net.lukario.circleofinevitability.combat.Guise.Look.nobody("Klaas"));
        h.assertTrue(Seeing.truth(p, other) instanceof String says && says.contains(other.getGameProfile().name()), "no disguise works: " + Seeing.truth(p, other));
        net.lukario.circleofinevitability.combat.Guise.takeOff(other);
        h.succeed();
    }

    private static void prayers(GameTestHelper h) {
        ServerPlayer p = fool(h, 2), one = someone(h, 4.5, 3.5);
        Mob mob = mob(h, 4.5, 7.5);
        one.setLastHurtByMob(mob);
        for (String line : Prayers.LINES) Prayers.says(one, line);
        h.assertTrue(Prayers.praying(p).contains(one) && Asked.waiting(p) == 1, "three lines are heard");
        Deck.puts(p, CardsFx.Card.STRENGTH);
        Prayers.card(p, one);
        h.assertTrue(lost(mob) > 0 && Prayers.praying(p).isEmpty(), "and a card comes: " + lost(mob));
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.CAKE));
        Prayers.thing(p, one);
        h.assertTrue(p.getMainHandItem().isEmpty() && one.getInventory().contains(stack -> stack.is(Items.CAKE)), "or a thing");
        Asked.drop(p, "fool_prayer_" + one.getGameProfile().name());
        h.succeed();
    }

    private static void careful(GameTestHelper h) {
        ServerPlayer p = fool(h, 0);
        CarefulWhatYouSay.says(p, "I am a little hungry, wish me luck");
        h.assertTrue(CarefulWhatYouSay.WORDS.get("rain").words().matcher("it looks like rain").find() && !CarefulWhatYouSay.WORDS.get("rain").words().matcher("a train").find(), "whole words only");
        h.runAfterDelay(CarefulWhatYouSay.THINKS + 2, () -> {
            h.assertTrue(p.getInventory().contains(stack -> stack.is(Items.BREAD)) && p.hasEffect(MobEffects.LUCK), "it simply happens");
            h.succeed();
        });
    }

    // ---------- becoming stronger ----------

    private static void potions(GameTestHelper h) {
        for (int sequence = 8; sequence >= 0; sequence--) {
            SequencePotion one = SequencePotion.find(h.getLevel(), FoolPathway.PATHWAY, sequence);
            h.assertTrue(one != null && one.pathway().equals(FoolPathway.PATHWAY), "a potion for Sequence " + sequence);
            h.assertTrue(!one.ingredientList().getString().isBlank(), "it says what it needs");
        }
        SequencePotion.Ingredient head = SequencePotion.find(h.getLevel(), FoolPathway.PATHWAY, 6).ingredients().getFirst(), sherds = SequencePotion.find(h.getLevel(), FoolPathway.PATHWAY, 3).ingredients().getLast();
        h.assertTrue(head.isIn(List.of(new ItemStack(Items.ZOMBIE_HEAD))) && !head.isIn(List.of(new ItemStack(Items.PUMPKIN))), "any head");
        h.assertTrue(!sherds.isIn(List.of(new ItemStack(Items.SKULL_POTTERY_SHERD, 4))), "four of the same sherd are not enough");
        h.assertTrue(sherds.isIn(List.of(new ItemStack(Items.SKULL_POTTERY_SHERD, 4), new ItemStack(Items.ARCHER_POTTERY_SHERD), new ItemStack(Items.HEART_POTTERY_SHERD), new ItemStack(Items.PRIZE_POTTERY_SHERD))), "four different ones are");
        h.succeed();
    }

    private static void rituals(GameTestHelper h) {
        var all = h.getLevel().registryAccess().lookupOrThrow(AdvancementRitual.REGISTRY);
        for (int sequence = 5; sequence >= 0; sequence--) {
            AdvancementRitual one = PathwayFiles.pick(all.stream(), FoolPathway.PATHWAY, sequence);
            h.assertTrue(one != null && one.pathway().equals(FoolPathway.PATHWAY) && one.conditions().stream().noneMatch(condition -> condition.text().getString().startsWith("Nobody has registered")), "a ritual for Sequence " + sequence);
        }
        h.assertTrue(Acting.rulesOf(h.getLevel(), FoolPathway.PATHWAY).size() == 14, "and how to act: " + Acting.rulesOf(h.getLevel(), FoolPathway.PATHWAY).size());
        h.succeed();
    }

    private static void book(GameTestHelper h) {
        ServerPlayer p = fool(h, 4);
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Old"), p.getGameProfile().name(), 0, List.of(), true));
        p.getInventory().add(book);
        FoolRituals.books(p);
        h.assertTrue(FoolRituals.book(p) < 0, "it is new");
        ItemStack held = p.getInventory().getItem(p.getInventory().findSlotMatchingItem(p.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(Items.WRITTEN_BOOK)).findFirst().orElseThrow()));
        var kept = held.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        kept.getCompoundOrEmpty("fool_signed_book").putLong("last", h.getLevel().getServer().overworld().getGameTime() - FoolRituals.OLD - 1);
        held.set(DataComponents.CUSTOM_DATA, CustomData.of(kept));
        FoolRituals.books(p);
        h.assertTrue(FoolRituals.book(p) >= 0, "after ten days it is history");
        h.succeed();
    }

    private static void performance(GameTestHelper h) {
        ServerPlayer p = fool(h, 5);
        for (int i = 0; i < 8; i++) mob(h, EntityTypes.VILLAGER, -5.5 + i * 2, 12.5, 20);
        Mob puppet = FoolPuppetsGameTests.puppet(h, p, 5.5, 5.5), star = of(h, "Sun", 4, 1.5, 7.5);
        h.runAfterDelay(2, () -> {
            h.assertTrue(!FoolRituals.performed(p), "not yet");
            kills(star, puppet);
            h.assertTrue(!star.isAlive() && FoolRituals.performed(p), "a demigod has died before an audience");
            h.succeed();
        });
    }

    private static void sniffer(GameTestHelper h) {
        ServerPlayer p = fool(h, 3);
        ItemStack egg = FoolRituals.dugUp(new ItemStack(Items.SNIFFER_EGG), p);
        BlockPos pos = h.absolutePos(new BlockPos(3, 1, 3));
        FoolRituals.holds(p, egg);
        FoolRituals.lays(p, p.level(), pos);
        var sniffer = EntityTypes.SNIFFER.create(p.level(), net.minecraft.world.entity.EntitySpawnReason.BREEDING);
        sniffer.setBaby(true);
        sniffer.snapTo(Vec3.atBottomCenterOf(pos), 0, 0);
        p.level().addFreshEntity(sniffer);
        h.addCleanup(ok -> sniffer.discard());
        h.runAfterDelay(2, () -> {
            h.assertTrue(FoolRituals.broughtBack(p), "a piece of history is back");
            h.succeed();
        });
    }

    private static void fooled(GameTestHelper h) {
        ServerPlayer p = fool(h, 1);
        var cow = mob(h, EntityTypes.COW, 1.5, 6.5, 10);
        ((net.minecraft.world.entity.AgeableMob) cow).setAge(-24000);
        h.assertTrue(FoolRituals.chosen(p).isEmpty(), "nothing yet");
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, cow.getBoundingBox().getCenter());
        done(h, p, "skip_the_middle");
        h.assertTrue(FoolRituals.chosen(p).equals("time"), "you have fooled time");
        SoulCore.setSequence(p, 0);
        h.assertTrue(FoolPathway.price(p, "fool_time", 55000) * 2 == FoolPathway.price(p, "fool_fate", 55000), "it costs you half");
        h.assertTrue(FoolRituals.lasts(p, "time", 100) == 150 && FoolRituals.lasts(p, "fate", 100) == 100, "and lasts half as long again");
        h.succeed();
    }

    private static void fate(GameTestHelper h) {
        ServerPlayer p = fool(h, 1);
        Mob mob = mob(h, 1.5, 6.5), other = mob(h, EntityTypes.HUSK, 5.5, 6.5, 20);
        h.assertTrue(!FoolRituals.deadly(p, 5) && FoolRituals.deadly(p, 5000), "what is deadly");
        CallItUp.What.values();
        FoolRituals.fooled(p, "fate");
        h.assertTrue(FoolRituals.chosen(p).equals("fate"), "fate");
        FoolRituals.fooled(p, "history");
        h.assertTrue(FoolRituals.chosen(p).equals("history"), "the last one counts");
        SoulCore.setSequence(p, 2);
        FoolRituals.fooled(p, "time");
        h.assertTrue(FoolRituals.chosen(p).equals("history") && mob.isAlive() && other.isAlive(), "only an Attendant chooses");
        h.succeed();
    }

    private static void acting(GameTestHelper h) {
        ServerPlayer p = fool(h, 8);
        float before = SoulCore.getDigestion(p);
        p.setHealth(p.getMaxHealth() * .2f);
        done(h, p, "smile");
        h.assertTrue(SoulCore.getDigestion(p) > before, "you smile although it hurts: " + SoulCore.getDigestion(p));
        h.succeed();
    }

    private static void ascension(GameTestHelper h) {
        ServerPlayer p = fool(h, 0);
        Mob mob = mob(h, 1.5, 6.5);
        FoolAscension.around = 12;
        FoolAscension.begins(p, List.of(p));
        FoolAscension.around = 64;
        h.assertTrue(Root.isRooted(mob) && WipeTheFace.noHands(p), "for a second the world forgets what it was doing");
        h.runAfterDelay(FormsFx.FORGOTTEN + 8, () -> {
            h.assertTrue(!Root.isRooted(mob) && !WipeTheFace.noHands(p), "and then it goes on");
            h.succeed();
        });
    }

    // ---------- the other Pathways ----------

    private static void matchups(GameTestHelper h) {
        ServerPlayer p = fool(h, 4);
        Mob death = of(h, "Death", 4, -4.5, 8.5), edict = of(h, "Eternal Edict", 4, 1.5, 8.5), wheel = of(h, "Wheel Of Fortune", 5, 4.5, 8.5), visionary = of(h, "Visionary", 5, 6.5, 8.5), door = of(h, "Door", 4, 8.5, 8.5);
        h.assertTrue(FoolMatchups.paperFails(p.damageSources().mobAttack(death)) && !FoolMatchups.paperFails(p.damageSources().mobAttack(edict)), "no figurine saves from Death");
        h.assertTrue(FoolMatchups.tugOfWar(p, edict) != null && FoolMatchups.tugOfWar(p, wheel) == null, "a tug of war at the same Sequence, and the stronger one wins");
        FiveEyes.shut(p, visionary, 1);
        h.assertTrue(!FalseThought.thinks(p, visionary, FoolingFx.Thought.ALREADY_DEAD), "a Visionary knows its own thoughts");
        h.assertTrue(FoolMatchups.walksOut(p, door) && !FoolMatchups.walksOut(p, edict), "a Door walks out");
        h.succeed();
    }

    private static void death(GameTestHelper h) {
        ServerPlayer p = fool(h, 4);
        Mob death = of(h, "Death", 4, -4.5, 8.5), puppet = FoolPuppetsGameTests.puppet(h, p, 5.5, 5.5);
        strikes(death, puppet, 1);
        h.assertTrue(!Puppets.is(puppet), "a puppet without a worm is Death's for the taking");
        h.succeed();
    }

    private static void finds(GameTestHelper h) {
        ServerPlayer p = fool(h, 7);
        Mob voice = of(h, "Everlasting", 7, 1.5, 9.5), law = of(h, "Second Law", 7, 5.5, 9.5);
        Lies.Lie image = Images.stands(p, p.level(), at(h, 4.5, 5.5), 0, "test", 1, 200, 50, false, null);
        image.put();
        p.setHealth(p.getMaxHealth());
        for (int i = 0; i < 20 && lost(p) <= 0; i++) strikes(voice, image.body, 1);
        h.assertTrue(lost(p) > 0, "its voice finds the real you");
        for (int i = 0; i < 20 && !p.hasEffect(MobEffects.WITHER); i++) strikes(law, image.body, 1);
        h.assertTrue(p.hasEffect(MobEffects.WITHER), "when your image rots, you rot along");
        h.succeed();
    }

    private static void eaten(GameTestHelper h) {
        ServerPlayer p = fool(h, 9);
        Mob eats = of(h, "Tail Devourer", 5, 1.5, 9.5);
        FoolMatchups.eaten(p, eats);
        h.assertTrue(java.util.Arrays.stream(FoolPathway.keys()).flatMap(wheel -> wheel.entries().stream()).filter(entry -> FoolMatchups.isEaten(p, entry.key())).count() == 1, "one ability is gone");
        h.succeed();
    }

    // ---------- creatures and the guide ----------

    private static void hall(GameTestHelper h) {
        ServerPlayer p = fool(h, 7);
        Mob fool = of(h, FoolPathway.PATHWAY, 5, 1.5, 12.5);
        FoolMobs.hall(fool, p, p.level());
        h.assertTrue(Lies.of(fool).size() >= 4 && Root.isRooted(fool), "a hall full of people, and one who only watches: " + Lies.of(fool).size());
        h.addCleanup(ok -> Lies.of(fool).forEach(lie -> Images.gone(lie.body)));
        h.succeed();
    }

    private static void guide(GameTestHelper h) {
        AbilityGuide guide = FoolGuide.guide();
        for (AbilityGuide.Card card : guide.cards()) {
            h.assertTrue(!card.summary().isBlank(), card.name() + " says what it is");
            h.assertTrue(FoolTogetherGameTests.class.getResource("/assets/circle_of_inevitability/textures/gui/" + card.icon() + ".png") != null, card.name() + " has a picture: " + card.icon());
        }
        h.assertTrue(guide.cards().stream().filter(card -> card.section().startsWith("What nobody does")).count() == 9, "nine Permissions");
        h.succeed();
    }
}
