package dev.worldkeepers.worlds;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.armortrim.TrimMaterial;
import net.minecraft.world.item.armortrim.TrimPattern;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.zip.GZIPInputStream;

/** What one can do at home: rides, the forge's show, the training yard, and the uses of the seven isles. */
public final class WorkshopExtra {
    static final String NS = "workshop";
    static final ParticleOptions STEEL = new DustParticleOptions(new Vector3f(.35f, .38f, .42f), 1f), YELLOW = new DustParticleOptions(new Vector3f(1f, .76f, .2f), 1.6f);
    private static final int DUMMIES = 7, CROWD = 10;
    private static final Map<UUID, float[]> HITS = new HashMap<>();
    /** The roof on the hook: how long it takes, when it began, and how often somebody called at the right moment. */
    private static final int LOWER = 480, WAKE = 70;
    private static boolean lowering;
    private static long lowered;
    private static int called;

    private static final String[] TALK = {"Did you hear the crane this morning?", "I have counted the stairs. I got a different number.", "Somebody has moved my cup. An improvement.", "It is quieter than home. I had not expected to mind.",
            "You could put a shelf there.", "They say there is a room for everybody. I looked. There is.", "The kettle was on when I came in.", "I am told that is not a ladder.", "I sent them a letter. Two pages about the plumbing.", "It nearly rained. HUFF was very brave."};

    private WorkshopExtra() {}

    /** Nobody's machines, floods or fires get at this block: it lies on claimed ground. */
    public static boolean held(BlockGetter level, BlockPos pos) {
        return Claims.at(level, pos) != null;
    }

    /** The second place lies on claimed ground and the first does not lie on the same. */
    public static boolean apart(BlockGetter level, BlockPos from, BlockPos to) {
        String key = Claims.at(level, to);
        return key != null && !key.equals(Claims.at(level, from));
    }

    public static boolean may(ServerPlayer p, BlockPos pos) {
        return Claims.may(p, pos, false);
    }

    /** Built things that are not blocks, and what lies about, on claimed ground. */
    public static boolean kept(Entity e) {
        return (Claims.thing(e) || e instanceof ItemEntity) && held(e.level(), e.blockPosition());
    }

