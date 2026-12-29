package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.black_emperor;

import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Zone;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Key 7, Order Hell (Sequence 0): for a minute, 64 blocks around you, your law is in force, and it contradicts itself. Every 15 seconds the
 * next pair is read out. Nobody can keep both laws of a pair, so everybody breaks one, unless they find the loophole that every pair has. One
 * more, once, in a static block (its tablet is the model "pair_<id>"):
 *
 *   LawPairs.add("sleep", "Nobody may sleep", "Nobody may be awake", (hell, one) -> isDreaming(one));      // who has found the way out
 */
public final class LawPairs {

    static final double RADIUS = 64;
    static final int LASTS = 1200, EACH = 300;
    static final float BREAKS = 25, BREAKS_PLAYER = 8, BREAKS_BOSS = 5, HEAVEN = .5f;
    static final String FIELD = "black_emperor_order_hell";

    @FunctionalInterface public interface WayOut { boolean found(Hell hell, LivingEntity one); }

    public record Pair(String id, String first, String second, WayOut loophole) {}

    /** One Order Hell that is in force. */
    public static final class Hell {
        public final LivingEntity you;
        public final ServerLevel sl;
        public final Vec3 center;
        final List<Pair> order;
        Pair now;
        float broken;

        private Hell(LivingEntity you, ServerLevel sl, List<Pair> order) {
            this.you = you;
            this.sl = sl;
            this.center = you.position();
            this.order = order;
        }
    }

    private static final List<Pair> ALL = new ArrayList<>();

    static List<Pair> all() { return List.copyOf(ALL); }
    private static final Map<UUID, Hell> HELLS = new HashMap<>();
    /** When somebody last struck another one than the Emperor, and when they last used an ability. */
    private static final Map<UUID, Long> STRUCK_ANOTHER = new HashMap<>(), CAST = new HashMap<>();

    public static Pair add(String id, String first, String second, WayOut loophole) {
        Pair pair = new Pair(id, first, second, loophole);
        ALL.add(pair);
        return pair;
    }

    static {
        add("move", "Nobody may move", "Nobody may stand still", (hell, one) -> one.isPassenger());
        add("strike", "Nobody may strike the Emperor", "Nobody may be idle", (hell, one) -> recently(STRUCK_ANOTHER, one, 80));
        add("magic", "No magic", "No steel", (hell, one) -> one.getMainHandItem().isEmpty() && one.getOffhandItem().isEmpty() && !recently(CAST, one, 80));
        add("look", "Nobody may look at him", "Nobody may look away", (hell, one) -> one.getItemBySlot(EquipmentSlot.HEAD).is(Items.CARVED_PUMPKIN));
        add("alone", "Nobody may be alone", "Nobody may gather", (hell, one) -> Spells.livingAround(one, hell.sl, one.position(), 6).stream().filter(other -> other != hell.you).count() == 1);
        add("ground", "Nobody may touch the ground", "Nobody may leave it", (hell, one) -> one.isInWater());
        add("wounded", "Nobody may be wounded", "Nobody may be well", (hell, one) -> one.getHealth() >= one.getMaxHealth() - .01f && one.getActiveEffects().stream().map(MobEffectInstance::getEffect).anyMatch(effect -> !effect.value().isBeneficial()));
        add("stay", "Nobody may stay", "Nobody may go", (hell, one) -> Math.abs(one.position().subtract(hell.center).horizontalDistance() - Zone.radiusOf(hell.you, FIELD)) < 1.5);
        add("kneel", "Nobody may kneel", "Nobody may stand upright", (hell, one) -> one.getPose() == Pose.SWIMMING);
    }

    private LawPairs() {}

    static void init() { Casts.addAnyCasterListener((caster, sl, cast) -> { if (!HELLS.isEmpty()) CAST.put(caster.getUUID(), caster.level().getGameTime()); }); }

    private static boolean recently(Map<UUID, Long> when, LivingEntity one, int ticks) { return one.level().getGameTime() - when.getOrDefault(one.getUUID(), -10000L) < ticks; }

    static AbilityWheel.Result orderHell(LivingEntity you, ServerLevel sl) {
        opens(you, sl, RADIUS, Lent.lasts(you, LASTS));
        return AbilityWheel.Result.DONE;
    }

