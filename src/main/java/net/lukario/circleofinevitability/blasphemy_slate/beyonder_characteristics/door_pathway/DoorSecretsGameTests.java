package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import static net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.DoorKeysGameTests.*;
import net.lukario.circleofinevitability.combat.Pocket;
import net.lukario.circleofinevitability.combat.Seclusion;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.GiantForm;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Toy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** Key 6 of the Door Pathway. Run: ./gradlew runGameTestServer -PonlyTests=door_pathway_secrets_* */
public final class DoorSecretsGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        test("place", DoorSecretsGameTests::place);
        test("place_enemy", DoorSecretsGameTests::placeEnemy);
        test("building", DoorSecretsGameTests::building);
        test("secret", DoorSecretsGameTests::secret);
        test("dome", DoorSecretsGameTests::dome);
        test("chest", DoorSecretsGameTests::chest);
        test("name", DoorSecretsGameTests::name);
        test("room", DoorSecretsGameTests::room);
        test("room_grows", DoorSecretsGameTests::roomGrows);
        test("transfiguration", DoorSecretsGameTests::transfiguration);
        test("transfiguration_slams", DoorSecretsGameTests::transfigurationSlams);
        test("symbols", DoorSecretsGameTests::symbols);
        test("concept_self", DoorSecretsGameTests::conceptSelf);
        test("concept_them", DoorSecretsGameTests::conceptThem);
        test("charm", DoorSecretsGameTests::charm);
        test("arrow", DoorSecretsGameTests::arrow);
        test("worms", DoorSecretsGameTests::worms);
        test("eyes", DoorSecretsGameTests::eyes);
        for (int sequence = 4; sequence >= 0; sequence--) {
            int now = sequence;
            test("form_" + now, h -> form(h, now));
        }
        test("toy", DoorSecretsGameTests::toy);
        test("toy_for_good", DoorSecretsGameTests::toyForGood);
        test("toy_fights", DoorSecretsGameTests::toyFights);
        test("globe", DoorSecretsGameTests::globe);
        test("globe_large", DoorSecretsGameTests::globeLarge);
    }

    private static void test(String name, Consumer<GameTestHelper> what) { FUNCTIONS.register("door_pathway_secrets_" + name, () -> what); }

    private DoorSecretsGameTests() {}

    private static Vec3 at(GameTestHelper h, double x, double y, double z) { return h.absoluteVec(new Vec3(x, y, z)); }

    /** A blow by hand that nothing softens but what is tested. */
    private static float hit(LivingEntity by, LivingEntity who, float amount) {
        float before = who.getHealth();
        who.invulnerableTime = 0;
        ServerLevel sl = (ServerLevel) who.level();
        who.hurtServer(sl, by instanceof ServerPlayer player ? sl.damageSources().playerAttack(player) : sl.damageSources().mobAttack(by), amount);
        return before - who.getHealth();
    }

    // ---------- Concealment ----------

    private static void place(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 4.5);
        look(p, 180, 0);
        h.assertTrue(hit(husk, p, 5) > 0, "it can hit you");
        done(h, p, "conceal_a_place");
        h.runAfterDelay(20, () -> {
            h.assertTrue(Concealing.stands(p) && Seclusion.isApart(husk, p), "you are in the hidden half");
            near(h, hit(husk, p, 5), 0, "nobody outside reaches you");
            h.assertTrue(cast(p, "conceal_a_place") == AbilityWheel.Result.FREE && !Concealing.stands(p), "the key ends it");
            h.assertTrue(hit(husk, p, 5) > 0, "and you are back");
            h.succeed();
        });
    }

    private static void placeEnemy(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 7.5), other = mob(h, EntityTypes.HUSK, 3.5, 7.5);
        TestKitHealth.ordinary(husk);
        done(h, p, "conceal_a_place");
        h.runAfterDelay(20, () -> {
            h.assertTrue(Seclusion.isApart(other, husk), "it is alone in there");
            near(h, hit(husk, p, 5), 0, "it reaches nobody");
            h.assertTrue(hit(p, husk, 5) > 0, "and you strike it through the Door");
            h.assertTrue(DoorLocks.isOpen(p, husk, Authority.CONCEALMENT), "its Concealment lock is open");
            h.runAfterDelay(210, () -> {
                h.assertTrue(!Seclusion.isApart(other, husk), "10 seconds, and it is back");
                h.succeed();
            });
        });
    }

    private static void building(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 4.5);
        Kept.choose(p, "conceal", "building");
        look(p, 180, 0);
        done(h, p, "conceal_a_place");
        h.runAfterDelay(20, () -> {
            h.assertTrue(Concealing.stands(p), "the building is hidden");
            p.setHealth(50);
            p.heal(4);
            near(h, p.getHealth(), 58, "wounds mend twice as fast");
            h.assertTrue(Seclusion.isApart(husk, p), "whoever is outside is outside");
            cast(p, "conceal_a_place");
            h.succeed();
        });
    }

    private static void secret(GameTestHelper h) {
        ServerPlayer p = player(h, 3), other = someone(h, 5.5, 5.5);
        look(p, 180, 0);
        done(h, p, "keep_a_secret");
        h.assertTrue(KeptSecrets.isSecret(p) && KeptSecrets.hiddenFrom(other, p), "nobody finds you");
        h.assertTrue(!Readers.reads(other, p), "nor reads you");
        h.assertTrue(!KeptSecrets.hiddenFrom(p, p), "but you know");
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        look(p, 0, 0);
        done(h, p, "keep_a_secret");
        h.assertTrue(KeptSecrets.isSecret(husk) && KeptSecrets.isSecret(p), "two secrets at once");
        h.assertTrue(KeptSecrets.stars("Hi you").equals("✦✦ ✦✦✦"), "small stars");
        h.succeed();
    }

    private static void dome(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        look(p, 180, 0);
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400));
        done(h, p, "keep_a_secret");
        h.assertTrue(!p.hasEffect(MobEffects.WEAKNESS), "what was on you is gone");
        h.assertTrue(!p.addEffect(new MobEffectInstance(MobEffects.POISON, 100)), "no curse comes in");
        h.assertTrue(p.addEffect(new MobEffectInstance(MobEffects.SPEED, 100)), "what helps does");
        h.succeed();
    }

    private static void chest(GameTestHelper h) {
        ServerPlayer p = player(h, 0), other = someone(h, 5.5, 5.5);
        BlockPos chest = new BlockPos(1, 2, 4);
        h.setBlock(chest, Blocks.CHEST);
        look(p, 0, 0);
        done(h, p, "keep_a_secret");
        ServerLevel sl = h.getLevel();
        h.assertTrue(KeptSecrets.keeps(sl, h.absolutePos(chest), other), "the chest is not there for them");
        h.assertTrue(!KeptSecrets.keeps(sl, h.absolutePos(chest), p), "but for you");
        h.succeed();
    }

    private static void name(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 7.5);
        husk.setCustomName(net.minecraft.network.chat.Component.literal("Husky"));
        husk.setHealth(500);
        done(h, p, "strike_out_a_name");
        h.runAfterDelay(20, () -> {
            h.assertTrue(Nameless.is(husk), "it has no name");
            h.assertTrue(husk.getCustomName() == null || !husk.getCustomName().getString().contains("Husky"), "its tag is empty");
            float before = husk.getHealth();
            husk.heal(50);
            near(h, husk.getHealth(), before, "nobody can heal it");
            h.runAfterDelay(320, () -> {
                h.assertTrue(husk.getCustomName() != null && husk.getCustomName().getString().equals("Husky"), "a boss has it back after 15 seconds");
                h.succeed();
            });
        });
    }

    private static void room(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        for (int x = -1; x <= 4; x++) for (int y = 1; y <= 4; y++) h.setBlock(new BlockPos(x, y, 6), Blocks.STONE);
        Vec3 before = p.position();
        done(h, p, "concealed_room");
        p.setPos(at(h, 1.5, 1, 5.7));
        h.runAfterDelay(10, () -> {
            h.assertTrue(p.level() != h.getLevel() && Rooms.owner(p.level(), p.position()) != null, "you are in your room: " + p.position());
            ServerLevel inside = p.level();
            BlockPos middle = Pocket.known(inside.getServer(), "door_room/" + p.getUUID()), box = middle.above();
            h.assertTrue(!inside.getBlockState(middle).isAir() && inside.getBlockState(box).isAir(), "it has a floor and is empty");
            h.assertTrue(Rooms.keeps(inside, middle), "its floor cannot be broken");
            inside.setBlockAndUpdate(box, Blocks.BARREL.defaultBlockState());
            h.assertTrue(cast(p, "concealed_room") == AbilityWheel.Result.FREE, "the key leads out");
            h.assertTrue(p.level() == h.getLevel() && p.position().distanceTo(before) < 8, "to where you were: " + h.relativeVec(p.position()));
            Rooms.builds(inside.getServer(), p, 4);
            h.assertTrue(inside.getBlockState(box).is(Blocks.BARREL), "what you put there stays");
            Rooms.hurt(p);
            h.assertTrue(cast(p, "concealed_room") == AbilityWheel.Result.REFUSED, "not when you have just been struck");
            h.succeed();
        });
    }

    private static void roomGrows(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        for (int sequence = 4; sequence >= 0; sequence--) {
            BlockPos middle = Rooms.builds(h.getLevel().getServer(), p, sequence);
            ServerLevel inside = Pocket.level(h.getLevel().getServer());
            Vec3 arrives = Rooms.arrival(middle, sequence);
            BlockPos feet = BlockPos.containing(arrives);
            h.assertTrue(!inside.getBlockState(feet.below()).getCollisionShape(inside, feet.below()).isEmpty(), "a floor to arrive on at " + sequence);
            h.assertTrue(inside.getBlockState(feet).getCollisionShape(inside, feet).isEmpty() && inside.getBlockState(feet.above()).getCollisionShape(inside, feet.above()).isEmpty(), "and room to stand at " + sequence);
        }
        h.succeed();
    }

    // ---------- Conceptualization ----------

    private static void transfiguration(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 3.5);
        done(h, p, "transfiguration");
        h.assertTrue(Changes.doorsLeft(p) == 8, "8 Doors");
        near(h, hit(husk, p, 30), 0, "a Door breaks instead");
        h.assertTrue(Changes.doorsLeft(p) == 7 && DoorLocks.isOpen(p, husk, Authority.CONCEPTUALIZATION), "and opens its lock");
        near(h, hit(p, husk, 10), 0, "a Door does not strike");
        h.assertTrue(cast(p, "keyhole") == AbilityWheel.Result.REFUSED, "nor cast");
        for (int i = 0; i < 7; i++) hit(husk, p, 30);
        h.assertTrue(!Changes.isDoors(p), "the last one is broken");
        boolean struck = false;
        for (int i = 0; i < 20 && !struck; i++) struck = hit(husk, p, 5) > 0;                       // a fifth of its blows misses you while that lock is open
        h.assertTrue(struck, "and there you are");
        h.succeed();
    }

    private static void transfigurationSlams(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 3.5);
        done(h, p, "transfiguration");
        p.setShiftKeyDown(true);
        near(h, hit(husk, p, 30), 0, "a Door breaks instead");
        h.assertTrue(p.distanceTo(husk) > 5, "and you have slipped away");
        p.setShiftKeyDown(false);
        h.runAfterDelay(3, () -> {
            h.assertTrue(lost(husk) >= 15, "it slams on it: " + lost(husk));
            h.assertTrue(cast(p, "keyhole") == AbilityWheel.Result.DONE, "a Keyhole comes out of the Doors");
            h.succeed();
        });
    }

    private static void symbols(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        done(h, p, "symbolization");
        h.assertTrue(Changes.isSymbols(p) && Flight.has(p), "you fly");
        near(h, hit(husk, p, 30), 0, "nothing that needs a body touches you");
        h.assertTrue(cast(p, "keyhole") == AbilityWheel.Result.REFUSED, "signs do not cast");
        h.runAfterDelay(3, () -> {
            p.setPos(at(h, 1.5, 1, 10.5));
            h.runAfterDelay(3, () -> {
                h.assertTrue(DoorLocks.count(p, husk) == 1, "you flew through it");
                h.runAfterDelay(260, () -> {
                    h.assertTrue(!Changes.isSymbols(p) && !Flight.has(p) && p.getAbilities().getFlyingSpeed() == .05f, "and you are a body again");
                    h.succeed();
                });
            });
        });
    }

    private static void conceptSelf(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 4.5);
        Kept.choose(p, "concept", "self");
        done(h, p, "conceptualize");
        near(h, hit(husk, p, 50), 0, "nothing hurts an idea");
        Spells.strike(husk, p, 50);
        near(h, lost(p), 0, "and no ability of less than a god");
        h.succeed();
    }

    private static void conceptThem(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob a = mob(h, EntityTypes.HUSK, -2.5, 7.5), b = mob(h, EntityTypes.HUSK, 5.5, 7.5);
        done(h, p, "conceptualize");
        h.runAfterDelay(30, () -> {
            h.assertTrue(a.distanceTo(b) < 2.5, "they drift together: " + a.distanceTo(b));
            float before = b.getHealth();
            hit(p, a, 20);
            h.assertTrue(before - b.getHealth() > 15, "what strikes one strikes all: " + (before - b.getHealth()));
            near(h, hit(a, p, 20), 0, "and they can do nothing");
            h.succeed();
        });
    }

    // ---------- Star Charm ----------

    private static ItemStack made(GameTestHelper h, ServerPlayer p, boolean arrow, String... what) {
        for (String one : what) Book.add(p, Book.what(one), 9);
        Kept.chooseAll(p, "charm", List.of(what));
        Kept.choose(p, "charm_as", arrow ? "arrow" : "");
        done(h, p, "star_charm");
        return ItemStack.EMPTY;
    }

    private static final String BLAST = Deeds.ALL.getFirst().id();

    private static void charm(GameTestHelper h) {
        ServerPlayer p = player(h, 4), other = someone(h, 1.5, 3.5);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 5.5);
        int pages = Book.leaves(p).size();
        made(h, p, false, BLAST);
        near(h, p.getHealth(), 96, "it costs 4 health");
        h.assertTrue(Book.leaves(p).size() == pages, "and the page");
        h.runAfterDelay(22, () -> {
            ItemStack charm = p.getInventory().getNonEquipmentItems().stream().filter(one -> one.is(ModItems.STAR_CHARM.get())).findFirst().orElse(ItemStack.EMPTY);
            h.assertTrue(!charm.isEmpty() && Charms.names(charm).size() == 1, "you have a charm");
            look(other, 0, 0);
            other.setItemInHand(InteractionHand.MAIN_HAND, charm.copy());
            charm.getItem().use(other.level(), other, InteractionHand.MAIN_HAND);
            h.assertTrue(other.getMainHandItem().isEmpty(), "once");
            h.runAfterDelay(60, () -> {
                h.assertTrue(lost(husk) > 0, "anybody can use it");
                h.succeed();
            });
        });
    }

    private static void arrow(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 9.5);
        made(h, p, true, BLAST, Deeds.ALL.get(1).id());
        h.runAfterDelay(22, () -> {
            ItemStack stack = p.getInventory().getNonEquipmentItems().stream().filter(one -> one.is(ModItems.STAR_ARROW.get())).findFirst().orElse(ItemStack.EMPTY);
            h.assertTrue(Charms.names(stack).size() == 2, "two pages on one arrow");
            AbstractArrow arrow = ((StarArrowItem) stack.getItem()).createArrow(p.level(), stack, p, new ItemStack(Items.BOW));
            arrow.setBaseDamage(0);
            arrow.setPos(p.getEyePosition());
            arrow.shoot(0, -.06, 1, 1.5f, 0);
            p.level().addFreshEntity(arrow);
            h.runAfterDelay(50, () -> {
                h.assertTrue(lost(husk) > 10, "it lets the power loose where it lands: " + lost(husk) + " " + h.relativeVec(arrow.position()) + arrow.isRemoved());
                h.assertTrue(arrow.isRemoved(), "and is spent");
                h.succeed();
            });
        });
    }

    // ---------- Passives ----------

    private static void worms(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 3.5);
        StandingDoors.leave(p, h.getLevel(), at(h, 8.5, 1, 14.5), 0);
        h.runAfterDelay(5, () -> {
            hit(husk, p, 1000);
            h.assertTrue(p.isAlive(), "they scatter");
            near(h, p.getHealth(), 30, "30% of your health");
            h.assertTrue(p.position().distanceTo(at(h, 8.5, 1, 14.5)) < 4, "at your Door: " + h.relativeVec(p.position()));
            h.assertTrue(Worms.rests(p) > 11000, "and rest for 10 minutes");
            h.succeed();
        });
    }

    private static void eyes(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 400));
        h.runAfterDelay(10, () -> h.assertTrue(p.hasEffect(MobEffects.BLINDNESS), "not at once"));
        h.runAfterDelay(30, () -> {
            h.assertTrue(!p.hasEffect(MobEffects.BLINDNESS), "after a second you see");
            h.succeed();
        });
    }

    // ---------- Mythical Forms ----------

    private static void form(GameTestHelper h, int sequence) {
        ServerPlayer p = player(h, sequence);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 9.5);
        float plain = hit(husk, p, 20);
        p.setHealth(100);
        done(h, p, "mythical_form");
        h.assertTrue(MythicalForms.is(p, sequence) && GiantForm.isGiant(p), "you show what you are");
        h.runAfterDelay(20, () -> {
            p.refreshDimensions();
            h.assertTrue(Math.abs(p.getBbHeight() - FormsFx.height(sequence)) < .3, FormsFx.height(sequence) + " blocks tall: " + p.getBbHeight());
            h.assertTrue(Flight.has(p), "you fly");
            p.setHealth(100);
            if (sequence > 1) {
                near(h, hit(husk, p, 20), plain * .7f, "30% less");
                h.assertTrue(DoorLocks.isOpen(p, husk, Authority.CONCEPTUALIZATION), "and a lock opens");
            } else if (sequence == 0) {
                int hurts = 0;
                for (int i = 0; i < 9; i++) if (hit(husk, p, 20) > 0) hurts++;
                h.assertTrue(hurts <= 3, "every third blow at most: " + hurts);
            }
            husk.setHealth(1000);
            h.runAfterDelay(110, () -> {
                h.assertTrue(sequence > 3 ? lost(husk) == 0 : lost(husk) > 0, "Keyholes out of the mantle: " + lost(husk));
                if (sequence == 0) h.assertTrue(DoorLocks.count(p, husk) >= 2, "locks open by themselves");
                h.assertTrue(cast(p, "mythical_form") == AbilityWheel.Result.FREE && !MythicalForms.is(p, 4) && !GiantForm.isGiant(p), "the key ends it");
                h.assertTrue(p.getAbilities().getFlyingSpeed() == .05f, "and you walk");
                h.succeed();
            });
        });
    }

    // ---------- Turn into a Toy ----------

    /** An ordinary creature: with 1000 health it would be a boss. */
    static final class TestKitHealth {
        static void ordinary(Mob one) { net.lukario.circleofinevitability.combat.TestKit.health(one, 40, 40); }
    }

    private static ItemStack picked(GameTestHelper h, ServerPlayer p, Mob one) {
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        h.assertTrue(Toys.picksUp(p, one) && one.isRemoved(), "you pick it up");
        ItemStack toy = p.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(ModItems.DOOR_TOY.get())).findFirst().orElse(ItemStack.EMPTY);
        h.assertTrue(Toys.typeIn(toy) == EntityTypes.HUSK, "and hold it");
        ItemStack out = toy.copy();
        toy.setCount(0);
        return out;
    }

    private static Mob standing(GameTestHelper h) { return h.getLevel().getEntitiesOfClass(Mob.class, h.getBounds().inflate(12), one -> one.getType() == EntityTypes.HUSK && one.isAlive()).stream().findFirst().orElseThrow(); }

    private static void toy(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        h.assertTrue(cast(p, "turn_into_a_toy") == AbilityWheel.Result.REFUSED, "a boss needs three open locks");
        TestKitHealth.ordinary(husk);
        done(h, p, "turn_into_a_toy");
        h.runAfterDelay(20, () -> {
            h.assertTrue(Toy.isToy(husk) && husk.getBbHeight() < .6, "it is a toy: " + husk.getBbHeight());
            ItemStack toy = picked(h, p, husk);
            h.assertTrue(Toys.stands(p, h.getLevel(), toy, at(h, 1.5, 1, 6.5)), "you set it down");
            Mob again = standing(h);
            h.addCleanup(ok -> again.discard());
            h.runAfterDelay(3, () -> {
                h.assertTrue(!Toy.isToy(again) && again.getBbHeight() > 1.5 && !again.isNoAi(), "within a day it is itself again: " + again.getBbHeight());
                h.succeed();
            });
        });
    }

    private static void toyForGood(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        TestKitHealth.ordinary(husk);
        done(h, p, "turn_into_a_toy");
        h.runAfterDelay(20, () -> {
            ItemStack toy = picked(h, p, husk);
            CompoundTag holds = toy.get(DataComponents.CUSTOM_DATA).copyTag();
            holds.putLong("door_toy_made", holds.getLongOr("door_toy_made", 0) - 24000);
            toy.set(DataComponents.CUSTOM_DATA, CustomData.of(holds));
            h.assertTrue(Toys.stands(p, h.getLevel(), toy, at(h, 1.5, 1, 6.5)), "you set it down");
            Mob again = standing(h);
            h.runAfterDelay(3, () -> {
                h.assertTrue(again.isNoAi() && again.getBbHeight() < .6, "a toy for good: " + again.getBbHeight());
                picked(h, p, again);
                h.succeed();
            });
        });
    }

    private static void toyFights(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        Mob husk = mob(h, EntityTypes.HUSK, 1.5, 6.5);
        TestKitHealth.ordinary(husk);
        done(h, p, "turn_into_a_toy");
        h.runAfterDelay(20, () -> {
            ItemStack toy = picked(h, p, husk);
            h.assertTrue(Toys.stands(p, h.getLevel(), toy, at(h, 1.5, 1, 6.5)), "you set it down");
            Mob again = standing(h);
            h.assertTrue(Marionette.isMarionetteOf(again, p), "it is wound up and fights for you");
            h.runAfterDelay(1210, () -> {
                h.assertTrue(again.isRemoved(), "for a minute");
                h.assertTrue(p.getInventory().getNonEquipmentItems().stream().anyMatch(stack -> stack.is(ModItems.DOOR_TOY.get())), "then you hold it again");
                h.succeed();
            });
        });
    }

    /** The whole ability, but with a ball that stays on the floor of the test. */
    private static void globe(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        h.setBlock(new BlockPos(1, 1, 18), Blocks.CHEST);
        ((ChestBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(1, 1, 18)))).setItem(3, new ItemStack(Items.DIAMOND, 5));
        Mob pig = mob(h, EntityTypes.PIG, 3.5, 18.5);
        TestKitHealth.ordinary(pig);
        Kept.choose(p, "toy", "place");
        look(p, 0, 0);
        p.setPos(at(h, 1.5, 1, 1.5));
        BlockPos spot = h.absolutePos(new BlockPos(1, 0, 18));
        Vec3 way = Vec3.atCenterOf(spot).add(0, .4, 0).subtract(p.getEyePosition());
        look(p, 0, (float) -Math.toDegrees(Math.atan2(way.y, way.z)));
        p.setPos(at(h, 1.5, 1, 1.5));
        done(h, p, "turn_into_a_toy");
        ServerLevel sl = h.getLevel();
        h.runAfterDelay(60, () -> {
            h.assertTrue(sl.getBlockState(h.absolutePos(new BlockPos(1, 1, 18))).isAir(), "the place is gone");
            h.assertTrue(Globes.all(p).size() == 1 && Globes.free(p) < 0, "you carry it, and one is enough");
            BlockPos middle = Pocket.known(sl.getServer(), "door_globe/" + p.getUUID() + "/0");
            ServerLevel pockets = Pocket.level(sl.getServer());
            h.assertTrue(!pockets.getEntitiesOfClass(net.minecraft.world.entity.animal.pig.Pig.class, new net.minecraft.world.phys.AABB(middle).inflate(14)).isEmpty(), "everybody in it went along");
            Kept.choose(p, "toy", "globe/0");
            // set down where it came from: everything stands as it did
            for (int x = -3; x <= 5; x++) for (int z = 14; z <= 20; z++) h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            done(h, p, "turn_into_a_toy");
            h.runAfterDelay(60, () -> {
                BlockPos found = BlockPos.betweenClosedStream(new net.minecraft.world.phys.AABB(spot).inflate(6)).filter(pos -> sl.getBlockState(pos).is(Blocks.CHEST)).map(BlockPos::immutable).findFirst().orElse(null);
                h.assertTrue(found != null, "it stands again");
                h.assertTrue(sl.getBlockEntity(found) instanceof ChestBlockEntity chest && chest.getItem(3).getCount() == 5, "with what was in the chest");
                h.assertTrue(Globes.all(p).isEmpty(), "and your hands are empty");
                h.assertTrue(!sl.getEntitiesOfClass(net.minecraft.world.entity.animal.pig.Pig.class, new net.minecraft.world.phys.AABB(spot).inflate(14)).isEmpty(), "the pig too");
                h.succeed();
            });
        });
    }

    private static void globeLarge(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        h.assertTrue(Globes.radius(0) * 2 == 64 && Globes.free(p) == 0, "64 blocks fit into it");
        Kept.choose(p, "toy", "place");
        look(p, 0, 60);
        h.assertTrue(cast(p, "turn_into_a_toy") == AbilityWheel.Result.REFUSED, "not while you stand in it");
        h.succeed();
    }
}
