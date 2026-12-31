package net.lukario.circleofinevitability.item.accessory;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.Headshot;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.item.ModDataComponents;
import net.lukario.circleofinevitability.item.ModItems;
import net.lukario.circleofinevitability.item.backpack.BackpackItem;
import net.lukario.circleofinevitability.item.backpack.BackpackMenu;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.combat.Devoured;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist.ChaosMistPathwayBullets;
import net.lukario.circleofinevitability.item.revolver.ReloadOrder;
import net.lukario.circleofinevitability.item.revolver.RevolverItem;
import net.lukario.circleofinevitability.item.revolver.RevolverRound;
import net.lukario.circleofinevitability.item.revolver.SpecialBullet;
import net.lukario.circleofinevitability.status.Decay;
import net.lukario.circleofinevitability.status.Enfeebled;
import net.lukario.circleofinevitability.status.Implanted;
import net.lukario.circleofinevitability.status.Vulnerable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.core.BlockPos;
import net.minecraftforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Consumer;

/** Real-server checks for the accessory slots, the backpacks and the revolvers. Run: ./gradlew runGameTestServer -PonlyTests=gear_* */
public final class GearGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS =
            DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);
    static {
        FUNCTIONS.register("gear_slot", () -> GearGameTests::slot);
        FUNCTIONS.register("gear_death", () -> GearGameTests::death);
        FUNCTIONS.register("gear_backpack", () -> GearGameTests::backpack);
        FUNCTIONS.register("gear_upgrade", () -> GearGameTests::upgrade);
        FUNCTIONS.register("gear_revolver", () -> GearGameTests::revolver);
        FUNCTIONS.register("gear_special", () -> GearGameTests::special);
        FUNCTIONS.register("gear_bullets", () -> GearGameTests::bullets);
        FUNCTIONS.register("gear_bullet_child", () -> GearGameTests::bulletChild);
        FUNCTIONS.register("gear_headshot", () -> GearGameTests::headshot);
        FUNCTIONS.register("gear_cylinder", () -> GearGameTests::cylinder);
        FUNCTIONS.register("gear_order", () -> GearGameTests::order);
        FUNCTIONS.register("gear_belt", () -> GearGameTests::belt);
        FUNCTIONS.register("gear_reload", () -> GearGameTests::reload);
    }

    private GearGameTests() {}

    private static ItemStack pack(int tier, ItemStack... inside) {
        ItemStack pack = new ItemStack(BackpackItem.ITEMS.get(tier - 1).get());
        pack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(inside)));
        return pack;
    }

    private static int inside(ItemStack pack, net.minecraft.world.item.Item item) {
        return pack.get(DataComponents.CONTAINER).nonEmptyItemCopyStream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** The slot is in the inventory menu, takes only backpacks, shift clicks both ways, and is saved. */
    private static void slot(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "gear-slot");
        var menu = p.inventoryMenu;
        h.assertTrue(menu.slots.get(Accessories.FIRST_MENU_SLOT) instanceof AccessorySlot, "The first accessory slot is slot 46");
        h.assertFalse(menu.getSlot(46).mayPlace(new ItemStack(Items.STONE)), "No stone on the back");
        p.getInventory().setItem(9, pack(1, new ItemStack(Items.DIRT, 5)));
        menu.clicked(9, 0, ContainerInput.QUICK_MOVE, p);
        h.assertTrue(Accessories.worn(p, Accessories.BACK).getItem() instanceof BackpackItem && p.getInventory().getItem(9).isEmpty(), "Shift click wears it");
        p.getInventory().setItem(10, pack(2));
        menu.clicked(10, 0, ContainerInput.QUICK_MOVE, p);
        h.assertTrue(((BackpackItem) Accessories.worn(p, Accessories.BACK).getItem()).tier == 1, "A second one does not replace it");

        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, p.registryAccess());
        p.saveWithoutId(out);
        ServerPlayer q = TestKit.player(h, "gear-slot-2");
        Accessories.of(q).load(TagValueInput.create(ProblemReporter.DISCARDING, p.registryAccess(), out.buildResult()).childOrEmpty("circle_of_inevitability:accessories"));
        h.assertTrue(inside(Accessories.worn(q, Accessories.BACK), Items.DIRT) == 5, "Saved with the player, and what is inside too");

        Accessories.of(p).hide(true, true);
        AccessoryEvents.tick(p);
        out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, p.registryAccess());
        p.saveWithoutId(out);
        Accessories.of(q).load(TagValueInput.create(ProblemReporter.DISCARDING, p.registryAccess(), out.buildResult()).childOrEmpty("circle_of_inevitability:accessories"));
        h.assertTrue(Accessories.of(q).isHidden(true) && !Accessories.of(q).isHidden(false), "Those of others hidden, not their own, and saved");
        Accessories.of(q).hide(true, false);
        h.assertTrue(Accessories.of(q).hidden() == 0, "Shown again");

        menu.clicked(46, 0, ContainerInput.QUICK_MOVE, p);
        h.assertTrue(Accessories.worn(p, Accessories.BACK).isEmpty(), "Shift click takes it off");
        h.succeed();
    }

    private static void death(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "gear-death");
        Accessories.wear(p, Accessories.BACK, pack(1, new ItemStack(Items.DIRT, 5)));
        p.hurtServer(h.getLevel(), h.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
        h.assertTrue(Accessories.worn(p, Accessories.BACK).isEmpty(), "Dead: nothing worn");
        List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(4), e -> e.getItem().getItem() instanceof BackpackItem);
        h.assertTrue(drops.size() == 1 && inside(drops.get(0).getItem(), Items.DIRT) == 5, "It dropped once, still full");
        drops.forEach(ItemEntity::discard);
        h.succeed();
    }

    /** Changes are written at once; no backpack inside; it shuts when it is taken away. */
    private static void backpack(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "gear-pack");
        ItemStack pack = pack(2);
        Accessories.wear(p, Accessories.BACK, pack);
        p.getInventory().setItem(9, new ItemStack(Items.DIRT, 64));
        p.getInventory().setItem(10, pack(1));
        ((Accessory) pack.getItem()).use(p, pack);
        h.assertTrue(p.containerMenu instanceof BackpackMenu menu && menu.rows() == 4, "It opens with 4 rows");
        BackpackMenu menu = (BackpackMenu) p.containerMenu;
        menu.clicked(36, 0, ContainerInput.QUICK_MOVE, p);
        h.assertTrue(inside(pack, Items.DIRT) == 64 && p.getInventory().getItem(9).isEmpty(), "Shift click puts it in");
        menu.clicked(37, 0, ContainerInput.QUICK_MOVE, p);
        h.assertFalse(p.getInventory().getItem(10).isEmpty(), "No backpack in a backpack");
        h.assertTrue(BackpackItem.takeOneFromWorn(p, s -> s.is(Items.DIRT)).getCount() == 1 && inside(pack, Items.DIRT) == 63
                && menu.getSlot(0).getItem().getCount() == 63, "Taking one while it is open changes the open one too");
        Accessories.wear(p, Accessories.BACK, ItemStack.EMPTY);
        h.assertFalse(menu.stillValid(p), "Gone from the back: it shuts");
        p.closeContainer();

        ItemStack held = pack(1, new ItemStack(Items.DIRT, 3));
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        held.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.containerMenu instanceof BackpackMenu, "Opens in the hand");
        p.containerMenu.clicked(18 + 27, 0, ContainerInput.PICKUP, p);
        h.assertTrue(p.getMainHandItem() == held && p.containerMenu.getCarried().isEmpty(), "The open one cannot be picked up");
        p.containerMenu.clicked(0, p.getInventory().getSelectedSlot(), ContainerInput.SWAP, p);
        h.assertTrue(p.getMainHandItem() == held && inside(held, Items.DIRT) == 3, "Nor swapped into itself");
        p.closeContainer();

        Accessories.wear(p, Accessories.BACK, pack(2));
        p.setShiftKeyDown(true);
        held.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(((BackpackItem) p.getMainHandItem().getItem()).tier == 2 && inside(Accessories.worn(p, Accessories.BACK), Items.DIRT) == 3,
                "Sneak + right click changes places with the worn one");
        h.succeed();
    }

    /** A better backpack keeps what was in it, a better revolver its rounds. */
    private static void upgrade(GameTestHelper h) {
        ItemStack[] templates = {ItemStack.EMPTY, new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)};
        ItemStack[] additions = {new ItemStack(Items.DIAMOND), new ItemStack(Items.NETHERITE_INGOT)};
        ItemStack pack = pack(1, new ItemStack(Items.DIRT, 7));
        for (int i = 0; i < 2; i++) {
            var input = new SmithingRecipeInput(templates[i], pack, additions[i]);
            var recipe = h.getLevel().getServer().getRecipeManager().getRecipeFor(RecipeType.SMITHING, input, h.getLevel());
            h.assertTrue(recipe.isPresent(), "There is a recipe for tier " + (i + 2));
            pack = recipe.get().value().assemble(input);
            h.assertTrue(((BackpackItem) pack.getItem()).tier == i + 2 && inside(pack, Items.DIRT) == 7, "Tier " + (i + 2) + " keeps what is inside");
        }
        h.succeed();
    }

    private static void revolver(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h).name("gear-gun").at(new net.minecraft.world.phys.Vec3(1.5, 1, 0.2)).spawn();
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2), 40, 20);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, husk.getBoundingBox().getCenter());
        for (int tier = 1; tier <= RevolverItem.TIERS.size(); tier++) {
            RevolverItem item = (RevolverItem) RevolverItem.ITEMS.get(tier - 1).get();
            ItemStack gun = new ItemStack(item);
            gun.set(net.lukario.circleofinevitability.item.ModDataComponents.REVOLVER_ROUNDS.get(), 2);
            p.setItemInHand(InteractionHand.MAIN_HAND, gun);
            husk.setHealth(40);
            item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            h.assertTrue(husk.getHealth() < 40, "Tier " + tier + " hits what it aims at");
            h.assertTrue(RevolverItem.rounds(gun) == 1 && p.getCooldowns().isOnCooldown(gun), "One round less, and a pause");
            float once = husk.getHealth();
            item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            h.assertTrue(husk.getHealth() < once, "The next bullet counts too");
            item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            h.assertTrue(RevolverItem.rounds(gun) == 0 && !RevolverItem.reloading(gun), "Empty and no bullets: nothing");
        }
        h.succeed();
    }

    private static void headshot(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h).name("gear-headshot").at(new net.minecraft.world.phys.Vec3(1.5, 1, 0.2)).spawn();
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2), 100, 20);
        husk.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
        ItemStack gun = new ItemStack(RevolverItem.ITEMS.get(0).get());
        gun.set(net.lukario.circleofinevitability.item.ModDataComponents.REVOLVER_ROUNDS.get(), 2);
        p.setItemInHand(InteractionHand.MAIN_HAND, gun);
        float[] took = new float[2];
        for (int i = 0; i < 2; i++) {
            husk.setHealth(100);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, i == 0 ? husk.getBoundingBox().getCenter() : husk.getEyePosition());
            gun.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            took[i] = 100 - husk.getHealth();
        }
        var eyes = p.getEyePosition();
        var head = husk.getEyePosition();
        var middle = husk.getBoundingBox().getCenter();
        h.assertTrue(Headshot.isHead(husk, eyes, head.subtract(eyes)) && !Headshot.isHead(husk, eyes, middle.subtract(eyes))
                && !Headshot.isHead(husk, eyes, eyes.subtract(head)), "By line: the head, not the body, not a miss");
        h.assertTrue(Headshot.damage(p, husk, head, 10, 2) == 20 && Headshot.damage(p, husk, middle, 10, 2) == 10, "The one-line form");
        h.assertTrue(took[0] > 0 && Math.abs(took[1] / took[0] - RevolverItem.HEADSHOT) < 0.01, "The head takes 1.5 times the body: " + took[0] + " / " + took[1]);
        h.succeed();
    }

    /** The special bullets: chosen by the off hand, fired in the order they were loaded, each with its own effect. */
    private static void special(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h).name("gear-special").at(new net.minecraft.world.phys.Vec3(1.5, 1, 0.2)).spawn();
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2), 200, 20);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, husk.getBoundingBox().getCenter());
        RevolverItem item = (RevolverItem) RevolverItem.ITEMS.get(0).get();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.LIFE_DRINKING_BULLET.get(), 1));
        p.getInventory().setItem(9, new ItemStack(ModItems.REVOLVER_BULLET.get(), 1));
        p.getInventory().setItem(10, new ItemStack(ModItems.IMPLOSION_BULLET.get(), 1));
        h.assertTrue(p.getOffhandItem().getItem().use(h.getLevel(), p, InteractionHand.OFF_HAND) == net.minecraft.world.InteractionResult.PASS,
                "Beside a revolver a special bullet is not thrown");
        item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.onEachTick(p::doTick);
        h.runAfterDelay(RevolverItem.RELOAD_OPEN_TICKS + 3 * item.stats().roundTicks() + 10, () -> {
            ItemStack gun = p.getMainHandItem();
            h.assertTrue(RevolverItem.loaded(gun).equals(List.of(ModItems.LIFE_DRINKING_BULLET.get(), ModItems.REVOLVER_BULLET.get(), ModItems.IMPLOSION_BULLET.get())),
                    "Off hand first, then the inventory: " + RevolverItem.loaded(gun));
            float[] took = new float[2];
            p.setHealth(5);
            for (int i = 0; i < 2; i++) {
                husk.setHealth(200);
                item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
                took[i] = 200 - husk.getHealth();
            }
            h.assertTrue(took[0] > took[1] + 30 && p.getHealth() > 5, "Life-Drinking takes a fifth more and heals: " + took[0] + " / " + took[1]);
            husk.setHealth(200);
            item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            float shot = husk.getHealth();
            h.runAfterDelay(20, () -> {
                h.assertTrue(husk.getHealth() < shot - 5, "Implosion bursts a moment later");
                h.succeed();
            });
        });
    }

    private static void hits(net.minecraft.world.item.Item bullet, ServerPlayer by, Mob target) {
        ((RevolverRound) bullet).landed(by, (net.minecraft.server.level.ServerLevel) by.level(), target.getBoundingBox().getCenter(), target);
    }

    /** What each of the Broker's other bullets does, that every one is ammo, and one thrown by hand. */
    private static void bullets(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h).name("gear-bullets").at(new net.minecraft.world.phys.Vec3(1.5, 1, 0.2)).spawn();
        for (var entry : ModItems.ITEMS.getEntries()) if (entry.get() instanceof SpecialBullet)
            h.assertTrue(RevolverItem.isAmmo(new ItemStack(entry.get())), entry.getId() + " fits a revolver");

        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 2), 200, 20);
        hits(ModItems.WEAKENING_BULLET.get(), p, husk);
        h.assertTrue(TestKit.near(Enfeebled.cut(husk), 0.4, .001) && TestKit.near(Vulnerable.extra(husk), 0.2, .001), "Weaker, and easier to hurt");
        ItemStack plate = new ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE);
        husk.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, plate);
        hits(ModItems.PUTRID_BULLET.get(), p, husk);
        h.assertTrue(husk.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getDamageValue() >= 19 && Decay.isDecaying(husk)
                && TestKit.near(husk.getMaxHealth(), 160, 1), "Eaten armour, less health: " + husk.getMaxHealth());

        int before = Devoured.leftTo(husk).size();
        hits(ModItems.DEPRIVATION_BULLET.get(), p, husk);
        h.assertTrue(before == 0 && Devoured.leftTo(husk).isEmpty(), "A husk has nothing to lose");
        BeyonderMobs.make(husk, "Sun", 5);
        before = Devoured.leftTo(husk).size();
        hits(ModItems.DEPRIVATION_BULLET.get(), p, husk);
        h.assertTrue(before > 1 && Devoured.leftTo(husk).size() == before - 1, "One power gone out of " + before + ": " + Devoured.leftTo(husk).size());

        ItemStack two = new ItemStack(ModItems.POISON_BULLET.get(), 2);
        husk.discard();
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(1, 1, 3), 100, 100);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, cow.getBoundingBox().getCenter());
        p.setItemInHand(InteractionHand.MAIN_HAND, two);
        two.getItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.runAfterDelay(5, () -> {
            var poison = cow.getEffect(net.minecraft.world.effect.MobEffects.POISON);
            h.assertTrue(poison != null && poison.getAmplifier() == 2 && p.getMainHandItem().getCount() == 1, "Thrown by hand it poisons too, and is used up");
            h.succeed();
        });
    }

    /** The Impregnating Bullet: an animal has young; a monster is weakened, torn, and what it bears is the shooter's. Not the dead. */
    private static void bulletChild(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h).name("gear-child").at(new net.minecraft.world.phys.Vec3(1.5, 1, 0.2)).spawn();
        Mob cow = TestKit.dummy(h, EntityTypes.COW, new BlockPos(0, 1, 2), 100, 100);
        Mob pillager = TestKit.dummy(h, EntityTypes.PILLAGER, new BlockPos(2, 1, 2), 100, 100);
        Mob husk = TestKit.dummy(h, EntityTypes.HUSK, new BlockPos(1, 1, 3), 100, 100);
        for (Mob one : List.of(cow, pillager, husk)) hits(ModItems.IMPREGNATING_BULLET.get(), p, one);
        h.assertTrue(Implanted.in(husk).isEmpty() && Implanted.in(cow).size() == 1, "Only in the living");
        h.runAfterDelay(100, () -> h.assertTrue(Enfeebled.cut(pillager) >= 0.2f && ChaosMistPathwayBullets.children(p).isEmpty(), "It takes its strength: " + Enfeebled.cut(pillager)));
        h.runAfterDelay(175, () -> {
            long calves = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.animal.cow.Cow.class, cow.getBoundingBox().inflate(3)).stream().filter(c -> c.isBaby()).count();
            h.assertTrue(calves == 1 && cow.getHealth() == 100, "One calf, and the cow is well: " + calves);
            h.assertTrue(ChaosMistPathwayBullets.children(p).size() == 1 && pillager.getHealth() < 95 && Enfeebled.cut(pillager) == 0, "A pillager's child, on the shooter's side: "
                    + ChaosMistPathwayBullets.children(p).size() + ", " + pillager.getHealth());
            h.succeed();
        });
    }

    /** The cylinder, loaded by hand: any order, gaps skipped, the gun locked in its place, and a bullet from the cursor behind the rest. */
    private static void cylinder(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "gear-cylinder");
        var plain = ModItems.REVOLVER_BULLET.get();
        var drink = ModItems.LIFE_DRINKING_BULLET.get();
        var burst = ModItems.IMPLOSION_BULLET.get();
        RevolverItem item = (RevolverItem) RevolverItem.ITEMS.get(0).get();
        ItemStack gun = new ItemStack(item);
        p.setItemInHand(InteractionHand.MAIN_HAND, gun);                     // hotbar slot 0 = menu slot 6 + 27
        p.getInventory().setItem(9, new ItemStack(burst, 2));                // menu slot 6
        p.getInventory().setItem(10, new ItemStack(plain, 10));
        p.getInventory().setItem(11, new ItemStack(drink, 1));
        p.getInventory().setItem(12, new ItemStack(Items.DIRT, 1));
        RevolverItem.openCylinder(p, 12);
        h.assertTrue(p.containerMenu == p.inventoryMenu, "Dirt has no cylinder");
        RevolverItem.openCylinder(p, p.getInventory().getSelectedSlot());
        var menu = p.containerMenu;
        h.assertTrue(menu instanceof net.lukario.circleofinevitability.item.revolver.CylinderMenu, "It opens");
        menu.clicked(6, 0, ContainerInput.PICKUP, p);
        menu.clicked(3, 0, ContainerInput.PICKUP, p);
        h.assertTrue(menu.getCarried().getCount() == 1 && menu.getSlot(3).getItem().getCount() == 1, "One bullet for a chamber");
        menu.clicked(6, 0, ContainerInput.PICKUP, p);
        menu.clicked(8, 0, ContainerInput.PICKUP, p);
        menu.clicked(1, 0, ContainerInput.PICKUP, p);
        h.assertTrue(RevolverItem.loaded(gun).equals(List.of(drink, burst)), "By chamber, not by when it went in: " + RevolverItem.loaded(gun));
        menu.clicked(9, 0, ContainerInput.QUICK_MOVE, p);
        h.assertTrue(menu.getSlot(9).getItem().is(Items.DIRT), "Only bullets");
        menu.clicked(33, 0, ContainerInput.PICKUP, p);
        menu.clicked(0, p.getInventory().getSelectedSlot(), ContainerInput.SWAP, p);
        item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem() == gun && menu.getCarried().isEmpty() && RevolverItem.rounds(gun) == 2, "The open gun stays where it is and does not fire");
        menu.clicked(7, 0, ContainerInput.QUICK_MOVE, p);
        h.assertTrue(RevolverItem.loaded(gun).equals(List.of(plain, drink, plain, burst, plain, plain)) && p.getInventory().getItem(10).getCount() == 6,
                "Shift click fills the rest: " + RevolverItem.loaded(gun));
        menu.clicked(1, 0, ContainerInput.QUICK_MOVE, p);
        h.assertTrue(RevolverItem.rounds(gun) == 5 && p.getInventory().countItem(drink) == 1, "Taken out again");
        p.closeContainer();

        p.inventoryMenu.setCarried(new ItemStack(drink, 3));
        p.inventoryMenu.clicked(36, 1, ContainerInput.PICKUP, p);
        p.inventoryMenu.clicked(36, 1, ContainerInput.PICKUP, p);
        h.assertTrue(RevolverItem.loaded(gun).equals(List.of(plain, plain, burst, plain, plain, drink)) && p.inventoryMenu.getCarried().getCount() == 2,
                "From the cursor it goes in last, and no more than fit");
        p.inventoryMenu.setCarried(ItemStack.EMPTY);
        item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(RevolverItem.loaded(gun).equals(List.of(burst, plain, plain, drink)), "Fired from the first on: " + RevolverItem.loaded(gun));

        RevolverItem.openCylinder(p, p.getInventory().getSelectedSlot());
        p.getInventory().setItem(p.getInventory().getSelectedSlot(), ItemStack.EMPTY);
        p.containerMenu.clicked(0, 0, ContainerInput.QUICK_MOVE, p);
        h.assertTrue(p.getInventory().countItem(burst) == 1 && !p.containerMenu.stillValid(p), "Gone from its place: it shuts, and gives nothing");
        h.succeed();
    }

    /** One finished reload out of the inventory: what is in the gun then. */
    private static List<net.minecraft.world.item.Item> reloaded(ServerPlayer p, ItemStack gun, ItemStack... carried) {
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, gun);
        for (int i = 0; i < carried.length; i++) p.getInventory().setItem(9 + i, carried[i]);
        for (int i = 0; i < 7; i++) {                 // each tick of the gun with the next round due
            gun.set(ModDataComponents.REVOLVER_RELOADING.get(), true);
            gun.set(ModDataComponents.REVOLVER_NEXT_ROUND.get(), 0L);
            gun.getItem().inventoryTick(gun, p.level(), p, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        }
        return RevolverItem.loaded(gun);
    }

    /** The preferred order: followed exactly with the bullets for it, bent when some are missing, and nothing in the gun is lost. */
    private static void order(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "gear-order");
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var plain = ModItems.REVOLVER_BULLET.get();
        var drink = ModItems.LIFE_DRINKING_BULLET.get();
        var burst = ModItems.IMPLOSION_BULLET.get();
        var any = Items.AIR;
        ItemStack gun = new ItemStack(RevolverItem.ITEMS.get(0).get());
        p.setItemInHand(InteractionHand.MAIN_HAND, gun);
        RevolverItem.openCylinder(p, p.getInventory().getSelectedSlot());
        ((net.lukario.circleofinevitability.item.revolver.CylinderMenu) p.containerMenu).setOrder(p, List.of(burst, plain, drink, plain, burst, Items.DIRT, drink));
        p.closeContainer();
        h.assertTrue(ReloadOrder.of(gun).equals(List.of(burst, plain, drink, plain, burst, any)), "Saved, dirt is no bullet: " + ReloadOrder.of(gun));

        var got = reloaded(p, gun, new ItemStack(plain, 10), new ItemStack(drink, 5), new ItemStack(burst, 5));
        h.assertTrue(got.equals(List.of(burst, plain, drink, plain, burst, plain)), "As asked: " + got);
        h.assertTrue(p.getInventory().countItem(plain) == 7 && p.getInventory().countItem(drink) == 4 && p.getInventory().countItem(burst) == 3, "Each used up once");

        gun.set(ModDataComponents.REVOLVER_LOADED.get(), List.of(drink, plain, burst, plain));       // two were fired
        gun.set(ModDataComponents.REVOLVER_ROUNDS.get(), 4);
        got = reloaded(p, gun, new ItemStack(plain, 10), new ItemStack(burst, 5));
        h.assertTrue(got.equals(List.of(burst, plain, drink, plain, burst, plain)), "Topped up to the same order: " + got);

        gun.set(ModDataComponents.REVOLVER_ROUNDS.get(), 0);
        got = reloaded(p, gun, new ItemStack(drink, 3), new ItemStack(plain, 10));
        h.assertTrue(got.equals(List.of(plain, plain, drink, plain, plain, drink)), "No Implosion: plain ones there: " + got);

        gun.set(ModDataComponents.REVOLVER_ROUNDS.get(), 0);
        got = reloaded(p, gun, new ItemStack(burst, 1), new ItemStack(drink, 1));
        h.assertTrue(got.equals(List.of(burst, drink)), "Two bullets only: " + got);

        ReloadOrder.set(gun, java.util.Collections.nCopies(6, plain));
        got = reloaded(p, gun, new ItemStack(plain, 10));
        h.assertTrue(got.equals(List.of(plain, plain, plain, plain, burst, drink)) && p.getInventory().countItem(plain) == 6, "What was in it stays: " + got);

        ReloadOrder.set(gun, List.of(any));
        h.assertFalse(ReloadOrder.isSet(gun), "Cleared");
        gun.set(ModDataComponents.REVOLVER_ROUNDS.get(), 0);
        got = reloaded(p, gun, new ItemStack(drink, 1), new ItemStack(plain, 2), new ItemStack(burst, 9));
        h.assertTrue(got.equals(List.of(drink, plain, plain, burst, burst, burst)), "Without an order, as they are carried: " + got);

        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
        ReloadOrder.set(gun, List.of(drink, burst));
        gun.set(ModDataComponents.REVOLVER_ROUNDS.get(), 0);
        got = reloaded(p, gun);
        h.assertTrue(got.equals(List.of(drink, burst, plain, plain, plain, plain)), "In creative every kind is at hand: " + got);
        h.succeed();
    }

    /** The belt key: into an empty hand and back, nothing moves when the hand or the belt is taken, and its cylinder opens where it hangs. */
    private static void belt(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "gear-belt");
        ItemStack gun = new ItemStack(RevolverItem.ITEMS.get(2).get());
        h.assertFalse(Belt.use(p), "Nothing on the belt");
        p.getInventory().setItem(9, gun);
        p.inventoryMenu.clicked(9, 0, ContainerInput.QUICK_MOVE, p);
        h.assertTrue(Accessories.worn(p, Accessories.BELT).getItem() instanceof RevolverItem && Accessories.worn(p, Accessories.BACK).isEmpty(), "Shift click hangs it on the belt");
        h.assertFalse(p.inventoryMenu.getSlot(47).mayPlace(pack(1)), "No backpack on the belt");
        gun = Accessories.worn(p, Accessories.BELT);
        h.assertTrue(Belt.use(p) && p.getMainHandItem() == gun && Accessories.worn(p, Accessories.BELT).isEmpty(), "Drawn");
        gun.set(ModDataComponents.REVOLVER_RELOADING.get(), true);
        h.assertTrue(Belt.use(p) && p.getMainHandItem().isEmpty() && Accessories.worn(p, Accessories.BELT) == gun, "Put back");
        AccessoryEvents.tick(p);
        h.assertFalse(RevolverItem.reloading(gun), "The reload is broken off");

        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT));
        h.assertFalse(Belt.use(p), "The hand is full");
        ItemStack second = new ItemStack(RevolverItem.ITEMS.get(0).get());
        p.setItemInHand(InteractionHand.MAIN_HAND, second);
        h.assertTrue(!Belt.use(p) && p.getMainHandItem() == second && Accessories.worn(p, Accessories.BELT) == gun, "A second gun: the belt is taken");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        p.getInventory().setItem(9, new ItemStack(ModItems.REVOLVER_BULLET.get(), 8));
        ((Accessory) gun.getItem()).use(p, gun);
        p.containerMenu.clicked(6, 0, ContainerInput.QUICK_MOVE, p);
        h.assertTrue(RevolverItem.rounds(gun) == 6, "Its cylinder is loaded on the belt");
        h.assertFalse(Belt.use(p), "Not while it is open");
        p.closeContainer();
        h.succeed();
    }

    /** Bullets come out of the inventory first, then out of the worn backpack; the reload stops when there are no more. */
    private static void reload(GameTestHelper h) {
        ServerPlayer p = TestKit.player(h, "gear-reload");
        RevolverItem item = (RevolverItem) RevolverItem.ITEMS.get(0).get();
        ItemStack gun = new ItemStack(item);
        p.setItemInHand(InteractionHand.MAIN_HAND, gun);
        p.getInventory().setItem(9, new ItemStack(ModItems.REVOLVER_BULLET.get(), 2));
        ItemStack pack = pack(1, new ItemStack(ModItems.REVOLVER_BULLET.get(), 3));
        Accessories.wear(p, Accessories.BACK, pack);
        item.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(RevolverItem.reloading(gun), "An empty gun reloads by itself");
        h.onEachTick(p::doTick);          // no real connection ticks a test player
        h.runAfterDelay(RevolverItem.RELOAD_OPEN_TICKS + 6 * item.stats().roundTicks() + 10, () -> {
            ItemStack now = p.getMainHandItem();
            h.assertTrue(RevolverItem.rounds(now) == 5 && !RevolverItem.reloading(now), "All 5 bullets are in: " + RevolverItem.rounds(now));
            h.assertTrue(p.getInventory().getItem(9).isEmpty() && inside(Accessories.worn(p, Accessories.BACK), ModItems.REVOLVER_BULLET.get()) == 0, "And used up");
            h.succeed();
        });
    }
}
