package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Power;
import dev.worldkeepers.combat.Quirks;
import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.combat.Shot;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ui.Feats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.worldkeepers.worlds.NightShift.*;

/** The five relics and the small gear of the Night Shift. Below: notes, stands, the puzzle and the Blank Page. */
final class NightShiftRelics {
    private static final int WARM = 0xFFD98A, INK = 0x2A2438;
    private static final Map<UUID, Map<UUID, Integer>> HOURS = new HashMap<>();
    private static final Map<UUID, Deque<Vec3[]>> LINES = new HashMap<>();
    private static final Map<String, Long> READY = new HashMap<>();

    private NightShiftRelics() {}

    /** Where the last key is, flying or not. Forgotten when changing worlds. */
    private static Vec3[] door(ServerPlayer p) {
        return Blows.keep(p, "night_door", () -> new Vec3[1]);
    }

    private static boolean ready(ServerPlayer p, String what, int ticks) {
        long now = p.serverLevel().getGameTime();
        Long at = READY.get(p.getUUID() + what);
        if (at != null && at > now && at - now <= ticks) return false;
        READY.put(p.getUUID() + what, now + ticks);
        return true;
    }

    static void init() {
        Relic.add(NS + "last_torch", new Power() {
            @Override
            public void held(ServerPlayer p, ItemStack s) {
                if (p.tickCount % 10 != 0) return;
                for (LivingEntity e : Blows.cone(p, 12, 35)) {
                    Blows.spell(p, e, Blows.power(s) * .2f);
                    if (e instanceof WkMob m && !m.def().boss()) m.setTarget(null);
                    Blows.puff(p, e.getEyePosition(), ParticleTypes.SMALL_FLAME, 4, .3, .02);
                }
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 eye = p.getEyePosition();
                Vis.beam(p.serverLevel(), eye, eye.add(p.getLookAngle().scale(18)), 2.4f, WARM, 14);
                sound(p.serverLevel(), eye, "sfx.beam", .8f);
                for (LivingEntity e : Blows.cone(p, 18, 50)) {
                    Blows.spell(p, e, Blows.power(s) * 4);
                    Blows.stun(e, 60);
                    Blows.say(p, e.getEyePosition(), "WHO GOES THERE", WARM, .9f);
                }
                return true;
            }
        });
        Relic.add(NS + "time_puncher", new Power() {
            @Override
            public void landed(ServerPlayer p, ItemStack s, LivingEntity t, float damage, boolean heavy) {
                int n = HOURS.computeIfAbsent(p.getUUID(), u -> new HashMap<>()).merge(t.getUUID(), heavy ? 2 : 1, Integer::sum);
                Blows.say(p, t.getEyePosition().add(0, .5, 0), Math.min(12, n) + " O'CLOCK", WARM, .8f);
                if (n < 12) return;
                HOURS.get(p.getUUID()).remove(t.getUUID());
                sound(p.serverLevel(), t.position(), "sfx.clock_strike", 1);
                Blows.repeat(p, 12, 2, (q, i) -> strike(q, t, Blows.power(s) * .5f));
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Map<UUID, Integer> all = HOURS.getOrDefault(p.getUUID(), Map.of());
                Vis.ring(p.serverLevel(), p.position().add(0, .2, 0), 16, WARM, 16);
                sound(p.serverLevel(), p.position(), "sfx.bell", .7f);
                for (LivingEntity e : Blows.around(p, p.position(), 16)) {
                    int n = Math.min(12, all.getOrDefault(e.getUUID(), 0));
                    strike(p, e, Blows.power(s) * (2 + n * .6f));
                    Blows.stun(e, 20);
                }
                HOURS.remove(p.getUUID());
                return true;
            }
        });
        Relic.add(NS + "night_mop", new Power() {
            @Override
            public void held(ServerPlayer p, ItemStack s) {
                if (!p.isSprinting() || !p.onGround() || p.tickCount % 6 != 0) return;
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 12, 1, false, false));
                Blows.puff(p, p.position(), ParticleTypes.SPLASH, 8, .4, .02);
                for (LivingEntity e : Blows.around(p, p.position(), 2.6)) slip(p, e);
            }

            @Override
            public void landed(ServerPlayer p, ItemStack s, LivingEntity t, float damage, boolean heavy) {
                Vis.disc(p.serverLevel(), t.position().add(0, .1, 0), 2.5f, 0x6FB7D8, 40);
                for (LivingEntity e : Blows.around(p, t.position(), 2.5)) slip(p, e);
            }

            private void slip(ServerPlayer p, LivingEntity e) {
                if (!ready(p, "slip" + e.getUUID(), 100)) return;
                Blows.stun(e, 24);
                Blows.say(p, e.getEyePosition(), "WHOOPS", 0x6FB7D8, .9f);
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Set<UUID> had = new HashSet<>();
                Vec3 d = p.getLookAngle().multiply(1, 0, 1).normalize();
                Blows.repeat(p, 16, 1, (q, i) -> {
                    Blows.fling(q, d.scale(1.05).add(0, i == 0 ? .25 : -.05, 0), true);
                    Blows.puff(q, q.position(), ParticleTypes.SPLASH, 14, .6, .05);
                    for (LivingEntity e : Blows.around(q, q.position().add(d), 2.6)) if (had.add(e.getUUID())) {
                        strike(q, e, Blows.power(s) * 4.5f);
                        Blows.push(e, d.scale(1.4).add(0, .5, 0));
                    }
                });
                return true;
            }
        });
        Relic.add(NS + "ring_of_doors", new Power() {
            @Override
            public void shot(ServerPlayer p, ItemStack s, Shot shot, boolean full) {
                var old = shot.onEnd;
                var tick = shot.onTick;
                Vec3[] door = door(p);
                door[0] = p.position();
                shot.onTick = sh -> {
                    tick.accept(sh);
                    door[0] = sh.position();
                };
                shot.onEnd = (sh, at) -> {
                    old.accept(sh, at);
                    door[0] = at;
                    Vis.wall(p.serverLevel(), at, p.getYRot(), 1.4f, 2.6f, WARM, 160);
                    sound(p.serverLevel(), at, "sfx.creak", 1.3f);
                };
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 at = door(p)[0];
                door(p)[0] = null;
                if (at == null || at.distanceTo(p.position()) > 48) {
                    p.displayClientMessage(Component.literal("Throw a key first. It needs a door."), true);
                    return false;
                }
                for (double y = 0; y <= 2; y += .5) {
                    Vec3 v = at.add(0, y, 0);
                    if (!p.serverLevel().noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(v))) continue;
                    p.teleportTo(v.x, v.y, v.z);
                    p.resetFallDistance();
                    sound(p.serverLevel(), v, "sfx.gate_pass", 1.2f);
                    Vis.ring(p.serverLevel(), v.add(0, .2, 0), 5, WARM, 12);
                    for (LivingEntity e : Blows.around(p, v, 5)) {
                        strike(p, e, Blows.power(s) * 5);
                        Blows.push(e, e.position().subtract(v).normalize().scale(.8).add(0, .5, 0));
                    }
                    Blows.say(p, v.add(0, 2, 0), "SLAM", WARM, 1.6f);
                    return true;
                }
                p.displayClientMessage(Component.literal("That door opens into a wall."), true);
                return false;
            }
        });
        Relic.add(NS + "first_pencil", new Power() {
            @Override
            public boolean swing(ServerPlayer p, ItemStack s, int step, boolean heavy) {
                Deque<Vec3[]> all = LINES.computeIfAbsent(p.getUUID(), u -> new ArrayDeque<>());
                Vec3 look = p.getLookAngle().multiply(1, .3, 1).normalize(), side = look.cross(new Vec3(0, 1, 0)).normalize(), c = p.position().add(0, 1, 0).add(look.scale(2.5));
                Vec3[] line = {c.subtract(side.scale(3.5)), c.add(side.scale(3.5)).add(look.scale(step))};
                all.addLast(line);
                if (all.size() > 10) all.removeFirst();
                Vis.beam(p.serverLevel(), line[0], line[1], .08f, 0x8A8A92, 200);
                return false;
            }

            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Deque<Vec3[]> all = LINES.remove(p.getUUID());
                if (all == null) {
                    p.displayClientMessage(Component.literal("Draw something first."), true);
                    return false;
                }
                sound(p.serverLevel(), p.position(), "sfx.pencil", .7f);
                for (Vec3[] l : all) {
                    if (l[0].distanceTo(p.position()) > 40) continue;
                    Vis.beam(p.serverLevel(), l[0], l[1], .5f, INK, 12);
                    for (LivingEntity e : Blows.line(p, l[0], l[1], 1.6)) strike(p, e, Blows.power(s) * 1.1f);
                }
                return true;
            }
        });
        Hooks.effect(NS + "whistle", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                if (p.getHealth() - damage > p.getMaxHealth() / 3 || !ready(p, "whistle", 1200)) return damage;
                sound(p.serverLevel(), p.position(), "sfx.whistle", 1);
                Vis.ring(p.serverLevel(), p.position().add(0, .3, 0), 8, WARM, 12);
                for (LivingEntity e : Blows.around(p, p.position(), 8)) Blows.push(e, e.position().subtract(p.position()).normalize().scale(1.4).add(0, .5, 0));
                return damage;
            }
        });
        Hooks.effect(NS + "minute", new Hooks.Effect() {
            private final Map<UUID, Integer> n = new HashMap<>();

            @Override
            public float hit(ServerPlayer p, LivingEntity t, float damage) {
                if (n.merge(p.getUUID(), 1, Integer::sum) % 10 == 0) Blows.stun(t, 40);
                return damage;
            }
        });
        Hooks.effect(NS + "uniform", new Hooks.Effect() {
            @Override
            public void kill(ServerPlayer p, LivingEntity t) {
                MobEffectInstance old = p.getEffect(MobEffects.MOVEMENT_SPEED);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, old == null ? 0 : Math.min(4, old.getAmplifier() + 1), false, false));
            }
        });
    }

    private static void strike(ServerPlayer p, LivingEntity e, float damage) {
        if (!e.isAlive()) return;
        e.invulnerableTime = 0;
        Blows.hurt(p, e, damage);
    }
}

