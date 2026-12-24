package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.tail_devourer;

import java.util.Set;
import net.lukario.circleofinevitability.combat.Maw;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Lure;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityGuide;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.BodyKind;
import net.lukario.circleofinevitability.status.Traits;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Key 4, Chef (Sequence 6): the knife, the pan and the stove. In a fight it cuts, burns and baits; between fights it cooks. The casts
 * take any creature as the cook, so a Beyonder mob uses the same ones (TailDevourerMobs).
 *
 * The stove and its screens: Kitchen. What is cooked: Dishes, Signatures, BeyonderDishes. What it is cooked from: Cuts.
 * Rules and numbers: docs/pathways/tail_devourer/TAIL_DEVOURER.md.
 */
final class TailDevourerChef implements TailDevourerPart {

    static final int KITCHEN_COST = 1200;
    static final int CARVE_COST = 900;
    static final int FLAMBE_COST = 1100;
    static final int SERVE_COST = 500;
    static final int COCKTAIL_COST = 1000;
    static final int BAIT_COST = 1000;

    // Field Kitchen
    static final double KITCHEN_RANGE = 6;

    // Carve
    static final double CARVE_RANGE = 5;
    static final int CUTS = 5, CUT_EVERY = 6;
    static final float CUT_DAMAGE = 5;
    /** So much of the armour a cut goes round. */
    static final float JOINTS = 0.5f;
    /** How far it may have moved before the knife no longer finds it. */
    private static final double CARVE_SLACK = 2;
    /** From Sequence 5: how near a shot is split, and from how far off one is worth raising the knife for. */
    static final double SPLITS_WITHIN = 4, SHOT_SEEN = 32;
    /** Where the knife meets what is no entity, in blocks before the eyes, and what no knife cuts. */
    private static final double SPLIT_AT = 1.6;
    private static final Set<String> NO_KNIFE = Set.of("lightning", "blast", "breath");

    // Flambé
    static final double FLAMBE_RANGE = 8, FLAMBE_ANGLE = 35;
    static final float FLAMBE_DAMAGE = 12, FLAMBE_SEASONED = 2, FLAMBE_BURNS = 5;

    // Serve and Cocktail
    static final double SERVE_RANGE = 24, COCKTAIL_RANGE = 24, COCKTAIL_RADIUS = 5;
    private static final double COCKTAIL_SPEED = 1.2;
    /** An enemy's aftertaste out of a glass: three times as strong, for a tenth of the time (30 seconds). */
    static final float COCKTAIL_STRENGTH = 3;
    static final int COCKTAIL_SHARE = 10;
    private static final String GLASS = "tail_devourer_cocktail";

    // Bait
    static final double BAIT_RANGE = 16, BAIT_REACH = 16, BAIT_BITE = 2;
    static final int BAIT_TICKS = 200, BAIT_POISON = 200, BAIT_POISON_LEVEL = 1;
    private static final String PLATE = "tail_devourer_bait";

    /** Who has the knife in the air, and until when. */
    private static final Map<UUID, Long> CARVING = new HashMap<>();
    /** The plates, and whether somebody has eaten from them. */
    private static final Map<UUID, Boolean> PLATES = new HashMap<>();

    @Override
    public void setUp() {
        Signatures.all();                                       // their traits are known before a player who has eaten them comes in
        BeyonderDishes.all();
        AbilityGuide.addNotes(TailDevourer.PATHWAY, Cookbook::notes);
    }

    // =========================
    // Field Kitchen
    // =========================

    static AbilityWheel.Result fieldKitchen(ServerPlayer player, ServerLevel sl) {
        Vec3 at = Spells.aimGround(player, sl, KITCHEN_RANGE);
        if (at == null || sl.getBlockState(BlockPos.containing(at.add(0, -0.1, 0))).isAir()) return TailDevourer.refuse(player, "A stove needs firm ground.");
        Kitchen.put(player, sl, at);
        return AbilityWheel.Result.DONE;
    }

    // =========================
    // Carve
    // =========================

