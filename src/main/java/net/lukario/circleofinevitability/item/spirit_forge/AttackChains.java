package net.lukario.circleofinevitability.item.spirit_forge;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Physique;
import net.lukario.circleofinevitability.combat.AirSwings;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.network.CForgedSwingPacket;
import net.lukario.circleofinevitability.network.PacketHandler;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Each forged weapon's own chain of attacks, asleep and awake, whatever the Pathway. A click starts a step of the chain;
 * the blow lands some ticks later, when the blade gets there:
 *
 *   click (somebody, the air, a block) -> begin: the next step, its trail, its swing for everyone who sees it
 *   'impact' ticks later               -> land: who was clicked if still in reach, else who the crosshair is on, is hit
 *                                         through player.attack, so each Pathway's AttackEntityEvent, hurt effects and combo
 *                                         run on top; the others in the arc are hit through SpiritWeapons.strike
 *
 * A new chain is a line for each step in CHAINS and a swing for each in client/animation/SpiritForgeSwings (docs/SPIRIT_FORGE.md).
 * The table is common code: the client picks its swings by it (client/animation/SwingRules).
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AttackChains {

    /**
     * @param swing  id of its swing animation
     * @param ticks  how long that swing is
     * @param impact the blow lands this many ticks after the click
     * @param arc    degrees in front of the player in which others are hit too (0: only the one aimed at, 360: all around)
     * @param share  of a full hit, for the one aimed at
     * @param others of a full hit, for everybody else in the arc
     */
    public record Step(String swing, int ticks, int impact, float arc, float share, float others) {}

    /** Ticks without a swing until a chain starts over. */
    public static final int RESET = 40;
    /** A click this many ticks before the blow lands makes it land at once and starts the next step; an earlier one is dropped. */
    public static final int CUT = 2;
    /** What ticksSinceSwing says when there was no swing before. */
    public static final long NEVER = 1_000_000;

    public static final Map<WeaponType, List<Step>> CHAINS = new EnumMap<>(WeaponType.class);

    static {
        //                                   swing           ticks impact arc share others
        CHAINS.put(WeaponType.DAGGER, List.of(
                new Step("spirit_dagger_1",  9, 2,   0, 1, 0),
                new Step("spirit_dagger_2",  9, 2,   0, 1, 0),
                new Step("spirit_dagger_3",  9, 2,   0, 1, 0),
                new Step("spirit_dagger_4",  9, 2,   0, 1, 0),
                new Step("spirit_dagger_5", 11, 2,   0, 1, 0)));
        CHAINS.put(WeaponType.SWORD, List.of(
                new Step("spirit_sword_1",  15, 3, 110, 1, .5f),
                new Step("spirit_sword_2",  15, 3, 110, 1, .5f),
                new Step("spirit_sword_3",  15, 3, 110, 1, .5f),
                new Step("spirit_sword_4",  18, 4, 360, 1, .75f)));
        CHAINS.put(WeaponType.RAPIER, List.of(
                new Step("spirit_rapier_1", 11, 2,   0, 1, 0),
                new Step("spirit_rapier_2", 11, 2,   0, 1, 0),
                new Step("spirit_rapier_3", 13, 2,   0, 1, 0)));
        CHAINS.put(WeaponType.KATANA, List.of(
                new Step("spirit_katana_1", 16, 2,   0, 1, 0),
                new Step("spirit_katana_2", 16, 3,   0, 1, 0),
                new Step("spirit_katana_3", 16, 3,   0, 1, 0),
                new Step("spirit_katana_4", 18, 3,   0, 1, 0)));
        CHAINS.put(WeaponType.SCYTHE, List.of(
                new Step("spirit_scythe_1", 24, 6, 180, 1, 1),
                new Step("spirit_scythe_2", 24, 6, 180, 1, 1),
                new Step("spirit_scythe_3", 28, 6, 180, 1, 1)));
        CHAINS.put(WeaponType.SPEAR, List.of(
                new Step("spirit_spear_1",  19, 4,   0, 1, 0),
                new Step("spirit_spear_2",  19, 4,   0, 1, 0),
                new Step("spirit_spear_3",  19, 4,   0, 1, 0),
                new Step("spirit_spear_4",  23, 5, 150, 1, .5f)));
        // thrown, not swung: a click is Shurikens.burst, this line is only its swing
        CHAINS.put(WeaponType.SHURIKEN, List.of(
                new Step("spirit_shuriken_1", 10, 2,   0, 1, 0)));
        SpiritWeapons.chainsLeadSwings = true;
        AirSwings.on(player -> begin(player, null));        // (this class is loaded at start, by its event listeners)
    }

    /** Past its reach the one who was clicked may have stepped back this far by the time the blade arrives. */
    private static final double LEEWAY = 1.5;
    /** Further round than this from where you look now, the blade does not get to the one you clicked. */
    private static final double BEHIND = 100;
    /** How far beside the crosshair somebody may stand when the click was not on them. */
    private static final double AIM_GROW = .15;
    /** Weaker swings hit only the one aimed at (vanilla asks .9 of a sweep; a fast chain would hardly ever get there). */
    private static final float ARC_CHARGE = .4f;
    /** From this charge a blow also lands inside the half second in which the same player's last hit protects its target. */
    private static final float AGAIN_CHARGE = .6f;
    /** A click at a block starts a step only this charged: digging makes one at every block. */
    private static final float BLOCK_CHARGE = .8f;
    /** This long after the last swing the click is fully charged, whatever the clock below says. */
    private static final int CHARGE_MEMORY = 100;
    private static final Identifier CHARGE = Physique.id("spirit_forge_charge");

    /** One click and its blow. */
    private static final class Swing {
        final ServerLevel level;
        final WeaponType type;
        final Item item;
        final ForgedWeapon weapon;
        final int index;
        final Step step;
        final long start, since;
        final float charge;
        final @Nullable Entity clicked;
        final boolean sprinting;
        boolean done;

        Swing(ServerLevel level, WeaponType type, Item item, ForgedWeapon weapon, int index, long start, long since, float charge, @Nullable Entity clicked, boolean sprinting) {
            this.level = level; this.type = type; this.item = item; this.weapon = weapon; this.index = index; this.step = CHAINS.get(type).get(index);
            this.start = start; this.since = since; this.charge = charge; this.clicked = clicked; this.sprinting = sprinting;
        }
    }

    private static final class State {
        Swing last;
        boolean landing;
        /** Nothing refused the attack that is landing (a root, a form without hands). */
        boolean allowed;
        /** The one being hit in place of whoever was aimed at: nobody was, but the arc caught them. */
        boolean swept;
        List<Entity> struck = List.of();
    }

    private static final Map<UUID, State> STATES = PlayerMap.concurrent(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);

    private static final java.util.Set<UUID> LET_THROUGH = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private AttackChains() {}

    /** For tests: this player's attacks land at once, with no chain and no swing. */
    static void letThrough(Player player) { LET_THROUGH.add(player.getUUID()); }
    static boolean letsThrough(Player player) { return !LET_THROUGH.isEmpty() && LET_THROUGH.contains(player.getUUID()); }

    // =========================
    // The click
    // =========================

    /** The click's own attack never happens: the blow lands later (land), through player.attack again. */
    @SubscribeEvent(priority = Priority.HIGHEST)
    public static boolean onAttackChainsClick(AttackEntityEvent event) {
        if (event.getEntity() instanceof ServerPlayer busy && SignatureMoves.busy(busy)) return true;            // in a move, or the lance is away
        if (!(event.getEntity() instanceof ServerPlayer player) || landing(player) || letsThrough(player)
                || player.isUsingItem() || !SpiritWeapons.isForged(player.getMainHandItem())) return false;      // (a charging spear strikes by itself)
        begin(player, event.getTarget());
        return true;
    }

    /** The blow itself. LOW: whatever refuses an attack has had its say; then those beside the target are spared as well. */
    @SubscribeEvent(priority = Priority.LOW)
    public static void onAttackChainsLands(AttackEntityEvent event) {
        State state = event.getEntity() instanceof ServerPlayer player ? STATES.get(player.getUUID()) : null;
        if (state != null && state.landing) state.allowed = true;
    }

    /** LOWEST: a click that something else took (a station, a door struck through) begins no step of its own. */
    @SubscribeEvent(priority = Priority.LOWEST)
    public static void onAttackChainsBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START || !(event.getEntity() instanceof ServerPlayer player)) return;
        ForgedWeapon weapon = SpiritWeapons.of(player.getMainHandItem());
        if (weapon != null && chargeNow(player, weapon.type()) >= BLOCK_CHARGE) begin(player, null);
    }

    /** True when a click 'elapsed' ticks into this step may cut in with the next one. Server and client. */
    public static boolean canCut(WeaponType type, int step, long elapsed) {
        List<Step> chain = CHAINS.get(type);
        return elapsed >= Math.max(1, chain.get(Math.floorMod(step, chain.size())).impact() - CUT);
    }

    private static void begin(ServerPlayer player, @Nullable Entity clicked) {
        if (!player.isAlive() || player.isSpectator() || player.isUsingItem() || !SpiritWeapons.isForged(player.getMainHandItem()) || landing(player) || letsThrough(player)
                || SignatureMoves.busy(player)) return;
        ForgedWeapon held = SpiritWeapons.of(player.getMainHandItem());
        if (held != null && held.type() == WeaponType.SHURIKEN) {
            Shurikens.burst(player);
            return;
        }
        long now = player.level().getGameTime();
        State state = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        Swing before = state.last;
        if (before != null && !before.done) {
            if (!canCut(before.type, before.index, now - before.start)) return;
            land(player, state, before);
            if (!player.isAlive() || STATES.get(player.getUUID()) != state) return;             // it cost them their life (thorns) or took them elsewhere
        }
        ItemStack stack = player.getMainHandItem();
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        if (weapon == null) return;
        boolean goesOn = before != null && before.type == weapon.type() && now - before.start <= RESET;
        int index = goesOn ? (before.index + 1) % CHAINS.get(weapon.type()).size() : 0;
        Swing swing = new Swing(player.level(), weapon.type(), stack.getItem(), weapon, index, now, before == null ? NEVER : now - before.start,
                chargeNow(player, weapon.type()), clicked, player.isSprinting());
        state.last = swing;
        onSwing(player, stack, weapon);
        Later.run(swing.level, swing.step.impact(), () -> {
            if (!swing.done && STATES.get(player.getUUID()) == state) land(player, state, swing);
        });
    }

    /**
     * How charged a click of now is. Counted from the swing before, not by vanilla's attack ticker: that one starts again when a
     * blow lands, later than the click, which would take those ticks off every blow of a chain.
     */
    private static float chargeNow(ServerPlayer player, WeaponType type) {
        State state = STATES.get(player.getUUID());
        Swing before = state == null ? null : state.last;
        long since = before == null ? NEVER : player.level().getGameTime() - before.start;
        if (before == null || before.type != type || since > CHARGE_MEMORY) return player.getAttackStrengthScale(.5f);
        return Mth.clamp((since + .5f) / player.getCurrentItemAttackStrengthDelay(), 0f, 1f);
    }

    /** A blow on its way is dropped and the chain starts over: a signature move begins. */
    static void cancel(Player player) {
        State state = STATES.remove(player.getUUID());
        if (state != null && state.last != null) state.last.done = true;
    }

    // =========================
    // The blow
    // =========================

    private static void land(ServerPlayer player, State state, Swing swing) {
        swing.done = true;
        ItemStack stack = player.getMainHandItem();
        ForgedWeapon weapon = SpiritWeapons.of(stack);
        if (!player.isAlive() || player.isSpectator() || player.level() != swing.level || weapon == null || stack.getItem() != swing.item
                || !weapon.withAwake(false).equals(swing.weapon.withAwake(false))) return;                     // another one of the same kind
        if (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND) return;              // a spear raised for its charge: the jab is broken off
        ServerLevel sl = swing.level;
        Vec3 eye = player.getEyePosition();
        double reach = reach(player, swing.type);
        state.struck = new ArrayList<>();
        Entity main = mainTarget(player, sl, swing, eye, reach);
        if (main != null && tooClose(main, eye, swing.type)) {
            Spells.sound(sl, main.position(), SoundEvents.PLAYER_ATTACK_NODAMAGE, .7f, .7f);    // the shaft, not the point
            SpiritWeaponHits.tellTooNear(player);
            main = null;
        }
        List<LivingEntity> others = swing.charge > ARC_CHARGE ? inArc(player, sl, swing, eye, reach, main) : List.of();
        // nobody aimed at: the nearest in the arc is attacked in their place, so that an arc always goes through the game's own attack (what
        // refuses attacks, what an attack gives away, the Pathway's effects), with the strength it has for those in the arc
        state.swept = main == null && !others.isEmpty();
        if (state.swept) main = others.remove(nearest(others, eye));
        state.landing = true;
        state.allowed = false;
        try {
            if (main != null) {
                state.struck.add(main);
                attack(player, main, swing);
                if (!state.allowed) return;
            }
            float share = swing.step.others() * (.2f + .8f * swing.charge * swing.charge);      // vanilla's own curve for a weak swing
            for (LivingEntity other : others) {
                if (!other.isAlive() || !player.isAlive()) continue;
                state.struck.add(other);
                if (!SpiritWeapons.strike(player, other, stack, share)) continue;
                ChainTrails.impact(sl, player, other, swing.type, swing.index, weapon, weapon.awake());
                SpiritForgeSounds.hit(sl, other, swing.type, weapon.awake(), SpiritForgeSounds.last(swing.type, swing.index));
            }
        } finally {
            state.landing = false;
            state.swept = false;
        }
    }

    /**
     * Vanilla's attack with the charge of the click. Nothing can set the attack ticker, so it is set to zero and, for the length of this
     * one attack, the attack speed is made what gives the same charge at once: getAttackStrengthScale(.5) is (ticker + .5) / delay and
     * the delay is 20 / attack speed, so a speed of 'charge * delay / .5' times now gives exactly 'charge' at ticker 0. The
     * delay has to be read before the modifier is on. Everything that asks during the attack (crits, combos, tempers) sees the
     * right charge, and vanilla starts the ticker again by itself.
     */
    private static void attack(ServerPlayer player, Entity target, Swing swing) {
        double times = Math.max(swing.charge, .001) * player.getCurrentItemAttackStrengthDelay() / .5;
        AttributeInstance speed = player.getAttribute(Attributes.ATTACK_SPEED);
        player.resetAttackStrengthTicker();
        // the client stopped sprinting at the click (that is where its own attack was); the blow keeps the run-up it began with
        boolean runUp = swing.sprinting && !player.isSprinting();
        if (runUp) player.setSprinting(true);
        if (speed != null) speed.addOrUpdateTransientModifier(new AttributeModifier(CHARGE, times - 1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        try {
            // dagger and rapier hit more than twice a second: the half second of protection after a hit does not count against the same hand
            if (target instanceof LivingEntity living && swing.charge >= AGAIN_CHARGE && living.getLastHurtByMob() == player) living.invulnerableTime = 0;
            player.attack(target);
        } finally {
            if (speed != null) speed.removeModifier(CHARGE);
            if (runUp) player.setSprinting(false);
        }
    }

    /** The one clicked, if the blade can still get to them, else whoever the crosshair is on now. */
    private static @Nullable Entity mainTarget(ServerPlayer player, ServerLevel sl, Swing swing, Vec3 eye, double reach) {
        Entity clicked = swing.clicked;
        Vec3 look = player.getLookAngle();
        if (clicked != null && clicked.isAlive() && clicked.level() == sl && distance(clicked, eye) <= reach + LEEWAY) {
            Vec3 toIt = clicked.getBoundingBox().getCenter().subtract(eye);
            if (toIt.lengthSqr() < 1 || toIt.normalize().dot(look) >= Math.cos(Math.toRadians(BEHIND))) return clicked;
        }
        for (LivingEntity one : Spells.enemiesOnLine(player, sl, eye, eye.add(look.scale(reach)), AIM_GROW))
            if (seen(player, sl, eye, one)) return one;
        return null;
    }

    /** Everybody else in the arc, measured round the player: how far up or down one looks does not matter. */
    private static List<LivingEntity> inArc(ServerPlayer player, ServerLevel sl, Swing swing, Vec3 eye, double reach, @Nullable Entity main) {
        if (swing.step.arc() <= 0) return List.of();
        double narrowest = Math.cos(Math.toRadians(swing.step.arc() / 2));
        Vec3 ahead = Spells.flatLook(player);
        List<LivingEntity> all = Spells.enemiesAround(player, sl, eye, reach);
        all.removeIf(one -> {
            if (one == main || isPartOf(main, one) || tooClose(one, eye, swing.type) || !seen(player, sl, eye, one)) return true;
            Vec3 toIt = one.getBoundingBox().getCenter().subtract(eye).multiply(1, 0, 1);
            return swing.step.arc() < 360 && toIt.lengthSqr() > .01 && toIt.normalize().dot(ahead) < narrowest;
        });
        return all;
    }

    /** A dragon is clicked at one of its parts, which are no living bodies: the dragon itself is not hit once more by the arc. */
    private static boolean isPartOf(@Nullable Entity main, LivingEntity one) {
        return main != null && !(main instanceof LivingEntity) && one instanceof EnderDragon && main.getBoundingBox().intersects(one.getBoundingBox().inflate(4));
    }

    /** The place in the list of the one nearest to this point. */
    private static int nearest(List<LivingEntity> all, Vec3 from) {
        int best = 0;
        for (int i = 1; i < all.size(); i++) if (distance(all.get(i), from) < distance(all.get(best), from)) best = i;
        return best;
    }

    static boolean seen(ServerPlayer player, ServerLevel sl, Vec3 eye, LivingEntity one) {
        return Spells.clearLine(player, sl, eye, one.getBoundingBox().getCenter()) || Spells.clearLine(player, sl, eye, one.getEyePosition());
    }

    private static boolean tooClose(Entity one, Vec3 eye, WeaponType type) {
        return type.minReach() > 0 && distance(one, eye) < type.minReach();
    }

    /** The weapon's reach, with what Pathways and tempers add to it (they use the same attribute). */
    static double reach(Player player, WeaponType type) {
        return Math.max(type.reach(), player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE));
    }

    /** From a point to the nearest part of a body (Spells.distanceToBody, for anything that can be clicked). */
    private static double distance(Entity one, Vec3 from) {
        AABB body = one.getBoundingBox();
        return from.distanceTo(new Vec3(Mth.clamp(from.x, body.minX, body.maxX), Mth.clamp(from.y, body.minY, body.maxY), Mth.clamp(from.z, body.minZ, body.maxZ)));
    }

    // =========================
    // What the other parts ask and are told
    // =========================

    /** True while this player's blow is landing: an AttackEntityEvent or a hurt now is the blow itself. */
    public static boolean landing(Player player) {
        State state = STATES.get(player.getUUID());
        return state != null && state.landing;
    }

    /** True from the click until its blow has landed. */
    public static boolean pending(Player player) {
        Swing swing = last(player);
        return swing != null && !swing.done;
    }

    /** How charged the click was whose blow is landing or landed last (0..1). */
    public static float charge(Player player) {
        Swing swing = last(player);
        return swing == null ? 1f : swing.charge;
    }

    /** Which step of its chain that was, from 0. */
    public static int step(Player player) {
        Swing swing = last(player);
        return swing == null ? 0 : swing.index;
    }

    /** Ticks between the swing whose blow is landing now and the one before it; NEVER when there was none. */
    public static long ticksSinceSwing(Player player) {
        Swing swing = last(player);
        return swing == null ? NEVER : swing.since;
    }

    /** Everybody the last blow was aimed at, the main target first. For tests. */
    static List<Entity> lastStruck(Player player) {
        State state = STATES.get(player.getUUID());
        return state == null ? List.of() : state.struck;
    }

    private static @Nullable Swing last(Player player) {
        State state = STATES.get(player.getUUID());
        return state == null ? null : state.last;
    }

    /** A swing began, whether or not it will hit. Called from here (begin): a hook for the start of a swing goes in here. */
    public static void onSwing(ServerPlayer player, ItemStack stack, ForgedWeapon weapon) {
        Swing swing = last(player);
        if (swing == null) return;
        PacketHandler.sendToTrackingAndSelf(new CForgedSwingPacket(player.getId(), swing.type.ordinal(), swing.index), player);
        ChainTrails.play(swing.level, player, swing.type, swing.index, weapon, weapon.awake(), swing.step.impact());
        SpiritForgeSounds.swing(swing.level, player, swing.type, swing.index, weapon.awake());
    }

    /** A charged hit of the main hand landed on 'target' (the one aimed at, not those swept along). */
    public static void onHit(ServerPlayer player, LivingEntity target, ItemStack stack, ForgedWeapon weapon) {
        ChainTrails.impact(player.level(), player, target, weapon.type(), step(player), weapon, weapon.awake());
        SpiritForgeSounds.hit(player.level(), target, weapon.type(), weapon.awake(), SpiritForgeSounds.last(weapon.type(), step(player)));
    }

    /** What this step of the chain multiplies the hit by; asked once, just before the hit. */
    public static float damageFactor(ServerPlayer player, LivingEntity target, ForgedWeapon weapon) {
        State state = STATES.get(player.getUUID());
        if (state == null || !state.landing || state.last == null) return 1f;
        return state.swept ? state.last.step.others() : state.last.step.share();
    }
}
