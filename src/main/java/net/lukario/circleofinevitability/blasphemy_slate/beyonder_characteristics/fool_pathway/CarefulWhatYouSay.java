package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.Config;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Permissions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Careful what you say (Sequence 0): small things a Fool mentions in the chat simply happen, without a price, whether they meant it or not. One more: one say(...) in the
 * static block: a name, the words (a regular expression over lower case), and what happens; 'about' is whoever was named, or the nearest friend, or yourself.
 * Each works once in ten seconds. Everybody switches it for themselves with /beyonder permission, the server with foolWordsHappen.
 */
final class CarefulWhatYouSay {

    interface Happens { void now(ServerPlayer you, ServerLevel sl, ServerPlayer about); }
    record Word(Pattern words, Happens happens) {}

    static final Map<String, Word> WORDS = new LinkedHashMap<>();
    static final int DAY = 24000, AGAIN = 200, THINKS = 20;
    static final Permissions.Permission SWITCH = Permissions.of(FoolPathway.PATHWAY, "careful_what_you_say", "Careful what you say").heldFrom(0)
            .says("Small things you mention in the chat simply happen.").allowed(() -> Config.foolWordsHappen);
    private static final Map<String, Long> SAID = new HashMap<>();

    static {
        say("thunder", "thunder(storm)?|lightning", (you, sl, about) -> sl.getServer().setWeatherParameters(0, DAY / 2, true, true));
        say("rain", "rain(s|ing|y)?|pouring", (you, sl, about) -> { if (!sl.getServer().overworld().getWeatherData().isThundering()) sl.getServer().setWeatherParameters(0, DAY / 2, true, false); });
        say("sun", "sunny|sunshine|clear sky|nice weather", (you, sl, about) -> sl.getServer().setWeatherParameters(DAY / 2, 0, false, false));
        say("luck", "luck|lucky", (you, sl, about) -> about.addEffect(new MobEffectInstance(MobEffects.LUCK, 6000, 1)));
        say("get_well", "get well|get better|heal(ed|thy)?", (you, sl, about) -> Healing.apply(you, about, 8));
        say("hungry", "hungry|starving|breakfast|lunch|dinner", (you, sl, about) -> { if (!about.getInventory().add(new ItemStack(Items.BREAD, 2))) about.drop(new ItemStack(Items.BREAD, 2), false); });
        say("flowers", "flowers?", (you, sl, about) -> {
            for (int i = 0; i < 12; i++) {
                BlockPos at = about.blockPosition().offset(you.getRandom().nextInt(9) - 4, 0, you.getRandom().nextInt(9) - 4);
                var flower = (i % 2 == 0 ? Blocks.DANDELION : Blocks.POPPY).defaultBlockState();
                if (sl.mayInteract(you, at) && sl.getBlockState(at).isAir() && flower.canSurvive(sl, at)) sl.setBlockAndUpdate(at, flower);
            }
        });
    }

    private CarefulWhatYouSay() {}

    static void init() {}

    static void say(String id, String words, Happens happens) { WORDS.put(id, new Word(Pattern.compile("\\b(" + words + ")\\b"), happens)); }

    static void says(ServerPlayer you, String text) {
        if (!FoolPathway.isFool(you, 0) || !SWITCH.holds(you)) return;
        String said = text.toLowerCase(java.util.Locale.ROOT);
        long now = you.level().getServer().overworld().getGameTime();
        SAID.values().removeIf(until -> until <= now);
        for (Map.Entry<String, Word> one : WORDS.entrySet()) {
            if (!one.getValue().words.matcher(said).find() || SAID.putIfAbsent(you.getUUID() + one.getKey(), now + AGAIN) != null) continue;
            ServerPlayer about = about(you, said);
            Later.run(about.level(), THINKS, () -> {
                if (!you.isAlive() || !about.isAlive()) return;
                one.getValue().happens.now(you, about.level(), about);
                about.level().sendParticles(ParticleTypes.ENCHANT, about.getX(), about.getEyeY() + .6, about.getZ(), 12, .4, .3, .4, .1);
            });
        }
    }

    /** Whoever you have named, or the nearest friend, or you. */
    static ServerPlayer about(ServerPlayer you, String said) {
        for (ServerPlayer one : you.level().getServer().getPlayerList().getPlayers()) if (one != you && Pattern.compile("\\b" + Pattern.quote(one.getGameProfile().name().toLowerCase(java.util.Locale.ROOT)) + "\\b").matcher(said).find()) return one;
        LivingEntity near = null;
        if (!Pattern.compile("\\b(i|me|my)\\b").matcher(said).find()) for (ServerPlayer one : you.level().players())
            if (one != you && one.isAlive() && one.distanceTo(you) < 16 && net.lukario.circleofinevitability.combat.Spells.isFriend(you, one) && (near == null || one.distanceTo(you) < near.distanceTo(you))) near = one;
        return near instanceof ServerPlayer one ? one : you;
    }

    static void forget(UUID who) { SAID.keySet().removeIf(key -> key.startsWith(who.toString())); }

    static void stops() { SAID.clear(); }
}
