import java.time.LocalDateTime;

// One recorded activity, for accountability. Concerns a patient (0..1).
public class ActivityLogEntry {
    private LocalDateTime timestamp;
    private String action;
    private Patient patient;

    public ActivityLogEntry(String actionName, Patient patient) {
        this(LocalDateTime.now(), actionName, patient);
    }

    // Rebuilds a saved entry when it is loaded.
    public ActivityLogEntry(LocalDateTime timestamp, String actionName, Patient patient) {
        this.timestamp = timestamp;
        this.action = actionName;
        this.patient = patient;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getAction() {
        return action;
    }

    public Patient getPatient() {
        return patient;
    }

    public String toString() {
        return timestamp.withNano(0) + "  " + action
                + (patient == null ? "" : "  (patient " + patient.getPatientId() + ")");
    }
}