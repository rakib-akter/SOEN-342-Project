import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Data Mapper for HealthcareProfessional. Identity Field: employeeId. Single Table Inheritance: a ClinicStaff row
// with staffType PROFESSIONAL. Association Table Mapping: Practices-in (PracticesIn), Practices-at (PracticesAt).
public class HealthcareProfessionalMapper {
    private final Database database;

    public HealthcareProfessionalMapper(Database database) {
        this.database = database;
    }

    // Saves a new professional, or the new specialties and locations of a saved one (CSV import).
    public void save(HealthcareProfessional professional) {
        String id = professional.getEmployeeId();
        database.execute("""
                INSERT OR IGNORE INTO ClinicStaff (employeeId, staffType, firstName, lastName, title)
                VALUES (?, 'PROFESSIONAL', ?, ?, ?)""",
                id, professional.getFirstName(), professional.getLastName(), professional.getTitle());
        for (Specialty specialty : professional.getSpecialties()) {
            database.execute("INSERT OR IGNORE INTO PracticesIn VALUES (?, ?)", id, specialty.getName());
        }
        for (ClinicLocation location : professional.getLocations()) {
            database.execute("INSERT OR IGNORE INTO PracticesAt VALUES (?, ?)", id, location.getLocationId());
        }
    }

    public List<HealthcareProfessional> findAll(List<Specialty> specialties, List<ClinicLocation> locations) {
        Map<String, Specialty> specialtiesByName = new HashMap<>();
        specialties.forEach(specialty -> specialtiesByName.put(specialty.getName(), specialty));
        Map<String, ClinicLocation> locationsById = new HashMap<>();
        locations.forEach(location -> locationsById.put(location.getLocationId(), location));
        Map<String, HealthcareProfessional> professionals = new LinkedHashMap<>();
        database.query("SELECT * FROM ClinicStaff WHERE staffType = 'PROFESSIONAL'", row -> professionals.put(
                row.getString("employeeId"), new HealthcareProfessional(row.getString("employeeId"),
                        row.getString("firstName"), row.getString("lastName"), row.getString("title"))));
        database.query("SELECT * FROM PracticesIn", row -> professionals.get(row.getString("professionalId"))
                .addSpecialty(specialtiesByName.get(row.getString("specialtyName"))));
        database.query("SELECT * FROM PracticesAt", row -> professionals.get(row.getString("professionalId"))
                .addLocation(locationsById.get(row.getString("locationId"))));
        return new ArrayList<>(professionals.values());
    }
}
