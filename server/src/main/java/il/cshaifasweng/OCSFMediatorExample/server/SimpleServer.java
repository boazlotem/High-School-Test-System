package il.cshaifasweng.OCSFMediatorExample.server;
import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Question;
import il.cshaifasweng.OCSFMediatorExample.entities.User;
import il.cshaifasweng.OCSFMediatorExample.entities.Warning;
import il.cshaifasweng.OCSFMediatorExample.server.ocsf.AbstractServer;
import il.cshaifasweng.OCSFMediatorExample.server.ocsf.ConnectionToClient;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import il.cshaifasweng.OCSFMediatorExample.server.ocsf.SubscribedClient;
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
							// update the user's login status in the database to true (logged in)
							DataManager.updateUserLoginStatus(user.getUserID(), true);
							client.sendToClient(new Message("LOGIN_SUCCESS", user));
						}
						else {
							client.sendToClient(new Message("LOGIN_FAILED"));
						}
						break;
					}
					case "GET_QUESTIONS":
					{
						List<Question> questions = DataManager.getAllQuestions();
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
							List<Question> questions = DataManager.getAllQuestions();

							if (questions != null)
							{
								// new list of questions to send back to the client
								ArrayList<Question> cleanQuestions = getCleanQuestionsList(questions);
								client.sendToClient(new Message("UPDATE_SUCCESS_WITH_LIST", cleanQuestions));
							}
							else
							{
								// saving was successful but we got no questions back
								// from the database, so we just send a success message without the list
								client.sendToClient(new Message("UPDATE_SUCCESS"));
							}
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
				}
			}
			catch (IOException e)
			{
				e.printStackTrace();
			}
		}
		else
		{
			String msgString = msg.toString();
			if (msgString.startsWith("#warning"))
			{
				String warningMessage = msgString.substring("#warning".length()).trim();
				Warning warning = new Warning(warningMessage);
			}
		}
	}


	public SimpleServer(int port) {
		super(port);
		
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
