package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.BeyonderMobs;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Silence;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.listener.Priority;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Patriarch Pathway as a Beyonder mob fights it (MobKit); MobAbilities calls register() once. One signature move for each
 * Sequence, each with an answer the player can learn: it shows what it does first. Every other ability of the Pathway is filled
 * in by MobAutoKit. From Sequence 5 it also leaves a sapling of its Host Tree behind.
 */
@EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = EventBusSubscriber.Bus.FORGE)
public final class PatriarchMobs {

    private static final String P = Patriarch.PATHWAY;
    private static final Identifier GREAT = Identifier.fromNamespaceAndPath(CircleOfInevitability.MOD_ID, "patriarch_mob_tree");
    /** A player who looks this far down (degrees) is picking something up. */
    private static final float BENT = 45f;

    /** Actors in costume: what they look like, by the actor. */
    private static final Map<UUID, Mob> COSTUMES = new HashMap<>();
    /** Sequence 5 and stronger: the face on the trunk they step out of. */
    private static final Map<UUID, Tree> TREES = new HashMap<>();
    /** Sequence 2: aloft until this game time. */
    private static final Map<Mob, Long> ALOFT = new HashMap<>();

    private record Tree(ServerLevel level, BlockPos at, Direction face) {}

    private PatriarchMobs() {}

    public static void register() {
        coinsAndBread();
        actor();
        rush();
        hostTree();
        treants();
        end();
        arrow();
        envy();
        blather();
    }

    private static MobAbility ability(int key, boolean sneak, String entry, String name, int sequence, int cooldown, double range) {
        return MobKit.ability(P, key, sneak, name, sequence, cooldown, range).entry(entry);
    }

    private static void tell(LivingEntity one, String words) {
        Spells.tell(one, Component.literal(words));
    }

    // ---------- 9 and 8: throws coins and bread, then scent, and strikes while you bend down

