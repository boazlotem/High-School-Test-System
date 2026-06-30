package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.*;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;
@Entity
@Table(name = "Exams")
public class Exam implements Serializable
{
    public enum ExamStatus {PENDING, APPROVED,REJECTED, PUBLISHED};
    private String examID;
    private String courseID;
    private String subjectID;
    @Id
    private String examNum;
    private int examTime;
    private String teacherNotes;
    private String studentNotes;
    private String teacherName;
    private String teacherID;

    @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    private List<Question> questions;
    @ElementCollection
    private List<Integer> points;
    private String rejectionReason;
    @Enumerated(EnumType.STRING)
    private ExamStatus examStatus;
    private LocalDateTime createdAt;
    private String courseName;
    public Exam()
    {

    }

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

    public int getExamTime() {
        return examTime;
    }

    public String getExamID() {
        return examID;
    }
    public String getCourseID()
    {
        return courseID;
    }

    public String getExamNum() {
        return examNum;
    }

    public String getSubjectID() {
        return subjectID;
    }

    public String getStudentNotes() {
        return studentNotes;
    }

    public String getTeacherID()
    {
        return teacherID;
    }

    public String getTeacherName() {
        return teacherName;
    }

    public String getTeacherNotes() {
        return teacherNotes;
    }

    public List<Question> getQuestions() {
        return questions;
    }

    public List<Integer> getPoints() {
        return points;
    }

    public ExamStatus getExamStatus() {
        return examStatus;
    }

    public String getRejectionReason()
    {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason)
    {
        this.rejectionReason = rejectionReason;
    }

    public void setExamID(String examID) {
        this.examID = examID;
    }

    public void setExamNum(String examNum) {
        this.examNum = examNum;
    }

    public void setExamTime(int examTime) {
        this.examTime = examTime;
    }

    public void setSubjectID(String subjectID) {
        this.subjectID = subjectID;
    }

    public void setCourseID(String courseID) {
        this.courseID = courseID;
    }

    public void setTeacherID(String teacherID)
    {
        this.teacherID=teacherID;
    }

    public void setTeacherName(String teacherName) {
        this.teacherName = teacherName;
    }

    public void setStudentNotes(String studentNotes) {
        this.studentNotes = studentNotes;
    }

    public void setTeacherNotes(String teacherNotes) {
        this.teacherNotes = teacherNotes;
    }

    public void setPoints(List<Integer> points) {
        this.points = points;
    }

    public void setQuestions(List<Question> questions) {
        this.questions = questions;
    }

    public void setExamStatus(ExamStatus examStatus)
    {
        this.examStatus = examStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

}
