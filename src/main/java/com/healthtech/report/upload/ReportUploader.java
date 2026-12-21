package com.healthtech.report.upload;

import com.healthtech.report.model.MedicalReport;
import com.healthtech.report.model.ReportFormat;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

/** Upload module: reads files, detects the format, and exposes plain text for analysis. */
public class ReportUploader {

    private final Map<ReportFormat, ContentExtractor> extractors = new ConcurrentHashMap<>();
    private final AtomicInteger sequence = new AtomicInteger();

    public ReportUploader(List<ContentExtractor> contentExtractors) {
        contentExtractors.forEach(e -> extractors.put(e.format(), e));
    }

    public static ReportUploader withDefaultExtractors() {
        return new ReportUploader(List.of(new TextExtractor(), new CsvExtractor(), new JsonExtractor()));
    }

    public MedicalReport upload(String fileName, String content) throws UnsupportedReportException {
        ReportFormat format = ReportFormat.fromFileName(fileName)
                .orElseThrow(() -> new UnsupportedReportException("Unsupported report format: " + fileName));
        if (content.isBlank()) {
            throw new UnsupportedReportException("Report is empty: " + fileName);
        }
        return new MedicalReport(String.format("RPT-%03d", sequence.incrementAndGet()), fileName, format, content);
    }

    public List<MedicalReport> uploadDirectory(Path directory) throws IOException, UnsupportedReportException {
        List<Path> files;
        try (Stream<Path> stream = Files.list(directory)) {
            files = stream.filter(Files::isRegularFile).sorted().toList();
        }
        List<MedicalReport> reports = new ArrayList<>();
        for (Path file : files) {
            reports.add(upload(file.getFileName().toString(), Files.readString(file, StandardCharsets.UTF_8)));
        }
        return reports;
    }

    /** Plain text for a report, produced by the extractor registered for its format. */
    public String textOf(MedicalReport report) {
        ContentExtractor extractor = extractors.get(report.format());
        return extractor == null ? report.rawContent() : extractor.extract(report.rawContent());
    }
}
