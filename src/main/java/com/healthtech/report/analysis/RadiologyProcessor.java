package com.healthtech.report.analysis;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Takes the "Impression:" line and flags words that usually need follow-up. */
public class RadiologyProcessor extends AbstractReportProcessor {

    private static final Pattern IMPRESSION = Pattern.compile("(?im)^\\s*impression\\s*:\\s*(.+)$");
    private static final List<String> ALERT_WORDS = List.of("fracture", "mass", "lesion", "opacity", "hemorrhage");

    @Override
    public String category() {
        return "RADIOLOGY";
    }

    @Override
    protected List<String> keywords() {
        return List.of("x-ray", "mri", "ct scan", "ultrasound", "impression", "radiolog");
    }

    @Override
    protected Findings readFindings(String text) {
        Matcher m = IMPRESSION.matcher(text);
        String impression = m.find() ? m.group(1).trim() : "no impression recorded";
        boolean abnormal = mentionsUnnegated(impression, ALERT_WORDS);
        return new Findings("Impression: " + impression, abnormal);
    }
}
