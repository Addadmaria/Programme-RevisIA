package org.revisia.course;

import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

class PdfTextExtractorTest {
    private final PdfTextExtractor extractor = new PdfTextExtractor();
    @Test void rejectsNonPdfEvenIfFilenameWouldLookValid() {
        assertThrows(ResponseStatusException.class, () -> extractor.extract("un fichier texte, pas un PDF".getBytes(StandardCharsets.UTF_8)));
    }
    @Test void extractsActualPdfText() throws Exception {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(); document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.beginText(); content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(50, 750);
                content.showText("REST utilise les methodes HTTP. GraphQL permet de choisir les champs demandes.");
                content.endText();
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream(); document.save(output);
            assertTrue(extractor.extract(output.toByteArray()).contains("GraphQL"));
        }
    }
    @Test void rejectsImageOnlyOrEmptyPdf() throws Exception {
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            ByteArrayOutputStream output = new ByteArrayOutputStream(); document.save(output);
            ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> extractor.extract(output.toByteArray()));
            assertTrue(error.getReason().contains("OCR"));
        }
    }
}
