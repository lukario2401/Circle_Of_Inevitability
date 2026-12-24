package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import net.lukario.circleofinevitability.combat.HudCounter;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Stomach;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Traits;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Hunger and Appetite. The food bar has four states (Sated 14+, Hungry 7+, Ravenous 1+, Starving 0); in a fight it falls by 1 every
 * 5 seconds, faster with Appetite; outside one it stops at 6. What an ability asks for and the bar does not hold is bitten out of
 * the player: half a heart a point, a whole one from Sequence 4. Appetite is 1 for each thing kept for good.
 *
 * From Sequence 4 only feed(...) fills the bar: whatever else raises it (bread, a cake, a Saturation effect) is gone a tick later. So
 * everything this Pathway eats must go through feed, and plain food may still be eaten for its effects.
 *
 * On screen: the state (nothing while Hungry), the Appetite and the Stomach, by the hotbar. Sprinting while Ravenous is the player's own
 * game to allow: client/mixin/RavenousSprintMixin.
 */
final class TailDevourerHunger implements TailDevourerPart {

    enum State {
        SATED("Sated", 0xF2D9A0), HUNGRY("Hungry", 0xD0D0D0), RAVENOUS("Ravenous", 0xFF8A80), STARVING("Starving", 0xFF5050);

        final String label;
        final int rgb;

        State(String label, int rgb) {
            this.label = label;
            this.rgb = rgb;
        }

