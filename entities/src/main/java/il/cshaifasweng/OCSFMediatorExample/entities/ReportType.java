package il.cshaifasweng.OCSFMediatorExample.entities;

import java.util.Arrays;
import java.util.List;

/**
 * The catalog of statistical reports the principal can request.
 * Each value declares a display name and which filters it needs, so the client can
 * build the filter UI generically and adding a new report stays a one-line change here
 * plus a matching generator on the server.
 */
public enum ReportType
{
    GRADES_BY_TEACHER(
            "Grades of a specific teacher",
            ReportFilter.TEACHER),

    GRADES_BY_COURSE(
            "Grades of a specific course",
            ReportFilter.COURSE),

    GRADES_BY_STUDENT(
            "Grades of a specific student",
            ReportFilter.STUDENT);

    /** Filters a report can require. The keys match the entries in ReportRequest.getFilters(). */
    public enum ReportFilter
    {
        TEACHER("teacherName"),
        COURSE("courseID"),
        STUDENT("studentID");

        private final String key;

        ReportFilter(String key) {
            this.key = key;
        }

        public String getKey() {
            return key;
        }
    }

    private final String displayName;
    private final List<ReportFilter> requiredFilters;

    ReportType(String displayName, ReportFilter... requiredFilters)
    {
        this.displayName = displayName;
        this.requiredFilters = Arrays.asList(requiredFilters);
    }

    public String getDisplayName() {
        return displayName;
    }

    public List<ReportFilter> getRequiredFilters() {
        return requiredFilters;
    }

    @Override
    public String toString() {
        return displayName;
    }
}