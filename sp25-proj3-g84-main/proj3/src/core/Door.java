package core;

import utils.Utils;

public class Door {
    private final Utils.Point pos;
    private boolean locked;
    public Door(Utils.Point p, boolean locked) {
        this.pos = p;
        this.locked = locked;
    }
}
