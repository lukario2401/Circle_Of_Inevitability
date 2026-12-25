package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_primogenitor;

import net.lukario.circleofinevitability.combat.DeathSaves;
import net.lukario.circleofinevitability.combat.Offspring;
import net.lukario.circleofinevitability.combat.OneWay;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SidePrompt;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Support;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.ritual.Worship;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.ArtifactLock;
import net.lukario.circleofinevitability.status.BentFate;
import net.lukario.circleofinevitability.status.Burial;
import net.lukario.circleofinevitability.status.DeclaredDead;
import net.lukario.circleofinevitability.status.Decree;
import net.lukario.circleofinevitability.status.Exile;
import net.lukario.circleofinevitability.status.HidesIn;
import net.lukario.circleofinevitability.status.KeySeal;
import net.lukario.circleofinevitability.status.NoHeal;
import net.lukario.circleofinevitability.status.Seal;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.SpellSeal;
import net.lukario.circleofinevitability.status.Statue;
import net.lukario.circleofinevitability.status.Toy;
import net.lukario.circleofinevitability.status.Transformed;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * What a Chaos Primogenitor of Sequence 4 to 0 is without casting anything. 9 to 5 and Partial Godhood are in PrimogenitorPassives.
 *
 *   4 Nothing escapes new life   a curse, a transformation or a disease on them is shed like a skin after 5 seconds, with all that New Life
 *                                Ritual takes off (PrimogenitorCurses.shed)
 *   4 Carried on                 a killing blow takes their nearest child instead, and they stand where it stood
 *   3 Prayers                    those to the Mother Goddess of Depravity, from 256 blocks; they may answer
 *   2 Hard to be rid of          no blow takes more than a quarter of their health; seals, exile and holds end after 2 seconds
 *   1 Endless                    a child of theirs kills something alive, and the next enemy carries a seed
 *   0 Original Sin               whoever strikes them carries a seed from then on, if there is room
 *
 * The root holds: PrimogenitorParamita. The world strikes back: PrimogenitorWorld. The passives that keep a body alive are for players; a
 * mob of this Pathway has only the seeds of 1 and 0, so that it can be killed as it should be.
 */
final class PrimogenitorDivinity implements PrimogenitorPart {

    // 4: Nothing escapes new life (seconds)
    static final int SHEDS_AFTER = 5;

    // 4: Carried on
    static final double CARRIES = 48;
    static final int CARRIES_EVERY = 600;
    static final float CARRIED_HEALTH = 0.5f;
    private static final double SPOT_WITHIN = 3;

    // 3: Prayers
    static final double PRAYER_HEARING = 256;
    static final int PRAYER_COST = 1500, PRAYER_LEVELS = 5, PRAYER_LIFE = 15, PRAYER_PROMPT = 200;
    private static final String DEITY = ":the_mother_goddess_of_depravity";

    // 2: Hard to be rid of
    static final float MOST_OF_A_BLOW = 0.25f;
    static final int HOLDS_END = 40;

    // 1: Endless
    static final double NEXT_ENEMY = 24;

    /** For how many seconds something foul has been on each of them. */
    private static final Map<UUID, Integer> FOUL = PlayerMap.untilLogout();
    /** When a child was the last to die for each of them. */
    private static final Map<UUID, Long> CARRIED = PlayerMap.untilLogout();
    /** For how many ticks each kind of hold has been on each of them (as HOLDS). */
    private static final Map<UUID, int[]> HELD = PlayerMap.untilLogout();

    @Override public void setUp() {
        Worship.onPrayer(PrimogenitorDivinity::prayed);
    }

    @Override public void tick(ServerPlayer player, ServerLevel sl) {
        if (ChaosPrimogenitor.isPrimogenitor(player, ChaosPrimogenitor.SUPREME)) slipOut(player);
    }

    @Override public void second(ServerPlayer player, ServerLevel sl) {
        if (ChaosPrimogenitor.isPrimogenitor(player, ChaosPrimogenitor.MADAME)) shedSkin(player, sl);
    }

    // =========================
    // 4: Nothing escapes new life
    // =========================

    /** What makes their skin come off: curses, transformations, diseases. One line here adds another. How it comes off is PrimogenitorCurses' list. */
    private static final List<Predicate<LivingEntity>> FOULNESS = List.of(PrimogenitorPassives::isCursed, PrimogenitorCurses::isCursed, PrimogenitorDivinity::isChanged, Toy::isToy,
            BentFate::isWrong, DeclaredDead::isDeclared, NoHeal::isApplied);

    /** Made into something else by somebody. A disguise that leaves them their abilities is their own. */
    private static boolean isChanged(LivingEntity one) {
        return Transformed.isTransformed(one) && (Silence.isSilenced(one) || FOUL.containsKey(one.getUUID()));      // its silence may end before it does
    }

