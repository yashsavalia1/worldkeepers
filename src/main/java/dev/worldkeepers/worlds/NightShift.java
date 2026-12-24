package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.math.Transformation;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Vis;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.MobDef;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.util.Brightness;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.SoftReference;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;

/** An endless run through halls that never happened. Nothing in here touches the story: whoever leaves, falls, logs out or crashes stands where they clocked in, with everything they had. */
public final class NightShift {
    static final String NS = "night_shift:";
    private static final int GOLD = 0xFFD98A, MOST = 22, REACH = 64;
    static final List<Run> RUNS = new ArrayList<>();
    /** Everything a run has put into the level. What carries our tag and is not in here comes from a crash. */
    private static final Set<UUID> LIVE = new HashSet<>();
    private static final Deque<Runnable> JOBS = new ArrayDeque<>();
    private static final Map<String, SoftReference<Sheet>> SHEETS = new HashMap<>();

    private NightShift() {}

    // --- halls --------------------------------------------------------------------------------------------------------

    /** Each is a future nobody prevented. trick: what the hall does during a fight, see {@link Room#trick}. label: the card beside the way in. */
    record Hall(String build, String name, String ns, String trick, String label) {}

    static final List<Hall> HALLS = List.of(
            new Hall("room_stokehole", "The Stokehole", "buried_sun", "vents", "The furnaces went out on a washing day. Nobody had thought it was their turn."), new Hall("room_carousel", "The Carousel", "firstmark", "spin", "Firstmark, the autumn nobody could sleep. The fair could not close."), new Hall("room_platform", "Platform Nought", "last_migration", "train", "The last train arrived. There was nowhere left to have come from."),
            new Hall("room_banquet", "The Giant's Table", "sleeping_kingdom", "cutlery", "The table was laid for when they woke up. The cake went first."), new Hall("room_dormitory", "The Big Beds", "sleeping_kingdom", "nightmare", "Everybody finally lay down. Nobody remembered how to get up."), new Hall("room_ribcage", "Inside Something", "bone_orchard", "ribs", "It was forgotten while it was still alive."),
            new Hall("room_crater", "The Crater", "borrowed_moon", "gravity", "The ground let go of the houses, one at a time, politely."), new Hall("room_drill_yard", "The Drill Yard", "seventh_expedition", "cannons", "They practised setting out until there was nowhere left to go."), new Hall("room_cloister", "The Cloister", "false_heaven", "bell", "Nothing here ever grew old. Neither did the one child."),
            new Hall("room_antechamber", "The Waiting Room", "empty_throne", "next", "The queue for the throne. The last number was called a hundred years ago."), new Hall("room_library", "The Library", "museum", "books", "Every disaster, in order, with the day. The reading room was always empty."), new Hall("room_clockwork", "Inside the Clock", "museum", "hands", "This clock was right. It was stopped because of the noise."),
            new Hall("room_greenhouse", "The Greenhouse", "workshop", "spores", "Every seed drawn down to the last hair. None of them knew how to begin."), new Hall("room_theatre", "The Small Theatre", "sleeping_kingdom", "spotlight", "A play about waking up. It closed before the last act."), new Hall("room_rink", "The Rink", "firstmark", "snowball", "Firstmark, the third winter without a sun. People learned to skate."),
            new Hall("room_rooftops", "The Rooftops", "firstmark", "lightning", "Firstmark, when things had no weight any more. The streets were the first to leave."), new Hall("room_aquarium", "The Aquarium", "borrowed_moon", "tide", "When the moon went, the sea stood up. It got as far as this."), new Hall("room_chess", "The Long Game", "seventh_expedition", "squares", "Two generals agreed to settle it here. Neither has dared to move."),
            new Hall("room_kitchen", "The Hob", "buried_sun", "hob", "The last warm place was a stove. Every family was given a ring."), new Hall("room_lost_property", "The Sorting Hall", "last_migration", "belts", "Everything arrived. Nobody did."), new Hall("room_observatory", "The Observatory", "borrowed_moon", "stars", "They watched it come down for thirty years and argued about its name."),
            new Hall("room_blueprint", "The Drawing Board", "workshop", "crumble", "A city finished in every detail. On paper."), new Hall("room_bellows", "The Bellows", "buried_sun", "wind", "They tried to blow the sun back to life. It only wanted more people."), new Hall("room_toybox", "The Toy Box", "workshop", "jack", "Half of every toy. The children were told to imagine the rest."),
            new Hall("room_gallery", "The Long Gallery", "museum", "beams", "This museum, the day after."));
    private static final Hall TEA = new Hall("room_tea", "The Night Kitchen", "", "", "Staff only. Somebody always leaves a light on."), SHOP = new Hall("room_shop", "Lost and Found", "", "", "Off the museum's shelves. Nobody has asked for it back."), VAULT = new Hall("room_vault", "The Strongroom", "", "", "What people meant to spend one day."), COIN = new Hall("room_coin", "The Machine", "", "", "It was going to pay for everything."),
            PORTRAITS = new Hall("room_portraits", "The Corridor", "", "", "They were all going to do something about it."), PUZZLE = new Hall("room_puzzle", "The Puzzle Room", "", "", "How to prevent it, step by step. Nobody came to the lesson."), BLANK = new Hall("arena_blank", "The Round Hall", "", "", "");
    private static final List<Hall> ARENAS = List.of(new Hall("arena_round", "The Ring", "", "", ""), new Hall("arena_dial", "The Dial", "", "", ""), new Hall("arena_garden", "The Old Garden", "", "", ""));

    enum Kind {
        FIGHT("A Fight", 0xFF7A5A, "iron_sword"), ELITE("A Bad One", 0xC070FF, "netherite_sword"), PUZZLE("A Puzzle", 0x7AD0FF, "amethyst_shard"), TREASURE("Something Shiny", 0xFFD040, "gold_ingot"), SHOP("Lost and Found", 0x9AE07A, "emerald"),
        REST("Tea", 0xFFB48A, "honey_bottle"), GAMBLE("The Machine", 0xFF60A0, "ender_pearl"), EVENT("Somebody Knocks", 0xE8E0D0, "paper"), BOSS("Something Large", 0xFF3030, "wither_skeleton_skull"), BLANK("", 0xFFFFFF, "paper");

        final String title, icon;
        final int color;

        Kind(String title, int color, String icon) {
            this.title = title;
            this.color = color;
            this.icon = icon;
        }

        boolean fight() {
            return this == FIGHT || this == ELITE || this == BOSS || this == BLANK;
        }
    }

    /** What a door says is behind it. */
    record Offer(Kind kind, Hall hall, String theme, String boss) {}

    /** What the night does to everybody. Changes with the day of the save. */
    enum Tonight {
        SMALL("Everything is small", "You as well."), HEAVY("Everything is enormous", "Mind the lamps."), LIGHT("Somebody has turned the weight down", "Jump. Go on."), BRISK("Everybody is in a hurry", "They are quick. So are you."),
        GOLDEN("Pay day", "Twice the tips. Prices have heard about it."), GLASS("Everything is made of glass", "All damage is doubled. All of it."), CROWDED("A coach party", "More of them. Each a bit less."), GENEROUS("The stationery cupboard is open", "One more note to choose from."),
        LUCKY("Friday", "Notes come underlined more often."), QUIET("Quiet, please", "Nobody knocks. Only fights, and better pay.");

        final String title, text;

        Tonight(String title, String text) {
            this.title = title;
            this.text = text;
        }

        static Tonight of(MinecraftServer server) {
            long day = server.overworld().getDayTime() / 24000;
            return values()[(int) Math.floorMod(day * 7 + 3, (long) values().length)];
        }
    }

    // --- building -----------------------------------------------------------------------------------------------------

    /** A hall as the generator drew it. */
    private static final class Sheet {
        final int x, y, z;
        final BlockState[] palette;
        final byte[] cells;
        final Map<String, List<Vec3>> marks = new HashMap<>();

