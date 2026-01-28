package com.vux.reportgenerator.service;

import com.vux.reportgenerator.config.DownloaderProperties;
import com.vux.reportgenerator.entity.DownloadHistory;
import com.vux.reportgenerator.model.News;
import com.vux.reportgenerator.repository.DownloadHistoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Orchestration service that coordinates the full workflow:
 * 1. Fetch RSS feed
 * 2. Parse to News entities
 * 3. Filter out already processed items
 * 4. For each new item: parse news page, download files, record state
 */
@Service
public class ReportSyncService {

    private static final Logger logger = LoggerFactory.getLogger(ReportSyncService.class);

    private final RssParserService rssParserService;
    private final NewsPageParserService newsPageParserService;
    private final ReportDownloadService reportDownloadService;
    private final HtmlToPdfConverterService htmlToPdfConverterService;
    private final DownloadHistoryRepository downloadHistoryRepository;
    private final DownloaderProperties properties;

    public ReportSyncService(
            RssParserService rssParserService,
            NewsPageParserService newsPageParserService,
            ReportDownloadService reportDownloadService,
            HtmlToPdfConverterService htmlToPdfConverterService,
            DownloadHistoryRepository downloadHistoryRepository,
            DownloaderProperties properties) {
        this.rssParserService = rssParserService;
        this.newsPageParserService = newsPageParserService;
        this.reportDownloadService = reportDownloadService;
        this.htmlToPdfConverterService = htmlToPdfConverterService;
        this.downloadHistoryRepository = downloadHistoryRepository;
        this.properties = properties;
    }

    /**
     * Synchronizes reports by fetching RSS feed and downloading new items.
     *
     * @return SyncResult with statistics
     */
    public SyncResult syncReports() {
        logger.info("Starting report synchronization...");
        SyncResult result = new SyncResult();
        result.setStartTime(LocalDateTime.now());

        try {
            logger.info("Fetching RSS feed from: {}", properties.getRss().getFeedUrl());
            List<News> newsList = rssParserService.parseRssFeed(properties.getRss().getFeedUrl());
            result.setTotalItems(newsList.size());
            logger.info("Found {} news items in RSS feed", newsList.size());

            List<News> unprocessedNews = newsList.stream()
                    .filter(news -> !downloadHistoryRepository.existsByGuid(news.guid()))
                    .toList();

            logger.info("{} new items to process ({} already processed)",
                    unprocessedNews.size(), newsList.size() - unprocessedNews.size());
            result.setNewItems(unprocessedNews.size());
            result.setAlreadyProcessed(newsList.size() - unprocessedNews.size());

            for (News news : unprocessedNews) {
                try {
                    processNewsItem(news, result);
                } catch (Exception e) {
                    logger.error("Failed to process news item {}: {}", news.guid(), e.getMessage(), e);
                    result.incrementFailed();
                }
            }

        } catch (Exception e) {
            logger.error("Report synchronization failed: {}", e.getMessage(), e);
            result.setError(e.getMessage());
        }

        result.setEndTime(LocalDateTime.now());
        logger.info("Report synchronization completed: {}", result);
        return result;
    }

