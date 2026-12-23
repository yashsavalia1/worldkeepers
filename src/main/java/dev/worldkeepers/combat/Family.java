package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Fx;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;
import java.util.*;

/** What a weapon of one world does. Every method is a moment in the fight, all on the server, all empty here. */
public abstract class Family {
    public final JsonObject json;
    public final String id, title, text;
    /** The tier its weapons are made at. */
    public final int home;
    public final int bright;
    private final String[] words;
    private final Map<Type, String> does = new EnumMap<>(Type.class);

    protected Family(JsonObject json, String... words) {
        this.json = json;
        this.words = words;
        id = Content.str(json, "id", "worldkeepers:keeper");
        title = Content.str(json, "name", "Keeper");
        text = Content.str(json, "text", "");
        home = id.endsWith(":keeper") ? 0 : Balance.tier(Content.integer(json, "act", 0));
        bright = bright(Content.strings(json, "colors"));
    }

    static Family create(JsonObject json) {
        String id = Content.str(json, "id", "");
        if (json.has("relic")) return new Relic(json);
        return switch (id.substring(id.indexOf(':') + 1)) {
            case "solheart" -> new Solheart(json);
            case "wayfarer" -> new Wayfarer(json);
            case "somnium" -> new Somnium(json);
            case "ossuary" -> new Ossuary(json);
            case "lunaris" -> new Lunaris(json);
            case "vanguard" -> new Vanguard(json);
            case "seraphic" -> new Seraphic(json);
            case "sovereign" -> new Sovereign(json);
            case "paradox" -> new Paradox(json);
            case "genesis" -> new Genesis(json);
            default -> new Plain(json);
        };
    }

    /** The starter weapons. Nothing but good handling. */
    static final class Plain extends Family {
        Plain(JsonObject json) {
            super(json, "WHACK!", "THUD!", "BONK!", "SMACK!");
        }
    }

    private static int bright(List<String> colors) {
        float best = -1;
        int out = 0xE8E4DA;
        for (String c : colors) {
            int rgb = Content.color(c, 0xE8E4DA);
            float[] hsb = Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
            float score = hsb[1] * hsb[2] + hsb[2] * .3f;
            if (score <= best) continue;
            best = score;
            out = Color.HSBtoRGB(hsb[0], hsb[1] * .85f, Math.max(.92f, hsb[2])) & 0xFFFFFF;
        }
        return out;
    }

    protected final void does(Type type, String text) {
        does.put(type, text);
    }

    public final String does(Type type) {
        String own = does.getOrDefault(type, "");
        if (!own.isEmpty()) return own;
        return switch (type) {
            case SCYTHE, GAUNTLETS, FLAIL -> does.getOrDefault(Type.SWORD, "");
            case CANNON -> does.containsKey(Type.BOW) ? "A hot shell counts as a full draw. " + does.get(Type.BOW) : "";
            default -> "";
        };
    }

    String word(RandomSource random) {
        return words[random.nextInt(words.length)];
    }

    ParticleOptions dust() {
        return Strike.dust(bright, 1);
    }

    public float useSpeed(Type type) {
        return switch (type) {
            case SWORD -> .65f;
            case BOW, STAFF, SPELLBOOK, SHIELD, FLAIL -> .55f;
            default -> .45f;
        };
    }

    public String name(ItemStack s, Weapon w) {
        return w.name;
    }

    /** Extra tooltip lines: what is stored, who sits in the seats. */
    public void notes(ItemStack s, Type type, List<String> out) {}

    /** Words under the charge bar. */
    public List<String> hud(ItemStack s, Type type) {
        return List.of();
    }

    /** Three marks instead of a bar. */
    public boolean thirds(Type type) {
        return false;
    }

    // ---- what the weapon stores

    public final int charge(ItemStack s) {
        return s.getOrDefault(CombatSystem.CHARGE, 0);
    }

    final void charge(ItemStack s, int value) {
        value = Math.clamp(value, 0, 100);
        if (value != charge(s)) s.set(CombatSystem.CHARGE, value);
    }

    final List<String> memory(ItemStack s) {
        return new ArrayList<>(s.getOrDefault(CombatSystem.MEMORY, List.of()));
    }

    final void memory(ItemStack s, List<String> list) {
        if (!list.equals(s.getOrDefault(CombatSystem.MEMORY, List.of()))) s.set(CombatSystem.MEMORY, List.copyOf(list));
    }

    /** From Epic on nothing leaks away. */
    final boolean holds(ItemStack s) {
        return CombatSystem.tier(s) >= 3;
    }

    final void cool(Fighter f, ItemStack s, int after, int step) {
        if (!holds(s) && f.now - f.hitAt > after && f.now % 10 == 0 && charge(s) > 0) charge(s, charge(s) - step);
    }

