package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ContractBreach;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.AbilityLock;
import net.lukario.circleofinevitability.status.Crimes;
import net.lukario.circleofinevitability.status.Crimes.Crime;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Key 3 of the Chaos Mist Pathway, Prosecution (Prosecutor, Sequence 7): seeing what a creature has done (status/Crimes) and
 * charging it with that. The punishments, and the sentences of an Overseer, are ChaosMistPathwayPunishments.
 *
 * The Case Book: every punishment a prosecutor has seen fall for a crime is written down (kept with the player) and
 * shown the next time; and a creature whose crimes they have seen is hit 10% harder.
 */
public final class ChaosMistPathwayProsecution {

    static final int DISCERN_COST = 150;
    static final double DISCERN_RADIUS = 24;
    static final int DISCERN_TICKS = 400;

    static final int ACCUSE_COST = 600;
    static final double ACCUSE_RANGE = 24;
    static final float FALSE_WITNESS = 0.15f;
    static final float CASE_BOOK_BONUS = 1.1f;

    static final int CAUGHT_COST = 500;
    static final double CAUGHT_RANGE = 24;
    static final int CAUGHT_TICKS = 60;
    static final int ACT_TICKS = 25;                            // a blow or a cast this fresh is still the act

    static final int TURN_COST = 7000;
    static final int TURN_TICKS = 120;

    static final int VICTIMS_COST = 9000;
    static final double VICTIMS_RANGE = 24;
    static final int VICTIMS_TICKS = 300;
    static final int VICTIMS_EVERY = 40;
    static final float VICTIMS_DAMAGE = 5;

