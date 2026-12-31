package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.patriarch;

import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.particles.fx.ParticleShapes;
import net.lukario.circleofinevitability.status.Flight;
import net.lukario.circleofinevitability.status.Form;
import net.lukario.circleofinevitability.status.Statue;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Key 6, Tree Supplicant and Desire Priest (Sequence 4 and 3): prayers, the Page of Light, Mythical Forms, how desires end. */
final class PatriarchPriest {

    static final int PRAYER_TICKS = 1200, MOTHER_TICKS = 400, PAGE_TICKS = 200, STRIP_TICKS = 120;
    static final String STRIPPED = "patriarch_stripped";

    /** Who is answered, by which tree and until when. */
    static final Map<UUID, LinkedHashMap<String, Long>> PRAYERS = new HashMap<>();
    /** The pages open in the air: where, and until when. */
    record Page(ServerLevel level, Vec3 at, long until) {}

    static final List<Page> PAGES = new ArrayList<>();

    private PatriarchPriest() {}

    static int answers(LivingEntity caster) {
        int sequence = Patriarch.sequenceOf(caster);
        return sequence <= 2 ? 3 : sequence <= 3 ? 2 : 1;
    }

    static boolean answered(LivingEntity one, String tree) {
        Map<String, Long> mine = PRAYERS.get(one.getUUID());
        Long until = mine == null ? null : mine.get(tree);
        return until != null && until > one.level().getGameTime();
    }

    static List<PrayerTree> prayers(LivingEntity one) {
        Map<String, Long> mine = PRAYERS.get(one.getUUID());
        if (mine == null) return List.of();
        return mine.keySet().stream().filter(id -> answered(one, id)).map(PrayerTree::of).toList();
    }

    static AbilityWheel.Result pray(ServerPlayer player, ServerLevel sl) {
        ItemStack held = player.getMainHandItem().isEmpty() ? player.getOffhandItem() : player.getMainHandItem();
        PrayerTree tree = held.isEmpty() ? null : PrayerTree.by(Block.byItem(held.getItem()));
        if (tree != null) {
            if (!player.getAbilities().instabuild) held.shrink(1);
        } else {
            BlockPos middle = player.blockPosition();
            for (BlockPos at : BlockPos.withinManhattan(middle, 8, 6, 8)) {
                boolean chorus = sl.getBlockState(at).is(net.minecraft.world.level.block.Blocks.CHORUS_PLANT);
                if (!chorus && !HostTree.isTree(sl, at)) continue;
                PrayerTree found = PrayerTree.by(sl.getBlockState(at).getBlock());
                tree = found != null ? found : PrayerTree.ALL.get(0);
                break;
            }
        }
        if (tree == null) return Patriarch.refuse(player, "There is no living tree within 8 blocks, and no sapling in your hand.");
        answer(player, sl, tree, PRAYER_TICKS);
        return AbilityWheel.Result.DONE;
    }

    static AbilityWheel.Result prayMother(ServerPlayer player, ServerLevel sl) {
        answer(player, sl, PrayerTree.of("mother"), MOTHER_TICKS);
        PatriarchHighestEvents.answerPrayer(player);
        return AbilityWheel.Result.DONE;
    }

    static void answer(ServerPlayer player, ServerLevel sl, PrayerTree tree, int ticks) {
        LinkedHashMap<String, Long> mine = PRAYERS.computeIfAbsent(player.getUUID(), id -> new LinkedHashMap<>());
        mine.values().removeIf(until -> until <= sl.getGameTime());
        mine.remove(tree.id);
        while (mine.size() >= answers(player)) mine.remove(mine.keySet().iterator().next());
        mine.put(tree.id, sl.getGameTime() + ticks);
        PatriarchFx.on(sl, "answer_" + tree.id, player, 1.25, 60);
        Spells.sound(sl, player.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1f, 0.6f);
        Spells.tell(player, Component.literal(tree.name + " answers. " + tree.description));
    }

    /** Every tick for a Patriarch of Sequence 4 or stronger. */
    static void tick(ServerPlayer player, ServerLevel sl) {
        if (!PRAYERS.containsKey(player.getUUID())) return;
        if (player.tickCount % 20 == 0) for (PrayerTree tree : prayers(player)) tree.second(player, sl);
        jungleReach(player, answered(player, "jungle"));
        if (answered(player, "mangrove") && player.isInWater() && !player.isShiftKeyDown() && !player.isUnderWater()) {
            player.setDeltaMovement(player.getDeltaMovement().multiply(1, 0, 1).add(0, 0.12, 0));
            player.hurtMarked = true;
            player.fallDistance = 0;
        }
        if (answered(player, "warped")) doubleSneak(player, sl);
    }

