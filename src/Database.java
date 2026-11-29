import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

// Opens the SQLite database and creates its tables. The tables follow the System Data Model
// (docs/data-model/data-model.puml). Dates and times are stored as ISO text, booleans as 0/1, enums by name.
public class Database {
    public static final String URL = "jdbc:sqlite:clinic.db";

    private static final String[] SCHEMA = {
        """
        CREATE TABLE IF NOT EXISTS Patient (
            patientId TEXT PRIMARY KEY,
            firstName TEXT NOT NULL,
            lastName TEXT NOT NULL,
            dateOfBirth DATE NOT NULL,
            phoneNumber TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS Insurance (
            insuranceId INTEGER PRIMARY KEY,
            patientId TEXT NOT NULL REFERENCES Patient(patientId),
            insuranceNumber TEXT NOT NULL,
            type TEXT,
            insurerName TEXT
        )""",
        """
        CREATE TABLE IF NOT EXISTS ClinicalRecord (
            recordId TEXT PRIMARY KEY,
            patientId TEXT NOT NULL UNIQUE REFERENCES Patient(patientId)
        )""",
        """
        CREATE TABLE IF NOT EXISTS ClinicStaff (
            employeeId TEXT PRIMARY KEY,
            staffType TEXT NOT NULL,
            firstName TEXT NOT NULL,
            lastName TEXT NOT NULL,
            licenseNumber TEXT,
            title TEXT,
            profession TEXT
        )""",
        """
        CREATE TABLE IF NOT EXISTS Specialty (
            name TEXT PRIMARY KEY
        )""",
        """
        CREATE TABLE IF NOT EXISTS ClinicLocation (
            locationId TEXT PRIMARY KEY,
            name TEXT NOT NULL,
            address TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS PracticesIn (
            professionalId TEXT NOT NULL REFERENCES ClinicStaff(employeeId),
            specialtyName TEXT NOT NULL REFERENCES Specialty(name),
            PRIMARY KEY (professionalId, specialtyName)
        )""",
        """
        CREATE TABLE IF NOT EXISTS PracticesAt (
            professionalId TEXT NOT NULL REFERENCES ClinicStaff(employeeId),
            locationId TEXT NOT NULL REFERENCES ClinicLocation(locationId),
            PRIMARY KEY (professionalId, locationId)
        )""",
        """
        CREATE TABLE IF NOT EXISTS AvailabilitySlot (
            slotId TEXT PRIMARY KEY,
            professionalId TEXT NOT NULL REFERENCES ClinicStaff(employeeId),
            locationId TEXT NOT NULL REFERENCES ClinicLocation(locationId),
            date DATE NOT NULL,
            startTime TIME NOT NULL,
            endTime TIME NOT NULL,
            status TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS ActivityLogEntry (
            entryId INTEGER PRIMARY KEY,
            employeeId TEXT REFERENCES ClinicStaff(employeeId),
            patientId TEXT REFERENCES Patient(patientId),
            timestamp DATETIME NOT NULL,
            action TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS MedicalService (
            serviceId TEXT PRIMARY KEY,
            name TEXT NOT NULL,
            requiresReferral BOOLEAN NOT NULL,
            isInsured BOOLEAN,
            fee DECIMAL
        )""",
        """
        CREATE TABLE IF NOT EXISTS Appointment (
            appointmentId TEXT PRIMARY KEY,
            slotId TEXT NOT NULL REFERENCES AvailabilitySlot(slotId),
            patientId TEXT NOT NULL REFERENCES Patient(patientId),
            professionalId TEXT NOT NULL REFERENCES ClinicStaff(employeeId),
            serviceId TEXT NOT NULL REFERENCES MedicalService(serviceId),
            referralId TEXT REFERENCES Referral(referralId),
            requestedById TEXT REFERENCES ClinicStaff(employeeId),
            arrivalRegisteredById TEXT REFERENCES ClinicStaff(employeeId),
            followUpOfConsultationId TEXT REFERENCES Consultation(consultationId),
            status TEXT NOT NULL,
            arrivalTime TIME,
            additionalNotes TEXT
        )""",
        """
        CREATE TABLE IF NOT EXISTS Resource (
            name TEXT PRIMARY KEY,
            type TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS Requires (
            serviceId TEXT NOT NULL REFERENCES MedicalService(serviceId),
            resourceName TEXT NOT NULL REFERENCES Resource(name),
            PRIMARY KEY (serviceId, resourceName)
        )""",
        """
        CREATE TABLE IF NOT EXISTS Allocates (
            appointmentId TEXT NOT NULL REFERENCES Appointment(appointmentId),
            resourceName TEXT NOT NULL REFERENCES Resource(name),
            PRIMARY KEY (appointmentId, resourceName)
        )""",
        """
        CREATE TABLE IF NOT EXISTS WaitlistEntry (
            entryId TEXT PRIMARY KEY,
            patientId TEXT NOT NULL REFERENCES Patient(patientId),
            professionalId TEXT REFERENCES ClinicStaff(employeeId),
            specialtyName TEXT REFERENCES Specialty(name),
            priority INTEGER NOT NULL,
            dateRangeStart DATE,
            dateRangeEnd DATE,
            status TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS ExternalPhysician (
            physicianId TEXT PRIMARY KEY,
            firstName TEXT NOT NULL,
            lastName TEXT NOT NULL,
            licenseNumber TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS Referral (
            referralId TEXT PRIMARY KEY,
            patientId TEXT NOT NULL REFERENCES Patient(patientId),
            issuedByProfessionalId TEXT REFERENCES ClinicStaff(employeeId),
            issuedByPhysicianId TEXT REFERENCES ExternalPhysician(physicianId),
            requestedSpecialtyName TEXT REFERENCES Specialty(name),
            requestedProfessionalId TEXT REFERENCES ClinicStaff(employeeId),
            type TEXT NOT NULL,
            clinicalReason TEXT,
            priority TEXT,
            status TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS Consultation (
            consultationId TEXT PRIMARY KEY,
            appointmentId TEXT NOT NULL UNIQUE REFERENCES Appointment(appointmentId),
            recordId TEXT NOT NULL REFERENCES ClinicalRecord(recordId),
            observations TEXT NOT NULL,
            diagnoses TEXT NOT NULL,
            treatmentRecommendations TEXT NOT NULL,
            followUpRequirements TEXT
        )"""
    };

    private Connection connection;

    // Opens the database at url (for example Database.URL), turns foreign keys on and creates any missing table.
    public Database(String url) throws SQLException {
        connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON"); // SQLite ignores foreign keys unless this is on
            for (String createTable : SCHEMA) {
                statement.execute(createTable);
            }
        }
    }

    public Connection getConnection() {
        return connection;
    }

    public void close() throws SQLException {
        connection.close();
    }
}
