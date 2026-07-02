package il.cshaifasweng.OCSFMediatorExample.entities;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * The generic, chart-agnostic answer to a ReportRequest: a title plus an ordered list of
 * groups, each carrying its own statistics. Every report type produces this same shape, so
 * the client renders any report (current or future) with one reusable view.
 */
public class ReportResult implements Serializable
{
    private static final long serialVersionUID = 1L;

    private String title;
    private List<GradeStatistics> stats = new ArrayList<>();
    private List<String> label=new ArrayList<>();

    public ReportResult()
    {
    }

    public ReportResult(String title)
    {
        this.title = title;
    }

    public ReportResult(String title, List<GradeStatistics> stats, List<String> label)
    {
        this.title = title;
        if (stats != null && label!=null)
        {
            this.stats = stats;
            this.label=label;
        }

    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public List<GradeStatistics> getStatsList() {
        return stats;
    }

    public GradeStatistics getStats(int i) {
        return stats.get(i);
    }

    public String getLabel(int i) {
        return label.get(i);
    }

    public void setStats(List<GradeStatistics> stats) {
        this.stats = stats;
    }

    public void setLabel(List<String> label) {
        this.label = label;
    }
    public void addStats(GradeStatistics stat)
    {
        stats.add(stat);
    }
    public void addLabel(String labels)
    {
        label.add(labels);
    }

}