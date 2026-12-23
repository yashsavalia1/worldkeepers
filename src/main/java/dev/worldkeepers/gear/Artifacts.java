package dev.worldkeepers.gear;

import com.google.gson.JsonObject;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.combat.Accessories.Worn;
import dev.worldkeepers.combat.Armour;
import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Tiered;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.WkMob;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What accessories do, how they get better, where they come from and which two like each other. */
public final class Artifacts {
    public record Pair(String id, String name, String a, String b, String text, String hint) {}

    public static final List<Pair> PAIRS = new ArrayList<>();
    /** Section gear, kind artifact, by item id. */
    public static final Map<String, JsonObject> ABOUT = new LinkedHashMap<>();
    public static final int MOST = 5;
    private static final Map<String, Map<String, Double>> SOURCES = new HashMap<>();
    private static final Map<String, String> METAL = new HashMap<>();
    private static final String[] BY_ACT = {"workshop:tacksteel", "buried_sun:embersteel", "borrowed_moon:staple_iron", "false_heaven:bell_metal", "empty_throne:gilt_lead", "empty_throne:gilt_lead"};
    private static final Map<String, Integer> RARITY = Map.of("common", 0xC8CCD4, "fine", 0x7ED59A, "rare", 0x7FB4FF, "legendary", 0xFFB347);
    /** Blows that a blow of ours sets off do not set off more. */
    private static boolean busy;
    private static final Map<UUID, CompoundTag> MIND = new HashMap<>();

    private record Attr(String item, Holder<Attribute> what, AttributeModifier.Operation how, double base, double more) {}

    private static final List<Attr> ATTRS = new ArrayList<>();

    private interface Hit {
        float run(ServerPlayer p, int level, LivingEntity target, float damage);
    }

    private interface Hurt {
        float run(ServerPlayer p, int level, DamageSource source, float damage);
    }

    private interface Do {
        void run(ServerPlayer p, int level);
    }

    private interface Kill {
        void run(ServerPlayer p, int level, LivingEntity target);
    }

    private Artifacts() {}

    // ---- what others ask

    public static int level(ItemStack s) {
        return Math.clamp(s.getOrDefault(GearSystem.LEVEL, 0), 0, MOST);
    }

    /** Of what is worn, by effect id or item id. 0 as well if it is not worn. */
    public static int level(Player p, String id) {
        for (ItemStack s : Accessories.stacks(p)) if (s.getItem() instanceof Worn w && (w.effect.equals(id) || w.id.equals(id))) return level(s);
        return 0;
    }

    public static boolean worn(Player p, String item) {
        return Accessories.ids(p).contains(item);
    }

    /** The pairs that work now. Both sides. */
    public static List<Pair> pairs(Player p) {
        List<String> ids = Accessories.ids(p);
        return PAIRS.stream().filter(x -> ids.contains(x.a) && ids.contains(x.b)).toList();
    }

    private static boolean pair(Player p, String id) {
        return pairs(p).stream().anyMatch(x -> x.id.equals("toolbox:" + id));
    }

    /** Item ids of artifacts and tools this character had in hand or bag once. Both sides, on the client for the own character. */
    public static Set<String> found(Player p) {
        return Set.copyOf((p instanceof ServerPlayer s ? Keeper.of(s).sub("found") : Keeper.local.getCompound("found")).getAllKeys());
    }

    // ---- start

