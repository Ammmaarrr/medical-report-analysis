package com.healthtech.report.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.healthtech.report.model.MedicalReport;
import com.healthtech.report.result.AnalysisResult;
import com.healthtech.report.result.ResultRepository;
import com.healthtech.report.upload.ReportUploader;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class AnalysisEngineTest {

    private final ReportUploader uploader = ReportUploader.withDefaultExtractors();

    private List<MedicalReport> reports(int n) throws Exception {
        List<MedicalReport> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(uploader.upload("b" + i + ".txt", "Hemoglobin: " + (10 + i) + " g/dL"));
        }
        return list;
    }

    @Test
    void resultsComeBackInInputOrderAndAreStored() throws Exception {
        ResultRepository repo = new ResultRepository();
        List<MedicalReport> input = reports(10);
        try (AnalysisEngine engine = new AnalysisEngine(ProcessorRegistry.withDefaults(), uploader, repo, 4, 0)) {
            List<AnalysisResult> results = engine.analyzeAll(input);
            assertEquals(input.stream().map(MedicalReport::id).toList(),
                    results.stream().map(AnalysisResult::reportId).toList());
        }
        assertEquals(10, repo.all().size());
    }

    @Test
    void workIsSpreadAcrossSeveralThreads() throws Exception {
        ResultRepository repo = new ResultRepository();
        try (AnalysisEngine engine = new AnalysisEngine(ProcessorRegistry.withDefaults(), uploader, repo, 4, 100)) {
            Set<String> threads = engine.analyzeAll(reports(8)).stream()
                    .map(AnalysisResult::thread).collect(Collectors.toSet());
            assertTrue(threads.size() > 1, "expected more than one worker thread but saw " + threads);
            assertTrue(threads.stream().allMatch(t -> t.startsWith("analyzer-")));
        }
    }

    @Test
    void parallelRunIsFasterThanTheSumOfItsTasks() throws Exception {
        long start = System.nanoTime();
        try (AnalysisEngine engine = new AnalysisEngine(ProcessorRegistry.withDefaults(), uploader,
                new ResultRepository(), 4, 150)) {
            engine.analyzeAll(reports(8));
        }
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        // 8 tasks x 150 ms = 1200 ms if run one after another; 4 threads need about 300 ms.
        assertTrue(elapsedMs < 900, "took " + elapsedMs + " ms");
    }

    @Test
    void unclassifiableReportIsKeptWithUnclassifiedCategory() throws Exception {
        ResultRepository repo = new ResultRepository();
        MedicalReport note = uploader.upload("note.txt", "Please bring your insurance card");
        try (AnalysisEngine engine = new AnalysisEngine(ProcessorRegistry.withDefaults(), uploader, repo, 2, 0)) {
            AnalysisResult r = engine.analyzeAll(List.of(note)).get(0);
            assertEquals("UNCLASSIFIED", r.category());
        }
    }
}
