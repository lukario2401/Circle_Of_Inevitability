package net.lukario.circleofinevitability.client.animation;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.item.spirit_forge.AttackChains;
import net.lukario.circleofinevitability.item.spirit_forge.ForgedWeapon;
import net.lukario.circleofinevitability.item.spirit_forge.SignatureMoves;
import net.lukario.circleofinevitability.item.spirit_forge.SpiritWeapons;
import net.lukario.circleofinevitability.item.spirit_forge.WeaponType;
import net.lukario.circleofinevitability.network.CForgedMovePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Which player is playing which swing right now, on this client.
 *
 * Every client tick it looks at each player's vanilla swing state (swinging / swingTime, which vanilla already
 * syncs for other players), so a new swing is noticed with no extra packet. The local player's swing only counts
 * if it came from the attack key that tick (not from dropping an item or using a block). A new swing asks
 * SwingRules for a rule; the rule's sequence picks the next swing id. No rule or no definition = vanilla swing.
 *
 * Forged weapons (item/spirit_forge) are the exception: the server says which step of the chain a swing is (serverStep).
 * Your own plays at the click already, and the server's word only keeps the count right; everybody else's waits for it.
 *
 * Their signature moves (move) come from the server too, also your own; no chain swing begins while the hands are busy with one.
 *
 * FirstPersonSwing and ThirdPersonSwing ask poseFor(...) every frame; null means "draw vanilla".
 */
