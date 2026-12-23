package dev.worldkeepers.combat;

import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Sched;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Consumer;

/** What each weapon does in the hands of somebody who knows its buttons. All numbers are good hits of the tier, so they hold at every level. */
public final class Bench {
    /** right: uses the right button as well. */
    public record Run(String id, Weapon weapon, List<String> quirks, boolean right) {}

    /** Per second on the one in front and on all three together, and the largest single tick on one. */
    public record Result(Run run, double one, double all, double best) {}

    private static final int TICKS = 100, TIER = 2;

    private final GameTestHelper t;
    private final ServerPlayer p;
    private final Vec3 home;
    private final Deque<Run> runs;
    private final List<Result> out = new ArrayList<>();
    private final Consumer<List<Result>> done;
    private final List<Zombie> dummies = new ArrayList<>();
    private Run now;
    private int tick, held;
    private double one, sum, best;

    private Bench(GameTestHelper t, ServerPlayer p, List<Run> runs, Consumer<List<Result>> done) {
        this.t = t;
        this.p = p;
        this.runs = new ArrayDeque<>(runs);
        this.done = done;
        home = p.position();
    }

    /** Family weapons, then relics, then {@link #quirks}. */
    public static List<Run> all() {
        List<Run> out = new ArrayList<>(), relics = new ArrayList<>();
        CombatSystem.WEAPONS.forEach((id, w) -> {
            boolean relic = w.family instanceof Relic;
            if (relic) relics.add(new Run(id, w, List.of(), true));
            else {
                if (!w.type.bow()) out.add(new Run(id, w, List.of(), false));
                if (w.type != Type.SWORD && w.type != Type.HAMMER && w.type != Type.SHIELD) out.add(new Run(id, w, List.of(), true));
            }
        });
        out.addAll(relics);
        out.addAll(quirks());
        return out;
    }

    /** Each quirk alone on a plain sword or bow, before them the same without any. */
    private static List<Run> quirks() {
        List<Run> out = new ArrayList<>();
        for (Type type : new Type[]{Type.SWORD, Type.BOW}) {
            Weapon w = CombatSystem.WEAPONS.get("worldkeepers:keeper_" + type.id());
            out.add(new Run(type.id() + " alone", w, List.of(), type.bow()));
            for (Quirks.Quirk q : Quirks.ALL.values()) if (q.on(new ItemStack(w))) out.add(new Run(type.id() + " " + q.id(), w, List.of(q.id()), type.bow()));
        }
        return out;
    }

    public static void start(GameTestHelper t, ServerPlayer p, List<Run> runs, Consumer<List<Result>> done) {
        p.getAbilities().instabuild = false;
        new Bench(t, p, runs, done).next();
    }

    private void next() {
        now = runs.poll();
        if (now == null) {
            done.accept(out);
            return;
        }
        tick = held = 0;
        one = sum = best = 0;
        ItemStack s = new ItemStack(now.weapon);
        s.set(CombatSystem.TIER, TIER);
        if (!now.quirks.isEmpty()) s.set(CombatSystem.QUIRKS, now.quirks);
        p.setItemInHand(InteractionHand.MAIN_HAND, s);
        p.getCooldowns().removeCooldown(now.weapon);
        Relic.forget();
        for (int i = 0; i < 3; i++) {
            Zombie z = new Zombie(net.minecraft.world.entity.EntityType.ZOMBIE, t.getLevel());
            z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            z.getAttribute(Attributes.ARMOR).setBaseValue(0);
            z.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            z.setHealth(1000);
            z.setNoAi(true);
            z.setPos(spot(i));
            // Looks at the player: nobody gets the bonus from behind.
            z.setYRot(180);
            z.setYHeadRot(180);
            t.getLevel().addFreshEntity(z);
            dummies.add(z);
        }
        Sched.in(1, this::step);
    }

    private Vec3 spot(int i) {
        return home.add(i == 0 ? 0 : i == 1 ? 1.3 : -1.3, 0, i == 0 ? 2.2 : 2.6);
    }

