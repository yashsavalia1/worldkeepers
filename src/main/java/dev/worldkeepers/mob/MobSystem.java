package dev.worldkeepers.mob;

import com.google.gson.JsonElement;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.core.*;
import dev.worldkeepers.skills.SkillSystem;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;

import java.util.*;

/** Creatures, bosses and people from the content sections {@code mobs} and {@code npcs}. */
public final class MobSystem {
    public interface Talk {
        void talk(ServerPlayer player, WkNpc npc);
    }

    /** What a right click on a person does. The story system sets it. */
    public static Talk onTalk = (player, npc) -> npc.chat();

    public static EntityType<WkNpc> NPC;
    public static EntityType<WkShot> SHOT;
    public static final Map<String, SpawnEggItem> EGGS = new LinkedHashMap<>();

    /** The builder only looks this name up in the data fixer and logs an error for every id the game does not know. */
    private static final String KNOWN = "pig";

    private MobSystem() {}

    public static void init() {
        PayloadTypeRegistry.playS2C().register(Danger.Shape.TYPE, Danger.Shape.CODEC);
        PayloadTypeRegistry.playS2C().register(Danger.Speech.TYPE, Danger.Speech.CODEC);
        PayloadTypeRegistry.playS2C().register(Show.TYPE, Show.CODEC);
        CombatSystem.LISTENERS.add(new CombatSystem.Listener() {
            @Override
            public void landed(ServerPlayer p, LivingEntity target, ItemStack weapon, float damage, boolean heavy) {
                if (heavy && target instanceof WkMob m) m.finisher(p, damage);
            }
        });
        // Beds only know the game's own monsters. In the Sleeping Kingdom falling asleep is what you do.
        EntitySleepEvents.ALLOW_SLEEPING.register((p, at) -> p.isCreative() || Worldkeepers.ns(p.level()).equals("sleeping_kingdom")
                || p.level().getEntitiesOfClass(WkMob.class, new AABB(at).inflate(8, 5, 8), WkMob::keepsAwake).isEmpty() ? null : Player.BedSleepingProblem.NOT_SAFE);
        SHOT = Registry.register(BuiltInRegistries.ENTITY_TYPE, Worldkeepers.id("shot"),
                EntityType.Builder.<WkShot>of(WkShot::new, MobCategory.MISC).sized(.45f, .45f).clientTrackingRange(6).updateInterval(2).noSave().noSummon().build("shot"));
        NPC = Registry.register(BuiltInRegistries.ENTITY_TYPE, Worldkeepers.id("npc"),
                EntityType.Builder.<WkNpc>of(WkNpc::new, MobCategory.MISC).sized(.6f, 1.8f).clientTrackingRange(8).build(KNOWN));
        FabricDefaultAttributeRegistry.register(NPC, WkMob.attributes(MobDef.NONE));
        Content.each("mobs", (ns, j) -> register(new MobDef(j.get("id").getAsString(), j)));
        Content.each("npcs", (ns, j) -> {
            MobDef d = new MobDef(j.get("id").getAsString(), j);
            MobDef.ALL.put(d.id, d);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(e -> EGGS.values().forEach(e::accept));

        WorldSystem.onMark("npc", (level, id, pos, site) -> {
            if (!MobData.of(level.getServer()).places.containsKey(id)) place(level, id, pos);
        });
        WorldSystem.onMark("boss", (level, id, pos, site) -> boss(level, id, pos));
        WorldSystem.onMark("mob", (level, arg, pos, site) -> {
            String[] s = arg.split(":");
            String id = s[0] + ":" + s[1];
            if (MobDef.of(id).boss()) boss(level, id, pos);
            else if (MobDef.ALL.containsKey(id)) MobData.of(level.getServer()).den(level, id, s.length > 2 ? Integer.parseInt(s[2]) : 1, pos);
            else Worldkeepers.LOG.error("Mark for unknown creature {}", arg);
        });
        WorldSystem.onMark("rematch", (level, id, pos, site) -> {
            MobData data = MobData.of(level.getServer());
            data.stones.put(GlobalPos.of(level.dimension(), pos.immutable()), id);
            data.setDirty();
            level.setBlockAndUpdate(pos, stone());
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (!(player instanceof ServerPlayer p) || hand != InteractionHand.MAIN_HAND || !(level instanceof ServerLevel l)) return InteractionResult.PASS;
            String id = MobData.of(l.getServer()).stones.get(GlobalPos.of(l.dimension(), hit.getBlockPos()));
            if (id == null) return InteractionResult.PASS;
            if (!p.isSecondaryUseActive()) rematch(p, l, id, hit.getBlockPos());
            else if (encore(p, id)) Fx.popup(l, Vec3.atCenterOf(hit.getBlockPos()).add(0, 1.2, 0), "ONCE MORE!", 0xC060FF, 2);
            return InteractionResult.SUCCESS;
        });

        Hooks.doer("wake", (p, id) -> wake(p, id));
        Hooks.doer("spawn", (p, arg) -> {
            String[] s = arg.split("\\*");
            for (int i = 0, n = s.length > 1 ? Integer.parseInt(s[1]) : 1; i < n; i++) spawn(p.serverLevel(), s[0], beside(p, 5));
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 10 == 0) {
                MobData.of(server).tick(server);
                Fight.sweep();
            }
            Spawner.tick(server);
            Show.tick(server);
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> Show.reset());
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((e, source) -> {
            if (e instanceof ServerPlayer p) fell(p);
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((old, now, alive) -> {
            CompoundTag fell = Keeper.of(now).sub("fell");
            if (!fell.getBoolean("say")) return;
            fell.remove("say");
            now.sendSystemMessage(kinder(now));
        });
    }

    private static final int PATIENCE = 2;

    /** Counts defeats at each boss. After the second one on a hard level somebody says that it can be changed, once for each boss. */
    static void fell(ServerPlayer p) {
        WkMob boss = p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(80, 40, 80), m -> m.fight != null && m.fight.fights(p)).stream().findFirst().orElse(null);
        if (boss == null) return;
        CompoundTag fell = Keeper.of(p).sub("fell");
        int n = fell.getInt(boss.contentId()) + 1;
        fell.putInt(boss.contentId(), n);
        String told = "told " + boss.contentId();
        if (n < PATIENCE || fell.getBoolean(told) || Difficulty.of(p.server).ordinal() < Difficulty.CRUEL.ordinal()) return;
        fell.putBoolean(told, true);
        fell.putBoolean("say", true);
    }

    static Component kinder(ServerPlayer p) {
        boolean may = p.server.isSingleplayerOwner(p.getGameProfile()) || p.hasPermissions(2);
        String level = Difficulty.of(p.server) == Difficulty.CRUEL ? "Cruel" : "Merciless", how = "press J, then the cog wheel, then Difficulty.";
        return Component.literal("This world is set to " + level + ", and most people lose here. " + (may ? "You can make it kinder at any time: " + how : "Whoever runs this world can make it kinder at any time: " + how)).withColor(0xF2C14E);
    }

    private static void register(MobDef d) {
        ResourceLocation id = ResourceLocation.parse(d.id);
        EntityType<WkMob> type = Registry.register(BuiltInRegistries.ENTITY_TYPE, id, EntityType.Builder.<WkMob>of(WkMob::new, MobCategory.MISC)
                .sized(d.width, d.height).eyeHeight(d.height * .85f).clientTrackingRange(d.boss() ? 10 : d.width >= 6 ? 14 : 6).updateInterval(2).build(KNOWN));
        MobDef.ALL.put(d.id, d);
        MobDef.TYPES.put(type, d);
        FabricDefaultAttributeRegistry.register(type, WkMob.attributes(d));
        int tint = Content.color(Content.str(Content.world(d.ns), "tint", null), 0x8090A0), spot = Mth.hsvToRgb((d.id.hashCode() & 255) / 255f, .6f, .95f);
        EGGS.put(d.id, Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath(d.ns, d.path + "_spawn_egg"), new SpawnEggItem(type, 0xFF000000 | tint, 0xFF000000 | spot, new Item.Properties()) {
            @Override
            public Component getName(ItemStack stack) {
                return Component.literal(d.name + " Egg");
            }
        }));
    }

    static WkMob create(ServerLevel level, String id, BlockPos pos) {
        MobDef d = MobDef.of(id);
        if (d == MobDef.NONE) {
            Worldkeepers.LOG.error("Unknown creature {}", id);
            return null;
        }
        WkMob m;
        if (d.kind.equals("npc")) {
            WkNpc npc = new WkNpc(NPC, level);
            npc.become(id);
            m = npc;
        } else m = (WkMob) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(id)).create(level);
        if (m == null) return null;
        m.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, level.random.nextFloat() * 360, 0);
        m.yBodyRot = m.yHeadRot = m.getYRot();
        return m;
    }

