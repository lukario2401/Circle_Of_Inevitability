package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.fool_pathway;

import net.lukario.circleofinevitability.combat.BorrowedBlocks;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Teleport;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.Eyes;
import net.lukario.circleofinevitability.root.Root;
import net.lukario.circleofinevitability.root.RootRestriction;
import net.lukario.circleofinevitability.status.Exposed;
import net.lukario.circleofinevitability.status.NoHeal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Change the Place: for a minute everything within 48 blocks is what you say it is, and every block is back afterwards (combat/BorrowedBlocks). One more place: a value
 * in FacesFx.Place (its look, its icon), one line in the static block: what it says, what it does as it begins and what it does twice a second.
 */
final class ChangeThePlace {

    static final int TICKS = 1200, STEP = 10, SHELF_REST = 20;
    static double radius = 48;
    static final int DEEP = 10;
    static final float DESERT = 8, SHELF = 50;

    interface Does { void does(Here here, ServerLevel sl); }
    record Is(String says, Does begins, Does goesOn) {}
    static final Map<FacesFx.Place, Is> PLACES = new EnumMap<>(FacesFx.Place.class);

    static final class Here {
        final LivingEntity you;
        final ServerLevel sl;
        final FacesFx.Place place;
        final Vec3 at;
        final double radius;
        final long until;
        /** The stage: who fights you there. */
        @Nullable LivingEntity other;
        int age;
        final Map<UUID, Long> shelves = new HashMap<>();

        Here(LivingEntity you, ServerLevel sl, FacesFx.Place place, Vec3 at, double radius, int ticks) {
            this.you = you;
            this.sl = sl;
            this.place = place;
            this.at = at;
            this.radius = radius;
            this.until = sl.getGameTime() + ticks;
        }

        boolean holds(LivingEntity one) { return one.level() == sl && one.position().distanceToSqr(at) <= radius * radius; }
        List<LivingEntity> enemies() { return FoolPathway.foes(you, sl, at, radius); }
        String tag() { return "fool_place_changed_" + you.getId(); }
    }

    private static final List<Here> ALL = new ArrayList<>();

