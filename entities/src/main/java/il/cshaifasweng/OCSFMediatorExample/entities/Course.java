package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.*;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "courses")
// One course in the school, e.g. "Algebra 1". A course belongs to a subject, and several
// teachers can teach the same course. The subject is what connects a course to the course
// head who reviews its exams.
public class Course implements Serializable
{
    @Id
    private String id;
    private String courseName;
    @ManyToMany
    @JoinTable(
            name = "course_teacher",
            joinColumns = @JoinColumn(name = "id"),
            inverseJoinColumns = @JoinColumn(name = "userID")
    )
    private List<Teacher> teachers=new ArrayList<>();
    private String subject;

    // Empty constructor required by Hibernate; not meant for application code.
    public Course()
    {}

    // Creates a course with no teachers yet; use addTeacher to assign them.
    public Course(String id, String courseName, String subject)
    {
        this.id=id;
        this.courseName=courseName;
        this.subject=subject;
    }
    // Returns the course's display name, e.g. "Algebra 1".
    public String getCourseName()
    {
        return this.courseName;
    }
    // Adds a teacher to this course, skipping teachers already on the list so the same
    // person cannot be attached twice.
    public void addTeacher(Teacher teacher) {
        if (!this.teachers.contains(teacher)) {
            this.teachers.add(teacher);
        }
    }
    // Returns the course code that identifies this course everywhere else.
    public String getId() {
        return this.id;
    }
    // Returns the subject this course belongs to, which decides who reviews its exams.
    public String getSubject()
    {
        return subject;
    }

    // Sets the subject this course belongs to.
    public void setSubject(String subject) {
        this.subject = subject;
    }

    // Replaces the whole list of teachers who teach this course.
    public void setTeachers(List<Teacher> teachers) {
        this.teachers = teachers;
    }

}
