package il.cshaifasweng.OCSFMediatorExample.server;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

// The only class that turns an uploaded file's bytes into plain text. Isolates the PDF
// library the way GeminiService isolates Gemini, so adding other formats later is a
// one-place change. Always returns a String and never throws to its caller.
public class MaterialExtractor {

    // Extracts the selectable text from a PDF. Returns "" on any failure or if the PDF has
    // no extractable text (e.g. a scanned/image-only PDF) so callers can reject it cleanly.
    public static String extractText(byte[] data, String fileName) {
        if (data == null || data.length == 0) {
            return "";
        }
        try (PDDocument document = PDDocument.load(data)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            return (text == null) ? "" : text.trim();
        } catch (Exception e) {
            System.err.println("Error extracting text from '" + fileName + "': " + e.getMessage());
            return "";
        }
    }
}