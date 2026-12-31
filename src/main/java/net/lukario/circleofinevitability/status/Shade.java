package net.lukario.circleofinevitability.status;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.ritual.Worship;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * Shade: how gray a creature is, 0 to 100. 0 stands fully in the light or fully in the dark; 100 lives in the gray,
 * where everything has a price. The grayer, the cheaper and surer a deal with it (the Chaos Mist pathway).
 *
 *   int shade = Shade.of(entity);                 // what it is by nature, plus what deals did to it
 *   Shade.raise(entity, Shade.PER_DEAL);          // it took a deal: grayer, and it stays so (saved, kept through death)
 *   Shade.priceScale(shade)                       // x1.5 at 0, x1 at 50, x0.5 at 100
 *   Shade.addRule(e -> e is a saint ? 5 : Shade.UNKNOWN);    // your own creatures: the first rule that knows it wins
 *
 * A Pathway's own shade is one line in PATHWAYS. Guide: docs/pathways/chaos_mist/CHAOS_MIST.md.
 */
public final class Shade {

    public static final int UNKNOWN = -1;
    /** What one deal adds for good. */
    public static final int PER_DEAL = 10;
    /** Friendship with a deity from which someone counts as devout. */
    public static final int DEVOUT_FRIENDSHIP = 20;
    static final int DEVOUT = 10, CORRUPTED = 20, MINDLESS = 40, MIDDLE = 50, GRAY = 80;

    /** Pathways that stand further to one side than most (every other Beyonder is MIDDLE). */
    private static final Map<String, Integer> PATHWAYS = Map.of(
            "Sun", DEVOUT, "Twilight Giant", DEVOUT, "Justiciar", 30,
            "Hanged Man", CORRUPTED, "Profane Presbyter", CORRUPTED, "Chained", CORRUPTED, "Abyss", CORRUPTED,
            "Fool", 60, "Miracle Invoker", 60, "Chaos Mist", 90);

    private static final String KEY = "circle_of_inevitability_shade";
    private static final List<ToIntFunction<LivingEntity>> RULES = new ArrayList<>();

    private Shade() {}

    /** Your own creatures: return UNKNOWN for what the rule does not know. */
    public static void addRule(ToIntFunction<LivingEntity> rule) {
        RULES.add(rule);
    }

    public static int of(LivingEntity entity) {
        return Math.clamp(nature(entity) + kept(entity).getIntOr(KEY, 0), 0, 100);
    }

    /** Its Shade before any deal. */
    public static int nature(LivingEntity entity) {
        for (ToIntFunction<LivingEntity> rule : RULES) {
            int known = rule.applyAsInt(entity);
            if (known != UNKNOWN) return known;
        }
        if (entity instanceof ServerPlayer player && Worship.friendshipOf(player) >= DEVOUT_FRIENDSHIP) return DEVOUT;
        if (Beyonders.isBeyonder(entity)) return PATHWAYS.getOrDefault(Beyonders.pathwayOf(entity), MIDDLE);
        if (entity instanceof AbstractPiglin || entity instanceof WanderingTrader || entity instanceof AbstractIllager
                || entity instanceof Witch) return GRAY;
        if (entity instanceof AbstractVillager || entity instanceof EnderMan) return MIDDLE;
        if (entity instanceof Enemy) return MINDLESS;
        return entity instanceof Animal ? MINDLESS : MIDDLE;
    }

    /** Moves it toward the gray (or back, below 0) for good. */
    public static void raise(LivingEntity entity, int amount) {
        edit(entity, tag -> tag.putInt(KEY, Math.clamp(tag.getIntOr(KEY, 0) + amount, -100, 100)));
    }

    /** What its Shade does to a price. */
    public static double priceScale(int shade) {
        return 1.5 - Math.clamp(shade, 0, 100) / 100.0;
    }

    /** "a clear soul", "gray", ... for a reading. */
    public static String word(int shade) {
        return shade < 20 ? "unshaded" : shade < 45 ? "pale" : shade < 65 ? "half gray" : shade < 85 ? "gray" : "lives in the gray";
    }

    // what is kept with a creature: a player's survives death (PlayerPersisted)

    static CompoundTag kept(LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        return entity instanceof net.minecraft.world.entity.player.Player
                ? data.getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG) : data;
    }

    static void edit(LivingEntity entity, java.util.function.Consumer<CompoundTag> change) {
        CompoundTag tag = kept(entity);
        change.accept(tag);
        if (entity instanceof net.minecraft.world.entity.player.Player)
            entity.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, tag);
    }
}