    static AbilityWheel.Result carve(ServerPlayer player, ServerLevel sl) {
        if (isCarving(player)) return TailDevourer.refuse(player, "One thing at a time.");
        LivingEntity target = Spells.aimEnemy(player, sl, CARVE_RANGE);
        if (target == null && !splits(player)) return TailDevourer.refuse(player, "Look at an enemy within reach of the knife.");
        if (target == null && Spells.hostileShotsAround(player, sl, player.getEyePosition(), SHOT_SEEN).isEmpty())
            return TailDevourer.refuse(player, "There is nothing to cut: no enemy within reach, and no shot in the air.");
        carve(player, target, sl);
        return AbilityWheel.Result.DONE;
    }

    /** From Sequence 5 the knife also splits what flies. */
    static boolean splits(LivingEntity caster) {
        return TailDevourer.sequenceOf(caster) <= TailDevourer.DEPRIVER;
    }

    static boolean isCarving(LivingEntity caster) {
        return CARVING.getOrDefault(caster.getUUID(), 0L) > caster.level().getGameTime();
    }

    /** Five cuts, one every 6 ticks. target: null to cut only what flies. False when it is carving already. */
    static boolean carve(LivingEntity caster, LivingEntity target, ServerLevel sl) {
        if (isCarving(caster)) return false;
        int ticks = CUTS * CUT_EVERY;
        Long until = sl.getGameTime() + ticks;
        CARVING.put(caster.getUUID(), until);
        Later.repeat(sl, 1, ticks, tick -> {
            if (!Spells.casterStillHere(caster, sl) || !isCarving(caster)) return false;
            if (splits(caster)) splitShots(caster, sl);
            if (target != null && tick % CUT_EVERY == 0 && tick / CUT_EVERY < CUTS) cut(caster, target, sl, tick / CUT_EVERY);
            return true;
        }, () -> CARVING.remove(caster.getUUID(), until));
        return true;
    }

    private static void cut(LivingEntity caster, LivingEntity target, ServerLevel sl, int cut) {
        if (!target.isAlive() || target.level() != sl || Spells.distanceToBody(target, caster.getEyePosition()) > CARVE_RANGE + CARVE_SLACK) return;
        TailDevourerFx.carve(caster, target, sl, cut);
        Cuts.underTheKnife(target, CUT_EVERY);
        Spells.strike(caster, target, roundTheArmour(target, CUT_DAMAGE * TailDevourer.growth(caster, TailDevourer.CHEF)));
    }

    /** The damage that comes to as much as if the armour counted for half. */
    static float roundTheArmour(LivingEntity target, float damage) {
        float armour = target.getArmorValue(), toughness = target.getAttribute(Attributes.ARMOR_TOUGHNESS) == null ? 0 : (float) target.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        if (armour <= 0) return damage;
        float all = CombatRules.getDamageAfterAbsorb(target, damage, target.damageSources().generic(), armour, toughness);
        float half = CombatRules.getDamageAfterAbsorb(target, damage, target.damageSources().generic(), armour * JOINTS, toughness);
        return all <= 0 ? damage : damage * half / all;
    }

    private static void splitShots(LivingEntity caster, ServerLevel sl) {
        for (Projectile shot : Spells.hostileShotsAround(caster, sl, caster.getBoundingBox().getCenter(), SPLITS_WITHIN)) split(caster, sl, shot);
    }

    private static void split(LivingEntity caster, ServerLevel sl, Projectile shot) {
        TailDevourerFx.carveShot(caster, sl, shot.position());
        Maw.takeOut(shot);
    }

    /** What the knife goes through: anything that was cast from afar, but not lightning, a blast, breath or a beam. */
    private static boolean canSplit(Maw.Taken taken) {
        return taken != null && (taken.shot() != null || !NO_KNIFE.contains(taken.element()) && !(taken.element().equals("light") && taken.cast() == null));
    }