    /** A mob reads them in a smaller place. */
    static void opens(LivingEntity you, ServerLevel sl, double radius, int lasts) {
        Zone.close(you, FIELD);
        List<Pair> order = new ArrayList<>(ALL);
        Collections.shuffle(order, new java.util.Random(sl.getRandom().nextLong()));
        Hell hell = new Hell(you, sl, order);
        HELLS.put(you.getUUID(), hell);
        BlackEmperorFx.at(sl, BlackEmperorModels.of("order_hell").glow().lifetime(100).fade(10, 20), hell.center.add(0, 6, 0), you.getYRot());
        BlackEmperorSounds.play(sl, hell.center, BlackEmperorSounds.KNEEL, 2f, .7f);
        Zone.at(hell.center, radius).height(40).depth(24).lasts(lasts).every(10)
                .onPulse(left -> beats(hell, lasts - left))
                .onEnd(() -> HELLS.remove(you.getUUID(), hell))
                .open(you, sl, FIELD);
        if (you instanceof Player player) HudTimer.show(player, FIELD, "Order Hell", lasts, BlackEmperorPathway.GOLD & 0xFFFFFF);
    }

    private static void beats(Hell hell, int age) {
        LivingEntity you = hell.you;
        Pair pair = hell.order.get(age / EACH % hell.order.size());
        if (pair != hell.now) reads(hell, pair);
        if (age % 20 >= 10 || age % EACH < 40) return;                     // two seconds to hear it
        double radius = Zone.radiusOf(you, FIELD);
        float broken = 0;
        for (LivingEntity one : Spells.enemiesAround(you, hell.sl, hell.center, radius)) {
            if (pair.loophole.found(hell, one)) {
                if (one instanceof ServerPlayer player) player.sendOverlayMessage(Component.literal("You have found the loophole.").withStyle(ChatFormatting.GOLD));
                continue;
            }
            float before = one.getHealth();
            Spells.strikeTrue(you, one, one instanceof Player ? BREAKS_PLAYER : Spells.isBoss(one) ? BREAKS_BOSS : BREAKS);
            broken += Math.max(0, before - Math.max(0, one.getHealth()));
        }
        if (broken <= 0) return;
        // for your side the same place is False Law Heaven
        List<LivingEntity> side = new ArrayList<>(Spells.alliesAround(you, hell.sl, hell.center, radius));
        if (!side.contains(you) && you.level() == hell.sl && you.position().distanceTo(hell.center) <= radius) side.add(you);
        for (LivingEntity one : side) {
            one.heal(broken * HEAVEN / side.size());
            BlackEmperorFx.around(hell.sl, BlackEmperorModels.of("false_heaven").glow().lifetime(16).fade(3, 6), one, .5);
        }
    }

    private static void reads(Hell hell, Pair pair) {
        hell.now = pair;
        BlackEmperorSounds.play(hell.sl, hell.center, BlackEmperorSounds.THROAT, 3f, .6f);
        Component law = Component.literal(pair.first + ". " + pair.second + ".").withStyle(ChatFormatting.GOLD);
        for (ServerPlayer player : hell.sl.players()) if (player.position().distanceTo(hell.center) <= RADIUS + 8) {
            player.sendSystemMessage(law);
            player.sendOverlayMessage(law);
            BlackEmperorFx.at(hell.sl, BlackEmperorModels.of("pair_" + pair.id).glow().lifetime(80).fade(6, 10), player.position().add(Spells.flatLook(player).scale(7)).add(0, 1.5, 0), player.getYRot() + 180);
        }
        Spells.sound(hell.sl, hell.center, SoundEvents.BELL_BLOCK, 2f, .5f);
    }

    /** Somebody has struck somebody. */
    static void struck(LivingEntity attacker, LivingEntity victim) {
        if (!HELLS.isEmpty() && !HELLS.containsKey(victim.getUUID())) STRUCK_ANOTHER.put(attacker.getUUID(), attacker.level().getGameTime());
    }

    static boolean isOpen(LivingEntity you) { return HELLS.containsKey(you.getUUID()); }

    static @org.jetbrains.annotations.Nullable Pair now(LivingEntity you) {
        Hell hell = HELLS.get(you.getUUID());
        return hell == null ? null : hell.now;
    }

    static void sweep(long now) {
        if (!HELLS.isEmpty()) return;
        STRUCK_ANOTHER.clear();
        CAST.clear();
    }

    static void stops() {
        HELLS.clear();
        STRUCK_ANOTHER.clear();
        CAST.clear();
    }
}
