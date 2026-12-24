package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.story.Talks;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Grow a giant from a bone, then walk into what it remembers with the senses it has grown so far. */
final class BoneOrchard {
    private static final String NS = "bone_orchard", CAST = "bone_memory";
    private static final String[] STAGES = {"seed", "feet", "ears", "eyes"}, SEASONS = {"Spring", "Summer", "Autumn", "Winter"};
    private static final String[] MULCH = {"seed", "feet", "knees", "ribs", "a head", "open eyes"};
    private static final double[] SEASON_SPEED = {1.5, 1, 1, .75};
    private static final int SEASON = 600;
    static final int BONE = 0xE6DCC3;
    /** Each act of care takes this share off a stage, a glass roof takes GLASS off the rest. */
    private static final double CARE = .15, GLASS = .25;
    private static final List<String> KEEPSAKES = List.of("doorknob", "childs_shoe", "little_bell");

    /** Every signal this file puts together from parts, for the story check, which looks for whole names. */
    static final List<String> SIGNALS = List.of("bone_orchard:planted_pippin", "bone_orchard:planted_mulch", "bone_orchard:tended_mulch", "bone_orchard:planted_bellwether", "bone_orchard:planted_small", "bone_orchard:tended_winnow", "bone_orchard:tended_marl", "bone_orchard:saw_winnow_feet", "bone_orchard:saw_winnow_ears",
            "bone_orchard:saw_bellwether_feet", "bone_orchard:saw_bellwether_ears", "bone_orchard:saw_bellwether_eyes", "bone_orchard:noticed_kitchen_feet1");

    /** seconds: play time one stage takes without any care. */
    private record Giant(String name, int seconds, int top, String seed, String wants) {}

    private static final Map<String, Giant> GIANTS = new LinkedHashMap<>();
    private static final Giant SMALL = new Giant("It", 180, 1, "minecraft:bone", "An empty bed. It wants a bone, any bone.");

    // In winter and without any care: Bellwether 8 minutes, Marl and Mulch 10. Nobody is to stand about for longer.
    static {
        GIANTS.put("pippin", new Giant("Pippin", 60, 1, id("jawbone"), "An empty bed. It wants Pippin's Jawbone. Medlar has it, in the bean rows."));
        GIANTS.put("winnow", new Giant("Winnow", 80, 3, "", ""));
        GIANTS.put("bellwether", new Giant("Bellwether", 120, 3, id("ear_bone"), "Bellwether's bed. It wants his Ear Bone."));
        GIANTS.put("mulch", new Giant("Mulch", 90, 5, id("small_pip"), "An enormous bed. It wants the Small Pip that lay in Pippin's bed."));
        GIANTS.put("marl", new Giant("Marl", 150, 3, "", "Nobody has asked you to wake him. Not yet."));
    }

    private BoneOrchard() {}

    static String id(String name) {
        return NS + ":" + name;
    }

    // --- what is saved ----------------------------------------------------------------------------------------------
    private static final class Bed {
        int stage = -1;
        double grown;
        boolean glass;
        final Set<String> care = new TreeSet<>();
        final List<String> kept = new ArrayList<>();
    }

    private record Temp(ResourceKey<Level> dim, BlockPos pos, BlockState old, BlockState now, long due) {}

    private static final class Garden extends SavedData {
        static final Factory<Garden> FACTORY = new Factory<>(Garden::new, Garden::read, null);
        long clock;
        final Map<String, Bed> beds = new TreeMap<>();
        final Map<String, Temp> temps = new LinkedHashMap<>();

        static Garden of(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "worldkeepers_bone_orchard");
        }

