package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Passages;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Two Places: the place you look at and a place you have been to are one, for whoever walks through (combat/Passages). */
final class TwoPlaces {

    static final int TICKS = 2400, FOR_GOOD = 20_000_000, MARKS = 12;
    static final double REACH = 24;
    private static final String KIND = "fool_two_places", KEPT = "fool_places";

    /** A place they remember. */
    record Mark(String name, ServerLevel sl, Vec3 at) {}

    private static final Passages.Kind SEAMS = Passages.kind(KIND).lasts(TICKS).most(owner -> FoolPathway.sequenceOf(owner) == 0 ? 10 : 2)
            .onPass((door, who, exit) -> { if (who instanceof LivingEntity one) GraftFx.goesThrough(Eyes.all((ServerLevel) one.level()), one); });

    private TwoPlaces() {}

    static void init() {}

    /** Sequence 0 unties what it has tied: look at it and use this once more. */
    static boolean unties(ServerPlayer player) { return Passages.aimed(player, player, KIND, 10, 16, null) != null; }

    static void choose(ServerPlayer player) {
        List<Mark> all = marks(player);
        int chosen = chosen(player, all);
        AbilityList list = AbilityList.create("fool_places").title("Tie it to").hint("Right-click a place to forget it").row(FoolPathway.icon("two_places"), "Remember this place", "where you stand now");
        for (int i = 0; i < all.size(); i++) {
            Mark one = all.get(i);
            list.row(FoolPathway.icon("two_places"), one.name, (int) one.at.x + ", " + (int) one.at.y + ", " + (int) one.at.z + (one.sl == player.level() ? "" : ", another world")).locked(one.sl != player.level() && FoolPathway.sequenceOf(player) > 0).marked(i == chosen);
        }
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            if (picks.getFirst() == 0) remembers(you);
            else Kept.choose(you, "two_places", all.get(picks.getFirst() - 1).name);
        }).onAltPick((you, pick) -> {
            if (pick > 0) save(you, all.stream().filter(one -> one != all.get(pick - 1)).toList());
            choose(you);
        }).open(player);
    }

    static void remembers(ServerPlayer you) {
        List<Mark> all = new ArrayList<>(marks(you));
        String biome = you.level().getBiome(you.blockPosition()).unwrapKey().map(key -> key.identifier().getPath().replace('_', ' ')).orElse("somewhere"), name = biome;
        for (int n = 2; ; n++) {
            String wanted = name;
            if (all.stream().noneMatch(one -> one.name.equals(wanted))) break;
            name = biome + " " + n;
        }
        all.addFirst(new Mark(name, you.level(), you.position()));
        while (all.size() > MARKS) all.removeLast();
        save(you, all);
        Kept.choose(you, "two_places", name);
        you.sendOverlayMessage(Component.literal("You will remember this place: " + name));
    }

    private static void save(ServerPlayer you, List<Mark> all) { Kept.of(you).putString(KEPT, String.join(";", all.stream().filter(one -> !one.name.equals("home")).map(one -> one.name + "|" + one.sl.dimension() + "|" + one.at.x + "|" + one.at.y + "|" + one.at.z).toList())); }

    /** Every place they have remembered, the last one first: for whatever else leads to a place one has been to. */
    static List<Mark> marks(ServerPlayer you) {
        List<Mark> all = new ArrayList<>();
        for (String one : Kept.of(you).getStringOr(KEPT, "").split(";")) {
            String[] part = one.split("\\|");
            ServerLevel sl = part.length < 5 ? null : Teleport.levelNamed(you.level().getServer(), part[1]);
            if (sl != null) all.add(new Mark(part[0], sl, new Vec3(Double.parseDouble(part[2]), Double.parseDouble(part[3]), Double.parseDouble(part[4]))));
        }
        return all;
    }

    private static int chosen(ServerPlayer you, List<Mark> all) {
        String name = Kept.chosen(you, "two_places", "");
        for (int i = 0; i < all.size(); i++) if (all.get(i).name.equals(name)) return i;
        return all.isEmpty() ? -1 : 0;
    }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (Passages.aimed(player, player, KIND, 10, 16, null) instanceof Passages.Passage tied) {
            GraftFx.unties(Eyes.all(sl), tied.middle(), player.getYRot());
            tied.close();
            return AbilityWheel.Result.FREE;
        }
        List<Mark> all = marks(player);
        int chosen = chosen(player, all);
        if (chosen < 0) {
            choose(player);
            return FoolPathway.refuse(player, "Remember a place first");
        }
        Mark mark = all.get(chosen);
        if (mark.sl != sl && FoolPathway.sequenceOf(player) > 0) return FoolPathway.refuse(player, "That place is in another world");
        Vec3 here = Spells.aimGround(player, sl, FoolPathway.grownReach(player, 1, REACH));
        int ticks = FoolPathway.sequenceOf(player) == 0 ? FOR_GOOD : FoolPathway.grownTime(player, 1, TICKS);
        float yaw = player.getYRot() + 180;
        opens(player, sl, here, yaw, mark.sl, mark.at, ticks);
        opens(player, mark.sl, mark.at, yaw, sl, here, ticks);
        return AbilityWheel.Result.DONE;
    }

    /** Three blocks wide: three doorways side by side, and one seam over all of them. */
    private static void opens(ServerPlayer you, ServerLevel sl, Vec3 at, float yaw, ServerLevel to, Vec3 there, int ticks) {
        String tag = "fool_seam_" + BlockPos.containing(at).asLong();
        GraftFx.twoPlaces(Eyes.all(sl), at, yaw, Math.min(ticks, 1_000_000), tag);
        Later.run(sl, GraftFx.SEAM_OPEN, () -> {
            if (!you.isAlive()) return;
            Passages.Passage door = SEAMS.open(you, sl, at, yaw, ticks);
            if (door == null) return;
            door.leadsTo(to, there.add(Vec3.directionFromRotation(0, yaw).scale(1.2)));
            Vec3 along = Vec3.directionFromRotation(0, yaw + 90);
            Later.repeat(sl, 2, ticks, tick -> {                                                           // the sides of it lead in as well
                if (!Passages.of(you, KIND).contains(door)) return false;
                for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(1.6, 2, 1.6), one -> !one.isSpectator())) {
                    Vec3 off = one.position().subtract(at);
                    double side = off.dot(along), deep = off.dot(Vec3.directionFromRotation(0, yaw));
                    if (Math.abs(side) > Passages.HALF_WIDTH && Math.abs(side) < 1.5 && Math.abs(deep) < .25) one.setPos(at.add(Vec3.directionFromRotation(0, yaw).scale(deep)));
                }
                return true;
            }, () -> GraftFx.seamCloses(Eyes.all(sl), at, yaw, tag));
        });
    }
}
