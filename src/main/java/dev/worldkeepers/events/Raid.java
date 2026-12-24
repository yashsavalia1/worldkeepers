package dev.worldkeepers.events;

import com.google.gson.JsonObject;
import dev.worldkeepers.combat.Quirks;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.*;
import dev.worldkeepers.story.StorySystem;
import dev.worldkeepers.ui.Feats;
import dev.worldkeepers.world.WorldSystem;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Function;

/** Nine sacks in front of three doors, and somebody who would like them. */
final class Raid extends Happening {
    /** Who comes out of which world. leader: a miniboss of that world. */
    private record Party(String ns, String name, String leader, String... crew) {}

    private static final List<Party> PARTIES = List.of(
            new Party("firstmark", "Big Hal's lot", "firstmark:bandit_chief", "firstmark:bandit", "firstmark:bandit", "firstmark:footpad", "firstmark:bandit_archer"),
            new Party("buried_sun", "The cold shift", "buried_sun:old_grist", "buried_sun:cinderling", "buried_sun:cinderling", "buried_sun:stoker"),
            new Party("last_migration", "The dogs of the road", "last_migration:drover", "last_migration:heeler", "last_migration:strap_cutter", "last_migration:kite_thief"),
            new Party("sleeping_kingdom", "The furniture", "sleeping_kingdom:head_of_table", "sleeping_kingdom:dust_bunny", "sleeping_kingdom:folding_bed", "sleeping_kingdom:host"),
            new Party("bone_orchard", "The boars", "bone_orchard:old_sow", "bone_orchard:pickbone", "bone_orchard:root_boar", "bone_orchard:root_boar"),
            new Party("borrowed_moon", "The Bailiff's people", "borrowed_moon:bailiff", "borrowed_moon:staple_beetle", "borrowed_moon:slosh", "borrowed_moon:squatter"),
            new Party("seventh_expedition", "The requisition", "seventh_expedition:standing_order", "seventh_expedition:deserter", "seventh_expedition:tryhound", "seventh_expedition:deserter"),
            new Party("false_heaven", "The auditors", "false_heaven:strake", "false_heaven:banquet_hound", "false_heaven:gold_mender", "false_heaven:gilder"));

    record Town(ServerLevel level, Vec3 middle, List<Vec3> gates, List<Vec3> stores, double size) {}

    private static final int SACKS = 9;
    private static final List<String> FIGHT = List.of("marta", "joan", "wilf", "guard_una", "guard_tim"), HIDE = List.of("nettie", "hettie", "pim", "gus", "dilly", "miss_aldous", "child_ned", "child_mabs", "child_oswin", "peg");
    private static final Map<String, String> CRY = Map.of("marta", "NOT MY COAL!", "joan", "FORM AN ORDERLY QUEUE!", "wilf", "NO POST FOR YOU!", "guard_una", "OI!", "guard_tim", "OI AS WELL!");
    private static final String CRATE = "events:crate";

    /** The tests have no Firstmark, so they lay out their own. */
    static Function<MinecraftServer, Town> where = Raid::firstmark;

    private Run run;
    private final Map<UUID, WkMob> hidden = new HashMap<>();

    Raid() {
        super("raid");
    }

    private static final class Sack {
        Vec3 home, at;
        Entity body;
        WkMob thief;
        boolean gone;
        float health;
    }

    private static final class Run {
        Town town;
        final Sack[] sacks = new Sack[SACKS];
        final List<WkMob> crew = new ArrayList<>(), watch = new ArrayList<>();
        final List<WkMob> neighbours = new ArrayList<>();
        final Map<UUID, Set<Long>> seen = new HashMap<>();
        final Map<UUID, Vec3> was = new HashMap<>();
        final Map<UUID, Integer> wants = new HashMap<>();
        ServerBossEvent bar;
        int age, pause = 160, alone, waves;
        boolean rung;
    }

    static void hooks() {
        UseBlockCallback.EVENT.register((p, level, hand, hit) -> {
            if (p instanceof ServerPlayer sp && level.getBlockState(hit.getBlockPos()).getBlock() instanceof BellBlock) EventsSystem.RAID.ring(sp, hit.getBlockPos());
            return InteractionResult.PASS;
        });
    }

