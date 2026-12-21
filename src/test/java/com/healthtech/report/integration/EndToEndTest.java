package com.healthtech.report.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.healthtech.report.analysis.AnalysisEngine;
import com.healthtech.report.analysis.ProcessorRegistry;
import com.healthtech.report.model.MedicalReport;
import com.healthtech.report.result.AnalysisResult;
import com.healthtech.report.result.ResultRepository;
import com.healthtech.report.upload.ReportUploader;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Upload module, analysis module and result module together, on the real sample files. */
class EndToEndTest {

    @Test
    void sampleFolderIsUploadedClassifiedAndStored() throws Exception {
        ReportUploader uploader = ReportUploader.withDefaultExtractors();
        List<MedicalReport> reports = uploader.uploadDirectory(Path.of("sample-reports"));
        ResultRepository repo = new ResultRepository();

        try (AnalysisEngine engine = new AnalysisEngine(ProcessorRegistry.withDefaults(), uploader, repo, 4, 20)) {
            List<AnalysisResult> results = engine.analyzeAll(reports);
            assertEquals(13, results.size());
        }

        assertEquals(4L, repo.countByCategory().get("BLOOD_TEST"));
        assertEquals(4L, repo.countByCategory().get("RADIOLOGY"));
        assertEquals(4L, repo.countByCategory().get("PATHOLOGY"));
        assertEquals(1L, repo.countByCategory().get("UNCLASSIFIED"));
        assertEquals(7, repo.abnormalCount());
    }

    @Test
    void csvAndJsonReportsAreAnalysedLikeText() throws Exception {
        ReportUploader uploader = ReportUploader.withDefaultExtractors();
        ResultRepository repo = new ResultRepository();
        List<MedicalReport> reports = uploader.uploadDirectory(Path.of("sample-reports"));
        try (AnalysisEngine engine = new AnalysisEngine(ProcessorRegistry.withDefaults(), uploader, repo, 2, 0)) {
            engine.analyzeAll(reports);
        }
        AnalysisResult csv = repo.all().stream().filter(r -> r.fileName().endsWith("anemia.csv")).findFirst().orElseThrow();
        AnalysisResult json = repo.all().stream().filter(r -> r.fileName().endsWith("infection.json")).findFirst().orElseThrow();
        assertEquals("BLOOD_TEST", csv.category());
        assertTrue(csv.summary().contains("Hemoglobin=9.8 (low)"));
        assertTrue(json.summary().contains("WBC=15.2 (high)"));
    }
}