    private static void coinsAndBread() {
        bait("toss_a_coin", "Toss a Coin", Desire.GREED, "coin", net.lukario.circleofinevitability.sounds.ModSounds.patriarch("coin"));
        bait("table_scraps", "Table Scraps", Desire.GLUTTONY, "crust", SoundEvents.ITEM_FRAME_ADD_ITEM);
        MobAbilities.register(ability(1, MobAbility.NORMAL, "pay_up", "Pay Up", 9, 40, 3.5).weight(16).sight()
                .when((mob, target, sl) -> isBent(target))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    MobSpells.strike(mob, target, MobKit.damage(9) * 3);
                    Spells.sound(sl, target.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1f, 0.8f);
                    return true;
                }));
        MobAbilities.register(ability(2, MobAbility.NORMAL, "scents", "Scents", 8, 300, 12).weight(10).sight()
                .cast((mob, target, sl) -> {
                    Vec3 spot = target.position();
                    PatriarchFx.at(sl, "scent_sleeping_gas", spot, 0f, 100);
                    Spells.sound(sl, spot, net.lukario.circleofinevitability.sounds.ModSounds.patriarch("cork"), 1f, 0.8f);
                    MobKit.zone(mob, sl, spot, 2.5, 100, 20, 0, Desire.INFATUATION.color, one -> {
                        MobKit.effect(one, MobEffects.SLOWNESS, 40, 1);
                        Craving.add(mob, one, Desire.INFATUATION, 8, 8);
                    });
                    return true;
                }));
    }

    private static boolean isBent(LivingEntity target) {
        return target.getXRot() > BENT || Craving.strongest(target) != null && Craving.strongest(target).amount >= 50;
    }

    private static void bait(String entry, String name, Desire desire, String model, net.minecraft.sounds.SoundEvent sound) {
        MobAbilities.register(ability(1, MobAbility.NORMAL, entry, name, 9, 120, 12).weight(14).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    Vec3 feet = target.position().add(target.getLookAngle().multiply(1.2, 0, 1.2));
                    PatriarchFx.at(sl, model, feet.add(0, 0.2, 0), target.getYRot(), 100);
                    Spells.sound(sl, feet, sound, 1f, 1.3f);
                    Craving.add(mob, target, desire, 30, 9);
                    return true;
                }));
    }

    // ---------- 7: comes as a villager or a cow

    private static void actor() {
        MobAbilities.register(ability(3, MobAbility.NORMAL, "take_a_role", "Take a Role", 7, 600, 0).weight(30)
                .when((mob, target, sl) -> !COSTUMES.containsKey(mob.getUUID()) && mob.distanceTo(target) > 8)
                .cast((mob, target, sl) -> dressUp(mob, sl)));
        MobAbilities.register(ability(3, MobAbility.NORMAL, "final_bow", "Final Bow", 7, 900, 16).weight(20)
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.4f))
                .cast((mob, target, sl) -> {
                    Mob left = costume(mob, sl);
                    if (left == null) return false;
                    Later.run(sl, 100, () -> left.discard());
                    MobKit.effect(mob, MobEffects.INVISIBILITY, 80, 0);
                    Vec3 away = mob.position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(10).add(mob.position());
                    mob.getNavigation().moveTo(away.x, away.y, away.z, 1.5);
                    return true;
                }));
    }

    private static Mob costume(Mob mob, ServerLevel sl) {
        EntityType<? extends Mob> type = mob.getUUID().getLeastSignificantBits() % 2 == 0 ? EntityTypes.VILLAGER : EntityTypes.COW;
        Mob look = type.create(sl, EntitySpawnReason.MOB_SUMMONED);
        if (look == null) return null;
        look.snapTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), 0);
        look.setNoAi(true);
        look.addTag(Treants.TAG);
        sl.addFreshEntity(look);
        return look;
    }

    private static boolean dressUp(Mob mob, ServerLevel sl) {
        Mob look = costume(mob, sl);
        if (look == null) return false;
        look.setInvulnerable(true);
        COSTUMES.put(mob.getUUID(), look);
        HiddenBody.hide(mob, 600);
        return true;
    }

    private static void undress(Mob mob) {
        Mob look = COSTUMES.remove(mob.getUUID());
        if (look == null) return;
        look.discard();
        HiddenBody.show(mob);
    }

    // ---------- 6: rushes for 15 seconds, then is weak for 5

    private static void rush() {
        MobAbilities.register(ability(4, MobAbility.NORMAL, "adrenaline_rush", "Adrenaline Rush", 6, 600, 0).weight(24)
                .cast((mob, target, sl) -> {
                    MobKit.effect(mob, MobEffects.SPEED, 300, 1);
                    MobKit.effect(mob, MobEffects.STRENGTH, 300, 1);
                    MobKit.effect(mob, MobEffects.RESISTANCE, 300, 0);
                    PatriarchFx.on(sl, "clapping_hands", mob, mob.getBbHeight() + 0.6, 30);
                    Spells.sound(sl, mob.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("heartbeat"), 2f, 1.6f);
                    Later.run(sl, 300, () -> {
                        if (!MobSpells.casterStillHere(mob, sl)) return;
                        MobKit.effect(mob, MobEffects.WEAKNESS, 100, 1);
                        MobKit.effect(mob, MobEffects.SLOWNESS, 100, 1);
                        Spells.sound(sl, mob.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("heartbeat"), 2f, 0.6f);
                    });
                    return true;
                }));
    }

    // ---------- 5: a tree with a face, and it steps out of the trunk

    private static void hostTree() {
        MobAbilities.register(ability(5, MobAbility.NORMAL, "host_tree", "Host Tree", 5, 400, 0).weight(40)
                .when((mob, target, sl) -> !TREES.containsKey(mob.getUUID()) && findTree(mob, sl) != null)
                .cast((mob, target, sl) -> claim(mob, sl)));
    }

    private static BlockPos findTree(Mob mob, ServerLevel sl) {
        BlockPos feet = mob.blockPosition().above();
        for (BlockPos at : BlockPos.betweenClosed(feet.offset(-8, -2, -8), feet.offset(8, 2, 8)))
            if (HostTree.isTree(sl, at)) return at.immutable();
        return null;
    }

    static boolean claim(Mob mob, ServerLevel sl) {
        BlockPos at = findTree(mob, sl);
        if (at == null) return false;
        Direction face = Direction.getApproximateNearest(mob.getX() - at.getX() - 0.5, 0, mob.getZ() - at.getZ() - 0.5);
        TREES.put(mob.getUUID(), new Tree(sl, at, face));
        showFace(TREES.get(mob.getUUID()));
        Spells.sound(sl, Vec3.atCenterOf(at), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("creak_voice"), 1f, 0.8f);
        return true;
    }

    private static void showFace(Tree tree) {
        Vec3 at = Vec3.atBottomCenterOf(tree.at).add(tree.face.getStepX() * 0.52, 0, tree.face.getStepZ() * 0.52);
        PatriarchFx.at(tree.level, "host_face", at, Spells.yawOf(new Vec3(tree.face.getStepX(), 0, tree.face.getStepZ())), 1200);
    }

    // ---------- 4: prays, and three treants get up

    private static void treants() {
        MobAbilities.register(ability(6, MobAbility.NORMAL, "call_treants", "Call Treants", 4, 1200, 24).weight(22)
                .cast((mob, target, sl) -> {
                    PrayerTree tree = PrayerTree.of("oak");
                    for (BlockPos at : BlockPos.betweenClosed(mob.blockPosition().offset(-8, -2, -8), mob.blockPosition().offset(8, 3, 8))) {
                        PrayerTree found = PrayerTree.by(sl.getBlockState(at).getBlock());
                        if (found != null) { tree = found; break; }
                    }
                    Spells.sound(sl, mob.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("creak_voice"), 2f, 0.6f);
                    int came = 0;
                    for (int i = 0; i < 3; i++) {
                        double angle = Math.PI * 2 * i / 3;
                        Mob treant = Treants.raise(mob, sl, tree, mob.position().add(Math.cos(angle) * 3, 0, Math.sin(angle) * 3), 3);
                        if (treant == null) continue;
                        treant.setTarget(target);
                        came++;
                    }
                    return came > 0;
                }));
    }

    // ---------- 3: waits until you want something badly, lifts one hand and pronounces the end

    private static void end() {
        MobAbilities.register(ability(6, MobAbility.SNEAK, "pronounce_the_end", "Pronounce the End", 3, 500, 24).weight(40).sight()
                .when((mob, target, sl) -> badly(target))
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    PatriarchFx.on(sl, "open_hands", mob, mob.getBbHeight() + 0.3, 40);
                    Spells.sound(sl, mob.position(), SoundEvents.BELL_RESONATE, 2f, 0.5f);
                    tell(target, "It lifts a hand over your wish. Give in before it has finished.");
                    Later.run(sl, 40, () -> {
                        if (!MobSpells.casterStillHere(mob, sl) || Silence.isSilenced(mob) || !target.isAlive()) return;
                        Craving.Want want = Craving.strongest(target);
                        if (want == null || want.amount < 50 && !want.isLost(sl)) return;          // they gave in
                        float share = (want.amount >= Craving.LOST || want.isLost(sl) ? 1f : 0.5f);
                        want.desire.end(mob, target, share, sl);
                        Craving.clear(target);
                    });
                    return true;
                }));
        // so there is something to pronounce
        MobAbilities.register(ability(6, MobAbility.SNEAK, "page_of_light", "Page of Light", 4, 300, 20).weight(12).sight()
                .when((mob, target, sl) -> !badly(target))
                .cast((mob, target, sl) -> {
                    PatriarchFx.on(sl, "desire_knowledge", target, target.getBbHeight() + 0.8, 40);
                    Spells.sound(sl, target.position(), SoundEvents.BOOK_PAGE_TURN, 1f, 0.7f);
                    Craving.add(mob, target, Desire.KNOWLEDGE, 40, 4);
                    return true;
                }));
    }

    private static boolean badly(LivingEntity target) {
        Craving.Want most = Craving.strongest(target);
        return most != null && most.amount >= 50;
    }

    // ---------- 2: flies, aims for 3 seconds, takes the hearts of your pets and friends first

    private static void arrow() {
        MobAbilities.register(ability(7, MobAbility.NORMAL, "true_heart", "Arrow of the True Heart", 2, 400, 40).weight(30).sight()
                .cast((mob, target, sl) -> {
                    ALOFT.put(mob, sl.getGameTime() + 120);
                    Spells.sound(sl, mob.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("bow_draw"), 3f, 0.5f);
                    tell(target, "A bowstring creaks above you. Get out of its sight.");
                    Later.run(sl, 60, () -> {
                        if (!MobSpells.casterStillHere(mob, sl) || Silence.isSilenced(mob) || !target.isAlive() || !mob.hasLineOfSight(target)) return;
                        LivingEntity struck = dearest(sl, target);
                        MobKit.line(sl, MobSpells.chestOf(mob), MobSpells.chestOf(struck), Desire.INFATUATION.color, 1.2f);
                        Spells.sound(sl, mob.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("bowstring"), 3f, 1.2f);
                        MobSpells.strike(mob, struck, MobKit.damage(2) * (struck == target ? 1f : 0.3f));
                        PatriarchCupid.strikeHeart(mob, sl, struck);
                    });
                    return true;
                }));
    }

    /** A pet of the target nearby, else the target. */
    static LivingEntity dearest(ServerLevel sl, LivingEntity target) {
        List<TamableAnimal> pets = sl.getEntitiesOfClass(TamableAnimal.class, target.getBoundingBox().inflate(16),
                pet -> pet.isAlive() && pet.getOwner() == target);
        return pets.isEmpty() ? target : pets.getFirst();
    }

    // ---------- 1: envies you

    private static void envy() {
        MobAbilities.register(ability(7, MobAbility.NORMAL, "what_you_have", "What You Have", 1, 900, 24).weight(30).sight()
                .cast((mob, target, sl) -> {
                    MobSpells.face(mob, target);
                    PatriarchLeviathan.take(mob, target, 1);
                    PatriarchFx.on(sl, "envy_shadow", target, 0, 60);
                    Spells.sound(sl, mob.position(), SoundEvents.ELDER_GUARDIAN_CURSE, 1f, 1.4f);
                    tell(target, "It wants what is best about you, and has it.");
                    return true;
                }));
    }

    // ---------- 0: the Blather below half its health, in the shape of the great tree

    private static void blather() {
        MobAbilities.register(ability(7, MobAbility.NORMAL, "the_blather", "The Blather", 0, 1600, 48).weight(60)
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.5f))
                .cast((mob, target, sl) -> {
                    AttributeInstance size = mob.getAttribute(Attributes.SCALE);
                    if (size != null) size.addOrUpdateTransientModifier(new AttributeModifier(GREAT, 2, AttributeModifier.Operation.ADD_VALUE));
                    Spells.sound(sl, mob.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("murmur"), 4f, 0.5f);
                    tell(target, "Every sound begins to speak. Sneak, and strike rarely.");
                    Map<UUID, Vec3> last = new HashMap<>();
                    Later.repeat(sl, 20, 800, tick -> {
                        if (!MobSpells.casterStillHere(mob, sl)) return false;
                        for (LivingEntity one : MobSpells.enemiesAround(mob, sl, mob.position(), 24)) {
                            Vec3 before = last.put(one.getUUID(), one.position());
                            boolean heard = !one.isShiftKeyDown() && (one.swinging || before != null && before.distanceToSqr(one.position()) > 1);
                            if (heard) Craving.add(mob, one, Desire.natureOf(one), 9, 0);
                        }
                        return true;
                    });
                    Later.run(sl, 800, () -> {
                        AttributeInstance again = mob.getAttribute(Attributes.SCALE);
                        if (again != null) again.removeModifier(GREAT);
                    });
                    return true;
                }));
    }

    // =========================
    // Listening
    // =========================

    @SubscribeEvent
    public static void onPatriarchMobTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return;
        Mob look = COSTUMES.get(mob.getUUID());
        if (look != null) {
            LivingEntity target = mob.getTarget();
            if (!mob.isAlive() || mob.hurtTime > 0 || target != null && mob.distanceTo(target) < 6 || !HiddenBody.isHidden(mob)) undress(mob);
            else {
                look.snapTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), 0);
                look.setYHeadRot(mob.getYHeadRot());
            }
        }
        Long until = ALOFT.get(mob);
        if (until != null) {
            LivingEntity target = mob.getTarget();
            if (sl.getGameTime() >= until || !mob.isAlive()) {
                ALOFT.remove(mob);
                mob.setNoGravity(false);
                mob.fallDistance = 0;
            } else {
                mob.setNoGravity(true);
                double rise = target != null && mob.getY() < target.getY() + 5 ? 0.25 : 0;
                mob.setDeltaMovement(mob.getDeltaMovement().x * 0.8, rise, mob.getDeltaMovement().z * 0.8);
                mob.fallDistance = 0;
            }
        }
    }

    /** Kill it, and it steps out of its trunk: once, and only while the tree stands. */
    @SubscribeEvent(priority = Priority.HIGH)
    public static boolean onPatriarchMobDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel sl)) return false;
        Tree tree = TREES.remove(mob.getUUID());
        if (tree != null && tree.level == sl && HostTree.isTree(sl, tree.at)) {
            Vec3 out = Vec3.atBottomCenterOf(tree.at.relative(tree.face));
            mob.teleportTo(out.x, out.y, out.z);
            mob.setHealth(mob.getMaxHealth() * 0.5f);
            Healing.apply(mob, 1);
            Spells.sound(sl, out, net.lukario.circleofinevitability.sounds.ModSounds.patriarch("creak_voice"), 2f, 0.8f);
            return true;
        }
        undress(mob);
        ALOFT.remove(mob);
        sapling(sl, mob);
        return false;
    }

    private static final Item[] SAPLINGS = {Items.OAK_SAPLING, Items.BIRCH_SAPLING, Items.SPRUCE_SAPLING, Items.JUNGLE_SAPLING,
            Items.ACACIA_SAPLING, Items.DARK_OAK_SAPLING, Items.CHERRY_SAPLING, Items.PALE_OAK_SAPLING};

    private static void sapling(ServerLevel sl, Mob mob) {
        if (!P.equals(BeyonderMobs.pathway(mob)) || BeyonderMobs.sequence(mob) < 0 || BeyonderMobs.sequence(mob) > 5) return;
        Item item = SAPLINGS[Math.floorMod(mob.getUUID().hashCode(), SAPLINGS.length)];
        sl.addFreshEntity(new ItemEntity(sl, mob.getX(), mob.getY() + 0.5, mob.getZ(), new ItemStack(item)));
    }

    @SubscribeEvent
    public static void onPatriarchMobsStop(ServerStoppingEvent event) {
        COSTUMES.values().forEach(Mob::discard);
        COSTUMES.clear();
        TREES.clear();
        ALOFT.clear();
    }
}