    static void init() {
        Carrier.init();
        Claims.init();
        Desk.init();
        WorkshopRelics.init();

        Hooks.use("workshop:crane", (p, level, pos, stack) -> crane(p, level, pos));
        Hooks.use("workshop:cannon", (p, level, pos, stack) -> cannon(p, level));
        Hooks.use("workshop:plane", (p, level, pos, stack) -> Race.start(p, level));
        Hooks.use("workshop:rocket", (p, level, pos, stack) -> rocket(p, level));
        Hooks.use("workshop:spout", (p, level, pos, stack) -> {
            Fx.launch(p, new Vec3(0, 2.7, 0));
            buff(p, MobEffects.SLOW_FALLING, 400, 0);
            level.sendParticles(ParticleTypes.SPLASH, p.getX(), p.getY(), p.getZ(), 160, .8, 2, .8, .4);
            Fx.popup(level, p.position().add(0, 2, 0), "PFFFFT!", 0x9FD8FF, 1.6f);
            Fx.sound(level, p.position(), Sounds.get("sfx.steam"), 2, .7f);
            Feats.earn(p, "workshop:whale");
            return true;
        });
        Hooks.use("workshop:bath", (p, level, pos, stack) -> bath(p, level));
        Hooks.use("workshop:rain", (p, level, pos, stack) -> {
            if (!daily(p, "rain")) return Workshop.say(p, "The cloud is wrung out. Tomorrow.");
            CompoundTag beds = Workshop.Home.of(p.server).sub("beds");
            for (String k : List.copyOf(beds.getAllKeys())) beds.putLong(k, -1);
            Workshop.Home.of(p.server).setDirty();
            Fx.popup(level, pos.getCenter().add(0, 1, 0), "DRIP. DRIP. ALL OF IT", 0x6FB6E8, 1.2f);
            Fx.sound(level, pos.getCenter(), Sounds.get("sfx.bell"), 1.5f, 1.3f);
            level.sendParticles(ParticleTypes.FALLING_WATER, pos.getX(), pos.getY() + 6, pos.getZ(), 300, 9, 1, 9, 0);
            return Workshop.say(p, "It rains on every garden bed you have. They are all ripe again.");
        });
        Hooks.use("workshop:oven", (p, level, pos, stack) -> oven(p, level, pos, stack));
        Hooks.use("workshop:nap", (p, level, pos, stack) -> nap(p, level));
        Hooks.use("workshop:heartbeat", (p, level, pos, stack) -> {
            Fx.sound(level, pos.getCenter(), SoundEvents.WARDEN_HEARTBEAT, 2, .8f);
            if (Keeper.of(p).tag().getBoolean("lent_heart")) return Workshop.say(p, "You still have the beat you borrowed.");
            if (!daily(p, "heart")) return Workshop.say(p, "It needs this one itself. Tomorrow.");
            Keeper.of(p).tag().putBoolean("lent_heart", true);
            Fx.sphere(level, ParticleTypes.HEART, p.position().add(0, 1, 0), 1.2, 14);
            return Workshop.say(p, "It lends you a beat. Once, when yours stops, this one goes on.");
        });

        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (!(entity instanceof ServerPlayer p) || !Keeper.of(p).tag().getBoolean("lent_heart")) return true;
            Keeper.of(p).tag().putBoolean("lent_heart", false);
            p.setHealth(p.getMaxHealth() * .5f);
            buff(p, MobEffects.DAMAGE_RESISTANCE, 60, 3);
            Fx.popup(p.serverLevel(), p.position().add(0, 2.2, 0), "THUMP.", 0xC94A3E, 2);
            Fx.sound(p.serverLevel(), p.position(), SoundEvents.WARDEN_HEARTBEAT, 2, 1);
            Workshop.say(p, "The borrowed beat is used up.");
            return false;
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, before, taken, blocked) -> {
            if (entity instanceof WkMob m && m.contentId().equals("workshop:dummy") && source.getEntity() instanceof ServerPlayer p) struck(p, m, taken);
        });
        Hooks.attack("workshop:borrowed_crane", (mob, target, json, tick) -> borrowed(mob, target, tick));

        Hooks.onSignal((p, id, count) -> {
            if (id.startsWith("craft:")) forged(p, BuiltInRegistries.ITEM.get(ResourceLocation.parse(id.substring(6))));
            else if (id.equals("workshop:forge_lit")) roof(p.server, p);
        });
    }

    /** From Workshop's rule, once a second for everybody who is at home. */
    static void second(ServerPlayer p) {
        MinecraftServer server = p.server;
        ServerLevel level = p.serverLevel();
        if (lowering && Math.abs(level.getGameTime() - lowered) > LOWER + 200) lowering = false;
        if (!lowering && Facts.get(server, "workshop:forge").equals("lit") && Facts.get(server, "workshop:home_roof").equals(Facts.UNKNOWN)) Facts.set(server, "workshop:home_roof", "on");
        if (Workshop.Home.of(server).tag.getList("trophies", 8).size() >= 10) Facts.set(server, "workshop:home_wins", "ten");
        if (Workshop.isles(server) >= 7) Feats.earn(p, "workshop:all_seven");
        if (p.isInWater() && near(p, "workshop:kettle", 9)) Feats.earn(p, "workshop:ten_feet");
        if (near(p, "workshop:counterweight", 9)) Feats.earn(p, "workshop:counterweight");
        if (p.tickCount % 60 < 20) dummies(level, p);
        if (p.tickCount % 200 < 20) company(level, p);
    }

    static boolean near(ServerPlayer p, String point, double r) {
        BlockPos at = WorldSystem.find(p.server, point);
        return at != null && at.distToCenterSqr(p.position()) < r * r;
    }

    /** True once a day for each player. */
    static boolean daily(ServerPlayer p, String key) {
        CompoundTag days = Keeper.of(p).sub("workshop_days");
        long today = Workshop.day(p.server) + 1;
        if (days.getLong(key) == today) return false;
        days.putLong(key, today);
        return true;
    }

    static void buff(ServerPlayer p, Holder<MobEffect> effect, int ticks, int level) {
        p.addEffect(new MobEffectInstance(effect, ticks, level, false, false, true));
    }

    static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id.contains(":") ? id : NS + ":" + id));
    }

    static int take(ServerPlayer p, Item item, int n) {
        int left = n;
        Inventory inv = p.getInventory();
        // countItem includes armour and the offhand; the main list does not.
        for (int i = 0; i < inv.getContainerSize() && left > 0; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.is(item)) continue;
            int k = Math.min(left, s.getCount());
            s.shrink(k);
            left -= k;
        }
        return n - left;
    }

    /** All or nothing. */
    static boolean charge(ServerPlayer p, String id, int n) {
        Item item = item(id);
        if (p.getAbilities().instabuild) return true;
        if (p.getInventory().countItem(item) < n) {
            Workshop.say(p, "That takes " + n + " " + item.getDescription().getString() + ".");
            Fx.sound(p.serverLevel(), p.position(), Sounds.get("sfx.deny"), .6f, 1);
            return false;
        }
        take(p, item, n);
        return true;
    }

    // --- rides -------------------------------------------------------------------------------------------------------

    /** Places one can be taken to: what is finished, and what was never a riddle. */
    static Map<String, String> stops(MinecraftServer server) {
        Map<String, String> out = new LinkedHashMap<>();
        Content.all("sites").forEach((id, json) -> {
            if (!id.startsWith("workshop:") || id.equals("workshop:home")) return;
            String k = id.substring(9);
            if (k.startsWith("isle_") ? Facts.get(server, "workshop:" + k).equals("done") : k.equals("sheet") || Facts.get(server, "workshop:bridge_" + k).equals("done")) out.put(id, Content.str(json, "name", k));
        });
        return out;
    }

    private static boolean crane(ServerPlayer p, ServerLevel level, BlockPos pos) {
        if (lowering) return call(p, level, pos);
        BlockPos foot = WorldSystem.find(p.server, "workshop:crane_foot"), top = WorldSystem.find(p.server, "workshop:crane_top");
        if (foot == null || top == null) return Workshop.say(p, "It swings, and thinks better of it.");
        Fx.sound(level, pos.getCenter(), Sounds.get("sfx.bell"), 1.5f, .9f);
        Map<Integer, Board.Key> keys = new HashMap<>();
        boolean up = pos.distSqr(top) < pos.distSqr(foot);
        BlockPos other = up ? foot : top;
        keys.put(10, new Board.Key(Board.icon(item("lattice"), up ? "Down to the house" : "Up to the machine room", "Mind your head."), q -> {
            Vec3 a = q.position(), b = Vec3.atBottomCenterOf(other), out = new Vec3(foot.getX() - 6, 0, foot.getZ() + 4);
            Carrier.go(q, "basket", Carrier.along(List.of(a.add(0, 1, 0), out.add(0, a.y + 3, 0), out.add(0, b.y + 3, 0), b.add(0, 1, 0)), .8), w -> {
                WorldSystem.warp(w, up ? "workshop:crane_foot" : "workshop:crane_top");
                if (!up) Hooks.signal(w, "workshop:rode_up");
            });
        }));
        keys.put(12, new Board.Key(Board.icon(Items.SPYGLASS, "Once around everything", "Two minutes. Bring somebody."), q -> {
            WorldSystem.Site home = WorldSystem.site(q.server, "workshop:home");
            Vec3 a = q.position();
            if (home == null) return;
            List<Vec3> way = new ArrayList<>(List.of(a.add(0, 2, 0), a.add(-8, 30, 8)));
            for (int i = 0; i <= 16; i++) way.add(Vec3.atCenterOf(home.center()).add(Math.cos(i * Math.PI / 8 + 3) * (70 + i * 2), 34 + 22 * Math.sin(i * .8), Math.sin(i * Math.PI / 8 + 3) * (70 + i * 2)));
            way.add(a.add(-8, 30, 8));
            way.add(a.add(0, 1, 0));
            Carrier.go(q, "basket", Carrier.along(way, .55), w -> WorldSystem.warp(w, up ? "workshop:crane_top" : "workshop:crane_foot"));
        }));
        int i = 18;
        for (var stop : stops(p.server).entrySet()) {
            if (i > 35) break;
            keys.put(i++, new Board.Key(Board.icon(item(Map.of("workshop:sheet", "plot_post").getOrDefault(stop.getKey(), "globe_home")), stop.getValue(), "The crane can reach that. Just."), q -> {
                BlockPos to = WorldSystem.find(q.server, stop.getKey());
                if (to == null) return;
                Vec3 a = q.position(), b = Vec3.atBottomCenterOf(to);
                Carrier.go(q, "basket", Carrier.along(List.of(a.add(0, 1, 0), a.add(-6, 40, 6), new Vec3(b.x, Math.max(a.y, b.y) + 60, b.z), b.add(0, 4, 0)), 1.1), w -> WorldSystem.warp(w, stop.getKey()));
            }));
        }
        Board.open(p, "The Great Crane", 4, keys);
        return true;
    }

    private static boolean cannon(ServerPlayer p, ServerLevel level) {
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        String best = null;
        BlockPos at = null;
        double most = .86;
        for (String id : stops(p.server).keySet()) {
            BlockPos to = WorldSystem.find(p.server, id);
            if (to == null) continue;
            double dot = Vec3.atCenterOf(to).subtract(p.position()).multiply(1, 0, 1).normalize().dot(look);
            if (dot > most) {
                most = dot;
                best = id;
                at = to;
            }
        }
        if (best == null) return Workshop.say(p, "Nothing finished lies that way. Look at an isle you have settled, or at the Blank Sheet.");
        Vec3 a = p.position().add(0, 1, 0), b = Vec3.atBottomCenterOf(at).add(0, 3, 0);
        double far = a.distanceTo(b);
        int time = Math.max(30, (int) (far / 2.4));
        String to = best;
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, a.x, a.y, a.z, 40, 1, 1, 1, .06);
        Fx.boom(level, null, a.add(look.scale(6)), 0);
        Fx.shake(level, a, 40, 2.5f, 16);
        Fx.popup(level, a.add(0, 2, 0), "FOOMP!", 0xFFB347, 2);
        Fx.sound(level, a, Sounds.get("sfx.clang"), 2, .5f);
        Carrier.go(p, "ball", i -> i > time ? null : a.lerp(b, i / (double) time).add(0, Math.sin(Math.PI * i / time) * (30 + far * .16), 0), w -> {
            WorldSystem.warp(w, to);
            Fx.popup(w.serverLevel(), w.position().add(0, 2, 0), "FLUMP.", 0xFFFFFF, 1.4f);
        });
        return true;
    }

    private static boolean rocket(ServerPlayer p, ServerLevel level) {
        // Over the forecourt: above the seat is the hull.
        Vec3 a = p.position().add(0, 2, 6);
        Fx.sound(level, a, SoundEvents.FIREWORK_ROCKET_LAUNCH, 3, .5f);
        Fx.shake(level, a, 50, 2, 40);
        for (int i = 0; i < 3; i++) {
            int n = 3 - i;
            Sched.in(i * 14, () -> Fx.popup(level, a.add(0, 2, 0), n == 1 ? "ONE. OR SO." : String.valueOf(n), 0xFFD45A, 1.8f));
        }
        Carrier.go(p, "rocket", i -> i < 42 ? a : i > 150 ? null : a.add(Math.sin(i * .16) * 1.6, Math.pow((i - 42) / 10., 1.72) * 1.55, Math.cos(i * .13) * 1.6), w -> {
            Vec3 at = w.position();
            level.sendParticles(ParticleTypes.FIREWORK, at.x, at.y, at.z, 200, 1, 1, 1, .4);
            Fx.sound(level, at, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 4, 1);
            Fx.popup(level, at.add(0, 3, 0), "ATTEMPT EIGHT, THEN", 0xFFFFFF, 1.6f);
            buff(w, MobEffects.SLOW_FALLING, 2400, 0);
            Workshop.say(w, "It came apart in the right order this time. Steer with your feet.");
        });
        return true;
    }

    private static boolean bath(ServerPlayer p, ServerLevel level) {
        for (MobEffectInstance e : List.copyOf(p.getActiveEffects())) if (!e.getEffect().value().isBeneficial()) p.removeEffect(e.getEffect());
        p.clearFire();
        buff(p, MobEffects.REGENERATION, 200, 1);
        buff(p, MobEffects.ABSORPTION, 3600, 0);
        level.sendParticles(ParticleTypes.BUBBLE_POP, p.getX(), p.getY() + 1, p.getZ(), 40, .6, .5, .6, .05);
        Fx.sound(level, p.position(), Sounds.get("sfx.steam"), .7f, 1.4f);
        return Workshop.say(p, "Clean. Whatever was stuck to you has let go.");
    }

    private static boolean oven(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        var recipe = stack.isEmpty() ? null : level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level).orElse(null);
        if (recipe == null) return Workshop.say(p, "It bakes a whole handful at once, and gives you two of each. Once a day.");
        ItemStack one = recipe.value().getResultItem(level.registryAccess());
        if (one.getMaxStackSize() == 1) return Workshop.say(p, "Not that. It would never fit twice.");
        if (!daily(p, "oven")) return Workshop.say(p, "It is still cooling. Tomorrow.");
        int n = stack.getCount() * one.getCount() * 2;
        stack.setCount(0);
        CompoundTag bake = Keeper.of(p).tag();
        bake.putString("oven_item", BuiltInRegistries.ITEM.getKey(one.getItem()).toString());
        bake.putInt("oven_n", n);
        bake.putLong("oven_due", p.server.overworld().getGameTime() + 30);
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 80, .8, .8, .8, .08);
        Fx.sound(level, pos.getCenter(), Sounds.get("sfx.fire"), 2, .7f);
        Sched.in(30, () -> baked(p));
        return true;
    }

    /** Hands over a bake that is due, including after a logout or a restart. */
    static void baked(ServerPlayer p) {
        if (p.isRemoved()) return;
        CompoundTag bake = Keeper.of(p).tag();
        if (!bake.contains("oven_item") || p.server.overworld().getGameTime() < bake.getLong("oven_due")) return;
        String id = bake.getString("oven_item");
        int n = bake.getInt("oven_n");
        bake.remove("oven_item");
        bake.remove("oven_n");
        bake.remove("oven_due");
        ItemStack one = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        if (one.isEmpty() || n <= 0) return;
        dev.worldkeepers.story.StorySystem.give(p, one.copyWithCount(n));
        Fx.popup(p.serverLevel(), p.position().add(0, 1.4, 0), "DONE. TWICE.", 0xFFB347, 1.4f);
        Fx.sound(p.serverLevel(), p.position(), Sounds.get("sfx.ding"), 1.4f, 1);
    }

    private static boolean nap(ServerPlayer p, ServerLevel level) {
        if (!daily(p, "nap")) return Workshop.say(p, "You are not tired. You have checked.");
        int which = level.random.nextInt(4);
        Fx.flash(p, 0xFF1C2340, 50);
        Fx.sound(level, p.position(), SoundEvents.NOTE_BLOCK_CHIME.value(), 1, .6f);
        p.setHealth(p.getMaxHealth());
        switch (which) {
            case 0 -> buff(p, MobEffects.MOVEMENT_SPEED, 9600, 1);
            case 1 -> buff(p, MobEffects.DAMAGE_BOOST, 9600, 0);
            case 2 -> buff(p, MobEffects.DIG_SPEED, 9600, 1);
            default -> buff(p, MobEffects.JUMP, 9600, 1);
        }
        return Workshop.say(p, List.of("You dreamt you were late, and are quick because of it.", "You dreamt you moved a wardrobe alone. It has stayed in your arms.", "You dreamt of digging a very small, very good hole.", "You dreamt there was no down. Your knees believed it.").get(which));
    }

    // --- the forge ---------------------------------------------------------------------------------------------------

    private static void forged(ServerPlayer p, Item made) {
        BlockPos anvil = WorldSystem.find(p.server, "workshop:show_anvil");
        if (!(made instanceof Weapon) || anvil == null || !Worldkeepers.ns(p.level()).equals(NS) || anvil.distSqr(p.blockPosition()) > 900) return;
        ServerLevel level = p.serverLevel();
        Vec3 at = Vec3.atBottomCenterOf(anvil);
        Entity shown = Carrier.display(level, at.add(0, 1.1, 0), "{id:'minecraft:item_display',Tags:['wk_ride'],teleport_duration:2,item:{id:'" + BuiltInRegistries.ITEM.getKey(made) + "',count:1},transformation:{translation:[0f,0f,0f],scale:[1.6f,1.6f,1.6f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}");
        for (int i = 0; i < 3; i++) {
            float pitch = .8f + i * .15f;
            Sched.in(6 + i * 14, () -> {
                level.sendParticles(ParticleTypes.LAVA, at.x, at.y + .4, at.z, 14, .3, .1, .3, 0);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + .5, at.z, 40, .3, .2, .3, .5);
                Fx.sound(level, at, SoundEvents.ANVIL_LAND, 1.2f, pitch);
                Fx.shake(level, at, 16, 1.4f, 8);
                Fx.popup(level, at.add(level.random.nextDouble() - .5, 2 + level.random.nextDouble(), 0), pitch > 1 ? "CLANNNG!" : "CLANG!", 0xFFB347, pitch);
            });
        }
        Sched.repeat(60, 2, i -> {
            if (shown == null) return;
            shown.setYRot(i * 12);
            shown.setPos(at.add(0, 1.1 + Math.max(0, i - 22) * .04, 0));
            if (i == 24) {
                Fx.sphere(level, YELLOW, at.add(0, 2, 0), 1.6, 40);
                Fx.sound(level, at, Sounds.get("sfx.relic"), 1, 1.2f);
            }
            if (i == 59) shown.discard();
        });
    }

    /** The night the forge is lit the crane wakes up and brings the other half of the roof. */
    private static void roof(MinecraftServer server, ServerPlayer who) {
        ServerLevel level = who.serverLevel();
        BlockPos forge = WorldSystem.find(server, "workshop:show_anvil");
        if (lowering || forge == null || !Worldkeepers.ns(level).equals(NS) || !Facts.get(server, "workshop:home_roof").equals(Facts.UNKNOWN)) return;
        lowering = true;
        lowered = level.getGameTime();
        called = 0;
        Vec3 down = Vec3.atBottomCenterOf(forge).add(42, 11, 2);
        List<Entity> parts = new ArrayList<>();
        Sched.in(WAKE - 10, () -> {
            for (ServerPlayer near : level.players()) {
                Fx.title(near, Component.literal("THE CRANE REMEMBERS"), Component.literal("It was carrying half a roof when the fire went out"), 10, 70, 20);
                near.sendSystemMessage(Component.literal("HALYARD, from very high up: \"She is moving! It swings! If you want to help: right-click the bell at the foot of the crane each time the roof hangs straight over the house. Three good rings, and I throw you something!\""));
            }
            Fx.shake(level, down, 90, 1.6f, 60);
            Fx.sound(level, down.add(0, 60, 0), Sounds.get("sfx.steam"), 4, .4f);
            for (int k = 0; k < 7; k++) parts.add(Carrier.display(level, down.add(0, 62 + k, 0), "{id:'minecraft:block_display',Tags:['wk_ride'],view_range:6f,teleport_duration:3,block_state:{Name:'workshop:shingle'},transformation:{translation:[-6f,0f," + (-13f + k * 1.9f) + "f],scale:[12f,1f," + (26 - k * 3.8f) + "f],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}}"));
        });
        Sched.repeat((LOWER - WAKE) / 2, 2, i -> {
            if (parts.isEmpty()) return;
            double h = 62 * Math.pow(1 - Math.clamp((level.getGameTime() - lowered - WAKE) / (double) (LOWER - WAKE), 0, 1), 1.4), sway = sway(level);
            for (int k = 0; k < parts.size(); k++) if (parts.get(k) != null) parts.get(k).setPos(down.add(sway, h + k, 0));
            if (i % 5 == 0) Fx.line(level, STEEL, down.add(sway, h + 8, 0), down.add(0, 66, 0), 1.5);
            if (i % 15 == 0) Fx.sound(level, down.add(0, h, 0), Sounds.get("sfx.clank"), 2.5f, 1.1f - (float) h * .008f);
            if (i % 50 == 25) Fx.popup(level, down.add(0, h + 9, 0), new String[]{"LEFT A BIT!", "OTHER LEFT!", "GENTLY!", "GENTLY I SAID!"}[Math.min(3, i / 50)], 0xFFD45A, 1.6f);
        });
        Sched.in(LOWER + 10, () -> {
            boolean neat = called >= 3;
            Facts.set(server, "workshop:home_roof", "on");
            Fx.shake(level, down, 70, neat ? 1.5f : 3, 24);
            Fx.sound(level, down, Sounds.get("sfx.clang"), 3, .5f);
            Fx.popup(level, down.add(0, 8, 0), neat ? "CLICK." : "THUNK.", 0xFFFFFF, 3);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, down.x, down.y, down.z, 120, 7, 1, 12, .04);
            Sched.in(60, () -> parts.forEach(e -> {
                if (e != null) e.discard();
            }));
            lowering = false;
            for (ServerPlayer near : level.players()) {
                Workshop.say(near, neat ? "Not a tile out of place. HALYARD has thrown down a bag of parts." : "It is a whole house now. It fits, too. Nobody is more surprised than the house.");
                if (neat) Workshop.give(near, "workshop:last_part*4");
            }
        });
    }

    private static double sway(ServerLevel level) {
        long t = level.getGameTime() - lowered - WAKE;
        return Math.sin(t * .085) * 9 * Math.clamp(1 - t / (double) (LOWER - WAKE), .12, 1);
    }

    /** Whoever rings while the load hangs straight takes some of the swing out of the landing. */
    private static boolean call(ServerPlayer p, ServerLevel level, BlockPos pos) {
        boolean good = level.getGameTime() - lowered > WAKE && Math.abs(sway(level)) < 2.4;
        if (good) called++;
        Fx.sound(level, pos.getCenter(), Sounds.get("sfx.bell"), 1.6f, good ? 1.3f : .7f);
        Fx.popup(level, pos.getCenter().add(0, 1.2, 0), good ? called >= 3 ? "PERFECT!" : "NOW! GOOD!" : "NOT YET!", good ? 0x9BE08A : 0xC94A3E, 1.3f);
        return Workshop.say(p, good ? called + " of 3. Keep calling it down." : "Ring when it hangs straight over the house.");
    }

    // --- the training yard -------------------------------------------------------------------------------------------

    private static void dummies(ServerLevel level, ServerPlayer p) {
        for (int i = 0; i < DUMMIES; i++) {
            BlockPos at = WorldSystem.find(level.getServer(), "workshop:dummy_" + i);
            if (at == null || i > 3 && !Workshop.done(level.getServer(), "proof") || at.distSqr(p.blockPosition()) > 1600 || !level.isLoaded(at)) continue;
            List<WkMob> here = level.getEntitiesOfClass(WkMob.class, new AABB(at).inflate(2.5), m -> m.contentId().equals("workshop:dummy"));
            for (int k = 1; k < here.size(); k++) here.get(k).discard();
            if (!here.isEmpty()) continue;
            WkMob m = MobSystem.spawn(level, "workshop:dummy", at);
            if (m == null) continue;
            m.setNoAi(true);
            m.setPersistenceRequired();
            m.setYRot(180);
        }
    }

    private static void struck(ServerPlayer p, WkMob dummy, float damage) {
        dummy.setHealth(dummy.getMaxHealth());
        dummy.setDeltaMovement(Vec3.ZERO);
        float[] h = HITS.computeIfAbsent(p.getUUID(), k -> new float[4]);
        long now = p.level().getGameTime();
        if (now - h[0] > 100 || now < h[0]) {
            h[0] = now;
            h[1] = h[2] = h[3] = 0;
        }
        h[1] += damage;
        if (now - h[2] - h[0] >= 20) {
            h[2] = now - h[0];
            h[3] = 0;
        }
        h[3] += damage;
        float each = h[1] / Math.max(1, (now - h[0]) / 20f);
        p.displayClientMessage(Component.literal(String.format(Locale.ROOT, "%.0f   |   %.0f a second   |   best second %.0f", damage, each, h[3])), true);
        if (Feats.record(p, "workshop:dummy", h[3]) && h[3] > 30) Fx.popup(p.serverLevel(), dummy.position().add(0, 2.8, 0), "NEW BEST", 0xFFD45A, 1.2f);
        if (h[3] >= 200) Feats.earn(p, "workshop:hands");
    }

    private static boolean borrowed(WkMob mob, LivingEntity target, int tick) {
        if (!(mob.level() instanceof ServerLevel level) || target == null) return true;
        String key = "workshop_crate";
        if (tick == 0) {
            mob.getTags().removeIf(t -> t.startsWith(key));
            mob.addTag(key + "|" + target.getX() + "|" + target.getY() + "|" + target.getZ());
        }
        String[] at = mob.getTags().stream().filter(t -> t.startsWith(key)).findFirst().orElse("").split("\\|");
        if (at.length < 4) return true;
        Vec3 spot = new Vec3(Double.parseDouble(at[1]), Double.parseDouble(at[2]), Double.parseDouble(at[3]));
        if (tick < 26) {
            Fx.ring(level, YELLOW, spot.add(0, .15, 0), 4.5 - tick * .05, 30);
            level.sendParticles(STEEL, spot.x, spot.y + 24 - tick * .9, spot.z, 26, 1.6, .4, 1.6, 0);
            return false;
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(spot, spot).inflate(4.5, 3, 4.5), e -> e != mob && Hooks.mayHurt(mob, e))) {
            mob.strike(e, 1);
            Fx.launch(e, e.position().subtract(spot).multiply(1, 0, 1).normalize().scale(.7).add(0, .5, 0));
        }
        Fx.boom(level, mob, spot, 0);
        Fx.shake(level, spot, 40, 2.4f, 16);
        Fx.popup(level, spot.add(0, 2.5, 0), "SORRY!", 0xFFFFFF, 1.6f);
        Fx.sound(level, spot, Sounds.get("sfx.clang"), 2, .6f);
        return true;
    }

    // --- the people who moved in -------------------------------------------------------------------------------------

    /** Work in the morning, the market at noon, the long table in the evening, and back to where they live. */
    private static void company(ServerLevel level, ServerPlayer p) {
        MinecraftServer server = level.getServer();
        CompoundTag own = Workshop.Home.of(server).sub("own_places");
        long time = level.getDayTime() % 24000;
        String[] spots = time > 1500 && time < 5000 ? new String[]{"post", "trade", "pets", "research"} : time > 5500 && time < 8000 ? new String[]{"trader", "bath", "post", "long_table"} : time > 11000 && time < 13500 ? new String[]{"long_table", "show_anvil", "wardrobe"} : new String[0];
        List<WkNpc> all = new ArrayList<>();
        Facts.all(server).forEach((k, v) -> {
            if (!k.startsWith("workshop:resident_") || !v.equals("yes") || all.size() >= CROWD) return;
            String id = Content.all("npcs").keySet().stream().filter(n -> n.endsWith(":" + k.substring(18))).findFirst().orElse(null);
            if (id != null && MobSystem.find(level, id) instanceof WkNpc npc) all.add(npc);
        });
        for (WkNpc npc : all) {
            if (!own.contains(npc.contentId())) {
                own.putLong(npc.contentId(), npc.blockPosition().asLong());
                Workshop.Home.of(server).setDirty();
            }
            BlockPos to = spots.length == 0 ? BlockPos.of(own.getLong(npc.contentId())) : WorldSystem.find(server, "workshop:" + spots[Math.floorMod(npc.contentId().hashCode() + Workshop.day(server), spots.length)]);
            if (to == null) to = BlockPos.of(own.getLong(npc.contentId()));
            if (spots.length > 0) to = to.offset(Math.floorMod(npc.contentId().hashCode(), 5) - 2, 0, Math.floorMod(npc.contentId().hashCode() / 7, 3));
            double far = npc.distanceToSqr(Vec3.atCenterOf(to));
            // Out of reach they are moved in one go, and nobody should see that.
            BlockPos goal = to;
            if (far > 9 && (far < 190 || level.players().stream().noneMatch(w -> w.distanceTo(npc) < 32 || w.blockPosition().closerThan(goal, 32)))) npc.home(to);
        }
        for (WkNpc a : all) for (WkNpc b : all) {
            if (a == b || a.distanceToSqr(b) > 30 || a.distanceToSqr(p) > 200 || level.random.nextInt(3) != 0) continue;
            a.say(TALK[level.random.nextInt(TALK.length)]);
            return;
        }
    }
}

