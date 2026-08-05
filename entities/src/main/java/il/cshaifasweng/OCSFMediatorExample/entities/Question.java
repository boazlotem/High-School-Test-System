package il.cshaifasweng.OCSFMediatorExample.entities;
import java.io.Serializable;
import javax.persistence.*;
import java.io.Serializable;
import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "questions")
// One multiple-choice question in the question bank. Teachers write questions per course,
// and exams are then built out of them.
public class Question implements Serializable {

    private static final long serialVersionUID = 1L;
    // Unique key, built as courseID + questionNumber so it is unique across all courses
    // while the question number on its own only has to be unique inside one course.
    @Id
    private String questionId;
    private String courseID;
    private String topic;
    private String difficultyLevel;
    // Optional picture that goes with the question, stored as raw image bytes.
    @Lob
    private byte[] questionDrawing;
    private String questionText;
    // The four answer choices. EAGER because the client needs them after the server's
    // Hibernate session has already closed.
    @ElementCollection(fetch = FetchType.EAGER)
    private List<String> options;
    // Index of the right answer inside options, counting from 0. Screens that show
    // "Option 1..4" add one when displaying it.
    private int correctAnswer;
    private String questionNumber;

    // Empty constructor required by Hibernate; not meant for application code.
    public Question() {
    }

    // Creates a question without a question number, which leaves questionId unset. Use the
    // longer constructor when the question is going to be saved to the database.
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
    // Creates a fully identified question. correctAnswer is a 0-based index into options.
    // The database key is built here by joining the course ID and the question number.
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

    // Returns the database key (course ID joined with question number).
    public String getId() {
        return questionId;
    }

    // Sets the database key directly.
    public void setId(String id) {
        this.questionId = id;
    }

    // Sets the question's number within its course. Note this does not rebuild the
    // database key, which is only assembled by the full constructor.
    public void setQuestionNumber(String questionNumber) {
        this.questionNumber = questionNumber;
    }

    // Returns the course this question belongs to.
    public String getCourseID() {
        return courseID;
    }

    // Sets the course this question belongs to.
    public void setCourseID(String course) {
        this.courseID = course;
    }

    // Returns the topic inside the course, used to filter questions when building an exam.
    public String getTopic() {
        return topic;
    }

    // Sets the question's topic.
    public void setTopic(String topic) {
        this.topic = topic;
    }

    // Returns how hard the question is, used when generating an exam automatically.
    public String getDifficultyLevel() {
        return difficultyLevel;
    }

    // Sets how hard the question is.
    public void setDifficultyLevel(String difficulty) {
        this.difficultyLevel = difficulty;
    }

    // Returns the wording of the question.
    public String getQuestionText() {
        return questionText;
    }

    // Sets the wording of the question.
    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    // Returns one answer choice by its 0-based position.
    public String getAnswer(int index) {
        return options.get(index);
    }

    // Replaces one answer choice. An index outside the list is ignored rather than
    // throwing, so a bad index fails quietly.
    public void setAnswer(int index, String answer)
    {
        if(index >= 0 && index < options.size())
        {
            this.options.set(index, answer);
        }
    }
    // Returns all answer choices in order.
    public List<String> getOptions() {
        return options;
    }
    // Replaces the whole list of answer choices.
    public void setOptions(List<String> options) {
        this.options = options;
    }

    // Returns the 0-based index of the correct choice.
    public int getCorrectAnswer() {
        return correctAnswer;
    }

    // Sets the 0-based index of the correct choice.
    public void setCorrectAnswer(int correctAnswer) {
        this.correctAnswer = correctAnswer;
    }

    // Returns the question's number within its course.
    public String getQuestionNumber() {
        return questionNumber;
    }

    // Returns the attached picture as image bytes, or null when there is no picture.
    public byte[] getQuestionDrawing() {
        return questionDrawing;
    }

    // Attaches a picture to the question, given as image bytes.
    public void setQuestionDrawing(byte[] questionDrawing) {
        this.questionDrawing = questionDrawing;
    }

    // Short description for logging. Leaves out the question text and answers so the
    // output stays on one line.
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