package com.masterypath.learning.rag;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentTextExtractorTest {
    private final DocumentTextExtractor extractor = new DocumentTextExtractor();

    @Test
    void keepsBlankPagesAndOriginalNumbersWithoutLeakingTextBetweenPages() throws Exception {
        var document = extractor.extract(pdf("Testing", "", "Validation"));
        assertThat(document.pages()).containsExactly(new DocumentTextExtractor.Page(1, "Testing"),
                new DocumentTextExtractor.Page(2, ""), new DocumentTextExtractor.Page(3, "Validation"));
        assertThat(document.text()).isEqualTo("Testing\n\nValidation");
    }

    @Test
    void rejectsDocumentsWithoutText() throws Exception {
        var file = pdf("", "");
        assertThatThrownBy(() -> extractor.extract(file))
                .isInstanceOf(ResponseStatusException.class).hasMessageContaining("OCR");
    }

    private MockMultipartFile pdf(String... texts) throws IOException {
        try (var doc = new PDDocument(); var bytes = new ByteArrayOutputStream()) {
            for (String text : texts) {
                var page = new PDPage();
                doc.addPage(page);
                if (text.isEmpty()) continue;
                try (var stream = new PDPageContentStream(doc, page)) {
                    stream.beginText();
                    stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    stream.newLineAtOffset(30, 500);
                    stream.showText(text);
                    stream.endText();
                }
            }
            doc.save(bytes);
            return new MockMultipartFile("file", "course.pdf", "application/pdf", bytes.toByteArray());
        }
    }
}