/** Takes a player along a line through the air. The seat is a display entity, is never saved, and nobody is hurt while they sit. */
final class Carrier {
    private record Trip(Entity seat, IntFunction<Vec3> path, int[] age, Consumer<ServerPlayer> end, Vec3 from) {}

    private static final Map<UUID, Trip> TRIPS = new HashMap<>();
    private static final Set<UUID> SEATS = new HashSet<>();

    private Carrier() {}

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Carrier::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            TRIPS.clear();
            SEATS.clear();
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> !TRIPS.containsKey(e.getUUID()) || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY));
        // The seat is gone when they come back, so they must not be left where it was.
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> {
            Trip t = TRIPS.get(h.player.getUUID());
            Keeper.of(h.player).sub("carrier").putBoolean("on", false);
            if (t == null) return;
            h.player.stopRiding();
            h.player.teleportTo(t.from.x, t.from.y, t.from.z);
        });
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((h, sender, server) -> back(h.player));
        // Whatever a restart left hanging in the air.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e instanceof Display && e.getTags().contains("wk_ride") && !SEATS.contains(e.getUUID())) Sched.in(1, e::discard);
        });
    }

    /** After a crash in the middle of a ride: to where it began, unless they are in another world by now. */
    private static void back(ServerPlayer p) {
        CompoundTag ride = Keeper.of(p).sub("carrier");
        if (!ride.getBoolean("on")) return;
        ride.putBoolean("on", false);
        if (!ride.getString("dim").equals(p.level().dimension().location().toString())) return;
        p.stopRiding();
        p.teleportTo(ride.getDouble("x"), ride.getDouble("y"), ride.getDouble("z"));
        p.resetFallDistance();
    }

    static Entity display(ServerLevel level, Vec3 at, String nbt) {
        try {
            Entity e = EntityType.loadEntityRecursive(TagParser.parseTag(nbt), level, x -> {
                x.moveTo(at.x, at.y, at.z, 0, 0);
                return x;
            });
            if (e == null) return null;
            e.getSelfAndPassengers().forEach(x -> SEATS.add(x.getUUID()));
            level.addFreshEntityWithPassengers(e);
            return e;
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String part(String block, double x, double y, double z, double w, double h, double d) {
        return String.format(Locale.ROOT, "{id:'minecraft:block_display',Tags:['wk_ride'],teleport_duration:2,view_range:4f,block_state:{Name:'%s'},transformation:{translation:[%.2ff,%.2ff,%.2ff],scale:[%.2ff,%.2ff,%.2ff],left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f]}", block, x, y, z, w, h, d);
    }

    private static String shape(String kind) {
        List<String> parts = switch (kind) {
            case "ball" -> List.of(part("minecraft:black_concrete", -.8, -.9, -.8, 1.6, .9, 1.6));
            case "rocket" -> List.of(part("minecraft:red_concrete", -.8, -3, -.8, 1.6, 3, 1.6), part("minecraft:white_concrete", -.9, -1, -.9, 1.8, .6, 1.8), part("workshop:brass_trim", -1.4, -3.4, -.15, 2.8, 1.2, .3), part("workshop:brass_trim", -.15, -3.4, -1.4, .3, 1.2, 2.8));
            case "plane" -> List.of(part("workshop:ruled_paper", -1.7, -.2, -1, 3.4, .06, 1.6), part("workshop:ruled_paper", -1, -.2, .6, 2, .06, 1), part("workshop:ruled_paper", -.4, -.2, 1.6, .8, .06, .9), part("workshop:ruled_paper", -.05, -.7, -1, .1, .5, 3));
            default -> List.of(part("workshop:pine_board", -.9, -.2, -.9, 1.8, .15, 1.8), part("workshop:pine_heartwood", -.9, -.05, -.9, .12, 1, .12), part("workshop:pine_heartwood", .78, -.05, -.9, .12, 1, .12), part("workshop:pine_heartwood", -.9, -.05, .78, .12, 1, .12), part("workshop:pine_heartwood", .78, -.05, .78, .12, 1, .12), part("workshop:painted_steel", -.95, .9, -.95, 1.9, .1, .1), part("workshop:painted_steel", -.95, .9, .85, 1.9, .1, .1), part("workshop:painted_steel", -.95, .9, -.95, .1, .1, 1.9), part("workshop:painted_steel", .85, .9, -.95, .1, .1, 1.9), part("workshop:riveted_beam", -.06, 2.6, -.06, .12, 40, .12));
        };
        String rest = String.join(",", parts.subList(1, parts.size()).stream().map(s -> s + "}").toList());
        return parts.get(0) + ",Passengers:[" + rest + "]}";
    }

    static void go(ServerPlayer p, String kind, IntFunction<Vec3> path, Consumer<ServerPlayer> end) {
        Vec3 at = path.apply(0);
        if (at == null || TRIPS.containsKey(p.getUUID())) return;
        p.closeContainer();
        p.stopRiding();
        Vec3 from = p.position();
        Entity seat = display(p.serverLevel(), at, shape(kind));
        if (seat == null) return;
        seat.setYRot(p.getYRot());
        TRIPS.put(p.getUUID(), new Trip(seat, path, new int[1], end, from));
        CompoundTag ride = Keeper.of(p).sub("carrier");
        ride.putBoolean("on", true);
        ride.putString("dim", p.level().dimension().location().toString());
        ride.putDouble("x", from.x);
        ride.putDouble("y", from.y);
        ride.putDouble("z", from.z);
        p.startRiding(seat, true);
        Workshop.say(p, "Sneak to let go.");
    }

    static boolean busy(ServerPlayer p) {
        return TRIPS.containsKey(p.getUUID());
    }

    /** Through these points at so many blocks a tick, slow at both ends. */
    static IntFunction<Vec3> along(List<Vec3> way, double speed) {
        double[] sum = new double[way.size()];
        for (int i = 1; i < sum.length; i++) sum[i] = sum[i - 1] + way.get(i).distanceTo(way.get(i - 1));
        double all = sum[sum.length - 1];
        int ticks = Math.max(20, (int) (all / speed));
        return t -> {
            if (t > ticks) return null;
            double f = (double) t / ticks, d = all * (f * f * (3 - 2 * f));
            int i = 1;
            while (i < sum.length - 1 && sum[i] < d) i++;
            return way.get(i - 1).lerp(way.get(i), sum[i] == sum[i - 1] ? 1 : Math.clamp((d - sum[i - 1]) / (sum[i] - sum[i - 1]), 0, 1));
        };
    }

    private static void tick(MinecraftServer server) {
        for (UUID id : List.copyOf(TRIPS.keySet())) {
            Trip t = TRIPS.get(id);
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            boolean off = p == null || !p.isAlive() || p.getVehicle() != t.seat;
            Vec3 at = off ? null : t.path.apply(++t.age[0]);
            if (at != null) {
                Vec3 step = at.subtract(t.seat.position());
                if (step.horizontalDistanceSqr() > .01) t.seat.setYRot((float) Math.toDegrees(Math.atan2(-step.x, step.z)));
                t.seat.setPos(at);
                // Where nothing ticks yet the seat would leave without them.
                t.seat.positionRider(p);
                continue;
            }
            TRIPS.remove(id);
            t.seat.getSelfAndPassengers().filter(e -> e instanceof Display).toList().forEach(e -> {
                SEATS.remove(e.getUUID());
                e.discard();
            });
            if (p == null) continue;
            Keeper.of(p).sub("carrier").putBoolean("on", false);
            p.stopRiding();
            p.resetFallDistance();
            WorkshopExtra.buff(p, MobEffects.SLOW_FALLING, off ? 300 : 40, 0);
            if (!off) t.end.accept(p);
        }
    }
}

/** The paper round: twice around the house through twelve rings on something folded in a hurry. */
final class Race {
    private static final int[] HEIGHT = {74, 60, 44, 30, 22, 34, 52, 66, 80, 62, 46, 64};
    private static final int LAPS = 2, LIMIT = 3600;
    private static final int[] STEPS = {110, 80, 60};

    private Race() {}

    private static Vec3 ring(Vec3 home, int i) {
        double a = Math.PI / 2 + (i + 1) * Math.PI / 6;
        return home.add(Math.cos(a) * 104, HEIGHT[i % 12], Math.sin(a) * 104);
    }

    static boolean start(ServerPlayer p, ServerLevel level) {
        WorldSystem.Site site = WorldSystem.site(p.server, "workshop:home");
        if (site == null || Carrier.busy(p)) return true;
        Vec3 home = Vec3.atCenterOf(site.center());
        BlockPos end = WorldSystem.find(p.server, "workshop:jib_end");
        Vec3 begin = p.position().add(0, 1, 0), out = end == null ? begin.add(p.getLookAngle().scale(8)) : Vec3.atCenterOf(end).add(0, 2, 13);
        Vec3[] at = {begin};
        double[] speed = {.8};
        int[] next = {0};
        long begun = level.getGameTime();
        Fx.title(p, Component.literal("THE PAPER ROUND"), Component.literal("Twice around the house. Look where you want to go"), 5, 40, 10);
        Fx.sound(level, p.position(), Sounds.get("sfx.whoosh"), 1, 1.2f);
        Carrier.go(p, "plane", t -> {
            // Out between the beams by itself, then it is theirs.
            if (t <= 20) return at[0] = begin.lerp(out, t / 20.);
            Vec3 look = p.getLookAngle();
            speed[0] = Math.clamp(speed[0] + .012 - look.y * .03, .7, 1.7);
            Vec3 to = at[0].add(look.scale(speed[0]));
            BlockHitResult wall = level.clip(new net.minecraft.world.level.ClipContext(at[0], to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
            if (wall.getType() != HitResult.Type.MISS || t > LIMIT || at[0].distanceTo(home) > 260) {
                Fx.popup(level, at[0].add(0, 1.5, 0), t > LIMIT ? "HOME FOR TEA" : "CRUMPLE.", 0xFFFFFF, 1.6f);
                Fx.sound(level, at[0], SoundEvents.BOOK_PAGE_TURN, 2, .6f);
                return null;
            }
            at[0] = to;
            Vec3 goal = ring(home, next[0]), flat = goal.subtract(home).multiply(1, 0, 1).normalize();
            double time = (level.getGameTime() - begun) / 20.;
            if (t % 3 == 0) hoop(level, p, goal, flat, true);
            if (t % 6 == 0) hoop(level, p, ring(home, next[0] + 1), flat, false);
            if (t % 5 == 0) p.displayClientMessage(Component.literal(String.format(Locale.ROOT, "Ring %d of %d   |   %.1f", next[0] + 1, 12 * LAPS, time)), true);
            if (to.distanceTo(goal) > 7.5) return to;
            Fx.sound(level, to, Sounds.get("sfx.ding"), 1, .8f + next[0] * .03f);
            speed[0] = Math.min(1.7, speed[0] + .2);
            if (++next[0] < 12 * LAPS) return to;
            done(p, time);
            return null;
        }, q -> WorldSystem.warp(q, "workshop:crane_top"));
        return true;
    }

    private static void hoop(ServerLevel level, ServerPlayer p, Vec3 c, Vec3 out, boolean now) {
        for (int i = 0; i < (now ? 28 : 12); i++) {
            double a = i * Math.PI * 2 / (now ? 28 : 12);
            level.sendParticles(p, now ? WorkshopExtra.YELLOW : ParticleTypes.CLOUD, true, c.x + out.x * Math.cos(a) * 6, c.y + Math.sin(a) * 6, c.z + out.z * Math.cos(a) * 6, 1, 0, 0, 0, 0);
        }
    }

    static void done(ServerPlayer p, double time) {
        boolean best = Feats.record(p, "workshop:plane", time);
        Fx.title(p, Component.literal(String.format(Locale.ROOT, "%.1f SECONDS", time)), Component.literal(best ? "A new best" : "Round and back"), 5, 60, 20);
        if (time < 60) Feats.earn(p, "workshop:plane_gold");
        CompoundTag had = Keeper.of(p).sub("workshop_plane");
        for (int i = 0; i < STEPS.length; i++) {
            if (time > STEPS[i] || had.getBoolean("s" + i)) continue;
            had.putBoolean("s" + i, true);
            Hooks.run(p, List.of(new String[]{"give:worldkeepers:coin*20", "give:workshop:last_part*6", "give:workshop:master_rivet*2"}[i], "xp:60"));
        }
        p.sendSystemMessage(Component.literal("HALF PAST: \"" + (time < 60 ? "I blinked, and I do not have eyelids." : time < 80 ? "Quick. I would not say on time. I would say quick." : time < 110 ? "A respectable hour. For a minute." : "You came back. That is the main thing with paper.") + "\""));
        Hooks.signal(p, "workshop:paper_round");
    }
}

/** A buildings file, read again so that a room can grow around whatever its owner has built, and small buildings fit into a pocket. */
record Stamp(int[] size, int[] base, BlockState[] palette, char[] at, List<JsonObject> marks) {
    private static final Map<String, Stamp> READ = new HashMap<>();

    static Stamp of(String id) {
        return READ.computeIfAbsent(id, Stamp::read);
    }

    private static Stamp read(String id) {
        try (InputStream raw = Content.build(id)) {
            if (raw == null) throw new IOException("no file");
            DataInputStream in = new DataInputStream(new GZIPInputStream(raw, 1 << 16));
            JsonObject head = JsonParser.parseString(new String(in.readNBytes(in.readInt()), StandardCharsets.UTF_8)).getAsJsonObject();
            int[] size = ints(Content.list(head, "size"));
            byte[] b = in.readNBytes(size[0] * size[1] * size[2] * 2);
            char[] at = new char[b.length / 2];
            for (int i = 0; i < at.length; i++) at[i] = (char) (b[2 * i] & 255 | (b[2 * i + 1] & 255) << 8);
            List<BlockState> palette = new ArrayList<>();
            for (String s : Content.strings(head, "palette")) palette.add(BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), s, false).blockState());
            return new Stamp(size, ints(Content.list(head, "base")), palette.toArray(BlockState[]::new), at, Content.objects(Content.get("builds", id), "marks"));
        } catch (IOException | CommandSyntaxException e) {
            throw new IllegalStateException(id, e);
        }
    }

    private static int[] ints(JsonArray a) {
        return new int[]{a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()};
    }

    BlockState get(int x, int y, int z) {
        int v = at[(y * size[2] + z) * size[0] + x];
        return v == 0 ? null : palette[v - 1];
    }

    boolean fits(ServerLevel level, BlockPos to) {
        for (int y = 0; y < size[1]; y++) for (int z = 0; z < size[2]; z++) for (int x = 0; x < size[0]; x++) {
            BlockState want = get(x, y, z);
            if (want != null && !want.isAir() && y > base[1] && !level.getBlockState(to.offset(x - base[0], y - base[1], z - base[2])).canBeReplaced()) return false;
        }
        return true;
    }

    /** old: what stood here before. Everything that differs from it was changed by hand and stays. Null: only fill what is free. */
    int lay(ServerLevel level, BlockPos to, Stamp old, boolean mine) {
        int n = 0;
        BlockPos.MutableBlockPos c = new BlockPos.MutableBlockPos();
        for (int y = 0; y < size[1]; y++) for (int z = 0; z < size[2]; z++) for (int x = 0; x < size[0]; x++) {
            BlockState want = get(x, y, z), was = old == null ? null : old.get(x, y, z);
            if (want == null && was == null) continue;
            if (want == null) want = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
            c.set(to.getX() + x - base[0], to.getY() + y - base[1], to.getZ() + z - base[2]);
            BlockState now = level.getBlockState(c);
            if (now == want || !now.canBeReplaced() && (was == null || !now.is(was.getBlock())) && !(mine && y <= base[1])) continue;
            if (level.getBlockEntity(c) != null) continue;
            level.setBlock(c, want, 2 | 16);
            if (mine) WorldSystem.placed(level, c.immutable());
            n++;
        }
        return n;
    }
}

/** Ground that belongs to somebody: the plots with a stake in them, and everybody's own room. */
final class Claims {
    private static final int PLOTS = 10, HIGH = 42;
    private static final int[][] HALF = {{8, 8}, {6, 7}, {8, 7}};
    private static final BlockPos FIRST_ROOM = new BlockPos(6000, 190, 6000);
    static final int[] ROOM_PRICE = {4, 8, 14, 20};

    /** The only dimension with claims. */
    private static ResourceKey<Level> where = Worldkeepers.dimension(WorkshopExtra.NS);
    /** Of this server, as long as nobody claims or gives up anything. */
    private static MinecraftServer known;
    private static Map<String, BoundingBox> boxes = Map.of();

    private Claims() {}

    static void init() {
        Hooks.use("workshop:plot", (p, level, pos, stack) -> stake(p, level, pos));
        Hooks.use("workshop:room", (p, level, pos, stack) -> door(p, level));
        Hooks.use("workshop:room_plans", (p, level, pos, stack) -> plans(p, level));
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> !(player instanceof ServerPlayer p) || may(p, pos, true));
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!(player instanceof ServerPlayer p) || !Worldkeepers.ns(level).equals(WorkshopExtra.NS)) return InteractionResult.PASS;
            ItemStack held = p.getItemInHand(hand);
            boolean builds = held.getItem() instanceof BlockItem || held.getItem() instanceof BucketItem || held.getItem() instanceof FlintAndSteelItem || held.is(Items.FIRE_CHARGE) || held.getItem() instanceof HangingEntityItem || held.getItem() instanceof DiggerItem;
            boolean opens = level.getBlockEntity(hit.getBlockPos()) instanceof MenuProvider;
            if (!builds && !opens) return InteractionResult.PASS;
            return may(p, hit.getBlockPos(), true) && may(p, hit.getBlockPos().relative(hit.getDirection()), true) ? InteractionResult.PASS : InteractionResult.FAIL;
        });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack held = player.getItemInHand(hand);
            if (!(player instanceof ServerPlayer p) || !(held.getItem() instanceof BucketItem) || !(p.pick(6, 0, true) instanceof BlockHitResult hit)) return InteractionResultHolder.pass(held);
            return may(p, hit.getBlockPos(), true) && may(p, hit.getBlockPos().relative(hit.getDirection()), true) ? InteractionResultHolder.pass(held) : InteractionResultHolder.fail(held);
        });
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> !(player instanceof ServerPlayer p) || may(p, pos, true) ? InteractionResult.PASS : InteractionResult.FAIL);
        AttackEntityCallback.EVENT.register((player, level, hand, e, hit) -> !(player instanceof ServerPlayer p) || !thing(e) || may(p, e.blockPosition(), true) ? InteractionResult.PASS : InteractionResult.FAIL);
        UseEntityCallback.EVENT.register((player, level, hand, e, hit) -> !(player instanceof ServerPlayer p) || !thing(e) || may(p, e.blockPosition(), true) ? InteractionResult.PASS : InteractionResult.FAIL);
    }

    /** Built things that are not blocks. */
    static boolean thing(Entity e) {
        return e instanceof HangingEntity || e instanceof ArmorStand || e instanceof VehicleEntity;
    }

    static CompoundTag all(MinecraftServer server) {
        return Workshop.Home.of(server).sub("claims");
    }

    static BoundingBox box(MinecraftServer server, String key) {
        if (key.startsWith("room_")) {
            BlockPos c = room(all(server).getCompound(key).getInt("n"));
            return new BoundingBox(c.getX() - 26, c.getY() - 30, c.getZ() - 26, c.getX() + 26, c.getY() + 58, c.getZ() + 26);
        }
        int i = Integer.parseInt(key.substring(5));
        BlockPos c = WorldSystem.find(server, "workshop:plot_" + i);
        int[] h = i < HALF.length ? HALF[i] : new int[]{9, 9};
        return c == null ? null : new BoundingBox(c.getX() - h[0], c.getY() - 5, c.getZ() - h[1], c.getX() + h[0], c.getY() + HIGH, c.getZ() + h[1]);
    }

    private static Map<String, BoundingBox> boxes(MinecraftServer server) {
        if (known != server) {
            Map<String, BoundingBox> now = new HashMap<>();
            for (String key : all(server).getAllKeys()) {
                BoundingBox b = box(server, key);
                if (b != null) now.put(key, b);
            }
            boxes = now;
            known = server;
        }
        return boxes;
    }

    /** The key of the claim that holds this place, or null. Pistons, fluids and hoppers of all worlds ask this. */
    static String at(BlockGetter level, BlockPos pos) {
        if (!(level instanceof ServerLevel s) || s.dimension() != where) return null;
        for (var e : boxes(s.getServer()).entrySet()) if (e.getValue().isInside(pos)) return e.getKey();
        return null;
    }

    static boolean friend(CompoundTag claim, ServerPlayer p) {
        return claim.getUUID("owner").equals(p.getUUID()) || claim.getList("friends", 8).stream().anyMatch(t -> t.getAsString().equals(p.getStringUUID()));
    }

    static boolean may(ServerPlayer p, BlockPos pos, boolean tell) {
        String key = at(p.level(), pos);
        if (key == null || p.getAbilities().instabuild && p.hasPermissions(2)) return true;
        CompoundTag claim = all(p.server).getCompound(key);
        if (friend(claim, p)) return true;
        if (tell) Workshop.say(p, "This belongs to " + claim.getString("name") + ". You could ask.");
        return false;
    }

    static void claim(ServerPlayer p, String key, int n) {
        CompoundTag c = new CompoundTag();
        c.putUUID("owner", p.getUUID());
        c.putString("name", p.getGameProfile().getName());
        c.putInt("n", n);
        all(p.server).put(key, c);
        known = null;
        Workshop.Home.of(p.server).setDirty();
    }

    private static boolean stake(ServerPlayer p, ServerLevel level, BlockPos pos) {
        String key = null;
        double best = 400;
        for (int i = 0; i < PLOTS; i++) {
            BlockPos c = WorldSystem.find(p.server, "workshop:plot_" + i);
            if (c == null || c.distSqr(pos) >= best) continue;
            best = c.distSqr(pos);
            key = "plot_" + i;
        }
        if (key == null) return Workshop.say(p, "A stake without a plot. It looks a little lost.");
        CompoundTag all = all(p.server), had = all.getCompound(key);
        String plot = key;
        if (!all.contains(key)) {
            long mine = all.getAllKeys().stream().filter(k -> k.startsWith("plot_") && all.getCompound(k).getUUID("owner").equals(p.getUUID())).count();
            if (mine >= 2) return Workshop.say(p, "You have two already. Leave some ground for the others.");
            Board.open(p, "Nobody's ground", 1, Map.of(4, new Board.Key(Board.icon(WorkshopExtra.item("last_part"), "Tie a ribbon on it", "Costs 2 Last Parts.", "Only you and your friends can", "build, break or open anything here."), q -> {
                q.closeContainer();
                if (all(q.server).contains(plot) || !WorkshopExtra.charge(q, "last_part", 2)) return;
                claim(q, plot, 0);
                Fx.popup(level, pos.getCenter().add(0, 1, 0), "MINE!", 0xFFD45A, 1.6f);
                Fx.sound(level, pos.getCenter(), Sounds.get("sfx.place"), 1, 1);
                Feats.earn(q, "workshop:ground");
                Hooks.signal(q, "workshop:claimed");
            })));
            return true;
        }
        if (!had.getUUID("owner").equals(p.getUUID())) return Workshop.say(p, had.getString("name") + "'s. The ribbon says so.");
        Hooks.signal(p, "workshop:claimed");
        Map<Integer, Board.Key> keys = new HashMap<>();
        friends(p, had, keys);
        keys.put(17, new Board.Key(Board.icon(Items.BARRIER, "Take the ribbon off", "The ground is anybody's again.", "What you built stays standing.", "You get the 2 Last Parts back."), q -> {
            all(q.server).remove(plot);
            known = null;
            Workshop.Home.of(q.server).setDirty();
            Workshop.give(q, "workshop:last_part*2");
            q.closeContainer();
        }));
        Board.open(p, "Your ground", 2, keys);
        return true;
    }

    /** One head for everybody who is about. */
    private static void friends(ServerPlayer p, CompoundTag claim, Map<Integer, Board.Key> keys) {
        int i = 0;
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) {
            if (o == p || i > 7) continue;
            boolean in = friend(claim, o);
            keys.put(i++, new Board.Key(Board.icon(in ? Items.LIME_DYE : Items.GRAY_DYE, o.getGameProfile().getName(), in ? "May build here. Click to stop that." : "Click to let them build here."), q -> {
                ListTag list = claim.getList("friends", 8);
                if (!list.removeIf(t -> t.getAsString().equals(o.getStringUUID()))) list.add(StringTag.valueOf(o.getStringUUID()));
                claim.put("friends", list);
                Workshop.Home.of(q.server).setDirty();
                q.closeContainer();
                Workshop.say(q, o.getGameProfile().getName() + (friend(claim, o) ? " may build here now." : " may only look now."));
            }));
        }
        if (i == 0) keys.put(0, new Board.Key(Board.icon(Items.GRAY_DYE, "Nobody else is about", "Friends who are here can be let in."), q -> {}));
    }

    // --- rooms -------------------------------------------------------------------------------------------------------

    static BlockPos room(int n) {
        return FIRST_ROOM.offset(n % 32 * 192, 0, n / 32 * 192);
    }

    private static BlockPos inside(int n, int stage) {
        for (JsonObject m : Stamp.of("workshop:room_" + stage).marks()) {
            if (!m.get("k").getAsString().equals("point:room_in")) continue;
            JsonArray a = m.getAsJsonArray("p");
            return room(n).offset(a.get(0).getAsInt() - 26, a.get(1).getAsInt() - 30, a.get(2).getAsInt() - 26);
        }
        return room(n).above();
    }

    private static boolean door(ServerPlayer p, ServerLevel level) {
        String here = at(level, p.blockPosition());
        if (here != null && here.startsWith("room_")) {
            WorldSystem.warp(p, "workshop:name_door");
            return true;
        }
        CompoundTag all = all(p.server);
        String mine = "room_" + p.getStringUUID();
        if (!all.contains(mine)) {
            int n = (int) all.getAllKeys().stream().filter(k -> k.startsWith("room_")).count();
            claim(p, mine, n);
            Stamp.of("workshop:room_0").lay(level, room(n), null, false);
            Feats.earn(p, "workshop:home_owner");
            Workshop.say(p, "It was always going to be yours. It only needed you to open it.");
        }
        Hooks.signal(p, "workshop:own_door");
        Map<Integer, Board.Key> keys = new LinkedHashMap<>();
        int i = 1;
        for (String key : all.getAllKeys()) {
            if (!key.startsWith("room_") || !key.equals(mine) && i > 26) continue;
            CompoundTag c = all.getCompound(key);
            keys.put(key.equals(mine) ? 0 : i++, new Board.Key(Board.icon(WorkshopExtra.item(key.equals(mine) ? "name_door" : "pine_board"), key.equals(mine) ? "Your room" : c.getString("name") + "'s room", key.equals(mine) ? "Come in." : "Look, do not touch."), q -> {
                q.closeContainer();
                WorldSystem.warp(q, level, inside(c.getInt("n"), c.getInt("stage")));
            }));
        }
        if (keys.size() == 1) keys.get(0).press().accept(p);
        else Board.open(p, "Whose room?", 3, keys);
        return true;
    }

    private static boolean plans(ServerPlayer p, ServerLevel level) {
        String key = at(level, p.blockPosition());
        if (key == null || !key.equals("room_" + p.getStringUUID())) return Workshop.say(p, "Somebody else's plans. Very neat.");
        CompoundTag c = all(p.server).getCompound(key);
        int stage = c.getInt("stage");
        if (stage > 0) Hooks.signal(p, "workshop:room_grown");
        Map<Integer, Board.Key> keys = new HashMap<>();
        if (stage < ROOM_PRICE.length) keys.put(4, new Board.Key(Board.icon(WorkshopExtra.item("last_part"), new String[]{"More garden", "Another floor", "A tower", "A pond and a bath"}[stage], "Costs " + ROOM_PRICE[stage] + " Last Parts.", "Everything you built stays."), q -> {
            q.closeContainer();
            if (c.getInt("stage") != stage || !WorkshopExtra.charge(q, "last_part", ROOM_PRICE[stage])) return;
            grow(q, level, c);
        }));
        else keys.put(4, new Board.Key(Board.icon(Items.CLOCK, "It is as big as it gets", "Any bigger and it would be a place."), q -> {}));
        friends(p, c, new HashMap<>());
        Board.open(p, "Plans for your room", 1, keys);
        return true;
    }

    static void grow(ServerPlayer p, ServerLevel level, CompoundTag c) {
        int stage = c.getInt("stage");
        BlockPos at = room(c.getInt("n"));
        Stamp.of("workshop:room_" + (stage + 1)).lay(level, at, Stamp.of("workshop:room_" + stage), false);
        c.putInt("stage", stage + 1);
        Workshop.Home.of(p.server).setDirty();
        Fx.shake(level, p.position(), 40, 1.6f, 30);
        Fx.sound(level, p.position(), Sounds.get("sfx.build"), 2, .8f);
        WorldSystem.warp(p, level, inside(c.getInt("n"), stage + 1));
        Workshop.say(p, "It has stretched. Rooms do, if they are asked nicely and paid.");
        Hooks.signal(p, "workshop:room_grown");
        if (stage + 1 == ROOM_PRICE.length) Feats.earn(p, "workshop:room_four");
    }
}