/** What one player has picked up on this shift. Works as if it were worn, see CombatSystem.GUEST. */
final class NightNotes implements Hooks.Effect {
    enum Theme {
        STORM("Storm", 0x9AC8FF), GIANT("Giant", 0xE0904A), TWINS("Twin", 0xB0A0F0), BOUNCE("Bounce", 0x8AE07A), GOLD("Gold", 0xFFD040), ECHO("Echo", 0x70E0D0), CLOCK("Clock", 0xF0E0B0), INK("Ink", 0xB08AE0), TEA("Tea", 0xFFB48A), STAPLED("Stapled", 0xFF6FB0);

        final String title;
        final int color;

        Theme(String title, int color) {
            this.title = title;
            this.color = color;
        }
    }

    enum Note {
        SPARK(Theme.STORM, "Loose Wire", "Every hit jumps to another enemy nearby for 40%. More levels, more jumps."), THUNDER(Theme.STORM, "Weather Report", "Every sixth hit calls lightning."), STATIC(Theme.STORM, "Wool Socks", "Lightning strikes where you dashed from."),
        GROW(Theme.GIANT, "Eat Your Greens", "You are a quarter taller and hit a quarter harder."), STOMP(Theme.GIANT, "Mind the Neighbours", "Landing shakes the floor. The higher you fell, the harder."), HEFT(Theme.GIANT, "Third Helping", "20% more health, and nothing pushes you."),
        DOUBLE(Theme.TWINS, "Bring a Friend", "A paper you walks along and fights."), SWAP(Theme.TWINS, "It Was Him", "One hit in eight lands on your double instead."), CHORUS(Theme.TWINS, "In Unison", "15% more damage for every double."),
        SPRING(Theme.BOUNCE, "New Springs", "You jump higher and hit 60% harder in the air."), SUPERBALL(Theme.BOUNCE, "Rubber Everything", "Whatever you beat bursts and knocks over its friends."), TRAMPOLINE(Theme.BOUNCE, "Off the Head", "Hits in the air throw you up again and shock the floor."),
        TIPS(Theme.GOLD, "Keep the Change", "Two more tips for every enemy."), RICH(Theme.GOLD, "Dress for Success", "1% more damage for every two tips in the till, up to 100%."), COIN(Theme.GOLD, "Loose Coins", "Every fourth hit throws a tip, very hard."),
        ECHO(Theme.ECHO, "Say That Again", "Every hit lands again half a second later for 40%."), RESOUND(Theme.ECHO, "Bad Acoustics", "Every enemy you beat repeats your last hit to all around it."), THRICE(Theme.ECHO, "Third Time", "Every third hit lands twice."),
        SLOW(Theme.CLOCK, "Take Your Time", "Your hits make them slow. Slow ones take 25% more."), STOP(Theme.CLOCK, "Coffee Break", "Every tenth hit stops an enemy for two seconds."), HASTE(Theme.CLOCK, "Ahead of Schedule", "The longer nobody hits you, the faster you are."),
        STAIN(Theme.INK, "Permanent Marker", "Your hits leave ink that burns for three seconds."), CUT(Theme.INK, "Paper Cut", "60% more damage to anyone below a third."), SIGNED(Theme.INK, "Sign Here", "The first hit on every enemy counts two and a half times."),
        SIP(Theme.TEA, "A Quick Sip", "Beating an enemy heals 3%."), BISCUIT(Theme.TEA, "Two Sugars", "15% more health, and a full heal right now."), BREW(Theme.TEA, "Strong Brew", "You take 12% less damage."), SCALD(Theme.TEA, "Mind the Kettle", "Whoever hits you gets steam in the face."),
        RAIN(Theme.STORM, "Open Window", "Every three seconds the weather picks somebody. Never you."), PUNT(Theme.GIANT, "Size Twelve Boots", "Your hits send them flying into each other."), FAREWELL(Theme.TWINS, "Hold This", "Every dash leaves a paper you behind. It goes off."),
        METEOR(Theme.BOUNCE, "Cannonball", "Sneak in the air to come down hard. Height counts."), INTEREST(Theme.GOLD, "Interest", "The till grows by a fifth after every hall."), BRIBE(Theme.GOLD, "A Small Bribe", "A hit that would leave you under a third costs ten tips instead."),
        CANYON(Theme.ECHO, "Canyon", "Every dash repeats your last hit on everyone you pass."), REWIND(Theme.CLOCK, "Five More Minutes", "Once in every hall, falling puts you back five seconds."), HAND(Theme.CLOCK, "The Long Hand", "A long hand turns around you and hits what it sweeps."),
        MOAT(Theme.INK, "Spilled Ink", "You leave ink where you walk. It burns, and it sticks."), PLANES(Theme.INK, "Paper Planes", "Every third hit folds two planes. They find somebody."), OVERFLOW(Theme.TEA, "One for the Pot", "At full health, everyone you beat gives you a heart of shield."),
        AURA(Theme.TEA, "Boiling Over", "Whoever stands close to you is slowly steamed."),
        THUNDERGIANT(Theme.STAPLED, "Thundergiant", "Storm and Giant. Wherever you land, there is weather.", Theme.STORM, Theme.GIANT), GOLDEN(Theme.STAPLED, "Golden Storm", "Storm and Gold. Lightning pays, and hits twice as hard.", Theme.STORM, Theme.GOLD),
        QUARTET(Theme.STAPLED, "Echoing Twins", "Echo and Twin. Your doubles repeat every hit you land.", Theme.ECHO, Theme.TWINS), CIRCUS(Theme.STAPLED, "Trampoline Act", "Bounce and Giant. Every landing throws them all up. In the air they take double.", Theme.BOUNCE, Theme.GIANT),
        MIDNIGHT(Theme.STAPLED, "Midnight", "Clock and Ink. Every twelfth hit strikes twelve: all inked enemies burst and stand still.", Theme.CLOCK, Theme.INK),
        STAMPEDE(Theme.STAPLED, "Pillow Fight", "Twin and Bounce. Your doubles land on people, all of them at once.", Theme.TWINS, Theme.BOUNCE), INKWELL(Theme.STAPLED, "Black Tea", "Ink and Tea. Every inked enemy heals you, all the time.", Theme.INK, Theme.TEA),
        COMPOUND(Theme.STAPLED, "Compound Interest", "Gold and Echo. Every tip you earn hits somebody on its way to the till.", Theme.GOLD, Theme.ECHO), EYE(Theme.STAPLED, "Eye of the Storm", "Storm and Clock. Stand still for a second, and it all comes down around you.", Theme.STORM, Theme.CLOCK),
        PARTY(Theme.STAPLED, "Giant's Tea Party", "Giant and Tea. 4% more damage for every heart you have.", Theme.GIANT, Theme.TEA), COPY(Theme.STAPLED, "Signed Copy", "Twin and Ink. Your doubles hit two and a half times as hard and leave ink.", Theme.TWINS, Theme.INK);

        final Theme theme;
        final String title, text;
        final Theme[] of;

        Note(Theme theme, String title, String text, Theme... of) {
            this.theme = theme;
            this.title = title;
            this.text = text;
            this.of = of;
        }
    }

    private static final List<Holder<Attribute>> CHANGED = List.of(Attributes.SCALE, Attributes.MAX_HEALTH, Attributes.KNOCKBACK_RESISTANCE, Attributes.JUMP_STRENGTH, Attributes.MOVEMENT_SPEED, Attributes.ATTACK_SPEED, Attributes.GRAVITY, Attributes.STEP_HEIGHT, Attributes.ENTITY_INTERACTION_RANGE, Attributes.MAX_ABSORPTION);

    final NightShift.Run run;
    final Map<Note, Integer> levels = new EnumMap<>(Note.class);
    private final List<ArmorStand> doubles = new ArrayList<>();
    private final Set<UUID> signed = new HashSet<>();
    private final Map<LivingEntity, Integer> stained = new HashMap<>();
    boolean out;
    long leaving;
    int hurts, rewrites, picked, health;
    double shrunk;
    private final Deque<double[]> before = new ArrayDeque<>();
    private final Map<Vec3, Integer> moat = new HashMap<>();
    private final Map<UUID, Integer> swept = new HashMap<>();
    private Vec3 stood = Vec3.ZERO;
    private int still;
    private boolean letter, busy, air, plunge, rewound;
    private int hits, calm;
    private double peak, best;
    private float last;

    NightNotes(NightShift.Run run, ServerPlayer p) {
        this.run = run;
        letter = has(p, "second_wind");
        rewrites = has(p, "eraser") ? 2 : 0;
        health = has(p, "flask") ? 4 : 0;
        refresh(p);
    }

