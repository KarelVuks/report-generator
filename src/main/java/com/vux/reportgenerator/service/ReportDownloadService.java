package com.vux.reportgenerator.service;

import com.vux.reportgenerator.config.DownloaderProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Service for downloading report files with rate limiting and retry logic.
 */
@Service
public class ReportDownloadService {

    private static final Logger logger = LoggerFactory.getLogger(ReportDownloadService.class);
    private static final DateTimeFormatter FILENAME_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private final DownloaderProperties properties;
    private long lastDownloadTime = 0;

    public ReportDownloadService(DownloaderProperties properties) {
        this.properties = properties;
    }

    /**
     * Downloads a file from a URL to a target folder with the issuer's name.
     *
     * @param downloadUrl the URL to download from
     * @param issuerName the name of the issuer (for folder organization)
     * @param suggestedFilename optional suggested filename
     * @return the Path to the downloaded file
     * @throws IOException if download fails
     */
    public Path downloadFile(String downloadUrl, String issuerName, String suggestedFilename) throws IOException {
        applyRateLimit();

        Path issuerFolder = createIssuerFolder(issuerName);

        String filename = determineFilename(downloadUrl, suggestedFilename);
        Path targetPath = issuerFolder.resolve(filename);

        if (Files.exists(targetPath)) {
            logger.info("File already exists, skipping download: {}", targetPath);
            return targetPath;
        }

        int attempts = 0;
        IOException lastException = null;

        while (attempts < properties.getDownload().getMaxRetries()) {
            attempts++;
            try {
                logger.info("Downloading file (attempt {}/{}): {}", attempts, properties.getDownload().getMaxRetries(), downloadUrl);
                downloadWithProgress(downloadUrl, targetPath);
                logger.info("Successfully downloaded: {}", targetPath);
                return targetPath;
            } catch (IOException e) {
                lastException = e;
                logger.warn("Download attempt {} failed: {}", attempts, e.getMessage());
                if (attempts < properties.getDownload().getMaxRetries()) {
                    try {
                        Thread.sleep(1000L * attempts); // Exponential backoff
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new IOException("Download interrupted", ie);
                    }
                }
            }
        }

        throw new IOException("Failed to download after " + attempts + " attempts", lastException);
    }

    /**
     * Applies rate limiting by sleeping if necessary.
     */
    private void applyRateLimit() {
        long now = System.currentTimeMillis();
        long timeSinceLastDownload = now - lastDownloadTime;
        long delayMs = properties.getDownload().getDelayMs();

        if (lastDownloadTime > 0 && timeSinceLastDownload < delayMs) {
            long sleepTime = delayMs - timeSinceLastDownload;
            logger.debug("Rate limiting: sleeping for {} ms", sleepTime);
            try {
                Thread.sleep(sleepTime);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.warn("Rate limit sleep interrupted");
            }
        }

        lastDownloadTime = System.currentTimeMillis();
    }

    /**
     * Downloads a file from URL to target path with progress tracking.
     *
     * @param downloadUrl the URL to download from
     * @param targetPath the target file path
     * @throws IOException if download fails
     */
    private void downloadWithProgress(String downloadUrl, Path targetPath) throws IOException {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) URI.create(downloadUrl).toURL().openConnection();
            connection.setRequestProperty("User-Agent", properties.getDownload().getUserAgent());
            connection.setConnectTimeout(properties.getRss().getConnectTimeout());
            connection.setReadTimeout(properties.getRss().getReadTimeout());
            connection.setInstanceFollowRedirects(true);

            int responseCode = connection.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP error code: " + responseCode + " for URL: " + downloadUrl);
            }

            long fileSize = connection.getContentLengthLong();
            long maxSize = properties.getDownload().getMaxFileSizeMb() * 1024L * 1024L;

            if (fileSize > maxSize) {
                throw new IOException("File size (" + fileSize + " bytes) exceeds maximum allowed (" + maxSize + " bytes)");
            }

            Path tempFile = Files.createTempFile("report-download-", ".tmp");
            try (InputStream in = connection.getInputStream();
                 OutputStream out = Files.newOutputStream(tempFile)) {

                byte[] buffer = new byte[8192];
                int bytesRead;
                long totalBytesRead = 0;

                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                    totalBytesRead += bytesRead;

                    if (totalBytesRead > maxSize) {
                        throw new IOException("Downloaded size exceeds maximum allowed");
                    }
                }

                logger.debug("Downloaded {} bytes", totalBytesRead);
            }

            Files.createDirectories(targetPath.getParent());
            Files.move(tempFile, targetPath, StandardCopyOption.REPLACE_EXISTING);

        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /**
     * Creates a folder for the issuer if it doesn't exist.
     *
     * @param issuerName the issuer name
     * @return Path to the issuer folder
     * @throws IOException if folder creation fails
     */
    private Path createIssuerFolder(String issuerName) throws IOException {
        String sanitized = sanitizeFolderName(issuerName);
        Path basePath = Paths.get(properties.getDownload().getBasePath());
        Path issuerFolder = basePath.resolve(sanitized);

        if (!Files.exists(issuerFolder)) {
            Files.createDirectories(issuerFolder);
            logger.info("Created folder for issuer: {}", issuerFolder);
        }

        return issuerFolder;
    }

    /**
     * Sanitizes a folder name by removing invalid characters.
     *
     * @param folderName the folder name to sanitize
     * @return sanitized folder name
     */
    private String sanitizeFolderName(String folderName) {
        return folderName
                .replaceAll("[<>:\"/\\\\|?*]", "")
                .replaceAll("\\s+", " ")
                .trim();
    }

    /**
     * Determines the filename from the URL or suggested name.
     *
     * @param downloadUrl the download URL
     * @param suggestedFilename optional suggested filename
     * @return the filename to use
     */
    private String determineFilename(String downloadUrl, String suggestedFilename) {
        String filename;

        if (suggestedFilename != null && !suggestedFilename.isBlank()) {
            filename = suggestedFilename;
        } else {
            String urlPath = downloadUrl;
            int queryIndex = urlPath.indexOf('?');
            if (queryIndex > 0) {
                urlPath = urlPath.substring(0, queryIndex);
            }

            int lastSlash = urlPath.lastIndexOf('/');
            if (lastSlash >= 0 && lastSlash < urlPath.length() - 1) {
                filename = urlPath.substring(lastSlash + 1);
            } else {
                String timestamp = LocalDateTime.now().format(FILENAME_DATE_FORMAT);
                filename = "news_" + timestamp;
            }
        }

        // Ensure filename has an extension - use .html for news pages
        if (!hasExtension(filename)) {
            filename = filename + ".html";
        }

        return sanitizeFilename(filename);
    }

    /**
     * Sanitizes a filename by removing invalid characters.
     *
     * @param filename the filename to sanitize
     * @return sanitized filename
     */
    private String sanitizeFilename(String filename) {
        return filename
                .replaceAll("[<>:\"/\\\\|?*]", "_")
                .replaceAll("\\s+", "_")
                .trim();
    }

    /**
     * Checks if a filename has an extension.
     *
     * @param filename the filename to check
     * @return true if has extension, false otherwise
     */
    private boolean hasExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        return lastDot > 0 && lastDot < filename.length() - 1;
    }

    /**
     * Checks if a file already exists at the given path.
     *
     * @param filePath the file path to check
     * @return true if exists, false otherwise
     */
    public boolean isAlreadyDownloaded(String filePath) {
        return filePath != null && Files.exists(Paths.get(filePath));
    }
}