/** A chest screen where the things in it are buttons. */
final class Board extends ChestMenu {
    record Key(ItemStack icon, Consumer<ServerPlayer> press) {}

    private final Map<Integer, Key> keys;

    private Board(int id, Inventory inv, SimpleContainer box, int rows, Map<Integer, Key> keys) {
        super(List.of(MenuType.GENERIC_9x1, MenuType.GENERIC_9x2, MenuType.GENERIC_9x3, MenuType.GENERIC_9x4, MenuType.GENERIC_9x5, MenuType.GENERIC_9x6).get(rows - 1), id, inv, box, rows);
        this.keys = keys;
    }

    static void open(ServerPlayer p, String title, int rows, Map<Integer, Key> keys) {
        SimpleContainer box = new SimpleContainer(rows * 9);
        keys.forEach((i, k) -> box.setItem(i, k.icon.copy()));
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> new Board(id, inv, box, rows, keys), Component.literal(title)));
    }

    static ItemStack icon(Item item, String name, String... lines) {
        return icon(new ItemStack(item), name, lines);
    }

    static ItemStack icon(ItemStack stack, String name, String... lines) {
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(s -> s.withItalic(false).withColor(0xFFD45A)));
        stack.set(DataComponents.LORE, new ItemLore(Arrays.stream(lines).<Component>map(l -> Component.literal(l).withStyle(s -> s.withItalic(false).withColor(0xC9D2DA))).toList()));
        return stack;
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        Key key = keys.get(slot);
        if (key != null && type == ClickType.PICKUP && player instanceof ServerPlayer p) key.press.accept(p);
        if (player.containerMenu == this) sendAllDataToRemote();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }
}

