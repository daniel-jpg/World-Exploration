package core;

import edu.princeton.cs.algs4.StdDraw;
import tileengine.TERenderer;
import tileengine.TETile;
import tileengine.Tileset;
import utils.Utils;

import java.awt.*;
import java.util.Random;

public class GameEngine {
    private static final int WIDTH = 80;
    private static final int HEIGHT = 45;

    // scenes
    private enum Scene { MENU, SEED_ENTRY, WORLD }

    private Scene scene = Scene.MENU;
    private final TERenderer ter = new TERenderer();


    private TETile[][] world;
    private int avatarX, avatarY;
    private long seed;
    private Random rng;
    private int keysHeld;

    private final SaveManager save = new SaveManager();

    private static final int LOS_RADIUS = 4;

    private boolean losEnabled = false;
    private int coinsLeft;
    public int getCoinsLeft() {
        return coinsLeft;
    }

    private TETile tileUnderAvatar;
    public TETile getTileUnderAvatar() {
        return tileUnderAvatar;
    }


    public void start() {
        ter.initialize(WIDTH, HEIGHT);
        /*
        With a single buffer we will draw directly to the buffer that is currently being read from and displayed.
        Double buffering allows us to draw an entire frame to a separate buffer, before it is displayed.
         */
        StdDraw.enableDoubleBuffering();
        gameLoop();
    }

    private void gameLoop() {
        StringBuilder seedBuilder = new StringBuilder();
        while (true) {
            // render based on current scene
            if (scene == Scene.MENU) {
                renderMenu();
            } else if (scene == Scene.SEED_ENTRY) {
                renderSeedEntry(seedBuilder.toString());
            } else if (scene == Scene.WORLD) {
                renderWorld();
            }

            StdDraw.show();
            StdDraw.pause(16);  // pauses for smoother animation (can see avatar going from one tile to another) also
            // not to over exhaust CPU

            if (!StdDraw.hasNextKeyTyped()) { // allows for checking to see if the user has typed the next key w/o
                // blocking the animation thread
                continue;
            }
            char c = Character.toUpperCase(StdDraw.nextKeyTyped());

            // handle current input based on the current scene
            if (scene == Scene.MENU) {
                handleMenuKey(c);
            } else if (scene == Scene.SEED_ENTRY) {
                handleSeedKey(c, seedBuilder);
            } else if (scene == Scene.WORLD) {
                handleWorldKey(c);
            }
        }
    }

    // menu handlers
    private void renderMenu() {
        StdDraw.clear(Color.BLACK);
        StdDraw.setPenColor(Color.WHITE);
        StdDraw.text(WIDTH / 2.0, HEIGHT * 0.7, "CS 61B: BYOW");
        StdDraw.text(WIDTH / 2.0, HEIGHT * 0.55, "(N)ew Game");
        StdDraw.text(WIDTH / 2.0, HEIGHT * 0.5, "(L)oad Game");
        StdDraw.text(WIDTH / 2.0, HEIGHT * 0.45, "(Q)uit");
    }

    private void handleMenuKey(char c) {
        if (c == 'N') {
            scene = Scene.SEED_ENTRY;
        } else if (c == 'L') {
            if (save.exists() && save.load(this)) {
                scene = Scene.WORLD;
            }
        } else if (c == 'Q') {
            System.exit(0);
        }
    }


    // seed entry handlers
    private void renderSeedEntry(String current) {
        StdDraw.clear(Color.BLACK);
        StdDraw.setPenColor(Color.WHITE);
        StdDraw.text(WIDTH / 2.0, HEIGHT / 2.0,
                "Enter Seed: " + current + "  (Press S to start)");
    }

    private void handleSeedKey(char c, StringBuilder sb) {
        if (c >= '0' && c <= '9') {
            sb.append(c);
        } else if (c == 'S' && sb.length() > 0) {
            seed = Long.parseLong(sb.toString());
            buildNewWorld();
            scene = Scene.WORLD;
        } else if (c == 'Q') {
            scene = Scene.MENU;
            sb.setLength(0);
        }
    }

    // world mode methods
    private void buildNewWorld() {
        rng = new Random(seed);
        WorldBuilder builder = new WorldBuilder(WIDTH, HEIGHT, rng);
        WorldBuilder.Result res = builder.build();
        world = res.getWorld();
        Utils.Point spawn = res.getSpawn();
        coinsLeft = res.getCoinCount();
        avatarX = spawn.x();
        avatarY = spawn.y();
        tileUnderAvatar = Tileset.FLOOR;
        keysHeld = 0;
    }


