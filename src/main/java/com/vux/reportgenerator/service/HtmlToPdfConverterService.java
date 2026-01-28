package com.vux.reportgenerator.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.xhtmlrenderer.pdf.ITextRenderer;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Service for converting HTML files to PDF format.
 */
@Service
public class HtmlToPdfConverterService {

    private static final Logger logger = LoggerFactory.getLogger(HtmlToPdfConverterService.class);

    /**
     * Converts an HTML file to PDF format.
     *
     * @param htmlFilePath path to the HTML file
     * @return path to the generated PDF file
     * @throws IOException if conversion fails
     */
    public Path convertHtmlToPdf(Path htmlFilePath) throws IOException {
        logger.info("Converting HTML to PDF: {}", htmlFilePath);

        try {
            String htmlContent = Files.readString(htmlFilePath);

            // Parse and clean HTML with Jsoup to ensure well-formed XHTML
            Document document = Jsoup.parse(htmlContent);
            document.outputSettings().syntax(Document.OutputSettings.Syntax.xml);
            String xhtml = document.html();

            String htmlFileName = htmlFilePath.getFileName().toString();
            String pdfFileName = htmlFileName.replaceAll("\\.(html|htm)$", ".pdf");
            Path pdfFilePath = htmlFilePath.getParent().resolve(pdfFileName);

            try (FileOutputStream os = new FileOutputStream(pdfFilePath.toFile())) {
                ITextRenderer renderer = new ITextRenderer();

                String baseUrl = htmlFilePath.getParent().toUri().toURL().toString();
                renderer.setDocumentFromString(xhtml, baseUrl);

                renderer.layout();
                renderer.createPDF(os);
            }

            logger.info("Successfully converted HTML to PDF: {}", pdfFilePath);

            return pdfFilePath;
        } catch (Exception e) {
            logger.error("Failed to convert HTML to PDF: {}", htmlFilePath, e);
            throw new IOException("HTML to PDF conversion failed: " + e.getMessage(), e);
        }
    }

    /**
     * Checks if a file is an HTML file based on its extension.
     *
     * @param filePath the file path to check
     * @return true if the file is HTML, false otherwise
     */
    public boolean isHtmlFile(Path filePath) {
        String fileName = filePath.getFileName().toString().toLowerCase();
        return fileName.endsWith(".html") || fileName.endsWith(".htm");
    }
}

