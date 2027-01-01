package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.combat.TestKit;
import net.lukario.circleofinevitability.structure.Rumor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Blueprints and forging books. ./gradlew runGameTestServer -PonlyTests='spirit_forge_material_knowledge_*' */
public final class ForgingKnowledgeGameTests {

    public static final DeferredRegister<Consumer<GameTestHelper>> FUNCTIONS = DeferredRegister.create(Registries.TEST_FUNCTION, CircleOfInevitability.MOD_ID);

    static {
        test("learn", ForgingKnowledgeGameTests::learn);
        test("remembered", ForgingKnowledgeGameTests::remembered);
        test("books", ForgingKnowledgeGameTests::books);
        test("reading", ForgingKnowledgeGameTests::reading);
        test("chests", ForgingKnowledgeGameTests::chests);
        test("rumors", ForgingKnowledgeGameTests::rumors);
        test("recipe", ForgingKnowledgeGameTests::recipe);
    }

    private ForgingKnowledgeGameTests() {}

    private static void test(String name, Consumer<GameTestHelper> test) {
        FUNCTIONS.register("spirit_forge_material_knowledge_" + name, () -> test);
    }

    private static void check(GameTestHelper h, boolean right, String what) {
        h.assertTrue(right, Component.literal(what));
    }

    private static ItemStack rightClick(ServerPlayer player, Item item) {
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        item.use(player.level(), player, InteractionHand.MAIN_HAND);
        return player.getItemInHand(InteractionHand.MAIN_HAND);
    }

    /** The first one is used up and teaches its weapon only, the second one stays. */
    private static void learn(GameTestHelper h) {
        ServerPlayer player = TestKit.player(h, "forge-learner");
        Item blueprint = Blueprints.ITEMS.get(WeaponType.KATANA).get();
        check(h, Blueprints.known(player).isEmpty(), "A new player knows a weapon");
        check(h, rightClick(player, blueprint).isEmpty(), "The blueprint was not used up");
        check(h, Blueprints.known(player).equals(Set.of(WeaponType.KATANA)), "Knows " + Blueprints.known(player));
        check(h, rightClick(player, blueprint).is(blueprint), "The second blueprint was used up");
        check(h, Blueprints.forget(player, WeaponType.KATANA) && !Blueprints.knows(player, WeaponType.KATANA), "It was not forgotten");
        h.succeed();
    }

    /** Death does not take it. */
    private static void remembered(GameTestHelper h) {
        ServerPlayer player = TestKit.player(h, "forge-dead"), reborn = TestKit.player(h, "forge-reborn");
        Blueprints.learn(player, WeaponType.DAGGER);
        Blueprints.learn(player, WeaponType.SPEAR);
        reborn.restoreFrom(player, false);
        check(h, Blueprints.known(reborn).equals(Set.of(WeaponType.DAGGER, WeaponType.SPEAR)), "After death: " + Blueprints.known(reborn));
        h.succeed();
    }

    /** Every file is there and every page fits into the book. */
    private static void books(GameTestHelper h) {
        for (String book : ForgingBooks.ITEMS.keySet()) {
            List<ForgingBooks.Page> pages = ForgingBooks.pages(h.getLevel().getServer(), book);
            check(h, pages.size() >= 8, book + " has " + pages.size() + " pages");
            for (int i = 0; i < pages.size(); i++) {
                String page = pages.get(i).component().getString();
                check(h, !pages.get(i).text().isEmpty(), book + " page " + (i + 1) + " is empty");
                check(h, page.length() < 210 && lines(page) <= 13, book + " page " + (i + 1) + ": " + page.length() + " characters, " + lines(page) + " lines");
            }
        }
        h.succeed();
    }

    /** How many lines a page fills in the book, at the widths of the game's letters (a line is 114 wide), a little on the wide side. */
    private static int lines(String page) {
        int lines = 0;
        for (String paragraph : page.split("\n", -1)) {
            lines++;
            int x = 0;
            for (String word : paragraph.split(" ")) {
                int width = word.chars().map(c -> "il.,:;'!".indexOf(c) >= 0 ? 3 : 6).sum();
                if (x > 0 && x + 4 + width > 114) {
                    lines++;
                    x = 0;
                }
                x += (x > 0 ? 4 : 0) + width;
            }
        }
        return lines;
    }

    /** A right click puts the text on the stack, for the client to show. */
    private static void reading(GameTestHelper h) {
        ServerPlayer player = TestKit.player(h, "forge-reader");
        ForgingBooks.ITEMS.forEach((book, item) -> {
            WrittenBookContent text = rightClick(player, item.get()).get(DataComponents.WRITTEN_BOOK_CONTENT);
            check(h, text != null && text.pages().size() == ForgingBooks.pages(h.getLevel().getServer(), book).size(), book + " cannot be read");
        });
        h.succeed();
    }

    /** Each one is found in all the chests it should be in. */
    private static void chests(GameTestHelper h) {
        finds(h, List.of("ritual_site", "gathering_house", "gathering_house_parlour"), WeaponType.DAGGER, WeaponType.SWORD, "anvil");
        finds(h, List.of("pirate_ship", "pirate_captain", "pirate_treasure"), WeaponType.RAPIER, WeaponType.KATANA, "basin");
        finds(h, List.of("catacombs_upper", "catacombs_lower", "catacombs_tomb"), WeaponType.SCYTHE, WeaponType.SPEAR, "waking");
        h.succeed();
    }

    private static void finds(GameTestHelper h, List<String> chests, WeaponType one, WeaponType other, String book) {
        ServerLevel level = h.getLevel();
        for (String chest : chests) {
            var table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                    Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "chests/" + chest)));
            Set<Item> found = new HashSet<>();
            for (int i = 0; i < 1000; i++)
                for (ItemStack stack : table.getRandomItems(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, h.absoluteVec(Vec3.ZERO)).create(LootContextParamSets.CHEST)))
                    found.add(stack.getItem());
            for (Item item : List.of(Blueprints.ITEMS.get(one).get(), Blueprints.ITEMS.get(other).get(), ForgingBooks.ITEMS.get(book).get()))
                check(h, found.contains(item), chest + " never has " + item);
        }
    }

    /** The rumors a masked trader sells about them lead to places that exist. */
    private static void rumors(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        var structures = registries.lookupOrThrow(Registries.STRUCTURE);
        for (String name : List.of("forge_sites", "forge_ships", "forge_catacombs")) {
            Rumor rumor = registries.lookupOrThrow(Rumor.REGISTRY).getValue(Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, name));
            check(h, rumor != null && !rumor.structures().isEmpty(), "No rumor " + name);
            for (String id : rumor.structures()) check(h, structures.containsKey(Identifier.parse(id)), name + ": no structure " + id);
        }
        h.succeed();
    }

    private static void recipe(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var input = CraftingInput.of(3, 1, List.of(new ItemStack(Items.BOOK), new ItemStack(Items.IRON_INGOT), new ItemStack(Items.COAL)));
        var recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
        check(h, recipe.isPresent() && recipe.get().value().assemble(input).is(ForgingBooks.ITEMS.get("fire").get()), "The Fire cannot be crafted");
        h.succeed();
    }
}
