package com.healthtech.report.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.healthtech.report.model.MedicalReport;
import com.healthtech.report.result.AnalysisResult;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ProcessorRegistryTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "Hemoglobin: 13 g/dL, glucose 90 | BLOOD_TEST",
        "MRI of the knee. Impression: normal | RADIOLOGY",
        "Biopsy specimen. Diagnosis: benign | PATHOLOGY"})
    void picksTheBestMatchingCategory(String text, String expected) {
        assertEquals(expected, ProcessorRegistry.withDefaults().classify(text).orElseThrow().category());
    }

    @Test
    void textMatchingNothingHasNoProcessor() {
        assertTrue(ProcessorRegistry.withDefaults().classify("Please bring your insurance card").isEmpty());
    }

    /** A brand-new category written without touching any existing class. */
    static class DentalProcessor extends AbstractReportProcessor {
        @Override
        public String category() {
            return "DENTAL";
        }

        @Override
        protected List<String> keywords() {
            return List.of("dental", "molar", "cavity");
        }

        @Override
        protected Findings readFindings(String text) {
            return new Findings("dental note", text.contains("cavity"));
        }
    }

    @Test
    void newCategoryCanBeAddedWithoutChangingExistingCode() {
        ProcessorRegistry registry = ProcessorRegistry.withDefaults();
        registry.register(new DentalProcessor());
        String text = "Dental exam: cavity found in lower molar";

        ReportProcessor chosen = registry.classify(text).orElseThrow();
        AnalysisResult result = chosen.analyze(new MedicalReport("R9", "d.txt",
                com.healthtech.report.model.ReportFormat.TEXT, text), text);

        assertEquals(4, registry.size());
        assertEquals("DENTAL", result.category());
        assertTrue(result.abnormal());
    }
}
