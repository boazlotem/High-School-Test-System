package il.cshaifasweng.OCSFMediatorExample.server;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import org.hibernate.Session;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class App
{
    private static SimpleServer server;

    public static void generateTestData() {
        Session session = DataManager.getSessionFactory().openSession();
        session.beginTransaction();

        try {
            // ==========================================
            // 1.  יצירת קורסים, מורה, סטודנט
            // ==========================================
            Course math = new Course("10", "Math", "12");
            Course cs = new Course("11", "Computer Science", "13");
            Course physics = new Course("14", "Physics", "15");

            Teacher testTeacher = new Teacher(123456789, "admin", "1234", "Test");
            testTeacher.addCourse(math);
            testTeacher.addCourse(cs);
            testTeacher.addCourse(physics);

            session.save(math);
            session.save(cs);
            session.save(physics);
            Principal principal = new Principal(67676767, "principal", "1234", "Test2");

            testTeacher.addCourse(math);
            testTeacher.addCourse(cs);

            Teacher testTeacher2 = new Teacher(111111111, "teacher2", "1234", "Test2");
            testTeacher2.addCourse(math);

            CourseHead h1 = new CourseHead(111,"amit","1111","amiti","12");
            session.save(h1);

            session.save(math);
            session.save(cs);
            session.save(testTeacher);
            session.save(testTeacher2);
            session.save(principal);

            Student testStudent = new Student(0, "student", "1234", "Student Test");
            testStudent.addCourse(math);
            session.save(testStudent);

            Student testStudent1 = new Student(1, "student1", "1234", "Student Test1");
            testStudent1.addCourse(math);
            session.save(testStudent1);

            Student testStudent2 = new Student(207432592, "niv", "1234", "Niv Sofir");
            testStudent2.addCourse(math);
            testStudent2.addCourse(cs);
            session.save(testStudent2);

            // ==========================================
            // 2. שאלות - קורס מתמטיקה ("10")
            // ==========================================
            String[] mOpt1 = {"90 degrees", "180 degrees", "270 degrees", "360 degrees"};
            Question mQ1 = new Question("10", "Geometry", "Easy",
                    "What is the sum of the internal angles in a triangle?", mOpt1, 1, "000");

            String[] mOpt2 = {"11", "25", "30", "35"};
            Question mQ2 = new Question("10", "Algebra", "Easy",
                    "What is 5 * 6?", mOpt2, 2, "001");

            String[] mOpt3 = {"x", "2x", "x^2", "2"};
            Question mQ3 = new Question("10", "Calculus", "Medium", "What is the derivative of x^2?", mOpt3, 2, "002");

            String[] mOpt4 = {"a^2+b^2=c^2", "a+b=c", "E=mc^2", "2a+2b=c"};
            Question mQ4 = new Question("10", "Geometry", "Hard", "What is the Pythagorean theorem?", mOpt4, 1, "003");

            session.save(mQ1); session.save(mQ2); session.save(mQ3); session.save(mQ4);

            // ==========================================
            // 3. שאלות - קורס מדעי המחשב ("11")
            // ==========================================
            String[] cOpt1 = {"Object Oriented Programming", "Only Object Programming", "Overload Object Parameter", "None of the above"};
            Question cQ1 = new Question("11", "Basics", "Easy", "What does OOP stand for?", cOpt1, 1, "000");

            String[] cOpt2 = {"int", "boolean", "String", "double"};
            Question cQ2 = new Question("11", "Java Basics", "Medium", "Which of the following is NOT a primitive type in Java?", cOpt2, 3, "001");

            String[] cOpt3 = {"O(1)", "O(n)", "O(n log n)", "O(log n)"};
            Question cQ3 = new Question("11", "Algorithms", "Hard", "What is the worst-case time complexity of Binary Search?", cOpt3, 4, "002");

            String[] cOpt4 = {"Server Query Language", "Structured Query Language", "System Query Logic", "Simple Question Language"};
            Question cQ4 = new Question("11", "Databases", "Medium", "What does SQL stand for?", cOpt4, 2, "003");

            session.save(cQ1); session.save(cQ2); session.save(cQ3); session.save(cQ4);

            // ==========================================
            // 4. מבחנים - קורס מתמטיקה
            // ==========================================
            List<Question> mathExam1Questions = new ArrayList<>(java.util.Arrays.asList(mQ1, mQ2));
            List<Integer> mathExam1Points = new ArrayList<>(java.util.Arrays.asList(50, 50));
            // מבחן 1: מאושר (status = true)
            Exam mathExam1 = new Exam("00", "10", "12", "No calculators allowed", "Good luck!", "123456789","testTeacher", 90, mathExam1Questions, mathExam1Points, "Math");
            mathExam1.setExamStatus(Exam.ExamStatus.APPROVED);
            session.save(mathExam1);

            List<Integer> ans=new ArrayList<>();
            ans.add(2);
            ans.add(3);
            SolvedExam solvedExam1=new SolvedExam(mathExam1, "123", ans, 45);
            session.save(solvedExam1);
            List<Integer> ans1=new ArrayList<>();
            ans1.add(2);
            ans1.add(1);
            SolvedExam solvedExam2=new SolvedExam(mathExam1, "124", ans1, 55);
            session.save(solvedExam2);


            List<Question> mathExam2Questions = new ArrayList<>(java.util.Arrays.asList(mQ3, mQ4));
            List<Integer> mathExam2Points = new ArrayList<>(java.util.Arrays.asList(40, 60));
            // מבחן 2: ממתין לאישור
            Exam mathExam2 = new Exam("01", "10", "12", "Check formulas carefully", " ", "123456789", "testTeacher", 120, mathExam2Questions, mathExam2Points, "Math");
            session.save(mathExam2);

            // מבחן 3: ממתין לאישור - של teacher2
            List<Question> mathExam3Questions = new ArrayList<>(java.util.Arrays.asList(mQ1, mQ3));
            List<Integer> mathExam3Points = new ArrayList<>(java.util.Arrays.asList(50, 50));
            Exam mathExam3 = new Exam("02", "10", "12", "Teacher2 notes", "Good luck!", "111111111", "Test2", 60, mathExam3Questions, mathExam3Points, "Math");
            session.save(mathExam3);

            // ==========================================
            // 5. מבחנים - קורס מדעי המחשב
            // ==========================================
            List<Question> csExam1Questions = new ArrayList<>(java.util.Arrays.asList(cQ1, cQ2, cQ4));
            List<Integer> csExam1Points = new ArrayList<>(java.util.Arrays.asList(30, 30, 40));
            // מבחן 1: מאושר (status = true)
            Exam csExam1 = new Exam("00", "11", "13", "Open material", "Write clean code", "123456789", "testTeacher", 60, csExam1Questions, csExam1Points, "Computer Science");
            csExam1.setExamStatus(Exam.ExamStatus.APPROVED);
            session.save(csExam1);

            List<Question> csExam2Questions = new ArrayList<>(java.util.Arrays.asList(cQ3, cQ4));
            List<Integer> csExam2Points = new ArrayList<>(java.util.Arrays.asList(50, 50));
            // מבחן 2: ממתין לאישור
            Exam csExam2 = new Exam("01", "11", "13", "Focus on complexity", "Pay attention to time","123456789", "testTeacher", 180, csExam2Questions, csExam2Points, "Computer Science");
            session.save(csExam2);

            // ==========================================
            // 6. Active Exams - מבחנים פעילים עם קוד ביצוע
            // ==========================================

            // קוד תקין: הסטודנט רשום לקורס מתמטיקה
            ActiveExam activeMathExam = new ActiveExam(
                    "120010",
                    mathExam1,
                    mathExam1.getExamTime(),
                    java.time.LocalDateTime.now().minusMinutes(10),
                    java.time.LocalDateTime.now().plusHours(2),
                    "M123"
            );
            session.save(activeMathExam);

            // קוד קיים אבל הסטודנט לא רשום לקורס מדעי המחשב
            ActiveExam activeCsExam = new ActiveExam(
                    "130011",
                    csExam1,
                    csExam1.getExamTime(),
                    java.time.LocalDateTime.now().minusMinutes(10),
                    java.time.LocalDateTime.now().plusHours(2),
                    "C123"
            );
            session.save(activeCsExam);

            session.getTransaction().commit();

        } catch (Exception e) {
            session.getTransaction().rollback();
            e.printStackTrace();
        } finally {
            session.close();
        }
    }

    public static void main( String[] args ) throws IOException
    {
        generateTestData();
        server = new SimpleServer(3000);
        server.listen();
    }
}