    static void init() {
        CombatSystem.LISTENERS.add(new CombatSystem.Listener() {
            @Override
            public void landed(ServerPlayer p, LivingEntity t, ItemStack weapon, float damage, boolean heavy) {
                NightNotes n = mine(p);
                if (n != null) n.landed(p, t, damage);
            }

            @Override
            public void dashed(ServerPlayer p, Vec3 from, Vec3 to) {
                NightNotes n = mine(p);
                if (n != null) n.dashed(p, from, to);
            }
        });
    }

    private static NightNotes mine(ServerPlayer p) {
        NightShift.Run r = NightShift.of(p);
        return r == null ? null : r.notes(p);
    }

    static void set(LivingEntity e, Holder<Attribute> a, String key, double v, boolean times) {
        AttributeInstance i = e.getAttribute(a);
        if (i == null) return;
        ResourceLocation id = ResourceLocation.parse(NS + key);
        i.removeModifier(id);
        if (v != 0) i.addTransientModifier(new AttributeModifier(id, v, times ? AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL : AttributeModifier.Operation.ADD_VALUE));
    }

    int lv(Note n) {
        return levels.getOrDefault(n, 0);
    }

    int lv(Theme t) {
        return levels.entrySet().stream().filter(e -> e.getKey().theme == t).mapToInt(Map.Entry::getValue).sum();
    }

    int count() {
        return picked;
    }

    double base(ServerPlayer p) {
        return Math.max(Blows.power(p.getMainHandItem()), weight(run.round) * .5);
    }

    void refresh(ServerPlayer p) {
        Tonight t = run.tonight;
        double size = (1 + .25 * lv(Note.GROW)) * (t == Tonight.SMALL ? .5 : t == Tonight.HEAVY ? 1.5 : 1) * (1 - shrunk);
        size = Math.clamp(size, .3, 2.3);
        set(p, Attributes.SCALE, "notes", size - 1, true);
        set(p, Attributes.STEP_HEIGHT, "notes", size > 1.3 ? .5 : 0, false);
        set(p, Attributes.ENTITY_INTERACTION_RANGE, "notes", Math.max(0, size - 1), true);
        set(p, Attributes.MAX_HEALTH, "notes", health + Math.floor(20 * (.2 * lv(Note.HEFT) + .15 * lv(Note.BISCUIT))), false);
        set(p, Attributes.KNOCKBACK_RESISTANCE, "notes", lv(Note.HEFT) > 0 ? 1 : 0, false);
        set(p, Attributes.JUMP_STRENGTH, "notes", .25 * Math.min(3, lv(Note.SPRING)), true);
        set(p, Attributes.GRAVITY, "notes", t == Tonight.LIGHT ? -.55 : 0, true);
        set(p, Attributes.MAX_ABSORPTION, "notes", 8 * lv(Note.OVERFLOW), false);
        double quick = Math.min(10, calm) * .03 * lv(Note.HASTE) + (t == Tonight.BRISK ? .35 : 0) + shrunk * .6;
        set(p, Attributes.MOVEMENT_SPEED, "notes", Math.min(1, quick), true);
        set(p, Attributes.ATTACK_SPEED, "notes", Math.min(1.5, quick), true);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        if (size > 2) Feats.earn(p, NS + "giant");
    }

    void add(ServerPlayer p, Note n, int level) {
        levels.merge(n, level, Integer::sum);
        picked++;
        refresh(p);
        if (n == Note.BISCUIT) p.setHealth(p.getMaxHealth());
        if (n == Note.DOUBLE) call(p);
        if (n.theme == Theme.STAPLED) Feats.earn(p, NS + "stapled");
        if (lv(n.theme) >= 10) Feats.earn(p, NS + "one_theme");
        p.sendSystemMessage(words(n.title + (lv(n) > 1 ? " " + lv(n) : "") + ": ", n.theme.color).append(words(n.text, 0xE8E0D0)));
        sound(p.serverLevel(), p.position(), "sfx.pickup", 1);
    }

    /** At the start, when there is nobody to choose. */
    void random(int level) {
        List<Note> all = Arrays.stream(Note.values()).filter(n -> n.theme != Theme.STAPLED).toList();
        levels.merge(all.get(run.random.nextInt(all.size())), level, Integer::sum);
        picked++;
    }

    boolean staples(Note n) {
        return n.of.length == 2 && lv(n) == 0 && lv(n.of[0]) >= 2 && lv(n.of[1]) >= 2;
    }

    void list() {
        for (ServerPlayer p : run.players()) if (run.notes(p) == this) {
            p.sendSystemMessage(words("Your notes" + (levels.isEmpty() ? ": none yet." : ":"), WARM));
            levels.forEach((n, l) -> p.sendSystemMessage(words(n.title + " " + l + "  ", n.theme.color).append(words(n.text, 0xC8C0B0))));
        }
    }

    private static final int WARM = 0xFFD98A;

    void room() {
        hurts = 0;
        signed.clear();
        stained.clear();
        moat.clear();
        before.clear();
        rewound = plunge = false;
        for (ServerPlayer p : run.players()) if (run.notes(p) == this) {
            peak = p.getY();
            refresh(p);
            call(p);
        }
    }

    void done(NightShift.Room room) {
        if (lv(Note.INTEREST) > 0 && run.tips > 4) room.tip(Math.min(60, run.tips * lv(Note.INTEREST) / 5), room.first("prize").add(0, 2, 0));
        for (ServerPlayer p : run.players()) if (run.notes(p) == this && p.getScale() < .5) Feats.earn(p, NS + "mouse");
    }

    boolean again(ServerPlayer p) {
        if (lv(Note.REWIND) > 0 && !rewound && !before.isEmpty()) {
            rewound = true;
            double[] b = before.getFirst();
            p.teleportTo(b[0], b[1], b[2]);
            p.setHealth((float) Math.clamp(b[3], p.getMaxHealth() * .4, p.getMaxHealth()));
            p.invulnerableTime = 60;
            Blows.say(p, p.getEyePosition(), "FIVE MORE MINUTES", 0xF0E0B0, 1.4f);
            sound(p.serverLevel(), p.position(), "sfx.clock_strike", 1.4f);
            return true;
        }
        if (!letter) return false;
        letter = false;
        p.setHealth(p.getMaxHealth() * .5f);
        p.invulnerableTime = 60;
        Blows.say(p, p.getEyePosition(), "DOCTOR'S ORDERS", 0x9AE07A, 1.4f);
        sound(p.serverLevel(), p.position(), "sfx.heal", 1);
        return true;
    }

