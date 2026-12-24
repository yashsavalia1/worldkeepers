package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.CombatSystem;
import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.skills.SkillSystem;
import dev.worldkeepers.story.Quests;
import dev.worldkeepers.story.Rescue;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Waiting: harm does not land until a bell rings, and then all of it does. */
final class FalseHeaven {
    private static final String NS = "false_heaven";
    private static final int GOLD = 0xE7B84A, PALE = 0xF3ECDD, RED = 0xB8433A, SKY = 0xBFD7E6;
    private static final int[] TUNE = {2, 4, 1, 7, 5, 3};
    private static final String[] BENCH = {"4It goes orange first. I had forgotten the order.", "14I was on my way home. I think I will just sit until I get there.",
            "26You opened a good many roads that I had closed. I wrote them all down. I was glad of it.", "38The soup. You will tell him? No hurry. No, that is wrong. A small hurry.", "50Oh. There is a star. Is that..."};

    /** True while waiting harm is being paid out, so that it does not wait again. */
    /** How much of what waits lands. */
    static final float LANDS = 1.1f;
    private static boolean landing;
    private static final Map<Entity, Float> BEFORE = new IdentityHashMap<>();
    /** What waits on creatures, and how many hits it came in. */
    private static final Map<UUID, Float> CRACKS = new HashMap<>();
    private static final Map<UUID, Integer> HITS = new HashMap<>(), RINGS = new HashMap<>(), TURN = new HashMap<>(), CLAMPED = new HashMap<>();
    private static final Map<UUID, Long> TOAST = new HashMap<>(), SURE = new HashMap<>(), TRIED = new HashMap<>(), STRUCK = new HashMap<>();
    private static final Map<UUID, Integer> FELT = new HashMap<>(), ATE = new HashMap<>(), TUNED = new HashMap<>(), BENCHED = new HashMap<>(), QUIET = new HashMap<>(), TRAIL = new HashMap<>();
    private static final Set<UUID> BELL_FIGHT = new HashSet<>();
    private static final Map<UUID, Float> LAST = new HashMap<>();
    private static final Map<UUID, Vec3> SAFE = new HashMap<>();
    private static final Set<UUID> DIRTY = new HashSet<>();

    private FalseHeaven() {}

