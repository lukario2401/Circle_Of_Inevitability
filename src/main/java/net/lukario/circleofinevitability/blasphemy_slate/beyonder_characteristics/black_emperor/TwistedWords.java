package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.HelpingHand;
import net.lukario.circleofinevitability.combat.LoseTrack;
import net.lukario.circleofinevitability.combat.Organisations;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Twist Its Words: what is said on the other side is heard as something else. Orders to servants and raids become "protect him", a pack
 * falls apart, and a few words of a player's chat arrive as their opposite.
 *
 * One more pair of words, once, in a static block (both ways):   TwistedWords.add("north", "south");
 */
public final class TwistedWords {

    static final double REACH = 32;
    static final int LASTS = 200, CHAT = 600;

    private static final Map<String, String> OPPOSITES = new LinkedHashMap<>();
    private static @Nullable Pattern pattern;
    /** Whose chat is twisted, until when. */
    private static final Map<UUID, Long> SPEAKERS = new HashMap<>();

    static {
        add("help", "all is well");
        add("yes", "no");
        add("run", "attack");
        add("left", "right");
        add("stop", "go on");
        add("friend", "enemy");
        add("up", "down");
        add("here", "over there");
    }

    private TwistedWords() {}

    public static void add(String word, String opposite) {
        OPPOSITES.put(word.toLowerCase(Locale.ROOT), opposite.toLowerCase(Locale.ROOT));
        OPPOSITES.put(opposite.toLowerCase(Locale.ROOT), word.toLowerCase(Locale.ROOT));
        pattern = null;
    }

    static AbilityWheel.Result twist(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, REACH);
        if (target == null) return BlackEmperorPathway.refuse(player, "There is nobody whose words you could twist.");
        if (OnGuard.against(target, "twisted_words")) return OnGuard.refuse(player, target);
        Organisations.Organisation its = Organisations.of(target);
        LivingEntity master = Organisations.masterOf(target);
        if (master == null) master = target;
        LivingEntity speaker = master;
        List<Mob> hearers = new ArrayList<>();
        if (its != null) for (LivingEntity one : its.members())
            if (one instanceof Mob mob && one.distanceToSqr(player) <= REACH * REACH && Spells.isEnemy(player, one) && !Spells.isBoss(one) && !OnGuard.against(one, "twisted_words")) hearers.add(mob);
        boolean orders = its != null && (its.kind().equals(Organisations.RAID) || hearers.stream().anyMatch(one -> Organisations.masterOf(one) == speaker));
        boolean speaks = speaker instanceof Player;
        if (hearers.isEmpty() && !speaks || !orders && hearers.size() < 2 && !speaks) return BlackEmperorPathway.refuse(player, "Nobody is listening to " + target.getName().getString() + ".");
        OnGuard.fooled(target, "twisted_words", LASTS);
        BlackEmperorFx.on(sl, BlackEmperorFx.run("twisted_words", 40), speaker, .7, player);
        Spells.sound(sl, target.position(), SoundEvents.VILLAGER_NO, .8f, .7f);
        if (speaks) SPEAKERS.put(speaker.getUUID(), sl.getGameTime() + CHAT);
        if (orders) for (Mob one : hearers) {
            boolean serves = Organisations.masterOf(one) == speaker;
            if (its.kind().equals(Organisations.RAID) ? one != its.leader() || hearers.size() == 1 : serves) guards(player, one, speaker, sl);
        } else {
            Vec3 middle = target.position();
            for (Mob one : hearers) scatters(player, one, middle, sl);
        }
        return AbilityWheel.Result.DONE;
    }

    /** "Kill him" is heard as "protect him". */
    private static void guards(ServerPlayer you, Mob one, LivingEntity speaker, ServerLevel sl) {
        OnGuard.fooled(one, "twisted_words", LASTS);
        LoseTrack.forget(one, you);
        LivingEntity foe = Spells.enemiesAround(you, sl, one.position(), 16).stream().filter(other -> other != one)
                .min(Comparator.comparingDouble(other -> other == speaker ? 0 : 1 + one.distanceToSqr(other))).orElse(null);
        if (Marionette.isMarionette(one)) {
            Marionette.turnOn(one, LASTS);                                       // strings stay, and it fights whoever holds them
            return;
        }
        if (!HelpingHand.send(one, you, foe, LASTS, 0) && foe != null) Taunt.apply(one, foe, LASTS);
    }

    /** "Stay together" is heard as "everybody for themselves": they run apart, and none comes to help another. */
    private static void scatters(ServerPlayer you, Mob one, Vec3 middle, ServerLevel sl) {
        OnGuard.fooled(one, "twisted_words", LASTS);
        LoseTrack.forget(one, you);
        LoseTrack.ignore(one, you, LASTS, 0);
        Vec3 away = one.position().subtract(middle).multiply(1, 0, 1);
        if (away.lengthSqr() < .01) away = Spells.spotAround(Vec3.ZERO, sl.getRandom().nextFloat() * 360, 1);
        Vec3 there = one.position().add(away.normalize().scale(14));
        net.lukario.circleofinevitability.combat.Later.repeat(sl, 20, LASTS, tick -> {
            if (!one.isAlive() || one.level() != sl || !LoseTrack.ignoring(one, you)) return false;       // struck: it fights for itself
            one.getNavigation().moveTo(there.x, there.y, there.z, 1.25);
            return true;
        });
        one.getNavigation().moveTo(there.x, there.y, there.z, 1.25);
    }

    // ---------- the chat ----------

    static boolean isTwisted(Player who) {
        return Config.blackEmperorTwistedChat && SPEAKERS.getOrDefault(who.getUUID(), 0L) > who.level().getGameTime();
    }

    static void twistFor(Player who, int ticks) { SPEAKERS.put(who.getUUID(), who.level().getGameTime() + ticks); }

    /** The words that have an opposite, turned round. */
    static String heard(String said) {
        if (pattern == null) pattern = Pattern.compile("\\b(" + OPPOSITES.keySet().stream().sorted(Comparator.comparingInt(String::length).reversed())
                .map(Pattern::quote).collect(Collectors.joining("|")) + ")\\b", Pattern.CASE_INSENSITIVE);
        return pattern.matcher(said).replaceAll(found -> {
            String word = found.group(), other = OPPOSITES.get(word.toLowerCase(Locale.ROOT));
            if (word.length() > 1 && word.equals(word.toUpperCase(Locale.ROOT))) other = other.toUpperCase(Locale.ROOT);
            else if (Character.isUpperCase(word.charAt(0))) other = Character.toUpperCase(other.charAt(0)) + other.substring(1);
            return Matcher.quoteReplacement(other);
        });
    }

    static void sweep(long now) { SPEAKERS.values().removeIf(until -> until <= now); }

    static void stops() { SPEAKERS.clear(); }
}
