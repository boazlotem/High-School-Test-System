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
 * "Grades of a specific teacher" report - how grades are distributed across every exam a teacher
 * gave. One group per exam (all students' grades on it) plus an "Overall" group summarising the
 * teacher's grades across all their exams.
 */
public class GradesByTeacherGenerator implements ReportGenerator
{
    @Override
    public ReportResult generate(ReportRequest request)
    {
        String teacher = request.getFilter(ReportType.ReportFilter.TEACHER.getKey());
        if (teacher == null) {
            return null;
        }

        Map<String, List<Integer>> gradesByExam = DataManager.getExamGradesByTeacher(teacher);
        if (gradesByExam == null) {
            return null;
        }

        ReportResult result = new ReportResult("Grades of teacher: " + teacher);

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
