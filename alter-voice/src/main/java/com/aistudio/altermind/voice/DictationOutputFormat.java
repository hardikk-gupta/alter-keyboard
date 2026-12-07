package com.aistudio.altermind.voice;

import java.text.Normalizer;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Final display text only. Never mutates recognizer state, audio or the raw draft. */
final class DictationOutputFormat {
    private static final Pattern PROTECTED = Pattern.compile(
        "`[^`]*`|(?i:https?://|www\\.)[^\\s<>]+|[\\p{L}\\p{M}\\p{N}._%+-]+@[\\p{L}\\p{M}\\p{N}.-]+\\.[\\p{L}]{2,}");
    private static final Pattern DEVANAGARI = Pattern.compile(
        "[\\u0900-\\u097f]+(?:[\\u200c\\u200d][\\u0900-\\u097f]+)*|[।॥]");
    private static final String DIGIT = "zero|one|two|three|four|five|six|seven|eight|nine";
    private static final String TEENS = "ten|eleven|twelve|thirteen|fourteen|fifteen|sixteen|seventeen|eighteen|nineteen";
    private static final String TENS = "twenty|thirty|forty|fifty|sixty|seventy|eighty|ninety";
    private static final String NUMBER = "(?:[0-9]{1,8}|" + TEENS + "|(?:" + TENS
        + ")(?:[- ](?:" + DIGIT + "))?|" + DIGIT + ")";
    private static final String DECIMAL_PART = "(?:(?:" + DIGIT + ")(?:[ \\t]+(?:" + DIGIT
        + ")){1,7}|" + NUMBER + ")";
    private static final String SEPARATOR = "[ \\t]+(?:point|dot)[ \\t]+";
    private static final String HINDI_DIGIT = "शून्य|एक|दो|तीन|चार|पाँच|पांच|छह|छः|सात|आठ|नौ";
    private static final String LOAN_NUMBER =
        "ज़ीरो|जीरो|वन|टू|थ्री|फोर|फ़ोर|फाइव|फ़ाइव|सिक्स|सेवन|एट|नाइन|थर्टीन";
    private static final String HINDI_NUMBER = "(?:[०-९]{1,8}|" + HINDI_DIGIT + "|" + LOAN_NUMBER + ")";
    private static final String HINDI_SEPARATOR = "[ \\t]+(?:दशमलव|पॉइंट|पॉइन्ट|प्वाइंट|डॉट|point|dot)[ \\t]+";
    private static final Pattern DECIMAL = decimalPattern(NUMBER, SEPARATOR, DECIMAL_PART);
    private static final Pattern HINDI_DECIMAL = decimalPattern(
        "(?:" + HINDI_NUMBER + "|" + NUMBER + ")", HINDI_SEPARATOR,
        "(?:(?:" + HINDI_DIGIT + ")(?:[ \\t]+(?:" + HINDI_DIGIT + ")){1,7}|"
            + HINDI_NUMBER + "|" + DECIMAL_PART + ")");
    private static final Pattern SPLIT_SEPARATOR = Pattern.compile("(?i)" + SEPARATOR);
    private static final Pattern SPLIT_HINDI_SEPARATOR = Pattern.compile("(?i)" + HINDI_SEPARATOR);
    private static final String[] CONSONANTS = {
        "k", "kh", "g", "gh", "ng", "ch", "chh", "j", "jh", "ny", "t", "th", "d", "dh",
        "n", "t", "th", "d", "dh", "n", "n", "p", "ph", "b", "bh", "m", "y", "r", "r",
        "l", "l", "l", "v", "sh", "sh", "s", "h"
    }; // U+0915 through U+0939
    private static final String[] NUKTA = {"q", "kh", "gh", "z", "d", "dh", "f", "y"};
    private static final Map<String, String> COMMON = new HashMap<>();

