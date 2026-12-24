package dev.worldkeepers.skills;

import dev.worldkeepers.core.Sched;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.skills.SkillNet.Act;
import dev.worldkeepers.skills.SkillNet.Bar;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Levels, points, classes and techniques. */
public final class SkillSystem {
    /** Powers of a world on the ability key while the player is in it. */
    public interface Extra {
        /** Asked once a second. Empty = nothing to add. */
        List<String> names(ServerPlayer p);

        void press(ServerPlayer p, int index);
    }

    private record Place(Level level, BlockPos pos) {}

    public static final EntityType<Knife> KNIFE = EntityType.Builder.<Knife>of(Knife::new, MobCategory.MISC).sized(.3f, .3f).clientTrackingRange(6).updateInterval(2).noSave().build("knife");
    public static final EntityType<Helper> HELPER = EntityType.Builder.<Helper>of(Helper::new, MobCategory.MISC).sized(.7f, .95f).clientTrackingRange(8).noSave().build("helper");
    /** Whether a player wears light armour, which brings techniques back a quarter faster. */
    public static java.util.function.Predicate<ServerPlayer> light = p -> false;
    static final Map<String, Extra> EXTRAS = new HashMap<>();
    private static final Map<UUID, Place> PRACTICE = new HashMap<>();
    private static final int DAY = 24000;

    private SkillSystem() {}

    public static void extra(String ns, Extra e) {
        EXTRAS.put(ns, e);
    }

    /** True while a technique deals its damage, so that effects of weapons do not multiply. */
    public static boolean inTechnique() {
        return Fight.inTechnique();
    }

    /** A weapon's own parry worked. Perfect Parry adds its part. */
    public static void parried(ServerPlayer p, net.minecraft.world.damagesource.DamageSource src, float amount) {
        if (Kit.of(p) instanceof Swordsman && src.getEntity() instanceof LivingEntity attacker) Swordsman.parried(p, Fight.state(p), attacker, amount);
    }

    /** A weapon or shield took a blow. The Bulwark lives on it. */
    public static void blocked(ServerPlayer p, net.minecraft.world.damagesource.DamageSource src, float amount) {
        if (Kit.of(p) != null) Kit.of(p).blocked(p, Fight.state(p), src.getEntity() instanceof LivingEntity attacker ? attacker : null, amount);
    }

    public static void init() {
        SkillNet.init();
        dev.worldkeepers.ride.Ride.init();
        Registry.register(BuiltInRegistries.ENTITY_TYPE, Worldkeepers.id("knife"), KNIFE);
        Registry.register(BuiltInRegistries.ENTITY_TYPE, Worldkeepers.id("helper"), HELPER);
        FabricDefaultAttributeRegistry.register(HELPER, Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1.1));

        ServerPlayNetworking.registerGlobalReceiver(Act.TYPE, (a, ctx) -> act(ctx.player(), a));
        Hooks.use("worldkeepers:class", (p, level, pos, stack) -> {
            practice(p, pos == null ? p.blockPosition() : pos);
            return true;
        });
        Hooks.onSignal((p, id, n) -> {
            if (id.startsWith("kill:") && !id.startsWith("kill:minecraft:")) killed(p, id.substring(5));
        });

