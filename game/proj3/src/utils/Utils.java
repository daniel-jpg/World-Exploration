package utils;

import java.util.Random;

public class Utils {
    public static final int[][] DIRS4 = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};


    // not using getRandomInt() b/c we don't want random every time (if it is the same seed, should be same, but in
    // "random order")
    public static int uniform(Random r, int a, int b) {
        return a + r.nextInt(b - a);
    }

    public static class Point {
        private final int x;
        private final int y;

        public Point(int x, int y) {
            this.x = x;
            this.y = y;
        }

        public int x() {
            return x;
        }

        public int y() {
            return y;
        }

        public int manhattan(Point o) {
            return Math.abs(this.x - o.x) + Math.abs(this.y - o.y);
        }

        @Override
        public boolean equals(Object obj) {
            if (this == obj) {
                return true;
            }
            if (!(obj instanceof Point)) {
                return false;
            }
            Point other = (Point) obj;
            return this.x == other.x && this.y == other.y;
        }

        @Override
        public int hashCode() {
            return 31 * x + y;
        }

        @Override
        public String toString() {
            return String.format("Point[x=%d,y=%d]", x, y);
        }
    }
}
