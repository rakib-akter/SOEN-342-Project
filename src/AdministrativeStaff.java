import java.util.ArrayList;
import java.util.List;

public class AdministrativeStaff {
    private String employeeId;
    private String firstName;
    private String lastName;
    private List<ActivityLogEntry> activityLog = new ArrayList<>();

    public AdministrativeStaff(String employeeId, String firstName, String lastName) {
        this.employeeId = employeeId;
        this.firstName = firstName;
        this.lastName = lastName;
    }

    // Creator: the staff member records the activities it performs (Performs). Returns the new entry.
    public ActivityLogEntry logAction(String actionName) {
        return logAction(actionName, null);
    }

    public ActivityLogEntry logAction(String actionName, Patient patient) {
        ActivityLogEntry entry = new ActivityLogEntry(actionName, patient);
        activityLog.add(entry);
        return entry;
    }

    public String getEmployeeId() {
        return employeeId;
    }

    public List<ActivityLogEntry> getActivityLog() {
        return activityLog;
    }

    public String toString() {
        return firstName + " " + lastName + " (" + employeeId + ")";
    }
}