        String picture() {
            return TailDevourerFx.SMALL + "hunger_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    // =========================
    // Numbers
    // =========================

    static final int SATED_FROM = 14, HUNGRY_FROM = 7, RESTS_AT = 6, FULL = 20;
    static final float FURY = 1.4f;
    static final double LONGER = 2;

    /** Ticks after the last blow given or taken that still count as a fight, and in how many seconds of it a point is gone. */
    static final int FIGHT = 160, POINT_SECONDS = 5;
    /** Every so much Appetite makes hunger this much faster, up to this. */
    static final int APPETITE_STEP = 5;
    static final double FASTER = 0.1, FASTEST = 3;

    /** Half hearts for each point that is not there, and from Sequence 4. */
    static final float FLESH = 1, FLESH_HIGHER = 2;

    /** What food from this Pathway gives besides: saturation for each point. */
    static final float SATURATION = 0.6f;

    /** Losing yourself: from this Appetite, after so many seconds at zero, for so many. From this Sequence on it never happens. */
    static final int LOSES_AT = 10, LOSES_AFTER = 5, LOSES_SECONDS = 4, LOSES_NEVER_FROM = TailDevourer.JUICES;
    static final double MAD_REACH = 5;
    static final float MAD_BITE = 6;
    static final int MAD_FEEDS = 3;

    /** How many morsels the Stomach holds, by Sequence (0 to 5). */
    private static final int[] ROOM = {15, 12, 9, 7, 5, 3};
    private static final double SATED_DIGESTS = 2;

    private static final String APPETITE = "TailDevourerAppetite", OWNER = "tail_devourer_hunger";
    private static final String HUD_STATE = "tail_devourer_hunger", HUD_APPETITE = "tail_devourer_appetite", HUD_STOMACH = "tail_devourer_stomach";

    // =========================
    // State
    // =========================

    /** What is remembered of one player's belly. */
    private static final class Belly {
        /** The food bar and its saturation a tick ago (-1: not looked yet), and the parts of a point still owed either way. */
        int food = -1;
        float saturation, fed;
        double drained;
        long fight = Long.MIN_VALUE / 2;
        int starving, mad;
        State state;
        String appetiteShown = "", stomachShown = "", stateShown = "";
    }

    private static final Map<UUID, Belly> BELLIES = PlayerMap.untilLogout();

    private static Belly belly(Player player) {
        return BELLIES.computeIfAbsent(player.getUUID(), id -> new Belly());
    }

    @Override public void setUp() {
        Tastes.all();                                               // every taste and its traits are known before anyone logs in
        Fear.addImmunity(TailDevourerHunger::isRavenous);
        Resonance.addGain((speaker, listener) -> isRavenous(listener) ? 0 : 1);
        Stomach.rooms(one -> TailDevourer.isTailDevourer(one, TailDevourer.DEPRIVER) ? ROOM[Math.min(ROOM.length - 1, TailDevourer.sequenceOf(one))] : 0);
        Stomach.paces(one -> stateOf(one) == State.SATED ? SATED_DIGESTS : 1);
        Stomach.addListener((owner, sl, morsel, what) -> {
            if (owner instanceof ServerPlayer player && player.isAlive()) showStomach(player);
        });
    }

    // =========================
    // Asked by the abilities
    // =========================

    /** The state of this one. Only a player of this Pathway has one; everyone else, mobs too, is HUNGRY. */
    static State stateOf(LivingEntity one) {
        if (!(one instanceof Player player)) return State.HUNGRY;
        State state = state(player.getFoodData().getFoodLevel());
        return state == State.HUNGRY || TailDevourer.isTailDevourer(player, TailDevourer.TRAMP) ? state : State.HUNGRY;
    }

    static State state(int food) {
        return food >= SATED_FROM ? State.SATED : food >= HUNGRY_FROM ? State.HUNGRY : food > 0 ? State.RAVENOUS : State.STARVING;
    }

    /** Ravenous or Starving: no fear, charm, taunt or persuasion takes hold. */
    static boolean isRavenous(LivingEntity one) {
        State state = stateOf(one);
        return state == State.RAVENOUS || state == State.STARVING;
    }

    /** 1, or 1.4 while Ravenous or Starving. Inside TailDevourer.might: do not multiply again. */
    static float fury(LivingEntity one) {
        return isRavenous(one) ? FURY : 1f;
    }

    /** 0, or 2 blocks while Ravenous or Starving. */
    static double longer(LivingEntity one) {
        return isRavenous(one) ? LONGER : 0;
    }

    /** Food points from what this Pathway eats (bites, morsels, dishes). Works from Sequence 4 on too, where plain food does not. Mobs: heals 1 for each. */
    static void feed(LivingEntity one, float points) {
        if (points <= 0 || one.level().isClientSide()) return;
        if (!(one instanceof Player player)) {
            one.heal(points);
            return;
        }
        Belly belly = belly(player);
        belly.fed += points;
        int whole = (int) (belly.fed + 1.0E-4f);
        belly.fed = Math.max(0, belly.fed - whole);
        FoodData food = player.getFoodData();
        setFood(player, food.getFoodLevel() + whole, food.getSaturationLevel() + whole * SATURATION);
    }

    /** The food bar is full (Finish the Plate, a whole place). */
    static void fill(LivingEntity one) {
        feed(one, FULL);
    }

    /** False from Sequence 4: plain food does nothing for the bar (its effects, and Binge's extra hearts, are as ever). */
    static boolean plainFoodFills(LivingEntity one) {
        return !TailDevourer.isTailDevourer(one, TailDevourer.SEA_MONSTER);
    }

    /** Takes food points; what is missing is paid in health (never the last half heart). Mobs pay nothing. */
    static void pay(LivingEntity one, float points) {
        if (points <= 0 || !(one instanceof ServerPlayer player) || player.getAbilities().instabuild || player.isSpectator()) return;
        int due = Math.round(points), there = player.getFoodData().getFoodLevel(), taken = Math.min(due, there);
        if (taken > 0) setFood(player, there - taken, player.getFoodData().getSaturationLevel());
        int missing = due - taken;
        if (missing <= 0) return;
        float flesh = missing * (TailDevourer.sequenceOf(player) <= TailDevourer.SEA_MONSTER ? FLESH_HIGHER : FLESH);
        player.setHealth(Math.max(Math.min(1, player.getHealth()), player.getHealth() - flesh));
        TailDevourerFx.starvingBite(player, player.level());
    }

    /** How many things this player has eaten for good. */
    static int appetite(Player player) {
        return kept(player).getIntOr(APPETITE, 0);
    }

    /** One more (or, with a minus, one less) thing eaten for good. Saved, kept through death. */
    static void addAppetite(ServerPlayer player, int amount) {
        CompoundTag kept = kept(player);
        kept.putInt(APPETITE, Math.max(0, kept.getIntOr(APPETITE, 0) + amount));
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
        showAppetite(player);
    }

    private static CompoundTag kept(Player player) {
        return player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
    }

    /** How many times as fast hunger comes in a fight. */
    static double pace(Player player) {
        return pace(appetite(player)) * (1 + Traits.strength(player, TasteTraits.HOLLOW));
    }

    static double pace(int appetite) {
        return Math.min(FASTEST, 1 + FASTER * (appetite / APPETITE_STEP));
    }

    /** They struck a foe or were struck by one a moment ago. */
    static boolean isFighting(Player player) {
        Belly belly = BELLIES.get(player.getUUID());
        return belly != null && player.level().getGameTime() - belly.fight <= FIGHT;
    }

    /** Are they biting whatever is nearest right now? */
    static boolean hasLostItself(Player player) {
        Belly belly = BELLIES.get(player.getUUID());
        return belly != null && belly.mad > 0;
    }

    // =========================
    // The bar
    // =========================

    private static void setFood(Player player, int level, float saturation) {
        FoodData food = player.getFoodData();
        food.setFoodLevel(Math.clamp(level, 0, FULL));
        food.setSaturation(Math.clamp(saturation, 0, food.getFoodLevel()));
        remember(belly(player), food);
    }

    private static void remember(Belly belly, FoodData food) {
        belly.food = food.getFoodLevel();
        belly.saturation = food.getSaturationLevel();
    }

    /**
     * What the bar may be now, when it was 'before' a tick ago and nothing of this Pathway touched it: plain food does not fill it
     * from Sequence 4, and outside a fight it does not fall under 6 by itself.
     */
    static int allowed(int before, int now, boolean plainFoodFills, boolean fighting) {
        if (now > before) return plainFoodFills ? now : before;
        return fighting || now >= RESTS_AT ? now : Math.max(now, Math.min(before, RESTS_AT));
    }

    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        Belly belly = belly(player);
        FoodData food = player.getFoodData();
        if (belly.food >= 0 && !player.getAbilities().instabuild && food.getFoodLevel() != belly.food) {
            boolean fills = sl.getDifficulty() == Difficulty.PEACEFUL || plainFoodFills(player);
            int allowed = allowed(belly.food, food.getFoodLevel(), fills, isFighting(player));
            if (allowed != food.getFoodLevel()) {
                boolean ate = food.getFoodLevel() > allowed;
                food.setFoodLevel(allowed);
                food.setSaturation(Math.min(ate ? belly.saturation : food.getSaturationLevel(), allowed));
            }
        }
        remember(belly, food);
    }

