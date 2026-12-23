package dev.worldkeepers.ride;

import net.minecraft.world.phys.Vec3;

/** The nine animals. Each lives or works in one world, and one person there lets it go. seats are blocks from the feet: x to its left, y up, z forward. */
public enum Kind {
    GOOSE("goose", "firstmark", "The Goose", "Peg Ansel", "keeps geese", "She honked at the Auditor until he went the long way round. No fence of mine is long enough for her. Yours might be.",
            "voice.bird.idle", .62, 1.5f, 3.1f, "Runs over water. Jump honks, and whoever is near thinks twice.", new Vec3(0, 2.1, .1)),
    STOVE("stove", "buried_sun", "The Range", "Oda Brenn", "keeps the west furnace", "It walked after me for a week when ours went cold. It wants to be where somebody is freezing. That is wherever you go next.",
            "sfx.steam", .60, 1.6f, 3.6f, "Jump charges through everybody in the way and sets them alight. Warm air rises from it.", new Vec3(-.1, 2.45, -.4), new Vec3(.1, 2.5, .45)),
    SNAIL("snail", "last_migration", "The House Guest", "Old Perrin", "keeps Lost Property", "A dawdle, handed in with a house on it. Nobody has asked in twelve years. Sign here. You are the only one who ever brought things back.",
            "sfx.creak", .56, 1.6f, 2.5f, "Hold Jump in the air and the awning opens. Cliffs are only slow stairs.", new Vec3(0, 1.0, 1.2), new Vec3(0, 2.6, -.5), new Vec3(0, 2.6, -1.1)),
    BED("bed", "sleeping_kingdom", "The Four-Poster", "Mabel Lamb", "matron of the watch", "Nobody has ever slept in this one. It kicks. You sleep less than anybody I know, so I think you will get on.",
            "voice.wood.idle", .70, 1.6f, 2.9f, "Hold Jump, every bounce goes further. Nobody notices who is under a blanket.", new Vec3(0, 1.45, -.2), new Vec3(0, 1.45, .7)),
    CENTIPEDE("centipede", "bone_orchard", "Hundredweight", "Barley Tunn", "ploughman", "Came up between the beans. Pulls a plough like nothing, then ploughs the wall as well. You were good to my field. Be good to her.",
            "voice.bug.idle", .60, 1.4f, 2.6f, "Walks up walls. Jump lets go. Room for four.", new Vec3(0, 1.35, .85), new Vec3(0, 1.35, 0), new Vec3(0, 1.35, -.75), new Vec3(0, 1.35, -1.5)),
    HARE("hare", "borrowed_moon", "The Tide Hare", "Pim None", "guide, of no district", "Pocket hares stay small because they weigh nothing. Somebody gave this one some weight. It was me. Please take it before Ines counts.",
            "voice.squeak.idle", .62, 1.5f, 2.9f, "Hold Jump, let go: up to twenty blocks high. The landing is noticed.", new Vec3(0, 1.95, .1), new Vec3(0, 2.05, -.6)),
    SEVEN("seven", "seventh_expedition", "Number Seven", "H. Arkell", "of Arkell & Daughters", "I built one for every expedition that came through that door. This is for the seventh. You are late, and so is the bill.",
            "voice.metal.idle", .58, 1.5f, 3f, "Hold Jump: a ball. It gains speed downhill and knows what bowling is.", new Vec3(0, 1.45, 0)),
    MOTH("moth", "false_heaven", "The Choir Moth", "Hopestill Wray", "speaks for the Ringers", "It ate every hymn sheet we had, except one, and that one it hums. It has never been outside. You know outside.",
            "sfx.string", .52, 1.5f, 2.9f, "Jump, and it flies where you look, for twelve seconds. It rests on the ground.", new Vec3(0, 1.6, .15), new Vec3(0, 1.6, -.5)),
    SEAT("seat", "empty_throne", "The Vacant Seat", "Harold Penny", "Relief, retired hurt", "Doctor says I am to sit down. It keeps walking off with me on it. It listens to people who do not want to stay on a chair.",
            "sfx.bell_small", .72, 1.6f, 3.2f, "Hold Jump over nothing: the carpet rolls out and carries you, for five seconds.", new Vec3(0, 1.55, -.05), new Vec3(0, 3, -.75));

    public final String id, world, title, voice, move;
    /** Who trusted the player with it, what that person does, and the note round its neck. */
    public final String keeper, trade, note;
    /** Blocks per tick on flat ground without sprinting. A sprinting player does 0.28. */
    public final double speed;
    public final float width, height;
    public final Vec3[] seats;

    Kind(String id, String world, String title, String keeper, String trade, String note, String voice, double speed, float width, float height, String move, Vec3... seats) {
        this.id = id;
        this.world = world;
        this.title = title;
        this.keeper = keeper;
        this.trade = trade;
        this.note = note;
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

    /** The fact that is known once this animal's world is settled. */
    public String fact() {
        return this == GOOSE ? "overworld:road" : world + ":resolution";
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
