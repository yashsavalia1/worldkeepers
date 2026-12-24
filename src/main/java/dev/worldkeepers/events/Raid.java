package dev.worldkeepers.events;

import com.google.gson.JsonObject;
import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.*;
import dev.worldkeepers.mob.*;
import dev.worldkeepers.world.WorldSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Function;

/** Nine sacks of food out in the country, and somebody who would like them. */
final class Raid extends Happening {
    /** Who comes in which world. leader: a miniboss of that world, last of all. */
    record Party(String ns, String leader, String... crew) {
        String name() {
            return MobDef.of(leader).name;
        }
    }

    static final List<Party> PARTIES = List.of(
            new Party("firstmark", "firstmark:bandit_chief", "firstmark:bandit", "firstmark:footpad", "firstmark:bandit_archer"),
            new Party("buried_sun", "buried_sun:old_grist", "buried_sun:cinderling", "buried_sun:stoker", "buried_sun:cinderling"),
            new Party("last_migration", "last_migration:drover", "last_migration:heeler", "last_migration:strap_cutter", "last_migration:gleaner"),
            new Party("sleeping_kingdom", "sleeping_kingdom:knocker_up", "sleeping_kingdom:dust_bunny", "sleeping_kingdom:folding_bed", "sleeping_kingdom:host"),
            new Party("bone_orchard", "bone_orchard:old_sow", "bone_orchard:pickbone", "bone_orchard:root_boar", "bone_orchard:root_boar"),
            new Party("borrowed_moon", "borrowed_moon:seamwright", "borrowed_moon:staple_beetle", "borrowed_moon:slosh", "borrowed_moon:squatter"),
            new Party("seventh_expedition", "seventh_expedition:dummy", "seventh_expedition:soldier_3", "seventh_expedition:tryhound", "seventh_expedition:pikehedge"),
            new Party("false_heaven", "false_heaven:strake", "false_heaven:banquet_hound", "false_heaven:gold_mender", "false_heaven:gilder"));

    /** Where the sacks lie, and the three places the thieves come from and run to. */
    record Camp(ServerLevel level, BlockPos at, List<BlockPos> ways) {
        Vec3 middle() {
            return Vec3.atBottomCenterOf(at);
        }
    }

    private static final int SACKS = 9, WAVES = 3, NEAR = 24, SIZE = 80;

    /** The tests lay out their own. */
    static Function<MinecraftServer, Camp> where = Raid::find;

