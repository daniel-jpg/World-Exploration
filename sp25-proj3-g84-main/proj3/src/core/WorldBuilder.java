package core;

import tileengine.TETile;
import tileengine.Tileset;
import utils.Utils;

import java.util.*;

public class WorldBuilder {
    private final int W, H;
    private final Random rng;
    private final TETile[][] world;
    private final List<Room> rooms = new ArrayList<>();
    private int coinsPlaced = 0;

    public WorldBuilder(int width, int height, Random rng) {
        this.W = width;
        this.H = height;
        this.rng = rng;
        world = new TETile[W][H];
        for (int x = 0; x < W; x++) {
            Arrays.fill(world[x], Tileset.NOTHING);
        }
    }

    public Result build() {
        carveRooms();
        carveHallways();
        placeWalls();
        Utils.Point spawn = placeAvatar();
        placeDoorsKeysAndCoins(spawn);
        return new Result(world, spawn, coinsPlaced);
    }


    // place rooms
    private void carveRooms() {
        int attempts = 0;
        while (emptyRatio() > 0.7 && attempts < 10000) { // once you find a world with less than 70% empty,
            // use it (70% b/c hallways have not been placed, they will use ~20%)
            int w = Utils.uniform(rng, 4, 10);
            int h = Utils.uniform(rng, 4, 8);
            int x = Utils.uniform(rng, 1, W - w - 1);
            int y = Utils.uniform(rng, 1, H - h - 1);
            Room r = new Room(x, y, w, h);
            boolean overlaps = false;
            for (int i = 0; i < rooms.size(); i++) {
                Room other = rooms.get(i);
                if (r.intersectsPadded(other)) {
                    overlaps = true;
                    break;
                }
            }
            if (!overlaps) {
                rooms.add(r);
                for (int i = x; i < x + w; i++) {
                    for (int j = y; j < y + h; j++) {
                        world[i][j] = Tileset.FLOOR;
                    }
                }
            }
            attempts++;
        }
    }