    @Override public void second(ServerPlayer player, ServerLevel sl) {
        Belly belly = belly(player);
        if (!player.getAbilities().instabuild && !player.isSpectator() && player.isAlive()) {
            if (isFighting(player)) drain(player, belly);
            starve(player, sl, belly);
        }
        State state = stateOf(player);
        if (state != belly.state) {
            if (belly.state != null) TailDevourerFx.hungerState(player, state);
            belly.state = state;
        }
        showState(player, state);
        showAppetite(player);
        showStomach(player);
    }

    /** One second of a fight. */
    private static void drain(ServerPlayer player, Belly belly) {
        belly.drained += pace(player) / POINT_SECONDS;
        int points = (int) (belly.drained + 1.0E-6);
        if (points <= 0) return;
        belly.drained -= points;
        setFood(player, player.getFoodData().getFoodLevel() - points, player.getFoodData().getSaturationLevel());
    }

    /** Every blow between one of them and a foe makes it a fight. */
    @Override public void hurt(LivingHurtEvent event) {
        LivingEntity struck = event.getEntity();
        if (!(event.getSource().getEntity() instanceof LivingEntity by) || by == struck) return;
        fights(struck, by);
        fights(by, struck);
    }

    private static void fights(LivingEntity one, LivingEntity other) {
        if (one instanceof ServerPlayer player && TailDevourer.isTailDevourer(player, TailDevourer.TRAMP) && Spells.isFoe(player, other) && !Spells.isFriend(player, other))
            belly(player).fight = player.level().getGameTime();
    }

    // =========================
    // Losing yourself
    // =========================

    /** One second: at zero for long enough, a greedy one loses itself. */
    static void starve(ServerPlayer player, ServerLevel sl) {
        starve(player, sl, belly(player));
    }

    private static void starve(ServerPlayer player, ServerLevel sl, Belly belly) {
        if (belly.mad > 0) {
            belly.mad--;
            bitesNearest(player, sl);
            return;
        }
        belly.starving = player.getFoodData().getFoodLevel() <= 0 ? belly.starving + 1 : 0;
        if (belly.starving < LOSES_AFTER || appetite(player) < LOSES_AT || TailDevourer.sequenceOf(player) <= LOSES_NEVER_FROM) return;
        belly.starving = 0;
        belly.mad = LOSES_SECONDS - 1;
        Root.applyOwned(player, OWNER, LOSES_SECONDS * 20, Set.of(RootRestriction.ABILITIES, RootRestriction.USE_ITEMS));
        TailDevourerFx.losesItself(player, sl, LOSES_SECONDS * 20);
        Spells.tell(player, Component.literal("You lose yourself. There is only the hunger."));
        bitesNearest(player, sl);
    }

