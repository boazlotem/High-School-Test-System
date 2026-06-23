package il.cshaifasweng.OCSFMediatorExample.entities;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.ManyToOne;

@Entity
public class ActiveExam
{
    @Id
    private String examNumber;
    @ManyToOne
    private Exam exam;
    private int realTime;

    public ActiveExam()
    {

    }
    public ActiveExam(String examNumber, Exam exam, int realTime)
    {
        this.examNumber=examNumber;
        this.exam=exam;
        this.realTime=realTime;
    }

    public String getExamNumber()
    {
        return examNumber;
    }

    public Exam getExam() {
        return exam;
    }

    public int getRealTime() {
        return realTime;
    }

    public void setExamNumber(String examNumber) {
        this.examNumber = examNumber;
    }

    public void setExam(Exam exam) {
        this.exam = exam;
    }

    public void setRealTime(int realTime) {
        this.realTime = realTime;
    }
}
