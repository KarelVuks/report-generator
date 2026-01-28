package com.vux.reportgenerator.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Entity to track download history and avoid reprocessing news items.
 */
@Entity
@Table(name = "download_history", indexes = {
        @Index(name = "idx_guid", columnList = "guid", unique = true)
})
public class DownloadHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String guid;

    @Column(nullable = false)
    private String issuer;

    @Column(nullable = false, length = 1000)
    private String title;

    @Column(name = "news_link", nullable = false, length = 500)
    private String newsLink;

    @Column(name = "file_path", length = 1000)
    private String filePath;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private DownloadStatus status;

    @Column(name = "processed_date", nullable = false)
    private LocalDateTime processedDate;

    @Column(name = "error_message", length = 2000)
    private String errorMessage;

    @Column(name = "retry_count")
    private Integer retryCount = 0;

    public enum DownloadStatus {
        SUCCESS,
        FAILED,
        NO_ATTACHMENT,
        SKIPPED
    }

    public DownloadHistory() {
    }

    public DownloadHistory(String guid, String issuer, String title, String newsLink) {
        this.guid = guid;
        this.issuer = issuer;
        this.title = title;
        this.newsLink = newsLink;
        this.processedDate = LocalDateTime.now();
        this.status = DownloadStatus.SKIPPED;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getGuid() {
        return guid;
    }

    public void setGuid(String guid) {
        this.guid = guid;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getNewsLink() {
        return newsLink;
    }

    public void setNewsLink(String newsLink) {
        this.newsLink = newsLink;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public DownloadStatus getStatus() {
        return status;
    }

    public void setStatus(DownloadStatus status) {
        this.status = status;
    }

    public LocalDateTime getProcessedDate() {
        return processedDate;
    }

    public void setProcessedDate(LocalDateTime processedDate) {
        this.processedDate = processedDate;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    @Override
    public String toString() {
        return "DownloadHistory{" +
                "id=" + id +
                ", guid='" + guid + '\'' +
                ", issuer='" + issuer + '\'' +
                ", status=" + status +
                ", processedDate=" + processedDate +
                '}';
    }
}

