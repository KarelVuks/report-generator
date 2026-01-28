package com.vux.reportgenerator.service;

import com.vux.reportgenerator.exception.RssParseException;
import com.vux.reportgenerator.model.News;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.net.URI;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Service for parsing RSS news feeds.
 * Uses DOM XML parsing to handle custom RSS elements like 'issuer'.
 */
@Service
public class RssParserService {

    private static final Logger logger = LoggerFactory.getLogger(RssParserService.class);
    private static final DateTimeFormatter RSS_DATE_FORMATTER =
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss Z", Locale.ENGLISH);

    /**
     * Parses RSS feed from a URL.
     *
     * @param url RSS feed URL
     * @return List of parsed News items
     * @throws RssParseException if parsing fails
     */
    public List<News> parseRssFeed(String url) {
        logger.info("Parsing RSS feed from URL: {}", url);
        try (InputStream inputStream = URI.create(url).toURL().openStream()) {
            return parseRssFeed(inputStream);
        } catch (Exception e) {
            throw new RssParseException("Failed to parse RSS feed from URL: " + url, e);
        }
    }

    /**
     * Parses RSS feed from a file.
     *
     * @param file RSS feed file
     * @return List of parsed News items
     * @throws RssParseException if parsing fails
     */
    public List<News> parseRssFeed(File file) {
        logger.info("Parsing RSS feed from file: {}", file.getAbsolutePath());
        try (FileInputStream fis = new FileInputStream(file)) {
            return parseRssFeed(fis);
        } catch (Exception e) {
            throw new RssParseException("Failed to read RSS feed file: " + file.getAbsolutePath(), e);
        }
    }

    /**
     * Parses RSS feed from an InputStream.
     *
     * @param inputStream RSS feed input stream
     * @return List of parsed News items
     * @throws RssParseException if parsing fails
     */
    public List<News> parseRssFeed(InputStream inputStream) {
        logger.info("Parsing RSS feed from InputStream");
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            DocumentBuilder builder = factory.newDocumentBuilder();
            Document doc = builder.parse(inputStream);
            doc.getDocumentElement().normalize();

            return parseFeed(doc);
        } catch (Exception e) {
            throw new RssParseException("Failed to parse RSS feed from InputStream", e);
        }
    }

    /**
     * Internal method to parse a Document into a list of News items.
     *
     * @param doc XML Document object
     * @return List of News items
     */
    private List<News> parseFeed(Document doc) {
        List<News> newsList = new ArrayList<>();
        NodeList items = doc.getElementsByTagName("item");

        logger.debug("Found {} items in RSS feed", items.getLength());

        for (int i = 0; i < items.getLength(); i++) {
            try {
                Element itemElement = (Element) items.item(i);
                News news = parseItem(itemElement);
                if (news != null) {
                    newsList.add(news);
                }
            } catch (Exception e) {
                logger.warn("Failed to parse RSS item at index {}. Error: {}", i, e.getMessage());
            }
        }

        logger.info("Successfully parsed {} news items out of {} entries",
                newsList.size(), items.getLength());
        return newsList;
    }

    /**
     * Parses a single RSS item element into a News object.
     *
     * @param itemElement item Element to parse
     * @return News object or null if required fields are missing
     */
    private News parseItem(Element itemElement) {
        String guid = getElementTextContent(itemElement, "guid");
        if (guid == null || guid.isBlank()) {
            logger.warn("Skipping item without GUID");
            return null;
        }

        String title = getElementTextContent(itemElement, "title");
        if (title == null || title.isBlank()) {
            logger.warn("Skipping item {} without title", guid);
            return null;
        }

        String link = getElementTextContent(itemElement, "link");
        if (link == null || link.isBlank()) {
            logger.warn("Skipping item {} without link", guid);
            return null;
        }

        String pubDateStr = getElementTextContent(itemElement, "pubDate");
        ZonedDateTime pubDate = null;
        if (pubDateStr != null && !pubDateStr.isBlank()) {
            try {
                pubDate = ZonedDateTime.parse(pubDateStr, RSS_DATE_FORMATTER);
            } catch (Exception e) {
                logger.warn("Failed to parse pubDate for item {}: {}", guid, e.getMessage());
            }
        }
        if (pubDate == null) {
            logger.warn("Skipping item {} without valid publication date", guid);
            return null;
        }

        String issuer = getElementTextContent(itemElement, "issuer");
        if (issuer == null || issuer.isBlank()) {
            logger.warn("Skipping item {} without issuer", guid);
            return null;
        }

        boolean isPermaLink = false;
        NodeList guidNodes = itemElement.getElementsByTagName("guid");
        if (guidNodes.getLength() > 0) {
            Element guidElement = (Element) guidNodes.item(0);
            String isPermaLinkAttr = guidElement.getAttribute("isPermaLink");
            isPermaLink = "true".equalsIgnoreCase(isPermaLinkAttr);
        }

        return new News(guid, isPermaLink, title, link, pubDate, issuer);
    }

    /**
     * Gets the text content of a child element by tag name.
     *
     * @param parent parent element
     * @param tagName tag name to find
     * @return text content or null if not found
     */
    private String getElementTextContent(Element parent, String tagName) {
        NodeList nodeList = parent.getElementsByTagName(tagName);
        if (nodeList.getLength() > 0) {
            return nodeList.item(0).getTextContent().trim();
        }
        return null;
    }
}

