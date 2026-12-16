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
 * Each time the servant casts, it first rolls listens(awake, corruption): LISTENS (awake) or LISTENS_SEALED, plus up
 * to LISTENS_CORRUPTION more at 100 Flame. On a hit it casts one of its owner's favourites that is ready and makes
 * sense (canUse), so the more favourites the less often each one comes. They are not picked evenly: a deeper (lower
 * number) Sequence weighs less (weight(sequence)), so the strongest favourites come least often. On a miss (or when no favourite is ready) it picks any ready ability as before (DeathServant.tryCast).
 * A favourite skips the situation check (role) the servant makes for its own picks: its owner asked for it.
 *
 * Set from the lantern's own ability "Spirit's Favourites" (a list: click a row to star or unstar it). Saved in the
 * lantern's per-player state, so favourites survive relogging and death. To change how often it listens, change the
 * two numbers below.
 */
public final class ServantFavourites {
    /** Chance the servant casts a favourite (when one is ready), lantern awake / sealed, with no Flame. */
    public static final float LISTENS = .45f, LISTENS_SEALED = .3f;
    /** How much more it listens at 100 Flame (grows evenly): .45 -> .9 awake, .3 -> .75 sealed. */
    public static final float LISTENS_CORRUPTION = .45f;
    /** Each Sequence deeper than 9 makes a favourite this much less likely: weight 1 / (1 + DEEPER * (9 - sequence)). */
    public static final float DEEPER = .25f;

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

    /** The chance the servant listens, for its lantern's state and its owner's corruption (0..1). */
    public static float listens(boolean awake, float corruption) {
        return Math.min(1f, (awake ? LISTENS : LISTENS_SEALED) + LISTENS_CORRUPTION * Math.clamp(corruption, 0f, 1f));
    }

    /** How likely a favourite of this Sequence is against the others: 1 at Sequence 9 (and its own, -1), less deeper. */
    public static float weight(int sequence) {
        return sequence < 0 ? 1f : 1f / (1f + DEEPER * (9 - Math.min(9, sequence)));
    }

    /**
     * The servant's choice before its own: one of 'favouritesReady' (weighed by weight(sequence)), if it listens this
     * time; otherwise (or with none ready) null, and it picks for itself.
     */
    public static @Nullable ServantAbility pick(RandomSource random, boolean awake, float corruption,
                                                List<ServantAbility> favouritesReady) {
        if (favouritesReady.isEmpty() || random.nextFloat() >= listens(awake, corruption)) return null;
        float total = 0;
        for (ServantAbility ability : favouritesReady) total += weight(ability.sequence());
        float roll = random.nextFloat() * total;
        for (ServantAbility ability : favouritesReady) {
            roll -= weight(ability.sequence());
            if (roll <= 0) return ability;
        }
        return favouritesReady.getLast();
    }

    // =========================
    // The list
    // =========================

    private static void open(ServerPlayer player, ServerLevel level, Runnable done) {
        Set<String> favourites = of(player);
        List<ServantAbility> all = new ArrayList<>(ServantAbilities.all());
        all.sort(Comparator.comparingInt((ServantAbility a) -> a.sequence() < 0 ? 10 : a.sequence()).reversed());
        float corruption = (float) Math.clamp(DeathLantern.UNIQUENESS.corruption(player) / 100.0, 0, 1);
        float listens = listens(true, corruption), total = 0;       // shown for the lantern awake (off hand)
        for (ServantAbility ability : all) if (favourites.contains(ability.id())) total += weight(ability.sequence());
        AbilityList list = AbilityList.create("death_lantern_favourites")
                .title("Spirit's Favourites · " + favourites.size() + " starred · it listens " + Math.round(listens * 100) + "%")
                .hint("Click to star or unstar. Awake numbers (it listens less sealed). The deeper the flame, the more it listens; "
                        + "deeper Sequences come less often.");
        for (ServantAbility ability : all) {
            boolean starred = favourites.contains(ability.id());
            String detail = (starred ? "★ " + Math.round(listens * 100 * weight(ability.sequence()) / total) + "% of casts · " : "")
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
        String ferry = ServantAbilitiesFerryMan.name(id);
        if (ferry != null) return ferry;
        var value = lang().get(langKey(id));
        if (value != null) return value.getAsString();
        StringBuilder words = new StringBuilder();
        for (String part : id.split("_"))
            if (!part.isEmpty()) words.append(words.isEmpty() ? "" : " ").append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        return words.toString();
    }

    static String description(String id) {
        String ferry = ServantAbilitiesFerryMan.description(id);
        if (ferry != null) return "Ferry Man. " + ferry;
        var value = lang().get(langKey(id) + ".desc");
        return value == null ? "" : value.getAsString();
    }

    private static java.util.Map<String, String> wheelIcons;

    /** The icon the Pale Emperor's (or the Ferry Man's) own ability of that name shows on its wheel, by lower-case name. */
    private static synchronized java.util.Map<String, String> wheelIcons() {
        if (wheelIcons == null) {
            wheelIcons = new java.util.HashMap<>();
            for (var power : net.lukario.circleofinevitability.combat.AbilityCatalog.all().values()) {
                String pathway = power.cast().pathway();
                if (power.icon() == null || power.icon().isEmpty()) continue;
                if (pathway.equals(net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.pale_emperor.PaleEmperor.PATHWAY))
                    wheelIcons.put(key(bare(power.name())), power.icon());
                else if (pathway.equals(ServantAbilitiesFerryMan.PATHWAY)) wheelIcons.putIfAbsent(key(bare(power.name())), power.icon());
            }
        }
        return wheelIcons;
    }

    /** "Pale Emperor: Spirit Vision" -> "Spirit Vision". */
    private static String bare(String label) {
        int colon = label.lastIndexOf(": ");
        return colon < 0 ? label : label.substring(colon + 2);
    }

    private static String key(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    /** The icon of the Pale Emperor (or Ferry Man) ability of the same name, else a Pale Emperor texture of that id, else the flame. */
    static String icon(String id) {
        String menu = "ability_menus/pale_emperor/" + id;
        if (exists(menu)) return menu;                                    // the Pale Emperor wheel's own icon
        String wheel = wheelIcons().get(key(name(id)));
        if (wheel != null && exists(wheel)) return wheel;
        return exists("pale_emperor/" + id) ? "pale_emperor/" + id : "death_lantern/flame";
    }

    private static boolean exists(String icon) {
        return !icon.contains(":") && ServantFavourites.class.getResource(
                "/assets/" + CircleOfInevitability.MOD_ID + "/textures/gui/" + icon + ".png") != null;
    }
}
