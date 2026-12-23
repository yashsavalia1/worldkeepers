package dev.worldkeepers.client.ui;

import dev.worldkeepers.client.Paper;
import dev.worldkeepers.client.mob.Screenplay;
import dev.worldkeepers.client.combat.CombatClient;
import dev.worldkeepers.client.ride.RideClient;
import dev.worldkeepers.client.story.StoryClient;
import dev.worldkeepers.combat.Relic;
import dev.worldkeepers.combat.Type;
import dev.worldkeepers.combat.Weapon;
import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Keeper;
import dev.worldkeepers.core.Sounds;
import dev.worldkeepers.mob.WkMob;
import dev.worldkeepers.mob.WkNpc;
import dev.worldkeepers.skills.Tree;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Small notes that come when they are needed, each of them once. [Words in brackets] are drawn as keys. */
final class Hints {
    private record Hint(String id, Predicate<Minecraft> when, String text) {}

    /** These help in a fight. All others wait until it is over. */
    private static final Set<String> FIGHT = Set.of("danger", "dodge", "heavy", "parry", "charge", "relic", "health");

    private static final int LIFE = 170, GAP = 160;
    private static final List<Hint> ALL = new ArrayList<>();
    private static String showing = "";
    private static int age, rest, played, sprinted, sinceDeath = -1;
    private static boolean dead;

    private Hints() {}

    static void init() {
        add("talk", mc -> met() == 0 && near(mc, 6, e -> e instanceof WkNpc), "[%use] Talk to somebody. A gold sign means your quest needs them, a blue one that they have something for you.");
        add("now", mc -> played > 500 && UiClient.tracked() != null, "[%now] What now? Shows the next step and lights the way.");
        add("danger", mc -> near(mc, 11, e -> e instanceof WkMob m && !(e instanceof WkNpc) && Content.str(m.json(), "mood", "hostile").equals("hostile")), "Coloured ground means: be somewhere else when it turns white.");
        add("dodge", mc -> UiOptions.now.told.contains("danger") && near(mc, 9, e -> e instanceof WkMob m && !(e instanceof WkNpc) && Content.str(m.json(), "mood", "hostile").equals("hostile")), "[%dodge] Roll out of the way. Tapping A, S or D twice does it too.");
        add("heavy", mc -> weapon(mc) != null && weapon(mc).type != Type.BOW && weapon(mc).type != Type.STAFF && CombatClient.step == 1, "[%attack] Every third hit in a row is the heavy one.");
        add("parry", mc -> weapon(mc) != null && List.of(Type.SWORD, Type.HAMMER, Type.SHIELD).contains(weapon(mc).type) && mc.player.hurtTime > 0, "[%use] Guard at the very last moment. That is a parry, and it hurts them.");
        add("charge", mc -> weapon(mc) != null && weapon(mc).type == Type.GREATSWORD, "[%use] Hold it to wind up. Let go when the bar is white.");
        add("relic", mc -> weapon(mc) != null && weapon(mc).family instanceof Relic, "[%relic] A relic. There is only one, and it can do something no other weapon can.");
        add("forge", mc -> block(mc, "worldkeepers:forge", 5), "[%use] The forge makes weapons and armour, and makes yours better.");
        add("grave", mc -> sinceDeath > 40 && sinceDeath < 1200, "Everything you carried lies in a grave where you fell. Walk back and click it.");
        add("journal", mc -> played > 2400 && Keeper.local.getCompound("ui_seen").size() >= 3, "[%journal] The journal keeps a page for everything you meet.");
        add("map", mc -> Keeper.local.getCompound("ui_found").size() >= 2, "[%map] The map draws itself while you walk. Right click sets a pin.");
        add("points", mc -> Tree.of(Keeper.local) != null && Tree.free(Keeper.local) > 0, "[%plan] You have a point to spend.");
        add("techniques", mc -> Keeper.local.getCompound("bar").size() > 0, "[%skill1] [%skill2] [%skill3] [%skill4] Your techniques. Each has its own rest.");
        add("ability", mc -> !Keeper.local.getString("ability").isEmpty(), "[%ability] What a world taught you works everywhere. Hold it to choose another.");
        add("stone", mc -> has(mc, "worldkeepers:return_stone"), "The Return Stone takes you home from anywhere. Hold it and press [%use].");
        add("again", mc -> Content.strings(StoryClient.state, "bosses").size() > 0 && block(mc, "worldkeepers:arena_stone", 6), "[%use] The stone shows the same fight again. [%sneak] and [%use] shows it harder, and pays better.");
        add("slide", mc -> sprinted > 1200 && mc.player.isSprinting(), "[%sneak] While you run: slide.");
        add("glider", mc -> ride().getInt("glider") > 0 && mc.player.fallDistance > 3, "[%jump] Press it in the air to open the glider.");
        add("updraft", mc -> RideClient.mode().equals("glide"), "Warm air over fire and lava carries you up.");
        add("hook", mc -> ride().getInt("hook") > 0 && mc.level.canSeeSky(mc.player.blockPosition()), "[%hook] Tap: pull yourself there. Hold: swing.");
        add("mount", mc -> !ride().getCompound("mounts").isEmpty(), "[%mount] Calls your mount, and sends it home again.");
        add("move", mc -> RideClient.mounted(), "[%jump] What your mount does best. [%sneak] gets you off.");
        add("health", mc -> mc.player.getHealth() <= mc.player.getMaxHealth() * .35f && mc.player.getHealth() > 0, "Food heals. So does stepping back for a moment.");
    }

