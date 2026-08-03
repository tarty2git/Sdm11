package com.cth.sdm.repository;

import com.cth.sdm.model.DocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<DocumentEntity, Long> {
    List<DocumentEntity> findByAppCode(String appCode);
    List<DocumentEntity> findByAppCodeAndStatus(String appCode, String status);
    List<DocumentEntity> findByStatus(String status);
    Optional<DocumentEntity> findFirstByAppCodeAndDocIdOrderByVersionNumDesc(String appCode, String docId);
    List<DocumentEntity> findByAppCodeAndDocIdOrderByVersionNumDesc(String appCode, String docId);
}