    private void step() {
        try {
            for (int i = 0; i < dummies.size(); i++) {
                Zombie z = dummies.get(i);
                double lost = 1000 - z.getHealth();
                sum += lost;
                if (i == 0) one += lost;
                best = Math.max(best, lost);
                z.setHealth(1000);
                z.setPos(spot(i));
                z.setDeltaMovement(Vec3.ZERO);
            }
            if (tick++ >= TICKS) {
                finish();
                return;
            }
            p.moveTo(home.x, home.y, home.z, 0, 14);
            p.setDeltaMovement(Vec3.ZERO);
            p.setOnGround(true);
            p.fallDistance = 0;
            p.setHealth(p.getMaxHealth());
            p.doTick();
            act(p.getMainHandItem(), Fighter.of(p));
            Sched.in(1, this::step);
        } catch (RuntimeException e) {
            e.printStackTrace(System.out);
            one = sum = best = 0;
            finish();
        }
    }

    private void act(ItemStack s, Fighter f) {
        Weapon w = now.weapon;
        if (w.family instanceof Relic r && Relic.left(p, r) == 0 && tick > 10) Relic.use(p);
        if (!now.right) {
            if (w.type == Type.CANNON && s.getOrDefault(CombatSystem.SHELLS, List.of(1)).isEmpty()) held = 1;
            if (held == 1) reload(s, w);
            else swing(f);
            return;
        }
        boolean ready = !p.getCooldowns().isOnCooldown(w);
        switch (w.type) {
            case SWORD, HAMMER, SHIELD -> swing(f);
            case GREATSWORD -> hold(18, f);
            case BOW, CROSSBOW -> hold(w.fullDraw(), f);
            case FLAIL -> hold(60, f);
            case STAFF, SPELLBOOK -> {
                if (ready) hold(25, f);
                else swing(f);
            }
            case CANNON -> {
                if (s.getOrDefault(CombatSystem.SHELLS, List.of(1)).isEmpty()) held = 1;
                if (held == 1) reload(s, w);
                else swing(f);
            }
            case CATALYST, TOTEM -> {
                if (ready && (tick < 3 || tick == 40)) click(w);
                swing(f);
            }
            default -> {
                if (ready) click(w);
                swing(f);
            }
        }
    }

    /** The server forgives a click two ticks early. An honest player does not live on that. */
    private void swing(Fighter f) {
        if (f.now >= f.ready) Moves.swing(p);
    }

    private void click(Weapon w) {
        w.use(p.level(), p, InteractionHand.MAIN_HAND);
    }

    private void hold(int ticks, Fighter f) {
        if (p.isUsingItem()) {
            if (p.getTicksUsingItem() > ticks) p.releaseUsingItem();
        } else if (f.now >= f.ready) click(now.weapon);
    }

    /** Without the right button in the rhythm the shells stay cold. */
    private void reload(ItemStack s, Weapon w) {
        if (s.getOrDefault(CombatSystem.SHELLS, List.of()).size() >= Heavy.SHELLS) {
            held = 0;
            return;
        }
        if (p.getCooldowns().isOnCooldown(w)) return;
        if (!now.right) Heavy.early(p);
        click(w);
    }

    private void finish() {
        double hit = Balance.weapon(TIER);
        Result r = new Result(now, one / hit / (TICKS / 20d), sum / hit / (TICKS / 20d), best / hit);
        out.add(r);
        System.out.printf(Locale.ROOT, "BENCH %s %s %s %.2f %.2f %.2f%n", now.id, now.weapon.type.id(), now.right ? "right" : "left", r.one, r.all, r.best);
        dummies.forEach(net.minecraft.world.entity.Entity::discard);
        dummies.clear();
        p.stopUsingItem();
        p.removeAllEffects();
        Fighter f = Fighter.of(p);
        f.fall();
        f.bag.clear();
        for (var e : t.getLevel().getEntities(p, AABB.ofSize(home, 60, 60, 60), e -> !(e instanceof ServerPlayer))) e.discard();
        // What was still on its way belongs to nobody.
        Sched.in(12, this::next);
    }
}
