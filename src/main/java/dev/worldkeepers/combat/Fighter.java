package dev.worldkeepers.combat;

import dev.worldkeepers.Worldkeepers;
import dev.worldkeepers.core.Fx;
import dev.worldkeepers.core.Hooks;
import dev.worldkeepers.core.Keeper;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** What one player is doing in the fight right now. Nothing here is saved. */
final class Fighter {
    /** A moment that can be gone back to or played again. */
    record Moment(Vec3 pos, float yaw, float pitch, boolean struck) {}

    /** A hit that has not landed yet. */
    record Waiting(float amount, DamageSource source, long due) {}

    static final Map<UUID, Fighter> ALL = new HashMap<>();
    static final int FIGHT = 240;

    ServerPlayer player;
    int step;
    long ready, now, hitAt = -999, combatAt = -9999, dashUntil, rollUntil, riposteUntil, behindUntil, stillSince, quietSince;
    /** Blocks per tick, smoothed. */
    double speed;
    boolean struck, landing, inEffect, saved;
    LivingEntity target;
    /** The block a weapon is being swung at, and how often. */
    net.minecraft.core.BlockPos digs;
    int dug;
    /** The last block that was asked to answer. */
    net.minecraft.core.BlockPos knocked;
    long knockedAt = -99;
    final Deque<Moment> past = new ArrayDeque<>();
    final List<Waiting> waiting = new ArrayList<>();
    final Map<LivingEntity, Long> marks = new LinkedHashMap<>();
    final List<Helper> helpers = new ArrayList<>();
    /** Things a family remembers about this player, by its own keys. */
    final Map<String, Object> bag = new HashMap<>();
    private final Set<String> once = new HashSet<>();
    private List<Hooks.Effect> worn = List.of();
    /** Vanilla effects of the things worn a moment ago. */
    private final Set<String> potions = new HashSet<>();
    /** Null while nobody very big is near. */
    Reserve reserve;
    List<LivingEntity> giants = List.of();
    long askGiants;
    static final ResourceLocation BOOST = Worldkeepers.id("set");
    private final Map<Holder<Attribute>, AttributeModifier> boosts = new HashMap<>();
    private Set<Holder<Attribute>> boosted = Set.of();
    private Vec3 lastPos = Vec3.ZERO;
    private Level lastLevel;

    static Fighter of(ServerPlayer p) {
        Fighter f = ALL.computeIfAbsent(p.getUUID(), k -> new Fighter());
        f.player = p;
        return f;
    }

    static void leave(ServerPlayer p) {
        Fighter f = ALL.remove(p.getUUID());
        if (f == null) return;
        f.player = p;
        f.fall();
    }

    /** Death or goodbye: helpers go home, and what was still waiting is forgiven. */
    void fall() {
        List.copyOf(helpers).forEach(Helper::home);
        helpers.clear();
        waiting.clear();
        marks.clear();
        bag.clear();
        past.clear();
        reserve = null;
    }

    void fight() {
        if (now - combatAt > FIGHT) once.clear();
        combatAt = quietSince = now;
    }

    boolean fighting() {
        return now - combatAt <= FIGHT;
    }

    /** True the first time in this fight. */
    boolean once(String key) {
        return once.add(key);
    }

    /** True the first time on this Minecraft day. */
    boolean daily(String key) {
        long day = player.level().getDayTime() / 24000;
        var days = Keeper.of(player).sub("days");
        if (days.contains(key) && days.getLong(key) == day) return false;
        days.putLong(key, day);
        return true;
    }

    void look() {
        Effects.leftover(player, potions);
        worn = Effects.active(player);
    }

    List<Hooks.Effect> worn() {
        return worn;
    }

    @SuppressWarnings("unchecked")
    <T> T bag(String key, java.util.function.Supplier<T> def) {
        return (T) bag.computeIfAbsent(key, k -> def.get());
    }

    void tick() {
        now++;
        if (lastLevel != player.level()) {
            if (lastLevel != null) {
                past.clear();
                marks.clear();
                bag.clear();
                List.copyOf(helpers).forEach(Helper::home);
                helpers.clear();
                waiting.clear();
                askGiants = 0;
            }
            lastLevel = player.level();
            lastPos = player.position();
            Sets.look(player);
        }
        if (!player.isAlive() || player.isSpectator()) return;
        Vec3 pos = player.position();
        double moved = Math.min(1.2, Math.hypot(pos.x - lastPos.x, pos.z - lastPos.z));
        lastPos = pos;
        speed = Mth.lerp(.3, speed, moved);
        if (moved > .02 || Math.abs(player.getDeltaMovement().y) > .1) stillSince = now;
        past.addLast(new Moment(pos, player.getYRot(), player.getXRot(), struck));
        struck = false;
        if (past.size() > 200) past.removeFirst();
        marks.entrySet().removeIf(e -> e.getValue() < now || !e.getKey().isAlive() || e.getKey().level() != player.level());
        if (target != null && (!target.isAlive() || target.level() != player.level() || target.distanceTo(player) > 32)) target = null;
        helpers.removeIf(h -> h.isRemoved() || !h.isAlive());
        if (now % 5 == 0) look();
        if (now % 10 == 0) Sets.look(player);
        Reserve.tick(this);
        worn.forEach(e -> e.tick(player));
        land();
        ItemStack held = player.getMainHandItem();
        if (held.getItem() instanceof Weapon w) w.family.tick(this, player, held, w.type);
        Effects.steady(this);
        boosts();
    }

    /** Has to be asked for again every tick. The biggest of the same kind counts. */
    void boost(Holder<Attribute> what, double much, AttributeModifier.Operation how) {
        boosts.merge(what, new AttributeModifier(BOOST, much, how), (a, b) -> Math.abs(a.amount()) > Math.abs(b.amount()) ? a : b);
    }

    private void boosts() {
        for (Holder<Attribute> a : boosted) if (!boosts.containsKey(a)) player.getAttribute(a).removeModifier(BOOST);
        boosts.forEach((a, now) -> {
            var on = player.getAttribute(a);
            if (on != null && !now.equals(on.getModifier(BOOST))) on.addOrUpdateTransientModifier(now);
        });
        boosted = Set.copyOf(boosts.keySet());
        boosts.clear();
    }

    boolean still(int ticks) {
        return now - stillSince >= ticks;
    }

    void delay(float amount, DamageSource source, int ticks) {
        waiting.add(new Waiting(amount, source, now + ticks));
        Fx.sound(player.level(), player.position(), net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.4f);
    }

    private void land() {
        Waiting w = waiting.stream().filter(x -> x.due <= now).findFirst().orElse(null);
        if (w == null) return;
        waiting.remove(w);
        landing = true;
        player.invulnerableTime = 0;
        player.hurt(w.source, w.amount);
        landing = false;
        Fx.popup((ServerLevel) player.level(), player.getEyePosition().add(player.getLookAngle()), "THERE IT IS", 0xF2C14E, .7f);
    }
}