    /**
     * Processes a single news item.
     *
     * @param news the news item to process
     * @param result the sync result to update
     */
    protected void processNewsItem(News news, SyncResult result) {
        logger.info("Processing news item: {} - {}", news.guid(), news.title());

        DownloadHistory history = new DownloadHistory(
                news.guid(),
                news.issuer(),
                news.title(),
                news.link()
        );

        try {
            List<String> downloadLinks = newsPageParserService.extractDownloadLinks(news.link());

            if (downloadLinks.isEmpty()) {
                logger.info("No download links found for: {}", news.title());
                history.setStatus(DownloadHistory.DownloadStatus.NO_ATTACHMENT);
                result.incrementNoAttachment();
            } else {
                boolean allDownloadsSuccessful = true;
                StringBuilder filePathsBuilder = new StringBuilder();

                for (String downloadLink : downloadLinks) {
                    try {
                        String suggestedFilename = news.generateSuggestedFilename();
                        Path downloadedFile = reportDownloadService.downloadFile(
                                downloadLink,
                                news.getSanitizedIssuerName(),
                                news.title()  // Use news title as filename
                        );

                        Path finalFile = downloadedFile;
                        if (properties.getDownload().isConvertHtmlToPdf() &&
                            htmlToPdfConverterService.isHtmlFile(downloadedFile)) {
                            try {
                                logger.info("Converting HTML to PDF: {}", downloadedFile.getFileName());
                                finalFile = htmlToPdfConverterService.convertHtmlToPdf(downloadedFile);
                                logger.info("Converted to PDF: {}", finalFile.getFileName());

                                // Optionally delete HTML after conversion
                                if (properties.getDownload().isDeleteHtmlAfterConversion()) {
                                    java.nio.file.Files.delete(downloadedFile);
                                    logger.debug("Deleted original HTML file: {}", downloadedFile);
                                }
                            } catch (Exception pdfException) {
                                logger.warn("Failed to convert HTML to PDF, keeping HTML file: {}",
                                    pdfException.getMessage());
                            }
                        }

                        if (!filePathsBuilder.isEmpty()) {
                            filePathsBuilder.append("; ");
                        }
                        filePathsBuilder.append(finalFile.toString());

                    } catch (Exception e) {
                        logger.error("Failed to download file from {}: {}", downloadLink, e.getMessage());
                        allDownloadsSuccessful = false;
                        history.setErrorMessage(e.getMessage());
                    }
                }

                if (allDownloadsSuccessful && downloadLinks.size() > 0) {
                    history.setStatus(DownloadHistory.DownloadStatus.SUCCESS);
                    history.setFilePath(filePathsBuilder.toString());
                    result.incrementSuccess();
                    logger.info("Successfully downloaded {} file(s) for: {}", downloadLinks.size(), news.title());
                } else {
                    history.setStatus(DownloadHistory.DownloadStatus.FAILED);
                    result.incrementFailed();
                }
            }

        } catch (Exception e) {
            logger.error("Error processing news item {}: {}", news.guid(), e.getMessage(), e);
            history.setStatus(DownloadHistory.DownloadStatus.FAILED);
            history.setErrorMessage(e.getMessage());
            result.incrementFailed();
        } finally {
            downloadHistoryRepository.save(history);
        }
    }

    /**
     * Result of a synchronization operation.
     */
    public static class SyncResult {
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private int totalItems;
        private int newItems;
        private int alreadyProcessed;
        private int success;
        private int failed;
        private int noAttachment;
        private String error;

        public LocalDateTime getStartTime() {
            return startTime;
        }

        public void setStartTime(LocalDateTime startTime) {
            this.startTime = startTime;
        }

        public LocalDateTime getEndTime() {
            return endTime;
        }

        public void setEndTime(LocalDateTime endTime) {
            this.endTime = endTime;
        }

        public int getTotalItems() {
            return totalItems;
        }

        public void setTotalItems(int totalItems) {
            this.totalItems = totalItems;
        }

        public int getNewItems() {
            return newItems;
        }

        public void setNewItems(int newItems) {
            this.newItems = newItems;
        }

        public int getAlreadyProcessed() {
            return alreadyProcessed;
        }

        public void setAlreadyProcessed(int alreadyProcessed) {
            this.alreadyProcessed = alreadyProcessed;
        }

        public int getSuccess() {
            return success;
        }

        public void incrementSuccess() {
            this.success++;
        }

        public int getFailed() {
            return failed;
        }

        public void incrementFailed() {
            this.failed++;
        }

        public int getNoAttachment() {
            return noAttachment;
        }

        public void incrementNoAttachment() {
            this.noAttachment++;
        }

        public String getError() {
            return error;
        }

        public void setError(String error) {
            this.error = error;
        }

        @Override
        public String toString() {
            return String.format(
                    "SyncResult{total=%d, new=%d, processed=%d, success=%d, failed=%d, noAttachment=%d, duration=%dms}",
                    totalItems, newItems, alreadyProcessed, success, failed, noAttachment,
                    (endTime != null && startTime != null) ?
                            java.time.Duration.between(startTime, endTime).toMillis() : 0
            );
        }
    }
}