    private static final net.minecraft.resources.Identifier REACH = net.minecraft.resources.Identifier.fromNamespaceAndPath("circle_of_inevitability", "patriarch_jungle");

    private static void jungleReach(ServerPlayer player, boolean on) {
        var reach = player.getAttribute(Attributes.ENTITY_INTERACTION_RANGE);
        if (reach == null) return;
        if (on) reach.addOrUpdateTransientModifier(new AttributeModifier(REACH, 3, AttributeModifier.Operation.ADD_VALUE));
        else reach.removeModifier(REACH);
    }

    private static final Map<UUID, Long> SNEAKED = new HashMap<>();
    private static final Set<UUID> SNEAKING = new HashSet<>();

    private static void doubleSneak(ServerPlayer player, ServerLevel sl) {
        boolean down = player.isShiftKeyDown();
        if (down && SNEAKING.add(player.getUUID())) {
            Long before = SNEAKED.put(player.getUUID(), sl.getGameTime());
            if (before != null && sl.getGameTime() - before <= 8) {
                Vec3 to = Spells.blinkSpot(player, sl, 12);
                if (to != null) player.teleportTo(to.x, to.y, to.z);
                Spells.sound(sl, player.position(), SoundEvents.ENDERMAN_TELEPORT, 0.6f, 1.4f);
                SNEAKED.remove(player.getUUID());
            }
        } else if (!down) SNEAKING.remove(player.getUUID());
    }

    static void backAt(LivingEntity from, LivingEntity attacker, float damage) {
        if (attacker.level() instanceof ServerLevel sl) net.lukario.circleofinevitability.combat.Later.run(sl, 1, () -> {
            if (attacker.isAlive() && from.isAlive()) {
                attacker.invulnerableTime = 0;
                Spells.strike(from, attacker, damage);
            }
        });
    }

    static boolean looksAt(LivingEntity one, LivingEntity at) {
        Vec3 way = at.getEyePosition().subtract(one.getEyePosition()).normalize();
        return one.getLookAngle().dot(way) > 0.85 && one.hasLineOfSight(at);
    }

    static void stepTo(LivingEntity one, ServerLevel sl, Vec3 to) {
        Vec3 free = Spells.freeSpotNear(one, sl, to, to, 1);
        if (free != null) one.teleportTo(free.x, free.y, free.z);
    }

    static AbilityWheel.Result openCommands(ServerPlayer player, ServerLevel sl) {
        Patriarch.COMMAND_KEY.open(player);
        return AbilityWheel.Result.FREE;
    }

    static AbilityWheel.Result pageOfLight(ServerPlayer player, ServerLevel sl) {
        Vec3 spot = Spells.aimPoint(player, sl, 32);
        PAGES.add(new Page(sl, spot, sl.getGameTime() + PAGE_TICKS));
        PatriarchFx.at(sl, "page_of_light", spot, player.getYRot() + 180, PAGE_TICKS);
        for (LivingEntity one : Spells.enemiesAround(player, sl, spot, 10)) Craving.add(player, one, Desire.KNOWLEDGE, 60, Patriarch.SUPPLICANT);
        Spells.sound(sl, spot, SoundEvents.BOOK_PAGE_TURN, 2f, 0.5f);
        return AbilityWheel.Result.DONE;
    }

    static Vec3 pageNear(LivingEntity one, ServerLevel sl) {
        PAGES.removeIf(page -> page.until < sl.getGameTime());
        Page best = null;
        for (Page page : PAGES)
            if (page.level == sl && (best == null || page.at.distanceToSqr(one.position()) < best.at.distanceToSqr(one.position()))) best = page;
        return best == null || best.at.distanceToSqr(one.position()) > 32 * 32 ? null : best.at;
    }

    // ---- Mythical Forms

    private static Form form(int sequence) {
        boolean priest = sequence <= 3;
        String model = priest ? "form_priest" : "form_unfinished";
        return Form.of(priest ? "patriarch_priest_form" : "patriarch_unfinished_form")
                .lasts(priest ? 900 : 600)
                .attribute(Attributes.SCALE, 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)
                .cutsDamage(0.4f)
                .every(10, player -> wear(player, model))
                .everySecond(player -> formSecond(player, priest))
                .keepWhile(player -> net.lukario.circleofinevitability.status.LentForm.is(player) || Patriarch.isPatriarch(player, Patriarch.SUPPLICANT))
                .onEnd((player, why) -> {
                    if (player.level() instanceof ServerLevel sl) ParticleShapes.clearModels(sl, player, FORM_TAG);
                });
    }

    private static final String FORM_TAG = "patriarch_form";