    void end(ServerPlayer p) {
        dismiss();
        for (Holder<Attribute> a : CHANGED) set(p, a, "notes", 0, false);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    void dismiss() {
        doubles.forEach(ArmorStand::discard);
        doubles.clear();
    }

    private void call(ServerPlayer p) {
        dismiss();
        if (out) return;
        for (int i = 0; i < Math.min(4, lv(Note.DOUBLE)); i++) {
            ArmorStand a = own(new ArmorStand(p.serverLevel(), p.getX(), p.getY(), p.getZ()));
            CompoundTag t = a.saveWithoutId(new CompoundTag());
            // As a marker nobody can touch it, so the copies of the gear stay where they are.
            for (String k : List.of("Marker", "ShowArms", "NoBasePlate", "Invulnerable", "NoGravity")) t.putBoolean(k, true);
            a.load(t);
            ItemStack head = new ItemStack(Items.PLAYER_HEAD);
            head.set(DataComponents.PROFILE, new ResolvableProfile(p.getGameProfile()));
            a.setItemSlot(EquipmentSlot.HEAD, head);
            for (EquipmentSlot s : List.of(EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND)) a.setItemSlot(s, p.getItemBySlot(s).copy());
            p.serverLevel().addFreshEntity(a);
            doubles.add(a);
        }
    }

    int tip(WkMob m) {
        return 2 * lv(Note.TIPS);
    }

    // --- hits ---------------------------------------------------------------------------------------------------------

    @Override
    public float hit(ServerPlayer p, LivingEntity t, float damage) {
        if (busy) return damage;
        double m = 1 + .25 * lv(Note.GROW) + .15 * lv(Note.CHORUS) * doubles.size() + Math.min(1, run.tips * .005) * lv(Note.RICH);
        if (!p.onGround()) m += .6 * lv(Note.SPRING);
        if (lv(Note.CUT) > 0 && t.getHealth() < t.getMaxHealth() / 3) m += .6 * lv(Note.CUT);
        if (lv(Note.SLOW) > 0 && t.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) m += .25 * lv(Note.SLOW);
        if (lv(Note.SIGNED) > 0 && signed.add(t.getUUID())) m += 1.5 * lv(Note.SIGNED);
        if (lv(Note.CIRCUS) > 0 && !t.onGround()) m *= 2;
        m += .04 * p.getMaxHealth() / 2 * lv(Note.PARTY);
        if (run.tonight == Tonight.GLASS) m *= 2;
        return (float) (damage * m);
    }

    private void proc(ServerPlayer p, LivingEntity e, double damage) {
        if (!e.isAlive() || damage <= 0) return;
        boolean was = busy;
        busy = true;
        try {
            e.invulnerableTime = 0;
            Blows.spell(p, e, (float) damage);
        } finally {
            busy = was;
        }
    }

    private void bolt(ServerPlayer p, Vec3 at, double damage) {
        Vis.pillar(p.serverLevel(), at, .5f, 14, 0xD8ECFF, 6);
        Blows.puff(p, at.add(0, .6, 0), ParticleTypes.ELECTRIC_SPARK, 20, .8, .2);
        sound(p.serverLevel(), at, "sfx.zap", 1);
        for (LivingEntity e : Blows.around(p, at, 3.5)) proc(p, e, damage * (lv(Note.GOLDEN) > 0 ? 2 : 1));
        if (lv(Note.GOLDEN) > 0 && run.room != null) run.room.tip(lv(Note.GOLDEN), at.add(0, 2, 0));
    }

    private void dashed(ServerPlayer p, Vec3 from, Vec3 to) {
        ServerLevel level = p.serverLevel();
        if (lv(Note.STATIC) > 0) bolt(p, from, base(p) * 1.5 * lv(Note.STATIC));
        if (lv(Note.CANYON) > 0) {
            Vis.beam(level, from.add(0, 1, 0), to.add(0, 1, 0), .8f, 0x70E0D0, 8);
            for (LivingEntity e : Blows.line(p, from, to, 2.4)) proc(p, e, Math.max(last, base(p)) * .7 * lv(Note.CANYON));
        }
        if (lv(Note.FAREWELL) > 0) {
            Vis.pillar(level, from, .7f, 1.9f, 0xF6F2E6, 18);
            Blows.say(p, from.add(0, 2.2, 0), "HOLD THIS", 0xB0A0F0, .8f);
            Blows.later(p, 18, q -> {
                Vis.ring(level, from.add(0, .3, 0), 4, 0xB0A0F0, 8);
                sound(level, from, "sfx.burst", 1);
                for (LivingEntity e : Blows.around(q, from, 4)) proc(q, e, base(q) * 1.6 * lv(Note.FAREWELL));
            });
        }
    }

    /** Tips have just come in. */
    void earned(ServerPlayer p, int n) {
        if (lv(Note.COMPOUND) > 0) Blows.around(p, p.position(), 16).stream().limit(Math.min(8, n)).forEach(e -> {
            Vis.beam(p.serverLevel(), p.getEyePosition(), e.getBoundingBox().getCenter(), .1f, 0xFFD040, 5);
            proc(p, e, base(p) * .6 * lv(Note.COMPOUND));
        });
    }

    private void landed(ServerPlayer p, LivingEntity t, float d) {
        if (busy || run.room == null) return;
        hits++;
        last = d;
        if (d > best) Feats.record(p, NS + "biggest_hit", Math.round(best = d));
        ServerLevel level = p.serverLevel();
        if (lv(Note.SPARK) > 0) {
            Vec3 from = t.getBoundingBox().getCenter();
            Blows.around(p, t.position(), 7).stream().filter(e -> e != t).limit(lv(Note.SPARK)).forEach(e -> {
                Vis.beam(level, from, e.getBoundingBox().getCenter(), .12f, 0x9AC8FF, 5);
                proc(p, e, d * .4);
            });
        }
        if (lv(Note.THUNDER) > 0 && hits % 6 == 0) bolt(p, t.position(), base(p) * 1.5 * lv(Note.THUNDER));
        if (lv(Note.THRICE) > 0 && hits % 3 == 0) proc(p, t, d * lv(Note.THRICE));
        if (lv(Note.ECHO) > 0) Sched.in(10, () -> {
            if (run.over) return;
            Vis.ring(level, t.position().add(0, .8, 0), 1.4f, 0x70E0D0, 6);
            proc(p, t, d * .4 * lv(Note.ECHO));
        });
        if (lv(Note.QUARTET) > 0) doubles.forEach(a -> {
            Vis.beam(level, a.position().add(0, 1.2, 0), t.getBoundingBox().getCenter(), .1f, 0xFF6FB0, 5);
            proc(p, t, d * .35);
        });
        if (lv(Note.COIN) > 0 && hits % 4 == 0 && run.tips > 0) {
            run.tips--;
            Blows.say(p, t.getEyePosition(), "KA-CHING", 0xFFD040, .9f);
            proc(p, t, base(p) * 1.4 * lv(Note.COIN));
        }
        if (lv(Note.SLOW) > 0) t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, Math.min(3, lv(Note.SLOW))));
        if (lv(Note.STOP) > 0 && hits % 10 == 0) Blows.stun(t, 40 + 10 * lv(Note.STOP));
        if (lv(Note.STAIN) > 0) stained.put(t, 60);
        if (lv(Note.PLANES) > 0 && hits % 3 == 0) for (int i = 0; i < 2 * lv(Note.PLANES); i++) Blows.later(p, 6 + i * 3, q -> Blows.around(q, q.position(), 14).stream().skip(run.random.nextInt(3)).findFirst().or(() -> Blows.around(q, q.position(), 14).stream().findFirst()).ifPresent(e -> {
            Vis.beam(level, q.getEyePosition().add(0, .8, 0), e.getBoundingBox().getCenter(), .07f, 0xFFFFFF, 5);
            sound(level, e.position(), "sfx.paper", 1.5f);
            proc(q, e, base(q) * .7);
        }));
        if (lv(Note.PUNT) > 0 && !(t instanceof WkMob m && m.def().boss())) {
            Blows.push(t, p.getLookAngle().multiply(1, 0, 1).normalize().scale(.6 + .25 * lv(Note.PUNT)).add(0, .45, 0));
            Blows.later(p, 9, q -> Blows.around(q, t.position(), 2.6).stream().filter(e -> e != t).forEach(e -> {
                proc(q, e, base(q) * .8 * lv(Note.PUNT));
                Blows.push(e, new Vec3(0, .45, 0));
            }));
        }
        if (lv(Note.MIDNIGHT) > 0 && hits % 12 == 0) {
            sound(level, p.position(), "sfx.clock_strike", .8f);
            Blows.say(p, p.getEyePosition().add(0, 1, 0), "TWELVE", 0xFF6FB0, 1.8f);
            for (LivingEntity e : List.copyOf(stained.keySet())) {
                proc(p, e, base(p) * 5 * lv(Note.MIDNIGHT));
                Blows.stun(e, 60);
            }
            stained.clear();
        }
        if (lv(Note.TRAMPOLINE) > 0 && !p.onGround()) {
            Fx.launch(p, new Vec3(p.getDeltaMovement().x, .75, p.getDeltaMovement().z));
            for (LivingEntity e : Blows.around(p, t.position(), 3.5)) proc(p, e, base(p) * .5 * lv(Note.TRAMPOLINE));
        }
    }

    @Override
    public float hurt(ServerPlayer p, DamageSource source, float damage) {
        hurts++;
        calm = 0;
        if (!doubles.isEmpty() && run.random.nextDouble() < Math.min(.5, .125 * lv(Note.SWAP))) {
            Blows.say(p, p.getEyePosition(), "IT WAS HIM", 0xB0A0F0, 1);
            return 0;
        }
        if (lv(Note.BRIBE) > 0 && run.tips >= 10 && run.room != null && p.getHealth() - damage < p.getMaxHealth() / 3) {
            run.room.tip(-10, p.getEyePosition());
            Blows.say(p, p.getEyePosition().add(0, .5, 0), "FOR YOUR TROUBLE", 0xFFD040, 1);
            return 0;
        }
        if (lv(Note.SCALD) > 0 && !busy) for (LivingEntity e : Blows.around(p, p.position(), 4)) proc(p, e, base(p) * lv(Note.SCALD));
        return (float) (damage * Math.pow(.88, lv(Note.BREW)));
    }

    @Override
    public void kill(ServerPlayer p, LivingEntity dead) {
        if (lv(Note.OVERFLOW) > 0 && p.getHealth() >= p.getMaxHealth()) p.setAbsorptionAmount(Math.min(8 * lv(Note.OVERFLOW), p.getAbsorptionAmount() + 2));
        p.heal(p.getMaxHealth() * .03f * lv(Note.SIP));
        if (busy) return;
        Vec3 at = dead.position();
        if (lv(Note.SUPERBALL) > 0) {
            Vis.ring(p.serverLevel(), at.add(0, .4, 0), 4.5f, 0x8AE07A, 8);
            for (LivingEntity e : Blows.around(p, at, 4.5)) {
                proc(p, e, base(p) * .8 * lv(Note.SUPERBALL));
                Blows.push(e, e.position().subtract(at).normalize().scale(.7).add(0, .6, 0));
            }
        }
        if (lv(Note.RESOUND) > 0) for (LivingEntity e : Blows.around(p, at, 5)) proc(p, e, last * .5 * lv(Note.RESOUND));
    }

    // --- every tick ---------------------------------------------------------------------------------------------------

    void step(ServerPlayer p) {
        int t = p.tickCount;
        ServerLevel level = p.serverLevel();
        p.resetFallDistance();
        if (!p.onGround()) {
            peak = air ? Math.max(peak, p.getY()) : p.getY();
            air = true;
            if (lv(Note.METEOR) > 0 && p.isShiftKeyDown() && !plunge && p.getDeltaMovement().y < .3) {
                plunge = true;
                Fx.launch(p, new Vec3(0, -1.9, 0));
            }
        } else if (air) {
            air = false;
            double drop = peak - p.getY();
            if (drop > 1.1) land(p, drop);
        }
        if (t % 20 == 0) {
            calm++;
            if (lv(Note.HASTE) > 0) refresh(p);
        }
        if (t % 4 == 0 && p.getDeltaMovement().horizontalDistanceSqr() > .001) trail(p);
        for (int i = 0; i < doubles.size(); i++) {
            double a = Math.toRadians(p.getYRot()) + (i % 2 == 0 ? 0 : Math.PI) + (i / 2) * .7, r = 1.6 * p.getScale();
            doubles.get(i).moveTo(p.getX() + Math.cos(a) * r, p.getY(), p.getZ() + Math.sin(a) * r, p.getYRot(), 0);
        }
        if (t % 20 == 5) for (ArmorStand a : doubles) Blows.around(p, a.position(), 9).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(a))).ifPresent(e -> {
            a.moveTo(e.getX() + 1, e.getY(), e.getZ(), p.getYRot() + 180, 0);
            Vis.slash(level, e.getBoundingBox().getCenter(), p.getYRot(), 0, 30, 1.8f, 120, 0xB0A0F0, 5);
            for (LivingEntity x : lv(Note.STAMPEDE) > 0 ? Blows.around(p, e.position(), 3.5) : List.of(e)) {
                proc(p, x, base(p) * (lv(Note.COPY) > 0 ? 1.5 : .6) * (lv(Note.STAMPEDE) > 0 ? 1.5 : 1));
                if (lv(Note.COPY) > 0) stained.put(x, 60);
                if (lv(Note.STAMPEDE) > 0) Blows.push(x, new Vec3(0, .5, 0));
            }
        });
        around(p, t, level);
        if (t % 10 == 0 && !stained.isEmpty()) {
            stained.entrySet().removeIf(e -> !e.getKey().isAlive() || e.setValue(e.getValue() - 10) <= 0);
            for (LivingEntity e : List.copyOf(stained.keySet())) {
                Blows.puff(p, e.getBoundingBox().getCenter(), ParticleTypes.SQUID_INK, 2, .2, .01);
                proc(p, e, base(p) * .18 * Math.max(1, lv(Note.STAIN)));
            }
            if (lv(Note.INKWELL) > 0) p.heal(Math.min(4, stained.size()) * .5f);
        }
    }

    /** What happens around the player all by itself. */
    private void around(ServerPlayer p, int t, ServerLevel level) {
        if (t % 20 == 0) {
            before.addLast(new double[] {p.getX(), p.getY(), p.getZ(), p.getHealth()});
            if (before.size() > 5) before.removeFirst();
        }
        if (lv(Note.RAIN) > 0 && t % 60 == 0) Blows.around(p, p.position(), 14).stream().limit(lv(Note.RAIN)).forEach(e -> bolt(p, e.position(), base(p) * 1.4));
        still = p.position().distanceToSqr(stood) < .0004 ? still + 1 : 0;
        stood = p.position();
        if (lv(Note.EYE) > 0 && still >= 20 && still % 10 == 0) {
            Vis.ring(level, p.position().add(0, .2, 0), 10, 0xFF6FB0, 10);
            Blows.around(p, p.position(), 10).stream().limit(2).forEach(e -> bolt(p, e.position(), base(p) * 1.2 * lv(Note.EYE)));
        }
        if (lv(Note.AURA) > 0 && t % 10 == 2) {
            double r = 2.6 + p.getScale();
            Blows.puff(p, p.position().add(0, .3, 0), ParticleTypes.CLOUD, 3, r * .4, .02);
            for (LivingEntity e : Blows.around(p, p.position(), r)) proc(p, e, base(p) * .22 * lv(Note.AURA));
        }
        if (lv(Note.HAND) > 0 && t % 2 == 0) {
            double a = Math.toRadians(t * 8), r = 3.4 + .5 * lv(Note.HAND) + p.getScale();
            Vec3 c = p.position().add(0, .8, 0), tip = c.add(Math.cos(a) * r, 0, Math.sin(a) * r);
            Vis.beam(level, c, tip, .16f, 0xF0E0B0, 3);
            for (LivingEntity e : Blows.line(p, c, tip, 1.2)) if (swept.getOrDefault(e.getUUID(), 0) <= t) {
                swept.put(e.getUUID(), t + 20);
                proc(p, e, base(p) * .7 * lv(Note.HAND));
            }
        }
        if (lv(Note.MOAT) > 0) {
            if (p.onGround() && still == 0 && t % 10 == 0) {
                moat.put(p.position(), t + 100);
                Vis.disc(level, p.position().add(0, .06, 0), 1.4f, 0x2A2438, 100);
            }
            if (t % 10 == 6 && !moat.isEmpty()) {
                moat.values().removeIf(end -> end < t);
                for (LivingEntity e : Blows.around(p, p.position(), 20)) if (moat.keySet().stream().anyMatch(v -> v.distanceToSqr(e.position()) < 2.6)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 2));
                    proc(p, e, base(p) * .3 * lv(Note.MOAT));
                }
            }
        }
    }

    private void land(ServerPlayer p, double drop) {
        if (plunge) {
            plunge = false;
            Vis.ring(p.serverLevel(), p.position().add(0, .15, 0), 4.5f, 0x8AE07A, 10);
            Fx.shake(p.serverLevel(), p.position(), 12, .8f, 8);
            sound(p.serverLevel(), p.position(), "sfx.shockwave", 1);
            for (LivingEntity e : Blows.around(p, p.position(), 4.5)) proc(p, e, base(p) * .8 * lv(Note.METEOR) * Math.min(4, drop));
        }
        if (lv(Note.STOMP) > 0) {
            double r = 2.5 + lv(Note.STOMP) * .5 + p.getScale();
            Vis.ring(p.serverLevel(), p.position().add(0, .15, 0), (float) r, 0xE0904A, 10);
            sound(p.serverLevel(), p.position(), "sfx.slam", 1);
            for (LivingEntity e : Blows.around(p, p.position(), r)) proc(p, e, base(p) * .5 * lv(Note.STOMP) * Math.min(3, drop));
        }
        if (lv(Note.THUNDERGIANT) > 0) Blows.around(p, p.position(), 9).stream().limit(4).forEach(e -> bolt(p, e.position(), base(p) * 1.5 * lv(Note.THUNDERGIANT)));
        if (lv(Note.CIRCUS) > 0) for (LivingEntity e : Blows.around(p, p.position(), 8)) Blows.push(e, new Vec3(0, .9, 0));
    }

    static void trail(ServerPlayer p) {
        ParticleOptions o = switch (memo(p).getString("trail")) {
            case "trail_ink" -> ParticleTypes.SQUID_INK;
            case "trail_stars" -> ParticleTypes.END_ROD;
            case "trail_pages" -> ParticleTypes.WHITE_ASH;
            case "trail_gold" -> ParticleTypes.WAX_ON;
            default -> null;
        };
        if (o != null) p.serverLevel().sendParticles(o, p.getX(), p.getY() + .15, p.getZ(), 3, .2, .05, .2, .01);
    }
}

