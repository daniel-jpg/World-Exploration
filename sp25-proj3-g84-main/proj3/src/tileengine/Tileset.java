package tileengine;

import java.awt.Color;

/**
 * Contains constant tile objects, to avoid having to remake the same tiles in different parts of
 * the code.
 *
 * You are free to (and encouraged to) create and add your own tiles to this file. This file will
 * be turned in with the rest of your code.
 *
 * Ex:
 *      world[x][y] = Tileset.FLOOR;
 *
 * The style checker may crash when you try to style check this file due to use of Unicode
 * characters. This is OK.
 */

public class Tileset {
    public static final TETile AVATAR = new TETile('@', Color.white, Color.black, "you", 0);
    public static final TETile WALL = new TETile('#', new Color(216, 128, 128), Color.darkGray,
            "wall", 1);
    public static final TETile FLOOR = new TETile('·', new Color(128, 192, 128), Color.black, "floor", 2);
    public static final TETile NOTHING = new TETile(' ', Color.black, Color.black, "nothing", 3);
    public static final TETile GRASS = new TETile('"', Color.green, Color.black, "grass", 6);
    public static final TETile WATER = new TETile('≈', Color.blue, Color.black, "water", 5);
    public static final TETile FLOWER = new TETile('❀', Color.magenta, Color.pink, "flower", 13);
    public static final TETile LOCKED_DOOR = new TETile('█', Color.orange, Color.black,
            "locked door", 7);
    public static final TETile UNLOCKED_DOOR = new TETile('▢', Color.orange, Color.black,
            "unlocked door", 8);
    public static final TETile SAND = new TETile('▒', Color.yellow, Color.black, "sand", 14);
    public static final TETile MOUNTAIN = new TETile('▲', Color.gray, Color.black, "mountain", 10);
    public static final TETile TREE = new TETile('♠', Color.green, Color.black, "tree", 11);
    public static final TETile CELL = new TETile('█', Color.white, Color.black, "cell", 12);
    public static final TETile KEY = new TETile('k', Color.yellow, Color.black, "key", 9);
    public static final TETile COIN = new TETile('$', Color.GREEN, Color.black,
            "coin", 4);

    public static TETile fromID(int id) {
        if (id == 0) {
            return AVATAR;
        } else if (id == 1) {
            return WALL;
        } else if (id == 2) {
            return FLOOR;
        } else if (id == 3) {
            return NOTHING;
        } else if (id == 4) {
            return COIN;
        } else if (id == 5) {
            return WATER;
        } else if (id == 6) {
            return GRASS;
        } else if (id == 7) {
            return LOCKED_DOOR;
        } else if (id == 8) {
            return UNLOCKED_DOOR;
        } else if (id == 9) {
            return KEY;
        } else if (id == 10) {
            return MOUNTAIN;
        } else if (id == 11) {
            return TREE;
        } else if (id == 12) {
            return CELL;
        } else if (id == 13) {
            return SAND;
        } else if (id == 14) {
            return FLOWER;
        } else {
            return NOTHING;
        }
    }
}