    /** Friend or foe: whoever is nearest. */
    private static void bitesNearest(ServerPlayer player, ServerLevel sl) {
        double reach = MAD_REACH + longer(player);
        LivingEntity nearest = Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach), one -> canBeBitten(player, one)
                && one.distanceToSqr(player) <= reach * reach), player);
        if (nearest == null) return;
        Vec3 way = nearest.position().subtract(player.position()).multiply(1, 0, 1);
        if (way.lengthSqr() > 2.25) {
            way = way.normalize().scale(0.7);
            player.setDeltaMovement(way.x, 0.15, way.z);
            player.hurtMarked = true;
        }
        TailDevourerFx.bite(player, nearest, sl);
        float before = nearest.getHealth();
        Spells.strike(player, nearest, MAD_BITE * TailDevourer.might(player, TailDevourer.GLUTTON));
        float bitten = before - nearest.getHealth();
        if (bitten <= 0) return;
        player.heal(bitten / 2);
        feed(player, MAD_FEEDS);
        TailDevourerGlutton.bitten(player, nearest, sl);
    }

    private static boolean canBeBitten(ServerPlayer player, LivingEntity one) {
        return one != player && one.isAlive() && !one.isSpectator() && !(one instanceof ArmorStand) && !(one instanceof Player other && other.isCreative())
                && !one.isInvulnerable() && player.hasLineOfSight(one);
    }

    // =========================
    // On screen
    // =========================

    private static void showState(ServerPlayer player, State state) {
        Belly belly = belly(player);
        if (belly.stateShown.equals(state.label)) return;
        belly.stateShown = state.label;
        if (state == State.HUNGRY) HudCounter.hide(player, HUD_STATE);
        else HudCounter.show(player, HUD_STATE, state.picture(), state.label, 0, HudCounter.COLOUR_ONLY, state.rgb);
    }

    private static void showAppetite(ServerPlayer player) {
        Belly belly = belly(player);
        int appetite = appetite(player);
        String shows = appetite == 0 ? "" : String.valueOf(appetite);
        if (belly.appetiteShown.equals(shows)) return;
        belly.appetiteShown = shows;
        if (appetite == 0) HudCounter.hide(player, HUD_APPETITE);
        else HudCounter.show(player, HUD_APPETITE, TailDevourerFx.SMALL + "appetite", "Appetite", appetite, 0, TailDevourerFx.WINE & 0xFFFFFF);
    }

    /** How full it is, with the picture and the name of the newest morsel: the one that Spit would throw. */
    private static void showStomach(ServerPlayer player) {
        Belly belly = belly(player);
        int room = Stomach.room(player);
        var inside = Stomach.of(player);
        Stomach.Morsel newest = inside.isEmpty() ? null : inside.getLast();
        String shows = room == 0 || newest == null ? "" : inside.size() + "/" + room + " " + newest.id;
        if (belly.stomachShown.equals(shows)) return;
        belly.stomachShown = shows;
        if (shows.isEmpty()) HudCounter.hide(player, HUD_STOMACH);
        else HudCounter.show(player, HUD_STOMACH, Morsels.icon(newest), newest.name, inside.size(), room, newest.rgb & 0xFFFFFF);
    }

    /** Whoever has left the Pathway: the counters go with it. */
    @Override public void serverTick(long time) {
        if (time % 20 != 0 || BELLIES.isEmpty()) return;
        var server = ServerLifecycleHooks.getCurrentServer();
        for (UUID id : List.copyOf(BELLIES.keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null && !TailDevourer.isTailDevourer(player, TailDevourer.TRAMP)) clearState(player);
        }
    }

    @Override public void clearState(Player player) {
        BELLIES.remove(player.getUUID());
        Root.removeOwned(player, OWNER);
        for (String counter : new String[]{HUD_STATE, HUD_APPETITE, HUD_STOMACH}) HudCounter.hide(player, counter);
    }

    @Override public void stops() {
        BELLIES.clear();
    }
}