        Sheet(String id) {
            try (InputStream raw = Content.build(id)) {
                if (raw == null) throw new IOException("no file");
                DataInputStream in = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(raw.readAllBytes())));
                JsonObject head = JsonParser.parseString(new String(in.readNBytes(in.readInt()), StandardCharsets.UTF_8)).getAsJsonObject();
                var size = Content.list(head, "size");
                x = size.get(0).getAsInt();
                y = size.get(1).getAsInt();
                z = size.get(2).getAsInt();
                palette = Content.strings(head, "palette").stream().map(NightShift::state).toArray(BlockState[]::new);
                cells = in.readAllBytes();
                for (JsonObject m : Content.objects(head, "marks")) {
                    var p = Content.list(m, "p");
                    String k = m.get("k").getAsString();
                    marks.computeIfAbsent(k.substring(k.lastIndexOf(':') + 1), n -> new ArrayList<>()).add(new Vec3(p.get(0).getAsInt() + .5, p.get(1).getAsInt(), p.get(2).getAsInt() + .5));
                }
            } catch (IOException e) {
                throw new IllegalStateException("Hall " + id, e);
            }
        }

        static Sheet of(String id) {
            SoftReference<Sheet> ref = SHEETS.get(id);
            Sheet s = ref == null ? null : ref.get();
            if (s == null) SHEETS.put(id, new SoftReference<>(s = new Sheet(id)));
            return s;
        }

        void layer(ServerLevel level, BlockPos at, int h) {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int k = 0, i = h * x * z * 2; k < z; k++) for (int j = 0; j < x; j++, i += 2) {
                int v = cells[i] & 255 | (cells[i + 1] & 255) << 8;
                if (v > 0 && !palette[v - 1].isAir()) level.setBlock(p.set(at.getX() + j, at.getY() + h, at.getZ() + k), palette[v - 1], 2 | 16 | 32);
            }
        }
    }

    private static BlockState state(String text) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            Worldkeepers.LOG.error("Night Shift: unknown block {}", text);
            return Blocks.STONE.defaultBlockState();
        }
    }

    static BlockState block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)).defaultBlockState();
    }

    static ItemStack item(String id, int n) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), n);
    }

    /** Empties the 64 x 64 area of a hall, one chunk per job. */
    private static void wipe(ServerLevel level, BlockPos at) {
        for (int i = 0; i < 4; i++) for (int k = 0; k < 4; k++) {
            int cx = (at.getX() >> 4) + i, cz = (at.getZ() >> 4) + k;
            JOBS.add(() -> {
                LevelChunk c = level.getChunk(cx, cz);
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                for (int s = level.getSectionIndex(at.getY() - 16); s <= level.getSectionIndex(at.getY() + 47); s++) {
                    LevelChunkSection sec = c.getSection(s);
                    if (sec.hasOnlyAir()) continue;
                    int y0 = SectionPos.sectionToBlockCoord(level.getSectionYFromSectionIndex(s));
                    for (int n = 0; n < 4096; n++) if (!sec.getBlockState(n & 15, n >> 8, n >> 4 & 15).isAir()) level.setBlock(p.set((cx << 4) + (n & 15), y0 + (n >> 8), (cz << 4) + (n >> 4 & 15)), Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
                }
                for (Entity e : level.getEntities((Entity) null, new AABB(cx << 4, at.getY() - 40, cz << 4, (cx << 4) + 16, at.getY() + 60, (cz << 4) + 16), e -> !(e instanceof Player))) e.discard();
            });
        }
    }

    // --- things that float --------------------------------------------------------------------------------------------

    static <T extends Entity> T own(T e) {
        e.addTag("night_shift");
        LIVE.add(e.getUUID());
        return e;
    }

    static Display.TextDisplay text(ServerLevel level, Vec3 at, Component text, float size, int width) {
        Display.TextDisplay d = own(new Display.TextDisplay(EntityType.TEXT_DISPLAY, level));
        d.setPos(at);
        d.setText(text);
        d.setLineWidth(width);
        d.setBillboardConstraints(Display.BillboardConstraints.CENTER);
        d.setBackgroundColor(0xB0141626);
        d.setBrightnessOverride(new Brightness(15, 15));
        d.setTransformation(new Transformation(null, null, new Vector3f(size), null));
        level.addFreshEntity(d);
        return d;
    }

    static Display.ItemDisplay icon(ServerLevel level, Vec3 at, ItemStack stack, float size) {
        Display.ItemDisplay d = own(new Display.ItemDisplay(EntityType.ITEM_DISPLAY, level));
        d.setPos(at);
        d.setItemStack(stack);
        d.setBillboardConstraints(Display.BillboardConstraints.VERTICAL);
        d.setBrightnessOverride(new Brightness(15, 15));
        d.setTransformation(new Transformation(null, null, new Vector3f(size), null));
        level.addFreshEntity(d);
        return d;
    }

    static MutableComponent words(String s, int color) {
        return Component.literal(s).withColor(color);
    }

    static void sound(ServerLevel level, Vec3 at, String name, float pitch) {
        Fx.sound(level, at, Sounds.get(name), 1.2f, pitch);
    }

    // --- strength -----------------------------------------------------------------------------------------------------

    private static double curve(double round, double... at) {
        double x = Math.max(0, (round - 1) / 5);
        int i = (int) x;
        return i >= at.length - 1 ? at[at.length - 1] * Math.pow(1.045, round - 1 - 5 * (at.length - 1)) : at[i] + (at[i + 1] - at[i]) * (x - i);
    }

    /** One good hit at this depth. */
    static double weight(double round) {
        return curve(round, 8, 15, 28, 45, 70, 95);
    }

    static double threat(double round) {
        return curve(round, .9, 1.4, 2, 2.7, 3.4, 4.2);
    }

    // --- what players keep --------------------------------------------------------------------------------------------

    static CompoundTag memo(ServerPlayer p) {
        return Keeper.of(p).sub("night");
    }

    static boolean has(ServerPlayer p, String perk) {
        return Keeper.of(p).flag(NS + "night_" + perk);
    }

    /** Goes into the pocket now, or as soon as the player is somewhere it cannot be lost. */
    static void give(ServerPlayer p, ItemStack s) {
        if (s.isEmpty()) return;
        p.sendSystemMessage(Component.literal("+ " + s.getCount() + " ").append(s.getHoverName()));
        p.getInventory().add(s);
        if (s.isEmpty()) return;
        if (of(p) != null) waits(p, s);
        queue(p, s);
    }

    private static void waits(ServerPlayer p, ItemStack s) {
        p.sendSystemMessage(Component.literal("Your bag is full. ").append(s.getHoverName()).append(" waits for you until the shift is over."));
    }

    private static void queue(ServerPlayer p, ItemStack s) {
        ListTag later = memo(p).getList("later", Tag.TAG_COMPOUND);
        later.add(s.save(p.registryAccess()));
        memo(p).put("later", later);
    }

    private static void pay(ServerPlayer p, int slips) {
        memo(p).remove("owed");
        for (int left = slips; left > 0; left -= 64) give(p, item(NS + "overtime", Math.min(64, left)));
    }

    /** A hall is torn down behind the crew, so what does not fit on a shift waits instead of lying on the floor. */
    public static boolean keep(ServerPlayer p, ItemStack s) {
        if (of(p) == null) return false;
        waits(p, s);
        queue(p, s);
        return true;
    }

    private static void handOut(ServerPlayer p) {
        ListTag later = memo(p).getList("later", Tag.TAG_COMPOUND);
        if (later.isEmpty()) return;
        memo(p).remove("later");
        for (Tag t : later) StorySystem.give(p, ItemStack.parseOptional(p.registryAccess(), (CompoundTag) t));
    }

    private static void remember(ServerPlayer p) {
        CompoundTag t = memo(p);
        t.putString("dim", p.level().dimension().location().toString());
        t.putDouble("x", p.getX());
        t.putDouble("y", p.getY());
        t.putDouble("z", p.getZ());
        t.putFloat("yaw", p.getYRot());
        t.putBoolean("in", true);
    }

    /** Back to where they clocked in. */
    private static void home(ServerPlayer p) {
        CompoundTag t = memo(p);
        t.putBoolean("in", false);
        ServerLevel to = t.contains("dim") ? p.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim")))) : null;
        if (to == null) WorldSystem.warp(p, "firstmark");
        else send(p, to, new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")), t.getFloat("yaw"));
    }

    private static void send(ServerPlayer p, ServerLevel level, Vec3 at, float yaw) {
        p.setNoGravity(false);
        p.stopRiding();
        p.ejectPassengers();
        p.teleportTo(level, at.x, at.y, at.z, yaw, 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
        p.invulnerableTime = 60;
    }

    // --- clocking in --------------------------------------------------------------------------------------------------

    static Run of(Player p) {
        for (Run r : RUNS) if (r.crew.containsKey(p.getUUID())) return r;
        return null;
    }

    /** Tests have no other dimensions and play high above their own. */
    static ServerLevel stage(MinecraftServer server) {
        ServerLevel level = Worldkeepers.level(server, "night_shift");
        return level == null ? server.overworld() : level;
    }

    /** Keeps a hall going for 15 seconds, however far away its players stand. */
    private static void hold(ServerLevel level, BlockPos at) {
        level.getChunkSource().addRegionTicket(TicketType.PORTAL, new ChunkPos(at.offset(32, 0, 32)), 5, at);
    }

    static Run begin(List<ServerPlayer> players, int round, boolean blank) {
        List<ServerPlayer> crew = players.stream().filter(p -> p.isAlive() && !p.isSpectator() && of(p) == null).limit(4).toList();
        if (crew.isEmpty()) return null;
        int slot = 0;
        for (int s = 0; slot == s; s++) {
            int n = s;
            if (RUNS.stream().anyMatch(r -> r.slot == n)) slot++;
        }
        Run run = new Run(stage(crew.getFirst().server), slot, crew, round, blank);
        RUNS.add(run);
        return run;
    }

    private static boolean clockIn(ServerPlayer p, ServerLevel level, BlockPos pos) {
        if (of(p) != null) return true;
        Vec3 c = Vec3.atCenterOf(pos);
        BlockPos dial = WorldSystem.find(p.server, NS + "crew");
        Vec3 stand = dial == null ? c : Vec3.atCenterOf(dial);
        List<ServerPlayer> crew = new ArrayList<>(List.of(p));
        // The clock is 16 blocks north of the dial, so a radius around the clock misses people who stood where they were told.
        for (ServerPlayer o : level.players()) if (o != p && !o.isSpectator() && (o.distanceToSqr(c) < 8 * 8 || o.distanceToSqr(stand) < 12 * 12)) crew.add(o);
        for (ServerPlayer o : crew.stream().filter(q -> q.isAlive() && of(q) == null).skip(4).toList()) o.displayClientMessage(Component.literal("A shift is four people. Punch the clock again for the next one."), true);
        boolean late = p.isShiftKeyDown() && has(p, "late_start");
        sound(level, c, "sfx.stamp", 1);
        sound(level, c, "sfx.clock_strike", .8f);
        Fx.popup(level, c.add(0, 1, 0), "CLUNK", GOLD, 1.6f);
        begin(crew, late ? 6 : 1, false);
        return true;
    }

    /** Never finished a hall. */
    private static boolean fresh(ServerPlayer p) {
        return !Keeper.of(p).sub("records").contains(NS + "deepest");
    }

    private static boolean card(ServerPlayer p) {
        Run run = of(p);
        if (run == null) {
            ServerLevel level = p.serverLevel();
            if (Facts.get(p.server, "night_shift:gate").equals(Facts.UNKNOWN)) {
                p.displayClientMessage(Component.literal("The card is blank. It works once the Attendant in the Museum of Tomorrow is beaten."), true);
                return true;
            }
            if (Worldkeepers.ns(level).equals("night_shift")) {
                p.displayClientMessage(Component.literal("You are here already. Right click the small clock in the north to start."), true);
                return true;
            }
            if (!p.onGround()) {
                p.displayClientMessage(Component.literal("Stand on firm ground first."), true);
                return true;
            }
            if (!level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(20), m -> m.getTarget() == p).isEmpty()) {
                p.displayClientMessage(Component.literal("Not now. Something here still wants you."), true);
                return true;
            }
            WorldSystem.warp(p, "night_shift");
            return true;
        }
        if (p.isShiftKeyDown()) {
            if (run.crew.get(p.getUUID()).leaving > run.level.getGameTime()) run.leave(p, "You clock off early. Nobody says anything.");
            else {
                run.crew.get(p.getUUID()).leaving = run.level.getGameTime() + 100;
                p.displayClientMessage(Component.literal("Clock off? You keep your overtime. Sneak and use it again to go home."), true);
            }
        } else run.crew.get(p.getUUID()).list();
        return true;
    }

    // --- the run ------------------------------------------------------------------------------------------------------

    static final class Run {
        final int slot;
        final ServerLevel level;
        final Map<UUID, NightNotes> crew = new LinkedHashMap<>();
        final Tonight tonight;
        final Random random = new Random();
        final boolean blank;
        final ServerBossEvent bar = new ServerBossEvent(Component.literal("The Night Shift"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        final long began;
        private final Deque<String> lately = new ArrayDeque<>();
        private final Set<String> met = new HashSet<>();
        int round, start, tips, slips, sinceTea = 2;
        Room room;
        private Room next;
        private int wait;
        boolean over;
        Run(ServerLevel level, int slot, List<ServerPlayer> players, int round, boolean blank) {
            this.level = level;
            this.slot = slot;
            this.blank = blank;
            this.round = start = round;
            tonight = Tonight.of(level.getServer());
            began = level.getGameTime();
            for (ServerPlayer p : players) {
                remember(p);
                NightNotes n = new NightNotes(this, p);
                crew.put(p.getUUID(), n);
                CombatSystem.GUEST.put(p.getUUID(), n);
                bar.addPlayer(p);
                if (p.getInventory().countItem(item(NS + "punch_card", 1).getItem()) == 0) {
                    ItemStack card = item(NS + "punch_card", 1), last = p.getInventory().getItem(35);
                    if (p.getInventory().getFreeSlot() < 0) {
                        // Nobody gets out without the card.
                        queue(p, last.copy());
                        p.getInventory().setItem(35, card);
                        p.sendSystemMessage(Component.literal("Your bag is full. The Punch Card takes the place of ").append(last.getHoverName()).append(", which waits for you in the staff room."));
                    } else give(p, card);
                }
                if (has(p, "float")) tips += 40;
                if (has(p, "pocket_note")) n.random(1);
                for (int i = 1; i < round && !blank; i++) n.random(1);
                p.setHealth(p.getMaxHealth());
                Fx.music(p, Sounds.get("music.night_shift"));
                Fx.title(p, words("The Night Shift", GOLD), words("Tonight: " + tonight.title + ". " + tonight.text, 0xE8E0D0), 10, 60, 20);
                // The first hall puts its own title over this one after a second.
                if (!blank) p.sendSystemMessage(words("Tonight: ", GOLD).append(words(tonight.title + ". " + tonight.text, 0xE8E0D0)));
                Fx.tint(p, 0xFF000000);
            }
            Hall first = pickHall();
            enter(blank ? new Offer(Kind.BLANK, BLANK, "", NS + "blank_page") : new Offer(round % 5 == 0 ? Kind.BOSS : Kind.FIGHT, round % 5 == 0 ? ARENAS.getFirst() : first, "", round % 10 == 0 ? NS + "supervisor" : round % 5 == 0 ? bosses(1).getFirst() : ""));
        }

        BlockPos spot(int i) {
            boolean own = !level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD);
            return new BlockPos(4096 * (slot + (own ? 1 : 20)), own ? 64 : 160, i % 2 * 512);
        }

        List<ServerPlayer> players() {
            List<ServerPlayer> out = new ArrayList<>();
            for (UUID u : crew.keySet()) if (level.getServer().getPlayerList().getPlayer(u) instanceof ServerPlayer p) out.add(p);
            return out;
        }

        /** Those who are still on their feet. */
        List<ServerPlayer> up() {
            return players().stream().filter(p -> !crew.get(p.getUUID()).out && p.isAlive()).toList();
        }

        NightNotes notes(Player p) {
            return crew.get(p.getUUID());
        }

        /** Starts to build the hall behind a door. */
        void enter(Offer o) {
            next = new Room(this, o, spot(round));
            // Water may have run on after the last hall here was cleared.
            wipe(level, next.at);
            wait = 0;
            lately.addLast(o.hall.build);
            if (lately.size() > 8) lately.removeFirst();
            for (ServerPlayer p : players()) Fx.tint(p, 0xFF000000);
        }

        void tick() {
            for (ServerPlayer p : players()) {
                boolean here = p.level() == level && (room == null || p.position().distanceTo(room.center) < 160 || next != null);
                if (room != null && !here) leave(p, "");
            }
            // Whoever sits it out cannot finish the round alone.
            if (next == null && up().isEmpty() || players().isEmpty()) {
                stop();
                return;
            }
            if (next != null) {
                build();
                return;
            }
            room.tick();
            if (over) return;
            for (ServerPlayer p : up()) notes(p).step(p);
            for (ServerPlayer p : up()) if (level.getGameTime() % 20 == 0) p.displayClientMessage(words("Round " + round + "   ", GOLD).append(words(tips + " tips   ", 0xFFE070)).append(words(notes(p).count() + " notes", 0xE8E0D0)), true);
        }

        private void build() {
            if (!JOBS.isEmpty()) return;
            BlockPos at = next.at;
            if (wait % 200 == 0) hold(level, at);
            if (wait++ < 200) for (int i = 0; i < 4; i++) for (int k = 0; k < 4; k++) if (level.getChunkSource().getChunkNow((at.getX() >> 4) + i, (at.getZ() >> 4) + k) == null) return;
            for (int i = 0; i < 4 && next.layer < next.sheet.y; i++) next.sheet.layer(level, at, next.layer++);
            if (next.layer < next.sheet.y) return;
            Room old = room;
            room = next;
            next = null;
            List<ServerPlayer> all = players();
            for (int i = 0; i < all.size(); i++) {
                ServerPlayer p = all.get(i);
                NightNotes n = notes(p);
                if (n.out) {
                    n.out = false;
                    p.setHealth(p.getMaxHealth() * .4f);
                }
                Vec3 in = room.first("spawn").add((i % 2) * 2 - (all.size() > 1 ? 1 : 0), .05, i / 2 * 1.5);
                send(p, level, in, 180);
                p.setInvisible(false);
                Fx.tint(p, 0);
                Fx.title(p, words(room.offer.hall.name, room.offer.kind == Kind.BLANK ? 0xFFFFFF : room.offer.kind.color), words(blank ? "The oldest Draft" : "Round " + round, 0xE8E0D0), 6, 36, 14);
                n.room();
                if (old == null && !blank && fresh(p)) p.sendSystemMessage(words("Beat everything that turns up. Then the doors at the far end open.", 0xE8E0D0));
            }
            if (old != null) old.close();
            for (ItemEntity i : level.getEntitiesOfClass(ItemEntity.class, room.box.inflate(12, 80, 12))) i.discard();
            room.label();
            room.begin();
            bar.setColor(room.offer.kind == Kind.BOSS ? BossEvent.BossBarColor.RED : room.offer.kind == Kind.ELITE ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.YELLOW);
            bar.setName(Component.literal(blank ? "" : "Round " + round + " · " + room.offer.hall.name));
            bar.setVisible(!blank);
            bar.setProgress(1);
        }

        // --- doors ----------------------------------------------------------------------------------------------------

        private Hall pickHall() {
            List<Hall> all = HALLS.stream().filter(h -> !lately.contains(h.build)).toList();
            return all.get(random.nextInt(all.size()));
        }

        /** Large ones from worlds somebody here has already seen. */
        List<String> bosses(int n) {
            List<String> all = new ArrayList<>();
            for (MobDef d : MobDef.ALL.values()) if (d.kind.equals("boss") && !d.ns.equals("night_shift") && !NOT_HERE.contains(d.id) && Content.str(d.json, "pair", "").isEmpty() && known(d.ns) && !met.contains(d.id)) all.add(d.id);
            if (all.size() < n) for (MobDef d : MobDef.ALL.values()) if (d.kind.equals("miniboss") && !NOT_HERE.contains(d.id) && Content.str(d.json, "pair", "").isEmpty() && known(d.ns)) all.add(d.id);
            Collections.shuffle(all, random);
            return all.subList(0, Math.min(n, all.size()));
        }

        private boolean known(String ns) {
            if (Set.of("firstmark", "museum", "workshop").contains(ns)) return true;
            if (Facts.get(level.getServer(), ns + ":gate").equals("open")) return true;
            return players().stream().anyMatch(p -> Keeper.of(p).sub("bosses").getAllKeys().stream().anyMatch(k -> k.startsWith(ns + ":")));
        }

        List<Offer> offers() {
            int r = round + 1;
            List<Offer> out = new ArrayList<>();
            if (r % 10 == 0) {
                String own = r % 20 == 10 ? NS + "supervisor" : NS + "lost_property";
                out.add(new Offer(Kind.BOSS, ARENAS.get(r / 10 % 3), "", own));
                for (String b : bosses(2)) out.add(new Offer(Kind.BOSS, ARENAS.get(random.nextInt(3)), "", b));
                return out;
            }
            if (r % 5 == 0) {
                for (String b : bosses(3)) out.add(new Offer(Kind.BOSS, ARENAS.get(random.nextInt(3)), "", b));
                return out;
            }
            Set<Kind> had = new HashSet<>();
            Set<String> shown = new HashSet<>();
            List<NightNotes.Theme> themes = new ArrayList<>(List.of(NightNotes.Theme.values()));
            themes.remove(NightNotes.Theme.STAPLED);
            Collections.shuffle(themes, random);
            for (int i = 0; i < 3; i++) {
                Kind k = Kind.FIGHT;
                if (i > 0 || r % 5 == 4) {
                    int d = random.nextInt(100);
                    k = d < 26 ? Kind.FIGHT : d < 42 ? Kind.ELITE : d < 52 ? Kind.PUZZLE : d < 60 ? Kind.TREASURE : d < 71 ? Kind.SHOP : d < 78 ? Kind.GAMBLE : d < 90 ? Kind.EVENT : Kind.REST;
                    if (sinceTea > 3 && i == 2 && !had.contains(Kind.REST)) k = Kind.REST;
                    if (tonight == Tonight.QUIET && !k.fight() && k != Kind.REST && k != Kind.SHOP) k = Kind.ELITE;
                    if (!k.fight() && !had.add(k) || room != null && k == room.offer.kind && !k.fight()) k = Kind.FIGHT;
                }
                Hall h = switch (k) {
                    case PUZZLE -> PUZZLE;
                    case TREASURE -> VAULT;
                    case SHOP -> SHOP;
                    case REST -> TEA;
                    case GAMBLE -> COIN;
                    case EVENT -> PORTRAITS;
                    default -> pickHall();
                };
                while (!shown.add(h.build)) h = pickHall();
                out.add(new Offer(k, h, k.fight() ? themes.get(i).name() : "", ""));
            }
            return out;
        }

        void choose(Offer o) {
            if (next != null || over) return;
            round++;
            sinceTea = o.kind == Kind.REST ? 0 : sinceTea + 1;
            sound(level, room.center, "sfx.gate_pass", 1);
            enter(o);
        }

        /** The hall is done: pay, count, records. */
        void finished() {
            slips += room.offer.kind == Kind.BOSS ? 6 : room.offer.kind == Kind.ELITE ? 3 : 1;
            if (tonight == Tonight.QUIET) slips++;
            for (ServerPlayer p : players()) {
                p.getFoodData().eat(3, .6f);
                NightNotes n = notes(p);
                n.done(room);
                if (!blank) memo(p).putInt("owed", slips + round - start + 1);
                Feats.record(p, NS + "deepest", round);
                Feats.count(p, NS + "hundred_rounds", 1);
                if (round >= 5) Feats.earn(p, NS + "first_night");
                if (round >= 10) Feats.earn(p, NS + "round_ten");
                if (round >= 20) Feats.earn(p, NS + "round_twenty");
                if (round >= 30) Feats.earn(p, NS + "round_thirty");
                if (round == 10 && start == 1) Feats.record(p, NS + "first_ten", Math.round((level.getGameTime() - began) / 20.0));
                if (n.count() >= 20) Feats.earn(p, NS + "hoarder");
                if (room.offer.kind == Kind.BOSS && n.hurts == 0) Feats.earn(p, NS + "no_scratch");
            }
            if (room.offer.kind == Kind.BOSS) met.add(room.offer.boss);
        }

        /** A player would die now. */
        void fall(ServerPlayer p) {
            NightNotes n = notes(p);
            p.setHealth(Math.max(1, p.getMaxHealth() * .3f));
            p.clearFire();
            p.setTicksFrozen(0);
            p.removeEffect(MobEffects.POISON);
            p.removeEffect(MobEffects.WITHER);
            p.stopRiding();
            // Already sitting out: another lethal hit must not spend a letter or end the others' shift.
            if (n.out) return;
            if (n.again(p)) return;
            Fx.title(p, words("Shift over", 0xC8443C), words(blank ? "It turns you over and starts again" : "You got to round " + round, 0xE8E0D0), 5, 60, 20);
            sound(level, p.position(), "sfx.clock_strike", .6f);
            if (up().size() > 1) {
                n.out = true;
                n.dismiss();
                p.setInvisible(true);
                // There is no hall yet while the first one is being built.
                if (room != null) room.mobs.forEach(m -> {
                    if (m.getTarget() == p) m.setTarget(null);
                });
                p.displayClientMessage(Component.literal("You are sitting this one out. The others can still finish it."), false);
                return;
            }
            for (ServerPlayer o : players()) leave(o, "");
            stop();
        }

        /** Takes one player out of the run, back to where they came from, with everything and their pay. */
        void leave(ServerPlayer p, String word) {
            // A thief still holds this player's things until the hall or the player leaves.
            if (room != null) room.returnStolen(p);
            // The last one out takes what still lies on the floor, before the hall goes.
            if (room != null && crew.size() == 1 && crew.containsKey(p.getUUID())) room.collect(p);
            NightNotes n = crew.remove(p.getUUID());
            if (n == null) return;
            n.end(p);
            CombatSystem.GUEST.remove(p.getUUID());
            bar.removePlayer(p);
            Fx.tint(p, 0);
            Fx.music(p, null);
            p.setInvisible(false);
            p.setNoGravity(false);
            if (p.isDeadOrDying()) p.setHealth(1);
            // While the next hall is built the old one is still here and done, and already counted by the door.
            int rounds = Math.max(0, round - start + (room != null && next == null && room.done ? 1 : 0)), pay = slips + rounds;
            pay(p, blank ? 0 : pay);
            memo(p).remove("held");
            if (!word.isEmpty()) p.sendSystemMessage(Component.literal(word));
            if (!blank) {
                long s = (level.getGameTime() - began) / 20;
                p.sendSystemMessage(words("Your shift: ", GOLD).append(words(rounds + (rounds == 1 ? " round, " : " rounds, ") + s / 60 + " min " + s % 60 + " s, " + n.count() + " notes, " + pay + " overtime.", 0xE8E0D0)));
                int best = 0;
                try {
                    best = Integer.parseInt(Facts.get(level.getServer(), "night_shift:best_round"));
                } catch (NumberFormatException e) {
                    // Nobody has worked here yet.
                }
                if (rounds + start - 1 > best && rounds > 0) {
                    Facts.set(level.getServer(), "night_shift:best_round", "" + (rounds + start - 1));
                    Facts.set(level.getServer(), "night_shift:best_name", p.getGameProfile().getName());
                }
            }
            if (p.level() == level || p.hasDisconnected()) {
                p.setHealth(p.getMaxHealth());
                if (!p.hasDisconnected()) home(p);
            } else memo(p).putBoolean("in", false);
        }

        void stop() {
            if (over) return;
            over = true;
            for (ServerPlayer p : players()) leave(p, "");
            crew.keySet().forEach(CombatSystem.GUEST::remove);
            bar.removeAllPlayers();
            if (room != null) room.close();
            if (next != null && next.layer > 0) wipe(level, next.at);
        }
    }

    // --- one hall -----------------------------------------------------------------------------------------------------

    interface Act {
        /** False: nothing happened, it can be tried again. */
        boolean run(ServerPlayer p);
    }

    /** A note on a stand. price in tips. group: taking one closes the others for that player. again: can be used any number of times. */
    static final class Stand {
        final BlockPos pos;
        final int price, group;
        final boolean again;
        final Act act;
        final Set<UUID> used = new HashSet<>();
        final Display.TextDisplay sign;
        /** What lay there before, a carpet perhaps. */
        final BlockState under;
        long busy;

        Stand(BlockPos pos, BlockState under, int price, int group, boolean again, Act act, Display.TextDisplay sign) {
            this.pos = pos;
            this.under = under;
            this.price = price;
            this.group = group;
            this.again = again;
            this.act = act;
            this.sign = sign;
        }
    }

    static final class Room {
        final Run run;
        final Offer offer;
        final BlockPos at;
        final Sheet sheet;
        final ServerLevel level;
        final AABB box;
        final Vec3 center;
        final double floor;
        final List<WkMob> mobs = new ArrayList<>();
        final List<Stand> stands = new ArrayList<>();
        final List<Entity> props = new ArrayList<>();
        final Map<BlockPos, Long> gaps = new HashMap<>();
        final Map<BlockPos, BlockState> was = new HashMap<>();
        private final Random random;
        private final List<Runnable> after = new ArrayList<>();
        private List<String> kinds = List.of();
        private List<Offer> doors = List.of();
        WkMob boss;
        int layer, age, waves, dead, total, sent;
        boolean done, fighting;
        private int quiet, group, atDoor;
        private float turn;
        private boolean odd;
        private NightPuzzle puzzle;
        private NightBlank page;

        Room(Run run, Offer offer, BlockPos at) {
            this.run = run;
            this.offer = offer;
            this.at = at;
            level = run.level;
            random = run.random;
            sheet = Sheet.of(NS + offer.hall.build);
            box = new AABB(at.getX(), at.getY(), at.getZ(), at.getX() + sheet.x, at.getY() + sheet.y, at.getZ() + sheet.z);
            floor = first("spawn").y;
            center = new Vec3(at.getX() + sheet.x / 2 + .5, floor, at.getZ() + sheet.z / 2 + .5);
        }

        List<Vec3> all(String mark) {
            return sheet.marks.getOrDefault(mark, List.of()).stream().map(v -> v.add(at.getX(), at.getY(), at.getZ())).toList();
        }

        Vec3 first(String mark) {
            List<Vec3> l = all(mark);
            return l.isEmpty() ? new Vec3(at.getX() + sheet.x / 2.0, at.getY() + 5, at.getZ() + sheet.z / 2.0) : l.getFirst();
        }

        private void label() {
            if (offer.hall.label.isEmpty()) return;
            props.add(text(level, first("spawn").add(-3.2, 1.7, -4), words(offer.hall.name + "\n", GOLD).append(words(offer.hall.label + "\n", 0xF4F1E8)).append(words("Visitors: none.", 0xA8A296)), .9f, 170));
        }

        void begin() {
            switch (offer.kind) {
                case FIGHT, ELITE -> fight();
                case BOSS -> large();
                case BLANK -> {
                    page = new NightBlank(this);
                    page.begin();
                }
                case PUZZLE -> {
                    puzzle = new NightPuzzle(this);
                    puzzle.begin();
                }
                case SHOP -> {
                    NightDesk.shop(this);
                    finish();
                }
                case REST -> {
                    NightDesk.tea(this);
                    finish();
                }
                case TREASURE -> {
                    NightDesk.vault(this);
                    finish();
                }
                case GAMBLE -> {
                    NightDesk.machine(this);
                    finish();
                }
                case EVENT -> NightDesk.knock(this);
            }
        }

        // --- fighting -------------------------------------------------------------------------------------------------

        private void fight() {
            fighting = true;
            List<String> here = new ArrayList<>(), any = new ArrayList<>();
            for (MobDef d : MobDef.ALL.values()) {
                if (!d.kind.equals("mob") || !(d.mood.equals("hostile") || d.id.startsWith("seventh_expedition:soldier")) || d.move.matches("still|swim") || NOT_HERE.contains(d.id) || Content.num(d.json, "hits", 5) > 8) continue;
                (d.ns.equals(offer.hall.ns) ? here : any).add(d.id);
            }
            Collections.shuffle(here, random);
            Collections.shuffle(any, random);
            kinds = new ArrayList<>(here.subList(0, Math.min(2, here.size())));
            kinds.addAll(any.subList(0, 4 - kinds.size()));
            waves = run.round < 4 ? 2 : 3;
            quiet = 30;
        }

        private double crowd() {
            return 1 + .5 * (Math.max(1, run.crew.size()) - 1);
        }

        private void wave() {
            waves--;
            boolean bad = offer.kind == Kind.ELITE;
            int n = (int) Math.round((1 + (bad ? 0 : Math.min(2, run.round / 10))) * crowd() * (run.tonight == Tonight.CROWDED ? 2 : 1));
            if (bad && waves == 0) {
                List<String> minis = new ArrayList<>();
                for (MobDef d : MobDef.ALL.values()) if (d.kind.equals("miniboss") && Content.str(d.json, "pair", "").isEmpty() && !NOT_HERE.contains(d.id)) minis.add(d.id);
                coming(minis.get(random.nextInt(minis.size())), center.add(0, 0, -5), false, true);
                n = 0;
            }
            sent = Math.max(1, n);
            List<Vec3> spots = new ArrayList<>(all("foe"));
            Collections.shuffle(spots, random);
            for (int i = 0; i < Math.min(n, MOST - mobs.size()); i++) coming(kinds.get(random.nextInt(kinds.size())), spots.get(i % spots.size()).add(random.nextDouble() - .5, 0, random.nextDouble() - .5), bad && i == 0 || random.nextInt(100) < run.round, false);
        }

        /** A ring on the floor, then somebody stands in it. */
        void coming(String id, Vec3 mark, boolean elite, boolean big) {
            Vec3 where = clear(mark, big ? 1 : .5, big ? 3 : 2);
            total++;
            pending++;
            Vis.disc(level, where.add(0, .1, 0), big ? 3 : 1.2f, big ? 0xC070FF : 0xFF7A5A, 26);
            Sched.in(26, () -> {
                pending--;
                if (run.over || run.room != this) return;
                WkMob m = summon(id, where);
                if (m == null) return;
                level.sendParticles(ParticleTypes.POOF, where.x, where.y + .6, where.z, big ? 40 : 10, .4, .5, .4, .03);
                if (elite) m.elite();
                if (big) {
                    ServerPlayer p = near(m.position());
                    if (p != null) m.begin(p);
                }
            });
        }

        private int pending;

        /** The nearest place with a floor where something of this size fits. The halls are full of furniture. */
        private Vec3 clear(Vec3 mark, double r, double h) {
            Vec3 v = Vec3.atBottomCenterOf(BlockPos.containing(mark));
            for (int d = 0; d < 6; d++) for (int i = -d; i <= d; i++) for (int k = -d; k <= d; k++) {
                if (Math.max(Math.abs(i), Math.abs(k)) != d) continue;
                Vec3 q = v.add(i, 0, k);
                if (level.noCollision(new AABB(q.x - r, q.y + .1, q.z - r, q.x + r, q.y + h, q.z + r)) && !level.noCollision(new AABB(q.x - .3, q.y - 1.5, q.z - .3, q.x + .3, q.y, q.z + .3))) return q;
            }
            return v;
        }

        WkMob summon(String id, Vec3 where) {
            WkMob m = MobSystem.spawn(level, id, BlockPos.containing(where));
            if (m == null) return null;
            own(m);
            dress(m);
            m.setTarget(near(where));
            mobs.add(m);
            return m;
        }

        private void dress(WkMob m) {
            MobDef d = m.def();
            double few = run.tonight == Tonight.CROWDED ? .65 : 1, less = d.kind.equals("boss") ? .55 : d.kind.equals("miniboss") ? .6 : 1;
            m.guest = !d.ns.equals("night_shift") || d.kind.equals("mob");
            m.tough = weight(run.round) / (Balance.weapon(Balance.tier(d.act)) * (d.act == 0 ? .8 : 1)) * few * less * (d.boss() ? 1 : 1 + .25 * (run.crew.size() - 1));
            m.fierce = threat(run.round) / Balance.threat(d.act) * (run.tonight == Tonight.GLASS ? 2 : 1);
            if (run.blank) {
                m.tough = m.fierce = 1;
                m.guest = !d.id.equals(NS + "blank_page");
            }
            m.setPersistenceRequired();
            double size = run.tonight == Tonight.SMALL ? .5 : run.tonight == Tonight.HEAVY ? 1.5 : 1;
            if (size != 1 && !run.blank) NightNotes.set(m, net.minecraft.world.entity.ai.attributes.Attributes.SCALE, "tonight", size - 1, true);
            if (run.tonight == Tonight.BRISK) NightNotes.set(m, net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED, "tonight", .35, true);
        }

        ServerPlayer near(Vec3 v) {
            return run.up().stream().min(Comparator.comparingDouble(p -> p.position().distanceToSqr(v))).orElse(null);
        }

        private void large() {
            fighting = true;
            Sched.in(40, () -> {
                if (run.over || run.room != this) return;
                boss = summon(offer.boss, first("center"));
                ServerPlayer p = near(center);
                if (boss != null && p != null) boss.begin(p, run.round > 25);
                if (boss == null) finish();
            });
            quiet = 60;
        }

        void tick() {
            if (age++ % 200 == 0) hold(level, at);
            if (page != null) page.tick();
            if (puzzle != null && !done) puzzle.tick();
            rescue();
            // The fall may have been the last one.
            if (run.over) return;
            // What a dead thief drops goes straight back, before it falls into the dark.
            for (ItemEntity i : level.getEntitiesOfClass(ItemEntity.class, box.inflate(12, 80, 12), i -> i.getTags().contains("wk_stolen"))) if (i.getOwner() instanceof ServerPlayer p && run.crew.containsKey(p.getUUID())) {
                give(p, i.getItem().copy());
                i.discard();
            }
            note();
            if (fighting && !done) {
                count();
                if (offer.kind != Kind.BLANK) trick(age);
            }
            mend();
            if (done && !doors.isEmpty()) walk();
            for (Runnable r : List.copyOf(after)) r.run();
            for (Stand s : stands) if (age % 12 == 0) level.sendParticles(ParticleTypes.END_ROD, s.pos.getX() + .5, s.pos.getY() + 1.1, s.pos.getZ() + .5, 1, .2, .1, .2, .005);
        }

        private void count() {
            if (age % 10 == 0) for (WkMob m : level.getEntitiesOfClass(WkMob.class, box.inflate(8), m -> m.isAlive() && !mobs.contains(m) && !m.kind().equals("npc"))) {
                own(m);
                mobs.add(m);
            }
            mobs.removeIf(m -> {
                boolean gone = !m.isAlive() || m.state() == WkMob.State.KNEEL;
                if (gone && (m.isDeadOrDying() || m.state() == WkMob.State.KNEEL)) paid(m);
                return gone || m.isRemoved();
            });
            if (offer.kind == Kind.BLANK) return;
            if (quiet > 0) {
                quiet--;
                return;
            }
            if (offer.kind == Kind.BOSS) {
                if (boss != null && beaten(boss)) {
                    dismiss();
                    finish();
                } else if (boss != null && boss.isRemoved()) large();
                else if (boss != null && age % 100 == 0 && boss.state() == WkMob.State.SLEEP && near(center) instanceof ServerPlayer p) boss.begin(p, run.round > 25);
                return;
            }
            int left = mobs.size() + pending;
            run.bar.setProgress(Math.clamp((float) (left + waves * sent) / Math.max(1, total + waves * sent), 0, 1));
            if (left * 3 <= sent && waves > 0) {
                wave();
                quiet = 30;
            } else if (left == 0) finish();
            else if (left <= 3 && age % 60 == 0) mobs.forEach(m -> m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0, false, false)));
            // Whatever is stuck in a wall must not hold up the round.
            if (waves == 0 && age > 20 * 240 && mobs.stream().noneMatch(m -> m.def().boss())) {
                Worldkeepers.LOG.warn("Night Shift: sent the last ones home in {}: {}", offer.hall.build, mobs.stream().map(m -> m.contentId() + " " + m.state() + " " + m.position()).toList());
                dismiss();
            }
        }

        /** Gone is not beaten: a creature also goes when its chunk does. */
        static boolean beaten(WkMob m) {
            return m.isDeadOrDying() || m.state() == WkMob.State.KNEEL;
        }

        private void dismiss() {
            for (WkMob m : mobs) {
                level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY(.5), m.getZ(), 12, .3, .4, .3, .03);
                m.discard();
            }
        }

        private void paid(WkMob m) {
            dead++;
            int n = (m.def().boss() ? 15 + run.round : 4 + random.nextInt(4)) * (run.tonight == Tonight.GOLDEN ? 2 : 1);
            for (ServerPlayer p : run.up()) n += run.notes(p).tip(m);
            tip(n, m.position().add(0, m.getBbHeight() * .7, 0));
        }

        void tip(int n, Vec3 where) {
            run.tips = Math.max(0, run.tips + n);
            Fx.popup(level, where, (n < 0 ? "" : "+") + n, 0xFFE070, .8f);
            if (n > 0) for (ServerPlayer p : run.up()) run.notes(p).earned(p, n);
            sound(level, where, "sfx.coin", .9f + random.nextFloat() * .3f);
        }

        /** Nobody stays in the dark below, no creature stays in a wall. */
        private void rescue() {
            boolean ink = page != null && page.floating();
            for (ServerPlayer p : run.players()) {
                if (run.notes(p).out) {
                    Vec3 seat = first("spawn").add(0, 9, 0);
                    // Hangs there quietly and looks where they like. An effect that ends would make them visible again.
                    p.setNoGravity(true);
                    p.setInvisible(true);
                    double off = p.position().distanceToSqr(seat);
                    if (off > 1) p.teleportTo(level, seat.x, seat.y, seat.z, off > 9 ? 180 : p.getYRot(), off > 9 ? 30 : p.getXRot());
                    p.setDeltaMovement(Vec3.ZERO);
                    p.resetFallDistance();
                    continue;
                }
                if (p.getY() > at.getY() - (ink ? 3 : 7) && box.inflate(6, 40, 6).contains(p.position())) continue;
                Vec3 back = ink ? page.back(p) : first("spawn");
                send(p, level, back.add(0, .1, 0), p.getYRot());
                p.invulnerableTime = 0;
                p.hurt(level.damageSources().cactus(), p.getMaxHealth() * .15f);
                p.invulnerableTime = 30;
                Fx.popup(level, p.getEyePosition(), "NOT THAT WAY", 0xE8E0D0, 1);
            }
            if (age % 10 == 0) for (WkMob m : mobs) if (m.getY() < at.getY() - 6 || !box.inflate(1, 12, 1).contains(m.position())) {
                Vec3 v = m.def().boss() || all("foe").isEmpty() ? center : clear(all("foe").get(random.nextInt(all("foe").size())), .5, 2);
                m.teleportTo(v.x, v.y, v.z);
                m.resetFallDistance();
                if (!m.def().boss()) m.hurt(level.damageSources().cactus(), (float) weight(run.round) * 2);
            }
        }

        // --- the end of a hall ---------------------------------------------------------------------------------------

        void finish() {
            if (done) return;
            done = true;
            fighting = false;
            run.bar.setProgress(1);
            for (ServerPlayer p : run.players()) {
                NightNotes n = run.notes(p);
                if (n.out) {
                    n.out = false;
                    p.setInvisible(false);
                    Vec3 v = first("spawn");
                    send(p, level, v, 180);
                    p.setHealth(p.getMaxHealth() * .4f);
                }
            }
            run.finished();
            if (offer.kind.fight() && offer.kind != Kind.BLANK) {
                sound(level, center, offer.kind == Kind.BOSS ? "sfx.victory" : "sfx.quest_step", 1);
                NightDesk.notes(this, first("prize"), offer.theme, offer.kind == Kind.BOSS ? 2 : offer.kind == Kind.ELITE ? 1 : 0);
                if (offer.kind == Kind.BOSS) for (ServerPlayer p : run.up()) {
                    p.heal(p.getMaxHealth() * .4f);
                    give(p, NightDesk.find(p, run.round < 15 ? 0 : run.round < 25 ? 1 : 2));
                }
            }
            if (offer.kind == Kind.BLANK) return;
            open();
            if (run.round == run.start) for (ServerPlayer p : run.players()) p.sendSystemMessage(words("Right click one of the stands to take that note. Then walk through a door, the sign above it says what is behind.", GOLD));
        }

        private void open() {
            doors = run.offers();
            List<Vec3> marks = List.of(first("door_1"), first("door_2"), first("door_3"));
            BlockState light = block(NS + "open_door"), shut = block(NS + "shut_door");
            for (int i = 0; i < doors.size(); i++) {
                Offer o = doors.get(i);
                Vec3 d = marks.get(doors.size() == 1 ? 1 : i);
                BlockPos b = BlockPos.containing(d);
                for (BlockPos q : BlockPos.betweenClosed(b.offset(-1, 0, 0), b.offset(1, 3, 0))) if (level.getBlockState(q).is(shut.getBlock())) level.setBlock(q, light, 2);
                MutableComponent t = words(o.kind.title + "\n", o.kind.color).withStyle(s -> s.withBold(true));
                if (!o.boss.isEmpty()) t.append(words(MobDef.of(o.boss).name + "\n", 0xFFFFFF));
                else t.append(words(o.hall.name + "\n", 0xE8E0D0));
                if (!o.theme.isEmpty()) t.append(words(NightNotes.Theme.valueOf(o.theme).title + " note", NightNotes.Theme.valueOf(o.theme).color));
                else if (!o.boss.isEmpty()) t.append(words("Notes in red ink", 0xFF6060));
                props.add(text(level, d.add(0, 2.9, 1.1), t, 1.1f, 170));
                props.add(icon(level, d.add(0, 2.1, .9), item("minecraft:" + o.kind.icon, 1), 1));
            }
            sound(level, center, "sfx.gate_open", 1);
        }

        private void walk() {
            List<Vec3> marks = List.of(first("door_1"), first("door_2"), first("door_3"));
            for (int i = 0; i < doors.size(); i++) {
                Vec3 d = marks.get(doors.size() == 1 ? 1 : i);
                for (ServerPlayer p : run.up()) if (Math.abs(p.getX() - d.x) < 1.6 && Math.abs(p.getZ() - d.z) < .65 + p.getBbWidth() / 2 && Math.abs(p.getY() - d.y) < 3.5) {
                    if (dawdles(p)) return;
                    run.choose(doors.get(i));
                    return;
                }
            }
        }

        /** How high something stands up from the floor of its block. */
        private double top(BlockPos p) {
            return level.getBlockState(p).getCollisionShape(level, p).max(Direction.Axis.Y);
        }

        /** On the floor, beside whatever stands on the mark, and in place of a carpet. */
        private BlockPos place(BlockPos mark) {
            for (int[] o : new int[][] {{0, 0}, {0, 1}, {0, -1}, {0, 2}, {0, -2}, {1, 0}, {-1, 0}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
                BlockPos q = mark.offset(o[0], 0, o[1]);
                if ((level.getBlockState(q).canBeReplaced() || top(q) <= .2) && top(q.below()) > .9) return q;
            }
            BlockPos b = mark;
            for (int i = 0; i < 4 && !level.getBlockState(b).canBeReplaced(); i++) b = b.above();
            return b;
        }

        /** The door takes everybody along, so it gives the others ten seconds to choose what is free. */
        private boolean dawdles(ServerPlayer p) {
            if (atDoor >= 200) return false;
            List<ServerPlayer> slow = run.up().stream().filter(o -> o != p && stands.stream().anyMatch(s -> s.group > 0 && s.price == 0 && !s.used.contains(o.getUUID()))).toList();
            if (slow.isEmpty()) return false;
            if (atDoor++ == 0) {
                p.sendSystemMessage(words(String.join(" and ", slow.stream().map(o -> o.getGameProfile().getName()).toList()) + " may still choose something. The door waits ten seconds.", GOLD));
                for (ServerPlayer o : slow) o.sendSystemMessage(words(p.getGameProfile().getName() + " stands at a door. Choose something, in ten seconds you all go through.", GOLD));
            }
            return true;
        }

        /** Tests: through a door, or take a note. */
        void push(int n) {
            for (Stand s : List.copyOf(stands)) for (ServerPlayer p : run.up()) if (random.nextInt(3) > 0) use(p, s.pos);
            if (done && !doors.isEmpty()) run.choose(doors.get(n % doors.size()));
        }

        // --- stands --------------------------------------------------------------------------------------------------

        int group() {
            return ++group;
        }

        Stand stand(Vec3 where, Component text, int price, int grp, boolean again, Act act) {
            BlockPos b = place(BlockPos.containing(where));
            BlockState under = level.getBlockState(b);
            level.setBlock(b, block(NS + "note_stand"), 2);
            MutableComponent t = Component.empty().append(text);
            if (price > 0) t.append(words("\n" + price + " tips", 0xFFE070));
            Stand s = new Stand(b, under, price, grp, again, act, text(level, Vec3.atBottomCenterOf(b).add(0, 1.35, 0), t, .72f, 150));
            stands.add(s);
            sound(level, where, "sfx.paper", 1);
            return s;
        }

        void remove(Stand s) {
            if (!stands.remove(s)) return;
            s.sign.discard();
            level.setBlock(s.pos, s.under, 2);
            level.sendParticles(ParticleTypes.POOF, s.pos.getX() + .5, s.pos.getY() + .5, s.pos.getZ() + .5, 6, .2, .2, .2, .02);
        }

        boolean use(ServerPlayer p, BlockPos pos) {
            Stand s = stands.stream().filter(x -> x.pos.equals(pos)).findFirst().orElse(null);
            if (s == null || run.notes(p) == null || run.notes(p).out || s.busy > age) return true;
            if (s.used.contains(p.getUUID())) {
                p.displayClientMessage(Component.literal("You have had yours."), true);
                return true;
            }
            if (run.tips < s.price) {
                p.displayClientMessage(Component.literal("That is " + s.price + " tips. You have " + run.tips + "."), true);
                sound(level, p.position(), "sfx.deny", 1);
                return true;
            }
            s.busy = age + 8;
            run.tips -= s.price;
            if (!s.act.run(p)) {
                run.tips += s.price;
                return true;
            }
            if (s.again) return true;
            for (Stand o : List.copyOf(stands)) if (o == s || o.group == s.group && s.group > 0) {
                o.used.add(p.getUUID());
                if (run.up().stream().allMatch(x -> o.used.contains(x.getUUID()))) remove(o);
            }
            return true;
        }

        // --- what the hall does --------------------------------------------------------------------------------------

        /** Hurts everybody the test finds, friend or foe. Whoever stands well can let the hall do the work. */
        void strike(java.util.function.Predicate<LivingEntity> where, double power, java.util.function.Function<LivingEntity, Vec3> push) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box.inflate(1, 6, 1), e -> e.isAlive() && (e instanceof ServerPlayer p && run.notes(p) != null && !run.notes(p).out && !p.isCreative() || e instanceof WkMob m && mobs.contains(m) && !m.def().boss()))) {
                if (!where.test(e)) continue;
                boolean player = e instanceof Player;
                if (player && e.invulnerableTime > 10) continue;
                e.hurt(level.damageSources().cactus(), (float) (player ? 3.4 * threat(run.round) * power : weight(run.round) * 1.8 * power));
                Vec3 v = push == null ? null : push.apply(e);
                if (v != null && !(e instanceof WkMob m && m.def().boss())) Fx.push(e, v);
            }
        }

        private static double flat(Entity e, Vec3 v) {
            return Math.hypot(e.getX() - v.x, e.getZ() - v.z);
        }

        private boolean low(Entity e) {
            return e.getY() < floor + 1.3;
        }

        void later(int ticks, Runnable run) {
            Sched.in(ticks, () -> {
                if (!this.run.over && this.run.room == this && !done) run.run();
            });
        }

        void spots(List<Vec3> at, double r, int warn, int color, double power, double up, ParticleOptions puff, String noise) {
            Danger.spots(level, at.stream().map(v -> v.add(0, .05, 0)).toList(), r, warn, color);
            later(warn, () -> {
                strike(e -> at.stream().anyMatch(v -> flat(e, v) < r + e.getBbWidth() / 2 && Math.abs(e.getY() - v.y) < 3), power, e -> new Vec3(0, up, 0));
                for (Vec3 v : at) level.sendParticles(puff, v.x, v.y + .5, v.z, 24, r * .4, .8, r * .4, .06);
                sound(level, at.getFirst(), noise, 1);
            });
        }

        void line(Vec3 from, double yaw, double length, double width, int warn, int color, double power, Runnable show) {
            Danger.line(level, from.add(0, .05, 0), yaw, length, width, warn, color);
            Vec3 dir = Vec3.directionFromRotation(0, (float) yaw);
            later(warn, () -> {
                strike(e -> {
                    Vec3 d = e.position().subtract(from);
                    double along = d.x * dir.x + d.z * dir.z, side = Math.abs(d.x * dir.z - d.z * dir.x);
                    return along > -1 && along < length && side < width / 2 + e.getBbWidth() / 2 && Math.abs(d.y) < 3;
                }, power, e -> dir.scale(.5).add(0, .35, 0));
                if (show != null) show.run();
            });
        }

        /** A shock along the floor that has to be jumped. */
        void wave(Vec3 from, double r, int color, double power) {
            double speed = .55;
            Danger.wave(level, from.add(0, .1, 0), r, speed, color);
            Set<UUID> had = new HashSet<>();
            for (int t = 1; t < r / speed; t++) {
                double q = t * speed;
                later(t, () -> strike(e -> Math.abs(flat(e, from) - q) < .6 && e.onGround() && e.getY() < from.y + 1.2 && had.add(e.getUUID()), power, e -> new Vec3(0, .4, 0)));
            }
        }

        private Vec3 somewhere() {
            List<Vec3> f = all("foe");
            Vec3 v = f.isEmpty() ? center : f.get(random.nextInt(f.size()));
            return v.add(random.nextInt(7) - 3, 0, random.nextInt(7) - 3);
        }

        private List<Vec3> aimed(int extra) {
            List<Vec3> out = new ArrayList<>();
            for (ServerPlayer p : run.up()) out.add(new Vec3(p.getX(), Math.min(p.getY(), floor + 6), p.getZ()));
            for (int i = 0; i < extra; i++) out.add(somewhere());
            return out;
        }

        private void trick(int t) {
            boolean every = t > 60;
            switch (offer.hall.trick) {
                case "vents" -> {
                    if (every && t % 90 == 0) {
                        List<Vec3> v = new ArrayList<>(all("trick"));
                        Collections.shuffle(v, random);
                        spots(v.subList(0, 4), 1.9, 28, 0xFFE0C0, 1, 1.05, ParticleTypes.CLOUD, "sfx.steam");
                    }
                }
                case "hob" -> {
                    if (every && t % 110 == 0) {
                        List<Vec3> v = all("trick");
                        spots(List.of(v.get(t / 110 % 3), v.get(3 + t / 110 % 3)), 4.4, 34, 0xFF7A2A, 1.3, .5, ParticleTypes.FLAME, "sfx.fire");
                    }
                }
                case "spin" -> {
                    float by = (float) Math.sin(t * .004) * 3.2f;
                    for (LivingEntity e : riders(13, null)) {
                        Vec3 d = e.position().subtract(center);
                        double a = Math.toRadians(by), x = d.x * Math.cos(a) - d.z * Math.sin(a), z = d.x * Math.sin(a) + d.z * Math.cos(a);
                        carry(e, x - d.x, z - d.z);
                    }
                    if (t % 160 == 100) spots(ringOf(10.5, 4, t * .01), 2, 26, 0xFFD040, 1, .6, ParticleTypes.NOTE, "sfx.bell_small");
                }
                case "belts" -> {
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::onGround)) {
                        String on = BuiltInRegistries.BLOCK.getKey(level.getBlockState(BlockPos.containing(e.getX(), e.getY() - .2, e.getZ())).getBlock()).getPath();
                        if (on.startsWith("belt_")) carry(e, on.endsWith("east") ? .19 : -.19, 0);
                    }
                    if (every && t % 130 == 0) for (Vec3 v : all("trick")) line(new Vec3(center.x - 15, floor, v.z), -90, 30, 3, 30, 0xFFC040, 1.1, () -> sound(level, v, "sfx.gear", 1));
                }
                case "train" -> {
                    if (every && t % 240 == 0) {
                        Vec3 from = new Vec3(at.getX() + 1, floor - 1, center.z);
                        sound(level, center, "sfx.whistle", .8f);
                        Fx.popup(level, center.add(0, 3, 0), "STAND CLEAR", 0xFFC040, 1.6f);
                        line(from, -90, 41, 6.4, 45, 0xFF4030, 2.6, () -> {
                            sound(level, center, "sfx.rumble", 1);
                            for (ServerPlayer p : run.up()) Fx.shake(level, p.position(), 30, 1.4f, 20);
                            train();
                        });
                    }
                }
                case "cutlery" -> {
                    if (every && t % 100 == 0) {
                        spots(aimed(3), 2.3, 26, 0xE8E8F0, 1.2, .3, ParticleTypes.CRIT, "sfx.hit_metal");
                    }
                    if (t % 5 == 0) for (Vec3 v : all("trick").subList(0, 1)) strikeless(v, 3, e -> Fx.launch(e, new Vec3(e.getDeltaMovement().x, 1.25, e.getDeltaMovement().z)));
                }
                case "nightmare" -> {
                    if (every && t % 120 == 0) {
                        Vec3 v = center.add(0, 0, random.nextInt(20) - 12);
                        spots(aimed(2), 2.4, 28, 0x8A6AD0, 1, .9, ParticleTypes.WITCH, "sfx.dark");
                        wave(v, 13, 0x8A6AD0, .8);
                    }
                }
                case "jack" -> {
                    if (every && t % 140 == 0) {
                        Vec3 v = center;
                        spots(List.of(v), 5, 30, 0xFF4060, 1.3, 1.2, ParticleTypes.FIREWORK, "sfx.string");
                        Fx.popup(level, v.add(0, 3, 0), "POP GOES", 0xFF4060, 1.4f);
                        later(34, () -> wave(v, 17, 0xFFD040, .9));
                    }
                }
                case "ribs" -> {
                    if (every && t % 100 == 0) for (ServerPlayer p : run.up()) {
                        double yaw = random.nextInt(180);
                        Vec3 dir = Vec3.directionFromRotation(0, (float) yaw);
                        line(p.position().subtract(dir.scale(12)), yaw, 24, 2.4, 26, 0xF0E8D0, 1.3, () -> {
                            for (int i = 0; i < 12; i++) {
                                Vec3 q = p.position().subtract(dir.scale(12 - i * 2));
                                Vis.pillar(level, new Vec3(q.x, floor, q.z), .5f, 2.6f, 0xF0E8D0, 12);
                            }
                            sound(level, p.position(), "sfx.hit_bone", .8f);
                        });
                    }
                }
                case "gravity" -> {
                    if (t % 20 == 0) for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, e -> !(e instanceof WkMob m && m.def().boss()))) e.addEffect(new MobEffectInstance(MobEffects.JUMP, 30, 2, false, false));
                    for (ServerPlayer p : run.up()) if (!p.onGround() && p.getDeltaMovement().y < -.12 && !p.isShiftKeyDown()) Fx.push(p, new Vec3(0, .045, 0));
                    if (every && t % 200 == 0) {
                        Fx.popup(level, center.add(0, 4, 0), "UP", 0xC8D8F0, 2);
                        sound(level, center, "sfx.pull", .7f);
                        later(24, () -> strikeless(center, 24, e -> Fx.launch(e, new Vec3(e.getDeltaMovement().x, 1.35, e.getDeltaMovement().z))));
                        later(66, () -> spots(aimed(4), 2.6, 20, 0xC8D8F0, 1.1, .2, ParticleTypes.CLOUD, "sfx.slam"));
                    }
                }
                case "cannons" -> {
                    if (every && t % 70 == 0) {
                        Vec3 v = all("trick").get(random.nextInt(6));
                        boolean west = v.x < center.x;
                        line(v, west ? -90 : 90, 34, 2.2, 28, 0xFF9040, 1.5, () -> {
                            sound(level, v, "sfx.explode", 1.2f);
                            Vis.beam(level, v.add(0, 1, 0), v.add(west ? 33 : -33, 1, 0), .5f, 0xFFC070, 6);
                            level.sendParticles(ParticleTypes.LARGE_SMOKE, v.x, v.y + 1, v.z, 20, .4, .4, .4, .05);
                        });
                    }
                }
                case "bell" -> {
                    if (every && t % 130 == 0) {
                        sound(level, center, "sfx.bell", .8f);
                        Fx.popup(level, center.add(0, 6, 0), "DONG", 0xFFE8A0, 2);
                        later(20, () -> wave(center, 19, 0xFFE8A0, 1));
                        if (t % 260 == 0) later(36, () -> wave(center, 19, 0xFFE8A0, 1));
                    }
                }
                case "next" -> {
                    if (t % 200 == 40) {
                        Vec3 v = somewhere();
                        Fx.popup(level, v.add(0, 2.5, 0), "NEXT, PLEASE", 0xF0D090, 1.4f);
                        sound(level, v, "sfx.bell_small", 1.2f);
                        Vis.disc(level, v.add(0, .1, 0), 3, 0xF0D090, 150);
                        for (int i = 1; i < 15; i++) later(i * 10, () -> run.up().stream().filter(p -> flat(p, v) < 3).forEach(p -> {
                            p.heal(p.getMaxHealth() * .012f);
                            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 1, false, false));
                        }));
                    }
                    if (every && t % 110 == 0) spots(aimed(3), 2.2, 26, 0x7A1F2B, 1.1, .4, ParticleTypes.ENCHANTED_HIT, "sfx.stamp");
                }
                case "books" -> {
                    if (every && t % 80 == 0) spots(aimed(4), 2, 26, 0xB08040, 1, .2, ParticleTypes.ENCHANT, "sfx.page");
                }
                case "hands" -> {
                    turn += .9f;
                    if (t % 3 == 0) for (int i = 0; i < 2; i++) {
                        double a = Math.toRadians(turn * (i == 0 ? 1 : -.45) + i * 120), len = i == 0 ? 15 : 10;
                        Vec3 tip = center.add(Math.cos(a) * len, .7, Math.sin(a) * len);
                        Vis.beam(level, center.add(0, .7, 0), tip, i == 0 ? .35f : .55f, 0xFFD060, 4);
                        if (t < 60) continue;
                        double ux = Math.cos(a), uz = Math.sin(a);
                        strike(e -> {
                            double dx = e.getX() - center.x, dz = e.getZ() - center.z, along = dx * ux + dz * uz;
                            return along > 1.5 && along < len && Math.abs(dx * uz - dz * ux) < .5 + e.getBbWidth() / 2 && e.getY() < floor + .75 && e.invulnerableTime <= 0;
                        }, .8, e -> new Vec3(-uz * .3, .3, ux * .3));
                    }
                    if (t % 40 == 0) sound(level, center, "sfx.clock_tick", 1);
                }
                case "spores" -> {
                    if (every && t % 100 == 0) {
                        Vec3 v = all("trick").get(random.nextInt(6));
                        Vis.disc(level, v.add(0, .1, 0), 4, 0x9AD060, 80);
                        sound(level, v, "sfx.burst", .8f);
                        for (int i = 2; i < 9; i++) later(i * 10, () -> {
                            level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, v.x, v.y + 1, v.z, 30, 2, 1, 2, .02);
                            strike(e -> flat(e, v) < 4, .35, null);
                        });
                    }
                }
                case "spotlight" -> {
                    turn += .012f;
                    Vec3 v = center.add(Math.sin(turn) * 10, 0, 1 + Math.sin(turn * 1.7) * 9);
                    if (t % 10 == 0) {
                        Vis.disc(level, v.add(0, .12, 0), 3.4f, 0xFFF4C0, 14);
                        Vis.pillar(level, v, 3, 12, 0xFFF4C0, 12);
                        for (ServerPlayer p : run.up()) if (flat(p, v) < 3.6) {
                            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 3, false, false));
                            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 1, false, false));
                        }
                    }
                    if (every && t % 120 == 0) spots(aimed(2), 2.2, 26, 0xC8304A, 1.1, .4, ParticleTypes.CHERRY_LEAVES, "sfx.hit_soft");
                }
                case "snowball" -> {
                    if (every && t % 110 == 0) {
                        double yaw = 90 * random.nextInt(4) + random.nextInt(30) - 15;
                        Vec3 dir = Vec3.directionFromRotation(0, (float) yaw), aim = near(center) == null ? center : near(center).position(), from = new Vec3(aim.x, floor, aim.z).subtract(dir.scale(20));
                        line(from, yaw, 40, 4, 34, 0xE8F4FF, 1.5, () -> {
                            for (int i = 0; i < 14; i++) {
                                Vec3 q = from.add(dir.scale(i * 3));
                                Sched.in(1 + i, () -> {
                                    Vis.orb(level, q.add(0, 1.6, 0), 1.9f, 0xF4FAFF, 3);
                                    level.sendParticles(ParticleTypes.SNOWFLAKE, q.x, q.y + 1, q.z, 14, 1, 1, 1, .05);
                                });
                            }
                            sound(level, aim, "sfx.rumble", 1.3f);
                        });
                    }
                }
                case "lightning" -> {
                    if (every && t % 90 == 0) {
                        List<Vec3> v = new ArrayList<>(all("trick").subList(0, 4));
                        Collections.shuffle(v, random);
                        List<Vec3> hit = new ArrayList<>(v.subList(0, 2));
                        hit.addAll(aimed(1));
                        spots(hit, 2.6, 28, 0x9AC8FF, 1.4, .3, ParticleTypes.ELECTRIC_SPARK, "sfx.zap");
                        later(28, () -> hit.forEach(q -> Vis.pillar(level, q, .5f, 18, 0xD8ECFF, 6)));
                    }
                }
                case "tide" -> {
                    if (every && t % 180 == 0) {
                        odd = !odd;
                        Fx.popup(level, center.add(0, 3, 0), odd ? "<<<" : ">>>", 0x6FD0E8, 2);
                        sound(level, center, "sfx.push", .7f);
                    }
                    if (every && t % 180 > 24 && t % 180 < 90) for (LivingEntity e : riders(40, null)) {
                        carry(e, odd ? -.1 : .1, 0);
                        if (t % 6 == 0) level.sendParticles(ParticleTypes.BUBBLE_POP, e.getX(), e.getY() + .3, e.getZ(), 3, .4, .2, .4, .02);
                    }
                    if (every && t % 120 == 0) spots(aimed(3), 2.2, 28, 0x6FD0E8, 1, .8, ParticleTypes.SPLASH, "sfx.burst");
                }
                case "squares" -> {
                    if (every && t % 150 == 0) {
                        odd = !odd;
                        boolean white = odd;
                        List<Vec3> c = new ArrayList<>();
                        for (int i = 0; i < 8; i++) for (int k = 0; k < 8; k++) if ((i + k) % 2 == 0 == white) c.add(new Vec3(at.getX() + 8 + i * 4, floor, at.getZ() + 8 + k * 4));
                        Fx.popup(level, center.add(0, 4, 0), white ? "WHITE FALLS" : "BLACK FALLS", white ? 0xFFFFFF : 0x606070, 1.8f);
                        Danger.spots(level, c, 1.9, 40, white ? 0xFFFFFF : 0x9060D0);
                        sound(level, center, "sfx.clock_tick", .7f);
                        later(40, () -> {
                            strike(e -> low(e) && c.stream().anyMatch(v -> Math.abs(e.getX() - v.x) < 2 && Math.abs(e.getZ() - v.z) < 2), 1.4, e -> new Vec3(0, .6, 0));
                            c.forEach(v -> level.sendParticles(ParticleTypes.END_ROD, v.x, v.y + .3, v.z, 5, .8, .2, .8, .04));
                            sound(level, center, "sfx.slam", 1);
                        });
                    }
                }
                case "stars" -> {
                    if (every && t % 85 == 0) {
                        spots(aimed(4), 2.7, 30, 0xFFB060, 1.3, .3, ParticleTypes.LAVA, "sfx.explode");
                        later(24, () -> Fx.shake(level, center, 30, .5f, 6));
                    }
                }
                case "crumble" -> {
                    if (every && t % 90 == 0) for (Vec3 v : aimed(3)) hole(v, 2.6, 30, 120, 0xF4F6FF);
                }
                case "wind" -> {
                    int c = t % 260;
                    if (c == 60) {
                        Fx.popup(level, center.add(-14, 6, 0), "WHOOOSH", 0xE8F0F0, 2);
                        sound(level, center, "sfx.push", .6f);
                    }
                    if (c > 84 && c < 170) {
                        for (LivingEntity e : riders(40, null)) if (!sheltered(e)) carry(e, .16, 0);
                        level.sendParticles(ParticleTypes.CLOUD, center.x - 12, floor + 1.5, center.z, 6, 2, 1.5, 9, .3);
                    }
                    if (every && t % 130 == 0) spots(aimed(2), 2.3, 26, 0xC8A060, 1, .5, ParticleTypes.CLOUD, "sfx.steam");
                }
                case "beams" -> {
                    if (every && t % 150 == 0) {
                        Fx.popup(level, center.add(0, 3, 0), "PLEASE DO NOT TOUCH", 0xFF4040, 1.5f);
                        for (int i = 0; i < 4; i++) {
                            double z = at.getZ() + 8 + i * 8 + random.nextInt(4);
                            later(1 + i * 14, () -> line(new Vec3(at.getX() + 2, floor, z), -90, 38, 1.4, 26, 0xFF4040, 1.2, () -> {
                                Vis.beam(level, new Vec3(at.getX() + 2, floor + .8, z), new Vec3(at.getX() + 40, floor + .8, z), .25f, 0xFF4040, 8);
                                sound(level, center, "sfx.beam", 1.4f);
                            }));
                        }
                    }
                }
                default -> {}
            }
        }

        private void train() {
            String[] cars = {"minecraft:black_concrete", "minecraft:red_concrete", "minecraft:green_concrete", "minecraft:red_concrete"};
            for (int i = 0; i < 4; i++) {
                Display.BlockDisplay d = own(new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level));
                d.setPos(at.getX() + 1 - i * 9, floor - .9, center.z - 2);
                d.setBlockState(block(cars[i]));
                d.setTransformation(new Transformation(null, null, new Vector3f(8.4f, i == 0 ? 5 : 4.4f, 4), null));
                level.addFreshEntity(d);
                for (int t = 1; t <= 36; t++) {
                    int n = t;
                    Sched.in(t, () -> {
                        double x = d.getX() + 2.2;
                        if (n == 36 || x > at.getX() + 36) d.discard();
                        else d.setPos(x, d.getY(), d.getZ());
                    });
                }
            }
        }

        /** Whoever stands within r of the middle. */
        private List<LivingEntity> riders(double r, Object unused) {
            return level.getEntitiesOfClass(LivingEntity.class, box, e -> e.onGround() && flat(e, center) < r && !(e instanceof WkMob m && m.def().boss()) && !(e instanceof ServerPlayer p && (run.notes(p) == null || run.notes(p).out)));
        }

        private void carry(LivingEntity e, double x, double z) {
            Vec3 v = e.getDeltaMovement();
            if (e instanceof ServerPlayer p) {
                // A player's own client moves the body, so it gets a nudge a few times a second instead.
                if (age % 3 == 0) Fx.launch(p, new Vec3(x * 1.6, v.y, z * 1.6));
            } else e.move(MoverType.SELF, new Vec3(x, 0, z));
        }

        private boolean sheltered(LivingEntity e) {
            for (int i = 1; i < 4; i++) if (level.getBlockState(BlockPos.containing(e.getX() - i, e.getY() + .5, e.getZ())).blocksMotion()) return true;
            return false;
        }

        private void strikeless(Vec3 v, double r, Consumer<LivingEntity> run) {
            level.getEntitiesOfClass(LivingEntity.class, new AABB(v, v).inflate(r, 3, r), e -> flat(e, v) < r && e.onGround() && !(e instanceof WkMob m && m.def().boss())).forEach(run);
        }

        List<Vec3> ringOf(double r, int n, double turn) {
            List<Vec3> out = new ArrayList<>();
            for (int i = 0; i < n; i++) out.add(center.add(Math.cos(turn + i * 6.283 / n) * r, 0, Math.sin(turn + i * 6.283 / n) * r));
            return out;
        }

        /** The floor is gone for a while, after a warning. */
        void hole(Vec3 v, double r, int warn, int ticks, int color) {
            Danger.ring(level, new Vec3(v.x, floor + .05, v.z), r, warn, color);
            later(warn, () -> {
                BlockPos c = BlockPos.containing(v.x, floor - 1, v.z);
                int k = (int) Math.ceil(r);
                for (BlockPos q : BlockPos.betweenClosed(c.offset(-k, -2, -k), c.offset(k, 0, k))) {
                    if (Math.hypot(q.getX() + .5 - v.x, q.getZ() + .5 - v.z) > r) continue;
                    BlockState s = level.getBlockState(q);
                    if (s.isAir()) continue;
                    BlockPos p = q.immutable();
                    was.putIfAbsent(p, s);
                    gaps.put(p, (long) age + ticks);
                    level.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
                }
                level.sendParticles(ParticleTypes.POOF, v.x, floor, v.z, 30, r * .4, .3, r * .4, .04);
                sound(level, v, "sfx.eraser", 1);
            });
        }

        private void mend() {
            if (gaps.isEmpty()) return;
            gaps.entrySet().removeIf(e -> {
                if (e.getValue() > age && !done) return false;
                BlockState s = was.remove(e.getKey());
                if (s != null) level.setBlock(e.getKey(), s, 2 | 16);
                return true;
            });
        }

        void every(Runnable r) {
            after.add(r);
        }

        /** What thieves hold right now is noted on its owner. After a crash it comes back from there, and only from there. */
        private void note() {
            Map<UUID, ListTag> held = new HashMap<>();
            for (WkMob m : mobs) if (!m.getMainHandItem().isEmpty()) {
                CompoundTag t = new CompoundTag();
                m.addAdditionalSaveData(t);
                if (t.hasUUID("LootOwner")) held.computeIfAbsent(t.getUUID("LootOwner"), u -> new ListTag()).add(t.getCompound("Loot"));
            }
            for (ItemEntity i : level.getEntitiesOfClass(ItemEntity.class, box.inflate(12, 80, 12), i -> i.getTags().contains("wk_stolen"))) {
                if (i.getOwner() instanceof ServerPlayer p && run.crew.containsKey(p.getUUID())) held.computeIfAbsent(p.getUUID(), u -> new ListTag()).add(i.getItem().save(level.registryAccess()));
            }
            for (ServerPlayer p : run.players()) if (held.get(p.getUUID()) instanceof ListTag l) memo(p).put("held", l);
            else memo(p).remove("held");
        }

        /** A thief's takings go back while their owner is still here to get them. */
        void returnStolen(ServerPlayer p) {
            for (WkMob m : mobs) give(p, m.returnLoot(p));
            for (ItemEntity i : level.getEntitiesOfClass(ItemEntity.class, box.inflate(12, 80, 12), i -> i.getOwner() == p)) {
                give(p, i.getItem().copy());
                i.discard();
            }
        }

        /** Lost things go back to their people, or else to the one given here. */
        void collect(ServerPlayer other) {
            for (ItemEntity i : level.getEntitiesOfClass(ItemEntity.class, box.inflate(12, 80, 12))) {
                ServerPlayer to = i.getOwner() instanceof ServerPlayer o && run.crew.containsKey(o.getUUID()) ? o : other;
                if (to == null || i.getTags().contains("wk_show")) continue;
                give(to, i.getItem().copy());
                i.discard();
            }
        }

        /** The hall goes, and everything that is left in it. */
        void close() {
            run.players().forEach(this::returnStolen);
            collect(run.players().stream().findFirst().orElse(null));
            stands.forEach(s -> s.sign.discard());
            props.forEach(Entity::discard);
            mobs.forEach(Entity::discard);
            if (boss != null) boss.discard();
            for (Entity e : level.getEntities((Entity) null, box.inflate(4), e -> !(e instanceof Player))) {
                LIVE.remove(e.getUUID());
                e.discard();
            }
            wipe(level, at);
        }
    }

    /** They need their own arena, a partner or a story. */
    static final Set<String> NOT_HERE = Set.of("firstmark:lost_mile", "last_migration:number_six", "empty_throne:first_draft", "borrowed_moon:fathom", "sleeping_kingdom:crumb", "museum:yourself", "museum:yourself_older", "seventh_expedition:straw_recruit", "bone_orchard:mite",
            "bone_orchard:anniversary", "false_heaven:bellkeeper", "museum:sunkeeper_devoured", "museum:long_afternoon", "museum:full_moon", "false_heaven:banquet_guest", "museum:fire_drill", "seventh_expedition:empty_coat", "empty_throne:called_outline", "firstmark:the_correction", "firstmark:the_fair_copy");

    // --- wiring -------------------------------------------------------------------------------------------------------

    static void init() {
        NightNotes.init();
        NightShiftRelics.init();
        NightBlank.attacks();
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (int i = 0; i < 2 && !JOBS.isEmpty(); i++) JOBS.poll().run();
            for (Run r : List.copyOf(RUNS)) try {
                r.tick();
            } catch (RuntimeException e) {
                Worldkeepers.LOG.error("A Night Shift broke off in round {} ({})", r.round, r.room == null ? "" : r.room.offer, e);
                r.stop();
            }
            RUNS.removeIf(r -> r.over);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> List.copyOf(RUNS).forEach(Run::stop));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            RUNS.clear();
            JOBS.clear();
            LIVE.clear();
            board = null;
        });
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e.getTags().contains("night_shift") && !LIVE.contains(e.getUUID())) leftover(e);
            else if (e.getTags().contains("wk_stolen") && Worldkeepers.ns(level).equals("night_shift") && RUNS.stream().noneMatch(r -> r.level == level)) leftover(e);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Run r = of(handler.player);
            if (r != null) r.leave(handler.player, "");
        });
        // Whoever was on shift when the light went out wakes up where they clocked in.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Sched.in(1, () -> back(handler.player)));
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, source, amount) -> {
            if (!(e instanceof ServerPlayer p) || of(p) == null) return true;
            of(p).fall(p);
            return false;
        });
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, be) -> level.isClientSide || of(player) == null);
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!(player instanceof ServerPlayer p) || of(p) == null) return InteractionResult.PASS;
            BlockState s = level.getBlockState(hit.getBlockPos());
            boolean places = p.getItemInHand(hand).getItem() instanceof BlockItem;
            if (s.is(block(NS + "note_stand").getBlock())) {
                if (!places || !p.isSecondaryUseActive()) return InteractionResult.PASS;
                if (of(p).room != null) of(p).room.use(p, hit.getBlockPos());
            } else {
                if (hand == InteractionHand.MAIN_HAND && s.is(block(NS + "shut_door").getBlock())) p.displayClientMessage(Component.literal("It opens when this hall is done."), true);
                else if (hand == InteractionHand.MAIN_HAND && s.is(block(NS + "open_door").getBlock())) p.displayClientMessage(Component.literal("Just walk into the light."), true);
                if (!places && !s.hasBlockEntity()) return InteractionResult.PASS;
            }
            p.inventoryMenu.sendAllDataToRemote();
            return InteractionResult.FAIL;
        });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack s = player.getItemInHand(hand);
            return player instanceof ServerPlayer p && s.getItem() instanceof BucketItem && of(p) != null ? InteractionResultHolder.fail(s) : InteractionResultHolder.pass(s);
        });
        Hooks.use(NS + "stand", (p, level, pos, stack) -> of(p) == null || of(p).room == null || of(p).room.use(p, pos));
        // One punches a clock with the left hand, and most people hold a weapon.
        CombatSystem.ANSWERS.addAll(List.of(NS + "time_clock", NS + "note_stand", NS + "empty_frame"));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> {
            if (!(player instanceof ServerPlayer p) || p.isSpectator()) return InteractionResult.PASS;
            BlockState s = level.getBlockState(pos);
            if (s.is(block(NS + "time_clock").getBlock())) {
                if (pos.closerToCenterThan(p.position(), 8)) clockIn(p, p.serverLevel(), pos);
            } else if (s.is(block(NS + "note_stand").getBlock())) p.displayClientMessage(Component.literal("Right click to take it."), true);
            else if (s.is(block(NS + "empty_frame").getBlock())) p.displayClientMessage(Component.literal("Right click to touch it."), true);
            return InteractionResult.PASS;
        });
        Hooks.use(NS + "clock_in", (p, level, pos, stack) -> clockIn(p, level, pos));
        Hooks.use(NS + "card", (p, level, pos, stack) -> card(p));
        Hooks.use(NS + "frame", (p, level, pos, stack) -> frame(p, level, pos));
        Hooks.use(NS + "locker", (p, level, pos, stack) -> {
            BlockPos row = WorldSystem.find(p.server, NS + "locker");
            if (row == null || level != stage(p.server) || !row.closerToCenterThan(p.position(), 5)) {
                p.displayClientMessage(Component.literal("There is no locker here. They stand in the staff room, past the counter."), true);
                return true;
            }
            stack.consume(1, p);
            sound(level, p.position(), "sfx.open", 1);
            BlockSystem.loot(level, NS + "locker", p.getLuck() + 1).forEach(s -> give(p, s));
            if (level.random.nextInt(4) == 0) give(p, item(NS + "overtime", 2 + level.random.nextInt(5)));
            Fx.popup(level, p.getEyePosition().add(p.getLookAngle()), "CLICK", GOLD);
            return true;
        });
        Hooks.rule("night_shift", new Hooks.Rule() {
            @Override
            public void enter(ServerPlayer p) {
                if (of(p) == null && fresh(p)) p.sendSystemMessage(words("Right click the small time clock at the foot of the big clock to start a shift. You keep everything you own if you fall. The Watchman beside it explains the rest.", GOLD));
            }

            @Override
            public void tick(ServerPlayer p) {
                if (of(p) == null && p.getY() < 40) WorldSystem.warp(p, "night_shift");
                if (of(p) == null && p.tickCount % 200 == 40) board(p.serverLevel());
            }

            @Override
            public void second(ServerPlayer p) {
                if (of(p) == null && !memo(p).getBoolean("in")) handOut(p);
                NightNotes.trail(p);
            }
        });
        Hooks.onSignal((p, id, n) -> {
            if (id.equals(NS + "ask_tonight")) p.sendSystemMessage(words("Tonight: ", GOLD).append(words(Tonight.of(p.server).title + ". " + Tonight.of(p.server).text, 0xE8E0D0)));
            else if (id.startsWith(NS + "trail_")) memo(p).putString("trail", id.substring(NS.length()));
        });
    }

    /** Left over from a crash. A thief gives nothing back here: its owner has it already, from the note. */
    private static void leftover(Entity e) {
        if (e instanceof WkMob m) for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) m.returnLoot(p);
        e.discard();
    }

    private static void back(ServerPlayer p) {
        CompoundTag t = memo(p);
        if (p.hasDisconnected() || of(p) != null || !t.getBoolean("in")) return;
        ListTag held = t.getList("held", Tag.TAG_COMPOUND);
        t.remove("held");
        for (Tag s : held) give(p, ItemStack.parseOptional(p.registryAccess(), (CompoundTag) s));
        pay(p, t.getInt("owed"));
        home(p);
        p.sendSystemMessage(Component.literal("You wake up where you clocked in. The round went on without you."));
    }

    /** The board in the staff room: tonight, and the best shift so far. */
    private static void board(ServerLevel level) {
        BlockPos at = WorldSystem.find(level.getServer(), NS + "tonight");
        if (at == null || !level.isLoaded(at)) return;
        Vec3 v = Vec3.atCenterOf(at);
        Tonight t = Tonight.of(level.getServer());
        String best = Facts.get(level.getServer(), "night_shift:best_round");
        if (board != null && board.isAlive() && written.equals(t + best)) return;
        if (board != null) board.discard();
        written = t + best;
        MutableComponent c = words("TONIGHT\n", GOLD).append(words(t.title + "\n", 0xFFFFFF)).append(words(t.text + "\n\n", 0xC8C0B0));
        c.append(best.equals(Facts.UNKNOWN) ? words("Best shift: nobody yet", 0xC8C0B0) : words("Best shift: " + Facts.get(level.getServer(), "night_shift:best_name") + ", round " + best, 0x9AE07A));
        board = text(level, v, c, 1.1f, 190);
        // When its chunk comes back it counts as left over, and a new one is written. Otherwise two would hang there.
        LIVE.remove(board.getUUID());
    }

    private static Display.TextDisplay board;
    private static String written = "";

    // --- the empty frame ----------------------------------------------------------------------------------------------

    private static final List<String> WORLDS = List.of("buried_sun", "last_migration", "sleeping_kingdom", "bone_orchard", "borrowed_moon", "seventh_expedition", "false_heaven");

    /** Every world settled, whichever way, and either twenty rounds in one night or every large one beaten. */
    static boolean ready(ServerPlayer p) {
        for (String w : WORLDS) if (Facts.get(p.server, w + ":resolution").equals(Facts.UNKNOWN)) return false;
        if (Facts.get(p.server, "empty_throne:ending").equals(Facts.UNKNOWN)) return false;
        if (Keeper.of(p).sub("records").getDouble(NS + "deepest") >= 20) return true;
        CompoundTag wins = Keeper.of(p).sub("bosses");
        for (MobDef d : MobDef.ALL.values()) if (d.kind.equals("boss") && WORLDS.contains(d.ns) && !wins.contains(d.id)) return false;
        return true;
    }

    private static boolean frame(ServerPlayer p, ServerLevel level, BlockPos pos) {
        Vec3 v = Vec3.atCenterOf(pos);
        if (!ready(p)) {
            BlockSystem.note(p, "", "An empty frame. The label says: The first sheet. Rubbed out by the artist. Below it, in pencil: when every world is settled. And round twenty in one night, or all of the large ones.");
            sound(level, v, "sfx.paper", .7f);
            return true;
        }
        long now = level.getGameTime();
        if (memo(p).getLong("asked") + 200 < now) {
            memo(p).putLong("asked", now);
            BlockSystem.note(p, "", "The paper moves, as if it had breathed in. Touch it again.");
            Fx.popup(level, v.add(0, 1.4, 0), "...", 0xFFFFFF, 2);
            sound(level, v, "sfx.blank", .6f);
            return true;
        }
        List<ServerPlayer> crew = new ArrayList<>(List.of(p));
        for (ServerPlayer o : level.players()) if (o != p && o.distanceToSqr(v) < 100) crew.add(o);
        begin(crew, 25, true);
        return true;
    }

    // --- for the tests ------------------------------------------------------------------------------------------------

    public static boolean play(List<ServerPlayer> players, int round, boolean blank) {
        return begin(players, round, blank) != null;
    }

    public static boolean working(ServerPlayer p) {
        return of(p) != null;
    }

    public static int round(ServerPlayer p) {
        return of(p) == null ? 0 : of(p).round;
    }

    /** Straight on into a hall of this kind. An empty hall or boss is chosen by the run. */
    public static void jump(ServerPlayer p, String kind, String hall, String boss) {
        Run r = of(p);
        Kind k = Kind.valueOf(kind);
        r.round++;
        r.enter(new Offer(k, !hall.isEmpty() ? hall(hall) : switch (k) {
            case PUZZLE -> PUZZLE;
            case TREASURE -> VAULT;
            case SHOP -> SHOP;
            case REST -> TEA;
            case GAMBLE -> COIN;
            case EVENT -> PORTRAITS;
            case BOSS -> ARENAS.get(1);
            default -> r.pickHall();
        }, "", k == Kind.BOSS && boss.isEmpty() ? r.bosses(1).getFirst() : boss));
    }

    private static Hall hall(String build) {
        return java.util.stream.Stream.of(HALLS, ARENAS, List.of(PUZZLE, VAULT, SHOP, TEA, COIN, PORTRAITS)).flatMap(List::stream).filter(h -> h.build().equals(build)).findFirst().orElseThrow();
    }

    /** A mark of the hall somebody is in, the middle for "center". */
    public static Vec3 spot(ServerPlayer p, String mark) {
        Room room = of(p).room;
        return mark.equals("center") ? room.center : room.first(mark);
    }

    /** The light goes out in the middle, and comes back. */
    public static void crash(ServerPlayer p) {
        Run r = of(p);
        RUNS.remove(r);
        CombatSystem.GUEST.remove(p.getUUID());
        r.bar.removeAllPlayers();
        r.crew.clear();
        back(p);
        List.copyOf(r.room.mobs).forEach(NightShift::leftover);
        r.room.close();
    }

    public static List<String> halls() {
        return HALLS.stream().map(Hall::build).toList();
    }

    public static List<BlockPos> stands(ServerPlayer p) {
        return of(p) == null || of(p).room == null ? List.of() : of(p).room.stands.stream().map(s -> s.pos).toList();
    }

    public static void quit(ServerPlayer p) {
        if (of(p) != null) of(p).leave(p, "");
    }

    public static void win(ServerPlayer p) {
        of(p).room.dismiss();
        of(p).room.finish();
    }

    /** Where somebody is, "building" while a hall is built, "" when at home. */
    public static String status(ServerPlayer p) {
        Run r = of(p);
        if (r == null) return "";
        if (r.next != null || r.room == null) return "building";
        return r.round + " " + r.room.offer.kind + " " + r.room.offer.hall.build + " " + r.room.offer.boss + " creatures=" + r.room.mobs.size() + (r.room.done ? " done" : "") + " notes=" + r.notes(p).count() + " waves=" + r.room.waves + " " + r.room.mobs.stream().map(m -> m.contentId() + "/" + m.state() + "/" + (int) m.getHealth()).toList();
    }

    public static List<WkMob> foes(ServerPlayer p) {
        Run r = of(p);
        return r == null || r.next != null || r.room == null || r.notes(p).out ? List.of() : r.room.mobs.stream().filter(WkMob::isAlive).toList();
    }

    /** Everything but the fighting, at random: walks the puzzle, takes notes, opens a door. */
    public static void tend(ServerPlayer p) {
        Run r = of(p);
        if (r == null || r.next != null || r.room == null) return;
        if (r.room.puzzle != null && !r.room.done) {
            Vec3 v = r.room.puzzle.next(p);
            p.teleportTo(v.x, v.y, v.z);
            p.setOnGround(true);
        } else if (!r.room.fighting && r.room.age > 30) r.room.push(r.random.nextInt(3));
    }
}
