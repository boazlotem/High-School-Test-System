package il.cshaifasweng.OCSFMediatorExample.entities;
import javax.persistence.*;
import java.io.Serializable;
import java.util.List;

@Entity
@Table(name = "SolvedExam")
public class SolvedExam implements Serializable
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    @ManyToOne
    @JoinColumn(name = "exam_examNum")
    private Exam examInstance;
    private String studentID;
    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn(name = "answer_index")
    private List<Integer> studentAnswer;
    private int time;
    private boolean isChecked;
    @Transient
    private boolean gradeApproved;

    public SolvedExam()
    {

    }
    public SolvedExam(Exam examInstance, String studentID, List<Integer> studentAnswer, int time)
    {
        this.examInstance=examInstance;
        this.studentID=studentID;
        this.studentAnswer=studentAnswer;
        this.time=time;
        this.isChecked=false;
    }

    public int getId() {
        return id;
    }

    public Exam getExamInstance()
    {
        return examInstance;
    }

    public String getStudentID() {
        return studentID;
    }

    public List<Integer> getStudentAnswer() {
        return studentAnswer;
    }

    public int getTime() {
        return time;
    }

    public boolean isChecked() {
        return isChecked;
    }

    public void setSolvedExamInstance(Exam examInstance) {
        this.examInstance = examInstance;
    }

    public void setStudentID(String studentID) {
        this.studentID = studentID;
    }

    public void setStudentAnswer(List<Integer> studentAnswer) {
        this.studentAnswer = studentAnswer;
    }

    public void setTime(int time) {
        this.time = time;
    }

    public void setChecked(boolean checked) {
        isChecked = checked;
    }

    public void setId(int id) {
        this.id = id;
    }

    public boolean isGradeApproved() {
    return gradeApproved;
    }

    public void setGradeApproved(boolean gradeApproved) {
        this.gradeApproved = gradeApproved;
    }
}
