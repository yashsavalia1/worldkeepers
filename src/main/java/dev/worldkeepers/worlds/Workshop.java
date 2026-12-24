package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.block.BlockSystem;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundOpenBookPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.*;
import java.util.function.Predicate;

/** Finish: everything half done needs one more part. Also Jot, the bridges between the isles, and what makes the island a home. */
final class Workshop {
    private static final String NS = "workshop";
    private static final ParticleOptions BLUE = new DustParticleOptions(new Vector3f(.31f, .61f, .88f), 1f), GOLD = new DustParticleOptions(new Vector3f(1f, .83f, .35f), 1.2f);
    /** Isle to the world that finishes it. The first one needs only a plant. */
    private static final Map<String, String> ISLES = new LinkedHashMap<>();
    /** Where each bridge starts: site to neighbour. */
    private static final Map<String, String> BRIDGES = new LinkedHashMap<>();
    /** The fact of each bridge. Written out, since the story test looks for whole names. */
    private static final List<String> BUILT = List.of("workshop:bridge_isle_wet", "workshop:bridge_isle_cold", "workshop:bridge_isle_road", "workshop:bridge_isle_night", "workshop:bridge_isle_bone", "workshop:bridge_isle_tide", "workshop:bridge_isle_proof",
            "workshop:bridge_yard", "workshop:bridge_shelf", "workshop:bridge_scaffold", "workshop:bridge_kiln", "workshop:bridge_easel", "workshop:bridge_sheet");
    private static final Map<String, Gap> GAPS = new HashMap<>();
    private static final Map<String, Gap> CREATURES = new HashMap<>();
    private static final Map<String, String> TAPS = Map.of("wet", "raincress", "cold", "kiln_coal", "road", "waywool", "night", "moth_silk", "bone", "rib_apple", "tide", "tide_salt", "proof", "tack_scrap");
    private static final Map<UUID, Vec3> SAFE = new HashMap<>();
    private static final int WISH_DAYS = 3, REACH = 48;
    private static final Map<UUID, Lot> LOTS = new HashMap<>();
    private static UUID jotLikes;

    /** what: the part in words, done: the block or creature it turns into. */
    private record Gap(String what, String done, String word, Predicate<ItemStack> fits) {}

    /** who: a fact that must be known, or empty. */
    private record Wish(String who, String fact, String text, String item, int n, String reward) {}

    private static final List<Wish> WISHES = List.of(
            new Wish("LEAKS WHEN SAD", "", "something green to look at while pouring", "workshop:raincress", 8, "workshop:cupmoss_tea*4"),
            new Wish("SPARE", "", "flour. One lays for two, but one bakes for ten", "minecraft:wheat", 16, "workshop:salted_scone*8"),
            new Wish("HUFF", "", "the good coal, not the coal for visitors", "minecraft:coal", 24, "workshop:tacksteel*4"),
            new Wish("TALL ORDER", "", "paper. It is for a list of the lists", "minecraft:paper", 12, "workshop:blank_tag*2"),
            new Wish("HALF PAST", "", "a bit of gold, to feel the hour with", "minecraft:gold_ingot", 3, "workshop:last_part*3"),
            new Wish("Jot", "", "(a drawing of twelve sticks of chalk)", "worldkeepers:chalk_stick", 12, "workshop:last_part*3"),
            new Wish("Wilf", "isle_wet", "twine. Half the parcels arrive as contents", "minecraft:string", 16, "minecraft:emerald*4"),
            new Wish("Lodd", "isle_cold", "clay for the pipes. They tick. They should hum", "minecraft:clay_ball", 16, "workshop:kiln_coal*12"),
            new Wish("Ottoline", "isle_road", "leather, for a strap that has been nearly through for years", "minecraft:leather", 6, "workshop:waywool*12"),
            new Wish("Barnaby", "isle_night", "wool. White, if it is not too much to ask", "minecraft:white_wool", 8, "workshop:moth_silk*8"),
            new Wish("Vetch", "isle_bone", "bone meal, and no questions", "minecraft:bone_meal", 24, "workshop:rib_apple*10"),
            new Wish("Ines", "isle_tide", "iron. The rope has started to look at me", "minecraft:iron_ingot", 10, "workshop:tide_salt*12"),
            new Wish("Tib", "isle_proof", "more copper. The last lot worked, which was no help", "minecraft:copper_ingot", 16, "workshop:tacksteel*6"));

    private Workshop() {}

