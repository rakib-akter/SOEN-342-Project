import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Data Mapper for ActivityLogEntry. The database numbers the entries (entryId). Foreign Key Mapping:
// Performs (employeeId), Concerns (patientId, 0..1). Entries are only ever added, never changed.
public class ActivityLogEntryMapper {
    private final Database database;

    public ActivityLogEntryMapper(Database database) {
        this.database = database;
    }

    public void insert(ActivityLogEntry entry, AdministrativeStaff staff) {
        Patient patient = entry.getPatient();
        database.execute("INSERT INTO ActivityLogEntry (employeeId, patientId, timestamp, action) VALUES (?, ?, ?, ?)",
                staff.getEmployeeId(), patient == null ? null : patient.getPatientId(), entry.getTimestamp(),
                entry.getAction());
    }

    public List<ActivityLogEntry> findByStaff(AdministrativeStaff staff, List<Patient> patients) {
        Map<String, Patient> patientsById = new HashMap<>();
        patients.forEach(patient -> patientsById.put(patient.getPatientId(), patient));
        List<ActivityLogEntry> entries = new ArrayList<>();
        database.query("SELECT * FROM ActivityLogEntry WHERE employeeId = ? ORDER BY entryId", row -> entries.add(
                new ActivityLogEntry(LocalDateTime.parse(row.getString("timestamp")), row.getString("action"),
                        patientsById.get(row.getString("patientId")))), staff.getEmployeeId());
        return entries;
    }
}