    /** Any mob, boss or person by full content id. A person moves here if there already is one. Null if unknown. */
    public static WkMob spawn(ServerLevel level, String id, BlockPos pos) {
        if (MobDef.of(id).kind.equals("npc")) return MobData.of(level.getServer()).settle(level, id, pos, 0);
        WkMob m = create(level, id, pos);
        if (m != null) level.addFreshEntity(m);
        return m;
    }

    private static void boss(ServerLevel level, String id, BlockPos pos) {
        if (MobDef.of(id) == MobDef.NONE) Worldkeepers.LOG.error("Mark for unknown boss {}", id);
        else if (!MobData.of(level.getServer()).places.containsKey(id)) MobData.of(level.getServer()).settle(level, id, pos);
    }

    /** From now on the one copy of this person lives here. The old one goes, a lost one comes back. */
    public static void place(ServerLevel level, String npcId, BlockPos pos) {
        if (MobDef.of(npcId) == MobDef.NONE) Worldkeepers.LOG.error("Unknown person {}", npcId);
        else MobData.of(level.getServer()).settle(level, npcId, pos);
    }

    /** The same at a named point or site, see WorldSystem.find. */
    public static void place(MinecraftServer server, String npcId, String pointOrSite) {
        BlockPos pos = WorldSystem.find(server, pointOrSite);
        ServerLevel level = Worldkeepers.level(server, pointOrSite.substring(0, Math.max(0, pointOrSite.indexOf(':'))));
        if (pos == null || level == null) Worldkeepers.LOG.error("{} has no place {}", npcId, pointOrSite);
        else if (MobDef.of(npcId) == MobDef.NONE) Worldkeepers.LOG.error("Unknown person {}", npcId);
        else MobData.of(server).settle(level, npcId, pos, 4);
    }