    /** Once a second. True: the skin came off now. */
    static boolean shedSkin(ServerPlayer player, ServerLevel sl) {
        if (!player.isAlive() || FOULNESS.stream().noneMatch(foul -> foul.test(player))) {
            FOUL.remove(player.getUUID());
            return false;
        }
        if (FOUL.merge(player.getUUID(), 1, Integer::sum) <= SHEDS_AFTER) return false;
        FOUL.remove(player.getUUID());
        if (OneWay.stops(player, player)) return false;
        PrimogenitorCurses.shed(player, player, sl);
        PrimogenitorFxHigher.shed(player, sl);
        return true;
    }

    // =========================
    // 4: Carried on
    // =========================

    @Override public boolean dying(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel sl) || !ChaosPrimogenitor.isPrimogenitor(player, ChaosPrimogenitor.MADAME)) return false;
        Long last = CARRIED.get(player.getUUID());
        if (last != null && sl.getGameTime() - last < CARRIES_EVERY) return false;
        DeathSaves.Check save = DeathSaves.check(player, event.getSource()).rules(Decree.Rule.STAND_INS);
        Mob child = save.ok() ? nearestChild(player) : null;
        if (child == null || !save.claim()) return false;
        CARRIED.put(player.getUUID(), sl.getGameTime());
        Vec3 fell = player.position(), there = child.position();
        player.setHealth(Math.max(1, player.getMaxHealth() * CARRIED_HEALTH));
        player.clearFire();
        DeathSaves.grace(player, DeathSaves.GRACE);
        String name = Offspring.get(child).label();
        child.setHealth(0);
        child.die(event.getSource());                                                     // the blow is the child's now, and its killer's kill
        Vec3 spot = Teleport.standNear(player, sl, there, SPOT_WITHIN);
        Teleport.of(player).ignoringTeleportRoots().fallGuard(DeathSaves.GRACE).go(sl, spot == null ? there : spot);
        PrimogenitorFxHigher.carriedOn(player, sl, fell, there);
        Spells.tell(player, Component.literal("Your child " + name + " has died for you. You stand where it stood."));
        return true;
    }

    private static @Nullable Mob nearestChild(ServerPlayer player) {
        return PrimogenitorChildren.of(player).stream().filter(child -> child.level() == player.level() && child.distanceToSqr(player) <= CARRIES * CARRIES)
                .min(Comparator.comparingDouble(child -> child.distanceToSqr(player))).orElse(null);
    }

    // =========================
    // 3: Prayers
    // =========================

    /** Someone prayed at a Ritual Table: every Divine Mother near hears it, if it was meant for the Mother Goddess. */
    private static void prayed(ServerPlayer worshipper, String deity) {
        if (!deity.endsWith(DEITY) || !(worshipper.level() instanceof ServerLevel sl)) return;
        boolean[] answered = {false};
        for (ServerPlayer mother : List.copyOf(sl.players())) {
            if (mother == worshipper || !ChaosPrimogenitor.isPrimogenitor(mother, ChaosPrimogenitor.MOTHER)
                    || mother.distanceToSqr(worshipper) > PRAYER_HEARING * PRAYER_HEARING) continue;
            SidePrompt.ask(mother, "A prayer to the Mother Goddess of Depravity", List.of(worshipper.getDisplayName().getString() + " prays, "
                            + Math.round(mother.distanceTo(worshipper)) + " blocks from you.",
                    "Answer? You give " + PRAYER_COST + " spirituality: they are healed, what is foul on them is shed, and a second heart grows in them."
                            + " You get " + PRAYER_LEVELS + " levels of theirs and " + PRAYER_LIFE + " Life."), null, PRAYER_PROMPT, answer -> {
                if (!answer.yes()) return;
                if (answered[0]) ChaosPrimogenitor.refuse(mother, "Someone else has answered it.");
                else answered[0] = answerPrayer(mother, worshipper);
            });
        }
    }

    static boolean answerPrayer(ServerPlayer mother, ServerPlayer worshipper) {
        if (!worshipper.isAlive() || worshipper.isRemoved() || !(worshipper.level() instanceof ServerLevel sl)) {
            ChaosPrimogenitor.refuse(mother, "The prayer has ended.");
            return false;
        }
        if (!Spells.paySpirituality(mother, PRAYER_COST)) return false;
        int levels = Math.min(PRAYER_LEVELS, worshipper.experienceLevel);
        worshipper.giveExperienceLevels(-levels);
        mother.giveExperienceLevels(levels);
        PrimogenitorLife.give(mother, PRAYER_LIFE);
        if (!OneWay.stops(worshipper, mother)) PrimogenitorCurses.shed(worshipper, mother, sl);
        Support.heal(mother, worshipper, worshipper.getMaxHealth());
        if (!PrimogenitorSeeds.carries(worshipper)) PrimogenitorSeeds.giveHeart(mother, worshipper, sl);
        PrimogenitorFxHigher.shed(worshipper, sl);
        Spells.tell(worshipper, Component.literal("Someone hums, very far away. What was foul on you is gone, and something beside your heart begins to beat."));
        return true;
    }

    // =========================
    // 2: Hard to be rid of
    // =========================

    /** One thing that can hold them: when it does, and how it ends. */
    record Hold(Predicate<ServerPlayer> on, Consumer<ServerPlayer> off) {}

    /** To add a hold: one line. Not the wood they stepped into themselves. */
    static final List<Hold> HOLDS = List.of(
            new Hold(Exile::isExiled, Exile::bringBack),
            new Hold(Seal::isSealed, Seal::lift),
            new Hold(AbilityLock::isLocked, AbilityLock::lift),
            new Hold(Silence::isSilenced, Silence::lift),
            new Hold(PrimogenitorDivinity::hasSealedKey, KeySeal::unsealAll),
            new Hold(player -> true, SpellSeal::unsealAll),                               // it does not say whether there is one: looked through every 2 seconds
            new Hold(ArtifactLock::has, ArtifactLock::clear),
            new Hold(player -> Root.isRooted(player) && !HidesIn.anywhere(player) && !Exile.isExiled(player), Root::remove),
            new Hold(Freeze::isFrozen, Freeze::thaw),
            new Hold(Statue::isHeld, Statue::releaseAll),
            new Hold(Burial::isBuried, Burial::release),
            new Hold(Slumber::isAsleep, Slumber::wake));

    private static final int KEYS = 7;

    private static boolean hasSealedKey(ServerPlayer player) {
        for (int key = 1; key <= KEYS; key++) if (KeySeal.isSealed(player, key)) return true;
        return false;
    }

    /** Every tick: whatever has held them for 2 seconds lets go. */
    static void slipOut(ServerPlayer player) {
        int[] held = HELD.computeIfAbsent(player.getUUID(), id -> new int[HOLDS.size()]);
        for (int i = 0; i < held.length; i++) {
            Hold hold = HOLDS.get(i);
            if (!hold.on.test(player)) held[i] = 0;
            else if (++held[i] >= HOLDS_END) {
                held[i] = 0;
                hold.off.accept(player);
            }
        }
    }

    /** The most one blow takes of their whole health: a quarter from Sequence 2, a tenth as the Supreme, 1 for everyone else. */
    static float mostOf(LivingEntity one) {
        if (PrimogenitorForms.current(one) == ChaosPrimogenitor.SUPREME) return PrimogenitorForms.SUPREME_MOST;
        return one instanceof Player && ChaosPrimogenitor.isPrimogenitor(one, ChaosPrimogenitor.SUPREME) ? MOST_OF_A_BLOW : 1;
    }

    /** What is made to go through every ward (an execution, /kill, the void) goes through this too. */
    @Override public void damaged(LivingDamageEvent event) {
        LivingEntity one = event.getEntity();
        float most = mostOf(one);
        if (most >= 1 || event.getAmount() <= one.getMaxHealth() * most || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || Spells.isPiercing(one)) return;
        event.setAmount(one.getMaxHealth() * most);
    }

    // =========================
    // 1: Endless
    // =========================

    @Override public void died(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (!PrimogenitorChildren.isChild(event.getSource().getEntity()) || !(dead.level() instanceof ServerLevel sl)) return;
        LivingEntity parent = Offspring.get(event.getSource().getEntity()).parent();
        if (parent == dead || !parent.isAlive() || parent.level() != sl || !ChaosPrimogenitor.isPrimogenitor(parent, ChaosPrimogenitor.VALLEY_GOD) || !PrimogenitorLife.hasLife(dead)) return;
        for (LivingEntity next : PrimogenitorForms.foes(parent, sl, dead.position(), NEXT_ENEMY)) {
            if (next == dead || PrimogenitorSeeds.plant(parent, next) == null) continue;
            PrimogenitorFx.seedLeaps(dead.getBoundingBox().getCenter(), next, sl);
            return;
        }
    }

    // =========================
    // 0: Original Sin
    // =========================

    /** Whoever raises a hand against them carries a seed from then on, whether the blow lands or not. */
    @Override public boolean attacked(LivingAttackEvent event) {
        LivingEntity one = event.getEntity();
        if (!(event.getSource().getEntity() instanceof LivingEntity by) || by == one || !(one.level() instanceof ServerLevel sl)
                || !ChaosPrimogenitor.isPrimogenitor(one, ChaosPrimogenitor.PRIMOGENITOR) || !one.isAlive() || !Spells.isEnemy(one, by)) return false;
        if (PrimogenitorSeeds.plant(one, by) != null) PrimogenitorFx.seedLeaps(one.getBoundingBox().getCenter(), by, sl);
        return false;
    }

    // =========================
    // Moments
    // =========================

    @Override public void clearState(Player player) {
        FOUL.remove(player.getUUID());
        HELD.remove(player.getUUID());
    }
}
