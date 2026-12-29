package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** One weapon per family. Its world supplies the power and Extras supplies the plan. */
public final class Relic extends Family {
    private static final Map<String, Power> POWERS = new HashMap<>();
    private static final Power NONE = new Power() {};
    private static final Map<UUID, Map<String, Long>> READY = new HashMap<>();

    public static final int COLOR = 0xFFD060;
    /** The name of the key in the controls. */
    public static final String KEY = "Special weapon skill";
    /** item: its id. world: the one it belongs to in the plan. */
    public final String effect, skill, item, world;
    public final Extras.Extra extra;
    public final int cooldown;
    private final float strength;

    Relic(JsonObject json) {
        super(json, "WHACK!", "CRUNCH!", "KRAK!", "WHAM!");
        JsonObject r = Content.obj(json, "relic");
        effect = Content.str(r, "effect", "");
        skill = Content.str(r, "skill", "");
        cooldown = Content.integer(r, "cooldown", 160);
        item = Content.str(Content.objects(json, "weapons").getFirst(), "item", "");
        extra = Extras.ALL.get(item);
        if (extra == null) throw new IllegalStateException(item + " is no special weapon in design/rare.py");
        world = extra.world();
        strength = Content.obj(Design.section("numbers"), "weapon").get("" + Design.layer(world)).getAsFloat();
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

    /** One good hit: the set of its world at level 1, before the share of its type. Never more. */
    public float strength(ItemStack s) {
        return s.has(CombatSystem.FORGED) ? (float) dev.worldkeepers.core.Balance.weapon(s.get(CombatSystem.FORGED) - 1) : strength;
    }

    float damage(ItemStack s) {
        float share = switch (extra.rank()) {
            case 0 -> .40f;
            case 1 -> .50f;
            default -> effect.equals("empty_throne:paper_dart") ? 1.08f : .72f;
        };
        return (float) (strength(s) * share * Sets.share(s));
    }

    /** As strong as the first set of that world, never weaker than it was. One from another world of the same group belongs to both from then on. */
    public static ItemStack forge(ItemStack s, String ns) {
        if (!(s.getItem() instanceof Weapon w) || !(w.family instanceof Relic r)) return s;
        int now = r.layer(s), to = Design.layer(ns);
        if (to > now) s.set(CombatSystem.FORGED, to);
        if (to > now || to == now && !ns.equals(r.world)) s.set(CombatSystem.FORGED_IN, ns);
        return s;
    }

    private int layer(ItemStack s) {
        return Math.max(Design.layer(world), s.getOrDefault(CombatSystem.FORGED, 0));
    }

    /** What {@link Sets#old} asks: the world whose strength it has counts. */
    boolean old(ItemStack s, String here) {
        int its = layer(s), now = Design.layer(here);
        if (now != its || here.equals(world)) return now > its;
        // Before 0.4.5 nobody wrote down which world of a group it was, so all of them count.
        return s.has(CombatSystem.FORGED_IN) ? !here.equals(s.get(CombatSystem.FORGED_IN)) : !s.has(CombatSystem.FORGED);
    }

    public static boolean owned(ServerPlayer p, String id) {
        return Extras.has(p, id);
    }

    /** The whole tooltip under the name. */
    void lines(List<Component> out, Weapon w, ItemStack s) {
        String kind = w.type.id();
        out.add(Component.literal(extra.rarity() + " special weapon · " + extra.owner()).withStyle(x -> x.withColor(extra.color())));
        out.add(Component.literal("Use it for: " + extra.best()).withStyle(ChatFormatting.GRAY));
        out.add(Component.literal(kind.substring(0, 1).toUpperCase(Locale.ROOT) + kind.substring(1) + " · " + Math.round(damage(s) * w.type.power) + " damage").withStyle(ChatFormatting.GRAY));
        Tips.here(out, "weapon", s);
        Tips.wrap(out, w.type.text(), 0xA8A8A8);
        Tips.wrap(out, text, bright);
        // The client puts the player's own key here.
        out.add(Component.literal("Skill: [").append(Component.keybind(KEY)).append("], again after " + Math.round(cooldown / 20f) + " seconds").withStyle(x -> x.withColor(extra.color())));
    }

    /** The first time somebody gets it. */
    void reveal(ServerPlayer p, Weapon w) {
        Fx.sound(p.level(), p.position(), Sounds.get("sfx.relic"), 1, 1);
        Strike.puff(p, p.position().add(0, 1, 0), ParticleTypes.TOTEM_OF_UNDYING, 50, .5, .4);
        Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 6, bright, 20);
        Vis.pillar(p.serverLevel(), p.position(), 1.2f, 14, bright, 40);
        p.sendSystemMessage(Component.literal("You got ").append(new ItemStack(w).getDisplayName()).append(", a special weapon."));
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
