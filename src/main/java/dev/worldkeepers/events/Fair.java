package dev.worldkeepers.events;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.*;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Function;

/** The Nearly Fair: camps outside a town for half an hour, with four games, a stall and six people. It is scenery and people, never a block. */
public final class Fair extends Happening {
    public static final int PRICE = 2, TICKETS = 3, STAYS = 30 * EventsSystem.MINUTE;
    private static final String COIN = "worldkeepers:coin";
    private static final List<String> GAMES = List.of("gallery", "bell", "pots", "hats"), KEEPSAKES = List.of("tin_duck", "dorrit_ribbon", "third_cup", "straw_band");

    /** Two lines for a win and two for the other thing, per game. */
    private static final List<String[]> SAYS = List.of(
            new String[]{"Look at them all lying down.", "My ducks! Well shot.", "They saw you coming.", "The duck thanks you."},
            new String[]{"Oh, that is a lovely noise.", "She rang! Cover your ears, goose.", "Too keen. Wait for it.", "The bell is asleep. Try again."},
            new String[]{"You looked. Nobody looks.", "The bean says well done.", "So close. Well, one of three.", "It was under the other one. It usually is."},
            new String[]{"All my hats! Give them back!", "Did the wind help you? I did not pay it for that.", "The hats are fine, thank you.", "Read the flag!"});

    /** Where somebody stands, counted from the middle: u to the right of one who comes in, w further in. */
    record Stand(String who, int u, int w) {}

    static final List<Stand> STANDS = List.of(new Stand("events:tarbuck", -6, -5), new Stand("events:wendel", -9, 2), new Stand("events:dorrit", -6, 9),
            new Stand("events:fenn", 6, 9), new Stand("events:abe", 9, 2), new Stand("events:nutt", 0, 11));
    /** Whoever came to look. They stand in the lane between the tent and the stalls. */
    static final List<Stand> GUESTS = List.of(new Stand("events:visit_quill", 2, -9), new Stand("events:visit_moss", 3, 8), new Stand("events:visit_tuppy", -3, -4), new Stand("events:visit_olive", 1, 8),
            new Stand("events:visit_barnaby", -4, 6), new Stand("events:visit_alder", 3, -2), new Stand("events:visit_hesper", 6, 0), new Stand("events:visit_odd", -6, 1));

    /** face: from the middle to the way in. */
    record Spot(BlockPos mid, Direction face, String town) {}

    /** The tests have no Firstmark, so they lay out their own. */
    static Function<MinecraftServer, Spot> where = Fair::find;

    private final FairCamp camp = new FairCamp();
    private final Set<UUID> playing = new HashSet<>();

    Fair() {
        super("fair");
    }

    // ------------------------------------------------------------ packets

