package net.lukario.circleofinevitability.blasphemy_slate.beyonder_characteristics.everlasting;

import net.lukario.circleofinevitability.CircleOfInevitability;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbilities;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobAbility;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobKit;
import net.lukario.circleofinevitability.blasphemy_slate.beyonder_mobs.MobSpells;
import net.lukario.circleofinevitability.combat.Healing;
import net.lukario.circleofinevitability.combat.Later;
import net.lukario.circleofinevitability.combat.Performance;
import net.lukario.circleofinevitability.combat.Spells;
import net.lukario.circleofinevitability.combat.SpokenWords;
import net.lukario.circleofinevitability.combat.Voice;
import net.lukario.circleofinevitability.status.Resonance;
import net.lukario.circleofinevitability.status.Silence;
import net.lukario.circleofinevitability.status.Substitute;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Keys 1 to 4 of the Everlasting Pathway as a Beyonder mob casts them (MobKit). MobAbilities calls register() once.
 * Its gates are the first of an order made from its UUID (Gates), and it only has the Words and melodies of those.
 *
 * What it teaches: a voice can be stopped. Whatever it is about to do it says or shows first, and then a wall, a few steps
 * out of earshot, or one heavy blow is the answer. It fights as a voice does: it hangs back while it speaks or sings, and sings when
 * it has company.
 */
@EventBusSubscriber(modid = CircleOfInevitability.MOD_ID, bus = EventBusSubscriber.Bus.FORGE)
public final class EverlastingMobs {

    private static final String P = Everlasting.PATHWAY;

    /** Between the breath it takes and the word (ticks): time to step behind something. Longer for what hurts more. */
    static final int BREATH = 15, WARNING = 25;
    /** Words are said within this many blocks. */
    private static final double WORD_REACH = 16, THUNDER_REACH = 7;
    /** Friends of its this near make it want to speak, to sing and to look after them. */
    private static final double COMPANY = 16;

    // Midoro's Worship: it kneels, and a blow ends it
    static final int KNEELS = 60;
    static final float KNEELING_HEAL = 0.2f, KNEELING_SPIRITUALITY = 0.5f, KNEELING_BLOW = 0.001f;
    static final String KNEELING = "everlasting_mob_worship";

    static final int HEART_READ = 100, COMMENTS = 160;
    static final float COMMENT_RESONANCE = 4;
    /** It waits for this much Resonance before it reviews anyone. */
    static final float VERDICT_FROM = 30;

    static final int FLOOR_TICKS = 60, DOUBT_TICKS = 100;
    static final int ROUNDS = 2;

    /** While it speaks or sings: it steps back from whoever is nearer than this, and does not come nearer than twice as much. */
    private static final double HANGS_BACK = 7;

    private EverlastingMobs() {}

    /** MobAbilities calls this once. */
    public static void register() {
        initiation();
        commentary();
        oratory();
        songs();
        EverlastingHigherMobs.register();
    }

    // =========================
    // Warnings
    // =========================

    /** It takes a breath, everyone sees it, and the deed follows if nobody has shut its mouth or killed it by then. */
    static boolean warn(Mob mob, LivingEntity target, ServerLevel sl, int ticks, String words, String advice, Runnable deed) {
        MobSpells.face(mob, target);
        if (!words.isEmpty()) SpokenWords.say(mob, words, EverlastingOratory.SAID);
        if (!advice.isEmpty()) tell(target, advice);
        EverlastingFx.voiceRings(sl, mob, EverlastingOratory.SAID, false);
        Later.run(sl, ticks, () -> {
            if (MobSpells.casterStillHere(mob, sl) && !Silence.isSilenced(mob)) deed.run();
        });
        return true;
    }

    private static void tell(LivingEntity target, String words) {
        Spells.tell(target, Component.literal(words));
    }

    /** Can this one still be spoken to: alive, and its ears within reach of the mob's voice. */
    private static boolean hears(Mob mob, LivingEntity target, double range) {
        return target.isAlive() && target.level() == mob.level() && Voice.hears(target, mob, range);
    }

    /** Its friends that hear it (not every creature that stands by). */
    private static List<LivingEntity> company(Mob mob, ServerLevel sl) {
        return Voice.alliesHearing(mob, sl, COMPANY).stream().filter(one -> one != mob && MobSpells.isFriend(mob, one)).toList();
    }

    private static boolean isBusy(Mob mob) {
        return Performance.of(mob) != null || EverlastingSongs.isSinging(mob) || EverlastingOratory.hasTheFloor(mob);
    }

    // =========================
    // 1: Initiation
    // =========================

