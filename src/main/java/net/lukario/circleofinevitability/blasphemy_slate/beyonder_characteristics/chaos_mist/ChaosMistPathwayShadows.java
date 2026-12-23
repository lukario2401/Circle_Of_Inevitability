package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.chaos_mist;

import net.lukario.circleofinevitability.blasphemy_slate.beyonder.Beyonders;
import net.lukario.circleofinevitability.combat.AimCreature;
import net.lukario.circleofinevitability.combat.Casts;
import net.lukario.circleofinevitability.combat.Darkness;
import net.lukario.circleofinevitability.combat.HudTimer;
import net.lukario.circleofinevitability.combat.Lure;
import net.lukario.circleofinevitability.combat.PlayerMap;
import net.lukario.circleofinevitability.combat.SequenceGap;
import net.lukario.circleofinevitability.combat.SidePrompt;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.Timers;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.Contracts;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.chaos_mist.GrayLedger;
import net.lukario.circleofinevitability.menu.AbilityList;
import net.lukario.circleofinevitability.menu.AbilityWheel;
import net.lukario.circleofinevitability.status.Construct;
import net.lukario.circleofinevitability.status.EmpoweredHit;
import net.lukario.circleofinevitability.status.HiddenBody;
import net.lukario.circleofinevitability.status.Marionette;
import net.lukario.circleofinevitability.status.Shade;
import net.lukario.circleofinevitability.status.SoulPact;
import net.lukario.circleofinevitability.status.Unnoticed;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Key 2 of the Chaos Mist Pathway, Shadows (Shadow Merchant, Sequence 8): becoming a shadow, leaving a false one, hiding in
 * the dark, and contracts between souls (status/SoulPact). The Night Market is ChaosMistPathwayNightMarket.
 */
public final class ChaosMistPathwayShadows {

    static final int FORM_COST = 80;
    static final int FORM_DRAIN = 5;                            // every half second
    static final double CLIMB = 0.34;
    private static final Identifier STEP = Identifier.fromNamespaceAndPath("circle_of_inevitability", "truth_shadow_form_step");

    static final int FAKE_COST = 60;
    static final int FAKE_TICKS = 200;
    static final float FAKE_HEALTH = 30;
    static final double FAKE_RADIUS = 20;
    static final String FAKE_GROUP = "truth_fake_shadow";

    static final int HIDE_COST = 100;
    static final int HIDE_LIGHT = 7;
    static final int HIDE_TICKS = 1200;
    static final double HIDE_SPEED = 0.12;                      // blocks a tick: sneaking is slower, walking faster
    static final float AMBUSH = 1.5f;
    static final String AMBUSH_NAME = "truth_concealment";

    static final int CONTRACT_COST = 200;
    static final double CONTRACT_RANGE = 16;
    static final int CONTRACT_ANSWER = 160;                     // a player has 8 s
    static final int CONTRACT_WAIT = 600;                       // one that refused will not hear it again for 30 s
    static final int CONTRACT_MOST = 5;
    static final String CONTRACT_REFUSED = "truth_contract_refused";

    /** How many half seconds they have been a shadow, and whether it lies on a wall. */
    private record Form(int beat, boolean onWall) {}

    private static final PlayerMap<Form> FORM = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** The false shadow, and whether its owner has traded places with it. */
    private record Fake(Mob body, boolean swapped) {}

