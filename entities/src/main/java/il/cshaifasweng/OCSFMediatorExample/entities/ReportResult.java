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
    private List<ReportGroup> groups = new ArrayList<>();

    public ReportResult()
    {
    }

    public ReportResult(String title)
    {
        this.title = title;
    }

    public ReportResult(String title, List<ReportGroup> groups)
    {
        this.title = title;
        if (groups != null) {
            this.groups = groups;
        }
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public List<ReportGroup> getGroups() {
        return groups;
    }

    public void setGroups(List<ReportGroup> groups) {
        this.groups = groups;
    }

    public void addGroup(ReportGroup group) {
        this.groups.add(group);
    }
}