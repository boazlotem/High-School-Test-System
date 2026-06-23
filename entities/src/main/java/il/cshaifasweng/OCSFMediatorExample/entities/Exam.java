package il.cshaifasweng.OCSFMediatorExample.entities;

import javax.persistence.*;
import java.io.Serializable;
import java.util.List;
@Entity
@Table(name = "Exams")
public class Exam implements Serializable
{

    private String examID;
    private String courseID;
    private String subjectID;
    @Id
    private String examNum;
    private int examTime;
    private String teacherNotes;
    private String studentNotes;
    private String teacherName;
    @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    private List<Question> questions;
    @ElementCollection
    private List<Integer> points;
    private Boolean examStatus;

    public Exam()
    {

    }

    public Exam(String courseID, String subjectID, String teacherNotes, String studentNotes, String teacherName, int examTime, List<Question> questions, List
                <Integer> points)
    {
        this.courseID=courseID;
        this.subjectID=subjectID;
        this.examTime=examTime;
        this.teacherName=teacherName;
        this.teacherNotes=teacherNotes;
        this.studentNotes=studentNotes;
        this.questions=questions;
        this.points=points;
        this.examStatus=false;
    }
    public Exam(String examID, String courseID, String subjectID, String teacherNotes, String studentNotes, String teacherName, int examTime, List<Question> questions, List
            <Integer> points)
    {
        this.examNum = subjectID + courseID + examID;
        this.examID=examID;
        this.courseID=courseID;
        this.subjectID=subjectID;
        this.examTime=examTime;
        this.teacherName=teacherName;
        this.teacherNotes=teacherNotes;
        this.studentNotes=studentNotes;
        this.questions=questions;
        this.points=points;
        this.examStatus=false;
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

    public Boolean getExamStatus() {
        return examStatus;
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

    public void setExamStatus(Boolean examStatus) {
        this.examStatus = examStatus;
    }
}