    /** A shot too fast to be seen within reach still meets the knife. And nobody breaks a plate: whoever strikes it eats. */
    @Override
    public boolean attacked(LivingAttackEvent event) {
        LivingEntity one = event.getEntity();
        if (PLATES.containsKey(one.getUUID())) {
            if (event.getSource().getDirectEntity() instanceof Mob mob && one.level() instanceof ServerLevel sl) eatsFrom(one, mob, sl);
            return true;
        }
        if (CARVING.isEmpty() || !(one.level() instanceof ServerLevel sl) || !isCarving(one) || !splits(one)) return false;
        if (event.getSource().getDirectEntity() instanceof Projectile shot) {
            split(one, sl, shot);
            return true;
        }
        Maw.Taken taken = Maw.recognise(one, event.getSource(), event.getAmount());          // a bolt or an orb of some Pathway is no entity
        if (!canSplit(taken)) return false;
        Vec3 eyes = one.getEyePosition(), way = taken.from().subtract(eyes);
        TailDevourerFx.carveShot(one, sl, eyes.add(way.normalize().scale(Math.min(way.length(), SPLIT_AT))));
        return true;
    }

    // =========================
    // Flambé
    // =========================

    static AbilityWheel.Result flambe(ServerPlayer player, ServerLevel sl) {
        flambe((LivingEntity) player, sl);
        return AbilityWheel.Result.DONE;
    }

    /** Fire out of the pan at every enemy in front. How many it caught. */
    static int flambe(LivingEntity caster, ServerLevel sl) {
        TailDevourerFx.flambe(caster, sl);
        int caught = 0;
        for (LivingEntity target : Spells.enemiesInCone(caster, sl, caster.getEyePosition(), caster.getLookAngle(), FLAMBE_RANGE, FLAMBE_ANGLE)) {
            if (!Spells.clearLine(caster, sl, caster.getEyePosition(), target.getBoundingBox().getCenter())) continue;
            float seasoned = TailDevourerGourmet.isSeasoned(target) ? FLAMBE_SEASONED : 1;
            target.igniteForSeconds(FLAMBE_BURNS);
            Spells.strike(caster, target, FLAMBE_DAMAGE * TailDevourer.growth(caster, TailDevourer.CHEF) * seasoned);
            caught++;
        }
        return caught;
    }

    // =========================
    // Serve
    // =========================

    static AbilityWheel.Result serve(ServerPlayer player, ServerLevel sl) {
        ItemStack dish = Dishes.firstIn(player);
        if (dish.isEmpty()) return TailDevourer.refuse(player, "You carry no field dish. What lasts for good is eaten by hand.");
        LivingEntity friend = Spells.aimAlly(player, sl, SERVE_RANGE);
        if (!serve(player, friend == null ? player : friend, sl, dish)) return AbilityWheel.Result.REFUSED;
        used(player, dish);
        return AbilityWheel.Result.DONE;
    }

    /** It eats the dish on the spot. The stack is not touched. */
    static boolean serve(LivingEntity cook, LivingEntity eater, ServerLevel sl, ItemStack dish) {
        int rgb = Dishes.rgb(dish);
        if (!Dishes.eat(eater, sl, dish)) return false;
        TailDevourerFx.serve(cook, eater, sl, rgb);
        return true;
    }

    private static void used(Player player, ItemStack dish) {
        if (!player.hasInfiniteMaterials()) dish.shrink(1);
    }

    // =========================
    // Cocktail
    // =========================

    static AbilityWheel.Result cocktail(ServerPlayer player, ServerLevel sl) {
        ItemStack dish = Dishes.firstIn(player);
        if (dish.isEmpty()) return TailDevourer.refuse(player, "You carry no field dish to throw.");
        if (!cocktail(player, sl, dish, Spells.aimPoint(player, sl, COCKTAIL_RANGE))) return AbilityWheel.Result.REFUSED;
        used(player, dish);
        return AbilityWheel.Result.DONE;
    }

    /** Throws this dish as a drink. The stack is not touched. */
    static boolean cocktail(LivingEntity caster, ServerLevel sl, ItemStack stack, Vec3 to) {
        Dishes.Dish dish = Dishes.of(stack);
        if (dish == null) return false;
        int flight = Math.max(4, (int) Math.ceil(caster.getEyePosition().distanceTo(to) / COCKTAIL_SPEED));
        TailDevourerFx.cocktailFlies(caster, sl, to, flight, dish.rgb());
        Later.run(sl, flight, () -> { if (Spells.casterStillHere(caster, sl)) breaks(caster, sl, dish, to); });
        return true;
    }

