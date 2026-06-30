package il.cshaifasweng.OCSFMediatorExample.entities;
import javax.persistence.*;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;


@Entity
@DiscriminatorValue("Teacher")
public class Teacher extends User implements Serializable
{
    @ManyToMany(mappedBy = "teachers", fetch = FetchType.EAGER)
    private List<Course> courseList=new ArrayList<>();

    public Teacher() {
    }

    public Teacher(int userID, String userName, String password, String personalName) {
        super(userID, userName, password, personalName);
    }

    public List<Course> getCourseList()
    {
        return this.courseList;
    }
    public void addCourse(Course course) {
        this.courseList.add(course);
        course.addTeacher(this);
    }
}


