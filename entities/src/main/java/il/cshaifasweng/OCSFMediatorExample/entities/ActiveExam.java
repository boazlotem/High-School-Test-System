package il.cshaifasweng.OCSFMediatorExample.entities;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.ManyToOne;
import java.io.Serializable;
import java.time.LocalDateTime;

@Entity
// An approved exam that has been opened to students. It adds the things a live sitting
// needs on top of the exam itself: a time window, the actual time allowed, and the code
// students type to get in.
public class ActiveExam implements Serializable
{
    @Id
    private String examNumber;
    @ManyToOne
    private Exam exam;
    // Minutes actually allowed for this sitting. It starts from the exam's own time and
    // grows when a teacher grants an extension.
    private int realTime;
    // Start and end of the window during which students may open this exam.
    private LocalDateTime startDateTime;
    private LocalDateTime endDateTime;
    // The code students enter to reach this exam.
    private String activationCode;

    // Empty constructor required by Hibernate; not meant for application code.
    public ActiveExam()
    {

    }
    // Opens an approved exam to students within the given time window.
    public ActiveExam(String examNumber, Exam exam, int realTime, LocalDateTime startDateTime, LocalDateTime endDateTime, String activationCode)
    {
        this.examNumber=examNumber;
        this.exam=exam;
        this.realTime=realTime;
        this.startDateTime=startDateTime;
        this.endDateTime=endDateTime;
        this.activationCode=activationCode;
    }

    // Returns the exam number, shared with the underlying Exam.
    public String getExamNumber()
    {
        return examNumber;
    }

    // Returns the exam being sat, with its questions and marks.
    public Exam getExam() {
        return exam;
    }

    // Returns the minutes allowed for this sitting, including any extensions granted.
    public int getRealTime() {
        return realTime;
    }

    // Returns when the exam window opens.
    public LocalDateTime getStartDateTime() {
        return startDateTime;
    }

    // Returns when the exam window closes.
    public LocalDateTime getEndDateTime() {
        return endDateTime;
    }

    // Returns the code students type to reach this exam.
    public String getActivationCode() {
        return activationCode;
    }

    // Sets the exam number.
    public void setExamNumber(String examNumber) {
        this.examNumber = examNumber;
    }

    // Sets the exam being sat.
    public void setExam(Exam exam) {
        this.exam = exam;
    }

    // Adds to the time allowed rather than replacing it, despite the "set" name: the
    // argument is the extra minutes to grant, which is how time extensions are applied.
    // Passing the full new total here would double the time.
    public void setRealTime(int realTime)
    {
        this.realTime += realTime;
    }

    // Sets when the exam window opens.
    public void setStartDateTime(LocalDateTime startDateTime) {
        this.startDateTime = startDateTime;
    }

    // Sets when the exam window closes.
    public void setEndDateTime(LocalDateTime endDateTime) {
        this.endDateTime = endDateTime;
    }

    // Sets the code students type to reach this exam.
    public void setActivationCode(String activationCode) {
        this.activationCode = activationCode;
    }
}
