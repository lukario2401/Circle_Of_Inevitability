package net.lukario.circleofinevitability.item.artifacts;

import net.lukario.circleofinevitability.combat.Darkness;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.surge.Surge;
import net.lukario.circleofinevitability.item.artifacts.demands.Demand;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.Uniqueness;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.AllThingsRestBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.AmbushBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ConcealedBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.CrawlingDarkBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.DreamHarvestBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.EternalSlumberBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.EvernightBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ForgottenWoundsBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.GraspingDarkBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.NightLandsBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.NightStrengthBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.NightTendrilsBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.NightWalkerBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.NightmarePrintsBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.OnlyADreamBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ShadowSlipBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.ShroudAnotherBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.SleepOfTheWorldBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.SurgeBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.TentacleGuardBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.Tentacles;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.TurnedFleshBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.boons.VeilBoon;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.DebtOfNightDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.DemandsDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.DreamBleedDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.EvernightSpreadsDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.FedTentaclesDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.FoundAlwaysDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.ForgottenDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.HiddenFromYouDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.HiddenFromYourselfDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.HungryNightDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.LightAversionDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.NightWontLetGoDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.ParalysisBacklash;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.SleeplessDrawback;
import net.lukario.circleofinevitability.item.artifacts.uniqueness.drawbacks.WillfulTentaclesDrawback;
import net.lukario.circleofinevitability.item.tooltip.HiddenTooltip;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import static net.lukario.circleofinevitability.item.artifacts.demands.Demand.Kind.ATTACK;
import static net.lukario.circleofinevitability.item.artifacts.demands.Demand.Kind.CROUCH;
import static net.lukario.circleofinevitability.item.artifacts.demands.Demand.Kind.JUMP;
import static net.lukario.circleofinevitability.item.artifacts.demands.Demand.Kind.STILL;
import static net.lukario.circleofinevitability.item.artifacts.demands.Demand.Kind.USE;

/**
 * The Unlit Road: the Uniqueness of the Darkness Pathway, a pair of night-black boots. It lends no abilities and
 * casts nothing: worn, it simply is the night. Every number lives here; the mechanics are the reusable boons and
 * downsides of item/artifacts/uniqueness, the task engine of item/artifacts/demands and the tooltip of item/tooltip.
 * Its look: tools/model_gen/unlit_road/boots.py. docs/SEALED_ARTIFACTS.md describes it for players.
 *
 * Two modes, switched with right-click in hand (3 s apart): SLUMBERING (it starts so) and ACTIVE (more of everything).
 * Its powers work only while worn; carried in the inventory, every downside still reaches the bearer at 40%.
 * Active, the night goes with it: every power that grows in the dark is at full strength wherever they stand.
 *
 * To add a power or a downside: write (or reuse) a UniquenessBoon / UniquenessDrawback, add it below; give it
 * minLevel ACTIVE (or a from-mode argument) to keep it for Active. A downside's tooltip line stays scrambled until it
 * calls Wielder.reveal(this). A new demand is one line in DEMANDS.
 */
public final class UnlitRoad {
    public static final String ID = "unlit_road_uniqueness";
    public static final int SLUMBERING = 0, ACTIVE = 1;
    static final int SLUMBER_RGB = 0x8C8CC8, ACTIVE_RGB = 0xB048FF;
    static final String VEIL = "unlit_road/paralysis", MICROSLEEP = "unlit_road/microsleep";

    public static final DemandsDrawback DEMANDS = new DemandsDrawback("The Night's Demands",
            new int[]{45, 30}, new int[]{90, 60},                                          // seconds between demands, by mode
            new ParalysisBacklash(3, 8, 4, 16, VEIL))                                       // 3 s frozen, 2 hearts, more in a row
            .voice("Something in the dark whispers:")
            .demand(Demand.order(JUMP, 3, 8, "Jump three times."))
            .demand(Demand.order(CROUCH, 2, 6, "Kneel. Twice."))
            .demand(Demand.order(ATTACK, 1, 10, "Strike something."))
            .demand(Demand.order(USE, 1, 8, "Use your hand."))
            .demand(Demand.order(STILL, 4, 10, "Stand perfectly still. Four seconds."))
            .demand(Demand.ban(JUMP, 20, "Do not jump."))
            .demand(Demand.ban(CROUCH, 20, "Do not kneel."))
            .demand(Demand.ban(ATTACK, 15, "Strike nothing."))
            .demand(Demand.ban(USE, 15, "Touch nothing."))
            .demand(Demand.ban(STILL, 12, "Do not stop moving."))
            .from(ACTIVE,
                    Demand.order(JUMP, 6, 8, "Jump six times. Quickly."),
                    Demand.order(ATTACK, 5, 10, "Strike five times."),
                    Demand.order(STILL, 8, 12, "Be still. Eight seconds. Not a twitch."),
                    Demand.ban(JUMP, 40, "Your feet stay on the ground."),
                    Demand.ban(STILL, 30, "Keep walking. Do not stop."));

