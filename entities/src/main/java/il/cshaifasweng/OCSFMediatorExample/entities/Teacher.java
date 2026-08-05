package il.cshaifasweng.OCSFMediatorExample.entities;
import javax.persistence.*;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;


@Entity
@DiscriminatorValue("Teacher")
// A teacher: creates questions and exams, and publishes approved exams to students.
// The courses they teach decide what they are allowed to see and edit.
public class Teacher extends User implements Serializable
{
    // Loaded EAGER on purpose: the server reads this list after the Hibernate session has
    // closed (including from client.getInfo("user")), which lazy loading would break.
    @ManyToMany(mappedBy = "teachers", fetch = FetchType.EAGER)
    private List<Course> courseList=new ArrayList<>();

    // Empty constructor required by Hibernate; not meant for application code.
    public Teacher() {
    }

    // Creates a teacher with no courses yet; use addCourse to assign them.
    public Teacher(int userID, String userName, String password, String personalName) {
        super(userID, userName, password, personalName);
    }

    // Returns the courses this teacher teaches.
    public List<Course> getCourseList()
    {
        return this.courseList;
    }
    // Links a course to this teacher, and links the teacher back to the course so both
    // sides of the many-to-many relation stay in step.
    public void addCourse(Course course) {
        this.courseList.add(course);
        course.addTeacher(this);
    }
}


