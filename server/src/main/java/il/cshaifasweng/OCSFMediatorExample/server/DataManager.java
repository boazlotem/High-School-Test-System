package il.cshaifasweng.OCSFMediatorExample.server;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import org.hibernate.HibernateException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.Configuration;
import org.hibernate.service.ServiceRegistry;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DataManager {
    private static SessionFactory sessionFactory;

    // This method updates the login status of a user in the database.
    // It takes the user's ID and the new login status as parameters.
    public static synchronized void updateUserLoginStatus(int userId, boolean isLoggedIn) {
        Session session = null;
        try {
            session = sessionFactory.openSession();
            session.beginTransaction();

            // get the User entity from the database using the provided userId
            User user = session.get(User.class, userId);

            if (user != null) {
                // update the user's login status
                user.setIsLoggedIn(isLoggedIn);
                System.err.println("success " + user.getUserID());
                session.update(user);
                session.getTransaction().commit();
            }
        } catch (Exception e) {
            if (session != null && session.getTransaction().isActive()) {
                session.getTransaction().rollback();
            }
            e.printStackTrace();
        } finally {
            if (session != null) {
                session.close();
            }
        }
    }

    static SessionFactory getSessionFactory() throws HibernateException {
        if (sessionFactory == null) {
            Configuration configuration = new Configuration();
            configuration.addAnnotatedClass(User.class);
            configuration.addAnnotatedClass(Question.class);
            configuration.addAnnotatedClass(Teacher.class);
            configuration.addAnnotatedClass(Course.class);
            configuration.addAnnotatedClass(Exam.class);
            configuration.addAnnotatedClass(ActiveExam.class);
            configuration.addAnnotatedClass(Principal.class);
            configuration.addAnnotatedClass(CourseHead.class);
            configuration.addAnnotatedClass(Student.class);
            configuration.addAnnotatedClass(Bot.class);
            configuration.addAnnotatedClass(SolvedExam.class);
            configuration.addAnnotatedClass(CheckedExam.class);

            ServiceRegistry serviceRegistry = new StandardServiceRegistryBuilder()
                    .applySettings(configuration.getProperties())
                    .build();

            sessionFactory = configuration.buildSessionFactory(serviceRegistry);
        }
        return sessionFactory;
    }

    public static User verifyLogin(String username, String password) {
        User foundUser = null;

        try (Session session = getSessionFactory().openSession()) {
            foundUser = session.createQuery(
                            "FROM User WHERE userName = :userName AND password = :password", User.class)
                    .setParameter("userName", username)
                    .setParameter("password", password)
                    .uniqueResult();

        } catch (Exception e) {
            System.err.println("Error verifying login: " + e.getMessage());
        }
        return foundUser;
    }

    public static boolean saveActiveExam(ActiveExam activeExam) {
        boolean isSaved = false;
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            session.save(activeExam);
            session.getTransaction().commit();
            isSaved = true;

        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
        } finally {
            if (session != null) session.close();
        }
        return isSaved;
    }

    public static boolean saveCheckedExam(CheckedExam checkedExam) {
        boolean isSaved = false;
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            session.merge(checkedExam);
            session.getTransaction().commit();
            isSaved = true;

        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
        } finally {
            if (session != null) session.close();
        }
        return isSaved;
    }

    public static boolean saveNewQuestion(Question question)
    {
        boolean isSaved = false;
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            String questionNumber=(String) session.createQuery("SELECT MAX(q.questionNumber) FROM Question q WHERE q.courseID=:courseID").setParameter("courseID", question.getCourseID()).uniqueResult();
            int num=questionNumber==null ? -1 : Integer.parseInt(questionNumber);
            num++;
            question.setQuestionNumber(String.format("%03d", num));
            question.setId(question.getCourseID()+question.getQuestionNumber());
            session.save(question);
            session.getTransaction().commit();
            isSaved = true;

        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
        } finally {
            if (session != null) session.close();
        }
        return isSaved;
    }

    public static boolean saveNewExam(Exam newExam) {
        boolean isSaved = false;
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            List<Question> attachedQuestions = new ArrayList<>();
            if (newExam.getQuestions() != null) {
                for (Question clientQuestion : newExam.getQuestions()) {
                    Question dbQuestion = session.get(Question.class, clientQuestion.getId());
                    if (dbQuestion != null) {
                        attachedQuestions.add(dbQuestion);
                    }
                }
            }
            newExam.setQuestions(attachedQuestions);
            String examID=(String) session.createQuery("SELECT MAX(ex.examID) FROM Exam ex WHERE ex.courseID=:courseID").setParameter("courseID", newExam.getCourseID()).uniqueResult();
            int num=examID==null ? -1 : Integer.parseInt(examID);
            num++;
            newExam.setExamID(String.format("%02d", num));
            newExam.setExamNum(newExam.getSubjectID()+newExam.getCourseID()+newExam.getExamID());
            session.save(newExam);
            session.getTransaction().commit();
            isSaved = true;

        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                e.printStackTrace();
            }
        } finally {
            if (session != null) session.close();
        }
        return isSaved;
    }
    public static boolean updateExam(Exam exam)
    {
        boolean isUpdated = false;
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            session.update(exam);
            session.getTransaction().commit();
            isUpdated = true;

        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
        } finally {
            if (session != null) session.close();
        }
        return isUpdated;

    }

    public static boolean botExistsForCourse(String courseID) {
        boolean exists = false;
        try (Session session = getSessionFactory().openSession()) {
            Long count = (Long) session.createQuery(
                            "SELECT COUNT(b) FROM Bot b WHERE b.botCourse = :courseID")
                    .setParameter("courseID", courseID)
                    .uniqueResult();
            exists = count != null && count > 0;
        } catch (Exception e) {
            System.err.println("Error checking bot existence: " + e.getMessage());
        }
        return exists;
    }

    public static Bot saveNewBot(Bot bot) {
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            session.save(bot);
            session.getTransaction().commit();
            return bot;
        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
            return null;
        } finally {
            if (session != null) session.close();
        }
    }

    public static List<Bot> getBots(List<Course> courseList) {
        List<Bot> data = null;
        try (Session session = getSessionFactory().openSession()) {
            List<String> courseIds = new ArrayList<>();
            for (Course c : courseList) {
                if (c != null && c.getId() != null)
                    courseIds.add(c.getId());
            }
            data = session.createQuery(
                            "FROM Bot b WHERE b.botCourse IN (:courses)", Bot.class)
                    .setParameter("courses", courseIds).getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching bots: " + e.getMessage());
        }
        return data;
    }

    public static boolean updateQuestion(Question question) {
        boolean isUpdated = false;
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            session.update(question);
            session.getTransaction().commit();
            isUpdated = true;

        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
        } finally {
            if (session != null) session.close();
        }
        return isUpdated;
    }

    public static List<String> getTopics(String courseID)
    {
        List<String> data=new ArrayList<>();
        try (Session session = getSessionFactory().openSession()) {
            data = session.createQuery(
                    "SELECT DISTINCT q.topic FROM Question q WHERE q.courseID= (:courses)", String.class).setParameter("courses", courseID).getResultList();

        } catch (Exception e)
        {
            System.err.println("Error fetching questions for auto exam: " + e.getMessage());
        }
        return data;
    }

    public static List<Question> getQuestionsForAutoExam(String courseID, List<String> topics, List<String> difficultyLevel) {
        List<Question> data = new ArrayList<>();
        try (Session session = getSessionFactory().openSession()) {
            data = session.createQuery(
                    "FROM Question q WHERE q.courseID= (:courses) AND q.topic IN (:topics) AND q.difficultyLevel IN (:levels) ", Question.class).setParameter("courses", courseID).setParameter("topics", topics).setParameter("levels", difficultyLevel).getResultList();

        } catch (Exception e) {
            System.err.println("Error fetching questions for auto exam: " + e.getMessage());
        }
        return data;
    }

    public static List<Question> getAllQuestions(List<Course> courseList) {
        List<Question> data = null;

        try (Session session = getSessionFactory().openSession())
        {List<String> courseIds = new java.util.ArrayList<>();
            for (Course c : courseList) {
                if(c!=null && c.getId()!=null)
                    courseIds.add(c.getId());
            }
            data = session.createQuery(
                    "FROM Question q WHERE q.courseID IN (:courses)", Question.class).setParameter("courses", courseIds).getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching all questions: " + e.getMessage());
        }
        return data;
    }
    // Fetch every question in the system (no course filter) - used by the Principal read-only view.
    public static List<Question> getAllQuestions() {
        List<Question> data = null;
        try (Session session = getSessionFactory().openSession()) {
            data = session.createQuery("FROM Question", Question.class).getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching all questions: " + e.getMessage());
        }
        return data;
    }

    // Fetch every exam in the system (no course/status filter) - used by the Principal read-only view.
    public static List<Exam> getAllExams() {
        List<Exam> data = null;
        try (Session session = getSessionFactory().openSession()) {
            data = session.createQuery("FROM Exam", Exam.class).getResultList();
            if (data != null) {
                for (Exam ex : data) {
                    if (ex.getQuestions() != null) ex.getQuestions().size();
                    if (ex.getPoints() != null) ex.getPoints().size();
                }
            }
        } catch (Exception e) {
            System.err.println("Error fetching all exams: " + e.getMessage());
        }
        return data;
    }

    // Fetch every course - used by the Principal read-only view to display course names.
    public static List<Course> getAllCourses() {
        List<Course> data = null;
        try (Session session = getSessionFactory().openSession()) {
            data = session.createQuery("FROM Course", Course.class).getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching all courses: " + e.getMessage());
        }
        return data;
    }

    public static List<Exam> getExams(List<Course> courseList, Exam.ExamStatus status) {
        List<Exam> data = null;

        try (Session session = getSessionFactory().openSession())
        {
            List<String> courseIds = new ArrayList<>();
            for (Course c : courseList) {
                if(c!=null && c.getId()!=null)
                    courseIds.add(c.getId());
            }

            LocalDateTime now = java.time.LocalDateTime.now();
            if(status != null)
            {
                data = session.createQuery(
                                "FROM Exam ex WHERE ex.courseID IN (:courses) AND ex.examStatus = :status AND NOT EXISTS (SELECT 1 FROM ActiveExam ae WHERE ae.exam = ex AND ae.startDateTime <= :now)", Exam.class)
                        .setParameter("courses", courseIds)
                        .setParameter("status", status)
                        .setParameter("now", now)
                        .getResultList();
            }

            else
            {
                data = session.createQuery(
                                "FROM Exam ex WHERE ex.courseID IN (:courses) AND NOT EXISTS (SELECT 1 FROM ActiveExam ae WHERE ae.exam = ex AND ae.startDateTime <= :now)", Exam.class)
                        .setParameter("courses", courseIds)
                        .setParameter("now", now)
                        .getResultList();
            }

            if (data != null) {
                for (Exam ex : data) {
                    if (ex.getQuestions() != null) ex.getQuestions().size();
                    if (ex.getPoints() != null) ex.getPoints().size();
                }
            }
        }
        catch (Exception e)
        {
            System.err.println("Error fetching exams: " + e.getMessage());
        }
        return data;
    }

    public static boolean approveExam(String examNum, String requesterSubject) {
        boolean isApproved = false;
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            Exam exam = session.get(Exam.class, examNum);
            if (exam != null && exam.getSubjectID() != null && exam.getSubjectID().equals(requesterSubject)) {
                exam.setExamStatus(Exam.ExamStatus.APPROVED);
                session.update(exam);
                session.getTransaction().commit();
                isApproved = true;
            }
        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
        } finally
        {
            if (session != null) session.close();
        }
        return isApproved;
    }

    public static boolean disapproveExam(String examNum, String reason, String requesterSubject) {
        boolean isDisapproved = false;
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            Exam exam = session.get(Exam.class, examNum);
            if (exam != null && exam.getSubjectID() != null && exam.getSubjectID().equals(requesterSubject)) {
                exam.setExamStatus(Exam.ExamStatus.REJECTED);
                exam.setRejectionReason(reason);
                session.update(exam);
                session.getTransaction().commit();
                isDisapproved = true;
            }
        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
        } finally
        {
            if (session != null) session.close();
        }
        return isDisapproved;
    }

    public static List<Exam> getExamsByStatus(String subject, Exam.ExamStatus status) {
        List<Exam> data = null;

        try (Session session = getSessionFactory().openSession())
        {
            data = session.createQuery(
                    "FROM Exam ex WHERE ex.subjectID = :subject AND ex.examStatus = :status", Exam.class)
                    .setParameter("subject", subject)
                    .setParameter("status", status)
                    .getResultList();

            if (data != null) {
                for (Exam ex : data) {
                    if (ex.getQuestions() != null) ex.getQuestions().size();
                    if (ex.getPoints() != null) ex.getPoints().size();
                }
            }
        }
        catch (Exception e)
        {
            System.err.println("Error fetching exams by status: " + e.getMessage());
        }
        return data;
    }

    public static List<ActiveExam> getActiveExams(List<Course> courseList)
    {
        List<ActiveExam> data = null;

        try (Session session = getSessionFactory().openSession())
        {
            List<String> courseIds = new ArrayList<>();
            for (Course c : courseList) {
                if(c!=null && c.getId()!=null)
                    courseIds.add(c.getId());
            }
            LocalDateTime now = LocalDateTime.now();
            data = session.createQuery(
                    "FROM ActiveExam ae WHERE ae.exam.courseID IN (:courses) AND ae.startDateTime<=:now", ActiveExam.class).setParameter("courses", courseIds).setParameter("now", now).getResultList();
            if (data != null)
            {
                for (ActiveExam activeExam : data)
                {
                    if (activeExam.getExam().getQuestions() != null) activeExam.getExam().getQuestions().size();
                    if (activeExam.getExam().getPoints() != null) activeExam.getExam().getPoints().size();
                }
            }
        }
        catch (Exception e)
        {
            System.err.println("Error fetching all questions: " + e.getMessage());
        }
        return data;

    }
    public static List<SolvedExam> getSolvedExams(List<Course> courseList)
    {
        List<SolvedExam> data = null;

        try (Session session = getSessionFactory().openSession())
        {
            List<String> courseIds = new ArrayList<>();

            for (Course c : courseList) {
                if(c != null && c.getId() != null) {
                    courseIds.add(c.getId());
                }
            }

            System.out.println("GET_SOLVED_EXAMS courseIds = " + courseIds);

            data = session.createQuery(
                    "FROM SolvedExam se " +
                            "WHERE se.examInstance.courseID IN (:courses) " +
                            "AND NOT EXISTS (" +
                            "SELECT 1 FROM CheckedExam ce " +
                            "WHERE ce.solvedExam = se AND ce.isPublished = true" +
                            ")",
                    SolvedExam.class)
                    .setParameter("courses", courseIds)
                    .getResultList();

            System.out.println("GET_SOLVED_EXAMS found = " + data.size());

            if (data != null)
            {
                for (SolvedExam solvedExam: data)
                {
                    if (solvedExam.getExamInstance().getQuestions() != null) {
                        solvedExam.getExamInstance().getQuestions().size();
                    }

                    if (solvedExam.getExamInstance().getPoints() != null) {
                        solvedExam.getExamInstance().getPoints().size();
                    }

                    if (solvedExam.getStudentAnswer() != null) {
                        solvedExam.getStudentAnswer().size();
                    }
                }
            }
        }
        catch (Exception e)
        {
            System.err.println("Error fetching solved exams: " + e.getMessage());
            e.printStackTrace();
        }

        return data;
    }

    public static CheckedExam findCheckedExamBySolvedExam(SolvedExam solvedExam) {
        CheckedExam found = null;
        Session session = null;

        try {
            session = getSessionFactory().openSession();

            found = session.createQuery(
                            "FROM CheckedExam c WHERE c.solvedExam.id = :solvedId", CheckedExam.class)
                    .setParameter("solvedId", solvedExam.getId())
                    .uniqueResult();

            if (found != null) {
                SolvedExam se = found.getSolvedExam();

                if (se != null) {
                    se.getId();
                    se.getStudentID();
                    se.getTime();

                    if (se.getStudentAnswer() != null) {
                        se.getStudentAnswer().size();
                    }

                    Exam exam = se.getExamInstance();

                    if (exam != null) {
                        exam.getExamNum();
                        exam.getCourseID();
                        exam.getSubjectID();

                        if (exam.getQuestions() != null) {
                            exam.getQuestions().size();

                            for (Question q : exam.getQuestions()) {
                                q.getQuestionText();

                                if (q.getOptions() != null) {
                                    q.getOptions().size();
                                }
                            }
                        }

                        if (exam.getPoints() != null) {
                            exam.getPoints().size();
                        }
                    }
                }
            }

        } catch (Exception e) {
            System.err.println("Error finding CheckedExam: " + e.getMessage());
            e.printStackTrace();

        } finally {
            if (session != null) {
                session.close();
            }
        }

        return found;
    }

    public static boolean saveOrUpdateCheckedExam(CheckedExam checkedExam, String cmd) {
        Session session = null;
        boolean success = false;
        CheckedExam found=null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            found = session.createQuery(
                            "FROM CheckedExam c WHERE c.solvedExam.id = :solvedId", CheckedExam.class)
                    .setParameter("solvedId", checkedExam.getSolvedExam().getId())
                    .uniqueResult();
            if(found==null)
            {
                SolvedExam managedSolved = session.get(SolvedExam.class, checkedExam.getSolvedExam().getId());
                checkedExam.setSolvedExam(managedSolved);
                session.save(checkedExam);
            }
            else {
                found.setGrade(checkedExam.getGrade());
                found.setExamComments(checkedExam.getExamComments());
                if(cmd.equals("PUBLISH"))
                {
                    found.setPublished(true);
                }
                session.update(found);
            }
            session.getTransaction().commit();
            success = true;
        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }

            System.err.println("Failed to save CheckedExam: " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (session != null) {
                session.close();
            }
        }
        return success;
    }

            public static ActiveExam getActiveExamByActivationCode(String activationCode) {
            ActiveExam activeExam = null;

            try (Session session = getSessionFactory().openSession()) {
                LocalDateTime now = LocalDateTime.now();

                activeExam = session.createQuery(
                                "FROM ActiveExam ae " +
                                        "WHERE ae.activationCode = :activationCode " +
                                        "AND ae.startDateTime <= :now " +
                                        "AND ae.endDateTime >= :now",
                                ActiveExam.class
                        )
                        .setParameter("activationCode", activationCode)
                        .setParameter("now", now)
                        .uniqueResult();

                if (activeExam != null && activeExam.getExam() != null) {
                    if (activeExam.getExam().getQuestions() != null) {
                        activeExam.getExam().getQuestions().size();
                    }

                    if (activeExam.getExam().getPoints() != null) {
                        activeExam.getExam().getPoints().size();
                    }
                }

            } catch (Exception e) {
                System.err.println("Error fetching active exam by activation code: " + e.getMessage());
                e.printStackTrace();
            }

            return activeExam;
        }

        public static boolean isStudentRegisteredToCourse(int studentId, String courseId) {
            try (Session session = getSessionFactory().openSession()) {
                Student student = session.get(Student.class, studentId);

                if (student == null || student.getCourseList() == null) {
                    return false;
                }

                for (Course course : student.getCourseList()) {
                    if (course != null && course.getId().equals(courseId)) {
                        return true;
                    }
                }

            } catch (Exception e) {
                System.err.println("Error checking student course registration: " + e.getMessage());
                e.printStackTrace();
            }

            return false;
        }

        public static boolean saveSolvedExam(SolvedExam solvedExam) {
            Session session = null;
            boolean success = false;

            try {
                session = getSessionFactory().openSession();
                session.beginTransaction();

                if (solvedExam == null || solvedExam.getExamInstance() == null) {
                    session.getTransaction().rollback();
                    return false;
                }

                Exam managedExam = session.get(
                        Exam.class,
                        solvedExam.getExamInstance().getExamNum()
                );

                if (managedExam == null) {
                    session.getTransaction().rollback();
                    return false;
                }

                SolvedExam managedSolvedExam = new SolvedExam(
                        managedExam,
                        solvedExam.getStudentID(),
                        new ArrayList<>(solvedExam.getStudentAnswer()),
                        solvedExam.getTime()
                );

                int grade = calculateAutoGrade(managedExam, managedSolvedExam.getStudentAnswer());

                managedSolvedExam.setChecked(true);

                session.save(managedSolvedExam);

                CheckedExam checkedExam = new CheckedExam(
                        managedSolvedExam,
                        "",
                        grade
                );

                checkedExam.setPublished(false);

                session.save(checkedExam);

                session.getTransaction().commit();

                success = true;

                System.out.println("SolvedExam saved and auto graded successfully. Grade: " + grade);

            } catch (Exception e) {
                if (session != null && session.getTransaction() != null) {
                    session.getTransaction().rollback();
                }

                System.err.println("Failed to save and auto grade SolvedExam: " + e.getMessage());
                e.printStackTrace();

            } finally {
                if (session != null) {
                    session.close();
                }
            }

            return success;
        }

        private static int calculateAutoGrade(Exam exam, List<Integer> studentAnswers) {
            int grade = 0;

            if (exam == null || exam.getQuestions() == null || exam.getPoints() == null || studentAnswers == null) {
                return 0;
            }

            List<Question> questions = exam.getQuestions();
            List<Integer> points = exam.getPoints();

            int numberOfAnswersToCheck = Math.min(
                    Math.min(questions.size(), points.size()),
                    studentAnswers.size()
            );

            for (int i = 0; i < numberOfAnswersToCheck; i++) {
                Question question = questions.get(i);
                Integer studentAnswer = studentAnswers.get(i);

                if (question == null || studentAnswer == null) {
                    continue;
                }

                if (studentAnswer == question.getCorrectAnswer()) {
                    grade += points.get(i);
                }
            }

            return grade;
        }

    // ---------------------------------------------------------------------------------------
    // Statistics / report queries (used by the Principal "Statistics Info" reports).
    // These return raw grade populations; the statistical math lives in StatisticsCalculator.
    // ---------------------------------------------------------------------------------------

    /**
     * "Grades by teacher" report - grades grouped by exam, for every exam a given teacher gave.
     * Each group covers all students' (published) grades on that exam. Ordered by examNum.
     */
    public static Map<String, List<Integer>> getExamGradesByTeacher(String teacherName)
    {
        Map<String, List<Integer>> gradesByExam = new LinkedHashMap<>();
        try (Session session = getSessionFactory().openSession())
        {
            List<Object[]> rows = session.createQuery(
                    "select ce.solvedExam.examInstance.examNum, ce.grade " +
                            "from CheckedExam ce " +
                            "where ce.solvedExam.examInstance.teacherName = :teacher " +
                            "and ce.isPublished = true " +
                            "order by ce.solvedExam.examInstance.examNum", Object[].class)
                    .setParameter("teacher", teacherName)
                    .getResultList();

            for (Object[] row : rows) {
                String examNum = (String) row[0];
                Integer grade = (Integer) row[1];
                gradesByExam.computeIfAbsent(examNum, k -> new ArrayList<>()).add(grade);
            }
        }
        catch (Exception e) {
            System.err.println("Error fetching exam grades by teacher: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
        return gradesByExam;
    }

    /**
     * "Grades by course" report - grades grouped by exam, for every exam in a given course
     * (across all teachers). Each group covers all students' (published) grades. Ordered by examNum.
     */
    public static Map<String, List<Integer>> getExamGradesByCourse(String courseID)
    {
        Map<String, List<Integer>> gradesByExam = new LinkedHashMap<>();
        try (Session session = getSessionFactory().openSession())
        {
            List<Object[]> rows = session.createQuery(
                    "select ce.solvedExam.examInstance.examNum, ce.grade " +
                            "from CheckedExam ce " +
                            "where ce.solvedExam.examInstance.courseID = :course " +
                            "and ce.isPublished = true " +
                            "order by ce.solvedExam.examInstance.examNum", Object[].class)
                    .setParameter("course", courseID)
                    .getResultList();

            for (Object[] row : rows) {
                String examNum = (String) row[0];
                Integer grade = (Integer) row[1];
                gradesByExam.computeIfAbsent(examNum, k -> new ArrayList<>()).add(grade);
            }
        }
        catch (Exception e) {
            System.err.println("Error fetching exam grades by course: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
        return gradesByExam;
    }

    /**
     * "Grades by student" report - a single student's grade on each exam they sat (across all
     * teachers/courses). Returns examNum -> list of (published) grades for that student, ordered by examNum.
     */
    public static Map<String, List<Integer>> getStudentGradesByExam(String studentID)
    {
        Map<String, List<Integer>> gradesByExam = new LinkedHashMap<>();
        try (Session session = getSessionFactory().openSession())
        {
            List<Object[]> rows = session.createQuery(
                    "select ce.solvedExam.examInstance.examNum, ce.grade " +
                            "from CheckedExam ce " +
                            "where ce.solvedExam.studentID = :student " +
                            "and ce.isPublished = true " +
                            "order by ce.solvedExam.examInstance.examNum", Object[].class)
                    .setParameter("student", studentID)
                    .getResultList();

            for (Object[] row : rows) {
                String examNum = (String) row[0];
                Integer grade = (Integer) row[1];
                gradesByExam.computeIfAbsent(examNum, k -> new ArrayList<>()).add(grade);
            }
        }
        catch (Exception e) {
            System.err.println("Error fetching student grades by exam: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
        return gradesByExam;
    }

    /**
     * Builds the choices for the report filter dropdowns from the exams/grades present in the DB.
     * Each report is driven by a single independent filter, so this returns flat lists: every
     * teacher with exams, every course with exams, and every student with a published grade.
     */
    public static ReportFilterOptions getReportFilterOptions()
    {
        ReportFilterOptions options = new ReportFilterOptions();
        try (Session session = getSessionFactory().openSession())
        {
            // Distinct teachers that have exams.
            List<String> teachers = session.createQuery(
                    "select distinct e.teacherName from Exam e " +
                            "where e.teacherName is not null order by e.teacherName", String.class)
                    .getResultList();
            options.setTeachers(new ArrayList<>(teachers));

            // courseID -> display name, so we can attach readable course names.
            Map<String, String> courseNames = new LinkedHashMap<>();
            for (Course c : session.createQuery("FROM Course", Course.class).getResultList()) {
                courseNames.put(c.getId(), c.getCourseName());
            }

            // Distinct courses that have exams (id + readable display name).
            List<String> courseIds = session.createQuery(
                    "select distinct e.courseID from Exam e " +
                            "where e.courseID is not null order by e.courseID", String.class)
                    .getResultList();
            List<Course> courses = new ArrayList<>();
            for (String courseId : courseIds) {
                courses.add(new Course(courseId, courseNames.getOrDefault(courseId, courseId), null));
            }
            options.setCourses(courses);

            // Distinct students that have a published grade on some exam.
            List<String> students = session.createQuery(
                    "select distinct ce.solvedExam.studentID from CheckedExam ce " +
                            "where ce.isPublished = true and ce.solvedExam.studentID is not null " +
                            "order by ce.solvedExam.studentID", String.class)
                    .getResultList();
            options.setStudents(new ArrayList<>(students));
        }
        catch (Exception e) {
            System.err.println("Error fetching report filter options: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
        return options;
    }
}