    /**
     * Surging Dark: sprint, and you go faster and faster; past FLY you fly where you look; you turn to darkness as you
     * go. Every number of it is here. ramp: ticks of sprinting to the whole surge / to ebb back from it. limit: how far
     * a mode goes (Slumbering stops at .75: the head stays, see client/surge/PlayerDissolve for which part goes when).
     * walk: extra speed on foot before flying. flight: from which level it flies, blocks a tick there .. at the limit
     * (x20 = blocks/s). hits: from which level what you pass through is hurt, damage there .. at the limit, ticks
     * before the same one can be hurt again.
     */
    static final float FLY = .35f;
    public static final SurgeBoon SURGE = new SurgeBoon("Surging Dark",
            Surge.profile().ramp(20 * 4, 20 * 2).limit(.75f).walk(1f)                        // Slumbering
                    .flight(FLY, .55f, .75f).hits(.25f, 10, 20, 10),                         // 11 .. 15 blocks/s, 5 .. 10 hearts
            Surge.profile().ramp(20 * 4, 20 * 2).limit(1f).walk(1f)                          // Active
                    .flight(FLY, .6f, 1.15f).hits(.25f, 10, 20, 10));                        // 12 .. 23 blocks/s, 5 .. 10 hearts

    /** Fed Tentacles: every lash of the wielder's tentacles feeds on them (wired to Tentacles.onLash below). */
    static final FedTentaclesDrawback FED = new FedTentaclesDrawback(1.0f, 2f);       // food exhaustion a lash; starving: 1 heart