    private static void add(String id, Predicate<Minecraft> when, String text) {
        ALL.add(new Hint(id, when, text));
    }

    static void reset() {
        showing = "";
        age = rest = played = sprinted = 0;
        sinceDeath = -1;
    }

    /** A place where other parts of the client can say something once. */
    static void say(String id, String text) {
        if (UiOptions.now.hints && showing.isEmpty() && UiOptions.now.told.add(id)) start(text);
    }

    private static void start(String text) {
        showing = text;
        age = 0;
        UiOptions.save();
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Sounds.get("sfx.toast"), 1.2f, .35f));
    }

    /** For pictures. */
    static void show(String text) {
        showing = text;
    }

    static void tick(Minecraft mc) {
        played++;
        if (mc.player.isSprinting()) sprinted++;
        if (mc.player.isDeadOrDying()) dead = true;
        else if (dead) {
            dead = false;
            sinceDeath = 0;
        }
        if (sinceDeath >= 0) sinceDeath++;
        if (!showing.isEmpty() && (Next.asked > 0 || Screenplay.rises() > 0)) return;
        if (!showing.isEmpty()) {
            if (++age > LIFE) {
                showing = "";
                rest = GAP;
            }
            return;
        }
        if (rest > 0) rest--;
        if (rest > 0 || played < 100 || played % 10 != 0 || !UiOptions.now.hints || mc.screen != null || Hud.arriving() || Hud.naming() || UiClient.toasts > 0 || Hud.praising() || Next.asked > 0 || mc.player.isSpectator()) return;
        boolean foe = Hud.boss(mc) || near(mc, 14, e -> e instanceof WkMob m && !(e instanceof WkNpc) && Content.str(m.json(), "mood", "hostile").equals("hostile"));
        for (Hint h : ALL) {
            if (UiOptions.now.told.contains(h.id) || foe && !FIGHT.contains(h.id) || !h.when.test(mc)) continue;
            UiOptions.now.told.add(h.id);
            start(h.text);
            return;
        }
    }

    // ---------------------------------------------------------------- when

    private static CompoundTag ride() {
        return Keeper.local.getCompound("ride");
    }

    private static int met() {
        return UiClient.met().size();
    }

    private static boolean near(Minecraft mc, double r, Predicate<net.minecraft.world.entity.LivingEntity> which) {
        return !mc.level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, mc.player.getBoundingBox().inflate(r, r / 2, r), which).isEmpty();
    }

    private static Weapon weapon(Minecraft mc) {
        return mc.player.getMainHandItem().getItem() instanceof Weapon w ? w : null;
    }

    private static boolean has(Minecraft mc, String item) {
        for (var s : mc.player.getInventory().items) if (!s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(item)) return true;
        return false;
    }

    private static boolean block(Minecraft mc, String id, int r) {
        for (BlockPos p : BlockPos.withinManhattan(mc.player.blockPosition(), r, 2, r)) if (BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(p).getBlock()).toString().equals(id)) return true;
        return false;
    }

    // ---------------------------------------------------------------- how it looks

    /** The real binding of a key, however the player has set it. */
    private static String key(Minecraft mc, String name) {
        KeyMapping k = switch (name) {
            case "use" -> mc.options.keyUse;
            case "attack" -> mc.options.keyAttack;
            case "sneak" -> mc.options.keyShift;
            case "jump" -> mc.options.keyJump;
            case "dodge" -> RideClient.DODGE;
            case "hook" -> RideClient.HOOK;
            case "mount" -> RideClient.MOUNT;
            case "now" -> UiClient.NOW;
            case "map" -> UiClient.MAP;
            case "journal" -> UiClient.JOURNAL;
            default -> null;
        };
        if (k == null) for (KeyMapping other : mc.options.keyMappings) if (other.getName().endsWith(switch (name) {
            case "relic" -> "Relic skill";
            case "plan" -> "Character and construction plan";
            case "ability" -> "Travel ability (hold to choose)";
            case "skill1", "skill2", "skill3", "skill4" -> "Technique " + name.charAt(5);
            default -> "?";
        })) k = other;
        if (k == null) return "?";
        String s = k.getTranslatedKeyMessage().getString();
        return s.replace("Right Button", "Right click").replace("Left Button", "Left click");
    }

    /** x, y: top left corner. Returns where the next thing may begin. */
    static boolean showing() {
        return !showing.isEmpty();
    }

    static int render(GuiGraphics g, Minecraft mc, int x, int y, int room) {
        if (showing.isEmpty()) return y;
        return note(g, mc, showing, x, y, room, Mth.clamp(Math.min(age / 6f, (LIFE - age) / 14f), 0, 1));
    }

    private static int note(GuiGraphics g, Minecraft mc, String text, int x, int y, int room, float a) {
        Font font = mc.font;
        List<int[]> at = new ArrayList<>();
        List<String> words = new ArrayList<>();
        int cx = 0, cy = 0, wide = 0;
        for (String word : text.split(" ")) {
            boolean cap = word.startsWith("[%");
            String w = cap ? key(mc, word.substring(2, word.indexOf(']'))) : word;
            int size = font.width(w) + (cap ? 7 : 0);
            if (cx > 0 && cx + size > room) {
                cx = 0;
                cy += 12;
            }
            at.add(new int[]{cx, cy, cap ? 1 : 0});
            words.add(w);
            wide = Math.max(wide, cx + size);
            cx += size + 4;
        }
        x -= Math.round((1 - a) * 12);
        Paper.slip(g, x, y, wide + 14, cy + 20, a * .95f);
        int alpha = Math.max(8, (int) (a * 255)) << 24;
        for (int i = 0; i < words.size(); i++) {
            int wx = x + 7 + at.get(i)[0], wy = y + 6 + at.get(i)[1];
            if (at.get(i)[2] == 1) {
                int kw = font.width(words.get(i)) + 6;
                g.fill(wx, wy - 2, wx + kw, wy + 10, alpha | Paper.BLUE & 0xFFFFFF);
                g.fill(wx + 1, wy - 1, wx + kw - 1, wy + 8, alpha | Paper.WHITE & 0xFFFFFF);
                g.drawString(font, words.get(i), wx + 3, wy, alpha | Paper.BLUE & 0xFFFFFF, false);
            } else g.drawString(font, words.get(i), wx, wy, alpha | Paper.INK & 0xFFFFFF, false);
        }
        return y + cy + 28;
    }
}
