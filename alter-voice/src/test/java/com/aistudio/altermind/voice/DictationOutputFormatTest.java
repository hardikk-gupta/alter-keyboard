package com.aistudio.altermind.voice;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class DictationOutputFormatTest {
    @Test public void writesVersionDigitsAndKeepsLeadingZeroes() {
        assertEquals("Sonnet 5.5", DictationOutputFormat.format("Sonnet five point five", false));
        assertEquals("Try GPT 5.01.", DictationOutputFormat.format("Try GPT five point zero one.", false));
        assertEquals("version 2.0.13", DictationOutputFormat.format("version two dot zero point thirteen", false));
        assertEquals("3.25 and 4.05.", DictationOutputFormat.format("three point twenty-five and four point 05.", false));
        assertEquals("Sonnet 5.5, GPT 5.01 and version 2.0.13.",
            DictationOutputFormat.format("Sonnet 5.5, GPT 5.01 and version 2.0.13.", false));
    }

    @Test public void turnsOnlyHindiRunsIntoRomanLetters() {
        assertEquals("aaj meeting hai.", DictationOutputFormat.format("आज meeting है।", true));
        assertEquals("aaj Sonnet 5.5 try karo.", DictationOutputFormat.format("आज Sonnet five point five try करो।", true));
        assertEquals("kal Seema se baat karo.", DictationOutputFormat.format("कल Seema से बात करो।", true));
        assertEquals("Aaj kya scene hai?", DictationOutputFormat.format("Aaj kya scene hai?", true));
        assertEquals("aap kahaan hain?", DictationOutputFormat.format("आप कहाँ हैं?", true));
        assertEquals("meeting", DictationOutputFormat.format("मीटिंग", true));
    }

    @Test public void handlesNativeNumbersAndRecognizedLoanwords() {
        assertEquals("Sonnet 5.5", DictationOutputFormat.format("सॉनेट फाइव पॉइंट फाइव", true));
        assertEquals("Sonnet 5.5", DictationOutputFormat.format("सॉनेट पाँच पॉइंट पांच", true));
        assertEquals("Sonnet 5.5", DictationOutputFormat.format("सॉनेट पाँच पॉइंट फ़ाइव", true));
        assertEquals("version 2.0.13", DictationOutputFormat.format("वर्जन २ डॉट ० डॉट थर्टीन", true));
        assertEquals("Sonnet 5.5", DictationOutputFormat.format("Sonnet ५ point five", true));
        assertEquals("GPT 5.01", DictationOutputFormat.format("जीपीटी पाँच दशमलव शून्य एक", true));
        assertEquals("version 2.0.13", DictationOutputFormat.format("वर्ज़न २ डॉट ० डॉट १३", true));
    }

    @Test public void leavesOrdinarySpeechAndOtherScriptsAlone() {
        assertEquals("I made a point yesterday. One on one.", DictationOutputFormat.format(
            "I made a point yesterday. One on one.", false));
        assertEquals("five point plan, version five.", DictationOutputFormat.format("five point plan, version five.", false));
        assertEquals("आज meeting है।", DictationOutputFormat.format("आज meeting है।", false));
        assertEquals("Hey বাংলা 🙂", DictationOutputFormat.format("Hey বাংলা 🙂", true));
        assertEquals("aaj 4.5", DictationOutputFormat.format("आज ४.५", true));
    }

    @Test public void preservesCodeUrlsAndEmails() {
        String literals = "`आज five point five` https://example.com/आज name@उदाहरण.com";
        assertEquals(literals + " Sonnet 5.5", DictationOutputFormat.format(literals + " Sonnet five point five", true));
    }
}
