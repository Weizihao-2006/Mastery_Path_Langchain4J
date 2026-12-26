package com.masterypath.learning.rag;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 从上传文件里抽取纯文本。支持 Markdown / TXT / PDF（文本型）。
 * 扫描版 PDF 没有文字层，需要 OCR，这里直接拒绝。
 */
@Component
public class DocumentTextExtractor {

    private static final long MAX_BYTES = 20L * 1024 * 1024;

    public ExtractedDocument extract(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "file is empty");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "file is too large; max 20MB");
        }

        String filename = file.getOriginalFilename() == null
                ? "document" : file.getOriginalFilename();
        String fileType = extension(filename);
        List<Page> pages = switch (fileType) {
            case "md", "markdown", "txt" -> List.of(new Page(1, readText(file)));
            case "pdf" -> readPdf(file);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "unsupported file type: " + fileType);
        };
        if (pages.stream().allMatch(p -> p.text().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "no extractable text; scanned PDFs need OCR first");
        }
        String title = filename.contains(".")
                ? filename.substring(0, filename.lastIndexOf('.')) : filename;
        return new ExtractedDocument(title, filename, fileType, pages);
    }

    private static String readText(MultipartFile file) {
        try {
            return new String(file.getBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "cannot read file: " + e.getMessage(), e);
        }
    }

    private static List<Page> readPdf(MultipartFile file) {
        try (PDDocument document = Loader.loadPDF(file.getBytes())) {
            // PDFBox skips pages with no content stream. Reserve their physical page numbers.
            List<Page> pages = IntStream.rangeClosed(1, document.getNumberOfPages())
                    .mapToObj(n -> new Page(n, "")).collect(Collectors.toCollection(ArrayList::new));
            StringWriter buffer = new StringWriter();
            new PDFTextStripper() {
                @Override
                protected void writePage() throws IOException {
                    super.writePage();
                    int number = getCurrentPageNo();
                    pages.set(number - 1, new Page(number, buffer.toString().strip()));
                    buffer.getBuffer().setLength(0);
                }
            }.writeText(document, buffer);
            return pages;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "cannot parse PDF: " + e.getMessage(), e);
        }
    }

    /**
     *
     * @param filename
     * @return 文件扩展名
     */
    private static String extension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    public record Page(int pageNumber, String text) {}

    public record ExtractedDocument(String title, String filename, String fileType, List<Page> pages) {
        public String text() {
            return pages.stream().map(Page::text).collect(Collectors.joining("\n"));
        }
    }
}
