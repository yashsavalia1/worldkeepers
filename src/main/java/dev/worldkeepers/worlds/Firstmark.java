package dev.worldkeepers.worlds;

import net.minecraft.world.entity.item.ItemEntity;
import dev.worldkeepers.combat.CombatSystem;
import net.minecraft.world.InteractionHand;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.skills.SkillSystem;
import dev.worldkeepers.skills.Tree;
import dev.worldkeepers.combat.Forge;
import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.combat.Type;
import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.Difficulty;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** The Overworld: roads and rumours, the Lost Mile, and the nights when Firstmark is attacked. */
public final class Firstmark {
    private static final String CITY = "firstmark:city", ROAD_OPEN = "overworld:road_open", LAMPS = "firstmark:lamps", NIGHT = "firstmark:night", MILE = "firstmark:lost_mile";
    private static final Set<String> DRAFTS = Set.of("worldkeepers:scribble", "worldkeepers:outline", "worldkeepers:smudge", "worldkeepers:eraser", "firstmark:wrongpost");
    private static final String[] ROUND = {"survey_marker", "turnaround", "museum_porch", "nethercote", "reed_crossing", "ilses_camp"}, SPOKEN = {"the survey marker", "the Turnaround", "the porch", "Nethercote", "Reed Crossing", "Ilse's camp"};
    private static final String[] INCH = {"inch_1", "inch_2", "arch", "smithy", "stables", "bell"};
    private static final Map<WkMob, List<Vec3>> SPOTS = new WeakHashMap<>();
    private static final Set<UUID> WAKING = new HashSet<>();
    /** The three Scribbles at the well, for each player their own. */
    private static final Map<UUID, List<WkMob>> FIRST = new HashMap<>();
    private static long lightUntil, stoneReady, bellReady, today = -1;

    private Firstmark() {}

