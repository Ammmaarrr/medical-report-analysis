package com.healthtech.report.upload;

import com.healthtech.report.model.ReportFormat;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Flat JSON only: every {@code "key": "value"} or {@code "key": 12.5} pair becomes a "key: value" line. */
public class JsonExtractor implements ContentExtractor {

    private static final Pattern PAIR = Pattern.compile("\"([^\"]+)\"\\s*:\\s*(?:\"([^\"]*)\"|([-\\d.]+))");

    @Override
    public ReportFormat format() {
        return ReportFormat.JSON;
    }

    @Override
    public String extract(String rawContent) {
        StringBuilder out = new StringBuilder();
        Matcher m = PAIR.matcher(rawContent);
        while (m.find()) {
            String value = m.group(2) != null ? m.group(2) : m.group(3);
            out.append(m.group(1)).append(": ").append(value).append('\n');
        }
        return out.toString().trim();
    }
}
