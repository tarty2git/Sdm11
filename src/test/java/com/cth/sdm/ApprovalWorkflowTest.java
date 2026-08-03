package com.cth.sdm;

import com.cth.sdm.model.DocumentEntity;
import com.cth.sdm.repository.DocumentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class ApprovalWorkflowTest {

    @Autowired
    private DocumentRepository documentRepository;

    @Test
    public void testMakerCheckerWorkflowLifecycle() {
        // 1. Submit document as PENDING_APPROVAL (Maker Action)
        DocumentEntity doc = new DocumentEntity();
        doc.setDocId("P201");
        doc.setTitle("ScopeManagementPlan.docx");
        doc.setPhase("Phase 2: Planning Phase");
        doc.setAppCode("CTH");
        doc.setStatus("PENDING_APPROVAL");
        doc.setMakerUsername("maker");
        doc.setSubmittedAt(LocalDateTime.now());

        DocumentEntity saved = documentRepository.save(doc);
        assertNotNull(saved.getId());
        assertEquals("PENDING_APPROVAL", saved.getStatus());

        // 2. Perform Checker Approval
        Long docId = saved.getId();
        Optional<DocumentEntity> optDoc = documentRepository.findById(docId);
        assertTrue(optDoc.isPresent());

        DocumentEntity pendingDoc = optDoc.get();
        pendingDoc.setStatus("APPROVED");
        pendingDoc.setCheckerUsername("checker");
        pendingDoc.setCheckerComments("Approved after visual inspection of content layout.");

        documentRepository.save(pendingDoc);

        // 3. Assert target status changed to APPROVED
        Optional<DocumentEntity> approvedDocOpt = documentRepository.findById(docId);
        assertTrue(approvedDocOpt.isPresent());
        DocumentEntity approvedDoc = approvedDocOpt.get();
        assertEquals("APPROVED", approvedDoc.getStatus());
        assertEquals("checker", approvedDoc.getCheckerUsername());
        assertEquals("Approved after visual inspection of content layout.", approvedDoc.getCheckerComments());
    }
}
