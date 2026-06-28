package il.cshaifasweng.OCSFMediatorExample.entities;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * The set of choices the principal can pick from when building a report request, derived from
 * the exams/grades actually present in the database. Sent once when the statistics screen opens.
 * Each report is driven by a single, independent filter, so these are flat lists: every teacher,
 * every course and every student that has data to report on.
 */
public class ReportFilterOptions implements Serializable
{
    private static final long serialVersionUID = 1L;

    // Distinct teacher names that have exams in the system.
    private List<String> teachers = new ArrayList<>();
    // Distinct courses that have exams in the system (id + display name).
    private List<Course> courses = new ArrayList<>();
    // Distinct student IDs that have a published grade on some exam.
    private List<String> students = new ArrayList<>();

    public ReportFilterOptions()
    {
    }

    public List<String> getTeachers() {
        return teachers;
    }

    public void setTeachers(List<String> teachers) {
        this.teachers = teachers;
    }

    public List<Course> getCourses() {
        return courses;
    }

    public void setCourses(List<Course> courses) {
        this.courses = courses;
    }

    public List<String> getStudents() {
        return students;
    }

    public void setStudents(List<String> students) {
        this.students = students;
    }
}