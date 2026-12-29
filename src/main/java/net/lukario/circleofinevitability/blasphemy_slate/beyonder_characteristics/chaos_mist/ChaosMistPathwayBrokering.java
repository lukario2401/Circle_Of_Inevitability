package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.LowSequenceCosts;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.Gaze;
import net.lukario.circleofinevitability.combat.HelpingHand;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.combat.Wants;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Contracts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.ItemWorth;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Favours;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Fear;
import net.lukario.circleofinevitability.status.Feud;
import net.lukario.circleofinevitability.status.Forgotten;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Shade;
import net.lukario.circleofinevitability.status.Taunt;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Key 1 of the Chaos Mist Pathway, Brokering (Broker, Sequence 9): reading what a creature wants, setting two on each other
 * or making peace, talking one down, and calling in what is owed. Contacts, the fifth entry, is ChaosMistPathwayContacts.
 *
 * Favours are the Mist Sphere's (chaos_mist/Favours): a debt made with either shows in the same Gray Ledger. Besides
 * overpaid deals, a Broker earns them by Introduce (the winner of a fight you arranged, both sides of a fight you ended: once per
 * creature every FAVOUR_WAIT) and by handing a creature what it wants (sneak + right-click with it in hand).
 */
public final class ChaosMistPathwayBrokering {

    static final int SIZE_UP_COST = LowSequenceCosts.SEQ9_LIGHT;
    static final double SIZE_UP_RANGE = 32;
    static final double AIM_ANGLE = 8;

    static final int INTRODUCE_COST = LowSequenceCosts.SEQ9_NORMAL;
    static final double INTRODUCE_RANGE = 32;
    static final int INTRODUCE_PICK_TICKS = 200;                // the second one within 10 s of the first
    static final int INTRODUCE_TICKS = 400;
    static final int FAVOUR_WAIT = 12000;                       // one favour per creature every 10 minutes this way
    static final String FAVOUR_WAITS = "truth_favour_wait";

    static final int SILVER_COST = LowSequenceCosts.SEQ9_NORMAL;
    static final double SILVER_RANGE = 16;
    static final int SILVER_TICKS = 120;
    static final int SILVER_WAIT = 1200;                        // once a minute on each
    static final String SILVER_WAITS = "truth_silver_word";
    static final int SILVER_PLAYER_TICKS = 200;

    static final int CALL_SEQUENCE = 8;
    static final int CALL_COST = 40;
    static final int CALL_MOST = 3;
    static final int CALL_TICKS = 400;
    static final int CALL_CALM = 300;

    /** The first one a player picked with Introduce, until when. */
    private record First(LivingEntity who, long until) {}