    static void init() {
        ISLES.put("wet", "firstmark");
        ISLES.put("cold", "buried_sun");
        ISLES.put("road", "last_migration");
        ISLES.put("night", "sleeping_kingdom");
        ISLES.put("bone", "bone_orchard");
        ISLES.put("tide", "borrowed_moon");
        ISLES.put("proof", "seventh_expedition");
        ISLES.keySet().forEach(k -> BRIDGES.put("isle_" + k, "home"));
        BRIDGES.put("yard", "home");
        BRIDGES.put("shelf", "isle_proof");
        BRIDGES.put("scaffold", "isle_bone");
        BRIDGES.put("kiln", "isle_road");
        BRIDGES.put("easel", "isle_tide");
        BRIDGES.put("sheet", "yard");

        Predicate<ItemStack> plank = s -> s.is(ItemTags.PLANKS) || is(s, "pine_board");
        GAPS.put("gap_plank", new Gap("a plank", "pine_board", "KNOCK!", plank));
        GAPS.put("gap_handle", new Gap("a pump handle", "pump_done", "GLUG!", s -> is(s, "pump_handle")));
        GAPS.put("gap_door", new Gap("a stove door", "stove_done", "CLANK!", s -> is(s, "stove_door")));
        GAPS.put("gap_hook", new Gap("a crane hook", "crane_done", "HOOKED!", s -> is(s, "crane_hook") || is(s, "last_part")));
        GAPS.put("gap_cord", new Gap("a catapult cord", "catapult_done", "TWANG!", s -> is(s, "catapult_cord") || is(s, "last_part")));
        GAPS.put("gap_valve", new Gap("a brass valve", "pump_done", "HISSSS!", s -> is(s, "brass_valve") || is(s, "last_part")));
        GAPS.put("gap_wheel", new Gap("a wheel, or a rope. Both fit", "pine_heartwood", "DONE!", s -> is(s, "cart_wheel") || is(s, "long_rope")));
        CREATURES.put("trestle", new Gap("a plank", "table", "TABLE!", plank));
        CREATURES.put("gluepot", new Gap("a lid", "quiet_pot", "CLUNK!", s -> is(s, "pot_lid")));
        CREATURES.put("snapline", new Gap("a peg", "washing_line", "PEGGED!", s -> is(s, "peg")));
        CREATURES.put("kiln_mite", new Gap("fire", "good_jar", "BAKED!", s -> is(s, "kiln_coal") || s.is(Items.FLINT_AND_STEEL) || s.is(Items.TORCH) || s.is(Items.FIRE_CHARGE)));
        CREATURES.put("blunt", new Gap("a whetstone", "carver", "SHARP!", s -> is(s, "whetstone")));

        Hooks.use("workshop:finish", Workshop::finish);
        BlockSystem.TAKES.put("workshop:finish", (state, stack) -> GAPS.containsKey(path(state)) && GAPS.get(path(state)).fits.test(stack));
        BlockSystem.TAKES.put("workshop:heart", (state, stack) -> path(state).equals("heart_wet") && starts(stack));
        Hooks.use("workshop:heart", Workshop::heart);
        Hooks.use("workshop:forge", Workshop::forge);
        Hooks.use("workshop:drafting", (p, level, pos, stack) -> drafting(p));
        Hooks.use("workshop:guest_book", (p, level, pos, stack) -> guestBook(p));
        Hooks.use("workshop:wish", (p, level, pos, stack) -> wish(p));
        Hooks.use("workshop:bed", Workshop::bed);
        Hooks.use("workshop:table", Workshop::table);
        Hooks.use("workshop:proving", (p, level, pos, stack) -> proving(p, level, pos));
        Hooks.use("workshop:tap", (p, level, pos, stack) -> tap(p, level, pos));
        Hooks.use("workshop:loupe", (p, level, pos, stack) -> loupe(p, level, 24, true));
        Hooks.use("workshop:kite", (p, level, pos, stack) -> kite(p, level, stack));
        Hooks.use("workshop:gate_key", (p, level, pos, stack) -> {
            if (p.getCooldowns().isOnCooldown(stack.getItem())) return true;
            p.getCooldowns().addCooldown(stack.getItem(), 600);
            Fx.sound(level, p.position(), Sounds.get("sfx.gate_open"), 1, 1);
            WorldSystem.warp(p, NS);
            return true;
        });
        Hooks.use("workshop:stove", (p, level, pos, stack) -> {
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
            say(p, "The kettle is on. The kettle is always on, now.");
            return true;
        });
        Hooks.use("workshop:dusty", (p, level, pos, stack) -> {
            say(p, "Dust, forty years deep. One clean patch, the shape of a satchel.");
            Hooks.signal(p, "workshop:dusty");
            return true;
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!(player instanceof ServerPlayer p) || !(entity instanceof WkMob mob) || !mob.isAlive() || !mob.contentId().startsWith("workshop:")) return InteractionResult.PASS;
            Gap gap = CREATURES.get(path(mob));
            if (gap == null) return InteractionResult.PASS;
            ItemStack stack = p.getItemInHand(hand);
            if (pay(p, stack, gap) == null) {
                if (hand == InteractionHand.MAIN_HAND && !gap.fits.test(p.getOffhandItem())) say(p, "Missing: " + gap.what + ".");
                return InteractionResult.PASS;
            }
            replace((ServerLevel) world, mob, gap.done, gap.word, p);
            return InteractionResult.SUCCESS;
        });
        Hooks.attack("workshop:haul", (mob, target, json, tick) -> haul(mob, target, tick));
        effects();
        Facts.onChange((server, key, old, now) -> {
            if (!key.startsWith("workshop:isle_") || !now.equals("done")) return;
            List<String> done = ISLES.keySet().stream().filter(k -> done(server, k)).toList();
            Facts.set(server, "workshop:isles", String.join(",", done));
            Facts.set(server, "workshop:isles_n", String.valueOf(done.size()));
        });
        Hooks.onSignal((p, id, count) -> {
            if (!id.startsWith("boss:")) return;
            String boss = id.substring(5);
            JsonObject json = Content.get("mobs", boss);
            if (json == null || !Content.str(json, "kind", "").equals("boss")) return;
            if (boss.equals("workshop:nearly")) resetMachines(p.server);
            Home home = Home.of(p.server);
            ListTag won = home.tag.getList("trophies", 8);
            if (won.stream().anyMatch(t -> t.getAsString().startsWith(boss + "|"))) return;
            won.add(StringTag.valueOf(boss + "|" + p.getGameProfile().getName() + ", day " + (day(p.server) + 1)));
            home.tag.put("trophies", won);
            home.setDirty();
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            LOTS.clear();
            SAFE.clear();
        });
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> {
            round(h.player);
            lost(h.player);
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e instanceof WkMob m && m.getTags().contains("proving") && LOTS.values().stream().noneMatch(l -> l.mobs.stream().anyMatch(o -> o.getUUID().equals(m.getUUID())))) level.getServer().execute(m::discard);
        });
        for (String step : List.of("settle", "settle_2", "settle_3")) {
            Hooks.STEPS.put("workshop:first_heat " + step, p -> "(" + Math.min(2, number(p.server, "worldkeepers:resolved_act1")) + " of 2 done)");
            Hooks.STEPS.put("workshop:farther_out " + step, p -> "(" + Math.min(2, number(p.server, "worldkeepers:resolved_act2")) + " of 2 done)");
        }
        Hooks.onSignal((p, id, count) -> {
            if (!id.startsWith("craft:") || !quest(p, "first_heat").contains("step:work")) return;
            Item made = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id.substring(6)));
            if (made instanceof dev.worldkeepers.combat.Weapon || made instanceof dev.worldkeepers.combat.Armour.Piece) Hooks.signal(p, "workshop:forged");
        });
        dev.worldkeepers.story.Quests.DETOUR.put(NS, Workshop::detour);
        Hooks.rule(NS, new Rule());
        WorkshopExtra.init();
    }

    /** The way to an isle begins at its bridge for as long as planks are missing there. In one's own room it leads to the plans. */
    private static GlobalPos detour(ServerPlayer p, GlobalPos there) {
        boolean inside = Worldkeepers.ns(p.level()).equals(NS);
        if (inside && p.getX() > 4000) {
            if (!there.pos().equals(WorldSystem.find(p.server, "workshop:name_door"))) return there;
            Block plans = BuiltInRegistries.BLOCK.get(ours("room_table"));
            return BlockPos.findClosestMatch(p.blockPosition(), 16, 6, b -> p.level().getBlockState(b).is(plans)).map(b -> GlobalPos.of(there.dimension(), b)).orElse(there);
        }
        CompoundTag all = Home.of(p.server).sub("bridges");
        String here = inside ? isle(p.server, p.blockPosition()) : "home";
        GlobalPos first = there;
        for (String k = isle(p.server, there.pos()); !k.equals("home") && !k.equals(here); k = BRIDGES.get(k)) {
            if (!all.contains(k) || !Facts.get(p.server, built(k)).equals(Facts.UNKNOWN)) continue;
            int[] b = all.getIntArray(k);
            // The middle one of the three gaps.
            first = GlobalPos.of(there.dimension(), point(new BlockPos(b[0], b[1], b[2]), new BlockPos(b[3], b[4], b[5]), 5).above());
        }
        return first;
    }

    /** The site whose middle is nearest, "home" for the house. */
    private static String isle(MinecraftServer server, BlockPos pos) {
        String best = "home";
        double least = Double.MAX_VALUE;
        for (String k : java.util.stream.Stream.concat(java.util.stream.Stream.of("home"), BRIDGES.keySet().stream()).toList()) {
            WorldSystem.Site s = WorldSystem.site(server, NS + ":" + k);
            if (s == null) continue;
            double d = Math.hypot(s.center().getX() - pos.getX(), s.center().getZ() - pos.getZ());
            if (d >= least) continue;
            least = d;
            best = k;
        }
        return best;
    }

    // --- finishing ---------------------------------------------------------------------------------------------------

    private static boolean finish(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        if (pos == null) return false;
        BlockState state = level.getBlockState(pos);
        String id = path(state);
        Gap gap = GAPS.get(id);
        if (gap == null) return false;
        if (id.equals("gap_hook") || id.equals("gap_cord") || id.equals("gap_valve")) {
            WkMob nearly = MobSystem.find(level, "workshop:nearly");
            if (nearly != null && waiting(nearly) && nearly.distanceToSqr(pos.getCenter()) < 4900) return say(p, "It will work once, and only once. Wait until NEARLY is up.");
        }
        String part = pay(p, stack, gap);
        if (part == null) {
            say(p, "Missing: " + gap.what + "." + switch (id) {
                case "gap_handle", "gap_door" -> " It lies on the floor of the forge hall, near HUFF.";
                case "gap_hook", "gap_cord", "gap_valve" -> " A Last Part will do too.";
                default -> "";
            });
            Fx.sound(level, pos.getCenter(), Sounds.get("sfx.deny"), .6f, 1);
            return true;
        }
        Block done = BuiltInRegistries.BLOCK.get(ours(gap.done));
        List<BlockPos> row = connected(level, pos, state.getBlock());
        for (BlockPos b : row) level.setBlock(b, done.withPropertiesOf(level.getBlockState(b)), 3);
        celebrate(p, level, pos.getCenter(), gap.word);
        switch (id) {
            case "gap_plank" -> plankPlaced(p, level, pos);
            case "gap_handle" -> {
                Hooks.signal(p, "workshop:pump");
                level.sendParticles(ParticleTypes.SPLASH, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 60, .5, .4, .5, .1);
            }
            case "gap_door" -> Hooks.signal(p, "workshop:stove");
            case "gap_wheel" -> {
                give(p, part.equals("long_rope") ? "workshop:last_part*4" : "workshop:tacksteel*4");
                say(p, part.equals("long_rope") ? "A ferry. It pulls up something shiny." : "A mill. It grinds out something useful.");
            }
            default -> machine(p, level, pos, id);
        }
        if (!id.equals("gap_plank")) give(p, "workshop:last_part*1");
        return true;
    }

    /** Takes one part, from the hand or the bag, and none when somebody is on a roll. The path of what was taken, or null. */
    private static String pay(ServerPlayer p, ItemStack held, Gap gap) {
        // The real part before a Last Part, the hand before the bag.
        ItemStack part = java.util.stream.Stream.concat(java.util.stream.Stream.of(held), p.getInventory().items.stream()).filter(s -> !s.isEmpty() && gap.fits.test(s))
                .min(java.util.Comparator.comparing(s -> is(s, "last_part"))).orElse(ItemStack.EMPTY);
        if (!part.isEmpty()) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(part.getItem());
            if (part.isDamageableItem()) part.hurtAndBreak(1, p, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
            else if (!p.hasInfiniteMaterials()) spend(p, part);
            roll(p, 34);
            return id.getPath();
        }
        if (roll(p) < 100 || !held.isEmpty() && !is(held, "loupe")) return null;
        Keeper.of(p).tag().putFloat("roll", 0);
        say(p, "You are on a roll. The right part was in your pocket all along.");
        return "";
    }

    /** Handed over, so it does not count as lost. */
    private static void spend(ServerPlayer p, ItemStack stack) {
        Hooks.run(p, List.of("take:" + BuiltInRegistries.ITEM.getKey(stack.getItem()) + "*1"));
    }

    /** Not fighting anybody: nobody woke it, or it has won. */
    private static boolean waiting(WkMob boss) {
        return boss.getTarget() == null && boss.getHealth() >= boss.getMaxHealth();
    }

    private static float roll(ServerPlayer p) {
        return Keeper.of(p).tag().getFloat("roll");
    }

    private static void roll(ServerPlayer p, float by) {
        Keeper.of(p).tag().putFloat("roll", Math.clamp(roll(p) + by, 0, 100));
        if (by > 0 && roll(p) >= 100) say(p, "On a roll! The next thing you finish with an empty hand or the loupe needs no part.");
    }

    private static void celebrate(ServerPlayer p, ServerLevel level, Vec3 at, String word) {
        Fx.popup(level, at.add(0, 1, 0), word, 0xFFD45A, 1.2f);
        Fx.sound(level, at, Sounds.get("sfx.knock"), 1, 1);
        Sched.in(4, () -> Fx.sound(level, at, Sounds.get("sfx.ding"), 1, 1));
        Fx.sphere(level, GOLD, at, 1.2, 28);
        p.swing(InteractionHand.MAIN_HAND, true);
    }

    private static List<BlockPos> connected(ServerLevel level, BlockPos start, Block block) {
        List<BlockPos> out = new ArrayList<>(List.of(start.immutable()));
        for (int i = 0; i < out.size() && out.size() < 9; i++) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = out.get(i).relative(d);
                if (!out.contains(n) && level.getBlockState(n).is(block)) out.add(n);
            }
        }
        return out;
    }

    private static void replace(ServerLevel level, WkMob mob, String with, String word, ServerPlayer p) {
        Vec3 at = mob.position();
        WkMob now = MobSystem.spawn(level, NS + ":" + with, mob.blockPosition());
        if (now == null) return;
        now.moveTo(at.x, at.y, at.z, mob.getYRot(), 0);
        mob.discard();
        celebrate(p, level, at.add(0, .8, 0), word);
        give(p, "workshop:last_part*1");
        Hooks.signal(p, "workshop:finished_creature");
    }

    /** The three machines in the Yard answer NEARLY when they work. */
    private static void machine(ServerPlayer p, ServerLevel level, BlockPos pos, String gap) {
        WkMob nearly = MobSystem.find(level, "workshop:nearly");
        if (nearly == null || nearly.distanceToSqr(pos.getCenter()) > 4900) return;
        Home home = Home.of(p.server);
        home.sub("machines").putString(String.valueOf(pos.asLong()), gap);
        home.setDirty();
        Vec3 to = nearly.position().add(0, 2, 0);
        Fx.line(level, gap.equals("gap_valve") ? ParticleTypes.SPLASH : ParticleTypes.CRIT, pos.getCenter(), to, .3);
        Sched.in(8, () -> {
            if (!nearly.isAlive()) return;
            nearly.stagger(120);
            nearly.hurt(level.damageSources().playerAttack(p), (float) (Balance.enemyHealth(0, 130) * .1));
            Fx.shake(level, to, 40, 1.6f, 14);
            Fx.sound(level, to, Sounds.get(gap.equals("gap_valve") ? "sfx.steam" : "sfx.clang"), 2, .8f);
            Fx.popup(level, to.add(0, 2.5, 0), gap.equals("gap_hook") ? "YOINK!" : gap.equals("gap_cord") ? "SPLAT!" : "PSSSSH!", 0xFFFFFF, 1.6f);
        });
    }

    private static void resetMachines(MinecraftServer server) {
        ServerLevel level = Worldkeepers.level(server, NS);
        CompoundTag all = Home.of(server).sub("machines");
        for (String key : List.copyOf(all.getAllKeys())) {
            BlockPos pos = BlockPos.of(Long.parseLong(key));
            level.setBlock(pos, BuiltInRegistries.BLOCK.get(ours(all.getString(key))).withPropertiesOf(level.getBlockState(pos)), 3);
            all.remove(key);
        }
    }

    private static boolean loupe(ServerPlayer p, ServerLevel level, int r, boolean words) {
        int found = 0;
        for (BlockPos b : BlockPos.withinManhattan(p.blockPosition(), r, Math.min(r, 8), r)) {
            String id = path(level.getBlockState(b));
            if (!id.startsWith("gap_") && !(id.startsWith("heart_") && !id.equals("heart_done")) && !id.equals("forge_cold")) continue;
            outline(level, p, b);
            Gap gap = GAPS.get(id);
            if (words && found++ < 6) Fx.popup(level, b.getCenter().add(0, 1.1, 0), gap == null ? level.getBlockState(b).getBlock().getName().getString() : gap.what.toUpperCase(Locale.ROOT), 0x4F9BE0, .7f);
        }
        if (words) {
            for (WkMob m : level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(r))) {
                Gap gap = CREATURES.get(path(m));
                if (gap != null && m.contentId().startsWith("workshop:")) Fx.popup(level, m.position().add(0, m.getBbHeight() + .4, 0), gap.what.toUpperCase(Locale.ROOT), 0x4F9BE0, .7f);
            }
            Fx.sound(level, p.position(), Sounds.get("sfx.map_ping"), .7f, 1.2f);
            if (found == 0) say(p, "Nothing half done in reach. That does happen.");
        }
        return true;
    }

    private static void outline(ServerLevel level, ServerPlayer p, BlockPos b) {
        for (int i = 0; i < 12; i++) {
            double t = level.random.nextDouble();
            int a = i % 3, u = i / 3 & 1, v = i / 6;
            level.sendParticles(p, BLUE, true, b.getX() + (a == 0 ? t : u), b.getY() + (a == 1 ? t : a == 0 ? u : v), b.getZ() + (a == 2 ? t : v), 1, 0, 0, 0, 0);
        }
    }

    // --- the isles ---------------------------------------------------------------------------------------------------

    private static boolean heart(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        if (pos == null) return false;
        String k = path(level.getBlockState(pos)).replace("heart_", ""), world = ISLES.get(k);
        if (world == null || done(p.server, k)) return false;
        if (k.equals("wet")) {
            if (!starts(stack)) stack = p.getInventory().items.stream().filter(Workshop::isCutting).findFirst().orElse(stack);
            boolean plant = isCutting(stack);
            if (Facts.get(p.server, "workshop:isle_wet").equals("thinking")) say(p, "It is thinking about it. That takes a minute.");
            else if (!starts(stack)) say(p, "It needs a cutting. LAST BUT ONE, the scarecrow in the garden, has one. A flower or a sapling will do too.");
            else {
                if (!p.hasInfiniteMaterials()) spend(p, stack);
                if (plant) grown(p, level, k, pos);
                else {
                    Facts.set(p.server, "workshop:isle_wet", "thinking");
                    Home.of(p.server).tag.putLong("wet_at", level.getGameTime() + 1200);
                    Home.of(p.server).setDirty();
                    say(p, "It takes a good look at you. It will need a minute.");
                }
            }
            return true;
        }
        if (Facts.get(p.server, world + ":resolution").equals(Facts.UNKNOWN)) {
            return say(p, "The part for this one is in " + Content.str(Content.world(world), "name", "a world") + ". Settle that world first.");
        }
        if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(world)) Sched.in(70, () -> say(p, "You had nothing like it on you. Somebody who moved in has brought a piece."));
        grown(p, level, k, pos);
        return true;
    }

    private static void grown(ServerPlayer p, ServerLevel level, String k, BlockPos pos) {
        Facts.set(p.server, "workshop:isle_" + k, "done");
        Vec3 at = pos.getCenter();
        celebrate(p, level, at, "CLICK!");
        roll(p, 34);
        Fx.shake(level, at, 60, .8f, 50);
        Sched.repeat(40, 2, i -> {
            Fx.ring(level, i % 2 == 0 ? GOLD : ParticleTypes.HAPPY_VILLAGER, at.add(0, .6, 0), 1 + i * .9, 24 + i * 2);
            if (i % 6 == 0) Fx.sound(level, at, Sounds.get("sfx.color"), 1.4f, .7f + i * .015f);
        });
        JsonObject site = Content.get("sites", "workshop:isle_" + k);
        for (ServerPlayer near : level.players()) {
            Fx.title(near, Component.literal(site == null ? "Finished" : Content.str(site, "name", "Finished")), Component.literal("has everything it needs"), 10, 60, 20);
            say(near, "Jot has a new colour.");
        }
        if (k.equals("wet") && Content.get("npcs", "firstmark:wilf") != null) Hooks.run(p, List.of("resident:firstmark:wilf"));
    }

    private static boolean tap(ServerPlayer p, ServerLevel level, BlockPos pos) {
        String k = path(level.getBlockState(pos)).replace("tap_", "");
        if (!WorkshopExtra.daily(p, "tap_" + k)) {
            say(p, "You had yours today. It fills up overnight.");
            return true;
        }
        give(p, NS + ":" + TAPS.get(k) + "*" + (4 + isles(p.server)));
        Fx.sound(level, pos.getCenter(), Sounds.get("sfx.collect"), 1, 1);
        return true;
    }

    // --- the campaign ------------------------------------------------------------------------------------------------

    private static boolean forge(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        if (pos == null) return false;
        Vec3 at = pos.getCenter();
        if (path(level.getBlockState(pos)).equals("forge_cold")) {
            if (!quest(p, "one_short").contains("step:heat")) {
                return say(p, quest(p, "one_short").contains("step:hand") ? "Not yet. NEARLY comes first: he needs a hand, at his bench beside the house."
                        : quest(p, "one_short").matches(".*step:(later|vote).*") ? "Not yet. First the drawers behind the door that says LATER, below the kitchen."
                        : "Its heart plate is gone. Something large took it. Ask HUFF, the bellows.");
            }
            // Whoever lost the plate gets it from NEARLY, so nobody can be stuck here.
            Hooks.run(p, List.of("take:workshop:heart_plate*1"));
            Hooks.signal(p, "workshop:forge_lit");
            celebrate(p, level, at, "WHOOMPH!");
            Fx.shake(level, at, 60, 2, 30);
            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 120, 1, 1, 1, .12);
            Fx.sound(level, at, Sounds.get("sfx.fire"), 2, .8f);
            for (ServerPlayer near : level.players()) Fx.flash(near, 0x66FFB040, 14);
            return true;
        }
        if (stack.is(ItemTags.COALS) || is(stack, "kiln_coal")) {
            if (!p.isCreative()) stack.shrink(1);
            Hooks.signal(p, "workshop:fed_forge");
            p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 1200, 0));
            level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 12, .4, .4, .4, 0);
            Fx.popup(level, at.add(0, 1, 0), "HHHFF!", 0xE0762F);
        } else say(p, "Warm. It likes coal. To make things, right-click the Celestial Forge beside it.");
        return true;
    }

    private static boolean drafting(ServerPlayer p) {
        if (!quest(p, "side_by_side").contains("step:table")) {
            say(p, "A map of roads that are not there. Somebody measured them with great care.");
            return true;
        }
        List<String> have = new ArrayList<>();
        for (String[] w : new String[][]{{"buried_sun", "sun"}, {"last_migration", "road"}, {"sleeping_kingdom", "sleep"}}) if (!Facts.get(p.server, w[0] + ":resolution").equals(Facts.UNKNOWN)) have.add(w[1]);
        if (have.size() < 2) {
            say(p, "One Account by itself is only a list. It wants another one beside it.");
            return true;
        }
        Facts.set(p.server, "workshop:accounts", have.get(0) + "_" + have.get(1));
        Fx.sound(p.serverLevel(), p.position(), Sounds.get("sfx.page"), 1.2f, 1);
        say(p, "Two books, side by side. The lines match. Ask SPARE to read the other half.");
        Hooks.signal(p, "workshop:laid_accounts");
        return true;
    }

    // --- a home ------------------------------------------------------------------------------------------------------

    private static boolean wish(ServerPlayer p) {
        Home home = Home.of(p.server);
        long today = day(p.server);
        if (home.tag.contains("wish_next") && today < home.tag.getLong("wish_next")) {
            say(p, "Wiped clean. There will be a new wish in " + (home.tag.getLong("wish_next") - today) + " days.");
            return true;
        }
        List<Wish> open = WISHES.stream().filter(w -> w.fact.isEmpty() || Facts.get(p.server, "workshop:" + w.fact).equals("done")).toList();
        // One finished isle more would change the count, and with it a wish somebody is already collecting for.
        if (!home.tag.contains("wish_now")) {
            home.tag.putInt("wish_now", WISHES.indexOf(open.get(Math.floorMod(home.tag.getInt("wishes") * 5 + 1, open.size()))));
            home.setDirty();
        }
        Wish w = WISHES.get(Math.floorMod(home.tag.getInt("wish_now"), WISHES.size()));
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(w.item));
        String what = w.n + " " + item.getDescription().getString();
        if (p.getInventory().countItem(item) < w.n) {
            p.sendSystemMessage(Component.literal(w.who + " wishes for " + w.text + ". (" + what + ")"));
            return true;
        }
        WorkshopExtra.take(p, item, w.n);
        home.tag.remove("wish_now");
        home.tag.putInt("wishes", home.tag.getInt("wishes") + 1);
        home.tag.putLong("wish_next", today + WISH_DAYS);
        home.setDirty();
        give(p, w.reward);
        Hooks.run(p, List.of("xp:80"));
        Hooks.signal(p, "workshop:wish_granted");
        p.sendSystemMessage(Component.literal(w.who + " got the " + what + ", and has wiped the slate."));
        Fx.sound(p.serverLevel(), p.position(), Sounds.get("sfx.quest_done"), .8f, 1);
        return true;
    }

    /** Any plant from any world. It stands there, and gives two of itself a day. */
    private static boolean bed(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        if (pos == null) return false;
        if (quest(p, "place_at_table").contains("step:tell") && Facts.get(p.server, "workshop:resolution").equals("free")) Hooks.signal(p, "workshop:told_scare");
        BlockPos up = pos.above();
        BlockState plant = level.getBlockState(up);
        Home home = Home.of(p.server);
        CompoundTag beds = home.sub("beds");
        String key = level.dimension().location() + "|" + pos.asLong();
        if (plant.isAir()) {
            if (!isPlant(stack)) {
                say(p, "Good soil. Any plant from anywhere would like it here.");
                return true;
            }
            BlockState now = ((BlockItem) stack.getItem()).getBlock().defaultBlockState();
            if (now.getBlock() instanceof DoublePlantBlock) DoublePlantBlock.placeAt(level, now, up, 2);
            else level.setBlock(up, now, 2 | 16);
            if (!p.isCreative()) stack.shrink(1);
            beds.putLong(key, day(p.server));
            home.setDirty();
            Fx.sound(level, up.getCenter(), Sounds.get("sfx.pop"), .8f, 1.2f);
        } else if (beds.getLong(key) >= day(p.server)) say(p, "Not yet. Tomorrow.");
        else {
            beds.putLong(key, day(p.server));
            home.setDirty();
            ItemStack out = new ItemStack(plant.getBlock().asItem(), 2);
            if (!out.isEmpty()) p.getInventory().placeItemBackInInventory(out);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, up.getX() + .5, up.getY() + .5, up.getZ() + .5, 10, .3, .3, .3, 0);
            Fx.sound(level, up.getCenter(), Sounds.get("sfx.collect"), .8f, 1.1f);
        }
        return true;
    }

    /** A name cut out of a book is called a cutting too, so these two go by their full names. */
    private static boolean isCutting(ItemStack stack) {
        return is(stack, "cutting") || BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals("firstmark:tollys_cutting");
    }

    private static boolean starts(ItemStack stack) {
        return isCutting(stack) || isPlant(stack);
    }

    private static boolean isPlant(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item)) return false;
        BlockState s = item.getBlock().defaultBlockState();
        if (s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.is(BlockTags.CROPS)) return true;
        JsonObject json = Content.get("blocks", BuiltInRegistries.BLOCK.getKey(item.getBlock()).toString());
        return json != null && Content.str(json, "shape", "").endsWith("plant");
    }

    private static boolean table(ServerPlayer p, ServerLevel level, BlockPos pos, ItemStack stack) {
        if (pos == null) return false;
        if (!is(stack, "bench_stew")) {
            say(p, "Room for everybody. It wants a pot of bench stew.");
            return true;
        }
        if (!p.isCreative()) stack.shrink(1);
        int n = isles(p.server);
        for (ServerPlayer near : level.players()) {
            if (near.distanceToSqr(pos.getCenter()) > 200) continue;
            near.getFoodData().eat(12, 1);
            near.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
            near.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 6000, Math.min(3, n / 2)));
            if (n >= 3) near.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 0));
            say(near, n >= 3 ? "Everybody sat. You feel properly rested." : "Good stew. The other chairs are still empty.");
        }
        Fx.popup(level, pos.getCenter().add(0, 1, 0), "CLINK!", 0xFFD45A);
        Hooks.signal(p, "workshop:served");
        return true;
    }

    /** Rings up creatures of the worlds that are settled. They leave when the fight is over or nobody is there. */
    private static boolean proving(ServerPlayer p, ServerLevel level, BlockPos pos) {
        round(p);
        BlockPos ring = WorldSystem.find(p.server, "workshop:proving");
        if (ring == null || !Worldkeepers.ns(level).equals(NS) || !ring.closerThan(pos, REACH)) ring = pos;
        List<WkMob> there = level.getEntitiesOfClass(WkMob.class, new net.minecraft.world.phys.AABB(ring).inflate(REACH), m -> m.isAlive() && m.getTags().contains("proving"));
        if (there.stream().anyMatch(m -> LOTS.values().stream().anyMatch(l -> l.mobs.contains(m)))) {
            say(p, "One lot at a time.");
            return true;
        }
        // Left behind by somebody who is gone.
        there.forEach(Entity::discard);
        List<String> pool = Content.all("mobs").entrySet().stream().filter(e -> {
            String ns = e.getKey().substring(0, e.getKey().indexOf(':'));
            return Content.str(e.getValue(), "kind", "").equals("mob") && Content.str(e.getValue(), "mood", "").equals("hostile") && (ns.equals(NS) || !Facts.get(p.server, ns + ":resolution").equals(Facts.UNKNOWN));
        }).map(Map.Entry::getKey).toList();
        Fx.sound(level, pos.getCenter(), Sounds.get("sfx.bell"), 2, 1);
        Fx.popup(level, pos.getCenter().add(0, 1.5, 0), "TRY AGAIN!", 0xC94A3E, 1.4f);
        List<WkMob> lot = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            double a = i * Math.PI + .6;
            WkMob m = MobSystem.spawn(level, pool.get(level.random.nextInt(pool.size())), ring.offset((int) Math.round(Math.cos(a) * 8), 1, (int) Math.round(Math.sin(a) * 8)));
            if (m == null) continue;
            m.addTag("proving");
            m.setTarget(p);
            lot.add(m);
        }
        Lot old = lot.isEmpty() ? null : LOTS.put(p.getUUID(), new Lot(p, ring, lot));
        if (old != null) old.mobs.forEach(Entity::discard);
        return true;
    }

    /** One lot from the Proving Bell, and who rang for it. */
    private record Lot(ServerPlayer p, BlockPos ring, List<WkMob> mobs) {}

    /** A round is won when the whole lot is beaten. Whoever falls or runs begins again at one. */
    private static void round(ServerPlayer p) {
        Lot lot = LOTS.get(p.getUUID());
        if (lot == null) return;
        boolean fell = lot.p != p || p.isDeadOrDying();
        if (fell || !lot.mobs.stream().allMatch(m -> m.isDeadOrDying() || m.state() == WkMob.State.SIT || m.isRemoved() && m.getRemovalReason().shouldDestroy())) {
            if (fell || !lot.ring.closerThan(p.blockPosition(), REACH) || lot.mobs.stream().anyMatch(m -> m.level() != p.level() || m.isRemoved() && !m.getRemovalReason().shouldDestroy())) lost(p);
            return;
        }
        LOTS.remove(p.getUUID());
        int n = Keeper.of(p).tag().getInt("proving_row") + 1;
        Keeper.of(p).tag().putInt("proving_row", n);
        Fx.popup(p.serverLevel(), p.position().add(0, 2.4, 0), "ROUND " + n, 0xFFD45A, 1.4f);
        Feats.record(p, "workshop:proving", n);
    }

    /** The lot goes home, unless somebody else is still at it. */
    private static void lost(ServerPlayer p) {
        Lot lot = LOTS.remove(p.getUUID());
        if (lot == null) return;
        Keeper.of(p).tag().remove("proving_row");
        if (lot.mobs.get(0).level().players().stream().noneMatch(q -> !q.getUUID().equals(p.getUUID()) && q.isAlive() && lot.ring.closerThan(q.blockPosition(), REACH))) lot.mobs.forEach(Entity::discard);
    }

    private static boolean kite(ServerPlayer p, ServerLevel level, ItemStack stack) {
        if (p.getCooldowns().isOnCooldown(stack.getItem())) return true;
        p.getCooldowns().addCooldown(stack.getItem(), 160);
        Vec3 look = p.getLookAngle();
        Fx.launch(p, new Vec3(look.x * 1.5, Math.max(.75, look.y + .5), look.z * 1.5));
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, false));
        Fx.sound(level, p.position(), Sounds.get("sfx.whoosh"), 1, 1.1f);
        return true;
    }

    /** Written fresh each time, and shown without ever being in anybody's bag. */
    private static boolean guestBook(ServerPlayer p) {
        MinecraftServer server = p.server;
        Home home = Home.of(server);
        List<String> pages = new ArrayList<>();
        pages.add("THE GUEST BOOK\n\nDay " + (day(server) + 1) + "\n\nIsles finished: " + isles(server) + " of 7\nWishes granted: " + home.tag.getInt("wishes") + "\nGates open: " + Facts.all(server).entrySet().stream().filter(e -> e.getKey().endsWith(":gate") && e.getValue().equals("open")).count() + "\n\n\"Two cups were poured.\"\n  SPARE");
        CompoundTag guests = home.sub("guests");
        StringBuilder who = new StringBuilder("WHO HAS BEEN\n");
        guests.getAllKeys().stream().sorted(Comparator.comparingLong(guests::getLong)).limit(10).forEach(g -> who.append("\n").append(g).append(", since day ").append(guests.getLong(g) + 1));
        pages.add(who.toString());
        StringBuilder live = new StringBuilder("WHO STAYED\n\nThe house, and Jot.\n");
        Facts.all(server).forEach((k, v) -> {
            if (!k.startsWith("workshop:resident_") || !v.equals("yes")) return;
            String npc = k.substring(18);
            String full = Content.all("npcs").keySet().stream().filter(id -> id.endsWith(":" + npc)).findFirst().orElse(null);
            if (full != null) live.append(Content.str(Content.get("npcs", full), "name", npc)).append(switch (Facts.get(server, full.substring(0, full.indexOf(':')) + ":resolution")) {
                case "keep" -> ". Writes home a lot.\n";
                case "free" -> ". Has unpacked everything.\n";
                case "share" -> ". Away every third week.\n";
                default -> ".\n";
            });
        });
        pages.add(live.toString());
        StringBuilder won = new StringBuilder("SO FAR\n");
        home.tag.getList("trophies", 8).forEach(t -> won.append("\n").append(bossName(t.getAsString())));
        pages.add(won.length() < 8 ? won + "\nNothing yet. The wall is patient." : won.substring(0, Math.min(won.length(), 700)));

        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("Guests"), "SPARE", 0, pages.stream().map(s -> Filterable.<Component>passThrough(Component.literal(s))).toList(), true));
        p.connection.send(new ClientboundContainerSetSlotPacket(0, p.inventoryMenu.getStateId(), 36 + p.getInventory().selected, book));
        p.connection.send(new ClientboundOpenBookPacket(InteractionHand.MAIN_HAND));
        p.inventoryMenu.sendAllDataToRemote();
        return true;
    }

    private static String bossName(String entry) {
        JsonObject json = Content.get("mobs", entry.substring(0, entry.indexOf('|')));
        return (json == null ? "Somebody" : Content.str(json, "name", "Somebody")) + ": " + entry.substring(entry.indexOf('|') + 1);
    }

    /** Hangs up every win that is not on the wall yet. */
    private static void trophies(ServerLevel level) {
        Home home = Home.of(level.getServer());
        ListTag won = home.tag.getList("trophies", 8);
        int hung = home.tag.getInt("hung");
        if (hung >= won.size()) return;
        BlockPos pos = WorldSystem.find(level.getServer(), "workshop:trophy_" + hung);
        // The wall may be unloaded while the win happens on a far isle, and a missing hook must be retried.
        if (pos == null || !level.isLoaded(pos)) return;
        home.tag.putInt("hung", hung + 1);
        home.setDirty();
        String entry = won.getString(hung);
        JsonObject json = Content.get("mobs", entry.substring(0, entry.indexOf('|')));
        String prize = json == null || Content.list(json, "first").isEmpty() ? "workshop:master_rivet" : Content.list(json, "first").get(0).getAsJsonArray().get(0).getAsString();
        ItemStack item = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(prize)));
        if (item.isEmpty()) item = new ItemStack(Items.GOLD_INGOT);
        item.set(DataComponents.CUSTOM_NAME, Component.literal(bossName(entry)));
        ItemFrame frame = new ItemFrame(level, pos, Direction.SOUTH);
        frame.setItem(item, false);
        CompoundTag tag = new CompoundTag();
        frame.addAdditionalSaveData(tag);
        tag.putBoolean("Fixed", true);
        frame.readAdditionalSaveData(tag);
        frame.setInvulnerable(true);
        level.addFreshEntity(frame);
        Fx.sound(level, pos.getCenter(), Sounds.get("sfx.knock"), 1, 1);
        Fx.sphere(level, GOLD, pos.getCenter(), .8, 16);
    }

    // --- bridges -----------------------------------------------------------------------------------------------------
    // The isles lie differently in every save, so bridges are measured and drawn here and not in a building.

    private static void measure(ServerLevel level, String to) {
        Home home = Home.of(level.getServer());
        CompoundTag all = home.sub("bridges");
        if (all.contains(to)) return;
        WorldSystem.Site a = WorldSystem.site(level.getServer(), NS + ":" + BRIDGES.get(to)), b = WorldSystem.site(level.getServer(), NS + ":" + to);
        if (a == null || b == null) return;
        BlockPos p = edge(level, a.center(), b.center()), q = edge(level, b.center(), a.center());
        if (p == null || q == null) return;
        all.putIntArray(to, new int[]{p.getX(), p.getY(), p.getZ(), q.getX(), q.getY(), q.getZ()});
        home.setDirty();
        for (int i = 0; i <= 8; i++) row(level, p, q, i, i == 3 || i == 5 || i == 7);
    }

    private static String built(String bridge) {
        return BUILT.stream().filter(f -> f.equals("workshop:bridge_" + bridge)).findFirst().orElseThrow();
    }

    /** The last ground on the way from one middle to another. */
    private static BlockPos edge(ServerLevel level, BlockPos from, BlockPos to) {
        Vec3 dir = new Vec3(to.getX() - from.getX(), 0, to.getZ() - from.getZ()).normalize();
        BlockPos last = null;
        int gap = 0;
        for (int r = 10; r < 110 && gap < 6; r++) {
            BlockPos at = BlockPos.containing(from.getX() + dir.x * r, from.getY() + 7, from.getZ() + dir.z * r), ground = null;
            for (int d = 0; d < 13 && ground == null; d++) {
                BlockPos g = at.below(d);
                BlockState s = level.getBlockState(g);
                if (s.isFaceSturdy(level, g, Direction.UP) && !s.is(BlockTags.LEAVES) && level.getBlockState(g.above()).getCollisionShape(level, g.above()).isEmpty()) ground = g;
            }
            if (ground == null) gap++;
            else {
                gap = 0;
                last = ground;
            }
        }
        return last;
    }

    private static int length(BlockPos p, BlockPos q) {
        return Math.max(Math.abs(q.getX() - p.getX()), Math.abs(q.getZ() - p.getZ()));
    }

    private static BlockPos point(BlockPos p, BlockPos q, int i) {
        double t = (double) i / Math.max(1, length(p, q));
        return new BlockPos((int) Math.round(p.getX() + (q.getX() - p.getX()) * t), (int) Math.round(p.getY() + (q.getY() - p.getY()) * t), (int) Math.round(p.getZ() + (q.getZ() - p.getZ()) * t));
    }

    /** One step of a bridge, three planks wide between two beams. Never replaces anything that stands. */
    private static void row(ServerLevel level, BlockPos p, BlockPos q, int i, boolean missing) {
        boolean x = Math.abs(q.getX() - p.getX()) >= Math.abs(q.getZ() - p.getZ());
        Direction way = x ? (q.getX() > p.getX() ? Direction.EAST : Direction.WEST) : q.getZ() > p.getZ() ? Direction.SOUTH : Direction.NORTH, side = way.getClockWise();
        BlockPos c = point(p, q, i);
        int before = i == 0 ? c.getY() : point(p, q, i - 1).getY(), after = i >= length(p, q) ? c.getY() : point(p, q, i + 1).getY();
        BlockState board = BuiltInRegistries.BLOCK.get(ours("pine_board")).defaultBlockState();
        Block stairs = BuiltInRegistries.BLOCK.get(ours("pine_board_stairs"));
        if (missing) board = BuiltInRegistries.BLOCK.get(ours("gap_plank")).defaultBlockState();
        else if (stairs instanceof StairBlock && c.getY() > before) board = stairs.defaultBlockState().setValue(StairBlock.FACING, way);
        else if (stairs instanceof StairBlock && c.getY() > after) board = stairs.defaultBlockState().setValue(StairBlock.FACING, way.getOpposite());
        for (int k = -1; k <= 1; k++) set(level, c.relative(side, k), board);
        for (int k : new int[]{-2, 2}) {
            BlockPos beam = c.relative(side, k);
            set(level, beam, BuiltInRegistries.BLOCK.get(ours("pine_heartwood")).defaultBlockState());
            set(level, beam.above(), Block.updateFromNeighbourShapes(Blocks.OAK_FENCE.defaultBlockState(), level, beam.above()));
            if (i % 8 == 2) set(level, beam.above(2), BuiltInRegistries.BLOCK.get(ours("paper_lamp")).defaultBlockState());
        }
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getBlockState(pos).canBeReplaced()) level.setBlock(pos, state, 3);
    }

    /** True once every jetty row has a plank. The marks sit one above the gaps. */
    private static boolean homeGapsDone(ServerLevel level, MinecraftServer server) {
        for (int i = 0; i < 3; i++) {
            BlockPos at = WorldSystem.find(server, "workshop:gap_" + i);
            if (at == null || path(level.getBlockState(at.below())).equals("gap_plank") || path(level.getBlockState(at)).equals("gap_plank")) return false;
        }
        return true;
    }

    private static void plankPlaced(ServerPlayer p, ServerLevel level, BlockPos pos) {
        BlockPos landing = WorldSystem.find(p.server, "workshop:first_gap");
        if (landing != null && landing.distSqr(pos) < 256) {
            // Same-tick fills count once, and these three rows are gone afterwards.
            Hooks.signal(p, "workshop:bridge_home", homeGapsDone(level, p.server) ? 3 : 1);
            return;
        }
        CompoundTag all = Home.of(p.server).sub("bridges");
        for (String id : all.getAllKeys()) {
            int[] b = all.getIntArray(id);
            BlockPos from = new BlockPos(b[0], b[1], b[2]), to = new BlockPos(b[3], b[4], b[5]);
            if (from.distSqr(pos) > 200 || !Facts.get(p.server, built(id)).equals(Facts.UNKNOWN)) continue;
            int left = (int) java.util.stream.IntStream.of(3, 5, 7).filter(i -> path(level.getBlockState(point(from, to, i))).equals("gap_plank")).count();
            if (left > 0) {
                say(p, left == 1 ? "One short." : left + " short.");
                return;
            }
            Facts.set(p.server, built(id), "building");
            say(p, "It has understood. Stand back, or keep up.");
            int n = length(from, to);
            Sched.repeat(Math.max(1, n - 8), 2, i -> {
                BlockPos c = point(from, to, i + 9);
                row(level, from, to, Math.min(n, i + 9), false);
                level.sendParticles(BLUE, c.getX() + .5, c.getY() + 1, c.getZ() + .5, 8, 1.4, .3, 1.4, 0);
                if (i % 2 == 0) Fx.sound(level, c.getCenter(), Sounds.get("sfx.build"), 1.4f, .8f + .6f * i / n);
                if (i >= n - 9) Facts.set(level.getServer(), built(id), "done");
            });
            return;
        }
    }

    /** Bridges that were interrupted by a restart. */
    private static void mend(ServerLevel level) {
        CompoundTag all = Home.of(level.getServer()).sub("bridges");
        for (String id : all.getAllKeys()) {
            if (!Facts.get(level.getServer(), built(id)).equals("building")) continue;
            int[] b = all.getIntArray(id);
            BlockPos from = new BlockPos(b[0], b[1], b[2]), to = new BlockPos(b[3], b[4], b[5]);
            for (int i = 9; i <= length(from, to); i++) row(level, from, to, i, false);
            Facts.set(level.getServer(), built(id), "done");
        }
    }

    // --- fights ------------------------------------------------------------------------------------------------------

    /** NEARLY's hook flies in a straight line and brings back what it catches. */
    private static boolean haul(WkMob mob, LivingEntity target, int tick) {
        if (!(mob.level() instanceof ServerLevel level) || target == null) return true;
        Vec3 from = mob.position().add(0, mob.getBbHeight() * .6, 0), dir = Vec3.directionFromRotation(0, mob.getYRot()), to = from.add(dir.scale(20));
        if (tick < 6) {
            Fx.line(level, ParticleTypes.CRIT, from, from.add(dir.scale(4 + tick * 3.2)), .4);
            if (tick == 0) Fx.sound(level, from, Sounds.get("sfx.whoosh"), 2, .6f);
            return false;
        }
        Vec3 d = target.position().subtract(from);
        double along = d.x * dir.x + d.z * dir.z, off = Math.abs(d.x * dir.z - d.z * dir.x);
        if (along > 0 && along < 20 && off < 1.5 && mob.hasLineOfSight(target) && Hooks.mayHurt(mob, target)) {
            mob.strike(target, .5);
            Fx.launch(target, new Vec3(-dir.x * (.5 + along * .11), .45, -dir.z * (.5 + along * .11)));
            Fx.popup(level, target.position().add(0, 2, 0), "GOTCHA!", 0xC5D0D9);
            Fx.line(level, ParticleTypes.CRIT, from, target.position().add(0, 1, 0), .3);
        } else Fx.sound(level, to, Sounds.get("sfx.clang"), 1, 1.2f);
        return true;
    }

    private static void effects() {
        Hooks.effect("workshop:apron", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer player, DamageSource source, float damage) {
                if (source.getEntity() == null || player.getRandom().nextInt(8) != 0) return damage;
                Fx.popup(player.serverLevel(), player.position().add(0, 2, 0), "POCKET!", 0xD9B77E);
                return 0;
            }
        });
        Hooks.effect("workshop:pocket_loupe", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer player) {
                if (player.tickCount % 30 == 0) loupe(player, player.serverLevel(), 10, false);
            }

            @Override
            public float hit(ServerPlayer player, LivingEntity target, float damage) {
                return target.getHealth() >= target.getMaxHealth() ? damage * 1.25f : damage;
            }
        });
        Hooks.effect("workshop:two_cups", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer player) {
                if (player.tickCount % 100 != 0 || player.getHealth() >= player.getMaxHealth() * .6f) return;
                Player friend = player.serverLevel().getNearestPlayer(player.getX(), player.getY(), player.getZ(), 10, e -> e != player && e.isAlive());
                player.heal(friend == null ? 3 : 1.5f);
                if (friend != null) friend.heal(1.5f);
            }
        });
        Hooks.effect("workshop:spirit_level", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer player) {
                stood(player);
                if (player.hurtTime < 4 || player.onGround()) return;
                for (int i = 1; i < 6; i++) if (!player.level().getBlockState(player.blockPosition().below(i)).isAir()) return;
                Vec3 safe = SAFE.get(player.getUUID());
                if (safe != null && safe.distanceToSqr(player.position()) < 100) Fx.launch(player, safe.subtract(player.position()).normalize().scale(.6).add(0, .35, 0));
            }

            @Override
            public float hurt(ServerPlayer player, DamageSource source, float damage) {
                return source.is(DamageTypeTags.IS_FALL) ? damage * .5f : damage;
            }
        });
    }

    private static void stood(ServerPlayer p) {
        if (p.tickCount % 5 == 0 && p.onGround() && !p.level().getBlockState(p.getOnPos()).isAir()) SAFE.put(p.getUUID(), p.position());
    }

    // --- every tick --------------------------------------------------------------------------------------------------

    private static final class Rule implements Hooks.Rule {
        @Override
        public void enter(ServerPlayer p) {
            jotLikes = p.getUUID();
            // The Spirit Level may have kept a place in another world.
            SAFE.remove(p.getUUID());
            Home home = Home.of(p.server);
            String name = p.getGameProfile().getName();
            if (!home.sub("guests").contains(name)) {
                home.sub("guests").putLong(name, day(p.server));
                home.setDirty();
            }
            ServerLevel level = Worldkeepers.level(p.server, NS);
            int wait = 40;
            for (String id : BRIDGES.keySet()) Sched.in(wait += 10, () -> measure(level, id));
            Sched.in(20, () -> mend(level));
            Desk.enter(p);
        }

        @Override
        public void leave(ServerPlayer p) {
            SAFE.remove(p.getUUID());
        }

        @Override
        public void gauge(ServerPlayer p, float delta) {
            roll(p, delta);
        }

        @Override
        public void tick(ServerPlayer p) {
            ServerLevel level = p.serverLevel();
            stood(p);
            if (p.getY() < level.getMinBuildHeight() + 14 && !p.isCreative() && SAFE.containsKey(p.getUUID())) {
                Vec3 back = SAFE.get(p.getUUID());
                p.teleportTo(level, back.x, back.y + .2, back.z, p.getYRot(), p.getXRot());
                p.resetFallDistance();
                p.setDeltaMovement(Vec3.ZERO);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 4, false, false));
                Fx.flash(p, 0xCCF4F1EA, 12);
                Fx.popup(level, back.add(0, 2.2, 0), "OOPS", 0x4F9BE0);
                say(p, "You fell off the page. Jot has drawn you back in.");
            }
            if (p.tickCount % 15 == 0 && (is(p.getMainHandItem(), "loupe") || is(p.getOffhandItem(), "loupe"))) loupe(p, level, 12, false);
            if (p.tickCount % 10 != 0) return;
            if (p.tickCount % 40 == 0) roll(p, -1);
            Fx.gauge(p, roll(p), roll(p) >= 100 ? "Free part" : "");
            halves(p, level);
            jot(p, level);
        }

        @Override
        public void second(ServerPlayer p) {
            MinecraftServer server = p.server;
            String heat = quest(p, "first_heat"), far = quest(p, "farther_out");
            // Whoever went ahead without the forge or HUFF is not sent back.
            if (heat.startsWith("step:") && number(server, "worldkeepers:resolved_act1") >= 2) for (String s : List.of("workshop:forged", "workshop:asked_gates", "visit:workshop:gate_ring", "workshop:two_accounts")) Hooks.signal(p, s);
            if (far.startsWith("step:") && number(server, "worldkeepers:resolved_act2") >= 2) for (String s : List.of("workshop:asked_farther", "workshop:two_testimonies")) Hooks.signal(p, s);
            if (far.contains("step:museum") && Facts.questState.apply(p, "museum:nobody_opened").matches("step:.*|done")) Hooks.signal(p, "workshop:at_museum");
            if (quest(p, "first_blank").contains("step:make") && p.getInventory().items.stream().anyMatch(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString().startsWith("workshop:genesis_"))) Hooks.signal(p, "workshop:made_genesis");
            Desk.study(p);
            WorkshopExtra.baked(p);
            round(p);
            if (!Worldkeepers.ns(p.level()).equals(NS)) return;
            if (Facts.questState.apply(p, "museum:mind_the_rope").contains("step:door")) Hooks.signal(p, "museum:through_door");
            trophies(p.serverLevel());
            WorkshopExtra.second(p);
            Museum.uninvited(p, "workshop:nearly", "workshop:trestle");
            // Whoever lost the fight finds the machines as they were.
            if (!Home.of(server).sub("machines").isEmpty() && MobSystem.find(p.serverLevel(), "workshop:nearly") instanceof WkMob nearly && waiting(nearly)) resetMachines(server);
            if (Facts.get(server, "workshop:isle_wet").equals("thinking") && p.level().getGameTime() >= Home.of(server).tag.getLong("wet_at")) {
                BlockPos heart = WorldSystem.find(server, "workshop:heart_wet");
                grown(p, p.serverLevel(), "wet", heart == null ? p.blockPosition() : heart);
            }
            String short_ = quest(p, "one_short");
            boolean landed = short_.contains("step:boards") || short_.contains("step:bridge");
            boolean whole = landed && homeGapsDone(p.serverLevel(), server);
            if (landed && (whole || p.getInventory().items.stream().filter(GAPS.get("gap_plank").fits).mapToInt(ItemStack::getCount).sum() >= 3)) Hooks.signal(p, "workshop:boards");
            if (whole) Hooks.signal(p, "workshop:bridge_home");
            if (short_.contains("step:cutting") && p.getInventory().items.stream().anyMatch(Workshop::isCutting)) Hooks.signal(p, "workshop:got_cutting");
            // With two players each wins a plate, and the forge takes only one.
            if (Facts.get(server, "workshop:forge").equals("lit") && p.getInventory().items.stream().anyMatch(s -> is(s, "heart_plate"))) Hooks.run(p, List.of("take:workshop:heart_plate*1"));
        }
    }

    /** Two halves that meet are one hare. */
    private static void halves(ServerPlayer p, ServerLevel level) {
        List<WkMob> near = level.getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(20), m -> m.isAlive() && m.contentId().endsWith("_half"));
        for (WkMob front : near) {
            if (!path(front).equals("front_half") || !front.isAlive()) continue;
            for (WkMob back : near) {
                if (!path(back).equals("back_half") || !back.isAlive() || front.distanceToSqr(back) > 5) continue;
                back.discard();
                replace(level, front, "whole_hare", "HARE!", p);
                roll(p, 34);
                break;
            }
        }
    }

    /** Follows whoever came home last. After Keep it spends its evenings at the cellar door. */
    private static void jot(ServerPlayer p, ServerLevel level) {
        boolean mine = p.getUUID().equals(jotLikes);
        if (!mine && jotLikes != null && level.getPlayerByUUID(jotLikes) != null) return;
        if (!mine) jotLikes = p.getUUID();
        if (!(MobSystem.find(level, "workshop:jot") instanceof WkNpc jot)) return;
        int n = isles(p.server);
        String look = n == 0 ? null : "workshop:jot_" + n;
        jot.look(look);
        long time = level.getDayTime() % 24000;
        BlockPos door = Facts.get(p.server, "workshop:resolution").equals("keep") && time > 12500 && time < 23000 ? WorldSystem.find(p.server, "workshop:later_door") : null;
        if (door != null) jot.home(door);
        else if (p.onGround() && (jot.distanceToSqr(p) > 64 || level.getNearestPlayer(jot, 1) != null)) {
            BlockPos back = behind(p);
            if (back != null) jot.home(back);
        }
        if (level.random.nextInt(50) != 0 || jot.distanceToSqr(p) > 100) return;
        Vec3 at = jot.position().add(0, .1, 0);
        Fx.ring(level, n > 0 && level.random.nextBoolean() ? ParticleTypes.SPLASH : BLUE, at, .9, 18);
        Fx.sound(level, at, Sounds.get("sfx.chalk"), .6f, 1.3f);
    }

    /** Where somebody can stand at this player's back: out of the picture, and out of the way of everybody's use key. Null where there is no floor. */
    private static BlockPos behind(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        for (int turn : new int[]{145, -145, 180, 110, -110}) {
            BlockPos at = BlockPos.containing(p.position().add(Vec3.directionFromRotation(0, p.getYRot() + turn).scale(3)));
            for (BlockPos b : List.of(at, at.above(), at.below())) {
                if (level.getNearestPlayer(b.getX() + .5, b.getY(), b.getZ() + .5, 1.5, false) == null && level.getBlockState(b).getCollisionShape(level, b).isEmpty() && level.getBlockState(b.above()).getCollisionShape(level, b.above()).isEmpty()
                        && !level.getBlockState(b.below()).getCollisionShape(level, b.below()).isEmpty()) return b;
            }
        }
        return null;
    }

    // --- small things ------------------------------------------------------------------------------------------------

    private static ResourceLocation ours(String path) {
        return ResourceLocation.fromNamespaceAndPath(NS, path);
    }

    private static boolean is(ItemStack stack, String path) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(ours(path));
    }

    private static String path(BlockState state) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace().equals(NS) ? id.getPath() : "";
    }

    private static String path(WkMob mob) {
        return mob.contentId().substring(mob.contentId().indexOf(':') + 1);
    }

    static boolean done(MinecraftServer server, String isle) {
        return Facts.get(server, "workshop:isle_" + isle).equals("done");
    }

    static int isles(MinecraftServer server) {
        return number(server, "workshop:isles_n");
    }

    private static int number(MinecraftServer server, String fact) {
        String v = Facts.get(server, fact);
        return v.matches("\\d+") ? Integer.parseInt(v) : 0;
    }

    static long day(MinecraftServer server) {
        return server.overworld().getDayTime() / 24000;
    }

    private static String quest(ServerPlayer p, String id) {
        return Facts.questState.apply(p, NS + ":" + id);
    }

    static void give(ServerPlayer p, String item) {
        Hooks.run(p, List.of("give:" + item));
    }

    /** Always true, so a handler can end with it. */
    static boolean say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
        return true;
    }

    /** What the island remembers: beds, guests, wishes, trophies, bridges. */
    static final class Home extends SavedData {
        CompoundTag tag = new CompoundTag();

        static Home of(MinecraftServer server) {
            return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Home::new, Home::read, null), "worldkeepers_workshop");
        }

        private static Home read(CompoundTag tag, HolderLookup.Provider lookup) {
            Home h = new Home();
            h.tag = tag.copy();
            return h;
        }

        CompoundTag sub(String key) {
            if (!tag.contains(key, 10)) tag.put(key, new CompoundTag());
            return tag.getCompound(key);
        }

        @Override
        public CompoundTag save(CompoundTag out, HolderLookup.Provider lookup) {
            return out.merge(tag);
        }
    }
}