    private static void initiation() {
        word(Heaven.LEAD, 120, 6, (mob, target, sl) -> true);
        word(Heaven.TIN, 200, 8, (mob, target, sl) -> MobSpells.hurt(mob, 0.6f));
        word(Heaven.IRON, 160, 4, (mob, target, sl) -> mob.distanceTo(target) > 5);
        word(Heaven.MIXED, 100, 6, (mob, target, sl) -> true);
        word(Heaven.SILVER, 200, 6, (mob, target, sl) -> !Silence.isSilenced(target));
        word(Heaven.GOLD, 160, 6, (mob, target, sl) -> true);
        word(Heaven.FORMLESS, 600, 6, (mob, target, sl) -> true);
        // every one of them can shout, whatever gates it has: for whoever comes too near
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.SNEAK, Heaven.BRONZE.word(), 9, 140, THUNDER_REACH).entry("word_bronze").weight(10).sight()
                .when((mob, target, sl) -> !isBusy(mob))
                .cast((mob, target, sl) -> breathe(mob, target, sl, Heaven.BRONZE, THUNDER_REACH + 4)));
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.SNEAK, "Midoro's Worship", 9, 1200, 32).entry("midoros_worship").weight(8)
                .when((mob, target, sl) -> MobSpells.hurt(mob, 0.5f) && mob.distanceTo(target) > 8 && !isBusy(mob))
                .cast(EverlastingMobs::kneel));
    }

    private static void word(Heaven heaven, int cooldown, int weight, MobAbility.When when) {
        int sequence = heaven.sequenceOr(Everlasting.INITIATOR);
        MobAbilities.register(MobKit.ability(P, 1, MobAbility.NORMAL, heaven.word(), sequence, cooldown, WORD_REACH).entry("word_" + heaven.id).weight(weight).sight()
                .when((mob, target, sl) -> Gates.isOpen(mob, heaven) && !isBusy(mob) && when.test(mob, target, sl))
                .cast((mob, target, sl) -> breathe(mob, target, sl, heaven, WORD_REACH + 4)));
    }

    /** The colour of the gate shows at its mouth; whoever is behind a wall when the word comes does not hear it. */
    private static boolean breathe(Mob mob, LivingEntity target, ServerLevel sl, Heaven heaven, double range) {
        boolean last = heaven == Heaven.FORMLESS;
        MobSpells.face(mob, target);
        EverlastingFx.voiceRings(sl, mob, heaven.rgb, false);
        return warn(mob, target, sl, last ? WARNING * 2 : BREATH, "...", last ? "It is about to say something nobody should hear. Get out of its sight." : "", () -> {
            if (!hears(mob, target, range) || !mob.hasLineOfSight(target)) return;
            MobSpells.face(mob, target);
            EverlastingWords.word(mob, sl, heaven);
        });
    }

    /** It kneels where it is. Left alone it gets up healed and full of spirituality; one blow ends it. */
    static boolean kneel(Mob mob, LivingEntity target, ServerLevel sl) {
        return Performance.of(mob, KNEELING).finale(KNEELS).slow(1).still(2).heavyBlow(KNEELING_BLOW)
                .onFinale(() -> {
                    Healing.apply(mob, mob.getMaxHealth() * KNEELING_HEAL);
                    Spells.giveSpirituality(mob, Spells.maxSpiritualityOf(mob) * KNEELING_SPIRITUALITY);
                    EverlastingFx.ripple(sl, mob.position(), 3, EverlastingOratory.ANSWERED, 20);
                })
                .start() && kneels(mob, target, sl);
    }

    private static boolean kneels(Mob mob, LivingEntity target, ServerLevel sl) {
        SpokenWords.say(mob, "Midoro, I am at the first rung.", EverlastingOratory.ANSWERED);
        EverlastingFx.ripple(sl, mob.position(), 2, EverlastingOratory.ANSWERED, KNEELS);
        tell(target, "It kneels to climb the ladder in its mind. Do not let it: any blow brings it down.");
        return true;
    }

    // =========================
    // 2: Commentary
    // =========================

    private static void commentary() {
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Remark", 8, 120, 20).entry("remark").weight(14).sight()
                .when((mob, target, sl) -> !isBusy(mob))
                .cast((mob, target, sl) -> warn(mob, target, sl, BREATH, "", "", () -> {
                    if (hears(mob, target, 24)) EverlastingCommentary.remark(mob, target, sl);
                })));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.SNEAK, "Critique", 8, 700, 32).entry("critique").weight(12)
                .when((mob, target, sl) -> mob.getLastHurtByMob() != null && mob.tickCount - mob.getLastHurtByMobTimestamp() < 100)
                .cast((mob, target, sl) -> {
                    EverlastingCommentary.critique(mob, sl);
                    tell(target, "It has taken your last blow apart. Hit it with something else.");
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.SNEAK, "Read the Heart", 8, 500, 24).entry("read_the_heart").weight(6).sight()
                .when((mob, target, sl) -> !Substitute.isArmed(mob))
                .cast(EverlastingMobs::readTheHeart));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Praise", 8, 400, 32).entry("praise").weight(8)
                .when((mob, target, sl) -> unpraised(mob, sl) != null)
                .cast((mob, target, sl) -> {
                    LivingEntity friend = unpraised(mob, sl);
                    if (friend == null) return false;
                    EverlastingCommentary.praise(mob, friend, sl);
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.NORMAL, "Running Commentary", 8, 700, 14).entry("running_commentary").weight(6)
                .when((mob, target, sl) -> !isBusy(mob))
                .cast(EverlastingMobs::comments));
        MobAbilities.register(MobKit.ability(P, 2, MobAbility.SNEAK, "Review", 8, 500, 20).entry("review").weight(12).sight()
                .when((mob, target, sl) -> Resonance.of(mob, target) >= VERDICT_FROM)
                .cast((mob, target, sl) -> warn(mob, target, sl, WARNING, "Allow me a final word.", "It is about to review you: the longer you listened, the worse. Get behind a wall.", () -> verdict(mob, target, sl))));
    }

    /** It knows what comes next: the next blow within 5 seconds meets nothing. A light one will do to use that up. */
    private static boolean readTheHeart(Mob mob, LivingEntity target, ServerLevel sl) {
        MobSpells.face(mob, target);
        SpokenWords.say(mob, "I know what you will do next.", EverlastingOratory.SAID);
        tell(target, "It has read your next blow. Make it a light one.");
        Substitute.arm(mob, HEART_READ, 1, (saved, source, amount, level) -> {
            SpokenWords.say(mob, "As I said.", EverlastingOratory.SAID);
            EverlastingFx.ripple(sl, mob.position(), 2, EverlastingOratory.ANSWERED, 10);
        });
        return true;
    }

    private static @Nullable LivingEntity unpraised(Mob mob, ServerLevel sl) {
        for (LivingEntity friend : company(mob, sl)) if (friend instanceof Mob fighter && fighter.getTarget() != null && !friend.hasEffect(MobEffects.STRENGTH)) return friend;
        return null;
    }

    private static boolean comments(Mob mob, LivingEntity target, ServerLevel sl) {
        SpokenWords.say(mob, "And here they come, sword first, thought second.", EverlastingOratory.SAID);
        tell(target, "It comments on all you do. The longer you hear it, the more it can do to you: keep away, or make it stop.");
        Later.repeat(sl, 20, COMMENTS, tick -> {
            if (!MobSpells.casterStillHere(mob, sl) || Silence.isSilenced(mob)) return false;
            EverlastingFx.runningCommentary(sl, mob);
            Resonance.addAll(mob, Voice.enemiesHearing(mob, sl, COMPANY), COMMENT_RESONANCE);
            return true;
        });
        return true;
    }

    private static void verdict(Mob mob, LivingEntity target, ServerLevel sl) {
        if (!hears(mob, target, 24)) return;
        MobSpells.face(mob, target);
        EverlastingCommentary.review(mob, target, sl);
    }

    // =========================
    // 3: Oratory
    // =========================

    private static void oratory() {
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Let Me Finish", 7, 500, EverlastingOratory.FINISH_RANGE).entry("let_me_finish").weight(12)
                .when((mob, target, sl) -> !isBusy(mob))
                .cast((mob, target, sl) -> warn(mob, target, sl, WARNING, "One moment.", "It raises its hand. For 3 seconds it cuts off whoever strikes, shoots or casts: wait.",
                        () -> EverlastingOratory.takeTheFloor(mob, sl, FLOOR_TICKS))));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.SNEAK, "Address", 7, 900, EverlastingOratory.ADDRESS_RANGE).entry("address").weight(16)
                .when((mob, target, sl) -> !isBusy(mob) && !company(mob, sl).isEmpty())
                .cast((mob, target, sl) -> {
                    if (!EverlastingOratory.speak(mob, sl)) return false;
                    tell(target, "It speaks to its own, and every sentence makes them stronger. One heavy blow shuts it up.");
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Eyes on Me", 7, 500, EverlastingOratory.EYES_RANGE).entry("eyes_on_me").weight(6)
                .when((mob, target, sl) -> !isBusy(mob) && MobSpells.hurtFriend(mob, sl, COMPANY, 0.6f) != null)
                .cast((mob, target, sl) -> warn(mob, target, sl, BREATH, "You. Yes, you.", "", () -> {
                    if (!EverlastingOratory.callEyes(mob, sl)) return;
                    tell(target, "For 6 seconds you do 25% less to anyone but it.");
                })));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.SNEAK, "Persuade", 7, 700, EverlastingOratory.PERSUADE_RANGE).entry("persuade").weight(14).sight()
                .when((mob, target, sl) -> Resonance.atLeast(mob, target, Resonance.Stage.MOVED))
                .cast((mob, target, sl) -> warn(mob, target, sl, WARNING, "Listen...", "You begin to believe it. Get out of earshot before it asks you for something.", () -> asks(mob, target, sl))));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.NORMAL, "Mouthpiece", 7, 800, 32).entry("mouthpiece").weight(8)
                .when((mob, target, sl) -> Voice.mouthpieces(mob).isEmpty() && !company(mob, sl).isEmpty())
                .cast((mob, target, sl) -> {
                    LivingEntity friend = company(mob, sl).stream().filter(one -> Voice.speakerThrough(one) == null).findFirst().orElse(null);
                    if (friend == null || !EverlastingOratory.lend(mob, friend)) return false;
                    tell(target, "The " + friend.getDisplayName().getString() + " speaks with its voice now. Silence that one, and you hear only half as much.");
                    return true;
                }));
        MobAbilities.register(MobKit.ability(P, 3, MobAbility.SNEAK, "Sow Doubt", 7, 700, EverlastingOratory.DOUBT_RANGE).entry("sow_doubt").weight(8)
                .when((mob, target, sl) -> !isBusy(mob) && !EverlastingOratory.isDoubting(target))
                .cast((mob, target, sl) -> warn(mob, target, sl, WARNING, "May I ask you something?", "It is about to make you doubt yourself. A wall between you helps.",
                        () -> EverlastingOratory.doubt(mob, sl, DOUBT_TICKS))));
    }

    /** What it holds, while it holds something; else its will to fight. */
    private static void asks(Mob mob, LivingEntity target, ServerLevel sl) {
        if (!hears(mob, target, EverlastingOratory.PERSUADE_RANGE) || !EverlastingOratory.isMoved(mob, target)) return;
        MobSpells.face(mob, target);
        boolean armed = EverlastingOratory.whyNot(mob, target, EverlastingOratory.Plea.DROP).isEmpty();
        EverlastingOratory.beg(mob, target, sl, armed ? EverlastingOratory.Plea.DROP : EverlastingOratory.Plea.LIE_DOWN);
    }

    // =========================
    // 4: Song
    // =========================

    private static void songs() {
        for (Heaven heaven : Heaven.all()) {
            int sequence = heaven.sequenceOr(Everlasting.SINGER);
            boolean lullaby = heaven == Heaven.SILVER, unsung = heaven == Heaven.FORMLESS;
            // the Lullaby every one of them knows; the others only with their gate
            MobAbilities.register(MobKit.ability(P, 4, lullaby ? MobAbility.SNEAK : MobAbility.NORMAL, heaven.melody(), sequence, 900, EverlastingSongs.RANGE)
                    .entry("song_" + heaven.id).weight(lullaby ? 5 : 8)
                    .when((mob, target, sl) -> !isBusy(mob) && (lullaby || Gates.isOpen(mob, heaven)) && wantsToSing(mob, target, sl, heaven))
                    .cast((mob, target, sl) -> {
                        if (!EverlastingSongs.sing(mob, sl, heaven, unsung ? 1 : ROUNDS)) return false;
                        tell(target, unsung ? "Somebody is singing, and nobody can say who. Get away from here." : "It begins to sing, and it grows worse with every bar. Walk out of earshot, or hit it hard.");
                        return true;
                    }));
        }
    }

    /** With friends around, or with some room between it and its enemy. The songs for friends only when there are some. */
    private static boolean wantsToSing(Mob mob, LivingEntity target, ServerLevel sl, Heaven heaven) {
        boolean company = !company(mob, sl).isEmpty();
        if (heaven == Heaven.TIN) return company || MobSpells.hurt(mob, 0.7f);
        if (heaven == Heaven.BRONZE) return company;
        if (heaven == Heaven.MIXED) return company || Voice.enemiesHearing(mob, sl, EverlastingSongs.RANGE).size() > 1;
        return company || mob.distanceTo(target) > 4;
    }

    // =========================
    // How it moves
    // =========================

    /** While it speaks or sings it hangs back: away from whoever is close, and no nearer than it must be to be heard. */
    @SubscribeEvent
    public static void onEverlastingMobTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.tickCount % 4 != 0 || !(mob.level() instanceof ServerLevel)) return;
        if (!EverlastingSongs.isSinging(mob) && !Performance.isPlaying(mob, EverlastingOratory.SPEAKING)) return;
        LivingEntity target = MobSpells.fightTarget(mob);
        if (target == null) return;
        double distance = mob.distanceTo(target);
        if (distance >= HANGS_BACK * 2) return;
        if (distance >= HANGS_BACK) {
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(target);
            return;
        }
        Vec3 away = mob.position().subtract(target.position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 0.01) away = mob.getLookAngle().multiply(-1, 0, -1);
        Vec3 to = mob.position().add(away.normalize().scale(HANGS_BACK));
        mob.getNavigation().moveTo(to.x, to.y, to.z, 1.1);
    }
}
