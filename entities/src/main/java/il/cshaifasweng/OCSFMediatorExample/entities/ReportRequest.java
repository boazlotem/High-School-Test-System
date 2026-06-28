package il.cshaifasweng.OCSFMediatorExample.entities;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * A principal's request for a statistical report: the report type plus a flexible map of
 * filter values (e.g. "teacherName", "courseID", "studentID"). Keeping the filters in a map
 * means new report types can introduce new filters without changing this envelope.
 */
public class ReportRequest implements Serializable
{
    private static final long serialVersionUID = 1L;

    private ReportType type;
    private Map<String, String> filters = new HashMap<>();

    public ReportRequest()
    {
    }

    public ReportRequest(ReportType type)
    {
        this.type = type;
    }

    public ReportRequest(ReportType type, Map<String, String> filters)
    {
        this.type = type;
        if (filters != null) {
            this.filters = filters;
        }
    }

    public ReportType getType() {
        return type;
    }

    public void setType(ReportType type) {
        this.type = type;
    }

    public Map<String, String> getFilters() {
        return filters;
    }

    public void setFilters(Map<String, String> filters) {
        this.filters = filters;
    }

    public ReportRequest withFilter(String key, String value) {
        this.filters.put(key, value);
        return this;
    }

    public String getFilter(String key) {
        return filters.get(key);
    }
}