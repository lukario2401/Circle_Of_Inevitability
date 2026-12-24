package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting.GreatOldOne.Thought;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Leaning;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Freeze;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Concealment;
import net.lukario.circleofinevitability.status.FallGuard;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Slumber;
import net.lukario.circleofinevitability.status.WallWalk;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Key 7: Sealed Letter (Messenger of God, Sequence 3) and Borrowed Thought (Great Old One Attendant, 2), both by the list of GreatOldOnes.
 *
 * Sealed Letter: they choose who sends it, fold up into an envelope and fly after one enemy, through walls and past everything, unseen
 * and untouchable. At its chest the seal breaks: 40 damage, 25 Resonance, whatever that Great Old One wrote, and they stand behind it.
 * Any creature can bring one: send(caster, sl, target, sender).
 *
 * Borrowed Thought: for 30 seconds one facet of another mind thinks in them. Not the same one twice in a row.
 */
final class EverlastingLetters implements EverlastingPart {

    // =========================
    // Costs (spirituality)
    // =========================
    static final int LETTER_COST = 20000, THOUGHT_COST = 28000;

    // Sealed Letter
    static final double LETTER_RANGE = 64;
    static final float LETTER = 40, LETTER_RESONANCE = 25;
    /** Blocks a tick; how near it is opened; from further than FAR only the last STRETCH is flown. */
    static final double SPEED = 2, ARRIVES = 2.4, FAR = LETTER_RANGE + 8, STRETCH = 44;
    /** However it is held up, it arrives after this long (ticks past the time it needs). */
    private static final int SPARE = 15;
    private static final int LANDING = 100;
    private static final double BEHIND = 1.4;
    private static final int LISTED = 40;
    private static final String WALLS = "everlasting_sealed_letter";
    private static final Set<RootRestriction> FOLDED = EnumSet.of(RootRestriction.ABILITIES, RootRestriction.ATTACK, RootRestriction.USE_ITEMS, RootRestriction.BLOCKS);

    // Borrowed Thought
    static final int THOUGHT_TICKS = 600;
    private static final Set<RootRestriction> INTERRUPTS = EnumSet.of(RootRestriction.ABILITIES, RootRestriction.ATTACK, RootRestriction.USE_ITEMS);
    private static final String HUD = "everlasting_thought";

    private static final int SAID = EverlastingFx.LILAC & 0xFFFFFF;
    private static final String[] DELIVERED = {"You have a letter.", "Sign here.", "It was addressed to you.", "Somebody wrote to you. Finally."};

    /** One letter on its way. */
    private static final class Mail {
        final LivingEntity caster, target;
        final ServerLevel sl;
        final GreatOldOne sender;
        final Vec3 from;
        final long due;
        final boolean flewBefore, hadFlight;

        Mail(LivingEntity caster, LivingEntity target, ServerLevel sl, GreatOldOne sender, long due) {
            this.caster = caster;
            this.target = target;
            this.sl = sl;
            this.sender = sender;
            this.from = caster.position();
            this.due = due;
            this.flewBefore = caster instanceof Player player && player.getAbilities().flying;
            this.hadFlight = Flight.has(caster);
        }
    }