    private static final PlayerMap<First> FIRST = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH, PlayerMap.Clear.DIMENSION);
    /** A player talked down: their next blow on that speaker is halved. */
    private record Softened(UUID speaker, long until) {}

    private static final PlayerMap<Softened> SOFTENED = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    private ChaosMistPathwayBrokering() {}

    // =========================
    // Size Up
    // =========================

    /** A price of Contracts said so that it means something: "3 emeralds". */
    private static String inEmeralds(double price) {
        int emeralds = ItemWorth.countFor(ItemWorth.perItem(new ItemStack(Items.EMERALD)), Integer.MAX_VALUE, price);
        return emeralds == 1 ? "1 emerald" : emeralds + " emeralds";
    }

    static AbilityWheel.Result sizeUp(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = AimCreature.pick(player, sl, SIZE_UP_RANGE, AIM_ANGLE);
        if (target == null) return ChaosMistPathway.refuse(player, "Look at the creature you want to read.");
        int shade = Shade.of(target);
        ItemStack want = new ItemStack(Wants.of(target));
        player.sendSystemMessage(Component.literal(target.getDisplayName().getString()).withStyle(ChatFormatting.WHITE)
                .append(Component.literal(" is " + mood(player, target) + ". " + intention(player, target)).withStyle(ChatFormatting.GRAY)));
        player.sendSystemMessage(Component.literal("Shade " + shade + " (" + Shade.word(shade) + "), "
                + Math.round(target.getHealth()) + " of " + Math.round(target.getMaxHealth()) + " health"
                + (Beyonders.isBeyonder(target) ? ", " + Beyonders.describe(target) : "") + ".").withStyle(ChatFormatting.GRAY));
        player.sendSystemMessage(Component.literal("It wants: ").withStyle(ChatFormatting.GRAY)
                .append(want.getHoverName().copy().withStyle(ChatFormatting.GOLD))
                .append(Component.literal(target instanceof Mob mob && !(target instanceof Player)
                        ? ". Its price is about " + inEmeralds(Contracts.price(mob, player)) + "." : ".").withStyle(ChatFormatting.GRAY)));
        if (ChaosMistPathway.isChaosMistPathway(player, ChaosMistPathway.TRUTH)) {
            ChaosMistPathwayFlaws.Flaw flaw = ChaosMistPathwayFlaws.of(target);
            player.sendSystemMessage(Component.literal("Its flaw: ").withStyle(ChatFormatting.GRAY).append(Component.literal(flaw.title).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" (" + flaw.words + ").").withStyle(ChatFormatting.GRAY)));
        }
        ChaosMistPathwayFx.sizeUp(player, target, shade);
        return AbilityWheel.Result.DONE;
    }

    /** What it feels. */
    static String mood(ServerPlayer reader, LivingEntity target) {
        if (Fear.isAfraid(target)) return "afraid";
        if (target instanceof Mob mob && mob.getTarget() != null) return mob.getTarget() == reader ? "angry at you" : "angry at " + mob.getTarget().getDisplayName().getString();
        if (target.getHealth() < target.getMaxHealth() * 0.3f) return "hurt and afraid";
        return "calm";
    }

    /** What it is about to do. */
    static String intention(ServerPlayer reader, LivingEntity target) {
        if (Fear.isAfraid(target)) return "It is about to flee.";
        if (target instanceof Mob mob) {
            if (mob.getTarget() == reader) return mob.distanceTo(reader) < 4 ? "It is about to strike you." : "It is coming for you.";
            if (mob.getTarget() != null) return "It is busy with someone else.";
            return mob.getNavigation().isInProgress() ? "It is on its way somewhere." : "It has no plans.";
        }
        if (target instanceof ServerPlayer other) {
            if (other.isUsingItem()) return "They are about to use what they hold.";
            if (Gaze.lookingAt(other, reader, 20, 48)) return "They are watching you.";
        }
        return "Nothing you can see coming.";
    }

    // =========================
    // Introduce
    // =========================

    static AbilityWheel.Result introduce(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = AimCreature.pick(player, sl, INTRODUCE_RANGE, AIM_ANGLE);
        if (target == null) return ChaosMistPathway.refuse(player, "Look at a creature to introduce.");
        First first = FIRST.get(player);
        if (first == null || first.until < sl.getGameTime() || !first.who.isAlive() || first.who.level() != sl || first.who == target) {
            FIRST.put(player, new First(target, sl.getGameTime() + INTRODUCE_PICK_TICKS));
            ChaosMistPathwayFx.picked(player, target);
            Spells.tell(player, Component.literal("And whom should " + target.getDisplayName().getString() + " meet?"));
            return AbilityWheel.Result.FREE;
        }
        LivingEntity one = first.who;
        if (one instanceof Player && target instanceof Player) return ChaosMistPathway.refuse(player, "Two players choose their own company.");
        String names = one.getDisplayName().getString() + " and " + target.getDisplayName().getString();
        AbilityList.create("truth_introduce").title("Introduce").hint(names)
                .row(ChaosMistPathwayFx.SMALL + "set_against", "Set against each other", "20 s")
                .description("They fight each other for 20 seconds. If one falls, the winner owes you a favour.")
                .row(ChaosMistPathwayFx.SMALL + "make_peace", "Make peace", "20 s")
                .description("They leave each other alone for 20 seconds. If they were fighting, both owe you a favour.")
                .onPick((p, picks) -> {
                    if (picks.isEmpty() || !one.isAlive() || !target.isAlive() || one.level() != p.level() || target.level() != p.level()) return;
                    if (!Spells.paySpirituality(p, INTRODUCE_COST)) return;
                    FIRST.remove(p);
                    introduce(p, (ServerLevel) p.level(), one, target, picks.getFirst() == 1);
                })
                .open(player);
        return AbilityWheel.Result.FREE;
    }

    /** The two are introduced. True when it took on both. */
    static boolean introduce(ServerPlayer player, ServerLevel sl, LivingEntity a, LivingEntity b, boolean peace) {
        for (LivingEntity one : new LivingEntity[]{a, b}) {
            if (one instanceof Mob && (Contracts.isBoss(one) || SequenceGap.stronger(one, player)) && player.getRandom().nextFloat() < 0.6f) {
                Spells.tell(player, Component.literal(one.getDisplayName().getString() + " does not care for your introductions."));
                return false;
            }
        }
        if (peace) {
            if (calm(a, b, INTRODUCE_TICKS) | calm(b, a, INTRODUCE_TICKS)) {       // there was a quarrel to end
                favour(player, a);
                favour(player, b);
            }
        } else if (a instanceof Mob first && b instanceof Mob second) {
            if (Feud.start(first, second, INTRODUCE_TICKS, 32, (feud, how, winner) -> {
                if (how == Feud.End.DIED && winner != null) favour(player, winner);
            }) == null) {
                Spells.tell(player, Component.literal("One of them has other company already."));
                Spells.giveSpirituality(player, Spells.costFor(player, INTRODUCE_COST));     // nothing was arranged
                return false;
            }
        } else {
            Mob mob = a instanceof Mob m ? m : (Mob) b;
            Taunt.apply(mob, mob == a ? b : a, Spells.holdLength(mob, INTRODUCE_TICKS));
        }
        ChaosMistPathwayFx.introduced(sl, a, b, peace);
        return true;
    }

    /** It leaves the other alone. True when it was after them. */
    private static boolean calm(LivingEntity one, LivingEntity other, int ticks) {
        Feud feud = Feud.of(one);
        if (feud != null) feud.end(Feud.End.CANCELLED);
        if (!(one instanceof Mob mob)) return feud != null;
        boolean quarrel = feud != null || mob.getTarget() == other;
        if (Taunt.targetOf(mob) == other) Taunt.remove(mob);
        if (mob.getTarget() == other) mob.setTarget(null);
        Forgotten.apply(mob, other, ticks);
        return quarrel;
    }

    /** It owes the broker one (once every FAVOUR_WAIT for each creature). */
    static boolean favour(ServerPlayer player, LivingEntity debtor) {
        if (!(debtor instanceof Mob mob) || !mob.isAlive() || Marionette.isSummoned(mob) || Timers.active(mob, FAVOUR_WAITS)) return false;
        Timers.start(mob, FAVOUR_WAITS, FAVOUR_WAIT);
        Favours.owe(player, mob, 1);
        return true;
    }

    /** Sneak + right-click with the very thing it wants: it takes one, and owes you for it. */
    static boolean give(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof Mob mob) || !player.isShiftKeyDown()
                || !ChaosMistPathway.isChaosMistPathway(player, ChaosMistPathway.BROKER)) return false;
        ItemStack stack = player.getItemInHand(event.getHand());
        if (!Wants.is(mob, stack) || mob.getTarget() == player) return false;
        stack.consume(1, player);
        Wants.given(mob);
        Shade.raise(mob, Shade.PER_DEAL);
        Favours.owe(player, mob, 1);
        ChaosMistPathwayFx.favour((ServerLevel) player.level(), mob);
        player.sendOverlayMessage(Component.literal(mob.getDisplayName().getString() + " got what it wanted. It owes you a favour.").withStyle(ChatFormatting.GRAY));
        event.setCancellationResult(InteractionResult.SUCCESS);
        return true;
    }

    // =========================
    // Silver Word
    // =========================

    static AbilityWheel.Result silverWord(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = AimCreature.pick(player, sl, SILVER_RANGE, AIM_ANGLE);
        if (target == null) return ChaosMistPathway.refuse(player, "Nobody there to talk to.");
        String key = SILVER_WAITS + "_" + player.getUUID();
        if (Timers.active(target, key))
            return ChaosMistPathway.refuse(player, "It has heard you already. " + Timers.left(target, key) / 20 + " s until it listens again.");
        Timers.start(target, key, SILVER_WAIT);
        if (target instanceof Mob mob) {
            int ticks = Spells.holdLength(mob, SILVER_TICKS);
            Taunt.remove(mob);
            mob.setTarget(null);
            mob.getNavigation().stop();
            Forgotten.apply(mob, player, ticks);
            Root.apply(mob, ticks, RootRestriction.ATTACK);
        } else {
            SOFTENED.put((Player) target, new Softened(player.getUUID(), sl.getGameTime() + SILVER_PLAYER_TICKS));
            Spells.tell(target, Component.literal(player.getDisplayName().getString() + "'s words stay with you. Your next blow on them will be soft."));
        }
        ChaosMistPathwayFx.silverWord(sl, player, target);
        return AbilityWheel.Result.DONE;
    }

    static void hurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof Player attacker)) return;
        Softened softened = SOFTENED.get(attacker);
        if (softened == null || !softened.speaker.equals(event.getEntity().getUUID())) return;
        SOFTENED.remove(attacker);
        if (softened.until >= attacker.level().getGameTime()) event.setAmount(event.getAmount() * 0.5f);
    }

    // =========================
    // Call In a Favour
    // =========================

    static String callDescription(@Nullable ServerPlayer player) {
        return "Up to 3 creatures that owe you come from wherever they are in this world and fight beside you for 20 seconds. "
                + (player == null ? "" : "You are owed " + Favours.total(player) + " now. ")
                + "They owe you when you end a fight of theirs or arrange one they win, hand them what they want (sneak + right-click), or overpay a deal. After 20 minutes a favour is forgotten.";
    }

    static AbilityWheel.Result callInAFavour(ServerPlayer player, ServerLevel sl) {
        LivingEntity foe = Spells.aimEnemy(player, sl, 32);
        int came = 0;
        for (Favours.Favour favour : Favours.favours(player)) {
            if (came >= CALL_MOST) break;
            Vec3 feet = Spells.freeSpotNear(player, sl, player.position(), Vec3.directionFromRotation(0, player.getYRot() + 120 * came + 60), 2);
            if (feet == null) feet = player.position();
            if (!answer(player, sl, favour, feet, foe)) continue;
            Favours.spend(player, favour.mob());
            came++;
        }
        if (came == 0) return ChaosMistPathway.refuse(player, "Nobody owes you anything here.");
        return AbilityWheel.Result.DONE;
    }

    private static boolean answer(ServerPlayer player, ServerLevel sl, Favours.Favour favour, Vec3 feet, @Nullable LivingEntity foe) {
        Mob helper;
        if (sl.getEntity(favour.mob()) instanceof Mob mob && mob.isAlive()) {
            if (!HelpingHand.send(mob, player, foe, CALL_TICKS, CALL_CALM)) return false;
            mob.teleportTo(feet.x, feet.y, feet.z);
            helper = mob;
        } else {
            // it is far away, in land nobody has loaded: it sends one of its own kind
            Identifier id = Identifier.tryParse(favour.type());
            EntityType<?> type = id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
            if (type == null || !(type.create(sl, EntitySpawnReason.MOB_SUMMONED) instanceof Mob made)) return false;
            made.snapTo(feet.x, feet.y, feet.z, player.getYRot(), 0);
            if (!sl.addFreshEntity(made)) return false;
            if (!Marionette.summon(made, player, CALL_TICKS)) {
                made.discard();
                return false;
            }
            if (foe != null) made.setTarget(foe);
            helper = made;
        }
        ChaosMistPathwayFx.favour(sl, helper);
        return true;
    }

    static void clearState(Player player) {
        FIRST.remove(player);
        SOFTENED.remove(player);
    }
}
