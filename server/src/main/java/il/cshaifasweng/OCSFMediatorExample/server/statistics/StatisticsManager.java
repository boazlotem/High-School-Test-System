package il.cshaifasweng.OCSFMediatorExample.server.statistics;

import il.cshaifasweng.OCSFMediatorExample.entities.ReportRequest;
import il.cshaifasweng.OCSFMediatorExample.entities.ReportResult;
import il.cshaifasweng.OCSFMediatorExample.entities.ReportType;

import java.util.EnumMap;
import java.util.Map;

/**
 * Routes a ReportRequest to the generator registered for its type (Strategy pattern).
 * Adding a new report is a single registration line below - the server command handling,
 * transport and client rendering are all reused unchanged.
 */
public final class StatisticsManager
{
    private static final Map<ReportType, ReportGenerator> GENERATORS = new EnumMap<>(ReportType.class);

    static {
        GENERATORS.put(ReportType.GRADES_BY_TEACHER, new GradesByTeacherGenerator());
        GENERATORS.put(ReportType.GRADES_BY_COURSE, new GradesByCourseGenerator());
        GENERATORS.put(ReportType.GRADES_BY_STUDENT, new GradesByStudentGenerator());
    }

    private StatisticsManager()
    {
    }

    public static ReportResult generate(ReportRequest request)
    {
        if (request == null || request.getType() == null) {
            return null;
        }
        ReportGenerator generator = GENERATORS.get(request.getType());
        if (generator == null) {
            return null;
        }
        return generator.generate(request);
    }
}