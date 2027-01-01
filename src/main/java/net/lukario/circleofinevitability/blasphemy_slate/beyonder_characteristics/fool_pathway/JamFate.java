package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.MobLoot;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Unspoken;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.status.Cleansing;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Jam Fate: what becomes far more or far less likely. The kinds are FateFx.Jam; each is asked for where the world rolls that die (FoolEvents). */
final class JamFate {

    static final int TICKS = 400, STRIKES_EVERY = 80;
    static final double REACH = 32, AROUND = 16, LOOT = 32;
    static final float BOLT = 20, CRITICAL = 1.5f;

    private record Jammed(FateFx.Jam jam, LivingEntity by, long until, boolean stays) {}
    private static final Map<UUID, List<Jammed>> ON = new HashMap<>();
    static final Map<FateFx.Jam, String> SAYS = new EnumMap<>(FateFx.Jam.class);

    static {
        SAYS.put(FateFx.Jam.HITS, "Look at an enemy: three of four of its blows and shots miss. At a friend or nobody: every blow is critical.");
        SAYS.put(FateFx.Jam.WORKS, "Every second ability this enemy begins fails.");
        SAYS.put(FateFx.Jam.HOLDS, "Its armour and weapon wear out ten times as fast. A player's never break.");
        SAYS.put(FateFx.Jam.ENDS_WELL, "The next blow that would kill this friend, or you, just misses.");
        SAYS.put(FateFx.Jam.WORTH_IT, "Whatever dies near you leaves the rarest thing it can leave.");
        SAYS.put(FateFx.Jam.STRUCK, "Lightning finds this enemy every four seconds.");
        Cleansing.addListener(who -> { if (ON.get(who.getUUID()) instanceof List<Jammed> all) all.removeIf(one -> !one.stays); });
        Casts.addAnyCasterListener((caster, sl, cast) -> { if (has(caster, FateFx.Jam.WORKS) && Unspoken.left(caster) == 0) Unspoken.next(caster, 1, TICKS, 1, (who, ability) -> FateFx.jammed(Eyes.all(sl), who)); });
    }

    private JamFate() {}

    static void init() {}

    /** Whose bad luck it is: these need an enemy. */
    private static boolean harms(FateFx.Jam jam) { return jam == FateFx.Jam.WORKS || jam == FateFx.Jam.HOLDS || jam == FateFx.Jam.STRUCK; }