    /** Lets the stored charge go. Legendary also helps friends, Mythic goes all out once per fight, Ascended keeps the charge that time. Returns how much bigger it is. */
    final float spend(ServerPlayer p, ItemStack s) {
        int tier = CombatSystem.tier(s);
        if (tier >= 4) for (ServerPlayer o : Strike.friends(p, p.position(), 9)) {
            o.heal(o == p ? .5f : 2);
            if (o != p) Strike.effect(o, MobEffects.ABSORPTION, 160, 0);
            Strike.puff(p, o.position().add(0, 1, 0), ParticleTypes.HEART, 3, .4, 0);
        }
        boolean great = tier >= 5 && Fighter.of(p).once("great" + id);
        if (great) {
            Strike.say(p, Strike.top(p), ((Weapon) s.getItem()).name.toUpperCase(Locale.ROOT), bright, 1.4f);
            Fx.flash(p, 0x50000000 | bright, 8);
            Fx.shake(p.serverLevel(), p.position(), 16, 1.2f, 12);
            Vis.ring(p.serverLevel(), p.position().add(0, .1, 0), 9, bright, 16);
            Strike.sound(p, p.position(), SoundEvents.TOTEM_USE, .6f, 1.4f);
        }
        if (!great || tier < 6) charge(s, 0);
        return great ? 1.6f : 1;
    }

    // ---- moments

    /** Every tick in the main hand. */
    void tick(Fighter f, ServerPlayer p, ItemStack s, Type t) {}

    /** Before a blade swings. True: the family has done it all. */
    boolean swing(ServerPlayer p, ItemStack s, Type t, int step, boolean heavy) {
        return false;
    }

    /** Returns the damage of a hit by the weapon itself. */
    float hit(ServerPlayer p, ItemStack s, Type t, LivingEntity target, float damage, boolean heavy) {
        return damage;
    }

    void landed(ServerPlayer p, ItemStack s, Type t, LivingEntity target, float damage, boolean heavy) {}

    void kill(ServerPlayer p, ItemStack s, Type t, LivingEntity dead) {}

    /** An arrow or knife just before it flies. */
    void shot(ServerPlayer p, ItemStack s, Type t, Shot shot, boolean full) {}

    /** A bow only plucked. */
    void tap(ServerPlayer p, ItemStack s) {}

    /** A small bolt just before it flies. */
    void bolt(ServerPlayer p, ItemStack s, Shot shot) {}

    /** The big spell. at is where the player points. False: the plain one. */
    boolean cast(ServerPlayer p, ItemStack s, Vec3 at, float full, float dmg) {
        return false;
    }

    /** Daggers, right click. True: instead of the dash. */
    boolean dash(ServerPlayer p, ItemStack s) {
        return false;
    }

    void dashed(ServerPlayer p, ItemStack s, Type t, Vec3 from, Vec3 to, List<LivingEntity> through) {}

    /** After the hammer came down. charge 0 to 100 is what it had stored, already used up. */
    void slam(ServerPlayer p, ItemStack s, Vec3 at, float r, int charge, float dmg) {}

    void guard(ServerPlayer p, ItemStack s, Type t, int ticks) {}

    void unguard(ServerPlayer p, ItemStack s, Type t, int ticks) {}

    void blocked(ServerPlayer p, ItemStack s, Type t, DamageSource source, float stopped) {}

    void parried(ServerPlayer p, ItemStack s, Type t, DamageSource source, float amount) {}

    int parryWindow(ServerPlayer p, ItemStack s, DamageSource source, int ticks) {
        return ticks;
    }

    /** A hit that got through the guard. Returns what is left of it. */
    float hurt(ServerPlayer p, ItemStack s, Type t, DamageSource source, float amount) {
        return amount;
    }

    /** Dresses the new helper of a catalyst. */
    void summon(ServerPlayer p, ItemStack s, Helper h) {
        h.look("mob:worldkeepers:helper_sprite");
        h.flies = true;
        h.range = 9;
        h.shotColor = bright;
        h.tint(bright);
    }

    void order(ServerPlayer p, ItemStack s, Helper h, LivingEntity target) {}

    void dismiss(ServerPlayer p, ItemStack s, Helper h) {
        Strike.say(p, Strike.top(h), "BYE!", bright, .8f);
        h.home();
    }

    void totem(ServerPlayer p, ItemStack s, Helper h) {
        h.shotColor = bright;
    }

    /** This family's nature in small, for the seats of a Genesis weapon. target may be null. */
    void small(ServerPlayer p, Vec3 at, LivingEntity target, float dmg) {
        if (target != null) Strike.hurt(p, target, dmg);
    }
}