    static void init() {
        Content.each("families", (ns, f) -> {
            if (!Content.str(f, "metal", "").isEmpty()) METAL.putIfAbsent(ns, Content.str(f, "metal", ""));
        });
        Content.each("gear", (ns, g) -> {
            String id = Content.str(g, "id", "");
            if (Content.str(g, "kind", "").equals("pair")) PAIRS.add(new Pair(id, Content.str(g, "name", ""), Content.str(g, "a", ""), Content.str(g, "b", ""), Content.str(g, "text", ""), Content.str(g, "hint", "")));
            if (Content.str(g, "kind", "").equals("odd")) Odds.ALL.add(id);
            if (Content.str(g, "kind", "").equals("artifact")) {
                ABOUT.put(id, g);
                METAL.put(id, BY_ACT[Math.clamp(Content.integer(g, "act", 1), 0, 5)]);
            }
            if (!g.has("sources")) return;
            g.getAsJsonObject("sources").entrySet().forEach(e -> SOURCES.computeIfAbsent(e.getKey(), k -> new LinkedHashMap<>()).put(id, e.getValue().getAsDouble()));
        });
        effects();
        dev.worldkeepers.pantry.PantrySystem.REST.add(p -> worn(p, "toolbox:bandolier") ? .67 - .05 * level(p, "toolbox:bandolier") : 1);
        CombatSystem.MORE.add(p -> List.of(EVERY));
        Hooks.onSignal((p, id, n) -> {
            for (var e : SOURCES.getOrDefault(id, Map.of()).entrySet()) if (falls(p, e.getKey(), e.getValue())) give(p, e.getKey());
        });
        Hooks.use("toolbox:bench", (p, level, pos, stack) -> {
            polish(p, p.getMainHandItem());
            return true;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if ((p.tickCount + p.getId()) % 10 == 0) attributes(p);
                if ((p.tickCount + p.getId()) % 40 == 0) remember(p);
            }
        });
        AttackBlockCallback.EVENT.register((player, level, hand, pos, face) -> {
            if (player instanceof ServerPlayer p && !p.isShiftKeyDown() && worn(p, "toolbox:tool_belt")) toolBelt(p, level.getBlockState(pos));
            return InteractionResult.PASS;
        });
    }

    /** Certain the first time if the chance is 1, an eighth of the chance once one has it. */
    static boolean falls(ServerPlayer p, String id, double chance) {
        return p.getRandom().nextDouble() < (Keeper.of(p).sub("found").contains(id) ? chance / 8 : chance);
    }

    static void give(ServerPlayer p, String id) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
        if (item == Items.AIR) return;
        ItemStack s = new ItemStack(item);
        p.sendSystemMessage(Component.literal("Found: ").withStyle(ChatFormatting.GRAY).append(s.getDisplayName()));
        dev.worldkeepers.story.StorySystem.give(p, s);
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.secret"), .8f, 1.1f);
        Fx.popup(p.serverLevel(), p.position().add(0, 2.4, 0), item instanceof Worn ? "NEW ARTIFACT" : "NEW TOOL", RARITY.getOrDefault(rarity(id), 0xFFFFFF), 1.1f);
        remember(p);
    }

    private static void remember(ServerPlayer p) {
        CompoundTag f = Keeper.of(p).sub("found");
        int before = f.size();
        List<ItemStack> all = new ArrayList<>(Accessories.stacks(p));
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) all.add(p.getInventory().getItem(i));
        for (ItemStack s : all) if (s.getItem() instanceof Worn || s.getItem() instanceof ToolItem || Odds.ALL.contains(BuiltInRegistries.ITEM.getKey(s.getItem()).toString())) f.putBoolean(BuiltInRegistries.ITEM.getKey(s.getItem()).toString(), true);
        if (f.size() != before) Keeper.of(p).sync();
    }

    // ---- better

    static Item metal(Worn w) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(METAL.getOrDefault(w.id, METAL.getOrDefault(w.id.substring(0, w.id.indexOf(':')), BY_ACT[0]))));
    }

    static int price(int level) {
        return 3 + 2 * level;
    }

    /** One level more for metal, or for a second one of the same kind. The first click names the price, the second pays. */
    static boolean polish(ServerPlayer p, ItemStack s) {
        if (!(s.getItem() instanceof Worn w)) {
            Mechanics.say(p, "Hold a ring, amulet, belt or charm. It comes back shinier.");
            return false;
        }
        int level = level(s), price = price(level);
        if (level >= MOST) {
            Mechanics.say(p, "It cannot shine any more. It is a little embarrassed.");
            return false;
        }
        Inventory inv = p.getInventory();
        int twin = -1;
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i) != s && inv.getItem(i).is(w) && level(inv.getItem(i)) == 0) twin = i;
        Item metal = metal(w);
        CompoundTag mind = MIND.computeIfAbsent(p.getUUID(), k -> new CompoundTag());
        boolean sure = mind.getString("polish").equals(w.id) && p.level().getGameTime() - mind.getLong("polishAt") < 100;
        String cost = twin >= 0 ? "your second " + s.getHoverName().getString() : price + " " + new ItemStack(metal).getHoverName().getString();
        if (twin < 0 && inv.countItem(metal) < price) {
            Mechanics.say(p, "+" + (level + 1) + " needs " + cost + ", or a second one of these.");
            return false;
        }
        if (!sure) {
            mind.putString("polish", w.id);
            mind.putLong("polishAt", p.level().getGameTime());
            Mechanics.say(p, "+" + (level + 1) + " for " + cost + ". Click again.");
            return false;
        }
        if (twin >= 0) inv.setItem(twin, ItemStack.EMPTY);
        else inv.clearOrCountMatchingItems(x -> x.is(metal), price, p.inventoryMenu.getCraftSlots());
        s.set(GearSystem.LEVEL, level + 1);
        mind.remove("polish");
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.forge_hammer"), .8f, 1.5f);
        Fx.sound(p.level(), p.position(), SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1 + level * .15f);
        Fx.popup(p.serverLevel(), p.position().add(0, 2.4, 0), "+" + (level + 1), 0xFFE08A, 1.3f);
        p.serverLevel().sendParticles(ParticleTypes.WAX_ON, p.getX(), p.getY() + 1.2, p.getZ(), 20, .5, .5, .5, 0);
        return true;
    }

    // ---- words

    private static String rarity(String id) {
        return ABOUT.containsKey(id) ? Content.str(ABOUT.get(id), "rarity", "fine") : "rare";
    }

    public static Component name(Worn w, ItemStack s, Component plain) {
        int n = level(s);
        return Component.literal(plain.getString() + (n > 0 ? " +" + n : "")).withColor(RARITY.getOrDefault(rarity(w.id), 0xFFFFFF));
    }

    public static void tooltip(Worn w, ItemStack s, List<Component> out) {
        out.add(Component.literal(Character.toUpperCase(w.slot.charAt(0)) + w.slot.substring(1) + ", " + rarity(w.id) + ". Right click wears it.").withStyle(ChatFormatting.GRAY));
        JsonObject g = ABOUT.get(w.id);
        if (g != null) Tiered.wrap(out, Content.str(g, "story", ""), 0xB9B2A2);
        Tiered.wrap(out, g == null ? Content.str(w.json, "text", "") : Content.str(g, "does", ""), 0xFFE08A);
        int n = level(s);
        String all = "each level of anything you wear: 1% more damage, half a percent less harm";
        Tiered.wrap(out, n >= MOST ? "Finished. It cannot get better." : (g == null ? "" : Content.str(g, "up", "") + " ") + "At the polishing bench " + all + ".", 0x8EF0E4);
        for (Pair x : PAIRS) if (x.a.equals(w.id) || x.b.equals(w.id)) {
            // The tooltip has no player. Only the own character looks at it, on the client.
            List<String> ids = ownIds == null ? List.of() : ownIds.get();
            if (ids.contains(x.a) && ids.contains(x.b)) Tiered.wrap(out, x.name + ": " + x.text, 0xF3D98B);
            else Tiered.wrap(out, "\"" + x.hint + "\"", 0xB7A3CF);
        }
        if (g != null) Tiered.wrap(out, Content.str(g, "find", ""), 0x8C8C8C);
    }

    /** Set by the client. */
    public static java.util.function.Supplier<List<String>> ownIds;

    // ---- effects

    /** Every level of anything worn. */
    private static final Hooks.Effect EVERY = new Hooks.Effect() {
        private static int sum(ServerPlayer p) {
            return Accessories.stacks(p).stream().mapToInt(Artifacts::level).sum();
        }

        @Override
        public float hit(ServerPlayer p, LivingEntity target, float damage) {
            return damage * (1 + .01f * sum(p) + (pair(p, "two_tickets") ? .08f : 0));
        }

        @Override
        public float hurt(ServerPlayer p, DamageSource source, float damage) {
            return damage * (1 - .005f * sum(p) - (pair(p, "two_tickets") ? .08f : 0));
        }

        @Override
        public void tick(ServerPlayer p) {
            if (p.tickCount % 100 == 0 && pair(p, "picnic")) for (Player o : p.level().getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(8))) o.heal(1);
        }
    };

    private static void hit(String id, Hit h) {
        Hooks.effect("toolbox:" + id, new Hooks.Effect() {
            @Override
            public float hit(ServerPlayer p, LivingEntity target, float damage) {
                return busy ? damage : h.run(p, level(p, "toolbox:" + id), target, damage);
            }
        });
    }

    private static void hurt(String id, Hurt h) {
        Hooks.effect("toolbox:" + id, new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                return h.run(p, level(p, "toolbox:" + id), source, damage);
            }
        });
    }

    private static void tick(String id, Do d) {
        Hooks.effect("toolbox:" + id, new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                d.run(p, level(p, "toolbox:" + id));
            }
        });
    }

    private static void kill(String id, Kill k) {
        Hooks.effect("toolbox:" + id, new Hooks.Effect() {
            @Override
            public void kill(ServerPlayer p, LivingEntity target) {
                k.run(p, level(p, "toolbox:" + id), target);
            }
        });
    }

    private static void attr(String id, Holder<Attribute> what, AttributeModifier.Operation how, double base, double more) {
        ATTRS.add(new Attr("toolbox:" + id, what, how, base, more));
        Hooks.EFFECTS.putIfAbsent("toolbox:" + id, new Hooks.Effect() {});
    }

    static void leave(ServerPlayer p) {
        MIND.remove(p.getUUID());
    }

    private static CompoundTag mind(ServerPlayer p) {
        return MIND.computeIfAbsent(p.getUUID(), k -> new CompoundTag());
    }

    /** True, and then not again for this long. Shows on the item. */
    private static boolean ready(ServerPlayer p, String id, int ticks) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse("toolbox:" + id));
        if (p.getCooldowns().isOnCooldown(item)) return false;
        p.getCooldowns().addCooldown(item, ticks);
        return true;
    }

    private static void blow(ServerPlayer p, LivingEntity e, float damage) {
        busy = true;
        try {
            Blows.hurt(p, e, damage);
        } finally {
            busy = false;
        }
    }

    private static float power(ServerPlayer p) {
        return Math.max(4, Blows.power(p.getMainHandItem()));
    }

    /** Hurts and pushes everything around. */
    private static void burst(ServerPlayer p, Vec3 at, double r, float damage, int color, String word) {
        for (LivingEntity e : Blows.around(p, at, r)) {
            blow(p, e, damage);
            Blows.push(e, e.position().subtract(at).multiply(1, 0, 1).normalize().scale(.6).add(0, .35, 0));
        }
        Vis.ring(p.serverLevel(), at.add(0, .15, 0), (float) r, color, 14);
        Fx.shake(p.serverLevel(), at, 14, .7f, 8);
        if (!word.isEmpty()) Fx.popup(p.serverLevel(), at.add(0, 2, 0), word, color, 1.1f);
    }

    private static boolean still(ServerPlayer p) {
        return p.getKnownMovement().horizontalDistanceSqr() < 1e-4;
    }

    private static boolean ours(DamageSource s) {
        return s.getEntity() instanceof LivingEntity;
    }

    private static void effects() {
        var ADD = AttributeModifier.Operation.ADD_VALUE;
        var MUL = AttributeModifier.Operation.ADD_MULTIPLIED_BASE;

        // Rings
        hurt("tack_ring", (p, l, s, d) -> d * (1 - (.06f + .015f * l) * (still(p) ? 2 : 1)));
        attr("miners_ring", Attributes.BLOCK_BREAK_SPEED, MUL, .2, .08);
        attr("runners_ring", Attributes.MOVEMENT_SPEED, MUL, .08, .02);
        hit("runners_ring", (p, l, t, d) -> p.isSprinting() ? d * (1.2f + .04f * l) : d);
        hit("cinder_ring", (p, l, t, d) -> {
            boolean hot = t.getRemainingFireTicks() > 0;
            t.igniteForSeconds(3 + l);
            if (hot && t.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && pair(p, "weather") && ready(p, "cinder_ring", 60)) {
                Fx.sound(p.level(), t.position(), SoundEvents.FIRE_EXTINGUISH, 1, .8f);
                p.serverLevel().sendParticles(ParticleTypes.CLOUD, t.getX(), t.getY() + 1, t.getZ(), 30, 1, .5, 1, .05);
                burst(p, t.position(), 3.5, power(p) * .8f, 0xDDF3FF, "STEAM");
            }
            return hot ? d * (1.12f + .03f * l) : d;
        });
        hit("rime_ring", (p, l, t, d) -> {
            boolean cold = t.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
            Blows.effect(t, MobEffects.MOVEMENT_SLOWDOWN, 60, l >= 3 ? 2 : 1);
            p.serverLevel().sendParticles(ParticleTypes.SNOWFLAKE, t.getX(), t.getY() + 1, t.getZ(), 5, .3, .4, .3, .02);
            return cold ? d * (1.08f + .03f * l) : d;
        });
        Hooks.effect("toolbox:glass_ring", new Hooks.Effect() {
            @Override
            public float hit(ServerPlayer p, LivingEntity t, float d) {
                return d * (1.25f + .05f * level(p, "toolbox:glass_ring"));
            }

            @Override
            public float hurt(ServerPlayer p, DamageSource s, float d) {
                if (pair(p, "double_glazing")) return d;
                Fx.sound(p.level(), p.position(), SoundEvents.GLASS_BREAK, .4f, 1.6f);
                return d * 1.25f;
            }
        });
        hit("root_ring", (p, l, t, d) -> {
            // More than this per second and the ring alone wins every late boss fight.
            if (ready(p, "root_ring", 20)) p.heal(Blows.huge(t, power(p)) ? .05f + .01f * l : Math.min(1.5f + .3f * l, d * (.04f + .01f * l)));
            return d;
        });
        hit("gamblers_ring", (p, l, t, d) -> {
            float r = p.getRandom().nextFloat();
            if (r < .05f) {
                Blows.say(p, Blows.top(t), "snake eyes", 0x9A9A9A, .8f);
                return d * .5f;
            }
            if (r < .80f - .02f * l) return d;
            Blows.say(p, Blows.top(t), "SIX!", 0xFFD75E, 1.2f);
            Fx.sound(p.level(), t.position(), Sounds.get("sfx.ding"), .8f, 1.4f);
            return d * 2;
        });
        hit("last_signature", (p, l, t, d) -> {
            if (Blows.huge(t, power(p))) return d;
            double max = t instanceof WkMob mob ? mob.whole() : t.getMaxHealth();
            double left = t.getHealth() / t.getMaxHealth() * max;
            if (left - d > max * (.12f + .02f * l)) return d;
            Blows.say(p, Blows.top(t), "SIGNED", 0x2F5A46, 1.1f);
            Fx.sound(p.level(), t.position(), Sounds.get("sfx.stamp"), 1, 1);
            return Math.max(d, (float) (left * 4));
        });

        hurt("thorn_ring", (p, l, s, d) -> {
            if (!busy && s.getEntity() instanceof LivingEntity e && e.distanceTo(p) < 5 && Hooks.mayHurt(p, e)) {
                blow(p, e, power(p) * (.35f + .07f * l));
                Fx.sound(p.level(), e.position(), SoundEvents.THORNS_HIT, .6f, 1.2f);
            }
            return d;
        });
        hit("storm_ring", (p, l, t, d) -> {
            if (Blows.count(p, "storm", 6) != 6) return d;
            Vec3 from = Blows.top(t);
            int left = 3 + l / 2;
            for (LivingEntity e : Blows.around(p, t.position(), 7)) {
                if (e == t || left-- <= 0) continue;
                Vis.beam(p.serverLevel(), from, e.position().add(0, e.getBbHeight() / 2, 0), .12f, 0x9FD0FF, 8);
                blow(p, e, d * (.6f + .06f * l));
                from = e.position().add(0, e.getBbHeight() / 2, 0);
            }
            Fx.sound(p.level(), t.position(), Sounds.get("sfx.zap"), .9f, 1.2f);
            Blows.say(p, Blows.top(t), "KRZZT", 0x9FD0FF, 1);
            return d * 1.3f;
        });
        for (boolean alone : new boolean[]{true, false}) Hooks.effect(alone ? "toolbox:lonely_ring" : "toolbox:company_ring", new Hooks.Effect() {
            private final String id = alone ? "toolbox:lonely_ring" : "toolbox:company_ring";

            private boolean works(ServerPlayer p) {
                return pair(p, "complicated") || alone == (p.level().getNearestPlayer(p.getX(), p.getY(), p.getZ(), 20, o -> o != p && !o.isSpectator()) == null);
            }

            @Override
            public float hit(ServerPlayer p, LivingEntity t, float d) {
                return works(p) ? d * (1.12f + .025f * level(p, id)) : d;
            }

            @Override
            public float hurt(ServerPlayer p, DamageSource s, float d) {
                return works(p) ? d * .92f : d;
            }
        });

        // Amulets
        attr("nameless_locket", Attributes.MAX_HEALTH, ADD, 4, 1.2);
        hurt("slipped_second", (p, l, s, d) -> {
            if (!ours(s) || !ready(p, "slipped_second", 20 * (14 - 2 * l))) return d;
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.clock_tick"), 1, 1.6f);
            p.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 24, .4, .7, .4, .05);
            Blows.say(p, Blows.top(p), "a second ago", 0xBFD7E6, .9f);
            return 0;
        });
        hit("echo_locket", (p, l, t, d) -> {
            CompoundTag m = mind(p);
            m.putInt("echo", m.getInt("echo") + 1);
            if (m.getInt("echo") % 3 != 0) return d;
            float again = d * (.5f + .08f * l);
            Blows.later(p, 9, now -> {
                if (!t.isAlive() || t.level() != now.level()) return;
                t.invulnerableTime = 0;
                blow(now, t, again);
                Blows.say(now, Blows.top(t), "again", 0xBFD7E6, .9f);
                Fx.sound(now.level(), t.position(), Sounds.get("sfx.clock_tick"), .9f, .8f);
                Vis.ring(now.serverLevel(), t.position().add(0, .1, 0), 1.4f, 0xF6DFA0, 8);
            });
            return d;
        });
        hurt("second_sunrise", (p, l, s, d) -> {
            if (Armour.left(p, s, d) < p.getHealth() + p.getAbsorptionAmount() || s.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !ready(p, "second_sunrise", 20 * (420 - 45 * l))) return d;
            Blows.saved(p);
            p.setHealth(p.getMaxHealth() * .4f);
            p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200));
            Fx.flash(p, 0xFFC24A, 14);
            if (pair(p, "home_by_ten")) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 2));
            Fx.sound(p.level(), p.position(), SoundEvents.TOTEM_USE, .8f, 1.3f);
            p.serverLevel().sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 60, .6, .8, .6, .15);
            for (LivingEntity e : Blows.around(p, p.position(), 5)) e.igniteForSeconds(5);
            burst(p, p.position(), 5, power(p) * 2, 0xFFC24A, "GOOD MORNING");
            return 0;
        });
        kill("kings_yawn", (p, l, t) -> {
            if (!ready(p, "kings_yawn", 120)) return;
            List<LivingEntity> near = Blows.around(p, t.position(), 5 + l * .5);
            near.forEach(e -> Blows.stun(e, 30 + 6 * l));
            if (near.isEmpty()) return;
            Vis.ring(p.serverLevel(), t.position().add(0, .1, 0), 5 + l * .5f, 0xB7A3CF, 16);
            Blows.say(p, t.position().add(0, 2, 0), "YAAAWN", 0xB7A3CF, 1.1f);
            Fx.sound(p.level(), t.position(), SoundEvents.CAT_PURREOW, 1, .5f);
        });
        hit("giants_tooth", (p, l, t, d) -> {
            CompoundTag m = mind(p);
            m.putInt("giant", m.getInt("giant") + 1);
            if (m.getInt("giant") % (pair(p, "dentist") ? 4 : 5) != 0) return d;
            Vec3 at = t.position();
            Fx.sound(p.level(), at, SoundEvents.MACE_SMASH_GROUND, 1, .6f);
            burst(p, at, 3, d * .5f, 0xE6DCC3, "CHOMP");
            return d * (1.8f + .12f * l);
        });
        hurt("moonfall", (p, l, s, d) -> {
            if (!s.is(DamageTypeTags.IS_FALL)) return d;
            float high = Math.min(p.fallDistance, 24), much = pair(p, "boing") ? 1.6f : 1;
            Fx.sound(p.level(), p.position(), SoundEvents.MACE_SMASH_GROUND_HEAVY, .8f, .8f);
            burst(p, p.position(), 3 + high * .12, power(p) * (.5f + high * .1f + .1f * l) * much, 0x8FB7FF, high > 8 ? "TOUCHDOWN" : "");
            return 0;
        });
        attr("moonfall", Attributes.GRAVITY, MUL, -.12, 0);
        hurt("last_note", (p, l, s, d) -> {
            if (p.getHealth() - Armour.left(p, s, d) > p.getMaxHealth() * .35f || !ready(p, "last_note", 20 * (75 - 8 * l))) return d;
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.bell"), 1, .9f);
            Vis.ring(p.serverLevel(), p.position().add(0, .2, 0), 8, 0xE7B84A, 20);
            for (Player o : p.level().getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(8))) {
                o.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 1 + l / 2));
                o.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1));
            }
            for (LivingEntity e : Blows.around(p, p.position(), 5)) Blows.stun(e, 20);
            return d * .5f;
        });

        // Belts
        hit("bandolier", (p, l, t, d) -> d * (1.04f + .01f * l));
        attr("harness", Attributes.SAFE_FALL_DISTANCE, ADD, 2, 1);
        Hooks.EFFECTS.putIfAbsent("toolbox:tool_belt", new Hooks.Effect() {});
        attr("tool_belt", Attributes.BLOCK_BREAK_SPEED, MUL, .05, .04);
        attr("climbers_belt", Attributes.STEP_HEIGHT, ADD, .5, 0);
        attr("climbers_belt", Attributes.SAFE_FALL_DISTANCE, ADD, 3, 1);
        attr("climbers_belt", Attributes.JUMP_STRENGTH, ADD, .04, .012);
        tick("magnet_belt", (p, l) -> {
            if (p.isShiftKeyDown() || p.tickCount % 2 != 0) return;
            double r = (5 + l) * (pair(p, "finders_keepers") ? 1.6 : 1);
            for (ItemEntity e : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(r))) {
                if (e.hasPickUpDelay() || !fits(p, e.getItem())) continue;
                Vec3 to = p.position().add(0, .8, 0).subtract(e.position());
                e.setDeltaMovement(e.getDeltaMovement().scale(.6).add(to.normalize().scale(Math.min(.35, .1 + to.length() * .04))));
                e.hurtMarked = true;
            }
        });
        tick("powder_belt", (p, l) -> {
            if (p.tickCount % 5 != 0 || p.getCooldowns().isOnCooldown(BuiltInRegistries.ITEM.get(GearSystem.id("powder_belt"))) || Blows.around(p, p.position(), 3.5).size() < 3 || !ready(p, "powder_belt", 20 * (14 - l))) return;
            Fx.sound(p.level(), p.position(), SoundEvents.GENERIC_EXPLODE.value(), .6f, 1.5f);
            p.serverLevel().sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY() + .8, p.getZ(), 5, 1.4, .3, 1.4, 0);
            burst(p, p.position(), 4.5, power(p) * (1 + .15f * l), 0xE8762C, "STEP BACK");
        });
        tick("bartenders_belt", (p, l) -> {
            if (p.tickCount % 5 != 0 || !p.isAlive() || p.getHealth() > p.getMaxHealth() * .4f || p.getCooldowns().isOnCooldown(BuiltInRegistries.ITEM.get(GearSystem.id("bartenders_belt")))) return;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (!heals(s)) continue;
                ready(p, "bartenders_belt", 20 * (24 - 3 * l));
                ItemStack rest = s.split(1).finishUsingItem(p.level(), p);
                if (!rest.isEmpty()) p.getInventory().placeItemBackInInventory(rest);
                Fx.sound(p.level(), p.position(), Sounds.get("sfx.gulp"), 1, 1.2f);
                Mechanics.say(p, "On the house.");
                return;
            }
        });
        tick("lantern_belt", (p, l) -> {
            if (p.tickCount % 20 != 0 || p.level().getMaxLocalRawBrightness(p.blockPosition()) > 7) return;
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 320, 0, true, false));
            for (LivingEntity e : Blows.around(p, p.position(), 8 + 2 * l)) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, true, false));
        });

        // Charms
        tick("good_stone", (p, l) -> {
            if (p.tickCount % 20 != 0 || p.getAbsorptionAmount() > 0 || p.tickCount - p.getLastHurtByMobTimestamp() < 200 || !ready(p, "good_stone", 20 * (40 - 5 * l) / (pair(p, "good_boy") ? 2 : 1))) return;
            p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 0, true, false));
            Fx.sound(p.level(), p.position(), SoundEvents.STONE_PLACE, .4f, .6f);
            Mechanics.say(p, "The stone looks after you. It does not say how.");
        });
        Hooks.effect("toolbox:chattering_teeth", new Hooks.Effect() {
            private boolean behind(ServerPlayer p, LivingEntity e) {
                return e.position().subtract(p.position()).normalize().dot(p.getLookAngle()) < -.1;
            }

            @Override
            public void tick(ServerPlayer p) {
                if (p.tickCount % 12 == 0 && Blows.around(p, p.position(), 6).stream().anyMatch(e -> behind(p, e) && e instanceof net.minecraft.world.entity.Mob m && m.getTarget() == p))
                    p.playNotifySound(Sounds.get("sfx.clock_tick"), net.minecraft.sounds.SoundSource.PLAYERS, .7f, 2);
            }

            @Override
            public float hurt(ServerPlayer p, DamageSource s, float d) {
                return s.getEntity() instanceof LivingEntity e && behind(p, e) ? d * (.7f - .06f * level(p, "toolbox:chattering_teeth")) : d;
            }
        });
        attr("loose_spring", Attributes.JUMP_STRENGTH, ADD, .07, .014);
        attr("loose_spring", Attributes.SAFE_FALL_DISTANCE, ADD, 2, .5);
        hurt("rubber_duck", (p, l, s, d) -> {
            if (!ours(s)) return d;
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.honk"), .8f, 1.7f + p.getRandom().nextFloat() * .2f);
            if (p.getRandom().nextFloat() > .2f + .05f * l) return d;
            LivingEntity e = (LivingEntity) s.getEntity();
            if (Hooks.mayHurt(p, e)) Blows.stun(e, 25);
            Blows.say(p, Blows.top(e), "quack?", 0xFFE03C, 1);
            return d * .5f;
        });
        hurt("snail_house", (p, l, s, d) -> {
            if (!p.isShiftKeyDown()) return d;
            Fx.sound(p.level(), p.position(), SoundEvents.SHIELD_BLOCK, .6f, 1.5f);
            return d * (.65f - .05f * l);
        });
        attr("snail_house", Attributes.SNEAKING_SPEED, ADD, .1, .05);
        kill("tiny_trumpet", (p, l, t) -> {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60 + 10 * l, 0));
            p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 60 + 10 * l, 0));
            Fx.sound(p.level(), p.position(), SoundEvents.NOTE_BLOCK_BIT.value(), .5f, 1.2f + p.getRandom().nextFloat() * .5f);
            Blows.say(p, t.position().add(0, 1.6, 0), "ta-daa", 0xF3D98B, .8f);
        });
        Hooks.effect("toolbox:paper_crown", new Hooks.Effect() {
            private String key() {
                return "crown";
            }

            @Override
            public void kill(ServerPlayer p, LivingEntity t) {
                int n = Math.min(mind(p).getInt(key()) + 1, 10);
                mind(p).putInt(key(), n);
                Mechanics.say(p, n == 10 ? "All hail." : "Small victories: " + n);
            }

            @Override
            public float hit(ServerPlayer p, LivingEntity t, float d) {
                return d * (1 + mind(p).getInt(key()) * (.03f + .005f * level(p, "toolbox:paper_crown")));
            }

            @Override
            public float hurt(ServerPlayer p, DamageSource s, float d) {
                if (ours(s) && d > 0) mind(p).putInt(key(), pair(p, "coronation") ? mind(p).getInt(key()) / 2 : 0);
                return d;
            }
        });
        attr("lucky_receipt", Attributes.LUCK, ADD, 1, .5);
    }

    private static boolean heals(ItemStack s) {
        if (s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE)) return true;
        if (!s.is(Items.POTION)) return false;
        for (MobEffectInstance e : s.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).getAllEffects()) if (e.is(MobEffects.HEAL) || e.is(MobEffects.REGENERATION)) return true;
        return false;
    }

    private static boolean fits(ServerPlayer p, ItemStack s) {
        return p.getInventory().getFreeSlot() >= 0 || p.getInventory().getSlotWithRemainingSpace(s) >= 0;
    }

    /** The best tool from the bag jumps into the hand, and what was held takes its place. Only a tool gives way to a tool. */
    static void toolBelt(ServerPlayer p, net.minecraft.world.level.block.state.BlockState state) {
        ItemStack held = p.getMainHandItem();
        if (!(held.getItem() instanceof ToolItem) && !(held.getItem() instanceof DiggerItem) || p.isCreative()) return;
        int best = -1;
        float speed = held.getDestroySpeed(state) * (held.isCorrectToolForDrops(state) ? 2 : 1);
        for (int i = 0; i < p.getInventory().items.size(); i++) {
            ItemStack s = p.getInventory().items.get(i);
            if (!(s.getItem() instanceof ToolItem) && !(s.getItem() instanceof DiggerItem)) continue;
            float now = s.getDestroySpeed(state) * (s.isCorrectToolForDrops(state) ? 2 : 1);
            if (now <= speed * 1.05f) continue;
            speed = now;
            best = i;
        }
        if (best < 0) return;
        p.getInventory().items.set(p.getInventory().selected, p.getInventory().items.get(best));
        p.getInventory().items.set(best, held);
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.equip"), .5f, 1.6f);
    }

    private static void attributes(ServerPlayer p) {
        List<ItemStack> worn = Accessories.stacks(p);
        for (Attr a : ATTRS) {
            var at = p.getAttribute(a.what);
            if (at == null) continue;
            ResourceLocation id = key(a);
            double want = 0;
            for (ItemStack s : worn) if (s.getItem() instanceof Worn w && w.id.equals(a.item)) want = a.base + a.more * level(s);
            if (want != 0 && a.item.equals("toolbox:miners_ring") && pair(p, "early_bird")) want += .2;
            AttributeModifier old = at.getModifier(id);
            if ((old == null ? 0 : old.amount()) == want) continue;
            at.removeModifier(id);
            if (want != 0) at.addTransientModifier(new AttributeModifier(id, want, a.how));
        }
        if (!worn(p, "toolbox:lantern_belt")) {
            var nv = p.getEffect(MobEffects.NIGHT_VISION);
            // The belt's night vision is ambient, hidden, and lasts at most sixteen seconds.
            if (nv != null && nv.isAmbient() && !nv.isVisible() && nv.getDuration() <= 320) p.removeEffect(MobEffects.NIGHT_VISION);
        }
    }

    private static ResourceLocation key(Attr a) {
        return GearSystem.id(a.item.substring(a.item.indexOf(':') + 1) + "/" + a.what.unwrapKey().map(k -> k.location().getPath()).orElse("x"));
    }
}
