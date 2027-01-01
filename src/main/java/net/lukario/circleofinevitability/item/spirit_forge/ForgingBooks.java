package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The books that teach forging: forging_book_fire, forging_book_anvil, ... Each is one plain text file,
 * data/circle_of_inevitability/forging_book/NAME.txt: a line with only "---" starts a new page, and "# Words" as the first line of
 * a page is its heading. Keep a page under 210 characters and 13 lines. /reload brings changes into the game.
 *
 * <p>To add one: a line in TITLES and its text file (and, as for any item, a name in lang, an item model and a way to get it).
 */
public final class ForgingBooks extends Item {

    /** Name of the file and the title on the cover. */
    private static final Map<String, String> TITLES = new LinkedHashMap<>();
    static {
        TITLES.put("fire", "The Fire");
        TITLES.put("anvil", "The Anvil");
        TITLES.put("basin", "The Basin");
        TITLES.put("waking", "The Waking");
    }

    /** The books, by the name of their file. */
    public static final Map<String, RegistryObject<Item>> ITEMS = new LinkedHashMap<>();

    public static void register(DeferredRegister<Item> items, Function<String, Item.Properties> properties) {
        for (String book : TITLES.keySet()) {
            String name = "forging_book_" + book;
            ITEMS.put(book, items.register(name, () -> new ForgingBooks(book, properties.apply(name).stacksTo(1))));
        }
    }

    public final String book;

    private ForgingBooks(String book, Properties properties) {
        super(properties);
        this.book = book;
    }

    // ---- the text

    /** One page as it stands in the file. 'heading' is "" if it has none. */
    public record Page(String heading, String text) {
        static Page of(String raw) {
            String page = raw.strip();
            if (!page.startsWith("# ")) return new Page("", page);
            int end = page.indexOf('\n');
            return end < 0 ? new Page(page.substring(2).strip(), "") : new Page(page.substring(2, end).strip(), page.substring(end).strip());
        }

        Component component() {
            if (heading.isEmpty()) return Component.literal(text);
            return Component.empty().append(Component.literal(heading).withStyle(ChatFormatting.BOLD)).append(Component.literal("\n\n" + text));
        }
    }

    /** The pages of a book, read from its file now. Empty: no such file. */
    public static List<Page> pages(MinecraftServer server, String book) {
        Identifier file = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "forging_book/" + book + ".txt");
        List<Page> pages = new ArrayList<>();
        try (BufferedReader reader = server.getResourceManager().getResourceOrThrow(file).openAsReader()) {
            for (String page : reader.lines().collect(Collectors.joining("\n")).split("(?m)^---\\s*$"))
                if (!page.isBlank()) pages.add(Page.of(page));
        } catch (IOException e) {
            CircleOfInevitability.LOGGER.warn("Cannot read the forging book {}", file, e);
        }
        return pages;
    }

    // ---- the item

    /** The text goes onto the stack, as with a signed book: the client shows what the stack in the hand holds. */
    @Override
    public InteractionResult use(Level level, Player user, InteractionHand hand) {
        if (!(user instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        List<Page> pages = pages(player.level().getServer(), book);
        if (pages.isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.circle_of_inevitability.forging_book.blank"));
            return InteractionResult.FAIL;
        }
        List<Filterable<Component>> text = new ArrayList<>();
        for (Page page : pages) text.add(Filterable.passThrough(page.component()));
        ItemStack stack = player.getItemInHand(hand);
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(TITLES.get(book)), "an old smith", 0, text, true));
        player.containerMenu.broadcastChanges();        // the client must have the text before it is told to open it
        player.openItemGui(stack, hand);
        return InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("tooltip.circle_of_inevitability.forging_book." + book).withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable("tooltip.circle_of_inevitability.forging_book").withStyle(ChatFormatting.DARK_GRAY));
    }
}
