package com.healthtech.report.upload;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.healthtech.report.model.MedicalReport;
import com.healthtech.report.model.ReportFormat;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ReportUploaderTest {

    private final ReportUploader uploader = ReportUploader.withDefaultExtractors();

    @ParameterizedTest
    @CsvSource({"a.txt,TEXT", "a.CSV,CSV", "scan.report.json,JSON"})
    void detectsFormatFromExtension(String name, ReportFormat expected) throws Exception {
        assertEquals(expected, uploader.upload(name, "x").format());
    }

    @ParameterizedTest
    @CsvSource({"a.pdf", "a.exe", "noextension"})
    void rejectsUnsupportedFormats(String name) {
        assertThrows(UnsupportedReportException.class, () -> uploader.upload(name, "x"));
    }

    @Test
    void rejectsEmptyReport() {
        assertThrows(UnsupportedReportException.class, () -> uploader.upload("a.txt", "   "));
    }

    @Test
    void idsAreSequential() throws Exception {
        assertEquals("RPT-001", uploader.upload("a.txt", "x").id());
        assertEquals("RPT-002", uploader.upload("b.txt", "x").id());
    }

    @Test
    void csvIsConvertedToLabelValueLines() throws Exception {
        MedicalReport r = uploader.upload("b.csv", "Hemoglobin,9.8,g/dL\nWBC,7.1,x10^9/L\n");
        assertEquals("Hemoglobin: 9.8 g/dL\nWBC: 7.1 x10^9/L", uploader.textOf(r));
    }

    @Test
    void jsonPairsAreConvertedToLabelValueLines() throws Exception {
        MedicalReport r = uploader.upload("b.json", "{\"test\": \"CBC\", \"Hemoglobin\": 13.5, \"WBC\": -1}");
        assertEquals("test: CBC\nHemoglobin: 13.5\nWBC: -1", uploader.textOf(r));
    }

    @Test
    void uploadDirectoryReadsAllFilesInNameOrder(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("b.txt"), "second");
        Files.writeString(dir.resolve("a.txt"), "first");
        List<MedicalReport> reports = uploader.uploadDirectory(dir);
        assertEquals(List.of("a.txt", "b.txt"), reports.stream().map(MedicalReport::fileName).toList());
    }
}