    private Run run;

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
        Camp camp;
        Party party;
        final List<Vec3> ways = new ArrayList<>();
        final Sack[] sacks = new Sack[SACKS];
        final List<WkMob> crew = new ArrayList<>();
        final Set<UUID> fed = new HashSet<>();
        final Map<UUID, Vec3> was = new HashMap<>();
        final Map<UUID, Integer> wants = new HashMap<>();
        ServerBossEvent bar;
        int age, pause = 100, alone;
    }

    static Party party(String ns) {
        return PARTIES.stream().filter(p -> p.ns.equals(ns)).findFirst().orElse(null);
    }

    // ------------------------------------------------------------ where

    /** Open ground a short walk away from somebody who is out in the country. Only loaded ground is asked. */
    static Camp find(MinecraftServer s) {
        List<ServerPlayer> all = new ArrayList<>(s.getPlayerList().getPlayers());
        Collections.shuffle(all);
        for (ServerPlayer p : all) {
            ServerLevel level = p.serverLevel();
            if (!p.isAlive() || p.isSpectator() || party(Worldkeepers.ns(level)) == null) continue;
            for (int i = 0; i < 40; i++) {
                double a = level.random.nextDouble() * Math.PI * 2, d = 28 + level.random.nextDouble() * 20;
                BlockPos at = dry(level, p.blockPosition().offset((int) (Math.cos(a) * d), 0, (int) (Math.sin(a) * d)), 24);
                if (at == null || Math.abs(at.getY() - p.getBlockY()) > 10 || !Weather.open(level, at)) continue;
                List<BlockPos> ways = new ArrayList<>();
                for (int k = 0; k < 12 && ways.size() < 3; k++) {
                    double b = a + k * Math.PI / 6;
                    BlockPos end = walk(level, at, Math.cos(b), Math.sin(b));
                    // Not three times from one side.
                    if (end != null && ways.stream().allMatch(w -> w.distSqr(end) > 30 * 30)) ways.add(end);
                }
                if (ways.size() == 3) return new Camp(level, at, ways);
            }
        }
        return null;
    }

    /** The floor here, or null in water, in unloaded ground and near a town, a dungeon or a boss. */
    private static BlockPos dry(ServerLevel level, BlockPos p, int away) {
        if (level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) == null || WorldSystem.siteAt(level, p, away) != null) return null;
        BlockPos g = Hunt.floor(level, p);
        return g.getY() <= level.getMinBuildHeight() + 1 || !level.getFluidState(g).isEmpty() || !level.getFluidState(g.below()).isEmpty() ? null : g;
    }

    /** 36 blocks that way on foot, or null if something is in between. */
    private static BlockPos walk(ServerLevel level, BlockPos from, double x, double z) {
        BlockPos at = from;
        for (int d = 4; d <= 36; d += 4) {
            BlockPos next = dry(level, new BlockPos(from.getX() + (int) Math.round(x * d), at.getY(), from.getZ() + (int) Math.round(z * d)), 2);
            if (next == null || Math.abs(next.getY() - at.getY()) > 4) return null;
            at = next;
        }
        return at;
    }

    private static Camp camp(MinecraftServer s, CompoundTag t) {
        ServerLevel level = s.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("level"))));
        return level == null ? null : new Camp(level, BlockPos.of(t.getLong("at")), Arrays.stream(t.getLongArray("ways")).mapToObj(BlockPos::of).toList());
    }

    private static List<ServerPlayer> here(Camp c, double r) {
        return c.level.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.position().distanceTo(c.middle()) < r);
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
        Camp c = where.apply(s);
        Party party = c == null ? null : party(Worldkeepers.ns(c.level));
        if (party == null) return false;
        t.putString("party", party.ns);
        t.putString("phase", "soon");
        t.putString("level", c.level.dimension().location().toString());
        t.putLong("at", c.at.asLong());
        t.putLongArray("ways", c.ways.stream().mapToLong(BlockPos::asLong).toArray());
        t.putLong("until", EventsSystem.clock(s) + 10 * EventsSystem.MINUTE);
        EventsSystem.say(s, "Raid", "Thieves are after nine sacks of food in " + Hunt.world(party.ns) + ", at " + c.at.getX() + " / " + c.at.getZ() + ". Go there and stop them. You get marks and " + Goods.metalName(party.ns)
                + ". The way is in your journal (J). It starts when you get there. After ten minutes they are gone.", true);
        return true;
    }

    @Override
    void tick(MinecraftServer s, CompoundTag t) {
        if (t.getString("phase").equals("on")) {
            fight(s, t);
            return;
        }
        if (EventsSystem.clock(s) % 10 != 0) return;
        Camp c = camp(s, t);
        if (c != null && !here(c, NEAR).isEmpty() && !EventsSystem.busy(s)) {
            t.putString("phase", "on");
            EventsSystem.tell(s);
        } else if (c == null || EventsSystem.clock(s) > t.getLong("until")) {
            EventsSystem.say(s, "Raid", "Nobody came, and the thieves are gone. You lost nothing.", false);
            EventsSystem.done(s);
        }
    }

    @Override
    JsonObject page(ServerPlayer p, CompoundTag t) {
        BlockPos at = BlockPos.of(t.getLong("at"));
        String ns = t.getString("party"), reward = "You get marks and " + Goods.metalName(ns) + ". The more sacks are left, the more you get.";
        long minutes = Math.max(1, (t.getLong("until") - EventsSystem.clock(p.server)) / EventsSystem.MINUTE);
        JsonObject step = t.getString("phase").equals("on") ? EventsSystem.step("hold", "Don't let the thieves take the nine sacks", "A thief with a sack glows and runs away. Hit it until the sack falls, then walk over the sack. A cake on the ground stops them for a while.", 0, 1, at, ns)
                : EventsSystem.step("go", "Go to the nine sacks in " + Hunt.world(ns), "The thieves come when you are there. They wait " + minutes + " more " + (minutes == 1 ? "minute" : "minutes") + ". If you don't want to, do nothing.", 0, 1, at, ns);
        return EventsSystem.page("raid", "Raid", ns, "Thieves want nine sacks of food. The last one to come is " + party(ns).name() + ". " + reward, "", step);
    }

    // ------------------------------------------------------------ the fight

    private void open(CompoundTag t, Camp c) {
        run = new Run();
        run.camp = c;
        run.party = party(t.getString("party"));
        c.ways.forEach(w -> run.ways.add(Vec3.atBottomCenterOf(w)));
        for (int i = 0; i < SACKS; i++) {
            Sack k = run.sacks[i] = new Sack();
            double a = i / 3 * Math.PI * 2 / 3, b = i * Math.PI * 2 / 3;
            Vec3 heap = c.middle().add(Math.cos(a) * 4, 0, Math.sin(a) * 4).add(Math.cos(b) * .9, 0, Math.sin(b) * .9);
            k.home = k.at = new Vec3(heap.x, Hunt.floor(c.level, BlockPos.containing(heap)).getY(), heap.z);
            k.gone = (t.getInt("lost") >> i & 1) == 1;
            if (!k.gone) k.body = body(c.level, k.home);
        }
        run.bar = new TuneBar(Component.literal("Sacks"), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10, "music.boss_" + run.party.ns);
        for (ServerPlayer p : here(c, SIZE)) {
            Fx.title(p, Component.literal("Raid"), Component.literal("Don't let them take the sacks"), 10, 60, 20);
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
            Camp c = camp(s, t);
            if (c == null || !c.level.isLoaded(c.at)) {
                // After a restart, with nobody near any more.
                if (c == null || EventsSystem.clock(s) % 1200 == 0) EventsSystem.done(s);
                return;
            }
            open(t, c);
        }
        ServerLevel level = run.camp.level;
        List<ServerPlayer> here = here(run.camp, SIZE);
        run.alone = here.isEmpty() ? run.alone + 1 : 0;
        if (run.alone > EventsSystem.MINUTE) {
            EventsSystem.say(s, "Raid", "Everybody left, and so did the thieves. The raid is over.", false);
            EventsSystem.done(s);
            return;
        }
        int left = left();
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
                if (t.getInt("wave") >= WAVES) finish(s, t, left);
                else send(s, t, here);
            }
            return;
        }
        run.age++;
        sacks(level, t, here);
        if (run.age % 5 == 0) drive(level, t);
        if (run.age % 20 == 0) cake(level);
        run.crew.removeIf(m -> !m.isAlive() || m.isRemoved());
        // A wave that hides somewhere for two minutes has lost interest.
        if (run.age > 2400) for (WkMob m : List.copyOf(run.crew)) leave(m, "BYE!");
        if (run.crew.isEmpty()) {
            run.pause = t.getInt("wave") >= WAVES ? 50 : 120;
            for (Sack k : run.sacks) if (!k.gone && !k.at.equals(k.home)) bring(level, k, null);
        }
    }

    private void send(MinecraftServer s, CompoundTag t, List<ServerPlayer> here) {
        int wave = t.getInt("wave") + 1;
        t.putInt("wave", wave);
        run.age = 0;
        run.was.clear();
        run.wants.clear();
        ServerLevel level = run.camp.level;
        boolean last = wave == WAVES;
        int n = Math.min(6, wave + Math.max(1, here.size()));
        for (int i = 0; i < n + (last ? 1 : 0); i++) {
            boolean leader = i == n;
            Vec3 way = run.ways.get(i % Math.min(wave, run.ways.size())), in = run.camp.middle().subtract(way).multiply(1, 0, 1).normalize();
            double along = level.random.nextDouble() * 4, across = level.random.nextDouble() * 4 - 2;
            // A leader sleeps until somebody is near, so it starts close to the sacks.
            Vec3 at = leader ? run.camp.middle().subtract(in.scale(12)) : way.add(in.x * along - in.z * across, 0, in.z * along + in.x * across);
            WkMob m = guest(level, leader ? run.party.leader : run.party.crew[(i + wave) % run.party.crew.length], Hunt.floor(level, BlockPos.containing(at)));
            if (m == null) continue;
            run.crew.add(m);
            // Two of three come for the sacks, the others for whoever minds.
            if (!leader && i % 3 != 2) run.wants.put(m.getUUID(), level.random.nextInt(SACKS));
            if (leader) Sched.in(30, () -> here.stream().filter(p -> p.isAlive() && p.level() == level).min(Comparator.comparingDouble(p -> p.distanceToSqr(m))).ifPresent(m::begin));
        }
        for (ServerPlayer p : here) {
            Fx.title(p, Component.literal("Wave " + wave + " of " + WAVES), Component.literal(last ? "With " + run.party.name() : "Thieves are coming"), 5, 45, 15);
            p.playNotifySound(Sounds.get("sfx.bell"), SoundSource.PLAYERS, 1.3f, .9f);
        }
    }

    /** As strong as in its own world, but it drops nothing and counts for no dungeon. */
    static WkMob guest(ServerLevel level, String id, BlockPos at) {
        WkMob m = MobSystem.spawn(level, id, at);
        if (m == null) return null;
        Stage.keep(m);
        m.setPersistenceRequired();
        m.guest = true;
        return m;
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
                    k.at = Vec3.atBottomCenterOf(Hunt.floor(level, m.blockPosition()));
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
                Vec3 gate = near(run.ways, m.position());
                if (m.position().multiply(1, 0, 1).distanceTo(gate.multiply(1, 0, 1)) < 5) {
                    mine.gone = true;
                    mine.thief = null;
                    for (int i = 0; i < SACKS; i++) if (run.sacks[i] == mine) t.putInt("lost", t.getInt("lost") | 1 << i);
                    Stage.drop(mine.body);
                    leave(m, "THANKS!");
                } else walk(level, m, gate, .95);
                continue;
            }
            if (want == null) {
                if (m.getTarget() == null && !m.kind().endsWith("boss")) walk(level, m, run.camp.middle(), 1);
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
        for (Sack k : run.sacks) if (k.thief == m) return near(run.ways, m.position());
        Integer want = run.wants.get(m.getUUID());
        if (want != null) return run.sacks[want].at;
        var p = level.getNearestPlayer(m, SIZE);
        return p == null ? run.camp.middle() : p.position();
    }

    private static void step(ServerLevel level, WkMob m, Vec3 goal, double far) {
        Vec3 to = goal.subtract(m.position()).multiply(1, 0, 1);
        BlockPos g = Hunt.floor(level, BlockPos.containing(m.position().add(to.normalize().scale(Math.min(far, to.length())))));
        m.teleportTo(g.getX() + .5, g.getY(), g.getZ() + .5);
    }

    private static Vec3 near(List<Vec3> all, Vec3 to) {
        return all.stream().min(Comparator.comparingDouble(v -> v.distanceToSqr(to))).orElse(to);
    }

    /** In stretches that pathfinding can manage. */
    private static void walk(ServerLevel level, WkMob m, Vec3 to, double speed) {
        Vec3 way = to.subtract(m.position()).multiply(1, 0, 1);
        if (way.length() > 14) to = Vec3.atBottomCenterOf(Hunt.floor(level, BlockPos.containing(m.position().add(way.normalize().scale(14)))));
        m.getNavigation().moveTo(to.x, to.y, to.z, speed);
    }

    private void leave(WkMob m, String word) {
        ServerLevel level = run.camp.level;
        Fx.popup(level, m.getEyePosition().add(0, .6, 0), word, 0xF2E6C8, 1.2f);
        Fx.sound(level, m.position(), Sounds.get("sfx.poof"), 1, 1);
        level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 1, m.getZ(), 16, .4, .7, .4, .03);
        for (Sack k : run.sacks) if (k.thief == m) k.thief = null;
        run.crew.remove(m);
        Stage.drop(m);
    }

    /** Nobody walks past a cake, once each. It is not used up. */
    private void cake(ServerLevel level) {
        for (WkMob m : run.crew) {
            if (m.kind().endsWith("boss") || run.fed.contains(m.getUUID())) continue;
            for (BlockPos q : BlockPos.betweenClosed(m.blockPosition().offset(-5, -1, -5), m.blockPosition().offset(5, 2, 5))) {
                Block b = level.getBlockState(q).getBlock();
                if (!(b instanceof CakeBlock || b instanceof CandleCakeBlock)) continue;
                run.fed.add(m.getUUID());
                m.getNavigation().moveTo(q.getX() + .5, q.getY(), q.getZ() + .5, 1.3);
                m.stagger(120);
                Fx.popup(level, m.getEyePosition().add(0, .7, 0), "CAKE!", 0xF0A8C0, 1.4f);
                Fx.sound(level, m.position(), Sounds.get("sfx.crunch"), 1, 1);
                break;
            }
        }
    }

    // ------------------------------------------------------------ after

    private void finish(MinecraftServer s, CompoundTag t, int left) {
        List<ServerPlayer> here = here(run.camp, SIZE);
        for (WkMob m : List.copyOf(run.crew)) leave(m, "BYE!");
        ServerLevel level = run.camp.level;
        Vec3 mid = run.camp.middle();
        for (int i = 0; i < 6 && left > 0; i++) Sched.in(i * 8, () -> run_fire(level, mid));
        for (ServerPlayer p : here) {
            Fx.title(p, Component.literal(left == 0 ? "The sacks are gone" : "Raid won"), Component.literal(left + " of nine sacks saved"), 10, 70, 20);
            p.playNotifySound(Sounds.get(left > 0 ? "sfx.victory" : "sfx.deny"), SoundSource.PLAYERS, 1, 1);
            if (left == 0) continue;
            Goods.pay(p, run.party.ns, left / (double) SACKS);
            Hooks.signal(p, "events:raid_held");
        }
        Facts.set(s, "events:raid", left == SACKS ? "all" : left > 0 ? "held" : "lost");
        EventsSystem.done(s);
    }

    private static void run_fire(ServerLevel level, Vec3 at) {
        double a = level.random.nextDouble() * Mth.TWO_PI;
        Vec3 up = at.add(Math.cos(a) * 7, 9 + level.random.nextDouble() * 5, Math.sin(a) * 7);
        Fx.sphere(level, ParticleTypes.FIREWORK, up, 1.6, 40);
        Fx.sound(level, up, Sounds.get("sfx.pop"), 2, .8f + level.random.nextFloat() * .5f);
    }

    @Override
    void clear(MinecraftServer s, CompoundTag t) {
        if (run == null) return;
        for (Sack k : run.sacks) Stage.drop(k.body);
        Stage.drop(run.crew);
        forget();
    }

    @Override
    void forget() {
        if (run != null) run.bar.removeAllPlayers();
        run = null;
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
    String state() {
        if (run == null) return " not begun";
        StringBuilder b = new StringBuilder();
        for (WkMob m : crew()) b.append(' ').append(m.contentId()).append(" age ").append(m.tickCount).append(' ').append(m.state()).append(" health ").append(Math.round(m.getHealth())).append(run.camp.level.isPositionEntityTicking(m.blockPosition()) ? ";" : " frozen;");
        return b + " pause " + run.pause + ", age " + run.age;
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
