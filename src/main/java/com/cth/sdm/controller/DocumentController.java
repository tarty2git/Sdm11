package com.cth.sdm.controller;

import com.cth.sdm.handler.DocumentHandler;
import com.cth.sdm.model.DocumentEntity;
import com.cth.sdm.repository.DocumentRepository;
import com.cth.sdm.service.ReportService;
import com.cth.sdm.service.UserService;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.*;

@Controller
public class DocumentController {

    private final DocumentRepository documentRepository;
    private final UserService userService;
    private final ReportService reportService;
    private final List<DocumentHandler> handlers;

    public DocumentController(DocumentRepository documentRepository,
                              UserService userService,
                              ReportService reportService,
                              List<DocumentHandler> handlers) {
        this.documentRepository = documentRepository;
        this.userService = userService;
        this.reportService = reportService;
        this.handlers = handlers;
    }

    @GetMapping("/")
    public String index(Model model,
                        @RequestParam(value = "appCode", required = false, defaultValue = "CTH") String appCode,
                        @RequestParam(value = "selectedDocId", required = false) String selectedDocId,
                        Authentication authentication) {
        String username = authentication != null ? authentication.getName() : "anonymous";
        String role = authentication != null ? authentication.getAuthorities().iterator().next().getAuthority() : "USER";

        model.addAttribute("username", username);
        model.addAttribute("role", role);
        model.addAttribute("appCode", appCode);
        model.addAttribute("appName", userService.getConfigValue("application_name", "Software Development Document Environment"));

        // Retrieve existing documents in DB for this app code
        List<DocumentEntity> existingDocs = documentRepository.findByAppCode(appCode);

        // Define standard Phase deliverables mapped according to the images
        Map<String, List<DocMeta>> phases = getStandardPhases(appCode, existingDocs);
        model.addAttribute("phases", phases);

        // If a document is selected, pull all previous history/versions for it
        if (selectedDocId != null) {
            List<DocumentEntity> docHistory = documentRepository.findByAppCodeAndDocIdOrderByVersionNumDesc(appCode, selectedDocId);
            model.addAttribute("docHistory", docHistory);
            model.addAttribute("selectedDocId", selectedDocId);

            // Get the latest metadata
            Optional<DocumentEntity> latest = documentRepository.findFirstByAppCodeAndDocIdOrderByVersionNumDesc(appCode, selectedDocId);
            latest.ifPresent(doc -> model.addAttribute("selectedDoc", doc));
        }

        // Gather all unique app codes for dropdown navigation
        Set<String> appCodes = new HashSet<>(Arrays.asList("CTH", "SDM", "Tst"));
        for (DocumentEntity d : documentRepository.findAll()) {
            if (d.getAppCode() != null && !d.getAppCode().isEmpty()) {
                appCodes.add(d.getAppCode().toUpperCase());
            }
        }
        model.addAttribute("appCodes", appCodes);

        return "index";
    }