    static Town firstmark(MinecraftServer s) {
        ServerLevel level = s.overworld();
        BlockPos mid = WorldSystem.find(s, "firstmark:first_stone");
        List<Vec3> gates = new ArrayList<>(), stores = new ArrayList<>();
        for (String g : List.of("outside_marker", "outside_west", "outside_reed")) {
            BlockPos p = WorldSystem.find(s, "firstmark:" + g);
            if (p != null) gates.add(Vec3.atBottomCenterOf(EventsSystem.ground(level, p.getX(), p.getZ())));
        }
        for (String g : List.of("kitchen", "smithy", "market")) {
            BlockPos p = WorldSystem.find(s, "firstmark:" + g);
            if (p != null) stores.add(Vec3.atBottomCenterOf(EventsSystem.outside(level, p, 2)));
        }
        return mid == null || gates.isEmpty() || stores.isEmpty() ? null : new Town(level, Vec3.atBottomCenterOf(mid), gates, stores, 130);
    }

    private static List<ServerPlayer> here(MinecraftServer s, Town town) {
        return town == null ? List.of() : town.level.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.position().distanceTo(town.middle) < town.size);
    }

    private static Party party(CompoundTag t) {
        return PARTIES.stream().filter(p -> p.ns.equals(t.getString("party"))).findFirst().orElse(PARTIES.getFirst());
    }

    // ------------------------------------------------------------ before

    @Override
    int pause() {
        return EventsSystem.HOUR * 3;
    }

    @Override
    String fact(CompoundTag t) {
        return t.getString("phase").equals("on") ? "raid" : "raid_soon";
    }

    @Override
    boolean start(MinecraftServer s, CompoundTag t) {
        if (where == null || WorldSystem.find(s, "firstmark:first_stone") == null && where.apply(s) == null) return false;
        List<Party> may = new ArrayList<>(PARTIES.stream().filter(p -> p.ns.equals("firstmark") || !Facts.get(s, p.ns + ":resolution").equals(Facts.UNKNOWN)).toList());
        if (may.size() > 1) may.removeIf(p -> p.ns.equals(EventsSystem.data(s).getString("last_party")));
        Party party = may.get(s.overworld().random.nextInt(may.size()));
        t.putString("party", party.ns);
        t.putString("phase", "soon");
        t.putLong("until", EventsSystem.clock(s) + 10 * EventsSystem.MINUTE);
        EventsSystem.data(s).putString("last_party", party.ns);
        Facts.set(s, "events:party", party.ns);
        Facts.set(s, "events:answer", "none");
        EventsSystem.cry(s, "RAID ON FIRSTMARK! " + party.name.toUpperCase(Locale.ROOT) + " WANT OUR FOOD. RIGHT CLICK THIS SLIP TO SAY YES, NO OR TOMORROW. NOTHING HAPPENS IF YOU SAY NO.", true);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (!EventsSystem.fresh(p) && p.getInventory().countItem(Stage.item("slip").getItem()) == 0) StorySystem.give(p, Stage.item("slip"));
        return true;
    }

    void hear(ServerPlayer p, String what) {
        MinecraftServer s = p.server;
        CompoundTag t = EventsSystem.tag(s, this);
        if (what.equals("bait")) {
            if (EventsSystem.busyBut(s, p) || !EventsSystem.begin(s, this)) EventsSystem.whisper(p, "NOT NOW. ONE THING AT A TIME, AND THERE IS ONE.");
            return;
        }
        if (EventsSystem.now(s) != this || t.getString("phase").equals("on")) return;
        switch (what) {
            case "raid_yes" -> {
                t.putLong("until", EventsSystem.clock(s) + 5 * EventsSystem.MINUTE);
                Facts.set(s, "events:answer", "yes");
                EventsSystem.cry(s, "WE HOLD THE STORES! THEY COME IN FIVE MINUTES. READY SOONER? RIGHT CLICK THE SLIP AGAIN.", true);
            }
            case "raid_later" -> {
                EventsSystem.cry(s, "THEY HAVE BEEN ASKED TO COME ANOTHER DAY. THEY SAID THAT IS FAIR.", false);
                EventsSystem.done(s);
                EventsSystem.data(s).putLong("next_raid", EventsSystem.clock(s) + EventsSystem.HOUR / 2);
            }
            case "raid_no" -> {
                EventsSystem.cry(s, "NO RAID. JOAN STOOD ON THE WALL AND LOOKED AT THEM UNTIL THEY WENT HOME.", false);
                EventsSystem.done(s);
            }
            case "raid_ready" -> t.putLong("until", Math.min(t.getLong("until"), EventsSystem.clock(s) + 40));
            default -> {}
        }
    }

    @Override
    void tick(MinecraftServer s, CompoundTag t) {
        if (t.getString("phase").equals("on")) {
            fight(s, t);
            return;
        }
        if (EventsSystem.clock(s) < t.getLong("until")) return;
        boolean yes = Facts.get(s, "events:answer").equals("yes");
        if (yes && EventsSystem.busy(s)) t.putLong("until", EventsSystem.clock(s) + 200);
        else if (yes && !here(s, where.apply(s)).isEmpty()) {
            t.putString("phase", "on");
            EventsSystem.tell(s);
        } else {
            EventsSystem.cry(s, yes ? "THEY CAME, FOUND NOBODY WORTH ROBBING, AND WENT HOME AGAIN." : "NOBODY ANSWERED, SO JOAN DID. FROM THE WALL. THEY HAVE GONE HOME.", false);
            EventsSystem.done(s);
        }
    }

    @Override
    JsonObject page(ServerPlayer p, CompoundTag t) {
        BlockPos board = WorldSystem.find(p.server, "firstmark:board"), mid = WorldSystem.find(p.server, "firstmark:first_stone");
        Party party = party(t);
        long minutes = Math.max(1, (t.getLong("until") - EventsSystem.clock(p.server) + EventsSystem.MINUTE - 1) / EventsSystem.MINUTE);
        String soon = minutes == 1 ? "less than a minute" : minutes + " minutes";
        JsonObject step = t.getString("phase").equals("on") ? EventsSystem.step("hold", "Stop the thieves in Firstmark. A thief with a sack glows and runs for a gate", "Hit the thief until the sack falls. Then walk over the sack, and it goes back.", 0, 1, mid, "firstmark")
                : Facts.get(p.server, "events:answer").equals("yes") ? EventsSystem.step("ready", "Be in Firstmark. They come in " + soon, "They want the nine sacks at the kitchen, the smithy and the market. To start now, right click the slip or talk to Effie Loud at the notice board.", 0, 1, mid, "firstmark")
                : EventsSystem.step("answer", "Say yes, no or tomorrow: right click the slip, or the notice board in Firstmark", "If you do not answer, they go home in " + soon + ". Saying no costs nothing.", 0, 1, board, "firstmark");
        return EventsSystem.page("raid", "Nine Sacks", "firstmark", party.name + " want to steal nine sacks of food. For holding them you get marks, Firstmark Steel and a found weapon or piece of armour. The more sacks you keep, the better.", "Effie Loud", step);
    }

    // ------------------------------------------------------------ the fight

    private void open(MinecraftServer s, CompoundTag t, Town town) {
        run = new Run();
        run.town = town;
        run.waves = Math.min(5, 3 + (EventsSystem.act(s) + 1) / 2);
        for (int i = 0; i < SACKS; i++) {
            Sack k = run.sacks[i] = new Sack();
            Vec3 store = town.stores.get(i / 3 % town.stores.size());
            double a = i * Math.PI * 2 / 3;
            k.home = k.at = store.add(Math.cos(a) * .9, 0, Math.sin(a) * .9);
            k.gone = (t.getInt("lost") >> i & 1) == 1;
            if (!k.gone) k.body = body(town.level, k.home);
        }
        run.bar = new TuneBar(Component.literal("Sacks"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10, "music.boss_firstmark");
        for (String id : FIGHT) if (MobSystem.find(town.level, "firstmark:" + id) instanceof WkMob m) run.neighbours.add(m);
        for (String id : HIDE) if (MobSystem.find(town.level, "firstmark:" + id) instanceof WkMob m) {
            m.say("Under the crate, quick!");
            Sched.in(30 + town.level.random.nextInt(30), () -> {
                if (run == null || !m.isAlive()) return;
                town.level.sendParticles(ParticleTypes.CLOUD, m.getX(), m.getY() + .8, m.getZ(), 14, .4, .5, .4, .02);
                m.look(CRATE);
                hidden.put(m.getUUID(), m);
            });
        }
        String hired = Facts.get(s, "firstmark:militia");
        for (int i = 2 + (hired.equals(Facts.UNKNOWN) ? 0 : Integer.parseInt(hired) / 2); i > 0; i--) {
            WkMob m = MobSystem.spawn(town.level, "firstmark:watchman", BlockPos.containing(town.stores.get(i % town.stores.size()).add(2, 0, i - 1)));
            if (m == null) continue;
            Stage.keep(m);
            m.setPersistenceRequired();
            run.watch.add(m);
        }
        for (ServerPlayer p : here(s, town)) {
            Fx.title(p, Component.literal("Nine Sacks"), Component.literal(party(t).name + " are at the gate"), 10, 60, 20);
            p.playNotifySound(Sounds.get("sfx.horn"), SoundSource.PLAYERS, 1.2f, .8f);
        }
    }

    private static Entity body(ServerLevel level, Vec3 at) {
        Entity e = Stage.item(level, at.add(0, .55, 0), Stage.item("sack"), 1.1f, true);
        if (e != null) e.setGlowingTag(true);
        return e;
    }

    private void fight(MinecraftServer s, CompoundTag t) {
        if (run == null) {
            Town town = where.apply(s);
            if (town == null || !town.level.isLoaded(BlockPos.containing(town.middle))) {
                // Nobody is near enough to rob.
                if (EventsSystem.clock(s) % 1200 == 0) EventsSystem.done(s);
                return;
            }
            open(s, t, town);
        }
        ServerLevel level = run.town.level;
        List<ServerPlayer> here = here(s, run.town);
        run.alone = here.isEmpty() ? run.alone + 1 : 0;
        if (run.alone > EventsSystem.MINUTE) {
            EventsSystem.cry(s, "NOBODY WAS LEFT TO ROB, SO THEY WENT HOME. THE SACKS ARE FINE.", false);
            EventsSystem.done(s);
            return;
        }
        int left = 0;
        for (Sack k : run.sacks) if (!k.gone) left++;
        Set.copyOf(run.bar.getPlayers()).stream().filter(p -> !here.contains(p)).forEach(run.bar::removePlayer);
        here.forEach(run.bar::addPlayer);
        run.bar.setName(Component.literal(left == 1 ? "One sack left" : left + " sacks left"));
        run.bar.setProgress(left / (float) SACKS);
        if (left == 0) {
            finish(s, t, 0);
            return;
        }
        if (run.pause > 0) {
            if (--run.pause == 0) {
                if (t.getInt("wave") >= run.waves) finish(s, t, left);
                else send(s, t, here);
            }
            return;
        }
        run.age++;
        sacks(level, t, here);
        if (run.age % 5 == 0) drive(level, t);
        if (run.age % 20 == 0) obstacles(level, here);
        if (run.age % 20 == 10) neighbours(level);
        run.crew.removeIf(m -> !m.isAlive() || m.isRemoved());
        // Some leaders kneel instead of dying. That is beaten too, and after a moment they go.
        if (run.age % 40 == 0) for (WkMob m : List.copyOf(run.crew)) if (m.state() == WkMob.State.KNEEL) leave(m, "FINE! KEEP YOUR TURNIPS!");
        // A wave that hides somewhere for two minutes has lost interest.
        if (run.age > 2400) for (WkMob m : List.copyOf(run.crew)) leave(m, "WE WERE JUST LOOKING");
        if (run.crew.isEmpty()) {
            run.pause = t.getInt("wave") >= run.waves ? 50 : 160;
            run.rung = false;
            for (Sack k : run.sacks) if (!k.gone && !k.at.equals(k.home)) bring(level, k, null);
        }
    }

    private void send(MinecraftServer s, CompoundTag t, List<ServerPlayer> here) {
        int wave = t.getInt("wave") + 1, act = EventsSystem.act(s), hard = Difficulty.of(s).ordinal();
        t.putInt("wave", wave);
        run.age = 0;
        run.was.clear();
        run.wants.clear();
        Party party = party(t);
        ServerLevel level = run.town.level;
        boolean last = wave == run.waves;
        int n = Math.min(6, 1 + act / 3 + wave / 2 + Math.max(0, hard - 1) + Math.max(1, here.size()) - 1);
        for (int i = 0; i < n + (last ? 1 : 0); i++) {
            boolean leader = i == n;
            Vec3 gate = run.town.gates.get(leader ? 0 : i % Math.min(wave, run.town.gates.size()));
            Vec3 in = run.town.middle.subtract(gate).multiply(1, 0, 1).normalize();
            double along = level.random.nextDouble() * 5, across = level.random.nextDouble() * 5 - 2.5;
            // A leader sleeps until somebody is near, so it starts between the stores.
            Vec3 at = leader ? run.town.middle.subtract(in.scale(12)) : gate.add(in.x * along - in.z * across, 0, in.z * along + in.x * across);
            String id = leader ? party.leader : party.crew[(i + wave) % party.crew.length];
            WkMob m = MobSystem.spawn(level, id, floor(level, at));
            if (m == null) continue;
            Stage.keep(m);
            m.setPersistenceRequired();
            m.guest = true;
            int home = m.def().act;
            double weight = Balance.enemyHealth(act, 1) / Balance.enemyHealth(home, 1);
            m.tough = weight * (leader ? .7 : .8);
            m.fierce = Balance.threat(act) / Balance.threat(home);
            m.setHealth(m.getMaxHealth());
            run.crew.add(m);
            // Two of three come for the sacks, the others for whoever minds.
            if (!leader && i % 3 != 2) run.wants.put(m.getUUID(), level.random.nextInt(SACKS));
            if (leader) Sched.in(30, () -> here.stream().filter(p -> p.isAlive() && p.level() == level).min(Comparator.comparingDouble(p -> p.distanceToSqr(m))).ifPresent(m::begin));
        }
        String text = last ? "And the one who had the idea" : wave == 1 ? "By the Marker Gate" : wave == 2 ? "By two gates" : "By every gate";
        for (ServerPlayer p : here) {
            Fx.title(p, Component.literal(last ? "The last of them" : wave == 1 ? "Here they come" : "More of them"), Component.literal(text), 5, 45, 15);
            p.playNotifySound(Sounds.get("sfx.bell"), SoundSource.PLAYERS, 1.3f, .9f);
        }
    }

    /** The floor near this place, not the roof above it. */
    private static BlockPos floor(ServerLevel level, Vec3 at) {
        BlockPos g = EventsSystem.ground(level, at.x, at.z);
        return g.getY() - at.y > 4 ? BlockPos.containing(at) : g;
    }

    private void sacks(ServerLevel level, CompoundTag t, List<ServerPlayer> here) {
        for (int i = 0; i < SACKS; i++) {
            Sack k = run.sacks[i];
            if (k.gone) continue;
            if ((k.body == null || k.body.isRemoved()) && level.isPositionEntityTicking(BlockPos.containing(k.at))) k.body = body(level, k.at);
            if (k.thief != null) {
                WkMob m = k.thief;
                if (!m.isAlive() || m.isRemoved() || m.getHealth() < k.health * .6f) {
                    k.thief = null;
                    k.at = Vec3.atBottomCenterOf(floor(level, m.position()));
                    Stage.move(k.body, k.at.add(0, .55, 0));
                    Fx.popup(level, k.at.add(0, 1.6, 0), "OOF! DROPPED IT!", 0xE8B84A, 1.1f);
                    Fx.sound(level, k.at, Sounds.get("sfx.thud"), 1, .9f);
                    continue;
                }
                k.at = m.position();
                Stage.move(k.body, k.at.add(0, m.getBbHeight() + .55, 0));
                if (run.age % 8 == 0) level.sendParticles(ParticleTypes.CLOUD, m.getX(), m.getY() + .2, m.getZ(), 2, .2, .1, .2, .01);
                continue;
            }
            if (k.at.equals(k.home)) continue;
            for (ServerPlayer p : here) if (p.position().distanceToSqr(k.at) < 4) {
                bring(level, k, p);
                break;
            }
        }
    }

    private static void bring(ServerLevel level, Sack k, ServerPlayer by) {
        Fx.line(level, ParticleTypes.WAX_ON, k.at.add(0, .6, 0), k.home.add(0, 1.4, 0), .8);
        k.at = k.home;
        Stage.move(k.body, k.home.add(0, .55, 0));
        if (by == null) return;
        Fx.popup(level, by.getEyePosition().add(0, .5, 0), "BACK YOU GO!", 0x7CC86A, 1.1f);
        Fx.sound(level, by.position(), Sounds.get("sfx.pickup"), 1, 1.2f);
        Hooks.signal(by, "events:sack_saved");
    }

    private void drive(ServerLevel level, CompoundTag t) {
        for (WkMob m : List.copyOf(run.crew)) {
            Integer want = run.wants.get(m.getUUID());
            Sack mine = null;
            for (Sack k : run.sacks) if (k.thief == m) mine = k;
            if (mine != null) {
                m.setTarget(null);
                Vec3 gate = near(run.town.gates, m.position());
                if (m.position().multiply(1, 0, 1).distanceTo(gate.multiply(1, 0, 1)) < 5) {
                    mine.gone = true;
                    mine.thief = null;
                    for (int i = 0; i < SACKS; i++) if (run.sacks[i] == mine) t.putInt("lost", t.getInt("lost") | 1 << i);
                    Stage.drop(mine.body);
                    leave(m, "THANKS FOR SUPPER!");
                } else walk(level, m, gate, .95);
                continue;
            }
            if (want == null) {
                if (m.getTarget() == null && !m.kind().endsWith("boss")) walk(level, m, near(run.town.stores, m.position()), 1);
                continue;
            }
            Sack k = run.sacks[want];
            if (k.gone || k.thief != null) {
                List<Integer> free = new ArrayList<>();
                for (int i = 0; i < SACKS; i++) if (!run.sacks[i].gone && run.sacks[i].thief == null) free.add(i);
                if (free.isEmpty()) run.wants.remove(m.getUUID());
                else run.wants.put(m.getUUID(), free.get(level.random.nextInt(free.size())));
                continue;
            }
            if (m.getTarget() != null && m.distanceToSqr(m.getTarget()) > 9) m.setTarget(null);
            if (m.position().distanceTo(k.at) < 1.6 + m.getBbWidth() / 2 && m.state() != WkMob.State.STUN) {
                k.thief = m;
                k.health = m.getHealth();
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400));
                Fx.popup(level, m.getEyePosition().add(0, .8, 0), "YOINK!", 0xE8B84A, 1.3f);
                Fx.sound(level, m.position(), Sounds.get("sfx.grab"), 1.2f, 1.1f);
            } else walk(level, m, k.at, 1.15);
        }
        // Far from every player nothing moves by itself, so it is moved along at a walk.
        if (run.age % 20 == 0) for (WkMob m : run.crew) if (!level.isPositionEntityTicking(m.blockPosition())) step(level, m, goal(level, m), 4);
        if (run.age % 160 != 0) return;
        // Whoever has not moved for eight seconds, with nobody to fight, is set down a few steps further on.
        for (WkMob m : run.crew) {
            Vec3 was = run.was.put(m.getUUID(), m.position());
            Integer want = run.wants.get(m.getUUID());
            if (was == null || want == null || was.distanceTo(m.position()) > 2 || level.getNearestPlayer(m, 6) != null) continue;
            level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 1, m.getZ(), 10, .4, .6, .4, .02);
            step(level, m, goal(level, m), 6);
        }
    }

    /** With a sack to the gate, without one to a sack, and whoever wants none to somebody who minds. */
    private Vec3 goal(ServerLevel level, WkMob m) {
        for (Sack k : run.sacks) if (k.thief == m) return near(run.town.gates, m.position());
        Integer want = run.wants.get(m.getUUID());
        if (want != null) return run.sacks[want].at;
        var p = level.getNearestPlayer(m, run.town.size);
        return p == null ? near(run.town.stores, m.position()) : p.position();
    }

    private static void step(ServerLevel level, WkMob m, Vec3 goal, double far) {
        Vec3 to = goal.subtract(m.position()).multiply(1, 0, 1);
        BlockPos g = floor(level, m.position().add(to.normalize().scale(Math.min(far, to.length()))));
        m.teleportTo(g.getX() + .5, g.getY(), g.getZ() + .5);
    }

    private static Vec3 near(List<Vec3> all, Vec3 to) {
        return all.stream().min(Comparator.comparingDouble(v -> v.distanceToSqr(to))).orElse(to);
    }

    /** In stretches that pathfinding can manage. */
    private static void walk(ServerLevel level, WkMob m, Vec3 to, double speed) {
        Vec3 way = to.subtract(m.position()).multiply(1, 0, 1);
        if (way.length() > 14) to = Vec3.atBottomCenterOf(floor(level, m.position().add(way.normalize().scale(14))));
        m.getNavigation().moveTo(to.x, to.y, to.z, speed);
    }

    private void leave(WkMob m, String word) {
        ServerLevel level = run.town.level;
        Fx.popup(level, m.getEyePosition().add(0, .6, 0), word, 0xF2E6C8, 1.2f);
        Fx.sound(level, m.position(), Sounds.get("sfx.poof"), 1, 1);
        level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 1, m.getZ(), 16, .4, .7, .4, .03);
        for (Sack k : run.sacks) if (k.thief == m) k.thief = null;
        run.crew.remove(m);
        Stage.drop(m);
    }

    /** What the players prepared. Nothing of it is used up or broken. */
    private void obstacles(ServerLevel level, List<ServerPlayer> here) {
        Block wall = Stage.state("firstmark:barricade").getBlock(), lamp = Stage.state("firstmark:night_lamp").getBlock();
        for (WkMob m : run.crew) {
            if (m.kind().endsWith("boss")) continue;
            Set<Long> seen = run.seen.computeIfAbsent(m.getUUID(), k -> new HashSet<>());
            for (BlockPos q : BlockPos.betweenClosed(m.blockPosition().offset(-5, -1, -5), m.blockPosition().offset(5, 2, 5))) {
                BlockState b = level.getBlockState(q);
                if (b.isAir()) continue;
                if (b.is(lamp)) {
                    m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1));
                    m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60));
                } else if (b.is(wall) && q.closerThan(m.blockPosition(), 2.6) && seen.size() < 40 && seen.add(q.asLong())) {
                    m.stagger(50);
                    Fx.popup(level, m.getEyePosition().add(0, .7, 0), "WHO PUT THIS HERE?", 0xC2A878, .9f);
                    break;
                } else if ((b.getBlock() instanceof CakeBlock || b.getBlock() instanceof CandleCakeBlock) && seen.add(0L)) {
                    // Once each: they say it was a little dry.
                    Vec3 at = Vec3.atBottomCenterOf(q);
                    m.getNavigation().moveTo(at.x, at.y, at.z, 1.3);
                    m.stagger(120);
                    Fx.popup(level, m.getEyePosition().add(0, .7, 0), "CAKE!", 0xF0A8C0, 1.4f);
                    Fx.sound(level, m.position(), Sounds.get("sfx.crunch"), 1, 1);
                    here.stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(m))).ifPresent(p -> Feats.count(p, "events:let_them_eat", 1));
                    break;
                }
            }
        }
    }

    /** Whoever lives here and is not under a crate, and the watch. */
    private void neighbours(ServerLevel level) {
        for (WkMob w : run.watch) {
            WkMob foe = closest(w, 26);
            if (foe == null || !w.isAlive()) continue;
            w.getNavigation().moveTo(foe, 1.25);
            if (w.distanceTo(foe) < 3.4 + foe.getBbWidth() / 2) hit(level, w, foe, "OI!");
        }
        for (WkMob w : run.neighbours) {
            WkMob foe = w.isAlive() ? closest(w, 13) : null;
            if (foe == null) continue;
            w.getNavigation().moveTo(foe, 1.1);
            if (w.distanceTo(foe) < 3 + foe.getBbWidth() / 2) hit(level, w, foe, CRY.getOrDefault(w.contentId().substring(10), "OI!"));
        }
    }

    private WkMob closest(WkMob to, double r) {
        return run.crew.stream().filter(m -> m.isAlive() && m.distanceTo(to) < r).min(Comparator.comparingDouble(m -> m.distanceToSqr(to))).orElse(null);
    }

    private static void hit(ServerLevel level, WkMob by, WkMob foe, String word) {
        foe.hurt(level.damageSources().generic(), foe.getMaxHealth() * (foe.kind().endsWith("boss") ? .01f : .16f));
        Vec3 away = foe.position().subtract(by.position()).multiply(1, 0, 1).normalize();
        Fx.push(foe, away.scale(.35).add(0, .15, 0));
        Fx.popup(level, by.getEyePosition().add(0, .7, 0), word, 0xF2B950, .9f);
        Fx.sound(level, foe.position(), Sounds.get("sfx.bonk"), .8f, 1);
    }

    /** One pull at any bell in town per wave, and everybody drops what he is holding. */
    private void ring(ServerPlayer p, BlockPos at) {
        if (run == null || run.rung || run.crew.isEmpty() || p.level() != run.town.level || Vec3.atCenterOf(at).distanceTo(run.town.middle) > run.town.size) return;
        run.rung = true;
        Fx.popup(run.town.level, Vec3.atCenterOf(at).add(0, 1, 0), "DONG!", 0xE8B84A, 2);
        Fx.sound(run.town.level, Vec3.atCenterOf(at), Sounds.get("sfx.bell"), 3, .7f);
        for (Sack k : run.sacks) if (k.thief != null) k.health = Float.MAX_VALUE;
        for (WkMob m : run.crew) if (!m.kind().endsWith("boss")) m.stagger(50);
    }

    // ------------------------------------------------------------ after

    private void finish(MinecraftServer s, CompoundTag t, int left) {
        Party party = party(t);
        int act = EventsSystem.act(s);
        List<ServerPlayer> here = here(s, run.town);
        for (WkMob m : List.copyOf(run.crew)) leave(m, "THANKS FOR SUPPER!");
        String how = left == SACKS ? "all" : left >= 5 ? "held" : left > 0 ? "mostly" : "lost";
        EventsSystem.cry(s, switch (how) {
            case "all" -> "ALL NINE! SUPPER IS ON THE TABLE, AND SO IS BRAM.";
            case "held" -> left + " SACKS LEFT! THAT IS SUPPER, AND BREAKFAST.";
            case "mostly" -> left == 1 ? "ONE SACK LEFT. BRAM SAYS HE CAN DO SOUP." : left + " SACKS LEFT. BRAM SAYS HE CAN DO SOUP.";
            default -> "THEY HAVE THE LOT. HETTIE COBB SAYS SHE HAS ONE MORE IN THE CELLAR, AND THAT THEY SHOULD TRY.";
        }, true);
        Vec3 stone = run.town.middle;
        for (int i = 0; i < 6 && left > 0; i++) Sched.in(i * 8, () -> run_fire(s, stone));
        for (ServerPlayer p : here) {
            Fx.title(p, Component.literal(left == 0 ? "Soup" : left == SACKS ? "Not one turnip" : "The stores are held"), Component.literal(left + " of nine sacks"), 10, 70, 20);
            p.playNotifySound(Sounds.get(left > 0 ? "sfx.victory" : "sfx.deny"), SoundSource.PLAYERS, 1, 1);
            StorySystem.give(p, StorySystem.stack("worldkeepers:coin*" + (4 + act * 2 + left)));
            Hooks.run(p, List.of("xp:" + (20 + act * 25) * (left + 3) / 4));
            if (left == 0) continue;
            StorySystem.give(p, Quirks.find(p, party.ns, Math.max(act, 0), left == SACKS ? 2 : left >= 5 ? 1 : 0));
            StorySystem.give(p, StorySystem.stack("firstmark:firstmark_steel*" + (left >= 5 ? 4 : 2)));
            Hooks.signal(p, "events:raid_held");
            Keeper k = Keeper.of(p);
            if (left >= 5 && !k.flag("events:tenth_sack")) {
                k.flag("events:tenth_sack", true);
                // The first time, out of the table events:reward_raid.
                StorySystem.give(p, Stage.item("tenth_sack"));
                StorySystem.give(p, Stage.item("sack"));
                EventsSystem.whisper(p, "HETTIE COBB LEFT THIS FOR YOU. SHE SAYS IT WAS ONLY EVER A SPARE.");
            }
            if (left == SACKS) Feats.earn(p, "events:not_one_turnip");
        }
        Facts.set(s, "events:raid", how);
        EventsSystem.data(s).putInt("raids", EventsSystem.data(s).getInt("raids") + 1);
        EventsSystem.done(s);
    }

    private static void run_fire(MinecraftServer s, Vec3 at) {
        ServerLevel level = s.overworld();
        double a = level.random.nextDouble() * Mth.TWO_PI;
        Vec3 up = at.add(Math.cos(a) * 7, 9 + level.random.nextDouble() * 5, Math.sin(a) * 7);
        Fx.sphere(level, ParticleTypes.FIREWORK, up, 1.6, 40);
        Fx.sound(level, up, Sounds.get("sfx.pop"), 2, .8f + level.random.nextFloat() * .5f);
    }

    @Override
    void clear(MinecraftServer s, CompoundTag t) {
        hidden.values().forEach(m -> {
            if (m.shown().id.equals(CRATE)) m.look(null);
            m.say("Is it over? Did they take the turnips?");
        });
        hidden.clear();
        if (run != null) {
            for (Sack k : run.sacks) Stage.drop(k.body);
            Stage.drop(run.crew);
            Stage.drop(run.watch);
            run.bar.removeAllPlayers();
        }
        run = null;
    }

    /** Somebody who was under a crate when the server stopped. */
    void uncrate(WkMob m) {
        if (m.shown().id.equals(CRATE) && !m.contentId().equals(CRATE) && !hidden.containsKey(m.getUUID())) m.look(null);
    }

    @Override
    void forget() {
        if (run != null) run.bar.removeAllPlayers();
        run = null;
        hidden.clear();
    }

    // ------------------------------------------------------------ for the tests and the cameras

    List<WkMob> crew() {
        return run == null ? List.of() : run.crew;
    }

    /** Where the most of them are, or null. */
    Vec3 focus() {
        return crew().stream().filter(WkMob::isAlive).max(Comparator.comparingLong(m -> run.crew.stream().filter(o -> o.distanceToSqr(m) < 64).count())).map(m -> m.position().add(0, 1.2, 0)).orElse(null);
    }

    /** Who is still here, and in what state. */
    String left(ServerLevel level) {
        StringBuilder b = new StringBuilder();
        for (WkMob m : crew()) b.append(' ').append(m.contentId()).append(" age ").append(m.tickCount).append(' ').append(m.state()).append(" health ").append(Math.round(m.getHealth())).append(level.isPositionEntityTicking(m.blockPosition()) ? ";" : " frozen;");
        return run == null ? " not begun" : b + " pause " + run.pause + ", age " + run.age;
    }

    void hurry() {
        if (run != null) run.pause = Math.min(run.pause, 2);
    }

    int left() {
        int n = 0;
        if (run != null) for (Sack k : run.sacks) if (!k.gone) n++;
        return n;
    }
}
