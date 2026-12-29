package net.lukario.circleofinevitability.advancing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Digestion;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.ritual.RitualTask;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Acting: living like your Pathway digests its potion faster. The rules are files in
 * data/NAMESPACE/circle_of_inevitability/acting/ (docs/ADVANCING.md); a Pathway without one digests at the usual speed.
 *
 * <p>A rule counts a Minecraft statistic. Every "count" of it gives "percent" digestion, then the rule rests for its cooldown.
 * For anything no statistic counts, call Digestion.add(player, percent) from the code that sees it happen.
 */
@Mod.EventBusSubscriber(modid = "circle_of_inevitability")
public record Acting(String pathway, List<Rule> rules) {
    public static final ResourceKey<Registry<Acting>> REGISTRY = PathwayFiles.registry("acting");
    private static final int CHECK_EVERY_TICKS = 20;
    private static final String TAG = "circle_of_inevitability_acting";

    public record Rule(String description, Stat<?> statistic, int count, float percent, int cooldownSeconds, List<RitualCondition> during) {
        static final Codec<Rule> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("description").forGetter(Rule::description),
                RitualTask.STAT.fieldOf("statistic").forGetter(Rule::statistic),
                Codec.intRange(1, 1_000_000).optionalFieldOf("count", 1).forGetter(Rule::count),
                Codec.floatRange(0, 100).fieldOf("percent").forGetter(Rule::percent),
                Codec.intRange(0, 86400).optionalFieldOf("cooldown_seconds", 60).forGetter(Rule::cooldownSeconds),
                RitualCondition.CODEC.listOf().optionalFieldOf("while", List.of()).forGetter(Rule::during)
        ).apply(i, Rule::new));
    }

    public static final Codec<Acting> CODEC = RecordCodecBuilder.create(i -> i.group(
            PathwayFiles.PATHWAY.fieldOf("pathway").forGetter(Acting::pathway),
            Rule.CODEC.listOf().fieldOf("rules").forGetter(Acting::rules)
    ).apply(i, Acting::new));

    public static List<Rule> rulesOf(ServerLevel level, String pathway) {
        List<Rule> rules = new ArrayList<>();
        level.registryAccess().lookupOrThrow(REGISTRY).stream().filter(file -> file.pathway().equals(pathway))
                .forEach(file -> rules.addAll(file.rules()));
        return rules;
    }

    @SubscribeEvent
    public static void onActingPlayerTick(TickEvent.PlayerTickEvent.Post event) {
        if (!(event.player() instanceof ServerPlayer player) || player.tickCount % CHECK_EVERY_TICKS != 0) return;
        for (Rule rule : rulesOf(player.level(), SoulCore.getPathway(player))) check(player, rule);
    }

    /** Counts what happened since the last look. True if the rule paid out. */
    static boolean check(ServerPlayer player, Rule rule) {
        CompoundTag all = player.getPersistentData().getCompoundOrEmpty(TAG);
        String key = rule.statistic().getName() + "/" + rule.description();
        int total = player.getStats().getValue(rule.statistic());
        long now = player.level().getGameTime();
        boolean known = all.contains(key);
        CompoundTag one = all.getCompoundOrEmpty(key);
        int since = known ? total - one.getIntOr("seen", total) : 0;     // the first look only remembers where it stands
        int done = one.getIntOr("done", 0);
        boolean paid = false;
        if (since > 0 && now >= one.getLongOr("ready", 0) && rule.during().stream().allMatch(c -> c.isMet(player, null))) {
            done += since;
            if (done >= rule.count()) {
                Digestion.add(player, rule.percent());
                one.putLong("ready", now + rule.cooldownSeconds() * 20L);
                done = 0;
                paid = true;
            }
        }
        if (known && since == 0) return false;
        one.putInt("seen", total);
        one.putInt("done", done);
        all.put(key, one);
        player.getPersistentData().put(TAG, all);
        return paid;
    }
}
