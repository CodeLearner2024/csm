package com.clubsport.tracabilite;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface JournalActionRepository
        extends JpaRepository<JournalAction, Long>, JpaSpecificationExecutor<JournalAction> {
}
