package com.healthtech.report.analysis;

import com.healthtech.report.model.MedicalReport;
import com.healthtech.report.result.AnalysisResult;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Template for processors. Subclasses supply keywords and the category-specific reading of the text;
 * this class owns scoring and result building, so the three concrete processors stay tiny.
 */
public abstract class AbstractReportProcessor implements ReportProcessor {

    private static final Pattern NEGATION_PREFIX = Pattern.compile("\\b(no|without|negative for|absence of)\\b");

    /** What a subclass finds in the text. */
    protected record Findings(String summary, boolean abnormal) {
    }

    protected abstract List<String> keywords();

    /**
     * True if any alert word appears without a negation earlier in the same sentence,
     * so "no hemorrhage" does not count but "acute hemorrhage" does.
     */
    protected static boolean mentionsUnnegated(String text, List<String> alertWords) {
        String lower = text.toLowerCase(Locale.ROOT);
        for (String word : alertWords) {
            int at = lower.indexOf(word);
            while (at >= 0) {
                if (!NEGATION_PREFIX.matcher(currentSentenceBefore(lower, at)).find()) {
                    return true;
                }
                at = lower.indexOf(word, at + word.length());
            }
        }
        return false;
    }

    private static String currentSentenceBefore(String text, int position) {
        int start = Math.max(text.lastIndexOf('.', position), Math.max(text.lastIndexOf(';', position),
                text.lastIndexOf('\n', position))) + 1;
        return text.substring(start, position);
    }

    protected abstract Findings readFindings(String text);

    @Override
    public final int matchScore(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        return (int) keywords().stream().filter(lower::contains).count();
    }

    @Override
    public final AnalysisResult analyze(MedicalReport report, String text) {
        Findings findings = readFindings(text);
        return new AnalysisResult(report.id(), report.fileName(), category(), findings.summary(),
                findings.abnormal(), Thread.currentThread().getName());
    }
}
