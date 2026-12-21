package com.healthtech.report.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

class ResultRepositoryTest {

    private static AnalysisResult result(String id, String category, boolean abnormal) {
        return new AnalysisResult(id, id + ".txt", category, "s", abnormal, "t");
    }

    @Test
    void summariesCountByCategoryAndAbnormal() {
        ResultRepository repo = new ResultRepository();
        repo.save(result("1", "BLOOD_TEST", true));
        repo.save(result("2", "BLOOD_TEST", false));
        repo.save(result("3", "RADIOLOGY", true));
        assertEquals(2L, repo.countByCategory().get("BLOOD_TEST"));
        assertEquals(2L, repo.abnormalCount());
        assertEquals("1", repo.all().get(0).reportId());
    }

    @Test
    void savingFromManyThreadsLosesNothing() throws Exception {
        ResultRepository repo = new ResultRepository();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        for (int t = 0; t < 8; t++) {
            final int base = t * 1000;
            pool.execute(() -> {
                for (int i = 0; i < 1000; i++) {
                    repo.save(result("id" + (base + i), "X", false));
                }
            });
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        assertEquals(8000, repo.all().size());
    }
}
