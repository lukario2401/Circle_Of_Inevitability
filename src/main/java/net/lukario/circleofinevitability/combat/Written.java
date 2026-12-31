package net.lukario.circleofinevitability.combat;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * What cannot be written: a name, a place, a word that somebody keeps to themselves. Chat and signs ask here before anybody reads them.
 *
 *   Written.addRule((text, writer, server) -> text.replace("Klein", "✦✦✦"));      // once, in a static block; the text itself: it may stand
 *   String now = Written.as(text, player, server);
 */
public final class Written {

    @FunctionalInterface public interface Rule { String as(String text, @Nullable Entity writer, MinecraftServer server); }

    private static final List<Rule> RULES = new CopyOnWriteArrayList<>();

    private Written() {}

    public static void addRule(Rule rule) { RULES.add(rule); }

    /** The text as others read it. */
    public static String as(String text, @Nullable Entity writer, MinecraftServer server) {
        if (text.isBlank()) return text;
        for (Rule rule : RULES) text = rule.as(text, writer, server);
        return text;
    }
}
