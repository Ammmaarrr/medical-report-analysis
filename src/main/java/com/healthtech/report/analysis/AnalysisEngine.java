package com.healthtech.report.analysis;

import com.healthtech.report.model.MedicalReport;
import com.healthtech.report.result.AnalysisResult;
import com.healthtech.report.result.ResultRepository;
import com.healthtech.report.upload.ReportUploader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Analysis module: runs one task per report on a fixed thread pool and stores the results. */
public class AnalysisEngine implements AutoCloseable {

    static final String UNCLASSIFIED = "UNCLASSIFIED";

    private final ProcessorRegistry registry;
    private final ReportUploader uploader;
    private final ResultRepository repository;
    private final ExecutorService pool;
    private final long simulatedWorkMillis;

    /**
     * @param simulatedWorkMillis pause added to every analysis to stand in for slow OCR / model calls,
     *                            so the demo can show the benefit of running reports in parallel
     */
    public AnalysisEngine(ProcessorRegistry registry, ReportUploader uploader, ResultRepository repository,
                          int threads, long simulatedWorkMillis) {
        this.registry = registry;
        this.uploader = uploader;
        this.repository = repository;
        this.simulatedWorkMillis = simulatedWorkMillis;
        AtomicInteger n = new AtomicInteger(1);
        this.pool = Executors.newFixedThreadPool(threads, r -> new Thread(r, "analyzer-" + n.getAndIncrement()));
    }

    /** Analyses every report in parallel and returns the results in the same order as the input. */
    public List<AnalysisResult> analyzeAll(List<MedicalReport> reports) throws InterruptedException, ExecutionException {
        List<Callable<AnalysisResult>> tasks = new ArrayList<>();
        for (MedicalReport report : reports) {
            tasks.add(() -> analyzeOne(report));
        }
        List<AnalysisResult> results = new ArrayList<>();
        for (Future<AnalysisResult> f : pool.invokeAll(tasks)) {
            results.add(f.get());
        }
        return results;
    }

    private AnalysisResult analyzeOne(MedicalReport report) throws InterruptedException {
        TimeUnit.MILLISECONDS.sleep(simulatedWorkMillis);
        String text = uploader.textOf(report);
        AnalysisResult result = registry.classify(text)
                .map(p -> p.analyze(report, text))
                .orElseGet(() -> new AnalysisResult(report.id(), report.fileName(), UNCLASSIFIED,
                        "No matching report category", false, Thread.currentThread().getName()));
        repository.save(result);
        return result;
    }

    @Override
    public void close() {
        pool.shutdown();
        try {
            if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            pool.shutdownNow();
        }
    }
}
