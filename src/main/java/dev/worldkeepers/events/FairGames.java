package dev.worldkeepers.events;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The four games of the Nearly Fair as pure functions of a seed and what the player did. The screen plays them, the server plays them
 * again and believes only itself. Times are milliseconds since the game opened, places are on a board of 300 by 170.
 */
public final class FairGames {
    public static final int DUCKS = 0, BELL = 1, POTS = 2, HATS = 3;
    public static final int W = 300, H = 170;

    private FairGames() {}

    public static boolean won(int game, long seed, int[] in) {
        return switch (game) {
            case DUCKS -> {
                Ducks d = new Ducks(seed);
                for (int i = 0; i + 2 < in.length; i += 3) d.shoot(in[i], in[i + 1], in[i + 2]);
                yield d.score >= Ducks.WIN;
            }
            case BELL -> {
                Bell b = new Bell();
                for (int t : in) b.strike(t);
                yield b.rung >= Bell.WIN;
            }
            case POTS -> {
                Pots p = new Pots(seed);
                boolean all = in.length >= Pots.ROUNDS;
                for (int r = 0; all && r < Pots.ROUNDS; r++) all = in[r] == p.answer(r);
                yield all;
            }
            case HATS -> {
                Hats h = new Hats(seed);
                for (int i = 0; i + 1 < in.length; i += 2) h.fly(in[i], in[i + 1]);
                yield h.standing() == 0;
            }
            default -> false;
        };
    }

    // ------------------------------------------------------------ tin ducks

    /** Ducks on three rails. A cork takes a quarter of a second, so one aims a little ahead. */
    public static final class Ducks {
        public static final int CORKS = 10, TIME = 30000, FLIGHT = 250, RELOAD = 450, WIN = 7;
        public static final int DUCK = 0, GOLD = 1, HEN = 2;
        private static final int LOOP = 360;
        private static final int[] ROW = {36, 76, 116}, SPEED = {38, 58, 92};
        private static final int[][] KINDS = {{DUCK, DUCK, DUCK}, {DUCK, HEN, DUCK}, {DUCK, GOLD, HEN}};
        private final double[] phase = new double[9];
        private final int[] downUntil = new int[9], downAt = new int[9];
        public int score, corks;
        private int last = -RELOAD;

        public Ducks(long seed) {
            Random r = new Random(seed);
            for (int row = 0; row < 3; row++) {
                double start = r.nextDouble() * LOOP;
                for (int i = 0; i < 3; i++) phase[row * 3 + i] = start + i * LOOP / 3.0 + r.nextInt(30);
            }
        }

        public int kind(int i) {
            return KINDS[i / 3][i % 3];
        }

        public double x(int i, double ms) {
            double x = (phase[i] + (i / 3 == 1 ? -1 : 1) * SPEED[i / 3] * ms / 1000) % LOOP;
            return (x < 0 ? x + LOOP : x) - 30;
        }

        public int y(int i) {
            return ROW[i / 3];
        }

        public int half(int i) {
            return kind(i) == GOLD ? 9 : 12;
        }

        public boolean down(int i, int ms) {
            return ms >= downAt[i] && ms < downUntil[i];
        }

        public boolean ready(int ms) {
            return corks < CORKS && ms - last >= RELOAD && ms < TIME;
        }

        /** Which one the cork knocks over, -1 for the wall, -2 if there was no shot. */
        public int shoot(int ms, int x, int y) {
            if (ms < 0 || !ready(ms)) return -2;
            last = ms;
            corks++;
            int at = ms + FLIGHT;
            for (int i = 0; i < 9; i++)
                if (!down(i, at) && Math.abs(x - x(i, at)) <= half(i) && Math.abs(y - y(i)) <= half(i)) {
                    downAt[i] = at;
                    downUntil[i] = at + 3000;
                    score += kind(i) == GOLD ? 3 : kind(i) == HEN ? -2 : 1;
                    return i;
                }
            return -1;
        }
    }

    // ------------------------------------------------------------ the strength bell

    /** A mark runs up and down. Hit when it is at the top, three times, each time faster. */
    public static final class Bell {
        public static final int STRIKES = 3, WIN = 2, FIRST = 800, BREATH = 1200;
        public static final double RINGS = .88;
        private static final int[] PERIOD = {1700, 1400, 1100};
        public int done, rung, start = FIRST;
        public final double[] height = new double[STRIKES];

