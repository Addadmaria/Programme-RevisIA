package org.revisia.course;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;

@Component
public class PdfTextExtractor {
    static final int MAX_BYTES = 10 * 1024 * 1024;
    static final int MAX_CHARS = 120_000;

    public String extract(byte[] bytes) {
        if (bytes.length == 0 || bytes.length > MAX_BYTES) {
            throw invalid("Le PDF doit être non vide et ne pas dépasser 10 Mo.");
        }
        if (bytes.length < 5 || !"%PDF-".equals(new String(bytes, 0, 5, StandardCharsets.US_ASCII))) {
            throw invalid("Le fichier envoyé n'est pas un document PDF.");
        }
        try (PDDocument document = Loader.loadPDF(bytes)) {
            if (document.isEncrypted()) throw invalid("Les PDF chiffrés ne sont pas acceptés.");
            if (document.getNumberOfPages() == 0 || document.getNumberOfPages() > 200) {
                throw invalid("Le cours doit contenir entre 1 et 200 pages.");
            }
            LimitedWriter writer = new LimitedWriter();
            new PDFTextStripper().writeText(document, writer);
            String text = writer.toString().strip();
            if (text.length() < 40) throw invalid("Ce PDF contient trop peu de texte exploitable. Utilisez un PDF textuel, ou appliquez d'abord un OCR au document scanné.");
            return text;
        } catch (TextLimitException exception) {
            throw invalid("Le texte du cours dépasse 120 000 caractères. Divisez le cours en plusieurs PDF.");
        } catch (IOException | IllegalArgumentException exception) {
            throw invalid("Le PDF est illisible, endommagé ou protégé par un mot de passe.");
        }
    }
    private static ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
    private static final class TextLimitException extends IOException {}
    private static final class LimitedWriter extends Writer {
        private final StringBuilder buffer = new StringBuilder();
        @Override public void write(char[] data, int offset, int length) throws IOException {
            if (buffer.length() + length > MAX_CHARS) throw new TextLimitException();
            buffer.append(data, offset, length);
        }
        @Override public void flush() {}
        @Override public void close() {}
        @Override public String toString() { return buffer.toString(); }
    }
}