    // hallways
    private void carveHallways() {
        int n = rooms.size();
        List<Edge> edges = new ArrayList<Edge>();
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                int weight = rooms.get(i).center().manhattan(rooms.get(j).center());
                edges.add(new Edge(i, j, weight));
            }
        }


        // sort edges using a comparator
        Collections.sort(edges, new EdgeComparator());
        WQUPC uf = new WQUPC(n);
        for (Edge e : edges) {
            if (!uf.connected(e.getU(), e.getV())) {
                // connects 2 rooms via L hallway
                uf.union(e.getU(), e.getV());
                carveLCorridor(rooms.get(e.getU()).center(), rooms.get(e.getV()).center());
            }
        }
    }

    // carve L hallways (requirement from 3A spec)
    /*
    #4 Your world generator must be capable of generating hallways that include turns (or equivalently, straight
    hallways  that intersect). Random worlds should generate a turning hallway with high frequency,
    in that a majority of worlds should have a turning hallway.
    */
    private void carveLCorridor(Utils.Point a, Utils.Point b) {
        boolean horizFirst = rng.nextBoolean();
        if (horizFirst) {
            carveLine(a.x(), a.y(), b.x(), a.y());
            carveLine(b.x(), a.y(), b.x(), b.y());
        } else {
            carveLine(a.x(), a.y(), a.x(), b.y());
            carveLine(a.x(), b.y(), b.x(), b.y());
        }
    }


    private void carveLine(int x1, int y1, int x2, int y2) {
        // step directions
        int dx = Integer.compare(x2, x1);
        int dy = Integer.compare(y2, y1);

        // start position
        int x = x1, y = y1;

        // carve until endpoint is reached
        while (x != x2 || y != y2) {
            world[x][y] = Tileset.FLOOR;
            x += dx;
            y += dy;
        }

        // carve final point
        world[x2][y2] = Tileset.FLOOR;
    }

    // wall placement, if floor tile's neighbor is NOTHING, then make it WALL
    private void placeWalls() {
        for (int x = 1; x < W - 1; x++) {
            for (int y = 1; y < H - 1; y++) {
                if (world[x][y] == Tileset.FLOOR) {
                    for (int[] d : Utils.DIRS4) {
                        int nx = x + d[0], ny = y + d[1];
                        if (world[nx][ny] == Tileset.NOTHING) {
                            world[nx][ny] = Tileset.WALL;
                        }
                    }
                }
            }
        }
    }

    // avatar placement
    private Utils.Point placeAvatar() {
        if (rooms.isEmpty()) {
            return null;
        }
        Room first = rooms.getFirst();
        for (int i = 1; i < rooms.size(); i++) {
            Room r = rooms.get(i);
            if (r.getX() < first.getY()) {
                first = r;
            }
        }
        Utils.Point p = first.bottomLeft();
        world[p.x()][p.y()] = Tileset.AVATAR;
        return p;
    }


    private void placeDoorsKeysAndCoins(Utils.Point spawn) {
        // gather all floor tiles in a room (corridor floors)
        List<Utils.Point> corridorFloors = new ArrayList<>();
        for (int x = 0; x < W; x++) {
            for (int y = 0; y < H; y++) {
                if (world[x][y] == Tileset.FLOOR && !inAnyRoom(x, y)) {
                    corridorFloors.add(new Utils.Point(x, y));
                }
            }
        }

        // locked doors placement
        Collections.shuffle(corridorFloors, rng);
        int doorCount = Math.min(3, corridorFloors.size());
        for (int i = 0; i < doorCount; i++) {
            Utils.Point p = corridorFloors.get(i);
            world[p.x()][p.y()] = Tileset.LOCKED_DOOR;
        }

        // key placement, close to spawn so that keys don't end up behind locked doors and become impossible to get to
        sortRoomsByDistanceAscending(spawn);
        for (int i = 0; i < doorCount + 1; i++) {
            Room r = rooms.get(i % rooms.size());
            Utils.Point keyPoint = r.randomInterior(rng);
            world[keyPoint.x()][keyPoint.y()] = Tileset.KEY;
        }

        // coins placement
        int target = Math.max(5, rooms.size() / 2);
        List<Room> shuffledRooms = new ArrayList<>(rooms);
        Collections.shuffle(shuffledRooms, rng);
        for (Room r : shuffledRooms) {
            if (coinsPlaced >= target) {
                break;
            }
            Utils.Point coinPoint = r.randomInterior(rng);
            if (world[coinPoint.x()][coinPoint.y()] == Tileset.FLOOR) {
                world[coinPoint.x()][coinPoint.y()] = Tileset.COIN;
                coinsPlaced++;
            }
        }
    }

    // check if point (x,y) is in a room
    private boolean inAnyRoom(int x, int y) {
        for (int i = 0; i < rooms.size(); i++) {
            Room r = rooms.get(i);
            if (r.contains(x, y)) {
                return true;
            }
        }
        return false;
    }


    // helper methods
    // Using WQUPC from https://algs4.cs.princeton.edu/15uf/WeightedQuickUnionPathCompressionUF.java.html, but for
    // some reason, import is not working.
    private static class WQUPC {
        int[] parent, size;
        int count;
        public WQUPC(int n) {
            count = n;
            parent = new int[n];
            size = new int[n];
            for (int i = 0; i < n; i++) {
                parent[i] = i;
            }
            Arrays.fill(size, 1);
        }

        public int count() {
            return count;
        }

        // using recursion instead of while loop in original
        public int find(int p) {
            if (parent[p] == p) {
                return p;
            } else {
                parent[p] = find(parent[p]);
                return parent[p];
            }
        }

        public boolean connected(int p, int q) {
            return find(p) == find(q);
        }

        public void union(int p, int q) {
            int rootP = find(p);
            int rootQ = find(q);
            if (rootP == rootQ) {
                return;
            }

            // make smaller root point to larger one
            if (size[rootP] < size[rootQ]) {
                parent[rootP] = rootQ;
                size[rootQ] += size[rootP];
            }
            else {
                parent[rootQ] = rootP;
                size[rootP] += size[rootQ];
            }
            count--;
        }
    }



    public static class Result {
        private TETile[][] world;
        private Utils.Point spawn;
        private int coinCount;

        public Result(TETile[][] world, Utils.Point spawn, int coinCount) {
            this.world = world;
            this.spawn = spawn;
            this.coinCount = coinCount;
        }
        public int getCoinCount() {
            return coinCount;
        }

        public TETile[][] getWorld() {
            return world;
        }

        public Utils.Point getSpawn() {
            return spawn;
        }
    }




    private static class Edge {
        private int u;
        private int v;
        private int w;

        public Edge(int u, int v, int w) {
            this.u = u;
            this.v = v;
            this.w = w;
        }

        public int getU() {
            return u;
        }

        public int getV() {
            return v;
        }

        public int getW() {
            return w;
        }
    }





    // comparator used for the sorting edges
    private static class EdgeComparator implements Comparator<Edge> {
        public int compare(Edge e1, Edge e2) {
            return e1.getW() - e2.getW();
        }
    }

    // insertion sort helper for rooms in ascending order by the distance from spawn.
    private void sortRoomsByDistanceAscending(Utils.Point spawn) {
        for (int i = 1; i < rooms.size(); i++) {
            Room key = rooms.get(i);
            int j = i - 1;
            while (j >= 0 && (rooms.get(j).center().manhattan(spawn) > key.center().manhattan(spawn))) {
                rooms.set(j + 1, rooms.get(j));
                j--;
            }
            rooms.set(j + 1, key);
        }
    }

    // [# of NOTHING tiles]/[total_tiles]
    private double emptyRatio() {
        int count = 0;
        for (int x = 0; x < W; x++) {
            for (int y = 0; y < H; y++) {
                if (world[x][y] == Tileset.NOTHING) {
                    count++;
                }
            }
        }
        return count / (double) (W * H);
    }
}
