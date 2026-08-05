package il.cshaifasweng.OCSFMediatorExample.server;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import il.cshaifasweng.OCSFMediatorExample.server.ocsf.AbstractServer;
import il.cshaifasweng.OCSFMediatorExample.server.ocsf.ConnectionToClient;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

import il.cshaifasweng.OCSFMediatorExample.server.ocsf.SubscribedClient;

import static java.util.Collections.shuffle;

// The server side of the connection. Every message from every client arrives at
// handleMessageFromClient, which switches on the command, calls DataManager to do the
// work, and sends a reply back.
//
// Two things run through this whole class:
// - Who a user is comes from client.getInfo("user"), recorded at login, never from the
//   message. That is what stops a client claiming a role it does not have.
// - Entities are never sent back as they come out of Hibernate. The getCleanXxx methods
//   copy them into plain objects first, because lazy-loaded collections cannot be
//   serialized once the database session has closed.
//
// It also pushes updates to clients that did not ask for anything: when an exam is
// approved, a bot changes or a grade is released, the notify methods at the bottom tell
// whoever is affected so their screen refreshes on its own.
public class SimpleServer extends AbstractServer
{
	private static ArrayList<SubscribedClient> SubscribersList = new ArrayList<>();

	// Starts a server listening on the given port.
	public SimpleServer(int port) {
		super(port);

	}

