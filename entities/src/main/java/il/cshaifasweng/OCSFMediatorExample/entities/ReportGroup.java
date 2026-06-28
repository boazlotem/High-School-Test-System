package il.cshaifasweng.OCSFMediatorExample.entities;

import java.io.Serializable;

/**
 * One group inside a report (for example a single exam) together with the statistical
 * summary of that group's grades. A report is simply an ordered list of these.
 */
public class ReportGroup implements Serializable
{
    private static final long serialVersionUID = 1L;

    private String label;
    private GradeStatistics stats;

    public ReportGroup()
    {
    }

    public ReportGroup(String label, GradeStatistics stats)
    {
        this.label = label;
        this.stats = stats;
    }

    public String getLabel() {
        return label;
    }

    public GradeStatistics getStats() {
        return stats;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public void setStats(GradeStatistics stats) {
        this.stats = stats;
    }
}