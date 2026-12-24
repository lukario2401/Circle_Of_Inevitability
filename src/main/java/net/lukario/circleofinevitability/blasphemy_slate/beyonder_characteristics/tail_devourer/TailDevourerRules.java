package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.SoulCore;
import net.lukario.circleofinevitability.combat.Absence;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Key 7, Eat a Rule (Sequence 2) and Eat a Concept (from 1): look at the ground, choose from the menu, and the rule is gone within 48
 * blocks for everyone but you and your friends. Look at someone, and only they lose it, for twice as long. It lies in your Stomach until
 * the world takes it back; spat out, it is served back once. Digested, it stays away twice as long.
 *
 * What each one means: EatenRules (eight rules) and EatenConcepts (eight concepts), one block each. How a rule goes missing: combat/Absence.
 * Any creature can eat one: eat(caster, sl, "light", at, null). Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerRules implements TailDevourerPart {

    // =========================
    // Numbers
    // =========================
    static final int RULE_COST = 26000;
    static final double RADIUS = 48, RANGE = 32;
    /** How long it stays away, by Sequence (0, 1, 2 and weaker), and how much longer from one alone and when it is digested. */
    private static final int[] AWAY = {3600, 2400, 1200};
    static final int ALONE = 2;
    private static final String KEY = "eat_a_rule", CLOCK = "tail_devourer_rule_", MENU = "tail_devourer_rules";

    /** Everything on the menu, the rules first. */
    static final List<EatenRule> ALL = Stream.concat(EatenRules.RULES.stream(), EatenConcepts.CONCEPTS.stream()).toList();

    /** The morsel that each absence lies in the Stomach as. */
    private static final Map<Absence, Stomach.Morsel> HELD = new HashMap<>();

    @Override public void setUp() {
        EatenRules.setUp();
        EatenConcepts.setUp();
    }

    static @Nullable EatenRule byId(String id) {
        for (EatenRule rule : ALL) if (rule.id.equals(id)) return rule;
        return null;
    }

    // =========================
    // The cast
    // =========================

    static AbilityWheel.Result eatARule(ServerPlayer player, ServerLevel sl) {
        if (!hasRoom(player)) return TailDevourer.refuse(player, "Your Stomach is full of things that take their time.");
        LivingEntity only = Spells.aimEnemy(player, sl, TailDevourer.reach(player, RANGE));
        Vec3 at = only == null ? Spells.aimGround(player, sl, RANGE) : only.position();
        openMenu(player, sl, at, only, Beyonder.isCastingUnbound(player));
        return AbilityWheel.Result.FREE;                                            // paid when something is chosen
    }

    private static void openMenu(ServerPlayer player, ServerLevel sl, Vec3 at, @Nullable LivingEntity only, boolean free) {
        boolean concepts = TailDevourer.sequenceOf(player) <= TailDevourer.JUICES;
        AbilityList list = AbilityList.create(MENU).title(only == null ? "Which rule of the world do you eat?" : "What do you eat out of " + only.getName().getString() + "?")
                .hint(only == null ? "Gone within 48 blocks for " + minutes(length(player, false)) + ", for everyone but you and your friends."
                        : "Only they lose it, for " + minutes(length(player, true)) + ". Look at the ground to take it from everyone.");
        for (EatenRule rule : ALL) {
            Absence gone = Absence.find(rule.law, player);
            boolean locked = rule.concept && !concepts;
            list.row(rule.icon(), rule.name, locked ? "Concept \u00b7 Sequence 1" : gone != null ? "Eaten \u00b7 back in " + (gone.ticksLeft() + 19) / 20 + "s" : rule.concept ? "Concept" : "Rule")
                    .locked(locked).marked(gone != null).description("While it is eaten: " + rule.eaten + "\nServed back, once: " + rule.back);
        }
        list.onPick((picker, picks) -> { if (!picks.isEmpty()) chosen(picker, sl, ALL.get(picks.getFirst()), at, only, free); }).open(player);
    }

    private static String minutes(int ticks) {
        return ticks == 1200 ? "a minute" : ticks / 1200 + " minutes";
    }

    private static void chosen(ServerPlayer player, ServerLevel sl, EatenRule rule, Vec3 at, @Nullable LivingEntity only, boolean free) {
        if (!player.isAlive() || player.level() != sl) return;
        if (only != null && (!only.isAlive() || only.level() != sl)) {
            TailDevourer.refuse(player, "They are gone already.");
            return;
        }
        if (!free && SoulCore.getSpirituality(player) < Spells.costFor(player, RULE_COST)) {
            Spells.paySpirituality(player, RULE_COST);                              // takes nothing, only says so
            return;
        }
        if (!eat(player, sl, rule.id, at, only)) {
            TailDevourer.refuse(player, isGone(rule, player, sl, at, only) ? "It is not there any more. You have eaten it." : "Your Stomach has no room for it.");
            return;
        }
        if (free) return;
        Spells.paySpirituality(player, RULE_COST);
        TailDevourerHunger.pay(player, TailDevourer.FOOD.getOrDefault(KEY, 0));
    }

    // =========================
    // Eating one
    // =========================

    /**
     * The caster eats this rule: within RADIUS of 'at', or out of 'onlyOne' alone. It lies in their Stomach as a morsel if they have one.
     * False: nobody knows that rule, it is gone there already, or there is no room for it.
     */
    static boolean eat(LivingEntity caster, ServerLevel sl, String ruleId, Vec3 at, @Nullable LivingEntity onlyOne) {
        EatenRule rule = byId(ruleId);
        boolean keeps = Stomach.room(caster) > 0;
        if (rule == null || isGone(rule, caster, sl, at, onlyOne) || keeps && !hasRoom(caster)) return false;
        Absence gone = take(caster, sl, ruleId, at, RADIUS, onlyOne, length(caster, onlyOne != null));
        if (gone == null || gone.isOver()) return false;
        if (keeps) {
            Stomach.Morsel morsel = Morsels.rule(rule.id, rule.name, rule.rgb, new Eaten(rule, gone));
            HELD.put(gone, morsel);
            if (!Stomach.swallow(caster, morsel) || !caster.isAlive()) {
                HELD.remove(gone);
                gone.end();
                return false;
            }
        }
        if (onlyOne == null) TailDevourerFxHighest.ruleEaten(caster, sl, at, RADIUS, rule.id, rule.rgb);
        else TailDevourerFxHighest.ruleTaken(caster, onlyOne, sl, rule.id, rule.rgb);
        showClock(caster, rule, gone);
        tellWhoLostIt(rule, gone);
        return true;
    }

    /** The rule is missing for so long, and nobody holds it: no morsel, no picture of its own but what goes on while it is away. Null: no such rule. */
    static @Nullable Absence take(LivingEntity caster, ServerLevel sl, String ruleId, Vec3 at, double radius, @Nullable LivingEntity onlyOne, int ticks) {
        EatenRule rule = byId(ruleId);
        if (rule == null) return null;
        return onlyOne == null ? Absence.at(rule.law, caster, sl, at, radius, ticks) : Absence.of(rule.law, caster, onlyOne, ticks);
    }

    /** Serves a rule that this one has eaten, as Spit does. False: they hold none of that name, or it finds nobody. */
    static boolean serve(LivingEntity caster, ServerLevel sl, String ruleId, @Nullable LivingEntity target, Vec3 at) {
        EatenRule rule = byId(ruleId);
        Absence gone = rule == null ? null : Absence.find(rule.law, caster);
        Stomach.Morsel morsel = gone == null ? null : HELD.get(gone);
        return morsel != null && Stomach.spit(caster, sl, morsel, target, at, TailDevourerHunger.fury(caster));
    }

    /** How long it stays away: 1 minute at Sequence 2, 2 at 1, 3 at 0, and twice that from one alone. */
    static int length(LivingEntity caster, boolean alone) {
        return AWAY[Math.min(AWAY.length - 1, TailDevourer.sequenceOf(caster))] * (alone ? ALONE : 1);
    }

    /** The same mouth has eaten it there already. */
    private static boolean isGone(EatenRule rule, LivingEntity caster, ServerLevel sl, Vec3 at, @Nullable LivingEntity only) {
        Absence gone = Absence.find(rule.law, caster);
        return gone != null && (only != null ? gone.holds(only) : gone.covers(sl, at));
    }

    private static boolean hasRoom(LivingEntity one) {
        return Stomach.of(one).stream().filter(morsel -> morsel.kind.isStubborn()).count() < Stomach.room(one);
    }

    private static void tellWhoLostIt(EatenRule rule, Absence gone) {
        for (LivingEntity one : gone.held()) if (one instanceof Player player) Spells.tell(player, Component.literal(rule.felt));
    }

    static double shownRadius(Absence gone) {
        return gone.only() == null ? gone.radius() : gone.only().getBbWidth() / 2 + 0.6;
    }

    // =========================
    // In the Stomach
    // =========================

    /** A rule that somebody holds: what Spit, time and an emptied Stomach do with it. */
    private record Eaten(EatenRule rule, Absence gone) implements Morsels.Life {
        @Override public boolean spit(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel, @Nullable LivingEntity target, Vec3 at, float strength) {
            if (gone.isOver() || !rule.served.serve(owner, sl, gone, target, at, strength * TailDevourer.growth(owner, rule.sequence()))) return false;
            HELD.remove(gone);
            gone.end();
            TailDevourerFxHighest.ruleServed(owner, sl, at, rule.id, rule.rgb);
            return true;
        }

        /** The world waits twice as long. What was digested just as it went back changes nothing. */
        @Override public void digested(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel) {
            HELD.remove(gone);
            if (gone.ticksLeft() <= 2) return;
            gone.lengthen(gone.age() + gone.ticksLeft());
            showClock(owner, rule, gone);
            Spells.tell(owner, Component.literal(rule.name + ": digested. The world waits twice as long to have it back."));
        }

        @Override public void released(LivingEntity owner, ServerLevel sl, Stomach.Morsel morsel) {
            HELD.remove(gone);
            gone.end();
        }
    }

    /** The world has it back (called by its Law, however it ended). */
    static void returned(EatenRule rule, Absence gone) {
        LivingEntity owner = gone.owner();
        Stomach.Morsel morsel = HELD.remove(gone);
        if (morsel != null) Stomach.remove(owner, morsel);
        if (owner instanceof Player player) HudTimer.hide(player, CLOCK + rule.id);
        TailDevourerFxHighest.ruleReturns(gone.sl(), gone.centre(), rule.id, rule.rgb);
    }

    private static void showClock(LivingEntity owner, EatenRule rule, Absence gone) {
        if (owner instanceof Player player) HudTimer.show(player, CLOCK + rule.id, rule.name, gone.ticksLeft(), rule.rgb & 0xFFFFFF);
    }

    // =========================
    // Moments
    // =========================

    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        EatenRules.tick(player, sl);
    }

    @Override public void serverTick(long time) {
        EatenRules.serverTick();
        EatenConcepts.serverTick(time);
    }

    @Override public boolean attacked(LivingAttackEvent event) {
        return EatenRules.cutsThrough(event);
    }

    @Override public void clearState(Player player) {
        for (EatenRule rule : ALL) {
            Absence gone = Absence.find(rule.law, player);
            if (gone != null) gone.end();
        }
        EatenRules.forget(player);
        EatenConcepts.forget(player);
    }

    @Override public void leaves(ServerPlayer player) {
        clearState(player);
    }

    @Override public void stops() {
        HELD.clear();
        EatenRules.stops();
        EatenConcepts.stops();
    }

    /** What TailDevourerPart has no moment for. */
    @Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class RuleEvents {
        private RuleEvents() {}

        /** Here leads nowhere: not even a wooden door. */
        @SubscribeEvent
        public static boolean onEatenDoor(PlayerInteractEvent.RightClickBlock event) {
            if (!(event.getEntity() instanceof ServerPlayer player) || !EatenRules.PASSAGE.isMissing(player) || !(player.level().getBlockState(event.getPos()).getBlock() instanceof DoorBlock)) return false;
            Spells.tell(player, Component.literal("The door leads nowhere."));
            return true;
        }

        /** No storm where disasters have been eaten, but the eater's own. */
        @SubscribeEvent
        public static boolean onEatenLightning(EntityJoinLevelEvent event) {
            if (!(event.getEntity() instanceof LightningBolt bolt) || !(event.getLevel() instanceof ServerLevel sl)) return false;
            if (bolt.getCause() != null) return EatenConcepts.DISASTER.isMissing(bolt.getCause());
            return Absence.isMissing(EatenConcepts.DISASTER.law, sl, bolt.position());
        }
    }
}
