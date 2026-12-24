package dev.worldkeepers.test;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.skills.Helper;
import dev.worldkeepers.skills.SkillProbe;
import dev.worldkeepers.skills.Tree;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Every technique with a key, cast alone and with nothing else learnt, does to the world what its text says. */
public final class TechniqueTests implements FabricGameTest {
    /** From 150 on a foe counts as a boss, and bosses are not moved about. */
    private static final float FULL = 140;

    private interface Step {
        void at(Scene s, int tick);
    }

    /** ready: as long as the scene needs before the cast. within: how long the promise may take. first: every tick before the cast. then: every tick after it. */
    private record Case(String id, List<String> with, int ready, int within, Step first, Step then, Predicate<Scene> kept) {}

    private static Case of(String id, int wait, Step then, Predicate<Scene> kept) {
        return new Case(id, List.of(), 2, wait, (s, n) -> {}, then, kept);
    }

    private static Case of(String id, String with, int ready, int within, Step first, Step then, Predicate<Scene> kept) {
        return new Case(id, with.isEmpty() ? List.of() : List.of(with.split(" ")), ready, within, first, then, kept);
    }

    private static final class Scene {
        final GameTestHelper t;
        final ServerPlayer p;
        /** a stands three blocks ahead, b and c beside it. */
        final Mob a, b, c;
        ServerPlayer friend;
        Vec3 mark;
        float number;
        /** go: the moment for the cast is here, earlier than planned. */
        boolean flag, go;

        Scene(GameTestHelper t, String clazz) {
            this.t = t;
            p = t.makeMockServerPlayerInLevel();
            p.getAbilities().invulnerable = false;
            SkillProbe.choose(p, clazz);
            // A level gained in the middle of a scene pushes the enemies away.
            dev.worldkeepers.skills.SkillSystem.addXp(p, 300);
            stand(4, 2, 0, 0);
            a = husk(4, 5);
            b = husk(6, 5);
            c = husk(2, 5);
        }

        Mob husk(double x, double z) {
            Mob m = t.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(0, 2, 0));
            m.getAttribute(Attributes.MAX_HEALTH).setBaseValue(FULL);
            m.setHealth(FULL);
            put(m, x, z);
            return m;
        }

        Vec3 spot(double x, double z) {
            return t.absoluteVec(new Vec3(x, 2, z));
        }

        void put(LivingEntity e, double x, double z) {
            Vec3 v = spot(x, z);
            e.setDeltaMovement(Vec3.ZERO);
            e.teleportTo(v.x, v.y, v.z);
        }

        void stand(double x, double z, float yaw, float pitch) {
            Vec3 v = spot(x, z);
            p.teleportTo(t.getLevel(), v.x, v.y, v.z, yaw, pitch);
            p.setYHeadRot(yaw);
            p.setOnGround(true);
        }

        void look(float yaw, float pitch) {
            p.setYRot(yaw);
            p.setYHeadRot(yaw);
            p.setXRot(pitch);
        }

        void cast(String id) {
            t.assertTrue(SkillProbe.cast(p, id, true), id + " cannot be cast");
        }

        float lost(LivingEntity e) {
            return e.isAlive() ? FULL - e.getHealth() : FULL;
        }

        boolean hurt(LivingEntity e) {
            return lost(e) > 0;
        }

        void heal() {
            for (Mob m : List.of(a, b, c)) {
                m.setHealth(FULL);
                m.invulnerableTime = 0;
                m.clearFire();
            }
            p.setHealth(p.getMaxHealth());
            p.invulnerableTime = 0;
        }

        /** What an enemy straight ahead does to somebody. */
        void strike(ServerPlayer whom, float by) {
            whom.invulnerableTime = 0;
            whom.hurt(whom.damageSources().mobAttack(a), by);
        }

        List<Helper> helpers(String kind) {
            return near(Helper.class).stream().filter(h -> p.getUUID().equals(h.getOwnerUUID()) && h.kind().equals(kind)).toList();
        }

        <T extends Entity> List<T> near(Class<T> what) {
            return t.getLevel().getEntitiesOfClass(what, new AABB(BlockPos.containing(spot(4, 2))).inflate(40));
        }

        boolean at(Entity e, Vec3 v) {
            return e.position().distanceTo(v) < .8;
        }

        void friend(double x, double z) {
            friend = t.makeMockServerPlayerInLevel();
            friend.getAbilities().invulnerable = false;
            put(friend, x, z);
        }