    private static final Map<UUID, Mail> MAIL = new HashMap<>();
    private static final Map<UUID, Thought> THINKING = new HashMap<>();
    /** Whose thought each of them had last. */
    private static final PlayerMap<String> LAST = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT);

    @Override
    public void setUp() {
        Root.addHold((one, restriction) -> !MAIL.isEmpty() && FOLDED.contains(restriction) && MAIL.containsKey(one.getUUID()));
        Root.addImmunity((one, restriction) -> INTERRUPTS.contains(restriction) && isSteady(one));
        Freeze.addImmunity(EverlastingLetters::isSteady);
        Slumber.addImmunity(EverlastingLetters::isSteady);
        Fear.addImmunity(EverlastingLetters::isSteady);
        Resonance.addGain((speaker, listener) -> {
            Thought thought = thoughtOf(speaker);
            return thought == null ? 1 : GreatOldOnes.isRepeating(speaker) ? 0 : thought.of().carries;
        });
        Casts.addListener((caster, sl, cast) -> {
            Thought thought = thoughtOf(caster);
            if (thought != null && thought.of().speaks != null) thought.of().speaks.run(thought, caster, cast);
        });
    }

    // =========================
    // Sealed Letter: the choice
    // =========================

    /** Opens the list of senders. It is paid for when the letter is folded. */
    static AbilityWheel.Result sealedLetter(ServerPlayer player, ServerLevel sl) {
        if (isMail(player)) return Everlasting.refuse(player, "You are a letter already.");
        LivingEntity target = Spells.aimEnemy(player, sl, LETTER_RANGE);
        if (target == null && addressees(player, sl).isEmpty())
            return Everlasting.refuse(player, "Look at an enemy within " + (int) LETTER_RANGE + " blocks. Nobody else here has listened to you (25 Resonance).");
        senders(target == null ? "Who writes?" : "Who writes to " + target.getDisplayName().getString() + "?", (one, sender) -> written(one, sender, target)).open(player);
        return AbilityWheel.Result.FREE;
    }

    /** The ten, each with what its letter does. */
    private static AbilityList senders(String title, BiConsumer<ServerPlayer, GreatOldOne> chosen) {
        List<GreatOldOne> all = GreatOldOnes.all();
        AbilityList list = AbilityList.create("everlasting_sealed_letter").title(title).hint("The letter folds around you and flies at once");
        for (GreatOldOne one : all) list.row(one.icon(), one.name(), one.letterBrief()).description(one.letter());
        return list.onPick((player, picks) -> chosen.accept(player, all.get(picks.getFirst())));
    }

    /** The sender is known. To whom: the one they looked at, the one they look at now, or somebody from the list. */
    private static void written(ServerPlayer player, GreatOldOne sender, @Nullable LivingEntity meant) {
        if (!(player.level() instanceof ServerLevel sl) || !player.isAlive()) return;
        LivingEntity target = mayGetMail(player, sl, meant) && meant.distanceTo(player) <= FAR ? meant : Spells.aimEnemy(player, sl, LETTER_RANGE);
        if (target != null) {
            post(player, sl, target, sender);
            return;
        }
        List<LivingEntity> all = addressees(player, sl);
        if (all.isEmpty()) {
            Everlasting.refuse(player, "There is nobody left to write to.");
            return;
        }
        AbilityList list = AbilityList.create("everlasting_sealed_letter_to").title("To whom?");
        for (LivingEntity one : all)
            list.row(sender.icon(), one.getDisplayName().getString(), (int) Resonance.of(player, one) + " Resonance, " + (int) one.distanceTo(player) + " blocks away");
        list.onPick((one, picks) -> post(one, sl, all.get(picks.getFirst()), sender)).open(player);
    }

    /** Everyone in this dimension whom their voice sits in (25 Resonance), the nearest first. */
    static List<LivingEntity> addressees(LivingEntity caster, ServerLevel sl) {
        return Resonance.listeners(caster, sl).stream()
                .filter(one -> Resonance.atLeast(caster, one, Resonance.Stage.LISTENING) && mayGetMail(caster, sl, one))
                .sorted(Comparator.comparingDouble(caster::distanceToSqr)).limit(LISTED).toList();
    }

    private static boolean mayGetMail(LivingEntity caster, ServerLevel sl, @Nullable LivingEntity target) {
        return target != null && target != caster && target.isAlive() && !target.isRemoved() && target.level() == sl && Spells.isEnemy(caster, target);
    }

    /** Paid, and off it goes. False (nothing is paid): it cannot be sent any more. */
    static boolean post(ServerPlayer player, ServerLevel sl, LivingEntity target, GreatOldOne sender) {
        if (player.level() != sl || !player.isAlive() || isMail(player)) return false;
        if (!mayGetMail(player, sl, target)) {
            Everlasting.refuse(player, "Nobody lives there any more.");
            return false;
        }
        if (!Spells.paySpirituality(player, LETTER_COST)) return false;
        EverlastingVoice.owes(player, LETTER_COST);
        EverlastingRavings.casts(player);
        return send(player, sl, target, sender);
    }

    // =========================
    // Sealed Letter: the flight
    // =========================

    static boolean isMail(Entity one) { return one != null && MAIL.containsKey(one.getUUID()); }

    /** Any creature becomes the letter and flies after 'target'. False: it cannot now, nothing has happened. */
    static boolean send(LivingEntity caster, ServerLevel sl, LivingEntity target, GreatOldOne sender) {
        if (isMail(caster) || !caster.isAlive() || !mayGetMail(caster, sl, target)) return false;
        double away = middle(caster).distanceTo(middle(target)), way = away > FAR ? STRETCH : away;
        int flight = (int) Math.ceil(way / SPEED) + SPARE;
        EverlastingFxHighest.letterFolds(sl, caster, sender);
        if (caster.isPassenger()) caster.stopRiding();
        caster.ejectPassengers();
        Mail mail = new Mail(caster, target, sl, sender, sl.getGameTime() + flight);
        MAIL.put(caster.getUUID(), mail);
        Concealment.hide(caster, flight + 5);
        if (away > FAR) {
            // from the other end of the world: it is posted, and comes out of the air near the one it is for
            Vec3 back = middle(caster).subtract(middle(target)).multiply(1, 0, 1).normalize().scale(STRETCH);
            Teleport.of(caster).ignoringTeleportRoots().go(sl, target.position().add(back).add(0, 6, 0));
        }
        if (caster instanceof ServerPlayer player) {
            Flight.grant(player, flight + 5);
            player.getAbilities().flying = true;                                    // it flies: no wall stops it (WallWalk)
            player.onUpdateAbilities();
            WallWalk.start(player, WALLS);
        }
        return true;
    }

    private static Vec3 middle(LivingEntity one) { return one.getBoundingBox().getCenter(); }

    private static void flies(Mail mail, long now) {
        LivingEntity caster = mail.caster, target = mail.target;
        if (!Spells.casterStillHere(caster, mail.sl)) {                             // died, left or carried off to another world
            unfold(mail, null);
            return;
        }
        if (!target.isAlive() || target.isRemoved() || target.level() != mail.sl) {
            unfold(mail, caster.position());
            if (caster instanceof ServerPlayer player) EverlastingOratory.over(player, "Return to sender. Nobody lives there any more.");
            return;
        }
        Vec3 way = middle(target).subtract(middle(caster));
        double far = way.length();
        if (far <= ARRIVES || now >= mail.due) {
            arrives(mail);
            return;
        }
        Vec3 direction = way.scale(1 / far), step = direction.scale(Math.min(SPEED, far));
        EverlastingFxHighest.letterFlies(mail.sl, middle(caster), direction, mail.sender);
        caster.fallDistance = 0;
        if (caster instanceof Player) {
            caster.setDeltaMovement(step);                                          // their own game moves them, so the eyes go along
            caster.hurtMarked = true;
        } else {
            caster.setDeltaMovement(Vec3.ZERO);
            caster.setPos(caster.position().add(step));
        }
    }

    private static void arrives(Mail mail) {
        LivingEntity caster = mail.caster, target = mail.target;
        Vec3 back = target.position().subtract(Spells.flatLook(target).scale(BEHIND + target.getBbWidth() / 2));
        Vec3 spot = Teleport.standNear(caster, mail.sl, back, 2);
        if (spot == null) spot = Teleport.standNear(caster, mail.sl, target.position(), 4);
        unfold(mail, spot == null ? target.position() : spot);
        Spells.faceNow(caster, target.getEyePosition());
        if (caster instanceof ServerPlayer player) player.forceSetRotation(player.getYRot(), false, player.getXRot(), false);
        opened(caster, mail.sl, target, mail.sender);
    }

    /** They are themselves again, there (null: they are gone, only what was lent is taken back). */
    private static void unfold(Mail mail, @Nullable Vec3 there) {
        LivingEntity caster = mail.caster;
        MAIL.remove(caster.getUUID());
        if (there != null) {
            Vec3 feet = Teleport.fits(caster, mail.sl, there) ? there : Teleport.standNear(caster, mail.sl, there, 5);
            Teleport.of(caster).ignoringTeleportRoots().fallGuard(LANDING).go(mail.sl, feet == null ? mail.from : feet);
            caster.setDeltaMovement(Vec3.ZERO);
            caster.hurtMarked = true;
        }
        if (caster instanceof ServerPlayer player) {
            WallWalk.stop(player, WALLS);
            if (!mail.hadFlight) Flight.end(player);
            if (player.getAbilities().flying && !mail.flewBefore) {
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        }
        FallGuard.protect(caster, LANDING);
        Concealment.reveal(caster);
    }

    /** The seal breaks. The flight is not needed for it: whoever has a letter in their hand can open it here. */
    static void opened(LivingEntity caster, ServerLevel sl, LivingEntity target, GreatOldOne sender) {
        EverlastingFxHighest.letterArrives(sl, target, sender);
        SpokenWords.say(caster, EverlastingOratory.pick(caster, DELIVERED), SAID);
        if (target instanceof ServerPlayer player) EverlastingOratory.over(player, "A letter from the " + sender.name() + ": " + sender.letterBrief() + ".");
        GreatOldOne.Letter letter = new GreatOldOne.Letter(caster, target, sl, sender);
        Spells.strike(caster, target, LETTER * letter.might());
        if (!target.isAlive()) return;
        Everlasting.resound(caster, target, LETTER_RESONANCE);
        sender.opens.run(letter);
    }

    // =========================
    // Borrowed Thought
    // =========================

    static @Nullable Thought thoughtOf(@Nullable Entity who) { return who == null || THINKING.isEmpty() ? null : THINKING.get(who.getUUID()); }

    private static boolean isSteady(LivingEntity who) {
        Thought thought = thoughtOf(who);
        return thought != null && thought.of().steady;
    }

    /** Opens the list of the ten. It is paid for when one is chosen. */
    static AbilityWheel.Result borrowedThought(ServerPlayer player, ServerLevel sl) {
        List<GreatOldOne> all = GreatOldOnes.all();
        AbilityList list = AbilityList.create("everlasting_borrowed_thought").title("Whose thought?").hint("For 30 seconds. Never the same one twice in a row");
        Thought now = thoughtOf(player);
        for (GreatOldOne one : all) {
            boolean again = one.id().equals(LAST.get(player));
            list.row(one.icon(), one.name(), again ? "You have only just thought that" : one.thoughtBrief()).description(one.thought()).locked(again).marked(now != null && now.of() == one);
        }
        list.onPick((one, picks) -> borrow(one, all.get(picks.getFirst()))).open(player);
        return AbilityWheel.Result.FREE;
    }

    /** One was chosen. False (nothing is paid): not that one again. */
    static boolean borrow(ServerPlayer player, GreatOldOne of) {
        if (!player.isAlive() || of.id().equals(LAST.get(player)) || !Spells.paySpirituality(player, THOUGHT_COST)) return false;
        EverlastingVoice.owes(player, THOUGHT_COST);
        EverlastingRavings.casts(player);
        LAST.put(player, of.id());
        think(player, of, THOUGHT_TICKS);
        HudTimer.show(player, HUD, of.name(), THOUGHT_TICKS, of.rgb());
        return true;
    }

    /** Any creature thinks with this facet for so long. One mind at a time: the last one goes. */
    static void think(LivingEntity who, GreatOldOne of, int ticks) {
        if (!(who.level() instanceof ServerLevel sl)) return;
        wakes(who);
        Thought thought = new Thought(who, of, sl.getGameTime(), sl.getGameTime() + ticks);
        GreatOldOnes.begun(who);
        THINKING.put(who.getUUID(), thought);
        EverlastingFxHighest.aspect(sl, who, of, ticks);
        of.begins.run(thought);
        if (of.steady) {
            Slumber.wake(who);
            Freeze.thaw(who);
            Root.remove(who, INTERRUPTS.toArray(RootRestriction[]::new));
        }
    }

    /** Their mind is their own again. */
    static void wakes(LivingEntity who) {
        Thought thought = THINKING.remove(who.getUUID());
        if (thought == null) return;
        // a player who came back from death is another body: what was lent is taken from the one that is here
        Thought here = thought.who() == who ? thought : new Thought(who, thought.of(), thought.since(), thought.until());
        here.of().ends.run(here);
        EverlastingFxHighest.aspectEnds(here.sl(), who);
        if (who instanceof ServerPlayer player) HudTimer.hide(player, HUD);
    }

    // =========================
    // Events
    // =========================

    @Override
    public void serverTick(long time) {
        if (!MAIL.isEmpty()) for (Mail mail : List.copyOf(MAIL.values())) flies(mail, mail.sl.getGameTime());
        if (!THINKING.isEmpty()) for (Thought thought : List.copyOf(THINKING.values())) {
            long left = thought.left();
            if (left <= 0 || !thought.who().isAlive() || thought.who().isRemoved()) wakes(thought.who());
            else if ((thought.sl().getGameTime() - thought.since()) % 20 == 1) thought.of().everySecond.run(thought);
        }
        if (time % 20 == 0) GreatOldOnes.sweep(time);
    }

    @Override
    public boolean attacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (isMail(victim)) return true;                                        // also where hiding is forbidden: nothing stops a letter
            Thought thought = thoughtOf(victim);
            if (thought != null && thought.of().evades > 0 && event.getSource().getEntity() != victim && Leaning.comes(victim.getRandom(), thought.of().evades, victim, event.getSource().getEntity())) {
                thought.shows(null);
                return true;
            }
        }
        return GreatOldOnes.attacked(event);
    }

    @Override
    public void damaged(LivingDamageEvent event) {
        if (!THINKING.isEmpty()) {
            Thought victim = thoughtOf(event.getEntity()), attacker = thoughtOf(event.getSource().getEntity());
            if (victim != null && victim.of().suffers != null) victim.of().suffers.run(victim, event);
            if (attacker != null && attacker != victim && attacker.of().harms != null) attacker.of().harms.run(attacker, event);
        }
        GreatOldOnes.damaged(event);
    }

    @Override
    public void died(LivingDeathEvent event) {
        LivingEntity one = event.getEntity();
        Mail mail = MAIL.get(one.getUUID());
        if (mail != null) unfold(mail, null);
        wakes(one);
        GreatOldOnes.forget(one);
    }

    @Override
    public void clearState(Player player) {
        Mail mail = MAIL.get(player.getUUID());
        if (mail != null) unfold(mail, mail.caster == player && player.isAlive() ? mail.from : null);
        wakes(player);
        GreatOldOnes.forget(player);
    }

    @Override
    public void leaves(ServerPlayer player) { clearState(player); }

    @Override
    public void stops() {
        MAIL.clear();
        THINKING.clear();
        LAST.clear();
        GreatOldOnes.stops();
    }
}
