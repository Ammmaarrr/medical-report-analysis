package com.healthtech.report.analysis;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

/** Holds the known processors and picks the best match for a piece of text. Open for new categories. */
public class ProcessorRegistry {

    private final List<ReportProcessor> processors = new CopyOnWriteArrayList<>();

    public static ProcessorRegistry withDefaults() {
        ProcessorRegistry registry = new ProcessorRegistry();
        registry.register(new BloodTestProcessor());
        registry.register(new RadiologyProcessor());
        registry.register(new PathologyProcessor());
        return registry;
    }

    public void register(ReportProcessor processor) {
        processors.add(processor);
    }

    /** Highest matchScore wins; a score of zero never matches. Ties go to the earliest registered. */
    public Optional<ReportProcessor> classify(String text) {
        ReportProcessor best = null;
        int bestScore = 0;
        for (ReportProcessor p : processors) {
            int score = p.matchScore(text);
            if (score > bestScore) {
                best = p;
                bestScore = score;
            }
        }
        return Optional.ofNullable(best);
    }

    public int size() {
        return processors.size();
    }
}
