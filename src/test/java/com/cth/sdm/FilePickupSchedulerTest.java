package com.cth.sdm;

import com.cth.sdm.model.DocumentEntity;
import com.cth.sdm.repository.DocumentRepository;
import com.cth.sdm.service.FilePickupScheduler;
import com.cth.sdm.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.FileWriter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class FilePickupSchedulerTest {

    @Autowired
    private FilePickupScheduler filePickupScheduler;

    @Autowired
    private UserService userService;

    @Autowired
    private DocumentRepository documentRepository;

    @Test
    public void testAutomaticFilePickupAndMapping() throws Exception {
        // Set dynamic folder name in config
        String pickupFolder = "test-pickup-" + System.currentTimeMillis();
        userService.setConfigValue("pickup_folder", pickupFolder);

        File folder = new File(pickupFolder);
        folder.mkdirs();

        // Create mock XML file to pickup: SDM_P101_1.2_MockCase.xml
        File mockFile = new File(folder, "SDM_P101_1.2_MockCase.xml");
        try (FileWriter writer = new FileWriter(mockFile)) {
            writer.write("<root><element>Project Initiation Meta</element></root>");
        }

        assertTrue(mockFile.exists());

        // Run scheduler pickup manually
        filePickupScheduler.runFilePickup();

        // Verify file was picked up (it is moved out of directory)
        assertFalse(mockFile.exists());

        // Clean up test pickup folder
        folder.delete();

        // Assert that a document was successfully persisted in the database with the proper values
        List<DocumentEntity> list = documentRepository.findByAppCode("SDM");
        assertFalse(list.isEmpty());

        DocumentEntity doc = list.stream()
                .filter(d -> d.getDocId().equals("P101"))
                .findFirst()
                .orElse(null);

        assertNotNull(doc);
        assertEquals("SDM", doc.getAppCode());
        assertEquals("P101", doc.getDocId());
        assertEquals("Phase 1: Initiation Phase", doc.getPhase());
        assertEquals("1.2", doc.getVersionNum());
        assertEquals("PENDING_APPROVAL", doc.getStatus());
        assertEquals("PROCESSED", doc.getProcessedStatus());
    }
}
