package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.*;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "courses")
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

    public Course()
    {}

    public Course(String id, String courseName, String subject)
    {
        this.id=id;
        this.courseName=courseName;
        this.subject=subject;
    }
    public String getCourseName()
    {
        return this.courseName;
    }
    public void addTeacher(Teacher teacher) {
        if (!this.teachers.contains(teacher)) {
            this.teachers.add(teacher);
        }
    }
    public String getId() {
        return this.id;
    }
    public String getSubject()
    {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public void setTeachers(List<Teacher> teachers) {
        this.teachers = teachers;
    }

}
