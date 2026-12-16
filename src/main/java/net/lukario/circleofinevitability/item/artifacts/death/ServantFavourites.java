package net.lukario.circleofinevitability.item.artifacts.death;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquePower;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The Death servant's favourites: abilities its owner asks it to use. It does not always listen.
 *
 * Each time the servant casts, it first rolls LISTENS (awake) or LISTENS_SEALED: on a hit it casts one of its owner's
 * favourites that is ready and makes sense (canUse), picked evenly among them, so the more favourites the less often
 * each one comes. On a miss (or when no favourite is ready) it picks any ready ability as before (DeathServant.tryCast).
 * A favourite skips the situation check (role) the servant makes for its own picks: its owner asked for it.
 *
 * Set from the lantern's own ability "Spirit's Favourites" (a list: click a row to star or unstar it). Saved in the
 * lantern's per-player state, so favourites survive relogging and death. To change how often it listens, change the
 * two numbers below.
 */
public final class ServantFavourites {
    /** Chance the servant casts a favourite (when one is ready), lantern awake / sealed. */
    public static final float LISTENS = .65f, LISTENS_SEALED = .45f;

    static final String KEY = "servant_favourites";

    public static final UniquePower POWER = UniquePower.choosing("death_lantern/favourites", "Spirit's Favourites",
            "death_lantern/flame", 9, 0,
            "Star the abilities you want your Death servant to use. It does not always listen: now and then it casts "
                    + "whatever it likes, and the more favourites you star, the less often each one comes.",
            ServantFavourites::open);

    private ServantFavourites() {}

    // =========================
    // Saved favourites
    // =========================

    /** This player's favourite ability ids, in the order they were starred. */
    public static Set<String> of(ServerPlayer player) {
        Set<String> ids = new LinkedHashSet<>();
        String saved = DeathLantern.UNIQUENESS.state(player).getStringOr(KEY, "");
        for (String id : saved.split(","))
            if (!id.isBlank() && ServantAbilities.byId(id) != null) ids.add(id);
        return ids;
    }

    public static void set(ServerPlayer player, Set<String> ids) {
        DeathLantern.UNIQUENESS.state(player).putString(KEY, String.join(",", ids));
    }

    /** Stars or unstars one ability; returns true if it is a favourite now. */
    public static boolean toggle(ServerPlayer player, String id) {
        Set<String> ids = of(player);
        boolean now = !ids.remove(id);
        if (now) ids.add(id);
        set(player, ids);
        return now;
    }

    /** The chance the servant listens right now. */
    public static float listens(boolean awake) {
        return awake ? LISTENS : LISTENS_SEALED;
    }

    /**
     * The servant's choice before its own: one of 'favouritesReady' picked evenly, if it listens this time; otherwise
     * (or with none ready) null, and it picks for itself.
     */
    public static @Nullable ServantAbility pick(RandomSource random, boolean awake, List<ServantAbility> favouritesReady) {
        if (favouritesReady.isEmpty() || random.nextFloat() >= listens(awake)) return null;
        return favouritesReady.get(random.nextInt(favouritesReady.size()));
    }

    // =========================
    // The list
    // =========================

    private static void open(ServerPlayer player, ServerLevel level, Runnable done) {
        Set<String> favourites = of(player);
        List<ServantAbility> all = new ArrayList<>(ServantAbilities.all());
        all.sort(Comparator.comparingInt((ServantAbility a) -> a.sequence() < 0 ? 10 : a.sequence()).reversed());
        int each = favourites.isEmpty() ? 0 : Math.round(listens(true) * 100f / favourites.size());
        AbilityList list = AbilityList.create("death_lantern_favourites")
                .title("Spirit's Favourites · " + favourites.size() + " starred"
                        + (favourites.isEmpty() ? "" : ", about " + each + "% each"))
                .hint("Click to star or unstar. It listens " + Math.round(LISTENS * 100) + "% of the time ("
                        + Math.round(LISTENS_SEALED * 100) + "% sealed); otherwise it picks for itself.");
        for (ServantAbility ability : all) {
            boolean starred = favourites.contains(ability.id());
            String detail = (starred ? "★ Favourite · " : "")
                    + (ability.sequence() < 0 ? "Its own" : "Sequence " + ability.sequence())
                    + " · " + role(ability.role()) + (ability.requiresAwake() ? " · awake only" : "");
            list.row(icon(ability.id()), name(ability.id()), detail).marked(starred).description(description(ability.id()));
        }
        list.side("Clear").sideRow("death_lantern/flame", "Unstar all", "it picks for itself")
                .sideDescription("Removes every favourite.");
        list.onPick((picker, picks) -> {
            String id = all.get(picks.getFirst()).id();
            boolean now = toggle(picker, id);
            picker.sendOverlayMessage(Component.literal(name(id) + (now ? " starred." : " unstarred."))
                    .withStyle(now ? ChatFormatting.GREEN : ChatFormatting.GRAY));
            open(picker, level, done);
        });
        list.onSidePick((picker, index) -> {
            set(picker, new LinkedHashSet<>());
            picker.sendOverlayMessage(Component.literal("Your servant has no favourites now.").withStyle(ChatFormatting.GRAY));
            open(picker, level, done);
        });
        list.open(player);
    }

    private static String role(ServantAbility.Role role) {
        String name = role.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    // ---------- names and icons (the server has no translations, so the mod's English file is read once)

    private static JsonObject lang;

    private static synchronized JsonObject lang() {
        if (lang == null) {
            lang = new JsonObject();
            try (InputStream in = ServantFavourites.class.getResourceAsStream(
                    "/assets/" + CircleOfInevitability.MOD_ID + "/lang/en_us.json")) {
                if (in != null) lang = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (Exception e) {
                CircleOfInevitability.LOGGER.warn("Death servant favourites: could not read the ability names", e);
            }
        }
        return lang;
    }

    private static String langKey(String id) {
        return "ability." + CircleOfInevitability.MOD_ID + ".death_servant." + id;
    }

    /** The ability's English name, or its id in words. */
    public static String name(String id) {
        var value = lang().get(langKey(id));
        if (value != null) return value.getAsString();
        StringBuilder words = new StringBuilder();
        for (String part : id.split("_"))
            if (!part.isEmpty()) words.append(words.isEmpty() ? "" : " ").append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        return words.toString();
    }

    static String description(String id) {
        var value = lang().get(langKey(id) + ".desc");
        return value == null ? "" : value.getAsString();
    }

    /** The Pale Emperor's icon of the same name when there is one, else the lantern's flame. */
    static String icon(String id) {
        String path = "/assets/" + CircleOfInevitability.MOD_ID + "/textures/gui/pale_emperor/" + id + ".png";
        return ServantFavourites.class.getResource(path) != null ? "pale_emperor/" + id : "death_lantern/flame";
    }
}