    static void init() {
        Hooks.rule(NS, new Waiting());
        damage();
        uses();
        attacks();
        effects();
        FalseHeavenExtra.init();
        FalseHeavenRelics.init();
        ways();
        Hooks.onSignal((p, id, n) -> {
            if (id.equals("false_heaven:scratched")) {
                add(p, 4);
                Fx.popup(p.serverLevel(), p.getEyePosition(), "OW! ...", PALE);
                Hooks.run(p, List.of("give:false_heaven:ever_bread*2"));
                bell(p);
            }
            if (id.equals("false_heaven:bell") && !bell(p)) tell(p, "You still have your bell. Look in your bag.");
            if (id.equals("false_heaven:stopped_one")) SkillSystem.addPoint(p, "boss", "false_heaven:stopped");
            if (id.equals("fight:false_heaven:bellkeeper") && here(p.level())) {
                WkMob b = MobSystem.find(p.serverLevel(), "false_heaven:bellkeeper");
                if (b != null) RINGS.remove(b.getUUID());
            }
            if (id.equals("boss:false_heaven:bellkeeper") && here(p.level())) {
                WkMob b = MobSystem.find(p.serverLevel(), "false_heaven:bellkeeper");
                // A ring never lands past the end of a phase, and he has three.
                if (b == null || RINGS.getOrDefault(b.getUUID(), 0) <= 3) Hooks.signal(p, "false_heaven:one_ring");
            }
        });
        Facts.onChange((server, key, old, now) -> {
            if (!now.equals("beaten")) return;
            boolean hand = key.equals("false_heaven:boss_hand_of_renewal"), frame = key.equals("false_heaven:boss_iron_frame");
            if (hand || frame) stopped(server, hand ? "hand" : "prudence");
        });
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            if (!here(level) || level.getGameTime() % 5 != 0) return;
            Falls.of(level).restore(level);
            for (ServerPlayer p : level.players()) nearby(level, p);
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickCount() % 40 == 0) for (ServerPlayer p : server.getPlayerList().getPlayers()) if (p.getMainHandItem().getItem() instanceof Weapon w && BuiltInRegistries.ITEM.getKey(w).toString().startsWith("false_heaven:seraphic")) learn(p, "gold", "Harm turns into light", light(w));
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            List.of(BEFORE, CRACKS, HITS, RINGS, TURN, CLAMPED, TOAST, SURE, TRIED, STRUCK, FELT, ATE, TUNED, BENCHED, QUIET, TRAIL, LAST, SAFE).forEach(Map::clear);
            BELL_FIGHT.clear();
        });
        Rescue.add(NS, (p, quest, step) -> here(p.level()) && bell(p) ? "You have a handbell again. Nothing here ends without one." : null);
        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> {
            if (!state.is(block("bell_vein")) || player.isCreative() || !here(level)) return true;
            level.setBlockAndUpdate(pos, block("cracked_vein").defaultBlockState());
            Fx.popup((ServerLevel) level, Vec3.atCenterOf(pos), "CRACK", GOLD);
            if (player instanceof ServerPlayer p) learn(p, "vein", "Stone waits too", "The vein is cracked, but it holds until a bell rings. Hold your handbell and right click within 12 steps, and the metal drops out.");
            return false;
        });
    }

    /** Explains a rule of this world the first time it matters to somebody, and never again. */
    static void learn(ServerPlayer p, String rule, String title, String text) {
        CompoundTag known = Keeper.of(p).sub("heaven");
        if (known.getBoolean("knows_" + rule)) return;
        known.putBoolean("knows_" + rule, true);
        StorySystem.toast(p, "rule", title, text, List.of());
    }

    /** How each Seraphic weapon uses up its gold hearts, with the click for it. */
    private static String light(Weapon w) {
        String gold = "A third of every hit on you waits as a gold heart for 8 seconds. Use it up in time and it never lands. ";
        return switch (w.type) {
            case BOW, CROSSBOW -> gold + "Hold right click for a full draw and hit somebody.";
            case STAFF, SPELLBOOK -> gold + "Hold right click for the big spell.";
            case DAGGERS -> gold + "Right click to dash: the hit stays behind for the next enemy.";
            case CATALYST -> gold + "Right click calls a stone cherub that eats them.";
            case HAMMER -> "Hold right click to block: every blocked hit fills the hammer. The next slam (left click) rings like a bell and ends all that waits near you.";
            default -> gold + "Left click three times in a row: the third swing turns one into light.";
        };
    }

    /** Where the light stands when the way to a place is not a straight one. */
    private static void ways() {
        way("ever_well clapper", p -> trail(p, "fall_edge", "cafe", "fall_room", "fall_hook", "falling_tower"));
        way("two_columns under", p -> point(p.serverLevel(), below(p, "well", 5) ? "the_palm" : "well"));
        way("whose_account hang", FalseHeaven::up);
        way("whose_account vote", FalseHeaven::up);
        way("gap_in_the_tune tune", p -> point(p.serverLevel(), "bell_" + TUNE[TUNED.getOrDefault(p.getUUID(), 0)]));
    }

    private static void way(String step, java.util.function.Function<ServerPlayer, BlockPos> to) {
        Quests.MOVES.put(NS + ":" + step, p -> {
            BlockPos at = here(p.level()) ? to.apply(p) : null;
            return at == null ? null : GlobalPos.of(p.level().dimension(), at);
        });
    }

    private static boolean below(ServerPlayer p, String name, int by) {
        BlockPos b = point(p.serverLevel(), name);
        return b != null && p.getY() < b.getY() - by;
    }

    private static BlockPos up(ServerPlayer p) {
        if (!below(p, "great_bell", 12)) return null;
        BlockPos a = point(p.serverLevel(), "rising_1"), b = point(p.serverLevel(), "rising_2");
        return a == null || b == null || a.distSqr(p.blockPosition()) < b.distSqr(p.blockPosition()) ? a : b;
    }

    /** The next place on a winding way: the one after the last that was reached, or the first after a fall. */
    private static BlockPos trail(ServerPlayer p, String... names) {
        int last = names.length - 1, at = Math.min(TRAIL.getOrDefault(p.getUUID(), 0), last);
        for (int i = last; i >= 0; i--) {
            BlockPos b = point(p.serverLevel(), names[i]);
            if (b == null || b.distSqr(p.blockPosition()) > 49) continue;
            at = Math.min(i + 1, last);
            break;
        }
        BlockPos before = at == 0 ? null : point(p.serverLevel(), names[at - 1]), top = point(p.serverLevel(), "bell_floor");
        if (before != null && (p.getY() < before.getY() - 14 || before.distSqr(p.blockPosition()) > 1600)) at = 0;
        // The tower falls floor by floor, and whoever fights in it is where they should be.
        if (top != null && Math.hypot(top.getX() - p.getX(), top.getZ() - p.getZ()) < 13) at = last;
        TRAIL.put(p.getUUID(), at);
        return point(p.serverLevel(), names[at]);
    }

    /** A coat of gold takes half of what waits away again. */
    static void soothe(WkMob m) {
        CRACKS.computeIfPresent(m.getUUID(), (k, v) -> v / 2);
    }

    // --- small things -------------------------------------------------------------------------------------------------

    static boolean here(Level level) {
        return Worldkeepers.ns(level).equals(NS);
    }

    static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(NS, id));
    }

    static Item item(String id) {
        return BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(NS, id));
    }

    static void tell(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    /** In the bag or on the Papers page. */
    static int clappers(ServerPlayer p) {
        return StorySystem.count(p, NS + ":great_clapper");
    }

    /** Nothing here can be beaten without a bell. False if the player has one. */
    static boolean bell(ServerPlayer p) {
        waiting(p).putBoolean("belled", true);
        if (p.getInventory().countItem(item("handbell")) > 0) return false;
        Hooks.run(p, List.of("give:false_heaven:handbell*1"));
        return true;
    }

    static CompoundTag waiting(ServerPlayer p) {
        return Keeper.of(p).sub("waiting");
    }

    static BlockPos point(ServerLevel level, String name) {
        return WorldSystem.find(level.getServer(), NS + ":" + name);
    }

    static boolean is(Entity e, String id) {
        return e instanceof WkMob m && m.contentId().equals(NS + ":" + id);
    }

    static List<WkMob> creatures(ServerLevel level, Vec3 at, double r) {
        return level.getEntitiesOfClass(WkMob.class, AABB.ofSize(at, r * 2, r * 2, r * 2), m -> m.isAlive() && !(m instanceof WkNpc) && m.position().distanceTo(at) <= r + m.getBbWidth() / 2);
    }

    static List<ServerPlayer> players(ServerLevel level, Vec3 at, double r) {
        return level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && p.position().distanceTo(at) <= r).toList();
    }

    // --- harm that waits ----------------------------------------------------------------------------------------------

    private static boolean waits(LivingEntity e, DamageSource source) {
        if (landing || e.level().isClientSide || !here(e.level()) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
        if (e instanceof ServerPlayer p) return !p.isCreative();
        // The empty frame is iron, and iron does not wait. So nobody has to ring near the woman beside it.
        return e instanceof WkMob m && !(m instanceof WkNpc) && !(is(m, "iron_frame") && m.phase() >= 2);
    }

    private static void damage() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, source, amount) -> {
            if (landing || !(e.level() instanceof ServerLevel level)) return true;
            if (e instanceof WkMob m && m.contentId().startsWith(NS) && FalseHeavenExtra.untouched(level, m, source)) return false;
            if (!here(level)) return true;
            if (e instanceof ServerPlayer && source.is(net.minecraft.world.damagesource.DamageTypes.FALL)) return false;
            if (e instanceof OwnableEntity o && o.getOwnerUUID() != null) return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
            if (is(e, "prudence_afoot")) return false;
            if (e instanceof WkMob m && !is(m, "halo") && creatures(level, m.position().add(0, m.getBbHeight(), 0), 2.2).stream().anyMatch(h -> is(h, "halo"))) {
                Fx.popup(level, m.getEyePosition(), "TING!", GOLD);
                if (source.getEntity() instanceof ServerPlayer p) learn(p, "halo", "A Halo guards it", "Nothing hurts this enemy while the ring of light hangs over it. Hit the ring itself first.");
                return false;
            }
            if (waits(e, source)) BEFORE.put(e, e.getHealth());
            return true;
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, source, amount) -> {
            Float was = BEFORE.get(e);
            if (was == null || !waits(e, source)) return true;
            if (e instanceof ServerPlayer p) {
                if (waiting(p).getFloat("harm") >= was - .01f && waiting(p).getFloat("mend") < .5f) {
                    BEFORE.remove(e);
                    waiting(p).putFloat("harm", 0);
                    waiting(p).putFloat("mend", 0);
                    return true;
                }
            } else if (CRACKS.getOrDefault(e.getUUID(), 0f) > e.getMaxHealth() * 2.5f) {
                BEFORE.remove(e);
                CRACKS.remove(e.getUUID());
                return true;
            }
            BEFORE.remove(e);
            e.setHealth(was);
            hit(e, source, Math.max(was, e instanceof WkMob ? Math.min(amount, e.getMaxHealth()) : was));
            return false;
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e, source, base, taken, blocked) -> {
            Float was = BEFORE.remove(e);
            if (was == null || !waits(e, source)) return;
            float lost = was - e.getHealth();
            if (lost <= 0) return;
            e.setHealth(was);
            hit(e, source, lost);
        });
    }

    /** A hit has been taken, and now it waits. */
    private static void hit(LivingEntity e, DamageSource source, float amount) {
        ServerLevel level = (ServerLevel) e.level();
        if (e instanceof ServerPlayer p) {
            float harm = waiting(p).getFloat("harm");
            if (harm >= p.getHealth() - .01f) {
                settle(p, true);
                return;
            }
            add(p, amount);
            if (source.getEntity() instanceof WkMob) learn(p, "pale", "Pale hearts", "A pale heart is a hit that waits. Eat to make it good, then ring your handbell. When every heart is pale, the next hit ends you.");
            return;
        }
        WkMob m = (WkMob) e;
        UUID id = m.getUUID();
        if (source.getEntity() instanceof ServerPlayer p) {
            if (m.kind().equals("mob")) learn(p, "hits", "Your hits wait", "Nothing is hurt here until a bell rings. Hit until ENOUGH! shows, then hold your handbell and right click within 12 steps. All your hits land at once.");
            if (is(m, "tally_heron")) learn(p, "heron", "It counts your hits", "Ring your handbell before it says SEVEN. At seven all your hits are gone, and it strikes back.");
        }
        float had = CRACKS.getOrDefault(id, 0f), now = had + amount;
        CRACKS.put(id, now);
        int hits = HITS.merge(id, 1, Integer::sum);
        TURN.computeIfPresent(id, (k, v) -> v + 1);
        level.sendParticles(ParticleTypes.WAX_ON, m.getX(), m.getY(.6), m.getZ(), 6, m.getBbWidth() * .4, m.getBbHeight() * .3, m.getBbWidth() * .4, 0);
        float enough = FalseHeavenExtra.enough(m);
        if (had < enough && now >= enough) {
            boolean boss = !m.kind().equals("mob");
            Fx.popup(level, m.getEyePosition().add(0, .5, 0), boss ? "ENOUGH! RING!" : "ENOUGH!", GOLD, 1.2f);
            m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
            if (!boss) m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 1));
            if (boss && source.getEntity() instanceof ServerPlayer p) tell(p, "More hits do nothing now. Ring your handbell within 12 steps.");
        }
        if (is(m, "tally_heron")) {
            Fx.popup(level, m.getEyePosition(), List.of("ONE", "TWO", "THREE", "FOUR", "FIVE", "SIX", "SEVEN!").get(Math.min(hits, 7) - 1), hits > 4 ? RED : PALE, .8f + hits * .1f);
            if (hits >= 7) {
                HITS.remove(id);
                CRACKS.remove(id);
                if (source.getEntity() instanceof ServerPlayer p) m.strike(p, 2);
            }
        }
        if (is(m, "gold_mender") || is(m, "seamstress")) for (ServerPlayer p : players(level, m.position(), 14)) if (waiting(p).getBoolean("sewn")) {
            waiting(p).putBoolean("sewn", false);
            DIRTY.add(p.getUUID());
            Fx.popup(level, m.getEyePosition(), "SNAP!", GOLD);
        }
        if (is(m, "host") && TOAST.getOrDefault(id, 0L) > level.getGameTime()) {
            TOAST.remove(id);
            Fx.popup(level, m.getEyePosition(), "CLINK!", GOLD, 1.6f);
            ring(level, m.position(), 14, null);
        }
    }

    static void add(ServerPlayer p, float amount) {
        CompoundTag w = waiting(p);
        float harm = Math.min(p.getHealth(), w.getFloat("harm") + amount);
        w.putFloat("harm", harm);
        DIRTY.add(p.getUUID());
        if (harm >= p.getHealth() - .01f) {
            Fx.popup(p.serverLevel(), p.getEyePosition(), "ALL PALE!", RED, 1.4f);
            Fx.flash(p, 0x60F3ECDD, 12);
            tell(p, "Every heart is pale. Eat before you ring. The next hit ends you.");
        }
    }

    static void mend(ServerPlayer p, float amount) {
        CompoundTag w = waiting(p);
        w.putFloat("mend", Math.min(w.getFloat("harm") + p.getMaxHealth() - p.getHealth(), w.getFloat("mend") + amount));
        DIRTY.add(p.getUUID());
    }

    static float owed(ServerPlayer p) {
        CompoundTag w = waiting(p);
        return w.getBoolean("sewn") ? 0 : w.getFloat("harm") - w.getFloat("mend");
    }

    /** The account of one player is closed. */
    private static void settle(ServerPlayer p, boolean mayKill) {
        CompoundTag w = waiting(p);
        DIRTY.add(p.getUUID());
        if (w.getBoolean("sewn") && mayKill) {
            w.putBoolean("sewn", false);
            Fx.popup(p.serverLevel(), p.getEyePosition(), "RRRIP!", GOLD, 1.2f);
            return;
        }
        float owed = w.getFloat("harm") - w.getFloat("mend");
        for (String k : List.of("harm", "mend")) w.putFloat(k, 0);
        w.putBoolean("sewn", false);
        landing = true;
        try {
            if (owed >= p.getHealth() - .01f && mayKill) {
                p.setHealth(.01f);
                p.invulnerableTime = 0;
                p.hurt(p.damageSources().generic(), 1000);
            } else if (owed > 0) {
                p.setHealth(Math.max(1, p.getHealth() - owed));
                Fx.flash(p, 0x60B8433A, 10);
                Fx.shake(p.serverLevel(), p.position(), 4, 1, 8);
            } else if (owed < 0) {
                p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() - owed));
                Fx.flash(p, 0x407FAE78, 10);
            }
        } finally {
            landing = false;
        }
        LAST.put(p.getUUID(), p.getHealth());
    }

    // --- the bell -----------------------------------------------------------------------------------------------------

    /** Ends everything that is waiting within reach. Returns how many creatures fell. */
    static int ring(ServerLevel level, Vec3 at, double r, ServerPlayer by) {
        Fx.sound(level, at, Sounds.get("sfx.bell"), 1.6f, 1);
        for (int i = 0; i < 4; i++) {
            double q = r * (i + 1) / 4;
            Sched.in(1 + i * 2, () -> Fx.ring(level, ParticleTypes.END_ROD, at.add(0, .4, 0), q, (int) (q * 5)));
        }
        int fell = 0;
        for (WkMob m : creatures(level, at, r)) {
            if (m.state() == WkMob.State.DOWN && m.kind().equals("mob") ? lose(m, m.getMaxHealth(), by) : land(m, by)) fell++;
            if (is(m, "faller")) drop(level, m, by);
        }
        if (blocks(level, at, r) && by != null) learn(by, "stones", "Loose stones fall", "Loose and hanging stones fall when a bell rings within 12 steps. They are back after 12 seconds. Do not ring while you stand on one.");
        bosses(level, at, r, by);
        FalseHeavenExtra.rung(level, at, r, by, fell);
        boolean felt = by != null && by.tickCount - FELT.getOrDefault(by.getUUID(), -100) < 40;
        for (ServerPlayer p : players(level, at, r)) {
            if (p.getVehicle() instanceof WkMob m) {
                p.stopRiding();
                m.stagger(30);
                Fx.popup(level, p.getEyePosition(), "LET GO!", GOLD);
            }
            if (p == by && felt) continue;
            boolean even = p == by && fell >= 2 && waiting(p).getFloat("harm") > 0 && owed(p) <= 0;
            settle(p, true);
            if (even && p.isAlive()) Hooks.signal(p, "false_heaven:balanced");
        }
        Fx.popup(level, at.add(0, 2.4, 0), fell > 2 ? "DING! ×" + fell : "DING!", GOLD, 1 + Math.min(1.4f, fell * .25f));
        if (fell > 2) Fx.shake(level, at, 24, 1.2f, 12);
        if (by != null) {
            if (fell > 0 && by.isAlive()) by.heal(fell);
            LAST.put(by.getUUID(), by.getHealth());
            Hooks.signal(by, "false_heaven:first_ring");
            Map.of("oven", "false_heaven:ring_at_oven", "increase_bench", "false_heaven:ring_at_increase_bench", "crane_bench", "false_heaven:ring_at_crane_bench").forEach((n, signal) -> {
                BlockPos b = point(level, n);
                if (b != null && b.getCenter().distanceTo(at) < 8) Hooks.signal(by, signal);
            });
        }
        return fell;
    }

    /** Everything waiting on a creature lands. No blow skips a phase of a boss. */
    private static boolean land(WkMob m, ServerPlayer by) {
        Float waits = CRACKS.remove(m.getUUID());
        Integer hits = HITS.remove(m.getUUID());
        if (waits == null) return false;
        ServerLevel level = (ServerLevel) m.level();
        if (is(m, "peacock") && hits != null && hits >= 6) {
            Fx.popup(level, m.getEyePosition(), "OH!!!", SKY, 2);
            m.stagger(100);
            waits *= 1.6f;
        }
        return lose(m, waits * LANDS, by);
    }

    static boolean lose(WkMob m, float amount, ServerPlayer by) {
        ServerLevel level = (ServerLevel) m.level();
        float floor = FalseHeavenExtra.phaseFloor(m), left = Math.max(floor, m.getHealth() - amount);
        level.sendParticles(ParticleTypes.CRIT, m.getX(), m.getY(.5), m.getZ(), 24, m.getBbWidth() * .4, m.getBbHeight() * .3, m.getBbWidth() * .4, .4);
        Fx.sound(level, m.position(), Sounds.get("sfx.crack"), 1.2f, .8f);
        landing = true;
        try {
            m.invulnerableTime = 0;
            if (left > floor + .01f) {
                m.setHealth(left);
                level.broadcastDamageEvent(m, m.damageSources().generic());
                return false;
            }
            // The last of it goes through an ordinary hit, because that is what turns a phase.
            m.setHealth(floor + .01f);
            m.hurt(by == null ? m.damageSources().generic() : m.damageSources().indirectMagic(by, by), 1e7f);
            return !m.isAlive();
        } finally {
            landing = false;
        }
    }

    /** A statue finishes falling. */
    private static void drop(ServerLevel level, WkMob m, ServerPlayer by) {
        Fx.launch(m, new Vec3(0, -2.4, 0));
        Sched.in(10, () -> {
            if (!m.isAlive()) return;
            Fx.popup(level, m.position(), "THUD!", PALE, 1.6f);
            Fx.shake(level, m.position(), 16, 1.4f, 10);
            for (ServerPlayer p : players(level, m.position(), 2.6)) m.strike(p, 1.5);
            for (WkMob o : creatures(level, m.position(), 3)) if (o != m) lose(o, o.getMaxHealth() * (o.kind().equals("mob") ? .7f : .06f), by);
            lose(m, m.getMaxHealth(), by);
        });
    }

    /** True if part of the city fell. */
    private static boolean blocks(ServerLevel level, Vec3 at, double r) {
        Block loose = block("loose_stone"), hanging = block("hanging_stone"), vein = block("cracked_vein"), bed = block("waiting_bed"), barrow = block("barrow");
        List<BlockPos> fallen = new ArrayList<>();
        Falls falls = Falls.of(level);
        BlockPos c = BlockPos.containing(at);
        int n = (int) r;
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-n, -n, -n), c.offset(n, n, n))) {
            if (!level.isLoaded(q) || q.distSqr(c) > r * r) continue;
            BlockState s = level.getBlockState(q);
            if (s.isAir()) continue;
            if (s.is(loose) || s.is(hanging)) {
                BlockPos p = q.immutable();
                fallen.add(p);
                boolean ours = s.is(loose) || falls.has(p);
                FallingBlockEntity f = fallen.size() <= 40 || !ours ? FallingBlockEntity.fall(level, p, s) : null;
                if (!ours) continue;
                if (f != null) f.disableDrop();
                if (s.is(loose)) falls.swap(level, p, block("stone_gap").defaultBlockState(), s, 240);
                else falls.now(level, p);
            } else if (s.is(vein)) level.destroyBlock(q.immutable(), true);
            else if (s.is(barrow)) {
                level.setBlockAndUpdate(q.immutable(), block("barrow_down").withPropertiesOf(s));
                Fx.popup(level, q.getCenter(), "FLUMP!", 0xA9825A, 1.8f);
            } else if (s.is(bed)) for (BlockPos f : BlockPos.betweenClosed(q.offset(-3, 0, -3), q.offset(3, 1, 3))) {
                BlockState crop = level.getBlockState(f);
                if (crop.getBlock() instanceof CropBlock b && !b.isMaxAge(crop)) level.setBlockAndUpdate(f.immutable(), b.getStateForAge(b.getMaxAge()));
            }
        }
        if (fallen.isEmpty()) return false;
        Sched.in(14, () -> {
            for (WkMob m : creatures(level, at, r + 4)) {
                long over = fallen.stream().filter(p -> p.getY() > m.getY() + 1 && Math.hypot(p.getX() + .5 - m.getX(), p.getZ() + .5 - m.getZ()) < 1.4 + m.getBbWidth() / 2).count();
                if (over == 0) continue;
                Fx.popup(level, m.getEyePosition(), "CRUNCH!", PALE, 1.4f);
                lose(m, m.getMaxHealth() * Math.min(.5f, over * (m.kind().equals("mob") ? .3f : .025f)), null);
            }
        });
        return true;
    }

    // --- bosses and the bell ------------------------------------------------------------------------------------------

    private static void bosses(ServerLevel level, Vec3 at, double r, ServerPlayer by) {
        for (WkMob m : creatures(level, at, r + 8)) {
            if (m.state() == WkMob.State.SLEEP || m.state() == WkMob.State.KNEEL) continue;
            UUID id = m.getUUID();
            if (is(m, "bellkeeper") && by != null) {
                if (BELL_FIGHT.add(id)) RINGS.remove(id);
                RINGS.merge(id, 1, Integer::sum);
                if (floor(level, m)) lose(m, m.getMaxHealth() * .05f, by);
            }
            if (is(m, "hand_of_renewal")) clamps(level, m, by);
            if (is(m, "iron_frame") && TURN.containsKey(id)) TURN.put(id, 99);
            if (by != null && is(m, "prudence_afoot") && m.position().distanceTo(at) <= r) allAtOnce(level, m, by);
        }
    }

    /** The floor under the Bellkeeper goes. Its tiles come back when the fight is over. */
    private static boolean floor(ServerLevel level, WkMob boss) {
        Block tile = block("tower_floor");
        BlockPos c = boss.blockPosition();
        List<BlockPos> tiles = new ArrayList<>();
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-28, -4, -28), c.offset(28, 0, 28))) if (level.getBlockState(q).is(tile)) tiles.add(q.immutable());
        boolean another = false;
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-28, -14, -28), c.offset(28, -5, 28))) another |= level.getBlockState(q).is(tile);
        if (tiles.isEmpty() || !another) return false;
        Falls falls = Falls.of(level);
        // He lives one floor lower from now on. Otherwise the fight puts him back over the hole.
        Sched.in(40, () -> {
            if (boss.isAlive() && boss.state() != WkMob.State.SLEEP && boss.state() != WkMob.State.KNEEL) MobSystem.place(level, boss.contentId(), boss.blockPosition());
        });
        for (int i = 0; i < tiles.size(); i++) {
            BlockPos p = tiles.get(i);
            BlockState s = level.getBlockState(p);
            if (i % 11 == 0) FallingBlockEntity.fall(level, p, s).disableDrop();
            falls.swap(level, p, block("stone_gap").defaultBlockState(), s, 2400);
        }
        Fx.popup(level, boss.getEyePosition(), "CRAAASH!", PALE, 2.2f);
        Fx.sound(level, boss.position(), Sounds.get("sfx.thud"), 2, .5f);
        Fx.shake(level, boss.position(), 40, 2.4f, 24);
        for (ServerPlayer p : players(level, boss.position(), 30)) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 30, 0, true, false));
        return true;
    }

    private static int drifts(MinecraftServer server) {
        try {
            return Integer.parseInt(Facts.get(server, "seventh_expedition:drifts"));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Three clamps hang over the garden. One closes when the Hand is under it, or, with a Drift to drive it home, wherever it is. */
    private static void clamps(ServerLevel level, WkMob hand, ServerPlayer by) {
        Falls falls = Falls.of(level);
        for (int i = 1; i <= 3; i++) {
            BlockPos c = point(level, "clamp_" + i);
            if (c == null) continue;
            boolean under = Math.hypot(c.getX() + .5 - hand.getX(), c.getZ() + .5 - hand.getZ()) < 7, drift = !under && CLAMPED.getOrDefault(hand.getUUID(), 0) < drifts(level.getServer());
            if (!under && !drift) continue;
            List<BlockPos> jaw = new ArrayList<>();
            for (BlockPos q : BlockPos.betweenClosed(c.offset(-4, 8, -4), c.offset(4, 26, 4))) if (level.getBlockState(q).is(block("clamp"))) jaw.add(q.immutable());
            if (jaw.isEmpty()) continue;
            for (BlockPos p : jaw) {
                BlockState s = level.getBlockState(p);
                FallingBlockEntity.fall(level, p, s).disableDrop();
                falls.swap(level, p, block("stone_gap").defaultBlockState(), s, 3600);
            }
            if (drift) {
                CLAMPED.merge(hand.getUUID(), 1, Integer::sum);
                Facts.set(level.getServer(), "false_heaven:hand_bled", "yes");
                level.sendParticles(ParticleTypes.CHERRY_LEAVES, hand.getX(), hand.getY(.6), hand.getZ(), 120, 3, 2, 3, .1);
            }
            Fx.popup(level, hand.position().add(0, 5, 0), drift ? "DRIFT! CLANG!" : "CLANG!", GOLD, 2.4f);
            Fx.shake(level, hand.position(), 40, 2.2f, 20);
            hand.stagger(120);
            lose(hand, hand.getMaxHealth() * .3f, by);
            return;
        }
    }

    /** Six hundred years land on one old woman. */
    private static void allAtOnce(ServerLevel level, WkMob she, ServerPlayer by) {
        if (!Facts.get(level.getServer(), "false_heaven:prudence_alive").equals(Facts.UNKNOWN)) return;
        Facts.set(level.getServer(), "false_heaven:prudence_alive", "no");
        String[] count = {"One. Two. Three.", "Four. Five. Six. Seven.", "Eight. Nine. Ten. Eleven.", "Twelve."};
        for (int i = 0; i < count.length; i++) {
            String s = count[i];
            Sched.in(1 + i * 45, () -> she.say(s));
        }
        Sched.in(200, () -> {
            level.sendParticles(ParticleTypes.WAX_OFF, she.getX(), she.getY(.5), she.getZ(), 40, .4, .8, .4, 0);
            she.discard();
            WkMob frame = MobSystem.find(level, "false_heaven:iron_frame");
            if (frame != null) frame.finish(by);
        });
    }

    private static void stopped(MinecraftServer server, String who) {
        if (Facts.get(server, "false_heaven:prudence_alive").equals(Facts.UNKNOWN)) Facts.set(server, "false_heaven:prudence_alive", "yes");
        boolean chosen = Facts.get(server, "false_heaven:stopped").equals(who);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (here(p.level())) Hooks.signal(p, chosen ? "false_heaven:stopped_one" : "false_heaven:stopped_other");
    }

    /** What happens around one player four times a second: bosses take their places, halos and hounds do what they do, arrows find bells. */
    private static void nearby(ServerLevel level, ServerPlayer p) {
        long time = level.getGameTime();
        if (time % 20 == 0) {
            String who = Facts.get(level.getServer(), "false_heaven:stopped");
            boolean over = !Facts.get(level.getServer(), "false_heaven:resolution").equals(Facts.UNKNOWN);
            BlockPos top = point(level, "bell_floor");
            WkMob keeper = MobSystem.find(level, NS + ":bellkeeper");
            if (top != null && keeper != null && keeper.state() == WkMob.State.SLEEP && keeper.getY() < top.getY() - 4) MobSystem.place(level, keeper.contentId(), top);
            // One Ring counts this fight only. The rematch stone is a floor below, so wake may not see the ringer.
            if (keeper != null) {
                if (keeper.state() == WkMob.State.SLEEP || keeper.state() == WkMob.State.KNEEL) BELL_FIGHT.remove(keeper.getUUID());
                else if (BELL_FIGHT.add(keeper.getUUID())) RINGS.remove(keeper.getUUID());
            }
            if (who.equals("prudence") || over) settleBoss(level, p, "iron_frame", "frame_spot");
            if (who.equals("hand") || over) settleBoss(level, p, "hand_of_renewal", "garden_bed");
            // Someone whose friends finished the fight, or who logged out right after it.
            if (Facts.get(level.getServer(), "false_heaven:boss_" + (who.equals("hand") ? "hand_of_renewal" : "iron_frame")).equals("beaten") && !who.equals(Facts.UNKNOWN)) Hooks.signal(p, "false_heaven:stopped_one");
            for (WkMob m : creatures(level, p.position(), 28)) {
                if (is(m, "banquet_hound")) {
                    ItemEntity food = level.getEntitiesOfClass(ItemEntity.class, m.getBoundingBox().inflate(12), i -> i.getItem().has(DataComponents.FOOD)).stream().min(Comparator.comparingDouble(m::distanceToSqr)).orElse(null);
                    if (food != null) {
                        m.setTarget(null);
                        m.getNavigation().moveTo(food, 1.3);
                        if (m.distanceTo(food) < 2) m.stagger(25);
                    }
                }
                if (is(m, "iron_frame") && m.phase() >= 2 && m.state() != WkMob.State.KNEEL) {
                    m.look("false_heaven:empty_frame");
                    if (!over && Facts.get(level.getServer(), "false_heaven:prudence_alive").equals(Facts.UNKNOWN) && creatures(level, m.position(), 48).stream().noneMatch(o -> is(o, "prudence_afoot"))) {
                        WkMob she = MobSystem.spawn(level, "false_heaven:prudence_afoot", m.blockPosition().offset(2, 0, 2));
                        if (she != null) she.say("No, dear. Do not ring that near me. I have rather a lot waiting.");
                    }
                }
                if (is(m, "prudence_afoot") && !Facts.get(level.getServer(), "false_heaven:prudence_alive").equals("no") && creatures(level, m.position(), 48).stream().noneMatch(o -> is(o, "iron_frame") && o.state() != WkMob.State.KNEEL && o.state() != WkMob.State.SLEEP)) {
                    if (m.addTag("told")) m.say("Nineteen. I can still say all the names. Do you want to hear them?");
                    m.sit(100);
                }
            }
        }
        for (AbstractArrow a : level.getEntitiesOfClass(AbstractArrow.class, p.getBoundingBox().inflate(40), a -> !a.getTags().contains("rung"))) {
            BlockPos q = BlockPos.containing(a.position().add(a.getLookAngle().scale(.3)));
            for (BlockPos b : BlockPos.betweenClosed(q.offset(-1, -1, -1), q.offset(1, 1, 1))) if (level.getBlockState(b).is(block("bell_stand"))) {
                a.addTag("rung");
                ServerPlayer by = a.getOwner() instanceof ServerPlayer s ? s : null;
                // A shot of a weapon has already struck it.
                if (by != null && Objects.requireNonNullElse(STRUCK.put(by.getUUID(), time + 20), 0L) > time) break;
                ring(level, b.getCenter(), 16, by);
                break;
            }
        }
    }

    private static void settleBoss(ServerLevel level, ServerPlayer p, String boss, String at) {
        BlockPos pos = point(level, at);
        if (pos != null && pos.getCenter().distanceTo(p.position()) < 60 && level.isLoaded(pos)) WorldSystem.MARKS.get("boss").place(level, NS + ":" + boss, pos, null);
    }

    // --- the rule -----------------------------------------------------------------------------------------------------

    private static final class Waiting implements Hooks.Rule {
        @Override
        public void enter(ServerPlayer p) {
            LAST.put(p.getUUID(), p.getHealth());
            DIRTY.add(p.getUUID());
            SAFE.remove(p.getUUID());
            if (Facts.questState.apply(p, "false_heaven:ever_well").equals("new")) Hooks.run(p, List.of("start:false_heaven:ever_well"));
        }

        @Override
        public void leave(ServerPlayer p) {
            settle(p, false);
            Keeper.of(p).sync();
        }

        @Override
        public void tick(ServerPlayer p) {
            UUID id = p.getUUID();
            CompoundTag w = waiting(p);
            if (!p.isAlive() || p.isCreative()) return;
            if (p.tickCount < 5) LAST.put(id, p.getHealth());
            float hp = p.getHealth(), last = LAST.getOrDefault(id, hp), harm = w.getFloat("harm");
            if (harm > 0 && hp > last + .001f) {
                mend(p, hp - last);
                p.setHealth(hp = last);
            }
            if (harm > hp) w.putFloat("harm", hp);
            LAST.put(id, hp);
            food(p, harm);
            // Nothing here finishes falling, so nobody lands hard.
            if (p.fallDistance > 2.5f) p.resetFallDistance();
            if (p.isInWater() && !p.isShiftKeyDown() && p.getY() < 168 && Direction.Plane.HORIZONTAL.stream().anyMatch(d -> p.level().getBlockState(p.blockPosition().relative(d)).is(block("chapel_glass")))) Fx.launch(p, new Vec3(0, .75, 0));
            if (p.onGround() && p.tickCount % 20 == 0 && !p.level().getBlockState(p.getOnPos()).is(block("loose_stone")) && !p.level().getBlockState(p.getOnPos()).is(block("tower_floor"))) {
                Vec3 was = SAFE.put(id, p.position());
                BlockPos palm = was == null || was.y - p.getY() < 40 ? null : point(p.serverLevel(), "the_palm");
                if (palm != null && p.getY() < palm.getY() + 40 && Math.hypot(palm.getX() - p.getX(), palm.getZ() - p.getZ()) < 110) p.sendSystemMessage(Component.literal("Nothing broken. The water in the glass shaft, under the middle of the city, carries you back up to Quorum House."));
            }
            if (p.tickCount % 20 == 0 && !w.getBoolean("belled")) late(p);
            if (p.getY() < 24) {
                Vec3 s = SAFE.get(id);
                p.resetFallDistance();
                if (s == null) WorldSystem.warp(p, NS);
                else p.teleportTo(p.serverLevel(), s.x, s.y, s.z, p.getYRot(), p.getXRot());
                add(p, 4);
                Fx.popup(p.serverLevel(), p.getEyePosition(), "FLUMP", PALE, 1.4f);
            }
            if (p.tickCount % 20 == 0) bench(p);
            if (p.tickCount % 20 == 0 && Facts.questState.apply(p, "false_heaven:two_columns").equals("step:up") && !below(p, "well", 5)) Hooks.signal(p, "false_heaven:back_up");
            FalseHeavenExtra.tick(p);
            if (p.tickCount % 5 != 0) return;
            float owed = owed(p);
            String note = w.getBoolean("sewn") ? "Sewn shut: ring twice" : harm <= 0 ? "" : owed >= hp - .01f ? "Eat before you ring!" : owed <= 0 ? "Made good. Ring" : hearts(harm) + " pale" + (w.getFloat("mend") > 0 ? ", " + hearts(w.getFloat("mend")) + " made good" : "");
            Fx.gauge(p, Math.clamp(owed / Math.max(1, hp) * 100, 0, 100), note);
            if (DIRTY.remove(id)) Keeper.of(p).sync();
        }

        /** Patience hands her bell to one player. Whoever comes later or stood beside it gets one too. */
        private static void late(ServerPlayer p) {
            String quest = Facts.questState.apply(p, "false_heaven:ever_well");
            if (quest.equals("new") || quest.equals("step:gardener") || !bell(p)) return;
            Hooks.run(p, List.of("give:false_heaven:ever_bread*2"));
            p.sendSystemMessage(Component.literal("Patience Orme lends you a handbell. Whatever is hit here only waits, you too. Hit often, then hold the bell and right click. Eat first if your hearts are pale."));
        }

        private static String hearts(float hp) {
            int half = Math.round(hp);
            return half / 2 + (half % 2 == 1 ? "½" : "");
        }

        /** Food does its good at once in the ledger, and to the body at the next ring. */
        private static void food(ServerPlayer p, float harm) {
            UUID id = p.getUUID();
            var eats = p.isUsingItem() ? p.getUseItem().get(DataComponents.FOOD) : null;
            if (eats != null && p.getUseItemRemainingTicks() <= 2) ATE.put(id, eats.nutrition());
            else if (!p.isUsingItem() && ATE.containsKey(id)) {
                float good = 1 + ATE.remove(id) * .6f;
                if (harm > 0) {
                    mend(p, good);
                    Fx.popup(p.serverLevel(), p.getEyePosition(), "...later", 0x7FAE78);
                }
            }
            if (harm > waiting(p).getFloat("mend") && p.getFoodData().getFoodLevel() >= 20) p.getFoodData().setFoodLevel(19);
        }

        /** One long evening on a bench. */
        private static void bench(ServerPlayer p) {
            if (!Facts.questState.apply(p, "false_heaven:a_bench").equals("step:stay")) return;
            BlockPos b = point(p.serverLevel(), "crane_bench");
            if (b == null || b.getCenter().distanceTo(p.position()) > 6) return;
            int t = BENCHED.merge(p.getUUID(), 1, Integer::sum);
            WkMob crane = MobSystem.find(p.serverLevel(), "false_heaven:crane");
            for (String s : BENCH) {
                int digits = Character.isDigit(s.charAt(1)) ? 2 : 1;
                if (crane != null && t == Integer.parseInt(s.substring(0, digits))) crane.say(s.substring(digits));
            }
            if (t < 62) return;
            BENCHED.remove(p.getUUID());
            Fx.sound(p.level(), b.getCenter(), Sounds.get("sfx.bell"), .5f, .6f);
            Hooks.signal(p, "false_heaven:sat_with_crane");
        }
    }

    // --- things to use ------------------------------------------------------------------------------------------------

    /** The first try at a deadly ring only warns. A key held down is not a second try. */
    static boolean warned(ServerLevel level, ServerPlayer p, Vec3 at, double r) {
        long now = level.getGameTime(), before = Objects.requireNonNullElse(TRIED.put(p.getUUID(), now), 0L);
        for (ServerPlayer o : players(level, at, r)) {
            if (owed(o) < o.getHealth() - .01f || o == p && p.tickCount - FELT.getOrDefault(p.getUUID(), -100) < 40) continue;
            boolean known = SURE.getOrDefault(p.getUUID(), 0L) > now;
            if (known && now - before > 8) continue;
            if (known) return true;
            SURE.put(p.getUUID(), now + 80);
            Fx.popup(level, o.getEyePosition(), o == p ? "THAT WOULD END YOU" : "THAT WOULD END " + o.getScoreboardName().toUpperCase(Locale.ROOT), RED, 1.3f);
            tell(p, (o == p ? "Every heart is pale. Eat first" : "Every heart of " + o.getScoreboardName() + " is pale. Let them eat first") + ", or ring again to do it anyway.");
            return true;
        }
        return false;
    }

    private static void uses() {
        // A bell is there to be struck, so the left button does what the right one does.
        List<String> bells = List.of("bell_stand", "street_bell", "great_bell");
        for (String b : bells) CombatSystem.ANSWERS.add(NS + ":" + b);
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> {
            if (player instanceof ServerPlayer p && !p.isCreative()) for (String b : bells) if (level.getBlockState(pos).is(block(b))) Hooks.USES.get(NS + ":" + b).use(p, p.serverLevel(), pos, ItemStack.EMPTY);
            return InteractionResult.PASS;
        });
        // The game itself drops a click on an item that is cooling down.
        UseItemCallback.EVENT.register((player, level, hand) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer p && stack.is(item("handbell")) && p.getCooldowns().isOnCooldown(stack.getItem())) {
                long now = level.getGameTime();
                if (now - Objects.requireNonNullElse(TRIED.put(p.getUUID(), now), 0L) > 8) tell(p, "The bell is still humming. Wait a moment.");
            }
            return InteractionResultHolder.pass(stack);
        });
        Hooks.use("false_heaven:handbell", (p, level, pos, stack) -> {
            if (p.getCooldowns().isOnCooldown(stack.getItem())) return true;
            boolean home = here(level);
            if (home) {
                if (warned(level, p, p.position(), 12)) return true;
                ring(level, p.position(), 12, p);
                if (creatures(level, p.position(), 40).stream().anyMatch(m -> CRACKS.containsKey(m.getUUID()))) tell(p, "Too far. What you hit still waits. Ring within 12 steps of it.");
            } else {
                Fx.sound(level, p.position(), Sounds.get("sfx.bell"), 1.4f, 1);
                Fx.ring(level, ParticleTypes.END_ROD, p.position().add(0, .5, 0), 8, 40);
                Fx.popup(level, p.getEyePosition(), "DING!", GOLD);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8))) if (e == p || Hooks.mayHurt(p, e)) {
                    e.removeAllEffects();
                    e.clearFire();
                    e.setTicksFrozen(0);
                }
            }
            // What puts itself together again stands up after 90 ticks. The second ring has to come before that.
            boolean apart = home && creatures(level, p.position(), 12).stream().anyMatch(m -> m.state() == WkMob.State.DOWN);
            if (apart) {
                learn(p, "apart", "It gets up again", "It lies in pieces, but it puts itself together. Ring your handbell a second time before it stands.");
                tell(p, "In pieces. Ring again before it gets up!");
            }
            p.getCooldowns().addCooldown(stack.getItem(), apart ? 25 : home ? 160 : 1200);
            return true;
        });
        Hooks.use("false_heaven:bell_stand", (p, level, pos, stack) -> {
            if (STRUCK.getOrDefault(p.getUUID(), 0L) > level.getGameTime() || here(level) && warned(level, p, pos.getCenter(), 16)) return true;
            STRUCK.put(p.getUUID(), level.getGameTime() + 20);
            if (here(level)) ring(level, pos.getCenter(), 16, p);
            else Fx.sound(level, pos.getCenter(), Sounds.get("sfx.bell"), 1.4f, 1);
            return true;
        });
        Hooks.use("false_heaven:pocket_steps", (p, level, pos, stack) -> {
            if (p.getCooldowns().isOnCooldown(stack.getItem())) return true;
            Direction d = p.getDirection();
            BlockPos at = p.blockPosition().below();
            Falls falls = Falls.of(level);
            for (int i = 1; i <= 6; i++) {
                BlockPos q = at.relative(d, i).above(i - 1);
                if (level.getBlockState(q).isAir()) falls.swap(level, q, block("hanging_stone").defaultBlockState(), Blocks.AIR.defaultBlockState(), 1200);
            }
            p.getCooldowns().addCooldown(stack.getItem(), 60);
            return true;
        });
        Hooks.use("false_heaven:curtain", (p, level, pos, stack) -> {
            for (BlockPos q : BlockPos.betweenClosed(pos.offset(-12, -10, -12), pos.offset(12, 10, 12))) if (level.getBlockState(q).is(block("founders_curtain"))) level.setBlockAndUpdate(q.immutable(), Blocks.AIR.defaultBlockState());
            Fx.popup(level, pos.getCenter(), "SWISSSH", 0x8F2F45, 2);
            Fx.sound(level, pos.getCenter(), Sounds.get("sfx.whoosh"), 1.5f, .7f);
            return true;
        });
        Hooks.use("false_heaven:great_bell", (p, level, pos, stack) -> {
            String bell = Facts.get(level.getServer(), "false_heaven:bell");
            boolean hung = bell.equals("hung");
            // The clapper went to those who were there when the Bellkeeper knelt. Whoever came later, or whose friend left with it, gets one here.
            if (bell.equals("fetched") && clappers(p) == 0) Hooks.run(p, List.of("give:false_heaven:great_clapper"));
            if (!hung && clappers(p) == 0) {
                Fx.popup(level, pos.getCenter(), "NO CLAPPER", PALE);
                tell(p, "The bell has no clapper. The Bellkeeper in the Falling Tower has it.");
                return false;
            }
            if (!hung) {
                FalseHeavenExtra.stroke(level, p);
                return false;
            }
            // Whoever closed the vote without choosing can ask for it again.
            if (Facts.questState.apply(p, "false_heaven:whose_account").equals("step:vote")) Hooks.run(p, List.of("vote:false_heaven:everwell_bell"));
            return true;
        });
        Hooks.use("false_heaven:street_bell", (p, level, pos, stack) -> {
            int bell = 0;
            double best = 1e9;
            for (int i = 1; i <= 7; i++) {
                BlockPos b = point(level, "bell_" + i);
                if (b != null && b.distSqr(pos) < best) {
                    best = b.distSqr(pos);
                    bell = i;
                }
            }
            if (bell == 6) {
                Fx.popup(level, pos.getCenter(), "clunk", PALE);
                Fx.sound(level, pos.getCenter(), Sounds.get("sfx.clank"), 1, .7f);
                return true;
            }
            int note = 0, now = TUNED.getOrDefault(p.getUUID(), 0);
            for (int i = 0; i < TUNE.length; i++) if (TUNE[i] == bell) note = i;
            Fx.sound(level, pos.getCenter(), Sounds.get("sfx.bell"), 1.5f, .6f + note * .16f);
            boolean right = note == now;
            now = right ? now + 1 : note == 0 ? 1 : 0;
            Fx.popup(level, pos.getCenter(), right || note == 0 ? "DING " + now + " of 6" : "...from the lowest", right ? GOLD : PALE);
            if (now == TUNE.length) {
                now = 0;
                Fx.popup(level, p.getEyePosition(), "THE TUNE!", GOLD, 2);
                Hooks.signal(p, "false_heaven:tuned");
            }
            TUNED.put(p.getUUID(), now);
            return true;
        });
    }

    // --- attacks of their own -----------------------------------------------------------------------------------------

    static Vec3 flat(Vec3 v) {
        Vec3 f = v.multiply(1, 0, 1);
        return f.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : f.normalize();
    }

    /** Three by three blocks of wall that are gone again after ten seconds. Never replaces anything. */
    private static void close(ServerLevel level, Vec3 at, Vec3 away) {
        Vec3 side = new Vec3(-away.z, 0, away.x);
        for (int i = -1; i <= 1; i++) for (int y = 0; y < 3; y++) {
            BlockPos q = BlockPos.containing(at.add(away.scale(3)).add(side.scale(i)).add(0, y, 0));
            if (level.getBlockState(q).isAir() && level.getEntitiesOfClass(LivingEntity.class, new AABB(q)).isEmpty()) Falls.of(level).swap(level, q, block("chalk_brick").defaultBlockState(), Blocks.AIR.defaultBlockState(), 200);
        }
        Fx.popup(level, at.add(away.scale(3)).add(0, 2, 0), "CLOSED", PALE);
    }

    private static void attacks() {
        Hooks.attack("false_heaven:heron_leap", (m, t, a, tick) -> {
            if (tick == 0) Fx.launch(m, flat(t.position().subtract(m.position())).scale(Math.min(1.1, m.distanceTo(t) * .14)).add(0, .5, 0));
            if (tick < 8 || !m.onGround() && tick < 30) return false;
            if (m.distanceTo(t) < 3) m.strike(t, 1.2, a);
            return true;
        });
        Hooks.attack("false_heaven:settle", (m, t, a, tick) -> {
            WkMob friend = creatures((ServerLevel) m.level(), m.position(), 16).stream().filter(o -> !is(o, "halo") && o.kind().equals("mob") && o.getTarget() != null).min(Comparator.comparingDouble(m::distanceToSqr)).orElse(null);
            if (friend == null || tick > 110) return true;
            Vec3 want = friend.position().add(0, friend.getBbHeight() + .1, 0).subtract(m.position());
            Fx.launch(m, want.length() > .5 ? want.normalize().scale(Math.min(.5, want.length())) : want);
            return false;
        });
        Hooks.attack("false_heaven:sew", (m, t, a, tick) -> {
            if (!(t instanceof ServerPlayer p) || m.distanceTo(p) > 14 || !m.hasLineOfSight(p)) return true;
            Fx.line(p.serverLevel(), ParticleTypes.WAX_ON, m.getEyePosition(), p.getEyePosition(), .4);
            m.strike(p, .5, a);
            if (waiting(p).getFloat("harm") > 0) {
                waiting(p).putBoolean("sewn", true);
                DIRTY.add(p.getUUID());
                Fx.popup(p.serverLevel(), p.getEyePosition(), "STITCH!", GOLD, 1.3f);
                learn(p, "sewn", "Sewn shut", "Your pale hearts are sewn shut and need two rings. Hit the one with the golden thread, and it snaps.");
            }
            return true;
        });
        Hooks.attack("false_heaven:close_road", (m, t, a, tick) -> {
            close((ServerLevel) m.level(), t.position(), flat(t.position().subtract(m.position())));
            return true;
        });
        Hooks.attack("false_heaven:toast", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            if (tick == 0) TOAST.put(m.getUUID(), level.getGameTime() + 60);
            m.getNavigation().stop();
            if (tick % 10 == 0) Fx.popup(level, m.getEyePosition().add(0, 1, 0), "CLINK ME", GOLD, .9f);
            if (!TOAST.containsKey(m.getUUID())) return true;
            if (tick < 60) return false;
            TOAST.remove(m.getUUID());
            for (ServerPlayer p : players(level, m.position(), 7)) m.strike(p, 1);
            Fx.popup(level, m.getEyePosition(), "HEAR, HEAR!", RED, 1.5f);
            return true;
        });
        Hooks.attack("false_heaven:stamp", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            for (ServerPlayer p : players(level, m.position(), 11)) {
                m.strike(p, .7, a);
                if (p.getMainHandItem().getItem() instanceof Weapon w) p.getCooldowns().addCooldown(w, 80);
                p.getCooldowns().addCooldown(item("handbell"), 80);
                Fx.popup(level, p.getEyePosition(), "REFUSED", RED, 1.5f);
                tell(p, "Stamped. No bell and no weapon skill for 4 seconds. You can still hit.");
            }
            Fx.shake(level, m.position(), 20, 1.5f, 10);
            return true;
        });
        Hooks.attack("false_heaven:swing", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            if (tick == 0) Fx.launch(m, t.position().add(0, .3, 0).subtract(m.position()).normalize().scale(1.5));
            if (tick % 5 == 1) for (ServerPlayer p : players(level, m.position(), 2.8)) m.strike(p, 1.2, a);
            if (tick < 5 || !m.horizontalCollision && !m.verticalCollision && tick < 26) return false;
            m.setDeltaMovement(Vec3.ZERO);
            Fx.popup(level, m.position(), "BONGGG!", GOLD, 2);
            Fx.shake(level, m.position(), 24, 1.6f, 14);
            ring(level, m.position(), 9, null);
            return true;
        });
        Hooks.attack("false_heaven:pluck", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            if (tick % 6 == 0) {
                Vec3 at = tick == 0 ? t.position() : m.position().lerp(t.position(), m.getRandom().nextDouble() * 1.3).add(m.getRandom().nextInt(5) - 2, 0, m.getRandom().nextInt(5) - 2);
                for (int i = 0; i < 2; i++) {
                    BlockPos q = BlockPos.containing(at).offset(i, 5, 0);
                    if (level.getBlockState(q).isAir()) Falls.of(level).swap(level, q, block("hanging_stone").defaultBlockState(), Blocks.AIR.defaultBlockState(), 500);
                }
                Fx.line(level, ParticleTypes.WAX_ON, at.add(.5, 0, .5), at.add(.5, 5, .5), .5);
                if (t.position().distanceTo(at) < 1.6) m.strike(t, .6, a);
            }
            return tick >= 30;
        });
        Hooks.attack("false_heaven:toll", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            if (tick % 20 == 10) {
                Vec3 look = flat(t.position().subtract(m.position()));
                Fx.launch(m, look.scale(.45));
                Fx.popup(level, m.getEyePosition(), "DONG!", 0xFFFFFF, 1.8f);
                Fx.sound(level, m.position(), Sounds.get("sfx.bell"), 2, .5f);
                for (ServerPlayer p : players(level, m.position(), 4.6)) if (flat(p.position().subtract(m.position())).dot(look) > .3 && m.strike(p, 1, a)) settle(p, true);
            }
            return tick >= 52;
        });
        Hooks.attack("false_heaven:watering", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            Vec3 dir = Vec3.directionFromRotation(0, Math.round(m.getYRot() / 90) * 90f), side = new Vec3(-dir.z, 0, dir.x), line = m.position().add(dir.scale(-18 + tick * .55));
            for (int i = -20; i <= 20; i += 2) {
                Vec3 q = line.add(side.scale(i));
                level.sendParticles(ParticleTypes.FALLING_WATER, q.x, q.y + 3, q.z, 3, .5, 1, .5, 0);
                level.sendParticles(ParticleTypes.SPLASH, q.x, q.y + .2, q.z, 4, .6, .1, .6, .1);
            }
            if (tick % 5 == 0) {
                for (ServerPlayer p : players(level, m.position(), 28)) if (Math.abs(p.position().subtract(line).dot(dir)) < 2.5) {
                    if (waiting(p).getFloat("harm") > 0) mend(p, 3);
                    else p.heal(2);
                    Fx.popup(level, p.getEyePosition(), "+", 0x7FAE78, 1.2f);
                }
                if (Math.abs(m.position().subtract(line).dot(dir)) < 3) m.heal(m.getMaxHealth() * .006f);
            }
            return tick >= 66;
        });
        Hooks.attack("false_heaven:turning", (m, t, a, tick) -> {
            ServerLevel level = (ServerLevel) m.level();
            UUID id = m.getUUID();
            if (tick == 0) TURN.put(id, 0);
            m.getNavigation().stop();
            m.setDeltaMovement(0, m.getDeltaMovement().y, 0);
            if (TURN.getOrDefault(id, 0) >= 6) {
                TURN.remove(id);
                Fx.popup(level, m.getEyePosition(), "SNAP!", GOLD, 2.2f);
                m.stagger(120);
                lose(m, m.getMaxHealth() * .03f, null);
                return true;
            }
            if (tick % 45 == 0 && tick < 180) {
                Fx.popup(level, m.getEyePosition().add(0, 1, 0), List.of("ONE.", "TWO.", "THREE.", "FOUR.").get(tick / 45), tick > 80 ? RED : GOLD, 1.4f + tick / 150f);
                Fx.shake(level, m.position(), 30, .6f + tick / 120f, 14);
                Fx.sound(level, m.position(), Sounds.get("sfx.clank"), 1.6f, .5f);
            }
            if (tick < 140) return false;
            TURN.remove(id);
            for (ServerPlayer p : players(level, m.position(), 26)) {
                m.strike(p, 1.1, a);
                Fx.push(p, flat(m.position().subtract(p.position())).scale(.9).add(0, .3, 0));
                p.getCooldowns().addCooldown(item("handbell"), 240);
                p.displayClientMessage(Component.literal("The walls came in. Your bell will not sound for a while."), true);
            }
            return true;
        });
    }

    // --- what one can wear --------------------------------------------------------------------------------------------

    private static void effects() {
        Hooks.effect("false_heaven:felt_clapper", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                FELT.put(p.getUUID(), p.tickCount);
            }
        });
        Hooks.effect("false_heaven:midwifes_watch", new Hooks.Effect() {
            @Override
            public void tick(ServerPlayer p) {
                if (p.tickCount % 10 != 0 || !here(p.level())) return;
                creatures(p.serverLevel(), p.position(), 14).stream().filter(m -> CRACKS.containsKey(m.getUUID())).min(Comparator.comparingDouble(p::distanceToSqr)).ifPresent(m ->
                        p.displayClientMessage(Component.literal(m.getName().getString() + ": " + Math.round(CRACKS.get(m.getUUID()) / m.getHealth() * 100) + "% of what it can bear is waiting"), true));
            }
        });
        Hooks.effect("false_heaven:road_seal", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                Vec3 at = source.getSourcePosition();
                if (at == null || p.getCooldowns().isOnCooldown(item("road_seal"))) return damage;
                Vec3 from = flat(at.subtract(p.position()));
                if (from.dot(flat(p.getLookAngle())) > -.2) return damage;
                p.getCooldowns().addCooldown(item("road_seal"), 300);
                close(p.serverLevel(), p.position().add(from.scale(-1)), from);
                return damage * .5f;
            }
        });
        Hooks.effect("false_heaven:waiting_coat", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                int quiet = p.tickCount - QUIET.getOrDefault(p.getUUID(), -1000);
                QUIET.put(p.getUUID(), p.tickCount);
                if (landing || quiet >= 0 && quiet < 200) return damage;
                Fx.popup(p.serverLevel(), p.getEyePosition(), "In a moment", PALE);
                Sched.in(60, () -> {
                    if (p.isAlive() && !p.hasDisconnected()) p.hurt(p.damageSources().generic(), damage * .5f);
                });
                return 0;
            }
        });
    }

    // --- blocks that are away for a while -----------------------------------------------------------------------------

    /** Saved, so that nothing stays missing when the game stops in between. */
    static final class Falls extends SavedData {
        private record Gone(BlockState now, BlockState back, long due) {}

        private final Map<BlockPos, Gone> gone = new HashMap<>();

        static Falls of(ServerLevel level) {
            return level.getDataStorage().computeIfAbsent(new Factory<>(Falls::new, Falls::read, null), "false_heaven_falls");
        }

        private static Falls read(CompoundTag tag, HolderLookup.Provider lookup) {
            Falls f = new Falls();
            var blocks = lookup.lookupOrThrow(Registries.BLOCK);
            for (var t : tag.getList("gone", 10)) {
                CompoundTag c = (CompoundTag) t;
                f.gone.put(BlockPos.of(c.getLong("at")), new Gone(NbtUtils.readBlockState(blocks, c.getCompound("now")), NbtUtils.readBlockState(blocks, c.getCompound("back")), c.getLong("due")));
            }
            return f;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
            ListTag list = new ListTag();
            gone.forEach((p, g) -> {
                CompoundTag c = new CompoundTag();
                c.putLong("at", p.asLong());
                c.put("now", NbtUtils.writeBlockState(g.now));
                c.put("back", NbtUtils.writeBlockState(g.back));
                c.putLong("due", g.due);
                list.add(c);
            });
            tag.put("gone", list);
            return tag;
        }

        boolean has(BlockPos p) {
            return gone.containsKey(p);
        }

        void swap(ServerLevel level, BlockPos p, BlockState now, BlockState back, int ticks) {
            level.setBlock(p, now, Block.UPDATE_CLIENTS);
            gone.put(p.immutable(), new Gone(now, back, level.getGameTime() + ticks));
            setDirty();
        }

        /** Puts one back at once. */
        void now(ServerLevel level, BlockPos p) {
            Gone g = gone.remove(p);
            if (g != null) level.setBlock(p, g.back, Block.UPDATE_CLIENTS);
            setDirty();
        }

        void restore(ServerLevel level) {
            if (gone.isEmpty()) return;
            long time = level.getGameTime();
            WkMob keeper = MobSystem.find(level, "false_heaven:bellkeeper"), hand = MobSystem.find(level, "false_heaven:hand_of_renewal");
            boolean fighting = keeper != null && keeper.isAlive() && keeper.state() != WkMob.State.SLEEP && keeper.state() != WkMob.State.KNEEL;
            boolean gardening = hand != null && hand.isAlive() && hand.state() != WkMob.State.SLEEP && hand.state() != WkMob.State.KNEEL;
            for (BlockPos p : gone.entrySet().stream().filter(e -> e.getValue().due <= time || !fighting && e.getValue().back.is(block("tower_floor"))).map(Map.Entry::getKey).toList()) {
                Gone g = gone.get(p);
                if (!level.isLoaded(p) || fighting && g.back.is(block("tower_floor")) || gardening && g.back.is(block("clamp"))) continue;
                if (!g.back.isAir() && !level.getEntitiesOfClass(LivingEntity.class, new AABB(p)).isEmpty()) continue;
                gone.remove(p);
                if (level.getBlockState(p).is(g.now.getBlock())) level.setBlock(p, g.back, Block.UPDATE_CLIENTS);
                setDirty();
            }
        }
    }
}
