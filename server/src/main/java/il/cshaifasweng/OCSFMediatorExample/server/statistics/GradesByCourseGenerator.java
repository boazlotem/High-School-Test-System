package il.cshaifasweng.OCSFMediatorExample.server.statistics;

import il.cshaifasweng.OCSFMediatorExample.entities.ReportGroup;
import il.cshaifasweng.OCSFMediatorExample.entities.ReportRequest;
import il.cshaifasweng.OCSFMediatorExample.entities.ReportResult;
import il.cshaifasweng.OCSFMediatorExample.entities.ReportType;
import il.cshaifasweng.OCSFMediatorExample.server.DataManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * "Grades of a specific course" report - how grades are distributed across every exam in a course
 * (across all teachers). One group per exam (all students' grades on it) plus an "Overall" group
 * summarising the grades across all of the course's exams.
 */
public class GradesByCourseGenerator implements ReportGenerator
{
    @Override
    public ReportResult generate(ReportRequest request)
    {
        String course = request.getFilter(ReportType.ReportFilter.COURSE.getKey());
        if (course == null) {
            return null;
        }

        Map<String, List<Integer>> gradesByExam = DataManager.getExamGradesByCourse(course);
        if (gradesByExam == null) {
            return null;
        }

        ReportResult result = new ReportResult("Grades of course: " + course);

        List<Integer> allGrades = new ArrayList<>();
        for (Map.Entry<String, List<Integer>> entry : gradesByExam.entrySet()) {
            result.addGroup(new ReportGroup(
                    "Exam " + entry.getKey(),
                    StatisticsCalculator.compute(entry.getValue())));
            allGrades.addAll(entry.getValue());
        }

        result.addGroup(new ReportGroup("Overall", StatisticsCalculator.compute(allGrades)));

        return result;
    }
}
