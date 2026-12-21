package com.healthtech.report.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.healthtech.report.model.MedicalReport;
import com.healthtech.report.model.ReportFormat;
import com.healthtech.report.result.AnalysisResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ProcessorsTest {

    private static AnalysisResult run(ReportProcessor p, String text) {
        return p.analyze(new MedicalReport("R1", "r.txt", ReportFormat.TEXT, text), text);
    }

    @ParameterizedTest(name = "hemoglobin {0} -> abnormal={1}")
    @CsvSource({"11.9,true", "12.0,false", "17.5,false", "17.6,true", "14.0,false"})
    void bloodTestRangeBoundaries(String value, boolean abnormal) {
        assertEquals(abnormal, run(new BloodTestProcessor(), "Hemoglobin: " + value + " g/dL").abnormal());
    }

    @Test
    void bloodTestNamesTheOutOfRangeMarker() {
        AnalysisResult r = run(new BloodTestProcessor(), "Hemoglobin: 9.8 g/dL\nWBC: 7.0\nGlucose: 200");
        assertTrue(r.summary().contains("Hemoglobin=9.8 (low)"));
        assertTrue(r.summary().contains("Glucose=200 (high)"));
        assertFalse(r.summary().contains("WBC"));
    }

    @Test
    void bloodTestIgnoresUnknownMarkers() {
        AnalysisResult r = run(new BloodTestProcessor(), "Cholesterol: 999\nPatient: 42");
        assertFalse(r.abnormal());
        assertTrue(r.summary().startsWith("0 markers checked"));
    }

    @Test
    void radiologyFlagsAlertWords() {
        assertTrue(run(new RadiologyProcessor(), "Impression: Small lung mass in the left upper lobe").abnormal());
    }

    @Test
    void radiologyDoesNotFlagNegatedFindings() {
        assertFalse(run(new RadiologyProcessor(), "Impression: No intracranial hemorrhage. Ventricles normal.").abnormal());
        assertFalse(run(new RadiologyProcessor(), "Impression: Without fracture or lesion").abnormal());
    }

    @Test
    void radiologyFlagsFindingAfterANegatedSentence() {
        assertTrue(run(new RadiologyProcessor(), "Impression: No fracture. Large lesion in the liver").abnormal());
    }

    @Test
    void radiologyWithoutImpressionLineIsReportedAsSuch() {
        assertEquals("Impression: no impression recorded", run(new RadiologyProcessor(), "MRI knee, nothing else").summary());
    }

    @Test
    void pathologyFlagsMalignancyWording() {
        assertTrue(run(new PathologyProcessor(), "Diagnosis: Invasive carcinoma").abnormal());
        assertTrue(run(new PathologyProcessor(), "Diagnosis: Low-grade dysplasia").abnormal());
        assertFalse(run(new PathologyProcessor(), "Diagnosis: Benign dermatitis").abnormal());
    }

    @Test
    void resultCarriesCategoryAndReportIdentity() {
        AnalysisResult r = run(new PathologyProcessor(), "Diagnosis: Benign");
        assertEquals("PATHOLOGY", r.category());
        assertEquals("R1", r.reportId());
    }
}