    /** Friends get what is good in it, enemies the aftertaste. */
    static void breaks(LivingEntity caster, ServerLevel sl, Dishes.Dish dish, Vec3 at) {
        TailDevourerFx.cocktailBreaks(sl, at, COCKTAIL_RADIUS, dish.rgb());
        int ticks = dish.forGood() ? Dishes.FIELD_TICKS : dish.ticks();
        if (!dish.good().isEmpty()) for (LivingEntity friend : Spells.alliesAround(caster, sl, at, COCKTAIL_RADIUS)) if (Spells.isFriend(caster, friend)) Dishes.serve(friend, dish, false, ticks);
        if (dish.bad() != null) for (LivingEntity enemy : Spells.enemiesAround(caster, sl, at, COCKTAIL_RADIUS)) Traits.give(enemy, dish.bad(), GLASS, ticks / COCKTAIL_SHARE, COCKTAIL_STRENGTH);
    }

    // =========================
    // Bait
    // =========================

    static AbilityWheel.Result bait(ServerPlayer player, ServerLevel sl) {
        Vec3 at = Spells.aimGround(player, sl, BAIT_RANGE);
        return at != null && bait(player, sl, at) != null ? AbilityWheel.Result.DONE : TailDevourer.refuse(player, "There is no room for a plate.");
    }

    /** A plate nobody of the other side can resist. null when it cannot stand there. */
    static Mob bait(LivingEntity caster, ServerLevel sl, Vec3 at) {
        Mob plate = Lure.of(EntityTypes.SILVERFISH).lasts(BAIT_TICKS).radius(BAIT_REACH).leash(0).group(PLATE, 1)
                .alsoDraw(mob -> !Spells.isBoss(mob) && !Spells.isFriend(caster, mob))
                .onEnd((made, why) -> {
                    PLATES.remove(made.getUUID());
                    TailDevourerFx.baitGone(sl, at, made.getUUID());
                })
                .spawn(caster, sl, at, 0);
        if (plate == null) return null;
        PLATES.put(plate.getUUID(), false);
        TailDevourerFx.bait(sl, at, BAIT_TICKS, plate.getUUID());
        Later.repeat(sl, 5, BAIT_TICKS, tick -> {
            if (!plate.isAlive() || !PLATES.containsKey(plate.getUUID())) return false;
            for (Mob mob : Lure.drawn(plate)) {
                if (mob.distanceTo(plate) <= BAIT_BITE + mob.getBbWidth() / 2) eatsFrom(plate, mob, sl);
                else mob.getNavigation().moveTo(plate, 1.15);
            }
            return true;
        });
        return plate;
    }

    /** The first one to eat from it is poisoned; what does not mind poison withers. */
    static void eatsFrom(LivingEntity plate, Mob mob, ServerLevel sl) {
        if (PLATES.getOrDefault(plate.getUUID(), true)) return;
        PLATES.put(plate.getUUID(), true);
        mob.addEffect(new MobEffectInstance(BodyKind.of(mob) == BodyKind.LIVING ? MobEffects.POISON : MobEffects.WITHER, BAIT_POISON, BAIT_POISON_LEVEL));
        TailDevourerFx.taste(mob, sl, TailDevourerFx.COPPER);
    }

    // =========================
    // Events
    // =========================

    @Override
    public void second(ServerPlayer player, ServerLevel sl) {
        if (Dishes.isCleansed(player)) Dishes.forgetAftertastes(player);
    }

    @Override
    public void serverTick(long time) {
        if (time % 100 == 0) Cuts.second(time);
    }

    @Override
    public void died(LivingDeathEvent event) {
        Cuts.died(event);
        if (event.getSource().getEntity() instanceof LivingEntity killer && killer != event.getEntity()) BeyonderDishes.killed(killer);
    }

    @Override
    public void clearState(Player player) {
        CARVING.remove(player.getUUID());
    }

    @Override
    public void leaves(ServerPlayer player) {
        clearState(player);
        Kitchen.remove(player.getUUID());
    }

    @Override
    public void stops() {
        Kitchen.removeAll();
        CARVING.clear();
        PLATES.clear();
        Cuts.forget();
    }
}