    public static final Uniqueness UNIQUENESS = Uniqueness.create(ID, "The Unlit Road")
            .worn(EquipmentSlot.FEET)
            .armor(20, 20, .6f)                                                              // insane on their own
            .onlyWhenWorn(.4f)                                                               // the inventory: 40% of every downside
            .suppresses(.30f)                                                                // other artifacts' downsides: -30% worn, -12% carried
            .mode("Slumbering", SLUMBER_RGB)
            .mode("Active", ACTIVE_RGB)
            .modeSwitchCooldown(20 * 3)
            .cooldown(0)
            .damageTaken(.75f)                                                               // a quarter off every hit, before the night
            .damageDealt(1.25f)
            .killHeal(.1f)
            // ---- Slumbering (and Active, stronger)
            .boon(new EvernightBoon(new double[]{8, 16}, new double[]{.35, .15}, new float[]{.4f, .75f}, ACTIVE))
            .boon(new AllThingsRestBoon(2, new double[]{6, 10}, .5f, 20 * 30))
            .boon(new EternalSlumberBoon(new int[]{5, 3}, .25f, 60, 20 * 10))
            .boon(new NightWalkerBoon(new float[]{.5f, .8f}, .4f))
            .boon(new NightStrengthBoon(new float[]{.7f, .85f}, new float[]{1f, 2f}))
            .boon(new ConcealedBoon(5, 20 * 10))
            .boon(new OnlyADreamBoon(new int[]{20 * 180, 20 * 90}, 5))
            .boon(new NightLandsBoon(4, 6, new float[]{0, 1.5f}))
            .boon(SURGE)
            // ---- concealment, darkness and tentacles
            .boon(new NightTendrilsBoon(new int[]{2, 4}, new float[]{3, 4}, new double[]{5, 7}))   // tentacles from your back
            .boon(new GraspingDarkBoon(new double[]{6, 10}, 40, new int[]{20 * 8, 20 * 12}, 2, ACTIVE, 20f))  // from the ground
            .boon(new CrawlingDarkBoon())
            .boon(new VeilBoon(2, new int[]{4, 0}, 30, 2f))                               // Active: vanish for as long as you like
            .boon(new ShroudAnotherBoon(20 * 18, 30))
            .boon(new TentacleGuardBoon(24, 20 * 10))                                     // blocks 24 damage every 10 s
            // ---- Active only
            .boon(new ShadowSlipBoon(ACTIVE, .3f))
            .boon(new NightmarePrintsBoon(ACTIVE, 10))
            .boon(new SleepOfTheWorldBoon(ACTIVE, 20 * 10))
            .boon(new DreamHarvestBoon(ACTIVE, .25f, 4))
            .boon(new ForgottenWoundsBoon(ACTIVE, 20 * 8, 20 * 5, 4))
            .boon(new AmbushBoon(ACTIVE, 2f))
            .boon(new TurnedFleshBoon(ACTIVE, 2, 16, 20 * 6, 6, 6f, 20 * 10))            // tentacles from sleeping mobs
            // ---- the price: Slumbering (and Active, harder)
            .drawback(DEMANDS)
            .drawback(new SleeplessDrawback(new int[]{150, 90}, 3, MICROSLEEP))
            .drawback(new LightAversionDrawback(new int[]{13, 10}, .3f,
                    new int[]{30, 10}, new int[]{6, 3}, new float[]{1, 2}, new float[]{6, 0}, ACTIVE))  // asleep: 3 hearts are safe
            .drawback(new EvernightSpreadsDrawback(new int[]{6, 3}, new int[]{8, 12}))
            .drawback(new ForgottenDrawback(60, new float[]{.15f, .3f}, ACTIVE))
            .drawback(new DreamBleedDrawback(new float[]{1 / 40f, 1 / 25f}, new float[]{1 / 60f, 1 / 35f}, new float[]{3, 5}))
            .drawback(new WillfulTentaclesDrawback(30, 60, 4f, 8, ACTIVE))                  // 2 hearts at whatever is nearest
            .drawback(FED)
            .drawback(new HiddenFromYouDrawback(new float[]{1 / 40f, 1 / 25f}, 16, 20 * 3))
            .drawback(new HiddenFromYourselfDrawback(100, 140, new int[]{20 * 5, 20 * 10}))
            .drawback(new FoundAlwaysDrawback(20 * 10, 24))
            // ---- Active only
            .drawback(new NightWontLetGoDrawback(ACTIVE, SLUMBERING))
            .drawback(new DebtOfNightDrawback(ACTIVE, 1, 6, 20 * 180))
            .drawback(new HungryNightDrawback(ACTIVE, .4f))
            .effects(new Uniqueness.Effects() {
                @Override
                public void levelReached(ServerLevel level, ServerPlayer player, Uniqueness.Level reached) {
                    boolean awake = reached.from() >= ACTIVE;
                    Spells.sound(level, player.position(), awake ? SoundEvents.WARDEN_EMERGE : SoundEvents.AMETHYST_BLOCK_RESONATE, .6f, awake ? .7f : .5f);
                    level.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + .3, player.getZ(), awake ? 60 : 20, .6, .2, .6, .03);
                    player.sendSystemMessage(Component.literal(awake ? "The Unlit Road opens its eyes. The night walks with you."
                            : "The Unlit Road closes its eyes, and sleeps.").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
                }
            });

    static {
        // Active and worn, the night goes with them: whatever grows in the dark is at full strength anywhere.
        Darkness.addOverride(entity -> entity instanceof ServerPlayer player && wornActive(player));
        Surge.addSource(SURGE.whenWorn(UNIQUENESS));
        UNIQUENESS.tooltip(tooltip());
        Tentacles.onLash((w, target) -> { if (w.uniqueness() == UNIQUENESS) FED.lashed(w, target); });
    }

    private UnlitRoad() {}

    /** The first sentence of a description: the tooltip's short form (the whole text is in docs/SEALED_ARTIFACTS.md). */
    static String brief(Component description) {
        String text = description.getString();
        int end = text.indexOf(". ");
        return end < 0 ? text : text.substring(0, end + 1);
    }

    /** "A, B and C" from the names before the ':' of each description. */
    private static String names(java.util.List<Component> descriptions) {
        java.util.List<String> names = descriptions.stream().map(d -> d.getString().split(":")[0]).toList();
        return names.size() < 2 ? String.join("", names)
                : String.join(", ", names.subList(0, names.size() - 1)) + " and " + names.getLast();
    }

