package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.*;
import java.io.Serializable;

@Entity
@Table(name = "CheckedExam")
// A graded submission: the mark and the teacher's comments attached to one SolvedExam.
// Kept separate from the submission itself so a student's answers stay untouched by grading.
public class CheckedExam implements Serializable
{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private int grade;
    // The teacher's written feedback on the exam as a whole.
    private String examComments;
    // The submission this grade belongs to; one grade per submission.
    @OneToOne
    @JoinColumn(name = "solvedExam_id")
    private SolvedExam solvedExam;
    private boolean isPublished;
    private boolean isGradeApproved;

    // Empty constructor required by Hibernate; not meant for application code.
    public CheckedExam()
    {

    }
    // Records a grade for a submission. It starts neither approved nor published, so the
    // student cannot see it until the teacher releases it.
    public CheckedExam(SolvedExam solvedExam, String examComments, int grade)
    {
        this.solvedExam=solvedExam;
        this.examComments=examComments;
        this.grade=grade;
        this.isPublished=false;
        this.isGradeApproved = false;
    }

    // Returns the database-generated ID of this grade record.
    public int getId() {
        return id;
    }

    // Sets the database ID directly.
    public void setId(int id) {
    this.id = id;
    }

    // Returns the mark awarded, out of 100.
    public int getGrade() {
        return grade;
    }

    // Returns the submission this grade belongs to.
    public SolvedExam getSolvedExam() {
        return solvedExam;
    }

    // Returns the teacher's written feedback.
    public String getExamComments() {
        return examComments;
    }

    // True once the grade has been released to the student.
    public boolean isPublished() {
        return isPublished;
    }

    // Sets the mark awarded, out of 100.
    public void setGrade(int grade) {
        this.grade = grade;
    }

    // Sets the submission this grade belongs to.
    public void setSolvedExam(SolvedExam solvedExam) {
        this.solvedExam = solvedExam;
    }

    // Sets the teacher's written feedback.
    public void setExamComments(String examComments) {
        this.examComments = examComments;
    }

    // Marks the grade as released to the student, or not.
    public void setPublished(boolean published) {
        isPublished = published;
    }

    // True once the teacher has confirmed the mark, which is the step before publishing.
    public boolean isGradeApproved() {
    return isGradeApproved;
    }

    // Marks the grade as confirmed by the teacher, or not.
    public void setGradeApproved(boolean gradeApproved) {
        isGradeApproved = gradeApproved;
    }
}