    private static void wear(net.minecraft.world.entity.player.Player player, String model) {
        PatriarchModels.Entry entry = PatriarchModels.entry(model);
        if (entry == null || !(player.level() instanceof ServerLevel sl)) return;
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, 25, 0, false, false));
        ParticleShapes.modelOnTurning(sl, entry.fx().lifetime(11).tag(FORM_TAG).unseenByWearer().shownWhileHidden()
                        .key(0, net.lukario.circleofinevitability.particles.fx.ModelFx.pose().frame((player.tickCount / 10) % entry.frames())),
                player, Vec3.ZERO, 0f, 0f, 0f);
    }

    private static void formSecond(net.minecraft.world.entity.player.Player player, boolean priest) {
        if (!(player instanceof ServerPlayer caster) || !(player.level() instanceof ServerLevel sl)) return;
        for (LivingEntity one : Spells.enemiesAround(caster, sl, caster.position(), 4)) {
            Statue.hold(one, PatriarchSpirit.VINES, 30, 0f);
            PatriarchFx.on(sl, "vine_grip", one, 0.0, 30);
        }
        Map<String, Long> mine = PRAYERS.get(caster.getUUID());
        if (mine != null) mine.replaceAll((tree, until) -> until > sl.getGameTime() ? until + 20 : until);   // as long as the form does
        if (priest) for (LivingEntity one : Spells.enemiesAround(caster, sl, caster.position(), 24)) {
            Craving.Want most = Craving.strongest(one);
            Craving.add(caster, one, most != null ? most.desire : Desire.natureOf(one), 4, Patriarch.PRIEST);
        }
    }

    static AbilityWheel.Result mythicalForm(ServerPlayer player, ServerLevel sl) {
        if (Patriarch.sequenceOf(player) <= Patriarch.CUPID) return PatriarchForms.take(player, sl, Patriarch.sequenceOf(player));
        form(Patriarch.sequenceOf(player)).take(player);
        PatriarchFx.at(sl, "falling_leaves", player.position().add(0, 2, 0), 0f, 40);
        Spells.sound(sl, player.position(), net.lukario.circleofinevitability.sounds.ModSounds.patriarch("creak_voice"), 2f, 0.5f);
        return AbilityWheel.Result.DONE;
    }

    // ---- the Priest

    static AbilityWheel.Result pronounce(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 48);
        Craving.Want want = target == null ? null : Craving.strongest(target);
        if (want == null || want.amount < Craving.PULL) return Patriarch.refuse(player, "Look at somebody who has 50 Craving or more.");
        Desire desire = want.desire;
        float share = (want.amount >= Craving.LOST || want.isLost(sl) ? 1f : 0.5f) * Patriarch.growth(player, Patriarch.PRIEST);
        Craving.giveIn(target, desire);
        PatriarchFx.on(sl, "sentence", target, 1.3, 30);
        PatriarchFx.on(sl, endPicture(desire), target, 0.5, 60);
        target.invulnerableTime = 0;
        desire.end(player, target, share, sl);
        player.swing(InteractionHand.MAIN_HAND, true);
        Spells.sound(sl, target.position(), SoundEvents.BELL_RESONATE, 1f, 0.6f);
        return AbilityWheel.Result.DONE;
    }

    static String endPicture(Desire desire) {
        return desire == Desire.POSSESSION ? "end_bond" : "end_" + desire.id;
    }

    static AbilityWheel.Result stripReason(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = Spells.aimEnemy(player, sl, 32);
        if (target == null) return Patriarch.refuse(player, "Nobody is there.");
        int ticks = Spells.isBoss(target) ? 40 : target instanceof net.minecraft.world.entity.player.Player ? 50 : STRIP_TICKS;
        if (!Statue.hold(target, STRIPPED, ticks, 0f)) return Patriarch.refuse(player, "Its reason cannot be taken.");
        if (target instanceof net.minecraft.world.entity.Mob mob) mob.setTarget(null);
        PatriarchFx.on(sl, "strip_reason", target, 1.1, ticks);
        Spells.sound(sl, target.position(), SoundEvents.ELDER_GUARDIAN_CURSE, 0.5f, 1.4f);
        return AbilityWheel.Result.DONE;
    }

    static void forget(LivingEntity one) {
        PRAYERS.remove(one.getUUID());
        SNEAKED.remove(one.getUUID());
        SNEAKING.remove(one.getUUID());
        if (one instanceof ServerPlayer player) jungleReach(player, false);
    }

    static void stops() {
        PRAYERS.clear();
        PAGES.clear();
        SNEAKED.clear();
        SNEAKING.clear();
    }
}
