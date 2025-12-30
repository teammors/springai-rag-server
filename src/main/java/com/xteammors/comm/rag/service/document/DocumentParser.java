package com.xteammors.comm.rag.service.document;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class DocumentParser {

    private static final Logger log = LoggerFactory.getLogger(DocumentParser.class);

    /**
     * Analyze uploaded documents
     */
    public String parseDocument(MultipartFile file) throws IOException {
        String filename = file.getOriginalFilename();
        String extension = getFileExtension(filename);

        return switch (extension.toLowerCase()) {
            case ".pdf" -> parsePdf(file);
            case ".doc" -> parseDoc(file);
            case ".docx" -> parseDocx(file);
            case ".txt" -> parseText(file);
            default -> throw new IllegalArgumentException("Unsupported file format: " + extension);
        };
    }

    /**
     * Analyze PDF files
     */
    private String parsePdf(MultipartFile file) throws IOException {
        try (PDDocument document = Loader.loadPDF(new RandomAccessReadBuffer(file.getInputStream()))) {
            if (document.isEncrypted()) {
                log.warn("The PDF file is encrypted, try removing password restrictions");
                document.setAllSecurityToBeRemoved(true);
            }
            
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true); // Sort by position to improve extraction quality
            stripper.setStartPage(1);
            stripper.setEndPage(document.getNumberOfPages());
            
            String text = stripper.getText(document);
            log.info("PDF parsing completed, pages: {}, extracted characters: {}", document.getNumberOfPages(), text.length());
            
            if (text.trim().isEmpty()) {
                log.warn("PDF extraction content is empty, it may be a scanned copy or a pure image PDF");
                return "（PDF content extraction is empty, it may be scanned copies or images）";
            }
            
            return text;
        } catch (Exception e) {
            log.error("PDF parsing failed", e);
            throw new IOException("PDF parsing failed: " + e.getMessage(), e);
        }
    }

    /**
     * Analyze DOC files
     */
    private String parseDoc(MultipartFile file) throws IOException {
        try (HWPFDocument document = new HWPFDocument(file.getInputStream());
             WordExtractor extractor = new WordExtractor(document)) {
            return extractor.getText();
        }
    }

    /**
     * Analyze DOCX files
     */
    private String parseDocx(MultipartFile file) throws IOException {
        try (XWPFDocument document = new XWPFDocument(file.getInputStream());
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }

    /**
     * Analyze text files
     */
    private String parseText(MultipartFile file) throws IOException {
        return new String(file.getBytes(), StandardCharsets.UTF_8);
    }

    /**
     * Get file extension
     */
    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf("."));
    }

    /**
     * Split long text into chunks suitable for processing
     */
    public List<String> splitIntoChunks(String text, int chunkSize, int overlap) {
        List<String> sentences = splitIntoSentences(text);
        List<String> chunks = new java.util.ArrayList<>();
        StringBuilder chunk = new StringBuilder();

        for (String sentence : sentences) {
            if (chunk.length() + sentence.length() > chunkSize) {
                if (chunk.length() > 0) {
                    chunks.add(chunk.toString().trim());
                    // Keep the overlap section
                    String lastPart = chunk.toString();
                    String[] words = lastPart.split("\\s+");
                    chunk = new StringBuilder();
                    int overlapCount = Math.min(words.length, overlap);
                    for (int i = words.length - overlapCount; i < words.length; i++) {
                        chunk.append(words[i]).append(" ");
                    }
                }
            }
            chunk.append(sentence).append(" ");
        }

        if (chunk.length() > 0) {
            chunks.add(chunk.toString().trim());
        }

        return chunks;
    }

    private List<String> splitIntoSentences(String text) {
        // Simple sentence segmentation
        String[] sentences = text.split("[。！？.!?]");
        return java.util.Arrays.stream(sentences)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}