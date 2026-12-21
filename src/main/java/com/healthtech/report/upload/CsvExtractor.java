package com.healthtech.report.upload;

import com.healthtech.report.model.ReportFormat;
import java.util.Arrays;
import java.util.stream.Collectors;

/** Reads two-column "label,value[,unit]" rows and rewrites them as "label: value unit". */
public class CsvExtractor implements ContentExtractor {

    private static final int MIN_CELLS = 2;

    @Override
    public ReportFormat format() {
        return ReportFormat.CSV;
    }

    @Override
    public String extract(String rawContent) {
        return rawContent.lines()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .map(CsvExtractor::toLine)
                .collect(Collectors.joining("\n"));
    }

    private static String toLine(String row) {
        String[] cells = row.split(",", 2);
        if (cells.length < MIN_CELLS) {
            return row;
        }
        String rest = Arrays.stream(cells[1].split(",")).map(String::trim).collect(Collectors.joining(" "));
        return cells[0].trim() + ": " + rest;
    }
}
