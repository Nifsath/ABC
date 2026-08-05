package com.example.handconnect;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Maps TLFS23 sign labels (e.g. "124_Nai", "32_Ka") to Tamil script characters.
 * Folder numbers 1–247 correspond to the TLFS23 dataset character order.
 */
public final class TamilSignMapper {

    private static final Pattern LABEL_NUMBER = Pattern.compile("^(\\d+)[_-]");

    // TLFS23 folder order: 1=அ … 247=னௌ (248 is Background, excluded from classifier)
    private static final String[] TAMIL_BY_FOLDER = {
            "அ", "ஆ", "இ", "ஈ", "உ", "ஊ", "எ", "ஏ", "ஐ", "ஒ", "ஓ", "ஔ", "ஃ",
            "க்", "ங்", "ச்", "ஞ்", "ட்", "ண்", "த்", "ந்", "ப்", "ம்", "ய்", "ர்", "ல்", "வ்", "ழ்", "ள்", "ற்", "ன்",
            "க", "கா", "கி", "கீ", "கு", "கூ", "கெ", "கே", "கை", "கொ", "கோ", "கௌ",
            "ங", "ஙா", "ஙி", "ஙீ", "ஙு", "ஙூ", "ஙெ", "ஙே", "ஙை", "ஙொ", "ஙோ", "ஙௌ",
            "ச", "சா", "சி", "சீ", "சு", "சூ", "செ", "சே", "சை", "சொ", "சோ", "சௌ",
            "ஞ", "ஞா", "ஞி", "ஞீ", "ஞு", "ஞூ", "ஞெ", "ஞே", "ஞை", "ஞொ", "ஞோ", "ஞௌ",
            "ட", "டா", "டி", "டீ", "டு", "டூ", "டெ", "டே", "டை", "டொ", "டோ", "டௌ",
            "ண", "ணா", "ணி", "ணீ", "ணு", "ணூ", "ணெ", "ணே", "ணை", "ணொ", "ணோ", "ணௌ",
            "த", "தா", "தி", "தீ", "து", "தூ", "தெ", "தே", "தை", "தொ", "தோ", "தௌ",
            "ந", "நா", "நி", "நீ", "நு", "நூ", "நெ", "நே", "நை", "நொ", "நோ", "நௌ",
            "ப", "பா", "பி", "பீ", "பு", "பூ", "பெ", "பே", "பை", "பொ", "போ", "பௌ",
            "ம", "மா", "மி", "மீ", "மு", "மூ", "மெ", "மே", "மை", "மொ", "மோ", "மௌ",
            "ய", "யா", "யி", "யீ", "யு", "யூ", "யெ", "யே", "யை", "யொ", "யோ", "யௌ",
            "ர", "ரா", "ரி", "ரீ", "ரு", "ரூ", "ரெ", "ரே", "ரை", "ரொ", "ரோ", "ரௌ",
            "ல", "லா", "லி", "லீ", "லு", "லூ", "லெ", "லே", "லை", "லொ", "லோ", "லௌ",
            "வ", "வா", "வி", "வீ", "வு", "வூ", "வெ", "வே", "வை", "வொ", "வோ", "வௌ",
            "ழ", "ழா", "ழி", "ழீ", "ழு", "ழூ", "ழெ", "ழே", "ழை", "ழொ", "ழோ", "ழௌ",
            "ள", "ளா", "ளி", "ளீ", "ளு", "ளூ", "ளெ", "ளே", "ளை", "ளொ", "ளோ", "ளௌ",
            "ற", "றா", "றி", "றீ", "று", "றூ", "றெ", "றே", "றை", "றொ", "றோ", "றௌ",
            "ன", "னா", "னி", "னீ", "னு", "னூ", "னெ", "னே", "னை", "னொ", "னோ", "னௌ"
    };

    private TamilSignMapper() {
    }

    /** Extract phonetic part from raw label, e.g. "124_Nai" → "Nai", "119-Nī" → "Nī". */
    public static String extractPhonetic(String rawLabel) {
        if (rawLabel == null || rawLabel.isEmpty()) {
            return rawLabel;
        }
        int sep = rawLabel.indexOf('_');
        if (sep == -1) {
            sep = rawLabel.indexOf('-');
        }
        if (sep != -1 && sep + 1 < rawLabel.length()) {
            return rawLabel.substring(sep + 1);
        }
        return rawLabel;
    }

    /** Extract folder number from raw label, e.g. "124_Nai" → 124. */
    public static int extractFolderNumber(String rawLabel) {
        if (rawLabel == null) {
            return -1;
        }
        Matcher matcher = LABEL_NUMBER.matcher(rawLabel.trim());
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException ignored) {
                return -1;
            }
        }
        return -1;
    }

    /** Convert a classifier label to its Tamil script character. */
    public static String toTamil(String rawLabel) {
        int folderNum = extractFolderNumber(rawLabel);
        if (folderNum >= 1 && folderNum <= TAMIL_BY_FOLDER.length) {
            return TAMIL_BY_FOLDER[folderNum - 1];
        }
        return extractPhonetic(rawLabel);
    }

    /** Build display string: Tamil character with phonetic hint, e.g. "நை (Nai)". */
    public static String toDisplayLabel(String rawLabel) {
        String tamil = toTamil(rawLabel);
        String phonetic = extractPhonetic(rawLabel);
        if (tamil.equals(phonetic)) {
            return tamil;
        }
        return String.format(Locale.US, "%s (%s)", tamil, phonetic);
    }
}
