package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.combat.Guise;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityTextPrompt;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Give an Order: to the puppet you look at, or to all of them (Orders says what they do). At Sequence 0 one word to a creature that is not yours: see WORDS, one block each. */
final class GiveAnOrder {

    static final double REACH = 48;
    static final int OBEYS = 100, VOICE = 0xFFB9BCC4;

    interface Obeys { void does(ServerPlayer you, Mob mob, ServerLevel sl); }
    record Word(String word, String says, Obeys does) {}

    static final List<Word> WORDS = List.of(
            new Word("Stop", "It stands still and does nothing.", (you, mob, sl) -> Root.applyOwned(mob, "fool_word", OBEYS, Set.of(RootRestriction.MOVE, RootRestriction.ATTACK, RootRestriction.ABILITIES))),
            new Word("Come", "It walks to you and does nothing else.", (you, mob, sl) -> walks(mob, sl, () -> you.position())),
            new Word("Go", "It walks away from you.", (you, mob, sl) -> {
                Vec3 away = mob.position().add(mob.position().subtract(you.position()).multiply(1, 0, 1).normalize().scale(16));
                walks(mob, sl, () -> away);
            }),
            new Word("Fight", "It attacks whoever is next to it.", (you, mob, sl) -> Later.repeat(sl, 5, OBEYS, tick -> {
                LivingEntity next = Spells.nearest(sl.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(16), one -> one != mob && one != you && one.isAlive() && !one.isSpectator() && !Spells.isFriend(you, one)), mob.position());
                if (next != null) mob.setTarget(next);
                return mob.isAlive();
            }, () -> mob.setTarget(null))));

    private static final AbilityTextPrompt SAYS = AbilityTextPrompt.create("fool_puppet_says").title("What do they say?").hint("Good evening. Nice weather...").otherwise((player, level, text) -> {
        if (!(player instanceof ServerPlayer you) || text.isBlank()) return;
        Kept.of(you).putString("fool_says", text.trim());
        fires(you, "speak");
    });

    private GiveAnOrder() {}

    private static void walks(Mob mob, ServerLevel sl, java.util.function.Supplier<Vec3> to) {
        Root.applyOwned(mob, "fool_word", OBEYS, Set.of(RootRestriction.ATTACK, RootRestriction.ABILITIES));
        Later.repeat(sl, 5, OBEYS, tick -> {
            Vec3 at = to.get();
            mob.setTarget(null);
            mob.getNavigation().moveTo(at.x, at.y, at.z, 1.2);
            return mob.isAlive();
        });
    }

    private static void fires(ServerPlayer you, String order) {
        Kept.choose(you, "give_an_order", order);
        FoolPathway.fire(you, "give_an_order");
    }

    static void choose(ServerPlayer player) {
        int sequence = FoolPathway.sequenceOf(player);
        String chosen = Kept.chosen(player, "give_an_order", "fight");
        List<String> ids = new ArrayList<>();
        AbilityList list = AbilityList.create("fool_orders").title("What shall they do?").hint("The puppet you look at, or all of them");
        for (ThreadsFx.Order one : ThreadsFx.Order.values()) {
            ids.add(one.id);
            list.row(FoolPathway.icon("order_" + one.id), one.title, sequence > one.from ? "Sequence " + one.from : "").description(Orders.ORDERS.get(one).says()).locked(sequence > one.from).marked(one.id.equals(chosen));
        }
        ids.add("let_go");
        list.row(FoolPathway.icon("let_go"), "Let go", "").description("The puppet you look at is nobody's any more, and falls over dead.");
        for (Word word : WORDS) {
            ids.add("word_" + word.word);
            list.row(FoolPathway.icon("one_word"), "\"" + word.word + "\"", sequence > 0 ? "Sequence 0" : "").description("One word to a creature that is not yours, and for 5 seconds it obeys. " + word.says).locked(sequence > 0).marked(chosen.equals("word_" + word.word));
        }
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            String id = ids.get(picks.getFirst());
            if (id.equals("speak")) SAYS.open(you);
            else if (id.equals("dress_up")) TakeAFace.pick(you, "Which face do they wear?", true, (who, look) -> {
                Kept.of(who).put("fool_dresses", look.save());
                fires(who, "dress_up");
            });
            else fires(you, id);
        }).open(player);
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        String chosen = Kept.chosen(player, "give_an_order", "fight");
        Mob aimed = Puppets.aimed(player, sl, REACH);
        if (chosen.startsWith("word_")) return oneWord(player, sl, chosen.substring(5));
        if (chosen.equals("let_go")) {
            Kept.choose(player, "give_an_order", "fight");
            if (aimed == null) return FoolPathway.refuse(player, "Look at the puppet you want to let go");
            Puppets.letsGo(aimed);
            return AbilityWheel.Result.FREE;
        }
        ThreadsFx.Order order = ThreadsFx.Order.FIGHT;
        for (ThreadsFx.Order one : ThreadsFx.Order.values()) if (one.id.equals(chosen) && FoolPathway.sequenceOf(player) <= one.from) order = one;
        List<Mob> all = aimed != null ? List.of(aimed) : Puppets.of(player);
        if (all.isEmpty()) return FoolPathway.refuse(player, "You have no puppet here. Take the Threads of somebody first");
        for (Mob puppet : all) gives(player, puppet, order, aimed != null);
        return AbilityWheel.Result.DONE;
    }

    static void gives(ServerPlayer you, Mob puppet, ThreadsFx.Order order, boolean aimed) {
        ServerLevel sl = (ServerLevel) puppet.level();
        ThreadsFx.order(Eyes.all(sl), puppet);
        Vec3 at = !aimed && you.level() == sl && you.pick(REACH, 1, false) instanceof BlockHitResult hit && hit.getType() != HitResult.Type.MISS
                ? order == ThreadsFx.Order.CARRY ? Vec3.atCenterOf(hit.getBlockPos()) : hit.getLocation() : puppet.position();
        Later.run(sl, ThreadsFx.UNDERSTOOD, () -> {
            if (!puppet.isAlive() || !Puppets.isOf(puppet, you)) return;
            switch (order) {
                case SPEAK -> SpokenWords.say(puppet, Kept.of(you).getStringOr("fool_says", "Good evening."), VOICE);
                case DRESS_UP -> {
                    Guise.Look look = Guise.Look.load(Kept.of(you).getCompoundOrEmpty("fool_dresses"));
                    if (look != null) Guise.wear(puppet, look);
                }
                default -> {
                    Orders.set(you, puppet, order, at);
                    if (order == ThreadsFx.Order.GUARD) ThreadsFx.guards(Eyes.all(sl), at, Orders.GUARDS, 200, FoolPathway.tag("guards", puppet));
                }
            }
        });
    }

    private static AbilityWheel.Result oneWord(ServerPlayer you, ServerLevel sl, String word) {
        if (FoolPathway.sequenceOf(you) > 0) return FoolPathway.refuse(you, "Not yet");
        if (!(Spells.aimLiving(you, sl, REACH, false, one -> one instanceof Mob && !Puppets.isOf(one, you)) instanceof Mob mob)) return FoolPathway.refuse(you, "Look at a creature that is not yours");
        if (Spells.isBoss(mob)) return FoolPathway.refuse(you, "It hears you, and does not care");
        ThreadsFx.oneWord(Eyes.all(sl), mob);
        SpokenWords.say(you, word + ".", VOICE);
        for (Word one : WORDS) if (one.word.equals(word)) one.does.does(you, mob, sl);
        return AbilityWheel.Result.DONE;
    }
}
