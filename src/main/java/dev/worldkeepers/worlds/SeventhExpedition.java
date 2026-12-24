package dev.worldkeepers.worlds;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.combat.Armour;
import dev.worldkeepers.combat.Blows;
import dev.worldkeepers.core.*;
import dev.worldkeepers.gear.Artifacts;
import dev.worldkeepers.mob.Danger;
import dev.worldkeepers.mob.MobSystem;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Six peoples who remember how you behave, and everything else, which remembers how you fight. */
public final class SeventhExpedition {
    private SeventhExpedition() {}

    private static final String NS = "seventh_expedition", P = NS + ":";
    private static final String[] TOWN = {"", "Sendword", "The Second Opinion", "Fort Reply", "Arkell Works", "Together", "Homefire"};
    private static final int[] COLOR = {0xFFFFFF, 0xCFC6AE, 0x8FB1C9, 0xC24A39, 0x8A7F84, 0xB0B2A9, 0xE8762C};
    /** A ring: what they learned last leaves them open to the next one. */
    private static final String[] HABIT = {"QUICK", "HEAVY", "BEHIND", "WIDE", "FAR", "HELPED"}, PART = {"quick", "heavy", "behind", "area", "shot", "helper"};
    private static final String[] LEADER = {"", "Agnes in Sendword", "Doctor Blount in the Second Opinion", "Sergeant Rudge in Fort Reply", "H. Arkell in the Halves", "Emil in the Halves", "Captain Hask on Homefire"};
    private static final String[] LEARNED = {"PADDED!", "BRACED!", "BACK TO BACK!", "SPREAD OUT!", "BOARDS UP!", "NETS!"};
    private static final String[] OPEN = {"jump while you hit", "hit from behind", "hit three at once", "shoot or throw", "let a helper hit, or the whistle in Everyman's Pouch", "quick hits from the front"};
    private static final String[] SORRY = {"Fair enough.", "I had soup on anyway.", "Mind the hat.", "Tell them there were nine of you.", "That's me done.", "Good hit. I shall say it was better."};
    private static final String[] REASONS = {"a ladder", "whose turnip it was", "the word 'recently'", "a borrowed bucket", "who saluted first", "a bench", "the correct height of a hat", "Tuesday"};
    private static final String[] TUBES = {"\"...is not the point, Percival, the point is my soup.\"", "\"All in favour?\" A long silence. \"All in favour of being in favour?\"", "\"Nothing yet.\"", "\"Left again. They always go left.\"", "Somebody is practising a drum, very quietly, so as not to be told to stop.",
            "\"Hello? ...Hello?\" It is your own voice, from a while ago.", "\"If it knocks, we don't answer. If it stops knocking, we worry.\""};
    private static final String[] DAWNS = {"salmon", "a sort of green", "yesterday's, by mistake", "marmalade", "slate, with a stripe", "plum", "too much"};
    private static final int[] DAWN = {0x50FA8072, 0x5080C080, 0x50C0A080, 0x60FF9020, 0x50607080, 0x50904070, 0x70FFE040};

    private static final class Group {
        final int[] counts = new int[6];
        int learned = -1;
        long last;
        boolean clean = true;
    }

    /** Two patrols that quarrel, or the crowd at a town you are at war with. One at a time per save. */
    private static final class Clash {
        int a, b, wave, stood, age;
        final List<WkMob> left = new ArrayList<>(), right = new ArrayList<>();
        final int[] mine = new int[2];
        final Set<UUID> with = new HashSet<>();
        Vec3 middle;
        UUID player;
        boolean war;
    }

    private static final Map<String, Group> GROUPS = new HashMap<>();
    private static final Map<UUID, int[]> USED = new HashMap<>();
    /** The Sitting, for each who talks: chairs moved, hats put on. */
    private static final Map<UUID, int[]> TABLE = new HashMap<>();
    private static final Map<UUID, Integer> LAST = new HashMap<>(), POSTS = new HashMap<>();
    private static final Map<UUID, int[]> SWEEP = new HashMap<>();
    private static final Map<UUID, Long> LAST_AT = new HashMap<>(), STRUCK = new HashMap<>(), WORD = new HashMap<>(), HURT = new HashMap<>(), POST_AT = new HashMap<>();
    private static final Map<UUID, String> HURT_BY = new HashMap<>();
    private static final Map<UUID, ArrayDeque<Vec3>> TRAIL = new HashMap<>();
    private static final Map<UUID, Object[]> PLAN = new HashMap<>();
    private static Clash clash;
    private static int nextClash = 4000, forced = -1, faults = -1;
    private static long day = -1, calm;

