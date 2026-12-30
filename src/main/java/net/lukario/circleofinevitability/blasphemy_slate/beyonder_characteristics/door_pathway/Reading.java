package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonder;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.door_pathway.ReplicationFx.Page;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Echo;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Passages;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Read a Page: your book opens as a list, you choose one, and it happens the way its owner would have done it. The key alone reads the next copy. */
final class Reading {

    static final float SHARE = 1 / 3f;

    private Reading() {}

    static void choose(ServerPlayer player) {
        List<Book.What> rows = new ArrayList<>();
        Map<String, Integer> many = new HashMap<>();
        for (Book.Leaf leaf : Book.leaves(player)) if (Book.what(leaf.what()) instanceof Book.What what && many.merge(leaf.what(), 1, Integer::sum) == 1) rows.add(what);
        if (rows.isEmpty()) {
            Spells.tell(player, Component.literal("Your book is empty. Record something first."));
            return;
        }
        rows.sort(Comparator.comparing(Book.What::colour).thenComparing(Book.What::sequence).thenComparing(Book.What::name));
        int sequence = DoorPathway.sequenceOf(player);
        List<String> now = Kept.chosenAll(player, "page");
        AbilityList list = AbilityList.create("door_book").title("The book").maxPicks(sequence <= 1 ? 2 : 1).confirmLabel("Read").hint("Right-click tears a page out.");
        for (Book.What what : rows) {
            Page page = what.colour();
            String pathway = Book.pathway(what);
            list.row(what.icon(), what.name(), page.title + " page, " + many.get(what.id()) + (many.get(what.id()) == 1 ? " copy" : " copies") + (pathway.isEmpty() ? "" : ", " + pathway + " " + what.sequence()))
                    .description((what.id().startsWith(Book.STATE) ? States.named(what.id().substring(Book.STATE.length())).text() : Math.round(Book.strength(page, sequence) * 100) + "% as strong as the original.")
                            + " Costs about " + price(player, what) + ". " + page.title + " pages: " + Book.many(player, page) + " of " + Book.most(player, page) + ".").marked(now.contains(what.id()));
        }
        ReplicationFx.bookFloats(Eyes.all(player.level()), player, 40, "door_book_" + player.getId());
        list.onPick((you, picks) -> {
            if (picks.isEmpty()) return;
            Kept.chooseAll(you, "page", picks.stream().map(i -> rows.get(i).id()).toList());
            DoorPathway.fire(you, "read_a_page");
        }).onAltPick((you, index) -> {
            if (Book.tear(you, rows.get(index).id())) ReplicationFx.pageBurns(Eyes.all(you.level()), you.getEyePosition().add(you.getLookAngle()), you.getYRot() + 180, rows.get(index).colour());
            choose(you);
        }).open(player);
    }

    static int price(Player player, Book.What what) { return Math.round(what.price() * SHARE); }

    /** What the chosen pages cost together. */
    static int price(Player player, int cost) {
        int sum = 0;
        for (String id : Kept.chosenAll(player, "page")) if (Book.what(id) instanceof Book.What what && Book.next(player, id) != null) sum += DoorPathway.price(player, "read_a_page", price(player, what), 1, 1);
        return sum == 0 ? cost : sum;
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        int sequence = DoorPathway.sequenceOf(player);
        List<Book.Leaf> leaves = new ArrayList<>();
        for (String id : Kept.chosenAll(player, "page")) if (Book.what(id) != null && Book.next(player, id) instanceof Book.Leaf leaf && leaves.size() < (sequence <= 1 ? 2 : 1)) leaves.add(leaf);
        if (leaves.isEmpty()) {
            choose(player);
            return AbilityWheel.Result.FREE;
        }
        if (sequence > 4 && (player.isSprinting() || !player.onGround() && player.getDeltaMovement().y < -.3)) return DoorPathway.refuse(player, "Stand or walk to read. Running and falling come with Sequence 4.");
        for (Book.Leaf leaf : leaves) {
            Book.What what = Book.what(leaf.what());
            boolean burns = sequence > 0 && leaf.read() + 1 >= (sequence <= 2 ? 3 : 1);
            ReplicationFx.readPage(Eyes.all(sl), player, what.colour(), burns);
            int price = DoorPathway.price(player, "read_a_page", price(player, what), 1, 1);
            Later.run(sl, sequence <= 4 ? ReplicationFx.PAGE_READ / 2 : ReplicationFx.PAGE_READ, () -> {
                if (!Spells.casterStillHere(player, sl) || !Book.leaves(player).contains(leaf)) return;
                if (happens(player, what, leaf.as())) {
                    Book.read(player, leaf);
                    Book.wasRead(player, what.id());
                    LivingEntity target = Eye.of(player).enemy(player, 32);
                    if (target != null) DoorLocks.open(player, target, Authority.REPLICATION);
                } else {
                    Spells.giveSpirituality(player, Spells.costFor(player, price));         // it comes to nothing: the page stays
                    player.sendOverlayMessage(Component.literal(what.name() + " finds nothing to do here. The page stays."));
                }
            });
        }
        return AbilityWheel.Result.DONE;
    }

    private static boolean happens(ServerPlayer player, Book.What what, int as) {
        float strength = Book.strength(what.colour(), DoorPathway.sequenceOf(player));
        if (what.id().startsWith(Book.STATE)) return States.reads(player, what.id().substring(Book.STATE.length()));
        // from Sequence 3 on it comes out of the standing Door you look at
        Passages.Passage door = DoorPathway.isDoor(player, 3) ? Passages.aimed(player, player, StandingDoors.KIND, 10, 64, null) : null;
        if (door == null) return does(player, what, as, strength);
        LivingEntity target = Spells.nearest(Spells.enemiesAround(player, door.level, door.at, 32), door.at);
        Vec3 out = door.at.add(door.front().scale(.8)), look = target == null ? door.front() : target.getBoundingBox().getCenter().subtract(out.add(0, player.getEyeHeight(), 0)).normalize();
        Passages.swing(door);
        return Echo.standing(player, out, look, () -> does(player, what, as, strength));
    }

    /** A power out of the book or out of memory, as somebody of Sequence 'as' would use it. */
    static boolean does(ServerPlayer player, Book.What what, int as, float strength) {
        if (what.cast() == null) return Deeds.reads(player, player.level(), what.id(), strength);
        return Beyonder.castAs(player, Math.min(as, what.sequence()), () -> Echo.weaker(player, strength, () -> Casts.recast(player, what.cast())));
    }
}