    static void choose(ServerPlayer player) {
        String chosen = Kept.chosen(player, "jam_fate", "hits");
        AbilityList list = AbilityList.create("fool_jam").title("What shall be jammed?").maxPicks(FoolPathway.sequenceOf(player) <= 1 ? 2 : 1).confirmLabel("Jam");
        for (FateFx.Jam one : FateFx.Jam.values()) list.row(FoolPathway.icon("jam_" + one.id), one.title, "").description(SAYS.get(one)).marked(List.of(chosen.split(",")).contains(one.id));
        list.onPick((you, picks) -> {
            List<String> ids = new ArrayList<>();
            for (int pick : picks) if (pick >= 0) ids.add(FateFx.Jam.values()[pick].id);
            if (ids.isEmpty()) return;
            Kept.choose(you, "jam_fate", String.join(",", ids));
            FoolPathway.fire(you, "jam_fate");
        }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = FoolPathway.sequenceOf(player);
        double reach = FoolPathway.grownReach(player, 2, REACH);
        LivingEntity enemy = Spells.aimEnemy(player, sl, reach), friend = Spells.aimAlly(player, sl, reach);
        boolean done = false;
        for (String id : Kept.chosen(player, "jam_fate", "hits").split(",")) for (FateFx.Jam jam : FateFx.Jam.values()) if (jam.id.equals(id)) {
            LivingEntity target = harms(jam) || jam == FateFx.Jam.HITS && enemy != null ? enemy : jam == FateFx.Jam.WORTH_IT || friend == null ? player : friend;
            if (target == null) continue;
            String tug = target == enemy ? FoolMatchups.tugOfWar(player, target) : null;
            if (tug != null) return done ? AbilityWheel.Result.DONE : FoolPathway.refuse(player, tug);
            done = true;
            List<LivingEntity> all = new ArrayList<>(List.of(target));
            if (sequence == 0) for (LivingEntity one : target == enemy ? FoolPathway.foes(player, sl, target.position(), AROUND) : Spells.alliesAround(player, sl, target.position(), AROUND)) if (!all.contains(one)) all.add(one);
            for (LivingEntity one : all) jams(player, one, jam);
        }
        return done ? AbilityWheel.Result.DONE : FoolPathway.refuse(player, "Look at an enemy");
    }

    static void jams(LivingEntity you, LivingEntity target, FateFx.Jam jam) {
        if (!(target.level() instanceof ServerLevel sl)) return;
        int ticks = FoolPathway.grownTime(you, 2, TICKS);
        List<Jammed> on = ON.computeIfAbsent(target.getUUID(), id -> new ArrayList<>());
        on.removeIf(one -> one.jam == jam);
        on.add(new Jammed(jam, you, sl.getGameTime() + ticks, FoolPathway.sequenceOf(you) <= 1));
        FateFx.jams(Eyes.all(sl), target, jam, ticks, FoolPathway.tag("jam_" + jam.id, target));
    }

    private static @Nullable Jammed on(@Nullable LivingEntity who, FateFx.Jam jam) {
        if (who == null || ON.isEmpty()) return null;
        for (Jammed one : ON.getOrDefault(who.getUUID(), List.of())) if (one.jam == jam && one.until > who.level().getGameTime()) return one;
        return null;
    }

    static boolean has(@Nullable LivingEntity who, FateFx.Jam jam) { return on(who, jam) != null; }

    /** Three of four blows and shots of a jammed enemy go past. */
    static boolean misses(LivingEntity attacker, LivingEntity victim) {
        Jammed jammed = on(attacker, FateFx.Jam.HITS);
        if (jammed == null || !Spells.isEnemy(jammed.by, attacker) || attacker.getRandom().nextInt(4) == 0) return false;
        FateFx.jammed(Eyes.all((ServerLevel) victim.level()), attacker);
        return true;
    }

    /** What a blow of theirs is worth: every one is critical for whoever is on your side. */
    static float times(LivingEntity attacker) { return on(attacker, FateFx.Jam.HITS) instanceof Jammed jammed && !Spells.isEnemy(jammed.by, attacker) ? CRITICAL : 1; }

    /** What it wears and holds wears out ten times as fast. A player's things stay at their last use. */
    static void wears(LivingEntity who, EquipmentSlot... slots) {
        if (!has(who, FateFx.Jam.HOLDS)) return;
        for (EquipmentSlot slot : slots) {
            ItemStack stack = who.getItemBySlot(slot);
            if (!stack.isDamageableItem()) continue;
            int now = stack.getDamageValue() + 9 * Math.max(1, stack.getMaxDamage() / 250);
            if (now < stack.getMaxDamage()) stack.setDamageValue(now);
            else if (who instanceof Player) stack.setDamageValue(stack.getMaxDamage() - 1);
            else {
                who.setItemSlot(slot, ItemStack.EMPTY);
                FateFx.jammed(Eyes.all((ServerLevel) who.level()), who);
            }
        }
    }

    /** The blow that would have killed them just misses, once. */
    static boolean endsWell(LivingEntity who) {
        Jammed jammed = on(who, FateFx.Jam.ENDS_WELL);
        if (jammed == null) return false;
        ON.get(who.getUUID()).remove(jammed);
        FateFx.jammed(Eyes.all((ServerLevel) who.level()), who);
        return true;
    }

    /** What dies near you leaves the rarest thing it can leave as well. */
    static ItemStack worthIt(LivingEntity died, ServerLevel sl) {
        if (!(died instanceof Mob mob)) return ItemStack.EMPTY;
        for (ServerPlayer you : sl.players()) if (has(you, FateFx.Jam.WORTH_IT) && you.distanceTo(died) <= LOOT) {
            Map<Item, Integer> times = new HashMap<>();
            Map<Item, ItemStack> one = new HashMap<>();
            for (int i = 0; i < 40; i++) for (ItemStack stack : MobLoot.roll(mob, sl, you)) {
                times.merge(stack.getItem(), 1, Integer::sum);
                one.putIfAbsent(stack.getItem(), stack);
            }
            Item rarest = times.keySet().stream().min(Comparator.<Item>comparingInt(item -> -one.get(item).getRarity().ordinal()).thenComparingInt(times::get)).orElse(null);
            if (rarest == null) return ItemStack.EMPTY;
            FateFx.jammed(Eyes.all(sl), died);
            return one.get(rarest);
        }
        return ItemStack.EMPTY;
    }

    static void tick(MinecraftServer server, long time) {
        if (ON.isEmpty() || time % 20 != 0) return;
        for (var entry : List.copyOf(ON.entrySet())) {
            LivingEntity who = null;
            for (ServerLevel sl : server.getAllLevels()) if (sl.getEntity(entry.getKey()) instanceof LivingEntity one) who = one;
            if (who == null || !who.isAlive()) {
                ON.remove(entry.getKey());
                continue;
            }
            long now = who.level().getGameTime();
            entry.getValue().removeIf(one -> one.until <= now);
            if (entry.getValue().isEmpty()) ON.remove(entry.getKey());
            Jammed bolt = on(who, FateFx.Jam.STRUCK);
            if (bolt != null && time % STRIKES_EVERY == 0) strikes(bolt.by, who, FoolPathway.grown(bolt.by, 2, BOLT));
        }
    }

    /** Lightning that hurts nobody else and sets nothing on fire. */
    static void strikes(LivingEntity you, LivingEntity target, float damage) {
        ServerLevel sl = (ServerLevel) target.level();
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(sl, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.setVisualOnly(true);
            bolt.snapTo(target.position());
            sl.addFreshEntity(bolt);
        }
        FoolPathway.strikeFlat(you, target, damage, FoolPathway.How.THROUGH);
    }

    static void forget(UUID who) { ON.remove(who); }

    static void stops() { ON.clear(); }
}
