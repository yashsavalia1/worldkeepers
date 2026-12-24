package dev.worldkeepers.ride;

import dev.worldkeepers.core.Content;
import dev.worldkeepers.core.Design;
import net.minecraft.world.phys.Vec3;

import java.util.Arrays;
import java.util.List;

/** The animals one rides. Whoever beats the last boss of a world for the first time gets its animal. seats are blocks from the feet: x to its left, y up, z forward. */
public enum Kind {
    GOOSE("goose", "firstmark", "The Giant Goose", "voice.bird.idle", .62, 1.5f, 3.1f, "It runs over water. Jump makes it honk, and enemies close by stand still for a moment.", new Vec3(0, 2.1, .1)),
    STOVE("stove", "buried_sun", "The Walking Stove", "sfx.steam", .60, 1.6f, 3.6f, "Jump makes it charge: it runs enemies over and sets them on fire.", new Vec3(-.1, 2.45, -.4), new Vec3(.1, 2.5, .45)),
    BED("bed", "sleeping_kingdom", "The Running Bed", "voice.wood.idle", .70, 1.6f, 2.9f, "Hold Jump and it bounces higher every time. Enemies do not notice you on it.", new Vec3(0, 1.45, -.2), new Vec3(0, 1.45, .7)),
    CENTIPEDE("centipede", "bone_orchard", "The Bone Centipede", "voice.bug.idle", .60, 1.4f, 2.6f, "It walks up walls, and four people fit on it. Jump lets go of the wall.", new Vec3(0, 1.35, .85), new Vec3(0, 1.35, 0), new Vec3(0, 1.35, -.75), new Vec3(0, 1.35, -1.5)),
    HARE("hare", "borrowed_moon", "The Moon Hare", "voice.squeak.idle", .62, 1.5f, 2.9f, "Hold Jump and let go: it jumps up to twenty blocks high.", new Vec3(0, 1.95, .1), new Vec3(0, 2.05, -.6)),
    SEVEN("seven", "seventh_expedition", "The Iron Beetle", "voice.metal.idle", .58, 1.5f, 3f, "Hold Jump: it rolls up into a ball and knocks enemies over.", new Vec3(0, 1.45, 0)),
    MOTH("moth", "false_heaven", "The Giant Moth", "sfx.string", .52, 1.5f, 2.9f, "Press Jump and it flies where you look, for twelve seconds.", new Vec3(0, 1.6, .15), new Vec3(0, 1.6, -.5)),
    SEAT("seat", "empty_throne", "The Walking Throne", "sfx.bell_small", .72, 1.6f, 3.2f, "Hold Jump in the air: a carpet rolls out under it and carries you for five seconds.", new Vec3(0, 1.55, -.05), new Vec3(0, 3, -.75)),
    /** Nobody owns one: it comes when the Walker Whistle is blown, see Ride.walker. */
    WALKER("walker", "last_migration", "The Walker", "voice.beast.idle", .80, 1.9f, 2.6f, "Nothing on legs is faster.", new Vec3(0, 2.35, .2), new Vec3(0, 2.35, -.7));

    /** Those one gets once and keeps. */
    public static final List<Kind> KEPT = Arrays.stream(values()).filter(k -> k != WALKER).toList();

    /** move: one sentence about what it can do. */
    public final String id, world, title, voice, move;
    /** Blocks per tick on flat ground without sprinting. A sprinting player does 0.28. */
    public final double speed;
    public final float width, height;
    public final Vec3[] seats;

    Kind(String id, String world, String title, String voice, double speed, float width, float height, String move, Vec3... seats) {
        this.id = id;
        this.world = world;
        this.title = title;
        this.voice = voice;
        this.speed = speed;
        this.width = width;
        this.height = height;
        this.move = move;
        this.seats = seats;
    }

    public static Kind of(String id) {
        for (Kind k : values()) if (k.id.equals(id)) return k;
        return GOOSE;
    }

    /** "Beat The Road Giant in The Overworld for the first time." */
    public String how() {
        String boss = Content.objects(Design.world(world), "places").stream().filter(p -> Content.str(p, "kind", "").equals("boss")).map(p -> Content.str(p, "boss", "")).findFirst().orElse("the last boss");
        return "Beat " + boss + " in " + Content.str(Design.world(world), "name", world) + " for the first time.";
    }

    /** Ticks its move lasts before it has to rest, 0 = no limit. */
    public int breath() {
        return switch (this) {
            case MOTH -> 240;
            case SEAT -> 100;
            default -> 0;
        };
    }
}