    /** True while this player wears the boots awake. */
    public static boolean wornActive(ServerPlayer player) {
        ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);
        return feet.getItem() instanceof net.lukario.circleofinevitability.item.artifacts.uniqueness.UniquenessItem item
                && item.uniqueness() == UNIQUENESS && UNIQUENESS.mode(feet) == ACTIVE;
    }

    /** The tooltip: lore and mode always, the powers behind Shift, the price behind Alt (scrambled until met), details behind Ctrl. */
    private static HiddenTooltip tooltip() {
        return HiddenTooltip.create()
                .line(Component.translatable("tooltip.circle_of_inevitability." + ID + ".power").withStyle(ChatFormatting.GRAY))
                .line(Component.literal("Tier VI · Uniqueness · the Darkness Pathway").withStyle(ChatFormatting.GOLD))
                .line(stack -> {
                    Uniqueness.Level mode = UNIQUENESS.level(UNIQUENESS.mode(stack));
                    return Component.literal("Mode: ").withStyle(ChatFormatting.GRAY).append(mode.label())
                            .append(Component.literal(UNIQUENESS.mode(stack) == ACTIVE ? " (right-click in hand to lull it)"
                                    : " (right-click in hand to wake it)").withStyle(ChatFormatting.DARK_GRAY));
                })
                .section(HiddenTooltip.Key.SHIFT, "its powers", s -> {
                    // Only the mode it is in is spelled out; the other is named, so the tooltip fits on a screen.
                    for (UniquenessBoon boon : UNIQUENESS.boons()) {
                        boolean awakeOnly = boon.minLevel() >= ACTIVE;
                        Component line = Component.literal("+ " + brief(boon.describe()))
                                .withStyle(awakeOnly ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GOLD);
                        s.line(stack -> awakeOnly == (UNIQUENESS.mode(stack) == ACTIVE) ? line : null);
                    }
                    s.line(stack -> UNIQUENESS.mode(stack) == ACTIVE
                            ? Component.literal("And, stronger now: " + names(UNIQUENESS.boons().stream()
                                    .filter(b -> b.minLevel() < ACTIVE).map(UniquenessBoon::describe).toList()) + ".").withStyle(ChatFormatting.GOLD)
                            : Component.literal("Wake it, and also: " + names(UNIQUENESS.boons().stream()
                                    .filter(b -> b.minLevel() >= ACTIVE).map(UniquenessBoon::describe).toList()) + ".").withStyle(ChatFormatting.LIGHT_PURPLE));
                })
                .section(HiddenTooltip.Key.ALT, "its price", s -> {
                    s.line(Component.literal("Unknown lines show themselves once you have paid them.").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
                    for (UniquenessDrawback drawback : UNIQUENESS.drawbacks()) {
                        boolean awakeOnly = drawback.minLevel() >= ACTIVE;
                        Component line = Component.literal("• " + brief(drawback.describe()))
                                .withStyle(awakeOnly ? ChatFormatting.RED : ChatFormatting.DARK_RED);
                        s.secret(drawback.getClass().getSimpleName(), stack -> !awakeOnly || UNIQUENESS.mode(stack) == ACTIVE ? line : null);
                    }
                    long more = UNIQUENESS.drawbacks().stream().filter(d -> d.minLevel() >= ACTIVE).count();
                    s.line(stack -> UNIQUENESS.mode(stack) == ACTIVE ? null
                            : Component.literal("Awake, it asks " + more + " prices more, and every one above grows.").withStyle(ChatFormatting.RED));
                })
                .section(HiddenTooltip.Key.CTRL, "the details", s -> s
                        .line(Component.literal("Its powers sleep unless it is worn. In your inventory it still takes its price, at 40%.").withStyle(ChatFormatting.GRAY))
                        .line(Component.literal("What grows in the dark is weakest in full light and whole at light 3 or less. Awake, it brings its own night: always whole.").withStyle(ChatFormatting.GRAY))
                        .line(Component.literal("Always: 25% less damage taken, x1.25 damage dealt, a tenth of each kill's health back.").withStyle(ChatFormatting.GRAY))
                        .line(Component.literal("Its mode can change every 3 s. Commands: /uniqueness mode 0|1.").withStyle(ChatFormatting.DARK_GRAY))
                        .line(Component.literal("The tooltip shows each power and price in short; docs/SEALED_ARTIFACTS.md has them whole.").withStyle(ChatFormatting.DARK_GRAY)))
                .line(Component.translatable("tooltip.circle_of_inevitability." + ID + ".containment").withStyle(ChatFormatting.DARK_GRAY));
    }
}