/** The post, the research desk, the price board, the wardrobe and the basket. */
final class Desk {
    private record Letter(String world, String who, String text, String gift) {}

    record Good(String id, int lot, int price) {}

    private record Prize(int at, String give, String what) {}

    private static final int BOX = 27;
    private static final ResourceLocation STUDY = ResourceLocation.fromNamespaceAndPath("workshop", "research");

    private static final List<Letter> LETTERS = List.of(
            new Letter("workshop", "SPARE", "I live forty steps from you. I wanted to see if it works. It does.", "workshop:cupmoss_tea*2"),
            new Letter("workshop", "Halyard", "You can see your roof from here. There is a hat on it. Is it yours?", "minecraft:feather*4"),
            new Letter("workshop", "Margin", "Somebody has written HELLO on the sheet. In very large letters. I have written HELLO back.", "minecraft:paper*8"),
            new Letter("firstmark", "Wilf's mother", "He writes that he is fine. He always writes that he is fine. The jam is for you, he has his own.", "minecraft:honey_bottle*2"),
            new Letter("firstmark", "The ferry", "We go every hour now. Before, we only went. Thank you.", "worldkeepers:coin*6"),
            new Letter("buried_sun", "Lodd's sister", "He left his second coat here. It is sitting in his chair. Tell him it says hello.", "workshop:kiln_coal*6"),
            new Letter("buried_sun", "A baker, below", "I put your name on a loaf. It came out YOU. It was a short loaf.", "minecraft:bread*6"),
            new Letter("last_migration", "Ottoline's cousin", "The children have named a hill after you. It is not a big hill. They say it is early days.", "workshop:waywool*6"),
            new Letter("last_migration", "The lead cart", "The wheel you mended still squeaks. We have decided that is its voice.", "worldkeepers:coin*8"),
            new Letter("sleeping_kingdom", "Barnaby's neighbour", "Barnaby has darned my blanket again. I can no longer find the blanket. Very warm.", "workshop:moth_silk*4"),
            new Letter("bone_orchard", "Vetch's teacher", "The trees ask after you. I know how that sounds.", "workshop:rib_apple*5"),
            new Letter("borrowed_moon", "Ines's crew", "Somebody handed in a chair. Not one of ours. Very comfortable. We are not looking for the owner very hard.", "workshop:tide_salt*6"),
            new Letter("seventh_expedition", "The Sixth, all of us", "We heard about Seven. We are pleased, and only a bit jealous.", "minecraft:firework_rocket*8"),
            new Letter("false_heaven", "A clerk", "I made a mistake today. Nobody noticed. I made another to be sure.", "minecraft:gold_ingot*3"),
            new Letter("empty_throne", "Somebody at the bench", "I put the lamp where you said. It is a good corner. I sit there now.", "minecraft:glowstone_dust*8"));

