package il.cshaifasweng.OCSFMediatorExample.entities;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

// A statistical summary of a single population of grades.
// Reused by every report type - the report only decides which grades feed into it.
public class GradeStatistics implements Serializable
{
    private static final long serialVersionUID = 1L;

    private double mean;
    private double median;
    private int count;
    // Percentile distribution: grade band label (e.g. "60-69") -> number of grades in that band.
    // LinkedHashMap keeps the bands in display order.
    private Map<String, Integer> distribution = new LinkedHashMap<>();

    // Creates an empty summary, needed for deserialization.
    public GradeStatistics()
    {
    }

    // Creates a summary from values already worked out by the caller. A null distribution
    // is ignored so the field keeps its empty map and never becomes null.
    public GradeStatistics(double mean, double median, int count, Map<String, Integer> distribution)
    {
        this.mean = mean;
        this.median = median;
        this.count = count;
        if (distribution != null) {
            this.distribution = distribution;
        }
    }

    // Returns the average grade.
    public double getMean() {
        return mean;
    }

    // Returns the middle grade.
    public double getMedian() {
        return median;
    }

    // Returns how many grades this summary covers.
    public int getCount() {
        return count;
    }

    // Returns how many grades fall in each band, in display order.
    public Map<String, Integer> getDistribution() {
        return distribution;
    }

    // Sets the average grade.
    public void setMean(double mean) {
        this.mean = mean;
    }

    // Sets the middle grade.
    public void setMedian(double median) {
        this.median = median;
    }

    // Sets how many grades this summary covers.
    public void setCount(int count) {
        this.count = count;
    }

    // Replaces the band counts. Use a LinkedHashMap to keep the bands in display order.
    public void setDistribution(Map<String, Integer> distribution) {
        this.distribution = distribution;
    }
}