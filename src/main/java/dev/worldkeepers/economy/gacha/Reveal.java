package dev.worldkeepers.economy.gacha;

import java.util.List;

/** When what happens after the lever, in ticks. The client draws it, the server times what others see and hear by it. Lights: 0 white, 1 green, 2 blue, 3 purple, 4 gold. */
public final class Reveal {
    /** The capsules behind the glass start to whirl, the first one drops, a single one has come to rest. */
    public static final int LEVER = 7, WHIRL = 11, DROP = 24, REST = 42;
    public static final int GOLD = 4;
    /** From rest to the bang, and from the bang to the end, for the big show of each light. */
    private static final int[] BANG = {6, 9, 17, 25, 38}, AFTER = {16, 17, 20, 24, 34};
    /** For all but the last of ten: from one to the next. */
    private static final int[] SHORT = {7, 7, 9, 13, 18};
    /** Between two of ten, until all lie still, and the way of the last one to the middle. */
    private static final int GAP = 2, SETTLE = 16, FRONT = 9;

    private Reveal() {}

    public static int drops(int i) {
        return DROP + i * GAP;
    }

    public static int rests(int i) {
        return drops(i) + REST - DROP;
    }

    /** When the show of capsule i begins. For the last of ten it rolls to the middle first. */
    public static int shows(List<Integer> lights, int i) {
        int n = lights.size(), at = rests(n - 1);
        if (n == 1) return at;
        at += SETTLE - 12;
        for (int j = 0; j < i; j++) at += SHORT[lights.get(j)];
        return i == n - 1 ? at + FRONT : at;
    }

    public static int bangs(List<Integer> lights, int i) {
        return shows(lights, i) + (i == lights.size() - 1 ? BANG[lights.get(i)] : 3);
    }

    public static int end(List<Integer> lights) {
        return bangs(lights, lights.size() - 1) + AFTER[lights.getLast()];
    }

    /** The last one of ten begins to roll. */
    public static int front(List<Integer> lights) {
        return shows(lights, lights.size() - 1) - FRONT;
    }
}
