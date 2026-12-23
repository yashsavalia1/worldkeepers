package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** A weapon there is only one of: a family with a single member. Its {@link Power} comes from the class of its world. */
public final class Relic extends Family {
    private static final Map<String, Power> POWERS = new HashMap<>();
    private static final Power NONE = new Power() {};
    private static final Map<UUID, Map<String, Long>> READY = new HashMap<>();

    public final String effect, skill, lore;
    public final int cooldown;

    Relic(JsonObject json) {
        super(json, "WHACK!", "CRUNCH!", "KRAK!", "WHAM!");
        JsonObject r = Content.obj(json, "relic");
        effect = Content.str(r, "effect", "");
        skill = Content.str(r, "skill", "");
        lore = Content.str(r, "lore", "");
        cooldown = Content.integer(r, "cooldown", 160);
    }

    /** id: the full effect id from relic(), "buried_sun:kettle". Call it in the init() of the world. */
    public static void add(String id, Power power) {
        POWERS.put(id, power);
    }

    static void forget() {
        READY.clear();
    }

    /** False while the world has not added its Java part. */
    public boolean works() {
        return POWERS.containsKey(effect);
    }

    public Power power() {
        return POWERS.getOrDefault(effect, NONE);
    }

    /** Key X. */
    public static void use(ServerPlayer p) {
        ItemStack s = p.getMainHandItem();
        if (!(s.getItem() instanceof Weapon w) || !(w.family instanceof Relic r) || !p.isAlive() || p.isSpectator() || left(p, r) > 0) return;
        if (!r.power().skill(p, s)) {
            Strike.sound(p, p.position(), Sounds.get("sfx.click"), .4f, .7f);
            return;
        }
        READY.computeIfAbsent(p.getUUID(), k -> new HashMap<>()).put(r.id, p.level().getGameTime() + r.cooldown);
        p.swing(InteractionHand.MAIN_HAND, true);
        Fx.send(p, new CombatNet.Cool(r.id, r.cooldown, r.cooldown));
    }

    /** The skill can be used again at once. */
    public static void refresh(ServerPlayer p, ItemStack s) {
        if (!(s.getItem() instanceof Weapon w) || !(w.family instanceof Relic r) || left(p, r) == 0) return;
        READY.get(p.getUUID()).remove(r.id);
        Fx.send(p, new CombatNet.Cool(r.id, 0, r.cooldown));
    }

    static void joined(ServerPlayer p) {
        for (Family f : CombatSystem.FAMILIES.values()) if (f instanceof Relic r && left(p, r) > 0) Fx.send(p, new CombatNet.Cool(r.id, left(p, r), r.cooldown));
    }

    // ---- who has had it: item id to its best tier + 1, in Keeper "relics"

    static boolean owned(CompoundTag keeper, String item) {
        return keeper.getCompound("relics").contains(item);
    }

    static int best(CompoundTag keeper, String item) {
        return keeper.getCompound("relics").getInt(item) - 1;
    }

    /** Remembers what the player carries. The first time is a moment. */
    static void look(ServerPlayer p) {
        CompoundTag had = null;
        boolean fresh = false;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!(s.getItem() instanceof Weapon w) || !(w.family instanceof Relic r)) continue;
            if (had == null) had = Keeper.of(p).sub("relics");
            String id = BuiltInRegistries.ITEM.getKey(w).toString();
            int before = had.getInt(id), tier = CombatSystem.tier(s) + 1;
            if (before >= tier) continue;
            had.putInt(id, tier);
            fresh = true;
            if (before == 0) r.reveal(p, w);
        }
        if (fresh) Keeper.of(p).sync();
    }

    private void reveal(ServerPlayer p, Weapon w) {
        Fx.title(p, Component.literal(w.name).withStyle(s -> s.withColor(bright).withBold(true)), Component.literal(skill + ". There is only one.").withStyle(s -> s.withColor(0xFFE9C0)), 8, 60, 20);
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.relic"), 1, 1);
        Fx.flash(p, 0x34000000 | bright, 9);
        Strike.say(p, Strike.top(p), w.name.toUpperCase(Locale.ROOT) + "!", bright, Math.min(1.2f, 14f / w.name.length()));
        Strike.puff(p, p.position().add(0, 1, 0), ParticleTypes.TOTEM_OF_UNDYING, 50, .5, .4);
        Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 6, bright, 20);
        Vis.pillar(p.serverLevel(), p.position(), 1.2f, 14, bright, 40);
        p.server.getPlayerList().getPlayers().forEach(o -> o.sendSystemMessage(Component.literal("").append(p.getDisplayName()).append(" holds ").append(new ItemStack(w).getDisplayName())));
        Hooks.signal(p, "worldkeepers:relic");
    }

    /** Ticks until the skill is ready again. */
    public static int left(ServerPlayer p, Relic r) {
        return (int) Math.clamp(READY.getOrDefault(p.getUUID(), Map.of()).getOrDefault(r.id, 0L) - p.level().getGameTime(), 0, r.cooldown);
    }

    @Override
    void tick(Fighter f, ServerPlayer p, ItemStack s, Type t) {
        power().held(p, s);
    }

    @Override
    boolean swing(ServerPlayer p, ItemStack s, Type t, int step, boolean heavy) {
        return power().swing(p, s, step, heavy);
    }

    @Override
    float hit(ServerPlayer p, ItemStack s, Type t, LivingEntity target, float damage, boolean heavy) {
        return power().hit(p, s, target, damage, heavy);
    }

    @Override
    void landed(ServerPlayer p, ItemStack s, Type t, LivingEntity target, float damage, boolean heavy) {
        power().landed(p, s, target, damage, heavy);
    }

    @Override
    void kill(ServerPlayer p, ItemStack s, Type t, LivingEntity dead) {
        power().kill(p, s, dead);
    }

    @Override
    void shot(ServerPlayer p, ItemStack s, Type t, Shot shot, boolean full) {
        power().shot(p, s, shot, full);
    }

    @Override
    void bolt(ServerPlayer p, ItemStack s, Shot shot) {
        power().shot(p, s, shot, false);
    }

    @Override
    boolean cast(ServerPlayer p, ItemStack s, Vec3 at, float full, float dmg) {
        return power().cast(p, s, at, full, dmg);
    }

    @Override
    void slam(ServerPlayer p, ItemStack s, Vec3 at, float r, int charge, float dmg) {
        power().slam(p, s, at, r, dmg);
    }

    @Override
    void parried(ServerPlayer p, ItemStack s, Type t, DamageSource source, float amount) {
        power().parried(p, s, source, amount);
    }

    @Override
    float hurt(ServerPlayer p, ItemStack s, Type t, DamageSource source, float amount) {
        return power().hurt(p, s, source, amount);
    }

    @Override
    void summon(ServerPlayer p, ItemStack s, Helper h) {
        super.summon(p, s, h);
        power().helper(p, s, h);
    }

    @Override
    void totem(ServerPlayer p, ItemStack s, Helper h) {
        super.totem(p, s, h);
        power().helper(p, s, h);
    }
}
