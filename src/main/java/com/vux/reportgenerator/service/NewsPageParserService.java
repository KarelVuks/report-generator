 package com.vux.reportgenerator.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Service for parsing news pages to extract download links.
 * In this simplified version, we just return the news URL itself
 * to download the HTML page directly without parsing for attachments.
 */
@Service
public class NewsPageParserService {

    private static final Logger logger = LoggerFactory.getLogger(NewsPageParserService.class);

    /**
     * Returns the news URL itself for downloading as HTML.
     * Does not parse the page to extract additional documents.
     *
     * @param newsUrl the URL of the news page
     * @return list containing only the news URL for download
     */
    public List<String> extractDownloadLinks(String newsUrl) {
        logger.debug("Preparing to download news page as HTML: {}", newsUrl);

        List<String> downloadLinks = new ArrayList<>();

        if (newsUrl != null && !newsUrl.isBlank()) {
            downloadLinks.add(newsUrl);
            logger.info("News page will be downloaded as HTML: {}", newsUrl);
        } else {
            logger.warn("Invalid news URL provided: {}", newsUrl);
        }

        return downloadLinks;
    }
}

