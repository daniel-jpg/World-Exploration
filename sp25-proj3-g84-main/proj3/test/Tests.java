import core.*;
import tileengine.*;
import utils.Utils;

import org.junit.Test;
import org.junit.Before;

import java.io.*;
import java.util.*;

import static org.junit.Assert.*;

public class Tests {
    private static void assertWorldsEqual(TETile[][] a, TETile[][] b) {
        assertNotNull(a);
        assertNotNull(b);
        assertEquals("Width mismatch", a.length, b.length);
        assertEquals("Height mismatch", a[0].length, b[0].length);
        for (int x = 0; x < a.length; x++) {
            for (int y = 0; y < a[0].length; y++) {
                assertEquals("Tile mismatch @(" + x + "," + y + ")", a[x][y], b[x][y]);
            }
        }
    }

    @Test
    public void testUniformRange() {
        Random r = new Random(42);
        for (int i = 0; i < 1000; i++) {
            int v = Utils.uniform(r, 3, 11);
            assertTrue(v >= 3 && v < 11);
        }
    }

    @Test
    public void testManhattan() {
        Utils.Point p = new Utils.Point(1, 2);
        Utils.Point q = new Utils.Point(4, 6);
        assertEquals(7, p.manhattan(q));
    }

    @Test
    public void testRoomContains() {
        Room r = new Room(2, 2, 4, 3); // covers x:[2..5], y:[2..4]
        assertTrue(r.contains(3, 3));
        assertFalse(r.contains(6, 3));
    }


    private static final int W = 60;
    private static final int H = 35;
    private TETile[][] w0;
    private Utils.Point spawn;

    @Before
    public void makeWorld() {
        WorldBuilder.Result res = new WorldBuilder(W, H, new Random(20250416L)).build();
        w0 = res.getWorld();
        spawn = res.getSpawn();
    }

    @Test
    public void testNoBorderFloors() {
        for (int x = 0; x < W; x++) {
            assertNotEquals(Tileset.FLOOR, w0[x][0]);
            assertNotEquals(Tileset.FLOOR, w0[x][H - 1]);
        }
        for (int y = 0; y < H; y++) {
            assertNotEquals(Tileset.FLOOR, w0[0][y]);
            assertNotEquals(Tileset.FLOOR, w0[W - 1][y]);
        }
    }

    private static boolean isWalkable(TETile t) {
        return  t == Tileset.FLOOR
                || t == Tileset.AVATAR
                || t == Tileset.LOCKED_DOOR
                || t == Tileset.UNLOCKED_DOOR
                || t == Tileset.KEY
                || t == Tileset.COIN;
    }

    @Test
    public void testConnectivity() {
        long seed = 20250416L;
        WorldBuilder wb = new WorldBuilder(W, H, new java.util.Random(seed));
        WorldBuilder.Result res = wb.build();

        TETile[][] world = res.getWorld();
        Utils.Point spawn = res.getSpawn();

        // BFS across walkable tiles
        boolean[][] seen = new boolean[W][H];
        Queue<Utils.Point> q = new ArrayDeque<Utils.Point>();

        q.add(spawn);
        seen[spawn.x()][spawn.y()] = true;

        int reached = 0;

        while (!q.isEmpty()) {
            Utils.Point p = q.remove();
            reached++;

            // explore neighbors
            for (int d = 0; d < Utils.DIRS4.length; d++) {
                int nx = p.x() + Utils.DIRS4[d][0];
                int ny = p.y() + Utils.DIRS4[d][1];

                if (nx >= 0 && ny >= 0 && nx < W && ny < H
                        && !seen[nx][ny]
                        && isWalkable(world[nx][ny])) {

                    seen[nx][ny] = true;
                    q.add(new Utils.Point(nx, ny));
                }
            }
        }

        // count every walkable tile in the world
        int walkableCt = 0;
        for (int x = 0; x < W; x++) {
            for (int y = 0; y < H; y++) {
                if (isWalkable(world[x][y])) {
                    walkableCt++;
                }
            }
        }

        assertEquals("Not all walkable tiles are reachable from the spawn tile",
                walkableCt, reached);
    }

