package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Friends;
import net.lukario.circleofinevitability.combat.PassedOn;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.TestKit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Spirit Forge, part 1: stats, awakening, drain, cost, advantages. Run with -PonlyTests=spirit_forge_weapon_* (names start with that).
 * Real server players that really attack; nothing ticks a player without a connection, so the tests do it (charge).
 */
public final class SpiritForgeWeaponGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        add("codec", SpiritForgeWeaponGameTests::codec);
        add("stats", SpiritForgeWeaponGameTests::stats);
        add("plain_give", SpiritForgeWeaponGameTests::plainGive);
        add("damage_asleep", SpiritForgeWeaponGameTests::damageAsleep);
        add("damage_awake", SpiritForgeWeaponGameTests::damageAwake);
        add("quality", SpiritForgeWeaponGameTests::quality);
        add("weak_swing", SpiritForgeWeaponGameTests::weakSwing);
        add("cost", SpiritForgeWeaponGameTests::cost);
        add("miss_is_free", SpiritForgeWeaponGameTests::missIsFree);
        add("cannot_pay", SpiritForgeWeaponGameTests::cannotPay);
        add("creative", SpiritForgeWeaponGameTests::creative);
        add("wakes", SpiritForgeWeaponGameTests::wakes);
        add("drain", SpiritForgeWeaponGameTests::drain);
        add("runs_out", SpiritForgeWeaponGameTests::runsOut);
        add("toss", SpiritForgeWeaponGameTests::toss);
        add("death", SpiritForgeWeaponGameTests::death);
        add("dagger_back", SpiritForgeWeaponGameTests::daggerBack);
        add("quick_hits", SpiritForgeWeaponGameTests::quickHits);
        add("sword_sweep", SpiritForgeWeaponGameTests::swordSweep);
        add("sword_parry", SpiritForgeWeaponGameTests::swordParry);
        add("rapier_armor", SpiritForgeWeaponGameTests::rapierArmor);
        add("katana_draw", SpiritForgeWeaponGameTests::katanaDraw);
        add("katana_off_hand", SpiritForgeWeaponGameTests::katanaOffHand);
        add("scythe", SpiritForgeWeaponGameTests::scythe);
        add("spear_near", SpiritForgeWeaponGameTests::spearNear);
        add("spear_charge", SpiritForgeWeaponGameTests::spearCharge);
        add("strike", SpiritForgeWeaponGameTests::strike);
        add("echo", SpiritForgeWeaponGameTests::echo);
        add("hooks", SpiritForgeWeaponGameTests::hooks);
        add("numbers", SpiritForgeWeaponGameTests::numbers);
        add("shuriken_left", SpiritForgeWeaponGameTests::shurikenLeft);
        add("shuriken_right", SpiritForgeWeaponGameTests::shurikenRight);
        add("shuriken_reload", SpiritForgeWeaponGameTests::shurikenReload);
        add("shuriken_click", SpiritForgeWeaponGameTests::shurikenClick);
        add("every_temper", SpiritForgeWeaponGameTests::everyTemper);
    }

    private SpiritForgeWeaponGameTests() {}

    private static void add(String name, Consumer<GameTestHelper> test) { FUNCTIONS.register("spirit_forge_weapon_" + name, () -> test); }

    // =========================
    // Helpers
    // =========================

    private static ServerPlayer player(GameTestHelper h, int sequence) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h).namePrefix("smith-").spawn();
        AttackChains.letThrough(p);             // the blow itself, without waiting for a swing
        SoulCore.setSequence(p, sequence);
        p.setYRot(0);
        p.setYHeadRot(0);
        fill(p);
        return p;
    }

    private static ItemStack hold(ServerPlayer p, WeaponType type, int sequence, boolean awake) {
        ItemStack stack = SpiritWeapons.make(type, sequence, Quality.SOUND, null, Hilt.LEATHER, "");
        SpiritWeapons.setAwake(stack, awake);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack;
    }

    /** A cow (no armor) at this distance before the player, facing them. */
    private static Mob cow(GameTestHelper h, ServerPlayer p, double right, double ahead) {
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 2), 1000, 1000);
        cow.setNoGravity(true);
        cow.setPos(p.getX() - right, p.getY(), p.getZ() + ahead);
        turn(cow, 180);
        return cow;
    }

    private static void turn(LivingEntity one, float yaw) { one.setYRot(yaw); one.setYBodyRot(yaw); one.setYHeadRot(yaw); }

    private static void fill(ServerPlayer p) { SoulCore.setSpiritualityQuietly(p, Beyonder.maxSpirituality(p)); }

    /** Ticks them until the swing is full, then fills their spirituality. */
    private static void charge(ServerPlayer p) {
        for (int i = 0; i < 30; i++) p.doTick();
        fill(p);
    }

    /** What a fully charged attack takes from it. */
    private static float hit(ServerPlayer p, LivingEntity target) {
        charge(p);
        target.invulnerableTime = 0;
        float before = target.getHealth();
        p.attack(target);
        return before - target.getHealth();
    }

    private static float spent(ServerPlayer p) { return Beyonder.maxSpirituality(p) - SoulCore.getSpirituality(p); }

    private static void near(GameTestHelper h, double is, double should, String what) {
        h.assertTrue(TestKit.near(is, should, .02 + Math.abs(should) * .001), what + ": " + is + ", not " + should);
    }

    private static double ahead(WeaponType type) { return type == WeaponType.SPEAR ? 3.5 : 2; }

    // =========================
    // Shurikens
    // =========================

    private static int left(GameTestHelper h, ServerPlayer p) { return Shurikens.left(p.getMainHandItem(), h.getLevel().getGameTime()); }

    private static void shurikenLeft(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        hold(p, WeaponType.SHURIKEN, 9, false);
        p.doTick();                                             // what the item does to their attributes
        Mob cow = cow(h, p, 0, 3);
        float full = cow.getHealth();
        Shurikens.burst(p);
        h.assertTrue(left(h, p) == 8, "The first leaves at once: " + left(h, p));
        h.runAfterDelay(Shurikens.GAP_TICKS - 1, () -> h.assertTrue(left(h, p) == 8, "The second waits: " + left(h, p)));
        h.runAfterDelay(Shurikens.GAP_TICKS + 1, () -> h.assertTrue(left(h, p) == 7, "Second after 0.2 s: " + left(h, p)));
        h.runAfterDelay(Shurikens.GAP_TICKS * 2 + 1, () -> h.assertTrue(left(h, p) == 6, "Third: " + left(h, p)));
        h.runAfterDelay(20, () -> {
            float each = SpiritWeapons.metalDamage(SpiritWeapons.of(p.getMainHandItem()));
            near(h, full - cow.getHealth(), each * Shurikens.VOLLEY, "All three land");
            h.succeed();
        });
    }

    private static void shurikenRight(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        ItemStack stack = hold(p, WeaponType.SHURIKEN, 9, true);
        // far enough that the side ones pass the middle cow by
        Mob ahead = cow(h, p, 0, 6);
        double aside = 6 * Math.tan(Math.toRadians(Shurikens.SPREAD_DEGREES));
        Mob one = cow(h, p, aside, 6), other = cow(h, p, -aside, 6);
        stack.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(left(h, p) == 6, "Three at once: " + left(h, p));
        h.runAfterDelay(12, () -> {
            for (Mob cow : new Mob[]{ahead, one, other}) h.assertTrue(cow.getHealth() < cow.getMaxHealth(), "One each: " + cow.getHealth());
            h.assertTrue(spent(p) > 0, "Awake, they cost spirituality");
            h.succeed();
        });
    }

    private static void shurikenReload(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        ItemStack stack = hold(p, WeaponType.SHURIKEN, 9, false);
        int gap = Shurikens.SPREAD_LOCK + 1;
        for (int i = 0; i < 3; i++) h.runAfterDelay(gap * i, () -> Shurikens.spread(p));
        h.runAfterDelay(gap * 2 + 2, () -> {
            h.assertTrue(left(h, p) == 0, "Nine are gone: " + left(h, p));
            Shurikens.spread(p);
            h.assertTrue(left(h, p) == 0, "None left to throw");
        });
        h.runAfterDelay(gap * 2 + Shurikens.RELOAD_TICKS - 2, () -> h.assertTrue(left(h, p) == 0, "Not reloaded yet"));
        h.runAfterDelay(gap * 2 + Shurikens.RELOAD_TICKS + 1, () -> {
            h.assertTrue(left(h, p) == Shurikens.SIZE, "Full after 3 s: " + left(h, p));
            Shurikens.reloads(p, stack);
            h.assertTrue(!stack.has(net.lukario.circleofinevitability.item.ModDataComponents.QUIVER.get()), "The bar is gone");
            Shurikens.spread(p);
            h.assertTrue(left(h, p) == 6, "And they fly again: " + left(h, p));
            h.succeed();
        });
    }

    /** The real left click, not the methods behind it. */
    private static void shurikenClick(GameTestHelper h) {
        TestKit.room(h);
        ServerPlayer p = TestKit.player(h).namePrefix("smith-").spawn();
        SoulCore.setSequence(p, 9);
        hold(p, WeaponType.SHURIKEN, 9, false);
        Mob cow = cow(h, p, 0, 2);
        float full = cow.getHealth();
        p.attack(cow);
        h.assertTrue(cow.getHealth() == full && left(h, p) == 8, "A click throws, it does not stab: " + left(h, p));
        h.runAfterDelay(Shurikens.BURST_LOCK + 1, () -> {
            h.assertTrue(left(h, p) == 6 && cow.getHealth() < full, "Three: " + left(h, p));
            net.lukario.circleofinevitability.combat.AirSwings.swung(p);
            h.assertTrue(left(h, p) == 5, "A click at the air throws too: " + left(h, p));
            h.succeed();
        });
    }

    /** Every Pathway's temper takes hits, ticks and lets go without failing, and leaves no attribute behind. */
    private static void everyTemper(GameTestHelper h) {
        ServerPlayer p = player(h, 0);
        Mob cow = cow(h, p, 0, 2), beside = cow(h, p, 1, 3);
        for (String pathway : Tempers.pathways()) {
            ItemStack stack = SpiritWeapons.make(WeaponType.SWORD, 0, Quality.SOUND, new ForgedWeapon.Temper(pathway, 0), Hilt.LEATHER, "");
            SpiritWeapons.setAwake(stack, true);
            p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            ForgedWeapon weapon = SpiritWeapons.of(stack);
            var speed = p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED);
            var health = p.getMaxHealth();
            for (int i = 0; i < 12; i++) {
                cow.setHealth(cow.getMaxHealth());
                float factor = Tempers.damageFactor(p, cow, weapon);
                h.assertTrue(factor > 0 && factor < 4, pathway + " multiplies by " + factor);
                Tempers.onHit(p, cow, stack, weapon, 5);
                p.tickCount += 100;
                Tempers.onTick(p, stack, weapon);
                p.setHealth(p.getMaxHealth());
            }
            h.assertTrue(Tempers.costFactor(p, weapon) > 0, pathway + " has a cost");
            Tempers.onEnd(p);
            p.removeAllEffects();
            near(h, p.getMaxHealth(), health, pathway + " gives the health back");
            near(h, p.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED), speed, pathway + " gives the speed back");
        }
        h.succeed();
    }

    // =========================
    // What it is
    // =========================

    private static void codec(GameTestHelper h) {
        ForgedWeapon full = new ForgedWeapon(WeaponType.SCYTHE, 3, Quality.MASTERWORK, Optional.of(new ForgedWeapon.Temper("Twilight Giant", 4)), Hilt.BLAZE, "Klein", "Reaper", true);
        ForgedWeapon bare = new ForgedWeapon(WeaponType.DAGGER, 9, Quality.SOUND, Optional.empty(), Hilt.LEATHER, "", "", false);
        for (ForgedWeapon weapon : List.of(full, bare)) {
            var written = ForgedWeapon.CODEC.encodeStart(NbtOps.INSTANCE, weapon).getOrThrow();
            h.assertTrue(ForgedWeapon.CODEC.parse(NbtOps.INSTANCE, written).getOrThrow().equals(weapon), "Comes back as it was saved: " + written);
            var buffer = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            ForgedWeapon.STREAM_CODEC.encode(buffer, weapon);
            h.assertTrue(ForgedWeapon.STREAM_CODEC.decode(buffer).equals(weapon) && buffer.readableBytes() == 0, "Comes back as it was sent: " + weapon);
        }
        h.succeed();
    }

    private static void stats(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        double walks = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        for (WeaponType type : WeaponType.values()) {
            ItemStack stack = hold(p, type, 5, false);
            p.doTick();
            near(h, p.getAttributeValue(Attributes.ATTACK_DAMAGE), 7 * type.damage(), type + " damage");
            near(h, p.getAttributeValue(Attributes.ATTACK_SPEED), type.hitsPerSecond(), type + " hits a second");
            near(h, p.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE), type.reach(), type + " reach");
            h.assertTrue(TestKit.near(p.getAttributeValue(Attributes.MOVEMENT_SPEED), walks * (1 + type.walking()), 1.0E-4), type + " walking speed");
            h.assertTrue(stack.has(DataComponents.UNBREAKABLE) && !stack.isDamageableItem(), type + " never breaks");
            h.assertTrue(stack.has(DataComponents.KINETIC_WEAPON) == (type == WeaponType.SPEAR) && !stack.has(DataComponents.PIERCING_WEAPON), type + ": only a spear charges");
        }
        h.succeed();
    }

    private static void plainGive(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SpiritWeapons.ITEMS.get(WeaponType.RAPIER).get()));
        p.doTick();
        p.doTick();
        ForgedWeapon weapon = SpiritWeapons.of(p.getMainHandItem());
        h.assertTrue(weapon != null && weapon.is(WeaponType.RAPIER) && weapon.sequence() == 9 && !weapon.awake(), "It became a plain one: " + weapon);
        near(h, p.getAttributeValue(Attributes.ATTACK_DAMAGE), 4.5, "With its damage");
        h.succeed();
    }

    // =========================
    // Hits and what they cost
    // =========================

    private static void damageAsleep(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        for (WeaponType type : WeaponType.values()) for (int sequence : new int[]{9, 5, 1}) {
            Mob cow = cow(h, p, 0, ahead(type));
            hold(p, type, sequence, false);
            hit(p, cow);                                                // (the first one of a katana is a draw cut)
            near(h, hit(p, cow), IngotTier.of(sequence).asleep() * type.damage(), type + " of Sequence " + sequence);
            near(h, spent(p), 0, "Asleep it costs nothing");
            cow.discard();
        }
        h.succeed();
    }

    private static void damageAwake(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        for (WeaponType type : WeaponType.values()) for (int sequence : new int[]{9, 5, 1}) {
            Mob cow = cow(h, p, 0, ahead(type));
            hold(p, type, sequence, true);
            hit(p, cow);
            IngotTier tier = IngotTier.of(sequence);
            near(h, hit(p, cow), (tier.asleep() + tier.spirit()) * type.damage(), type + " of Sequence " + sequence);
            near(h, spent(p), tier.hitCost() * 1.6f / type.hitsPerSecond(), type + " costs its share");
            cow.discard();
        }
        h.succeed();
    }

    private static void quality(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        Mob cow = cow(h, p, 0, 2);
        float[] shares = {.75f, 1, 1.15f, 1.3f};
        for (Quality quality : Quality.values()) {
            ItemStack stack = SpiritWeapons.make(WeaponType.SWORD, 4, quality, null, Hilt.BONE, "");
            p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            near(h, hit(p, cow), 7, quality + " asleep: the metal is the same");
            SpiritWeapons.setAwake(stack, true);
            near(h, hit(p, cow), 7 + 25 * shares[quality.ordinal()], quality + " awake");
        }
        h.succeed();
    }

    /** A swing that is not full does less, and the spirit in it costs less. */
    private static void weakSwing(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob cow = cow(h, p, 0, 2);
        hold(p, WeaponType.SWORD, 9, true);
        charge(p);
        p.resetAttackStrengthTicker();
        for (int i = 0; i < 5; i++) p.doTick();
        fill(p);
        float charge = p.getAttackStrengthScale(.5f), share = .2f + .8f * charge * charge;
        h.assertTrue(charge < .6f, "Half a swing: " + charge);
        p.attack(cow);
        near(h, 1000 - cow.getHealth(), 10 * share, "Less damage");
        near(h, spent(p), 3 * share, "Less cost");
        h.succeed();
    }

    private static void cost(GameTestHelper h) {
        ServerPlayer p = player(h, 6);
        Mob cow = cow(h, p, 0, 2), beside = cow(h, p, 1, 2);
        hold(p, WeaponType.SWORD, 6, true);
        hit(p, cow);
        h.assertTrue(beside.getHealth() < 1000, "Two were hit");
        near(h, spent(p), 64, "One swing is paid for once");
        h.runAfterDelay(2, () -> {
            hit(p, cow);
            near(h, spent(p), 64, "And the next one again");
            h.succeed();
        });
    }

    private static void missIsFree(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob cow = cow(h, p, 0, 2);
        hold(p, WeaponType.SWORD, 9, true);
        charge(p);
        p.swing(InteractionHand.MAIN_HAND);
        near(h, spent(p), 0, "A swing at nothing is free");
        p.doTick();
        h.assertTrue(spent(p) <= .2f, "It only drains: " + spent(p));
        cow.setInvulnerable(true);
        hit(p, cow);
        h.assertTrue(cow.getHealth() == 1000, "Nothing hurts it");
        near(h, spent(p), 0, "What does not get through is free");
        h.succeed();
    }

    private static void cannotPay(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob cow = cow(h, p, 0, 2);
        ItemStack sword = hold(p, WeaponType.SWORD, 9, true);
        charge(p);
        SoulCore.setSpiritualityQuietly(p, 2);
        p.attack(cow);
        near(h, 1000 - cow.getHealth(), 6, "The metal alone");
        h.assertTrue(!SpiritWeapons.awake(sword), "It fell asleep");
        near(h, SoulCore.getSpirituality(p), 2, "What they had is left");
        h.succeed();
    }

    private static void creative(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        p.setGameMode(GameType.CREATIVE);
        Mob cow = cow(h, p, 0, 2);
        ItemStack sword = hold(p, WeaponType.SWORD, 0, true);
        for (int i = 0; i < 30; i++) p.doTick();
        float before = SoulCore.getSpirituality(p);
        p.attack(cow);
        near(h, 1000 - cow.getHealth(), 78, "Everything a Sequence 0 sword has");
        h.assertTrue(SpiritWeapons.awake(sword) && SoulCore.getSpirituality(p) == before, "And it takes nothing");
        h.succeed();
    }

    // =========================
    // Awake and asleep
    // =========================

    private static void wakes(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        ItemStack katana = hold(p, WeaponType.KATANA, 9, false);
        katana.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(!SpiritWeapons.awake(katana), "Not without sneaking");
        p.setShiftKeyDown(true);
        SoulCore.setSpiritualityQuietly(p, 0);
        katana.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(!SpiritWeapons.awake(katana), "Not without spirituality");
        fill(p);
        katana.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(SpiritWeapons.awake(katana) && !p.swinging, "Awake, and the arm is still");
        katana.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(!SpiritWeapons.awake(katana), "Asleep again");
        h.succeed();
    }

    private static void drain(GameTestHelper h) {
        ServerPlayer p = player(h, 7);
        ItemStack held = hold(p, WeaponType.SWORD, 7, false), carried = SpiritWeapons.make(WeaponType.SPEAR, 8, Quality.SOUND, null, Hilt.LEATHER, "");
        p.getInventory().add(carried);
        List<ItemStack> all = new ArrayList<>();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (SpiritWeapons.isForged(p.getInventory().getItem(i))) all.add(p.getInventory().getItem(i));
        h.assertTrue(all.size() == 2, "One in hand, one in the bag");
        float gain = change(p);
        h.assertTrue(gain > 0 && SpiritWeapons.recoveryFactor(p) == 1, "Asleep it comes back as ever: " + gain);
        SpiritWeapons.setAwake(held, true);
        near(h, change(p), gain / 2 - 36 / 20f, "One awake: half of that, and the drain");
        for (ItemStack stack : all) SpiritWeapons.setAwake(stack, true);
        h.assertTrue(SpiritWeapons.recoveryFactor(p) == .5f, "Halved once");
        near(h, change(p), gain / 2 - 48 / 20f, "Both drain, also from the bag");
        h.succeed();
    }

    private static float change(ServerPlayer p) {
        SoulCore.setSpiritualityQuietly(p, 1000);
        p.doTick();
        return SoulCore.getSpirituality(p) - 1000;
    }

    private static void runsOut(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        ItemStack sword = hold(p, WeaponType.SWORD, 9, true);
        p.doTick();
        h.assertTrue(SpiritWeapons.awake(sword), "Awake while there is something to drain");
        SoulCore.setSpiritualityQuietly(p, .05f);
        p.doTick();
        h.assertTrue(!SpiritWeapons.awake(sword) && SpiritWeapons.recoveryFactor(p) == 1, "Asleep by itself when there is nothing left");
        h.succeed();
    }

    private static void toss(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        List<String> heard = listen(h, p);
        ItemStack sword = hold(p, WeaponType.SWORD, 9, true);
        p.doTick();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.drop(sword, false);
        h.assertTrue(!SpiritWeapons.awake(sword), "Tossed, it sleeps");
        p.doTick();
        p.doTick();
        h.assertTrue(Collections.frequency(heard, "temper end") == 1, "Its temper ended once: " + heard);
        h.succeed();
    }

    private static void death(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        List<String> heard = listen(h, p);
        ItemStack sword = hold(p, WeaponType.SWORD, 9, true);
        p.doTick();
        p.kill(h.getLevel());
        h.assertTrue(!SpiritWeapons.awake(sword), "Its holder is dead, it sleeps");
        h.assertTrue(Collections.frequency(heard, "temper end") == 1, "Its temper ended once: " + heard);
        h.succeed();
    }

    // =========================
    // Each weapon's own
    // =========================

    private static void daggerBack(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob cow = cow(h, p, 0, 1.5);
        hold(p, WeaponType.DAGGER, 9, false);
        near(h, hit(p, cow), 3.6, "From the front");
        turn(cow, 0);
        near(h, hit(p, cow), 5.4, "From behind");
        turn(cow, 180);
        charge(p);
        SpiritWeapons.nextFromBehind(p, 40);
        near(h, hit(p, cow), 5.4, "As if from behind");
        near(h, hit(p, cow), 3.6, "One hit only");
        h.succeed();
    }

    /** The half second after a hit in which vanilla lets nothing through: faster weapons would lose every second hit to it. */
    private static void quickHits(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        for (WeaponType type : new WeaponType[]{WeaponType.DAGGER, WeaponType.RAPIER}) {
            Mob cow = cow(h, p, 0, 1.5);
            hold(p, type, 9, false);
            for (int i = 1; i <= 3; i++) {
                charge(p);
                p.attack(cow);
                near(h, 1000 - cow.getHealth(), 6 * type.damage() * i, type + ", hit " + i);
            }
            cow.discard();
        }
        h.succeed();
    }

    private static void swordSweep(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob cow = cow(h, p, 0, 2), beside = cow(h, p, 1.2, 2), friend = cow(h, p, -1.2, 2), far = cow(h, p, 0, 5);
        Friends.add(p, friend.getUUID(), "friend", false);
        hold(p, WeaponType.SWORD, 9, true);
        near(h, hit(p, cow), 10, "The one aimed at");
        near(h, 1000 - beside.getHealth(), 5, "Half for the one beside it");
        h.assertTrue(friend.getHealth() == 1000 && far.getHealth() == 1000, "No friends, and nobody out of reach");
        h.succeed();
    }

    private static void swordParry(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2), 100, 100);
        ItemStack sword = hold(p, WeaponType.SWORD, 9, false);
        float plain = struck(h, p, husk);
        sword.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(SpiritWeaponHits.isParrying(p) && p.getCooldowns().isOnCooldown(sword), "Raised");
        near(h, struck(h, p, husk), plain / 2, "Half of one hit");
        h.assertTrue(!SpiritWeaponHits.isParrying(p), "And it is down");
        near(h, struck(h, p, husk), plain, "The next one in full");
        sword.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.runAfterDelay(SpiritWeaponHits.PARRY_TICKS + 1, () -> {
            near(h, struck(h, p, husk), plain, "Too late");
            h.succeed();
        });
    }

    private static float struck(GameTestHelper h, ServerPlayer p, Mob by) {
        p.setHealth(p.getMaxHealth());
        p.invulnerableTime = 0;
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().mobAttack(by), 6);
        return p.getMaxHealth() - p.getHealth();
    }

    private static void rapierArmor(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob cow = cow(h, p, 0, 2), husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2), 100, 100);
        husk.getAttribute(Attributes.ARMOR).setBaseValue(20);
        husk.setPos(cow.position());
        cow.discard();
        hold(p, WeaponType.RAPIER, 9, false);
        near(h, hit(p, husk), 4.5 * (1 - (14 - 4.5 / 2) / 25), "As against 14 armor");
        ItemStack sword = hold(p, WeaponType.SWORD, 9, false);
        husk.setHealth(100);
        near(h, hit(p, husk), 6 * (1 - (20 - 6 / 2.) / 25), "A sword meets all 20");
        h.succeed();
    }

    private static void katanaDraw(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob cow = cow(h, p, 0, 2);
        hold(p, WeaponType.KATANA, 9, true);
        near(h, hit(p, cow), 11 * 1.75, "The first cut");
        near(h, hit(p, cow), 11, "The next one");
        h.runAfterDelay(20, () -> near(h, hit(p, cow), 11, "A second later: no draw cut yet"));
        h.runAfterDelay(62, () -> {
            near(h, hit(p, cow), 11 * 1.75, "After two seconds without attacking");
            h.succeed();
        });
    }

    private static void katanaOffHand(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob cow = cow(h, p, 0, 2);
        hold(p, WeaponType.KATANA, 9, false);
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
        near(h, hit(p, cow), 6.6 * .7, "One hand for the torch: no draw cut, and weaker");
        h.succeed();
    }

    private static void scythe(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob cow = cow(h, p, 0, 2), left = cow(h, p, -2, 1), right = cow(h, p, 2, 1), behind = cow(h, p, 0, -2);
        hold(p, WeaponType.SCYTHE, 9, true);
        near(h, hit(p, cow), 12.5, "The one aimed at");
        near(h, 1000 - left.getHealth(), 12.5, "All of it, left");
        near(h, 1000 - right.getHealth(), 12.5, "And right");
        h.assertTrue(behind.getHealth() == 1000, "Nobody behind");
        near(h, spent(p), 3 * 1.6 / .9, "One swing, one cost");
        h.succeed();
    }

    private static void spearNear(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob near = cow(h, p, 0, 1.5), far = cow(h, p, 0, 4);
        hold(p, WeaponType.SPEAR, 9, true);
        h.assertTrue(hit(p, near) == 0 && spent(p) == 0, "Too close");
        near(h, hit(p, far), 10 * .85, "Far enough");
        h.succeed();
    }

    /** The charge lands by itself, without an attack: all of the spirit damage, one hit's cost. */
    private static void spearCharge(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob cow = cow(h, p, 0, 4);
        ItemStack spear = hold(p, WeaponType.SPEAR, 9, true);
        charge(p);
        spear.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.isUsingItem(), "The spear is lowered");
        cow.hurt(p.damageSources().playerAttack(p), 5);
        near(h, 1000 - cow.getHealth(), 5 + 4 * .85, "What the charge does, and the spirit");
        near(h, spent(p), 3 * 1.6 / 1.1, "One hit");
        h.succeed();
    }

    // =========================
    // For the other parts
    // =========================

    private static void strike(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob cow = cow(h, p, 0, 2), other = cow(h, p, 3, 2);
        ItemStack sword = hold(p, WeaponType.SWORD, 9, true);
        charge(p);
        h.assertTrue(SpiritWeapons.strike(p, cow, sword, 1.5f), "It lands");
        near(h, 1000 - cow.getHealth(), 15, "Half again a full hit");
        near(h, spent(p), 3, "The cost of one");
        h.assertTrue(SpiritWeapons.strike(p, cow, sword, 1) && SpiritWeapons.strike(p, other, sword, 1), "Again at once");
        near(h, 1000 - cow.getHealth(), 25, "Not swallowed");
        near(h, 1000 - other.getHealth(), 10, "And another");
        near(h, spent(p), 3, "All of one tick is one swing");
        other.setInvulnerable(true);
        h.assertTrue(!SpiritWeapons.strike(p, other, sword, 1) && !SpiritWeapons.strike(p, cow, new ItemStack(Items.STICK), 1), "Nothing done");
        SpiritWeapons.setAwake(sword, false);
        SpiritWeapons.strike(p, cow, sword, .5f);
        near(h, 1000 - cow.getHealth(), 28, "Asleep: the metal");
        h.runAfterDelay(2, () -> {
            SpiritWeapons.setAwake(sword, true);
            fill(p);
            SpiritWeapons.strike(p, cow, sword, .5f);
            near(h, spent(p), 3, "A later one is paid for");
            h.succeed();
        });
    }

    /** Abilities and harm that is only passed on are no hits of the weapon. */
    private static void echo(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        Mob cow = cow(h, p, 0, 2);
        hold(p, WeaponType.SWORD, 9, true);
        charge(p);
        PassedOn.run(() -> cow.hurt(p.damageSources().playerAttack(p), 5));
        near(h, 1000 - cow.getHealth(), 5, "An echo");
        Spells.strike(p, cow, 5);
        near(h, 1000 - cow.getHealth(), 10, "An ability");
        cow.invulnerableTime = 0;
        cow.hurt(p.damageSources().playerAttack(p), 5);
        near(h, 1000 - cow.getHealth(), 15, "Any other harm in their name");
        near(h, spent(p), 0, "All free");
        h.succeed();
    }

    private static List<String> listen(GameTestHelper h, ServerPlayer p) {
        List<String> heard = new ArrayList<>();
        SpiritHooks.Ear ear = (who, hook) -> { if (who == p) heard.add(hook); };
        SpiritHooks.EARS.add(ear);
        h.addCleanup(ok -> SpiritHooks.EARS.remove(ear));
        return heard;
    }

    private static void hooks(GameTestHelper h) {
        ServerPlayer p = player(h, 9);
        List<String> heard = listen(h, p);
        Mob cow = cow(h, p, 0, 2);
        cow(h, p, 1.2, 2);
        ItemStack sword = hold(p, WeaponType.SWORD, 9, false);
        charge(p);
        p.attack(cow);
        p.swing(InteractionHand.MAIN_HAND);                                 // its own packet, right after the attack
        p.doTick();
        h.assertTrue(heard.equals(List.of("swing", "hit")), "Asleep: one swing, one hit, no temper: " + heard);
        heard.clear();
        SpiritWeapons.setAwake(sword, true);
        charge(p);
        h.assertTrue(Collections.frequency(heard, "temper tick") == 30 && heard.size() == 30, "Awake in the hand: the temper ticks: " + heard.size());
        heard.clear();
        p.attack(cow);
        h.assertTrue(heard.equals(List.of("swing", "hit", "temper hit", "temper hit")), "The chain hears of the one aimed at, the temper of both: " + heard);
        heard.clear();
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        p.doTick();
        p.doTick();
        h.assertTrue(heard.equals(List.of("temper end")), "Put away: it ends once: " + heard);
        heard.clear();
        h.runAfterDelay(4, () -> {
            p.setItemInHand(InteractionHand.MAIN_HAND, sword);
            SpiritWeapons.setAwake(sword, false);
            charge(p);
            heard.clear();
            p.swing(InteractionHand.MAIN_HAND);
            for (int i = 0; i < 3; i++) p.doTick();
            h.assertTrue(heard.equals(List.of("swing")), "A miss is a swing, once: " + heard);
            h.succeed();
        });
    }

    private static void numbers(GameTestHelper h) {
        for (int sequence = 9; sequence >= 0; sequence--) {
            float idle = SpiritWeapons.secondsIdle(sequence);
            h.assertTrue(idle >= 90 && idle <= 115, "Sequence " + sequence + " awake without fighting: " + idle + " s");
            for (WeaponType type : WeaponType.values()) {
                float fighting = SpiritWeapons.secondsFighting(sequence, type);
                h.assertTrue(fighting >= 35 && fighting <= 43, "Sequence " + sequence + " with constant hits of a " + type + ": " + fighting + " s");
            }
        }
        h.succeed();
    }
}
