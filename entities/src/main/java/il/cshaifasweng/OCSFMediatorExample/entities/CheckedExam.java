package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.*;
import java.io.Serializable;

@Entity
@Table(name = "CheckedExam")
public class CheckedExam implements Serializable
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private int grade;
    private String examComments;
    @OneToOne
    @JoinColumn(name = "solvedExam_id")
    private SolvedExam solvedExam;
    private boolean isPublished;

    public CheckedExam()
    {

    }
    public CheckedExam(SolvedExam solvedExam, String examComments, int grade)
    {
        this.solvedExam=solvedExam;
        this.examComments=examComments;
        this.grade=grade;
        this.isPublished=false;
    }

    public int getGrade() {
        return grade;
    }

    public SolvedExam getSolvedExam() {
        return solvedExam;
    }

    public String getExamComments() {
        return examComments;
    }

    public boolean isPublished() {
        return isPublished;
    }

    public void setGrade(int grade) {
        this.grade = grade;
    }

    public void setSolvedExam(SolvedExam solvedExam) {
        this.solvedExam = solvedExam;
    }

    public void setExamComments(String examComments) {
        this.examComments = examComments;
    }

    public void setPublished(boolean published) {
        isPublished = published;
    }
}
