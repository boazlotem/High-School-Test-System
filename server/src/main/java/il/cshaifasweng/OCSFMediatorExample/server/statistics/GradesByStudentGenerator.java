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
 * "Grades of a specific student" report - how a single student's grades change across the exams
 * they sat (across all teachers/courses). One group per exam (the student's grade on it) plus an
 * "Overall" group whose distribution summarises that student's grades across all their exams.
 */
public class GradesByStudentGenerator implements ReportGenerator
{
    @Override
    public ReportResult generate(ReportRequest request)
    {
        String student = request.getFilter(ReportType.ReportFilter.STUDENT.getKey());
        if (student == null) {
            return null;
        }

        Map<String, List<Integer>> gradesByExam = DataManager.getStudentGradesByExam(student);
        if (gradesByExam == null) {
            return null;
        }

        ReportResult result = new ReportResult("Grades of student: " + student);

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