    @Test
    public void testSaveLoadRoundTrip() {
        Random rng = new Random(99L);
        WorldBuilder.Result res = new WorldBuilder(25, 20, rng).build();

        GameEngine dummy = new GameEngine();
        dummy.restore(res.getWorld(), 0, 0, 123L, 1L, 0, 0, Tileset.FLOOR);

        SaveManager sm = new SaveManager();
        sm.save(dummy);                // write save.txt

        GameEngine loaded = new GameEngine();
        assertTrue(sm.load(loaded));   // read save.txt

        assertWorldsEqual(dummy.getWorld(), loaded.getWorld());

        new File("save.txt").delete();
    }

    @Test
    public void testSequenceVsSaveLoad() {
        TETile[][] direct = InputSimulator.getWorldFromInput("n123swasdwasd");

        InputSimulator.getWorldFromInput("n123swasd:q");   // create + save
        TETile[][] resumed = InputSimulator.getWorldFromInput("lwasd");

        assertWorldsEqual(direct, resumed);

        new File("save.txt").delete();
    }

    @Test
    public void testSeed999SaveEquivalence() {
        TETile[][] direct = InputSimulator.getWorldFromInput("N999SDDDWWWDDDaaa");

        InputSimulator.getWorldFromInput("N999SDDDWWW:Q"); // save mid‑way
        TETile[][] resumed = InputSimulator.getWorldFromInput("LDDDaaa");

        assertWorldsEqual(direct, resumed);
        new File("save.txt").delete();
    }

    private static class InputSimulator {
        // constants taken from GameEngine
        private static final int WIDTH = 80;
        private static final int HEIGHT = 45;

        // persistent across save‑loads (shares the real save file)
        private static final String SAVE_FILE = "save.txt";


        public static TETile[][] getWorldFromInput(String s) {
            State st = new State();
            int i = 0;
            while (i < s.length()) {
                char c = Character.toUpperCase(s.charAt(i));

                if (st.mode == StateMode.MENU) {
                    if (c == 'N') {
                        st.mode = StateMode.SEED_ENTRY;
                        st.seedBuilder.setLength(0);
                    } else if (c == 'L') {
                        loadState(st);
                        st.mode = StateMode.WORLD;
                    }
                    i++;
                } else if (st.mode == StateMode.SEED_ENTRY) {
                    if (Character.isDigit(c)) {
                        st.seedBuilder.append(c);
                    } else if (c == 'S') {
                        long seed = Long.parseLong(st.seedBuilder.toString());
                        buildWorld(st, seed);
                        st.mode = StateMode.WORLD;
                    }
                    i++;
                } else { // WORLD mode
                    if (c == ':') {
                        // expect next char
                        if (i + 1 < s.length() && Character.toUpperCase(s.charAt(i + 1)) == 'Q') {
                            saveState(st);
                            // stop processing further input (like actual game)
                            break;
                        }
                        i += 2; // skip both ':' and following char
                        continue;
                    } else {
                        performWorldAction(st, c);
                        i++;
                    }
                }
            }
            return st.world;
        }

        // helper types & builders
        private enum StateMode { MENU, SEED_ENTRY, WORLD }
        private static class State {
            StateMode mode = StateMode.MENU;
            StringBuilder seedBuilder = new StringBuilder();
            Random rng;
            TETile[][] world;
            int avatarX;
            int avatarY;
            int keysHeld;
            int coinsLeft;
            TETile tileUnderAvatar = Tileset.FLOOR;
        }

        private static void buildWorld(State st, long seed) {
            st.rng = new Random(seed);
            WorldBuilder.Result res = new WorldBuilder(WIDTH, HEIGHT, st.rng).build();
            st.world = res.getWorld();
            Utils.Point sp = res.getSpawn();
            st.avatarX = sp.x();
            st.avatarY = sp.y();
            st.coinsLeft = res.getCoinCount();
            // avatar already placed by WorldBuilder
        }