        public double mark(int ms) {
            if (ms < start || done >= STRIKES) return 0;
            double u = (ms - start) % PERIOD[done] / (double) PERIOD[done];
            return 1 - Math.abs(2 * u - 1);
        }

        /** False while the hammer is still on the way up again. */
        public boolean strike(int ms) {
            if (done >= STRIKES || ms < start) return false;
            double m = mark(ms);
            height[done] = m;
            if (m >= RINGS) rung++;
            done++;
            start = ms + BREATH;
            return true;
        }
    }

    // ------------------------------------------------------------ three teapots

    /** A bean under one of three pots. Watch the swaps. A feint only looks like one. */
    public static final class Pots {
        public static final int ROUNDS = 3, SHOW = 1400;
        private static final int[] SWAPS = {5, 8, 11}, SPEED = {480, 360, 275};

        public record Swap(int a, int b, boolean feint) {}

        private final int[] bean = new int[ROUNDS];
        private final List<List<Swap>> swaps = new ArrayList<>();

        public Pots(long seed) {
            Random r = new Random(seed);
            for (int round = 0; round < ROUNDS; round++) {
                bean[round] = r.nextInt(3);
                List<Swap> all = new ArrayList<>();
                int before = -1;
                while (all.size() < SWAPS[round]) {
                    int skip = r.nextInt(3);
                    if (skip == before) continue;
                    before = skip;
                    all.add(new Swap(skip == 0 ? 1 : 0, skip == 2 ? 1 : 2, r.nextInt(5) == 0));
                }
                swaps.add(all);
            }
        }

        public int bean(int round) {
            return bean[round];
        }

        public List<Swap> swaps(int round) {
            return swaps.get(round);
        }

        public int speed(int round) {
            return SPEED[round];
        }

        /** Where the bean is after the first n swaps. */
        public int after(int round, int n) {
            int at = bean[round];
            for (Swap s : swaps.get(round).subList(0, n)) if (!s.feint) at = at == s.a ? s.b : at == s.b ? s.a : at;
            return at;
        }

        public int answer(int round) {
            return after(round, swaps.get(round).size());
        }
    }

    // ------------------------------------------------------------ the hat throw

    /** Five balls, three hats on poles, and a wind that changes its mind before every throw. */
    public static final class Hats {
        public static final int BALLS = 5, HATS = 3, GROUND = 156, FROM_X = 22, FROM_Y = 128, REACH = 10;
        private static final double PULL = 240;
        public final int[] x = new int[HATS], y = new int[HATS];
        public final boolean[] down = new boolean[HATS];
        private final int[] wind = new int[BALLS];
        public int thrown;

        public Hats(long seed) {
            Random r = new Random(seed);
            for (int i = 0; i < HATS; i++) {
                x[i] = 118 + i * 62 + r.nextInt(36);
                y[i] = 62 + r.nextInt(64);
            }
            for (int i = 0; i < BALLS; i++) wind[i] = (r.nextInt(7) - 3) * 15;
        }

        public int wind() {
            return wind[Math.min(thrown, BALLS - 1)];
        }

        public int standing() {
            int n = 0;
            for (boolean d : down) if (!d) n++;
            return n;
        }

        /** Where a ball is after so many seconds. angle in degrees above level, power 0 to 100. */
        public static double[] at(int angle, int power, int wind, double s) {
            double a = Math.toRadians(Math.clamp(angle, -10, 85)), v = 90 + Math.clamp(power, 0, 100) * 2.4;
            return new double[]{FROM_X + Math.cos(a) * v * s + wind * s * s / 2, FROM_Y - Math.sin(a) * v * s + PULL * s * s / 2};
        }

        public record Flight(double seconds, int hit) {}

        /** Throws one ball: how long it flies and which hat it takes, -1 for none. */
        public Flight fly(int angle, int power) {
            if (thrown >= BALLS || standing() == 0) return new Flight(0, -1);
            int w = wind();
            thrown++;
            for (double s = 0; s < 6; s += .004) {
                double[] p = at(angle, power, w, s);
                for (int i = 0; i < HATS; i++)
                    if (!down[i] && Math.hypot(p[0] - x[i], p[1] - y[i]) < REACH) {
                        down[i] = true;
                        return new Flight(s, i);
                    }
                if (p[1] > GROUND || p[0] > W + 10 || p[0] < -10) return new Flight(s, -1);
            }
            return new Flight(6, -1);
        }
    }
}
