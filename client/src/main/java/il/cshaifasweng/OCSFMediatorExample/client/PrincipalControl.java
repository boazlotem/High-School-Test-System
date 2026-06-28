package il.cshaifasweng.OCSFMediatorExample.client;

import il.cshaifasweng.OCSFMediatorExample.entities.Message;
import il.cshaifasweng.OCSFMediatorExample.entities.Principal;
import il.cshaifasweng.OCSFMediatorExample.entities.ReportRequest;

import java.io.IOException;

public class PrincipalControl
{
    // Singleton pattern - a single principal controller for the whole client runtime.
    private static PrincipalControl instance;
    private Principal loggedInPrincipal;

    private PrincipalControl()
    {
        // Private constructor
    }

    public static PrincipalControl getInstance()
    {
        if (instance == null) {
            instance = new PrincipalControl();
        }
        return instance;
    }

    public void setLoggedInPrincipal(Principal principal) {
        this.loggedInPrincipal = principal;
    }

    public Principal getLoggedInPrincipal() {
        return this.loggedInPrincipal;
    }

    // The principal has read-only access to all data, so these requests carry no filter.
    public void requestAllQuestions()
    {
        sendRequest(new Message("GET_ALL_QUESTIONS", null));
    }

    public void requestAllExams()
    {
        sendRequest(new Message("GET_ALL_EXAMS", null));
    }

    public void requestAllCourses()
    {
        sendRequest(new Message("GET_ALL_COURSES", null));
    }

    // Statistics Info: ask the server for the choices that populate the report filter dropdowns.
    public void requestReportFilterOptions()
    {
        sendRequest(new Message("GET_REPORT_FILTER_OPTIONS", null));
    }

    // Statistics Info: ask the server to generate a statistical report from the given request.
    public void requestReport(ReportRequest request)
    {
        sendRequest(new Message("GENERATE_REPORT", request));
    }

    private void sendRequest(Message message)
    {
        if (SimpleClient.getClient() == null) {
            System.err.println("ERROR: SimpleClient.getClient() is NULL!");
            return;
        }
        try {
            SimpleClient.getClient().sendToServer(message);
        } catch (IOException e) {
            System.err.println("Error sending principal request '" + message.getCommand() + "': " + e.getMessage());
        }
    }
}