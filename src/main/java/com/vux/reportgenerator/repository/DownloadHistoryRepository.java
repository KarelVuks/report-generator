package com.vux.reportgenerator.repository;

import com.vux.reportgenerator.entity.DownloadHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for managing download history.
 */
@Repository
public interface DownloadHistoryRepository extends JpaRepository<DownloadHistory, Long> {

    /**
     * Check if a news item with the given GUID has already been processed.
     *
     * @param guid the GUID to check
     * @return true if processed, false otherwise
     */
    boolean existsByGuid(String guid);

    /**
     * Find download history by GUID.
     *
     * @param guid the GUID to search for
     * @return Optional containing the download history if found
     */
    Optional<DownloadHistory> findByGuid(String guid);
}