    static final List<Good> GOODS = List.of(new Good("workshop:raincress", 8, 4), new Good("workshop:kiln_coal", 8, 5), new Good("workshop:waywool", 8, 6), new Good("workshop:moth_silk", 8, 7), new Good("workshop:rib_apple", 8, 6), new Good("workshop:tide_salt", 8, 7), new Good("workshop:tack_scrap", 8, 5), new Good("minecraft:wheat", 16, 3), new Good("minecraft:iron_ingot", 8, 6));

    private static final List<Prize> PRIZES = List.of(new Prize(3, "give:workshop:plan_shed", "Blueprint: a shed"), new Prize(6, "give:workshop:globe_home", "A small globe of home"), new Prize(10, "", "One more heart"), new Prize(14, "give:workshop:plan_well", "Blueprint: a well"), new Prize(18, "give:workshop:plan_stall", "Blueprint: a stall"),
            new Prize(23, "give:workshop:ship_bottle*2", "Two ships, both in bottles"), new Prize(28, "give:workshop:plan_pergola", "Blueprint: something to grow things on"), new Prize(34, "", "One more heart"), new Prize(40, "give:workshop:plan_fountain", "Blueprint: a fountain"), new Prize(50, "give:workshop:plan_watch", "Blueprint: a watchtower"));

