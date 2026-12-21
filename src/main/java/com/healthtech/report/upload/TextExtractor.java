package com.healthtech.report.upload;

import com.healthtech.report.model.ReportFormat;

public class TextExtractor implements ContentExtractor {

    @Override
    public ReportFormat format() {
        return ReportFormat.TEXT;
    }

    @Override
    public String extract(String rawContent) {
        return rawContent;
    }
}
