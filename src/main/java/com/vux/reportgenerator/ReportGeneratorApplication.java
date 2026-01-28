package com.vux.reportgenerator;

import com.vux.reportgenerator.service.ReportSyncService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;


@SpringBootApplication
@EnableJpaRepositories
@EnableScheduling
public class ReportGeneratorApplication {

    private static final Logger logger = LoggerFactory.getLogger(ReportGeneratorApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(ReportGeneratorApplication.class, args);
    }

    /**
     * Runs the report sync automatically when the application starts.
     * This will execute once and then the application will continue running.
     *
     * To disable auto-sync, set: nasdaq.sync.on-startup=false
     */
    @Bean
    public CommandLineRunner runSync(ReportSyncService reportSyncService) {
        return args -> {
            logger.info("=== Starting Report Sync ===");

            ReportSyncService.SyncResult result = reportSyncService.syncReports();

            logger.info("=== Sync Complete ===");
            logger.info("Total items: {}", result.getTotalItems());
            logger.info("New items: {}", result.getNewItems());
            logger.info("Already processed: {}", result.getAlreadyProcessed());
            logger.info("Success: {}", result.getSuccess());
            logger.info("Failed: {}", result.getFailed());
            logger.info("No attachment: {}", result.getNoAttachment());
            logger.info("=====================");
        };
    }
}
