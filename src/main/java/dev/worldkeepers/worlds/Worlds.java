package dev.worldkeepers.worlds;

/** One class per world: its rule, its own attacks and uses. They never call each other. */
public final class Worlds {
    private Worlds() {}

    public static void init() {
        Firstmark.init();
        Museum.init();
        Workshop.init();
        BuriedSun.init();
        LastMigration.init();
        SleepingKingdom.init();
        BoneOrchard.init();
        BorrowedMoon.init();
        SeventhExpedition.init();
        FalseHeaven.init();
        EmptyThrone.init();
        NightShift.init();
        Links.init();
    }
}
