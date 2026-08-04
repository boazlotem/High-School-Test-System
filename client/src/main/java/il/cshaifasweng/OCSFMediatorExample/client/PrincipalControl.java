package il.cshaifasweng.OCSFMediatorExample.client;
import il.cshaifasweng.OCSFMediatorExample.entities.*;
import il.cshaifasweng.OCSFMediatorExample.entities.GradeStatistics;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;

import java.io.IOException;
import java.util.*;

public class PrincipalControl
{
    // Singleton pattern - a single principal controller for the whole client runtime.
    private static PrincipalControl instance;
    private Principal loggedInPrincipal;
    private static final int[] BAND_LOWER_BOUNDS = {0, 10, 20, 30, 40, 50, 60, 70, 80, 90};
    private static final String[] BAND_LABELS = {"0-9", "10-19", "20-29", "30-39", "40-49", "50-59", "60-69", "70-79", "80-89", "90-100"};
    private List<Course> coursesList = new ArrayList<>();

    public List<Course> getCoursesList() {
        return coursesList;
    }
    public void setCoursesList(List<Course> coursesList) {
        this.coursesList = coursesList;
    }
    private PrincipalControl()
    {
        if (!EventBus.getDefault().isRegistered(this)) {
            EventBus.getDefault().register(this);
        }
        // Private constructor
    }

    public static PrincipalControl getInstance()
    {
        if (instance == null) {
            instance = new PrincipalControl();
        }
        return instance;
    }

    public void setLoggedInPrincipal(Principal principal)
    {
        this.loggedInPrincipal = principal;
    }

    public Principal getLoggedInPrincipal()
    {
        return this.loggedInPrincipal;
    }

    // The principal has read-only access to all data, so these requests carry no filter.
    public void requestAllQuestions()

    {
        sendRequest(new Message("GET_ALL_QUESTIONS", null));
    }

    public void requestAllCheckedExams()
    {
        sendRequest(new Message("GET_ALL_CHECKED_EXAMS", null));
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
    public void requestReport(String type, Object filterObj)
    {
        Object[] arr = {type, filterObj};
        sendRequest(new Message("GET_REPORT_DATA", arr));
    }

    @Subscribe
    public void onServerDataRespond(Message message)
    {
        if(message.getCommand().equals("DATA"))
        {
            Object[] arr = (Object[]) message.getData();
            Map<String, List<Integer>> gradesByExam = (Map<String, List<Integer>>) arr[0];
            Object filterObj = arr[1];

            ReportResult report = generate(gradesByExam, filterObj);

            if (report != null) {
                EventBus.getDefault().post(new Message("REPORT_RESULT", report));
            } else {
                EventBus.getDefault().post(new Message("SERVER_ERROR", null));
            }
        }
    }

    public ReportResult generate(Map<String, List<Integer>> gradesByExam, Object obj)
    {
        if (gradesByExam == null)
        {
            return null;
        }
        ReportResult result = new ReportResult();
        if(obj instanceof Course)
        {
            String course = (String) ((Course) obj).getId();
            result.setTitle("Grades of course: " + course);
        } else if (obj instanceof Teacher)
        {
            String teacher=(String) ((Teacher)obj).getPersonalName();
            result.setTitle("Grades of teacher: " + teacher);
        }
        else
        {
            String student=(String) ((Student)obj).getPersonalName();
            result.setTitle("Grades of teacher: " + student);
        }

        List<Integer> allGrades = new ArrayList<>();
        for (Map.Entry<String, List<Integer>> entry : gradesByExam.entrySet())
        {
            result.addStats(compute(entry.getValue()));
            result.addLabel("Exam "+entry.getKey());
            allGrades.addAll(entry.getValue());
        }
        result.addStats(compute(allGrades));
        result.addLabel("Overall");
        return result;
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


    public static GradeStatistics compute(List<Integer> grades)
    {
        GradeStatistics stats = new GradeStatistics();
        Map<String, Integer> distribution = emptyDistribution();
        stats.setDistribution(distribution);

        if (grades == null || grades.isEmpty()) {
            stats.setMean(0.0);
            stats.setMedian(0.0);
            stats.setCount(0);
            return stats;
        }

        List<Integer> sorted = new ArrayList<>(grades);
        Collections.sort(sorted);

        int count = sorted.size();
        stats.setCount(count);
        stats.setMean(round2(mean(sorted)));
        stats.setMedian(round2(median(sorted)));

        for (int grade : sorted) {
            String band = bandFor(grade);
            distribution.put(band, distribution.get(band) + 1);
        }

        return stats;
    }

    private static double mean(List<Integer> grades)
    {
        long sum = 0;
        for (int g : grades) {
            sum += g;
        }
        return (double) sum / grades.size();
    }

    // grades must already be sorted ascending.
    private static double median(List<Integer> sorted)
    {
        int n = sorted.size();
        int mid = n / 2;
        if (n % 2 == 1) {
            return sorted.get(mid);
        }
        return (sorted.get(mid - 1) + sorted.get(mid)) / 2.0;
    }

    private static String bandFor(int grade)
    {
        int index = 0;
        for (int i = 0; i < BAND_LOWER_BOUNDS.length; i++) {
            if (grade >= BAND_LOWER_BOUNDS[i]) {
                index = i;
            }
        }
        return BAND_LABELS[index];
    }

    private static Map<String, Integer> emptyDistribution()
    {
        Map<String, Integer> distribution = new LinkedHashMap<>();
        for (String label : BAND_LABELS) {
            distribution.put(label, 0);
        }
        return distribution;
    }

    private static double round2(double value)
    {
        return Math.round(value * 100.0) / 100.0;
    }
}