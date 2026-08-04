package il.cshaifasweng.OCSFMediatorExample.server;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;

import java.io.ByteArrayInputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

// The only class that turns an uploaded file's bytes into plain text. Isolates the parsing
// libraries the way GeminiService isolates Gemini, so adding another format is a one-place
// change. Always returns a String and never throws to its caller.
public class MaterialExtractor {

    // Hebrew text files saved by Notepad as "ANSI" land in this code page, not UTF-8.
    private static final String HEBREW_FALLBACK_CHARSET = "windows-1255";

    // Extracts the readable text from an uploaded file, chosen by its extension: PDF, DOCX or
    // TXT. Returns "" for an unsupported type, on any failure, or when the file holds no
    // extractable text (e.g. a scanned/image-only PDF) so callers can reject it cleanly.
    public static String extractText(byte[] data, String fileName) {
        if (data == null || data.length == 0) {
            return "";
        }
        try {
            switch (extensionOf(fileName)) {
                case "pdf":
                    return extractPdf(data);
                case "docx":
                    return extractDocx(data);
                case "txt":
                    return extractTxt(data);
                default:
                    // Whitelist, not a guess: a file renamed to something we don't parse must be
                    // rejected rather than ingested as garbage text.
                    return "";
            }
        } catch (Exception e) {
            System.err.println("Error extracting text from '" + fileName + "': " + e.getMessage());
            return "";
        }
    }

    // The file's extension, lower-cased and without the dot ("" when there isn't one).
    private static String extensionOf(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    // Pulls the selectable text out of a PDF. A scanned/image-only PDF yields nothing.
    private static String extractPdf(byte[] data) throws Exception {
        try (PDDocument document = PDDocument.load(data)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            return (text == null) ? "" : text.trim();
        }
    }

    // Pulls the text out of a Word .docx. POI walks the body, tables, lists and headers/footers.
    private static String extractDocx(byte[] data) throws Exception {
        try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(data));
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            String text = extractor.getText();
            return (text == null) ? "" : text.trim();
        }
    }

    // Decodes a plain text file. Guessing the encoding wrong doesn't fail loudly - it quietly
    // feeds mojibake into the bot's prompt - so honour a BOM when there is one, and otherwise
    // decode UTF-8 strictly and fall back to the Hebrew code page when that rejects the bytes.
    private static String extractTxt(byte[] data) {
        if (startsWith(data, (byte) 0xEF, (byte) 0xBB, (byte) 0xBF)) {
            return new String(data, 3, data.length - 3, StandardCharsets.UTF_8).trim();
        }
        if (startsWith(data, (byte) 0xFF, (byte) 0xFE)) {
            return new String(data, 2, data.length - 2, StandardCharsets.UTF_16LE).trim();
        }
        if (startsWith(data, (byte) 0xFE, (byte) 0xFF)) {
            return new String(data, 2, data.length - 2, StandardCharsets.UTF_16BE).trim();
        }
        try {
            CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT);
            return decoder.decode(ByteBuffer.wrap(data)).toString().trim();
        } catch (CharacterCodingException e) {
            // Not valid UTF-8, so it's a single-byte code page - Hebrew is the one we expect.
            return new String(data, Charset.forName(HEBREW_FALLBACK_CHARSET)).trim();
        }
    }

    // True when data opens with exactly these bytes (used to spot a byte-order mark).
    private static boolean startsWith(byte[] data, byte... prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}