        // movement & interactions (mirrors GameEngine.tryMove())
        private static void performWorldAction(State st, char c) {
            int dx = 0, dy = 0;
            if (c == 'W') {
                dy = 1;
            } else if (c == 'S') {
                dy = -1;
            } else if (c == 'A') {
                dx = -1;
            } else if (c == 'D') {
                dx = 1;
            } else {
                return; // ignore other chars
            }

            int nx = st.avatarX + dx;
            int ny = st.avatarY + dy;
            if (nx < 0 || nx >= WIDTH || ny < 0 || ny >= HEIGHT) {
                return;
            }

            TETile dest = st.world[nx][ny];
            if (dest == Tileset.FLOOR || dest == Tileset.UNLOCKED_DOOR) {
                moveAvatar(st, nx, ny);
            } else if (dest == Tileset.KEY) {
                st.keysHeld++;
                st.world[nx][ny] = Tileset.FLOOR;
                moveAvatar(st, nx, ny);
            } else if (dest == Tileset.LOCKED_DOOR && st.keysHeld > 0) {
                st.keysHeld--;
                st.world[nx][ny] = Tileset.UNLOCKED_DOOR;
                moveAvatar(st, nx, ny);
            } else if (dest == Tileset.COIN) {
                st.coinsLeft--;
                st.world[nx][ny] = Tileset.FLOOR;
                moveAvatar(st, nx, ny);
            }
            // ignore walls & other tiles
        }

        private static void moveAvatar(State st, int x, int y) {
            st.world[st.avatarX][st.avatarY] = st.tileUnderAvatar;
            st.tileUnderAvatar = st.world[x][y];
            st.avatarX = x;
            st.avatarY = y;
            st.world[x][y] = Tileset.AVATAR;
        }

        // save / load in same text format used by SaveManager
        private static void saveState(State st) {
            PrintWriter pw = null;
            try {
                pw = new PrintWriter(SAVE_FILE);
                long rngState = st.rng.nextLong();
                pw.println(0L + " " + st.keysHeld + " " + rngState + " "
                        + st.avatarX + " " + st.avatarY + " "
                        + st.coinsLeft + " " + st.tileUnderAvatar.id());
                pw.println(st.world.length + " " + st.world[0].length);
                for (int y = 0; y < st.world[0].length; y++) {
                    for (int x = 0; x < st.world.length; x++) {
                        pw.print(st.world[x][y].id());
                    }
                    pw.println();
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            } finally {
                if (pw != null) {
                    pw.close();
                }
            }
        }

        private static void loadState(State st) {
            BufferedReader br = null;
            try {
                br = new BufferedReader(new FileReader(SAVE_FILE));
                StringTokenizer stringTokenizer = new StringTokenizer(br.readLine());
                long seed = Long.parseLong(stringTokenizer.nextToken());
                st.keysHeld = Integer.parseInt(stringTokenizer.nextToken());
                long rngState = Long.parseLong(stringTokenizer.nextToken());
                st.avatarX = Integer.parseInt(stringTokenizer.nextToken());
                st.avatarY = Integer.parseInt(stringTokenizer.nextToken());
                st.coinsLeft = Integer.parseInt(stringTokenizer.nextToken());
                int underID = Integer.parseInt(stringTokenizer.nextToken());
                st.tileUnderAvatar = Tileset.fromID(underID);

                StringTokenizer dimTok = new StringTokenizer(br.readLine());
                int W = Integer.parseInt(dimTok.nextToken());
                int H = Integer.parseInt(dimTok.nextToken());
                st.world = new TETile[W][H];
                for (int y = 0; y < H; y++) {
                    String line = br.readLine();
                    for (int x = 0; x < W; x++) {
                        int id = line.charAt(x) - '0';
                        st.world[x][y] = Tileset.fromID(id);
                    }
                }
                st.rng = new Random();
                st.rng.setSeed(rngState);
            } catch (IOException e) {
                throw new RuntimeException("Save file missing or corrupt");
            } finally {
                try {
                    if (br != null) {
                        br.close();
                    }
                } catch (IOException e) {
                    // ignore
                }
            }
        }
    }
}
