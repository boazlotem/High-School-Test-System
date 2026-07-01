package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.*;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Entity
@DiscriminatorValue("Student")
public class Student extends User implements Serializable {

    private static final long serialVersionUID = 1L;
    Boolean inExam;
    @OneToOne(fetch = FetchType.EAGER)
    ActiveExam activeExam;
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "course_student",
            joinColumns = @JoinColumn(name = "student_id"),
            inverseJoinColumns = @JoinColumn(name = "course_id")
    )
    private List<Course> courseList = new ArrayList<>();

    public Student() {
    }


    public Student(int userID, String userName, String password, String personalName) {
        super(userID, userName, password, personalName);
        inExam=false;
    }

    public List<Course> getCourseList() {
        return courseList;
    }

    public Boolean getInExam()
    {
        return inExam;
    }

    public ActiveExam getActiveExam()
    {
        return activeExam;
    }

    public void setCourseList(List<Course> courseList) {
        this.courseList = courseList;
    }

    public void addCourse(Course course) {
        if (course != null && !this.courseList.contains(course)) {
            this.courseList.add(course);
        }
    }
    public void setInExam(Boolean value)
    {
        inExam=value;
    }

    public void setActiveExam(ActiveExam activeExam)
    {
        this.activeExam = activeExam;
    }
}