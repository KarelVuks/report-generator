package com.vux.reportgenerator.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Configuration properties for Report Downloader.
 */
@Component
@ConfigurationProperties(prefix = "report-downloader")
public class DownloaderProperties {

    private RssConfig rss = new RssConfig();
    private DownloadConfig download = new DownloadConfig();

    public RssConfig getRss() {
        return rss;
    }

    public void setRss(RssConfig rss) {
        this.rss = rss;
    }

    public DownloadConfig getDownload() {
        return download;
    }

    public void setDownload(DownloadConfig download) {
        this.download = download;
    }

    public static class RssConfig {
        private String feedUrl;
        private int connectTimeout = 30000;
        private int readTimeout = 60000;

        public String getFeedUrl() {
            return feedUrl;
        }

        public void setFeedUrl(String feedUrl) {
            this.feedUrl = feedUrl;
        }

        public int getConnectTimeout() {
            return connectTimeout;
        }

        public void setConnectTimeout(int connectTimeout) {
            this.connectTimeout = connectTimeout;
        }

        public int getReadTimeout() {
            return readTimeout;
        }

        public void setReadTimeout(int readTimeout) {
            this.readTimeout = readTimeout;
        }
    }

    public static class DownloadConfig {
        private String basePath;
        private long delayMs = 2000;
        private int maxRetries = 3;
        private List<String> allowedExtensions = List.of("pdf", "xlsx", "xls", "doc", "docx", "html");
        private int maxFileSizeMb = 50;
        private String userAgent = "Mozilla/5.0";
        private boolean convertHtmlToPdf = true;
        private boolean deleteHtmlAfterConversion = false;

        public String getBasePath() {
            return basePath;
        }

        public void setBasePath(String basePath) {
            this.basePath = basePath;
        }

        public long getDelayMs() {
            return delayMs;
        }

        public void setDelayMs(long delayMs) {
            this.delayMs = delayMs;
        }

        public int getMaxRetries() {
            return maxRetries;
        }

        public void setMaxRetries(int maxRetries) {
            this.maxRetries = maxRetries;
        }

        public List<String> getAllowedExtensions() {
            return allowedExtensions;
        }

        public void setAllowedExtensions(List<String> allowedExtensions) {
            this.allowedExtensions = allowedExtensions;
        }

        public int getMaxFileSizeMb() {
            return maxFileSizeMb;
        }

        public void setMaxFileSizeMb(int maxFileSizeMb) {
            this.maxFileSizeMb = maxFileSizeMb;
        }

        public String getUserAgent() {
            return userAgent;
        }

        public void setUserAgent(String userAgent) {
            this.userAgent = userAgent;
        }

        public boolean isConvertHtmlToPdf() {
            return convertHtmlToPdf;
        }

        public void setConvertHtmlToPdf(boolean convertHtmlToPdf) {
            this.convertHtmlToPdf = convertHtmlToPdf;
        }

        public boolean isDeleteHtmlAfterConversion() {
            return deleteHtmlAfterConversion;
        }

        public void setDeleteHtmlAfterConversion(boolean deleteHtmlAfterConversion) {
            this.deleteHtmlAfterConversion = deleteHtmlAfterConversion;
        }
    }
}