    private static final PlayerMap<Fake> FAKE = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);
    /** Hidden until when, where they were a tick ago, and how long they have stood in the light. */
    private static final class Hidden {
        final long until;
        Vec3 last;
        int inLight;

        Hidden(long until, Vec3 last) {
            this.until = until;
            this.last = last;
        }
    }

    private static final PlayerMap<Hidden> HIDDEN = PlayerMap.clearedOn(PlayerMap.Clear.LOGOUT, PlayerMap.Clear.DEATH);

    static {
        // a shadow that uses any other power is a body again
        Casts.addListener((caster, sl, cast) -> {
            if (inForm(caster) && (cast.entry() == null || !cast.entry().key().equals("shadow_form"))) leaveForm(caster, sl);
        });
        SoulPact.onBroken((sl, pact, breaker) -> ChaosMistPathwayFx.broken(sl, breaker));
        GrayLedger.addSource(ChaosMistPathwayShadows::ledgerLines);
        GrayLedger.onEndContract((player, key) -> {
            for (SoulPact.Pact pact : SoulPact.of(player)) {
                if (!key.equals("pact:" + pact.id()) || !pact.maker().equals(player.getUUID())) continue;
                SoulPact.end((ServerLevel) player.level(), pact);
                return true;
            }
            return false;
        });
    }

    private ChaosMistPathwayShadows() {}

    // =========================
    // Shadow Form
    // =========================

    static AbilityWheel.Result shadowForm(ServerPlayer player, ServerLevel sl) {
        if (inForm(player)) {
            leaveForm(player, sl);
            return AbilityWheel.Result.FREE;
        }
        FORM.put(player, new Form(0, false));
        var step = player.getAttribute(Attributes.STEP_HEIGHT);
        if (step != null) step.addOrUpdateTransientModifier(new AttributeModifier(STEP, 0.6, AttributeModifier.Operation.ADD_VALUE));
        HiddenBody.hide(player, 20);
        ChaosMistPathwayFx.shadowForm(sl, player, true);
        return AbilityWheel.Result.DONE;
    }

    static boolean inForm(Player player) {
        return FORM.has(player);
    }

    static void leaveForm(ServerPlayer player, ServerLevel sl) {
        if (FORM.remove(player) == null) return;
        var step = player.getAttribute(Attributes.STEP_HEIGHT);
        if (step != null) step.removeModifier(STEP);
        HiddenBody.show(player);
        ChaosMistPathwayFx.shadowForm(sl, player, false);
    }

    /**
     * The way they are walking if a wall is right there, else null. (Asked of the blocks: by the time a player's tick
     * ends the server has forgotten what their own game said they bumped into.)
     */
    static Vec3 wallAhead(ServerPlayer player, ServerLevel sl) {
        var keys = player.getLastClientInput();
        Vec3 way = Spells.flatLook(player).scale((keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0))
                .add(Spells.rightOf(player).scale((keys.right() ? 1 : 0) - (keys.left() ? 1 : 0)));
        if (way.lengthSqr() < 1.0E-4) return null;
        way = way.normalize();
        return sl.noBlockCollision(player, player.getBoundingBox().deflate(0.01).move(way.scale(0.2))) ? null : way;
    }

    private static void formTick(ServerPlayer player, ServerLevel sl) {
        Form form = FORM.get(player);
        if (form == null) return;
        Vec3 into = player.onClimbable() ? null : wallAhead(player, sl);
        boolean wall = into != null;
        if (wall && !player.isShiftKeyDown()) {                       // up the wall it is pressed against
            player.setDeltaMovement(into.x * 0.1, CLIMB, into.z * 0.1);
            player.hurtMarked = true;
            player.fallDistance = 0;
        }
        boolean second = player.tickCount % 10 == 0;
        if (second || wall != form.onWall) ChaosMistPathwayFx.pool(sl, player, into, form.beat);
        FORM.put(player, new Form(form.beat + (second ? 1 : 0), wall));
        if (!second) return;
        if (!Spells.paySpirituality(player, FORM_DRAIN)) {
            leaveForm(player, sl);
            return;
        }
        HiddenBody.hide(player, 20);
        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 20, 3, false, false));       // no swirls to give the shadow away
    }

    /** Physical blows and falls pass over a shadow; magic and fire do not. And a shadow lands none, by hand or by bow. */
    static boolean attacked(LivingAttackEvent event) {
        var source = event.getSource();
        if (source.getEntity() instanceof Player attacker && attacker != event.getEntity() && inForm(attacker) && !Spells.isSpellHit(event.getEntity())) return true;
        if (!(event.getEntity() instanceof Player player) || !inForm(player) || Spells.isSpellHit(player)) return false;
        return (source.getEntity() != null || source.is(DamageTypeTags.IS_FALL)) && !source.is(DamageTypeTags.IS_FIRE) && !source.is(DamageTypeTags.WITCH_RESISTANT_TO)
                && !source.is(DamageTypeTags.IS_LIGHTNING) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    // =========================
    // Fake Shadow
    // =========================

    static boolean canSwap(Player player) {
        Fake fake = FAKE.get(player);
        return fake != null && fake.body.isAlive() && !fake.swapped;
    }

    static AbilityWheel.Result fakeShadow(ServerPlayer player, ServerLevel sl) {
        if (canSwap(player)) return swap(player, sl);
        Vec3 feet = Spells.freeSpotNear(player, sl, player.position(), Spells.rightOf(player), 1);
        Mob body = Lure.of(EntityTypes.HUSK).health(FAKE_HEALTH * ChaosMistPathway.growth(player, ChaosMistPathway.SHADOW_MERCHANT)).lasts(FAKE_TICKS).radius(FAKE_RADIUS)
                .group(FAKE_GROUP, 1).walks()
                .onEnd((made, why) -> {
                    if (made.level() instanceof ServerLevel at) ChaosMistPathwayFx.shadowEnds(at, made.position());
                    HudTimer.hide(player, FAKE_GROUP);
                })
                .spawn(player, sl, feet == null ? player.position() : feet, player.getYRot());
        if (body == null) return ChaosMistPathway.refuse(player, "There is no room for a shadow here.");
        FAKE.put(player, new Fake(body, false));
        ChaosMistPathwayFx.fakeShadow(sl, body, FAKE_TICKS);
        HudTimer.show(player, FAKE_GROUP, "False shadow", FAKE_TICKS, ChaosMistPathwayFx.GRAY);
        return AbilityWheel.Result.DONE;
    }

    private static AbilityWheel.Result swap(ServerPlayer player, ServerLevel sl) {
        Mob body = FAKE.get(player).body;
        Vec3 mine = player.position(), its = body.position();
        if (body.level() != sl || !net.lukario.circleofinevitability.combat.Teleport.of(player).go(sl, its))
            return ChaosMistPathway.refuse(player, "Your shadow is out of reach.");
        body.teleportTo(mine.x, mine.y, mine.z);
        FAKE.put(player, new Fake(body, true));
        ChaosMistPathwayFx.swapped(sl, mine, its);
        return AbilityWheel.Result.FREE;
    }

    // =========================
    // Shadow Concealment
    // =========================

    static boolean isConcealed(Player player) {
        return HIDDEN.has(player);
    }

    static AbilityWheel.Result conceal(ServerPlayer player, ServerLevel sl) {
        if (isConcealed(player)) {
            reveal(player, sl, false);
            return AbilityWheel.Result.FREE;
        }
        if (dark(player) > HIDE_LIGHT) return ChaosMistPathway.refuse(player, "There is no shadow here deep enough to hide in.");
        hide(player, sl);
        return AbilityWheel.Result.DONE;
    }

    static void hide(ServerPlayer player, ServerLevel sl) {
        HIDDEN.put(player, new Hidden(sl.getGameTime() + HIDE_TICKS, player.position()));
        EmpoweredHit.arm(player, AMBUSH_NAME, HIDE_TICKS, (attacker, target, amount, level) -> amount * AMBUSH);
        HiddenBody.hide(player, 10);
        Unnoticed.hide(player, 10);
        ChaosMistPathwayFx.concealed(sl, player, true);
        HudTimer.show(player, AMBUSH_NAME, "Concealed", HIDE_TICKS, ChaosMistPathwayFx.GRAY);
    }

    /** The light where they stand, 0 to 15. */
    private static int dark(LivingEntity who) {
        return Darkness.of(who) >= 1f ? 0 : Darkness.lightAt(who.level(), BlockPos.containing(who.getEyePosition()));
    }

    /** The body shows again, unless it is a shadow on the ground for another reason. */
    private static void showBody(ServerPlayer player) {
        if (!inForm(player)) HiddenBody.show(player);
    }

    /** The first hit out of the dark lands harder. A swing is EmpoweredHit's; this is for spells and shots. */
    static void hurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || player == event.getEntity() || !isConcealed(player)
                || event.getSource().getDirectEntity() == player && !Spells.isSpellHit(event.getEntity())) return;
        event.setAmount(event.getAmount() * AMBUSH);
        reveal(player, (ServerLevel) player.level(), false);
    }

    static void reveal(ServerPlayer player, ServerLevel sl, boolean struck) {
        if (HIDDEN.remove(player) == null) return;
        if (!struck) EmpoweredHit.disarm(player, AMBUSH_NAME);
        showBody(player);
        Unnoticed.end(player);
        ChaosMistPathwayFx.concealed(sl, player, false);
        HudTimer.hide(player, AMBUSH_NAME);
    }

    private static void hiddenTick(ServerPlayer player, ServerLevel sl) {
        Hidden hidden = HIDDEN.get(player);
        if (hidden == null) return;
        double moved = hidden.last.distanceTo(player.position());
        hidden.last = player.position();
        if (!EmpoweredHit.isArmed(player, AMBUSH_NAME)) {               // the blow out of the dark has landed
            reveal(player, sl, true);
            return;
        }
        if (sl.getGameTime() >= hidden.until) {
            reveal(player, sl, false);
            return;
        }
        hidden.inLight = dark(player) > HIDE_LIGHT ? hidden.inLight + 1 : 0;
        if (hidden.inLight > 20) {
            reveal(player, sl, false);
            Spells.tell(player, Component.literal("The light finds you."));
            return;
        }
        if (moved <= HIDE_SPEED) {
            if (!HiddenBody.isHidden(player) || player.tickCount % 5 == 0) {
                HiddenBody.hide(player, 10);
                Unnoticed.hide(player, 10);
            }
            if (player.tickCount % 10 == 0 && !inForm(player)) ChaosMistPathwayFx.concealedBeat(player);
        } else {
            showBody(player);
        }
    }

    // =========================
    // Shadow Contract
    // =========================

    private static final String[] TERM_ICONS = {"no_harm", "share_damage", "regular_payment", "keep_a_secret"};
    private static final String[] TWIST_ICONS = {"plain_terms", "one_sided", "longer", "tithe"};

    static AbilityWheel.Result shadowContract(ServerPlayer player, ServerLevel sl) {
        LivingEntity target = AimCreature.pick(player, sl, CONTRACT_RANGE, 6);
        if (target == null) return ChaosMistPathway.refuse(player, "Look at the one who should sign.");
        String refusal = refusal(player, target);
        if (refusal != null) return ChaosMistPathway.refuse(player, refusal);
        String secret = SoulPact.secretOf(target);
        String chance = target instanceof ServerPlayer ? "They are asked first." : "It signs " + Math.round(chance(player, target) * 100) + " times in 100.";
        AbilityList list = AbilityList.create("truth_contract").title("Contract with " + target.getDisplayName().getString()).hint(chance);
        for (SoulPact.Term term : SoulPact.Term.values()) {
            boolean sealed = term == SoulPact.Term.SECRET;
            list.row(ChaosMistPathwayFx.SMALL + TERM_ICONS[term.ordinal()], term.label, sealed && secret != null ? secret : "1 day")
                    .description(term.words + (sealed ? secret == null ? " It has used no ability you could seal." : " It may not use " + secret + ", the last ability it used." : ""))
                    .locked(sealed && secret == null);
        }
        list.onPick((p, picks) -> {
            if (!picks.isEmpty()) pickTwist(p, target, SoulPact.Term.values()[picks.getFirst()], secret);
        }).open(player);
        return AbilityWheel.Result.FREE;
    }

    private static void pickTwist(ServerPlayer player, LivingEntity target, SoulPact.Term term, @Nullable String secret) {
        AbilityList list = AbilityList.create("truth_contract_twist").title("As it is signed...").hint("They will not be told");
        for (SoulPact.Twist twist : SoulPact.Twist.values())
            list.row(ChaosMistPathwayFx.SMALL + TWIST_ICONS[twist.ordinal()], twist.label, twist == SoulPact.Twist.NONE ? "" : "secret").description(twist.words);
        list.onPick((p, picks) -> {
            if (!picks.isEmpty()) offer(p, target, term, SoulPact.Twist.values()[picks.getFirst()], secret);
        }).open(player);
    }

    /** Why it cannot be asked, or null. */
    static @Nullable String refusal(ServerPlayer player, LivingEntity target) {
        if (Marionette.isSummoned(target) || Construct.isBuilt(target)) return "It has no soul to sign with.";
        if (Timers.active(target, CONTRACT_REFUSED + "_" + player.getUUID())) return "It will not hear of a contract for a while.";
        if (SoulPact.of(player).stream().filter(pact -> pact.maker().equals(player.getUUID())).count() >= CONTRACT_MOST)
            return "Your soul is tied to " + CONTRACT_MOST + " contracts already. End one in the Gray Ledger.";
        return null;
    }

    /** How likely a mob signs: the grayer, the likelier; those above you and bosses hardly ever. */
    static double chance(ServerPlayer player, LivingEntity target) {
        double chance = 0.25 + Shade.of(target) / 100.0 * 0.6 + SequenceGap.of(player, target) * 0.05;
        if (Contracts.isBoss(target)) chance *= 0.25;
        return Math.clamp(chance, 0.05, 0.95);
    }

    static void offer(ServerPlayer player, LivingEntity target, SoulPact.Term term, SoulPact.Twist twist, @Nullable String secret) {
        if (!(player.level() instanceof ServerLevel sl) || !target.isAlive() || target.level() != sl || target.distanceTo(player) > CONTRACT_RANGE * 2) {
            ChaosMistPathway.refuse(player, "They are gone.");
            return;
        }
        String refusal = refusal(player, target);
        if (refusal != null) {
            ChaosMistPathway.refuse(player, refusal);
            return;
        }
        if (target instanceof ServerPlayer asked && SidePrompt.isAsked(asked)) {
            ChaosMistPathway.refuse(player, "They have another offer on their mind.");
            return;
        }
        if (!Spells.paySpirituality(player, CONTRACT_COST)) return;
        ChaosMistPathwayFx.contractOffered(sl, player, target);
        if (target instanceof ServerPlayer asked) {
            List<String> lines = new ArrayList<>(List.of(player.getDisplayName().getString() + " offers you a contract tied to your soul.",
                    term.words + (term == SoulPact.Term.SECRET ? " The ability: " + secret + "." : ""), "It lasts one day. Breaking it costs 30% of your health."));
            if (readsTwists(asked) && twist != SoulPact.Twist.NONE) lines.add("You see the small print: " + twist.words);
            SidePrompt.ask(asked, "Shadow Contract", lines, null, CONTRACT_ANSWER, answer -> {
                if (answer.yes() && Spells.casterStillHere(player, sl) && Spells.casterStillHere(asked, sl)) sign(player, asked, term, twist, secret);
                else refused(player, asked);
            });
            Spells.tell(player, Component.literal(asked.getDisplayName().getString() + " is reading your contract."));
        } else if (player.getRandom().nextDouble() < chance(player, target)) {
            sign(player, target, term, twist, secret);
        } else {
            refused(player, target);
        }
    }

    private static void refused(ServerPlayer player, LivingEntity target) {
        Timers.start(target, CONTRACT_REFUSED + "_" + player.getUUID(), CONTRACT_WAIT);
        Spells.tell(player, Component.literal(target.getDisplayName().getString() + " does not sign."));
    }

    static void sign(ServerPlayer player, LivingEntity target, SoulPact.Term term, SoulPact.Twist twist, @Nullable String secret) {
        SoulPact.Pact pact = SoulPact.make(player, target, term, twist, term == SoulPact.Term.SECRET ? secret : null);
        ChaosMistPathwayFx.signed((ServerLevel) player.level(), player, target);
        for (LivingEntity party : List.of(player, target)) {
            if (!(party instanceof ServerPlayer reader)) continue;
            var copy = SoulContractItem.of(pact);
            if (!reader.getInventory().add(copy)) reader.drop(copy, false);
        }
        Spells.tell(player, Component.literal(target.getDisplayName().getString() + " signs."));
        GrayLedger.changed(player);
    }

    /** Who reads the small print without trying: the law, and those who write it themselves. */
    static boolean readsTwists(LivingEntity reader) {
        String pathway = Beyonders.pathwayOf(reader);
        return pathway.equals("Justiciar") || pathway.equals(ChaosMistPathway.PATHWAY);
    }

    private static List<GrayLedger.Line> ledgerLines(ServerPlayer player) {
        List<GrayLedger.Line> lines = new ArrayList<>();
        long now = player.level().getGameTime();
        for (SoulPact.Pact pact : SoulPact.of(player)) {
            boolean mine = pact.maker().equals(player.getUUID());
            int total = SoulPact.DAY * (mine && pact.twist() == SoulPact.Twist.LONGER ? SoulPact.LONGER_TIMES : 1);
            int left = (int) Math.min(total, pact.until() - now);
            GrayLedger.Line line = GrayLedger.Line.of(GrayLedger.Section.CONTRACTS, "pact:" + pact.id(), pact.otherName(player),
                    "Soul contract, " + pact.term().label.toLowerCase(java.util.Locale.ROOT) + (mine && pact.twist() != SoulPact.Twist.NONE
                            ? ". Secretly: " + pact.twist().label.toLowerCase(java.util.Locale.ROOT) : "") + ". Breaking it costs 30% of your health", left, total);
            lines.add(mine ? line.canEnd() : line);
        }
        return lines;
    }

    // =========================
    // Every tick
    // =========================

    static void tick(ServerPlayer player, ServerLevel sl) {
        formTick(player, sl);
        hiddenTick(player, sl);
    }

    static void clearState(Player player) {
        FORM.remove(player);
        FAKE.remove(player);
        HIDDEN.remove(player);
        var step = player.getAttribute(Attributes.STEP_HEIGHT);
        if (step != null) step.removeModifier(STEP);
        EmpoweredHit.disarm(player, AMBUSH_NAME);
        HudTimer.hide(player, AMBUSH_NAME);
        HudTimer.hide(player, FAKE_GROUP);
    }
}
