package com.healthtech.report.result;

/**
 * Outcome of analysing one report.
 * @param abnormal true when the processor found something a clinician should look at
 * @param thread   name of the worker thread that did the analysis (shows concurrency in the demo)
 */
public record AnalysisResult(String reportId, String fileName, String category, String summary,
                             boolean abnormal, String thread) {
}