	// Handles every message from every client. It reads the command, does the work through
	// DataManager, and replies to the client that asked - sometimes also notifying others.
	// Each command is one case in the switch below, grouped by area.
	// Anything that is not a Message is ignored, and a failure is answered with an error
	// command rather than being allowed to escape, so one bad request cannot stop the server.
	@Override
	protected void handleMessageFromClient(Object msg, ConnectionToClient client)
	{
		if (msg instanceof Message) {
			Message message = (Message) msg;
			String command = message.getCommand();

			try {
				switch (command) {
					// ===================== Session & authentication =====================
					// Checks the username and password, and on success records who this
					// connection belongs to. The reply carries the user as their concrete
					// type, which is how the client learns their role and picks a screen.
					// An account already logged in elsewhere is refused.
					case "LOGIN_REQUEST":
					{
						String[] details = (String[]) message.getData();
						User user = DataManager.verifyLogin(details[0], details[1]);
						if (user != null)
						{
							if(user.getIsLoggedIn() == true)
							{
								client.sendToClient(new Message("ALREADY_LOGGED_IN"));
							}
							else
							{
								// update the user's login status in the database to true (logged in)
								DataManager.updateUserLoginStatus(user.getUserID(), true);
								if (user instanceof Teacher) {
									client.setInfo("user", user);
									Teacher safeTeacher = getCleanTeacher((Teacher) user);
									client.sendToClient(new Message("LOGIN_SUCCESS", safeTeacher));
								}
								else if (user instanceof Principal) {
									client.setInfo("user", user);
									Principal safePrincipal = getCleanPrincipal((Principal) user);
									client.sendToClient(new Message("LOGIN_SUCCESS", safePrincipal));
								}
								else if (user instanceof CourseHead) {
									client.setInfo("user", user);
									CourseHead safeCourseHead = getCleanCourseHead((CourseHead) user);
									client.sendToClient(new Message("LOGIN_SUCCESS", safeCourseHead));
								}
								else if (user instanceof Student) {
									client.setInfo("user", user);  
									Student safeStudent = getCleanStudent((Student) user);
									client.sendToClient(new Message("LOGIN_SUCCESS", safeStudent));
								}
							}

						}
						else {
							client.sendToClient(new Message("LOGIN_FAILED"));
						}
						break;
					}
					// on logout button clicked
					case "LOGOUT_REQUEST":
					{
						int userId = (int) message.getData();
						// update the user's login status in the database to false (logged out)
						DataManager.updateUserLoginStatus(userId, false);
						break;
					}
					// on x clicked
					case "CLIENT_DISCONNECTING":
					{
						int userId = (int) message.getData();
						DataManager.updateUserLoginStatus(userId, false);
						break;
					}

					// ========================== Question bank ===========================
					case "GET_QUESTIONS":
					{
						List<Course> courseList=(List<Course>)message.getData();
						List<Question> questions = DataManager.getAllQuestions(courseList);
						if (questions == null) {
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						else
						{
							ArrayList<Question> cleanQuestions = getCleanQuestionsList(questions);
							client.sendToClient(new Message("QUESTIONS_LIST", cleanQuestions));
						}
						break;
					}
					// Every question in the school, for the principal's read-only view.
					// Replies ALL_QUESTIONS_LIST, or SERVER_ERROR if the lookup failed.
					case "GET_ALL_QUESTIONS":
					{
						List<Question> allQuestions = DataManager.getAllQuestions();
						if (allQuestions == null) {
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						else {
							ArrayList<Question> cleanQuestions = getCleanQuestionsList(allQuestions);
							client.sendToClient(new Message("ALL_QUESTIONS_LIST", cleanQuestions));
						}
						break;
					}
					// Adds a question to the bank. Replies SAVE_SUCCESS or SAVE_FAILED, and
					// on success tells the principal so their view stays current.
					case "SAVE_NEW_QUESTION":
					{
						Question newQuestion= (Question) message.getData();
						boolean success = DataManager.saveNewQuestion(newQuestion);
						if(success)
						{
							client.sendToClient(new Message("SAVE_SUCCESS"));
							notifyPrincipal();
						}
						else
						{
							client.sendToClient(new Message("SAVE_FAILED"));
						}
						break;
					}
					// Overwrites an existing question.
					// Replies UPDATE_SUCCESS or UPDATE_FAILED.
					case "UPDATE_QUESTION":
					{
						Question questionToUpdate = (Question) message.getData();
						// update the question in the database
						boolean success = DataManager.updateQuestion(questionToUpdate);

						if (success)
						{
							client.sendToClient(new Message("UPDATE_SUCCESS"));
							notifyPrincipal();
						}
						else
						{
							// saving failed, send a failure message back to the client
							client.sendToClient(new Message("UPDATE_FAILED"));
						}
						break;
					}
					// Removes a question from the bank. Replies DELETE_QUESTION_SUCCESS, or
					// DELETE_QUESTION_FAILED when an exam still uses it.
					case "DELETE_QUESTION":
					{
						Question questionToDelete = (Question) message.getData();
						boolean success = DataManager.deleteQuestion(questionToDelete);
						if (success)
						{
							client.sendToClient(new Message("DELETE_QUESTION_SUCCESS"));
							notifyPrincipal();
						}
						else
						{
							client.sendToClient(new Message("DELETE_QUESTION_FAILED"));
						}
						break;
					}
					// The topics used by one course's questions, for the topic chooser.
					// Replies TOPIC_LIST, or TOPIC_ERROR if the lookup failed.
					case "GET_TOPICS":
					{
						List<String> topicList=DataManager.getTopics((String) message.getData());
						if(topicList== null)
						{
							client.sendToClient(new Message("TOPIC_ERROR"));
						}
						else
							client.sendToClient(new Message("TOPIC_LIST", topicList));
						break;
					}
					// Picks questions at random for an automatically generated exam, from
					// those matching the course, topics and difficulty levels asked for.
					// The four values arrive as an array: course, count, topics, levels.
					// Replies AUTO_EXAM_SUCCESS with the chosen questions, or
					// AUTO_EXAM_FAILED when there are not enough to fill the exam.
					case "GET_AUTO_EXAM_QUESTIONS":
					{
						Object [] messageData= (Object[]) message.getData();
						String courseID= (String) messageData[0];
						int numOfQuestions=(int)messageData[1];
						List<String> topics= (List<String>) messageData[2];
						List<String> difficultyLevel= (List<String>) messageData[3];
						List<Question> matchingQuestions = DataManager.getQuestionsForAutoExam(courseID, topics, difficultyLevel);
						if (matchingQuestions == null || matchingQuestions.size() < numOfQuestions)
						{
							client.sendToClient(new Message("AUTO_EXAM_FAILED"));
						}
						else
						{
							shuffle(matchingQuestions);
							List<Question> selectedQuestions = matchingQuestions.subList(0, numOfQuestions);
							ArrayList<Question> cleanQuestions = getCleanQuestionsList(selectedQuestions);
							client.sendToClient(new Message("AUTO_EXAM_SUCCESS", cleanQuestions));
						}
						break;
					}

					// ========================== Exam authoring ==========================
					case "SAVE_NEW_EXAM":
					{
						Exam newExam=(Exam)message.getData();
						boolean success = DataManager.saveNewExam(newExam);
						if(success)
						{
							client.sendToClient(new Message("EXAM_SAVE_SUCCESS"));
							newExamCreated(newExam.getSubjectID());
							notifyTeachersOfCourse(newExam.getCourseID(), "NEW_EXAM_IN_COURSE");
							notifyPrincipal();
						}
						else
						{
							client.sendToClient(new Message("EXAM_SAVE_FAILED"));
						}
						break;
					}
					// Saves changes to an existing exam.
					// Replies UPDATE_EXAM_SUCCESS or UPDATE_EXAM_FAILED.
					case "UPDATE_EXAM":
					{
						Exam examToUpdate = (Exam) message.getData();
						boolean success = DataManager.saveEditedExam(examToUpdate);

						if (success)
						{
							client.sendToClient(new Message("EXAM_UPDATE_SUCCESS"));
							notifyPrincipal();
						}
						else
						{
							// saving failed, send a failure message back to the client
							client.sendToClient(new Message("UPDATE_EXAM_FAILED"));
						}
						break;
					}
					// A teacher's exams, optionally narrowed to one status. The course list
					// and status arrive together as a two-item array.
					// Replies EXAM_LIST, or SERVER_ERROR if the lookup failed.
					case "GET_EXAMS":
					{
						Object [] arr=(Object[]) message.getData();
						List<Course> courseListExam=(List<Course>) arr[0];
						Exam.ExamStatus status= (Exam.ExamStatus) arr[1];
						List<Exam> exams = DataManager.getExams(courseListExam, status);
						if (exams == null) {
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						else
						{
							ArrayList<Exam> cleanExams = getCleanExamsList(exams);
							client.sendToClient(new Message("EXAM_LIST", cleanExams));
						}
						break;
					}
					// Every exam in the school, for the principal's read-only view.
					// Replies ALL_EXAMS_LIST, or SERVER_ERROR if the lookup failed.
					case "GET_ALL_EXAMS":
					{
						List<Exam> allExams = DataManager.getAllExams();
						if (allExams == null) {
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						else {
							ArrayList<Exam> cleanExams = getCleanExamsList(allExams);
							client.sendToClient(new Message("ALL_EXAMS_LIST", cleanExams));
						}
						break;
					}

					// ==================== Exam approval (CourseHead) ====================
					case "GET_EXAMS_TO_APPROVE":
					{
						// the server checks who is the client from getInfo
						User loggedInUser = (User) client.getInfo("user");
						String subject = (loggedInUser instanceof CourseHead) ? ((CourseHead) loggedInUser).getSubject() : null;
						List<Exam> examsToApprove = DataManager.getExamsByStatus(subject, Exam.ExamStatus.PENDING);
						if (examsToApprove == null) {
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						else
						{
							ArrayList<Exam> cleanExamsToApprove = getCleanExamsList(examsToApprove);
							client.sendToClient(new Message("EXAMS_PENDING_LIST", cleanExamsToApprove));
						}
						break;
					}
					// A course head approves an exam. The subject used for the permission
					// check comes from the server's own record of who this client is, never
					// from the message, so a client cannot approve another subject's exams.
					// Replies EXAM_APPROVE_SUCCESS or EXAM_APPROVE_FAILED, and on success
					// notifies the teachers of that course.
					case "APPROVE_EXAM":
					{
						User approveRequester = (User) client.getInfo("user");
						if (!(approveRequester instanceof CourseHead))
						{
							client.sendToClient(new Message("EXAM_APPROVE_FAILED"));
							break;
						}
						String examNum = (String) message.getData();
						String approveCourseID = DataManager.approveExam(examNum, ((CourseHead) approveRequester).getSubject());
						if (approveCourseID != null)
						{
							client.sendToClient(new Message("EXAM_APPROVE_SUCCESS"));
							notifyTeachersOfCourse(approveCourseID, "EXAM_STATUS_UPDATED");
							notifyPrincipal();
						}
						else
						{
							client.sendToClient(new Message("EXAM_APPROVE_FAILED"));
						}
						break;
					}
					// A course head rejects an exam with a reason. The exam number and the
					// reason arrive as a two-item array, and the same subject check applies.
					// Replies EXAM_DISAPPROVE_SUCCESS or EXAM_DISAPPROVE_FAILED.
					case "DISAPPROVE_EXAM":
					{
						User disapproveRequester = (User) client.getInfo("user");
						if (!(disapproveRequester instanceof CourseHead))
						{
							client.sendToClient(new Message("EXAM_DISAPPROVE_FAILED"));
							break;
						}
						// Object[] {examNum, reason}
						Object[] disapproveArr = (Object[]) message.getData();
						String disapproveExamNum = (String) disapproveArr[0];
						String reason = (String) disapproveArr[1];
						String disapproveCourseID = DataManager.disapproveExam(disapproveExamNum, reason, ((CourseHead) disapproveRequester).getSubject());
						if (disapproveCourseID != null)
						{
							client.sendToClient(new Message("EXAM_DISAPPROVE_SUCCESS"));
							notifyTeachersOfCourse(disapproveCourseID, "EXAM_STATUS_UPDATED");
							notifyPrincipal();
						}
						else
						{
							client.sendToClient(new Message("EXAM_DISAPPROVE_FAILED"));
						}
						break;
					}
					// The exams this course head has approved, found by their own subject.
					// Replies APPROVED_EXAMS_LIST, or SERVER_ERROR if the lookup failed.
					case "GET_APPROVED_EXAMS":
					{
						User loggedInUser = (User) client.getInfo("user");
						String subject = (loggedInUser instanceof CourseHead) ? ((CourseHead) loggedInUser).getSubject() : null;
						List<Exam> approvedExams = DataManager.getExamsByStatus(subject, Exam.ExamStatus.APPROVED);
						if (approvedExams == null) {
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						else
						{
							ArrayList<Exam> cleanApprovedExams = getCleanExamsList(approvedExams);
							client.sendToClient(new Message("APPROVED_EXAMS_LIST", cleanApprovedExams));
						}
						break;
					}
					// The exams this course head has rejected, found by their own subject.
					// Replies REJECTED_EXAMS_LIST, or SERVER_ERROR if the lookup failed.
					case "GET_REJECTED_EXAMS":
					{
						User loggedInUser = (User) client.getInfo("user");
						String subject = (loggedInUser instanceof CourseHead) ? ((CourseHead) loggedInUser).getSubject() : null;
						List<Exam> rejectedExams = DataManager.getExamsByStatus(subject, Exam.ExamStatus.REJECTED);
						if (rejectedExams == null) {
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						else
						{
							ArrayList<Exam> cleanRejectedExams = getCleanExamsList(rejectedExams);
							client.sendToClient(new Message("REJECTED_EXAMS_LIST", cleanRejectedExams));
						}
						break;
					}

					// ==================== Active exams & publishing =====================
					case "PUBLISH_ACTIVE_EXAM":
					{
						ActiveExam activeExamToPublish = (ActiveExam) message.getData();
						if(DataManager.updateExam((Exam)activeExamToPublish.getExam()))
						{
							boolean success = DataManager.saveActiveExam(activeExamToPublish);
							if (success)
							{
								client.sendToClient(new Message("PUBLISH_SUCCESS", activeExamToPublish.getExam()));
							}
							else
							{
								client.sendToClient(new Message("PUBLISH_FAILED", activeExamToPublish.getExam()));
							}
						}
						else
							client.sendToClient(new Message("UPDATE_EXAM_ERROR", activeExamToPublish.getExam()));

						break;
					}
					// The exams currently open to students for the given courses.
					// Replies ACTIVE_EXAM_LIST, or SERVER_ERROR if the lookup failed.
					case "GET_ACTIVE_EXAMS":
					{
						List<Course> coursesList= (List<Course>) message.getData();
						List<ActiveExam> activeExams = DataManager.getActiveExams(coursesList);
						System.out.println("Get active exams check");
						if(activeExams==null)
						{
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						else
						{
							System.out.println("checkcheck");
							ArrayList<ActiveExam> cleanActiveExams = getCleanActiveExamsList(activeExams);
							client.sendToClient(new Message("ACTIVE_EXAM_LIST", cleanActiveExams));
						}
						break;
					}
					// Grants extra time on a running exam. The exam and the extra minutes
					// arrive as a two-item array.
					// On success TIME_EXTENDED is broadcast to every client, which is how a
					// student sitting the exam sees their clock grow; otherwise the asking
					// client gets ACTIVE_EXAM_TIME_CHANGE_FAIL.
					case "UPDATE_ACTIVE_EXAM_TIME":
					{
						Object[] extensionData = (Object[]) message.getData();
						ActiveExam activeExam = (ActiveExam) extensionData[0];

						boolean success = DataManager.extendActiveExamTime(activeExam);

						if (success)
						{
							this.sendToAllClients(new Message("TIME_EXTENDED", extensionData));
						}
						break;
					}
					// Checks a student's exam code and decides whether they may sit it. The
					// student ID and code arrive as a two-item array.
					// Three checks in order, each with its own reply: the code must open a
					// running exam (EXAM_CODE_NOT_FOUND), the student must be registered to
					// its course (STUDENT_NOT_REGISTERED_TO_COURSE), and they must not have
					// sat it already (EXAM_ALREADY_SUBMITTED).
					// Only then does EXAM_CODE_VALID come back with the exam itself.
					case "CHECK_EXAM_CODE":
					{
						Object[] data = (Object[]) message.getData();

						int studentId = (int) data[0];
						String activationCode = ((String) data[1]).trim();

						ActiveExam activeExam = DataManager.getActiveExamByActivationCode(activationCode);

						if (activeExam == null || activeExam.getExam() == null) {
							client.sendToClient(new Message("EXAM_CODE_NOT_FOUND"));
							break;
						}

						String courseId = activeExam.getExam().getCourseID();

						boolean isRegistered = DataManager.isStudentRegisteredToCourse(studentId, courseId);

						if (!isRegistered) {
							client.sendToClient(new Message("STUDENT_NOT_REGISTERED_TO_COURSE"));
							break;
						}

						boolean alreadySubmitted = DataManager.hasStudentSubmittedExam(
								studentId,
								activeExam.getExam().getExamNum()
						);

						if (alreadySubmitted) {
							client.sendToClient(new Message("EXAM_ALREADY_SUBMITTED"));
							break;
						}

						ArrayList<ActiveExam> activeExamList = new ArrayList<>();
						activeExamList.add(activeExam);

						ActiveExam cleanActiveExam = getCleanActiveExamsList(activeExamList).get(0);

						client.sendToClient(new Message("EXAM_CODE_VALID", cleanActiveExam));

						break;
					}

					// ======================= Sitting & submission =======================
					case "SUBMIT_SOLVED_EXAM":
					{
						User submitter = (User) client.getInfo("user");

						if (!(submitter instanceof Student)) {
							client.sendToClient(new Message("SUBMIT_SOLVED_EXAM_FAILED"));
							break;
						}

						SolvedExam solvedExam = (SolvedExam) message.getData();
						solvedExam.setStudentID(String.valueOf(submitter.getUserID()));

						String courseId = null;

						if (solvedExam.getExamInstance() != null) {
							courseId = solvedExam.getExamInstance().getCourseID();

							boolean alreadySubmitted = DataManager.hasStudentSubmittedExam(
									submitter.getUserID(),
									solvedExam.getExamInstance().getExamNum()
							);

							if (alreadySubmitted) {
								client.sendToClient(new Message("EXAM_ALREADY_SUBMITTED"));
								break;
							}
						}

						boolean success = DataManager.saveSolvedExam(solvedExam);

						if (success) {
							client.sendToClient(new Message("SUBMIT_SOLVED_EXAM_SUCCESS"));

							if (courseId != null) {
								notifyTeachersOfCourse(courseId, "CHECKED_EXAMS_UPDATED");
							}

						} else {
							client.sendToClient(new Message("SUBMIT_SOLVED_EXAM_FAILED"));
						}

						break;
					}
					// The submissions still waiting to be graded for the given courses.
					// Replies SOLVED_EXAM_LIST, or SERVER_ERROR if the lookup failed.
					case "GET_SOLVED_EXAMS":
					{
						List<Course> coursesList= (List<Course>) message.getData();
						List<SolvedExam> solvedExams = DataManager.getSolvedExams(coursesList);
						if(solvedExams==null)
						{
							client.sendToClient(new Message("SERVER_ERROR"));
						}
						else
						{
							ArrayList<SolvedExam> cleanSolvedExams = getCleanSolvedExamsList(solvedExams);
							System.out.println("Sending SOLVED_EXAM_LIST to client. Size = " + cleanSolvedExams.size());
							client.sendToClient(new Message("SOLVED_EXAM_LIST", cleanSolvedExams));
						}
						break;
					}

					// ======================== Grading & results =========================
					case "SAVE_CHECKED_EXAM":
					{
						CheckedExam checkedExam= (CheckedExam) message.getData();
						boolean success = DataManager.saveOrUpdateCheckedExam(checkedExam, "");
						if (success)
						{
							client.sendToClient(new Message("CHECKED_EXAM_SAVE_SUCCESS"));
						}
						else
						{
							client.sendToClient(new Message("CHECKED_EXAM_SAVE_FAILED"));
						}
						break;
					}
					// The grade belonging to one submission, so the teacher can review it.
					// Replies FOUND_CHECKED_EXAM, or SERVER_ERROR if there is none.
					case "FIND_CHECKED_EXAM":
					{
						SolvedExam solvedExam = (SolvedExam) message.getData();

						System.out.println("FIND_CHECKED_EXAM request for solvedExam id: " + solvedExam.getId());

						CheckedExam found = DataManager.findCheckedExamBySolvedExam(solvedExam);

						if (found != null) {
							CheckedExam cleanCheckedExam = getCleanCheckedExam(found);

							if (cleanCheckedExam != null) {
								System.out.println("FOUND_CHECKED_EXAM sent to client. Grade: " + cleanCheckedExam.getGrade());
								client.sendToClient(new Message("FOUND_CHECKED_EXAM", cleanCheckedExam));
							} else {
								System.out.println("CheckedExam found but clean object failed.");
								client.sendToClient(new Message("SERVER_ERROR"));
							}

						} else {
							System.out.println("No CheckedExam found for solvedExam id: " + solvedExam.getId());
							client.sendToClient(new Message("SERVER_ERROR"));
						}

						break;
					}
					// Releases every approved grade among the given submissions at once.
					// Grades not yet approved are skipped.
					// Replies PUBLISH_ALL_SUCCESS or PUBLISH_ALL_FAILED, and on success
					// notifies the affected teachers and students.
					case "PUBLISH_ALL_GRADES":
					{
						List<SolvedExam> list = (List<SolvedExam>) message.getData();

						boolean success = DataManager.publishApprovedGrades(list);

						if (success) {
							client.sendToClient(new Message("PUBLISH_ALL_SUCCESS"));
							notifyPrincipal();
							notifyTeachersOfSolvedExamCourses(list, "CHECKED_EXAMS_UPDATED");
							StudentResultsUpdated();

						} else {
							client.sendToClient(new Message("PUBLISH_ALL_FAILED"));
						}

						break;
					}
					// Every published grade in the school, for the principal's read-only view.
					// Replies ALL_CHECKED_EXAMS_LIST, or SERVER_ERROR if the lookup failed.
					case "GET_ALL_CHECKED_EXAMS":
					{
						List<CheckedExam> allCheckedExams = DataManager.getPublishedCheckedExamsForPrincipal();
						if (allCheckedExams == null) {
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						else {
							ArrayList<CheckedExam> cleanCheckedExams = getCleanCheckedExamList(allCheckedExams);
							client.sendToClient(new Message("ALL_CHECKED_EXAMS_LIST", cleanCheckedExams));
						}
						break;
					}
					// One student's published results. Only published grades are returned, so
					// a student cannot see a mark before the teacher releases it.
					// Replies STUDENT_RESULTS_LIST, or SERVER_ERROR if the lookup failed.
					case "GET_STUDENT_RESULTS":
					{
						User loggedIn = (User) client.getInfo("user");
						if (!(loggedIn instanceof Student)) {
							client.sendToClient(new Message("SERVER_ERROR"));
							break;
						}
						int studentId = loggedIn.getUserID();

						List<CheckedExam> checkedExams = DataManager.getPublishedCheckedExamsForStudent(studentId);

						if (checkedExams == null) {
							client.sendToClient(new Message("SERVER_ERROR"));
						} else {
							ArrayList<CheckedExam> cleanCheckedExams = getCleanCheckedExamList(checkedExams);

							System.out.println("Sending STUDENT_RESULTS_LIST to client. Size = " + cleanCheckedExams.size());

							client.sendToClient(new Message("STUDENT_RESULTS_LIST", cleanCheckedExams));
						}

						break;
					}
					// Every published grade across one teacher's exams, for their report.
					// Replies CHECKED_EXAMS_RESULTS_LIST, or SERVER_ERROR on failure.
					case "GET_TEACHER_CHECKED_EXAMS_RESULTS_LIST":
					{
						List<CheckedExam> checkedExams = DataManager.getPublishedCheckedExamsForTeacher((int) message.getData());
						if (checkedExams == null) {
							client.sendToClient(new Message("SERVER_ERROR"));
						} else {
							ArrayList<CheckedExam> cleanCheckedExams = getCleanCheckedExamList(checkedExams);

							System.out.println("Sending TEACHER_CHECKED_EXAMS_LIST to client. Size = " + cleanCheckedExams.size());

							client.sendToClient(new Message("CHECKED_EXAMS_RESULTS_LIST", cleanCheckedExams));
						}
						break;
					}

					// ========================== Bot management ==========================
					case "CREATE_BOT":
					{
						Bot newBot = (Bot) message.getData();
						if (DataManager.botExistsForCourse(newBot.getBotCourse()))
						{
							client.sendToClient(new Message("BOT_EXISTS"));
						}
						else
						{
							Bot savedBot = DataManager.saveNewBot(newBot);
							if (savedBot != null)
							{
								client.sendToClient(new Message("BOT_CREATED", savedBot));
									// Notify every other teacher AND enrolled student of this course so their bot list refreshes live.
									notifyTeachersOfCourse(savedBot.getBotCourse(), "BOT_LIST_UPDATED");
									notifyStudentsOfCourse(savedBot.getBotCourse(), "BOT_LIST_UPDATED");
							}
							else
							{
								client.sendToClient(new Message("SERVER_ERROR", null));
							}
						}
						break;
					}
					// Replies BOTS_LIST, or SERVER_ERROR if the lookup failed.
					case "GET_BOTS": // For Getting all the bots for a specific course list (Student/Teacher).
					{
						List<Course> botCourseList = (List<Course>) message.getData();

						// Getting a list of bots for the course list
						List<Bot> bots = DataManager.getBots(botCourseList);
						if (bots == null)
						{
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						else
						{
							// Students only see Active bots; teachers see all so they can manage Disabled ones.
							Object requester = client.getInfo("user");
							if (requester instanceof Student)
							{
								bots.removeIf(b -> !b.getBotStatus());
							}
							client.sendToClient(new Message("BOTS_LIST", new ArrayList<>(bots)));
						}
						break;
					}
					// The bot ID and the new state arrive as a two-item array. On success
					// everyone on that course is told through BOT_LIST_UPDATED, and
					// switching a bot off also closes any chat window open on it.
					case "SET_BOT_STATUS": // Teacher activates (true) or disables (false) a bot
					{
						Object[] arr = (Object[]) message.getData();
						int botID = (int) arr[0];
						boolean active = (boolean) arr[1];
						String statusCourse = DataManager.updateBotStatus(botID, active);
						if (statusCourse != null)
						{
							// Refresh the actor + other teachers, and make the bot appear/disappear for students.
							notifyTeachersOfCourse(statusCourse, "BOT_LIST_UPDATED");
							notifyStudentsOfCourse(statusCourse, "BOT_LIST_UPDATED");
							if (!active) {
								// Just disabled - close any chat window a student still has open on it.
								notifyStudentsOfCourse(statusCourse, "BOT_UNAVAILABLE", botID);
							}
						}
						else
						{
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						break;
					}
					// Deletes a bot along with its materials and chat history.
					// Replies BOT_DELETED, and tells that course's students and teachers so
					// their lists refresh and any open chat on it closes.
					case "DELETE_BOT":
					{
						int botID = (int) message.getData();
						String deletedBotCourse = DataManager.deleteBot(botID);
						if (deletedBotCourse != null)
						{
							client.sendToClient(new Message("BOT_DELETED", botID));
							// Notify every other teacher AND enrolled student of this course so their bot list refreshes live.
							notifyTeachersOfCourse(deletedBotCourse, "BOT_LIST_UPDATED");
							notifyStudentsOfCourse(deletedBotCourse, "BOT_LIST_UPDATED");
							// The bot is gone - close any chat window a student still has open on it.
							notifyStudentsOfCourse(deletedBotCourse, "BOT_UNAVAILABLE", botID);
						}
						else
						{
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						break;
					}

					// ============================= Bot chat =============================
					case "CHAT_MESSAGE": // For chatting with the bot
					{
						// Getting the request object from BotChatScreenGUI
						ChatRequest req = (ChatRequest) message.getData();
						// The chatter's identity is server-side truth, never trusted from the payload.
						User chatter = (User) client.getInfo("user");
						if (chatter == null) {
							client.sendToClient(new Message("SERVER_ERROR"));
							break;
						}
						// A disabled (or deleted) bot must never answer, even via an already-open chat window.
						Boolean botActive = DataManager.getBotStatus(req.getBotID());
						if (botActive == null || !botActive) {
							// Same command the disable/delete push sends, so the window closes either way
							// (this is the fallback for a client that missed the push).
							client.sendToClient(new Message("BOT_UNAVAILABLE", req.getBotID()));
							break;   // do NOT call Gemini, do NOT persist the turn
						}
						int studentID = chatter.getUserID();
						// Load this student's prior turns with this bot so the reply has memory.
						List<ChatMessage> history = DataManager.getChatHistory(req.getBotID(), studentID);
						// Load the teacher's uploaded material for this bot so the reply can use it.
						String materialText = buildMaterialText(DataManager.getMaterials(req.getBotID()));
						// Name the course in the prompt, so the bot says "Physics 1" and not "101".
						String courseName = DataManager.getCourseName(req.getCourseID());
						if (courseName == null || courseName.trim().isEmpty()) {
							courseName = req.getCourseID();   // no such course - the ID still reads better than "null"
						}
						// Send the conversation to GeminiService (the only class that talks to Gemini).
						String reply = GeminiService.ask(courseName, req.getUserText(), history, materialText);
						// Persist both the user's message and the bot's reply so the conversation survives.
						DataManager.saveChatMessage(new ChatMessage(req.getBotID(), studentID, "user", req.getUserText()));
						DataManager.saveChatMessage(new ChatMessage(req.getBotID(), studentID, "model", reply));
						// Wrapping the reply in a ChatResponse object and sending it to the client (SimpleClient -> BotChatScreenGUI - onServerMessage)
						ChatResponse response = new ChatResponse(req.getBotID(), reply);
						client.sendToClient(new Message("CHAT_REPLY", response));
						break;
					}
					// The student is taken from the server's record of this connection, so
					// one student cannot read another's chat. Replies CHAT_HISTORY.
					case "GET_CHAT_HISTORY": // Replay a student's saved conversation with a bot
					{
						int botID = (int) message.getData();
						User historyRequester = (User) client.getInfo("user");
						if (historyRequester == null) {
							client.sendToClient(new Message("SERVER_ERROR"));
							break;
						}
						List<ChatMessage> hist = DataManager.getChatHistory(botID, historyRequester.getUserID());
						client.sendToClient(new Message("CHAT_HISTORY", new ArrayList<>(hist)));
						break;
					}
					// Replies BOT_HISTORY with the bot ID and the questions as a two-item
					// array, so a window can tell whether the reply is meant for it.
					case "GET_BOT_HISTORY": // Teacher views the questions a bot has been asked (all students' "user" turns).
					{
						int botID = (int) message.getData();
						if (!(client.getInfo("user") instanceof Teacher)) {
							client.sendToClient(new Message("SERVER_ERROR", null));
							break;
						}
						List<String> questions = DataManager.getBotQuestions(botID);
						// Carry the botID back so the right history window keeps the reply (EventBus broadcasts).
						client.sendToClient(new Message("BOT_HISTORY", new Object[]{ botID, new ArrayList<>(questions) }));
						break;
					}

					// ========================== Bot materials ===========================
					case "ADD_MATERIAL": // Teacher uploads a file; the server parses it to text and stores it.
					{
						Object[] arr = (Object[]) message.getData();
						int botID = (int) arr[0];
						String fileName = (String) arr[1];
						byte[] fileBytes = (byte[]) arr[2];
						// Only a teacher may attach material (server-side truth, never the payload).
						if (!(client.getInfo("user") instanceof Teacher)) {
							client.sendToClient(new Message("SERVER_ERROR", null));
							break;
						}
						String materialText = MaterialExtractor.extractText(fileBytes, fileName);
						if (materialText.isEmpty()) {
							// Unsupported type, or no extractable text (e.g. a scanned/image-only
							// PDF) - reject, save nothing.
							client.sendToClient(new Message("SERVER_ERROR", null));
							break;
						}
						boolean savedMaterial = DataManager.saveMaterial(new Material(botID, fileName, materialText));
						client.sendToClient(new Message(savedMaterial ? "MATERIAL_ADDED" : "SERVER_ERROR", fileName));
						break;
					}
					// Replies MATERIALS_LIST.
					case "GET_MATERIALS": // List a bot's uploaded materials (file names only; text is stripped).
					{
						int botID = (int) message.getData();
						List<Material> materials = DataManager.getMaterials(botID);
						ArrayList<Material> cleanMaterials = getCleanMaterialsList(materials);
						client.sendToClient(new Message("MATERIALS_LIST", cleanMaterials));
						break;
					}
					// Replies MATERIAL_DELETED with the removed ID, or SERVER_ERROR.
					case "DELETE_MATERIAL": // Teacher removes one uploaded material.
					{
						int materialID = (int) message.getData();
						if (!(client.getInfo("user") instanceof Teacher)) {
							client.sendToClient(new Message("SERVER_ERROR", null));
							break;
						}
						boolean deletedMaterial = DataManager.deleteMaterial(materialID);
						client.sendToClient(new Message(deletedMaterial ? "MATERIAL_DELETED" : "SERVER_ERROR", materialID));
						break;
					}

					// =================== Courses & principal reports ====================
					case "GET_ALL_COURSES":
					{
						List<Course> allCourses = DataManager.getAllCourses();
						if (allCourses == null) {
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						else {
							ArrayList<Course> cleanCourses = getCleanCoursesList(allCourses);
							client.sendToClient(new Message("ALL_COURSES_LIST", cleanCourses));
						}
						break;
					}
					// The options for the statistics screen's filters, as a three-item list:
					// teachers, courses, then students, in that order.
					// Replies REPORT_FILTER_OPTIONS, or SERVER_ERROR on failure.
					case "GET_REPORT_FILTER_OPTIONS":
					{
						List<Object> filterOptions =DataManager.getReportFilterOptions();
						if (filterOptions == null || filterOptions.size()!=3)
						{
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						else {
							client.sendToClient(new Message("REPORT_FILTER_OPTIONS", filterOptions));
						}
						break;
					}
					// Passes a report straight back to the client that sent it. The figures
					// are worked out on the client, so the server only relays here.
					// Replies REPORT_RESULT, or SERVER_ERROR when given nothing.
					case "GENERATE_REPORT":
					{
						ReportResult reportResult = (ReportResult) message.getData();
						if (reportResult == null) {
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						else {
							client.sendToClient(new Message("REPORT_RESULT", reportResult));
						}
						break;
					}
					// Collects the raw grades a statistics report is built from. The request
					// arrives as a two-item array of report type and filter, and it is the
					// filter's own type - Course, Teacher or Student - that decides which
					// lookup runs, so the type string is not read here.
					// Replies DATA with the grades and the filter together, and the client
					// turns them into the finished report.
					// A filter of any other type leaves the grades null and still replies.
					case "GET_REPORT_DATA":
					{
						Object[] filter = (Object[]) message.getData();
						Object filterObj = filter[1];

						Map<String, List<Integer>> gradesByExam = null;

						if (filterObj instanceof Course)
						{
							Course course = (Course) filterObj;
							gradesByExam = DataManager.getExamGradesByCourse(course);
						}
						else if (filterObj instanceof Teacher)
						{
							Teacher teacher = (Teacher) filterObj;
							gradesByExam = DataManager.getExamGradesByTeacher(teacher);
						}
						else if (filterObj instanceof Student)
						{
							Student student = (Student) filterObj;
							gradesByExam = DataManager.getStudentGradesByExam(student);
						}

						Object[] responseData = {gradesByExam, filterObj};
						client.sendToClient(new Message("DATA", responseData));
						break;
					}
				}
			}
			catch (IOException e)
			{
				e.printStackTrace();
			}
		}

	}

	// ================== Serialization-safe user copies ==================

	// Copies a teacher into a plain object safe to send over the wire, with their courses
	// copied across too. The database's own object cannot be sent, because its Hibernate
	// collections fail to serialize once the session has closed.
	private Teacher getCleanTeacher(Teacher dbTeacher)
	{
		Teacher safeTeacher = new Teacher(
				dbTeacher.getUserID(),
				dbTeacher.getUserName(),
				dbTeacher.getPassword(),
				dbTeacher.getPersonalName()
		);
		//safeTeacher.setIsLoggedIn(true);
		if (dbTeacher.getCourseList() != null)
		{
			for (Course c : dbTeacher.getCourseList())
			{
				Course safeCourse = new Course(c.getId(), c.getCourseName(), c.getSubject());
				safeTeacher.getCourseList().add(safeCourse);
			}
		}
		return safeTeacher;
	}

	// Copies a student into a plain object safe to send over the wire, with their courses
	// copied across. The copy is marked as logged in, since it is built at login.
	private Student getCleanStudent(Student dbStudent)
	{
		Student safeStudent = new Student(
				dbStudent.getUserID(),
				dbStudent.getUserName(),
				dbStudent.getPassword(),
				dbStudent.getPersonalName()
		);

		safeStudent.setIsLoggedIn(true);

		if (dbStudent.getCourseList() != null)
		{
			for (Course c : dbStudent.getCourseList())
			{
				Course safeCourse = new Course(c.getId(), c.getCourseName(), c.getSubject());
				safeStudent.getCourseList().add(safeCourse);
			}
		}

		return safeStudent;
	}

	// Copies a principal into a plain object safe to send over the wire. There are no
	// collections to copy, since a principal holds no course list.
	private Principal getCleanPrincipal(Principal dbPrincipal)
	{
		Principal safePrincipal = new Principal(
				dbPrincipal.getUserID(),
				dbPrincipal.getUserName(),
				dbPrincipal.getPassword(),
				dbPrincipal.getPersonalName()
		);
		return safePrincipal;
	}

	// Copies a course head into a plain object safe to send over the wire, keeping their
	// subject since every permission they have depends on it.
	private CourseHead getCleanCourseHead(CourseHead dbCourseHead)
	{
		CourseHead CleanCourseHead = new CourseHead(
				dbCourseHead.getUserID(),
				dbCourseHead.getUserName(),
				dbCourseHead.getPassword(),
				dbCourseHead.getPersonalName(),
				dbCourseHead.getSubject()
		);
		return CleanCourseHead;
	}


	// ================== Serialization-safe list copies ==================

	// Copies questions into plain objects safe to send over the wire. Each question's
	// options are copied into a plain array, because the Hibernate-managed list they come
	// in cannot be serialized once the session has closed. The picture is carried across.
	private ArrayList<Question> getCleanQuestionsList(List<Question> questions) {
		ArrayList<Question> cleanQuestions = new ArrayList<>();
		for (Question q : questions) {
			String[] optionsArray = q.getOptions().toArray(new String[0]);

			Question cleanQuestion = new Question(
					q.getCourseID(),
					q.getTopic(),
					q.getDifficultyLevel(),
					q.getQuestionText(),
					optionsArray,
					q.getCorrectAnswer(),
					q.getQuestionNumber()
			);
			cleanQuestion.setQuestionDrawing(q.getQuestionDrawing());
			cleanQuestions.add(cleanQuestion);
		}
		return cleanQuestions;
	}

	// Copies courses into plain objects safe to send over the wire. The teacher list is
	// deliberately left out, since the client only needs the ID, name and subject.
	private ArrayList<Course> getCleanCoursesList(List<Course> courses) {
		ArrayList<Course> cleanCourses = new ArrayList<>();
		for (Course c : courses) {
			cleanCourses.add(new Course(c.getId(), c.getCourseName(), c.getSubject()));
		}
		return cleanCourses;
	}

	// Copies exams into plain objects safe to send over the wire, cleaning their questions
	// the same way and copying the marks into a plain list.
	private ArrayList<Exam> getCleanExamsList(List<Exam> exams) {
		ArrayList<Exam> cleanExams=new ArrayList<>();
		for(Exam exam: exams)
		{
			ArrayList<Question> cleanQuestions = new ArrayList<>();
			if (exam.getQuestions() != null) {
				cleanQuestions = getCleanQuestionsList(exam.getQuestions());
			}

			ArrayList<Integer> cleanPoints = new ArrayList<>();
			if (exam.getPoints() != null) {
				cleanPoints.addAll(exam.getPoints());
			}
			Exam cleanExam=new Exam(exam.getExamID(), exam.getCourseID(), exam.getSubjectID(), exam.getTeacherNotes(), exam.getStudentNotes(), exam.getTeacherID(), exam.getTeacherName(), exam.getExamTime(), cleanQuestions, cleanPoints, exam.getCourseName());
			cleanExam.setExamStatus(exam.getExamStatus());
			cleanExam.setRejectionReason(exam.getRejectionReason());
			cleanExam.setCreatedAt(exam.getCreatedAt());
			cleanExam.setCourseName(exam.getCourseName());
			cleanExams.add(cleanExam);
		}
		return cleanExams;
	}

	// Copies active exams into plain objects safe to send over the wire, cleaning the exam
	// inside each one and keeping its time window and access code.
	private ArrayList<ActiveExam> getCleanActiveExamsList(List<ActiveExam> activeExams)
	{
		ArrayList<ActiveExam> cleanActiveExams=new ArrayList<>();
		for(ActiveExam activeExam : activeExams)
		{
			Exam cleanExam=activeExam.getExam();
			List<Exam> cleanList=new ArrayList<>();
			cleanList.add(cleanExam);
			cleanList=getCleanExamsList(cleanList);
			cleanExam=cleanList.get(0);
			ActiveExam cleanActiveExam = new ActiveExam(activeExam.getExamNumber(), cleanExam, activeExam.getRealTime(), activeExam.getStartDateTime(), activeExam.getEndDateTime(), activeExam.getActivationCode());
			cleanActiveExams.add(cleanActiveExam);
		}
		return cleanActiveExams;
	}

	// Copies submissions into plain objects safe to send over the wire, cleaning the exam
	// inside each one and copying the student's answers into a plain list.
	private ArrayList<SolvedExam> getCleanSolvedExamsList(List<SolvedExam> solvedExams)
	{
		ArrayList<SolvedExam> cleanSolvedExams = new ArrayList<>();

		for (SolvedExam solvedExam : solvedExams)
		{
			Exam cleanExam = solvedExam.getExamInstance();

			List<Exam> cleanList = new ArrayList<>();
			cleanList.add(cleanExam);

			cleanList = getCleanExamsList(cleanList);
			cleanExam = cleanList.get(0);

			List<Integer> cleanAnswers = new ArrayList<>();

			if (solvedExam.getStudentAnswer() != null) {
				cleanAnswers.addAll(solvedExam.getStudentAnswer());
			}

			SolvedExam cleanSolvedExam = new SolvedExam(
					cleanExam,
					solvedExam.getStudentID(),
					cleanAnswers,
					solvedExam.getTime()
			);

			cleanSolvedExam.setId(solvedExam.getId());
			cleanSolvedExam.setChecked(solvedExam.isChecked());
			cleanSolvedExam.setGradeApproved(solvedExam.isGradeApproved());

			cleanSolvedExams.add(cleanSolvedExam);
		}

		return cleanSolvedExams;
	}

	// Copies one graded exam into a plain object safe to send over the wire, cleaning the
	// submission and the exam behind it so the client can show the whole marked paper.
	private CheckedExam getCleanCheckedExam(CheckedExam checkedExam) {
			if (checkedExam == null) {
				return null;
			}

			SolvedExam solvedExam = checkedExam.getSolvedExam();

			if (solvedExam == null) {
				return null;
			}

			ArrayList<SolvedExam> solvedExamList = new ArrayList<>();
			solvedExamList.add(solvedExam);

			ArrayList<SolvedExam> cleanSolvedExamList = getCleanSolvedExamsList(solvedExamList);

			if (cleanSolvedExamList.isEmpty()) {
				return null;
			}

			SolvedExam cleanSolvedExam = cleanSolvedExamList.get(0);

			CheckedExam cleanCheckedExam = new CheckedExam(
					cleanSolvedExam,
					checkedExam.getExamComments(),
					checkedExam.getGrade()
			);

			cleanCheckedExam.setId(checkedExam.getId());
			cleanCheckedExam.setGradeApproved(checkedExam.isGradeApproved());
			cleanCheckedExam.setPublished(checkedExam.isPublished());

			return cleanCheckedExam;
		}

	// Copies graded exams into plain objects safe to send over the wire. A null list gives
	// an empty one, and any entry that could not be copied is dropped rather than sent as
	// null.
	private ArrayList<CheckedExam> getCleanCheckedExamList(List<CheckedExam> checkedExams) {
		ArrayList<CheckedExam> cleanCheckedExams = new ArrayList<>();

		if (checkedExams == null) {
			return cleanCheckedExams;
		}

		for (CheckedExam checkedExam : checkedExams) {
			CheckedExam cleanCheckedExam = getCleanCheckedExam(checkedExam);

			if (cleanCheckedExam != null) {
				cleanCheckedExams.add(cleanCheckedExam);
			}
		}

		return cleanCheckedExams;
	}	

	// Copies materials into lightweight objects with the heavy `content` text dropped, so the
	// management dialog only ever receives id + botID + fileName over the wire.
	private ArrayList<Material> getCleanMaterialsList(List<Material> materials) {
		ArrayList<Material> cleanMaterials = new ArrayList<>();
		if (materials == null) {
			return cleanMaterials;
		}
		for (Material m : materials) {
			Material cleanMaterial = new Material(m.getBotID(), m.getFileName(), null);
			cleanMaterial.setId(m.getId());
			cleanMaterial.setTimestamp(m.getTimestamp());
			cleanMaterials.add(cleanMaterial);
		}
		return cleanMaterials;
	}


	// ====================== Bot material assembly =======================

	// Concatenates a bot's materials into one text block for the Gemini system prompt,
	// each file preceded by its name. Returns "" when the bot has no material.
	private String buildMaterialText(List<Material> materials) {
		if (materials == null || materials.isEmpty()) {
			return "";
		}
		StringBuilder sb = new StringBuilder();
		for (Material m : materials) {
			sb.append("### ").append(m.getFileName()).append("\n")
					.append(m.getContent()).append("\n\n");
		}
		return sb.toString();
	}


	// ================== Push notifications to clients ===================

	// Tells every connected course head for this subject that a new exam is waiting, so
	// their pending list refreshes without them reloading it.
	// Synchronized because it walks the live connection list, which other threads change as
	// clients come and go.
	private synchronized void newExamCreated(String subjectID) {
		Thread[] connections = getClientConnections();
		if (connections == null || subjectID == null) return;
		for (Thread t : connections) {
			if (t instanceof ConnectionToClient) {
				ConnectionToClient conn = (ConnectionToClient) t;
				Object user = conn.getInfo("user");
				if (user instanceof CourseHead) {
					CourseHead courseHead = (CourseHead) user;
					if (subjectID.equals(courseHead.getSubject())) {
						try {
							conn.sendToClient(new Message("NEW_EXAM_PENDING", null));
						} catch (IOException e) {
							System.err.println("Error sending new exam notification: " + e.getMessage());
						}
					}
				}
			}
		}
	}

	// Tells the teachers of a course that a new exam has appeared in it, so their dashboard
	// picks it up on its own.
	private synchronized void newExamCreatedForTeachers(String courseID) {
		notifyTeachersOfCourse(courseID, "NEW_EXAM_IN_COURSE");
	}

	// Sends a command to every connected teacher who teaches the given course. This is the
	// shared worker behind the exam notifications: it walks the open connections and picks
	// out the teachers whose course list contains this course.
	private synchronized void notifyTeachersOfCourse(String courseID, String command) {
		Thread[] connections = getClientConnections();
		if (courseID == null) return;
		for (Thread t : connections) {
			if (t instanceof ConnectionToClient) {
				ConnectionToClient conn = (ConnectionToClient) t;
				Object user = conn.getInfo("user");
				if (user instanceof Teacher) {
					Teacher teacher = (Teacher) user;
					boolean teachesThisCourse = teacher.getCourseList() != null &&
						teacher.getCourseList().stream().anyMatch(c -> courseID.equals(c.getId()));
					if (teachesThisCourse) {
						try {
							conn.sendToClient(new Message(command, null));
						} catch (IOException e) {
							System.err.println("Error notifying teacher: " + e.getMessage());
						}
					}
				}
			}
		}
	}

	// Student-side counterpart of notifyTeachersOfCourse: pushes command to every connected
	// student enrolled in the given course (their Student.courseList is EAGER, so it is safe here).
	// Sends a command with no data to every connected student registered to the course.
	private synchronized void notifyStudentsOfCourse(String courseID, String command) {
		notifyStudentsOfCourse(courseID, command, null);
	}

	// Same push, but carrying a payload - e.g. BOT_UNAVAILABLE needs the botID so an open chat
	// window can tell whether it is the one that must close.
	// Sends a command together with some data to every connected student registered to the
	// course. The version above delegates here with null data.
	private synchronized void notifyStudentsOfCourse(String courseID, String command, Object data) {
		Thread[] connections = getClientConnections();
		if (courseID == null) return;
		for (Thread t : connections) {
			if (t instanceof ConnectionToClient) {
				ConnectionToClient conn = (ConnectionToClient) t;
				Object user = conn.getInfo("user");
				if (user instanceof Student) {
					Student student = (Student) user;
					boolean enrolledInThisCourse = student.getCourseList() != null &&
						student.getCourseList().stream().anyMatch(c -> courseID.equals(c.getId()));
					if (enrolledInThisCourse) {
						try {
							conn.sendToClient(new Message(command, data));
						} catch (IOException e) {
							System.err.println("Error notifying student: " + e.getMessage());
						}
					}
				}
			}
		}
	}

	// Tells any connected principal that the data behind their read-only view has changed,
	// so their screen reloads instead of showing stale figures.
	private synchronized void notifyPrincipal() {
		Thread[] connections = getClientConnections();
		for (Thread t : connections) {
			if (t instanceof ConnectionToClient) {
				ConnectionToClient conn = (ConnectionToClient) t;
				Object user = conn.getInfo("user");
				if (user instanceof Principal) {
					Principal principal = (Principal) user;
					try {
						conn.sendToClient(new Message("UPDATE_PRINCIPAL_SCREEN", null));
					} catch (IOException e) {
						System.err.println("Error notifying teacher: " + e.getMessage());
					}

				}
			}
		}
	}

	// Tells the teachers of every course touched by these submissions that grading has
	// changed. Each course is notified only once, however many submissions it accounts for.
	private synchronized void notifyTeachersOfSolvedExamCourses(List<SolvedExam> solvedExams, String command) {
		if (solvedExams == null) {
			return;
		}

		Set<String> courseIds = new HashSet<>();

		for (SolvedExam solvedExam : solvedExams) {
			if (solvedExam != null &&
					solvedExam.getExamInstance() != null &&
					solvedExam.getExamInstance().getCourseID() != null) {

				courseIds.add(solvedExam.getExamInstance().getCourseID());
			}
		}

		for (String courseId : courseIds) {
			notifyTeachersOfCourse(courseId, command);
		}
	}

	// Tells every connected student that results have changed, so an open results screen
	// picks up a newly released grade on its own.
	private synchronized void StudentResultsUpdated() {
		Thread[] connections = getClientConnections();

		if (connections == null) {
			return;
		}

		for (Thread t : connections) {
			if (t instanceof ConnectionToClient) {
				ConnectionToClient conn = (ConnectionToClient) t;
				Object user = conn.getInfo("user");

				if (user instanceof Student) {
					try {
						conn.sendToClient(new Message("STUDENT_RESULTS_UPDATED"));
					} catch (IOException e) {
						System.err.println("Error notifying student about results update: " + e.getMessage());
					}
				}
			}
		}
	}

}