    public record Open(int game, long seed) implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(Worldkeepers.id("fair_open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.of((b, o) -> {
            b.writeVarInt(o.game);
            b.writeLong(o.seed);
        }, b -> new Open(b.readVarInt(), b.readLong()));

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    /** Everything the player did, see FairGames. */
    public record Played(int game, long seed, int[] in) implements CustomPacketPayload {
        public static final Type<Played> TYPE = new Type<>(Worldkeepers.id("fair_played"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Played> CODEC = StreamCodec.of((b, p) -> {
            b.writeVarInt(p.game);
            b.writeLong(p.seed);
            b.writeVarIntArray(p.in);
        }, b -> new Played(b.readVarInt(), b.readLong(), b.readVarIntArray(64)));

        @Override
        public Type<Played> type() {
            return TYPE;
        }
    }

    static void init() {
        PayloadTypeRegistry.playS2C().register(Open.TYPE, Open.CODEC);
        PayloadTypeRegistry.playC2S().register(Played.TYPE, Played.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Played.TYPE, (p, ctx) -> EventsSystem.FAIR.finish(ctx.player(), p.game, p.seed, p.in));
        // A game that was cut short by leaving is paid back.
        ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> {
            refund(h.player);
            // Whoever comes later has not heard the bell.
            if (EventsSystem.now(s) == EventsSystem.FAIR) EventsSystem.FAIR.hear(h.player, "where");
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((old, p, alive) -> refund(p));
        goods();
    }

    // ------------------------------------------------------------ coming and going

    @Override
    int pause() {
        return EventsSystem.HOUR * 2;
    }

    @Override
    boolean start(MinecraftServer s, CompoundTag t) {
        Spot spot = where.apply(s);
        if (spot == null) return false;
        t.putLong("at", spot.mid.asLong());
        t.putInt("face", spot.face.get2DDataValue());
        t.putString("town", spot.town);
        t.putLong("until", EventsSystem.clock(s) + STAYS);
        CompoundTag d = EventsSystem.data(s);
        d.putInt("fairs", d.getInt("fairs") + 1);
        t.putInt("visit", d.getInt("fairs"));
        for (List<Stand> all : List.of(STANDS, GUESTS)) for (Stand st : all) MobSystem.place(s.overworld(), st.who, stand(s.overworld(), spot, st.u, st.w));
        EventsSystem.cry(s, "THE NEARLY FAIR IS HERE! LOOK FOR THE FLAGS OUTSIDE " + spot.town.toUpperCase(Locale.ROOT) + ". GAMES, A STALL, A SMELL OF TOFFEE. IT STAYS HALF AN HOUR. THE WAY IS IN YOUR JOURNAL (J). NOT TODAY? TELL ME OR MAM TARBUCK.", true);
        return true;
    }

    static Spot spot(CompoundTag t) {
        return new Spot(BlockPos.of(t.getLong("at")), Direction.from2DDataValue(t.getInt("face")), t.getString("town"));
    }

    /** The column of a place in the camp, on whatever ground is there. */
    static BlockPos stand(ServerLevel level, Spot spot, int u, int w) {
        BlockPos p = spot.mid.relative(spot.face.getClockWise(), -u).relative(spot.face, -w);
        return ground(level, p.getX(), p.getZ());
    }

    static BlockPos ground(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
    }

    @Override
    void tick(MinecraftServer s, CompoundTag t) {
        long left = t.getLong("until") - EventsSystem.clock(s);
        // Nobody has the tent pulled from over a game, unless it takes all evening.
        if (left <= 0 && (left < -2 * EventsSystem.MINUTE || playing.stream().allMatch(id -> s.getPlayerList().getPlayer(id) == null))) {
            EventsSystem.cry(s, "THE FAIR HAS PACKED UP AND GONE. IT LEFT ONE TENT PEG AND CAME BACK FOR IT. KEEP YOUR TICKETS.", false);
            EventsSystem.done(s);
            return;
        }
        if (left == 5 * EventsSystem.MINUTE) EventsSystem.cry(s, "THE FAIR IS STARTING TO FOLD THINGS. FIVE MINUTES, OR WHAT PASSES FOR FIVE MINUTES WITH THEM.", false);
        camp.tick(s.overworld(), spot(t));
    }

    @Override
    void clear(MinecraftServer s, CompoundTag t) {
        camp.drop();
        playing.clear();
        for (List<Stand> all : List.of(STANDS, GUESTS)) for (Stand st : all) MobSystem.remove(s, st.who);
        s.getPlayerList().getPlayers().forEach(Fair::refund);
    }

    @Override
    void forget() {
        camp.forget();
        playing.clear();
    }

    @Override
    JsonObject page(ServerPlayer p, CompoundTag t) {
        Spot spot = spot(t);
        CompoundTag mine = Keeper.of(p).sub("fair");
        int won = 0;
        for (String g : GAMES) if (mine.getInt("won_" + g) == t.getInt("visit")) won++;
        long minutes = Math.max(1, (t.getLong("until") - EventsSystem.clock(p.server)) / EventsSystem.MINUTE);
        return EventsSystem.page("fair", "The Nearly Fair", "firstmark", "Outside " + spot.town + " for " + minutes + " more " + (minutes == 1 ? "minute" : "minutes") + ". Four games. The first win in each gives you something nobody sells.",
                "Mam Tarbuck",
                EventsSystem.step("games", "Win all four games in one visit, if you like", "Right click the person at a stall to play. A go costs two Copper Marks, a win gives three tickets. Mam Tarbuck swaps tickets for steel and other prizes.", won, GAMES.size(), spot.mid, "firstmark"));
    }

    void hear(ServerPlayer p, String what) {
        MinecraftServer s = p.server;
        if (EventsSystem.now(s) != this) return;
        CompoundTag t = EventsSystem.tag(s, this);
        if (what.equals("where")) {
            BlockPos at = spot(t).mid;
            EventsSystem.whisper(p, "THE FAIR: OUTSIDE " + spot(t).town.toUpperCase(Locale.ROOT) + ", AROUND " + at.getX() + " / " + at.getZ() + ". THE WAY IS IN YOUR JOURNAL (J).");
        } else if (what.equals("fair_no")) {
            if (playing.stream().anyMatch(id -> !id.equals(p.getUUID()) && s.getPlayerList().getPlayer(id) != null)) {
                EventsSystem.whisper(p, "NOT YET. SOMEBODY IS IN THE MIDDLE OF A GAME. ASK AGAIN IN A MINUTE.");
                return;
            }
            EventsSystem.cry(s, "THE FAIR HAS BEEN ASKED TO MOVE ON. MAM TARBUCK SAYS THEY WERE NEARLY LEAVING ANYWAY.", false);
            EventsSystem.done(s);
        } else if (what.startsWith("fair_")) {
            int game = GAMES.indexOf(what.substring(5));
            if (game >= 0) play(p, game);
        }
    }

    // ------------------------------------------------------------ the games

    boolean play(ServerPlayer p, int game) {
        MinecraftServer s = p.server;
        if (EventsSystem.now(s) != this) return false;
        refund(p);
        CompoundTag mine = Keeper.of(p).sub("fair");
        int price = p.getAbilities().instabuild ? 0 : PRICE;
        if (p.getInventory().countItem(Stage.item(COIN).getItem()) < price) {
            p.displayClientMessage(Component.literal("A go costs two Copper Marks. You have " + p.getInventory().countItem(Stage.item(COIN).getItem()) + ".").withStyle(ChatFormatting.GOLD), true);
            Fx.sound(p.level(), p.position(), Sounds.get("sfx.deny"), .8f, 1);
            return false;
        }
        take(p, COIN, price);
        long seed = p.getRandom().nextLong();
        mine.putInt("game", game + 1);
        mine.putLong("seed", seed);
        mine.putInt("paid", price);
        playing.add(p.getUUID());
        // The talk that asked for this closes first.
        Sched.in(2, () -> {
            if (mine.getInt("game") == game + 1 && mine.getLong("seed") == seed) Fx.send(p, new Open(game, seed));
        });
        return true;
    }

    private static void refund(ServerPlayer p) {
        CompoundTag mine = Keeper.of(p).sub("fair");
        EventsSystem.FAIR.playing.remove(p.getUUID());
        if (mine.getInt("game") == 0) return;
        mine.remove("game");
        if (mine.getInt("paid") > 0) StorySystem.give(p, StorySystem.stack(COIN + "*" + mine.getInt("paid")));
    }

    private static void take(ServerPlayer p, String id, int n) {
        var type = Stage.item(id).getItem();
        if (n > 0) p.getInventory().clearOrCountMatchingItems(x -> x.is(type), n, p.inventoryMenu.getCraftSlots());
        p.containerMenu.broadcastChanges();
    }

    /** Judges one game, once. True if it was won and paid. */
    boolean finish(ServerPlayer p, int game, long seed, int[] in) {
        MinecraftServer s = p.server;
        CompoundTag mine = Keeper.of(p).sub("fair");
        if (game < 0 || game >= GAMES.size() || mine.getInt("game") != game + 1 || mine.getLong("seed") != seed) return false;
        if (in.length == 0) {
            refund(p);
            p.displayClientMessage(Component.literal("You did not play. Your marks are back.").withStyle(ChatFormatting.GOLD), true);
            return false;
        }
        mine.remove("game");
        playing.remove(p.getUUID());
        ServerLevel level = p.serverLevel();
        boolean won = FairGames.won(game, seed, in);
        Stand st = STANDS.get(game + 1);
        WkMob keeper = MobSystem.find(s.overworld(), st.who);
        if (keeper != null) keeper.say(SAYS.get(game)[(won ? 0 : 2) + p.getRandom().nextInt(2)]);
        CompoundTag t = EventsSystem.tag(s, this);
        Vec3 at = EventsSystem.now(s) == this ? Vec3.atBottomCenterOf(stand(s.overworld(), spot(t), st.u, st.w)) : p.position();
        if (!won) {
            Fx.sound(level, at, Sounds.get(game == FairGames.BELL ? "sfx.thud" : "sfx.boing"), 1, .8f);
            Fx.popup(level, at.add(0, 2.4, 0), List.of("MISSED", "CLUNK", "EMPTY", "PLOP").get(game), 0xC8C4B8, 1);
            return false;
        }
        Fx.popup(level, at.add(0, 2.4, 0), List.of("QUACK!", "BONG!", "THERE IT IS!", "HATS OFF!").get(game), 0xE8B84A, 1.6f);
        Fx.sound(level, at, Sounds.get(game == FairGames.BELL ? "sfx.bell" : "sfx.collect"), 1.2f, 1);
        level.sendParticles(ParticleTypes.FIREWORK, at.x, at.y + 3, at.z, 30, .3, .3, .3, .12);
        StorySystem.give(p, StorySystem.stack("events:fair_ticket*" + TICKETS));
        int visit = EventsSystem.now(s) == this ? t.getInt("visit") : -1;
        mine.putInt("won_" + GAMES.get(game), visit);
        Keeper k = Keeper.of(p);
        if (!mine.getBoolean("first_" + GAMES.get(game))) {
            boolean any = GAMES.stream().anyMatch(g -> mine.getBoolean("first_" + g));
            mine.putBoolean("first_" + GAMES.get(game), true);
            ItemStack keepsake = Stage.item(KEEPSAKES.get(game));
            p.sendSystemMessage(Component.literal("For your first win here: " + keepsake.getHoverName().getString() + "." + (any ? "" : " And three tickets. Mam Tarbuck swaps them for prizes.")).withStyle(ChatFormatting.GOLD));
            StorySystem.give(p, keepsake);
            Feats.count(p, "events:fairground", 1);
        }
        if (GAMES.stream().allMatch(g -> mine.getInt("won_" + g) == visit) && !k.flag("events:fair_champion")) {
            k.flag("events:fair_champion", true);
            StorySystem.give(p, Stage.item("the_last_peg"));
            Feats.earn(p, "events:all_four");
            Fx.title(p, Component.literal("All four"), Component.literal("Mam Tarbuck is looking for something to give you"), 10, 60, 20);
            EventsSystem.whisper(p, "ALL FOUR! MAM TARBUCK GAVE YOU THE ONLY THING THE FAIR EVER FINISHED. SHE IS A BIT UPSET ABOUT IT.");
        }
        k.sync();
        return true;
    }

    // ------------------------------------------------------------ for the tests and the cameras

    /** Camps around this place, or outside the towns again. */
    public static void lay(BlockPos mid) {
        where = mid == null ? Fair::find : s -> new Spot(mid, Direction.SOUTH, "Firstmark");
    }

    public static boolean go(ServerPlayer p, int game) {
        return EventsSystem.FAIR.play(p, game);
    }

    public static boolean result(ServerPlayer p, int game, long seed, int[] in) {
        return EventsSystem.FAIR.finish(p, game, seed, in);
    }

    // ------------------------------------------------------------ what one takes home

    private static void goods() {
        Hooks.use("events:quack", (p, level, pos, s) -> {
            Fx.sound(level, pos == null ? p.position() : Vec3.atCenterOf(pos), Sounds.get("sfx.squeak"), 1, 1.3f);
            return true;
        });
        Hooks.use("events:balloon", (p, level, pos, s) -> {
            s.shrink(1);
            p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 50, 1));
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0));
            Fx.sound(level, p.position(), Sounds.get("sfx.slide_up"), 1, 1);
            return true;
        });
        Hooks.use("events:throw_ball", (p, level, pos, s) -> {
            Snowball ball = new Snowball(level, p);
            ball.setItem(s.copyWithCount(1));
            ball.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 1.5f, .5f);
            level.addFreshEntity(ball);
            s.shrink(1);
            Fx.sound(level, p.position(), Sounds.get("sfx.whoosh"), .8f, 1.2f);
            return true;
        });
        Hooks.use("events:sparkler", (p, level, pos, s) -> {
            s.shrink(1);
            Vec3 up = p.position().add(p.getLookAngle().scale(1.5)).add(0, 2.5, 0);
            Fx.sphere(level, ParticleTypes.FIREWORK, up, 1.4, 50);
            Fx.sphere(level, ParticleTypes.WAX_ON, up, 2.2, 30);
            Fx.sound(level, up, Sounds.get("sfx.pop"), 1.5f, 1.4f);
            return true;
        });
        Hooks.use("events:stall_bell", (p, level, pos, s) -> {
            if (p.getCooldowns().isOnCooldown(s.getItem())) return true;
            p.getCooldowns().addCooldown(s.getItem(), 400);
            Fx.sound(level, p.position(), Sounds.get("sfx.bell_small"), 1.5f, 1);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(16), x -> x instanceof Monster || x instanceof WkMob m && !(m instanceof dev.worldkeepers.mob.WkNpc) && Hooks.mayHurt(p, x)))
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120));
            return true;
        });
        Hooks.use("events:music_box", (p, level, pos, s) -> {
            // It is a block: what lies in the hand is a sword, and has nothing to do with it.
            var organ = Stage.item("music_box").getItem();
            if (p.getCooldowns().isOnCooldown(organ)) return true;
            p.getCooldowns().addCooldown(organ, 200);
            Vec3 at = pos == null ? p.position() : Vec3.atCenterOf(pos);
            Sched.repeat(FairCamp.TUNE.length, 5, i -> FairCamp.note(level, at, i, .4f));
            return true;
        });
        Hooks.use("events:fortune", (p, level, pos, s) -> {
            s.shrink(1);
            List<String> said = List.of("You will find something you were sitting on.", "A goose has plans. They are not about you.", "Somebody is keeping your plate warm.",
                    "Do not lend the second bucket.", "The next door you try was never locked.", "This slip is only half finished. So is your luck, so there is plenty left.");
            p.sendSystemMessage(Component.literal(said.get(p.getRandom().nextInt(said.size()))).withStyle(ChatFormatting.ITALIC, ChatFormatting.GOLD));
            Fx.sound(level, p.position(), Sounds.get("sfx.paper_tear"), 1, 1);
            return true;
        });
        Relic.add("events:the_last_peg", new Power() {
            @Override
            public boolean skill(ServerPlayer p, ItemStack s) {
                Vec3 at = Blows.ground(p, Blows.spot(p, 10));
                Vis.disc(p.serverLevel(), at.add(0, .06, 0), 4, 0xE8B84A, 20);
                Blows.say(p, at.add(0, 3, 0), "DING!", 0xE8B84A, 2);
                Fx.sound(p.level(), at, Sounds.get("sfx.bell"), 1.5f, 1.3f);
                for (LivingEntity e : Blows.around(p, at, 4)) {
                    Blows.hurt(p, e, Blows.power(s) * 2);
                    Blows.push(e, new Vec3(0, .9, 0));
                    Blows.stun(e, 20);
                }
                return true;
            }
        });
    }

    // ------------------------------------------------------------ where it camps

    private static Spot find(MinecraftServer s) {
        ServerLevel level = s.overworld();
        List<Spot> may = new ArrayList<>();
        BlockPos mid = WorldSystem.find(s, "firstmark:first_stone");
        if (mid != null) for (String g : List.of("outside_marker", "outside_west", "outside_reed")) {
            BlockPos gate = WorldSystem.find(s, "firstmark:" + g);
            if (gate == null) continue;
            Vec3 out = new Vec3(gate.getX() - mid.getX(), 0, gate.getZ() - mid.getZ()).normalize();
            for (int d = 26; d <= 86; d += 10) for (int side = -40; side <= 40; side += 20)
                may.add(new Spot(BlockPos.containing(gate.getX() + out.x * d - out.z * side, 0, gate.getZ() + out.z * d + out.x * side), Direction.getNearest(-out.x, 0, -out.z), "Firstmark"));
        }
        List<Spot> village = new ArrayList<>();
        BlockPos nether = WorldSystem.find(s, "firstmark:nethercote");
        if (nether != null) for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 8, far = 44 + i / 16 * 14;
            village.add(new Spot(nether.offset((int) (Math.cos(a) * far), 0, (int) (Math.sin(a) * far)), Direction.getNearest(-Math.cos(a), 0, -Math.sin(a)), "Nethercote"));
        }
        // Every third time they go to the village first. Where nobody is, nothing is loaded, and then the other place will do.
        boolean third = EventsSystem.data(s).getInt("fairs") % 3 == 2;
        for (List<Spot> all : third ? List.of(village, may) : List.of(may, village)) {
            Spot best = null;
            int bad = 41;
            for (Spot x : all) {
                if (!ready(level, x)) continue;
                int score = rough(level, x);
                if (score >= bad) continue;
                best = x;
                bad = score;
                if (bad <= 1) break;
            }
            if (best != null) return new Spot(ground(level, best.mid.getX(), best.mid.getZ()), best.face, best.town);
        }
        return null;
    }

    /** Only ground that is loaded anyway: walking over the rest would stop the whole server. Without any, the fair tries again a minute later. */
    private static boolean ready(ServerLevel level, Spot spot) {
        for (int u = -10; u <= 10; u += 5) for (int w = -19; w <= 11; w += 5) {
            BlockPos p = spot.mid.relative(spot.face.getClockWise(), -u).relative(spot.face, -w);
            if (level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) == null) return false;
        }
        return true;
    }

    /** How badly a place suits tents: hills, water, buildings and anything that does not look like it grew there. */
    private static int rough(ServerLevel level, Spot spot) {
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE, bad = 0;
        for (int u = -10; u <= 10; u += 5) for (int w = -19; w <= 11; w += 5) {
            BlockPos g = stand(level, spot, u, w);
            low = Math.min(low, g.getY());
            high = Math.max(high, g.getY());
            BlockState under = level.getBlockState(g.below());
            if (!under.getFluidState().isEmpty()) bad += 4;
            else if (under.hasBlockEntity() || !natural(under)) bad += 1;
            if (WorldSystem.siteAt(level, g, 2) != null) bad += 4;
        }
        return high - low + bad;
    }

    private static boolean natural(BlockState b) {
        return b.is(BlockTags.DIRT) || b.is(BlockTags.SAND) || b.is(BlockTags.BASE_STONE_OVERWORLD) || b.is(Blocks.GRAVEL) || b.is(Blocks.DIRT_PATH) || b.is(Blocks.SNOW_BLOCK);
    }
}
