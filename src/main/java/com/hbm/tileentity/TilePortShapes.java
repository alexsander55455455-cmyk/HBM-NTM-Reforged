package com.hbm.tileentity;

import com.hbm.lib.ForgeDirection;
import com.hbm.lib.Library;
import com.hbm.tileentity.TilePort.PortDef;

/** Standard machine port shapes, adapted from HbmMods X5846 (hbm). */
public class TilePortShapes {

    /** Single block port with connections in all six directions. */
    public static PortDef[] around(int x, int y, int z) {
        return new PortDef[] {
                PortDef.make(x, y, z, ForgeDirection.VALID_DIRECTIONS)
        };
    }

    /** Like around, but the topmost port is shifted up by two blocks. */
    public static PortDef[] mixer(int x, int y, int z) {
        return new PortDef[] {
                PortDef.make(x, y, z, Library.POS_X, Library.NEG_X, Library.POS_Z, Library.NEG_Z, Library.NEG_Y),
                PortDef.make(x, y + 2, z, Library.POS_Y),
        };
    }

    /** Horizontal compass directions plus NEG_Y (matching X5846 TilePortShapes.horizontal). */
    public static PortDef[] horizontal(int x, int y, int z) {
        return new PortDef[] {
                PortDef.make(x, y, z, Library.POS_X, Library.NEG_X, Library.POS_Z, Library.NEG_Z, Library.NEG_Y),
        };
    }

    /** Assembler-like 8 port with 12 connections. */
    public static PortDef[] assembler(int x, int y, int z) {
        return new PortDef[] {
                PortDef.make(x - 1, y, z - 1, Library.NEG_X, Library.NEG_Z),
                PortDef.make(x, y, z - 1, Library.NEG_Z),
                PortDef.make(x + 1, y, z - 1, Library.POS_X, Library.NEG_Z),
                PortDef.make(x + 1, y, z, Library.POS_X),
                PortDef.make(x + 1, y, z + 1, Library.POS_X, Library.POS_Z),
                PortDef.make(x, y, z + 1, Library.POS_Z),
                PortDef.make(x - 1, y, z + 1, Library.NEG_X, Library.POS_Z),
                PortDef.make(x - 1, y, z, Library.NEG_X),
        };
    }

    /** PUREX-like 16 port perimeter shape. */
    public static PortDef[] purex(int x, int y, int z) {
        return new PortDef[] {
                PortDef.make(x + 2, y, z - 1, Library.POS_X),
                PortDef.make(x + 2, y, z, Library.POS_X),
                PortDef.make(x + 2, y, z + 1, Library.POS_X),
                PortDef.make(x + 2, y, z + 2, Library.POS_X, Library.POS_Z),
                PortDef.make(x + 1, y, z + 2, Library.POS_Z),
                PortDef.make(x, y, z + 2, Library.POS_Z),
                PortDef.make(x - 1, y, z + 2, Library.POS_Z),
                PortDef.make(x - 2, y, z + 2, Library.NEG_X, Library.POS_Z),
                PortDef.make(x - 2, y, z + 1, Library.NEG_X),
                PortDef.make(x - 2, y, z, Library.NEG_X),
                PortDef.make(x - 2, y, z - 1, Library.NEG_X),
                PortDef.make(x - 2, y, z - 2, Library.NEG_X, Library.NEG_Z),
                PortDef.make(x - 1, y, z - 2, Library.NEG_Z),
                PortDef.make(x, y, z - 2, Library.NEG_Z),
                PortDef.make(x + 1, y, z - 2, Library.NEG_Z),
                PortDef.make(x + 2, y, z - 2, Library.POS_X, Library.NEG_Z),
        };
    }

    /** Combination oven-like 16 port with 24 connections. */
    public static PortDef[] comboven(int x, int y, int z) {
        return new PortDef[] {
                PortDef.make(x - 1, y, z - 1, Library.NEG_X, Library.NEG_Z),
                PortDef.make(x, y, z - 1, Library.NEG_Z),
                PortDef.make(x + 1, y, z - 1, Library.POS_X, Library.NEG_Z),
                PortDef.make(x + 1, y, z, Library.POS_X),
                PortDef.make(x + 1, y, z + 1, Library.POS_X, Library.POS_Z),
                PortDef.make(x, y, z + 1, Library.POS_Z),
                PortDef.make(x - 1, y, z + 1, Library.NEG_X, Library.POS_Z),
                PortDef.make(x - 1, y, z, Library.NEG_X),
                PortDef.make(x - 1, y + 1, z - 1, Library.NEG_X, Library.NEG_Z),
                PortDef.make(x, y + 1, z - 1, Library.NEG_Z),
                PortDef.make(x + 1, y + 1, z - 1, Library.POS_X, Library.NEG_Z),
                PortDef.make(x + 1, y + 1, z, Library.POS_X),
                PortDef.make(x + 1, y + 1, z + 1, Library.POS_X, Library.POS_Z),
                PortDef.make(x, y + 1, z + 1, Library.POS_Z),
                PortDef.make(x - 1, y + 1, z + 1, Library.NEG_X, Library.POS_Z),
                PortDef.make(x - 1, y + 1, z, Library.NEG_X),
        };
    }

