package com.hbm.inventory;

import com.hbm.tileentity.machine.TileEntityWatz;
import li.cil.oc.api.machine.Arguments;
import li.cil.oc.api.machine.Context;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import static org.junit.jupiter.api.Assertions.*;

class WatzTelemetryReadOnlyTest {
    @BeforeAll static void bootstrap() throws Exception { DataConsumerRecipeTest.bootstrap(); }

    private static Object[] callback(TileEntityWatz machine, String name) throws Exception {
        return (Object[]) TileEntityWatz.class.getMethod(name, Context.class, Arguments.class).invoke(machine, null, null);
    }
    private static Object[] invoke(TileEntityWatz machine, String method) throws Exception {
        Method invoke = TileEntityWatz.class.getMethod("invoke", String.class, Context.class, Arguments.class);
        try { return (Object[]) invoke.invoke(machine, method, null, null); }
        catch (InvocationTargetException e) { throw (Exception) e.getCause(); }
    }
    private static void setDisplayNumber(TileEntityWatz machine, String field, double value) throws Exception {
        Field f = TileEntityWatz.class.getDeclaredField(field); f.setAccessible(true); f.setDouble(machine, value);
    }
    @Test void exposesExpectedReadOnlyMethodsAndRejectsUnknownNames() throws Exception {
        TileEntityWatz machine = new TileEntityWatz();
        Object result = TileEntityWatz.class.getMethod("getComponentName").invoke(machine);
        assertEquals("watz_reactor", result);
        String[] names = (String[]) TileEntityWatz.class.getMethod("methods").invoke(machine);
        assertArrayEquals(new String[]{"getComponentName","getHeat","getFlux","getCoolantInfo","getWasteInfo","isOn","getInfo"}, names);
        assertArrayEquals(new Object[]{"watz_reactor"}, invoke(machine,"getComponentName"));
        assertThrows(NoSuchMethodException.class, () -> invoke(machine,"unknown"));
    }
    @Test void callbacksExposeCurrentGameDisplayValuesWithoutMutation() throws Exception {
        TileEntityWatz machine = new TileEntityWatz(); machine.heat = 37; machine.isOn = true;
        setDisplayNumber(machine,"fluxLastBase", 1.25); setDisplayNumber(machine,"fluxLastReaction", 2.5);
        machine.tanks[0].setFill(13); machine.tanks[1].setFill(17); machine.tanks[2].setFill(19);
        assertArrayEquals(new Object[]{37}, callback(machine,"getHeat"));
        assertArrayEquals(new Object[]{3.75D}, callback(machine,"getFlux"));
        assertArrayEquals(new Object[]{true}, callback(machine,"isOn"));
        assertArrayEquals(new Object[]{machine.tanks[0].getFill(), machine.tanks[0].getMaxFill(), machine.tanks[1].getFill(), machine.tanks[1].getMaxFill()}, callback(machine,"getCoolantInfo"));
        assertArrayEquals(new Object[]{machine.tanks[2].getFill(), machine.tanks[2].getMaxFill()}, callback(machine,"getWasteInfo"));
        assertEquals(37,machine.heat); assertEquals(13,machine.tanks[0].getFill()); assertTrue(machine.isOn);
    }
    @Test void aggregateAndDispatchMatchIndependentReadouts() throws Exception {
        TileEntityWatz machine = new TileEntityWatz(); machine.heat = 12;
        Object[] info = invoke(machine,"getInfo"); assertEquals(9, info.length);
        for (String method : new String[]{"getHeat","getFlux","getCoolantInfo","getWasteInfo","isOn","getInfo"})
            assertArrayEquals(callback(machine,method), invoke(machine,method));
        info[6] = 999; assertEquals(12, machine.heat); assertEquals(12, invoke(machine,"getInfo")[6]);
    }
}