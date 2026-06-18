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
    private String id;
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

    public Question() {}

    public Question(String courseID, String topic, String difficultyLevel,
                    String questionText, String [] options, int correctAnswer, String questionNumber)
    {
        this.courseID = courseID;
        this.topic = topic;
        this.difficultyLevel = difficultyLevel;
        this.questionText = questionText;
        this.options=Arrays.asList(options);
        this.correctAnswer = correctAnswer;
        int num =questionNumber==null ? 0 : Integer.parseInt(questionNumber);
        this.questionNumber = String.format("%03d", num);
        this.id=courseID+this.questionNumber;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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

    @Override
    public String toString()
    {
        return "Question{" +
                "id='" + id + '\'' +
                ", course='" + courseID + '\'' +
                ", topic='" + topic + '\'' +
                ", difficulty='" + difficultyLevel + '\'' +
                '}';
    }
}