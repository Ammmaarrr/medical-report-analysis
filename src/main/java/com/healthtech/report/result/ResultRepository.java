package com.healthtech.report.result;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/** Result management module: thread-safe store plus simple summaries. */
public class ResultRepository {

    private final Map<String, AnalysisResult> results = new ConcurrentHashMap<>();

    public void save(AnalysisResult result) {
        results.put(result.reportId(), result);
    }

    public List<AnalysisResult> all() {
        return results.values().stream().sorted(Comparator.comparing(AnalysisResult::reportId)).toList();
    }

    public Map<String, Long> countByCategory() {
        return results.values().stream()
                .collect(Collectors.groupingBy(AnalysisResult::category, java.util.TreeMap::new, Collectors.counting()));
    }

    public long abnormalCount() {
        return results.values().stream().filter(AnalysisResult::abnormal).count();
    }

    public Map<String, Long> countByThread() {
        return results.values().stream()
                .collect(Collectors.groupingBy(AnalysisResult::thread, java.util.TreeMap::new, Collectors.counting()));
    }

    public AnalysisResult find(String reportId) {
        return results.get(reportId);
    }
}
