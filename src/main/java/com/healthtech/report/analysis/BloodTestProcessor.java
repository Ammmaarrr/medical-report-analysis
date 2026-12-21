package com.healthtech.report.analysis;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads "Name: value unit" lines and compares known markers against adult reference ranges. */
public class BloodTestProcessor extends AbstractReportProcessor {

    private static final Map<String, Range> RANGES = Map.of(
            "hemoglobin", new Range(12.0, 17.5),
            "wbc", new Range(4.0, 11.0),
            "platelets", new Range(150, 450),
            "glucose", new Range(70, 140));
    private static final Pattern LINE = Pattern.compile("(?im)^\\s*([a-z ]+?)\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");

    private record Range(double low, double high) {
    }

    @Override
    public String category() {
        return "BLOOD_TEST";
    }

    @Override
    protected List<String> keywords() {
        return List.of("hemoglobin", "wbc", "platelets", "glucose", "cbc", "blood");
    }

    @Override
    protected Findings readFindings(String text) {
        List<String> flagged = new ArrayList<>();
        int checked = 0;
        Matcher m = LINE.matcher(text);
        while (m.find()) {
            Range range = RANGES.get(m.group(1).trim().toLowerCase(Locale.ROOT));
            if (range == null) {
                continue;
            }
            checked++;
            double value = Double.parseDouble(m.group(2));
            if (value < range.low() || value > range.high()) {
                flagged.add(m.group(1).trim() + "=" + m.group(2) + (value < range.low() ? " (low)" : " (high)"));
            }
        }
        String summary = flagged.isEmpty()
                ? checked + " markers checked, all in range"
                : checked + " markers checked, out of range: " + String.join(", ", flagged);
        return new Findings(summary, !flagged.isEmpty());
    }
}
