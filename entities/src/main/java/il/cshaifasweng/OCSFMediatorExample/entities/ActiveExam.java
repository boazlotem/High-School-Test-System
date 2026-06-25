package il.cshaifasweng.OCSFMediatorExample.entities;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.ManyToOne;
import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
public class ActiveExam implements Serializable
{
    @Id
    private String examNumber;
    @ManyToOne
    private Exam exam;
    private int realTime;
    private LocalDateTime startDateTime;
    private LocalDateTime endDateTime;
    private String activationCode;

    public ActiveExam()
    {

    }
    public ActiveExam(String examNumber, Exam exam, int realTime, LocalDateTime startDateTime, LocalDateTime endDateTime, String activationCode)
    {
        this.examNumber=examNumber;
        this.exam=exam;
        this.realTime=realTime;
        this.startDateTime=startDateTime;
        this.endDateTime=endDateTime;
        this.activationCode=activationCode;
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

    public LocalDateTime getStartDateTime() {
        return startDateTime;
    }

    public LocalDateTime getEndDateTime() {
        return endDateTime;
    }

    public String getActivationCode() {
        return activationCode;
    }

    public void setExamNumber(String examNumber) {
        this.examNumber = examNumber;
    }

    public void setExam(Exam exam) {
        this.exam = exam;
    }

    public void setRealTime(int realTime)
    {
        this.realTime += realTime;
    }

    public void setStartDateTime(LocalDateTime startDateTime) {
        this.startDateTime = startDateTime;
    }

    public void setEndDateTime(LocalDateTime endDateTime) {
        this.endDateTime = endDateTime;
    }

    public void setActivationCode(String activationCode) {
        this.activationCode = activationCode;
    }
}
