package dev.worldkeepers.combat;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What the former owner left in a found weapon or piece of armour: a habit, a repair. {@link #roll} puts them on, {@link #of} reads them. */
public final class Quirks {
    /** fits: weapon, melee, shots or armour. rarity 1 to 3. world: whose duty it belongs to, things from there have it more often. */
    public record Quirk(String id, String note, String text, int rarity, String fits, String world) {
        boolean on(ItemStack s) {
            if (s.getItem() instanceof Armour.Piece) return fits.equals("armour");
            if (!(s.getItem() instanceof Weapon w)) return false;
            return fits.equals("weapon") || fits.equals("melee") && w.type.blade() || fits.equals("shots") && (w.type.bow() || w.type == Type.CANNON || w.type == Type.THROWING || w.type == Type.STAFF || w.type == Type.SPELLBOOK);
        }
    }

    /** Nothing, one, two, three quirks, relic. */
    public static final int[] COLORS = {0xE8E4DA, 0x8FE07A, 0x6FB4FF, 0xD08CFF, 0xFFB347};
    public static final Map<String, Quirk> ALL = new LinkedHashMap<>();
    private static final ResourceLocation SIZE = Worldkeepers.id("quirk_size");

    static {
        add("burst", "Packed with powder", "What you kill explodes.", 2, "weapon", "buried_sun");
        add("ember", "Kept by the stove", "Hits set them on fire.", 1, "weapon", "buried_sun");
        add("frost", "Left out all winter", "Every fourth hit freezes them where they stand.", 1, "weapon", "buried_sun");
        add("gossip", "Handed round", "Nine owners, and all of them talked. Every hit is passed on to the next one nearby.", 2, "weapon", "last_migration");
        add("restless", "Paid by the piece", "Every hit makes the next one faster.", 2, "weapon", "last_migration");
        add("honk", "Fitted with a cart horn", "Every sixth hit honks. Everybody ahead is blown away.", 1, "weapon", "last_migration");
        add("wave", "Made for longer arms", "The third hit flies on for twelve blocks.", 3, "melee", "last_migration");
        add("cling", "Tied on with a long string", "Whoever you hit last cannot run away from you.", 1, "weapon", "last_migration");
        add("brood", "Woken too early", "After four quiet seconds the first hit counts triple.", 1, "weapon", "sleeping_kingdom");
        add("bounce", "Mended with a bed spring", "Heavy hits throw them up, and they come down on the others.", 1, "melee", "sleeping_kingdom");
        add("echo", "With an echo in the handle", "The last owner said everything twice. Every hit lands again a second later.", 2, "weapon", "bone_orchard");
        add("haunt", "Not quite given up", "Three of its owners are still about. They leave what you kill and look for the next one.", 3, "weapon", "bone_orchard");
        add("obsessed", "Still holding a grudge", "The first one you hit glows and takes more from you until it is gone.", 1, "weapon", "bone_orchard");
        add("magnet", "Weighed down with old nails", "Every fourth hit pulls everybody together.", 2, "weapon", "borrowed_moon");
        add("belittle", "Owned by a schoolteacher", "Every fourth hit makes them small and weak for six seconds.", 2, "weapon", "borrowed_moon");
        add("plunge", "Dropped from a great height", "Hit something while you fall, and the ground shakes. The higher, the harder.", 2, "melee", "borrowed_moon");
        add("floating", "Strung with drift silk", "Shooting in the air holds you up there.", 1, "shots", "borrowed_moon");
        add("thunder", "Out in every storm", "Every third hit calls lightning.", 3, "weapon", "seventh_expedition");
        add("dice", "Won at dice", "Every hit rolls one. One is poor, six is triple.", 1, "weapon", "seventh_expedition");
        add("greed", "Owed a lot of money", "Coins jump out of what you kill.", 1, "weapon", "seventh_expedition");
        add("ricochet", "Strung by a stone skipper", "Shots jump on to the next one, twice.", 3, "shots", "seventh_expedition");
        add("thirst", "Kept by a nurse", "Every fifth hit heals you.", 2, "weapon", "false_heaven");
        add("bloom", "Cut from green wood", "Flowers grow where something died. Stand in them and heal.", 2, "weapon", "false_heaven");
        add("rain", "Hung under a leaking roof", "A shot that hits brings five more down from above.", 3, "shots", "false_heaven");
        add("twin", "Carried by a night guard", "Heavy hits strike everybody behind you as well.", 2, "melee", "museum");
        add("final", "Never left a job half done", "Whoever has less than a seventh of their health left is done.", 3, "weapon", "workshop");
        add("splinter", "Glued together from three", "Shots that hit a wall break into three.", 1, "shots", "workshop");
        add("fame", "Used to an audience", "The more enemies are watching, the harder you hit.", 2, "weapon", "empty_throne");
        add("grow", "Cut for somebody bigger", "After a parry you fill it: huge for five seconds, and you hit harder.", 3, "armour", "borrowed_moon");
        add("prick", "With the pins left in", "Whoever hits you gets it back.", 1, "armour", "workshop");
        add("butter", "Worn by a cook", "One hit in seven slides off.", 2, "armour", "false_heaven");
        add("stubborn", "Never took no for an answer", "Once a fight a deadly hit leaves you one heart and throws everybody back.", 3, "armour", "seventh_expedition");
        add("spring", "Lined with a mattress", "Falling does not hurt you. It hurts whoever you land on.", 1, "armour", "sleeping_kingdom");
        add("magpie", "Full of deep pockets", "Things that lie around come to you.", 1, "armour", "last_migration");
        add("chill", "Never quite dried", "Enemies close to you are slow.", 1, "armour", "buried_sun");
        add("grudge", "Patched by a sore loser", "After you are hit, your next hit counts half as much again.", 1, "armour", "bone_orchard");
        add("cosy", "Knitted by somebody's aunt", "When nobody is fighting you, you heal quickly.", 1, "armour", "sleeping_kingdom");
        add("sensible", "Laced for running", "Badly hurt, you run faster.", 1, "armour", "last_migration");
        add("shadow", "Worn on the night round", "Sneak while nobody fights you, and nobody sees you.", 2, "armour", "museum");
        add("loud", "Worn by a town crier", "When you are hit, everybody near is blown back. Every eight seconds.", 2, "armour", "empty_throne");
        add("gleam", "Hung with little lamps", "Enemies glow through walls.", 1, "armour", "museum");
        add("fed", "A sandwich in every pocket", "What you beat keeps you fed.", 1, "armour", "false_heaven");
    }

    private Quirks() {}

    private static void add(String id, String note, String text, int rarity, String fits, String world) {
        ALL.put(id, new Quirk(id, note, text, rarity, fits, world));
    }

    // ---- on the item

    public static List<Quirk> of(ItemStack s) {
        return s.getOrDefault(CombatSystem.QUIRKS, List.<String>of()).stream().map(ALL::get).filter(Objects::nonNull).toList();
    }

    /** Gives a weapon or a piece of armour one to three new quirks and returns it. luck 0 is an ordinary find, 1 a good one, 2 a great one. */
    public static ItemStack roll(ItemStack s, RandomSource random, float luck) {
        List<Quirk> fit = new ArrayList<>(ALL.values().stream().filter(q -> q.on(s)).toList());
        if (fit.isEmpty()) return s;
        String from = BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace();
        float r = random.nextFloat() + luck * .2f;
        int n = r > .97f ? 3 : r > .72f ? 2 : 1;
        List<Quirk> got = new ArrayList<>();
        while (got.size() < n && !fit.isEmpty()) {
            float all = 0;
            for (Quirk q : fit) all += weight(q, luck, from);
            float at = random.nextFloat() * all;
            Quirk pick = fit.getLast();
            for (Quirk q : fit) if ((at -= weight(q, luck, from)) <= 0) {
                pick = q;
                break;
            }
            fit.remove(pick);
            got.add(pick);
        }
        got.sort(Comparator.comparingInt(q -> -q.rarity));
        s.set(CombatSystem.QUIRKS, got.stream().map(Quirk::id).toList());
        return s;
    }

    private static float weight(Quirk q, float luck, String from) {
        return (q.rarity == 1 ? 6 : q.rarity == 2 ? 3 + luck * 2 : 1 + luck * 2) * (q.world.equals(from) ? 5 : 1);
    }

    /** A finished find: a weapon, mostly for the player's class, or a piece of armour, of this world and act. quality 0 to 2. */
    public static ItemStack find(ServerPlayer p, String ns, int act, int quality) {
        RandomSource random = p.getRandom();
        String mine = Keeper.of(p).tag().getString("class");
        List<Weapon> arms = new ArrayList<>(CombatSystem.WEAPONS.entrySet().stream().filter(e -> !(e.getValue().family instanceof Relic) && e.getKey().startsWith(ns + ":")).map(Map.Entry::getValue).toList());
        List<Armour.Piece> pieces = Armour.ALL.entrySet().stream().filter(e -> e.getKey().startsWith(ns + ":")).map(Map.Entry::getValue).toList();
        if (arms.isEmpty()) arms.addAll(CombatSystem.WEAPONS.values().stream().filter(w -> w.family.home == 0 && !(w.family instanceof Relic)).toList());
        if (random.nextInt(4) > 0 && arms.stream().anyMatch(w -> w.type.owner.equals(mine))) arms.removeIf(w -> !w.type.owner.equals(mine));
        ItemStack s = new ItemStack(pieces.isEmpty() || random.nextInt(4) > 0 ? arms.get(random.nextInt(arms.size())) : pieces.get(random.nextInt(pieces.size())));
        s.set(CombatSystem.TIER, Math.max(CombatSystem.tier(s), Balance.tier(act)));
        return roll(s, random, quality);
    }

    /** 0 plain, 1 to 3 by the number of quirks, 4 relic. */
    public static int rarity(ItemStack s) {
        return s.getItem() instanceof Weapon w && w.family instanceof Relic ? 4 : Math.min(3, of(s).size());
    }

    /** Behind the name: the rarest of them. Relics keep their name. */
    static String note(ItemStack s) {
        List<Quirk> all = of(s);
        return all.isEmpty() || rarity(s) == 4 ? "" : ", " + Character.toLowerCase(all.getFirst().note.charAt(0)) + all.getFirst().note.substring(1);
    }

    static void lines(ItemStack s, List<Component> out) {
        for (Quirk q : of(s)) Tiered.wrap(out, q.note + ". " + q.text, COLORS[q.rarity]);
    }

    // ---- in the fight

    private static boolean has(ItemStack s, String id) {
        return s.getOrDefault(CombatSystem.QUIRKS, List.<String>of()).contains(id);
    }

    private static boolean wears(ServerPlayer p, String id) {
        for (ItemStack s : p.getInventory().armor) if (has(s, id)) return true;
        return false;
    }

    private static boolean nth(ServerPlayer p, String id, int n) {
        return Blows.count(p, "quirk_" + id, n) == n;
    }

    static float hit(ServerPlayer p, ItemStack s, LivingEntity t, float damage) {
        Fighter f = Fighter.of(p);
        if (has(s, "dice")) {
            int n = 1 + p.getRandom().nextInt(6);
            damage *= new float[]{.4f, .7f, 1, 1.2f, 1.6f, 3}[n - 1];
            if (n == 1 || n == 6) Strike.say(p, Strike.top(t), n + "!", n == 6 ? 0xFFE066 : 0x9A94A8, n == 6 ? 1.3f : .7f);
        }
        if (has(s, "brood") && f.now - f.hitAt > 80) {
            damage *= 3;
            Strike.say(p, Strike.top(t), "FINALLY", 0xD08CFF, 1);
        }
        if (has(s, "fame")) damage *= 1 + .1f * Math.min(6, Strike.around(p, p.position(), 12).size() - 1);
        if (has(s, "obsessed")) {
            if (!(f.bag.get("prey") instanceof LivingEntity prey) || !prey.isAlive() || prey.distanceTo(p) > 40) {
                f.bag.put("prey", t);
                Strike.effect(t, MobEffects.GLOWING, 1200, 0);
            }
            if (f.bag.get("prey") == t) damage *= 1.35f;
        }
        if (f.now < f.bag("grown", () -> 0L)) damage *= 1.4f;
        if (f.bag.remove("grudge") != null) damage *= 1.5f;
        return damage;
    }

    static void landed(ServerPlayer p, ItemStack s, LivingEntity t, float damage, boolean heavy) {
        if (of(s).isEmpty()) return;
        float good = CombatSystem.damage(s);
        Vec3 at = t.getBoundingBox().getCenter();
        if (has(s, "thunder") && nth(p, "thunder", 3)) {
            Vis.pillar(p.serverLevel(), t.position(), .7f, 14, 0xFFF3A0, 9);
            Strike.sound(p, at, SoundEvents.LIGHTNING_BOLT_IMPACT, .8f, 1.3f);
            for (LivingEntity e : Strike.around(p, t.position(), 2.5)) Strike.spell(p, e, good * .5f);
        }
        Fighter f = Fighter.of(p);
        // Once per swing, however many it hits.
        if (has(s, "twin") && heavy && !Objects.equals(f.bag.put("twin", f.now), f.now)) {
            Vis.slash(p.serverLevel(), p.getEyePosition().add(0, -.4, 0), p.getYRot() + 180, 0, 180, 3.4f, 170, 0x6FB4FF, 7);
            Vec3 look = Strike.flat(p.getLookAngle());
            for (LivingEntity e : Strike.around(p, p.position().add(0, 1, 0), 3.8)) if (e != t && look.dot(e.position().subtract(p.position())) < 0) Strike.hurt(p, e, good * 1.3f);
        }
        if (has(s, "plunge") && p.fallDistance > 1.5f) {
            float far = Math.min(12, p.fallDistance), r = 2.5f + far * .25f;
            p.fallDistance = 0;
            Vis.ring(p.serverLevel(), t.position().add(0, .1, 0), r + 1, 0x6FB4FF, 10);
            Strike.sound(p, at, SoundEvents.MACE_SMASH_GROUND_HEAVY, 1, .9f);
            Fx.shake(p.serverLevel(), at, 8, .8f, 8);
            for (LivingEntity e : Strike.around(p, t.position(), r)) {
                Strike.hurt(p, e, good * (.6f + far * .25f));
                Strike.push(e, new Vec3(0, .4, 0));
            }
        }
        if (has(s, "restless")) {
            var fast = p.getEffect(MobEffects.DIG_SPEED);
            Strike.effect(p, MobEffects.DIG_SPEED, 40, fast == null ? 0 : Math.min(5, fast.getAmplifier() + 1));
        }
        if (has(s, "cling") && Heavy.light(t)) f.bag.put("cling", t);
        if (has(s, "thirst") && nth(p, "thirst", 5)) {
            p.heal(3);
            Strike.puff(p, Strike.top(p), ParticleTypes.HEART, 2, .3, 0);
        }
        if (has(s, "frost") && nth(p, "frost", 4)) {
            Strike.stun(t, 32);
            Strike.puff(p, at, ParticleTypes.SNOWFLAKE, 26, .4, .05);
            Strike.sound(p, at, SoundEvents.PLAYER_HURT_FREEZE, 1, .8f);
        }
        if (has(s, "ember")) t.igniteForSeconds(4);
        if (has(s, "gossip")) for (LivingEntity e : Strike.around(p, at, 6)) if (e != t) {
            Vis.beam(p.serverLevel(), at, e.getBoundingBox().getCenter(), .1f, 0x9FE8FF, 5);
            Strike.spell(p, e, damage * .4f);
            break;
        }
        if (has(s, "bounce") && heavy && Heavy.light(t)) {
            Strike.push(t, new Vec3(0, .85, 0));
            Strike.later(p, 22, now -> {
                Vis.ring(now.serverLevel(), t.position().add(0, .1, 0), 3, 0x8FE07A, 8);
                Strike.around(now, t.position(), 3).forEach(e -> Strike.hurt(now, e, good * .8f));
            });
        }
        if (has(s, "magnet") && nth(p, "magnet", 4)) {
            Vis.ring(p.serverLevel(), t.position().add(0, .1, 0), 6, 0xFF6A6A, 8);
            for (LivingEntity e : Strike.around(p, at, 7)) if (e != t) Strike.push(e, t.position().subtract(e.position()).scale(.24).add(0, .15, 0));
        }
        if (has(s, "echo")) Strike.later(p, 18, now -> {
            if (t.isAlive() && Strike.spell(now, t, damage * .4f)) Vis.ring(now.serverLevel(), t.position().add(0, .8, 0), 1.2f, 0xBFD4FF, 5);
        });
        if (has(s, "honk") && nth(p, "honk", 6)) {
            Strike.say(p, p.getEyePosition().add(p.getLookAngle().scale(2)), "HONK!", 0xFFE066, 1.5f);
            Strike.sound(p, p.position(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(1).value(), .35f, 1.8f);
            for (LivingEntity e : Strike.cone(p, 7, 100)) Strike.push(e, Strike.flat(e.position().subtract(p.position())).scale(1.1).add(0, .35, 0));
        }
        if (has(s, "wave") && heavy) {
            Shot b = new Shot(p, Shot.FEATHER, ((Weapon) s.getItem()).family.bright, 1.4f);
            b.damage = good * .9f;
            b.real = false;
            b.pierce = 9;
            b.life = 9;
            b.seen.add(t);
            b.shoot(p.getLookAngle(), 1.4f);
            p.level().addFreshEntity(b);
        }
        if (has(s, "belittle") && nth(p, "belittle", 4) && Heavy.light(t)) {
            size(t, -.5);
            Strike.effect(t, MobEffects.WEAKNESS, 120, 1);
            Strike.say(p, Strike.top(t), "aw", 0xE8E4DA, .6f);
            Sched.in(120, () -> size(t, 0));
        }
        if (has(s, "final") && Heavy.light(t) && t.isAlive() && t.getHealth() < t.getMaxHealth() / 7) {
            Strike.say(p, Strike.top(t), "DONE.", 0xD08CFF, 1);
            Strike.hurt(p, t, t.getMaxHealth() * 4);
        }
    }

    /** share: added to the normal size. 0 puts it back. */
    private static void size(LivingEntity e, double share) {
        var scale = e.getAttribute(Attributes.SCALE);
        if (scale == null) return;
        scale.removeModifier(SIZE);
        if (share != 0) scale.addTransientModifier(new AttributeModifier(SIZE, share, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    static void shot(ServerPlayer owner, ItemStack s, Shot shot) {
        if (has(s, "floating") && !owner.onGround()) {
            Vec3 v = owner.getDeltaMovement();
            Fx.launch(owner, new Vec3(v.x, Math.max(v.y, .16), v.z));
            Strike.effect(owner, MobEffects.SLOW_FALLING, 14, 0);
        }
        if (has(s, "ricochet")) jump(shot, 2);
        if (has(s, "rain")) {
            var hit = shot.onHit;
            boolean[] once = new boolean[1];
            shot.onHit = (b, e) -> {
                hit.accept(b, e);
                ServerPlayer p = b.owner();
                if (p == null || once[0]) return;
                once[0] = true;
                for (int i = 0; i < 5; i++) {
                    Shot c = copy(p, b, .35f);
                    // The first one finds whoever was hit, the others those beside.
                    double wide = i == 0 ? 0 : 1.4;
                    c.setPos(e.position().add(Math.cos(i * 1.57) * wide, 9 + i, Math.sin(i * 1.57) * wide));
                    c.shoot(new Vec3(0, -1, 0), 1.3f);
                    // Through a low ceiling, but no further than the floor.
                    c.ghost = true;
                    c.life = 9 + i;
                    p.level().addFreshEntity(c);
                }
            };
        }
        if (!has(s, "splinter")) return;
        var before = shot.onEnd;
        shot.onEnd = (b, at) -> {
            before.accept(b, at);
            ServerPlayer p = b.owner();
            // Only at walls: a body or the end of its life is no wall.
            if (p == null || !b.seen.isEmpty() || b.life <= 0) return;
            Vec3 back = b.getDeltaMovement().normalize().scale(-1);
            for (int i = -1; i <= 1; i++) {
                Shot c = copy(p, b, .5f);
                c.setPos(at.add(back.scale(.3)));
                c.homing = Strike.nearest(p, at, 9);
                c.shoot(back.yRot(i * .7f).add(0, .15, 0), 1.2f);
                p.level().addFreshEntity(c);
            }
        };
    }

    /** A smaller one that sets nothing else off. */
    private static Shot copy(ServerPlayer p, Shot b, float share) {
        Shot c = new Shot(p, b.look(), b.color(), b.size() * .75f);
        c.item(b.item());
        c.kind = b.kind;
        c.damage = b.damage * share;
        c.real = false;
        c.life = 30;
        return c;
    }

    static void jump(Shot shot, int left) {
        var hit = shot.onHit;
        shot.onHit = (b, e) -> {
            hit.accept(b, e);
            ServerPlayer p = b.owner();
            LivingEntity next = p == null || left == 0 ? null : Strike.around(p, e.getBoundingBox().getCenter(), 9).stream().filter(x -> x != e && !b.seen.contains(x)).findFirst().orElse(null);
            if (next == null) return;
            Shot c = copy(p, b, .7f);
            c.seen.addAll(b.seen);
            c.homing = next;
            c.setPos(e.getBoundingBox().getCenter());
            c.shoot(next.getBoundingBox().getCenter().subtract(c.position()), 1.4f);
            jump(c, left - 1);
            p.level().addFreshEntity(c);
        };
    }

    static void kill(ServerPlayer p, LivingEntity dead) {
        if (wears(p, "fed")) p.getFoodData().eat(2, .6f);
        ItemStack s = p.getMainHandItem();
        if (of(s).isEmpty()) return;
        float good = CombatSystem.damage(s);
        Vec3 at = dead.getBoundingBox().getCenter();
        // Later, so that a row of them goes off one after another.
        if (has(s, "burst")) Strike.later(p, 4, now -> {
            Strike.puff(now, at, ParticleTypes.EXPLOSION, 2, .4, 0);
            Moves.burst(now, ((Weapon) s.getItem()).family, at, 3.2f, good * 1.2f, List.of());
        });
        if (has(s, "bloom")) Strike.going(p, dead.position(), 12, 10, (now, i) -> {
            Strike.puff(now, dead.position().add(0, .3, 0), ParticleTypes.CHERRY_LEAVES, 5, 1.1, 0);
            if (i % 4 == 0) Vis.disc(now.serverLevel(), dead.position().add(0, .06, 0), 2.6f, 0xFFB0D0, 42);
            Strike.friends(now, dead.position(), 2.8).forEach(o -> o.heal(1));
        });
        if (has(s, "greed") && p.getRandom().nextInt(3) > 0) {
            ItemEntity e = new ItemEntity(p.level(), at.x, at.y, at.z, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("worldkeepers:coin")), 1 + p.getRandom().nextInt(2)), 0, .4, 0);
            e.setDefaultPickUpDelay();
            p.level().addFreshEntity(e);
            Strike.sound(p, at, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.8f);
        }
        if (has(s, "haunt")) {
            List<LivingEntity> next = Strike.around(p, at, 14);
            next.remove(dead);
            for (int i = 0; i < 3 && !next.isEmpty(); i++) {
                Shot b = new Shot(p, Shot.ORB, 0xBFF5DC, .3f);
                b.damage = good * .7f;
                b.real = false;
                b.ghost = true;
                b.life = 50;
                b.setPos(at);
                b.homing = next.get(i % next.size());
                b.shoot(new Vec3(Math.cos(i * 2.1), 1.2, Math.sin(i * 2.1)), .7f);
                p.level().addFreshEntity(b);
            }
        }
    }

    static void parried(ServerPlayer p) {
        if (!wears(p, "grow")) return;
        Fighter f = Fighter.of(p);
        f.bag.put("grown", f.now + 100);
        // Under a low ceiling the head would end up in the stone.
        if (p.level().noCollision(p, p.getBoundingBox().inflate(.2, 0, .2).expandTowards(0, 1.2, 0))) size(p, .6);
        Strike.say(p, Strike.top(p), "BIGGER!", 0xD08CFF, 1.3f);
        Strike.sound(p, p.position(), SoundEvents.PUFFER_FISH_BLOW_UP, 1, .7f);
    }

    static boolean slips(ServerPlayer p) {
        if (!wears(p, "butter") || p.getRandom().nextInt(7) != 0) return false;
        Strike.say(p, Strike.top(p), "SLIP", 0xFFE8A0, .9f);
        return true;
    }

    static float hurt(ServerPlayer p, DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FALL) && wears(p, "spring")) {
            Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 4, 0x8FE07A, 9);
            Strike.sound(p, p.position(), SoundEvents.SLIME_BLOCK_FALL, 1, .7f);
            for (LivingEntity e : Strike.around(p, p.position(), 4)) {
                Strike.hurt(p, e, Math.min(40, amount * 2));
                Strike.push(e, new Vec3(0, .5, 0));
            }
            return 0;
        }
        if (!(source.getEntity() instanceof LivingEntity by) || by == p) return amount;
        Fighter f = Fighter.of(p);
        if (wears(p, "grudge")) f.bag.put("grudge", true);
        if (wears(p, "loud") && f.now >= f.bag("loud", () -> 0L)) {
            f.bag.put("loud", f.now + 160);
            Strike.say(p, Strike.top(p), "HEY!", 0x6FB4FF, 1.4f);
            Strike.sound(p, p.position(), SoundEvents.RAVAGER_ROAR, .5f, 1.7f);
            for (LivingEntity e : Strike.around(p, p.position(), 5)) Strike.push(e, Strike.flat(e.position().subtract(p.position())).scale(1).add(0, .3, 0));
        }
        if (wears(p, "prick") && by.distanceTo(p) < 6) Strike.hurt(p, by, p.getMainHandItem().getItem() instanceof Weapon ? CombatSystem.damage(p.getMainHandItem()) * .8f : 4);
        if (wears(p, "stubborn") && Armour.left(p, source, amount) >= p.getHealth() + p.getAbsorptionAmount() && f.once("stubborn")) {
            p.setHealth(2);
            Strike.say(p, Strike.top(p), "NO.", 0xFFFFFF, 1.8f);
            Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 7, 0xFFFFFF, 12);
            for (LivingEntity e : Strike.around(p, p.position(), 7)) Strike.push(e, Strike.flat(e.position().subtract(p.position())).scale(1.3).add(0, .4, 0));
            Strike.sound(p, p.position(), SoundEvents.TOTEM_USE, .7f, 1.2f);
            return 0;
        }
        return amount;
    }

    static void tick(ServerPlayer p, Fighter f) {
        if (f.bag.get("grown") instanceof Long until && (f.now >= until || !wears(p, "grow"))) {
            f.bag.remove("grown");
            size(p, 0);
        }
        if (f.now % 10 != 0) return;
        if (f.bag.get("grown") == null && p.getAttribute(Attributes.SCALE).hasModifier(SIZE)) size(p, 0);
        if (wears(p, "chill")) for (LivingEntity e : Strike.around(p, p.position(), 4)) {
            Strike.effect(e, MobEffects.MOVEMENT_SLOWDOWN, 25, 1);
            Strike.puff(p, e.position().add(0, .5, 0), ParticleTypes.SNOWFLAKE, 2, .3, 0);
        }
        if (f.bag.get("cling") instanceof LivingEntity e) {
            if (!e.isAlive() || e.level() != p.level() || e.distanceTo(p) > 28 || !has(p.getMainHandItem(), "cling")) f.bag.remove("cling");
            else if (e.distanceTo(p) > 7) {
                Vis.beam(p.serverLevel(), p.position().add(0, 1, 0), e.getBoundingBox().getCenter(), .06f, 0x8FE07A, 8);
                Strike.push(e, p.position().subtract(e.position()).normalize().scale(.8).add(0, .2, 0));
            }
        }
        if (wears(p, "gleam")) Strike.around(p, p.position(), 16).forEach(e -> Strike.effect(e, MobEffects.GLOWING, 25, 0));
        if (wears(p, "shadow") && p.isCrouching() && !f.fighting()) Strike.effect(p, MobEffects.INVISIBILITY, 25, 0);
        if (wears(p, "cosy") && !f.fighting()) p.heal(1);
        if (wears(p, "sensible") && p.getHealth() < p.getMaxHealth() * .4f) Strike.effect(p, MobEffects.MOVEMENT_SPEED, 25, 1);
        if (wears(p, "magpie")) for (ItemEntity e : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(9), e -> !e.hasPickUpDelay())) Fx.launch(e, p.position().add(0, .6, 0).subtract(e.position()).scale(.22).add(0, .1, 0));
    }
}
