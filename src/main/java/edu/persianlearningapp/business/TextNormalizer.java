package edu.persianlearningapp.business;
import java.text.Normalizer;
public final class TextNormalizer {
    private TextNormalizer() {
    }
    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String clean = Normalizer.normalize(text, Normalizer.Form.NFC);
        clean = clean.replace('\u064A', '\u06CC');
        clean = clean.replace('\u0643', '\u06A9');
        clean = clean.replace("\u0640", "");
        clean = clean.replaceAll("[\u064B-\u0652\u0670]", "");
        clean = clean.replaceAll("[.,!?;:،۔؟؛«»\"()]", " ");
        clean = clean.replaceAll("(?U)\\s+", " ");
        return clean.trim();
    }
}