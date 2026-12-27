package dev.worldkeepers.combat;

import com.google.gson.JsonObject;
import dev.worldkeepers.core.Balance;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.mob.MobDef;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.awt.Color;
import java.util.*;

/** What a weapon of one world does. Every method is a moment in the fight, all on the server, all empty here. */
public abstract class Family {
    public final JsonObject json;
    public final String id, title, text;
    /** The step of its world, 0 to 6, see Balance. */
    public final int home;
    public final int bright;
    private final String[] words;

    protected Family(JsonObject json, String... words) {
        this.json = json;
        this.words = words;
        id = Content.str(json, "id", "worldkeepers:keeper");
        title = Content.str(json, "name", "Keeper");
        text = Content.str(json, "text", "");
        home = Balance.step(id.substring(0, id.indexOf(':')), Content.integer(json, "act", 0));
        bright = bright(Content.strings(json, "colors"));
    }

    static Family create(JsonObject json) {
        return json.has("relic") ? new Relic(json) : json.has("set") ? new SetFamily(json) : new Plain(json);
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

    // ---- what the weapon stores

    public final int charge(ItemStack s) {
        return s.getOrDefault(CombatSystem.CHARGE, 0);
    }

    final void charge(ItemStack s, int value) {
        value = Math.clamp(value, 0, 100);
        if (value != charge(s)) s.set(CombatSystem.CHARGE, value);
    }

    /** Lets the stored charge go. */
    final void spend(ItemStack s) {
        charge(s, 0);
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

    /** A small bolt just before it flies. */
    void bolt(ServerPlayer p, ItemStack s, Shot shot) {}

    /** The big spell. at is where the player points. False: the plain one. */
    boolean cast(ServerPlayer p, ItemStack s, Vec3 at, float full, float dmg) {
        return false;
    }

    /** After the hammer came down. charge 0 to 100 is what it had stored, already used up. */
    void slam(ServerPlayer p, ItemStack s, Vec3 at, float r, int charge, float dmg) {}

    void parried(ServerPlayer p, ItemStack s, Type t, DamageSource source, float amount) {}

    /** A hit that got through the guard. Returns what is left of it. */
    float hurt(ServerPlayer p, ItemStack s, Type t, DamageSource source, float amount) {
        return amount;
    }

    /** Dresses the new helper of a catalyst. */
    void summon(ServerPlayer p, ItemStack s, Helper h) {
        String pet = body("pet_");
        h.look("mob:" + pet);
        h.flies = !MobDef.of(pet).move.equals("walk");
        h.level(Sets.level(s));
        h.range = 9;
        h.shotColor = bright;
    }

    /** What this world calls. Weapons from nowhere in particular take the one of the first world. */
    private String body(String kind) {
        String own = "worldkeepers:" + kind + id.substring(0, id.indexOf(':'));
        return Content.get("mobs", own) == null ? "worldkeepers:" + kind + "firstmark" : own;
    }

    void dismiss(ServerPlayer p, ItemStack s, Helper h) {
        Strike.say(p, Strike.top(h), "BYE!", bright, .8f);
        h.home();
    }

    void totem(ServerPlayer p, ItemStack s, Helper h) {
        h.look("mob:" + body("totem_"));
        h.tint(-1);
        h.level(Sets.level(s));
        h.shotColor = bright;
    }
}