@Mod.EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class SwingPlayer {

    /**
     * One swing being played: what, for how many ticks, since when, with which item in hand, and the pose it
     * blends from (where the previous swing was when this one interrupted it; null = start from rest).
     */
    private record Playing(SwingAnimation animation, float ticks, long start, Item item, boolean fromSwing, SwingAnimation.Pose from) {}

    /** Where a player is in their rule's sequence. */
    private static final class Cycle {
        SwingRule rule;
        int next;
        long lastSwing;
        long guessed = NOT_GUESSED;  // forged weapons: when a step was played that the server had not named
    }

    private static final int NOT_SWINGING = -2;
    private static final long NOT_GUESSED = -1000;

    private static final Map<Integer, Playing> PLAYING = new HashMap<>();   // entity id -> swing
    private static final Map<Integer, Cycle> CYCLES = new HashMap<>();      // entity id -> sequence position
    private static final Map<Integer, Integer> LAST_SWING_TIME = new HashMap<>(); // entity id -> swingTime last tick
    private static long clientTicks;
    private static boolean attackClicked;
    private static boolean loggedError;
    private static String previewId;
    private static int previewSlow = 1;
    private static boolean previewLoop;
    private static Float previewProgress;

    // Forged weapons, the local player: clicks the server was told of this tick, and the swings it has not answered yet
    private static final int ANSWER_TICKS = 40;
    private static final Deque<Long> UNANSWERED = new ArrayDeque<>();
    private static int behind;
    private static boolean clickTold, clickedBlock;

    /**
     * A signature move: when its swing began, until when the hands are busy, and between when the hand is empty (the thrown lance),
     * all in client ticks. 'item' is what was in the hand.
     */
    private record Moving(long start, long busyUntil, long emptyFrom, long emptyUntil, Item item) {}
    private static final Map<Integer, Moving> MOVING = new HashMap<>();     // entity id -> its last move
    /** A lance of which nothing more is heard is back in the hand after this many ticks. */
    private static final int LANCE_LOST = 80;

    private SwingPlayer() {}

    /**
     * The pose 'player' should be drawn in this frame, or null to draw vanilla. Null when nothing plays, when the
     * item in the main hand changed since the swing started, or when the swing is over.
     */
    public static SwingAnimation.Pose poseFor(Player player, float partialTick) {
        if (player == null) return null;
        Playing playing = PLAYING.get(player.getId());
        if (playing == null || player.getMainHandItem().getItem() != playing.item()) return null;
        if (player == Minecraft.getInstance().player && !playing.fromSwing() && previewProgress != null)
            return playing.animation().sample(previewProgress);
        float elapsed = clientTicks - playing.start() + partialTick;
        if (elapsed >= playing.ticks()) {
            // our swing is done but vanilla's (6 ticks, longer with Mining Fatigue) may still be running: hold the rest pose
            return playing.fromSwing() && player.swinging ? SwingAnimation.Pose.REST : null;
        }
        return playing.animation().sample(elapsed / playing.ticks(), playing.from());
    }

    /** Plays a swing on the local player now, 'slow' times slower (for /swinganim). False if there is no such id. */
    public static boolean preview(String id, int slow) {
        if (Minecraft.getInstance().player == null || SwingAnimations.get(id) == null) return false;
        previewId = id;
        previewSlow = Math.max(1, slow);
        previewLoop = false;
        previewProgress = null;
        restartPreview();
        return true;
    }

    public static boolean loop(String id, int slow) {
        if (!preview(id, slow)) return false;
        previewLoop = true;
        return true;
    }

    public static boolean hold(String id, float progress) {
        if (!preview(id, 1)) return false;
        previewProgress = SwingAnimationEdits.bounded(progress, 0, 1);
        return true;
    }

    /** Replays edited data immediately, preserving the selected slowdown, loop or held pose. */
    public static void edited(String id) {
        if (!id.equals(previewId)) {
            preview(id, 1);
            return;
        }
        restartPreview();
    }

    public static void refreshPreview() {
        if (previewId != null && SwingAnimations.get(previewId) != null) restartPreview();
        else stopPreview();
    }

    private static void restartPreview() {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        // Editing should show the definition itself, rather than blend in from an earlier test pose.
        PLAYING.remove(player.getId());
        SwingAnimation animation = SwingAnimations.get(previewId);
        if (animation != null) play(player, animation, previewSlow, false);
    }

    public static void stopPreview() {
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            Playing playing = PLAYING.get(player.getId());
            if (playing != null && !playing.fromSwing()) PLAYING.remove(player.getId());
        }
        forgetPreview();
    }

    private static void forgetPreview() {
        previewId = null;
        previewLoop = false;
        previewProgress = null;
    }

    /**
     * Plays a swing on any player this client sees, now, 'slow' times slower (1 = normal), whatever the rules say.
     * For code that knows better than the rules, e.g. a packet from a MeleeCombos step (see docs/ANIMATIONS.md).
     * False (and nothing changes) if the player is null or there is no swing with that id.
     */
    public static boolean play(Player player, String id, int slow) {
        SwingAnimation animation = SwingAnimations.get(id);
        if (player == null || animation == null) return false;
        play(player, animation, Math.max(1, slow), false);
        if (player == Minecraft.getInstance().player) forgetPreview();
        return true;
    }

    private static void play(Player player, SwingAnimation animation, int slow, boolean fromSwing) {
        // a swing still on screen: the new one winds up from where that one is now instead of snapping to rest
        SwingAnimation.Pose from = poseFor(player, 0f);
        // broken off in the middle of a full turn: go on from the same pose, not back through the whole turn
        if (from != null && Math.abs(from.bodyYaw) > 180) from = from.body((float) Math.IEEEremainder(from.bodyYaw, 360)).withWeight(from.weight);
        float speed = SwingTuning.global("speed");
        PLAYING.put(player.getId(), new Playing(animation, animation.ticks() * slow / speed, clientTicks,
                player.getMainHandItem().getItem(), fromSwing, from));
    }

    /** A new main-hand swing: the matching rule's next swing, or vanilla. */
    private static void onSwing(Player player) {
        int id = player.getId();
        ItemStack held = player.getMainHandItem();
        SwingRule rule = SwingRules.find(player, held);
        if (rule == null) {
            PLAYING.remove(id);
            CYCLES.remove(id);
            if (player == Minecraft.getInstance().player) forgetPreview();
            return;
        }
        playNext(player, rule);
    }

    private static Cycle playNext(Player player, SwingRule rule) {
        int id = player.getId();
        Cycle cycle = CYCLES.computeIfAbsent(id, k -> new Cycle());
        if (cycle.rule != rule || clientTicks - cycle.lastSwing > rule.resetTicks()) cycle.next = 0;
        cycle.rule = rule;
        cycle.lastSwing = clientTicks;
        List<String> sequence = rule.sequence();
        String next = sequence.get(Math.floorMod(cycle.next, sequence.size()));
        cycle.next = (cycle.next + 1) % sequence.size();

        SwingAnimation animation = SwingAnimations.get(next);
        if (animation == null) PLAYING.remove(id); // missing definition: vanilla swing
        else play(player, animation, 1, true);
        if (player == Minecraft.getInstance().player) forgetPreview();
        return cycle;
    }

    // ---- forged weapons

    /**
     * A new swing with a forged weapon in hand. Yours: played now when the server was told of the click and will take it (as
     * AttackChains.begin decides). Anything else, also someone else's swing: the server names the step, so this only fills in
     * for swings that are no attack (digging), and never cuts off a step that is playing.
     */
    private static boolean onForgedSwing(Player player, boolean told) {
        ForgedWeapon weapon = SpiritWeapons.of(player.getMainHandItem());
        if (weapon == null) return false;
        if (inMove(player)) return true;                                // the server takes no click now
        SwingRule rule = SwingRules.forged(weapon.type());
        Playing playing = PLAYING.get(player.getId());
        Cycle cycle = CYCLES.get(player.getId());
        boolean goingOn = playing != null && playing.fromSwing() && playing.item() == player.getMainHandItem().getItem()
                && clientTicks - playing.start() < playing.ticks();
        boolean predicted = player == Minecraft.getInstance().player && told;
        Moving move = MOVING.get(player.getId());
        boolean afterMove = goingOn && move != null && move.start() == playing.start();     // its hands are free: any click cuts off the rest of it
        if (goingOn && (!predicted || clickedBlock || !afterMove && (cycle == null || cycle.rule != rule
                || !AttackChains.canCut(weapon.type(), cycle.next - 1, clientTicks - playing.start())))) return true;
        playNext(player, rule).guessed = clientTicks;
        if (predicted) UNANSWERED.add(clientTicks);
        return true;
    }

    /** The server began this step of a forged weapon's chain for this player (CForgedSwingPacket). */
    public static void serverStep(int entityId, int type, int step) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || type < 0 || type >= WeaponType.values().length) return;
        if (minecraft.level.getEntity(entityId) instanceof Player player) serverStep(player, WeaponType.values()[type], step);
    }

    static void serverStep(Player player, WeaponType type, int step) {
        ForgedWeapon weapon = SpiritWeapons.of(player.getMainHandItem());
        if (weapon == null || !weapon.is(type)) return;                 // put away by now
        SwingRule rule = SwingRules.forged(type);
        int size = rule.sequence().size(), at = Math.floorMod(step, size);
        Cycle cycle = CYCLES.computeIfAbsent(player.getId(), k -> new Cycle());
        boolean own = player == Minecraft.getInstance().player;
        if (own) {
            UNANSWERED.removeIf(when -> clientTicks - when > ANSWER_TICKS);
            if (UNANSWERED.poll() != null) {                            // this swing is on the screen already: only count along
                // later swings are on their way to the server; if they stay unanswered it dropped one, and the count starts from its word
                behind = UNANSWERED.isEmpty() ? 0 : behind + 1;
                if (behind >= 3) UNANSWERED.clear();
                if (UNANSWERED.isEmpty()) {
                    behind = 0;
                    cycle.rule = rule;
                    cycle.next = (at + 1) % size;
                }
                return;
            }
        }
        // someone else's swing that was noticed just before this came: the right step takes over where the guess is
        Playing playing = PLAYING.get(player.getId());
        boolean late = !own && playing != null && playing.fromSwing() && cycle.rule == rule && clientTicks - cycle.guessed <= 4;
        cycle.rule = rule;
        cycle.next = (at + 1) % size;
        cycle.lastSwing = clientTicks;
        cycle.guessed = NOT_GUESSED;
        SwingAnimation animation = SwingAnimations.get(rule.sequence().get(at));
        if (animation == null) PLAYING.remove(player.getId());
        else if (!late) play(player, animation, 1, true);
        else if (!animation.id().equals(playing.animation().id()))
            PLAYING.put(player.getId(), new Playing(animation, animation.ticks() / SwingTuning.global("speed"), playing.start(),
                    playing.item(), true, playing.from()));
        if (own) forgetPreview();
    }

    /** A signature move of this player began, its lance came back, or it was broken off (CForgedMovePacket). */
    public static void move(int entityId, int type, int phase) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || type < 0 || type >= WeaponType.values().length) return;
        if (minecraft.level.getEntity(entityId) instanceof Player player) move(player, WeaponType.values()[type], phase);
    }

    static void move(Player player, WeaponType type, int phase) {
        int id = player.getId();
        Moving before = MOVING.remove(id);
        ItemStack held = player.getMainHandItem();
        ForgedWeapon weapon = SpiritWeapons.of(held);
        if (phase == CForgedMovePacket.OVER || weapon == null || !weapon.is(type)) return;
        CYCLES.remove(id);                                              // the chain begins anew after it
        if (phase == CForgedMovePacket.LANCE_BACK) {
            MOVING.put(id, new Moving(clientTicks, before == null ? clientTicks : before.busyUntil(), 0, 0, held.getItem()));
            moveSwing(player, SignatureMoves.CATCH_SWING);
            return;
        }
        SignatureMoves.Move move = SignatureMoves.MOVES.get(type);
        boolean lance = type == WeaponType.SPEAR;
        MOVING.put(id, new Moving(clientTicks, clientTicks + move.busy(), lance ? clientTicks + SignatureMoves.LANCE_AT : 0,
                lance ? clientTicks + LANCE_LOST : 0, held.getItem()));
        if (player == Minecraft.getInstance().player) {                 // clicks that were on their way: the server dropped them
            UNANSWERED.clear();
            behind = 0;
        }
        moveSwing(player, move.swing());
    }

    private static void moveSwing(Player player, String id) {
        SwingAnimation animation = SwingAnimations.get(id);
        if (animation == null) PLAYING.remove(player.getId());
        else play(player, animation, 1, true);
        if (player == Minecraft.getInstance().player) forgetPreview();
    }

    private static boolean inMove(Player player) {
        Moving move = MOVING.get(player.getId());
        return move != null && player.getMainHandItem().getItem() == move.item() && (clientTicks < move.busyUntil() || clientTicks < move.emptyUntil());
    }

    /** True while the weapon in this player's main hand is not there to be seen: a spear that was thrown. */
    public static boolean handEmpty(Player player) {
        Moving move = player == null ? null : MOVING.get(player.getId());
        return move != null && clientTicks >= move.emptyFrom() && clientTicks < move.emptyUntil() && player.getMainHandItem().getItem() == move.item();
    }

    /** As the server does (SignatureMoves): in a move the weapon is not used, so the client must not begin to either. */
    @SubscribeEvent
    public static boolean onSwingPlayerUses(PlayerInteractEvent.RightClickItem event) {
        return event.getEntity() == Minecraft.getInstance().player && event.getHand() == InteractionHand.MAIN_HAND && inMove(Minecraft.getInstance().player);
    }

    // Your clicks that the server hears of (on the client alone: in single player these events come from the server's side too)
    @SubscribeEvent
    public static void onSwingPlayerHitsEntity(AttackEntityEvent event) {
        if (event.getEntity() == Minecraft.getInstance().player) clickTold = true;
    }

    @SubscribeEvent
    public static void onSwingPlayerHitsBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity() != Minecraft.getInstance().player || event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        clickTold = clickedBlock = true;
    }

    @SubscribeEvent
    public static void onSwingPlayerHitsAir(PlayerInteractEvent.LeftClickEmpty event) {
        clickTold = true;
    }

    // The local player's attack key (fires before vanilla swings for it)
    @SubscribeEvent
    public static void onSwingPlayerAttackKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isAttack() && event.getHand() == InteractionHand.MAIN_HAND) attackClicked = true;
    }

    @SubscribeEvent
    public static void onSwingPlayerClientTick(TickEvent.ClientTickEvent.Post event) {
        boolean clicked = attackClicked;
        attackClicked = false;
        boolean told = clickTold;
        clickTold = false;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {                      // left the world
            stopPreview();
            PLAYING.clear();
            CYCLES.clear();
            LAST_SWING_TIME.clear();
            UNANSWERED.clear();
            MOVING.clear();
            PlayerPathwayCache.clear();
            return;
        }
        if (minecraft.isPaused()) return;
        clientTicks++;
        try {
            Set<Integer> seen = new HashSet<>();
            for (Player player : minecraft.level.players()) {
                int id = player.getId();
                seen.add(id);
                int now = player.swinging ? player.swingTime : NOT_SWINGING;
                Integer before = LAST_SWING_TIME.put(id, now);
                boolean mainHand = player.swingingArm != InteractionHand.OFF_HAND;
                // a swing that just started, or restarted (swingTime went back down)
                boolean newSwing = player.swinging && mainHand && (before == null || before == NOT_SWINGING || now < before);
                if (newSwing && (player != minecraft.player || clicked) && !onForgedSwing(player, told)) onSwing(player);
            }
            clickedBlock = false;
            LAST_SWING_TIME.keySet().retainAll(seen);
            CYCLES.keySet().retainAll(seen);
            MOVING.keySet().retainAll(seen);
            for (Iterator<Map.Entry<Integer, Playing>> it = PLAYING.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<Integer, Playing> entry = it.next();
                Playing playing = entry.getValue();
                if (minecraft.player != null && entry.getKey() == minecraft.player.getId() && !playing.fromSwing()
                        && minecraft.player.getMainHandItem().getItem() != playing.item()) {
                    forgetPreview();
                    it.remove();
                    continue;
                }
                boolean over = clientTicks - playing.start() >= playing.ticks();
                if (minecraft.player != null && entry.getKey() == minecraft.player.getId()
                        && !playing.fromSwing() && previewProgress != null) over = false;
                if (!seen.contains(entry.getKey())) it.remove();
                else if (over && !(playing.fromSwing() && isSwinging(minecraft, entry.getKey()))) it.remove();
            }
            if (previewLoop && minecraft.player != null && !PLAYING.containsKey(minecraft.player.getId())) restartPreview();
        } catch (RuntimeException e) {
            // never let an animation problem take the game down: forget everything, vanilla swings from here
            PLAYING.clear();
            CYCLES.clear();
            stopPreview();
            if (!loggedError) {
                loggedError = true;
                CircleOfInevitability.LOGGER.error("Swing animations: tick failed, falling back to vanilla swings", e);
            }
        }
    }

    private static boolean isSwinging(Minecraft minecraft, int entityId) {
        return minecraft.level.getEntity(entityId) instanceof Player player && player.swinging;
    }
}
