package core;

import utils.RandomUtils;
import utils.Utils;

import java.util.Random;

public class Room {
    private final int x, y, w, h;
    // x,y is coordinate position of center of room, w=width of room, h=height of room
    public Room(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
    }

    public int getH() {
        return h;
    }

    public int getW() {
        return w;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public boolean intersectsPadded(Room other) {
        return x - 1 < other.x + other.w + 2 && x + w + 2 > other.x - 1
                && y - 1 < other.y + other.h + 2 && y + h + 2 > other.y - 1; // extra padding on 1 side so that more
                // spacing between walls and hallways are more clear. Only add padding on 1 side only.
    }

    public boolean contains(int px, int py) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    public Utils.Point center() {
        return new Utils.Point(x + w / 2, y + h / 2);
    }

    Utils.Point bottomLeft() {
        return new Utils.Point(x, y);
    }

    Utils.Point randomInterior(Random rng) {
        int rx = RandomUtils.uniform(rng, x, x + w);
        int ry = RandomUtils.uniform(rng, y, y + h);
        return new Utils.Point(rx, ry);
    }
}