    static {
        String[][] rows = {
            {"आज", "aaj"}, {"है", "hai"}, {"हैं", "hain"}, {"मैं", "main"}, {"में", "mein"},
            {"हाँ", "haan"}, {"नहीं", "nahi"}, {"नही", "nahi"}, {"आप", "aap"}, {"और", "aur"},
            {"वह", "woh"}, {"वो", "woh"}, {"वाले", "waale"}, {"क्या", "kya"}, {"क्यों", "kyun"},
            {"मतलब", "matlab"}, {"करना", "karna"}, {"करने", "karne"}, {"करता", "karta"},
            {"रखना", "rakhna"}, {"समझना", "samajhna"}, {"लिखना", "likhna"}, {"देखना", "dekhna"},
            {"मीटिंग", "meeting"}, {"सॉनेट", "Sonnet"}, {"सॉन्नेट", "Sonnet"}, {"सॉनेट्", "Sonnet"},
            {"जीपीटी", "GPT"}, {"वर्जन", "version"}, {"वर्ज़न", "version"},
            {"पॉइंट", "point"}, {"पॉइन्ट", "point"}, {"प्वाइंट", "point"}, {"पॉइण्ट", "point"},
            {"डॉट", "dot"}, {"फाइव", "five"}, {"फ़ाइव", "five"},
            {"ज़ीरो", "zero"}, {"जीरो", "zero"}, {"वन", "one"}, {"टू", "two"}, {"थ्री", "three"},
            {"फोर", "four"}, {"फ़ोर", "four"}, {"सिक्स", "six"}, {"सेवन", "seven"},
            {"एट", "eight"}, {"नाइन", "nine"}, {"थर्टीन", "thirteen"},
        };
        for (String[] row : rows) COMMON.put(row[0], row[1]);
    }

    private DictationOutputFormat() {}

    private static Pattern decimalPattern(String first, String separator, String rest) {
        return Pattern.compile("(?i)(?<![\\p{L}\\p{M}\\p{N}_])(?<![0-9०-९]\\.)"
            + first + "(?:" + separator + rest + "){1,7}(?![\\p{L}\\p{M}\\p{N}_]|\\.[0-9०-९])");
    }

    static String format(String text, boolean romanHindi) {
        Matcher protectedText = PROTECTED.matcher(text);
        StringBuilder out = new StringBuilder(text.length());
        int start = 0;
        while (protectedText.find()) {
            out.append(formatProse(text.substring(start, protectedText.start()), romanHindi));
            out.append(protectedText.group());
            start = protectedText.end();
        }
        return out.append(formatProse(text.substring(start), romanHindi)).toString();
    }

    private static String formatProse(String text, boolean romanHindi) {
        String result = romanHindi ? romanize(normalizeDecimals(text, HINDI_DECIMAL, SPLIT_HINDI_SEPARATOR)) : text;
        return normalizeDecimals(result, DECIMAL, SPLIT_SEPARATOR);
    }

    private static String normalizeDecimals(String text, Pattern pattern, Pattern separator) {
        Matcher decimals = pattern.matcher(text);
        StringBuffer out = new StringBuffer(text.length());
        while (decimals.find()) {
            String[] parts = separator.split(decimals.group());
            StringBuilder number = new StringBuilder();
            for (String part : parts) {
                if (number.length() > 0) number.append('.');
                number.append(readNumber(part.toLowerCase(Locale.ROOT)));
            }
            decimals.appendReplacement(out, Matcher.quoteReplacement(number.toString()));
        }
        return decimals.appendTail(out).toString();
    }

    private static String readNumber(String part) {
        if (part.charAt(0) >= '0' && part.charAt(0) <= '9') return part;
        if (part.charAt(0) >= '०' && part.charAt(0) <= '९') {
            StringBuilder number = new StringBuilder();
            for (int i = 0; i < part.length(); i++) number.append((char) ('0' + part.charAt(i) - '०'));
            return number.toString();
        }
        String[] words = part.split("[- \\t]+");
        int hindi = indexOf(HINDI_DIGIT, words[0]);
        if (hindi >= 0) {
            String digits = "012345566789"; // Orthographic variants of five and six share their digit.
            StringBuilder number = new StringBuilder().append(digits.charAt(hindi));
            for (int i = 1; i < words.length; i++) number.append(digits.charAt(indexOf(HINDI_DIGIT, words[i])));
            return number.toString();
        }
        String loan = COMMON.get(Normalizer.normalize(part, Normalizer.Form.NFC));
        if (loan != null) return readNumber(loan);
        int digit = indexOf(DIGIT, words[0]);
        if (digit >= 0) {
            StringBuilder number = new StringBuilder().append(digit);
            for (int i = 1; i < words.length; i++) number.append(indexOf(DIGIT, words[i]));
            return number.toString();
        }
        int teen = indexOf(TEENS, words[0]);
        if (teen >= 0) return Integer.toString(10 + teen);
        int tens = indexOf(TENS, words[0]);
        return Integer.toString(20 + 10 * tens + (words.length == 1 ? 0 : indexOf(DIGIT, words[1])));
    }

