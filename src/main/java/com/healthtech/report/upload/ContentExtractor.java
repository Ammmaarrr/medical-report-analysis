package com.healthtech.report.upload;

import com.healthtech.report.model.ReportFormat;

/** Turns the raw content of one file format into plain "label: value" text that processors can read. */
public interface ContentExtractor {

    ReportFormat format();

    String extract(String rawContent);
}
