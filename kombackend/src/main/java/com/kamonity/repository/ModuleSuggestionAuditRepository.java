package com.kamonity.repository;

import com.kamonity.model.ModuleSuggestionAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ModuleSuggestionAuditRepository extends JpaRepository<ModuleSuggestionAudit,Long> {
    List<ModuleSuggestionAudit> findAllBySuggestion_IdOrderByCreatedAtAsc(Long suggestionId);
}