    static void init() {
        Hooks.rule("firstmark", new Hooks.Rule() {
            @Override
            public void tick(ServerPlayer p) {
                FirstmarkExtra.tick(p);
                if (p.tickCount % 20 == 0) valley(p);
            }

            @Override
            public void second(ServerPlayer p) {
                if (Worldkeepers.ns(p.level()).equals("museum")) Facts.set(p.server, "firstmark:museum_seen", "yes");
            }
        });
        // Both arrival marks lie on the south side of what one should see first, and the engine looks south.
        ServerPlayConnectionEvents.DISCONNECT.register((h, server) -> calm(h.player));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((p, from, to) -> {
            calm(p);
            String ahead = Map.of("museum", "museum:hall_gate", "workshop", "workshop:first_gap").get(Worldkeepers.ns(to));
            if (ahead != null) Sched.in(2, () -> {
                BlockPos at = WorldSystem.find(p.server, ahead);
                if (at == null || p.isRemoved() || p.level() != to || !at.closerThan(p.blockPosition(), 20)) return;
                Vec3 d = Vec3.atBottomCenterOf(at).subtract(p.position());
                p.teleportTo(to, p.getX(), p.getY(), p.getZ(), (float) Math.toDegrees(Math.atan2(-d.x, d.z)), 0);
            });
        });
        uses();
        effects();
        Hooks.STEPS.put("firstmark:second_map fight", p -> HOW.getOrDefault(TRADE.getOrDefault(Keeper.of(p).tag().getString("class"), ""), "Left click hits.") + (!Tree.trained(Keeper.of(p).tag()) ? "" : Keeper.of(p).sub("bar").isEmpty() ? " Your technique works by itself." : " R uses your technique."));
        Hooks.STEPS.put("firstmark:second_map upgrade", p -> {
            if (!p.getInventory().contains(s -> s.getItem() instanceof Weapon)) return "You have no weapon with you. Get it from your grave, or hit the target of your class in Marta's yard.";
            int have = p.getInventory().countItem(item(Forge.FIRST.item()));
            return have >= Forge.FIRST.need() ? "You have the steel." : "You have " + have + " of " + Forge.FIRST.need() + " steel. Marta has more: right-click her.";
        });
        Hooks.STEPS.put("firstmark:long_round ride", p -> {
            List<String> left = new ArrayList<>();
            int round = round(p.serverLevel());
            for (int k = 0; k < ROUND.length; k++) if ((round & 1 << k) == 0) left.add(SPOKEN[k]);
            return "Still to go today: " + String.join(", ", left) + ".";
        });
        FirstmarkExtra.init();
        FirstmarkRelics.init();
        Hooks.attack("firstmark:dead_end", Firstmark::deadEnd);
        Hooks.attack("firstmark:paving_run", Firstmark::pavingRun);
        Hooks.attack("firstmark:rubbed_out", Firstmark::rubbedOut);
        Hooks.onSignal((p, id, n) -> {
            if (id.equals("boss:" + MILE)) {
                Facts.set(p.server, "museum:gate", "open");
                Facts.set(p.server, ROAD_OPEN, "yes");
            }
            if (id.equals("boss:firstmark:bandit_chief")) Feats.earn(p, "firstmark:big_hal");
            if (id.equals("firstmark:pony")) pony(p);
            if (id.equals("firstmark:coat")) coat(p);
            if (id.startsWith("class:")) signed(p, Keeper.of(p));
            if (id.startsWith("skill:")) trained(p, true);
            if (id.equals("worldkeepers:upgraded")) learned(p, "first_upgrade");
            if (id.equals("firstmark:plan")) SkillSystem.plan(p);
            if (id.equals("firstmark:steel")) steel(p);
            if (id.equals("firstmark:pack")) pack(p);
            if (id.equals("firstmark:glider")) glider(p);
            if (id.equals("firstmark:welcomed")) Keeper.of(p).flag("firstmark:welcomed", true);
            if (id.equals("firstmark:run")) FirstmarkExtra.Run.begin(p);
            if (id.equals("firstmark:plumb")) FirstmarkExtra.swing();
            if (id.equals("firstmark:militia")) Facts.set(p.server, Night.MILITIA, String.valueOf(Math.min(6, Night.militia(p.server) + 1)));
        });
        // Drafts of a night that is over (crash, unloaded chunk) go as soon as they are loaded again.
        ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
            if (e.getTags().contains(Night.TAG)) level.getServer().execute(() -> {
                if (!Night.LEFT.contains(e.getUUID()) && Night.WATCH.stream().noneMatch(m -> m == e)) e.discard();
            });
        });
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            if (!Facts.get(s, NIGHT).equals("on")) return;
            Facts.set(s, NIGHT, "off");
            for (String[] h : Night.HELP) {
                int o = List.of("keep", "free", "share").indexOf(Facts.get(s, h[0] + ":resolution"));
                if (o < 0) continue;
                MobSystem.place(s, "firstmark:" + h[o + 1], "firstmark:lot_" + h[0]);
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            FirstmarkExtra.forget();
            Night.forget();
            SPOTS.clear();
            WAKING.clear();
            FIRST.clear();
            today = -1;
            lightUntil = stoneReady = bellReady = 0;
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (s.getTickCount() % 10 == 0) Night.tick(s);
            if (s.getTickCount() % 100 == 0) day(s);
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

    static boolean pay(ServerPlayer p, Item item) {
        if (p.isCreative()) return true;
        String id = BuiltInRegistries.ITEM.getKey(item).toString();
        if (StorySystem.count(p, id) < 1) return false;
        StorySystem.take(p, id, 1);
        return true;
    }

    static long dayOf(ServerLevel level) {
        return level.getDayTime() / 24000;
    }

    private static boolean step(ServerPlayer p, String quest, String step) {
        return Arrays.asList(Facts.questState.apply(p, "firstmark:" + quest).split("\\|")).contains("step:" + step);
    }

    // --- roads and rumours ------------------------------------------------------------------------------------------
    private static void valley(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        MinecraftServer s = p.server;
        Keeper k = Keeper.of(p);
        WorldSystem.Site city = WorldSystem.site(s, CITY);
        if (city == null) return;
        double home = Math.sqrt(city.center().distSqr(p.blockPosition()));
        if (step(p, "letters", "bench") && at(s, "nettie_bench") instanceof Vec3 bench && bench.distanceTo(p.position()) < 4) Hooks.signal(p, "firstmark:bench");
        // The difficulty paper comes first, for whoever may decide it.
        boolean decides = p.hasPermissions(2) || s.isSingleplayerOwner(p.getGameProfile()), asked = !decides || p.tickCount > 1200 || !Facts.get(s, Difficulty.FACT).equals(Facts.UNKNOWN);
        if (!k.flag("firstmark:welcomed") && asked) {
            if (k.flag("firstmark:fed") || k.flag("firstmark:woke") || !k.tag().getString("class").isEmpty()) k.flag("firstmark:welcomed", true);
            else if (home < 90) SkillSystem.welcome(p);
        }
        if (!k.flag("firstmark:woke") && home < 90 && asked && (k.flag("firstmark:welcomed") || p.tickCount > 2400) && WAKING.add(p.getUUID())) {
            Fx.title(p, Component.literal("Firstmark"), Component.literal("Every road was measured from here"), 30, 70, 30);
            Fx.sound(level, p.position(), Sounds.get("sfx.bell"), .7f, 1);
            for (int i = 1; i <= 7; i++) {
                int note = i;
                Sched.in(20 + 9 * i, () -> Fx.sound(level, p.position(), Sounds.get("sfx.hum_" + note), .6f, 1));
            }
            Sched.in(120, () -> {
                // The egg is the wake-up gift, so the flag waits until it can be handed over.
                if (p.isRemoved() || p.level() != level) {
                    WAKING.remove(p.getUUID());
                    return;
                }
                WkMob goose = MobSystem.spawn(level, "firstmark:gate_goose", p.blockPosition());
                Vec3 ahead = p.getLookAngle().multiply(1, 0, 1).normalize(), honk = p.getEyePosition().add(ahead.scale(3));
                if (goose != null) {
                    // It leaves right in front of the face. Nobody sees what happens on top of their own head.
                    Vec3 face = p.getEyePosition().add(ahead.scale(1.5));
                    if (level.noCollision(goose, goose.getBoundingBox().move(face.subtract(goose.position())))) goose.moveTo(face.x, face.y, face.z, p.getYRot() + 180, 0);
                    Fx.launch(goose, ahead.scale(.3).add(0, .3, 0));
                }
                Fx.popup(level, honk.add(0, .8, 0), "HONK!", 0xE08A30, 1.8f);
                Fx.sound(level, p.position(), Sounds.get("sfx.honk"), 1.2f, 1);
                Keeper.of(p).flag("firstmark:woke", true);
                Hooks.run(p, List.of("give:minecraft:egg*1", "say:There was a goose on you. It has left an egg, and no explanation."));
                WAKING.remove(p.getUUID());
            });
        }
        if (!k.flag("firstmark:mapped") && !k.flag("firstmark:noted") && home > 300 && p.getStats().getValue(Stats.CUSTOM.get(Stats.PLAY_TIME)) > 48000) {
            k.flag("firstmark:noted", true);
            Hooks.run(p, List.of("give:worldkeepers:travel_map*1", "give:firstmark:road_note*1", "say:Post! You are hard to find. The map lady says you left without this."));
        }
        // Just joined, and the screen may still be loading.
        if (p.tickCount > 100) signed(p, k);
        unready(p, k, home);
        WorldSystem.Site porch = WorldSystem.site(s, "firstmark:museum_porch");
        // Only the road gets there. Walking over the grass ends where the road begins to go round.
        if (porch != null && !p.isCreative() && !Facts.get(s, ROAD_OPEN).equals("yes") && porch.center().distSqr(p.blockPosition()) < 48 * 48) {
            Vec3 back = at(s, "turnaround_in");
            if (back != null) {
                Fx.flash(p, 0xFFF4EFE0, 14);
                p.teleportTo(level, back.x, back.y, back.z, p.getYRot(), 0);
                word(level, p.blockPosition(), "TURN BACK.", 0xE9E2D0, "sfx.blink");
                tell(p, "You walked straight on, and the road has brought you here instead.");
            }
        }
        begin(p, k, level);
        longRound(p, level);
        if (p.tickCount % 40 == 0) lamps(level, p);
        WkMob mile = MobSystem.find(level, MILE);
        if (mile != null && mile.isAlive() && mile.distanceTo(p) < 60) {
            if (k.flag("firstmark:rumour_bram")) glint(p, at(s, "elm"));
            if (k.flag("firstmark:rumour_joan")) glint(p, at(s, "third_stone"));
            if (k.flag("firstmark:rumour_wilf")) glint(p, at(s, "lantern"));
        }
    }

    // --- the first twenty minutes -------------------------------------------------------------------------------------

    /** Once a second: what the steps of the beginning need, for each player. Whoever did a thing before its step came has done it. */
    private static void begin(ServerPlayer p, Keeper k, ServerLevel level) {
        if (!p.isAlive() || p.isSpectator()) return;
        trained(p, false);
        // Saves from before 0.3.0 had their three Scribbles right after the food.
        if (k.flag("firstmark:first_fight") && !k.flag("firstmark:first_win")) {
            if (Facts.get(p.server, ROAD_OPEN).equals("yes")) List.of("first_win", "first_upgrade").forEach(f -> learned(p, f));
            else won(p);
        }
        firstFight(p, k, level);
        if (!k.flag("firstmark:first_upgrade") && p.getInventory().contains(s -> s.getItem() instanceof Weapon && CombatSystem.tier(s) > 0)) learned(p, "first_upgrade");
        Vec3 smithy = at(p.server, "smithy");
        if (k.flag("firstmark:first_win") && !k.flag("firstmark:first_upgrade") && smithy != null && smithy.distanceTo(p.position()) < 14)
            BlockPos.findClosestMatch(BlockPos.containing(smithy), 7, 3, pos -> level.getBlockState(pos).is(block("worldkeepers:forge").getBlock())).ifPresent(pos -> glint(p, Vec3.atBottomCenterOf(pos).add(0, -.6, 0)));
        Vec3 boss = at(p.server, "turnaround_in");
        if (step(p, "second_map", "mile") && !k.flag("firstmark:ready") && boss != null && boss.distanceTo(p.position()) < 110) {
            k.flag("firstmark:ready", true);
            ready(p, k);
        }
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

    /** Three Scribbles draw themselves beside the well, one a second. One that got lost is drawn again, one that was beaten counts. */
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
            Fx.popup(level, well.add(0, 3, 0), "SCRIBBLE SCRIBBLE", 0xF4EFE0, 1.6f);
            Fx.sound(level, well, Sounds.get("sfx.pencil"), 1.6f, .8f);
            tell(p, "Beat the three Scribbles. When the ground changes colour, step off it.");
        }
        lot.add(m);
        level.sendParticles(ParticleTypes.CLOUD, m.getX(), m.getY() + 1, m.getZ(), 16, .4, .6, .4, .02);
        if (Hooks.mayHurt(m, p)) m.setTarget(p);
    }

    /** Nobody is there to beat them: they go, and draw themselves again when the player is back. */
    private static void calm(ServerPlayer p) {
        FIRST.getOrDefault(p.getUUID(), List.of()).stream().filter(LivingEntity::isAlive).forEach(WkMob::discard);
    }

    private static void won(ServerPlayer p) {
        FIRST.remove(p.getUUID());
        learned(p, "first_win");
        Hooks.run(p, List.of("give:" + Forge.FIRST.item() + "*" + Forge.FIRST.need(), "xp:300", "say:Marta throws you three bars of Firstmark Steel. \"For your weapon. Bring it to my forge.\""));
    }

    /** Whoever lost the steel for the first upgrade gets it again, once a day. */
    private static void steel(ServerPlayer p) {
        Keeper k = Keeper.of(p);
        int lacks = Forge.FIRST.need() - p.getInventory().countItem(item(Forge.FIRST.item()));
        long day = p.server.overworld().getDayTime() / 24000 + 1;
        if (lacks <= 0 || k.flag("firstmark:first_upgrade") || k.tag().getLong("firstmark:steel") == day) return;
        k.tag().putLong("firstmark:steel", day);
        Hooks.run(p, List.of("give:" + Forge.FIRST.item() + "*" + lacks));
    }

    private static void pack(ServerPlayer p) {
        if (Keeper.of(p).flag("firstmark:packed")) return;
        // Without the mod of the backpacks there is only a kind word.
        if (BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse("travelersbackpack:standard")))
            Hooks.run(p, List.of("give:travelersbackpack:standard*1", "say:A backpack. Hold it and right-click to put it on. H opens it."));
        else Hooks.run(p, List.of("give:minecraft:bundle*1", "say:A bundle. It keeps many small things in one place of your bag."));
        learned(p, "packed");
    }

    private static void glider(ServerPlayer p) {
        Keeper k = Keeper.of(p);
        if (k.flag("firstmark:glider")) return;
        if (Math.max(k.sub("ride").getInt("glider"), k.sub("ride").getInt("given_glider")) < 1 && !p.getInventory().contains(s -> s.is(item("worldkeepers:paper_glider")))) Hooks.run(p, List.of("give:worldkeepers:paper_glider*1"));
        Hooks.run(p, List.of("say:The Paper Glider is now in its own slot in your inventory. Jump, then press jump again in the air to open it."));
        learned(p, "glider");
    }

    /** Once, on the way to the first boss: what one should have, and what is missing. */
    private static void ready(ServerPlayer p, Keeper k) {
        List<String> out = new ArrayList<>();
        if (!k.flag("firstmark:first_spell")) out.add("a technique (key K)");
        if (!k.flag("firstmark:first_upgrade")) out.add("a better weapon (Marta's forge)");
        if (p.getArmorValue() < 1) out.add("armour (Marta)");
        if (!p.getInventory().contains(s -> s.has(net.minecraft.core.component.DataComponents.FOOD))) out.add("food (Bram at the inn)");
        SkillSystem.paper(p, "The first boss is close", (out.isEmpty() ? "You have what you need: a better weapon, a technique, armour and food." : "You still need " + String.join(", ", out) + ".") + "\nEat until you are full. Your weapon belongs in your hand.\nIf you fall, nothing is lost: your things lie in a grave where you fell.");
    }

    private static void glint(ServerPlayer p, Vec3 at) {
        if (at != null) p.serverLevel().sendParticles(p, ParticleTypes.WAX_ON, true, at.x, at.y + 1.6, at.z, 8, .7, .9, .7, 0);
    }

    /** Kept in the save, or a restart at noon costs the whole morning. */
    private static int round(ServerLevel level) {
        String[] kept = Facts.get(level.getServer(), "firstmark:round").split("/");
        return kept.length == 2 && kept[0].equals(String.valueOf(dayOf(level))) ? Integer.parseInt(kept[1]) : 0;
    }

    private static void longRound(ServerPlayer p, ServerLevel level) {
        if (!step(p, "long_round", "ride") || level.getDayTime() % 24000 > 12800) return;
        int round = round(level);
        for (int i = 0; i < ROUND.length; i++) {
            WorldSystem.Site site = WorldSystem.site(p.server, "firstmark:" + ROUND[i]);
            if ((round & 1 << i) != 0 || site == null || !site.box().inflatedBy(6).isInside(p.blockPosition())) continue;
            round |= 1 << i;
            Facts.set(p.server, "firstmark:round", dayOf(level) + "/" + round);
            word(level, p.blockPosition().above(), Integer.bitCount(round) + " OF 6", 0xF2B950, "sfx.quest_step");
            List<String> left = new ArrayList<>();
            for (int k = 0; k < 6; k++) if ((round & 1 << k) == 0) left.add(SPOKEN[k]);
            if (!left.isEmpty()) tell(p, "Still to ride before sundown: " + String.join(", ", left) + ".");
        }
        if (round == 63) {
            Facts.set(p.server, "firstmark:round", null);
            Hooks.signal(p, "firstmark:long_round");
        }
    }

    /** Lit waystation lamps keep Drafts away for 24 blocks. Their places are one fact: "x,y,z;x,y,z". */
    private static void lamps(ServerLevel level, ServerPlayer p) {
        String all = Facts.get(p.server, LAMPS);
        if (all.equals(Facts.UNKNOWN) || Night.on()) return;
        for (String l : all.split(";")) {
            String[] c = l.split(",");
            Vec3 lamp = new Vec3(Integer.parseInt(c[0]) + .5, Integer.parseInt(c[1]), Integer.parseInt(c[2]) + .5);
            if (lamp.distanceToSqr(p.position()) > 64 * 64) continue;
            for (WkMob m : level.getEntitiesOfClass(WkMob.class, AABB.ofSize(lamp, 48, 24, 48), m -> DRAFTS.contains(m.contentId()))) {
                level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 1, m.getZ(), 12, .4, .6, .4, .02);
                Fx.popup(level, m.position().add(0, 2, 0), "SHOO!", 0xFFD27A);
                m.discard();
            }
        }
    }

    /** These answer to a blow as to a right click. */
    private static final List<String> KNOCKS = List.of("firstmark:target_sword", "firstmark:target_bow", "firstmark:target_staff", "firstmark:target_daggers", "firstmark:target_hammer", "firstmark:target_catalyst", "firstmark:third_stone", "firstmark:dropped_lantern");

    private static void uses() {
        CombatSystem.ANSWERS.addAll(KNOCKS);
        for (String t : List.of("sword", "bow", "staff", "daggers", "hammer", "catalyst")) Hooks.use("firstmark:target_" + t, (p, level, pos, stack) -> target(p, level, pos, t));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> {
            String id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString();
            if (player instanceof ServerPlayer p && KNOCKS.contains(id)) Hooks.USES.get(id.replace("dropped_", "")).use(p, p.serverLevel(), pos, p.getMainHandItem());
            return InteractionResult.PASS;
        });
        Hooks.use("firstmark:bell", (p, level, pos, stack) -> {
            if (level.getGameTime() < bellReady) return true;
            bellReady = level.getGameTime() + 50;
            word(level, pos, "DONG!", 0xF0CC70, null);
            Fx.sound(level, Vec3.atCenterOf(pos), Sounds.get("sfx.bell"), 4, .8f);
            for (int n = 1; n <= 2; n++) if (step(p, "blank_night_" + n, "ring") || step(p, "blank_night_" + n, "hold")) return Night.begin(p, n);
            if (Facts.questState.apply(p, "firstmark:blank_night_2").startsWith("done")) {
                if (p.isShiftKeyDown()) return Night.begin(p, 3);
                tell(p, "Crouch and ring it, and the long night comes. It does not end by itself.");
            }
            return true;
        });
        Hooks.use("firstmark:relight", (p, level, pos, stack) -> {
            if (!pay(p, item("firstmark:tallow")) && !pay(p, Items.TORCH)) {
                word(level, pos, "NEEDS A TORCH", 0x9AA0A8, "sfx.deny");
                return true;
            }
            level.setBlockAndUpdate(pos, block("firstmark:waystation_lamp"));
            String old = Facts.get(p.server, LAMPS), here = pos.getX() + "," + pos.getY() + "," + pos.getZ();
            Facts.set(p.server, LAMPS, old.equals(Facts.UNKNOWN) ? here : old + ";" + here);
            level.sendParticles(ParticleTypes.FLAME, pos.getX() + .5, pos.getY() + .7, pos.getZ() + .5, 24, .3, .3, .3, .03);
            word(level, pos, "LIT!", 0xFFD27A, "sfx.fire");
            Hooks.signal(p, "firstmark:relit");
            Hooks.run(p, List.of("xp:30"));
            return true;
        });
        Hooks.use("firstmark:board", (p, level, pos, stack) -> board(p, level, pos));
        Hooks.use("firstmark:rota", (p, level, pos, stack) -> {
            StringBuilder text = new StringBuilder("This week: ");
            if (Facts.get(p.server, "overworld:road").equals("share")) text.append("Bram, the night stretch. ");
            if (Facts.get(p.server, "sleeping_kingdom:resolution").equals("share")) text.append("Bram, two nights over there. ");
            if (Facts.get(p.server, "bone_orchard:resolution").equals("share")) text.append("Dot, a story, two days. ");
            if (Facts.get(p.server, "false_heaven:resolution").equals("share")) text.append("Lew, the bell. ");
            tell(p, text + "Swaps: ask first.");
            return true;
        });
        Hooks.use("firstmark:third_stone", (p, level, pos, stack) -> {
            WkMob mile = MobSystem.find(level, MILE);
            if (level.getGameTime() < stoneReady) word(level, pos, "OW, MY FOOT", 0x9AA0A8, "sfx.hit_stone");
            else if (mile != null && mile.getTarget() != null) {
                stoneReady = level.getGameTime() + 700;
                mile.stagger(70);
                Fx.shake(level, mile.position(), 40, 1.5f, 12);
                word(level, pos, "THUNK!", 0xF2B950, "sfx.boss_stagger");
            } else word(level, pos, "THUNK.", 0xC2A878, "sfx.hit_stone");
            return true;
        });
        Hooks.use("firstmark:lantern", (p, level, pos, stack) -> {
            lightUntil = level.getGameTime() + 600;
            level.sendParticles(ParticleTypes.END_ROD, pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5, 30, .3, .8, .3, .04);
            word(level, pos, "IT LOOKS!", 0xFFD27A, "sfx.ready");
            return true;
        });
        Hooks.use("firstmark:road_end", (p, level, pos, stack) -> {
            if (!Facts.get(p.server, ROAD_OPEN).equals("yes")) {
                word(level, pos, "NOT YET", 0x9AA0A8, "sfx.deny");
                tell(p, "A square hole, a peg wide. The road is still moving.");
                return false;
            }
            pay(p, item("firstmark:survey_peg"));
            Fx.ring(level, ParticleTypes.END_ROD, Vec3.atCenterOf(pos).add(0, .8, 0), 2, 30);
            word(level, pos, "MUSEUM. 1.", 0x6AA0FF, "sfx.quest_step");
            tell(p, "The road lies still. It knows where it is going.");
            Sched.in(30, () -> {
                if (p.isAlive() && p.level() == level) FirstmarkExtra.mile(p);
                else level.players().stream().filter(o -> o.isAlive() && o.blockPosition().closerThan(pos, 24)).findFirst().ifPresent(FirstmarkExtra::mile);
            });
            return true;
        });
        Hooks.use("firstmark:sow", (p, level, pos, stack) -> {
            if (!pay(p, Items.WHEAT_SEEDS) && !pay(p, item("firstmark:barley"))) {
                word(level, pos, "NEEDS SEED", 0x9AA0A8, "sfx.deny");
                return false;
            }
            level.setBlockAndUpdate(pos, Blocks.GRASS_BLOCK.defaultBlockState());
            for (BlockPos q : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
                level.setBlockAndUpdate(q, Blocks.GRASS_BLOCK.defaultBlockState());
                if (level.getBlockState(q.above()).isAir()) level.setBlockAndUpdate(q.above(), block("firstmark:barley"));
            }
            word(level, pos, "SOWN!", 0x7C9A4E, "sfx.pop");
            WkMob acre = MobSystem.find(level, "firstmark:blank_acre");
            if (acre != null && acre.isAlive()) {
                acre.stagger(50);
                acre.setHealth(Math.max(1, acre.getHealth() - acre.getMaxHealth() * .15f));
            }
            return true;
        });
        Hooks.use("firstmark:ferry", (p, level, pos, stack) -> {
            Vec3 a = at(p.server, "ferry_north"), b = at(p.server, "ferry_south");
            if (a == null || b == null) return false;
            Vec3 to = p.position().distanceToSqr(a) > p.position().distanceToSqr(b) ? a : b;
            Item coin = item("worldkeepers:coin");
            if (!p.isCreative() && p.getInventory().countItem(coin) < 1) {
                tell(p, "Over is a penny. Back is a penny.");
                return false;
            }
            word(level, pos, "HEAVE!", 0x8AB0C0, "sfx.bell");
            Fx.flash(p, 0xFF203038, 30);
            UUID id = p.getUUID();
            Sched.in(12, () -> {
                ServerPlayer q = level.getServer().getPlayerList().getPlayer(id);
                // The penny is taken only when the crossing happens, so a quit or a death keeps it.
                if (q == null || !q.isAlive() || q.level() != level || !pay(q, coin)) return;
                q.teleportTo(level, to.x, to.y, to.z, q.getYRot(), q.getXRot());
            });
            return true;
        });
    }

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
        level.addFreshEntity(jump);
        Sched.in(12, () -> {
            jump.discard();
            Fx.sound(level, p.position(), Sounds.get("sfx.equip"), 1, 1);
        });
        StorySystem.give(p, stack);
        Hooks.run(p, List.of("say:" + (type.equals("daggers") ? "New daggers" : "A new " + type) + " for you, in your bag. " + HOW.get(type)));
    }

    /** Bram's ladle is a hammer too, but only borrowed. */
    private static boolean has(ServerPlayer p, String type) {
        Item ladle = item("firstmark:good_ladle");
        return p.getInventory().contains(s -> s.getItem() instanceof Weapon w && w.type == Type.of(type) && !s.is(ladle));
    }

    /** What a class comes with, once for each: its weapon in the hand, and Marta's set. Whoever chose before 0.2.2 gets it later. */
    private static void equip(ServerPlayer p, Keeper k) {
        String id = k.tag().getString("class"), type = TRADE.get(id), once = "firstmark:class_" + id;
        if (type == null || p.isDeadOrDying()) return;
        boolean road = Facts.get(p.server, ROAD_OPEN).equals("yes"), had = has(p, type);
        if (!road) coat(p);
        if (k.flag(once)) return;
        k.flag(once, true);
        if (!had) {
            ItemStack old = p.getMainHandItem();
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("worldkeepers:keeper_" + type)));
            if (!old.isEmpty()) StorySystem.give(p, old);
        }
        // The page of the techniques opens by itself the first time. The card with the keys comes when one is learned.
        if (!road && !Tree.trained(k.tag())) Sched.in(5, () -> SkillSystem.plan(p));
        else if (!had || !road) SkillSystem.card(p, id);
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

    /** Once for everybody who has a class, however long ago they chose it: the wages of the old side quest. */
    private static void signed(ServerPlayer p, Keeper k) {
        CompoundTag paid = k.sub("paid");
        if (!TRADE.containsKey(k.tag().getString("class"))) return;
        equip(p, k);
        if (paid.getBoolean("firstmark:six_targets")) return;
        paid.putBoolean("firstmark:six_targets", true);
        Hooks.run(p, List.of("give:worldkeepers:coin*6", "give:minecraft:cooked_beef*4", "say:Marta gives you six coins and something to eat."));
    }

    /** Whoever leaves for the first boss with no class hears once where to get one. The step stays in "What now?". */
    private static void unready(ServerPlayer p, Keeper k, double home) {
        if (home < 150 || !k.tag().getString("class").isEmpty() || k.flag("firstmark:unready") || Facts.get(p.server, ROAD_OPEN).equals("yes")) return;
        k.flag("firstmark:unready", true);
        Fx.title(p, Component.literal("You have no class yet"), Component.literal("Marta in Firstmark has one for you"), 10, 90, 20);
        Hooks.run(p, List.of("say:Go back to Marta, the smith on the east side of Firstmark. She has armour, a weapon and a class for you. Without them the road will win. Press U and follow the light."));
    }

    /** One rumour a day. By the next morning somebody has acted on it. */
    private static boolean board(ServerPlayer p, ServerLevel level, BlockPos pos) {
        // One slip and one answer for each player.
        String key = "firstmark_board";
        CompoundTag tag = Keeper.of(p).tag();
        long now = dayOf(level), old = tag.getLong(key) - 1;
        if (old < 0) {
            tag.putLong(key, now + 1);
            word(level, pos, "PINNED", 0xE9E2D0, "sfx.paper");
            tell(p, "You pin up what you saw on the road. By morning somebody will have done something about it.");
        } else if (old >= now) {
            tell(p, "Your slip hangs there. Three people have already written underneath.");
        } else {
            Object[][] news = {{"An iron seam by the downs. A camp has gone up. Your share is behind the bar.", "give:minecraft:raw_iron*8"}, {"Hunters went out after your rutback. They brought it back in slices.", "give:firstmark:rut_bacon*4"}, {"Somebody found the purse you mentioned, and somebody else says it is yours.", "give:worldkeepers:coin*9"},
                    {"A pedlar read your slip, went round the long way, and is grateful.", "give:worldkeepers:honey_drop*3"}, {"The stone you described had a crack in it. This fell out.", "give:firstmark:waystone_chip*1"}, {"Nobody believed the bit about the signpost. They went to look. They believe it now.", "give:worldkeepers:spilled_ink*4"}};
            Object[] today = news[(int) (old % news.length)];
            tag.remove(key);
            word(level, pos, "NEWS!", 0xF2B950, "sfx.pickup");
            Hooks.run(p, List.of((String) today[1], "xp:25", "say:" + today[0]));
        }
        return true;
    }

    private static void pony(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        String name = p.getGameProfile().getName() + "'s post pony";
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
        word(level, h.blockPosition().above(), "GOOD GIRL", 0xA87848, "sfx.pop");
    }

    private static void effects() {
        Hooks.effect("firstmark:cord", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                if (p.tickCount % 10 != 0 || !p.isShiftKeyDown()) return;
                HitResult hit = p.pick(160, 1, false);
                if (hit.getType() != HitResult.Type.MISS) tell(p, Math.round(hit.getLocation().distanceTo(p.position())) + " paces");
            }
        });
        Hooks.effect("firstmark:gate_road", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                return p.level().getBrightness(net.minecraft.world.level.LightLayer.BLOCK, p.blockPosition()) >= 8 ? damage * .8f : damage;
            }
        });
        Hooks.effect("firstmark:whistle", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                return source.getEntity() instanceof WkMob m && DRAFTS.contains(m.contentId()) ? damage * .75f : damage;
            }
        });
        Hooks.effect("firstmark:button", new Hooks.Effect() {
            @Override
            public void kill(ServerPlayer p, LivingEntity target) {
                if (target instanceof WkMob && p.getRandom().nextFloat() < .2f) Hooks.run(p, List.of("give:worldkeepers:coin*1"));
            }
        });
    }

    /** Inch moves house, and people with a second job are away. */
    private static void day(MinecraftServer s) {
        ServerLevel level = s.overworld();
        List<ServerPlayer> online = s.getPlayerList().getPlayers();
        if (online.isEmpty() || dayOf(level) == today || Night.on() || WorldSystem.site(s, CITY) == null) return;
        today = dayOf(level);
        if (today >= 3) MobSystem.place(s, "firstmark:inch", "firstmark:" + INCH[(int) (today / 3 % INCH.length)]);
        String[][] shifts = {{"bram", "sleeping_kingdom", "kitchen"}, {"dot", "bone_orchard", "crossing"}, {"lew", "false_heaven", "ferry_north"}};
        for (String[] w : shifts) {
            if (!Facts.get(s, w[1] + ":resolution").equals("share")) continue;
            if ((today % 7 == 2 || today % 7 == 5) && !Quests.wanted(s, "firstmark:" + w[0])) MobSystem.remove(s, "firstmark:" + w[0]);
            else MobSystem.place(s, "firstmark:" + w[0], "firstmark:" + w[2]);
        }
    }

    // --- the Lost Mile ----------------------------------------------------------------------------------------------
    private static List<ServerPlayer> fighters(WkMob mob, double radius) {
        return ((ServerLevel) mob.level()).getPlayers(p -> p.distanceTo(mob) < radius && Hooks.mayHurt(mob, p));
    }

    /** Counts to one and falls on a place. Then it is stuck. A swung lantern chooses the place. */
    private static boolean deadEnd(WkMob mob, LivingEntity target, JsonObject attack, int tick) {
        ServerLevel level = (ServerLevel) mob.level();
        if (tick == 0) {
            Vec3 lantern = at(level.getServer(), "lantern");
            boolean lit = level.getGameTime() < lightUntil && lantern != null;
            lightUntil = 0;
            SPOTS.put(mob, List.of(lit ? lantern : target.position()));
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
        Fx.popup(level, at.add(0, 2.5, 0), "DEAD END!", 0xFFFFFF, 1.8f);
        Fx.sound(level, at, Sounds.get("sfx.slam"), 2, .8f);
        Fx.shake(level, at, 40, 2, 16);
        mob.stagger(80);
        return true;
    }

    /** The paving carries everybody toward the head. The dead elm holds its ground. */
    private static boolean pavingRun(WkMob mob, LivingEntity target, JsonObject attack, int tick) {
        ServerLevel level = (ServerLevel) mob.level();
        Vec3 elm = at(level.getServer(), "elm");
        for (ServerPlayer p : fighters(mob, 40)) {
            Vec3 to = mob.position().subtract(p.position()).multiply(1, 0, 1);
            if (elm != null && p.position().distanceTo(elm) < 6 || to.length() < 2.5 || !p.onGround()) continue;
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

    // --- the Blank Night --------------------------------------------------------------------------------------------
    private static final class Night {
        private static final String[] GATES = {"gate_marker", "gate_west", "gate_reed"};
        private static final String[][] HELP = {{"buried_sun", "works_fitter", "wim", "stoke_shift"}, {"last_migration", "gerda", "dob", "road_turn"}, {"sleeping_kingdom", "bed_cart", "cuthbert", "duke"}, {"bone_orchard", "sitter", "barley_cart", "lammas"},
                {"borrowed_moon", "surveyor", "joss", "pim_none"}, {"seventh_expedition", "tib", "blount", "birdie"}, {"false_heaven", "polite_auditor", "gardener", "rudd"}};
        private static final String TAG = "firstmark_night", MILITIA = "firstmark:militia";
        private static final List<WkMob> WATCH = new ArrayList<>();
        private static final Set<UUID> LEFT = new HashSet<>();
        private static final List<String[]> CAME = new ArrayList<>();
        private static final Map<UUID, Vec3> WAS = new HashMap<>();
        private static ServerBossEvent bar;
        private static int number, wave, colour, pause, age, alone, spent;

        static boolean on() {
            return number > 0;
        }

        static int militia(MinecraftServer s) {
            String n = Facts.get(s, MILITIA);
            return n.equals(Facts.UNKNOWN) ? 0 : Integer.parseInt(n);
        }

        /** The long night has no last wave. */
        private static int last() {
            return number == 1 ? 3 : number == 2 ? 4 : Integer.MAX_VALUE;
        }

        static void forget() {
            number = 0;
            WATCH.forEach(m -> m.discard());
            WATCH.clear();
            WAS.clear();
            LEFT.clear();
            CAME.clear();
            if (bar != null) bar.removeAllPlayers();
            bar = null;
        }

        static boolean begin(ServerPlayer by, int n) {
            if (on()) return true;
            MinecraftServer s = by.server;
            ServerLevel level = s.overworld();
            Vec3 stone = at(s, "first_stone");
            if (stone == null) return false;
            forget();
            number = n;
            wave = 0;
            colour = 100;
            pause = 16;
            alone = 0;
            bar = new ServerBossEvent(Component.literal("Colour left in the square"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);
            level.setDayTime(dayOf(level) * 24000 + (level.getDayTime() % 24000 > 13500 ? level.getDayTime() % 24000 : 13500));
            Facts.set(s, NIGHT, "on");
            if (n < 3) Hooks.signal(by, n == 1 ? "firstmark:night_begun_1" : "firstmark:night_begun_2");
            spent = militia(s);
            for (int i = spent; i > 0; i--) {
                WkMob m = MobSystem.spawn(level, "firstmark:watchman", ground(level, stone.x + Math.cos(i) * 7, stone.z + Math.sin(i) * 7));
                if (m == null) continue;
                m.addTag(TAG);
                m.setPersistenceRequired();
                WATCH.add(m);
            }
            for (String[] h : HELP) {
                int o = List.of("keep", "free", "share").indexOf(Facts.get(s, h[0] + ":resolution"));
                if (o < 0) continue;
                double a = CAME.size() * Math.PI * 2 / 7;
                MobSystem.place(level, "firstmark:" + h[o + 1], ground(level, stone.x + Math.cos(a) * 9, stone.z + Math.sin(a) * 9));
                CAME.add(new String[]{h[0], h[o + 1], String.valueOf(o)});
            }
            // Kept until the night ends, so a restart can hire the same watch again.
            here(level, stone).forEach(p -> Fx.title(p, Component.literal("The Blank Night"), Component.literal(CAME.isEmpty() ? "Keep them off the First Stone" : CAME.size() + " came when they heard the bell"), 10, 60, 20));
            return true;
        }

        private static List<ServerPlayer> here(ServerLevel level, Vec3 stone) {
            return level.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.position().distanceTo(stone) < 130);
        }

        private static BlockPos ground(ServerLevel level, double x, double z) {
            return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(x, 0, z));
        }

        static void tick(MinecraftServer s) {
            if (!on()) return;
            ServerLevel level = s.overworld();
            Vec3 stone = at(s, "first_stone");
            if (stone == null) return;
            List<ServerPlayer> here = here(level, stone);
            alone = here.isEmpty() ? alone + 1 : 0;
            if (alone > 60 || colour <= 0) {
                end(s, level, stone, false);
                return;
            }
            Set.copyOf(bar.getPlayers()).stream().filter(p -> !here.contains(p)).forEach(bar::removePlayer);
            here.forEach(bar::addPlayer);
            bar.setProgress(Math.clamp(colour / 100f, 0, 1));
            // Sleep and /time jump to the next morning. The night lasts until the last wave, so back into the same one.
            long tod = level.getDayTime() % 24000;
            if (tod < 12500) level.setDayTime(Math.max(0, dayOf(level) - 1) * 24000 + 18000);
            else if (tod > 21500) level.setDayTime(level.getDayTime() - 3000);
            if (LEFT.isEmpty()) {
                if (pause-- > 0) return;
                if (wave == last()) {
                    end(s, level, stone, true);
                    return;
                }
                send(level, stone, here);
                return;
            }
            drive(level, stone);
            if (s.getTickCount() % 60 == 0) help(level, stone, here);
            if (s.getTickCount() % 20 == 0) stand(level, stone);
            if (++age > 480) LEFT.forEach(id -> {
                if (level.getEntity(id) instanceof WkMob m) m.discard();
            });
        }

        private static void send(ServerLevel level, Vec3 stone, List<ServerPlayer> here) {
            wave++;
            age = 0;
            double more = 1 + .5 * (here.size() - 1);
            boolean boss = number < 3 ? wave == last() : wave % 3 == 0;
            int late = Math.max(0, wave - 3);
            for (int g = 0; g < Math.min(wave, 3); g++) {
                Vec3 gate = at(level.getServer(), GATES[g]);
                if (gate == null) continue;
                List<String> who = new ArrayList<>(Collections.nCopies(Math.min(4, (int) ((wave == 1 ? 2 : 1) * more) + late / 4), "worldkeepers:scribble"));
                if (wave > 1 && g == 0) who.addAll(Collections.nCopies(Math.min(3, (int) more + late / 4), "worldkeepers:outline"));
                if (wave > 1 && g == 1) who.addAll(Collections.nCopies(1 + late / 6, "worldkeepers:smudge"));
                if (wave > 2 && g == 2) who.add("worldkeepers:eraser");
                if (boss && g == 0) who.add(number == 1 || number == 3 && wave % 2 == 1 ? "firstmark:the_correction" : "firstmark:the_fair_copy");
                Vec3 in = stone.subtract(gate).multiply(1, 0, 1).normalize();
                for (String id : who) {
                    double along = level.random.nextDouble() * 5, across = level.random.nextDouble() * 4 - 2;
                    boolean leader = id.startsWith("firstmark:");
                    // A leader sleeps until somebody is near, so it starts in the street before the stone and not outside the gate.
                    WkMob m = MobSystem.spawn(level, id, leader ? ground(level, stone.x - in.x * 14, stone.z - in.z * 14) : ground(level, gate.x + in.x * along - in.z * across, gate.z + in.z * along + in.x * across));
                    if (leader) Sched.in(40, () -> level.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.position().distanceTo(stone) < 130).stream().min(Comparator.comparingDouble(p -> p.position().distanceToSqr(stone))).ifPresent(p -> MobSystem.wake(p, id)));
                    if (m == null) continue;
                    m.setPersistenceRequired();
                    m.addTag(TAG);
                    LEFT.add(m.getUUID());
                }
                level.sendParticles(ParticleTypes.CLOUD, gate.x, gate.y + 2, gate.z, 60, 3, 2, 3, .03);
            }
            String text = wave == 1 ? "They come by the Marker Gate" : wave == 2 ? "Two gates" : boss ? "All three gates, and something large" : "All three gates";
            String name = number == 3 ? "Wave " + wave : wave == last() ? "Last lot" : wave == 1 ? "First lot" : wave == 2 ? "Second lot" : "Third lot";
            here.forEach(p -> {
                Fx.title(p, Component.literal(name), Component.literal(text), 5, 45, 15);
                p.playNotifySound(Sounds.get("sfx.bell"), net.minecraft.sounds.SoundSource.PLAYERS, 1.4f, .8f);
            });
        }

        /** Drafts that fight nobody walk on, in stretches their pathfinding can manage. */
        private static void drive(ServerLevel level, Vec3 stone) {
            for (UUID id : List.copyOf(LEFT)) {
                if (!(level.getEntity(id) instanceof WkMob m) || !m.isAlive()) {
                    // An unloaded Draft would block the night, so it counts as gone.
                    LEFT.remove(id);
                    continue;
                }
                Vec3 to = stone.subtract(m.position()).multiply(1, 0, 1);
                boolean leader = m.kind().equals("miniboss");
                if (to.length() < 5 && (!leader || m.getTarget() == null || age % 6 == 0)) {
                    colour -= leader ? 3 : 5;
                    Fx.popup(level, m.position().add(0, 2.5, 0), "RUB RUB", 0xE58C94);
                    Fx.sound(level, m.position(), Sounds.get("sfx.freeze"), 1, 1.2f);
                    if (!leader) {
                        LEFT.remove(id);
                        m.discard();
                    }
                } else if (m.getTarget() == null || m.distanceTo(m.getTarget()) > 14) {
                    Vec3 next = m.position().add(to.normalize().scale(Math.min(14, to.length())));
                    BlockPos g = ground(level, next.x, next.z);
                    m.getNavigation().moveTo(g.getX() + .5, g.getY(), g.getZ() + .5, 1.1);
                }
            }
            // Whoever is stuck behind a house for ten seconds, with nobody to fight, is set down a few steps further on.
            if (age % 20 == 19) for (UUID id : LEFT) {
                if (!(level.getEntity(id) instanceof WkMob m)) continue;
                Vec3 was = WAS.put(id, m.position()), to = stone.subtract(m.position()).multiply(1, 0, 1);
                if (was == null || was.distanceTo(m.position()) > 1.5 || to.length() < 5 || level.getNearestPlayer(m, 6) != null) continue;
                BlockPos g = ground(level, m.getX() + to.normalize().x * 5, m.getZ() + to.normalize().z * 5);
                level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 1, m.getZ(), 10, .4, .6, .4, .02);
                m.teleportTo(g.getX() + .5, g.getY(), g.getZ() + .5);
            }
            if (LEFT.isEmpty()) pause = 20;
        }

        /** What players prepared: barricades hold Drafts up, night lamps melt them, the hired watch hits them. */
        private static void stand(ServerLevel level, Vec3 stone) {
            Block wall = block("firstmark:barricade").getBlock(), lamp = block("firstmark:night_lamp").getBlock();
            for (UUID id : LEFT) {
                if (!(level.getEntity(id) instanceof WkMob m) || !m.isAlive()) continue;
                boolean leader = m.kind().equals("miniboss");
                for (BlockPos q : BlockPos.betweenClosed(m.blockPosition().offset(-5, -1, -5), m.blockPosition().offset(5, 2, 5))) {
                    BlockState s = level.getBlockState(q);
                    if (s.is(lamp)) {
                        m.hurt(level.damageSources().magic(), (float) m.whole() * (leader ? .008f : .09f));
                        Fx.line(level, ParticleTypes.FLAME, Vec3.atCenterOf(q).add(0, .4, 0), m.getBoundingBox().getCenter(), .6);
                        break;
                    }
                    if (!s.is(wall) || leader || !q.closerThan(m.blockPosition(), 2.5)) continue;
                    m.stagger(24);
                    if (level.random.nextFloat() < .16f) level.destroyBlock(q, true);
                    else Fx.popup(level, Vec3.atCenterOf(q).add(0, 1.2, 0), "EXCUSE ME", 0xC2A878, .8f);
                    break;
                }
            }
            for (WkMob w : WATCH) {
                if (!w.isAlive()) continue;
                WkMob foe = null;
                for (UUID id : LEFT) if (level.getEntity(id) instanceof WkMob m && m.isAlive() && m.position().distanceTo(stone) < 26 && (foe == null || m.distanceTo(w) < foe.distanceTo(w))) foe = m;
                if (foe == null) continue;
                w.getNavigation().moveTo(foe, 1.25);
                if (w.distanceTo(foe) > 3.6) continue;
                foe.hurt(level.damageSources().mobAttack(w), (float) foe.whole() * (foe.kind().equals("miniboss") ? .008f : .22f));
                Fx.popup(level, foe.position().add(0, 2.2, 0), "OI!", 0xF2B950);
            }
        }

        /** Every world helps in its own way. Keep hits one of them hard, Free hits two, Share hits one and mends a player. */
        private static void help(ServerLevel level, Vec3 stone, List<ServerPlayer> here) {
            List<WkMob> foes = new ArrayList<>();
            for (UUID id : LEFT) if (level.getEntity(id) instanceof WkMob m && m.position().distanceTo(stone) < 34) foes.add(m);
            foes.sort(Comparator.comparingDouble(m -> m.position().distanceToSqr(stone)));
            if (foes.isEmpty()) return;
            String[] h = CAME.isEmpty() ? null : CAME.get((int) (level.getGameTime() / 60 % CAME.size()));
            if (h == null) return;
            int o = Integer.parseInt(h[2]);
            WkMob friend = MobSystem.find(level, "firstmark:" + h[1]);
            Vec3 from = friend == null ? stone.add(0, 2, 0) : friend.getEyePosition();
            for (WkMob m : foes.subList(0, Math.min(foes.size(), o == 1 ? 2 : 1))) {
                boolean leader = m.kind().equals("miniboss");
                m.hurt(level.damageSources().magic(), (float) m.whole() * (leader ? .03f : o == 0 ? .6f : .4f));
                Vec3 at = m.getBoundingBox().getCenter();
                switch (h[0]) {
                    case "buried_sun" -> {
                        m.igniteForSeconds(3);
                        Fx.line(level, ParticleTypes.FLAME, from, at, .5);
                    }
                    case "last_migration" -> m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                    case "sleeping_kingdom" -> m.stagger(50);
                    case "bone_orchard" -> Fx.line(level, ParticleTypes.HAPPY_VILLAGER, from, at, .5);
                    case "borrowed_moon" -> {
                        if (!leader) Fx.launch(m, new Vec3(0, .9, 0));
                    }
                    case "seventh_expedition" -> level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 2, .3, .3, .3, 0);
                    default -> colour = Math.min(100, colour + 2);
                }
                Fx.line(level, ParticleTypes.CRIT, from, at, .6);
                Fx.popup(level, at.add(0, 1.4, 0), Map.of("buried_sun", "FWOOSH!", "last_migration", "WHOA THERE!", "sleeping_kingdom", "SHH!", "bone_orchard", "THORNS!", "borrowed_moon", "UP YOU GO!", "seventh_expedition", "BOOM?", "false_heaven", "PLEASE LEAVE!").get(h[0]), 0xF2B950);
            }
            if (o == 2 || h[0].equals("bone_orchard")) here.stream().min(Comparator.comparingDouble(LivingEntity::getHealth)).ifPresent(p -> p.heal(3));
        }

        private static void end(MinecraftServer s, ServerLevel level, Vec3 stone, boolean won) {
            int n = number, held = Math.max(0, wave - 1);
            for (UUID id : LEFT) if (level.getEntity(id) instanceof WkMob m) m.discard();
            for (String[] h : CAME) MobSystem.place(s, "firstmark:" + h[1], "firstmark:lot_" + h[0]);
            List<ServerPlayer> here = here(level, stone);
            forget();
            Facts.set(s, NIGHT, "off");
            Facts.set(s, MILITIA, String.valueOf(Math.max(0, militia(s) - spent)));
            spent = 0;
            for (ServerPlayer p : here) {
                Fx.title(p, Component.literal(won ? "Morning" : n == 3 ? held + (held == 1 ? " wave" : " waves") : "The square is white"), Component.literal(won ? "The inn is full" : n == 3 ? "Then it was morning, and everybody was still there" : "It washes out by noon. Ring again when you are ready"), 20, 80, 30);
                p.playNotifySound(Sounds.get(won ? "sfx.quest_done" : "sfx.dark"), net.minecraft.sounds.SoundSource.PLAYERS, 1, 1);
            }
            for (ServerPlayer p : here) {
                Keeper k = Keeper.of(p);
                String prize = n < 3 ? "firstmark:drop_" + n : held >= 6 ? "firstmark:drop_3" : null;
                if (n == 3 && held >= 10 && k.flag("firstmark:drop_3")) prize = "firstmark:drop_4";
                if ((won || n == 3) && prize != null && !k.flag(prize)) {
                    k.flag(prize, true);
                    Hooks.run(p, List.of("give:firstmark:drop_of_colour*1", "say:It lay under the First Stone in the morning. One drop, very bright."));
                }
                if (n != 3 || held < 1) continue;
                Feats.record(p, "firstmark:long_night", held);
                if (held >= 8) Feats.earn(p, "firstmark:long_night");
                Hooks.run(p, List.of("give:worldkeepers:coin*" + Math.min(64, held * 6), "xp:" + held * 60));
            }
            level.setDayTime((dayOf(level) + 1) * 24000 + 500);
            if (won && !here.isEmpty()) Hooks.signal(here.getFirst(), n == 1 ? "firstmark:night_held_1" : "firstmark:night_held_2");
        }
    }
}