    static {
        place(FacesFx.Place.SEA, "The ground is deep water, and whoever wears iron sinks first. You and your friends breathe it.", (here, sl) -> {
            sea(here.you, sl, here.at, here.radius, (int) (here.until - sl.getGameTime()), DEEP);
        }, (here, sl) -> drowns(here.you, sl, here.at, here.radius, here.enemies(), here.age % 20 == 0));
        place(FacesFx.Place.SKY, "There is no ground. Your enemies fall until the minute is over, and only you and your friends stand.", (here, sl) -> {}, (here, sl) -> {
            for (LivingEntity one : here.enemies()) falls(here, one, sl);
        });
        place(FacesFx.Place.DESERT, "No shade, no water and no rest. 8 damage a second, and nothing heals.", (here, sl) -> {
            if (here.you instanceof ServerPlayer) BorrowedBlocks.turn(here.you, sl, here.at, here.radius, (int) (here.until - sl.getGameTime()), (pos, was) -> was.is(Blocks.WATER) ? Blocks.SAND.defaultBlockState() : null);
        }, (here, sl) -> {
            if (here.age % 20 == 0) for (LivingEntity one : here.enemies()) {
                FoolPathway.strikeFlat(here.you, one, DESERT, FoolPathway.How.STILL);
                NoHeal.apply(one, 30);
            }
        });
        place(FacesFx.Place.STAGE, "Only you and the enemy you look at can fight. All others have to watch, and every blow they see closes an eye.", (here, sl) -> {
            LivingEntity aimed = Spells.aimEnemy(here.you, sl, here.radius);
            here.other = aimed != null ? aimed : Spells.nearest(here.enemies(), here.you);
        }, (here, sl) -> {
            if (here.other != null && !here.other.isAlive()) here.other = Spells.nearest(here.enemies(), here.you);
            for (LivingEntity one : sl.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(here.at, here.at).inflate(here.radius), one -> one != here.you && one != here.other && here.holds(one) && one.isAlive()))
                Root.applyOwned(one, "fool_audience", STEP + 5, Set.of(RootRestriction.ATTACK, RootRestriction.ABILITIES));
        });
        place(FacesFx.Place.LIBRARY, "It has to be quiet. An enemy that strikes, casts or speaks gets a falling bookshelf, 50 damage.", (here, sl) -> {}, (here, sl) -> {});
        place(FacesFx.Place.CITY, "Five thousand people stand at the windows and look at your enemies. Nobody hides there, nobody strikes as hard as usual, and an eye closes every three seconds.", (here, sl) -> {}, (here, sl) -> {
            for (LivingEntity one : here.enemies()) {
                Exposed.apply(one, 30);
                Spells.keepEffect(one, MobEffects.WEAKNESS, 0, 30);
                if (here.age % 60 == 0) {
                    FacesFx.cityLooks(Eyes.all(sl), one, 60, FoolPathway.tag("city", one));
                    FiveEyes.fallsFor(here.you, one, "city");
                }
            }
        });
        Casts.addAnyCasterListener((caster, sl, cast) -> { if (caster instanceof LivingEntity one) loud(one); });
    }

    private ChangeThePlace() {}

    static void init() {}

    private static void place(FacesFx.Place place, String says, Does begins, Does goesOn) { PLACES.put(place, new Is(says, begins, goesOn)); }

    /** The ground is water, so many blocks deep, and everything is back afterwards. For any piece of sea a Fool brings along (Scenes). */
    static void sea(LivingEntity you, ServerLevel sl, Vec3 at, double radius, int ticks, int deep) {
        int ground = BlockPos.containing(at.add(0, -.1, 0)).getY();
        BorrowedBlocks.turn(you, sl, at, radius, ticks, (pos, was) -> pos.getY() <= ground && pos.getY() > ground - deep ? Blocks.WATER.defaultBlockState() : null);
    }

    /** Twice a second: enemies sink in it, iron first, and your side breathes it. */
    static void drowns(LivingEntity you, ServerLevel sl, Vec3 at, double radius, List<LivingEntity> enemies, boolean second) {
        for (LivingEntity one : enemies) if (one.isInWater()) {
            double down = iron(one) ? .35 : .12;
            one.setDeltaMovement(one.getDeltaMovement().multiply(.6, 0, .6).add(0, -down, 0));
            one.hurtMarked = true;
            one.setAirSupply(Math.max(0, one.getAirSupply() - (iron(one) ? 40 : 15)));
            if (one.getAirSupply() <= 0 && second) FoolPathway.strikeFlat(you, one, 6, FoolPathway.How.TRUE);
        }
        List<LivingEntity> friends = new ArrayList<>(Spells.alliesAround(you, sl, at, radius));
        friends.add(you);
        for (LivingEntity one : friends) {
            Spells.keepEffect(one, MobEffects.WATER_BREATHING, 0, 30);
            Spells.keepEffect(one, MobEffects.DOLPHINS_GRACE, 0, 30);
        }
    }

    static boolean iron(LivingEntity one) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack worn = one.getItemBySlot(slot);
            if (slot.isArmor() && !worn.isEmpty() && !worn.is(ItemTags.FREEZE_IMMUNE_WEARABLES)) return true;
        }
        return one.is(FiveEyes.MACHINES);
    }

    /** They fall past the ground they came from, again and again. */
    private static void falls(Here here, LivingEntity one, ServerLevel sl) {
        if (Spells.cannotBeMoved(one)) return;
        Vec3 ground = Spells.groundAt(here.you, sl, one.position());
        boolean ends = here.until - sl.getGameTime() < 40;
        if (!ends) one.fallDistance = 0;
        if (!ends && one.getY() - ground.y < 6) {
            double up = 24;
            while (up > 2 && !sl.noCollision(one, one.getBoundingBox().move(0, up, 0))) up -= 2;
            if (up > 2) Teleport.of(one).ignoringTeleportRoots().go(sl, one.position().add(0, up, 0));
        }
        one.setDeltaMovement(one.getDeltaMovement().x, Math.min(one.getDeltaMovement().y, -.5), one.getDeltaMovement().z);
        one.hurtMarked = true;
    }

    // ---------- casting ----------

    static void choose(ServerPlayer player) {
        String chosen = Kept.chosen(player, "change_the_place", "sea");
        AbilityList list = AbilityList.create("fool_places").title("What is this place?").hint("Everything within 48 blocks, for a minute");
        for (FacesFx.Place one : FacesFx.Place.values()) list.row(FoolPathway.icon("place_" + one.id), one.title, "").description(PLACES.get(one).says).marked(one.id.equals(chosen));
        list.onPick((you, picks) -> {
            if (picks.isEmpty() || picks.getFirst() < 0) return;
            Kept.choose(you, "change_the_place", FacesFx.Place.values()[picks.getFirst()].id);
            FoolPathway.fire(you, "change_the_place");
        }).open(player);
    }

    /** You stand in one of yours: it ends. */
    static boolean endsHere(ServerPlayer player) { return ALL.stream().anyMatch(here -> here.you == player && here.holds(player)); }

    static AbilityWheel.Result cast(ServerPlayer player, ServerLevel sl) {
        if (endsHere(player)) {
            for (Here here : List.copyOf(ALL)) if (here.you == player) ends(here);
            return AbilityWheel.Result.FREE;
        }
        FacesFx.Place place = FacesFx.Place.SEA;
        for (FacesFx.Place one : FacesFx.Place.values()) if (one.id.equals(Kept.chosen(player, "change_the_place", "sea"))) place = one;
        changes(player, sl, place, player.position(), radius, TICKS);
        return AbilityWheel.Result.DONE;
    }

    static Here changes(LivingEntity you, ServerLevel sl, FacesFx.Place place, Vec3 at, double radius, int ticks) {
        for (Here old : List.copyOf(ALL)) if (old.you == you) ends(old);
        Here here = new Here(you, sl, place, at, radius, ticks + FacesFx.PLACE_CHANGED);
        FacesFx.placeChanges(Eyes.all(sl), at, you.getYRot(), place, radius, ticks + FacesFx.PLACE_CHANGED, here.tag());
        ALL.add(here);
        Later.run(sl, FacesFx.PLACE_CHANGED, () -> { if (ALL.contains(here)) PLACES.get(place).begins.does(here, sl); });
        return here;
    }

    private static void ends(Here here) {
        if (!ALL.remove(here)) return;
        FacesFx.placeEnds(Eyes.all(here.sl), here.at, here.radius, here.tag());
        if (here.place == FacesFx.Place.SEA || here.place == FacesFx.Place.DESERT) BorrowedBlocks.giveBack(here.sl, here.at);
    }

    static void tick() {
        if (ALL.isEmpty()) return;
        for (Here here : List.copyOf(ALL)) {
            here.age++;
            if (here.sl.getGameTime() >= here.until || !here.you.isAlive() || here.you.isRemoved()) ends(here);
            else if (here.age > FacesFx.PLACE_CHANGED && here.age % STEP == 0) PLACES.get(here.place).goesOn.does(here, here.sl);
        }
    }

    // ---------- the library and the stage ----------

    /** Somebody makes a noise. */
    static void loud(LivingEntity one) {
        if (ALL.isEmpty() || !(one.level() instanceof ServerLevel sl)) return;
        for (Here here : List.copyOf(ALL)) if (here.place == FacesFx.Place.LIBRARY && here.age > FacesFx.PLACE_CHANGED && here.holds(one) && Spells.isEnemy(here.you, one)) {
            if (here.shelves.getOrDefault(one.getUUID(), 0L) > sl.getGameTime()) continue;
            here.shelves.put(one.getUUID(), sl.getGameTime() + SHELF_REST);
            FacesFx.shelfFalls(Eyes.all(sl), one);
            Later.run(sl, FacesFx.SHELF_LANDS, () -> { if (one.isAlive() && one.level() == sl) FoolPathway.strikeFlat(here.you, one, SHELF, FoolPathway.How.PLAIN); });
        }
    }

    /** A blow on the stage: everybody who watches closes an eye. */
    static void blow(LivingEntity attacker, LivingEntity victim) {
        if (ALL.isEmpty()) return;
        for (Here here : List.copyOf(ALL)) if (here.place == FacesFx.Place.STAGE && here.other != null && (attacker == here.you && victim == here.other || attacker == here.other && victim == here.you))
            for (LivingEntity one : here.enemies()) if (one != here.other && one.hasLineOfSight(victim)) FiveEyes.fallsFor(here.you, one, "stage");
    }

    static void forget(LivingEntity who) { for (Here here : List.copyOf(ALL)) if (here.you == who) ends(here); }

    static void stops() { ALL.clear(); }
}