/** What stands on the stands: notes, wares, tea, piles of money and people at the door. */
final class NightDesk {
    private static final int PAPER = 0xF6F2E6;

    private NightDesk() {}

    private static Component card(NightNotes.Note n, int level) {
        return words(n.title, n.theme.color).withStyle(s -> s.withBold(true)).append(words((level > 1 ? level == 2 ? "\nunderlined, counts twice" : "\nin red, counts three times" : "") + "\n", level == 3 ? 0xFF6060 : 0xFFFFFF).withStyle(s -> s.withBold(false))).append(words(n.text, 0xE8E0D0).withStyle(s -> s.withBold(false)));
    }

    private static List<NightNotes.Note> pick(NightShift.Run run, String theme, int n) {
        List<NightNotes.Note> all = new ArrayList<>(List.of(NightNotes.Note.values())), out = new ArrayList<>();
        Collections.shuffle(all, run.random);
        for (NightNotes.Note x : all) if (out.isEmpty() && run.crew.values().stream().anyMatch(c -> c.staples(x))) out.add(x);
        all.removeIf(x -> x.theme == NightNotes.Theme.STAPLED);
        for (NightNotes.Note x : all) if (out.size() < 2 && x.theme.name().equals(theme)) out.add(x);
        for (NightNotes.Note x : all) if (out.size() < n && !out.contains(x)) out.add(x);
        return out;
    }

    static void notes(NightShift.Room room, Vec3 at, String theme, int rank) {
        notes(room, at, theme, rank, Set.of());
    }

    private static void notes(NightShift.Room room, Vec3 at, String theme, int rank, Set<UUID> had) {
        NightShift.Run run = room.run;
        int g = room.group(), n = 3 + (run.tonight == Tonight.GENEROUS ? 1 : 0) + (run.players().stream().anyMatch(p -> has(p, "fourth_note")) ? 1 : 0);
        double luck = .1 + run.round * .015 + (run.tonight == Tonight.LUCKY ? .3 : 0) + (rank == 1 ? .35 : 0) + (run.players().stream().anyMatch(p -> has(p, "red_pen")) ? .15 : 0);
        List<NightShift.Stand> mine = new ArrayList<>();
        List<NightNotes.Note> got = pick(run, theme, n);
        for (int i = 0; i < got.size(); i++) {
            NightNotes.Note note = got.get(i);
            int level = note.of.length > 0 ? 1 : (rank == 2 ? 2 : 1) + (run.random.nextDouble() < luck ? 1 : 0);
            mine.add(room.stand(at.add((i - (n - 1) / 2.0) * 3, 0, 0), card(note, level), 0, g, false, p -> {
                run.notes(p).add(p, note, level);
                return true;
            }));
        }
        mine.add(room.stand(at.add(-3, 0, 3), words("Tear them up\n", PAPER).append(words("+12 tips", 0xFFE070)), 0, g, false, p -> {
            room.tip(12, p.getEyePosition());
            sound(room.level, p.position(), "sfx.paper_tear", 1);
            return true;
        }));
        mine.forEach(s -> s.used.addAll(had));
        NightShift.Stand[] self = new NightShift.Stand[1];
        self[0] = room.stand(at.add(3, 0, 3), words("Rewrite them\n", PAPER).append(words("15 tips", 0xFFE070)), 0, g, true, p -> {
            Set<UUID> gone = new HashSet<>(mine.getFirst().used);
            mine.forEach(s -> gone.addAll(s.used));
            if (gone.contains(p.getUUID())) return false;
            NightNotes c = run.notes(p);
            if (c.rewrites > 0) c.rewrites--;
            else if (run.tips >= 15) run.tips -= 15;
            else {
                p.displayClientMessage(Component.literal("That is 15 tips. You have " + run.tips + "."), true);
                return false;
            }
            mine.forEach(room::remove);
            room.remove(self[0]);
            notes(room, at, theme, rank, gone);
            return true;
        });
    }

