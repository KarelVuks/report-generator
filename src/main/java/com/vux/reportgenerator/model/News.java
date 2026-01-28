package com.vux.reportgenerator.model;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Represents a news item from RSS feeds.
 * Maps RSS item fields to a Java record for immutable data handling.
 */
public record News(
        String guid,
        boolean isPermaLink,
        String title,
        String link,
        ZonedDateTime pubDate,
        String issuer
) {
    // RFC 822 date format used in RSS feeds
    private static final DateTimeFormatter RSS_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH);

    /**
     * Compact constructor with validation
     */
    public News {
        if (guid == null || guid.isBlank()) {
            throw new IllegalArgumentException("GUID cannot be null or blank");
        }
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title cannot be null or blank");
        }
        if (link == null || link.isBlank()) {
            throw new IllegalArgumentException("Link cannot be null or blank");
        }
        if (issuer == null || issuer.isBlank()) {
            throw new IllegalArgumentException("Issuer cannot be null or blank");
        }
        if (pubDate == null) {
            throw new IllegalArgumentException("Publication date cannot be null");
        }
    }

    /**
     * Returns a sanitized folder name for the issuer.
     * Removes or replaces characters that are invalid in file system paths.
     *
     * @return sanitized issuer name suitable for folder names
     */
    public String getSanitizedIssuerName() {
        return issuer
                .replaceAll("[<>:\"/\\\\|?*]", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    /**
     * Generates a suggested filename based on the publication date and title.
     * Format: YYYY-MM-DD_sanitized-title
     *
     * @return suggested filename (without extension)
     */
    public String generateSuggestedFilename() {
        String datePrefix = pubDate.format(DateTimeFormatter.ISO_LOCAL_DATE);
        String sanitizedTitle = title
                .replaceAll("[<>:\"/\\\\|?*]", "")
                .replaceAll("[\\s]+", "_")
                .toLowerCase()
                .trim();

        if (sanitizedTitle.length() > 100) {
            sanitizedTitle = sanitizedTitle.substring(0, 100);
        }

        return datePrefix + "_" + sanitizedTitle;
    }

    /**
     * Formats the publication date as a human-readable string.
     *
     * @return formatted date string
     */
    public String getFormattedPubDate() {
        return pubDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z"));
    }

    @Override
    public String toString() {
        return "News{" +
                "guid='" + guid + '\'' +
                ", title='" + title + '\'' +
                ", issuer='" + issuer + '\'' +
                ", pubDate=" + getFormattedPubDate() +
                ", link='" + link + '\'' +
                '}';
    }
}

