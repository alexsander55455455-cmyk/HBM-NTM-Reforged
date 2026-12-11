package com.hbm.tileentity;

import com.hbm.api.fluidmk2.IFluidPipeSingle;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.lib.DirPos;
import com.hbm.lib.ForgeDirection;
import com.hbm.lib.Library;
import com.hbm.module.portmanager.IPortManager;
import com.hbm.tileentity.TilePort.PortDef;
import com.hbm.tileentity.machine.TileEntityBarrel;
import com.hbm.tileentity.machine.TileEntityChimneyBrick;
import com.hbm.tileentity.network.TileEntityPipeBaseNT;
import com.hbm.uninos.GenNode;
import com.hbm.uninos.NodeNet;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TilePortShapesAndLifecycleTest {

    @BeforeAll
    static void bootstrap() throws Exception {
        Method m = Class.forName("com.hbm.inventory.DataConsumerRecipeTest").getDeclaredMethod("bootstrap");
        m.setAccessible(true);
        m.invoke(null);
    }

    private static int countConnections(PortDef[] defs) {
        int total = 0;
        for (PortDef def : defs) total += def.portConnections.length;
        return total;
    }

    @Test
    void aroundShapeHasOnePortAndSixDirections() {
        PortDef[] defs = TilePortShapes.around(10, 64, -5);
        assertEquals(1, defs.length);
        assertEquals(new BlockPos(10, 64, -5), defs[0].portPositions[0]);
        assertEquals(6, defs[0].portConnections.length);
    }

    @Test
    void mixerShapeShiftsTopPortUpByTwo() {
        PortDef[] defs = TilePortShapes.mixer(10, 64, -5);
        assertEquals(2, defs.length);
        assertEquals(new BlockPos(10, 64, -5), defs[0].portPositions[0]);
        assertEquals(5, defs[0].portConnections.length);
        assertEquals(new BlockPos(10, 66, -5), defs[1].portPositions[0]);
        assertEquals(1, defs[1].portConnections.length);
        assertEquals(Library.POS_Y, defs[1].portConnections[0].getDir());
    }

    @Test
    void horizontalShapeIncludesFourCardinalsAndNegY() {
        PortDef[] defs = TilePortShapes.horizontal(0, 70, 0);
        assertEquals(1, defs.length);
        assertEquals(5, defs[0].portConnections.length);
        Set<ForgeDirection> dirs = new HashSet<>();
        for (DirPos con : defs[0].portConnections) dirs.add(con.getDir());
        assertEquals(new HashSet<>(Arrays.asList(Library.POS_X, Library.NEG_X, Library.POS_Z, Library.NEG_Z, Library.NEG_Y)), dirs);
    }

    @Test
    void fixedMultiblockShapesMatchExactOriginalCounts() {
        assertEquals(8, TilePortShapes.assembler(0, 64, 0).length);
        assertEquals(12, countConnections(TilePortShapes.assembler(0, 64, 0)));
        assertEquals(16, TilePortShapes.purex(0, 64, 0).length);
        assertEquals(20, countConnections(TilePortShapes.purex(0, 64, 0)));
        assertEquals(16, TilePortShapes.comboven(0, 64, 0).length);
        assertEquals(24, countConnections(TilePortShapes.comboven(0, 64, 0)));
        assertEquals(4, TilePortShapes.refinery(0, 64, 0).length);
        assertEquals(8, countConnections(TilePortShapes.refinery(0, 64, 0)));
        assertEquals(4, TilePortShapes.flare(0, 64, 0).length);
        assertEquals(4, countConnections(TilePortShapes.flare(0, 64, 0)));
        assertEquals(4, TilePortShapes.auxTower(0, 64, 0).length);
        assertEquals(4, countConnections(TilePortShapes.auxTower(0, 64, 0)));
        assertEquals(12, TilePortShapes.bigTower(0, 64, 0).length);
        assertEquals(12, countConnections(TilePortShapes.bigTower(0, 64, 0)));
        assertEquals(6, TilePortShapes.liquefactor(0, 64, 0).length);
        assertEquals(6, countConnections(TilePortShapes.liquefactor(0, 64, 0)));
    }

    @Test
    void directionalShapesProduceValidPortsForAllFourFacings() {
        for (int meta : new int[]{12, 13, 14, 15}) {
            PortDef[] solderer = TilePortShapes.solderer(5, 64, -3, meta);
            assertEquals(4, solderer.length);
            assertEquals(8, countConnections(solderer));
            PortDef[] condenser = TilePortShapes.condenser(5, 64, -3, meta);
            assertEquals(6, condenser.length);
            assertEquals(6, countConnections(condenser));
        }
    }

    @Test
    void portDefFromDirPosGroupsSharedPortPositions() {
        DirPos[] cons = new DirPos[]{
                new DirPos(11, 64, 0, Library.POS_X),
                new DirPos(9, 64, 0, Library.NEG_X),
                new DirPos(10, 65, 0, Library.POS_Y),
                new DirPos(10, 63, 0, Library.NEG_Y),
                new DirPos(10, 64, 1, Library.POS_Z),
                new DirPos(10, 64, -1, Library.NEG_Z)
        };
        PortDef[] defs = PortDef.fromDirPos(cons);
        assertEquals(1, defs.length);
        assertEquals(new BlockPos(10, 64, 0), defs[0].portPositions[0]);
        assertEquals(6, defs[0].portConnections.length);
    }

    @Test
    void tilePortOneToManyAndNoneDisabling() {
        PortDef combined = PortDef.combine(TilePortShapes.flare(0, 64, 0));
        TilePort[] ports = TilePort.oneToMany(this, 3, combined);
        assertEquals(3, ports.length);
        for (TilePort port : ports) {
            assertEquals(4, port.positions.length);
            assertEquals(4, port.connections.length);
            assertFalse(port.isEnabled());
            port.setupType(Fluids.NONE.getNetworkProvider());
            assertFalse(port.isEnabled());
            port.setupType(Fluids.WATER.getNetworkProvider());
            assertTrue(port.isEnabled());
            port.disable();
            assertFalse(port.isEnabled());
            port.enable();
            assertTrue(port.isEnabled());
        }
    }

    @Test
    void loadedBaseDestroysRegisteredPortManagersOnUnloadAndInvalidate() {
        final int[] calls = {0};
        TileEntityLoadedBase tile = new TileEntityLoadedBase() {
            {
                registerPortManager(new IPortManager() {
                    @Override
                    public void destroy() {
                        calls[0]++;
                    }
                });
            }
        };
        assertTrue(tile.isLoaded());
        tile.onChunkUnload();
        assertFalse(tile.isLoaded());
        assertEquals(1, calls[0]);
        tile.onLoad();
        assertTrue(tile.isLoaded());
        tile.invalidate();
        assertEquals(2, calls[0]);
    }

    @Test
    void pipeImplementsIFluidPipeSingle() {
        assertTrue(IFluidPipeSingle.class.isAssignableFrom(TileEntityPipeBaseNT.class));
    }

    @Test
    void nodeNetDestroyPreservesLinksAlreadyMovedToAnotherNet() {
        final NodeNet netA = new NodeNet() { @Override public void update() {} };
        final NodeNet netB = new NodeNet() { @Override public void update() {} };
        GenNode node = new GenNode(null, new BlockPos(0, 64, 0));
        netA.links.add(node);
        node.setNet(netB);
        netA.destroy();
        assertSame(netB, node.net);
    }

    @Test
    void barrelModesAndTiltRespectPortTransferContracts() {
        TileEntityBarrel barrel = new TileEntityBarrel(16_000);
        barrel.tankNew.setTankType(Fluids.WATER);
        barrel.tankNew.setFill(4_000);
        barrel.mode = 0;
        assertEquals(12_000, barrel.getDemand(Fluids.WATER, 0));
        assertEquals(1, barrel.getReceivingTanks().length);
        assertEquals(0, barrel.getSendingTanks().length);
        barrel.mode = 1;
        assertEquals(12_000, barrel.getDemand(Fluids.WATER, 0));
        assertEquals(1, barrel.getReceivingTanks().length);
        assertEquals(1, barrel.getSendingTanks().length);
        barrel.mode = 2;
        assertEquals(0, barrel.getDemand(Fluids.WATER, 0));
        assertEquals(0, barrel.getReceivingTanks().length);
        assertEquals(1, barrel.getSendingTanks().length);
        barrel.mode = 3;
        assertEquals(0, barrel.getDemand(Fluids.WATER, 0));
        assertEquals(0, barrel.getReceivingTanks().length);
        assertEquals(0, barrel.getSendingTanks().length);
        barrel.mode = 1;
        barrel.tilted = true;
        assertEquals(0, barrel.getDemand(Fluids.WATER, 0));
        assertEquals(0, barrel.getReceivingTanks().length);
        assertEquals(0, barrel.getSendingTanks().length);
    }

    @Test
    void chimneyInitializesThreeSmokeTanksForAdaptivePorts() {
        TileEntityChimneyBrick chimney = new TileEntityChimneyBrick();
        chimney.setPos(new BlockPos(4, 64, 8));
        assertEquals(3, chimney.tanks.length);
        assertEquals(Fluids.SMOKE, chimney.tanks[0].getTankType());
        assertEquals(Fluids.SMOKE_LEADED, chimney.tanks[1].getTankType());
        assertEquals(Fluids.SMOKE_POISON, chimney.tanks[2].getTankType());
        PortDef[] ports = chimney.getPorts();
        assertEquals(4, ports.length);
    }
}
