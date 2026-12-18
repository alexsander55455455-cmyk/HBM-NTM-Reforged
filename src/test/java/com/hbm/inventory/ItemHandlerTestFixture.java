package com.hbm.inventory;

import java.util.Collections;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.fml.common.discovery.ASMDataTable;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import org.objectweb.asm.Type;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Both inventory fixtures share Forge's process-wide item handler registration. */
final class ItemHandlerTestFixture {
    private static boolean initialized;

    private ItemHandlerTestFixture() { }

    static synchronized void bootstrap() throws Exception {
        if (initialized) return;
        AutoCrystallizerOreDictionaryTest.bootstrap();
        if (CapabilityItemHandler.ITEM_HANDLER_CAPABILITY == null) {
            ASMDataTable capabilities = new ASMDataTable();
            capabilities.addASMData(null, CapabilityInject.class.getName(), CapabilityItemHandler.class.getName(),
                    "ITEM_HANDLER_CAPABILITY", Collections.<String, Object>singletonMap("value", Type.getType(IItemHandler.class)));
            CapabilityManager.INSTANCE.injectCapabilities(capabilities);
            CapabilityItemHandler.register();
        }
        assertNotNull(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY);
        initialized = true;
    }
}
