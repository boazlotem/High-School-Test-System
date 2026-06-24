package il.cshaifasweng.OCSFMediatorExample.server;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import il.cshaifasweng.OCSFMediatorExample.server.ocsf.AbstractServer;
import il.cshaifasweng.OCSFMediatorExample.server.ocsf.ConnectionToClient;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import il.cshaifasweng.OCSFMediatorExample.server.ocsf.SubscribedClient;

import static java.util.Collections.shuffle;

public class SimpleServer extends AbstractServer
{
	private static ArrayList<SubscribedClient> SubscribersList = new ArrayList<>();

	@Override
	protected void handleMessageFromClient(Object msg, ConnectionToClient client)
	{
		if (msg instanceof Message) {
			Message message = (Message) msg;
			String command = message.getCommand();

			try {
				switch (command) {
					case "LOGIN_REQUEST":
					{
						String[] details = (String[]) message.getData();
						User user = DataManager.verifyLogin(details[0], details[1]);
						if (user != null)
						{
							if(user.getIsLoggedIn()==true)
							{
								client.sendToClient(new Message("ALREADY_LOGGED_IN"));
							}
							else
							{
								// update the user's login status in the database to true (logged in)
								DataManager.updateUserLoginStatus(user.getUserID(), true);
								if (user instanceof Teacher) {
									Teacher safeTeacher = getCleanTeacher((Teacher) user);
									client.sendToClient(new Message("LOGIN_SUCCESS", safeTeacher));
								}
								else if (user instanceof Principal) {
									Principal safePrincipal = getCleanPrincipal((Principal) user);
									client.sendToClient(new Message("LOGIN_SUCCESS", safePrincipal));
								}
								else if (user instanceof CourseHead) {
									CourseHead safeCourseHead = getCleanCourseHead((CourseHead) user);
									client.sendToClient(new Message("LOGIN_SUCCESS", safeCourseHead));
								}
								else if (user instanceof Student) {
									Student safeStudent = (Student) user;
									client.sendToClient(new Message("LOGIN_SUCCESS", safeStudent));
								}
							}

						}
						else {
							client.sendToClient(new Message("LOGIN_FAILED"));
						}
						break;
					}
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
					case "UPDATE_QUESTION":
					{
						Question questionToUpdate = (Question) message.getData();
						// update the question in the database
						boolean success = DataManager.updateQuestion(questionToUpdate);

						if (success)
						{
							client.sendToClient(new Message("UPDATE_SUCCESS"));
						}
						else
						{
							// saving failed, send a failure message back to the client
							client.sendToClient(new Message("UPDATE_FAILED"));
						}
						break;
					}
					// on x clicked
					case "CLIENT_DISCONNECTING":
					{
						int userId = (int) message.getData();
						DataManager.updateUserLoginStatus(userId, false);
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
					case "SAVE_NEW_QUESTION":
					{
						Question newQuestion= (Question) message.getData();
						boolean success = DataManager.saveNewQuestion(newQuestion);
						if(success)
						{
							client.sendToClient(new Message("SAVE_SUCCESS"));
						}
						else
						{
							client.sendToClient(new Message("SAVE_FAILED"));
						}
						break;
					}
					case "SAVE_NEW_EXAM":
					{
						Exam newExam=(Exam)message.getData();
						boolean success = DataManager.saveNewExam(newExam);
						if(success)
						{
							client.sendToClient(new Message("EXAM_SAVE_SUCCESS"));
						}
						else
						{
							client.sendToClient(new Message("EXAM_SAVE_FAILED"));
						}
						break;
					}
					case "GET_EXAMS":
					{
						Object [] arr=(Object[]) message.getData();
						List<Course> courseListExam=(List<Course>) arr[0];
						String status=(String) arr[1];
						if(status==null)
						{
							System.out.println("status is null");
						}
						List<Exam> exams = DataManager.getExams(courseListExam, status);
						if (exams == null) {
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						else
						{
							System.out.println("checkcheck");
							ArrayList<Exam> cleanExams = getCleanExamsList(exams);
							client.sendToClient(new Message("EXAM_LIST", cleanExams));
						}
						break;
					}
					case "GET_ACTIVE_EXAMS":
					{
						List<Course> coursesList= (List<Course>) message.getData();
						List<ActiveExam> activeExams=DataManager.getActiveExams(coursesList);
						if(activeExams==null)
						{
							client.sendToClient(new Message("SERVER_ERROR", null));
						}
						else
						{
							ArrayList<ActiveExam> cleanActiveExams=getCleanActiveExamsList(activeExams);
							client.sendToClient(new Message("ACTIVE_EXAM_LIST", cleanActiveExams));
						}
						break;
					}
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
					case "GET_TOPICS":
					{
						List<String> topicList=DataManager.getTopics((String) message.getData());
						if(topicList== null)
						{
							client.sendToClient(new Message("TOPIC_ERROR"));
						}
						else
							client.sendToClient(new Message("TOPIC_LIST", topicList));
					}
				}
			}
			catch (IOException e)
			{
				e.printStackTrace();
			}
		}

	}

	public SimpleServer(int port) {
		super(port);
		
	}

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

	private CourseHead getCleanCourseHead(CourseHead dbCourseHead)
	{
		CourseHead CleanCourseHead = new CourseHead(
				dbCourseHead.getUserID(),
				dbCourseHead.getUserName(),
				dbCourseHead.getPassword(),
				dbCourseHead.getPersonalName()
		);
		return CleanCourseHead;
	}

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
	private ArrayList<ActiveExam> getCleanActiveExamsList(List<ActiveExam> activeExams)
	{
		ArrayList<ActiveExam> cleanActiveExams=new ArrayList<>();
		for(ActiveExam activeExam : activeExams)
		{
			ActiveExam cleanActiveExam=new ActiveExam(activeExam.getExamNumber(), activeExam.getExam(), activeExam.getRealTime());
			cleanActiveExams.add(cleanActiveExam);
		}
		return cleanActiveExams;
	}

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
			Exam cleanExam=new Exam(exam.getExamID(), exam.getCourseID(), exam.getSubjectID(), exam.getTeacherNotes(), exam.getStudentNotes(), exam.getTeacherName(), exam.getExamTime(), cleanQuestions, cleanPoints);
			cleanExam.setExamStatus(exam.getExamStatus());
			cleanExams.add(cleanExam);
		}
		return cleanExams;
	}

	private Student getCleanStudent(Student dbStudent)
	{
		Student safeStudent = new Student(
				dbStudent.getUserID(),
				dbStudent.getUserName(),
				dbStudent.getPassword(),
				dbStudent.getPersonalName()
		);
		safeStudent.setIsLoggedIn(true);
		return safeStudent;
	}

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
			cleanQuestions.add(cleanQuestion);
		}
		return cleanQuestions;
	}

	public void sendToAllClients(String message)
	{
		try
		{
			for (SubscribedClient subscribedClient : SubscribersList)
			{
				subscribedClient.getClient().sendToClient(message);
			}

		} catch (IOException e1)
		{
			e1.printStackTrace();
		}
	}
}