    private static int indexOf(String options, String word) {
        String[] values = options.split("\\|");
        for (int i = 0; i < values.length; i++) if (values[i].equals(word)) return i;
        return -1;
    }

    private static String romanize(String text) {
        Matcher words = DEVANAGARI.matcher(text);
        StringBuffer out = new StringBuffer(text.length());
        while (words.find()) words.appendReplacement(out, Matcher.quoteReplacement(romanWord(words.group())));
        return words.appendTail(out).toString();
    }

    private static String romanWord(String original) {
        String word = Normalizer.normalize(original, Normalizer.Form.NFC);
        String common = COMMON.get(word);
        if (common != null) return common;
        StringBuilder out = new StringBuilder(word.length());
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            String vowel = vowel(c);
            if (vowel != null) { out.append(vowel); continue; }
            if (c >= '०' && c <= '९') { out.append((char) ('0' + c - '०')); continue; }
            if (c == '।' || c == '॥') { out.append('.'); continue; }
            if (c == 'ं' || c == 'ँ') {
                char next = i + 1 < word.length() ? word.charAt(i + 1) : 0;
                out.append(next >= 'प' && next <= 'म' ? 'm' : 'n');
                continue;
            }
            if (c == 'ः') { out.append('h'); continue; }
            if (c == '्' || c == '\u200c' || c == '\u200d') continue;
            String consonant = consonant(c);
            if (consonant == null) return original; // Unhandled Sanskrit/Vedic marks: don't silently lose text.
            boolean conjunctTail = i > 0 && (word.charAt(i - 1) == '्' || word.charAt(i - 1) == '\u200d');
            if (i + 1 < word.length() && word.charAt(i + 1) == '़') {
                consonant = modifiedConsonant(c, consonant);
                i++;
            }
            out.append(consonant);
            char next = i + 1 < word.length() ? word.charAt(i + 1) : 0;
            if (next == '्') { i++; continue; }
            if (next >= 'ा' && next <= 'ौ' && vowel(next) != null) {
                out.append(vowel(next));
                i++;
            } else if (consonant(next) != null || next == 'ं' || next == 'ँ' || next == 'ः'
                || ((out.length() == consonant.length() || conjunctTail) && next == 0)) {
                out.append('a');
            }
        }
        return out.toString();
    }

    private static String consonant(char c) {
        if (c >= 'क' && c <= 'ह') return CONSONANTS[c - 'क'];
        if (c >= 'क़' && c <= 'य़') return NUKTA[c - 'क़'];
        return null;
    }

    private static String modifiedConsonant(char c, String fallback) {
        switch (c) {
            case 'क': return "q";
            case 'ख': return "kh";
            case 'ग': return "gh";
            case 'ज': return "z";
            case 'ड': return "d";
            case 'ढ': return "dh";
            case 'फ': return "f";
            case 'य': return "y";
            default: return fallback;
        }
    }

    private static String vowel(char c) {
        switch (c) {
            case 'अ': return "a";
            case 'आ': case 'ा': return "aa";
            case 'इ': case 'ि': return "i";
            case 'ई': case 'ी': return "ee";
            case 'उ': case 'ु': return "u";
            case 'ऊ': case 'ू': return "oo";
            case 'ऋ': case 'ृ': return "ri";
            case 'ए': case 'े': case 'ऎ': case 'ॆ': return "e";
            case 'ऐ': case 'ै': return "ai";
            case 'ओ': case 'ो': case 'ऑ': case 'ॉ': case 'ऒ': case 'ॊ': return "o";
            case 'औ': case 'ौ': return "au";
            default: return null;
        }
    }
}