    private static final String CASE_BOOK = "truth_case_book", DISCERN = "truth_discern", TURN = "truth_turn_the_charge";
    /** Whose crimes each prosecutor has seen. */
    private static final PlayerMap<Set<UUID>> KNOWN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT);
    /** True while a blow is on its way back, so two mirrors do not trade it for ever. */
    private static boolean returning;

    private ChaosMistPathwayProsecution() {}

    // =========================
    // Discern Crimes
    // =========================

    static AbilityWheel.Result discernCrimes(ServerPlayer player, ServerLevel sl) {
        Timers.start(player, DISCERN, DISCERN_TICKS);
        HudTimer.show(player, DISCERN, "Discerning", DISCERN_TICKS, ChaosMistPathwayFx.PALE);
        ChaosMistPathwayFx.discern(sl, player, DISCERN_RADIUS);
        look(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void secondTick(ServerPlayer player, ServerLevel sl) {
        if (Timers.active(player, DISCERN)) look(player, sl);
    }

    /** One second of sight. How many guilty ones there are. */
    static int look(ServerPlayer player, ServerLevel sl) {
        int guilty = 0;
        for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(DISCERN_RADIUS),
                e -> e != player && e.isAlive() && !e.isSpectator())) {
            Set<Crime> open = Crimes.open(one, player);
            if (open.isEmpty()) continue;
            guilty++;
            know(player, one);
            ChaosMistPathwayFx.crimes(player, one, open);
        }
        return guilty;
    }

    private static void know(ServerPlayer player, LivingEntity guilty) {
        Set<UUID> known = KNOWN.get(player);
        if (known == null) KNOWN.put(player, known = new HashSet<>());
        if (known.size() > 500) known.clear();
        known.add(guilty.getUUID());
    }

    static boolean knows(Player player, LivingEntity guilty) {
        Set<UUID> known = KNOWN.get(player);
        return known != null && known.contains(guilty.getUUID());
    }

    // =========================
    // Accuse
    // =========================

    static AbilityWheel.Result accuse(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, ACCUSE_RANGE);
        if (target == null) return ChaosMistPathway.refuse(player, "Look at the one you accuse.");
        accuse(player, target);
        return AbilityWheel.Result.FREE;
    }

    /** The charges against this one (an Overseer may see it through someone else's eyes). */
    static void accuse(ServerPlayer player, LivingEntity target) {
        boolean seen = knows(player, target);
        Set<Crime> open = Crimes.open(target, player);
        AbilityList list = AbilityList.create("truth_accuse").title("Accuse " + target.getDisplayName().getString())
                .hint(seen ? "Marked: what you saw it guilty of" : "You have not discerned its crimes");
        for (Crime crime : Crime.values()) {
            list.row(ChaosMistPathwayFx.SMALL + "crime_" + crime.id(), crime.label, word(crime.severity))
                    .description(crime.words + " " + caseBook(player, crime)).marked(seen && open.contains(crime));
        }
        list.onPick((p, picks) -> {
            if (!picks.isEmpty()) charge(p, target, Crime.values()[picks.getFirst()]);
        }).open(player);
    }

    private static String word(Crimes.Severity severity) {
        return switch (severity) {
            case PETTY -> "petty";
            case SERIOUS -> "serious";
            case GRAVE -> "grave";
        };
    }

    /** The charge is spoken: a verdict, a false witness, or nothing when it has answered for this already. */
    static boolean charge(ServerPlayer player, LivingEntity target, Crime crime) {
        if (!(player.level() instanceof ServerLevel sl) || !target.isAlive() || target.level() != sl
                || target.distanceTo(player) > ACCUSE_RANGE * 1.5 && !ChaosMistPathwayOverseer.covers(player, target)) {
            ChaosMistPathway.refuse(player, "It is out of reach of your voice.");
            return false;
        }
        boolean guilty = Crimes.isOpen(target, crime, player);
        if (!guilty && Crimes.all(target).contains(crime)) {
            know(player, target);
            ChaosMistPathway.refuse(player, crime == Crime.ASSAULT ? "It has not struck you or yours since. Nothing is punished twice."
                    : "It has answered for that. Nothing is punished twice.");
            return false;
        }
        if (!Spells.paySpirituality(player, ACCUSE_COST)) return false;
        if (!guilty) {
            falseWitness(player, sl);
            return false;
        }
        Crimes.charge(target, crime, player);
        know(player, target);
        ChaosMistPathwayPunishments.Punishment punishment = ChaosMistPathwayPunishments.draw(crime, player.getRandom());
        write(player, crime, punishment);
        player.sendSystemMessage(Component.literal(target.getDisplayName().getString() + " is guilty of " + crime.label.toLowerCase(java.util.Locale.ROOT) + ": ")
                .withStyle(ChatFormatting.WHITE).append(Component.literal(punishment.name() + ".").withStyle(ChatFormatting.RED)));
        verdict(player, target, sl, crime, punishment);
        return true;
    }

    /** The guilty one hears what for, and the punishment falls with the gavel. */
    static void verdict(LivingEntity accuser, LivingEntity target, ServerLevel sl, Crime crime, ChaosMistPathwayPunishments.Punishment punishment) {
        ChaosMistPathwayFx.guilty(sl, accuser, target, crime);
        Spells.tell(target, Component.literal("You are guilty of " + crime.label.toLowerCase(java.util.Locale.ROOT) + ": " + punishment.name().toLowerCase(java.util.Locale.ROOT) + ".")
                .withStyle(ChatFormatting.RED));
        Later.run(sl, ChaosMistPathwayFx.GAVEL_FALLS, () -> {
            if (target.isAlive() && target.level() == sl) ChaosMistPathwayPunishments.punish(accuser, target, sl, crime, punishment);
        });
    }

    /** You accused someone of nothing. */
    static void falseWitness(ServerPlayer player, ServerLevel sl) {
        Crimes.commit(player, Crime.FRAUD);
        ChaosMistPathwayFx.falseWitness(sl, player);
        Spells.tell(player, Component.literal("It never did that. The lie comes back to you."));
        player.invulnerableTime = 0;
        player.hurtServer(sl, ContractBreach.source(sl), player.getMaxHealth() * FALSE_WITNESS);
    }

    // =========================
    // The Case Book
    // =========================

    private static CompoundTag book(ServerPlayer player) {
        return player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG).getCompoundOrEmpty(CASE_BOOK);
    }

    private static void write(ServerPlayer player, Crime crime, ChaosMistPathwayPunishments.Punishment punishment) {
        CompoundTag kept = player.getPersistentData().getCompoundOrEmpty(ServerPlayer.PERSISTED_NBT_TAG);
        CompoundTag book = kept.getCompoundOrEmpty(CASE_BOOK);
        String key = crime.name() + "/" + punishment.id();
        book.putInt(key, book.getIntOr(key, 0) + 1);
        kept.put(CASE_BOOK, book);
        player.getPersistentData().put(ServerPlayer.PERSISTED_NBT_TAG, kept);
    }

    /** What the book says about a crime: the punishments seen so far. */
    static String caseBook(ServerPlayer player, Crime crime) {
        CompoundTag book = book(player);
        List<ChaosMistPathwayPunishments.Punishment> pool = ChaosMistPathwayPunishments.POOLS.get(crime), seen = new ArrayList<>();
        for (ChaosMistPathwayPunishments.Punishment one : pool) if (book.getIntOr(crime.name() + "/" + one.id(), 0) > 0) seen.add(one);
        if (seen.isEmpty()) return "Your Case Book does not say yet how it is punished.";
        String odds = "Case Book, 1 in " + pool.size() + " each: ";
        int unknown = pool.size() - seen.size();
        return odds + seen.stream().map(p -> p.name() + " (" + p.description() + ")").collect(Collectors.joining(" "))
                + (unknown == 0 ? "" : " " + unknown + " more not seen yet.");
    }

    // =========================
    // Caught in the Act
    // =========================

    /** It is striking, casting, aiming or about to burst this very moment. */
    static boolean inTheAct(LivingEntity target) {
        if (target.swinging || target.isUsingItem() || Crimes.hitAge(target) <= ACT_TICKS) return true;
        if (target instanceof Creeper creeper && (creeper.getSwellDir() > 0 || creeper.isIgnited())) return true;
        Casts.Cast last = Casts.last(target);
        return last != null && target.level().getGameTime() - last.time() <= ACT_TICKS;
    }

    static AbilityWheel.Result caughtInTheAct(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, CAUGHT_RANGE);
        if (target == null) return ChaosMistPathway.refuse(player, "Look at the one you accuse.");
        if (!inTheAct(target)) return ChaosMistPathway.refuse(player, "It is doing nothing you could catch it at. Wait for a blow or a cast.");
        catchIt(target, sl, Spells.holdLength(target, CAUGHT_TICKS));
        return AbilityWheel.Result.DONE;
    }

    static void catchIt(LivingEntity target, ServerLevel sl, int ticks) {
        target.stopUsingItem();
        target.swinging = false;
        if (target instanceof Creeper creeper) creeper.setSwellDir(-1);
        if (target instanceof Mob mob) mob.getNavigation().stop();
        Root.apply(target, ticks, RootRestriction.MOVE, RootRestriction.JUMP, RootRestriction.ATTACK, RootRestriction.ABILITIES,
                RootRestriction.TELEPORT, RootRestriction.USE_ITEMS);
        AbilityLock.apply(target, ticks);
        ChaosMistPathwayFx.caught(sl, target, ticks);
    }

    // =========================
    // Turn the Charge
    // =========================

    static AbilityWheel.Result turnTheCharge(ServerPlayer player, ServerLevel sl) {
        Timers.start(player, TURN, TURN_TICKS);
        HudTimer.show(player, TURN, "Charge turned", TURN_TICKS, ChaosMistPathwayFx.PALE);
        ChaosMistPathwayFx.turnTheCharge(sl, player, TURN_TICKS);
        return AbilityWheel.Result.DONE;
    }

    /** A guilty creature's blow goes back to it. */
    static boolean attacked(LivingAttackEvent event) {
        LivingEntity victim = event.getEntity();
        if (returning || !Timers.active(victim, TURN) || !(victim.level() instanceof ServerLevel sl)
                || !(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker == victim || !Crimes.isGuilty(attacker)) return false;
        returning = true;
        try {
            Spells.strike(victim, attacker, event.getAmount());
        } finally {
            returning = false;
        }
        ChaosMistPathwayFx.turned(sl, victim, attacker);
        return true;
    }

    // =========================
    // Let the Victims Speak
    // =========================

    static AbilityWheel.Result letTheVictimsSpeak(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, VICTIMS_RANGE);
        if (target == null) return ChaosMistPathway.refuse(player, "Look at the killer.");
        int victims = Crimes.victims(target).size();
        if (victims == 0) return ChaosMistPathway.refuse(player, "Nobody comes. It has killed no one.");
        float damage = VICTIMS_DAMAGE * ChaosMistPathway.growth(player, ChaosMistPathway.OVERSEER);
        ChaosMistPathwayFx.victims(sl, target, victims, VICTIMS_TICKS);
        for (int i = 0; i < victims; i++) {
            int ghost = i;
            for (int t = 30 + i * 4; t < VICTIMS_TICKS; t += VICTIMS_EVERY) Later.run(sl, t, () -> {
                if (!target.isAlive() || !Spells.casterStillHere(player, sl) || target.level() != sl) return;
                Spells.strikeThrough(player, target, damage);
                ChaosMistPathwayFx.victimStrikes(sl, target, ghost, victims);
            });
        }
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Passive: the Case Book
    // =========================

    static void hurt(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof Player attacker && ChaosMistPathway.isChaosMistPathway(attacker, ChaosMistPathway.PROSECUTOR)
                && knows(attacker, event.getEntity())) event.setAmount(event.getAmount() * CASE_BOOK_BONUS);
    }

    static void clearState(Player player) {
        Timers.clear(player, DISCERN);
        Timers.clear(player, TURN);
        HudTimer.hide(player, DISCERN);
        HudTimer.hide(player, TURN);
    }
}
