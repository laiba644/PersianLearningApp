package edu.persianlearningapp.business;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;
class TextNormalizerTest {
    @Test
    void normalizesEquivalentArabicLetters() {
        assertEquals("یکی", TextNormalizer.normalize("يكي"));
    }
    @Test
    void normalizesDecomposedUnicodeText() {
        assertEquals("آب", TextNormalizer.normalize("ا\u0653ب"));
    }
    @Test
    void removesDiacriticsAndElongation() {
        assertEquals("کتاب", TextNormalizer.normalize("کِـتَاب"));
    }
    @Test
    void normalizesWhitespaceAndPunctuation() {
        assertEquals("آب نان", TextNormalizer.normalize("  آب،\t\u00A0نان؟  "));
        assertEquals("آب نان", TextNormalizer.normalize("آب،نان"));
    }
    @Test
    void normalizesMissingOrBlankTextToEmptyString() {
        assertEquals("", TextNormalizer.normalize(null));
        assertEquals("", TextNormalizer.normalize(" \t\n "));
    }
}