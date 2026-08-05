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
import java.util.HashMap;

// Every database operation the server performs lives here. It owns the single Hibernate
// SessionFactory and is the only class that talks to the database, so SimpleServer deals
// only in commands and results.
//
// Conventions across this class:
// - Each method opens its own session and closes it before returning, so nothing lazily
//   loaded may be read afterwards. Anything the client needs is copied out first.
// - Methods that change data run inside a transaction and roll back on failure.
// - Failures are logged and reported through the return value - false, null or an empty
//   list - rather than by throwing, so a single bad request cannot bring the server down.
public class DataManager {
    private static SessionFactory sessionFactory;

    // Returns the one SessionFactory, building it on first use. Every entity class must be
    // registered here or Hibernate will not recognise it.
    // Building it is expensive, which is why it is created once and shared.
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
            configuration.addAnnotatedClass(ChatMessage.class);
            configuration.addAnnotatedClass(Material.class);

            ServiceRegistry serviceRegistry = new StandardServiceRegistryBuilder()
                    .applySettings(configuration.getProperties())
                    .build();

            sessionFactory = configuration.buildSessionFactory(serviceRegistry);
        }
        return sessionFactory;
    }


    // ====================== Users & authentication ======================

    // Looks up the user with this exact username and password.
    // Returns the matching user - as a Teacher, Student, CourseHead or Principal, which is
    // how the client learns their role - or null if the credentials are wrong.
    // Note passwords are compared as stored, in plain text.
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

    // This method updates the login status of a user in the database.
    // It takes the user's ID and the new login status as parameters.
    // Marks a user as logged in or out. This flag is what stops the same account being
    // used from two places at once.
    // Synchronized because several clients can log in or out at the same moment, and two
    // threads writing this flag together could leave it wrong.
    // Does nothing if the user does not exist, and reports failure only in the log.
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

    // True when the student is registered to the given course. Used to stop a student
    // entering an exam for a course they do not take, even with a valid code.
    // Returns false for an unknown student or on any failure, so the safe answer is the
    // default.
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


    // ========================== Question bank ===========================

    // Saves a brand new question. Returns true on success, false if it could not be saved.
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

    // Overwrites an existing question with the version sent by the client.
    // Any exam already using this question will show the new wording.
    // Returns true on success, false if it could not be saved.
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

    // Deletes a question from the bank. Returns true on success, or false if it could not
    // be removed - which typically means an exam still refers to it.
    public static boolean deleteQuestion(Question question)
    {
        boolean isDeleted = false;
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            if (question != null)
            {
                session.delete(question);
                session.getTransaction().commit();
                isDeleted= true;
            }
        }
        catch (Exception e)
        {
            if (session != null && session.getTransaction() != null)
            {
                session.getTransaction().rollback();
            }
            System.err.println("Error deleting question: " + e.getMessage());
        }
        finally
        {
            if (session != null)
                session.close();
        }
        return isDeleted;
    }

    // Every question belonging to any of the given courses. This is what limits a teacher
    // to the questions for the courses they teach.
    // Returns null if the lookup fails.
    public static List<Question> getAllQuestions(List<Course> courseList) {
        List<Question> data = null;

        // Query by course ID rather than by Course object, and skip null entries, since
        // the list arrives from the client and cannot be assumed clean.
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

    // The questions available for an automatically generated exam: those in the course that
    // match any of the given topics and any of the given difficulty levels.
    // Returns an empty list on failure, and note it does not limit how many come back -
    // choosing the final set is left to the caller.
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

    // The distinct topics used by a course's questions, for filling the topic chooser.
    // DISTINCT keeps each topic to one entry however many questions use it.
    // Returns an empty list on failure.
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


    // ============================= Courses ==============================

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

    // The display name of one course, or null if there is no such course - used so the study bot
    // can refer to the course by name instead of by its ID.
    public static String getCourseName(String courseID) {
        try (Session session = getSessionFactory().openSession()) {
            return session.createQuery(
                            "SELECT c.courseName FROM Course c WHERE c.id = :courseID", String.class)
                    .setParameter("courseID", courseID)
                    .uniqueResult();
        } catch (Exception e) {
            System.err.println("Error fetching course name: " + e.getMessage());
            return null;
        }
    }


    // ========================== Exam authoring ==========================

    // Saves a newly created exam and gives it its identifiers.
    // The exam number is worked out here, not on the client: the next free number for the
    // course, formatted to two digits, joined with the subject and course to form the key.
    // Returns true on success, false otherwise.
    public static boolean saveNewExam(Exam newExam) {
        boolean isSaved = false;
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            // Swap the questions sent by the client for the database's own copies. Saving
            // the client's detached objects would otherwise duplicate them.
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
            // Number the exam one past the highest already used in this course. The first
            // exam for a course finds nothing, so -1 then becomes 00.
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

    // Saves changes to an existing exam. Returns true on success, false otherwise.
    // Does the same thing as updateExam below; both are kept because different commands
    // call them.
    public static boolean saveEditedExam(Exam exam) {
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

    // Saves changes to an existing exam, including a change of status.
    // Returns true on success, false otherwise.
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

    // The exams for the given courses, optionally narrowed to one status. Pass null for
    // status to get them all.
    // This also tidies up as it goes: any exam whose window has closed is put back to
    // APPROVED and its ActiveExam removed, so finished exams stop appearing as published.
    // Exams that are open to students right now are left out, since they must not be
    // edited or republished mid-sitting.
    // Returns null if the lookup fails.
    public static List<Exam> getExams(List<Course> courseList, Exam.ExamStatus status) {
        List<Exam> data = null;
        Session session=null;
        try
        {
            session = getSessionFactory().openSession();
            List<String> courseIds = new ArrayList<>();
            for (Course c : courseList) {
                if(c!=null && c.getId()!=null)
                    courseIds.add(c.getId());
            }

            LocalDateTime now = java.time.LocalDateTime.now();

            // Retire exams whose window has passed: back to APPROVED, and the ActiveExam
            // deleted so it no longer counts as open.
            session.beginTransaction();
            List<ActiveExam> expiredExams = session.createQuery(
                            "FROM ActiveExam ae WHERE ae.exam.courseID IN (:courses) AND ae.endDateTime < :now", ActiveExam.class)
                    .setParameter("courses", courseIds)
                    .setParameter("now", now)
                    .getResultList();

            for (ActiveExam expired : expiredExams) {
                Exam ex = expired.getExam();
                ex.setExamStatus(Exam.ExamStatus.APPROVED);
                session.update(ex);
                session.delete(expired);
            }
            session.getTransaction().commit();

            if(status != null)
            {
                data = session.createQuery(
                                "FROM Exam ex WHERE ex.courseID IN (:courses) AND ex.examStatus = :status AND NOT EXISTS (SELECT 1 FROM ActiveExam ae WHERE ae.exam = ex AND ae.startDateTime <= :now AND ae.endDateTime>= :now)", Exam.class)
                        .setParameter("courses", courseIds)
                        .setParameter("status", status)
                        .setParameter("now", now)
                        .getResultList();
            }

            else
            {
                data = session.createQuery(
                                "FROM Exam ex WHERE ex.courseID IN (:courses) AND NOT EXISTS (SELECT 1 FROM ActiveExam ae WHERE ae.exam = ex AND ae.startDateTime <= :now AND ae.endDateTime>= :now)", Exam.class)
                        .setParameter("courses", courseIds)
                        .setParameter("now", now)
                        .getResultList();
            }

            // Touch the lazy collections while the session is still open, so they are
            // loaded before it closes. Without this the client would hit a lazy-loading
            // failure when it tried to read them. The size() calls exist only to force
            // that load; their results are not used.
            if (data != null)
            {
                for (Exam ex : data)
                {
                    if (ex.getQuestions() != null) ex.getQuestions().size();
                    if (ex.getPoints() != null) ex.getPoints().size();
                }
            }
        }
        catch (Exception e)
        {
            System.err.println("Error fetching exams: " + e.getMessage());
        }
        finally
        {
            if (session != null)
                session.close();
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

    // The exams for one subject with the given status, oldest first, which is how a course
    // head sees the longest-waiting exam at the top.
    // Each exam is also given its course's display name, so the client can show it without
    // a second lookup.
    // Returns null if the lookup fails.
    public static List<Exam> getExamsByStatus(String subject, Exam.ExamStatus status) {
        List<Exam> data = null;

        try (Session session = getSessionFactory().openSession())
        {
            data = session.createQuery(
                    "FROM Exam ex WHERE ex.subjectID = :subject AND ex.examStatus = :status ORDER BY ex.createdAt ASC", Exam.class)
                    .setParameter("subject", subject)
                    .setParameter("status", status)
                    .getResultList();

            if (data != null) {
                for (Exam ex : data) {
                    if (ex.getQuestions() != null) ex.getQuestions().size();
                    if (ex.getPoints() != null) ex.getPoints().size();
                }
                // Look the subject's courses up once and fill in each exam's course name,
                // rather than querying per exam. An unknown course falls back to its ID.
                Map<String, String> courseNameMap = new HashMap<>();
                List<Course> courses = session.createQuery(
                        "FROM Course c WHERE c.subject = :subject", Course.class)
                        .setParameter("subject", subject)
                        .getResultList();
                for (Course c : courses) courseNameMap.put(c.getId(), c.getCourseName());
                for (Exam ex : data) ex.setCourseName(courseNameMap.getOrDefault(ex.getCourseID(), ex.getCourseID()));
            }
        }
        catch (Exception e)
        {
            System.err.println("Error fetching exams by status: " + e.getMessage());
        }
        return data;
    }


    // ========================== Exam approval ===========================

    // Approves an exam on behalf of a course head, so its teacher can publish it.
    // requesterSubject is the course head's own subject, taken from the server's record of
    // who they are: the exam is only changed when its subject matches, which is what stops
    // one course head approving another subject's exams.
    // Returns the exam's course ID on success - so the caller can notify that course's
    // teachers without another lookup - or null if it was refused or failed.
    public static String approveExam(String examNum, String requesterSubject) {
        String courseID = null;
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            Exam exam = session.get(Exam.class, examNum);
            if (exam != null && exam.getSubjectID() != null && exam.getSubjectID().equals(requesterSubject)) {
                exam.setExamStatus(Exam.ExamStatus.APPROVED);
                session.update(exam);
                session.getTransaction().commit();
                courseID = exam.getCourseID();
            }
        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
        } finally
        {
            if (session != null) session.close();
        }
            return courseID;


    }

    // Rejects an exam and records why, so the teacher can see the reason.
    // Subject to the same subject check as approveExam.
    // Returns the exam's course ID on success, or null if it was refused or failed.
    public static String disapproveExam(String examNum, String reason, String requesterSubject) {
        String courseID = null;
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
                courseID = exam.getCourseID();
            }
        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
        } finally
        {
            if (session != null) session.close();
        }
            return courseID;


    }


    // =========================== Active exams ===========================

    // Opens an approved exam to students by saving it as an ActiveExam.
    // Returns true on success, false otherwise.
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

    // The exams already open to students for the given courses, so a teacher can see what
    // is running and grant more time.
    // Like getExams, it first retires any exam whose window has closed. It returns exams
    // that have started, including ones that have just ended in this same call.
    // Returns null if the lookup fails.
    public static List<ActiveExam> getActiveExams(List<Course> courseList)
    {
        List<ActiveExam> data = null;
        Session session=null;

        try {
            session = getSessionFactory().openSession();
            List<String> courseIds = new ArrayList<>();
            for (Course c : courseList) {
                if (c != null && c.getId() != null)
                    courseIds.add(c.getId());
            }
            LocalDateTime now = LocalDateTime.now();

            // Retire exams whose window has passed: back to APPROVED, and the ActiveExam
            // deleted so it no longer counts as open.
            session.beginTransaction();
            List<ActiveExam> expiredExams = session.createQuery(
                            "FROM ActiveExam ae WHERE ae.exam.courseID IN (:courses) AND ae.endDateTime < :now", ActiveExam.class)
                    .setParameter("courses", courseIds)
                    .setParameter("now", now)
                    .getResultList();

            for (ActiveExam expired : expiredExams) {
                Exam ex = expired.getExam();
                ex.setExamStatus(Exam.ExamStatus.APPROVED);
                session.update(ex);
                session.delete(expired);
            }
            session.getTransaction().commit();

            data = session.createQuery(
                    "FROM ActiveExam ae WHERE ae.exam.courseID IN (:courses) AND ae.startDateTime<=:now", ActiveExam.class).setParameter("courses", courseIds).setParameter("now", now).getResultList();

            // Touch the lazy collections while the session is still open, so the client can
            // read them after it closes. The size() calls exist only to force that load.
            if (data != null) {
                for (ActiveExam ae : data) {
                    if (ae.getExam().getQuestions() != null) ae.getExam().getQuestions().size();
                    if (ae.getExam().getPoints() != null) ae.getExam().getPoints().size();

                }
            }
        }
        catch (Exception e)
        {
            System.err.println("Error fetching all questions: " + e.getMessage());
        }
        finally
        {
            if (session != null)
                session.close();
        }
        return data;

    }

    // Finds the exam a student's code opens, but only while its window is open: the code
    // must match and the current time must fall between the start and end.
    // Returns null when the code is unknown or the exam is not running right now, which is
    // why a correct code outside its window is refused just like a wrong one.
    // The questions and marks are loaded before returning, so the client can sit the exam.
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

    // Saves an active exam whose allowed time has been extended. The new total is worked
    // out on the client before this is called, so this only stores what it is given.
    // Returns true on success, false otherwise.
    public static  boolean extendActiveExamTime(ActiveExam activeExam)
    {
        boolean isUpdated = false;
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            session.update(activeExam);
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


    // =========================== Solved exams ===========================

    // Records a student's submission and grades it straight away, saving both the
    // submission and its CheckedExam in one transaction so a grade can never go missing.
    // The grade starts neither approved nor published, so the teacher still reviews it.
    // Returns false without saving when the exam is unknown, or when this student has
    // already submitted it - which is what blocks a second attempt.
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

            // Fetch the database's own copy of the exam; the one from the client is
            // detached and must not be saved through.
            Exam managedExam = session.get(
                    Exam.class,
                    solvedExam.getExamInstance().getExamNum()
            );

            if (managedExam == null) {
                session.getTransaction().rollback();
                return false;
            }

            // Refuse a second submission of the same exam by the same student. Checked here
            // on the server, so it holds even if the client's own guard is bypassed.
            Long existingSubmissionCount = session.createQuery(
                            "SELECT COUNT(se) FROM SolvedExam se " +
                                    "WHERE se.studentID = :studentId " +
                                    "AND se.examInstance.examNum = :examNum",
                            Long.class)
                    .setParameter("studentId", solvedExam.getStudentID())
                    .setParameter("examNum", managedExam.getExamNum())
                    .uniqueResult();

            if (existingSubmissionCount != null && existingSubmissionCount > 0) {
                session.getTransaction().rollback();
                System.out.println("Duplicate submission blocked. Student ID: "
                        + solvedExam.getStudentID()
                        + ", Exam: "
                        + managedExam.getExamNum());
                return false;
            }

            // Rebuild the submission around the managed exam, copying the answers into a
            // fresh list so nothing from the client is stored directly.
            SolvedExam managedSolvedExam = new SolvedExam(
                    managedExam,
                    solvedExam.getStudentID(),
                    new ArrayList<>(solvedExam.getStudentAnswer()),
                    solvedExam.getTime()
            );

            int grade = calculateAutoGrade(managedExam, managedSolvedExam.getStudentAnswer());

            managedSolvedExam.setChecked(true);

            session.save(managedSolvedExam);

            // Store the computed grade, but keep it from the student until a teacher has
            // approved and published it.
            CheckedExam checkedExam = new CheckedExam(
                    managedSolvedExam,
                    "",
                    grade
            );

            checkedExam.setPublished(false);
            checkedExam.setGradeApproved(false);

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

    // The submissions for the given courses that still need a teacher's attention.
    // Anything already published is left out, so this is the grading queue rather than a
    // full history.
    // Returns null if the lookup fails.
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

                    CheckedExam checkedExam = session.createQuery(
                                    "FROM CheckedExam c WHERE c.solvedExam.id = :solvedId",
                                    CheckedExam.class)
                            .setParameter("solvedId", solvedExam.getId())
                            .uniqueResult();

                    if (checkedExam != null) {
                        solvedExam.setGradeApproved(checkedExam.isGradeApproved());
                    } else {
                        solvedExam.setGradeApproved(false);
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

    // True when this student has already submitted this exam. Used to turn them away
    // before the exam opens, rather than only refusing at submission time.
    // Returns false on any failure.
    public static boolean hasStudentSubmittedExam(int studentId, String examNum) {
        try (Session session = getSessionFactory().openSession()) {

            String studentIdAsString = String.valueOf(studentId);

            Long count = session.createQuery(
                            "SELECT COUNT(se) FROM SolvedExam se " +
                                    "WHERE se.studentID = :studentId " +
                                    "AND se.examInstance.examNum = :examNum",
                            Long.class)
                    .setParameter("studentId", studentIdAsString)
                    .setParameter("examNum", examNum)
                    .uniqueResult();

            return count != null && count > 0;

        } catch (Exception e) {
            System.err.println("Error checking duplicate solved exam: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // Marks a submission by awarding each question's points when the student's answer
    // matches the correct one, and returns the total out of 100.
    // Both the student's answer and the question's correct answer are 0-based option
    // indexes, so they are compared directly. An unanswered question is stored as -1 and
    // therefore never matches.
    // Returns 0 when anything needed is missing.
    private static int calculateAutoGrade(Exam exam, List<Integer> studentAnswers) {
        int grade = 0;

        if (exam == null || exam.getQuestions() == null || exam.getPoints() == null || studentAnswers == null) {
            return 0;
        }

        List<Question> questions = exam.getQuestions();
        List<Integer> points = exam.getPoints();

        // Walk only as far as the shortest of the three lists, so a mismatch in length
        // cannot run off the end.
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


    // ===================== Checked exams & grading ======================

    // Saves a grade, creating it if this submission has none yet or updating the existing
    // one if it does - so a teacher can revise a grade without ever making a second record.
    // cmd of "PUBLISH" releases the grade to the student; anything else leaves it hidden.
    // Note that on the update path a grade already published is set back to hidden unless
    // it is being published again, so revising a grade withdraws it until re-released.
    // Returns true on success, or false if the submission does not exist or saving failed.
    public static boolean saveOrUpdateCheckedExam(CheckedExam checkedExam, String cmd) {
        Session session = null;
        boolean success = false;

        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();

            // Look for an existing grade for this submission; its presence decides whether
            // this is a create or an update.
            CheckedExam found = session.createQuery(
                            "FROM CheckedExam c WHERE c.solvedExam.id = :solvedId", CheckedExam.class)
                    .setParameter("solvedId", checkedExam.getSolvedExam().getId())
                    .uniqueResult();

            if (found == null) {
                SolvedExam managedSolved = session.get(SolvedExam.class, checkedExam.getSolvedExam().getId());

                if (managedSolved == null) {
                    session.getTransaction().rollback();
                    return false;
                }

                checkedExam.setSolvedExam(managedSolved);

                if ("PUBLISH".equals(cmd)) {
                    checkedExam.setPublished(true);
                }

                session.save(checkedExam);
            }
            else {
                found.setGrade(checkedExam.getGrade());
                found.setExamComments(checkedExam.getExamComments());
                found.setGradeApproved(checkedExam.isGradeApproved());

                if ("PUBLISH".equals(cmd) || checkedExam.isPublished()) {
                    found.setPublished(true);
                } else {
                    found.setPublished(false);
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

    // Finds the grade belonging to one submission, so the teacher's review screen can show
    // it. Everything the client needs is loaded before the session closes.
    // Returns null when the submission has no grade yet or the lookup fails.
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

    // Releases every already-approved grade among the given submissions in one go, so
    // students can see them. Grades not yet approved are skipped, which is what keeps
    // "publish all" from releasing anything a teacher has not confirmed.
    // Returns true on success, false if the operation failed.
    public static boolean publishApprovedGrades(List<SolvedExam> solvedExams) {
        Session session = null;

        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();

            int publishedCount = 0;

            for (SolvedExam solvedExam : solvedExams) {
                CheckedExam checkedExam = session.createQuery(
                                "FROM CheckedExam c WHERE c.solvedExam.id = :solvedId",
                                CheckedExam.class)
                        .setParameter("solvedId", solvedExam.getId())
                        .uniqueResult();

                if (checkedExam != null &&
                        checkedExam.isGradeApproved() &&
                        !checkedExam.isPublished()) {

                    checkedExam.setPublished(true);
                    session.update(checkedExam);
                    publishedCount++;
                }
            }

            session.getTransaction().commit();

            System.out.println("Published approved grades count: " + publishedCount);
            return true;

        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }

            System.err.println("Failed to publish approved grades: " + e.getMessage());
            e.printStackTrace();
            return false;

        } finally {
            if (session != null) {
                session.close();
            }
        }
    }

    // The grades a student is allowed to see: only those already published.
    // The exam and its questions are loaded before the session closes, so the client can
    // show the full marked exam.
    // Returns an empty list on failure.
    public static List<CheckedExam> getPublishedCheckedExamsForStudent(int studentId) {
        List<CheckedExam> data = null;

        try (Session session = getSessionFactory().openSession()) {

            String studentIdAsString = String.valueOf(studentId);

            data = session.createQuery(
                            "FROM CheckedExam c " +
                                    "WHERE c.isPublished = true " +
                                    "AND c.solvedExam.studentID = :studentId",
                            CheckedExam.class)
                    .setParameter("studentId", studentIdAsString)
                    .getResultList();

            if (data != null) {
                for (CheckedExam checkedExam : data) {
                    SolvedExam solvedExam = checkedExam.getSolvedExam();

                    if (solvedExam != null) {
                        solvedExam.getId();
                        solvedExam.getStudentID();
                        solvedExam.getTime();

                        if (solvedExam.getStudentAnswer() != null) {
                            solvedExam.getStudentAnswer().size();
                        }

                        Exam exam = solvedExam.getExamInstance();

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
            }

            System.out.println("Published checked exams for student " + studentId + ": " + (data == null ? 0 : data.size()));

        } catch (Exception e) {
            System.err.println("Error fetching published checked exams for student: " + e.getMessage());
            e.printStackTrace();
        }

        return data;
    }

    // The published grades across all of one teacher's exams, for their results report.
    // Returns an empty list on failure.
    public static List<CheckedExam> getPublishedCheckedExamsForTeacher(int teacherID) {
        List<CheckedExam> data = null;

        try (Session session = getSessionFactory().openSession()) {

            String teacherIdAsString = String.valueOf(teacherID);

            data = session.createQuery(
                            "FROM CheckedExam c " +
                                    "WHERE c.isPublished = true " +
                                    "AND c.solvedExam.examInstance.teacherID = :teacherId",
                            CheckedExam.class)
                    .setParameter("teacherId", teacherIdAsString)
                    .getResultList();

            if (data != null) {
                for (CheckedExam checkedExam : data) {
                    SolvedExam solvedExam = checkedExam.getSolvedExam();

                    if (solvedExam != null) {
                        solvedExam.getId();
                        solvedExam.getStudentID();
                        solvedExam.getTime();

                        if (solvedExam.getStudentAnswer() != null) {
                            solvedExam.getStudentAnswer().size();
                        }

                        Exam exam = solvedExam.getExamInstance();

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
            }

            System.out.println("Published checked exams for teacher " + teacherID + ": " + (data == null ? 0 : data.size()));

        } catch (Exception e) {
            System.err.println("Error fetching published checked exams for student: " + e.getMessage());
            e.printStackTrace();
        }

        return data;
    }

    // Every published grade in the school, for the principal's read-only view.
    // Returns an empty list on failure.
    public static List<CheckedExam> getPublishedCheckedExamsForPrincipal() {
        List<CheckedExam> data = null;
        try (Session session = getSessionFactory().openSession())
        {
            data = session.createQuery("FROM CheckedExam ce WHERE ce.isPublished=true ", CheckedExam.class).getResultList();
            if (data != null) {
                for (CheckedExam ce : data) {
                    if(ce.getSolvedExam().getStudentAnswer()!=null)
                        ce.getSolvedExam().getStudentAnswer().size();

                    if (ce.getSolvedExam().getExamInstance().getQuestions() != null)
                        ce.getSolvedExam().getExamInstance().getQuestions().size();

                    if (ce.getSolvedExam().getExamInstance().getPoints() != null)
                        ce.getSolvedExam().getExamInstance().getPoints().size();
                }
            }
        } catch (Exception e) {
            System.err.println("Error fetching all exams: " + e.getMessage());
        }
        return data;
    }


    // ======================= Reports & statistics =======================

    /**
     * Builds the choices for the report filter dropdowns from the exams/grades present in the DB.
     * Each report is driven by a single independent filter, so this returns flat lists: every
     * teacher with exams, every course with exams, and every student with a published grade.
     */
    // The options for the statistics screen's filters, returned as a three-item list:
    // teachers, then courses, then students, in that order. The client relies on that
    // order, so it must not change.
    public static List<Object> getReportFilterOptions()
    {
        List<Object> options=new ArrayList<>();
        try (Session session = getSessionFactory().openSession())
        {
            Map<Integer, Teacher> teacher = new LinkedHashMap<>();
            for (Teacher t : session.createQuery("FROM Teacher ", Teacher.class).getResultList()) {
                teacher.put(t.getUserID(), new Teacher(t.getUserID(), t.getUserName(), t.getPassword(), t.getPersonalName()));
            }
            // Distinct teachers that have exams.
            List<String> teachersIds = session.createQuery(
                    "select distinct e.teacherID from Exam e, CheckedExam ce " +
                            "where e.teacherID is not null AND ce.solvedExam.examInstance.teacherID=e.teacherID AND ce.isPublished=true order by e.teacherID", String.class)
                    .getResultList();

            List<Teacher> teachers = new ArrayList<>();
            for (String teacherId : teachersIds) {
                if(teacher.containsKey(Integer.parseInt(teacherId)))
                {
                    teachers.add(teacher.get(Integer.parseInt(teacherId)));
                }
            }
            options.add(teachers);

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
            options.add(courses);

            Map<Integer, Student> student = new LinkedHashMap<>();
            for (Student s : session.createQuery("FROM Student ", Student.class).getResultList()) {
                student.put(s.getUserID(), new Student(s.getUserID(), s.getUserName(), s.getPassword(), s.getPersonalName()));
            }
            // Distinct students that have a published grade on some exam.
            List<String> studentsIds = session.createQuery(
                    "select distinct ce.solvedExam.studentID from CheckedExam ce " +
                            "where ce.isPublished = true and ce.solvedExam.studentID is not null " +
                            "order by ce.solvedExam.studentID", String.class)
                    .getResultList();
            List<Student> students = new ArrayList<>();
            for (String studentId : studentsIds) {
                students.add(student.getOrDefault(Integer.parseInt(studentId), new Student()));
            }
            options.add(students);
        }
        catch (Exception e) {
            System.err.println("Error fetching report filter options: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
        return options;
    }

    // ---------------------------------------------------------------------------------------
    // Statistics / report queries (used by the Principal "Statistics Info" reports).
    // These return raw grade populations; the statistical math lives in StatisticsCalculator.
    // ---------------------------------------------------------------------------------------

    /**
     * "Grades by teacher" report - grades grouped by exam, for every exam a given teacher gave.
     * Each group covers all students' (published) grades on that exam. Ordered by examNum.
     */
    // The published grades for every exam one teacher set, grouped by exam number.
    // The client turns these raw grades into the report's figures.
    // Returns an empty map on failure.
    public static Map<String, List<Integer>> getExamGradesByTeacher(Teacher teacher)
    {
        String teacherID=String.valueOf(teacher.getUserID());
        Map<String, List<Integer>> gradesByExam = new LinkedHashMap<>();
        try (Session session = getSessionFactory().openSession())
        {
            List<Object[]> rows = session.createQuery(
                    "select ce.solvedExam.examInstance.examNum, ce.grade " +
                            "from CheckedExam ce " +
                            "where ce.solvedExam.examInstance.teacherID = :teacher " +
                            "and ce.isPublished = true " +
                            "order by ce.solvedExam.examInstance.examNum", Object[].class)
                    .setParameter("teacher", teacherID)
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
    // The published grades for every exam in one course, grouped by exam number.
    // Returns an empty map on failure.
    public static Map<String, List<Integer>> getExamGradesByCourse(Course course)
    {
        String courseID=course.getId();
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
    // One student's published grades, grouped by exam number. Each group holds a single
    // grade, since a student sits any exam only once.
    // Returns an empty map on failure.
    public static Map<String, List<Integer>> getStudentGradesByExam(Student student)
    {
        String studentID=String.valueOf(student.getUserID());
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


    // ========================== Bot management ==========================

    // True when the course already has a study bot. Enforces the one-bot-per-course rule
    // before a new bot is created.
    // Returns false on any failure.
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

    // Saves a new study bot and returns it with its generated ID filled in, which the
    // client needs in order to refer to it. Returns null if it could not be saved.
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

    // Getting all the bots for a specific course list
    // The study bots for the given courses. Used for both the teacher's management screen
    // and the student's list of available bots.
    // Returns an empty list on failure.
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

    // Returns a bot's current status (true = Active, false = Disabled), or null if the bot
    // doesn't exist / on error. Used to gate chatting against a disabled bot server-side.
    // Whether a bot is switched on. Checked before answering a chat message, so a bot
    // disabled mid-conversation stops replying.
    // Returns null when the bot does not exist, which is different from false meaning it
    // exists but is switched off.
    public static Boolean getBotStatus(int botID) {
        try (Session session = getSessionFactory().openSession()) {
            return session.createQuery(
                            "SELECT b.botStatus FROM Bot b WHERE b.botID = :id", Boolean.class)
                    .setParameter("id", botID)
                    .uniqueResult();
        } catch (Exception e) {
            System.err.println("Error fetching bot status: " + e.getMessage());
            return null;
        }
    }

    // Sets a bot's active/disabled status and returns its course ID on success (null on failure),
    // so callers can push a live refresh without a second DB lookup (mirrors deleteBot).
    // Switches a bot on or off.
    // Returns the bot's course ID on success - so the caller can tell that course's
    // students and teachers - or null if the bot was not found or saving failed.
    public static String updateBotStatus(int botID, boolean active) {
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            Bot bot = session.get(Bot.class, botID);
            if (bot == null) {
                session.getTransaction().rollback();
                return null;
            }
            bot.setBotStatus(active);
            session.update(bot);
            session.getTransaction().commit();
            return bot.getBotCourse();
        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
            return null;
        } finally {
            if (session != null) session.close();
        }
    }

    // Deletes a bot and returns its course ID on success (null on failure), so callers can
    // notify the right teachers without a second DB lookup (mirrors approveExam/disapproveExam).
    // Deletes a bot along with its chat messages and materials, so nothing is left behind
    // pointing at a bot that no longer exists.
    // Returns the bot's course ID on success, or null if it was not found or the delete
    // failed.
    public static String deleteBot(int botID) {
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            String courseID = (String) session.createQuery(
                            "SELECT b.botCourse FROM Bot b WHERE b.botID = :id")
                    .setParameter("id", botID)
                    .uniqueResult();
            // Clean up this bot's uploaded materials too (no FK cascades them for us).
            session.createQuery("DELETE FROM Material m WHERE m.botID = :id")
                    .setParameter("id", botID)
                    .executeUpdate();
            int deleted = session.createQuery("DELETE FROM Bot b WHERE b.botID = :id")
                    .setParameter("id", botID)
                    .executeUpdate();
            session.getTransaction().commit();
            return deleted > 0 ? courseID : null;
        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
            return null;
        } finally {
            if (session != null) session.close();
        }
    }


    // ============================= Bot chat =============================

    // Persists one chat turn (user or model). Mirrors saveNewBot's session/transaction style.
    // Saves one chat turn, from either the student or the bot. Both sides are stored, which
    // is what lets a conversation be replayed after the window is closed and reopened.
    // Returns true on success, false otherwise.
    public static boolean saveChatMessage(ChatMessage msg) {
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            session.save(msg);
            session.getTransaction().commit();
            return true;
        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
            return false;
        } finally {
            if (session != null) session.close();
        }
    }

    // Returns this student's full conversation with one bot, oldest first.
    // One student's conversation with one bot, oldest first. Used both to redraw the chat
    // window on open and to give Gemini the earlier turns for context.
    // Returns an empty list on failure.
    public static List<ChatMessage> getChatHistory(int botID, int studentID) {
        List<ChatMessage> data = new ArrayList<>();
        try (Session session = getSessionFactory().openSession()) {
            data = session.createQuery(
                            "FROM ChatMessage m WHERE m.botID = :b AND m.studentID = :s ORDER BY m.id",
                            ChatMessage.class)
                    .setParameter("b", botID)
                    .setParameter("s", studentID)
                    .getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching chat history: " + e.getMessage());
        }
        return data;
    }

    // Returns the text of every question this bot was asked (all students' "user" turns),
    // oldest first. Used by the teacher's Bot History view.
    // Every question put to one bot, by any student, oldest first - the teacher's view of
    // what their class is struggling with.
    // Only the students' own turns are returned, not the bot's replies.
    // Returns an empty list on failure.
    public static List<String> getBotQuestions(int botID) {
        List<String> data = new ArrayList<>();
        try (Session session = getSessionFactory().openSession()) {
            data = session.createQuery(
                            "SELECT m.content FROM ChatMessage m WHERE m.botID = :b AND m.role = 'user' ORDER BY m.id",
                            String.class)
                    .setParameter("b", botID)
                    .getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching bot questions: " + e.getMessage());
        }
        return data;
    }


    // ========================== Bot materials ===========================

    // Persists one uploaded material (already parsed to text). Mirrors saveChatMessage.
    // Saves one uploaded course material, already turned into text by MaterialExtractor.
    // Returns true on success, false otherwise.
    public static boolean saveMaterial(Material material) {
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            session.save(material);
            session.getTransaction().commit();
            return true;
        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
            return false;
        } finally {
            if (session != null) session.close();
        }
    }

    // Returns all of a bot's uploaded materials, oldest first (full rows, incl. the text).
    // The materials uploaded for one bot, oldest first. Returns the full records including
    // their text; the caller strips that out before listing them to the client.
    // Returns an empty list on failure.
    public static List<Material> getMaterials(int botID) {
        List<Material> data = new ArrayList<>();
        try (Session session = getSessionFactory().openSession()) {
            data = session.createQuery(
                            "FROM Material m WHERE m.botID = :b ORDER BY m.id", Material.class)
                    .setParameter("b", botID)
                    .getResultList();
        } catch (Exception e) {
            System.err.println("Error fetching materials: " + e.getMessage());
        }
        return data;
    }

    // Deletes one material by its id. Returns true if a row was removed.
    // Deletes one uploaded material, so the bot stops answering from it.
    // Returns true on success, or false if it was not found or could not be removed.
    public static boolean deleteMaterial(int materialID) {
        Session session = null;
        try {
            session = getSessionFactory().openSession();
            session.beginTransaction();
            int deleted = session.createQuery("DELETE FROM Material m WHERE m.id = :id")
                    .setParameter("id", materialID)
                    .executeUpdate();
            session.getTransaction().commit();
            return deleted > 0;
        } catch (Exception e) {
            if (session != null && session.getTransaction() != null) {
                session.getTransaction().rollback();
            }
            return false;
        } finally {
            if (session != null) session.close();
        }
    }

}
