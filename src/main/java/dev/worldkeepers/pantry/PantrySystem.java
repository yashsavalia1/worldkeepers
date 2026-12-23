package dev.worldkeepers.pantry;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ui.Feats;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;

/** Things that are used up, thrown, opened, blown, eaten or poured. This class keeps the rules, the others hold the things. */
public final class PantrySystem {
    public static final String NS = "pantry:";
    static final int GOLD = 0xFFD24A, RED = 0xFF5A48, BLUE = 0x7FC4FF, WHITE = 0xFFFFFF, VIOLET = 0xB98CFF, GREEN = 0x9BE05A;
    /** Whatever belongs to a running effect wears this. Found again without one after a crash, it goes. */
    private static final String GUEST = "wk_pantry", HELD = "wk_pantry_held", HIDDEN = "wk_pantry_hidden";

    interface Use {
        /** at: the block that was clicked, or null. False costs nothing. */
        boolean go(ServerPlayer p, ItemStack s, BlockPos at);
    }

    /** rest: ticks until the next one. spent: one is used up. */
    public record Kind(String id, int rest, boolean spent, Use use) {
        public Item item() {
            return BuiltInRegistries.ITEM.get(ResourceLocation.parse(NS + id));
        }
    }

    /** Something that is true for a player for a while. Its attribute changes are never saved. */
    private static final class Form {
        int left;
        Consumer<ServerPlayer> tick, end;
        List<Holder<Attribute>> mods = new ArrayList<>();
    }

    private static final class Hold {
        int left, third = 1;
        boolean ai, hidden;
    }

    public static final Map<String, Kind> ALL = new LinkedHashMap<>();
    /** Factors on every rest, for belts. */
    public static final List<ToDoubleFunction<ServerPlayer>> REST = new ArrayList<>();
    /** Ticks no belt, badge or meal can shorten: what undoes damage would otherwise undo all of it. */
    static final Map<String, Integer> LEAST = Map.of("ten_ago", 500, "statue_syrup", 300, "tea_for_two", 300);
    private static final Map<Entity, Integer> GUESTS = new IdentityHashMap<>();
    private static final Map<Mob, Hold> HOLDS = new IdentityHashMap<>();
    private static final Map<UUID, Map<String, Form>> FORMS = new HashMap<>();
    private static final Map<Entity, Integer> SPOKE = new WeakHashMap<>();

    private PantrySystem() {}