    static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            GROUPS.clear(); USED.clear(); LAST.clear(); LAST_AT.clear(); STRUCK.clear(); WORD.clear(); HURT.clear(); HURT_BY.clear(); TRAIL.clear(); PLAN.clear(); POSTS.clear(); POST_AT.clear(); SWEEP.clear();
            clash = null; calm = 0; nextClash = 4000; TABLE.clear(); day = -1; faults = -1;
        });
        Hooks.rule(NS, new Hooks.Rule() {
            @Override
            public void tick(ServerPlayer p) {
                SeventhExpedition.tick(p);
            }

            @Override
            public void enter(ServerPlayer p) {
                for (int n = 1; n <= 6; n++) if (is(p.server, "standing_" + n, Facts.UNKNOWN)) set(p.server, "standing_" + n, "stranger");
                if (is(p.server, "drifts", Facts.UNKNOWN)) set(p.server, "drifts", "0");
                Fx.gauge(p, 0, "");
                wheels(p);
                // The machine is taller than a level look shows.
                Sched.in(3, () -> { if (NS.equals(Worldkeepers.ns(p.level())) && !p.isPassenger()) p.connection.teleport(p.getX(), p.getY(), p.getZ(), p.getYRot(), -16); });
                if (Facts.questState.apply(p, P + "seven_cups").equals("new")) Hooks.run(p, List.of("start:" + P + "seven_cups"));
            }
        });
        Hooks.onSignal((p, id, count) -> {
            if (id.startsWith(P)) signal(p, id.substring(P.length()));
            else if (id.equals("kill:" + P + "tryhound")) SeventhExpeditionExtra.hound(p);
            else if (id.startsWith("boss:" + P)) won(p, id.substring(5 + P.length()));
            else if (id.startsWith("fight:" + P)) GROUPS.remove(id.substring(6 + P.length()));
        });
        Facts.onChange((server, key, old, now) -> {
            if (key.startsWith(P + "standing_")) standing(server, Integer.parseInt(key.substring(key.length() - 1)), old, now);
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
            if (entity instanceof WkMob m && m.level() instanceof ServerLevel l && NS.equals(Worldkeepers.ns(l)) && taken > 0) struck(l, m, source, taken);
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> !(entity instanceof WkMob m && troop(m) > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && surrender(m, source)));
        AttackBlockCallback.EVENT.register((player, level, hand, pos, side) -> {
            // Sneaking takes one's own post down again. Without that it is there to be hit, not to be mined.
            if (!level.getBlockState(pos).is(block("practice_post")) || player.isShiftKeyDown() || player.getAbilities().instabuild || player.isSpectator()) return InteractionResult.PASS;
            if (player instanceof ServerPlayer p) practise(p, p.serverLevel(), pos);
            return InteractionResult.SUCCESS;
        });
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (!(entity instanceof WkMob m) || !m.contentId().equals(P + "sitter") || player.isSpectator()) return InteractionResult.PASS;
            if (player instanceof ServerPlayer p && hand == InteractionHand.MAIN_HAND) carry(p, m);
            return InteractionResult.SUCCESS;
        });
        uses();
        effects();
        attacks();
        SeventhExpeditionExtra.init();
        SeventhExpeditionRelics.init();
    }

    // --- small helpers

    private static boolean is(MinecraftServer s, String key, String value) {
        return Facts.get(s, P + key).equals(value);
    }

    private static void set(MinecraftServer s, String key, String value) {
        Facts.set(s, P + key, value);
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(P + id));
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(P + id));
    }

    private static void give(ServerPlayer p, String id, int n) {
        ItemStack stack = new ItemStack(item(id), n);
        StorySystem.give(p, stack);
    }

    private static boolean take(ServerPlayer p, String id, int n) {
        if (StorySystem.count(p, P + id) < n) return false;
        StorySystem.take(p, P + id, n);
        return true;
    }

    private static void tell(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), false);
    }

    private static void all(MinecraftServer s, String title, String sub) {
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (NS.equals(Worldkeepers.ns(p.level()))) Fx.title(p, Component.literal(title), Component.literal(sub), 8, 50, 14);
    }

    private static void word(ServerLevel l, Entity at, String text, int color) {
        long now = l.getGameTime();
        if (WORD.getOrDefault(at.getUUID(), 0L) > now) return;
        WORD.put(at.getUUID(), now + 14);
        Fx.popup(l, at.getEyePosition().add(0, .7, 0), text, color, 1.1f);
    }

    private static List<WkMob> near(ServerLevel l, Vec3 at, double r) {
        return l.getEntitiesOfClass(WkMob.class, new net.minecraft.world.phys.AABB(at, at).inflate(r), Entity::isAlive);
    }

    /** 1 to 6 for soldiers, 7 for deserters, 0 for everybody else. */
    private static int troop(WkMob m) {
        String id = m.contentId();
        return id.startsWith(P + "soldier_") ? id.charAt(id.length() - 1) - '0' : id.equals(P + "deserter") ? 7 : 0;
    }

    // --- standing

    private static void standing(MinecraftServer s, int n, String old, String now) {
        if (n == 4) {
            String have = Facts.get(s, P + "drifts");
            set(s, "drifts", switch (now) { case "sworn" -> "8"; case "welcome" -> "3"; case "war" -> "1"; default -> have.equals("1") ? "1" : "0"; });
        }
        if (old.equals(Facts.UNKNOWN)) return;
        all(s, TOWN[n], switch (now) { case "sworn" -> "They have put a hat on your chair"; case "welcome" -> "Your chair is turned to the table"; case "war" -> "Your chair lies on its side"; default -> "Your chair is turned away"; });
    }

    private static void raise(MinecraftServer s, int n) {
        if (is(s, "standing_" + n, "stranger")) set(s, "standing_" + n, "welcome");
    }

    /** At most one step a day, and never into a war nobody declared. */
    private static void lower(ServerPlayer p, int n) {
        String today = "" + p.level().getDayTime() / 24000;
        if (is(p.server, "quarrel_" + n, today)) return;
        String now = Facts.get(p.server, P + "standing_" + n);
        if (!now.equals("sworn") && !now.equals("welcome")) return;
        set(p.server, "quarrel_" + n, today);
        set(p.server, "standing_" + n, now.equals("sworn") ? "welcome" : "stranger");
    }

    private static void wheel(ServerPlayer p, int n, String how) {
        if (is(p.server, "wheel_" + n, Facts.UNKNOWN)) {
            set(p.server, "wheel_" + n, how);
            int have = 0;
            for (int i = 1; i <= 6; i++) if (!is(p.server, "wheel_" + i, Facts.UNKNOWN)) have++;
            set(p.server, "wheels", "" + have);
            tell(p, "Handwheel of " + TOWN[n] + ". That makes " + have + " of six." + (have < 6 ? " Still to get: " + missing(p.server, "wheel_", TOWN) + "." : ""));
        }
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) wheels(o);
    }

    /** Who of the six has no fact under this key yet. */
    private static String missing(MinecraftServer s, String key, String[] names) {
        List<String> left = new ArrayList<>();
        for (int i = 1; i <= 6; i++) if (is(s, key + i, Facts.UNKNOWN)) left.add(names[i]);
        return String.join(", ", left);
    }

    /** Every wheel that is taken, once for everybody, also for whoever comes later. */
    public static void wheels(ServerPlayer p) {
        CompoundTag had = Keeper.of(p).tag();
        for (int n = 1; n <= 6; n++) {
            if ((had.getInt("yard_wheels") >> n & 1) == 1 || is(p.server, "wheel_" + n, Facts.UNKNOWN)) continue;
            had.putInt("yard_wheels", had.getInt("yard_wheels") | 1 << n);
            if (StorySystem.count(p, P + "wheel_" + n) == 0) give(p, "wheel_" + n, 1);
        }
    }

    private static void signal(ServerPlayer p, String id) {
        MinecraftServer s = p.server;
        int n = id.charAt(id.length() - 1) - '0';
        if (id.matches("heard_[1-6]")) {
            boolean fresh = is(s, id, Facts.UNKNOWN);
            set(s, id, "yes");
            raise(s, n);
            int heard = 0;
            for (int i = 1; i <= 6; i++) if (is(s, "heard_" + i, "yes")) heard++;
            if (heard >= 3) set(s, "heard_three", "yes");
            if (heard == 6) set(s, "heard_six", "yes");
            if (fresh) tell(p, heard == 6 ? "You have heard all six accounts. Tell Tib." : heard + (heard == 1 ? " account" : " accounts") + " heard. Not heard yet: " + missing(s, "heard_", LEADER) + ".");
        } else if (id.matches("sworn_[1-6]")) {
            set(s, "standing_" + n, "sworn");
            wheel(p, n, "sworn");
        } else if (id.matches("peace_[1-6]")) {
            set(s, "standing_" + n, "welcome");
        } else if (id.matches("muster_[1-6]")) {
            muster(p, n);
        } else switch (id) {
            case "sit_call" -> {
                set(s, "sitting", "called");
                all(s, "The Sitting", "Six leaders, one table. Tib has rung the bell");
            }
            case "sit_start" -> {
                TABLE.put(p.getUUID(), new int[2]);
                tell(p, "Each leader says one wrong thing. Pick the answer that proves it wrong. Four chairs win all wheels, three hats end the evening.");
            }
            case "chair" -> {
                said(p)[0]++;
                Fx.popup(p.serverLevel(), p.getEyePosition().add(0, 1, 0), "SCRAPE", 0x8FC98F);
            }
            case "hat" -> {
                int hats = ++said(p)[1];
                Fx.popup(p.serverLevel(), p.getEyePosition().add(0, 1, 0), hats + (hats == 1 ? " HAT" : " HATS"), 0xD9483B);
            }
            case "count_chairs" -> count(p);
            default -> {}
        }
    }

    private static int[] said(ServerPlayer p) {
        return TABLE.computeIfAbsent(p.getUUID(), u -> new int[2]);
    }

    private static void count(ServerPlayer p) {
        int chairs = said(p)[0], hats = said(p)[1];
        TABLE.remove(p.getUUID());
        if (!is(p.server, "sitting", "called")) return;
        if (hats >= 3 || chairs < 4) {
            if (TABLE.keySet().stream().anyMatch(u -> p.server.getPlayerList().getPlayer(u) != null)) {
                tell(p, hats + " hats. Somebody else is still talking, so nobody gets up. Sit down again.");
                return;
            }
            set(p.server, "sitting", null);
            all(p.server, hats + " hats", "The evening is over. Tib will ring again when you ask her");
            return;
        }
        set(p.server, "sitting", "done");
        for (int n = 1; n <= 6; n++) {
            if (!is(p.server, "standing_" + n, "sworn")) set(p.server, "standing_" + n, "welcome");
            wheel(p, n, "table");
        }
        all(p.server, chairs + " chairs", "Six handwheels on one table, and an argument about whose cup that is");
        for (ServerPlayer o : p.server.getPlayerList().getPlayers()) Hooks.run(o, List.of("xp:500"));
    }

    private static void won(ServerPlayer p, String boss) {
        switch (boss) {
            case "dummy" -> set(p.server, "dummy", "beaten");
            case "argument" -> set(p.server, "argument", "settled");
            case "ilse" -> set(p.server, "hask", "settled");
            default -> {}
        }
        Group g = GROUPS.remove(boss);
        if (List.of("dummy", "argument", "ilse", "regulator").contains(boss) && (g == null || g.clean)) Hooks.signal(p, P + "clean_win");
        if (boss.equals("regulator")) {
            faults = -1;
            Keeper.of(p).flag("ability_size_up", true);
            Keeper.of(p).sync();
        }
    }

    // --- lessons

    private static String key(WkMob m) {
        return m.contentId().substring(m.contentId().indexOf(':') + 1);
    }

    private static ServerPlayer owner(DamageSource source) {
        if (source.getEntity() instanceof ServerPlayer p) return p;
        return source.getEntity() instanceof OwnableEntity o && o.getOwner() instanceof ServerPlayer p ? p : null;
    }

    private static int habit(ServerPlayer p, LivingEntity m, DamageSource source) {
        if (forced >= 0) return forced;
        if (source.getEntity() != p) return 5;
        if (source.getDirectEntity() instanceof Projectile) return 4;
        int[] n = SWEEP.computeIfAbsent(p.getUUID(), u -> new int[]{Integer.MIN_VALUE, 0});
        if (n[0] != p.tickCount) {
            n[0] = p.tickCount;
            n[1] = 0;
        }
        if (++n[1] >= 3 || source.getDirectEntity() != p || source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.IS_FIRE)) return 3;
        Vec3 to = p.position().subtract(m.position()).multiply(1, 0, 1).normalize();
        if (to.dot(Vec3.directionFromRotation(0, m.yBodyRot)) < -.35) return 2;
        String held = BuiltInRegistries.ITEM.getKey(p.getMainHandItem().getItem()).getPath();
        return p.fallDistance > 0 && !p.onGround() || held.matches(".*(hammer|greatsword|mace|_axe).*") ? 1 : 0;
    }

    /** For the class quest: which of the six ways of hitting somebody has not used yet. */
    static String unused(ServerPlayer p) {
        int[] used = USED.getOrDefault(p.getUUID(), new int[6]);
        List<String> left = new ArrayList<>();
        for (int i = 0; i < 6; i++) if (used[i] == 0) left.add(HABIT[i]);
        return left.isEmpty() ? "" : "Still missing: " + String.join(", ", left) + ".";
    }

    private static void struck(ServerLevel l, WkMob m, DamageSource source, float taken) {
        ServerPlayer p = owner(source);
        if (p == null) return;
        String id = key(m);
        int h = habit(p, m, source);
        long now = l.getGameTime();
        STRUCK.put(m.getUUID(), now);
        LAST.put(p.getUUID(), h);
        LAST_AT.put(p.getUUID(), now);
        int[] used = USED.computeIfAbsent(p.getUUID(), u -> new int[6]);
        if (used[h]++ == 0) {
            int kinds = 0;
            for (int u : used) if (u > 0) kinds++;
            if (kinds == 6) Hooks.signal(p, P + "all_habits");
        }
        if (SeventhExpeditionExtra.scored(p, m, h)) return;
        Group g = GROUPS.computeIfAbsent(id, k -> new Group());
        if (id.equals("old_lesson") && g.learned < 0) {
            int most = 0;
            for (int i = 1; i < 6; i++) if (used[i] > used[most]) most = i;
            learn(l, m, g, most);
        }
        if (now - g.last > 1200) forget(l, m, g);
        g.last = now;
        if (g.learned >= 0) wear(m, g.learned);
        if (h == g.learned) {
            m.setHealth(Math.min(m.getMaxHealth(), m.getHealth() + taken * .7f));
            word(l, m, "READY FOR THAT", 0xB8C4D0);
            Fx.gauge(p, 5, "They know " + HABIT[h] + ". Now " + OPEN[h]);
        } else {
            if (g.learned >= 0 && h == (g.learned + 1) % 6) {
                m.setHealth(Math.max(1, m.getHealth() - taken * (Artifacts.worn(p, P + "rudges_button") ? .7f : .5f)));
                word(l, m, "GAP!", 0xFFC030);
                Fx.sound(l, m.position(), Sounds.get("sfx.hit_crit"), 1, 1);
                Hooks.signal(p, P + "gap");
                Feats.count(p, P + "ring_round", 1);
            }
            boolean boss = m.kind().contains("boss");
            int need = id.equals("tryhound") || id.equals("regulator") && m.phase() == 2 ? 3 : boss ? 10 : 5;
            for (int i = 0; i < 6; i++) if (i != h && g.counts[i] > 0 && now % 2 == 0) g.counts[i]--;
            Fx.gauge(p, 5f * Math.min(need, g.counts[h] + 1) / need, HABIT[h] + (g.learned >= 0 ? ", they know " + HABIT[g.learned] : ""));
            if (++g.counts[h] >= need) {
                learn(l, m, g, h);
                copy(m, p, true);
            }
        }
        tricks(l, m, p, id, source, taken);
        if (troop(m) == 7 && m.getHealth() < m.getMaxHealth() / 2) surrender(m, source);
    }

    private static void wear(WkMob m, int habit) {
        for (int i = 0; i < 6; i++) if (m.shows(PART[i]) != (i == habit)) m.show(PART[i], i == habit);
    }

    private static void learn(ServerLevel l, WkMob m, Group g, int habit) {
        g.learned = habit;
        g.clean = false;
        Arrays.fill(g.counts, 0);
        for (WkMob o : near(l, m.position(), 24)) if (o.contentId().equals(m.contentId())) wear(o, habit);
        Fx.popup(l, m.getEyePosition().add(0, 1.3, 0), LEARNED[habit], 0xE8B23C, 1.5f);
        Fx.sound(l, m.position(), Sounds.get("sfx.chalk"), 1.2f, .8f);
        for (ServerPlayer p : l.players()) if (p.distanceTo(m) < 40) explain(p);
        for (ServerPlayer p : l.players()) if (p.distanceTo(m) < 40) p.displayClientMessage(Component.literal("They have learned " + HABIT[habit] + ". Now " + OPEN[habit]), true);
    }

    /** Once for each player, the first time it matters. */
    private static void explain(ServerPlayer p) {
        if (Keeper.of(p).flag(P + "lessons")) return;
        Keeper.of(p).flag(P + "lessons", true);
        StorySystem.toast(p, "tip", "Everything here learns", "Hit the same way too often and they are ready for it: that hit does only a third. Then hit another way. The bar on the right says which hit does extra damage now.", List.of());
    }

    /** The Dummy learns what is on the rack, whether it wants to or not. */
    static void teach(ServerLevel l, WkMob m, int habit) {
        learn(l, m, GROUPS.computeIfAbsent(key(m), k -> new Group()), habit);
    }

    private static final String[] REMARK = {"One like that, please. Thank you.", "Heavy. Who carries that all day?", "Ah. From over there, is it.", "It glows. Does it have to glow?", "Bare hands. Now that's cheap."};

    /** They put their own things down and hold what you hold. */
    private static void copy(WkMob m, ServerPlayer p, boolean loud) {
        if (troop(m) == 0) return;
        ItemStack held = p.getMainHandItem();
        String id = BuiltInRegistries.ITEM.getKey(held.getItem()).getPath();
        for (WkMob o : near((ServerLevel) m.level(), m.position(), 24)) {
            if (!o.contentId().equals(m.contentId())) continue;
            o.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, held.copyWithCount(1));
            o.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0);
            o.show("own", held.isEmpty());
        }
        if (loud) m.say(REMARK[held.isEmpty() ? 4 : id.matches(".*(hammer|greatsword|mace|_axe|spear).*") ? 1 : id.matches(".*(bow|cannon|throwing|pouch|trident).*") ? 2 : id.matches(".*(staff|book|catalyst|totem).*") ? 3 : 0]);
    }

    private static void forget(ServerLevel l, WkMob m, Group g) {
        g.learned = -1;
        Arrays.fill(g.counts, 0);
        for (WkMob o : near(l, m.position(), 32)) if (o.contentId().equals(m.contentId())) wear(o, -1);
    }

    /** The one idea of three wild creatures. */
    private static void tricks(ServerLevel l, WkMob m, ServerPlayer p, String id, DamageSource source, float taken) {
        if (id.equals("pikehedge")) {
            Vec3 to = p.position().subtract(m.position());
            double a = (Math.toDegrees(Math.atan2(-to.x, to.z)) - m.yBodyRot + 405 + 360) % 360;
            String side = List.of("front", "right", "back", "left").get((int) (a / 90) % 4);
            if (m.shows(side) && source.getDirectEntity() == p) {
                m.setHealth(Math.min(m.getMaxHealth(), m.getHealth() + taken * .6f));
                m.strike(p, .5);
                word(l, m, "PRICKLE", 0x7FC060);
            }
            for (String x : List.of("front", "right", "back", "left")) m.show(x, x.equals(side));
        } else if (id.equals("backchat") && !m.shows("full")) {
            m.setHealth(Math.min(m.getMaxHealth(), m.getHealth() + taken * .8f));
            m.show("full", true);
            word(l, m, "GULP", 0xF0D27A);
            Danger.ring(l, m.position(), 5, 32, 0xF0D27A);
            Sched.in(32, () -> {
                if (!m.isAlive()) return;
                m.show("full", false);
                Fx.popup(l, m.getEyePosition().add(0, 1, 0), "CROAK!", 0xF0D27A, 1.6f);
                Fx.sound(l, m.position(), Sounds.get("sfx.boing"), 1.2f, .6f);
                for (ServerPlayer t : l.players()) if (t.distanceTo(m) < 5 && m.strike(t, 1)) Fx.push(t, t.position().subtract(m.position()).normalize().scale(.9).add(0, .35, 0));
                m.stagger(50);
            });
        }
    }

    private static void practise(ServerPlayer p, ServerLevel l, BlockPos pos) {
        // A swing reaches the post twice, once as a swing and once as a click, and a held button every tick.
        if (l.getGameTime() - POST_AT.getOrDefault(p.getUUID(), -99L) < 4) return;
        POST_AT.put(p.getUUID(), l.getGameTime());
        int n = POSTS.merge(p.getUUID(), 1, Integer::sum);
        Fx.gauge(p, Math.min(5, n), "PRACTICE");
        Vec3 at = Vec3.atCenterOf(pos).add(0, 1, 0);
        if (n < 5) Fx.popup(l, at, new String[]{"TOK", "TOK", "TOK?", "HM"}[n - 1], 0xE9E4D4);
        else if (n == 5) {
            Fx.popup(l, at, "PADDED!", 0xE8B23C, 1.5f);
            l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, Blocks.HAY_BLOCK.defaultBlockState()), at.x, at.y - .5, at.z, 40, .4, .4, .4, .1);
            tell(p, "The post has tied straw round itself. It was watching. Now jump and hit it: that is a new kind of hit.");
            explain(p);
            Hooks.signal(p, P + "practiced");
        } else {
            boolean heavy = p.fallDistance > 0 && !p.onGround();
            Fx.popup(l, at, heavy ? "GAP!" : "READY FOR THAT", heavy ? 0xFFC030 : 0xB8C4D0);
            if (heavy) Hooks.signal(p, P + "gap");
            if (n > 12) POSTS.remove(p.getUUID());
        }
        Fx.sound(l, at, Sounds.get("sfx.hit_wood"), .8f, .9f + n * .04f);
    }

    // --- soldiers

    /** Nobody hits a bare head. */
    private static boolean surrender(WkMob m, DamageSource source) {
        if (m.state() == WkMob.State.SIT) return true;
        ServerLevel l = (ServerLevel) m.level();
        int n = troop(m);
        ServerPlayer p = owner(source);
        m.setHealth(Math.max(1, m.getHealth()));
        m.sit(160);
        m.say(SORRY[l.random.nextInt(SORRY.length)]);
        Fx.popup(l, m.getEyePosition().add(0, .8, 0), "HAT DOWN", COLOR[n == 7 ? 0 : n], 1.2f);
        Fx.sound(l, m.position(), Sounds.get("sfx.poof"), .7f, 1.2f);
        if (p != null) {
            if (!m.getMainHandItem().isEmpty()) Feats.count(p, P + "own_medicine", 1);
            m.spawnAtLocation(new ItemStack(item("hat_" + (n == 7 ? 1 + l.random.nextInt(6) : n))));
            if (l.random.nextFloat() < .6f) m.spawnAtLocation(new ItemStack(item("truce_token"), 1 + l.random.nextInt(2)));
            Hooks.signal(p, "kill:" + m.contentId());
        }
        Clash c = clash;
        boolean inClash = SeventhExpeditionExtra.marching(m) || c != null && (c.left.contains(m) || c.right.contains(m));
        if (inClash && c != null && p != null && !SeventhExpeditionExtra.marching(m)) c.mine[c.left.contains(m) ? 0 : 1]++;
        else if (p != null && n < 7 && !is(l.getServer(), "standing_" + n, "war")) lower(p, n);
        return true;
    }

    /** Where somebody can stand within sight of from, as near to the wanted spot as possible: not in a wall, on a roof or over an edge. */
    public static BlockPos floor(ServerLevel l, Vec3 from, Vec3 want) {
        for (double t = 1; t > .15; t -= .15) {
            BlockPos b = BlockPos.containing(from.lerp(want, t));
            for (int i = 0; i < 17; i++) {
                BlockPos q = b.above(i % 2 == 0 ? -i / 2 : (i + 1) / 2);
                if (!l.getBlockState(q).getCollisionShape(l, q).isEmpty() || !l.getBlockState(q.above()).getCollisionShape(l, q.above()).isEmpty() || !l.getFluidState(q).isEmpty()) continue;
                if (l.getBlockState(q.below()).getCollisionShape(l, q.below()).isEmpty() || l.getBlockState(q.below()).is(BlockTags.LEAVES)) continue;
                Vec3 eye = Vec3.atBottomCenterOf(q).add(0, 1.6, 0);
                if (l.clip(new ClipContext(from.add(0, 1.6, 0), eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() == HitResult.Type.MISS) return q;
            }
        }
        return BlockPos.containing(from);
    }

    private static BlockPos top(ServerLevel l, Vec3 at) {
        BlockPos b = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(at));
        return Math.abs(b.getY() - at.y) > 8 ? BlockPos.containing(at) : b;
    }

    private static WkMob soldier(ServerLevel l, String id, BlockPos b) {
        WkMob m = MobSystem.spawn(l, P + id, b);
        if (m != null) m.addTag("wk_march");
        return m;
    }

    /** The beaten sit a while before the sweep takes them. */
    static boolean clashing(ServerLevel l) {
        return clash != null || l.getGameTime() < calm;
    }

    private static void quarrel(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        double a = Math.toRadians(p.getYRot() + 90 + l.random.nextInt(60) - 30);
        Clash c = new Clash();
        c.a = 1 + l.random.nextInt(6);
        c.b = 1 + (c.a + l.random.nextInt(5)) % 6;
        c.player = p.getUUID();
        c.middle = p.position().add(Math.cos(a) * 24, 0, Math.sin(a) * 24);
        for (int i = 0; i < 2; i++) {
            Vec3 side = new Vec3(-Math.sin(a), 0, Math.cos(a)), row = new Vec3(Math.cos(a), 0, Math.sin(a)).scale(i * 2 - 1);
            WkMob x = soldier(l, "soldier_" + c.a, top(l, c.middle.add(side.scale(7)).add(row))), y = soldier(l, "soldier_" + c.b, top(l, c.middle.add(side.scale(-7)).add(row)));
            if (x != null) c.left.add(x);
            if (y != null) c.right.add(y);
        }
        if (c.left.isEmpty() || c.right.isEmpty()) return;
        c.middle = c.left.getFirst().position().add(c.right.getFirst().position()).scale(.5);
        clash = c;
        Fx.title(p, Component.literal("A Quarrel"), Component.literal(TOWN[c.a] + " and " + TOWN[c.b] + ", about " + REASONS[l.random.nextInt(REASONS.length)]), 8, 60, 14);
        tell(p, "Help one side, or stand between them with your hands down.");
        Fx.sound(l, c.middle, Sounds.get("sfx.horn"), 2, 1);
    }

    private static void muster(ServerPlayer p, int n) {
        if (clash != null) finish(p.serverLevel(), clash);
        set(p.server, "standing_" + n, "war");
        Clash c = new Clash();
        c.war = true;
        c.a = n;
        c.player = p.getUUID();
        c.middle = p.position();
        clash = c;
        wave(p, c);
    }

    private static void wave(ServerPlayer p, Clash c) {
        ServerLevel l = p.serverLevel();
        int count = c.a == 1 ? 9 : 2;
        for (int i = 0; i < count; i++) {
            double a = Math.PI * 2 * i / count, r = c.a == 1 ? 5 + i % 3 * 2 : 11;
            WkMob m = soldier(l, c.a == 1 ? "sitter" : "soldier_" + c.a, floor(l, c.middle, c.middle.add(Math.cos(a) * r, 0, Math.sin(a) * r)));
            if (m == null) continue;
            c.left.add(m);
            if (c.a != 1) m.setTarget(p);
        }
        c.wave++;
        if (c.a == 1) {
            Fx.title(p, Component.literal("They do not fight"), Component.literal("Right-click each of the nine to carry them aside"), 8, 70, 14);
            Fx.sound(l, c.middle, Sounds.get("sfx.bell_small"), 2, .7f);
        } else {
            Fx.title(p, Component.literal(TOWN[c.a]), Component.literal(c.wave == 1 ? "First watch" : "Second watch. They have heard about the first"), 8, 50, 14);
            Fx.sound(l, c.middle, Sounds.get("sfx.horn"), 2, .8f);
        }
    }

    private static void carry(ServerPlayer p, WkMob m) {
        Clash c = clash;
        if (c == null || !c.left.remove(m)) return;
        Vec3 out = m.position().subtract(c.middle).multiply(1, 0, 1).normalize().scale(6);
        BlockPos to = floor(p.serverLevel(), m.position(), m.position().add(out));
        m.teleportTo(to.getX() + .5, to.getY(), to.getZ() + .5);
        m.sit(400);
        Fx.popup(p.serverLevel(), m.getEyePosition().add(0, 1, 0), "\u266a", 0xCFC6AE, 1.4f);
        Fx.sound(p.level(), m.position(), Sounds.get("sfx.creak"), 1, 1);
        if (c.left.size() % 3 == 0) m.say(c.left.isEmpty() ? "That was the last of us. You may go in." : "Thank you. Mind the step.");
    }

    private static void finish(ServerLevel l, Clash c) {
        for (List<WkMob> side : List.of(c.left, c.right)) for (WkMob m : side) if (m.isAlive() && m.state() != WkMob.State.SIT) m.sit(60);
        clash = null;
        calm = l.getGameTime() + 400;
    }

    static void joined(UUID who, WkMob struck) {
        if (clash != null && (clash.left.contains(struck) || clash.right.contains(struck))) clash.with.add(who);
    }

    private static void clashTick(ServerLevel l) {
        Clash c = clash;
        ServerPlayer p = SeventhExpeditionExtra.standIn(l, c.player, c.with, c.middle, 90);
        c.age++;
        if (p == null) {
            finish(l, c);
            ServerPlayer gone = l.getServer().getPlayerList().getPlayer(c.player);
            if (gone != null && c.war) tell(gone, TOWN[c.a] + " thinks it has won. Ask for the wheel again when you are ready.");
            return;
        }
        c.player = p.getUUID();
        c.left.removeIf(m -> !m.isAlive() || m.state() == WkMob.State.SIT && !m.contentId().endsWith("sitter"));
        c.right.removeIf(m -> !m.isAlive() || m.state() == WkMob.State.SIT);
        if (c.war) {
            if (!c.left.isEmpty()) {
                if (c.a != 1 && c.age % 40 == 0) c.left.forEach(m -> m.setTarget(p));
            } else if (c.a != 1 && c.wave < 2) wave(p, c);
            else {
                clash = null;
                wheel(p, c.a, "taken");
                Fx.title(p, Component.literal("You have the wheel"), Component.literal(c.a == 1 ? "Behind you they are still singing" : "The hats are still on the ground"), 8, 70, 20);
            }
            return;
        }
        if (c.age % 20 == 0) {
            List<ServerPlayer> between = l.players().stream().filter(q -> q.isAlive() && !q.isSpectator() && q.position().distanceTo(c.middle) < 5).toList();
            between.forEach(q -> c.with.add(q.getUUID()));
            boolean calm = c.mine[0] + c.mine[1] == 0 && !between.isEmpty();
            c.stood = calm ? c.stood + 1 : 0;
            for (int i = 0; i < Math.max(c.left.size(), c.right.size()); i++) {
                if (i < c.left.size() && c.left.get(i).getTarget() == null && !c.right.isEmpty()) c.left.get(i).setTarget(c.right.get(i % c.right.size()));
                if (i < c.right.size() && c.right.get(i).getTarget() == null && !c.left.isEmpty()) c.right.get(i).setTarget(c.left.get(i % c.left.size()));
            }
            if (c.stood == 4) {
                finish(l, c);
                Fx.popup(l, c.middle.add(0, 3, 0), "OH. HELLO.", 0x8FC98F, 1.6f);
                for (ServerPlayer q : l.players()) if (!q.isSpectator() && q.position().distanceTo(c.middle) <= 90) {
                    tell(q, "Both sides find that they have left something on the stove. Somebody shakes your hand twice, once for each side.");
                    give(q, "truce_token", 4);
                }
                raise(p.server, c.a);
                raise(p.server, c.b);
                return;
            }
        }
        boolean leftDown = c.left.isEmpty(), rightDown = c.right.isEmpty();
        if (!leftDown && !rightDown && c.age < 1600) return;
        int friend = leftDown ? c.b : c.a, foe = leftDown ? c.a : c.b;
        boolean helped = leftDown != rightDown && c.mine[leftDown ? 0 : 1] > 0;
        finish(l, c);
        if (!helped) return;
        raise(p.server, friend);
        lower(p, foe);
        for (ServerPlayer q : l.players()) if (!q.isSpectator() && q.position().distanceTo(c.middle) <= 90) {
            give(q, "truce_token", 3);
            tell(q, TOWN[friend] + " will hear that you helped. So will " + TOWN[foe] + ".");
        }
    }

    // --- every tick for every player here

    public static void crack(ServerLevel l, BlockPos at) {
        l.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        Fx.popup(l, Vec3.atCenterOf(at), "CRACK", 0xC9B184);
        Fx.sound(l, Vec3.atCenterOf(at), Sounds.get("sfx.crunch"), 1, 1);
        String open = Facts.get(l.getServer(), P + "cracked");
        set(l.getServer(), "cracked", (open.equals(Facts.UNKNOWN) ? "" : open + ",") + at.asLong() + ":" + l.getGameTime());
    }

    /** Open steps are a fact and not a scheduled task, because a restart forgets those and the gap would stay. */
    public static void mend(ServerLevel l) {
        String open = Facts.get(l.getServer(), P + "cracked");
        if (open.equals(Facts.UNKNOWN)) return;
        List<String> left = new ArrayList<>();
        for (String s : open.split(",")) {
            int c = s.indexOf(':');
            BlockPos at = BlockPos.of(Long.parseLong(s.substring(0, c)));
            if (l.getGameTime() - Long.parseLong(s.substring(c + 1)) < 30 || !l.isLoaded(at)) left.add(s);
            else if (l.getBlockState(at).isAir()) l.setBlockAndUpdate(at, block("held_step").defaultBlockState());
        }
        set(l.getServer(), "cracked", left.isEmpty() ? null : String.join(",", left));
    }

    private static void tick(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        boolean first = !l.players().isEmpty() && l.players().getFirst() == p;
        if (first && clash != null) clashTick(l);
        BlockPos under = p.getOnPos();
        if (p.onGround() && l.getBlockState(under).is(block("second_step"))) {
            crack(l, under.immutable());
        }
        if (first) mend(l);
        if (p.tickCount % 5 == 0) {
            ArrayDeque<Vec3> trail = TRAIL.computeIfAbsent(p.getUUID(), u -> new ArrayDeque<>());
            trail.addLast(p.position());
            if (trail.size() > 40) trail.removeFirst();
        }
        if (first && l.getDayTime() / 24000 != day) {
            boolean fresh = day < 0;
            day = l.getDayTime() / 24000;
            if (!fresh) {
                GROUPS.forEach((k, g) -> { if (!k.equals("old_lesson")) { g.learned = -1; Arrays.fill(g.counts, 0); } });
                int d = (int) (day % DAWNS.length);
                for (ServerPlayer o : l.players()) {
                    Fx.flash(o, DAWN[d], 80);
                    o.displayClientMessage(Component.literal("Today's dawn is " + DAWNS[d] + ". What anything here had learned is forgotten."), true);
                }
            }
        }
        if (first && p.tickCount % 10 == 0) SeventhExpeditionExtra.turn(p);
        if (p.tickCount % 20 != 0) return;
        SeventhExpeditionExtra.second(p);
        for (WkMob m : near(l, p.position(), 48)) if (troop(m) > 0 && m.getMainHandItem().isEmpty() && !m.shows("own")) m.show("own", true);
        String held = BuiltInRegistries.ITEM.getKey(p.getMainHandItem().getItem()).getPath();
        String arm = held.matches(".*(bow|staff|catalyst|trident|pouch).*") ? "bow" : held.matches(".*(hammer|mace|_axe|greatsword).*") ? "maul" : "blade";
        for (WkMob m : near(l, p.position(), 48)) {
            if (m.contentId().equals(P + "chalk_hand") && m.getTags().contains("wk_regulator")) {
                WkMob regulator = MobSystem.find(l, P + "regulator");
                if (regulator == null || regulator.getTarget() == null) m.discard();
            }
        }
        List<WkMob> close = near(l, p.position(), 24);
        long after = close.stream().filter(m -> m.getTarget() == p).count();
        for (WkMob m : close) {
            int n = troop(m);
            if (after < 2 && n > 0 && n < 7 && !SeventhExpeditionExtra.marching(m) && m.getTarget() == null && m.state() != WkMob.State.SIT && is(p.server, "standing_" + n, "war") && !p.isCreative()) { m.setTarget(p); after++; }
            if (m.contentId().equals(P + "scarecut") && m.getTarget() == p && !m.shows(arm)) {
                for (String x : List.of("bow", "maul", "blade")) m.show(x, x.equals(arm));
                m.stagger(26);
                word(l, m, "FUMBLE", 0xD9B95A);
            }
            if (m.contentId().equals(P + "ilse") && m.phase() == 0 && m.getTarget() != null && is(p.server, "hammer", "shown") && m.getHealth() > m.getMaxHealth() * .3f) {
                m.setHealth(m.getMaxHealth() * .3f);
                set(p.server, "hammer", "given");
                m.say("That's her mark. All right. Only the bridge, then.");
            }
            if (m.contentId().equals(P + "regulator") && m.phase() != faults) {
                faults = m.phase();
                if (faults == 1) crews(l, m);
            }
        }
        if (first && clash == null && p.position().multiply(1, 0, 1).length() > 150 && l.canSeeSky(p.blockPosition()) && WorldSystem.siteAt(l, p.blockPosition(), 30) == null && is(p.server, "resolution", Facts.UNKNOWN) && (nextClash -= 20) <= 0) {
            nextClash = 7000 + l.random.nextInt(4000);
            quarrel(p);
        }
    }

    /** Six old faults: friends hold their own wheel, everybody else's mistake comes back in chalk. */
    private static void crews(ServerLevel l, WkMob boss) {
        for (int i = 1; i <= 6; i++) {
            int n = i;
            Sched.in(n * 14, () -> {
                if (!boss.isAlive()) return;
                String s = Facts.get(l.getServer(), P + "standing_" + n);
                Vec3 at = mouth(boss, n);
                Fx.sound(l, at, Sounds.get("sfx.bell"), 1.5f, .7f + n * .07f);
                if (s.equals("welcome") || s.equals("sworn")) {
                    Fx.popup(l, at.add(0, 4, 0), TOWN[n].toUpperCase(Locale.ROOT) + " HOLDS", COLOR[n], 1.6f);
                    Fx.line(l, ParticleTypes.CRIT, at.add(0, 2, 0), boss.position().add(0, 5, 0), .6);
                    boss.setHealth(Math.max(1, boss.getHealth() - boss.getMaxHealth() * .025f));
                } else {
                    Fx.popup(l, at.add(0, 4, 0), "FAULT " + n, 0xD9483B, 1.6f);
                    if (boss.getTarget() == null || near(l, boss.position(), 40).stream().filter(o -> o.getTags().contains("wk_regulator")).count() >= 2) return;
                    WkMob m = MobSystem.spawn(l, P + "chalk_hand", BlockPos.containing(at));
                    if (m != null) {
                        m.addTag("wk_regulator");
                        m.setTarget(boss.getTarget());
                    }
                }
            });
        }
    }

    static Vec3 mouth(WkMob boss, int n) {
        BlockPos b = WorldSystem.find(boss.getServer(), P + "mouth_" + n);
        if (b != null && b.closerToCenterThan(boss.position(), 40)) return Vec3.atBottomCenterOf(b);
        double a = Math.toRadians(220 + 35 * (n - 1));
        return boss.position().add(Math.sin(a) * 22, 0, -Math.cos(a) * 22);
    }

    // --- things one can use

    private static void uses() {
        Hooks.use(P + "practice", (p, l, pos, stack) -> { practise(p, l, pos); return true; });
        Hooks.use(P + "tube", (p, l, pos, stack) -> { if (SeventhExpeditionExtra.tube(p, pos)) return true; tell(p, TUBES[l.random.nextInt(TUBES.length)]); Fx.sound(l, p.position(), Sounds.get("sfx.steam"), .6f, 1.4f); return true; });
        Hooks.use(P + "pole", (p, l, pos, stack) -> {
            for (int y = 1; y <= 9; y++) l.setBlockAndUpdate(pos.above(y), y < 9 ? Blocks.BIRCH_FENCE.defaultBlockState() : Blocks.GOLD_BLOCK.defaultBlockState());
            for (int y = 6; y <= 8; y++) for (int x = 1; x <= 4; x++) if (l.getBlockState(pos.offset(x, y, 0)).isAir()) l.setBlockAndUpdate(pos.offset(x, y, 0), block("flag_7").defaultBlockState());
            Fx.popup(l, Vec3.atCenterOf(pos).add(0, 3, 0), "SEVEN", 0xD9483B, 1.8f);
            Fx.sound(l, p.position(), Sounds.get("sfx.whoosh"), 1, 1);
            Hooks.signal(p, P + "planted");
            return true;
        });
        Hooks.use(P + "letterbox", (p, l, pos, stack) -> {
            if (!take(p, "late_letter", 1)) { tell(p, "Empty. It has been dusted this morning."); return true; }
            set(p.server, "agnes_letter", "yes");
            tell(p, "The flap is very loud. Upstairs, somebody stops walking.");
            Fx.sound(l, p.position(), Sounds.get("sfx.clang"), 1, .8f);
            Hooks.signal(p, P + "posted");
            return true;
        });
        Hooks.use(P + "slate", (p, l, pos, stack) -> {
            Keeper k = Keeper.of(p);
            String have = Facts.get(p.server, P + "wheels");
            if (k.flag(P + "bet") && is(p.server, "coupling", "open") && !k.flag(P + "paid")) {
                k.flag(P + "paid", true);
                give(p, "truce_token", 45);
                tell(p, "Nine to one. They pay you in very small coins. Nobody will discuss the goat.");
            } else if (!k.flag(P + "bet") && take(p, "truce_token", 5)) {
                k.flag(P + "bet", true);
                tell(p, "Five on the Seventh, to finish. Somebody rubs out 'nine to one' and writes it again, larger.");
            } else tell(p, k.flag(P + "bet") ? "THE SEVENTH: wheels so far, " + (have.equals(Facts.UNKNOWN) ? "0" : have) + ". Odds nine to one, and a goat." : "THE SEVENTH. Leaves in a box: evens. Settles, grows a hat: two to one. Finishes: nine to one. Smallest bet, five tokens.");
            return true;
        });
        Hooks.use(P + "bells", (p, l, pos, stack) -> {
            int[] tune = {0, 4, 7, 5, 9, 7, 12};
            Sched.repeat(7, 8, i -> {
                Fx.sound(l, Vec3.atCenterOf(pos), Sounds.get("sfx.bell_small"), 1.2f, (float) Math.pow(2, (tune[i] - 6) / 12.0));
                Fx.popup(l, Vec3.atCenterOf(pos).add(i * .4 - 1.2, 1.2, 0), "\u266a", COLOR[i % 7]);
            });
            Sched.in(60, () -> Hooks.signal(p, P + "rang"));
            return true;
        });
        Hooks.use(P + "socket", (p, l, pos, stack) -> {
            if (!is(p.server, "wheels", "6")) { tell(p, "It wants a handwheel. There are seven sockets, and you do not have six wheels yet."); return true; }
            if (is(p.server, "coupling", "open")) return true;
            if (!take(p, "wheel_7", 1)) { tell(p, "Six wheels, seven sockets. Craft the seventh from 4 Proofsteel and 4 Line Rivets."); return true; }
            List<BlockPos> sockets = new ArrayList<>();
            BlockPos.betweenClosedStream(pos.offset(-34, -2, -4), pos.offset(34, 2, 4)).filter(b -> l.getBlockState(b).is(block("wheel_socket"))).forEach(b -> sockets.add(b.immutable()));
            Sched.repeat(sockets.size(), 14, i -> {
                l.setBlockAndUpdate(sockets.get(i), block("spent_socket").defaultBlockState());
                Fx.popup(l, Vec3.atCenterOf(sockets.get(i)).add(0, 1.2, 0), "CLUNK", COLOR[Math.min(6, i + 1) % 7], 1.3f);
                Fx.sound(l, Vec3.atCenterOf(sockets.get(i)), Sounds.get("sfx.gear"), 1.5f, .7f + i * .06f);
                Fx.shake(l, Vec3.atCenterOf(pos), 60, .4f + i * .15f, 10);
            });
            Sched.in(sockets.size() * 14 + 10, () -> Fx.sound(l, Vec3.atCenterOf(pos), Sounds.get("sfx.rumble"), 2, .7f));
            set(p.server, "coupling", "open");
            return true;
        });
        Hooks.use(P + "truce", (p, l, pos, stack) -> {
            p.getCooldowns().addCooldown(stack.getItem(), 1200);
            Fx.sound(l, p.position(), Sounds.get("sfx.whistle"), 2, 1);
            if (clash != null && !clash.war) finish(l, clash);
            for (WkMob m : near(l, p.position(), 24)) if (troop(m) > 0 && m.state() != WkMob.State.SIT) { m.sit(100); word(l, m, "TEA?", 0x8FC98F); }
            return true;
        });
        Hooks.use(P + "line_hook", (p, l, pos, stack) -> {
            boolean line = BlockPos.betweenClosedStream(p.blockPosition().offset(-5, 1, -5), p.blockPosition().offset(5, 28, 5)).anyMatch(b -> l.getBlockState(b).is(block("line_pipe")));
            if (!line) { Fx.popup(l, p.getEyePosition().add(p.getLookAngle()), "NO LINE", 0xB8C4D0); return true; }
            Fx.launch(p, p.getLookAngle().multiply(1.7, 1, 1.7).add(0, .9, 0));
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
            p.getCooldowns().addCooldown(stack.getItem(), 15);
            Fx.sound(l, p.position(), Sounds.get("sfx.zap"), 1, 1.3f);
            return true;
        });
        Hooks.use(P + "pouch", (p, l, pos, stack) -> {
            Keeper k = Keeper.of(p);
            int mode = k.tag().getInt("yard_pouch");
            if (p.isShiftKeyDown()) {
                k.tag().putInt("yard_pouch", mode = (mode + 1) % 3);
                p.displayClientMessage(Component.literal(new String[]{"Throwing stones: FAR", "Fire pot: WIDE", "Decoy whistle: HELPED"}[mode]), true);
                return true;
            }
            p.getCooldowns().addCooldown(stack.getItem(), mode == 0 ? 14 : 40);
            Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
            WkMob aim = near(l, eye.add(look.scale(9)), 10).stream().filter(m -> Hooks.mayHurt(p, m) && p.hasLineOfSight(m) && m.getBoundingBox().getCenter().subtract(eye).normalize().dot(look) > .9)
                    .min(Comparator.comparingDouble(m -> m.distanceToSqr(p))).orElse(null);
            Fx.sound(l, eye, Sounds.get(mode == 2 ? "sfx.whistle" : "sfx.swing_light"), 1, 1);
            if (aim == null) return true;
            Vec3 at = aim.getBoundingBox().getCenter();
            Fx.line(l, mode == 1 ? ParticleTypes.FLAME : ParticleTypes.CRIT, eye, at, .5);
            float damage = (float) Balance.weapon(Balance.tier(2)) * (mode == 1 ? .8f : .55f);
            forced = new int[]{4, 3, 5}[mode];
            try {
                for (WkMob m : mode == 1 ? near(l, at, 3.5) : List.of(aim)) if (Hooks.mayHurt(p, m)) { m.invulnerableTime = 0; m.hurt(p.damageSources().playerAttack(p), damage); }
            } finally {
                forced = -1;
            }
            if (mode == 1) l.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 20, 1.5, .5, 1.5, 0);
            if (mode == 2) aim.stagger(20);
            return true;
        });
    }

    // --- armour and accessories

    private static void effects() {
        Hooks.effect(P + "volunteer", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                String kind = source.getDirectEntity() instanceof Projectile ? "shot" : source.getMsgId();
                boolean again = kind.equals(HURT_BY.put(p.getUUID(), kind)) && p.level().getGameTime() - HURT.getOrDefault(p.getUUID(), -999L) < 80;
                HURT.put(p.getUUID(), p.level().getGameTime());
                return again ? damage * .55f : damage;
            }
        });
        Hooks.effect(P + "spare_hat", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                float left = p.getHealth() + p.getAbsorptionAmount();
                long today = p.level().getDayTime() / 24000 + 1;
                if (Armour.left(p, source, damage) < left || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || Keeper.of(p).tag().getLong("spare_hat") == today) return damage;
                Keeper.of(p).tag().putLong("spare_hat", today);
                Blows.saved(p);
                Fx.popup(p.serverLevel(), p.getEyePosition().add(0, 1, 0), "HAT!", 0xE9E4D4, 1.8f);
                Fx.sound(p.level(), p.position(), Sounds.get("sfx.pop"), 1, 1);
                return Math.max(0, left - 1);
            }
        });
        // It counts in struck(), where the kind of the blow is known.
        Hooks.effect(P + "rudges_button", new Hooks.Effect() {});
        Hooks.effect(P + "blounts_errata", new Hooks.Effect() {
            @Override
            public float hurt(ServerPlayer p, DamageSource source, float damage) {
                long now = p.level().getGameTime(), last = Keeper.of(p).tag().getLong("errata");
                Keeper.of(p).tag().putLong("errata", now);
                return now - last > 300 || now < last ? damage * .5f : damage;
            }
        });
    }

    // --- attacks no other world has

    static void blast(ServerLevel l, WkMob m, Vec3 at, double r, double power, String say, int color) {
        Fx.popup(l, at.add(0, 1.4, 0), say, color, 1.3f);
        Fx.ring(l, ParticleTypes.POOF, at.add(0, .2, 0), r * .7, 18);
        Fx.sound(l, at, Sounds.get("sfx.slam"), 1.2f, 1);
        Fx.shake(l, at, 18, .8f, 8);
        for (ServerPlayer p : l.players()) if (p.position().distanceTo(at) < r + .4 && Math.abs(p.getY() - at.y) < 2.5 && m.strike(p, power)) Fx.push(p, p.position().subtract(at).multiply(1, 0, 1).normalize().scale(.6).add(0, .35, 0));
    }

    private static void attacks() {
        // The bucket taps twice. Whoever hits it then gets it back.
        Hooks.attack(P + "mirror", (m, t, atk, tick) -> {
            ServerLevel l = (ServerLevel) m.level();
            boolean hit = l.getGameTime() - STRUCK.getOrDefault(m.getUUID(), -99L) <= Content.integer(atk, "windup", 28) - 6;
            Fx.popup(l, m.getEyePosition().add(0, 1, 0), hit ? "RETURNED" : "HM.", hit ? 0xD9483B : 0x8FC98F, 1.4f);
            if (hit) {
                Fx.line(l, ParticleTypes.CRIT, m.getEyePosition(), t.getEyePosition(), .4);
                if (m.strike(t, Content.num(atk, "power", 1))) Fx.push(t, t.position().subtract(m.position()).multiply(1, 0, 1).normalize().scale(1.1).add(0, .4, 0));
            } else m.stagger(40);
            return true;
        });
        // A chalk cross where your legs are taking you.
        Hooks.attack(P + "where_you_go", (m, t, atk, tick) -> {
            ServerLevel l = (ServerLevel) m.level();
            if (tick == 0) {
                Vec3 was = t.position();
                ArrayDeque<Vec3> trail = TRAIL.get(t.getUUID());
                if (trail != null && trail.size() > 3) was = List.copyOf(trail).get(trail.size() - 3);
                Vec3 go = t.position().subtract(was).multiply(1.6, 0, 1.6);
                Vec3 at = t.position().add(go.length() > 7 ? go.normalize().scale(7) : go);
                PLAN.put(m.getUUID(), new Object[]{at});
                Danger.ring(l, at, 3.2, 18, 0xF3F0E6);
                Fx.popup(l, at.add(0, .6, 0), "X", 0xF3F0E6, 1.6f);
            }
            if (tick < 18) return false;
            Vec3 at = (Vec3) PLAN.remove(m.getUUID())[0];
            if (!m.kind().equals("npc")) m.teleportTo(at.x, m.getY(), at.z);
            blast(l, m, at, 3.2, Content.num(atk, "power", 1), "THERE", 0xF3F0E6);
            return true;
        });
        // Everything you did ten seconds ago, with corrections.
        Hooks.attack(P + "correction", (m, t, atk, tick) -> {
            ServerLevel l = (ServerLevel) m.level();
            if (tick == 0) {
                List<Vec3> trail = new ArrayList<>(TRAIL.getOrDefault(t.getUUID(), new ArrayDeque<>())), spots = new ArrayList<>();
                for (int i = Math.max(0, trail.size() - 24); i < trail.size(); i += 4) spots.add(trail.get(i));
                spots.add(t.position());
                PLAN.put(m.getUUID(), new Object[]{spots});
                Danger.spots(l, spots, 2.2, 20, 0x8FB1C9);
            }
            @SuppressWarnings("unchecked") List<Vec3> spots = (List<Vec3>) PLAN.get(m.getUUID())[0];
            if (tick >= 20 && (tick - 20) % 4 == 0 && (tick - 20) / 4 < spots.size()) blast(l, m, spots.get((tick - 20) / 4), 2.2, Content.num(atk, "power", 1), "" + ((tick - 20) / 4 + 1), 0x8FB1C9);
            return tick >= 20 + spots.size() * 4;
        });
        // She names what you always do. Do something else.
        Hooks.attack(P + "called_shot", (m, t, atk, tick) -> {
            ServerLevel l = (ServerLevel) m.level();
            if (tick == 0) {
                int[] used = USED.getOrDefault(t.getUUID(), new int[6]);
                int most = 0;
                for (int i = 1; i < 6; i++) if (used[i] > used[most]) most = i;
                PLAN.put(m.getUUID(), new Object[]{most, l.getGameTime()});
                m.say(new String[]{"Quick one next. It's always the quick one.", "Here comes the big swing.", "Going round behind me. Everybody does.", "You'll try for all of us at once.", "You'll throw something.", "Send the pet, then."}[most]);
                Fx.popup(l, m.getEyePosition().add(0, 1.4, 0), "NOT " + HABIT[most], 0xE8762C, 1.6f);
            }
            Object[] plan = PLAN.get(m.getUUID());
            if (LAST.getOrDefault(t.getUUID(), -1).equals(plan[0]) && LAST_AT.getOrDefault(t.getUUID(), 0L) > (long) plan[1]) {
                Fx.popup(l, t.getEyePosition().add(0, .8, 0), "NETTED", 0xE8762C, 1.5f);
                m.strike(t, Content.num(atk, "power", 1));
                t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 3));
                return true;
            }
            if (tick < 60) return false;
            m.say("Hm. That's new.");
            m.stagger(60);
            return true;
        });
        // Seven strands. Stand by her and she cannot cut.
        Hooks.attack(P + "strand", (m, t, atk, tick) -> {
            ServerLevel l = (ServerLevel) m.level();
            if (tick == 0 && t.distanceTo(m) < 4.5) {
                Fx.popup(l, m.getEyePosition().add(0, 1, 0), "HELD", 0x8FC98F, 1.6f);
                float left = m.getHealth() - m.getMaxHealth() * .07f;
                if (left <= m.getMaxHealth() * .02f) m.finish(t instanceof ServerPlayer p ? p : null);
                else m.setHealth(left);
                Fx.sound(l, m.position(), Sounds.get("sfx.creak"), 1.2f, .8f);
                return true;
            }
            if (tick == 0) {
                Fx.popup(l, m.getEyePosition().add(0, 1, 0), "SNIP", 0xD9483B, 1.6f);
                Fx.sound(l, m.position(), Sounds.get("sfx.string"), 1.5f, .6f);
                PLAN.put(m.getUUID(), new Object[]{t.position()});
                Danger.ring(l, t.position(), 3, 16, 0xCBB27A);
            }
            if (tick < 16) return false;
            blast(l, m, (Vec3) PLAN.remove(m.getUUID())[0], 3, .7, "TWANG", 0xCBB27A);
            return true;
        });
        // A high whine means high balls, so duck. A deep hum means low balls, so jump.
        Hooks.attack(P + "swing", (m, t, atk, tick) -> {
            ServerLevel l = (ServerLevel) m.level();
            boolean high = Content.str(atk, "tell", "").equals("WHINE");
            if (tick == 0) {
                Danger.wave(l, m.position(), 24, 1, high ? 0xE8762C : 0x5C6064);
                Fx.popup(l, m.position().add(0, high ? 6 : 2, 0), high ? "DUCK!" : "JUMP!", high ? 0xE8762C : 0xB8C4D0, 2f);
                Fx.sound(l, m.position(), Sounds.get(high ? "sfx.warn_high" : "sfx.warn_low"), 2, 1);
            }
            for (ServerPlayer p : l.players()) {
                double d = p.position().subtract(m.position()).multiply(1, 0, 1).length();
                if (Math.abs(d - tick) < .8 && (high ? !p.isCrouching() : p.onGround()) && m.strike(p, Content.num(atk, "power", 1))) Fx.push(p, p.position().subtract(m.position()).multiply(1, 0, 1).normalize().scale(.9).add(0, .4, 0));
            }
            return tick >= 24;
        });
        // One to six strokes, then that pipe answers. Count.
        Hooks.attack(P + "bells", (m, t, atk, tick) -> {
            ServerLevel l = (ServerLevel) m.level();
            if (tick == 0) PLAN.put(m.getUUID(), new Object[]{1 + l.random.nextInt(6)});
            int n = (int) PLAN.get(m.getUUID())[0];
            Vec3 from = mouth(m, n), dir = m.position().subtract(from).multiply(1, 0, 1).normalize();
            if (tick % 10 == 0 && tick / 10 < n) {
                Fx.popup(l, m.position().add(0, 9, 0), "BONG", 0xD0A045, 1 + tick * .02f);
                Fx.sound(l, m.position(), Sounds.get("sfx.bell"), 2, .8f);
            }
            int start = n * 10;
            if (tick == start) Danger.line(l, from, Math.toDegrees(Math.atan2(-dir.x, dir.z)), 44, 5, 24, 0xD9483B);
            if (tick < start + 24) return false;
            if (SeventhExpeditionExtra.held(l, n)) {
                Fx.popup(l, from.add(0, 4, 0), "HELD SHUT", 0x8FC98F, 2);
                m.stagger(50);
                return true;
            }
            Fx.sound(l, from, Sounds.get("sfx.steam"), 2, .6f);
            Fx.shake(l, from, 40, 1.4f, 14);
            Fx.popup(l, from.add(0, 4, 0), "LINE " + n, 0xD9483B, 2);
            for (int i = 0; i < 44; i += 2) l.sendParticles(ParticleTypes.CLOUD, from.x + dir.x * i, from.y + 1, from.z + dir.z * i, 6, 1.2, .6, 1.2, .05);
            for (ServerPlayer p : l.players()) {
                Vec3 to = p.position().subtract(from);
                double along = to.dot(dir), off = to.subtract(dir.scale(along)).multiply(1, 0, 1).length();
                if (along > 0 && along < 44 && off < 2.8 && m.strike(p, Content.num(atk, "power", 1))) Fx.push(p, dir.scale(1.2).add(0, .4, 0));
            }
            return true;
        });
    }
}
