package com.hbm.inventory;

import com.hbm.inventory.fluid.FluidType;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.render.misc.EnumSymbol;
import com.hbm.sound.AudioWrapper;
import com.hbm.tileentity.machine.TileEntityMachineAutosaw;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AutosawAudioRegressionTest {
    @BeforeAll static void bootstrap() throws Exception {
        AutoCrystallizerOreDictionaryTest.bootstrap();
        for (String name : new String[]{"NONE", "WOODOIL", "ETHANOL", "FISHOIL", "HEAVYOIL"}) {
            java.lang.reflect.Field field = Fluids.class.getField(name);
            if (field.get(null) == null) field.set(null, new FluidType(name, 0x888888, 0, 0, 0, EnumSymbol.NONE));
        }
    }

    private static void tick(Saw saw, boolean nearby) throws Exception {
        Method method = TileEntityMachineAutosaw.class.getDeclaredMethod("updateEngineAudio", boolean.class);
        method.setAccessible(true);
        method.invoke(saw, nearby);
    }

    private static final class FakeAudio extends AudioWrapper {
        int starts, stops, kept;
        boolean playing;
        float volume;
        @Override public void startSound() {starts++; playing = true;}
        @Override public void stopSound() {stops++; playing = false;}
        @Override public boolean isPlaying() {return playing;}
        @Override public void keepAlive() {kept++;}
        @Override public void updateVolume(float value) {volume = value;}
    }

    private static final class Saw extends TileEntityMachineAutosaw {
        final List<FakeAudio> loops = new ArrayList<>();
        @Override public AudioWrapper createAudioLoop() {FakeAudio loop = new FakeAudio(); loops.add(loop); return loop;}
    }

    @Test void activeSoundStartsOnceKeepsAliveAndTracksMuffling() throws Exception {
        Saw saw = new Saw(); saw.isOn = true;
        tick(saw, true); tick(saw, true);
        assertEquals(1, saw.loops.size()); FakeAudio a = saw.loops.get(0);
        assertEquals(1, a.starts); assertEquals(2, a.kept); assertEquals(1F, a.volume, 0.001F);
        saw.muffled = true; tick(saw, true); assertEquals(0.1F, a.volume, 0.001F);
    }
    @Test void inactiveAndSuspendedSoundStops() throws Exception {
        Saw saw = new Saw(); tick(saw, true); assertTrue(saw.loops.isEmpty());
        saw.isOn = true; tick(saw, true); saw.isSuspended = true; tick(saw, true);
        assertEquals(1, saw.loops.get(0).stops); tick(saw, true); assertEquals(1, saw.loops.size());
    }
    @Test void distanceStopsAndReturningRestarts() throws Exception {
        Saw saw = new Saw(); saw.isOn = true; tick(saw, false); assertTrue(saw.loops.isEmpty());
        tick(saw, true); tick(saw, false); assertEquals(1, saw.loops.get(0).stops);
        tick(saw, true); assertEquals(2, saw.loops.size()); assertTrue(saw.loops.get(1).playing);
    }
    @Test void interruptedLoopRebootsWithoutDuplicates() throws Exception {
        Saw saw = new Saw(); saw.isOn = true; tick(saw, true);
        saw.loops.get(0).playing = false; tick(saw, true);
        assertEquals(2, saw.loops.size()); assertEquals(1, saw.loops.get(0).stops);
        tick(saw, true); assertEquals(2, saw.loops.size());
    }
    @Test void unloadAndInvalidateReleaseSound() throws Exception {
        Saw saw = new Saw(); saw.isOn = true; tick(saw, true); saw.onChunkUnload();
        assertEquals(1, saw.loops.get(0).stops); saw.onLoad(); tick(saw, true); saw.invalidate();
        assertEquals(1, saw.loops.get(1).stops); saw.invalidate(); assertEquals(1, saw.loops.get(1).stops);
    }
}