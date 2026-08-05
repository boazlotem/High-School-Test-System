package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
@Entity
@Table(name = "Exams")
// An exam a teacher has put together from questions in the bank. It moves through the
// lifecycle PENDING -> APPROVED or REJECTED -> PUBLISHED: the teacher creates it, the
// course head for its subject reviews it, and once approved it can be opened to students
// as an ActiveExam.
public class Exam implements Serializable
{
    // PENDING waits for the course head, APPROVED and REJECTED are their decision, and
    // PUBLISHED means it has been opened to students as an ActiveExam.
    public enum ExamStatus {PENDING, APPROVED,REJECTED, PUBLISHED};
    private String examID;
    private String courseID;
    // The subject that decides which course head reviews this exam.
    private String subjectID;
    // Database key, built as subjectID + courseID + examID.
    @Id
    private String examNum;
    // How long students get, in minutes.
    private int examTime;
    // Notes only the teacher sees.
    private String teacherNotes;
    // Notes shown to students when they sit the exam.
    private String studentNotes;
    private String teacherName;
    private String teacherID;

    @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    private List<Question> questions;
    // Marks per question, lined up by position with the questions list. They are expected
    // to add up to 100.
    @ElementCollection
    private List<Integer> points;
    // Why the course head rejected it; empty string while it has not been rejected.
    private String rejectionReason;
    @Enumerated(EnumType.STRING)
    private ExamStatus examStatus;
    private LocalDateTime createdAt;
    private String courseName;
    // Empty constructor required by Hibernate; not meant for application code.
    public Exam()
    {

    }

    // Creates an exam without an exam ID, which leaves the database key examNum unset.
    // Use the constructor below for an exam that is going to be saved.
    public Exam(String courseID, String subjectID, String teacherNotes, String studentNotes, String teacherID, String teacherName, int examTime, List<Question> questions, List
            <Integer> points, String courseName)
    {
        this.courseID=courseID;
        this.subjectID=subjectID;
        this.examTime=examTime;
        this.teacherID=teacherID;
        this.teacherName=teacherName;
        this.teacherNotes=teacherNotes;
        this.studentNotes=studentNotes;
        this.questions=questions;
        this.points=points;
        this.examStatus=ExamStatus.PENDING;
        this.rejectionReason="";
        this.createdAt=LocalDateTime.now();
        this.courseName=courseName;
    }
    // Creates a fully identified exam ready to be saved. It always starts as PENDING with
    // no rejection reason, and the creation time is stamped here.
    public Exam(String examID, String courseID, String subjectID, String teacherNotes, String studentNotes, String teacherID, String teacherName, int examTime, List<Question> questions, List
            <Integer> points, String courseName)
    {
        this.examNum = subjectID + courseID + examID;
        this.examID=examID;
        this.courseID=courseID;
        this.subjectID=subjectID;
        this.examTime=examTime;
        this.teacherID=teacherID;
        this.teacherName=teacherName;
        this.teacherNotes=teacherNotes;
        this.studentNotes=studentNotes;
        this.questions=questions;
        this.points=points;
        this.examStatus=ExamStatus.PENDING;
        this.rejectionReason="";
        this.createdAt=LocalDateTime.now();
        this.courseName=courseName;
    }

    // Returns how long students get, in minutes.
    public int getExamTime() {
        return examTime;
    }

    // Returns the exam's number within its course.
    public String getExamID() {
        return examID;
    }
    // Returns the course this exam belongs to.
    public String getCourseID()
    {
        return courseID;
    }

    // Returns the database key (subject + course + exam ID joined together).
    public String getExamNum() {
        return examNum;
    }

    // Returns the subject, which decides which course head reviews this exam.
    public String getSubjectID() {
        return subjectID;
    }

    // Returns the notes shown to students during the exam.
    public String getStudentNotes() {
        return studentNotes;
    }

    // Returns the ID of the teacher who created this exam.
    public String getTeacherID()
    {
        return teacherID;
    }

    // Returns the name of the teacher who created this exam.
    public String getTeacherName() {
        return teacherName;
    }

    // Returns the notes only the teacher sees.
    public String getTeacherNotes() {
        return teacherNotes;
    }

    // Returns the questions that make up this exam, in order.
    public List<Question> getQuestions() {
        return questions;
    }

    // Returns the marks per question, lined up by position with the questions list.
    public List<Integer> getPoints() {
        return points;
    }

    // Returns where the exam stands: PENDING, APPROVED, REJECTED or PUBLISHED.
    public ExamStatus getExamStatus() {
        return examStatus;
    }

    // Returns why the course head rejected the exam, or an empty string if they did not.
    public String getRejectionReason()
    {
        return rejectionReason;
    }

    // Records why the course head rejected the exam.
    public void setRejectionReason(String rejectionReason)
    {
        this.rejectionReason = rejectionReason;
    }

    // Sets the exam's number within its course. Note this does not rebuild examNum, which
    // is only assembled by the full constructor.
    public void setExamID(String examID) {
        this.examID = examID;
    }

    // Sets the database key directly.
    public void setExamNum(String examNum) {
        this.examNum = examNum;
    }

    // Sets how long students get, in minutes.
    public void setExamTime(int examTime) {
        this.examTime = examTime;
    }

    // Sets the subject that decides who reviews this exam.
    public void setSubjectID(String subjectID) {
        this.subjectID = subjectID;
    }

    // Sets the course this exam belongs to.
    public void setCourseID(String courseID) {
        this.courseID = courseID;
    }

    // Sets the ID of the teacher who created this exam.
    public void setTeacherID(String teacherID)
    {
        this.teacherID=teacherID;
    }

    // Sets the name of the teacher who created this exam.
    public void setTeacherName(String teacherName) {
        this.teacherName = teacherName;
    }

    // Sets the notes shown to students during the exam.
    public void setStudentNotes(String studentNotes) {
        this.studentNotes = studentNotes;
    }

    // Sets the notes only the teacher sees.
    public void setTeacherNotes(String teacherNotes) {
        this.teacherNotes = teacherNotes;
    }

    // Replaces the marks per question. The order must match the questions list.
    public void setPoints(List<Integer> points) {
        this.points = points;
    }

    // Replaces the exam's questions. The order must match the points list.
    public void setQuestions(List<Question> questions) {
        this.questions = questions;
    }

    // Moves the exam to a new status, e.g. from PENDING to APPROVED.
    public void setExamStatus(ExamStatus examStatus)
    {
        this.examStatus = examStatus;
    }

    // Returns when the exam was created.
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // Sets when the exam was created.
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    // Returns the course's display name, stored on the exam so screens can show it
    // without having to look the course up.
    public String getCourseName() {
        return courseName;
    }

    // Sets the course's display name.
    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

}
