package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Friends;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.DeathWard;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Seal;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** Key 7 of the Chaos Primogenitor Pathway, Sequence 2 and 1: Reality, Life, and the world that strikes back. */
public final class PrimogenitorValleyGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, "circle_of_inevitability");

    static {
        FUNCTIONS.register("chaos_primogenitor_pillar", () -> PrimogenitorValleyGameTests::pillar);
        FUNCTIONS.register("chaos_primogenitor_giants", () -> PrimogenitorValleyGameTests::giants);
        FUNCTIONS.register("chaos_primogenitor_weapon_out", () -> PrimogenitorValleyGameTests::weaponOut);
        FUNCTIONS.register("chaos_primogenitor_weapon_kept", () -> PrimogenitorValleyGameTests::weaponKept);
        FUNCTIONS.register("chaos_primogenitor_arms", () -> PrimogenitorValleyGameTests::arms);
        FUNCTIONS.register("chaos_primogenitor_world", () -> PrimogenitorValleyGameTests::world);
        FUNCTIONS.register("chaos_primogenitor_proliferate", () -> PrimogenitorValleyGameTests::proliferate);
        FUNCTIONS.register("chaos_primogenitor_overgrown", () -> PrimogenitorValleyGameTests::overgrown);
        FUNCTIONS.register("chaos_primogenitor_revoke", () -> PrimogenitorValleyGameTests::revoke);
        FUNCTIONS.register("chaos_primogenitor_true_resurrection", () -> PrimogenitorValleyGameTests::trueResurrection);
        FUNCTIONS.register("chaos_primogenitor_another_self", () -> PrimogenitorValleyGameTests::anotherSelf);
    }

    private PrimogenitorValleyGameTests() {}

    private static ServerPlayer player(GameTestHelper h, String pathway, int sequence, double x, double z) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().instabuild = false;
        p.getAbilities().invulnerable = false;
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        Vec3 at = h.absoluteVec(new Vec3(x, 1, z));
        p.setPos(at.x, at.y, at.z);
        SoulCore.setPathway(p, pathway);
        SoulCore.setSequence(p, sequence);
        SoulCore.setSpiritualityQuietly(p, Float.MAX_VALUE);
        p.setHealth(p.getMaxHealth());
        h.addCleanup(ok -> {
            for (PrimogenitorPart part : ChaosPrimogenitor.PARTS) part.leaves(p);
            ChaosPrimogenitor.clearState(p);
            SoulCore.setPathway(p, "none");
            p.discard();
        });
        return p;
    }

    private static ServerPlayer caster(GameTestHelper h, int sequence) { return player(h, ChaosPrimogenitor.PATHWAY, sequence, 1.5, 0.5); }

    private static <T extends Mob> T mob(GameTestHelper h, EntityType<T> type, double x, double z) {
        T mob = h.spawnWithNoFreeWill(type, new Vec3(x, 1, z));
        BeyonderMobs.roll(mob);
        BeyonderMobs.clear(mob);
        mob.setHealth(mob.getMaxHealth());
        return mob;
    }

    private static Mob strong(GameTestHelper h, float health, double x, double z) {
        Mob mob = mob(h, EntityTypes.HUSK, x, z);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        mob.setHealth(health);
        return mob;
    }

    private static boolean near(double a, double b, double by) { return Math.abs(a - b) <= by; }

    /** Near it nobody hides or teleports, an enemy's too, and nobody seals, exiles or moves a friend. Then it crumbles. */
    private static void pillar(GameTestHelper h) {
        ServerPlayer p = caster(h, 2), friend = player(h, "Sun", 5, 0.5, 0.5);
        ServerLevel sl = h.getLevel();
        Friends.add(p, friend.getUUID(), "friend", true);
        Mob husk = strong(h, 140, 1.5, 2.5);
        Concealment.hide(husk, 2000);
        PrimogenitorReality.dropPillar(p, h.absoluteVec(new Vec3(1.5, 1, 1.5)), sl);
        h.runAfterDelay(PrimogenitorReality.PILLAR_FALLS + 8, () -> {
            h.assertTrue(PrimogenitorReality.pillarStands(p), "It stands");
            h.assertFalse(Concealment.isHidden(husk), "Nobody hides from it");
            h.assertFalse(Teleport.canGo(husk) || Teleport.canGo(p), "Nobody goes anywhere but on foot");
            h.assertTrue(Spells.cannotBeMoved(friend) && Spells.cannotBeMoved(p) && !Spells.cannotBeMoved(husk), "Friends stand fast, enemies do not");
            Seal.apply(friend, 200);
            Exile.banish(p, 200);
            h.runAfterDelay(8, () -> {
                h.assertFalse(Seal.isSealed(friend) || Exile.isExiled(p), "No seal and no exile holds them");
                for (PrimogenitorPart part : ChaosPrimogenitor.PARTS) part.leaves(p);
                h.assertFalse(PrimogenitorReality.pillarStands(p) || PrimogenitorReality.isHeldByReality(friend), "Gone with whoever called it");
                h.succeed();
            });
        });
    }

    /** What it is made of decides what it is. Its blow is its owner's, three stand at once, and it is no child. */
    private static void giants(GameTestHelper h) {
        ServerPlayer p = caster(h, 2);
        ServerLevel sl = h.getLevel();
        h.assertTrue(PrimogenitorReality.matterOf(Blocks.OAK_LOG.defaultBlockState()).id().equals("wood")
                && PrimogenitorReality.matterOf(Blocks.IRON_BLOCK.defaultBlockState()).id().equals("metal")
                && PrimogenitorReality.matterOf(Blocks.PACKED_ICE.defaultBlockState()).id().equals("ice")
                && PrimogenitorReality.matterOf(Blocks.GRASS_BLOCK.defaultBlockState()).id().equals("earth")
                && PrimogenitorReality.matterOf(Blocks.DEEPSLATE.defaultBlockState()).id().equals("stone"), "Wood, metal, ice, earth, stone");
        h.setBlock(1, 0, 1, Blocks.STONE);
        Vec3 up = h.absoluteVec(new Vec3(1.5, 12, 1.5));                                  // room above the walls
        Mob giant = PrimogenitorReality.wakeGiant(p, h.absolutePos(new net.minecraft.core.BlockPos(1, 0, 1)), up, sl);
        h.assertTrue(giant != null && near(giant.getMaxHealth(), 120, 0.5), "A giant of stone: " + giant);
        giant.setNoAi(true);
        giant.setNoGravity(true);
        h.assertTrue(Marionette.isMarionetteOf(giant, p) && !PrimogenitorChildren.isChild(giant) && !PrimogenitorLife.hasLife(giant), "It serves, and is not alive");
        Mob cow = strong(h, 140, 1.5, 2);
        giant.doHurtTarget(sl, cow);
        h.assertTrue(cow.getHealth() == 140, "The golem under it strikes nobody");
        h.runAfterDelay(3, () -> {
            h.assertTrue(cow.getHealth() < 140, "The giant does: " + cow.getHealth());
            for (int i = 0; i < 3; i++) PrimogenitorReality.wakeGiant(p, h.absolutePos(new net.minecraft.core.BlockPos(1, 0, 1)), up.add(0, 8 * (i + 1), 0), sl);
            h.assertTrue(PrimogenitorReality.giants(p).size() == PrimogenitorReality.GIANTS && !giant.isAlive(), "Three at once: " + PrimogenitorReality.giants(p).size());
            h.succeed();
        });
    }

    /** It leaves the hand, fights its owner with its own damage, and falls with their other things when they die. */
    private static void weaponOut(GameTestHelper h) {
        ServerPlayer p = caster(h, 2);
        ServerLevel sl = h.getLevel();
        Mob husk = strong(h, 100, 1.5, 2);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Mine"));
        husk.setItemInHand(InteractionHand.MAIN_HAND, sword.copy());
        h.assertTrue(PrimogenitorReality.wake(PrimogenitorReality.at(p, husk, sl)).isEmpty() && husk.getMainHandItem().isEmpty(), "It leaves the hand");
        h.assertTrue(PrimogenitorArms.isOut(husk) && !PrimogenitorArms.isArmed(husk), "Written down on its owner");
        h.runAfterDelay(25, () -> {
            h.assertTrue(husk.getHealth() < 100, "It fights its owner: " + husk.getHealth());
            husk.setDropChance(EquipmentSlot.MAINHAND, 2);
            Spells.strikeThrough(p, husk, Spells.lethal(husk));
            h.runAfterDelay(1, () -> {
                List<ItemEntity> swords = sl.getEntitiesOfClass(ItemEntity.class, new AABB(husk.blockPosition()).inflate(4), item -> ItemStack.isSameItemSameComponents(item.getItem(), sword));
                h.assertTrue(swords.size() == 1, "One sword falls, not none and not two: " + swords.size());
                h.succeed();
            });
        });
    }

    /** Whoever logs out has it in their hand again, a full hand puts it among their things, and a mob that is loaded again has its own. */
    private static void weaponKept(GameTestHelper h) {
        ServerPlayer p = caster(h, 2), other = player(h, "Sun", 5, 1.5, 2);
        ServerLevel sl = h.getLevel();
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        other.setItemInHand(InteractionHand.MAIN_HAND, sword.copy());
        h.assertTrue(PrimogenitorArms.armsItself(p, other, sl) && other.getMainHandItem().isEmpty(), "Out of the hand");
        for (PrimogenitorPart part : ChaosPrimogenitor.PARTS) part.leaves(other);
        h.assertTrue(ItemStack.matches(other.getMainHandItem(), sword) && !PrimogenitorArms.isOut(other), "Back before they are gone");
        PrimogenitorArms.armsItself(p, other, sl);
        other.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
        PrimogenitorArms.comesBack(other);
        h.assertTrue(other.getInventory().countItem(Items.IRON_SWORD) == 1 && other.getMainHandItem().is(Items.BREAD), "Among their things");

        Mob husk = strong(h, 100, 0.5, 2);
        husk.setItemInHand(InteractionHand.MAIN_HAND, sword.copy());
        PrimogenitorArms.armsItself(p, husk, sl);
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, sl.registryAccess());
        husk.saveWithoutId(out);
        husk.setRemoved(net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_TO_CHUNK);
        Mob again = EntityTypes.HUSK.create(sl, EntitySpawnReason.LOAD);
        again.load(TagValueInput.create(ProblemReporter.DISCARDING, sl.registryAccess(), out.buildResult()));
        again.setUUID(java.util.UUID.randomUUID());
        sl.addFreshEntity(again);
        h.assertTrue(ItemStack.matches(again.getMainHandItem(), sword) && !PrimogenitorArms.isOut(again), "It has it when it is loaded again");
        again.discard();
        h.succeed();
    }

    /** Armour closes, 3 for each piece. A friend's weapon strikes by itself at who is hostile. */
    private static void arms(GameTestHelper h) {
        ServerPlayer p = caster(h, 2);
        ServerLevel sl = h.getLevel();
        Mob husk = strong(h, 140, 1.5, 2);
        h.assertFalse(PrimogenitorArms.armourCloses(p, husk, sl), "It wears nothing");
        husk.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
        husk.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        h.assertTrue(PrimogenitorArms.pieces(husk) == 2 && PrimogenitorReality.wake(PrimogenitorReality.at(p, husk, sl)).isEmpty(), "Two pieces");
        float once = 140 - husk.getHealth();
        h.assertTrue(once > 3 && once <= 6.05f, "At most 6: " + once);
        husk.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        husk.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        h.assertFalse(PrimogenitorArms.weaponLearns(p, sl), "An empty hand learns nothing");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        h.runAfterDelay(2, () -> {
            float before = husk.getHealth();
            h.assertTrue(PrimogenitorArms.weaponLearns(p, sl) && PrimogenitorArms.hasLearnt(p), "It learns");
            h.runAfterDelay(25, () -> {
                h.assertTrue(husk.getHealth() < before, "It strikes by itself: " + husk.getHealth());
                h.succeed();
            });
        });
    }

    /** One law for whoever strikes them, once in 4 seconds, two at Sequence 0. None for a friend. */
    private static void world(GameTestHelper h) {
        ServerPlayer p = caster(h, 2);
        ServerLevel sl = h.getLevel();
        Mob husk = strong(h, 140, 1.5, 2);
        h.assertTrue(PrimogenitorWorld.LAWS.size() == 6, "Six laws");
        h.assertTrue(PrimogenitorWorld.strikesBack(p, husk, sl).size() == 1, "One at Sequence 2");
        SoulCore.setSequence(p, 0);
        List<String> two = PrimogenitorWorld.strikesBack(p, husk, sl);
        h.assertTrue(two.size() == 2 && !two.get(0).equals(two.get(1)), "Two different ones at 0: " + two);
        for (PrimogenitorWorld.Law law : PrimogenitorWorld.LAWS) {
            if (!law.id().equals("stone")) continue;
            float before = husk.getHealth();
            husk.invulnerableTime = 0;
            law.strike().at(p, husk, sl);
            h.assertTrue(husk.getHealth() < before, "A spike hurts");
        }
        h.succeed();
    }

    /** A child is there twice without a second place, drops nothing, and has no twin of its own. The seed leaps. */
    private static void proliferate(GameTestHelper h) {
        ServerPlayer p = caster(h, 1);
        ServerLevel sl = h.getLevel();
        h.assertFalse(PrimogenitorValley.divide(p, sl), "There is nothing yet");
        Mob wolf = mob(h, EntityTypes.WOLF, 0.5, 1.5);
        h.assertTrue(PrimogenitorChildren.adopt(p, wolf, sl), "A child");
        int taken = PrimogenitorChildren.taken(p);
        Mob first = strong(h, 100, 1.5, 2.5), second = strong(h, 100, 2.5, 2.5);
        h.assertTrue(PrimogenitorSeeds.plant(p, first) != null, "A seed");
        h.assertTrue(PrimogenitorValley.divide(p, sl), "Everything twice");
        List<Mob> wolves = Marionette.of(p).stream().filter(one -> one instanceof Wolf).toList();
        h.assertTrue(wolves.size() == 2 && PrimogenitorChildren.taken(p) == taken && PrimogenitorChildren.of(p).size() == 1, "Two wolves, one place: " + wolves.size());
        h.assertTrue(PrimogenitorSeeds.hasSeed(first, p) && PrimogenitorSeeds.hasSeed(second, p), "Two seeds");
        for (Implanted seed : List.copyOf(PrimogenitorSeeds.of(p))) seed.remove();
        h.assertFalse(PrimogenitorValley.divide(p, sl), "Not four");
        Mob twin = wolves.stream().filter(one -> one != wolf).findFirst().orElseThrow();
        h.assertTrue(PrimogenitorTwins.isTwin(twin) && !PrimogenitorLife.hasLife(twin) && near(twin.getMaxHealth(), wolf.getMaxHealth(), 0.6), "As strong, and no life to take");
        h.succeed();
    }

    /** 3% a second for 10 seconds, slower and slower, and a child splits off. */
    private static void overgrown(GameTestHelper h) {
        ServerPlayer p = caster(h, 1);
        ServerLevel sl = h.getLevel();
        Mob husk = strong(h, 100, 1.5, 2);
        double speed = husk.getAttributeValue(Attributes.MOVEMENT_SPEED);
        PrimogenitorValley.overgrow(p, husk, sl);
        h.runAfterDelay(100, () -> h.assertTrue(husk.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed * 0.75, "Slower and slower"));
        h.runAfterDelay(PrimogenitorValley.GROWS + 5, () -> {
            h.assertTrue(near(husk.getHealth(), 70, 3), "Ten times 3%: " + husk.getHealth());
            h.assertTrue(near(husk.getAttributeValue(Attributes.MOVEMENT_SPEED), speed, 0.001), "As quick as before");
            h.assertTrue(PrimogenitorChildren.of(p).size() == 1, "A child split off");
            h.succeed();
        });
    }

    /** The ordinary die whatever ward they wear. A boss loses a tenth, a great player 40%, a lesser one all. */
    private static void revoke(GameTestHelper h) {
        ServerPlayer p = caster(h, 1);
        ServerLevel sl = h.getLevel();
        Mob husk = strong(h, 100, 1.5, 2);
        DeathWard.arm(husk, 2000, 1, null);
        h.assertTrue(PrimogenitorValley.revoke(p, husk, sl) == PrimogenitorValley.Revoked.DEAD && !husk.isAlive(), "No ward has a say in it");
        Mob boss = strong(h, 400, 1.5, 2);
        h.assertTrue(PrimogenitorValley.revoke(p, boss, sl) == PrimogenitorValley.Revoked.PARTLY && near(boss.getHealth(), 360, 1), "A tenth of a boss: " + boss.getHealth());
        boss.setHealth(5);
        PrimogenitorValley.revoke(p, boss, sl);
        h.assertTrue(boss.isAlive() && boss.getHealth() >= 0.9f, "It is left its last breath: " + boss.getHealth());
        ServerPlayer lesser = player(h, "Sun", 5, 0.5, 2), great = player(h, "Sun", 4, 2.5, 2), equal = player(h, "Sun", 1, 2.5, 1);
        h.assertTrue(PrimogenitorValley.dies(p, lesser) && !PrimogenitorValley.dies(p, great) && !PrimogenitorValley.dies(p, equal), "9 to 5, and nobody above");
        Mob weaker = mob(h, EntityTypes.HUSK, 0.5, 1), same = mob(h, EntityTypes.HUSK, 0.5, 1);
        BeyonderMobs.make(weaker, "Sun", 2);
        BeyonderMobs.make(same, "Sun", 1);
        h.assertTrue(PrimogenitorValley.dies(p, weaker) && !PrimogenitorValley.dies(p, same), "A weaker Beyonder, however strong it is, and no equal");
        h.succeed();
    }

    /** The pet is the same one, with its name and its owner, and only once. Blood does not pay for it. */
    private static void trueResurrection(GameTestHelper h) {
        ServerPlayer p = caster(h, 1);
        ServerLevel sl = h.getLevel();
        Wolf wolf = mob(h, EntityTypes.WOLF, 1.5, 2);
        wolf.tame(p);
        wolf.setCustomName(Component.literal("Rex"));
        java.util.UUID id = wolf.getUUID();
        Vec3 at = wolf.position();
        h.assertTrue(PrimogenitorValley.rise(p, at, sl) == null, "It is alive");
        wolf.hurtServer(sl, wolf.damageSources().genericKill(), 1000);
        h.assertFalse(wolf.isAlive(), "Dead");
        PrimogenitorLife.pay(p, PrimogenitorLife.amount(p));
        h.assertTrue(PrimogenitorValley.trueResurrection(p, sl) == AbilityWheel.Result.REFUSED, "Not without 150 Life");
        LivingEntity back = PrimogenitorValley.rise(p, at, sl);
        h.assertTrue(back instanceof Wolf risen && risen.isTame() && risen.isOwnedBy(p) && risen.getName().getString().equals("Rex"), "Rex, and theirs: " + back);
        h.assertTrue(back.isAlive() && back.getHealth() == back.getMaxHealth() && back.getUUID().equals(id), "Whole, and the same one");
        h.assertTrue(PrimogenitorValley.rise(p, at, sl) == null, "Only once");
        back.discard();
        h.assertTrue(risenBeyonder(h, p, true), "Its characteristic lay there, and is in it again");
        h.assertFalse(risenBeyonder(h, p, false), "Somebody took it: there are never two");
        h.succeed();
    }

    /** A pet of a Pathway dies and is raised, with what fell from it still there or not. Is it a Beyonder again (and nothing lies there any more)? */
    private static boolean risenBeyonder(GameTestHelper h, ServerPlayer p, boolean lies) {
        ServerLevel sl = h.getLevel();
        Wolf wolf = mob(h, EntityTypes.WOLF, 1.5, 2);
        wolf.tame(p);
        BeyonderMobs.make(wolf, "Sun", 5);
        Vec3 at = wolf.position();
        wolf.hurtServer(sl, wolf.damageSources().genericKill(), 1000);
        List<ItemEntity> fell = sl.getEntitiesOfClass(ItemEntity.class, new AABB(at, at).inflate(4), one -> one.isAlive() && one.getItem().has(ModDataComponents.CHARACTERISTIC.get()));
        h.assertTrue(fell.size() == 1, "One characteristic falls: " + fell);
        if (!lies) fell.getFirst().discard();
        LivingEntity back = PrimogenitorValley.rise(p, at, sl);
        h.assertTrue(back != null && !fell.getFirst().isAlive(), "It is back, and nothing lies there");
        boolean beyonder = BeyonderMobs.isBeyonder(back);
        back.discard();
        return beyonder;
    }

    /** An ordinary creature is a child for good. A Beyonder fights for them for a while and lives. A player cannot strike them. */
    private static void anotherSelf(GameTestHelper h) {
        ServerPlayer p = caster(h, 1), other = player(h, "Sun", 5, 0.5, 2);
        ServerLevel sl = h.getLevel();
        Mob husk = strong(h, 200, 1.5, 2);
        h.assertTrue(PrimogenitorValley.wakeAnother(p, husk, sl).isEmpty() && PrimogenitorChildren.isChildOf(husk, p) && PrimogenitorChildren.taken(p) == 1, "A child that takes a place");
        Mob beyonder = mob(h, EntityTypes.HUSK, 2.5, 2);
        BeyonderMobs.make(beyonder, "Sun", 5);
        h.assertTrue(PrimogenitorValley.wakeAnother(p, beyonder, sl).isEmpty() && Marionette.isMarionetteOf(beyonder, p) && !PrimogenitorChildren.isChild(beyonder), "It fights for them for a while");
        h.assertTrue(PrimogenitorValley.wakeAnother(p, other, sl).isEmpty(), "And a player");
        float health = p.getHealth();
        p.invulnerableTime = 0;
        p.hurtServer(sl, other.damageSources().playerAttack(other), 5);
        h.assertTrue(p.getHealth() == health, "They cannot raise a hand against her");
        h.runAfterDelay(PrimogenitorValley.SELF_PLAYER + 5, () -> {
            h.assertFalse(PrimogenitorValley.isAnother(other), "5 seconds for a player");
            for (PrimogenitorPart part : ChaosPrimogenitor.PARTS) part.leaves(p);
            h.assertTrue(beyonder.isAlive() && !Marionette.isMarionette(beyonder), "It is itself again, and alive");
            h.succeed();
        });
    }
}