        ServerLivingEntityEvents.ALLOW_DAMAGE.register(Fight::allow);
        ServerLivingEntityEvents.AFTER_DAMAGE.register(Fight::after);
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, src, amount) -> {
            if (!(e instanceof ServerPlayer p) || src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || !Fight.state(p).on("undying_rage")) return true;
            p.setHealth(1);
            Fight.word(p, p, "NOT YET!", Fight.RED, 1);
            return false;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
            Abilities.died(e, src.getEntity() instanceof LivingEntity l ? l : null);
            if (!(src.getEntity() instanceof ServerPlayer p) || e == p) return;
            Fight.killed(p, e);
            if (e instanceof Enemy && !(e instanceof WkMob)) addXp(p, worth(p, BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(), 2 + e.getMaxHealth() / 5));
        });
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e instanceof Projectile shot && !(e instanceof Knife) && shot.tickCount == 0 && shot.getOwner() instanceof ServerPlayer p && shot.distanceTo(p) < 6 && Kit.of(p) != null) Kit.of(p).shot(p, Fight.state(p), shot);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Fight.tickHeld();
            for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) if (p.isAlive() && !p.isSpectator()) tick(p);
        });
        ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> {
            Nodes.refresh(h.player);
            level(h.player);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> {
            Fight.leave(h.player);
            PRACTICE.remove(h.player.getUUID());
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> {
            Fight.leave(now);
            level(now);
            now.setHealth(now.getMaxHealth());
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> Fight.leave(p));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            Fight.clear();
            Abilities.clear();
            PRACTICE.clear();
        });

        // Marta holds out her book. Whoever has signed it does not need to.
        Hooks.doer("class", (p, arg) -> {
            if (Tree.of(Keeper.of(p).tag()) == null) practice(p, p.blockPosition());
        });

        AttackBlockCallback.EVENT.register((p, level, hand, pos, dir) -> {
            if (dreams(p)) return InteractionResult.FAIL;
            if (p instanceof ServerPlayer s && Fight.type(p.getItemInHand(hand)) != null) target(s, pos);
            return InteractionResult.PASS;
        });
        AttackEntityCallback.EVENT.register((p, level, hand, e, hit) -> dreams(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((p, level, hand, e, hit) -> dreams(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((p, level, hand, hit) -> dreams(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseItemCallback.EVENT.register((p, level, hand) -> dreams(p) ? InteractionResultHolder.fail(p.getItemInHand(hand)) : InteractionResultHolder.pass(ItemStack.EMPTY));
    }

    private static boolean dreams(Player p) {
        return p instanceof ServerPlayer s && Fight.state(s).on("nap");
    }

    /** A projectile of a player ends in a block. */
    public static void landed(ServerPlayer p, Projectile shot, Vec3 at, BlockPos pos) {
        if (shot instanceof Knife) return;
        target(p, pos);
        if (Kit.of(p) != null) Kit.of(p).landed(p, Fight.state(p), shot, at);
    }

    /** The first blow at a training target asks what the character wants to be. */
    private static void target(ServerPlayer p, BlockPos pos) {
        if (Tree.of(Keeper.of(p).tag()) != null) return;
        var block = p.level().getBlockState(pos).getBlock();
        JsonObject json = Content.get("blocks", BuiltInRegistries.BLOCK.getKey(block).toString());
        if (block == Blocks.TARGET || json != null && Content.str(json, "use", "").equals("worldkeepers:class")) practice(p, pos);
    }

    private static void practice(ServerPlayer p, BlockPos pos) {
        PRACTICE.put(p.getUUID(), new Place(p.level(), pos.immutable()));
        Keeper.of(p).sync();
        Fx.send(p, new Bar("open", "class", 0));
        // Whoever chose before anybody asked is done too.
        if (Tree.of(Keeper.of(p).tag()) != null) Hooks.signal(p, "worldkeepers:class_chosen");
    }

    /** Opens the page of the techniques, or of the classes for whoever has none. */
    public static void plan(ServerPlayer p) {
        practice(p, p.blockPosition());
    }

    public static void welcome(ServerPlayer p) {
        Fx.send(p, new Bar("open", "welcome", 0));
    }

    /** A sheet of paper on the right with a title and a few lines. */
    public static void paper(ServerPlayer p, String title, String text) {
        Fx.send(p, new Bar("paper", title + "\n" + text, 0));
    }

    /** What came with the class and how it is used, then the next step of the story with its light. */
    public static void card(ServerPlayer p, String clazz) {
        // Their client knows the class and the journal by then.
        Sched.in(5, () -> Fx.send(p, new Bar("card", clazz, 0)));
        Sched.in(40, () -> Fx.send(p, new Bar("next", "", 0)));
    }

    /** Says so to whoever wants to change something out in the country. */
    private static boolean away(ServerPlayer p) {
        if (practises(p)) return false;
        Fight.say(p, "Only at Marta's order book or a practice target.");
        return true;
    }

    private static boolean practises(ServerPlayer p) {
        Place at = PRACTICE.get(p.getUUID());
        return at != null && at.level == p.level() && at.pos.closerToCenterThan(p.position(), 16);
    }

    private static void tick(ServerPlayer p) {
        Fight.tick(p);
        State s = Fight.state(p);
        Abilities.tick(p, s);
        if (!s.on("road")) Fight.attribute(p, Attributes.STEP_HEIGHT, "road", 0, AttributeModifier.Operation.ADD_VALUE);
        Fight.attribute(p, Attributes.ATTACK_SPEED, "mastery", Nodes.has(p, "mastery1") && Fight.armed(p) ? .12 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        if (p.tickCount % 20 != 7) return;
        look(p);
        Extra e = EXTRAS.get(Worldkeepers.ns(p.level()));
        ListTag names = new ListTag();
        if (e != null) e.names(p).forEach(n -> names.add(StringTag.valueOf(n)));
        CompoundTag tag = Keeper.of(p).tag();
        if (names.equals(tag.getList("extra", 8))) return;
        tag.put("extra", names);
        Keeper.of(p).sync();
    }

    // Experience

    /** First visits: a world, a zone, a landmark. */
    private static void look(ServerPlayer p) {
        String ns = Worldkeepers.ns(p.level());
        if (ns.isEmpty()) return;
        first(p, "world:" + ns, 100);
        JsonObject zone = WorldSystem.zone(p.serverLevel(), p.blockPosition());
        if (zone != null) first(p, "zone:" + ns + ":" + Content.str(zone, "id", ""), 25);
        for (WorldSystem.Site site : WorldSystem.sites(p.server, ns)) if (site.box() != null && site.box().inflatedBy(4).isInside(p.blockPosition())) first(p, "site:" + site.id(), 40);
    }

    private static void first(ServerPlayer p, String key, int xp) {
        CompoundTag seen = Keeper.of(p).sub("seen");
        if (seen.getBoolean(key)) return;
        seen.putBoolean(key, true);
        addXp(p, xp);
    }

    private static void killed(ServerPlayer p, String id) {
        JsonObject mob = Content.get("mobs", id);
        if (mob == null) return;
        double act = 1 + Content.num(mob, "act", 0) * .35;
        addXp(p, switch (Content.str(mob, "kind", "mob")) {
            case "boss" -> worth(p, id, 90 * act);
            case "miniboss" -> worth(p, id, 35 * act);
            default -> worth(p, id, (3 + Content.num(mob, "hits", 5) * 2) * act);
        });
    }

    /** Three times as much for the first, a tenth less for each repeat, back to normal after a day. */
    private static int worth(ServerPlayer p, String id, double base) {
        CompoundTag kills = Keeper.of(p).sub("kills");
        long time = p.server.overworld().getGameTime();
        boolean fresh = !kills.contains(id);
        CompoundTag k = kills.getCompound(id);
        int n = time - k.getLong("t") > DAY ? 0 : k.getInt("n");
        if (n == 0) k.putLong("t", time);
        k.putInt("n", n + 1);
        kills.put(id, k);
        return (int) Math.max(1, Math.round(base * (fresh ? 3 : Math.max(.15, Math.pow(.9, n)))));
    }

    public static void addXp(ServerPlayer player, int amount) {
        CompoundTag tag = Keeper.of(player).tag();
        int level = Keeper.of(player).level();
        if (amount <= 0 || level >= Tree.MAX_LEVEL) return;
        int highest = player.server.getPlayerList().getPlayers().stream().mapToInt(o -> Keeper.of(o).level()).max().orElse(level);
        int xp = tag.getInt("xp") + (level < highest - 5 ? amount * 2 : amount), before = level;
        while (level < Tree.MAX_LEVEL && xp >= Tree.xpFor(level)) xp -= Tree.xpFor(level++);
        tag.putInt("xp", level >= Tree.MAX_LEVEL ? 0 : xp);
        tag.putInt("level", level);
        if (level > before) up(player, before, level);
        Keeper.of(player).sync();
    }

    private static void up(ServerPlayer p, int before, int now) {
        level(p);
        p.setHealth(p.getMaxHealth());
        var level = p.serverLevel();
        Fx.title(p, Component.literal("Level " + now).withColor(Fight.GOLD), Component.literal((now - before == 1 ? "One more point" : now - before + " more points") + (now / 2 > before / 2 ? ", and a little more heart" : "")), 4, 40, 14);
        Fx.flash(p, 0x55FFE08A, 12);
        Fx.shake(level, p.position(), 6, 1, 8);
        Fight.word(p, p, "LEVEL UP!", Fight.GOLD, 1.8f);
        Fight.sound(level, p.position(), SoundEvents.PLAYER_LEVELUP, 1, .8f);
        Fight.sound(level, p.position(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, .6f, 1.3f);
        // Low and wide: in first person it frames the view instead of covering it.
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + .2, p.getZ(), 24, .9, .1, .9, .2);
        for (int i = 0; i < 3; i++) {
            double r = 1.8 + i * .8;
            dev.worldkeepers.core.Sched.in(1 + i * 4, () -> Fx.ring(level, ParticleTypes.FIREWORK, p.position().add(0, .1, 0), r, 18));
        }
        for (LivingEntity e : Fight.foes(p, p.position(), 5)) Fight.away(e, p.position(), .9);
        Hooks.signal(p, "level:" + now);
    }

    /** Half a heart for every second level. */
    private static void level(ServerPlayer p) {
        p.getAttribute(Attributes.MAX_HEALTH).addOrReplacePermanentModifier(new AttributeModifier(Worldkeepers.id("level"), Keeper.of(p).level() / 2, AttributeModifier.Operation.ADD_VALUE));
    }

    /** One skill point from a source: boss, collect, class, story. The key makes sure it is given once. */
    public static void addPoint(ServerPlayer player, String source, String key) {
        Integer most = Tree.SOURCES.get(source);
        CompoundTag keys = Keeper.of(player).sub("pointkeys"), points = Keeper.of(player).sub("points");
        if (most == null || source.equals("level") || keys.getBoolean(source + ":" + key) || points.getInt(source) >= most) return;
        keys.putBoolean(source + ":" + key, true);
        points.putInt(source, points.getInt(source) + 1);
        Keeper.of(player).sync();
        Fight.word(player, player, "+1 POINT", Fight.GOLD, 1.3f);
        Fight.sound(player.level(), player.position(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, .5f, 1.6f);
        Fight.say(player, "A skill point. Spend it in your construction plan, key K.");
    }

    // What the client asks for

    static void act(ServerPlayer p, Act a) {
        if (p.isSpectator() || !p.isAlive()) return;
        Keeper k = Keeper.of(p);
        CompoundTag tag = k.tag();
        switch (a.what()) {
            case "slot" -> {
                String id = tag.getCompound("bar").getString("" + (a.n() & 3));
                if (!id.isEmpty()) cast(p, id, a.arg().equals("down"), false);
                else if (a.arg().equals("down")) Fight.say(p, Tree.of(tag) == null ? "No class yet. Marta, the smith in Firstmark, has the book." : "Nothing on this key yet. K opens your plan.");
                return;
            }
            case "ability" -> {
                Abilities.use(p);
                return;
            }
            case "welcomed" -> {
                Hooks.signal(p, "firstmark:welcomed");
                return;
            }
            case "pick" -> {
                if (Tree.ABILITIES.containsKey(a.arg()) && k.flag("ability_" + a.arg()) || a.arg().matches("extra:\\d")) tag.putString("ability", a.arg());
            }
            case "buy" -> {
                if (!buy(p, a.arg())) return;
            }
            case "undo" -> {
                if (away(p) || !Tree.loose(tag, a.arg())) return;
                tag.getCompound("tree").remove(a.arg());
                unbar(tag, a.arg());
                Kit.clean(p);
            }
            case "reset" -> {
                if (away(p)) return;
                handBack(p);
            }
            case "class" -> {
                if (Tree.of(tag) == null || !away(p)) choose(p, a.arg());
            }
            case "bar" -> {
                Tree.Clazz c = Tree.of(tag);
                Tree.Node n = c == null ? null : c.nodes().get(a.arg());
                if (!a.arg().isEmpty() && (n == null || !n.active() || !Tree.owns(tag, n.id()))) return;
                unbar(tag, a.arg());
                k.sub("bar").putString("" + (a.n() & 3), a.arg());
            }
            default -> {
                return;
            }
        }
        k.sync();
    }

    private static void unbar(CompoundTag tag, String id) {
        CompoundTag bar = tag.getCompound("bar");
        for (String slot : List.copyOf(bar.getAllKeys())) if (bar.getString(slot).equals(id)) bar.remove(slot);
    }

    static boolean buy(ServerPlayer p, String id) {
        Keeper k = Keeper.of(p);
        if (Tree.why(k.tag(), id) != null) return false;
        k.sub("tree").putBoolean(id, true);
        Kit.clean(p);
        Tree.Node n = Tree.of(k.tag()).nodes().get(id);
        CompoundTag bar = k.sub("bar");
        if (n.active()) for (int i = 0; i < 4; i++) if (bar.getString("" + i).isEmpty()) {
            bar.putString("" + i, id);
            break;
        }
        Fight.sound(p.level(), p.position(), n.kind() == Tree.Kind.SMALL ? SoundEvents.UI_STONECUTTER_TAKE_RESULT : SoundEvents.ENCHANTMENT_TABLE_USE, 1, 1.2f);
        Hooks.signal(p, "skill:" + id);
        return true;
    }

    private static void handBack(ServerPlayer p) {
        CompoundTag tag = Keeper.of(p).tag();
        Fight.leave(p);
        tag.remove("tree");
        tag.remove("bar");
        Kit.clean(p);
        Fight.sound(p.level(), p.position(), SoundEvents.BOOK_PAGE_TURN, 1, .7f);
    }

    /** All points come back when the class changes. */
    static void choose(ServerPlayer p, String id) {
        Tree.Clazz c = Tree.CLASSES.get(id);
        CompoundTag tag = Keeper.of(p).tag();
        if (c == null || tag.getString("class").equals(id)) return;
        handBack(p);
        tag.putString("class", id);
        Kit.clean(p);
        Fx.title(p, Component.literal(c.name()).withColor(c.color() & 0xFFFFFF), Component.literal(c.line()), 6, 50, 16);
        Fight.sound(p.level(), p.position(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, .7f, 1);
        Fx.ring(p.serverLevel(), ParticleTypes.END_ROD, p.position().add(0, .2, 0), 1.5, 30);
        Hooks.signal(p, "class");
        Hooks.signal(p, "class:" + id);
        Hooks.signal(p, "worldkeepers:class_chosen");
        Keeper.of(p).sync();
    }

    /** free: without asking for weapon and cooldown, for tests. */
    static boolean cast(ServerPlayer p, String id, boolean down, boolean free) {
        Kit kit = Kit.of(p);
        State s = Fight.state(p);
        if (kit == null || !Nodes.has(p, id) || s.on("nap")) return false;
        Tree.Clazz c = Tree.of(Keeper.of(p).tag());
        Tree.Node n = c.nodes().get(id);
        if (!n.active() || !down && !n.hold()) return false;
        if (down && !free) {
            if (!Fight.armed(p)) {
                Fight.say(p, n.name() + " needs a weapon of the " + c.name() + ": " + String.join(" or ", c.weapons()) + ".");
                return false;
            }
            if (s.on("cd:" + id) && !kit.pays(p, s, id)) {
                Fight.say(p, n.name() + ": " + (s.left("cd:" + id) / 20 + 1) + " seconds.");
                return false;
            }
        }
        int cd = kit.cast(p, s, id, down);
        if (cd == Kit.FAIL) {
            Fight.sound(p.level(), p.position(), SoundEvents.DISPENSER_FAIL, .5f, 1.3f);
            return false;
        }
        if (cd == Kit.HELD) return true;
        if (cd == Kit.OK) cd = n.cd();
        Fight.cool(p, id, light.test(p) ? cd * 4 / 5 : cd);
        Nodes.fire(p, "cast", s.target());
        Nodes.fire(p, "cast." + id, s.target());
        return true;
    }
}
