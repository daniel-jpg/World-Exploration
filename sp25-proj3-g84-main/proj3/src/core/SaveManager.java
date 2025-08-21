package core;

import tileengine.TETile;
import tileengine.Tileset;

import java.io.*;
import java.util.StringTokenizer;


public class SaveManager {
    private static final String PATH = "save.txt";

    public void save(GameEngine g) {
        PrintWriter pw = null;
        try {
            pw = new PrintWriter(PATH);
            // write game state seed, keys, rngState, avatarX, avatarY, coinsLeft, tile under avatar.
            // specific variables: seed keys rngState avatarX avatarY coinsLeft
            // seed keys rngState avatarX avatarY coinsLeft underTileID
            pw.println(g.getSeed() + " " + g.getKeysHeld() + " " + g.getRng().nextLong()
                    + " " + g.getAvatarX() + " " + g.getAvatarY()
                    + " " + g.getCoinsLeft()
                    + " " + g.getTileUnderAvatar().id());


            // write world dimensions.
            TETile[][] w = g.getWorld();
            pw.println(w.length + " " + w[0].length);
            // write world tile IDs in row-major order. (complete 1st row before starting next one)
            for (int y = 0; y < w[0].length; y++) {
                for (int x = 0; x < w.length; x++) {
                    pw.print(w[x][y].id());
                }
                pw.println();
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (pw != null) {
                pw.close();
            }
        }
    }

    public boolean load(GameEngine g) {
        BufferedReader br = null;
        try {
            br = new BufferedReader(new FileReader(PATH));
            // read first line containing game state
            StringTokenizer st = new StringTokenizer(br.readLine());
            long seed = Long.parseLong(st.nextToken());
            int keys = Integer.parseInt(st.nextToken());
            long rngState = Long.parseLong(st.nextToken());
            int ax = Integer.parseInt(st.nextToken());
            int ay = Integer.parseInt(st.nextToken());
            int coins = Integer.parseInt(st.nextToken());
            int underID = Integer.parseInt(st.nextToken());
            // read world dimensions.
            st = new StringTokenizer(br.readLine());
            int W = Integer.parseInt(st.nextToken());
            int H = Integer.parseInt(st.nextToken());
            TETile[][] w = new TETile[W][H];
            // read each row of tile IDs
            for (int y = 0; y < H; y++) {
                String line = br.readLine();
                for (int x = 0; x < W; x++) {
                    int id = line.charAt(x) - '0';
                    // tileset.fromID translates the numerical ID into a TETile
                    w[x][y] = Tileset.fromID(id);
                }
            }
            g.restore(w, ax, ay, seed, rngState, keys, coins, Tileset.fromID(underID));
            return true;
        } catch (IOException e) {
            return false;
        } finally {
            if (br != null) {
                try {
                    br.close();
                } catch (IOException e) {
                    // handle closing error if necessary (was happening in beginning, but now this fixed it). probably
                    // won't happen but just in case
                }
            }
        }
    }

    public boolean exists() {
        return new File(PATH).exists();
    }
}
