package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Type;
import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.Difficulty;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.skills.SkillSystem;
import dev.worldkeepers.skills.Tree;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** World 1, The Overworld: the first minutes, the levers of the Bandit Fort, the lamps of the Root Cellar and the Road Giant. */
public final class Firstmark {
    private static final Map<WkMob, List<Vec3>> SPOTS = new WeakHashMap<>();
    /** The three practice enemies at the well, for each player their own. */
    private static final Map<UUID, List<WkMob>> FIRST = new HashMap<>();
    /** What one should see first in a world: arriving players look there. */
    private static final Map<String, String> AHEAD = Map.of("firstmark", "firstmark:inn", "museum", "museum:hall", "workshop", "workshop:first_gap");

    private Firstmark() {}

    static void init() {
        Hooks.rule("firstmark", new Hooks.Rule() {
            @Override
            public void tick(ServerPlayer p) {
                if (p.tickCount % 20 == 0) beginning(p);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> calm(h.player));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> {
            calm(p);
            Sched.in(2, () -> {
                if (!p.isRemoved() && p.level() == to) face(p);
            });
        });
        CombatSystem.ANSWERS.addAll(KNOCKS);
        for (String t : TRADE.values()) Hooks.use("firstmark:target_" + t, (p, level, pos, stack) -> target(p, level, pos, t));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> {
            String id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString();
            if (player instanceof ServerPlayer p && KNOCKS.contains(id)) Hooks.USES.get(id).use(p, p.serverLevel(), pos, p.getMainHandItem());
            return InteractionResult.PASS;
        });
        Hooks.use("firstmark:gate_lever", (p, level, pos, stack) -> lever(level, pos));
        Hooks.use("firstmark:cellar_lamp", (p, level, pos, stack) -> light(level, pos));
        Hooks.STEPS.put("firstmark:class 3", p -> HOW.getOrDefault(TRADE.getOrDefault(Keeper.of(p).tag().getString("class"), ""), "Left click hits.") + (!Tree.trained(Keeper.of(p).tag()) ? "" : Keeper.of(p).sub("bar").isEmpty() ? " Your skill works by itself." : " R uses your skill."));
        FirstmarkRelics.init();
        Hooks.attack("firstmark:dead_end", Firstmark::deadEnd);
        Hooks.attack("firstmark:paving_run", Firstmark::pavingRun);
        Hooks.attack("firstmark:rubbed_out", Firstmark::rubbedOut);
        Hooks.onSignal((p, id, n) -> {
            if (id.startsWith("class:")) equip(p, Keeper.of(p));
            if (id.startsWith("skill:")) trained(p, true);
            switch (id) {
                case "firstmark:coat" -> coat(p);
                case "firstmark:plan" -> SkillSystem.plan(p);
                case "firstmark:pack" -> pack(p);
                case "firstmark:pony" -> pony(p);
                case "firstmark:welcomed" -> Keeper.of(p).flag("firstmark:welcomed", true);
                default -> {}
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            SPOTS.clear();
            FIRST.clear();
        });
    }

    // --- small helpers ----------------------------------------------------------------------------------------------
    static Vec3 at(MinecraftServer s, String point) {
        BlockPos p = WorldSystem.find(s, "firstmark:" + point);
        return p == null ? null : Vec3.atBottomCenterOf(p);
    }

    static BlockState block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)).defaultBlockState();
    }

    static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    static void word(ServerLevel level, BlockPos pos, String text, int rgb, String sound) {
        Vec3 at = Vec3.atCenterOf(pos).add(0, 1.1, 0);
        Fx.popup(level, at, text, rgb);
        if (sound != null) Fx.sound(level, at, Sounds.get(sound), 1, 1);
    }

    static void tell(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    private static void glint(ServerPlayer p, Vec3 at) {
        if (at != null) p.serverLevel().sendParticles(p, ParticleTypes.WAX_ON, true, at.x, at.y + 1.6, at.z, 8, .7, .9, .7, 0);
    }

    /** Right after the arrival one looks at what comes first, not at a wall. */
    private static void face(ServerPlayer p) {
        String ahead = AHEAD.get(Worldkeepers.ns(p.level()));
        BlockPos at = ahead == null ? null : WorldSystem.find(p.server, ahead);
        if (at == null || !at.closerThan(p.blockPosition(), 40)) return;
        Vec3 d = Vec3.atBottomCenterOf(at).subtract(p.position());
        p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), (float) Math.toDegrees(Math.atan2(-d.x, d.z)), 0);
    }

    // --- the first minutes ------------------------------------------------------------------------------------------

    /** Once a second. Whoever did a thing before its step came has done it. */
    private static void beginning(ServerPlayer p) {
        Keeper k = Keeper.of(p);
        ServerLevel level = p.serverLevel();
        Vec3 town = at(p.server, "first_stone");
        if (town == null || !p.isAlive() || p.isSpectator()) return;
        boolean home = town.distanceTo(p.position()) < 60;
        if (home && !k.flag("firstmark:faced")) {
            k.flag("firstmark:faced", true);
            face(p);
        }
        // The difficulty paper comes first, for whoever may decide it.
        boolean decides = p.hasPermissions(2) || p.server.isSingleplayerOwner(p.getGameProfile()), asked = !decides || p.tickCount > 1200 || !Facts.get(p.server, Difficulty.FACT).equals(Facts.UNKNOWN);
        if (home && asked && !k.flag("firstmark:welcomed")) {
            if (k.flag("firstmark:fed") || !k.tag().getString("class").isEmpty()) k.flag("firstmark:welcomed", true);
            else SkillSystem.welcome(p);
        }
        if (home && asked && !k.flag("firstmark:woke") && (k.flag("firstmark:welcomed") || p.tickCount > 2400)) {
            k.flag("firstmark:woke", true);
            Fx.title(p, Component.literal("Firstmark Town"), Component.literal("Go to the big inn. Bram has food for you."), 20, 90, 30);
            Fx.sound(level, p.position(), Sounds.get("sfx.bell"), .7f, 1);
        }
        // Just joined, and the screen may still be loading.
        if (p.tickCount > 100) equip(p, k);
        trained(p, false);
        firstFight(p, k, level);
    }

    /** A step of the beginning is done for this player. */
    private static void learned(ServerPlayer p, String flag) {
        if (Keeper.of(p).flag("firstmark:" + flag)) return;
        Keeper.of(p).flag("firstmark:" + flag, true);
        Hooks.signal(p, "firstmark:" + flag);
    }

    /** now: a technique was bought this moment, so its key is explained. */
    private static void trained(ServerPlayer p, boolean now) {
        Keeper k = Keeper.of(p);
        if (k.flag("firstmark:first_spell") || !Tree.trained(k.tag())) return;
        learned(p, "first_spell");
        if (now) SkillSystem.card(p, k.tag().getString("class"));
    }

    /** Three practice enemies come up beside the well, one a second. One that got lost comes again, one that was beaten counts. */
    private static void firstFight(ServerPlayer p, Keeper k, ServerLevel level) {
        Vec3 well = at(p.server, "well");
        if (!k.flag("firstmark:first_spell") || k.flag("firstmark:first_win") || well == null) return;
        List<WkMob> lot = FIRST.computeIfAbsent(p.getUUID(), u -> new ArrayList<>());
        if (well.distanceTo(p.position()) > 48) calm(p);
        lot.removeIf(m -> m.isRemoved() && !m.isDeadOrDying());
        if (lot.size() == 3) {
            if (lot.stream().allMatch(LivingEntity::isDeadOrDying)) won(p);
            return;
        }
        if (well.distanceTo(p.position()) > 14) return;
        double a = lot.size() * 2.1;
        WkMob m = MobSystem.spawn(level, "worldkeepers:scribble", BlockPos.containing(well.add(Math.cos(a) * 3.5, 0, Math.sin(a) * 3.5)));
        if (m == null) return;
        if (lot.isEmpty()) {
            Fx.popup(level, well.add(0, 3, 0), "THREE ENEMIES!", 0xF4EFE0, 1.6f);
            Fx.sound(level, well, Sounds.get("sfx.pencil"), 1.6f, .8f);
            tell(p, "Beat the three practice enemies. When the ground changes color, step off it.");
        }
        lot.add(m);
        level.sendParticles(ParticleTypes.CLOUD, m.getX(), m.getY() + 1, m.getZ(), 16, .4, .6, .4, .02);
        if (Hooks.mayHurt(m, p)) m.setTarget(p);
    }

    /** Nobody is there to beat them: they go, and come again when the player is back. */
    private static void calm(ServerPlayer p) {
        FIRST.getOrDefault(p.getUUID(), List.of()).stream().filter(LivingEntity::isAlive).forEach(WkMob::discard);
    }

    private static void won(ServerPlayer p) {
        FIRST.remove(p.getUUID());
        learned(p, "first_win");
        tell(p, "Well done! Go back to Marta.");
        Fx.sound(p.serverLevel(), p.position(), Sounds.get("sfx.quest_step"), 1, 1);
    }

    private static void pack(ServerPlayer p) {
        if (Keeper.of(p).flag("firstmark:packed")) return;
        // Without the mod of the backpacks there is only a kind word.
        if (BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse("travelersbackpack:standard")))
            Hooks.run(p, List.of("give:travelersbackpack:standard*1", "say:A backpack. Hold it and right-click to put it on. B opens it."));
        else Hooks.run(p, List.of("give:minecraft:bundle*1", "say:A bundle. It keeps many small things in one place of your bag."));
        learned(p, "packed");
    }

    private static final List<String> KNOCKS = List.of("firstmark:target_sword", "firstmark:target_bow", "firstmark:target_staff", "firstmark:target_daggers", "firstmark:target_hammer", "firstmark:target_catalyst");

    private static boolean target(ServerPlayer p, ServerLevel level, BlockPos pos, String type) {
        word(level, pos, List.of("BONK!", "THWACK!", "OOF!", "STRAW!").get(level.random.nextInt(4)), 0xF2B950, "sfx.hit_wood");
        level.sendParticles(ParticleTypes.CRIT, pos.getX() + .5, pos.getY() + .8, pos.getZ() + .5, 8, .3, .3, .3, .1);
        lend(p, pos, type);
        return true;
    }

    /** The first weapon of each class. */
    public static final Map<String, String> TRADE = Map.of("swordsman", "sword", "archer", "bow", "mage", "staff", "assassin", "daggers", "guardian", "hammer", "summoner", "catalyst");

    private static final EquipmentSlot[] BODY = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** How each of them is used, in one line. */
    private static final Map<String, String> HOW = Map.of("sword", "Left click three times, the third is heavy. Right click guards.", "bow", "Hold right click and let go.", "staff", "Left click: bolts. Hold right click: the big one.",
        "daggers", "Left click: fast cuts. Right click: dash.", "hammer", "Left click: slam. Right click blocks.", "catalyst", "Left click: a wisp. Right click: call a helper.");

    /** A target is for practice. Whoever lost the weapon of their own class gets another one here, once a day. */
    private static void lend(ServerPlayer p, BlockPos pos, String type) {
        Keeper k = Keeper.of(p);
        String mine = TRADE.get(k.tag().getString("class"));
        k.flag("firstmark:target_" + type, true);
        if (mine == null) {
            Hooks.run(p, List.of("class"));
            return;
        }
        if (!type.equals(mine)) {
            String owner = TRADE.entrySet().stream().filter(e -> e.getValue().equals(type)).map(Map.Entry::getKey).findFirst().orElse("");
            tell(p, "This is a target for the " + owner + ". You can change your class in Marta's order book.");
            return;
        }
        long day = p.server.overworld().getDayTime() / 24000 + 1;
        if (has(p, type) || k.tag().getLong("firstmark:lent") == day) return;
        k.tag().putLong("firstmark:lent", day);
        ServerLevel level = p.serverLevel();
        ItemStack stack = new ItemStack(item("worldkeepers:keeper_" + type));
        Vec3 from = Vec3.atCenterOf(pos).add(0, .8, 0), way = p.getEyePosition().subtract(from).scale(.09);
        // Only to look at: the weapon itself is in the bag already.
        ItemEntity jump = new ItemEntity(level, from.x, from.y, from.z, stack.copy(), way.x, way.y + .3, way.z);
        jump.setNeverPickUp();
        jump.addTag("wk_show");
        level.addFreshEntity(jump);
        Sched.in(12, () -> {
            jump.discard();
            Fx.sound(level, p.position(), Sounds.get("sfx.equip"), 1, 1);
        });
        StorySystem.give(p, stack);
        Hooks.run(p, List.of("say:" + (type.equals("daggers") ? "New daggers" : "A new " + type) + " for you, in your bag. " + HOW.get(type)));
    }

    private static boolean has(ServerPlayer p, String type) {
        return p.getInventory().contains(s -> s.getItem() instanceof Weapon w && type.equals(TRADE.get(w.type.owner(w))));
    }

    /** What a class comes with, once for each: its weapon in the hand, and Marta's set. */
    private static void equip(ServerPlayer p, Keeper k) {
        String id = k.tag().getString("class"), type = TRADE.get(id), once = "firstmark:class_" + id;
        if (type == null || p.isDeadOrDying()) return;
        boolean had = has(p, type);
        coat(p);
        if (k.flag(once)) return;
        k.flag(once, true);
        if (!had) {
            ItemStack old = p.getMainHandItem();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("worldkeepers:keeper_" + type)));
            if (!old.isEmpty()) StorySystem.give(p, old);
        }
        // The page of the techniques opens by itself the first time. The card with the keys comes when one is learned.
        if (!Tree.trained(k.tag())) Sched.in(5, () -> SkillSystem.plan(p));
        else SkillSystem.card(p, id);
    }

    /** Marta puts it on. Where somebody already wears something it goes into the bag. */
    private static void coat(ServerPlayer p) {
        if (Keeper.of(p).flag("firstmark:coat")) return;
        Keeper.of(p).flag("firstmark:coat", true);
        for (EquipmentSlot slot : BODY) {
            String id = "worldkeepers:keeper_medium_" + switch (slot) {
                case HEAD -> "helmet";
                case CHEST -> "chestplate";
                case LEGS -> "leggings";
                default -> "boots";
            };
            if (p.getItemBySlot(slot).isEmpty()) p.setItemSlot(slot, new ItemStack(item(id)));
            else Hooks.run(p, List.of("give:" + id + "*1"));
        }
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.equip"), 1, 1);
    }

    private static void pony(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        String name = p.getGameProfile().getName() + "'s horse";
        for (Horse h : level.getEntitiesOfClass(Horse.class, p.getBoundingBox().inflate(160), h -> p.getUUID().equals(h.getOwnerUUID()) && h.hasCustomName())) {
            h.teleportTo(p.getX() + 1, p.getY(), p.getZ() + 1);
            return;
        }
        Horse h = EntityType.HORSE.create(level);
        if (h == null) return;
        h.moveTo(p.getX() + 1, p.getY(), p.getZ() + 1, p.getYRot(), 0);
        h.tameWithName(p);
        h.equipSaddle(new ItemStack(Items.SADDLE), null);
        h.setCustomName(Component.literal(name));
        h.setPersistenceRequired();
        level.addFreshEntity(h);
        word(level, h.blockPosition().above(), "YOUR HORSE!", 0xA87848, "sfx.pop");
    }

    // --- the Bandit Fort and the Root Cellar ---------------------------------------------------------------------------

    /** Opens every gate of its yard, for good. */
    private static boolean lever(ServerLevel level, BlockPos pos) {
        turn(level, pos, "firstmark:gate_lever_down");
        clear(level, pos, 7, Set.of("firstmark:fort_gate"), ParticleTypes.CLOUD);
        // The lever on the other side has nothing left to open.
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-10, -5, -10), pos.offset(10, 5, 10)))
            if (level.getBlockState(q).is(block("firstmark:gate_lever").getBlock()) && BlockPos.findClosestMatch(q, 7, 5, g -> level.getBlockState(g).is(block("firstmark:fort_gate").getBlock())).isEmpty()) turn(level, q.immutable(), "firstmark:gate_lever_down");
        word(level, pos, "CLANK!", 0x6AB04A, "sfx.lever");
        return true;
    }

    /** Roots give way to light. */
    private static boolean light(ServerLevel level, BlockPos pos) {
        turn(level, pos, "firstmark:cellar_lamp");
        clear(level, pos, 7, Set.of("firstmark:grasping_root", "firstmark:root_wall"), ParticleTypes.SMOKE);
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + .5, pos.getY() + .7, pos.getZ() + .5, 24, .3, .3, .3, .03);
        word(level, pos, "LIT!", 0xFFD27A, "sfx.fire");
        return true;
    }

    private static void turn(ServerLevel level, BlockPos pos, String to) {
        level.setBlockAndUpdate(pos, block(to).trySetValue(BlockStateProperties.HORIZONTAL_FACING, level.getBlockState(pos).getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(net.minecraft.core.Direction.NORTH)));
    }

    private static void clear(ServerLevel level, BlockPos pos, int far, Set<String> what, ParticleOptions dust) {
        for (BlockPos q : BlockPos.betweenClosed(pos.offset(-far, -5, -far), pos.offset(far, 5, far))) {
            if (!what.contains(BuiltInRegistries.BLOCK.getKey(level.getBlockState(q).getBlock()).toString())) continue;
            level.removeBlock(q, false);
            level.sendParticles(dust, q.getX() + .5, q.getY() + .5, q.getZ() + .5, 4, .3, .3, .3, .02);
        }
    }

    // --- the Road Giant -----------------------------------------------------------------------------------------------

    // --- the Lost Mile ----------------------------------------------------------------------------------------------
    private static List<ServerPlayer> fighters(WkMob mob, double radius) {
        return ((ServerLevel) mob.level()).getPlayers(p -> p.distanceTo(mob) < radius && Hooks.mayHurt(mob, p));
    }

    /** Counts to one and falls on a place. Then it lies there. */
    private static boolean deadEnd(WkMob mob, LivingEntity target, JsonObject attack, int tick) {
        ServerLevel level = (ServerLevel) mob.level();
        if (tick == 0) {
            SPOTS.put(mob, List.of(target.position()));
        }
        List<Vec3> spot = SPOTS.get(mob);
        if (spot == null) return true;
        Vec3 at = spot.getFirst();
        if (tick % 5 == 0) Fx.ring(level, ParticleTypes.FLAME, at.add(0, .2, 0), 5, 36);
        if (tick < 60 && tick % 20 == 0) {
            Fx.popup(level, at.add(0, 3, 0), String.valueOf(3 - tick / 20), 0xFF6A4A, 2);
            Fx.sound(level, at, Sounds.get("sfx.warn_low"), 1, 1 + tick / 60f);
        }
        if (tick < 60) return false;
        for (ServerPlayer p : fighters(mob, 60)) if (p.position().distanceTo(at) < 5 && Math.abs(p.getY() - at.y) < 4 && mob.strike(p, 1.8)) Fx.push(p, new Vec3(0, .7, 0));
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + .5, at.z, 6, 2, .3, 2, 0);
        Fx.popup(level, at.add(0, 2.5, 0), "BOOM!", 0xFFFFFF, 1.8f);
        Fx.sound(level, at, Sounds.get("sfx.slam"), 2, .8f);
        Fx.shake(level, at, 40, 2, 16);
        mob.stagger(80);
        return true;
    }

    /** The paving carries everybody toward its head. */
    private static boolean pavingRun(WkMob mob, LivingEntity target, JsonObject attack, int tick) {
        ServerLevel level = (ServerLevel) mob.level();
        for (ServerPlayer p : fighters(mob, 40)) {
            Vec3 to = mob.position().subtract(p.position()).multiply(1, 0, 1);
            if (to.length() < 2.5 || !p.onGround()) continue;
            Fx.push(p, to.normalize().scale(.13));
            if (tick % 4 == 0) level.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + .1, p.getZ(), 3, .4, 0, .4, .02);
        }
        if (tick % 10 == 0) Fx.sound(level, mob.position(), Sounds.get("sfx.hit_stone"), 1.4f, .7f + tick / 160f);
        if (tick < 80) return false;
        for (ServerPlayer p : fighters(mob, 5)) mob.strike(p, 1.1);
        return true;
    }

    /** Chalk rectangles, drawn first, blank for five seconds after. */
    private static boolean rubbedOut(WkMob mob, LivingEntity target, JsonObject attack, int tick) {
        ServerLevel level = (ServerLevel) mob.level();
        if (tick == 0) {
            List<Vec3> spots = new ArrayList<>();
            fighters(mob, 40).forEach(p -> spots.add(p.position()));
            for (int i = 0; i < 4; i++) spots.add(mob.position().add(level.random.nextInt(29) - 14, 0, level.random.nextInt(29) - 14));
            SPOTS.put(mob, spots);
        }
        List<Vec3> spots = SPOTS.getOrDefault(mob, List.of());
        ParticleOptions dust = tick < 32 ? ParticleTypes.END_ROD : ParticleTypes.WHITE_ASH;
        if (tick % 4 == 0) for (Vec3 c : spots) {
            for (int i = -3; i <= 3; i++) for (int side : new int[]{-3, 3}) {
                level.sendParticles(dust, c.x + i, c.y + .2, c.z + side, 1, 0, 0, 0, 0);
                level.sendParticles(dust, c.x + side, c.y + .2, c.z + i, 1, 0, 0, 0, 0);
            }
            if (tick >= 32) level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + .1, c.z, 8, 1.6, .05, 1.6, 0);
        }
        if (tick == 32) Fx.sound(level, mob.position(), Sounds.get("sfx.freeze"), 1.5f, 1);
        if (tick >= 32 && tick % 15 == 2) for (ServerPlayer p : fighters(mob, 60)) for (Vec3 c : spots) if (Math.abs(p.getX() - c.x) < 3.2 && Math.abs(p.getZ() - c.z) < 3.2 && Math.abs(p.getY() - c.y) < 3 && mob.strike(p, .45)) break;
        return tick >= 132;
    }
}