    private void renderWorld() {
        if (!losEnabled) {
            ter.renderFrame(world);
        } else {
            TETile[][] view = TETile.copyOf(world);
            for (int x = 0; x < WIDTH; x++) {
                for (int y = 0; y < HEIGHT; y++) {
                    double dx = x - avatarX;
                    double dy = y - avatarY;
                    if (Math.hypot(dx, dy) > LOS_RADIUS) {
                        view[x][y] = Tileset.NOTHING;
                    }
                }
            }
            ter.renderFrame(view);
        }
        renderHUD();
    }


    private void renderHUD() {
        // draw text in top left
        StdDraw.setPenColor(Color.BLACK);
        StdDraw.filledRectangle(5, HEIGHT - 0.5, 10, 0.5);
        StdDraw.setPenColor(Color.WHITE);
        int mx = (int) StdDraw.mouseX();
        int my = (int) StdDraw.mouseY();
        String desc;
        if (mx >= 0 && mx < WIDTH && my >= 0 && my < HEIGHT) {
            desc = world[mx][my].description();
        } else {
            desc = "out of bounds";
        }
        // update hud
        StdDraw.textLeft(0.5, HEIGHT - 0.5, desc + " | keys: " + keysHeld + " | coins remaining: "
                + coinsLeft + " | seed: " + getSeed());
    }

    private void handleWorldKey(char c) {
        // toggling line of sight
        if (c == 'R') {
            losEnabled = !losEnabled;
        }
        if (c == ':') {
            // wait for next char to see if its 'q'
            while (!StdDraw.hasNextKeyTyped()) {
                StdDraw.pause(10);
            }
            char nxt = Character.toUpperCase(StdDraw.nextKeyTyped());
            if (nxt == 'Q') {
                save.save(this);
                System.exit(0);
            }
            return;
        }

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
            return; // ignore other keys
        }
        tryMove(avatarX + dx, avatarY + dy);
    }

    private void tryMove(int nx, int ny) {
        if (nx < 0 || nx >= WIDTH || ny < 0 || ny >= HEIGHT) {
            return;
        }
        if (world[nx][ny] == Tileset.FLOOR) {
            moveAvatar(nx, ny);
        } else if (world[nx][ny] == Tileset.KEY) {
            keysHeld++;
            world[nx][ny] = Tileset.FLOOR;
            moveAvatar(nx, ny);
        } else if (world[nx][ny] == Tileset.LOCKED_DOOR && keysHeld > 0) {
            keysHeld--;
            world[nx][ny] = Tileset.UNLOCKED_DOOR;
            moveAvatar(nx, ny);
        } else if (world[nx][ny] == Tileset.UNLOCKED_DOOR) {
            moveAvatar(nx, ny);
        } else if (world[nx][ny] == Tileset.COIN) {
            coinsLeft--;
            world[nx][ny] = Tileset.FLOOR;
            moveAvatar(nx, ny);
            if (coinsLeft == 0) { // if all collected, send back to main menu
                scene = Scene.MENU;
            }
        }
    }

    private void moveAvatar(int x, int y) {
        // put back whatever was under the avatar at the old spot
        world[avatarX][avatarY] = tileUnderAvatar;

        // remember what’s at the destination before we step on it
        tileUnderAvatar = world[x][y];

        // move avatar
        avatarX = x;
        avatarY = y;
        world[avatarX][avatarY] = Tileset.AVATAR;
    }


    // getters for SaveManager
    public TETile[][] getWorld() {
        return world;
    }

    public int getAvatarX() {
        return avatarX;
    }

    public int getAvatarY() {
        return avatarY;
    }

    public long getSeed() {
        return seed;
    }

    public Random getRng() {
        return rng;
    }

    public int getKeysHeld() {
        return keysHeld;
    }

    public void restore(TETile[][] w, int ax, int ay, long s, long rngState, int keys, int coins, TETile under) {
        world = w;
        avatarX = ax;
        avatarY = ay;
        seed = s;
        rng = new Random();
        rng.setSeed(rngState);
        keysHeld = keys;
        coinsLeft = coins;
        tileUnderAvatar = under;
        scene = Scene.WORLD;
    }
}
