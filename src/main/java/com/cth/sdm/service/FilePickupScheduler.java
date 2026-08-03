package com.cth.sdm.service;

import com.cth.sdm.handler.DocumentHandler;
import com.cth.sdm.model.DocumentEntity;
import com.cth.sdm.repository.DocumentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;

@Service
@EnableScheduling
public class FilePickupScheduler {

    private final UserService userService;
    private final DocumentRepository documentRepository;
    private final List<DocumentHandler> handlers;

    @Autowired
    public FilePickupScheduler(UserService userService,
                               DocumentRepository documentRepository,
                               List<DocumentHandler> handlers) {
        this.userService = userService;
        this.documentRepository = documentRepository;
        this.handlers = handlers;
    }

    // Runs every 10 seconds to auto-pickup files from the configurable folder
    @Scheduled(fixedDelay = 10000)
    public void runFilePickup() {
        String pickupFolderName = userService.getConfigValue("pickup_folder", "documents-pickup");
        File pickupFolder = new File(pickupFolderName);

        if (!pickupFolder.exists()) {
            pickupFolder.mkdirs();
            return;
        }

        File[] files = pickupFolder.listFiles(f -> f.isFile() && !f.getName().startsWith("."));
        if (files == null || files.length == 0) {
            return;
        }

        // Create storage directory
        File storageDir = new File("documents-storage");
        if (!storageDir.exists()) {
            storageDir.mkdirs();
        }

        for (File file : files) {
            try {
                processFile(file, storageDir);
            } catch (Exception e) {
                userService.logAction("SYSTEM", "FILE_PICKUP_ERROR", "Failed to process picked up file " + file.getName() + ": " + e.getMessage());
            }
        }
    }

    private void processFile(File file, File storageDir) throws IOException {
        String filename = file.getName();

        // Expected naming convention: [APPCODE]_[DOCID]_[VERSION]_[ORIGINAL_NAME]
        // Example: CTH_P101_1.0_ProjectCharter.docx
        String appCode = "CTH";
        String docId = "P101";
        String versionNum = "1.0";
        String displayTitle = filename;

        String[] parts = filename.split("_", 4);
        if (parts.length >= 4) {
            appCode = parts[0].toUpperCase();
            if (appCode.length() > 3) {
                appCode = appCode.substring(0, 3);
            }
            docId = parts[1].toUpperCase();
            versionNum = parts[2];
            displayTitle = parts[3];
        }

        // Determine phase mapping automatically
        String phase = mapDocIdToPhase(docId);

        // Move the file to storage directory to avoid double processing and keep as history
        File targetFile = new File(storageDir, System.currentTimeMillis() + "_" + filename);
        Files.move(file.toPath(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);

        // Trigger configurable document handler
        String handlerResult = "Not processed";
        boolean processed = false;

        // Loop through handlers (ordered by priority, generic DefaultHandler at the end)
        DocumentHandler selectedHandler = null;
        for (DocumentHandler handler : handlers) {
            // Find specific supports handler first, excluding DefaultHandler
            if (!handler.getClass().getSimpleName().equals("DefaultHandler") && handler.supports(filename)) {
                selectedHandler = handler;
                break;
            }
        }

        // Fallback to DefaultHandler if no specific handler matches
        if (selectedHandler == null) {
            for (DocumentHandler handler : handlers) {
                if (handler.getClass().getSimpleName().equals("DefaultHandler")) {
                    selectedHandler = handler;
                    break;
                }
            }
        }

        if (selectedHandler != null) {
            try {
                handlerResult = selectedHandler.process(targetFile);
                processed = true;
                userService.logAction("SYSTEM", "FILE_PICKUP_SUCCESS", "Picked up and processed " + filename + " using " + selectedHandler.getClass().getSimpleName());
            } catch (Exception e) {
                handlerResult = "Processing failed: " + e.getMessage();
                userService.logAction("SYSTEM", "FILE_PICKUP_HANDLER_FAILED", "Handler " + selectedHandler.getClass().getSimpleName() + " failed on " + filename + ": " + e.getMessage());
            }
        }

        // Save metadata into Database
        DocumentEntity doc = new DocumentEntity();
        doc.setDocId(docId);
        doc.setTitle(displayTitle);
        doc.setPhase(phase);
        doc.setDescription("Auto-picked file from pickup folder. " + handlerResult);
        doc.setFilename(filename);
        doc.setFilepath(targetFile.getAbsolutePath());
        doc.setFileType(getFileTypeFromFilename(filename));
        doc.setVersionNum(versionNum);
        doc.setDocCode("CODE-" + docId + "-" + System.currentTimeMillis() % 10000);
        doc.setAppCode(appCode);
        doc.setStatus("PENDING_APPROVAL"); // File is submitted as Maker (System) and awaits Checker (Approver) approval
        doc.setMakerUsername("SYSTEM");
        doc.setSubmittedAt(LocalDateTime.now());
        doc.setProcessedStatus(processed ? "PROCESSED" : "PROCESSING_FAILED");

        documentRepository.save(doc);
    }

    private String mapDocIdToPhase(String docId) {
        if (docId.startsWith("P1")) return "Phase 1: Initiation Phase";
        if (docId.startsWith("P2")) return "Phase 2: Planning Phase";
        if (docId.startsWith("P3")) return "Phase 3: Execution Phase";
        if (docId.startsWith("P4")) return "Phase 4: Monitoring and Controlling Phase";
        if (docId.startsWith("P5")) return "Phase 5: Closing Phase";
        if (docId.startsWith("P6")) return "Phase 6: Deployment Phase";
        if (docId.startsWith("P7")) return "Phase 7: Maintenance Phase";
        return "Phase 1: Initiation Phase"; // Fallback
    }

    private String getFileTypeFromFilename(String filename) {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".xlsx") || lower.endsWith(".xls")) return "EXCEL";
        if (lower.endsWith(".docx")) return "WORD";
        if (lower.endsWith(".pptx")) return "PPTX";
        if (lower.endsWith(".xml")) return "XML";
        return "OTHER";
    }
}
