package il.cshaifasweng.OCSFMediatorExample.entities;
import java.io.Serializable;
import javax.persistence.*;
import java.io.Serializable;
import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "questions")
public class Question implements Serializable {

    private static final long serialVersionUID = 1L;
    @Id
    private String questionId;
    private String courseID;
    private String topic;
    private String difficultyLevel;
    @Lob
    private byte[] questionDrawing;
    private String questionText;
    @ElementCollection(fetch = FetchType.EAGER)
    private List<String> options;
    private int correctAnswer;
    private String questionNumber;

    public Question() {
    }

    public Question(String courseID, String topic, String difficultyLevel,
                    String questionText, String [] options, int correctAnswer)
    {
        this.courseID = courseID;
        this.topic = topic;
        this.difficultyLevel = difficultyLevel;
        this.questionText = questionText;
        this.options=Arrays.asList(options);
        this.correctAnswer = correctAnswer;
    }
    public Question(String courseID, String topic, String difficultyLevel,
                    String questionText, String [] options, int correctAnswer, String questionNumber)
    {
        this.questionNumber=questionNumber;
        this.courseID = courseID;
        this.topic = topic;
        this.difficultyLevel = difficultyLevel;
        this.questionText = questionText;
        this.options=Arrays.asList(options);
        this.correctAnswer = correctAnswer;
        this.questionId=courseID+questionNumber;
    }

    public String getId() {
        return questionId;
    }

    public void setId(String id) {
        this.questionId = id;
    }

    public void setQuestionNumber(String questionNumber) {
        this.questionNumber = questionNumber;
    }

    public String getCourseID() {
        return courseID;
    }

    public void setCourseID(String course) {
        this.courseID = course;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public String getDifficultyLevel() {
        return difficultyLevel;
    }

    public void setDifficultyLevel(String difficulty) {
        this.difficultyLevel = difficulty;
    }

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    public String getAnswer(int index) {
        return options.get(index);
    }

    public void setAnswer(int index, String answer)
    {
        if(index >= 0 && index < options.size())
        {
            this.options.set(index, answer);
        }
    }
    public List<String> getOptions() {
        return options;
    }
    public void setOptions(List<String> options) {
        this.options = options;
    }

    public int getCorrectAnswer() {
        return correctAnswer;
    }

    public void setCorrectAnswer(int correctAnswer) {
        this.correctAnswer = correctAnswer;
    }

    public String getQuestionNumber() {
        return questionNumber;
    }

    public byte[] getQuestionDrawing() {
        return questionDrawing;
    }

    public void setQuestionDrawing(byte[] questionDrawing) {
        this.questionDrawing = questionDrawing;
    }

    @Override
    public String toString()
    {
        return "Question{" +
                "id='" + questionId + '\'' +
                ", course='" + courseID + '\'' +
                ", topic='" + topic + '\'' +
                ", difficulty='" + difficultyLevel + '\'' +
                '}';
    }
}