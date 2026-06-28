package il.cshaifasweng.OCSFMediatorExample.server.statistics;

import il.cshaifasweng.OCSFMediatorExample.entities.GradeStatistics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reusable statistics math: turns any list of grades into a {mean, median, percentile
 * distribution} summary. Written once and shared by every report generator, so adding a new
 * report never re-implements the statistics.
 */
public final class StatisticsCalculator
{
    // Percentile distribution bands (inclusive lower bound). Edit here to change the buckets
    // for every report at once.
    private static final int[] BAND_LOWER_BOUNDS = {0, 60, 70, 80, 90};
    private static final String[] BAND_LABELS = {"0-59", "60-69", "70-79", "80-89", "90-100"};

    private StatisticsCalculator()
    {
    }

    public static GradeStatistics compute(List<Integer> grades)
    {
        GradeStatistics stats = new GradeStatistics();

        Map<String, Integer> distribution = emptyDistribution();
        stats.setDistribution(distribution);

        if (grades == null || grades.isEmpty()) {
            stats.setMean(0.0);
            stats.setMedian(0.0);
            stats.setCount(0);
            return stats;
        }

        List<Integer> sorted = new ArrayList<>(grades);
        Collections.sort(sorted);

        int count = sorted.size();
        stats.setCount(count);
        stats.setMean(round2(mean(sorted)));
        stats.setMedian(round2(median(sorted)));

        for (int grade : sorted) {
            String band = bandFor(grade);
            distribution.put(band, distribution.get(band) + 1);
        }

        return stats;
    }

    private static double mean(List<Integer> grades)
    {
        long sum = 0;
        for (int g : grades) {
            sum += g;
        }
        return (double) sum / grades.size();
    }

    // grades must already be sorted ascending.
    private static double median(List<Integer> sorted)
    {
        int n = sorted.size();
        int mid = n / 2;
        if (n % 2 == 1) {
            return sorted.get(mid);
        }
        return (sorted.get(mid - 1) + sorted.get(mid)) / 2.0;
    }

    private static String bandFor(int grade)
    {
        int index = 0;
        for (int i = 0; i < BAND_LOWER_BOUNDS.length; i++) {
            if (grade >= BAND_LOWER_BOUNDS[i]) {
                index = i;
            }
        }
        return BAND_LABELS[index];
    }

    private static Map<String, Integer> emptyDistribution()
    {
        Map<String, Integer> distribution = new LinkedHashMap<>();
        for (String label : BAND_LABELS) {
            distribution.put(label, 0);
        }
        return distribution;
    }

    private static double round2(double value)
    {
        return Math.round(value * 100.0) / 100.0;
    }
}
