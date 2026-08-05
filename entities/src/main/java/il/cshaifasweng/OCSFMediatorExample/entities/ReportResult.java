package il.cshaifasweng.OCSFMediatorExample.entities;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

// The generic, chart-agnostic answer to a ReportRequest: a title plus an ordered list of
// groups, each carrying its own statistics. Every report type produces this same shape, so
// the client renders any report (current or future) with one reusable view.
public class ReportResult implements Serializable
{
    private static final long serialVersionUID = 1L;

    private String title;
    // One statistics block per group, lined up by position with the label list: stats(i)
    // is described by label(i).
    private List<GradeStatistics> stats = new ArrayList<>();
    private List<String> label=new ArrayList<>();

    // Creates an empty report, needed for deserialization.
    public ReportResult()
    {
    }

    // Creates a report with a title and no groups yet; fill it using addStats/addLabel.
    public ReportResult(String title)
    {
        this.title = title;
    }

    // Creates a fully populated report. Both lists are only taken when neither is null, so
    // passing one null leaves both fields as empty lists rather than a half-filled report.
    public ReportResult(String title, List<GradeStatistics> stats, List<String> label)
    {
        this.title = title;
        if (stats != null && label!=null)
        {
            this.stats = stats;
            this.label=label;
        }

    }

    // Returns the report's heading, shown above the chart.
    public String getTitle() {
        return title;
    }

    // Sets the report's heading.
    public void setTitle(String title) {
        this.title = title;
    }

    // Returns every group's statistics, in display order.
    public List<GradeStatistics> getStatsList() {
        return stats;
    }

    // Returns one group's statistics by position.
    public GradeStatistics getStats(int i) {
        return stats.get(i);
    }

    // Returns the name of the group at the same position in the stats list.
    public String getLabel(int i) {
        return label.get(i);
    }

    // Replaces all group statistics. Keep the order matching the label list.
    public void setStats(List<GradeStatistics> stats) {
        this.stats = stats;
    }

    // Replaces all group names. Keep the order matching the stats list.
    public void setLabel(List<String> label) {
        this.label = label;
    }
    // Appends one group's statistics. Call addLabel too, so the two lists stay aligned.
    public void addStats(GradeStatistics stat)
    {
        stats.add(stat);
    }
    // Appends one group name. Call addStats too, so the two lists stay aligned.
    public void addLabel(String labels)
    {
        label.add(labels);
    }

}