    private static int price(NightShift.Run run, int n) {
        return (int) ((n + run.round) * (run.tonight == Tonight.GOLDEN ? 1.6 : 1));
    }

    static void shop(NightShift.Room room) {
        NightShift.Run run = room.run;
        List<Vec3> at = room.all("stand");
        List<NightNotes.Note> got = pick(run, "", 2);
        for (int i = 0; i < 2; i++) {
            NightNotes.Note note = got.get(i);
            int level = note.of.length > 0 ? 1 : 1 + i;
            room.stand(at.get(i), card(note, level), price(run, 18 + 14 * i), 0, false, p -> {
                run.notes(p).add(p, note, level);
                return true;
            });
        }
        room.stand(at.get(2), words("A Bowl of Soup\n", 0xFFB48A).append(words("Heals everything.", 0xE8E0D0)), price(run, 10), 0, true, p -> {
            if (p.getHealth() >= p.getMaxHealth()) {
                p.displayClientMessage(Component.literal("You are not hurt. Keep your tips."), true);
                return false;
            }
            p.setHealth(p.getMaxHealth());
            return true;
        });
        room.stand(at.get(3), words("A Bigger Coat\n", 0x9AE07A).append(words("Two more hearts for tonight.", 0xE8E0D0)), price(run, 22), 0, false, p -> hearts(run, p));
        room.stand(at.get(4).add(0, 0, 4), words("The Polishing Cloth\n", 0x7AD0FF).append(words("New quirks for the thing in your hand. The old ones go.", 0xE8E0D0)), price(run, 30), 0, true, p -> {
            ItemStack old = p.getMainHandItem().copy();
            Quirks.roll(p.getMainHandItem(), p.getRandom(), Math.min(2, run.round / 12f));
            if (!ItemStack.matches(old, p.getMainHandItem())) return true;
            p.displayClientMessage(Component.literal("Hold the weapon or armour you want polished in your hand."), true);
            return false;
        });
        room.stand(at.get(4), words("A Locker Key\n", 0xFFD040).append(words("Yours to keep, after the shift.", 0xE8E0D0)), price(run, 45), 0, false, p -> {
            give(p, item(NS + "night_locker_key", 1));
            return true;
        });
    }

    /** A finished find, no better than the worlds this save has already opened. */
    static ItemStack find(ServerPlayer p, int quality) {
        List<String> open = new ArrayList<>(List.of("firstmark"));
        for (MobDef d : MobDef.ALL.values()) if (!open.contains(d.ns) && Facts.get(p.server, d.ns + ":gate").equals("open") && !d.ns.equals("night_shift")) open.add(d.ns);
        String ns = open.get(p.getRandom().nextInt(open.size()));
        int act = MobDef.ALL.values().stream().filter(d -> d.ns.equals(ns)).mapToInt(d -> d.act).findFirst().orElse(0);
        ItemStack s = Quirks.find(p, ns, act, quality);
        return s == null || s.isEmpty() ? item(NS + "night_locker_key", 1) : s;
    }

    private static boolean hearts(NightShift.Run run, ServerPlayer p) {
        run.notes(p).health += 4;
        run.notes(p).refresh(p);
        p.heal(4);
        return true;
    }

    private static boolean better(NightShift.Run run, ServerPlayer p) {
        NightNotes n = run.notes(p);
        List<NightNotes.Note> all = List.copyOf(n.levels.keySet());
        if (all.isEmpty()) n.add(p, pick(run, "", 1).getFirst(), 1);
        else n.add(p, all.get(run.random.nextInt(all.size())), 1);
        return true;
    }

    static void tea(NightShift.Room room) {
        List<Vec3> at = room.all("stand");
        int g = room.group();
        room.stand(at.get(0), words("Soup\n", 0xFFB48A).append(words("Heals everything.", 0xE8E0D0)), 0, g, false, p -> {
            p.setHealth(p.getMaxHealth());
            return true;
        });
        room.stand(at.get(1), words("A Sharp Pencil\n", 0xF0E0B0).append(words("One of your notes gets a level.", 0xE8E0D0)), 0, g, false, p -> better(room.run, p));
        room.stand(at.get(2), words("A Nap\n", 0x9AE07A).append(words("Two more hearts for tonight.", 0xE8E0D0)), 0, g, false, p -> hearts(room.run, p));
    }

    static void vault(NightShift.Room room) {
        List<Vec3> at = room.all("stand");
        int g = room.group(), n = 35 + room.run.round * 2;
        room.stand(at.get(0), words("The Till\n", 0xFFD040).append(words("+" + n + " tips", 0xFFE070)), 0, g, false, p -> {
            room.tip(n, p.getEyePosition());
            return true;
        });
        room.stand(at.get(1), words("Somebody's Best Thing\n", 0xC070FF).append(words("Yours to keep, after the shift.", 0xE8E0D0)), 0, g, false, p -> {
            give(p, find(p, room.run.round < 15 ? 1 : 2));
            return true;
        });
        NightNotes.Note note = pick(room.run, "", 1).getFirst();
        int level = note.of.length > 0 ? 1 : 2;
        room.stand(at.get(2), card(note, level), 0, g, false, p -> {
            room.run.notes(p).add(p, note, level);
            return true;
        });
    }

    static void machine(NightShift.Room room) {
        NightShift.Run run = room.run;
        List<Vec3> at = room.all("stand");
        room.stand(at.get(0), words("Pull the Lever\n", 0xFF60A0).append(words("Anything can happen. Mostly nothing.", 0xE8E0D0)), 10, 0, true, p -> {
            int d = run.random.nextInt(100);
            Vec3 v = p.getEyePosition().add(p.getLookAngle());
            sound(room.level, v, "sfx.lever", 1);
            if (d < 38) Fx.popup(room.level, v, "NOTHING", 0xA0A0A0, 1);
            else if (d < 66) room.tip(22, v);
            else if (d < 80) run.notes(p).add(p, pick(run, "", 1).getFirst(), 1);
            else if (d < 88) p.heal(p.getMaxHealth() * .5f);
            else if (d < 94) {
                Fx.popup(room.level, v, "BOXING GLOVE", 0xFF4040, 1.6f);
                Fx.push(p, p.getLookAngle().scale(-1.2).add(0, .5, 0));
            } else {
                Fx.popup(room.level, v, "JACKPOT", 0xFFD040, 2);
                sound(room.level, v, "sfx.victory", 1.2f);
                room.tip(90, v);
            }
            return true;
        });
        room.stand(at.get(1), words("All of It\n", 0xFF4040).append(words("Every tip in the till. Double, or none.", 0xE8E0D0)), 0, 0, true, p -> {
            if (run.tips < 5) {
                p.displayClientMessage(Component.literal("It does not get up for less than five tips."), true);
                return false;
            }
            if (run.random.nextInt(100) < 48) room.tip(run.tips, p.getEyePosition());
            else {
                room.tip(-run.tips, p.getEyePosition());
                Feats.earn(p, NS + "broke");
            }
            return true;
        });
        room.stand(at.get(2), words("Look Behind It\n", 0x9AE07A).append(words("Somebody always drops something.", 0xE8E0D0)), 0, 0, false, p -> {
            room.tip(3 + run.random.nextInt(8), p.getEyePosition());
            return true;
        });
    }

    private record Way(String label, String after, NightShift.Act act) {}

    private record Knock(String title, String text, Way... ways) {}

