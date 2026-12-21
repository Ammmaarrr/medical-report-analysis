package com.healthtech.report.analysis;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Takes the "Diagnosis:" line and flags malignancy wording. */
public class PathologyProcessor extends AbstractReportProcessor {

    private static final Pattern DIAGNOSIS = Pattern.compile("(?im)^\\s*diagnosis\\s*:\\s*(.+)$");
    private static final List<String> ALERT_WORDS = List.of("malignant", "carcinoma", "metastas", "dysplasia");

    @Override
    public String category() {
        return "PATHOLOGY";
    }

    @Override
    protected List<String> keywords() {
        return List.of("biopsy", "specimen", "histology", "pathology", "diagnosis", "tissue");
    }

    @Override
    protected Findings readFindings(String text) {
        Matcher m = DIAGNOSIS.matcher(text);
        String diagnosis = m.find() ? m.group(1).trim() : "no diagnosis recorded";
        boolean abnormal = mentionsUnnegated(diagnosis, ALERT_WORDS);
        return new Findings("Diagnosis: " + diagnosis, abnormal);
    }
}