    /** Whether somebody may appear here: no player within so many blocks. */
    public static boolean free(ServerLevel level, BlockPos pos, double room) {
        return MobData.free(level, pos, room);
    }

    /** This person is gone for good, also where nobody has the chunk loaded. */
    public static void remove(MinecraftServer server, String npcId) {
        MobData.of(server).leave(server, npcId);
    }

    /** The block at an arena that shows the fight again. */
    static BlockState stone() {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("worldkeepers:arena_stone")).defaultBlockState();
    }

    /** Where this save last settled this person, or null. */
    public static GlobalPos home(MinecraftServer server, String id) {
        MobData.Place p = MobData.of(server).places.get(id);
        return p == null || p.gone ? null : p.at;
    }

    /** The loaded creature or person with this id, or null. */
    public static WkMob find(ServerLevel level, String id) {
        if (level == null) return null;
        List<WkMob> found = new ArrayList<>();
        level.getEntities(EntityTypeTest.forClass(WkMob.class), m -> m.contentId().equals(id) && m.isAlive(), found, 1);
        return found.isEmpty() ? null : found.getFirst();
    }

    /** Free ground a few steps in front of a player. */
    static BlockPos beside(ServerPlayer p, double r) {
        for (int i = 0; i < 12; i++) {
            Vec3 d = Vec3.directionFromRotation(0, p.getYRot() + (i + 1) / 2 * (i % 2 == 0 ? 30 : -30)).scale(r);
            BlockPos b = BlockPos.containing(p.position().add(d)).above(2);
            for (int k = 0; k < 6; k++, b = b.below()) {
                if (p.level().getBlockState(b).getCollisionShape(p.level(), b).isEmpty() && !p.level().getBlockState(b.below()).getCollisionShape(p.level(), b.below()).isEmpty()) return b;
            }
        }
        return p.blockPosition();
    }

    /** Lets a waiting boss begin, wherever it stands. One that is nowhere yet appears in front of the player. */
    public static void wake(ServerPlayer player, String bossId) {
        wake(player, bossId, false);
    }

    private static void wake(ServerPlayer player, String bossId, boolean encore) {
        WkMob m = find(player.serverLevel(), bossId);
        if (m == null) {
            MobData.Place p = MobData.of(player.server).places.get(bossId);
            boolean here = p != null && p.at.dimension() == player.level().dimension() && p.at.pos().closerThan(player.blockPosition(), 64) && MobData.loaded(player.serverLevel(), p.at.pos());
            m = here ? MobData.of(player.server).settle(player.serverLevel(), bossId, p.at.pos()) : spawn(player.serverLevel(), bossId, beside(player, 9));
        }
        if (m != null) m.begin(player, encore);
    }

    /** The harder fight for somebody who has already won the normal one: extra attacks, better pay. False if that is still to come. */
    public static boolean encore(ServerPlayer player, String bossId) {
        if (Keeper.of(player).sub("bosses").getInt(bossId) < 1) {
            player.displayClientMessage(Component.literal("The museum can only show again what is over. Beat " + MobDef.of(bossId).name + " once."), true);
            return false;
        }
        wake(player, bossId, true);
        return true;
    }

    private static void rematch(ServerPlayer player, ServerLevel level, String id, BlockPos stone) {
        if (find(level, id) == null && !MobData.of(level.getServer()).places.containsKey(id)) MobData.of(level.getServer()).settle(level, id, beside(player, 7));
        Fx.sound(level, Vec3.atCenterOf(stone), Sounds.get("sfx.bell"), 1.4f, .8f);
        Fx.popup(level, Vec3.atCenterOf(stone).add(0, 1.2, 0), "AGAIN!", 0xFFD060, 1.4f);
        wake(player, id);
    }

    /** One won fight, as text "id!encore!difficulty" while it waits for its winner. */
    record Win(String id, boolean encore, Difficulty hard) {
        static Win parse(String s) {
            String[] a = s.split("!");
            return new Win(a[0], a.length > 1 && a[1].equals("1"), Difficulty.parse(a.length > 2 ? a[2] : ""));
        }

        @Override
        public String toString() {
            return id + "!" + (encore ? 1 : 0) + "!" + hard;
        }
    }

    /** What one player gets for a boss. Waits for players who are dead or away. */
    static void reward(MinecraftServer server, UUID who, Win win) {
        ServerPlayer p = server.getPlayerList().getPlayer(who);
        if (p == null || p.isDeadOrDying()) {
            MobData data = MobData.of(server);
            data.owed.computeIfAbsent(who, k -> new ArrayList<>()).add(win.toString());
            data.setDirty();
            return;
        }
        String id = win.id;
        MobDef d = MobDef.of(id);
        CompoundTag wins = Keeper.of(p).sub("bosses");
        boolean first = !wins.contains(id);
        wins.putInt(id, wins.getInt(id) + 1);
        Set<Item> given = new HashSet<>();
        if (first) for (JsonElement e : Content.list(d.json, "first")) give(p, MobDef.stack(e, p.getRandom()), given);
        double luck = win.hard.loot * (win.encore ? 2 : 1);
        for (JsonElement e : Content.list(d.json, "drops")) {
            ItemStack s = MobDef.stack(e, p.getRandom(), luck);
            if (!given.contains(s.getItem())) give(p, s, new HashSet<>());
        }
        if (first && Content.flag(d.json, "point", d.kind.equals("boss"))) SkillSystem.addPoint(p, "boss", id);
        p.giveExperiencePoints((int) ((d.kind.equals("boss") ? 150 : 50) * (win.encore ? 2 : 1) * (.5 + win.hard.loot * .5)));
        if (win.encore) {
            count(p, "encores", id);
            boolean top = win.hard == Difficulty.MERCILESS;
            if (top || d.kind.equals("boss") || p.getRandom().nextFloat() < .4f * win.hard.loot) give(p, dev.worldkeepers.combat.Quirks.find(p, d.ns, d.act, top ? 2 : 1), new HashSet<>());
            // The highest prize: everything the first win paid, once more.
            if (top) {
                if (count(p, "encores_merciless", id) == 1) for (JsonElement e : Content.list(d.json, "first")) give(p, MobDef.stack(e, p.getRandom()), new HashSet<>());
            }
        }
        Keeper.of(p).sync();
        if (win.encore) Hooks.signal(p, "encore:" + id);
        if (win.encore && win.hard == Difficulty.MERCILESS) Hooks.signal(p, "merciless:" + id);
        Hooks.signal(p, "boss:" + id);
        Hooks.signal(p, "kill:" + id);
    }

    private static int count(ServerPlayer p, String list, String id) {
        CompoundTag t = Keeper.of(p).sub(list);
        t.putInt(id, t.getInt(id) + 1);
        return t.getInt(id);
    }

    private static void give(ServerPlayer p, ItemStack s, Set<Item> given) {
        if (s.isEmpty()) return;
        given.add(s.getItem());
        p.sendSystemMessage(Component.literal("+ " + s.getCount() + " ").append(s.getHoverName()));
        dev.worldkeepers.story.StorySystem.give(p, s);
    }
}
