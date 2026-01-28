package com.vux.reportgenerator.controller;

import com.vux.reportgenerator.service.ReportSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * REST API endpoints for triggering and monitoring report synchronization.
 */
@RestController
@RequestMapping("/api/sync")
public class SyncController {

    private static final Logger logger = LoggerFactory.getLogger(SyncController.class);
    private final ReportSyncService reportSyncService;

    public SyncController(ReportSyncService reportSyncService) {
        this.reportSyncService = reportSyncService;
    }

    /**
     * Trigger a manual synchronization.
     */
    @PostMapping("/trigger")
    public ResponseEntity<Map<String, Object>> triggerSync() {
        logger.info("Manual sync triggered via REST API");

        try {
            ReportSyncService.SyncResult result = reportSyncService.syncReports();

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("totalItems", result.getTotalItems());
            response.put("newItems", result.getNewItems());
            response.put("alreadyProcessed", result.getAlreadyProcessed());
            response.put("successCount", result.getSuccess());
            response.put("failedCount", result.getFailed());
            response.put("noAttachmentCount", result.getNoAttachment());
            response.put("startTime", result.getStartTime());
            response.put("endTime", result.getEndTime());

            logger.info("Manual sync completed: {}", result);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Manual sync failed", e);
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}