    private Desk() {}

    static void init() {
        Hooks.use("workshop:post", (p, level, pos, stack) -> post(p));
        Hooks.use("workshop:research", (p, level, pos, stack) -> research(p, stack));
        Hooks.use("workshop:trade", (p, level, pos, stack) -> trade(p));
        Hooks.use("workshop:wardrobe", (p, level, pos, stack) -> wardrobe(p));
        Hooks.use("workshop:pets", (p, level, pos, stack) -> pets(p, level, pos));
        // A dead pet is in no world any more, so it is struck off the list when it dies.
        ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
            if (e instanceof TamableAnimal a && a.getOwner() instanceof ServerPlayer p) Keeper.of(p).tag().getList("workshop_pets", 8).removeIf(id -> id.getAsString().equals(a.getStringUUID()));
        });
        for (String plan : List.of("shed", "well", "stall", "pergola", "watch", "fountain")) Hooks.use("workshop:plan_" + plan, (p, level, pos, stack) -> unfold(p, level, stack, plan));
    }

    static void enter(ServerPlayer p) {
        study(p);
        Workshop.Home home = Workshop.Home.of(p.server);
        home.sub("post_names").putString(p.getStringUUID(), p.getGameProfile().getName());
        home.setDirty();
        letter(p);
        int n = box(p.server, p.getStringUUID()).size();
        if (n > 0 && Workshop.done(p.server, "wet")) Sched.in(120, () -> p.sendSystemMessage(Component.literal("There " + (n == 1 ? "is something" : "are " + n + " things") + " for you at the post desk.")));
    }

    // --- post --------------------------------------------------------------------------------------------------------

    private static ListTag box(MinecraftServer server, String who) {
        CompoundTag mail = Workshop.Home.of(server).sub("mail");
        if (!mail.contains(who, 9)) mail.put(who, new ListTag());
        return mail.getList(who, 10);
    }

    static boolean send(MinecraftServer server, String to, String from, String text, ItemStack stack) {
        ListTag box = box(server, to);
        if (box.size() >= BOX) return false;
        CompoundTag c = new CompoundTag();
        c.putString("from", from);
        c.putString("text", text);
        if (!stack.isEmpty()) c.put("item", stack.save(server.registryAccess()));
        box.add(c);
        Workshop.Home.of(server).setDirty();
        return true;
    }

    /** One a day, from a world that is settled. */
    private static void letter(ServerPlayer p) {
        if (!Workshop.done(p.server, "wet") || box(p.server, p.getStringUUID()).size() >= BOX || !WorkshopExtra.daily(p, "letter")) return;
        List<Letter> can = LETTERS.stream().filter(l -> l.world.equals("workshop") || !Facts.get(p.server, l.world + ":resolution").equals(Facts.UNKNOWN) || l.world.equals("firstmark")).toList();
        CompoundTag days = Keeper.of(p).sub("workshop_days");
        int n = days.getInt("letters");
        days.putInt("letters", n + 1);
        Letter l = can.get(Math.floorMod(n * 4 + p.getUUID().hashCode(), can.size()));
        String[] gift = l.gift.split("\\*");
        send(p.server, p.getStringUUID(), l.who, l.text, new ItemStack(WorkshopExtra.item(gift[0]), Integer.parseInt(gift[1])));
    }

    private static String[] wrap(String text) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String w : text.split(" ")) {
            if (line.length() + w.length() > 36) {
                out.add(line.toString().trim());
                line.setLength(0);
            }
            line.append(w).append(' ');
        }
        out.add(line.toString().trim());
        return out.toArray(String[]::new);
    }

    private static boolean post(ServerPlayer p) {
        letter(p);
        ListTag box = box(p.server, p.getStringUUID());
        Map<Integer, Board.Key> keys = new HashMap<>();
        for (int i = 0; i < Math.min(BOX, box.size()); i++) {
            CompoundTag c = box.getCompound(i);
            ItemStack in = ItemStack.parseOptional(p.registryAccess(), c.getCompound("item"));
            keys.put(i, new Board.Key(Board.icon(in.isEmpty() ? new ItemStack(Items.PAPER) : in.copy(), "From " + c.getString("from"), wrap(c.getString("text").isEmpty() ? in.getHoverName().getString() : c.getString("text"))), q -> {
                if (!box.removeIf(t -> t == c)) return;
                Workshop.Home.of(q.server).setDirty();
                if (!c.getString("text").isEmpty()) q.sendSystemMessage(Component.literal(c.getString("from") + " writes: \"" + c.getString("text") + "\""));
                if (!in.isEmpty()) dev.worldkeepers.story.StorySystem.give(q, in.copy());
                Fx.sound(q.serverLevel(), q.position(), Sounds.get("sfx.page"), 1, 1.1f);
                post(q);
            }));
        }
        int slot = BOX;
        CompoundTag names = Workshop.Home.of(p.server).sub("post_names");
        String own = p.getStringUUID();
        List<String> to = new ArrayList<>(names.getAllKeys().stream().filter(id -> !id.equals(own)).limit(17).toList());
        to.add(own);
        for (String id : to) {
            keys.put(slot++, new Board.Key(Board.icon(Items.PLAYER_HEAD, "Send to " + (id.equals(own) ? "yourself" : names.getString(id)), "Sends what you hold in your hand.", "A written book makes a fine letter."), q -> {
                ItemStack held = q.getMainHandItem();
                if (held.isEmpty()) {
                    Workshop.say(q, "An empty parcel. It is the thought, but it is not much of one.");
                    return;
                }
                if (!send(q.server, id, q.getGameProfile().getName(), "", held)) {
                    Workshop.say(q, "Their box is full.");
                    return;
                }
                q.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                Feats.count(q, "workshop:post", 1);
                Fx.sound(q.serverLevel(), q.position(), Sounds.get("sfx.whoosh"), 1, 1.3f);
                ServerPlayer there = q.server.getPlayerList().getPlayer(UUID.fromString(id));
                if (there != null) there.sendSystemMessage(Component.literal(q.getGameProfile().getName() + " has sent you something. It is at the post desk."));
                q.closeContainer();
            }));
        }
        Board.open(p, "Your post", 5, keys);
        return true;
    }

    // --- research ----------------------------------------------------------------------------------------------------

    /** Things that pile up. Nothing with an edge, and nothing there is only one of. */
    static boolean isFind(ItemStack s) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(s.getItem());
        if (s.isEmpty() || s.getMaxStackSize() == 1 || s.has(DataComponents.CUSTOM_NAME)) return false;
        JsonObject block = Content.get("blocks", id.toString());
        return Content.get("items", id.toString()) != null || block != null && Content.str(block, "shape", "").endsWith("plant");
    }

    private static boolean research(ServerPlayer p, ItemStack held) {
        CompoundTag known = Keeper.of(p).sub("workshop_finds");
        if (isFind(held) && !known.contains(key(held))) {
            learn(p, List.of(held));
            return true;
        }
        int n = known.size();
        Prize next = PRIZES.stream().filter(z -> z.at > n).findFirst().orElse(null);
        List<ItemStack> fresh = finds(p).stream().filter(s -> isFind(s) && !known.contains(key(s))).toList();
        Map<Integer, Board.Key> keys = new HashMap<>();
        keys.put(3, new Board.Key(Board.icon(Items.WRITABLE_BOOK, n + " finds on the shelf", next == null ? "The shelf is full. So is the shelf's heart." : "At " + next.at + ": " + next.what), q -> {}));
        keys.put(5, new Board.Key(Board.icon(Items.BUNDLE, "Lay out everything new", "One of each kind from your bag.", (int) fresh.stream().map(Desk::key).distinct().count() + " new ones in there."), q -> {
            q.closeContainer();
            learn(q, finds(q).stream().filter(s -> isFind(s) && !Keeper.of(q).sub("workshop_finds").contains(key(s))).toList());
        }));
        Board.open(p, "The research desk", 1, keys);
        return true;
    }

    private static String key(ItemStack s) {
        return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
    }

    /** The bag, and the papers in the journal. */
    private static List<ItemStack> finds(ServerPlayer p) {
        return java.util.stream.Stream.concat(p.getInventory().items.stream(), dev.worldkeepers.story.Papers.stacks(p).stream()).toList();
    }

    static void learn(ServerPlayer p, List<ItemStack> stacks) {
        CompoundTag known = Keeper.of(p).sub("workshop_finds");
        int before = known.size();
        for (ItemStack s : stacks) {
            if (known.contains(key(s))) continue;
            known.putBoolean(key(s), true);
            dev.worldkeepers.story.StorySystem.take(p, key(s), 1);
        }
        int now = known.size();
        if (now == before) {
            Workshop.say(p, "Nothing in there that the shelf has not seen.");
            return;
        }
        Feats.count(p, "workshop:scholar", now - before);
        Hooks.run(p, List.of("xp:" + 15 * (now - before)));
        Hooks.signal(p, "workshop:researched", now - before);
        Fx.sound(p.serverLevel(), p.position(), Sounds.get("sfx.page"), 1, 1);
        Workshop.say(p, now + " finds on the shelf.");
        for (Prize z : PRIZES) {
            if (z.at <= before || z.at > now) continue;
            if (!z.give.isEmpty()) Hooks.run(p, List.of(z.give));
            p.sendSystemMessage(Component.literal("The shelf gives something back: " + z.what + "."));
            Fx.sound(p.serverLevel(), p.position(), Sounds.get("sfx.quest_done"), 1, 1);
        }
        study(p);
    }

    /** The hearts from the shelf. */
    static void study(ServerPlayer p) {
        int n = Keeper.of(p).sub("workshop_finds").size(), hearts = (n >= 10 ? 1 : 0) + (n >= 34 ? 1 : 0);
        var health = p.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        AttributeModifier has = health.getModifier(STUDY);
        if (has != null && has.amount() == hearts * 2 || has == null && hearts == 0) return;
        health.removeModifier(STUDY);
        if (hearts > 0) health.addTransientModifier(new AttributeModifier(STUDY, hearts * 2, AttributeModifier.Operation.ADD_VALUE));
    }

    private static boolean unfold(ServerPlayer p, ServerLevel level, ItemStack stack, String plan) {
        if (!(p.pick(12, 0, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return Workshop.say(p, "Point it at some ground.");
        Stamp s = Stamp.of("workshop:plan_" + plan);
        BlockPos at = hit.getBlockPos();
        for (int x = -s.base()[0]; x <= s.base()[0]; x += Math.max(1, s.base()[0])) for (int z = -s.base()[2]; z <= s.base()[2]; z += Math.max(1, s.base()[2])) {
            BlockPos c = at.offset(x, 1, z);
            if (!Claims.may(p, c, true)) return true;
            if (WorldSystem.siteAt(level, c, 0) != null && Claims.at(level, c) == null) return Workshop.say(p, "Not on somebody's doorstep. Your own ground, or open country.");
        }
        if (!s.fits(level, at)) return Workshop.say(p, "It needs " + s.size()[0] + " by " + s.size()[2] + " steps of level, empty ground.");
        s.lay(level, at, null, true);
        if (!p.getAbilities().instabuild) stack.shrink(1);
        Fx.popup(level, at.getCenter().add(0, 3, 0), "UNFOLDED!", 0xFFD45A, 1.6f);
        Fx.sound(level, at.getCenter(), Sounds.get("sfx.build"), 1.5f, 1);
        level.sendParticles(ParticleTypes.CLOUD, at.getX(), at.getY() + 2, at.getZ(), 60, 3, 1, 3, .02);
        return true;
    }

    // --- prices ------------------------------------------------------------------------------------------------------

    /** What a lot brings today. Every lot sold makes the next one cheaper, every day forgets one sale. */
    static int price(MinecraftServer server, int i, boolean buy) {
        Good g = GOODS.get(i);
        long day = Workshop.day(server);
        CompoundTag sold = Workshop.Home.of(server).sub("sold");
        long pressed = Math.max(0, sold.getInt("n" + i) - (day - sold.getLong("d" + i)));
        double mood = .7 + .6 * new Random(day * 31 + i * 7919L).nextDouble();
        return Math.max(1, (int) Math.round(g.price * mood * (buy ? 2 : Math.pow(.92, pressed))));
    }

    private static boolean trade(ServerPlayer p) {
        Map<Integer, Board.Key> keys = new HashMap<>();
        for (int i = 0; i < GOODS.size(); i++) {
            Good g = GOODS.get(i);
            int n = i, sell = price(p.server, i, false), buy = price(p.server, i, true);
            Item item = WorkshopExtra.item(g.id);
            String name = g.lot + " " + item.getDescription().getString();
            String mood = sell >= g.price * 1.15 ? "Everybody wants it today." : sell <= g.price * .8 ? "Nobody wants it today." : "The usual.";
            keys.put(i, new Board.Key(Board.icon(item, "Sell " + name, "You get " + sell + " Copper Marks.", mood), q -> {
                if (sell(q, n) > 0) trade(q);
            }));
            keys.put(18 + i, new Board.Key(Board.icon(item, "Buy " + name, "Costs " + buy + " Copper Marks."), q -> {
                if (!WorkshopExtra.charge(q, "worldkeepers:coin", price(q.server, n, true))) return;
                Workshop.give(q, g.id + "*" + g.lot);
                Fx.sound(q.serverLevel(), q.position(), Sounds.get("sfx.collect"), .8f, 1);
            }));
        }
        Board.open(p, "What it is worth today", 3, keys);
        return true;
    }

    static int sell(ServerPlayer p, int i) {
        Good g = GOODS.get(i);
        int paid = price(p.server, i, false);
        if (!WorkshopExtra.charge(p, g.id, g.lot)) return 0;
        CompoundTag sold = Workshop.Home.of(p.server).sub("sold");
        long day = Workshop.day(p.server);
        int pressed = (int) Math.max(0, sold.getInt("n" + i) - (day - sold.getLong("d" + i)));
        sold.putInt("n" + i, pressed + 1);
        sold.putLong("d" + i, day);
        Workshop.Home.of(p.server).setDirty();
        Workshop.give(p, "worldkeepers:coin*" + paid);
        Feats.count(p, "workshop:merchant", paid);
        Fx.sound(p.serverLevel(), p.position(), Sounds.get("sfx.collect"), .8f, 1.3f);
        return paid;
    }

    // --- looks and pets ----------------------------------------------------------------------------------------------

    private static boolean wardrobe(ServerPlayer p) {
        var patterns = p.registryAccess().registryOrThrow(Registries.TRIM_PATTERN).holders().toList();
        var metals = p.registryAccess().registryOrThrow(Registries.TRIM_MATERIAL).holders().toList();
        CompoundTag mine = Keeper.of(p).sub("workshop_look");
        Map<Integer, Board.Key> keys = new HashMap<>();
        for (int i = 0; i < Math.min(18, patterns.size()); i++) {
            int n = i;
            keys.put(i, new Board.Key(Board.icon(patterns.get(i).value().templateItem().value(), patterns.get(i).value().description().getString(), "Embroider everything you wear with this."), q -> {
                mine.putInt("pattern", n);
                dress(q, patterns.get(n), metals.get(Math.min(mine.getInt("metal"), metals.size() - 1)));
            }));
        }
        for (int i = 0; i < Math.min(17, metals.size()); i++) {
            int n = i;
            keys.put(27 + i, new Board.Key(Board.icon(metals.get(i).value().ingredient().value(), metals.get(i).value().description().getString(), "In this colour."), q -> {
                mine.putInt("metal", n);
                dress(q, patterns.get(Math.min(mine.getInt("pattern"), patterns.size() - 1)), metals.get(n));
            }));
        }
        keys.put(44, new Board.Key(Board.icon(Items.SHEARS, "Unpick all of it", "Plain again."), q -> q.getArmorSlots().forEach(s -> s.remove(DataComponents.TRIM))));
        Board.open(p, "The wardrobe", 5, keys);
        return true;
    }

    private static void dress(ServerPlayer p, Holder<TrimPattern> pattern, Holder<TrimMaterial> metal) {
        int n = 0;
        for (ItemStack s : p.getArmorSlots()) {
            if (!(s.getItem() instanceof ArmorItem)) continue;
            s.set(DataComponents.TRIM, new ArmorTrim(metal, pattern));
            n++;
        }
        if (n == 0) Workshop.say(p, "Wear something first. It sews, it does not knit.");
        else Fx.sound(p.serverLevel(), p.position(), SoundEvents.UI_LOOM_SELECT_PATTERN, 1, 1);
    }

    private static boolean pets(ServerPlayer p, ServerLevel level, BlockPos pos) {
        List<TamableAnimal> mine = new ArrayList<>();
        ListTag ids = Keeper.of(p).tag().getList("workshop_pets", 8);
        Map<Integer, Board.Key> keys = new HashMap<>();
        ids.removeIf(t -> {
            for (ServerLevel l : p.server.getAllLevels()) if (l.getEntity(UUID.fromString(t.getAsString())) instanceof TamableAnimal a) {
                if (!a.isAlive()) return true;
                mine.add(a);
            }
            return false;
        });
        int i = 2;
        for (EntityType<? extends TamableAnimal> type : List.of(EntityType.CAT, EntityType.WOLF, EntityType.PARROT)) {
            keys.put(i, new Board.Key(Board.icon(List.of(Items.COD, Items.BONE, Items.WHEAT_SEEDS).get(i / 2 - 1), List.of("A cat, probably", "A dog, definitely", "Something with opinions").get(i / 2 - 1), "It has already decided.", "You can keep three."), q -> {
                q.closeContainer();
                ListTag now = Keeper.of(q).tag().getList("workshop_pets", 8);
                if (now.size() >= 3) {
                    Workshop.say(q, "Three is a household. Four is a parliament.");
                    return;
                }
                TamableAnimal a = type.create(level);
                if (a == null) return;
                a.moveTo(pos.getX() + .5, pos.getY() + .5, pos.getZ() + 1.5, 0, 0);
                a.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
                a.tame(q);
                a.setPersistenceRequired();
                level.addFreshEntity(a);
                now.add(StringTag.valueOf(a.getStringUUID()));
                Keeper.of(q).tag().put("workshop_pets", now);
                Fx.sphere(level, ParticleTypes.HEART, a.position().add(0, .6, 0), .7, 8);
            }));
            i += 2;
        }
        keys.put(8, new Board.Key(Board.icon(Items.BELL, "Everybody home", "Calls the ones that are near enough to hear."), q -> {
            for (TamableAnimal a : mine) {
                if (a.level() != q.level()) continue;
                a.setOrderedToSit(false);
                a.teleportTo(q.getX(), q.getY(), q.getZ());
            }
            q.closeContainer();
        }));
        Board.open(p, "The basket", 1, keys);
        return true;
    }
}