    /** Refinery-like 4 port with 8 connections. */
    public static PortDef[] refinery(int x, int y, int z) {
        return new PortDef[] {
                PortDef.make(x - 1, y, z - 1, Library.NEG_X, Library.NEG_Z),
                PortDef.make(x + 1, y, z - 1, Library.POS_X, Library.NEG_Z),
                PortDef.make(x + 1, y, z + 1, Library.POS_X, Library.POS_Z),
                PortDef.make(x - 1, y, z + 1, Library.NEG_X, Library.POS_Z),
        };
    }

    /** Flare stack-like 4 port with 4 connections. */
    public static PortDef[] flare(int x, int y, int z) {
        return new PortDef[] {
                PortDef.make(x, y, z - 1, Library.NEG_Z),
                PortDef.make(x + 1, y, z, Library.POS_X),
                PortDef.make(x, y, z + 1, Library.POS_Z),
                PortDef.make(x - 1, y, z, Library.NEG_X),
        };
    }

    /** Solderer-like 4 port with 8 connections. */
    public static PortDef[] solderer(int x, int y, int z, int meta) {
        ForgeDirection dir = ForgeDirection.getOrientation(meta - 10);
        ForgeDirection rot = dir.getRotation(ForgeDirection.UP);

        return new PortDef[] {
                PortDef.make(x, y, z, dir, rot.getOpposite()),
                PortDef.make(x + rot.offsetX, y, z + rot.offsetZ, dir, rot),
                PortDef.make(x - dir.offsetX, y, z - dir.offsetZ, dir.getOpposite(), rot.getOpposite()),
                PortDef.make(x - dir.offsetX + rot.offsetX, y, z - dir.offsetZ + rot.offsetZ, dir.getOpposite(), rot),
        };
    }

    /** Condenser-like 6 port shape. */
    public static PortDef[] condenser(int x, int y, int z, int meta) {
        ForgeDirection dir = ForgeDirection.getOrientation(meta - 10);
        ForgeDirection rot = dir.getRotation(ForgeDirection.UP);

        return new PortDef[] {
                PortDef.make(x + rot.offsetX * 3, y + 1, z + rot.offsetZ * 3, rot),
                PortDef.make(x - rot.offsetX * 3, y + 1, z - rot.offsetZ * 3, rot.getOpposite()),
                PortDef.make(x + dir.offsetX - rot.offsetX, y + 1, z + dir.offsetZ - rot.offsetZ, dir),
                PortDef.make(x + dir.offsetX + rot.offsetX, y + 1, z + dir.offsetZ + rot.offsetZ, dir),
                PortDef.make(x - dir.offsetX - rot.offsetX, y + 1, z - dir.offsetZ - rot.offsetZ, dir.getOpposite()),
                PortDef.make(x - dir.offsetX + rot.offsetX, y + 1, z - dir.offsetZ + rot.offsetZ, dir.getOpposite()),
        };
    }

    /** Auxiliary cooling tower 4 port shape. */
    public static PortDef[] auxTower(int x, int y, int z) {
        return new PortDef[] {
                PortDef.make(x, y, z - 2, Library.NEG_Z),
                PortDef.make(x + 2, y, z, Library.POS_X),
                PortDef.make(x, y, z + 2, Library.POS_Z),
                PortDef.make(x - 2, y, z, Library.NEG_X),
        };
    }

    /** Large cooling tower 12 port shape. */
    public static PortDef[] bigTower(int x, int y, int z) {
        return new PortDef[] {
                PortDef.make(x - 3, y, z - 4, Library.NEG_Z),
                PortDef.make(x, y, z - 4, Library.NEG_Z),
                PortDef.make(x + 3, y, z - 4, Library.NEG_Z),
                PortDef.make(x + 4, y, z - 3, Library.POS_X),
                PortDef.make(x + 4, y, z, Library.POS_X),
                PortDef.make(x + 4, y, z + 3, Library.POS_X),
                PortDef.make(x - 3, y, z + 4, Library.POS_Z),
                PortDef.make(x, y, z + 4, Library.POS_Z),
                PortDef.make(x + 3, y, z + 4, Library.POS_Z),
                PortDef.make(x - 4, y, z - 3, Library.NEG_X),
                PortDef.make(x - 4, y, z, Library.NEG_X),
                PortDef.make(x - 4, y, z + 3, Library.NEG_X),
        };
    }

    /** Six ports, each centered on the face of a 3x3 cube. */
    public static PortDef[] liquefactor(int x, int y, int z) {
        return new PortDef[] {
                PortDef.make(x, y + 3, z, Library.POS_Y),
                PortDef.make(x, y, z, Library.NEG_Y),
                PortDef.make(x + 1, y + 1, z, Library.POS_X),
                PortDef.make(x - 1, y + 1, z, Library.NEG_X),
                PortDef.make(x, y + 1, z + 1, Library.POS_Z),
                PortDef.make(x, y + 1, z - 1, Library.NEG_Z),
        };
    }
}
