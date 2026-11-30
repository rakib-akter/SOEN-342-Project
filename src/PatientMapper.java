import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Data Mapper for Patient. Identity Field: patientId. Dependent Mapping: it also reads the patient's insurance
// numbers (Insurance table). Patients are startup data, so they are only read.
public class PatientMapper {
    private final Database database;
    private final ReferralMapper referralMapper;

    public PatientMapper(Database database) {
        this.database = database;
        this.referralMapper = new ReferralMapper(database);
    }

    public List<Patient> findAll() {
        List<Patient> patients = new ArrayList<>();
        database.query("SELECT * FROM Patient", row -> {
            String patientId = row.getString("patientId");
            List<String> insuranceNumbers = new ArrayList<>();
            database.query("SELECT insuranceNumber FROM Insurance WHERE patientId = ?",
                    insurance -> insuranceNumbers.add(insurance.getString("insuranceNumber")), patientId);
            patients.add(new Patient(patientId, row.getString("firstName"), row.getString("lastName"),
                    LocalDate.parse(row.getString("dateOfBirth")), row.getString("phoneNumber"), insuranceNumbers,
                    referralMapper.findByPatient(patientId)));
        });
        return patients;
    }
}