    /** Somebody knocks. Whoever answers first decides for everybody. */
    static void knock(NightShift.Room room) {
        NightShift.Run run = room.run;
        NightShift.Act note = p -> {
            for (ServerPlayer q : run.up()) run.notes(q).add(q, pick(run, "", 1).getFirst(), 1);
            return true;
        }, big = p -> {
            for (ServerPlayer q : run.up()) run.notes(q).add(q, pick(run, "", 1).getFirst(), 2);
            return true;
        }, heal = p -> {
            run.up().forEach(q -> q.heal(q.getMaxHealth() * .5f));
            return true;
        }, ouch = p -> {
            p.setHealth(Math.max(1, p.getHealth() - p.getMaxHealth() * .25f));
            Fx.shake(room.level, p.position(), 8, 1, 8);
            return true;
        };
        boolean coin = run.random.nextBoolean();
        List<Knock> all = List.of(
                new Knock("A speaking tube whistles", "It is not joined to anything.", new Way("Answer it", "\"Wrong future. Keep the note.\"", note), new Way("Let it whistle", "It stops, offended, and spits out ten tips.", tips(room, 10)), new Way("Answer as somebody else", coin ? "They believe you. They always hated him." : "It is him.", coin ? big : ouch)),
                new Knock("A portrait asks if it looks fat", "The frame creaks.", new Way("\"Yes.\"", "It cries. Then it gives you something it was saving.", p -> ouch.run(p) && big.run(p)), new Way("\"No.\"", "It tips you.", tips(room, 20)), new Way("\"In which light?\"", "It has never been so happy. You feel better too.", heal)),
                new Knock("A man in a long coat", "\"Psst. Tomorrow. Fell off a calendar.\"", new Way("Buy it (25 tips)", "It is a Wednesday, but a good one.", pay(room, 25, big)), new Way("\"Is it stolen?\"", "He runs. He drops things as he runs.", tips(room, 14)), new Way("Take his coat", "It is a very warm coat.", p -> hearts(run, p))),
                new Knock("A cat sleeps on a note", "It is an important note. It is a more important cat.", new Way("Wait", "You both have a nice rest.", heal), new Way("Move the cat", "You have the note. The cat has your sleeve.", p -> ouch.run(p) && big.run(p)), new Way("Stroke the cat", "It moves over by itself.", p -> better(run, p))),
                new Knock("A suitcase, ticking", "The label says: DO NOT. The rest is torn off.", new Way("Open it", coin ? "Forty alarm clocks, and somebody's savings." : "Forty alarm clocks.", coin ? tips(room, 45) : ouch), new Way("Shake it", "It apologises and pays you to stop.", tips(room, 12)), new Way("Leave it", "Sensible. You feel oddly refreshed.", heal)),
                new Knock("Yourself, a little older", "\"Lend me twenty. You will be glad you did.\"", new Way("Lend it (20 tips)", "\"I was glad I did,\" you say, and hand it back with interest.", pay(room, 20, p -> big.run(p) && note.run(p))), new Way("\"You owe me already.\"", "You did not think of that. You will.", tips(room, 15)), new Way("\"What happens to us?\"", "\"Eat better.\"", p -> hearts(run, p))),
                new Knock("The scales", "A sign: ONE SIZE ONLY. The size is up to you.", new Way("Bigger", "Mind your head.", p -> {
                    for (ServerPlayer q : run.up()) run.notes(q).add(q, NightNotes.Note.GROW, 1);
                    return true;
                }), new Way("Smaller", "Everything is so tall. And so slow.", p -> {
                    for (ServerPlayer q : run.up()) {
                        run.notes(q).shrunk = .55;
                        run.notes(q).refresh(q);
                    }
                    return true;
                }), new Way("Get off", "The scales sigh and give you your penny back. All ten.", tips(room, 10))),
                new Knock("A form, in triplicate", "Sign here, here, and not there.", new Way("Sign there", coin ? "Nobody has ever signed there. There is a prize." : "The form signs you.", coin ? big : ouch), new Way("Sign here", "Filed. You receive a copy.", note), new Way("Make a paper plane", "It flies beautifully. So do you, inside.", heal)));
        Knock k = all.get(run.random.nextInt(all.size()));
        List<Vec3> at = room.all("stand");
        room.props.add(text(room.level, room.first("prize").add(0, 4.2, -4), words(k.title + "\n", 0xFFD98A).withStyle(s -> s.withBold(true)).append(words(k.text, 0xE8E0D0).withStyle(s -> s.withBold(false))), 1.6f, 220));
        sound(room.level, room.center, "sfx.knock", 1);
        int g = room.group();
        List<NightShift.Stand> mine = new ArrayList<>();
        for (int i = 0; i < k.ways.length; i++) {
            Way w = k.ways[i];
            mine.add(room.stand(at.get(i), words(w.label, 0xFFFFFF), 0, g, false, p -> {
                if (room.done || !w.act.run(p)) return false;
                for (ServerPlayer q : run.players()) q.sendSystemMessage(words(w.after, 0xE8E0D0));
                Sched.in(1, () -> mine.forEach(room::remove));
                room.finish();
                return true;
            }));
        }
        mine.forEach(s -> s.busy = 20);
    }

    private static NightShift.Act tips(NightShift.Room room, int n) {
        return p -> {
            room.tip(n, p.getEyePosition());
            return true;
        };
    }

    private static NightShift.Act pay(NightShift.Room room, int n, NightShift.Act then) {
        return p -> {
            if (room.run.tips < n) {
                p.displayClientMessage(Component.literal("You have " + room.run.tips + " tips. That is not " + n + "."), true);
                return false;
            }
            room.tip(-n, p.getEyePosition());
            return then.run(p);
        };
    }
}

/** Four lamps in the floor light up in an order. Walk it. */
final class NightPuzzle {
    private static final String[] DARK = {"red_concrete", "blue_concrete", "yellow_concrete", "lime_concrete"}, LIT = {"shroomlight", "sea_lantern", "ochre_froglight", "verdant_froglight"};
    private final NightShift.Room room;
    private final List<Vec3> pads;
    private final List<Integer> order = new ArrayList<>();
    /** The pad each player stands on, -1 for none. */
    private final Map<UUID, Integer> stood = new HashMap<>();
    private int t, step, tries;
    private boolean show = true;
    private net.minecraft.world.entity.Entity sign;

    NightPuzzle(NightShift.Room room) {
        this.room = room;
        pads = room.all("foe");
    }

    void begin() {
        for (int i = 0; i < 4; i++) light(i, false);
        for (int i = 0, n = Math.min(7, 4 + room.run.round / 6); i < n; i++) {
            int k = room.run.random.nextInt(4);
            // Never the same lamp twice running: nobody can see that one has to step off and on again.
            order.add(!order.isEmpty() && order.getLast() == k ? (k + 1 + room.run.random.nextInt(3)) % 4 : k);
        }
        sign = text(room.level, room.first("prize").add(0, 3.4, 0), words("Watch the floor.\n", 0x7AD0FF).append(words("Then step on the lamps in the same order.", 0xE8E0D0)), 1.4f, 220);
        room.props.add(sign);
    }

    private void light(int i, boolean lit) {
        BlockPos b = BlockPos.containing(pads.get(i)).below();
        BlockState s = block("minecraft:" + (lit ? LIT : DARK)[i]);
        for (BlockPos q : BlockPos.betweenClosed(b.offset(-2, 0, -2), b.offset(2, 0, 2))) room.level.setBlock(q, s, 2);
        if (lit) sound(room.level, pads.get(i), "sfx.bell_small", .7f + i * .2f);
    }

    private void flash(int i) {
        light(i, true);
        Sched.in(9, () -> {
            if (room.run.room == room) light(i, false);
        });
    }

    /** Where to go now: a pad, or off the pads. */
    Vec3 next(ServerPlayer p) {
        return show || stood.getOrDefault(p.getUUID(), -1) >= 0 ? room.center : pads.get(order.get(step));
    }

    void tick() {
        t++;
        if (show) {
            int k = t - 50;
            if (k >= 0 && k % 16 == 0) {
                if (k / 16 < order.size()) flash(order.get(k / 16));
                else {
                    show = false;
                    step = 0;
                    Fx.popup(room.level, room.center.add(0, 2, 0), "YOUR TURN", 0x7AD0FF, 1.6f);
                }
            }
        }
        boolean taken = false;
        for (ServerPlayer p : room.run.up()) {
            int now = -1, was = stood.getOrDefault(p.getUUID(), -1);
            // A hop on a lamp is not a second step.
            for (int i = 0; i < 4; i++) if (Math.abs(p.getX() - pads.get(i).x) < 2.4 && Math.abs(p.getZ() - pads.get(i).z) < 2.4 && (p.onGround() || was == i)) now = i;
            if (now == was) continue;
            if (now < 0 || show || was >= 0) {
                stood.put(p.getUUID(), now);
                continue;
            }
            if (taken) {
                // One landing counts per tick. This one must not be judged against the next step.
                stood.put(p.getUUID(), now);
                continue;
            }
            stood.put(p.getUUID(), now);
            taken = true;
            if (now == order.get(step)) {
                flash(now);
                if (++step < order.size()) continue;
                sound(room.level, room.center, "sfx.secret", 1);
                sign.discard();
                NightDesk.notes(room, room.first("prize"), "", 1);
                room.tip(10, p.getEyePosition());
                room.finish();
                return;
            }
            Fx.popup(room.level, p.getEyePosition(), "NO", 0xFF4040, 1.6f);
            sound(room.level, p.position(), "sfx.deny", 1);
            p.setHealth(Math.max(1, p.getHealth() - p.getMaxHealth() * .12f));
            if (++tries >= 3) {
                Fx.popup(room.level, room.center.add(0, 2, 0), "NEVER MIND", 0xE8E0D0, 1.6f);
                sign.discard();
                room.finish();
                return;
            }
            show = true;
            t = 10;
        }
    }
}

/** The oldest Draft, the first sheet the Worldsmith ever took. Drafts never speak: it writes. It quotes whatever you have beaten, rubs out the colours, and at the end there is only the floor you draw by walking. */
final class NightBlank {
    private static final int GREY = 0x8A8A92;
    private final NightShift.Room room;
    private final Map<BlockPos, Integer> ink = new HashMap<>();
    private final Map<UUID, Vec3> last = new HashMap<>();
    private int age, phase, drained = -1;

    NightBlank(NightShift.Room room) {
        this.room = room;
    }