    public static void init() {
        Toys.init();
        Drinks.init();
        Papers.init();
        Gadgets.init();
        House.init();
        Foods.init();
        Finds.init();
        Quick.init();
        Hooks.onSignal((p, id, n) -> {
            if (id.equals("pantry:finish")) finish(p);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            guests();
            holds();
            for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) {
                forms(p);
                Papers.owe(p);
            }
        });
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e.getTags().contains(GUEST) && !GUESTS.containsKey(e)) Sched.in(1, e::discard);
            if (e instanceof Mob m && m.getTags().contains(HELD) && !HOLDS.containsKey(m)) free(m);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> clear(h.player));
        // The next place may be lower than a giant. A meal goes along.
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> {
            for (String id : List.of("giant", "mouse", "moon", "statue")) unform(p, id, true);
            Drinks.forget(p);
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> clear(old));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            HOLDS.keySet().forEach(PantrySystem::free);
            HOLDS.clear();
            GUESTS.keySet().forEach(Entity::discard);
            GUESTS.clear();
            FORMS.clear();
        });
    }

    // ---- what an item is

    static void add(String id, int rest, boolean spent, Use use) {
        Kind k = new Kind(id, rest, spent, use);
        ALL.put(id, k);
        Hooks.use(NS + id, (p, level, pos, s) -> go(k, p, pos, s));
    }

    /** Used up. */
    static void once(String id, int rest, Use use) {
        add(id, rest, true, use);
    }

    /** Stays. */
    static void tool(String id, int rest, Use use) {
        add(id, rest, false, use);
    }

    /** For the tooltip: what a right click does with it, when it is not simply used. */
    static final Map<String, String> HOW = new HashMap<>(Map.of(
            "excuse_note", "Works by itself while you carry it.",
            "pocket_cage", "Right click throws it.",
            "zipline_kit", "Right click a block, then a second one.",
            "block_paint", "Right click a block paints it.",
            "copy_stamp", "Crouch and right click two corners. Then right click prints."));

    /** Thrown in an arc, does its thing where it lands. */
    static void toss(String id, int rest, int color, BiConsumer<ServerPlayer, Vec3> land) {
        HOW.put(id, "Right click throws it.");
        once(id, rest, (p, s, pos) -> {
            throwing(p, s, color, (shot, e) -> {}, land);
            return true;
        });
    }

    static Shot throwing(ServerPlayer p, ItemStack s, int color, BiConsumer<Shot, LivingEntity> hit, BiConsumer<ServerPlayer, Vec3> land) {
        Shot b = Blows.shot(p, s, Shot.ITEM, color, .75f, .5f, 1.15f, 0);
        b.item(s.copyWithCount(1));
        b.gravity(.034f);
        b.life = 80;
        b.onHit = hit;
        b.onEnd = (x, at) -> {
            ServerPlayer o = x.owner();
            if (o != null) land.accept(o, at);
        };
        Blows.fly(p, s, b);
        sound(p, "sfx.whoosh", .8f, 1.3f);
        return b;
    }

    static boolean go(Kind k, ServerPlayer p, BlockPos pos, ItemStack s) {
        Item item = s.getItem();
        if (s.isEmpty() || p.isSpectator() || p.getCooldowns().isOnCooldown(item)) return false;
        if (!k.use.go(p, s, pos)) return false;
        p.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        if (k.spent) spend(p, s);
        double rest = finished(s) ? Math.max(100, k.rest) * 3 : k.rest;
        for (var f : REST) rest *= f.applyAsDouble(p);
        rest = Math.max(rest, LEAST.getOrDefault(k.id, 0));
        if (rest >= 1) p.getCooldowns().addCooldown(item, (int) rest);
        CompoundTag used = mine(p, "used");
        if (!used.getBoolean(k.id)) {
            used.putBoolean(k.id, true);
            Feats.reach(p, "pantry:full_pantry", used.size());
        }
        Hooks.signal(p, "pantry:used");
        return true;
    }

    /** Half done, so it works once. A few come finished. */
    static void spend(ServerPlayer p, ItemStack s) {
        if (!finished(s)) s.consume(1, p);
    }

    public static boolean finished(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBoolean("finished");
    }

    /** What pays out would pay for ever. */
    private static final Set<String> NEVER = Set.of("lottery_ticket", "treasure_map", "back_pay", "merchant_bell");

    /** Pell takes three halves and twelve marks for a whole one. */
    private static void finish(ServerPlayer p) {
        ItemStack s = p.getMainHandItem();
        Kind k = Quick.ours(s) ? ALL.get(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath()) : null;
        Item coin = stack("worldkeepers:coin", 1).getItem();
        String why = k == null || finished(s) || !k.spent && !Set.of("zipline_kit", "recall_chalk").contains(k.id) ? "Quickly looks at your hand. \"Hold the thing you want finished.\""
                : NEVER.contains(k.id) ? "\"Not that one. I have a family to feed.\"" : s.has(DataComponents.CUSTOM_DATA) ? "\"There is somebody in there.\"" : s.getCount() < 3 ? "\"Three of them, please. The Workshop uses the best parts.\""
                : p.getInventory().countItem(coin) < 12 ? "\"Twelve marks. The Workshop has to eat. Some of it does.\"" : null;
        if (why != null) {
            no(p, why);
            return;
        }
        s.shrink(3);
        p.getInventory().clearOrCountMatchingItems(x -> x.is(coin), 12, p.inventoryMenu.getCraftSlots());
        give(p, whole(k.id));
        sound(p, "sfx.forge_done", 1, 1.2f);
        word(p.serverLevel(), top(p), "FINISHED!", GOLD, 1.8f);
    }

    public static ItemStack whole(String id) {
        ItemStack s = stack(id, 1);
        CompoundTag t = new CompoundTag();
        t.putBoolean("finished", true);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        s.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        s.set(DataComponents.MAX_STACK_SIZE, 1);
        s.set(DataComponents.ITEM_NAME, Component.empty().append(s.getItem().getDescription()).append(", Finished").withColor(GOLD));
        return s;
    }

    /** What the pantry remembers about a player. */
    static CompoundTag mine(ServerPlayer p, String key) {
        CompoundTag t = Keeper.of(p).sub("pantry");
        if (!t.contains(key, 10)) t.put(key, new CompoundTag());
        return t.getCompound(key);
    }

    static long now(ServerPlayer p) {
        return p.server.overworld().getGameTime();
    }

    /** A good hit for what this player carries, and never far below what the world asks for. */
    static float power(ServerPlayer p) {
        double best = Balance.weapon(Balance.tier(Content.integer(Content.world(Worldkeepers.ns(p.level())), "act", 0))) * .6;
        for (ItemStack s : p.getInventory().items) if (s.getItem() instanceof Weapon) best = Math.max(best, CombatSystem.damage(s));
        return (float) best;
    }

    // ---- words, sounds, light

    static void tell(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    static boolean no(ServerPlayer p, String why) {
        tell(p, why);
        sound(p, "sfx.deny", .7f, 1);
        return false;
    }

    static void sound(ServerPlayer p, String id, float volume, float pitch) {
        sound(p.serverLevel(), p.position(), id, volume, pitch);
    }

    static void sound(ServerLevel level, Vec3 at, String id, float volume, float pitch) {
        Fx.sound(level, at, Sounds.get(id), volume, pitch);
    }

    static void word(ServerLevel level, Vec3 at, String text, int color, float scale) {
        Fx.popup(level, at, text, color, scale);
    }

    static void puff(ServerLevel level, Vec3 at, ParticleOptions what, int n, double spread, double speed) {
        level.sendParticles(what, at.x, at.y, at.z, n, spread, spread, spread, speed);
    }

    /** Around the feet and outward, so that whoever did it still sees something. */
    static void halo(ServerPlayer p, ParticleOptions what, int n) {
        double r = .5 + p.getBbWidth() * .8;
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n, x = Math.cos(a), z = Math.sin(a);
            p.serverLevel().sendParticles(what, p.getX() + x * r, p.getY() + .1, p.getZ() + z * r, 0, x, .3, z, .08);
        }
    }

    static Vec3 mid(Entity e) {
        return e.getBoundingBox().getCenter();
    }

    static Vec3 top(Entity e) {
        return e.position().add(0, e.getBbHeight() + .4, 0);
    }

    static Vec3 flat(Vec3 v) {
        Vec3 f = new Vec3(v.x, 0, v.z);
        return f.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : f.normalize();
    }

    /** Bosses do not do silly things. They say so, and that costs them a moment. */
    static boolean big(LivingEntity e, String line) {
        boolean big = e instanceof WkMob w && !w.kind().equals("mob") || e instanceof EnderDragon || e instanceof WitherBoss;
        if (big && line != null && e instanceof WkMob w && e.tickCount - SPOKE.getOrDefault(e, -999) > 80) {
            SPOKE.put(e, e.tickCount);
            w.say(line);
            w.stagger(24);
        }
        return big;
    }

    // ---- entities that belong to an effect

    /** Joins the world for so many ticks and is never saved for good. */
    static <E extends Entity> E guest(ServerLevel level, E e, int life) {
        e.addTag(GUEST);
        GUESTS.put(e, life);
        level.addFreshEntity(e);
        return e;
    }

    /** For guests that belong to a form: gone as soon as nobody says this any more, whatever ended the form. */
    static void stay(Entity e) {
        if (e != null && GUESTS.containsKey(e)) GUESTS.put(e, 3);
    }

    static void leave(Entity e) {
        if (e != null && GUESTS.containsKey(e)) GUESTS.put(e, 0);
    }

    /** A block that is only looked at. at: middle of its foot. glow: outline through walls, or -1. */
    static Entity show(ServerLevel level, Vec3 at, BlockState state, float scale, int life, int glow) {
        CompoundTag t = new CompoundTag(), move = new CompoundTag();
        t.putString("id", "minecraft:block_display");
        t.put("block_state", NbtUtils.writeBlockState(state));
        move.put("translation", floats(-scale / 2, 0, -scale / 2));
        move.put("scale", floats(scale, scale, scale));
        move.put("left_rotation", floats(0, 0, 0, 1));
        move.put("right_rotation", floats(0, 0, 0, 1));
        t.put("transformation", move);
        t.putInt("teleport_duration", 2);
        if (glow >= 0) {
            t.putBoolean("Glowing", true);
            t.putInt("glow_color_override", glow);
        }
        Entity e = EntityType.loadEntityRecursive(t, level, x -> {
            x.moveTo(at.x, at.y, at.z, 0, 0);
            return x;
        });
        return e == null ? null : guest(level, e, life);
    }

    static ListTag floats(float... values) {
        ListTag l = new ListTag();
        for (float v : values) l.add(FloatTag.valueOf(v));
        return l;
    }

    private static void guests() {
        for (Entity e : List.copyOf(GUESTS.keySet())) {
            int left = GUESTS.get(e) - 1;
            if (e.isRemoved() || left < 0) {
                GUESTS.remove(e);
                if (!e.isRemoved()) {
                    if (e.level() instanceof ServerLevel l && !(e instanceof Display)) puff(l, mid(e), ParticleTypes.POOF, 6, .2, .03);
                    e.discard();
                }
            } else GUESTS.put(e, left);
        }
    }

    /** An ally with any body: "mob:ns:id", "type:minecraft:x" or "player:uuid". */
    static Helper helper(ServerPlayer p, Vec3 at, String look, int life, float health, float power) {
        Helper h = new Helper(p, at);
        h.look(look);
        h.life = life;
        h.power = power;
        h.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.min(1000, health));
        h.setHealth(health);
        p.level().addFreshEntity(h);
        return h;
    }

    // ---- creatures that are held

    /** Slows a creature to one tick in {@code third}, 0 stops it. hide: it cannot be seen meanwhile. */
    static void hold(Mob m, int ticks, int third, boolean hide) {
        Hold h = HOLDS.get(m);
        if (h == null) {
            h = new Hold();
            h.ai = !m.isNoAi();
            HOLDS.put(m, h);
            m.addTag(HELD);
            if (h.ai) m.addTag(HELD + "_ai");
        }
        h.left = Math.max(h.left, ticks);
        h.third = third;
        if (hide && !m.isInvisible()) {
            h.hidden = true;
            m.addTag(HIDDEN);
            m.setInvisible(true);
            m.setSilent(true);
        }
    }

    static void release(Mob m) {
        Hold h = HOLDS.get(m);
        if (h != null) h.left = 0;
    }

    static boolean held(Mob m) {
        return HOLDS.containsKey(m);
    }

    static void free(Mob m) {
        if (m.removeTag(HELD + "_ai")) m.setNoAi(false);
        if (m.removeTag(HIDDEN)) {
            m.setInvisible(false);
            m.setSilent(false);
        }
        m.removeTag(HELD);
    }

    private static void holds() {
        for (Mob m : List.copyOf(HOLDS.keySet())) {
            Hold h = HOLDS.get(m);
            if (m.isRemoved() || !m.isAlive() || --h.left <= 0) {
                HOLDS.remove(m);
                free(m);
            } else if (h.ai) m.setNoAi(h.third == 0 || h.left % h.third != 0);
        }
    }

    // ---- what a player is for a while

    /** mods: attribute, amount, operation, again and again. */
    @SuppressWarnings("unchecked")
    static void form(ServerPlayer p, String id, int ticks, Consumer<ServerPlayer> tick, Consumer<ServerPlayer> end, Object... mods) {
        unform(p, id, false);
        Form f = new Form();
        f.left = ticks;
        f.tick = tick;
        f.end = end;
        for (int i = 0; i < mods.length; i += 3) {
            Holder<Attribute> a = (Holder<Attribute>) mods[i];
            AttributeInstance at = p.getAttribute(a);
            if (at == null) continue;
            at.addOrUpdateTransientModifier(new AttributeModifier(ResourceLocation.fromNamespaceAndPath("pantry", id), ((Number) mods[i + 1]).doubleValue(), (AttributeModifier.Operation) mods[i + 2]));
            f.mods.add(a);
        }
        FORMS.computeIfAbsent(p.getUUID(), k -> new LinkedHashMap<>()).put(id, f);
        p.refreshDimensions();
    }

    static boolean is(ServerPlayer p, String id) {
        return FORMS.getOrDefault(p.getUUID(), Map.of()).containsKey(id);
    }

    static void unform(ServerPlayer p, String id, boolean ended) {
        Map<String, Form> all = FORMS.get(p.getUUID());
        Form f = all == null ? null : all.remove(id);
        if (f == null) return;
        if (all.isEmpty()) FORMS.remove(p.getUUID());
        for (Holder<Attribute> a : f.mods) if (p.getAttribute(a) != null) p.getAttribute(a).removeModifier(ResourceLocation.fromNamespaceAndPath("pantry", id));
        p.setHealth(Math.min(p.getHealth(), p.getMaxHealth()));
        p.refreshDimensions();
        if (ended && f.end != null) f.end.accept(p);
    }

    /** Everything back to normal, at once. */
    static void clear(ServerPlayer p) {
        for (String id : List.copyOf(FORMS.getOrDefault(p.getUUID(), Map.of()).keySet())) unform(p, id, false);
        FORMS.remove(p.getUUID());
        Drinks.forget(p);
        Foods.forget(p);
    }

    /** What is still running, for the tests. Empty when everything is as it was. */
    public static String leftovers(ServerPlayer p) {
        String s = "";
        if (!GUESTS.isEmpty()) s += " guests " + GUESTS.keySet().stream().map(e -> e.getType().toShortString()).distinct().toList();
        if (!HOLDS.isEmpty()) s += " held " + HOLDS.size();
        if (FORMS.containsKey(p.getUUID())) s += " forms " + FORMS.get(p.getUUID()).keySet();
        s += Temp.left(p.server);
        for (AttributeInstance a : p.getAttributes().getSyncableAttributes()) for (AttributeModifier m : a.getModifiers()) if (m.id().getNamespace().equals("pantry")) s += " " + m.id();
        return s;
    }

    /** Takes back every lent block at once, wherever it is, for the tests. */
    public static void sweep(net.minecraft.server.MinecraftServer server) {
        Temp.end(server, Long.MAX_VALUE, true);
    }

    /** What is written down about a player's house, for the tests. */
    public static CompoundTag house(ServerPlayer p) {
        return Temp.of(p.server).houses.getOrDefault(p.getUUID(), new CompoundTag());
    }

    /** What a restart does to everything written down, for the tests. */
    public static void reread(net.minecraft.server.MinecraftServer server) {
        Temp.of(server).reread(server.registryAccess());
    }

    private static void forms(ServerPlayer p) {
        Map<String, Form> all = FORMS.get(p.getUUID());
        if (all == null) return;
        if (!p.isAlive()) {
            clear(p);
            return;
        }
        for (String id : List.copyOf(all.keySet())) {
            Form f = all.get(id);
            if (f == null) continue;
            if (--f.left <= 0) {
                // Nobody grows inside a mouse hole.
                if (id.equals("mouse") && !room(p, 1)) {
                    f.left = 10;
                    tell(p, "Too tight to be your size here. Come out first.");
                } else unform(p, id, true);
            } else if (f.tick != null) f.tick.accept(p);
        }
    }

    /** Would the player fit here at this size? */
    static boolean room(ServerPlayer p, double scale) {
        double w = .6 * scale / 2 - .02, h = 1.8 * scale;
        return p.level().noCollision(p, new net.minecraft.world.phys.AABB(p.getX() - w, p.getY() + .01, p.getZ() - w, p.getX() + w, p.getY() + h, p.getZ() + w));
    }

    static ItemStack stack(String id, int n) {
        return BlockSystem.stack((id.contains(":") ? id : NS + id) + "*" + n);
    }

    /** Into the pack, or to the feet. */
    static void give(ServerPlayer p, ItemStack s) {
        // Knows about full packs, dead bodies and shifts.
        dev.worldkeepers.story.StorySystem.give(p, s);
    }
}