        void end() {
            near(Mob.class).forEach(Entity::discard);
            near(Projectile.class).forEach(Entity::discard);
            SkillProbe.leave(p);
            if (friend != null) CombatTests.leave(friend);
        }
    }

    private static final int SAFE = 65;

    private static void play(GameTestHelper t, String clazz, Case... cases) {
        var keys = Tree.CLASSES.get(clazz).all().stream().filter(Tree.Node::active).map(Tree.Node::id).collect(Collectors.toSet());
        t.assertTrue(keys.equals(Arrays.stream(cases).map(Case::id).collect(Collectors.toSet())), "techniques without a line here, or lines without one: " + keys);
        for (int x = -8; x < 17; x++) for (int z = -8; z < 21; z++) {
            t.setBlock(x, 1, z, Blocks.STONE);
            // The test box is too small for a spell, and what neighbouring tests left would stop a knife.
            for (int y = 2; y < 10; y++) if (!t.getLevel().getBlockState(t.absolutePos(new BlockPos(x, y, z))).isAir()) t.setBlock(x, y, z, Blocks.AIR);
        }
        Mock.land(t.getLevel(), t.absolutePos(new BlockPos(4, 2, 4)));
        List<String> bad = new ArrayList<>();
        Scene[] now = {null};
        int[] at = {0, 0};
        t.onEachTick(() -> {
            if (at[0] >= cases.length) return;
            Case k = cases[at[0]];
            if (now[0] == null) {
                // Rain from another test puts out who has to burn.
                t.getLevel().setWeatherParameters(6000, 0, false, false);
                t.getLevel().setRainLevel(0);
                now[0] = new Scene(t, clazz);
                var tree = Keeper.of(now[0].p).sub("tree");
                List.copyOf(tree.getAllKeys()).forEach(tree::remove);
                SkillProbe.give(now[0].p, k.with.toArray(String[]::new));
                SkillProbe.give(now[0].p, k.id);
                at[1] = 0;
                return;
            }
            Scene s = now[0];
            int n = ++at[1] - SAFE - k.ready;
            String wrong = null;
            try {
                if (n < -k.ready) return;
                if (n < 0) {
                    k.first.at(s, n + k.ready);
                    if (s.go) at[1] = SAFE + k.ready - 1;
                }
                else if (n == 0) {
                    if (k.kept.test(s)) wrong = "looks done before the cast: lost " + s.lost(s.a) + " " + s.a.getLastDamageSource();
                    else s.cast(k.id);
                } else {
                    k.then.at(s, n);
                    if (!k.kept.test(s)) {
                        if (n < k.within) return;
                        wrong = "does not do it: lost " + s.lost(s.a) + " " + s.lost(s.b) + " " + s.lost(s.c) + ", player " + s.p.getHealth() + " at " + s.p.position().subtract(s.spot(4, 2)) + ", first enemy at " + s.a.position().subtract(s.spot(4, 5)) + ", " + SkillProbe.places(s.p);
                    }
                }
            } catch (RuntimeException e) {
                wrong = e.toString();
            }
            if (n <= 0 && wrong == null) return;
            Worldkeepers.LOG.info("TECHNIQUE {} {} {} after {}", clazz, k.id, wrong == null ? "ok" : wrong, n);
            if (wrong != null) bad.add(k.id + " " + wrong);
            s.end();
            now[0] = null;
            if (++at[0] < cases.length) return;
            t.assertTrue(bad.isEmpty(), bad.size() + " of " + cases.length + ": " + String.join("; ", bad));
            t.succeed();
        });
    }

    private static Step once(int tick, Consumer<Scene> what) {
        return (s, n) -> {
            if (n == tick) what.accept(s);
        };
    }

    private static final Step NOTHING = (s, n) -> {};

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 6000, batch = "tech_swordsman")
    public void swordsman(GameTestHelper t) {
        play(t, "swordsman",
                of("perfect_parry", 6, once(1, s -> { s.strike(s.p, 6); s.flag = true; }), s -> s.flag && s.p.getHealth() == s.p.getMaxHealth() && SkillProbe.dazed(s.a)),
                // The same parry before the dance hits nobody. A dazed foe hits nobody either, so the second one waits.
                of("phantom_dance", "perfect_parry", 45, 20, (s, n) -> { if (n == 0) s.cast("perfect_parry"); if (n == 1) s.strike(s.p, 6); }, (s, n) -> { if (n == 1) s.cast("perfect_parry"); if (n == 2) s.strike(s.p, 6); }, s -> s.hurt(s.b) && s.hurt(s.c)),
                of("undying_rage", 6, once(1, s -> { s.strike(s.p, 9999); s.flag = true; }), s -> s.flag && s.p.isAlive() && s.p.getHealth() > 0),
                // The first blow pushes the enemy out of reach of the second.
                of("elemental_edge", "", 12, 20, once(0, s -> s.p.attack(s.a)), once(2, s -> { s.a.invulnerableTime = 0; s.put(s.a, 4, 5); s.p.attack(s.a); }), s -> s.a.isOnFire() || s.a.getAttributeValue(Attributes.MOVEMENT_SPEED) < .2),
                of("arcane_slash", "", 2, 20, once(0, s -> s.put(s.a, 4, 9)), NOTHING, s -> s.hurt(s.a)),
                of("reality_sever", "", 2, 40, once(0, s -> s.put(s.a, 4, 14)), NOTHING, s -> s.hurt(s.a)));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 6000, batch = "tech_archer")
    public void archer(GameTestHelper t) {
        Step trap = (s, n) -> {
            if (n == 1) { s.look(0, 40); SkillProbe.draw(s.p); s.put(s.a, 4, 9); }
            if (n == 20) s.put(s.a, 4, 4);
        };
        play(t, "archer",
                of("one_arrow", "", 20, 130, (s, n) -> { if (n == 0) SkillProbe.draw(s.p); if (n == 19) { s.number = s.lost(s.a); s.heal(); s.put(s.a, 4, 5); } }, once(90, s -> SkillProbe.draw(s.p)), s -> s.number > 0 && s.lost(s.a) > s.number * 5),
                of("kick_off", 12, NOTHING, s -> s.hurt(s.a) && s.p.getDeltaMovement().z < -.3),
                of("never_landed", 4, NOTHING, s -> s.p.getDeltaMovement().y > .5),
                of("snare", 60, trap, s -> SkillProbe.held(s.a)),
                of("lure", 160, trap, s -> SkillProbe.dazed(s.a)),
                of("tripline", 80, (s, n) -> {
                    if (n == 1) { s.put(s.a, 4, 9); s.look(-35, 40); SkillProbe.draw(s.p); }
                    if (n == 6) { s.look(35, 40); SkillProbe.draw(s.p); }
                    if (n > 24) s.put(s.a, 4, 7 - (n - 24) * .15);
                }, s -> SkillProbe.held(s.a) || SkillProbe.dazed(s.a)),
                of("my_ground", "snare", 40, 30, (s, n) -> { if (n == 0) { s.cast("snare"); s.look(0, 40); SkillProbe.draw(s.p); s.put(s.a, 4, 12); } if (n == 39) { s.heal(); s.put(s.a, 4, 6.8); } }, NOTHING, s -> s.hurt(s.a)));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 6000, batch = "tech_mage")
    public void mage(GameTestHelper t) {
        play(t, "mage",
                of("spark_frost_flame", 40, NOTHING, s -> s.hurt(s.a)),
                of("all_at_once", "", 2, 40, once(0, s -> s.a.igniteForSeconds(10)), NOTHING, s -> s.lost(s.a) > 6 && s.a.getAttributeValue(Attributes.MOVEMENT_SPEED) < .2),
                of("circle", 30, NOTHING, s -> SkillProbe.places(s.p).contains("circle") && s.a.getAttributeValue(Attributes.MOVEMENT_SPEED) < .2),
                of("move_it", "circle", 30, 30, (s, n) -> { if (n == 0) s.cast("circle"); if (n == 28) { s.look(-70, 12); s.mark = s.a.position(); } }, NOTHING, s -> s.a.getX() - s.mark.x > 2),
                of("closed_figure", "circle", 30, 40, (s, n) -> { if (n == 0) s.cast("circle"); if (n == 8) { s.look(-25, 20); s.cast("circle"); } if (n == 16) { s.look(25, 20); s.cast("circle"); } if (n == 29) s.heal(); }, NOTHING, s -> SkillProbe.held(s.a) && s.hurt(s.a)),
                of("long_word", "", 2, 100, once(0, s -> s.put(s.a, 4, 12)), once(50, s -> { s.flag = true; SkillProbe.cast(s.p, "long_word", false); }), s -> s.flag && s.hurt(s.a)),
                of("whole_page", "", 2, 200, once(0, s -> s.put(s.a, 4, 10)), NOTHING, s -> s.hurt(s.a)));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 6000, batch = "tech_assassin")
    public void assassin(GameTestHelper t) {
        play(t, "assassin",
                of("nobody_there", 4, NOTHING, s -> s.p.hasEffect(MobEffects.INVISIBILITY)),
                of("swap", 6, NOTHING, s -> s.at(s.p, s.spot(4, 5)) && s.at(s.a, s.spot(4, 2))),
                of("everywhere", 60, NOTHING, s -> s.hurt(s.a) && s.hurt(s.b) && s.hurt(s.c)),
                of("pin", 30, NOTHING, s -> s.hurt(s.a) && SkillProbe.held(s.a)),
                of("fan", 30, NOTHING, s -> s.hurt(s.a)),
                of("come_back", "pin", 40, 40, (s, n) -> { if (n == 0) { s.put(s.a, 12, 2); s.put(s.b, 14, 2); s.put(s.c, 16, 2); s.look(0, 12); s.cast("pin"); } if (n == 38) { s.heal(); s.look(0, 0); s.put(s.a, 4, 5); } }, NOTHING, s -> s.hurt(s.a)));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 6000, batch = "tech_guardian")
    public void guardian(GameTestHelper t) {
        Step push = (s, n) -> s.a.setDeltaMovement(0, s.a.getDeltaMovement().y, -.25);
        play(t, "guardian",
                of("brace", 30, (s, n) -> { if (n == 3) s.strike(s.p, 8); if (n == 8) { s.flag = true; SkillProbe.cast(s.p, "brace", false); } }, s -> s.flag && s.p.getHealth() == s.p.getMaxHealth() && s.hurt(s.a)),
                of("dome", 12, once(4, s -> { s.strike(s.p, 6); s.flag = true; }), s -> s.flag && s.p.getHealth() == s.p.getMaxHealth()),
                of("behind_me", "", 70, 10, once(0, s -> s.friend(4, 9)), NOTHING, s -> s.friend.getZ() < s.p.getZ()),
                of("behind_me", 4, NOTHING, s -> s.a.getTarget() == s.p && s.p.hasEffect(MobEffects.DAMAGE_RESISTANCE)),
                of("nobody_falls", "", 70, 10, once(0, s -> s.friend(6, 2)), once(2, s -> { s.strike(s.friend, 6); s.flag = true; }), s -> s.flag && s.friend.getHealth() == s.friend.getMaxHealth() && s.p.getHealth() < s.p.getMaxHealth()),
                of("stagger", 10, NOTHING, s -> SkillProbe.dazed(s.a)),
                // Only the third slam reaches as far as c stands.
                of("landslide", "", 2, 50, once(0, s -> s.put(s.c, 4, 9.5)), NOTHING, s -> s.hurt(s.a) && s.hurt(s.c)),
                of("pin_down", 6, NOTHING, s -> s.hurt(s.a) && SkillProbe.held(s.a)),
                // Legs belong to the game of the player, here somebody has to walk for them.
                of("charge", "", 2, 30, once(0, s -> s.mark = s.a.position()), (s, n) -> s.p.move(net.minecraft.world.entity.MoverType.SELF, s.p.getDeltaMovement()), s -> s.a.position().distanceTo(s.mark) > 3),
                // The same enemy walks through where no line is.
                of("hold_the_line", "", 40, 40, (s, n) -> { if (n == 0) s.put(s.a, 4, 8); if (n < 38) push.at(s, n); if (n == 38) { s.t.assertTrue(s.a.getZ() < s.spot(4, 3).z, "nobody walks here: " + s.a.position().subtract(s.spot(4, 2)) + " " + s.a.getDeltaMovement()); s.put(s.a, 4, 8); } }, (s, n) -> { push.at(s, n); s.flag = n == 38; }, s -> s.flag && s.a.getZ() > s.spot(4, 4).z));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 6000, batch = "tech_summoner")
    public void summoner(GameTestHelper t) {
        play(t, "summoner",
                of("call", 10, NOTHING, s -> !s.helpers("creature").isEmpty()),
                // Praise counts right after a bite, whenever that is.
                of("good_dog", "call", 300, 3, (s, n) -> { if (n == 0) { s.cast("call"); s.look(0, 0); s.p.attack(s.a); } if (n > 0 && SkillProbe.on(s.p, "trick")) { s.heal(); s.go = ++s.number > 5; } }, NOTHING, s -> s.hurt(s.a) || s.hurt(s.b) || s.hurt(s.c)),
                of("old_friend", "call", 20, 30, (s, n) -> { if (n == 0) s.cast("call"); if (n == 19) s.number = s.helpers("creature").getFirst().getBbWidth(); }, NOTHING, s -> s.helpers("creature").getFirst().getBbWidth() > s.number * 2),
                of("totem", 100, NOTHING, s -> !s.helpers("shoot").isEmpty() && (s.hurt(s.a) || s.hurt(s.b) || s.hurt(s.c))),
                of("the_works", "totem", 20, 120, (s, n) -> { if (n == 0) { s.look(-60, 30); s.cast("totem"); } if (n == 19) s.mark = s.helpers("shoot").getFirst().position(); }, NOTHING, s -> s.helpers("shoot").getFirst().position().distanceTo(s.mark) > 1),
                of("that_one", 120, NOTHING, s -> !s.helpers("bird").isEmpty() && s.hurt(s.a)),
                of("places", "call", 20, 6, (s, n) -> { if (n == 0) s.cast("call"); if (n == 19) { s.heal(); s.put(s.helpers("creature").getFirst(), 6, 3.5); s.mark = s.p.position(); } }, NOTHING, s -> s.at(s.p, s.spot(6, 3.5)) && s.at(s.helpers("creature").getFirst(), s.mark) && s.hurt(s.a)),
                of("tutti", 40, NOTHING, s -> !s.helpers("echo").isEmpty() && s.hurt(s.a)));
    }
}
