package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.*;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Entity
@DiscriminatorValue("Student")
// A student: takes exams and chats with the course study bots. The course list decides
// which exams and bots they are allowed to reach.
public class Student extends User implements Serializable {

    private static final long serialVersionUID = 1L;
    // True while the student is sitting an exam right now.
    Boolean inExam;
    // The exam currently being taken, or null when inExam is false.
    @OneToOne(fetch = FetchType.EAGER)
    ActiveExam activeExam;
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "course_student",
            joinColumns = @JoinColumn(name = "student_id"),
            inverseJoinColumns = @JoinColumn(name = "course_id")
    )
    private List<Course> courseList = new ArrayList<>();

    // Empty constructor required by Hibernate; not meant for application code.
    public Student() {
    }


    // Creates a student who is not in an exam and has no courses yet.
    public Student(int userID, String userName, String password, String personalName) {
        super(userID, userName, password, personalName);
        inExam=false;
    }

    // Returns the courses this student is registered to.
    public List<Course> getCourseList() {
        return courseList;
    }

    // True while the student is sitting an exam.
    public Boolean getInExam()
    {
        return inExam;
    }

    // Returns the exam being taken right now, or null if there isn't one.
    public ActiveExam getActiveExam()
    {
        return activeExam;
    }

    // Replaces the whole course list at once.
    public void setCourseList(List<Course> courseList) {
        this.courseList = courseList;
    }

    // Registers the student to one more course. Ignores null and courses already in the
    // list, so calling it twice cannot create a duplicate registration.
    public void addCourse(Course course) {
        if (course != null && !this.courseList.contains(course)) {
            this.courseList.add(course);
        }
    }
    // Marks the student as being in an exam or not.
    public void setInExam(Boolean value)
    {
        inExam=value;
    }

    // Sets the exam the student is currently taking.
    public void setActiveExam(ActiveExam activeExam)
    {
        this.activeExam = activeExam;
    }
}