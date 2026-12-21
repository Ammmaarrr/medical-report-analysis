package com.healthtech.report.model;

import java.util.Objects;

/** An uploaded report: id, original file name, detected format and raw file content. */
public record MedicalReport(String id, String fileName, ReportFormat format, String rawContent) {

    public MedicalReport {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(fileName, "fileName");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(rawContent, "rawContent");
    }
}