    @PostMapping("/document/upload")
    public String uploadDocument(@RequestParam("file") MultipartFile file,
                                 @RequestParam("docId") String docId,
                                 @RequestParam("appCode") String appCode,
                                 @RequestParam("version") String version,
                                 @RequestParam("description") String description,
                                 Authentication authentication,
                                 Model model) {
        String username = authentication.getName();
        String filename = file.getOriginalFilename();

        if (file.isEmpty() || filename == null) {
            return "redirect:/?appCode=" + appCode + "&error=File is empty";
        }

        try {
            // Ensure storage dir
            File storageDir = new File("documents-storage");
            if (!storageDir.exists()) {
                storageDir.mkdirs();
            }

            File targetFile = new File(storageDir, System.currentTimeMillis() + "_" + filename);
            Files.copy(file.getInputStream(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING);

            // Execute handler
            String handlerResult = "Not processed";
            boolean processed = false;
            DocumentHandler selectedHandler = null;

            for (DocumentHandler handler : handlers) {
                if (!handler.getClass().getSimpleName().equals("DefaultHandler") && handler.supports(filename)) {
                    selectedHandler = handler;
                    break;
                }
            }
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
                    userService.logAction(username, "UPLOAD_PROCESSED_SUCCESS", "Uploaded file " + filename + " processed with " + selectedHandler.getClass().getSimpleName());
                } catch (Exception e) {
                    handlerResult = "Processing failed: " + e.getMessage();
                    userService.logAction(username, "UPLOAD_PROCESSED_FAILED", "Handler failed on " + filename + ": " + e.getMessage());
                }
            }

            // Save document entity as PENDING_APPROVAL
            DocumentEntity doc = new DocumentEntity();
            doc.setDocId(docId);
            doc.setTitle(filename);
            doc.setPhase(mapDocIdToPhase(docId));
            doc.setDescription(description + " [Handler result: " + handlerResult + "]");
            doc.setFilename(filename);
            doc.setFilepath(targetFile.getAbsolutePath());
            doc.setFileType(getFileTypeFromFilename(filename));
            doc.setVersionNum(version);
            doc.setDocCode("CODE-" + docId + "-" + System.currentTimeMillis() % 10000);
            doc.setAppCode(appCode.toUpperCase());
            doc.setStatus("PENDING_APPROVAL");
            doc.setMakerUsername(username);
            doc.setSubmittedAt(LocalDateTime.now());
            doc.setProcessedStatus(processed ? "PROCESSED" : "PROCESSING_FAILED");

            documentRepository.save(doc);

            // Approver simulated Notification Toggle
            String notifyEnabled = userService.getConfigValue("notifications_enabled", "false");
            if ("true".equalsIgnoreCase(notifyEnabled)) {
                userService.logAction("SYSTEM", "NOTIFICATION_SEND", "Simulated SMS/Email sent to Checker for approval of: " + filename);
            }

            return "redirect:/?appCode=" + appCode + "&selectedDocId=" + docId + "&success=Uploaded successfully! Pending approver's verification.";
        } catch (Exception e) {
            return "redirect:/?appCode=" + appCode + "&error=Upload failed: " + e.getMessage();
        }
    }

    // --- Checker Flow Endpoint ---
    @GetMapping("/checker")
    public String checkerDashboard(Model model, Authentication authentication) {
        String username = authentication.getName();
        String role = authentication.getAuthorities().iterator().next().getAuthority();
        model.addAttribute("username", username);
        model.addAttribute("role", role);
        model.addAttribute("appName", userService.getConfigValue("application_name", "Software Development Document Environment"));

        List<DocumentEntity> pendingDocs = documentRepository.findByStatus("PENDING_APPROVAL");
        model.addAttribute("pendingDocs", pendingDocs);

        return "checker";
    }

    @PostMapping("/checker/action")
    public String checkerAction(@RequestParam Long id,
                                @RequestParam String action,
                                @RequestParam(required = false, defaultValue = "") String comments,
                                Authentication authentication) {
        String username = authentication.getName();
        Optional<DocumentEntity> optDoc = documentRepository.findById(id);

        if (optDoc.isPresent()) {
            DocumentEntity doc = optDoc.get();
            if ("APPROVE".equalsIgnoreCase(action)) {
                doc.setStatus("APPROVED");
                doc.setCheckerUsername(username);
                doc.setCheckerComments(comments);
                documentRepository.save(doc);
                userService.logAction(username, "APPROVE_DOCUMENT", "Approved document " + doc.getFilename() + " with code " + doc.getDocCode());
            } else {
                doc.setStatus("REJECTED");
                doc.setCheckerUsername(username);
                doc.setCheckerComments(comments);
                documentRepository.save(doc);
                userService.logAction(username, "REJECT_DOCUMENT", "Rejected document " + doc.getFilename());
            }
        }
        return "redirect:/checker";
    }

    // --- Reports Online View ---
    @GetMapping("/reports")
    public String reportsView(Model model, Authentication authentication) {
        String username = authentication.getName();
        String role = authentication.getAuthorities().iterator().next().getAuthority();
        model.addAttribute("username", username);
        model.addAttribute("role", role);
        model.addAttribute("appName", userService.getConfigValue("application_name", "Software Development Document Environment"));

        List<DocumentEntity> allDocs = reportService.getReportData();
        model.addAttribute("reportDocs", allDocs);

        return "reports";
    }

    // --- Download PDF Report ---
    @GetMapping("/reports/pdf")
    public ResponseEntity<InputStreamResource> downloadPdfReport() {
        try {
            ByteArrayInputStream bis = reportService.generatePdfReport();
            HttpHeaders headers = new HttpHeaders();
            headers.add("Content-Disposition", "inline; filename=document_report.pdf");

            return ResponseEntity
                    .ok()
                    .headers(headers)
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(new InputStreamResource(bis));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    // --- Download Excel Report ---
    @GetMapping("/reports/excel")
    public ResponseEntity<InputStreamResource> downloadExcelReport() {
        try {
            ByteArrayInputStream bis = reportService.generateExcelReport();
            HttpHeaders headers = new HttpHeaders();
            headers.add("Content-Disposition", "attachment; filename=document_report.xlsx");

            return ResponseEntity
                    .ok()
                    .headers(headers)
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(new InputStreamResource(bis));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    // --- Internal Helpers ---
    private Map<String, List<DocMeta>> getStandardPhases(String appCode, List<DocumentEntity> existingDocs) {
        Map<String, List<DocMeta>> phases = new LinkedHashMap<>();

        // Phase 1: Initiation
        phases.put("Phase 1: Initiation Phase", new ArrayList<>(Arrays.asList(
                new DocMeta("P101", "Business Case", "Defines the business need and feasibility"),
                new DocMeta("P102", "Project Charter", "Formally authorizes the project and outlines objectives"),
                new DocMeta("P103", "Stakeholder Register", "Identifies individuals and groups affected by the project")
        )));

        // Phase 2: Planning
        phases.put("Phase 2: Planning Phase", new ArrayList<>(Arrays.asList(
                new DocMeta("P201", "Project Management Plan", "Comprehensive guide on project execution and control"),
                new DocMeta("P202", "Scope Management Plan", "Defines how scope will be defined, validated, and controlled"),
                new DocMeta("P203", "Schedule Management Plan", "Details steps to develop, maintain, and control schedule"),
                new DocMeta("P204", "Cost Management Plan", "Establishes processes for estimating, budgeting, and controlling costs"),
                new DocMeta("P205", "Quality Management Plan", "Outlines quality standards and how they will be met"),
                new DocMeta("P206", "Resource Management Plan", "Identifies resources needed and how they will be managed"),
                new DocMeta("P207", "Communications Management Plan", "Defines communication requirements and distribution methods"),
                new DocMeta("P208", "Risk Management Plan", "Describes how risks will be identified, analyzed, and managed"),
                new DocMeta("P209", "Procurement Management Plan", "Guides purchasing and acquiring products/services"),
                new DocMeta("P210", "Stakeholder Engagement Plan", "Strategies to effectively engage stakeholders")
        )));

        // Phase 3: Execution
        phases.put("Phase 3: Execution Phase", new ArrayList<>(Arrays.asList(
                new DocMeta("P301", "Deliverables Log", "Tracks status and completion of project deliverables"),
                new DocMeta("P302", "Issue Log", "Records and tracks issues that arise during execution"),
                new DocMeta("P303", "Change Log", "Documents proposed changes, their status, and impact"),
                new DocMeta("P304", "Risk Register Updates", "Maintains updated status of identified risks"),
                new DocMeta("P305", "Quality Metrics Report", "Documents actual performance against quality targets")
        )));

        // Phase 4: Monitoring and Controlling
        phases.put("Phase 4: Monitoring and Controlling Phase", new ArrayList<>(Arrays.asList(
                new DocMeta("P401", "Work Performance Reports", "Summarizes project status and performance metrics"),
                new DocMeta("P402", "Change Requests", "Formal proposals to modify project scope, schedule, or cost"),
                new DocMeta("P403", "Variance Analysis Report", "Compares actual performance against baseline")
        )));

        // Phase 5: Closing
        phases.put("Phase 5: Closing Phase", new ArrayList<>(Arrays.asList(
                new DocMeta("P501", "Project Closure Report", "Summarizes final outcomes, lessons learned, and formal closure"),
                new DocMeta("P502", "Lessons Learned Register", "Documents knowledge gained for future projects"),
                new DocMeta("P503", "Final Deliverable Transition Document", "Handover of deliverables to client or operations team")
        )));

        // Phase 6: Deployment Phase
        phases.put("Phase 6: Deployment Phase", new ArrayList<>(Arrays.asList(
                new DocMeta("P601", "Deployment Runbook", "Step-by-step technical procedures to launch release package"),
                new DocMeta("P602", "Rollback Plan Document", "Procedure to revert environment back to original state on failure")
        )));

        // Phase 7: Maintenance Phase
        phases.put("Phase 7: Maintenance Phase", new ArrayList<>(Arrays.asList(
                new DocMeta("P701", "Operations & Support Manual", "Manual for IT personnel to operate and troubleshoot application"),
                new DocMeta("P702", "Post-Implementation Review (PIR)", "Analyzes actual performance relative to target expectations")
        )));

        // Map existing documents into these placeholders
        for (Map.Entry<String, List<DocMeta>> entry : phases.entrySet()) {
            for (DocMeta meta : entry.getValue()) {
                // Find latest approved or pending document
                Optional<DocumentEntity> latestDoc = existingDocs.stream()
                        .filter(d -> d.getDocId().equalsIgnoreCase(meta.getDocId()))
                        .max(Comparator.comparing(DocumentEntity::getVersionNum));

                if (latestDoc.isPresent()) {
                    meta.setFilename(latestDoc.get().getFilename());
                    meta.setVersion(latestDoc.get().getVersionNum());
                    meta.setStatus(latestDoc.get().getStatus());
                    meta.setDocCode(latestDoc.get().getDocCode());
                    meta.setHasFile(true);
                }
            }
        }

        return phases;
    }

    private String mapDocIdToPhase(String docId) {
        if (docId.startsWith("P1")) return "Phase 1: Initiation Phase";
        if (docId.startsWith("P2")) return "Phase 2: Planning Phase";
        if (docId.startsWith("P3")) return "Phase 3: Execution Phase";
        if (docId.startsWith("P4")) return "Phase 4: Monitoring and Controlling Phase";
        if (docId.startsWith("P5")) return "Phase 5: Closing Phase";
        if (docId.startsWith("P6")) return "Phase 6: Deployment Phase";
        if (docId.startsWith("P7")) return "Phase 7: Maintenance Phase";
        return "Phase 1: Initiation Phase";
    }

    private String getFileTypeFromFilename(String filename) {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".xlsx") || lower.endsWith(".xls")) return "EXCEL";
        if (lower.endsWith(".docx")) return "WORD";
        if (lower.endsWith(".pptx")) return "PPTX";
        if (lower.endsWith(".xml")) return "XML";
        return "OTHER";
    }

    // Static nested class to hold mapping details
    public static class DocMeta {
        private String docId;
        private String title;
        private String description;
        private String filename;
        private String version = "1.0";
        private String status = "No Submission";
        private String docCode = "";
        private boolean hasFile = false;

        public DocMeta(String docId, String title, String description) {
            this.docId = docId;
            this.title = title;
            this.description = description;
        }

        public String getDocId() { return docId; }
        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public String getFilename() { return filename; }
        public void setFilename(String filename) { this.filename = filename; }
        public String getVersion() { return version; }
        public void setVersion(String version) { this.version = version; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getDocCode() { return docCode; }
        public void setDocCode(String docCode) { this.docCode = docCode; }
        public boolean isHasFile() { return hasFile; }
        public void setHasFile(boolean hasFile) { this.hasFile = hasFile; }
    }
}
