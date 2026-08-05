package il.cshaifasweng.OCSFMediatorExample.server;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import org.hibernate.Session;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// The server's entry point. It seeds the database with test data on first run, then starts
// listening for clients on port 3000.
public class App
{
    private static SimpleServer server;

    // Fills an empty database with courses, users, questions and one exam to work with.
    // It does nothing when any user already exists, so restarting the server cannot create
    // duplicates. Everything is saved in one transaction, rolled back on any failure.
    public static void generateTestData() {
        Session session = DataManager.getSessionFactory().openSession();

        // A single user is enough to tell that the database has already been seeded.
        User existingUser = session.createQuery("FROM User", User.class)
                .setMaxResults(1)
                .uniqueResult();
        if (existingUser != null) {
            System.out.println("Database already contains data — skipping seed.");
            session.close();
            return;
        }

        session.beginTransaction();

        try {
            // ==========================================
            // 1. Courses  (courseID, name, subjectID)
            // ==========================================
            Course math    = new Course("101", "Math",             "20");
            Course cs      = new Course("102", "Computer Science", "21");
            Course physics = new Course("103", "Physics",          "22");
            Course english = new Course("104", "English",          "23");

            session.save(math);
            session.save(cs);
            session.save(physics);
            session.save(english);

            // ==========================================
            // 2. Teachers
            // ==========================================
            Teacher teacher1 = new Teacher(100000001, "teacher1", "1234", "Tomer Bercovich");
            teacher1.addCourse(math);
            teacher1.addCourse(cs);

            Teacher teacher2 = new Teacher(100000002, "teacher2", "1234", "Boaz Lotem");
            teacher2.addCourse(physics);
            teacher2.addCourse(english);

            Teacher teacher3 = new Teacher(100000003, "teacher3", "1234", "Yossi Cohen");
            teacher3.addCourse(math);
            teacher3.addCourse(physics);

            session.save(teacher1);
            session.save(teacher2);
            session.save(teacher3);

            // ==========================================
            // 3. Course Heads - one per subject
            // ==========================================
            CourseHead mathHead    = new CourseHead(200000001, "head_math",    "1234", "Ruth Mizrahi", "20");
            CourseHead csHead      = new CourseHead(200000002, "head_cs",      "1234", "Netanel Siso ",  "21");
            CourseHead physicsHead = new CourseHead(200000003, "head_physics", "1234", "Maya Shani",   "22");
            CourseHead englishHead = new CourseHead(200000004, "head_english", "1234", "Niv Sofir",   "23");

            session.save(mathHead);
            session.save(csHead);
            session.save(physicsHead);
            session.save(englishHead);

            // ==========================================
            // 4. Principal
            // ==========================================
            Principal principal = new Principal(300000001, "principal", "1234", "Amit Erez");
            session.save(principal);

            // ==========================================
            // 5. Students
            // ==========================================
            Student student1 = new Student(400000001, "student1", "1234", "Omer Katz");
            student1.addCourse(math);
            student1.addCourse(cs);

            Student student2 = new Student(400000002, "student2", "1234", "Lior Ben-David");
            student2.addCourse(physics);
            student2.addCourse(english);

            Student student3 = new Student(400000003, "student3", "1234", "Tal Avraham");
            student3.addCourse(math);
            student3.addCourse(physics);
            student3.addCourse(english);

            session.save(student1);
            session.save(student2);
            session.save(student3);

            // ==========================================
            // 6. Questions - 2 per course
            // ==========================================
            // NOTE: correctAnswer is a 0-BASED index into the options array
            // (that is how DataManager.calculateGrade and TakeExamGUI treat it).

            // Math ("101")
            String[] mOpt1 = {"90 degrees", "180 degrees", "270 degrees", "360 degrees"};
            Question mQ1 = new Question("101", "Geometry", "Easy",
                    "What is the sum of the internal angles in a triangle?", mOpt1, 1, "001");

            String[] mOpt2 = {"x", "2x", "x^2", "2"};
            Question mQ2 = new Question("101", "Calculus", "Medium",
                    "What is the derivative of x^2?", mOpt2, 1, "002");

            String[] mOpt3 = {"11", "25", "30", "35"};
            Question mQ3 = new Question("101", "Algebra", "Easy",
                    "What is 5 * 6?", mOpt3, 2, "003");

            String[] mOpt4 = {"a^2+b^2=c^2", "a+b=c", "E=mc^2", "2a+2b=c"};
            Question mQ4 = new Question("101", "Geometry", "Hard",
                    "What is the Pythagorean theorem?", mOpt4, 0, "004");

            String[] mOpt5 = {"2", "4", "6", "8"};
            Question mQ5 = new Question("101", "Algebra", "Easy",
                    "Solve for x: 2x + 6 = 14", mOpt5, 1, "005");

            String[] mOpt6 = {"3.14", "3.41", "2.14", "3.12"};
            Question mQ6 = new Question("101", "Geometry", "Medium",
                    "What is the value of pi rounded to two decimal places?", mOpt6, 0, "006");

            // Computer Science ("102")
            String[] cOpt1 = {"Object Oriented Programming", "Only Object Programming", "Overload Object Parameter", "None of the above"};
            Question cQ1 = new Question("102", "Basics", "Easy",
                    "What does OOP stand for?", cOpt1, 0, "001");

            String[] cOpt2 = {"O(1)", "O(n)", "O(n log n)", "O(log n)"};
            Question cQ2 = new Question("102", "Algorithms", "Hard",
                    "What is the worst-case time complexity of Binary Search?", cOpt2, 3, "002");

            // Physics ("103")
            String[] pOpt1 = {"Newton", "Joule", "Watt", "Pascal"};
            Question pQ1 = new Question("103", "Mechanics", "Easy",
                    "What is the SI unit of force?", pOpt1, 0, "001");

            String[] pOpt2 = {"E=mc^2", "F=ma", "V=IR", "PV=nRT"};
            Question pQ2 = new Question("103", "Relativity", "Medium",
                    "Which equation expresses mass-energy equivalence?", pOpt2, 0, "002");

            // English ("104")
            String[] eOpt1 = {"Noun", "Verb", "Adjective", "Adverb"};
            Question eQ1 = new Question("104", "Grammar", "Easy",
                    "Which part of speech describes an action?", eOpt1, 1, "001");

            String[] eOpt2 = {"William Shakespeare", "Charles Dickens", "Jane Austen", "Mark Twain"};
            Question eQ2 = new Question("104", "Literature", "Medium",
                    "Who wrote the play 'Hamlet'?", eOpt2, 0, "002");

            session.save(mQ1); session.save(mQ2); session.save(mQ3);
            session.save(mQ4); session.save(mQ5); session.save(mQ6);
            session.save(cQ1); session.save(cQ2);
            session.save(pQ1); session.save(pQ2);
            session.save(eQ1); session.save(eQ2);

            // ==========================================
            // 7. Exam - Math, PENDING (deliberately NOT published as an ActiveExam,
            //    so no student can enter it; the Math CourseHead reviews it first)
            // ==========================================
            List<Question> mathExamQuestions = new ArrayList<>(Arrays.asList(mQ1, mQ3, mQ5, mQ6));
            List<Integer> mathExamPoints = new ArrayList<>(Arrays.asList(25, 25, 25, 25));

            Exam mathExam = new Exam(
                    "01",                // examID   -> examNum "2010101"
                    "101",                      // courseID (Math)
                    "20",                       // subjectID
                    "No calculators allowed",   // teacherNotes
                    "Good luck!",               // studentNotes
                    "100000001",                // teacherID (admin)
                    "Admin Teacher",            // teacherName
                    90,                         // examTime (minutes)
                    mathExamQuestions,
                    mathExamPoints,
                    "Math"
            );
            session.save(mathExam);

            session.getTransaction().commit();

        } catch (Exception e) {
            session.getTransaction().rollback();
            e.printStackTrace();
        } finally {
            session.close();
        }
    }

    // Starts the server: seeds the database if needed, then listens on port 3000 for
    // clients. The port is fixed here and matches the one the connect screen defaults to.
    public static void main( String[] args ) throws IOException
    {
        generateTestData();
        server = new SimpleServer(3000);
        server.listen();
    }
}
