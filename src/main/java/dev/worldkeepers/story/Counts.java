package dev.worldkeepers.story;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Accessories;
import dev.worldkeepers.combat.Sets;
import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.gear.ToolSteps;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static dev.worldkeepers.core.Content.*;

/** Sees what a player owns and does, for the tasks of quests that nobody else reports. The names are listed in tools/bridge_quests.py. */
final class Counts {
    private static final int GEESE = 5;
    private static final Map<Item, String> ITEMS = new IdentityHashMap<>();
    private static final List<String> GEAR = new ArrayList<>(), TOOLS = new ArrayList<>();

    private Counts() {}

    static void index() {
        GEAR.clear();
        TOOLS.clear();
        ITEMS.clear();
        for (String w : Quests.WANTED) {
            if (w.startsWith("weapon:") || w.startsWith("armor:")) GEAR.add(w);
            if (w.startsWith("tools:")) TOOLS.add(w.substring(6));
        }
    }

    /** Not in index(): the items of other mods are registered later. */
    private static Map<Item, String> items() {
        if (ITEMS.isEmpty()) for (String w : Quests.WANTED) if (w.startsWith("got:") && StorySystem.known(w.substring(4))) ITEMS.put(BuiltInRegistries.ITEM.get(ResourceLocation.parse(w.substring(4))), w.substring(4));
        return ITEMS;
    }

    static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((dead, source) -> {
            Quests.died(dead);
            if (!(source.getEntity() instanceof ServerPlayer p)) return;
            if (!(dead instanceof WkMob)) Hooks.signal(p, "kill:" + BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType()));
            else if (((WkMob) dead).contentId().equals("sleeping_kingdom:linen_moth") && !dreams(p)) Hooks.signal(p, "did:awake_moths");
            if (source.getDirectEntity() != null && BuiltInRegistries.ENTITY_TYPE.getKey(source.getDirectEntity().getType()).toString().equals("create:potato_projectile")) Hooks.signal(p, "did:potato_cannon");
        });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack s = player.getItemInHand(hand);
            if (player instanceof ServerPlayer p) {
                String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
                if (Quests.wanted("use:" + id)) Hooks.signal(p, "use:" + id);
            }
            return InteractionResultHolder.pass(s);
        });
        WorldSystem.onMark("find", (level, arg, pos, site) -> Spots.add(level, "find", arg, pos));
    }

    private static boolean dreams(ServerPlayer p) {
        return p.getX() > WorldSystem.mirror("sleeping_kingdom") / 2.0;
    }

    static void bought(ServerPlayer p, String item, int n) {
        // Before the first count the whole bag is taken as had before.
        if (!Keeper.of(p).tag().contains("had")) return;
        CompoundTag had = Keeper.of(p).sub("had");
        had.putInt(item, had.getInt(item) + n);
    }

    /** Once a second for each player. */
    static void second(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator()) return;
        String ns = Worldkeepers.ns(p.level());
        List<ItemStack> bag = StorySystem.bag(p);
        bag.addAll(Accessories.stacks(p));
        owned(p, bag);
        Summons.look(p, bag);
        for (String g : GEAR) Quests.raise(p, g, Sets.level(p, g.substring(g.indexOf(':') + 1), g.substring(0, g.indexOf(':'))));
        if (bag.stream().anyMatch(s -> s.getItem() instanceof Weapon && s.isEnchanted())) Quests.raise(p, "enchanted", 1);
        for (String w : TOOLS) for (int i = 3; i > 0; i--) if (ToolSteps.owns(p, w, i)) {
            Quests.raise(p, "tools:" + w, i);
            break;
        }
        if (waits(p, "in:" + ns)) Hooks.signal(p, "in:" + ns);
        if (ns.equals("last_migration") && p.getVehicle() instanceof LivingEntity && waits(p, "did:ride")) Hooks.signal(p, "did:ride");
        spots(p, ns);
        if (ns.equals("empty_throne") && waits(p, "did:geese")) geese(p);
    }

    /** What is in the bag now and was not a second ago. */
    private static void owned(ServerPlayer p, List<ItemStack> bag) {
        Map<String, Integer> now = new HashMap<>();
        // Saved with the player: what was bought stays bought after leaving.
        CompoundTag had = Keeper.of(p).tag().contains("had") ? Keeper.of(p).sub("had") : null, next = new CompoundTag();
        for (ItemStack s : bag) {
            String id = s.isEmpty() ? null : items().get(s.getItem());
            if (id != null) now.merge(id, s.getCount(), Integer::sum);
        }
        now.forEach(next::putInt);
        Keeper.of(p).tag().put("had", next);
        now.forEach((id, n) -> {
            // The first count: what is there was there before, and is one at least.
            int more = had == null ? 0 : n - had.getInt(id);
            if (more > 0) Hooks.signal(p, "got:" + id, more);
            else if (had == null) Quests.raise(p, "got:" + id, n);
        });
    }

    private static boolean waits(ServerPlayer p, String key) {
        return Quests.open(p).stream().anyMatch(q -> Quests.left(q, Quests.get(p, q)).stream().anyMatch(s -> Quests.wants(q, s).stream().anyMatch(w -> w.keys().contains(key))));
    }

    /** Marks "find:name" somebody comes close to. A bed counts when it is watered. */
    private static void spots(ServerPlayer p, String ns) {
        Save save = Save.of(p.server);
        Set<String> found = save.own(p).found;
        for (Save.Spot s : save.spots) {
            if (!s.kind().equals("find") || !s.ns().equals(ns) || s.pos().distToCenterSqr(p.position()) > 5 * 5 || found.contains(s.key())) continue;
            if (s.arg().equals("garden_bed")) {
                if (!p.isUsingItem() && !p.swinging || !water(p.getMainHandItem()) && !water(p.getOffhandItem()) || !waits(p, "did:watered_beds")) continue;
                found.add(s.key());
                Hooks.signal(p, "did:watered_beds");
            } else if (!s.arg().equals("pond")) {
                found.add(s.key());
                Hooks.signal(p, "find:" + ns + "/" + s.arg());
            }
            save.setDirty();
        }
    }

    private static boolean water(ItemStack s) {
        String id = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        return id.endsWith("watering_can") || id.equals("water_bucket");
    }

    /** While the quest is open every goose near the player follows. */
    private static void geese(ServerPlayer p) {
        List<WkMob> geese = p.serverLevel().getEntitiesOfClass(WkMob.class, p.getBoundingBox().inflate(14), m -> m.isAlive() && m.contentId().equals("empty_throne:queue_goose"));
        for (WkMob g : geese) if (g.distanceToSqr(p) > 9) g.getNavigation().moveTo(p, 1.25);
        if (geese.size() < GEESE) return;
        BlockPos pond = Save.of(p.server).spots.stream().filter(s -> s.kind().equals("find") && s.arg().equals("pond") && s.ns().equals("empty_throne")).map(Save.Spot::pos).min(Comparator.comparingDouble(x -> x.distSqr(p.blockPosition()))).orElse(null);
        if (pond != null && Vec3.atCenterOf(pond).distanceToSqr(p.position()) < 12 * 12) Hooks.signal(p, "did:geese");
    }
}
