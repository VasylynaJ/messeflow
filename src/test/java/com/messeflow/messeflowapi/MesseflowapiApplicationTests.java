package com.messeflow.messeflowapi;

import com.messeflow.messeflowapi.controller.HealthController;
import com.messeflow.messeflowapi.exhibition.service.ExhibitionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class MesseflowapiApplicationTests {
    @Autowired
    private ExhibitionService exhibitionService;

    @Test
    void contextLoadsWithExactlyTheSupportedCatalogueAndRetainsItbIdentity() {
        var exhibitions = exhibitionService.findAll();
        assertEquals(3, exhibitions.size());
        assertEquals("ITB Berlin", exhibitions.get(0).name());
        assertEquals(1L, exhibitions.get(0).id());
        assertTrue(exhibitions.get(0).financialDataSynthetic());
        assertTrue(exhibitions.get(1).demoExhibition());
        assertTrue(exhibitions.get(2).demoExhibition());
    }

    @Test
    void healthControllerContractRemainsUnchanged() {
        Map<String, String> health = new HealthController().health();
        assertEquals("UP", health.get("status"));
        assertEquals("MesseFlow", health.get("application"));
    }
}
