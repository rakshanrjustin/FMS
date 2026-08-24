package com.naturals.franchise.auth.profile.repository;

import com.naturals.franchise.auth.profile.entity.ProfileDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProfileDocumentRepository extends JpaRepository<ProfileDocument, Long> {
    List<ProfileDocument> findByEntityTypeAndEntityId(String entityType, Long entityId);
}
