package il.cshaifasweng.OCSFMediatorExample.entities;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A statistical summary of a single population of grades.
 * Reused by every report type - the report only decides which grades feed into it.
 */
public class GradeStatistics implements Serializable
{
    private static final long serialVersionUID = 1L;

    private double mean;
    private double median;
    private int count;
    // Percentile distribution: grade band label (e.g. "60-69") -> number of grades in that band.
    // LinkedHashMap keeps the bands in display order.
    private Map<String, Integer> distribution = new LinkedHashMap<>();

    public GradeStatistics()
    {
    }

    public GradeStatistics(double mean, double median, int count, Map<String, Integer> distribution)
    {
        this.mean = mean;
        this.median = median;
        this.count = count;
        if (distribution != null) {
            this.distribution = distribution;
        }
    }

    public double getMean() {
        return mean;
    }

    public double getMedian() {
        return median;
    }

    public int getCount() {
        return count;
    }

    public Map<String, Integer> getDistribution() {
        return distribution;
    }

    public void setMean(double mean) {
        this.mean = mean;
    }

    public void setMedian(double median) {
        this.median = median;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public void setDistribution(Map<String, Integer> distribution) {
        this.distribution = distribution;
    }
}