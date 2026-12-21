package com.healthtech.report.analysis;

import com.healthtech.report.model.MedicalReport;
import com.healthtech.report.result.AnalysisResult;

/**
 * One strategy per report category. To support a new category, write a new implementation and register it;
 * nothing that already exists has to change.
 */
public interface ReportProcessor {

    /** Category name stored in results, for example "BLOOD_TEST". */
    String category();

    /** How strongly the text looks like this category. Zero means "not mine". */
    int matchScore(String text);

    /** Reads the plain text and produces a result for the given report. */
    AnalysisResult analyze(MedicalReport report, String text);
}