    void begin() {
        room.fighting = true;
        Sched.in(40, () -> {
            if (room.run.over || room.run.room != room) return;
            room.boss = room.summon(NS + "blank_page", room.first("center"));
            ServerPlayer p = room.near(room.center);
            if (room.boss != null && p != null) room.boss.begin(p);
        });
    }

    boolean floating() {
        return phase >= 3;
    }

    Vec3 back(ServerPlayer p) {
        Vec3 v = last.getOrDefault(p.getUUID(), room.center);
        draw(v);
        return v;
    }

    void tick() {
        age++;
        WkMob b = room.boss;
        if (b == null) {
            if (age > 100) room.run.stop();
            return;
        }
        if (b.isRemoved() && !b.isDeadOrDying()) {
            room.boss = null;
            age = 0;
            begin();
            return;
        }
        if (NightShift.Room.beaten(b)) {
            if (room.done) return;
            room.done = true;
            for (ServerPlayer p : room.run.players()) {
                Feats.earn(p, NS + "blank_page");
                Keeper.of(p).flag(NS + "night_blank", true);
                Fx.title(p, words("First Words", 0xFFFFFF), words("Somebody drew first, and it was you", 0xE8E0D0), 10, 80, 30);
                sound(room.level, p.position(), "sfx.victory", 1);
            }
            floor();
            Sched.in(200, room.run::stop);
            return;
        }
        if (age % 100 == 0 && b.state() == WkMob.State.SLEEP && room.near(room.center) instanceof ServerPlayer p) b.begin(p);
        if (b.phase() > phase) {
            phase = b.phase();
            sound(room.level, room.center, "sfx.blank", .7f);
            for (ServerPlayer p : room.run.players()) Fx.flash(p, 0xC0FFFFFF, 16);
            // The page draws itself a face, then arms, then a crown.
            b.show("eyes", true);
            if (phase >= 2) for (String part : List.of("mouth", "arms")) b.show(part, true);
            if (phase >= 3) b.show("crown", true);
            if (phase >= 2) drained = 0;
        }
        if (drained >= 0 && drained < 30) drain(drained++);
        if (floating()) {
            if (age % 2 == 0) for (ServerPlayer p : room.run.up()) {
                Vec3 v = new Vec3(p.getX(), room.floor, p.getZ());
                if (p.getY() > room.floor - .6) {
                    draw(v);
                    last.put(p.getUUID(), v);
                }
            }
            ink.entrySet().removeIf(e -> {
                if (e.getValue() > age) return false;
                room.level.setBlock(e.getKey(), Blocks.AIR.defaultBlockState(), 2);
                return true;
            });
        }
    }

    private void draw(Vec3 v) {
        BlockPos c = BlockPos.containing(v.x, room.floor - 1, v.z);
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-1, 0, -1), c.offset(1, 0, 1))) {
            if (ink.put(q.immutable(), age + 55) == null) room.level.setBlock(q, block(NS + "ink_step"), 2);
        }
    }

    private void floor() {
        BlockPos c = BlockPos.containing(room.center.x, room.floor - 1, room.center.z);
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-20, 0, -20), c.offset(20, 0, 20))) if (q.distSqr(c) < 400) room.level.setBlock(q, Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        ink.clear();
    }

    /** One layer of the hall turns to white paper: what was brass is a pencil line, what was glass is gone. From the last phase on, the floor is gone. */
    private void drain(int y) {
        BlockState paper = block(NS + "erased"), line = block(NS + "pencil_line"), house = block(NS + "pencil_house"), air = Blocks.AIR.defaultBlockState();
        for (BlockPos q : BlockPos.betweenClosed(room.at.offset(0, y, 0), room.at.offset(60, y, 60))) {
            BlockState s = room.level.getBlockState(q);
            if (s.isAir() || s.is(block(NS + "ink_step").getBlock())) continue;
            boolean gone = floating() && q.getY() < room.floor && Math.hypot(q.getX() + .5 - room.center.x, q.getZ() + .5 - room.center.z) < 25;
            if (s == paper || s == line || s == house) {
                if (gone) room.level.setBlock(q, air, 2 | 16 | 32);
                continue;
            }
            String was = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
            BlockState to = gone || was.contains("skylight") || was.contains("glass") ? air : was.contains("brass") || was.contains("lamp") ? line : was.contains("_concrete") && !was.startsWith("white") ? house : paper;
            if (s != to) room.level.setBlock(q, to, 2 | 16 | 32);
        }
    }

    // --- its attacks, and those of the two who run the place --------------------------------------------------------------

    private static NightShift.Room room(WkMob m) {
        for (NightShift.Run r : RUNS) if (r.room != null && r.room.mobs.contains(m)) return r.room;
        return null;
    }

    private interface Move {
        void run(NightShift.Room room, WkMob m, LivingEntity t, Random r);
    }

    private static void move(String id, Move move) {
        Hooks.attack(NS + id, (m, target, json, tick) -> {
            NightShift.Room room = room(m);
            if (room != null) move.run(room, m, target, room.run.random);
            return true;
        });
    }

    private static double yaw(Vec3 a, Vec3 b) {
        return Math.toDegrees(Math.atan2(a.x - b.x, b.z - a.z));
    }

    static void attacks() {
        move("quarter", (room, m, t, r) -> {
            double base = yaw(m.position(), t.position());
            for (int i = 0; i < 4; i++) {
                double a = base + i * 90;
                room.later(1 + i * 10, () -> room.line(m.position(), a, 24, 3.4, 24, 0xFFD060, 1.3, () -> sound(room.level, m.position(), "sfx.clock_strike", 1)));
            }
        });
        move("umbrellas", (room, m, t, r) -> {
            List<Vec3> v = room.ringOf(6 + r.nextInt(5), 8, r.nextDouble() * 6);
            v.add(t.position());
            room.spots(v, 2.7, 28, 0x5A6ACA, 1.3, .8, ParticleTypes.CLOUD, "sfx.burst");
        });
        move("papercut", (room, m, t, r) -> {
            double yaw = r.nextInt(180);
            cuts(room, t.position(), yaw);
            if (m.phase() > 0) room.later(18, () -> cuts(room, t.position(), yaw + 90));
        });
        move("crumple", (room, m, t, r) -> {
            room.spots(List.of(m.position()), 5, 26, GREY, 1.4, .8, ParticleTypes.CLOUD, "sfx.paper_tear");
            room.later(30, () -> room.wave(m.position(), 24, GREY, 1));
            if (m.phase() > 1) room.later(52, () -> room.wave(m.position(), 24, GREY, 1));
        });
        move("erase", (room, m, t, r) -> {
            for (int i = 0; i < 4; i++) {
                Vec3 v = i == 0 ? t.position() : room.center.add(r.nextInt(30) - 15, 0, r.nextInt(30) - 15);
                if (m.phase() < 3) room.hole(v, 3.4, 30, 160, 0xD8D4C8);
            }
        });
        move("sketch", (room, m, t, r) -> {
            Vec3 c = new Vec3(t.getX(), room.floor, t.getZ()).add(r.nextInt(5) - 2, 0, r.nextInt(5) - 2);
            Vec3[] house = {c.add(-5, 0, 5), c.add(5, 0, 5), c.add(5, 0, -3), c.add(0, 0, -8), c.add(-5, 0, -3), c.add(-5, 0, 5)};
            for (int i = 0; i < 5; i++) {
                Vec3 a = house[i], b = house[i + 1];
                room.later(1 + i * 5, () -> room.line(a, yaw(a, b), a.distanceTo(b), 2, 26, 0x4A4A52, 1.3, () -> Vis.wall(room.level, a.add(b).scale(.5), (float) yaw(a, b) + 90, (float) a.distanceTo(b), 3, 0x4A4A52, 10)));
            }
            sound(room.level, c, "sfx.pencil", 1);
        });
        move("quote", (room, m, t, r) -> {
            List<String> won = new ArrayList<>();
            for (ServerPlayer p : room.run.players()) won.addAll(Keeper.of(p).sub("bosses").getAllKeys());
            won.removeIf(id -> MobDef.of(id) == null || id.startsWith(NS) || !MobDef.of(id).boss());
            String id = won.isEmpty() ? NS + "supervisor" : won.get(r.nextInt(won.size()));
            List<JsonObject> moves = new ArrayList<>();
            for (JsonObject ph : Content.objects(MobDef.of(id).json, "phases")) moves.addAll(Content.objects(ph, "attacks"));
            moves.removeIf(a -> Set.of("custom", "summon", "script").contains(Content.str(a, "kind", "")));
            if (moves.isEmpty()) return;
            m.look(id);
            m.say("(" + MobDef.of(id).name + ", copied out by hand.)");
            sound(room.level, m.position(), "sfx.typewriter", 1);
            for (int i = 0; i < 2; i++) {
                JsonObject a = moves.get(r.nextInt(moves.size()));
                room.later(2 + i * 60, () -> {
                    if (m.isAlive()) m.perform(a, t);
                });
            }
            room.later(130, () -> m.look(null));
        });
    }

    private static void cuts(NightShift.Room room, Vec3 at, double yaw) {
        Vec3 d = Vec3.directionFromRotation(0, (float) yaw), side = new Vec3(-d.z, 0, d.x);
        for (int i = -2; i <= 2; i++) room.line(new Vec3(at.x, room.floor, at.z).add(side.scale(i * 5.5)).subtract(d.scale(20)), yaw, 40, 2.2, 26, 0x4A4A52, 1.2, null);
        room.later(26, () -> sound(room.level, at, "sfx.paper", .7f));
    }
}
