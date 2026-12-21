package com.healthtech.report;

import com.healthtech.report.analysis.AnalysisEngine;
import com.healthtech.report.analysis.ProcessorRegistry;
import com.healthtech.report.model.MedicalReport;
import com.healthtech.report.result.AnalysisResult;
import com.healthtech.report.result.ResultRepository;
import com.healthtech.report.upload.ReportUploader;
import com.healthtech.report.upload.UnsupportedReportException;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/** Demo: uploads every file in a folder, analyses them in parallel, then prints a summary. */
@SuppressWarnings("PMD.SystemPrintln") // console demo
public final class ReportAnalysisApp {

    private static final int THREADS = 4;
    private static final long WORK_MILLIS = 300;

    private ReportAnalysisApp() {
    }

    public static void main(String[] args)
            throws IOException, UnsupportedReportException, InterruptedException, ExecutionException {
        Path folder = Path.of(args.length > 0 ? args[0] : "sample-reports");
        ReportUploader uploader = ReportUploader.withDefaultExtractors();
        List<MedicalReport> reports = uploader.uploadDirectory(folder);
        System.out.println("=== Medical Report Analysis ===");
        System.out.println("Uploaded " + reports.size() + " reports from '" + folder + "'");
        System.out.println();

        long sequentialMs = run(reports, uploader, 1, null);
        ResultRepository repository = new ResultRepository();
        long start = System.nanoTime();
        List<AnalysisResult> results = analyse(reports, uploader, repository, THREADS);
        long parallelMs = (System.nanoTime() - start) / 1_000_000;

        System.out.printf("%-8s %-30s %-12s %-10s %s%n", "ID", "FILE", "CATEGORY", "THREAD", "FINDING");
        for (AnalysisResult r : results) {
            System.out.printf("%-8s %-30s %-12s %-10s %s%s%n", r.reportId(), r.fileName(), r.category(), r.thread(),
                    r.abnormal() ? "[ABNORMAL] " : "", r.summary());
        }
        System.out.println();
        System.out.println("--- Summary ---");
        for (Map.Entry<String, Long> e : repository.countByCategory().entrySet()) {
            System.out.printf("%-13s %d report(s)%n", e.getKey(), e.getValue());
        }
        System.out.println("Abnormal findings: " + repository.abnormalCount());
        System.out.println("Reports handled per worker thread: " + repository.countByThread());
        System.out.println();
        System.out.printf("Timing (each report simulates %d ms of work):%n", WORK_MILLIS);
        System.out.printf("  1 thread  : %5d ms%n", sequentialMs);
        System.out.printf("  %d threads : %5d ms%n", THREADS, parallelMs);
    }

    private static long run(List<MedicalReport> reports, ReportUploader uploader, int threads,
                            ResultRepository repository) throws InterruptedException, ExecutionException, IOException {
        long start = System.nanoTime();
        analyse(reports, uploader, repository == null ? new ResultRepository() : repository, threads);
        return (System.nanoTime() - start) / 1_000_000;
    }

    private static List<AnalysisResult> analyse(List<MedicalReport> reports, ReportUploader uploader,
                                                ResultRepository repository, int threads)
            throws InterruptedException, ExecutionException {
        try (AnalysisEngine engine = new AnalysisEngine(ProcessorRegistry.withDefaults(), uploader, repository,
                threads, WORK_MILLIS)) {
            return engine.analyzeAll(reports);
        }
    }
}