        static Garden read(CompoundTag tag, HolderLookup.Provider lookup) {
            Garden g = new Garden();
            g.clock = tag.getLong("clock");
            CompoundTag beds = tag.getCompound("beds");
            for (String k : beds.getAllKeys()) {
                CompoundTag b = beds.getCompound(k);
                Bed bed = new Bed();
                bed.stage = b.getInt("stage");
                bed.grown = b.getDouble("grown");
                bed.glass = b.getBoolean("glass");
                b.getList("care", 8).forEach(t -> bed.care.add(t.getAsString()));
                b.getList("kept", 8).forEach(t -> bed.kept.add(t.getAsString()));
                g.beds.put(k, bed);
            }
            var blocks = lookup.lookupOrThrow(Registries.BLOCK);
            for (Tag t : tag.getList("temps", 10)) {
                CompoundTag c = (CompoundTag) t;
                ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(c.getString("dim")));
                BlockPos pos = BlockPos.of(c.getLong("pos"));
                g.temps.put(key(dim, pos), new Temp(dim, pos, NbtUtils.readBlockState(blocks, c.getCompound("old")), NbtUtils.readBlockState(blocks, c.getCompound("now")), 0));
            }
            return g;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            tag.putLong("clock", clock);
            CompoundTag all = new CompoundTag();
            beds.forEach((k, b) -> {
                CompoundTag t = new CompoundTag();
                t.putInt("stage", b.stage);
                t.putDouble("grown", b.grown);
                t.putBoolean("glass", b.glass);
                ListTag care = new ListTag(), kept = new ListTag();
                b.care.forEach(c -> care.add(StringTag.valueOf(c)));
                b.kept.forEach(c -> kept.add(StringTag.valueOf(c)));
                t.put("care", care);
                t.put("kept", kept);
                all.put(k, t);
            });
            tag.put("beds", all);
            ListTag list = new ListTag();
            temps.values().forEach(x -> {
                CompoundTag t = new CompoundTag();
                t.putString("dim", x.dim.location().toString());
                t.putLong("pos", x.pos.asLong());
                t.put("old", NbtUtils.writeBlockState(x.old));
                t.put("now", NbtUtils.writeBlockState(x.now));
                list.add(t);
            });
            tag.put("temps", list);
            return tag;
        }

        static String key(ResourceKey<Level> dim, BlockPos pos) {
            return dim.location() + "|" + pos.toShortString();
        }

        /** Puts a block that goes away by itself. Whatever stood there comes back, also after a crash. */
        void temp(ServerLevel level, BlockPos pos, BlockState now, int ticks) {
            String k = key(level.dimension(), pos);
            Temp was = temps.get(k);
            temps.put(k, new Temp(level.dimension(), pos.immutable(), was == null ? level.getBlockState(pos) : was.old, now, level.getServer().getTickCount() + ticks));
            level.setBlock(pos, now, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            setDirty();
        }

        void restore(MinecraftServer server, boolean all) {
            if (temps.isEmpty()) return;
            temps.values().removeIf(t -> {
                if (!all && t.due > server.getTickCount()) return false;
                ServerLevel level = server.getLevel(t.dim);
                if (level != null && level.getBlockState(t.pos).getBlock() == t.now.getBlock()) {
                    if (t.now.is(block("quickbone").getBlock())) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, t.now), t.pos.getX() + .5, t.pos.getY() + .5, t.pos.getZ() + .5, 6, .3, .3, .3, .02);
                    level.setBlock(t.pos, t.old, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
                return true;
            });
            setDirty();
        }
    }

    // --- small helpers ----------------------------------------------------------------------------------------------
    private static BlockState block(String name) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id(name))).defaultBlockState();
    }

    /** The ground of a memory, whoever painted it. */
    private static boolean painted(BlockState s) {
        String n = BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString();
        return n.startsWith(NS) && (n.endsWith("_memory") || n.contains(":crayon_") || n.contains(":dab_") || n.contains(":print_") || n.contains(":mosaic_") || n.contains(":oil_"));
    }

    private static String name(ItemStack stack) {
        String s = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        return s.startsWith(NS + ":") ? s.substring(NS.length() + 1) : s;
    }

    static void give(ServerPlayer p, String item) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(item.contains(":") ? item : id(item))));
        dev.worldkeepers.story.StorySystem.give(p, stack);
    }

    private static void use(ServerPlayer p, ItemStack stack) {
        stack.consume(1, p);
    }

    static void tell(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text).withStyle(ChatFormatting.ITALIC), true);
    }

    static void sound(ServerLevel level, Vec3 at, String name, float volume, float pitch) {
        Fx.sound(level, at, Sounds.get(name), volume, pitch);
    }

    static float yaw(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90;
    }

    static Vec3 point(MinecraftServer server, String name) {
        BlockPos at = WorldSystem.find(server, id(name));
        return at == null ? null : Vec3.atBottomCenterOf(at);
    }

    private static List<LivingEntity> near(WkMob mob, Vec3 at, double r) {
        return mob.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r, 5, r), e -> mob.mayHit(e) && e.position().subtract(at).horizontalDistance() <= r);
    }

    private static boolean onQuickbone(LivingEntity e) {
        return e.level().getBlockState(e.blockPosition().below()).is(block("quickbone").getBlock());
    }

    private static BlockParticleOption dust(ServerLevel level, Vec3 at) {
        BlockState s = level.getBlockState(BlockPos.containing(at).below());
        return new BlockParticleOption(ParticleTypes.BLOCK, s.isAir() ? block("marl") : s);
    }

    // --- beds -------------------------------------------------------------------------------------------------------
    private static String bedKey(ServerLevel level, BlockPos pos) {
        if (Worldkeepers.ns(level).equals(NS)) for (String k : GIANTS.keySet()) {
            Vec3 at = point(level.getServer(), "bed_" + k);
            if (at != null && at.distanceToSqr(Vec3.atCenterOf(pos)) < 36) return k;
        }
        return level.dimension().location() + "|" + pos.toShortString();
    }

    static boolean giants(ServerLevel level, BlockPos bed) {
        return GIANTS.containsKey(bedKey(level, bed));
    }

    private static String part(Giant g, int stage) {
        return (g.top == 5 ? MULCH : STAGES)[stage];
    }

    /** The story never waits for a garden: this far he is by now. His eyes wait for the village. */
    private static int due(MinecraftServer server) {
        int n = 0;
        String[] after = {"market_day", "still_walking", "ledger", "anniversary"};
        for (String q : after) if (server.getPlayerList().getPlayers().stream().anyMatch(p -> Facts.questState.apply(p, id(q)).equals("done"))) n++;
        return Facts.get(server, id("resolution")).equals("unknown") ? n : 5;
    }

    private static Giant giant(String key) {
        return GIANTS.getOrDefault(key, SMALL);
    }

    private static boolean stillWanted(ServerPlayer p, String key) {
        if (!key.equals("winnow")) return false;
        for (String q : List.of("market_day", "tuesday", "whole_hour", "bad_neighbours")) {
            if (Facts.questState.apply(p, id(q)).startsWith("step:")) return true;
        }
        return false;
    }

    private static double need(Bed b, Giant g) {
        return g.seconds * (1 - CARE * b.care.size()) * (b.glass ? 1 - GLASS : 1);
    }

    private static String status(Garden garden, String key) {
        Bed b = garden.beds.get(key);
        Giant g = giant(key);
        if (b == null || b.stage < 0) return g.wants.isEmpty() ? g.name + " is asleep. Right-click his bed with the watering can in your hand." : g.wants;
        if (b.stage >= g.top) return g.name + (g == SMALL ? " has grown. Right-click it." : " has " + part(g, b.stage) + (g.top == 5 ? ". There is a bell at his foot." : ". Right-click the bone to go in."));
        if (b.stage == 4 && g.top == 5) return "Mulch has a head. His eyes are shut. He is waiting to hear what you decide about the others.";
        int left = (int) ((need(b, g) - b.grown) / SEASON_SPEED[season(garden)]);
        return g.name + ": " + part(g, b.stage + 1) + " in " + Math.max(0, left / 60) + ":" + String.format("%02d", Math.max(0, left % 60)) + ". " + faster(b);
    }

    private static final Map<String, String> CARES = new LinkedHashMap<>();

    static {
        CARES.put("water", "watering can");
        CARES.put("feeding", "bone meal");
        CARES.put("pruning", "shears");
        CARES.put("a stake", "a stick");
        CARES.put("company", "crouching by him");
    }

    private static String faster(Bed b) {
        List<String> left = CARES.keySet().stream().filter(c -> !b.care.contains(c)).map(CARES::get).toList();
        return left.isEmpty() ? "He has had all the care there is. Now wait." : "Faster: " + String.join(", ", left) + ".";
    }

    /** Behind the quest step that waits for a stage: how long it still takes, what makes it faster, what to do until then. Short: beside a second open step the tracker shows five lines. */
    private static void waits(String quest, String step, String key, int stage, String until) {
        Hooks.STEPS.put(id(quest) + " " + step, p -> {
            Garden garden = Garden.of(p.server);
            Bed b = garden.beds.get(key);
            if (b == null || b.stage < 0 || b.stage >= stage) return "";
            Giant g = giant(key);
            int minutes = (int) Math.ceil((need(b, g) - b.grown + (stage - 1 - b.stage) * g.seconds) / SEASON_SPEED[season(garden)] / 60);
            // Barley's quest runs beside the market.
            boolean barley = key.equals("winnow") && !Facts.questState.apply(p, id("digs_at_night")).equals("done");
            return "(" + (minutes > 1 ? "About " + minutes + " minutes" : "Less than a minute") + ". " + faster(b) + (barley ? " Until then Barley needs you at the Heap Pit." : until.isEmpty() ? "" : " Until then: " + until) + ")";
        });
    }

    private static int season(Garden g) {
        return (int) (g.clock / SEASON % 4);
    }

    /** False when he has had that already. It still counts as company for the story, and costs nothing. */
    private static boolean care(ServerPlayer p, ServerLevel level, BlockPos pos, String key, String act) {
        Garden garden = Garden.of(p.server);
        Bed b = garden.beds.computeIfAbsent(key, k -> new Bed());
        if (b.stage < 0) {
            b.stage = 0;
            Facts.set(p.server, id("stage_" + key), "seed");
        }
        boolean fresh = b.stage < giant(key).top && b.care.add(act);
        b.glass = false;
        for (int y = 2; y < 25 && !b.glass; y++) b.glass = level.getBlockState(pos.above(y)).getSoundType() == SoundType.GLASS;
        garden.setDirty();
        Vec3 at = Vec3.atCenterOf(pos).add(0, 1, 0);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y, at.z, 14, 1.2, .5, 1.2, 0);
        Fx.popup(level, at, fresh ? switch (act) {
            case "water" -> "glug";
            case "feeding" -> "munch";
            case "pruning" -> "snip";
            case "a stake" -> "tock";
            default -> "hm hm hm";
        } : "thank you", 0x93A552, 1);
        sound(level, at, act.equals("pruning") ? "sfx.hit_wood" : "sfx.hit_soft", .8f, .8f);
        if (key.contains("|")) Hooks.signal(p, id("tended_small"));
        else Hooks.signal(p, id("tended_" + key));
        Hooks.signal(p, id("tended"));
        Keeper.of(p).tag().putString("bone_bed", key);
        tell(p, status(garden, key));
        return fresh;
    }

    private static boolean bed(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        MinecraftServer server = p.server;
        String key = bedKey(level, pos), item = name(stack), end = Facts.get(server, id("resolution"));
        Garden garden = Garden.of(server);
        Giant g = giant(key);
        Bed b = garden.beds.computeIfAbsent(key, k -> new Bed());
        if (g != SMALL && !key.equals("pippin") && !key.equals("mulch") && (end.equals("free") || end.equals("share") && key.equals("marl"))) {
            // Side quests still send people into Winnow's market after the giants are laid down.
            if (!stillWanted(p, key)) {
                tell(p, end.equals("free") ? "Good black soil. He is in it." : "You tell this one now. You got the rain wrong last time.");
                return true;
            }
        }
        if (b.stage < 0 && !g.seed.isEmpty()) {
            // People come with a weapon in the hand and the bone in the bag or on the Papers page.
            if (StorySystem.count(p, g.seed) < 1) {
                sound(level, Vec3.atCenterOf(pos), "sfx.deny", 1, 1);
                tell(p, g.wants);
                return true;
            }
            if (!p.hasInfiniteMaterials()) StorySystem.take(p, g.seed, 1);
            b.stage = 0;
            garden.setDirty();
            Facts.set(server, id("stage_" + key), g == SMALL ? null : "seed");
            sound(level, Vec3.atCenterOf(pos), "sfx.thud", 1, .7f);
            Fx.popup(level, Vec3.atCenterOf(pos).add(0, 1, 0), "planted", 0xE6DCC3, 1.2f);
        }
        if (b.stage < 0 && key.equals("marl") && Facts.get(server, id("marl_known")).equals("unknown")) {
            tell(p, g.wants);
            return true;
        }
        if (b.stage >= 0) {
            Keeper.of(p).tag().putString("bone_bed", key);
            Hooks.signal(p, id("planted_" + (g == SMALL ? "small" : key)));
            if (g == SMALL) Keeper.of(p).tag().putString("bone_own", key);
        }
        String act = switch (item) {
            case "watering_can", "minecraft:water_bucket", "minecraft:potion" -> "water";
            case "minecraft:bone_meal", "minecraft:rotten_flesh", "black_loam" -> "feeding";
            case "minecraft:shears" -> "pruning";
            case "minecraft:stick" -> "a stake";
            default -> null;
        };
        if (act != null) {
            if (care(p, level, pos, key, act) && (act.equals("feeding") || act.equals("a stake"))) use(p, stack);
        } else if (KEEPSAKES.contains(item) && g != SMALL) {
            if (b.kept.size() >= 3) tell(p, "Three is as much as he can keep in mind.");
            else {
                b.kept.add(item);
                use(p, stack);
                garden.setDirty();
                tell(p, "Buried. He will keep one eye on it.");
            }
        } else if (item.equals("worn_spade") && !b.kept.isEmpty()) {
            b.kept.forEach(k -> give(p, k));
            b.kept.clear();
            garden.setDirty();
            tell(p, "You dig your things up again. He does not mind.");
        } else if (b.stage < 1) tell(p, status(garden, key));
        else if (key.equals("mulch")) {
            tell(p, status(garden, key));
            Fx.popup(level, Vec3.atCenterOf(pos).add(0, 2, 0), List.of("hm?", "warm", "you!", "up?").get(p.getRandom().nextInt(4)), 0xF4CF6A, 1.6f);
        } else if (g == SMALL) small(p, level, pos, garden, key);
        else enter(p, key, b);
        return true;
    }

    private static final String[] SMALL_LIVES = {"Grass, very close. A shadow with a hawk in it. Then a hedge, and being pleased about the hedge.", "Warm bricks. Somebody else's kitchen. A dish on the step, every evening.", "Running, for no reason, with four others, for no reason.", "Rain on a roof. Being the one in the middle.", "A hand that was too big, and careful."};

    private static void small(ServerPlayer p, ServerLevel level, BlockPos pos, Garden garden, String key) {
        garden.beds.remove(key);
        garden.setDirty();
        Hooks.signal(p, id("grew_small"));
        Feats.count(p, id("green_bones"), 1);
        Fx.flash(p, 0x90E6DCC3, 30);
        p.displayClientMessage(Component.literal(SMALL_LIVES[p.getRandom().nextInt(SMALL_LIVES.length)]).withStyle(ChatFormatting.ITALIC), false);
        sound(level, Vec3.atCenterOf(pos), "sfx.hum_" + (1 + p.getRandom().nextInt(6)), 1, 1);
        for (int i = 0; i < 3; i++) give(p, "minecraft:bone_meal");
        give(p, p.getRandom().nextInt(8) == 0 ? "milk_tooth" : "rib_seed");
        WkMob calf = MobSystem.spawn(level, id("calfling"), pos.above());
        if (calf != null) Fx.popup(level, Vec3.atCenterOf(pos).add(0, 2, 0), "oh!", BONE, 1.2f);
    }

    /** Once a second while anybody plays, in whatever world. */
    private static void grow(MinecraftServer server) {
        Garden garden = Garden.of(server);
        garden.clock++;
        garden.setDirty();
        ServerLevel orchard = Worldkeepers.level(server, NS);
        double speed = SEASON_SPEED[season(garden)];
        garden.beds.forEach((key, b) -> {
            Giant g = giant(key);
            if (b.stage < 0 || b.stage >= g.top) return;
            boolean mulch = g.top == 5;
            int due = mulch ? due(server) : 0;
            if (mulch && b.stage == 4 && due < 5) return;
            if (g != SMALL && orchard != null && orchard.isRaining()) b.care.add("water");
            if ((b.grown += speed) < need(b, g) && b.stage >= due) return;
            b.stage++;
            b.grown = 0;
            b.care.clear();
            if (g == SMALL) return;
            Facts.set(server, id("stage_" + key), mulch ? String.valueOf(b.stage) : STAGES[b.stage]);
            WorldSystem.Site bed = mulch ? WorldSystem.site(server, id("mulch")) : null;
            if (bed != null && orchard != null) for (ServerPlayer p : List.copyOf(orchard.players())) if (bed.box().isInside(p.blockPosition()) && point(server, "mulch_mid") instanceof Vec3 mid && p.position().subtract(mid).horizontalDistance() < 56) {
                WorldSystem.warp(p, id("mulch_front"));
                tell(p, "He puts you down first.");
            }
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.displayClientMessage(Component.literal(g.name + " has " + part(g, b.stage) + " now.").withStyle(ChatFormatting.GOLD), false);
                if (Worldkeepers.ns(p.level()).equals(NS)) {
                    p.playNotifySound(Sounds.get("sfx.rumble"), net.minecraft.sounds.SoundSource.AMBIENT, .8f, .7f);
                    Fx.send(p, new Net.Shake(.6f, 30));
                }
            }
        });
    }

    // --- walking into a memory --------------------------------------------------------------------------------------
    private static final Map<String, String> PLACE = Map.of("pippin", "kitchen", "winnow", "market", "bellwether", "cross", "marl", "hold");
    private static final Map<String, Show> SHOWS = new HashMap<>();
    /** Actors of running scenes. Any other entity with the CAST tag is a leftover and goes. */
    private static final Set<UUID> LIVE = new HashSet<>();

    /** An actor: stands where it is put, cannot be hurt, and is gone after a crash. */
    static void cast(WkMob m) {
        LIVE.add(m.getUUID());
        m.addTag(CAST);
        m.setNoAi(true);
        m.setInvulnerable(true);
        m.setNoGravity(true);
    }

    static void uncast(WkMob m) {
        LIVE.remove(m.getUUID());
    }

    /** In a fight, a talk, a vote or a chest: nobody is carried off from there because a friend rang or touched something. */
    static boolean busy(ServerPlayer p) {
        return Talks.busy(p) || p.containerMenu != p.inventoryMenu || p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < 100
                || !p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(20), m -> m.isAlive() && m.getTarget() == p).isEmpty();
    }

    /** Whoever stands beside the bed goes in together. */
    private static void enter(ServerPlayer p, String key, Bed b) {
        List<ServerPlayer> group = p.serverLevel().getPlayers(o -> o == p || !o.isSpectator() && o.isAlive() && o.distanceTo(p) < 12 && !busy(o));
        if (key.equals("marl") && b.stage == 3 && Facts.get(p.server, id("evening")).equals("unknown")) {
            for (ServerPlayer o : group) {
                Fx.flash(o, 0xFFA84A34, 30);
                WorldSystem.warp(o, id("square_in"));
                tell(o, "The square on Marl's back. The lamps are lit. The road ahead has already gone.");
            }
            return;
        }
        CompoundTag seen = Keeper.of(p).sub("bone_seen");
        int stage = b.stage;
        for (int s = b.stage; s > 0; s--) if (!seen.getBoolean(key + s)) stage = s;
        // Whoever left Marl's last evening early goes back to it, not to the two before it.
        if (key.equals("marl") && b.stage == 3 && !seen.getBoolean("marl3")) stage = 3;
        begin(p.server, key, stage, group, b.kept);
    }

    private static void begin(MinecraftServer server, String key, int stage, List<ServerPlayer> group, List<String> kept) {
        ServerLevel level = Worldkeepers.level(server, NS);
        Show show = SHOWS.get(key);
        if (level == null || group.isEmpty()) return;
        if (show == null) SHOWS.put(key, show = new Show(level, key, stage, List.copyOf(kept)));
        for (ServerPlayer p : group) show.join(p);
    }

    private static void home(ServerPlayer p, String key) {
        Fx.tint(p, 0);
        Fx.gauge(p, 0, "");
        p.removeEffect(MobEffects.SLOW_FALLING);
        WorldSystem.warp(p, id("bed_" + key));
    }

    /** The giant in whose memory somebody stands, or null. */
    private static String inMemory(ServerPlayer p) {
        for (WorldSystem.Site s : WorldSystem.sites(p.server, NS)) {
            if (!s.id().startsWith(id("mem_")) || !s.box().inflatedBy(6).isInside(p.blockPosition())) continue;
            return switch (s.id().substring(NS.length() + 5)) {
                case "kitchen" -> "pippin";
                case "market" -> "winnow";
                case "crossroads" -> "bellwether";
                default -> "marl";
            };
        }
        return null;
    }

    private static final Map<String, String[]> DETAILS = Map.of(
            "kitchen1", new String[]{"Her shoes, under her chair, side by side.", "His boots. The left one is muddy. He took them off at the door.", "The fire is laid for two."},
            "market1", new String[]{"A cart with one bad wheel. Somebody is proud of it anyway.", "Nine pairs of small feet, running. One pair stops at the ribbons.", "Left of the pump: two feet, very good, showing off."},
            "market2", new String[]{"\"Da's gone ahead to the crossroads. He took his good boots.\"", "The bell in front. Always the bell in front.", "A door that sticks. Somebody says the same word to it every time."},
            "market3", new String[]{"A neighbour, near enough to shout across. Somebody is returning a ladder.", "The other giant is humming. You know the tune. You do not know where from.", "White ribbon, six years old. She is looking at the big girl with none."},
            "cross1", new String[]{"Eight treads. He feels each one in his knees. None of them comes back.", "Shoes of many makes, coming back. Running.", "A few pairs stop at the threshold with the toes pointing in. They stay."},
            "cross2", new String[]{"A door. A bolt. After that, nothing from behind it at all.", "People counting aloud, together, the way you count children.", "Somebody crying, and somebody else saying: it's done, it's done."},
            "cross3", new String[]{"The frame stands on the road alone. The shadows were too big for it.", "Wax on the door. A seal like the ones in the ledger.", "Another road, and another giant on it, still walking. He has not heard yet."},
            "hold1", new String[0], "hold2", new String[0], "hold3", new String[0]);

    private static final class Walker {
        final WkMob body;
        final List<Vec3> path;
        final double speed;
        double gone;
        int lane;

        Walker(WkMob body, List<Vec3> path, double speed, double gone) {
            this.body = body;
            this.path = path;
            this.speed = speed;
            this.gone = gone;
        }
    }

    /** One hour of one giant, played for whoever tended him. All places are marks, so it works however the site is turned. */
    private static final class Show {
        final ServerLevel level;
        final String key, id;
        final int stage;
        final String hue;
        final List<String> kept;
        final Map<UUID, Float> hold = new HashMap<>();
        final Map<UUID, Integer> looks = new HashMap<>();
        final Set<UUID> strayed = new HashSet<>(), arrived = new HashSet<>();
        final WorldSystem.Site site;
        final Map<String, Vec3> points = new HashMap<>();
        final List<Walker> walkers = new ArrayList<>();
        final List<Entity> cast = new ArrayList<>();
        int t = -1, count, holdTint, fight;
        boolean over;

        Show(ServerLevel level, String key, int stage, List<String> kept) {
            this.level = level;
            this.key = key;
            this.id = PLACE.get(key);
            this.stage = stage;
            this.kept = kept;
            site = WorldSystem.site(level.getServer(), BoneOrchard.id(id.equals("cross") ? "mem_crossroads" : id.equals("hold") ? "mem_holding" : "mem_" + id));
            hue = switch (id) {
                case "cross" -> "slate";
                case "hold" -> "rust";
                default -> "amber";
            };
        }

        void join(ServerPlayer p) {
            hold.put(p.getUUID(), 100f);
            arrived.remove(p.getUUID());
            Fx.flash(p, 0xFF000000 | (id.equals("cross") ? 0x5B7F9C : id.equals("hold") ? 0xA84A34 : 0xD99A3C), 40);
            WorldSystem.warp(p, id(id.equals("hold") && t > 1000 ? "hold_shoulder" : id + "_in"));
            Fx.title(p, Component.literal(switch (id) {
                case "kitchen" -> "A kitchen, from below";
                case "market" -> "An ordinary market day";
                case "cross" -> "The crossroads, the last evening";
                default -> "The holding";
            }).withStyle(ChatFormatting.ITALIC), Component.literal(stage == 1 ? "by its feet" : stage == 2 ? "by its voices" : "with open eyes"), 15, 45, 20);
            Fx.tint(p, tint());
        }

        int tint() {
            int c = switch (hue) {
                case "slate" -> 0x1E3448;
                case "rust" -> 0x40150E;
                default -> 0x4A2E08;
            };
            return (stage == 1 ? 0x8C000000 : stage == 2 ? 0xA8000000 : 0x1C000000) | c;
        }

        Vec3 at(String name) {
            return points.computeIfAbsent(name, n -> {
                Vec3 v = point(level.getServer(), n);
                return v == null ? players().stream().findFirst().map(Entity::position).orElse(Vec3.ZERO) : v;
            });
        }

        List<Vec3> path(String name, int n) {
            List<Vec3> out = new ArrayList<>();
            for (int i = 0; i < n; i++) out.add(at(name + i));
            return out;
        }

        List<ServerPlayer> players() {
            return level.players().stream().filter(p -> hold.containsKey(p.getUUID())).toList();
        }

        boolean on(double second) {
            return t == (int) (second * 20);
        }

        boolean from(double a, double b, int every) {
            return t >= a * 20 && t < b * 20 && t % every == 0;
        }

        void cap(double second, String text) {
            if (on(second)) players().forEach(p -> tell(p, text));
        }

        /** A voice from the past: a word in the air, and a ring of light for those who only have ears. */
        void say(double second, String where, String text) {
            if (!on(second)) return;
            Vec3 v = at(where).add(0, 2.2, 0);
            Fx.popup(level, v, text, 0xFFF1D6, 1);
            players().forEach(p -> tell(p, "\"" + text + "\""));
            sound(level, v, "voice.talk_" + (1 + Math.floorMod(text.hashCode(), 4)), 2, .9f);
            if (stage == 2) Sched.repeat(8, 2, i -> Fx.ring(level, ParticleTypes.END_ROD, v.add(0, -1.8, 0), 1 + i * 1.3, 14 + i * 5));
        }

        void snd(double second, String where, String name, float volume, float pitch) {
            if (on(second)) sound(level, at(where), name, volume, pitch);
        }

        void walk(String folk, List<Vec3> path, double speed, double gone) {
            WkMob m = null;
            if (stage == 3) {
                m = MobSystem.spawn(level, BoneOrchard.id(hue + "_" + folk), BlockPos.containing(path.get(0)));
                if (m != null) actor(m);
            }
            Walker w = new Walker(m, path, speed, gone);
            w.lane = level.random.nextInt(3) - 1;
            walkers.add(w);
            step(w);
        }

        void actor(Entity e) {
            LIVE.add(e.getUUID());
            e.addTag(CAST);
            e.setInvulnerable(true);
            if (e instanceof WkMob m) {
                m.setNoAi(true);
                m.setNoGravity(true);
                m.noPhysics = true;
                m.setSilent(true);
            }
            cast.add(e);
        }

        /** Moves a walker on. False at the end of the way. */
        boolean step(Walker w) {
            double left = w.gone += w.speed;
            for (int i = 0; i + 1 < w.path.size(); i++) {
                Vec3 a = w.path.get(i), b = w.path.get(i + 1);
                double len = a.distanceTo(b);
                if (left > len) {
                    left -= len;
                    continue;
                }
                Vec3 side = b.subtract(a).multiply(1, 0, 1).normalize().yRot(Mth.HALF_PI).scale(w.lane * .8), v = a.lerp(b, len < .01 ? 0 : left / len).add(side);
                if (w.body != null) {
                    float y = yaw(a, b);
                    w.body.moveTo(v.x, v.y, v.z, y, 0);
                    w.body.setYBodyRot(y);
                    w.body.setYHeadRot(y);
                } else if (t % 7 == Math.floorMod(w.hashCode(), 7)) {
                    if (stage == 1) level.sendParticles(dust(level, v), v.x, v.y + .1, v.z, 5, .15, .02, .15, .02);
                    if (t % 14 < 7) sound(level, v, "sfx.hit_soft", .25f, 1.5f);
                }
                return true;
            }
            return false;
        }

        /** Eight of something heavy, one after the other. Nobody ever sees more than the ground. */
        void heavies(double start, double seconds, double gap, String a, String b, boolean count) {
            for (int i = 0; i < 8; i++) {
                int k = t - (int) ((start + i * gap) * 20), n = (int) (seconds * 20);
                if (k < 0 || k > n) continue;
                if (count && k == n) {
                    String word = List.of("One.", "Two.", "Three.", "Four.", "Five.", "Six.", "Seven.", "Eight.").get(i);
                    Fx.popup(level, at(b).add(0, 3, 0), word, 0xFFFFFF, 1.6f);
                    players().forEach(p -> tell(p, "\"" + word + "\""));
                    players().forEach(p -> p.playNotifySound(Sounds.get("sfx.bell"), net.minecraft.sounds.SoundSource.AMBIENT, .5f, .6f));
                }
                if (k % 11 != 0) continue;
                Vec3 p = at(a), q = at(b), side = q.subtract(p).normalize().yRot(Mth.HALF_PI).scale(k % 22 == 0 ? 1.6 : -1.6), v = p.lerp(q, (double) k / n).add(side);
                Fx.ring(level, dust(level, v), v.add(0, .2, 0), 1.6, 26);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, v.x, v.y + .1, v.z, 4, .8, 0, .8, .01);
                sound(level, v, "sfx.slam", 1.6f, .5f);
                Fx.shake(level, v, 40, 1.1f, 7);
                Garden g = Garden.of(level.getServer());
                BlockPos f = BlockPos.containing(v).below();
                for (BlockPos c : BlockPos.betweenClosed(f.offset(-1, 0, -1), f.offset(1, 0, 1))) if (painted(level.getBlockState(c))) g.temp(level, c, block(hue + "_mark"), 4000);
            }
        }

        void shut(double start, String a, String b) {
            int k = t - (int) (start * 20);
            if (k < 0 || k > 24 || k % 6 != 0) return;
            BlockPos p = BlockPos.containing(at(a)), q = BlockPos.containing(at(b));
            Garden g = Garden.of(level.getServer());
            Vec3 mid = Vec3.atCenterOf(p).lerp(Vec3.atCenterOf(q), .5);
            for (BlockPos c : BlockPos.betweenClosed(p, q)) {
                double d = Math.hypot(c.getX() + .5 - mid.x, c.getZ() + .5 - mid.z);
                if (d >= 3 - k / 6.0 * .85) g.temp(level, c, block(hue + "_mark"), 4000);
            }
            sound(level, mid, k == 24 ? "sfx.hit_metal" : "sfx.creak", 3, k == 24 ? .5f : .7f);
            if (k == 24) {
                Fx.popup(level, mid, "CLACK", 0xFFFFFF, 2);
                Fx.shake(level, mid, 160, 1.5f, 10);
            }
        }

        /** The lamps of a road far away, one after another, and the giant who was on it. */
        void roadOut(double start, String road, boolean giant) {
            int k = t - (int) (start * 20);
            if (k < 0 || k > 60) return;
            Vec3 a = at(road + "a"), b = at(road + "b");
            Garden g = Garden.of(level.getServer());
            int n = (int) Math.round(a.distanceTo(b) / 5);
            for (int i = 0; i <= n; i++) if (i * 40 / Math.max(1, n) == k) {
                BlockPos c = BlockPos.containing(a.lerp(b, (double) i / n));
                g.temp(level, c, Blocks.AIR.defaultBlockState(), 4000);
                if (i % 3 == 0) debris(Vec3.atCenterOf(c), block(hue + "_light"), new Vec3(0, -.1, 0));
            }
            if (k == 0) players().forEach(p -> p.playNotifySound(Sounds.get("sfx.collapse"), net.minecraft.sounds.SoundSource.AMBIENT, .5f, .6f));
            if (!giant || k != 44) return;
            BlockPos c = BlockPos.containing(at(road + "g"));
            for (BlockPos x : BlockPos.betweenClosed(c.offset(-5, -5, -5), c.offset(5, 6, 5))) {
                BlockState s = level.getBlockState(x);
                if (s.isAir()) continue;
                if ((x.getX() + x.getY() + x.getZ()) % 2 == 0) debris(Vec3.atCenterOf(x), s, new Vec3(0, -.05, 0));
                g.temp(level, x, Blocks.AIR.defaultBlockState(), 4000);
            }
            players().forEach(p -> p.playNotifySound(Sounds.get("voice.stone.death"), net.minecraft.sounds.SoundSource.AMBIENT, 1, .5f));
        }

        void debris(Vec3 at, BlockState state, Vec3 v) {
            FallingBlockEntity f = EntityType.FALLING_BLOCK.create(level);
            if (f == null) return;
            CompoundTag tag = new CompoundTag();
            tag.put("BlockState", NbtUtils.writeBlockState(state));
            tag.putInt("Time", 1);
            f.load(tag);
            f.dropItem = false;
            f.disableDrop();
            f.setPos(at);
            f.setStartPos(BlockPos.containing(at));
            f.setDeltaMovement(v);
            actor(f);
            f.setInvulnerable(false);
            level.addFreshEntity(f);
        }

        void put(ServerPlayer p, String where, String look) {
            Vec3 a = at(where), b = at(look);
            p.teleportTo(level, a.x, a.y, a.z, yaw(a, b), (float) (-Mth.atan2(b.y - a.y - 1.6, b.subtract(a).horizontalDistance()) * Mth.RAD_TO_DEG));
            p.resetFallDistance();
        }

        void tick() {
            List<ServerPlayer> here = players();
            if (here.isEmpty() && t > 40) {
                end(false);
                return;
            }
            t++;
            here = here.stream().filter(this::stays).toList();
            if (t < 40) return;
            if (id.equals("market") && level.getGameTime() % 10 == 0) {
                WkMob foe = MobSystem.find(level, BoneOrchard.id("unnamed"));
                fight = foe != null && foe.isAlive() && !foe.resting() && here.stream().anyMatch(p -> foe.distanceTo(p) < 40) ? 200 : Math.max(0, fight - 10);
            }
            switch (id) {
                case "kitchen" -> kitchen();
                case "market" -> market();
                case "cross" -> crossroads();
                default -> {
                    if (stage == 3) holding();
                    else holdingEarly();
                }
            }
            walkers.removeIf(w -> {
                if (step(w)) return false;
                if (w.body != null) w.body.discard();
                return true;
            });
            cast.removeIf(Entity::isRemoved);
            if (!over) for (ServerPlayer p : here) attend(p);
        }

        /** False for those on the way in, and for those who are no longer here: the dead and the called away stay where they are now, whoever fell off the edge goes back to the bed. */
        boolean stays(ServerPlayer p) {
            if (site == null) return true;
            UUID u = p.getUUID();
            if (p.isAlive() && site.box().inflatedBy(6).isInside(p.blockPosition())) return arrived.add(u) || true;
            if (p.isAlive() && !arrived.contains(u)) return false;
            if (p.isAlive() && site.box().inflatedBy(30).isInside(p.blockPosition())) leave(p);
            else {
                hold.remove(u);
                Fx.tint(p, 0);
                Fx.gauge(p, 0, "");
                p.removeEffect(MobEffects.SLOW_FALLING);
            }
            return false;
        }

        // --- attention
        void attend(ServerPlayer p) {
            p.resetFallDistance();
            if (id.equals("hold")) {
                if (t % 20 == 0) {
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false, false));
                    if (stage == 3 && t > 1040 && t < 2900) Fx.gauge(p, count * 100f / 3112, String.format("%,d", count));
                    else Fx.gauge(p, 100, "");
                }
                return;
            }
            boolean in = fight > 0 || inside(p.position());
            float h = hold.get(p.getUUID()), was = h;
            boolean winter = season(Garden.of(p.server)) == 3;
            h = Mth.clamp(h + (in ? 1.2f : winter ? -.125f : -.25f), 0, 100);
            hold.put(p.getUUID(), h);
            if (!in) strayed.add(p.getUUID());
            if (t % 10 == 0) {
                Fx.gauge(p, h, in ? "He is paying attention" : "Get back into the light");
                int fog = (int) ((100 - h) * 1.9);
                if (h < 100 || was < 100) Fx.tint(p, h > 90 ? tint() : Math.max(tint() >>> 24, fog) << 24 | 0xCFC4A8);
            }
            if (h < 45 && was >= 45 && stage > 1 && id.equals("market")) {
                WkMob m = MobSystem.spawn(level, BoneOrchard.id("hollow"), p.blockPosition().relative(p.getDirection().getOpposite(), 6));
                if (m != null) {
                    LIVE.add(m.getUUID());
                    m.addTag(CAST);
                    cast.add(m);
                }
            }
            if (h <= 0) {
                tell(p, "You lost the thread. He was looking the other way.");
                leave(p);
                return;
            }
            if (t % 5 == 0) notice(p, in);
        }

        Vec3 light() {
            int n = switch (id) {
                case "market" -> 8;
                default -> 7;
            };
            double f = Mth.clamp((t - 60.0) / (length() * 20 - 120), 0, 1) * (n - 1);
            int i = Math.min(n - 2, (int) f);
            return at(id + "_a" + i).lerp(at(id + "_a" + (i + 1)), f - i);
        }

        int length() {
            return switch (id) {
                case "kitchen" -> 42;
                case "market" -> 78;
                default -> 66;
            };
        }

        List<Vec3> patches() {
            List<Vec3> out = new ArrayList<>();
            for (String k : kept) out.add(at(id + "_" + k));
            if (id.equals("market")) out.addAll(List.of(at("market_folk0"), at("market_folk1")));
            return out;
        }

        boolean inside(Vec3 v) {
            return v.distanceTo(light()) < 11 || !id.equals("kitchen") && patches().stream().anyMatch(q -> v.distanceTo(q) < 6);
        }

        void lights() {
            if (t % 4 != 0) return;
            Fx.ring(level, ParticleTypes.END_ROD, light().add(0, .15, 0), 10.5, 34);
            if (t % 12 == 0 && !id.equals("kitchen")) patches().forEach(q -> Fx.ring(level, ParticleTypes.WAX_ON, q.add(0, .2, 0), 5.7, 18));
        }

        void notice(ServerPlayer p, boolean in) {
            String[] texts = DETAILS.get(id + stage);
            CompoundTag seen = Keeper.of(p).sub("bone_drawn");
            Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
            int hit = -1;
            for (int i = 0; i < texts.length; i++) {
                Vec3 v = at(id + "_" + STAGES[stage] + i).add(0, .6, 0);
                double d = v.distanceTo(eye);
                boolean fresh = !seen.getBoolean(id + stage + i);
                if (fresh && t % 20 == 0) level.sendParticles(p, ParticleTypes.WAX_OFF, true, v.x, v.y, v.z, 3, .4, .4, .4, 0);
                if (fresh && (d < 16 || stage == 3 && d < 110) && v.subtract(eye).normalize().dot(look) > (d < 4 ? .85 : .965)) hit = i;
            }
            if (hit < 0 || !in) {
                looks.remove(p.getUUID());
                return;
            }
            if (looks.merge(p.getUUID(), 1, Integer::sum) < 7) return;
            looks.remove(p.getUUID());
            seen.putBoolean(id + stage + hit, true);
            p.displayClientMessage(Component.literal("Drawn in the garden book: ").withStyle(ChatFormatting.GOLD).append(Component.literal(texts[hit]).withStyle(ChatFormatting.ITALIC, ChatFormatting.WHITE)), false);
            sound(level, p.position(), "sfx.pencil", 1, 1);
            Hooks.signal(p, BoneOrchard.id("noticed_" + id + "_" + STAGES[stage] + hit));
            Hooks.signal(p, BoneOrchard.id("noticed"));
            for (int i = 0; i < texts.length; i++) if (!seen.getBoolean(id + stage + i)) return;
            give(p, "milk_tooth");
            Fx.popup(level, eye.add(0, .8, 0), "ALL OF IT", 0xFFE9B0, 1.2f);
        }

        // --- the hours themselves
        void kitchen() {
            lights();
            cap(2.5, "A floor. Everything else is a long way up.");
            if (from(4, 36, 160)) walk("child", path("kitchen_a", 7), .42, 0);
            cap(8, "Round the table. Round the table. Four small feet and no plan.");
            cap(14, "Somebody laughs. Twice, in two voices.");
            snd(14, "kitchen_feet0", "voice.talk_3", 2, 1.1f);
            snd(14.7, "kitchen_feet1", "voice.talk_1", 2, .9f);
            cap(20, "Her shoes are under her chair. And across from them...");
            cap(26, "...boots. Large ones. Mud on the left.");
            cap(33, "A hand comes down. It smells of earth. It knows exactly where to scratch.");
            finishAt(length());
        }

        void market() {
            lights();
            // A column of light over whoever Teasel's drawing and pan are for.
            if (t % 10 == 0) for (ServerPlayer p : players()) for (int i = 0; i < 2; i++) if (Facts.questState.apply(p, BoneOrchard.id("market_day")).contains(i == 0 ? "step:linnet" : "step:ash")) {
                Vec3 v = at("market_folk" + i);
                level.sendParticles(p, ParticleTypes.END_ROD, true, v.x, v.y + 6, v.z, 14, .1, 2, .1, 0);
            }
            if (t % 10 == 0) for (ServerPlayer p : players()) if (Facts.questState.apply(p, BoneOrchard.id("tuesday")).contains("step:ribbon") && !Facts.questState.apply(p, BoneOrchard.id("tuesday")).contains("ribbon_back")) {
                Vec3 v = at("market_ribbon");
                level.sendParticles(p, ParticleTypes.END_ROD, true, v.x, v.y + 6, v.z, 14, .1, 2, .1, 0);
            }
            if (from(2, 70, 46)) {
                walk("folk", path("market_w0_", 5), .1, 0);
                walk(t % 92 == 0 ? "child" : "folk", path("market_w1_", 5), t % 92 == 0 ? .24 : .11, 0);
                walk("folk", path("market_w2_", 5), .09, 0);
            }
            if (from(2, 70, 100)) for (int i = 0; i < 4; i++) {
                List<Vec3> d = path("market_d", 4);
                Collections.rotate(d, i);
                d.add(d.get(0));
                walk("folk", d, .17, 0);
            }
            if (from(2, 74, 64)) level.players().stream().filter(p -> hold.containsKey(p.getUUID())).forEach(p -> Fx.send(p, new Net.Shake(.35f, 18)));
            if (stage == 1) {
                cap(3, "Weight. Hooves, wheels, a great many shoes. The road itself hums.");
                cap(14, "Somebody drags a table. It has been dragged before.");
                cap(28, "Two feet, left of the pump. One two three. One two three.");
                cap(44, "Small shoes run, and stop, and stand on their toes.");
                cap(60, "And under all of it, his own step. Left. Right. He is being careful.");
            } else if (stage == 2) {
                cap(3, "Dark. Then somebody drops a pan, and there is a square.");
                snd(5, "market_ears0", "sfx.crash", 2, 1);
                say(9, "market_ears0", "Two pounds of the good ones, love.");
                say(17, "market_ears2", "Da's gone ahead to the crossroads.");
                say(20, "market_ears2", "He took his good boots.");
                snd(27, "market_ears1", "sfx.bell", 2, .8f);
                say(31, "market_folk0", "Is it still Sunday?");
                say(39, "market_childs_shoe", "Mama, can I have the white one?");
                say(47, "market_ears0", "Oi! Winnow! Mind the bump!");
                say(50, "market_ears0", "...Thank you!");
                say(60, "market_ears1", "They say it's a vote. All the towns are sending somebody.");
            } else {
                cap(3, "There are other roads in the sky, like strings with lamps on.");
                cap(16, "Nobody looks at you. A woman steps round you without knowing why.");
                cap(30, "The people in colour are not remembered. They are only late for supper.");
                cap(46, "A small girl with a white ribbon looks at a big girl with none.");
                cap(62, "The whole square leans, very slightly. He is going round a corner.");
            }
            finishAt(length());
        }

        void crossroads() {
            lights();
            heavies(12, 6, 1.7, "cross_t0", "cross_t1", stage == 2);
            if (stage < 3) cap(3, stage == 1 ? "He is the one in front. Everybody behind him has stopped." : "Wind. A great many people being quiet.");
            if (from(12, 28, 24)) walk("folk", path("cross_t", 2), .28, 0);
            if (stage == 1) {
                cap(13, "Eight. In single file. He feels each one in his knees.");
                cap(27, "Behind them, hundreds of small shoes, of many makes.");
                cap(48, "The small shoes come back. Running. The eight do not.");
                cap(58, "Some stop at the threshold, toes pointing in, and stay.");
            } else if (stage == 2) {
                cap(31, "No voice from the eight. Not one of them asks.");
                say(33.5, "cross_door", "That's all of them.");
                say(36, "cross_door", "Shut it.");
                say(43, "cross_ears1", "It's done. It's done. Don't look at me.");
                cap(50, "Then the hum stops, which had never stopped.");
                cap(60, "Then a crack.");
            } else {
                cap(3, "He looks at the road, as a leader must. A white frame stands on it, alone.");
                cap(14, "Eight shadows pass. They are too big for the frame. He looks at his feet.");
                cap(34, "Travellers in Sunday clothes are leaning on a door.");
                cap(50, "There is wax on it, and a seal. Somebody has brought a chair, to sit by it.");
            }
            shut(37, "cross_leaf0", "cross_leaf1");
            if (from(44, 58, 16)) walk(t % 48 == 28 ? "child" : "folk", path("cross_w" + t / 16 % 3 + "_", t / 16 % 3 == 2 ? 4 : 5), .3, 0);
            roadOut(60, "cross_far0", true);
            if (on(60)) crack("cross_door", 2);
            finishAt(length());
        }

        void crack(String where, float force) {
            Vec3 v = at(where);
            Fx.popup(level, v.add(0, 4, 0), "CRACK", 0xFFFFFF, 2.6f);
            players().forEach(p -> {
                Fx.send(p, new Net.Shake(force, 26));
                p.playNotifySound(Sounds.get("sfx.collapse"), net.minecraft.sounds.SoundSource.AMBIENT, 1, .6f);
            });
        }

        /** The holding with feet or ears only: forty seconds in the dark. */
        void holdingEarly() {
            if (on(2.1)) players().forEach(p -> put(p, "hold_shoulder", "hold_look"));
            if (from(4, 34, 10)) walk("folk", path("hold_c", 9), .3, level.random.nextInt(60));
            if (stage == 1) {
                cap(3, "The road is gone from under him. He is standing in the gap.");
                cap(10, "One heel goes in. Wet. Cold. It holds.");
                if (on(10)) splash();
                cap(18, "Feet, on his arm. On his shoulder. Down his back. He is counting them.");
                cap(30, "Two thousand and nine. Two thousand and ten. Do not move.");
            } else {
                say(4, "hold_c1", "TAM! TAM, THIS WAY!");
                say(9, "hold_c2", "Don't look down. Look at my hat.");
                snd(15, "hold_c3", "sfx.creak", 2, .6f);
                say(18, "hold_c1", "Whose baby is this?");
                say(25, "hold_child", "Are you coming down too?");
                cap(33, "He does not answer. Listen. He is counting.");
            }
            if (from(6, 36, 90)) players().forEach(p -> Fx.send(p, new Net.Shake(.9f, 24)));
            finishAt(40);
        }

        void splash() {
            Vec3 v = at("hold_heel");
            level.sendParticles(ParticleTypes.SPLASH, v.x, v.y + 1, v.z, 300, 7, .5, 4, .4);
            level.sendParticles(ParticleTypes.CLOUD, v.x, v.y + 1, v.z, 60, 6, .5, 3, .1);
            Fx.shake(level, v, 160, 2.2f, 40);
            players().forEach(p -> p.playNotifySound(Sounds.get("sfx.slam"), net.minecraft.sounds.SoundSource.AMBIENT, 1, .4f));
        }

        void holding() {
            Garden garden = Garden.of(level.getServer());
            // 1. an evening on the road
            if (on(2.2)) players().forEach(p -> {
                put(p, "hold_in", "hold_door");
                Fx.music(p, null);
            });
            cap(2.5, "Evening. The road hums underfoot. Marl is second in line, and his feet hurt.");
            if (from(2, 11, 18)) walk(t % 54 == 0 ? "child" : "folk", path("hold_t", 2), .13, 20 + level.random.nextInt(40));
            say(5, "hold_t0", "Mind the step.");
            say(7.3, "hold_t0", "Have you got the cat?");
            say(9.3, "hold_t0", "I've got A cat.");
            cap(12, "Everybody stands to one side.");
            // 2. the eight, and the door
            heavies(13, 9, 1.5, "hold_t0", "hold_t1", true);
            cap(17, "Marl does not look. It seemed rude.");
            say(34.5, "hold_door", "That's all of them.");
            say(36.2, "hold_door", "Shut it.");
            shut(37, "hold_leaf0", "hold_leaf1");
            cap(40, "Somebody cries. Nobody says anything to them.");
            cap(43, "The road has stopped humming.");
            // 3. it breaks, and he has hold of both ends
            roadOut(45, "hold_far0", true);
            if (from(47, 50, 8)) players().forEach(p -> Fx.send(p, new Net.Shake(.4f + (t - 940) / 60f, 10)));
            if (on(47.5)) crack("hold_door", 1);
            if (on(49.6)) crack("hold_in", 3);
            if (on(50)) players().forEach(p -> {
                Fx.flash(p, 0xFFFFFFFF, 34);
                put(p, "hold_shoulder", "hold_look");
                p.playNotifySound(Sounds.get("sfx.explode"), net.minecraft.sounds.SoundSource.AMBIENT, 1, .5f);
                Fx.send(p, new Net.Shake(3.5f, 70));
            });
            int k = t - 1000;
            if (k >= 0 && k < 44) {
                BlockPos a = BlockPos.containing(at("hold_mid0")), b = BlockPos.containing(at("hold_mid1"));
                Vec3 mid = Vec3.atCenterOf(a).lerp(Vec3.atCenterOf(b), .5);
                for (BlockPos c : BlockPos.betweenClosed(a, b)) {
                    double d = Vec3.atCenterOf(c).subtract(mid).horizontalDistance();
                    if ((int) (d * 1.25) != k) continue;
                    BlockState s = level.getBlockState(c);
                    if (s.isAir()) continue;
                    if (Math.floorMod(c.hashCode(), 9) == 0) debris(Vec3.atCenterOf(c), s, new Vec3(level.random.nextGaussian() * .08, .05, level.random.nextGaussian() * .08));
                    garden.temp(level, c, Blocks.AIR.defaultBlockState(), 3400);
                }
            }
            cap(53, "He had hold of both ends before anybody asked him.");
            // 4. three towns climb down past him
            if (on(50.5)) for (int i = 0; i < 26; i++) walk(i % 4 == 0 ? "child" : "folk", path("hold_c", 9), .15, 10 + i * 7);
            if (from(52, 100, 15)) walk(t % 45 == 0 ? "child" : "folk", path("hold_c", 9), .15 + level.random.nextDouble() * .04, 0);
            if (t >= 1040 && t < 2400) count = (int) (3110 * Math.pow((t - 1040) / 1360.0, .8));
            if (from(56, 118, 90)) Fx.popup(level, at("hold_head"), String.format("%,d", count), BONE, 2);
            if (from(52, 134, 26)) sound(level, at("hold_head"), "voice.talk_1", .7f, .55f);
            say(57, "hold_c1", "TAM! TAM, THIS WAY!");
            say(60, "hold_c2", "Here! I'm here! I've got Gran!");
            say(64, "hold_c1", "Give me the baby. Give me the other baby.");
            roadOut(67, "hold_far1", true);
            cap(70, "Further along, somebody else has let go.");
            say(75, "hold_c2", "Don't look down. Look at my hat.");
            if (on(80)) splash();
            cap(80.5, "His heel goes into the meadow, up to the ankle.");
            say(86, "hold_c1", "Leave the piano!");
            roadOut(90, "hold_far2", true);
            roadOut(94, "hold_far3", false);
            cap(98, "There are no other lights now.");
            snd(102, "hold_c1", "sfx.creak", 3, .5f);
            if (on(103.4)) crack("hold_c1", 1.6f);
            cap(105, "A rope goes. He moves one finger. The people stay where they are.");
            say(110, "hold_c1", "Is that everybody from the baker's?");
            // 5. the last one
            if (on(110)) walk("child", List.of(at("hold_c1"), at("hold_c2"), at("hold_child")), .25, 0);
            int asked = 119;
            if (from(115.8, 128, 200)) {
                WkMob child = MobSystem.spawn(level, BoneOrchard.id("rust_child"), BlockPos.containing(at("hold_child")));
                if (child != null) {
                    actor(child);
                    child.setYHeadRot(yaw(child.position(), at("hold_head")));
                    child.setYBodyRot(yaw(child.position(), at("hold_head")));
                    child.addTag("asking");
                }
            }
            say(asked, "hold_child", "Are you coming down too?");
            if (on(125.5)) {
                cast.stream().filter(e -> e.getTags().contains("asking")).forEach(Entity::discard);
                walk("child", List.of(at("hold_child"), at("hold_c3"), at("hold_c4"), at("hold_c5"), at("hold_c6"), at("hold_c7")), .42, 0);
            }
            if (on(127)) count = 3111;
            say(127, "hold_head", "Three thousand, one hundred and eleven.");
            if (on(132)) count = 3112;
            say(132, "hold_head", "Three thousand, one hundred and twelve.");
            say(136, "hold_head", "That's everyone.");
            // 6. and then he went on holding
            cap(140, "He held on for four more days, in case somebody had forgotten something.");
            if (t >= 2800 && t < 2980) {
                int dark = (int) (150 + 100 * Math.sin((t - 2800) / 180.0 * Math.PI * 8 - 1.57));
                if (t % 3 == 0) players().forEach(p -> Fx.tint(p, dark << 24 | 0x12060A));
            }
            if (on(149)) players().forEach(p -> {
                Fx.flash(p, 0xFFFFFFFF, 40);
                Fx.tint(p, 0);
                put(p, "hold_window", "hold_lake");
            });
            if (on(149.1)) for (int i = 0; i < 4; i++) {
                WkMob m = MobSystem.spawn(level, BoneOrchard.id(List.of("amber_folk", "slate_child", "amber_child", "slate_folk").get(i)), BlockPos.containing(at("hold_b" + i)));
                if (m != null) actor(m);
            }
            cap(150.5, "Last of all, through a gap no wider than a window:");
            for (int i = 1; i < 7; i++) if (on(151 + i * 1.1)) for (ServerPlayer p : players()) p.playNotifySound(Sounds.get("sfx.hum_" + i), net.minecraft.sounds.SoundSource.AMBIENT, 1, 1);
            cap(155, "A lake in the shape of a heel. Somebody is building a tower beside it.");
            cap(161, "Down there, somebody laughs. He cannot see who.");
            finishAt(167);
        }

        void finishAt(int seconds) {
            if (t != seconds * 20) return;
            // Nobody is carried out of a fight, or away from what it dropped.
            if (fight > 0) t--;
            else end(true);
        }

        void leave(ServerPlayer p) {
            hold.remove(p.getUUID());
            looks.remove(p.getUUID());
            home(p, key);
        }

        void end(boolean whole) {
            if (over) return;
            over = true;
            for (ServerPlayer p : players()) {
                if (!stays(p)) continue;
                boolean steady = !strayed.contains(p.getUUID());
                Fx.flash(p, 0xFFF5EFDF, 40);
                leave(p);
                if (!whole) continue;
                Keeper.of(p).sub("bone_seen").putBoolean(key + stage, true);
                if (id.equals("kitchen")) Hooks.signal(p, BoneOrchard.id("saw_kitchen"));
                for (int s = 1; s <= stage; s++) Hooks.signal(p, BoneOrchard.id("saw_" + key + "_" + STAGES[s]));
                if (id.equals("market") && steady) Hooks.signal(p, BoneOrchard.id("whole_hour"));
                if (id.equals("hold") && stage == 3) Hooks.signal(p, BoneOrchard.id("stayed"));
            }
            close();
        }

        void close() {
            cast.forEach(e -> {
                LIVE.remove(e.getUUID());
                e.discard();
            });
            cast.clear();
            walkers.clear();
            Garden g = Garden.of(level.getServer());
            if (site == null) return;
            Map<String, Temp> mine = new LinkedHashMap<>(g.temps);
            mine.values().removeIf(x -> x.dim != level.dimension() || !site.box().isInside(x.pos));
            mine.forEach((k, x) -> g.temps.put(k, new Temp(x.dim, x.pos, x.old, x.now, 0)));
        }
    }

    // --- the rule -----------------------------------------------------------------------------------------------------
    private static final Map<UUID, Integer> SIT = new HashMap<>();

    private static void tick(ServerPlayer p) {
        if (p.fallDistance > 6 && WorldSystem.site(p.server, id("mem_square")) instanceof WorldSystem.Site s && p.getY() < s.box().minY() && s.box().inflatedBy(6).isInside(p.blockPosition().atY(s.box().minY()))) {
            p.resetFallDistance();
            WorldSystem.warp(p, id("square_in"));
        }
        String memory = p.tickCount % 20 == 0 ? inMemory(p) : null;
        Show show = SHOWS.values().stream().filter(s -> s.hold.containsKey(p.getUUID())).findFirst().orElse(null);
        if (memory != null && show == null && p.isAlive()) {
            WorldSystem.Site square = WorldSystem.site(p.server, id("mem_square"));
            boolean fighting = square != null && square.box().inflatedBy(4).isInside(p.blockPosition());
            // The museum sends people straight to a rematch, without a memory around it.
            // The fight stays around the boss home: arena 14, and a player still counts 8 past that.
            GlobalPos bossAt = WorldSystem.locate(p.server, "boss:" + id("unnamed"));
            GlobalPos stone = WorldSystem.locate(p.server, "rematch:" + id("unnamed"));
            // closerThan is a sphere; the fight still counts a player 22 across and 24 up from the boss home.
            boolean nearFight = bossAt != null && bossAt.dimension().equals(p.level().dimension()) && p.blockPosition().closerThan(bossAt.pos(), 40)
                    || stone != null && stone.dimension().equals(p.level().dimension()) && p.blockPosition().closerThan(stone.pos(), 48);
            if (!fighting && nearFight) return;
            if (!fighting && !p.isCreative()) {
                home(p, memory);
                return;
            }
            Fx.gauge(p, 100, "The last evening");
            return;
        }
        if (show != null || memory != null) return;
        sit(p);
        if (p.tickCount % 20 != 0) return;
        Garden g = Garden.of(p.server);
        String key = Keeper.of(p).tag().getString("bone_bed");
        Bed b = g.beds.get(key);
        Giant giant = giant(key);
        if (b == null || b.stage < 0) Fx.gauge(p, 0, SEASONS[season(g)]);
        else {
            double part = b.stage >= giant.top ? 0 : b.grown / Math.max(1, need(b, giant));
            int left = (int) Math.max(0, (need(b, giant) - b.grown) / SEASON_SPEED[season(g)]);
            boolean waits = giant.top == 5 && b.stage == 4;
            Fx.gauge(p, (float) ((b.stage + part) / giant.top * 100), SEASONS[season(g)] + ", " + giant.name + (b.stage >= giant.top ? " is up" : waits ? " is waiting" : ": " + part(giant, b.stage + 1) + " in " + left / 60 + ":" + String.format("%02d", left % 60)));
        }
        feedSexton(p);
    }

    /** Crouch beside a bed for six seconds and hum. Something hums back. */
    private static void sit(ServerPlayer p) {
        if (!p.isCrouching()) {
            SIT.remove(p.getUUID());
            return;
        }
        int n = SIT.merge(p.getUUID(), 1, Integer::sum);
        if (n % 20 != 0 || n > 120) return;
        BlockPos bed = BlockPos.findClosestMatch(p.blockPosition(), 4, 3, c -> p.level().getBlockState(c).is(block("bone_bed").getBlock())).orElse(null);
        if (bed == null) return;
        Bed b = Garden.of(p.server).beds.get(bedKey(p.serverLevel(), bed));
        String mine = bedKey(p.serverLevel(), bed);
        boolean asleep = mine.equals("winnow") || mine.equals("marl") && !Facts.get(p.server, id("marl_known")).equals("unknown");
        if ((b == null || b.stage < 0) && !asleep) {
            if (n == 20) tell(p, status(Garden.of(p.server), bedKey(p.serverLevel(), bed)));
            return;
        }
        if (n <= 120) {
            sound(p.serverLevel(), p.position(), "sfx.hum_" + n / 20, .8f, 1);
            Fx.popup(p.serverLevel(), p.getEyePosition().add(0, .5, 0), "hm", BONE, .8f);
        }
        if (n == 120) {
            String key = bedKey(p.serverLevel(), bed);
            care(p, p.serverLevel(), bed, key, "company");
            CompoundTag hummed = Keeper.of(p).sub("bone_hummed");
            if (!key.contains("|") && !hummed.getBoolean(key)) {
                hummed.putBoolean(key, true);
                Feats.count(p, id("six_notes"), 1);
            }
            for (int i = 1; i <= 6; i++) {
                int note = i;
                Sched.in(i * 9, () -> sound(p.serverLevel(), Vec3.atCenterOf(bed), "sfx.hum_" + note, 1, .5f));
            }
        }
    }

    /** Sixteen ordinary bones in front of it, and the Sexton takes them and goes. */
    private static void feedSexton(ServerPlayer p) {
        WkMob s = MobSystem.find(p.serverLevel(), id("sexton"));
        if (s == null || !s.isAlive() || s.distanceTo(p) > 40 || s.getTarget() == null) return;
        List<ItemEntity> bones = p.level().getEntitiesOfClass(ItemEntity.class, s.getBoundingBox().inflate(7), e -> e.getItem().is(Items.BONE));
        if (bones.stream().mapToInt(e -> e.getItem().getCount()).sum() < 16) return;
        int left = 16;
        for (ItemEntity e : bones) {
            int take = Math.min(left, e.getItem().getCount());
            left -= take;
            e.getItem().shrink(take);
            if (e.getItem().isEmpty()) e.discard();
        }
        Fx.popup(p.serverLevel(), s.getEyePosition().add(0, 2, 0), "SUPPER", 0xE8862C, 2);
        Feats.earn(p, id("wanted_supper"));
        s.finish(p);
    }

    // --- quickbone and tools --------------------------------------------------------------------------------------------
    private static boolean quick(ServerPlayer p, ServerLevel level, BlockPos pos) {
        if (!level.getBlockState(pos).canBeReplaced() || !level.getFluidState(pos).isEmpty() && !level.getBlockState(pos).is(Blocks.WATER) || !level.mayInteract(p, pos)) return false;
        Garden.of(p.server).temp(level, pos, block("quickbone"), 1200);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 2, .3, .2, .3, 0);
        return true;
    }

    private static boolean seed(ServerPlayer p, ItemStack stack, boolean worked) {
        if (!worked) {
            sound(p.serverLevel(), p.position(), "sfx.deny", 1, 1);
            tell(p, "There is no room for a bone here.");
            return true;
        }
        p.getCooldowns().addCooldown(stack.getItem(), 12);
        sound(p.serverLevel(), p.position(), "sfx.hit_bone", 1, .7f);
        use(p, stack);
        return true;
    }

    private static boolean rib(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        Direction d = p.getDirection(), side = d.getClockWise();
        BlockPos start = p.blockPosition();
        boolean any = false;
        if (p.isCrouching()) for (int x = -1; x < 2; x++) for (int y = 0; y < 3; y++) any |= quick(p, level, start.relative(d, 2).relative(side, x).above(y));
        else for (int i = 1; i < 7; i++) for (int x = 0; x < 2; x++) any |= quick(p, level, start.below().relative(d, i).relative(side, x));
        return seed(p, stack, any);
    }

    private static boolean shin(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        BlockPos at = p.blockPosition();
        int h = 0;
        while (h < 5 && level.getBlockState(at.above(h)).canBeReplaced() && level.getBlockState(at.above(h + 1)).getCollisionShape(level, at.above(h + 1)).isEmpty() && level.getBlockState(at.above(h + 2)).getCollisionShape(level, at.above(h + 2)).isEmpty()) h++;
        if (h < 2) return seed(p, stack, false);
        p.teleportTo(at.getX() + .5, at.getY() + h + .05, at.getZ() + .5);
        p.resetFallDistance();
        for (int i = 0; i < h; i++) quick(p, level, at.above(i));
        return seed(p, stack, true);
    }

    private static final Map<UUID, Integer> HELD = new HashMap<>();

    private static boolean hand(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        WkMob m = level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(14), e -> Hooks.mayHurt(p, e) && p.hasLineOfSight(e)).stream().min(Comparator.comparingDouble(p::distanceTo)).orElse(null);
        if (m == null) {
            tell(p, "The hand needs something to hold.");
            return true;
        }
        boolean big = m.kind().equals("boss") || m.kind().equals("miniboss");
        int n = big ? HELD.merge(m.getUUID(), 1, Integer::sum) : 3;
        m.stagger(big ? n % 3 == 0 ? 100 : 16 : 60);
        Fx.popup(level, m.getEyePosition().add(0, 1, 0), big && n % 3 != 0 ? n % 3 + " OF 3" : big ? "DOWN!" : "GOTCHA", BONE, big ? 1.8f : 1.2f);
        Fx.ring(level, new BlockParticleOption(ParticleTypes.BLOCK, block("quickbone")), m.position().add(0, .2, 0), m.getBbWidth() * .7 + .4, 30);
        return seed(p, stack, true);
    }

    private static boolean ring(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        // The hanging one is rung with whatever is in the hand, so the bell itself cools down.
        var bell = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id("lead_bell")));
        if (p.getCooldowns().isOnCooldown(bell)) {
            tell(p, "It is still humming from the last time.");
            return true;
        }
        p.getCooldowns().addCooldown(bell, 300);
        sound(level, p.position(), "sfx.bell", 2, .6f);
        Fx.popup(level, p.getEyePosition().add(0, 1, 0), "DONG", 0x8D9299, 1.8f);
        WkMob b = Worldkeepers.ns(level).equals(NS) ? MobSystem.find(level, id("bellwether")) : null;
        if (b != null && b.isAlive() && b.distanceTo(p) < 60 && b.phase() > 0) {  // he has no ears before the second part
            b.stagger(70);
            b.say("...this way?");
        }
        return true;
    }

    // --- attacks --------------------------------------------------------------------------------------------------------
    private static final Map<UUID, Object> PLAN = new HashMap<>();

    private record Rush(Vec3 from, Vec3 to, double width) {}

    /** People run along a line; whoever stands in the way is run over once. */
    private static void rush(WkMob mob, Rush r, JsonObject a, int tick) {
        if (tick < 0 || tick > 24 || !(mob.level() instanceof ServerLevel level)) return;
        Vec3 v = r.from.lerp(r.to, tick / 24.0), side = r.to.subtract(r.from).normalize().yRot(Mth.HALF_PI);
        for (int i = -2; i < 3; i++) {
            Vec3 c = v.add(side.scale(i * r.width / 5));
            level.sendParticles(dust(level, c), c.x, c.y + .3, c.z, 8, .3, .5, .3, .05);
            level.sendParticles(ParticleTypes.CLOUD, c.x, c.y + .8, c.z, 1, .2, .4, .2, .02);
        }
        if (tick % 4 == 0) sound(level, v, "sfx.slam", .8f, 1.4f);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(v, v).inflate(r.width), mob::mayHit)) {
            Vec3 d = e.position().subtract(v);
            if (Math.abs(d.dot(side)) > r.width / 2 || d.horizontalDistance() > 3 || onQuickbone(e) || e.invulnerableTime > 0) continue;
            mob.strike(e, Content.num(a, "power", 1), a);
            Fx.push(e, r.to.subtract(r.from).normalize().scale(.7).add(0, .35, 0));
        }
    }

    private static void warn(ServerLevel level, Rush r, int ticks, int color) {
        Danger.line(level, r.from, yaw(r.from, r.to), r.from.distanceTo(r.to), r.width, ticks, color);
        sound(level, r.from, "sfx.warn_low", 2, 1);
    }

    private static int color(JsonObject a) {
        return Content.color(Content.str(a, "color", ""), 0xFF4030);
    }

    private static void attacks() {
        Hooks.attack(id("tie"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (target == null || !target.isAlive()) return true;
            if (tick == 0) {
                if (target.distanceTo(mob) > 11) return true;
                PLAN.put(mob.getUUID(), target.position());
                Danger.ring(level, target.position(), 6, 100, color(a));
                sound(level, target.position(), "sfx.creak", 1, 1.4f);
            }
            if (!(PLAN.get(mob.getUUID()) instanceof Vec3 knot)) return true;
            if (tick % 4 == 0) Fx.line(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.VINE.defaultBlockState()), knot.add(0, .3, 0), target.position().add(0, .8, 0), .5);
            Vec3 d = knot.subtract(target.position());
            if (d.horizontalDistance() > 6) {
                Fx.launch(target, d.normalize().scale(.75).add(0, .15, 0));
                if (tick % 10 == 0) mob.strike(target, .5, a);
            }
            return tick >= 100;
        });
        Hooks.attack(id("echo"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                if (target == null) return true;
                PLAN.put(mob.getUUID(), target.position());
                Danger.ring(level, target.position(), 2.8, 60, color(a));
            }
            if (!(PLAN.get(mob.getUUID()) instanceof Vec3 v)) return true;
            if (tick % 20 == 0 && tick < 60) Fx.popup(level, v.add(0, 1.5, 0), String.valueOf(3 - tick / 20), 0x8A98A0, 1);
            if (tick < 60) return false;
            near(mob, v, 2.8).forEach(e -> mob.strike(e, Content.num(a, "power", 1), a));
            if (mob.position().subtract(v).horizontalDistance() < 3.2) {
                mob.stagger(50);
                Fx.popup(level, mob.getEyePosition(), "OW", 0xFFFFFF, 1.2f);
                level.getPlayers(p -> p.distanceTo(mob) < 16).forEach(p -> Feats.count(p, id("own_medicine"), 1));
            }
            Danger.wave(level, v, 3, .5, color(a));
            sound(level, v, "sfx.slam", 1, 1.2f);
            return true;
        });
        Hooks.attack(id("undermine"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                if (target == null) return true;
                PLAN.put(mob.getUUID(), target.position());
                Danger.ring(level, target.position(), 4.2, 32, 0x7A5230);
                sound(level, target.position(), "sfx.rumble", 1, 1.2f);
            }
            if (!(PLAN.get(mob.getUUID()) instanceof Vec3 v)) return true;
            if (tick % 3 == 0) level.sendParticles(dust(level, v), v.x, v.y + .1, v.z, 16, 2, .1, 2, .05);
            if (tick < 32) return false;
            for (LivingEntity e : near(mob, v, 4.2)) if (!onQuickbone(e)) {
                mob.strike(e, Content.num(a, "power", 1), a);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 4));
                Fx.popup(level, e.getEyePosition(), "GLOOP", 0x7A5230, 1.2f);
            }
            sound(level, v, "sfx.collapse", 1, 1.2f);
            Fx.shake(level, v, 24, 1.2f, 10);
            return true;
        });
        Hooks.attack(id("bury"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            Vec3 mid = point(level.getServer(), "pit_mid");
            if (mid == null || mid.distanceTo(mob.position()) > 50) mid = mob.position();
            if (tick == 0) {
                List<Vec3> rim = new ArrayList<>();
                for (int i = 0; i < 16; i++) rim.add(mid.add(Math.cos(i * Math.PI / 8) * 17.5, 0, Math.sin(i * Math.PI / 8) * 17.5));
                Danger.spots(level, rim, 5, 50, color(a) == 0x2A231D ? 0x7A5230 : color(a));
            }
            if (tick % 10 == 0) sound(level, mid, "sfx.thud", 2, .5f + tick * .008f);
            if (tick < 50) return false;
            for (LivingEntity e : near(mob, mid, 30)) if (e.position().subtract(mid).horizontalDistance() > 12.5 && !onQuickbone(e)) {
                mob.strike(e, Content.num(a, "power", 1), a);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 5));
                Fx.popup(level, e.getEyePosition(), "UP TO THE NECK", 0x7A5230, 1.4f);
            }
            Fx.shake(level, mid, 50, 2, 20);
            sound(level, mid, "sfx.collapse", 2, .7f);
            return true;
        });
        Hooks.attack(id("wrong_way"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                PLAN.put(mob.getUUID(), new Vec3(1, 0, 0).yRot(mob.getRandom().nextFloat() * 6.28f));
                sound(level, mob.position(), "sfx.whoosh", 3, .5f);
            }
            if (!(PLAN.get(mob.getUUID()) instanceof Vec3 wind)) return true;
            for (LivingEntity e : near(mob, mob.position(), 34)) {
                if (!e.isCrouching()) Fx.push(e, wind.scale(.07));
                level.sendParticles(ParticleTypes.CLOUD, e.getX() - wind.x * 4, e.getY() + 1, e.getZ() - wind.z * 4, 0, wind.x, 0, wind.z, .9);
            }
            if (tick % 14 == 0) sound(level, mob.position().add(wind.scale(12)), "sfx.bell_small", 2, .6f);
            return tick >= 50;
        });
        Hooks.attack(id("stampede"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                List<Rush> lanes = new ArrayList<>();
                for (int i = 0; i < 5; i++) {
                    Vec3 p = point(level.getServer(), "square_l" + i + "_0"), q = point(level.getServer(), "square_l" + i + "_1");
                    if (p == null || q == null || p.distanceTo(mob.position()) > 90) return true;
                    lanes.add(mob.getRandom().nextBoolean() ? new Rush(p, q, 5.5) : new Rush(q, p, 5.5));
                }
                Collections.shuffle(lanes);
                List<Rush> three = List.copyOf(lanes.subList(0, 3));
                three.forEach(r -> warn(level, r, 38, color(a)));
                PLAN.put(mob.getUUID(), three);
            }
            if (!(PLAN.get(mob.getUUID()) instanceof List<?> lanes)) return true;
            lanes.forEach(r -> rush(mob, (Rush) r, a, tick - 38));
            return tick >= 62;
        });
        Hooks.attack(id("calling"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                int i = mob.getRandom().nextInt(12);
                Vec3 voice = point(level.getServer(), "square_r" + i), from = point(level.getServer(), "square_r" + (i + 6) % 12);
                if (voice == null || from == null || voice.distanceTo(mob.position()) > 90) return true;
                Rush r = new Rush(from, voice, 7);
                PLAN.put(mob.getUUID(), r);
                warn(level, r, 40, color(a));
                Fx.popup(level, voice.add(0, 3, 0), List.of("LINNET!", "TAM!", "OVER HERE!", "SNOWDROP!", "MAMA!").get(mob.getRandom().nextInt(5)), 0xFFF1D6, 2);
                sound(level, voice, "voice.talk_4", 3, 1);
            }
            if (!(PLAN.get(mob.getUUID()) instanceof Rush r)) return true;
            if (tick < 24 && tick % 3 == 0) Fx.ring(level, ParticleTypes.END_ROD, r.to.add(0, .3, 0), 1 + tick, 16 + tick * 2);
            rush(mob, r, a, tick - 40);
            return tick >= 64;
        });
        Hooks.attack(id("copies"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            Vec3 mid = point(level.getServer(), "square_mid");
            if (mid == null || mid.distanceTo(mob.position()) > 60) return true;
            if (tick == 0) {
                List<Entity> crowd = new ArrayList<>();
                int real = mob.getRandom().nextInt(6);
                for (int i = 0; i < 6; i++) {
                    Vec3 v = point(level.getServer(), "square_r" + i * 2);
                    if (v == null) continue;
                    v = v.lerp(mid, .35);
                    level.sendParticles(ParticleTypes.POOF, v.x, v.y + 2, v.z, 30, 1, 2, 1, .02);
                    if (i == real) {
                        mob.teleportTo(v.x, v.y, v.z);
                        continue;
                    }
                    WkMob m = MobSystem.spawn(level, id("rust_folk"), BlockPos.containing(v));
                    if (m == null) continue;
                    m.look(id("anniversary"));
                    LIVE.add(m.getUUID());
                    m.addTag(CAST);
                    m.setNoAi(true);
                    m.setInvulnerable(true);
                    m.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, mid.add(0, 2, 0));
                    crowd.add(m);
                }
                Sched.in(130, () -> crowd.forEach(e -> {
                    LIVE.remove(e.getUUID());
                    e.discard();
                }));
                level.getPlayers(p -> p.distanceToSqr(mid) < 1600).forEach(p -> tell(p, "Only one of them has a shadow."));
                sound(level, mid, "sfx.blink", 2, .6f);
                Sched.repeat(26, 5, i -> {
                    if (mob.isAlive()) Fx.ring(level, ParticleTypes.SQUID_INK, mob.position().add(0, .1, 0), 1.8, 22);
                });
            }
            return tick >= 20;
        });
    }

    // --- armour and accessories -----------------------------------------------------------------------------------------
    /** What bosses and minibosses learn for the second time. */
    private static void encores() {
        Hooks.attack(id("planting"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                if (target == null) return true;
                List<Vec3> spots = new ArrayList<>(List.of(target.position()));
                for (int i = 0; i < 11; i++) spots.add(target.position().add(new Vec3(3.5 + mob.getRandom().nextInt(9), 0, 0).yRot(i * .57f)));
                PLAN.put(mob.getUUID(), spots);
                Danger.spots(level, spots, 2, 34, color(a));
            }
            if (!(PLAN.get(mob.getUUID()) instanceof List<?> spots)) return true;
            if (tick < 34) return false;
            Set<LivingEntity> hit = new HashSet<>();
            for (Object o : spots) {
                Vec3 v = (Vec3) o;
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, block("quickbone")), v.x, v.y + 1.5, v.z, 40, .5, 1.4, .5, .05);
                near(mob, v, 2).stream().filter(hit::add).forEach(e -> {
                    mob.strike(e, Content.num(a, "power", 1), a);
                    Fx.push(e, new Vec3(0, .9, 0));
                });
            }
            sound(level, mob.position(), "sfx.hit_bone", 2, .6f);
            return true;
        });
        Hooks.attack(id("fingers"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            Vec3 from = mob.position();
            if (tick == 0) {
                if (target == null) return true;
                float yaw = yaw(from, target.position());
                PLAN.put(mob.getUUID(), yaw);
                for (int i = -2; i < 3; i++) Danger.line(level, from, yaw + i * 24, 17 - Math.abs(i) * 2, 2.6, 30, color(a));
            }
            if (!(PLAN.get(mob.getUUID()) instanceof Float yaw)) return true;
            if (tick < 30) return false;
            Set<LivingEntity> hit = new HashSet<>();
            for (int i = -2; i < 3; i++) {
                Vec3 d = Vec3.directionFromRotation(0, yaw + i * 24);
                for (int k = 2; k < 17 - Math.abs(i) * 2; k += 2) {
                    Vec3 v = from.add(d.scale(k));
                    level.sendParticles(dust(level, v), v.x, v.y + .3, v.z, 10, .8, .4, .8, .05);
                    near(mob, v, 1.5).stream().filter(hit::add).forEach(e -> mob.strike(e, Content.num(a, "power", 1), a));
                }
            }
            Fx.shake(level, from, 24, 1.4f, 10);
            sound(level, from, "sfx.slam", 2, .8f);
            return true;
        });
        Hooks.attack(id("forget"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) Danger.ring(level, mob.position(), 9, 30, color(a));
            if (tick < 30) return false;
            for (LivingEntity e : near(mob, mob.position(), 9)) {
                e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 90, 0));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 90, 0));
                Fx.popup(level, e.getEyePosition(), "WHO?", color(a), 1.6f);
                Vec3 d = Vec3.directionFromRotation(0, e.getYRot()).scale(-3);
                BlockPos b = BlockPos.containing(e.position().add(d));
                if (e == target && level.getBlockState(b).getCollisionShape(level, b).isEmpty() && !level.getBlockState(b.below()).getCollisionShape(level, b.below()).isEmpty()) mob.teleportTo(b.getX() + .5, b.getY(), b.getZ() + .5);
            }
            sound(level, mob.position(), "sfx.blink", 2, .5f);
            return true;
        });
        Hooks.attack(id("graves"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                List<Vec3> spots = new ArrayList<>();
                for (LivingEntity e : near(mob, mob.position(), 34)) {
                    spots.add(e.position());
                    for (int i = 0; i < 4; i++) spots.add(e.position().add(new Vec3(5.2, 0, 0).yRot(i * Mth.HALF_PI + mob.getRandom().nextFloat() * .5f)));
                }
                if (spots.isEmpty()) return true;
                PLAN.put(mob.getUUID(), spots);
                Danger.spots(level, spots, 2.3, 34, color(a));
            }
            if (!(PLAN.get(mob.getUUID()) instanceof List<?> spots)) return true;
            if (tick < 34) return false;
            Set<LivingEntity> hit = new HashSet<>();
            for (Object o : spots) near(mob, (Vec3) o, 2.3).stream().filter(e -> !onQuickbone(e) && hit.add(e)).forEach(e -> {
                mob.strike(e, Content.num(a, "power", 1), a);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 6));
                Fx.popup(level, e.getEyePosition(), "HERE LIES", color(a), 1.4f);
            });
            sound(level, mob.position(), "sfx.collapse", 2, .9f);
            return true;
        });
        Hooks.attack(id("hearse"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                if (target == null) return true;
                Vec3 d = target.position().subtract(mob.position()).multiply(1, 0, 1).normalize().scale(20);
                List<Rush> both = List.of(new Rush(target.position().subtract(d), target.position().add(d), 5), new Rush(target.position().subtract(d.yRot(Mth.HALF_PI)), target.position().add(d.yRot(Mth.HALF_PI)), 5));
                warn(level, both.get(0), 36, color(a));
                warn(level, both.get(1), 56, color(a));
                PLAN.put(mob.getUUID(), both);
            }
            if (!(PLAN.get(mob.getUUID()) instanceof List<?> both)) return true;
            rush(mob, (Rush) both.get(0), a, tick - 36);
            rush(mob, (Rush) both.get(1), a, tick - 56);
            return tick >= 82;
        });
        Hooks.attack(id("footsteps"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                if (target == null) return true;
                Vec3 d = target.position().subtract(mob.position()).multiply(1, 0, 1).normalize(), s = d.yRot(Mth.HALF_PI);
                List<Vec3> feet = new ArrayList<>();
                for (int i = 0; i < 7; i++) feet.add(mob.position().add(d.scale(6 + i * 5)).add(s.scale(i % 2 == 0 ? 3 : -3)));
                PLAN.put(mob.getUUID(), feet);
            }
            if (!(PLAN.get(mob.getUUID()) instanceof List<?> feet)) return true;
            if (tick % 9 == 0 && tick / 9 < feet.size()) Danger.ring(level, (Vec3) feet.get(tick / 9), 4.2, 28, color(a));
            int k = (tick - 28) / 9;
            if (tick >= 28 && (tick - 28) % 9 == 0 && k < feet.size()) {
                Vec3 v = (Vec3) feet.get(k);
                near(mob, v, 4.2).forEach(e -> mob.strike(e, Content.num(a, "power", 1), a));
                Fx.popup(level, v.add(0, 2, 0), k % 2 == 0 ? "LEFT" : "RIGHT", 0x8D9299, 1.4f);
                Fx.shake(level, v, 26, 1.2f, 8);
                sound(level, v, "sfx.step_beast", 2, .6f);
            }
            return k >= feet.size();
        });
        Hooks.attack(id("carillon"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            Vec3 mid = tick == 0 ? mob.position() : PLAN.get(mob.getUUID()) instanceof Vec3 v ? v : mob.position();
            if (tick == 0) {
                PLAN.put(mob.getUUID(), mid);
                Danger.ring(level, mid, 4, 30, color(a));
                level.getPlayers(p -> p.distanceToSqr(mid) < 1600).forEach(p -> tell(p, "Three notes. Jump over each."));
            }
            for (int i = 0; i < 3; i++) {
                int at = tick - 30 - i * 22;
                if (at == 0) {
                    Danger.wave(level, mid, 28, .6, color(a));
                    sound(level, mid, "sfx.bell", 3, 1 - i * .2f);
                    Fx.popup(level, mid.add(0, 7, 0), i == 1 ? "DONG" : "DING", color(a), 2);
                }
                if (at > 4 && at * .6 < 28) for (LivingEntity e : near(mob, mid, 30))
                    if (e.onGround() && e.invulnerableTime == 0 && Math.abs(e.position().subtract(mid).horizontalDistance() - at * .6) < .8) mob.strike(e, Content.num(a, "power", 1) * .8, a);
            }
            return tick >= 122;
        });
        Hooks.attack(id("sixth_lane"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            if (tick == 0) {
                List<Rush> lanes = new ArrayList<>();
                for (int i = 0; i < 5; i++) {
                    Vec3 p = point(level.getServer(), "square_l" + i + "_0"), q = point(level.getServer(), "square_l" + i + "_1");
                    if (p == null || q == null || p.distanceTo(mob.position()) > 90) return true;
                    lanes.add(i % 2 == 0 ? new Rush(p, q, 7) : new Rush(q, p, 7));
                }
                if (mob.getRandom().nextBoolean()) Collections.reverse(lanes);
                PLAN.put(mob.getUUID(), lanes);
                level.getPlayers(p -> p.distanceToSqr(mob.position()) < 1600).forEach(p -> tell(p, "All of them, one after the other. Step to where they have been."));
            }
            if (!(PLAN.get(mob.getUUID()) instanceof List<?> lanes)) return true;
            for (int i = 0; i < 5; i++) {
                if (tick == i * 16) warn(level, (Rush) lanes.get(i), 38, color(a));
                rush(mob, (Rush) lanes.get(i), a, tick - 38 - i * 16);
            }
            return tick >= 128;
        });
        Hooks.attack(id("tilt"), (mob, target, a, tick) -> {
            ServerLevel level = (ServerLevel) mob.level();
            Vec3 mid = point(level.getServer(), "square_mid");
            if (mid == null || mid.distanceTo(mob.position()) > 60) return true;
            if (tick == 0) {
                Vec3 down = new Vec3(1, 0, 0).yRot(mob.getRandom().nextInt(4) * Mth.HALF_PI);
                PLAN.put(mob.getUUID(), down);
                Danger.line(level, mid.add(down.scale(17)).add(down.yRot(Mth.HALF_PI).scale(-20)), yaw(Vec3.ZERO, down.yRot(Mth.HALF_PI)), 40, 11, 62, color(a));
                sound(level, mid, "sfx.creak", 3, .4f);
            }
            if (!(PLAN.get(mob.getUUID()) instanceof Vec3 down)) return true;
            for (LivingEntity e : near(mob, mid, 32)) if (tick > 10) Fx.push(e, down.scale(e.isCrouching() ? .03 : .075));
            if (tick % 10 == 0) Fx.shake(level, mid, 34, .5f, 10);
            if (tick < 62) return false;
            for (LivingEntity e : near(mob, mid, 32)) if (e.position().subtract(mid).dot(down) > 11.5) mob.strike(e, 1.3, a);
            sound(level, mid.add(down.scale(17)), "sfx.crash", 2, .7f);
            return true;
        });
    }

    // --- arenas that grow -------------------------------------------------------------------------------------------------
    private static final Map<UUID, Integer> PHASE = new HashMap<>();

    /** Twice a second: a boss that has entered a new phase changes the place it fights in. All of it goes again by itself. */
    private static void arenas(MinecraftServer server) {
        ServerLevel level = Worldkeepers.level(server, NS);
        if (level == null || level.players().isEmpty()) return;
        for (String who : List.of("sexton", "bellwether", "anniversary")) {
            WkMob m = MobSystem.find(level, id(who));
            if (m == null || m.phase() <= PHASE.getOrDefault(m.getUUID(), 0)) continue;
            PHASE.put(m.getUUID(), m.phase());
            Vec3 mid = who.equals("bellwether") ? m.position() : point(server, who.equals("sexton") ? "pit_mid" : "square_mid");
            if (m.phase() < 2 || mid == null || mid.distanceTo(m.position()) > 60) continue;
            grown(level, who, mid, m.phase() > 2);
        }
    }

    static void grown(ServerLevel level, String who, Vec3 mid, boolean last) {
        switch (who) {
            case "sexton" -> {
                if (last) for (int i = 0; i < 6; i++) raise(level, mid.add(new Vec3(8, 0, 0).yRot(i * 1.047f)), 1, 1, "quickbone", i * 4);
                else for (int i = 0; i < 12; i++) raise(level, mid.add(new Vec3(19, 0, 0).yRot(i * .5236f)), 0, 9, "weathered_bone", i * 3);
            }
            case "bellwether" -> {
                for (int i = 0; i < 7; i++) raise(level, mid.add(new Vec3(last ? 9 : 15, 0, 0).yRot(i * .8976f + .3f)), last ? 1 : 0, last ? 2 : 7, last ? "quickbone" : "weathered_bone", i * 5);
            }
            default -> {
                for (int i = 0; i < 8; i++) raise(level, mid.add(new Vec3(last ? 7 : 14, 0, 0).yRot(i * .7854f + .39f)), 0, last ? 3 : 5, last ? "quickbone" : "long_bone", i * 4);
            }
        }
        Fx.shake(level, mid, 50, 1.6f, 30);
        sound(level, mid, "sfx.collapse", 3, .6f);
    }

    /** A column of bone, r wide round its middle, out of the floor. Whoever stands there is lifted. */
    private static void raise(ServerLevel level, Vec3 at, int r, int height, String what, int wait) {
        for (int y = 0; y < height; y++) {
            int up = y;
            Sched.in(wait + y * 2 + 1, () -> {
                BlockPos base = BlockPos.containing(at);
                for (int k = 0; k < 4 && !level.getBlockState(base.below()).isSolid(); k++) base = base.below();
                if (up == 0) level.sendParticles(dust(level, at), at.x, at.y + .3, at.z, 30, .6, .3, .6, .1);
                for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                    BlockPos b = base.offset(x, up, z);
                    if (!level.getBlockState(b).canBeReplaced()) continue;
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(b))) e.teleportTo(e.getX(), b.getY() + 1.01, e.getZ());
                    Garden.of(level.getServer()).temp(level, b, block(what), 2400);
                }
            });
        }
    }

    private static void effects() {
        Hooks.effect(id("rooted"), new Hooks.Effect() {
            final Map<UUID, Integer> still = new HashMap<>();

            @Override
            public void tick(ServerPlayer p) {
                boolean moving = p.getX() != p.xOld || p.getZ() != p.zOld || !p.onGround();
                int n = moving ? 0 : still.getOrDefault(p.getUUID(), 0) + 1;
                still.put(p.getUUID(), n);
                if (n == 40) {
                    Fx.popup(p.serverLevel(), p.position().add(0, .6, 0), "rooted", 0x6E7F3A, .9f);
                    sound(p.serverLevel(), p.position(), "sfx.hit_wood", .6f, .7f);
                }
                if (n >= 40 && n % 20 == 0) {
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 0, true, false));
                    Fx.ring(p.serverLevel(), ParticleTypes.HAPPY_VILLAGER, p.position().add(0, .1, 0), .8, 8);
                }
                if (n >= 40 && p.hurtTime > 0) Fx.launch(p, Vec3.ZERO);
            }

            @Override
            public float hit(ServerPlayer p, LivingEntity target, float damage) {
                if (still.getOrDefault(p.getUUID(), 0) < 40) return damage;
                still.put(p.getUUID(), 0);
                return damage * 1.35f;
            }
        });
        Hooks.effect(id("robin"), new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                if (p.tickCount % 60 != 0) return;
                BlockPos at = BlockPos.findClosestMatch(p.blockPosition(), 9, 6, c -> {
                    BlockState s = p.level().getBlockState(c);
                    return s.is(Blocks.CHEST) || s.is(Blocks.SUSPICIOUS_SAND) || BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().endsWith("_ore") || BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().contains("chest");
                }).orElse(null);
                if (at == null) return;
                float near = 1 - (float) Math.sqrt(at.distSqr(p.blockPosition())) / 12;
                p.playNotifySound(Sounds.get("voice.bird.idle"), net.minecraft.sounds.SoundSource.PLAYERS, .3f + near * .5f, 1 + near * .6f);
                p.serverLevel().sendParticles(p, ParticleTypes.NOTE, true, at.getX() + .5, at.getY() + 1.1, at.getZ() + .5, 1, 0, 0, 0, 0);
            }
        });
        Hooks.effect(id("knucklebones"), new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                if (p.tickCount % 40 != 0) return;
                CompoundTag t = Keeper.of(p).tag();
                int day = (int) (p.server.overworld().getDayTime() / 24000) + 1;
                if (t.getInt("knuckle_day") != day) {
                    t.putInt("knuckle_day", day);
                    t.putInt("knuckle", p.getRandom().nextInt(6));
                    tell(p, "The knucklebones roll: " + List.of("a boar. Strong.", "a heron. Quick.", "a grub. Tough.", "a robin. Lucky.", "a frog. Bouncy.", "a bone. Never mind.").get(t.getInt("knuckle")));
                    p.playNotifySound(Sounds.get("sfx.hit_bone"), net.minecraft.sounds.SoundSource.PLAYERS, .8f, 1.3f);
                }
                var e = switch (t.getInt("knuckle")) {
                    case 0 -> MobEffects.DAMAGE_BOOST;
                    case 1 -> MobEffects.MOVEMENT_SPEED;
                    case 2 -> MobEffects.DAMAGE_RESISTANCE;
                    case 3 -> MobEffects.LUCK;
                    case 4 -> MobEffects.JUMP;
                    default -> null;
                };
                if (e != null) p.addEffect(new MobEffectInstance(e, 100, 0, true, false));
            }
        });
        Hooks.effect(id("half_wishbone"), new Hooks.Effect() {
            final Map<UUID, Integer> last = new HashMap<>();

            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                int now = p.server.getTickCount();
                if (p.getHealth() - damage > p.getMaxHealth() * .35f || now - last.getOrDefault(p.getUUID(), -9999) < 1200) return damage;
                last.put(p.getUUID(), now);
                p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
                Fx.popup(p.serverLevel(), p.getEyePosition().add(0, .6, 0), "SNAP", BONE, 1.3f);
                for (ServerPlayer o : p.serverLevel().players()) if (o != p) {
                    o.displayClientMessage(Component.literal("The wishbone pulls: " + p.getScoreboardName() + ", " + (int) o.distanceTo(p) + " blocks away."), false);
                    p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
                }
                return damage * .5f;
            }
        });
    }

    // --- start ----------------------------------------------------------------------------------------------------------
    /** On the open palm: Marl on one side, the bed of Mulch on the other, and the Long Back between them. */
    static void face(ServerPlayer p) {
        WorldSystem.Site a = WorldSystem.site(p.server, id("marl")), b = WorldSystem.site(p.server, id("mulch")), hub = WorldSystem.site(p.server, id("nursery"));
        if (a == null || b == null || hub == null || p.hasDisconnected() || !hub.center().closerThan(p.blockPosition(), 45)) return;
        Vec3 at = p.position(), one = Vec3.atCenterOf(a.center()).subtract(at).normalize(), two = Vec3.atCenterOf(b.center()).subtract(at).normalize();
        p.teleportTo(p.serverLevel(), at.x, at.y, at.z, yaw(Vec3.ZERO, one.add(two)), -8);
    }

    static void init() {
        Hooks.use(id("bed"), BoneOrchard::bed);
        waits("heel", "go_in", "pippin", 1, "");
        waits("market_day", "feet", "winnow", 1, "");
        waits("market_day", "ears", "winnow", 2, "");
        String plaster = "make grave plaster out of marl and bone meal. Frost will want four.";
        waits("still_walking", "feet", "bellwether", 1, plaster);
        waits("still_walking", "ears", "bellwether", 2, plaster);
        waits("still_walking", "eyes", "bellwether", 3, "");
        waits("anniversary", "evening", "marl", 3, "make Giantiron armour at the Workshop's forge.");
        Hooks.STEPS.put(id("own_bone") + " grow", p -> {
            Garden garden = Garden.of(p.server);
            String key = Keeper.of(p).tag().getString("bone_own");
            Bed b = garden.beds.get(key);
            if (b == null || b.stage < 0) return "";
            String at = " Your bed: " + key.substring(key.indexOf('|') + 1) + ".";
            if (b.stage > 0) return "(It has grown." + at + ")";
            int minutes = (int) Math.ceil((need(b, SMALL) - b.grown) / SEASON_SPEED[season(garden)] / 60);
            return "(" + (minutes > 1 ? "About " + minutes + " minutes." : "Less than a minute.") + at + ")";
        });
        waits("mulch", "knee", "mulch", 2, "go and see something else. He grows without you.");
        waits("mulch", "ribs", "mulch", 3, "go and see something else. He grows without you.");
        waits("mulch", "crown", "mulch", 4, "go and see something else. He grows without you.");
        Hooks.use(id("label"), (p, level, pos, stack) -> {
            BlockPos bed = pos == null ? null : BlockPos.findClosestMatch(pos, 6, 3, c -> level.getBlockState(c).is(block("bone_bed").getBlock())).orElse(null);
            tell(p, bed == null ? "Nothing planted here." : status(Garden.of(p.server), bedKey(level, bed)));
            return true;
        });
        Hooks.use(id("rib"), BoneOrchard::rib);
        Hooks.use(id("shin"), BoneOrchard::shin);
        Hooks.use(id("hand"), BoneOrchard::hand);
        Hooks.use(id("ring_lead"), BoneOrchard::ring);
        Hooks.use(id("lead_bell"), BoneOrchard::ring);
        Hooks.use(id("can"), (p, level, pos, stack) -> {
            if (pos != null && level.getBlockState(pos).is(block("bone_bed").getBlock())) return bed(p, level, pos, stack);
            tell(p, "Pour it over a bone bed.");
            return true;
        });
        Hooks.use(id("way_out"), (p, level, pos, stack) -> {
            for (Show s : SHOWS.values()) if (s.hold.containsKey(p.getUUID())) {
                s.leave(p);
                return true;
            }
            String key = inMemory(p);
            if (key != null) home(p, key);
            return true;
        });
        Hooks.use(id("whistle"), (p, level, pos, stack) -> {
            if (!Worldkeepers.ns(level).equals(NS) || inMemory(p) != null) tell(p, "He would have to dig for a very long time.");
            else {
                Fx.popup(level, p.getEyePosition(), "GULP", 0xCFA08A, 1.6f);
                sound(level, p.position(), "sfx.rumble", 1, .8f);
                WorldSystem.warp(p, id("nursery"));
            }
            return true;
        });
        Hooks.use(id("frame"), (p, level, pos, stack) -> {
            BlockPos wall = BlockPos.containing(p.getEyePosition()).relative(p.getDirection());
            if (level.getBlockState(wall).getCollisionShape(level, wall).isEmpty() && level.getBlockState(wall.below()).getCollisionShape(level, wall.below()).isEmpty()) tell(p, "Stand against something rough.");
            else {
                Fx.launch(p, new Vec3(0, .62, 0));
                sound(level, p.position(), "sfx.hit_wood", .6f, 1.2f);
            }
            return true;
        });
        Hooks.use(id("ribwork"), (p, level, pos, stack) -> {
            if (pos == null) return false;
            BlockState s = level.getBlockState(pos);
            BlockPos top = pos;
            while (level.getBlockState(top.above()).is(s.getBlock())) top = top.above();
            BlockPos start = top;
            Sched.repeat(12, 20, i -> {
                BlockPos c = start.above(i + 1);
                if (level.isLoaded(c) && level.getBlockState(c.below()).is(s.getBlock()) && level.getBlockState(c).isAir() && s.canSurvive(level, c) && level.mayInteract(p, c)) {
                    level.setBlockAndUpdate(c, s);
                    sound(level, Vec3.atCenterOf(c), "sfx.hit_wood", .5f, 1 + i * .06f);
                }
            });
            tell(p, "It has seen the sky. It goes until something stops it.");
            return true;
        });
        attacks();
        encores();
        BoneOrchardRelics.init();
        BoneOrchardExtra.init();
        effects();
        Hooks.rule(NS, new Hooks.Rule() {
            @Override
            public void tick(ServerPlayer p) {
                BoneOrchard.tick(p);
            }

            @Override
            public void second(ServerPlayer p) {
                BoneOrchardExtra.second(p);
            }

            @Override
            public void enter(ServerPlayer p) {
                if (Facts.questState.apply(p, id("heel")).equals("new")) Hooks.run(p, List.of("start:" + id("heel")));
                Sched.in(5, () -> face(p));
            }

            @Override
            public void leave(ServerPlayer p) {
                Fx.tint(p, 0);
                SIT.remove(p.getUUID());
                SHOWS.values().forEach(s -> s.hold.remove(p.getUUID()));
            }
        });
        // The evening is over once: then everybody in the square stands beside his neck.
        Hooks.onSignal((p, signal, n) -> {
            if (!signal.equals("boss:" + id("anniversary"))) return;
            boolean first = Facts.get(p.server, id("evening")).equals("unknown");
            Facts.set(p.server, id("evening"), "over");
            if (!first) return;
            Sched.in(110, () -> {
                List<ServerPlayer> all = p.server.getPlayerList().getPlayers().stream().filter(o -> Worldkeepers.ns(o.level()).equals(NS) && o.isAlive() && "marl".equals(inMemory(o))).toList();
                all.forEach(o -> tell(o, "Behind you a door stands open. You could go. Everybody else always went."));
                Sched.in(70, () -> begin(p.server, "marl", 3, all.stream().filter(o -> !o.hasDisconnected()).toList(), List.of()));
            });
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 20 == 0 && server.getPlayerCount() > 0) grow(server);
            if (server.getTickCount() % 5 == 0) Garden.of(server).restore(server, false);
            if (server.getTickCount() % 10 == 0) arenas(server);
            if (SHOWS.isEmpty()) return;
            List.copyOf(SHOWS.values()).forEach(Show::tick);
            SHOWS.values().removeIf(s -> s.over);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> Garden.of(server).restore(server, true));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            SHOWS.values().forEach(Show::close);
            Garden.of(server).restore(server, true);
            SHOWS.clear();
            LIVE.clear();
            PLAN.clear();
            HELD.clear();
            SIT.clear();
            PHASE.clear();
        });
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e.getTags().contains(CAST) && !LIVE.contains(e.getUUID())) Sched.in(1, e::discard);
        });
        // What dies beside a Puffcap gets up again, once.
        ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
            PLAN.remove(e.getUUID());
            HELD.remove(e.getUUID());
            if (!(e instanceof WkMob m) || !m.kind().equals("mob") || !(m.level() instanceof ServerLevel level) || m.getTags().contains("capped") || !m.contentId().startsWith(NS) || m.contentId().endsWith("puffcap") || m.contentId().endsWith("mite")) return;
            if (level.getEntitiesOfClass(WkMob.class, m.getBoundingBox().inflate(9), o -> o.isAlive() && o.contentId().equals(id("puffcap"))).isEmpty()) return;
            BlockPos at = m.blockPosition();
            Fx.ring(level, ParticleTypes.SPORE_BLOSSOM_AIR, m.position(), 1.5, 20);
            Sched.in(45, () -> {
                WkMob again = MobSystem.spawn(level, m.contentId(), at);
                if (again == null) return;
                again.addTag("capped");
                again.setHealth(again.getMaxHealth() / 2);
                Fx.popup(level, again.getEyePosition().add(0, .5, 0), "UP YOU GET", 0xE8894A, 1.3f);
            });
        });
    }
}
