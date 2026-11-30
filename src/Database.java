import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

// Opens the SQLite database, creates its tables and runs the SQL of the Data Mappers. The tables follow the
// System Data Model (docs/data-model/data-model.puml). Dates and times are stored as ISO text, booleans as 0/1,
// enums by name.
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

    // Loaded when the system starts (use-case assumption 21). Written once, into a new database.
    // The referral has an issuer (C2) and a requested specialty (C3).
    private static final String[] STARTUP_DATA = {
        """
        INSERT INTO ClinicLocation VALUES
            ('L1', 'Downtown Clinic', '1000 Sainte-Catherine St W, Montreal'),
            ('L2', 'Laval Clinic', '500 Saint-Martin Blvd, Laval')""",
        """
        INSERT INTO Patient VALUES
            ('PT1', 'Émilie', 'Lavoie', '1999-01-01', '514-555-0101'),
            ('PT2', 'Olivier', 'Côté', '1985-06-15', '514-555-0102'),
            ('PT3', 'Fatima', 'Benali', '1990-03-22', '438-555-0103'),
            ('PT4', 'Thomas', 'Girard', '1992-08-24', '514-555-0104')""",
        """
        INSERT INTO Insurance (patientId, insuranceNumber, type) VALUES
            ('PT1', 'LAVE99010101', 'RAMQ'), ('PT2', 'COTO85061502', 'RAMQ'), ('PT4', 'GIRT92082403', 'RAMQ')""",
        "INSERT INTO Specialty VALUES ('Cardiology')",
        "INSERT INTO ExternalPhysician VALUES ('X1', 'Marc', 'Tremblay', '1-23456')",
        """
        INSERT INTO Referral (referralId, patientId, issuedByPhysicianId, requestedSpecialtyName, type, status)
        VALUES ('R1', 'PT2', 'X1', 'Cardiology', 'Cardiology', 'PENDING')""",
        // Nurse is a role, not a specific person.
        "INSERT INTO Resource VALUES ('Exam room 1', 'ROOM'), ('ECG machine', 'EQUIPMENT'), ('Nurse', 'ROLE')",
        """
        INSERT INTO MedicalService (serviceId, name, requiresReferral) VALUES
            ('MS1', 'General consultation', 0),
            ('MS2', 'Cardiology consultation', 1),
            ('MS3', 'Dermatology consultation', 1)""",
        """
        INSERT INTO Requires VALUES
            ('MS2', 'Exam room 1'), ('MS2', 'ECG machine'), ('MS2', 'Nurse'), ('MS3', 'Exam room 1')""",
        "INSERT INTO ClinicStaff (employeeId, staffType, firstName, lastName) VALUES ('E1', 'ADMINISTRATIVE', 'Julie', 'Martin')"
    };

    private Connection connection;

    // Opens the database at url (for example Database.URL), turns foreign keys on, creates any missing table
    // and, if the database is new, writes the startup data.
    public Database(String url) throws SQLException {
        connection = DriverManager.getConnection(url);
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON"); // SQLite ignores foreign keys unless this is on
            for (String createTable : SCHEMA) {
                statement.execute(createTable);
            }
            if (statement.executeQuery("SELECT COUNT(*) FROM ClinicLocation").getInt(1) == 0) {
                connection.setAutoCommit(false); // all or nothing
                for (String insert : STARTUP_DATA) {
                    statement.execute(insert);
                }
                connection.commit();
                connection.setAutoCommit(true);
            }
        }
    }

    // Reads one row of a query result (used by the Data Mappers).
    public interface RowReader {
        void read(ResultSet row) throws SQLException;
    }

    // Runs an INSERT or UPDATE. The values fill the ? in order.
    public void execute(String sql, Object... values) {
        try (PreparedStatement statement = prepare(sql, values)) {
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    // Runs a SELECT and hands every row to reader. The values fill the ? in order.
    public void query(String sql, RowReader reader, Object... values) {
        try (PreparedStatement statement = prepare(sql, values); ResultSet row = statement.executeQuery()) {
            while (row.next()) {
                reader.read(row);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Database error: " + e.getMessage(), e);
        }
    }

    // Booleans become 0/1; dates, times and enums become text (toString gives ISO dates and enum names).
    private PreparedStatement prepare(String sql, Object... values) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        for (int i = 0; i < values.length; i++) {
            Object value = values[i];
            if (value instanceof Boolean flag) {
                value = flag ? 1 : 0;
            } else if (value != null && !(value instanceof String) && !(value instanceof Number)) {
                value = value.toString();
            }
            statement.setObject(i + 1, value);
        }
        return statement;
    }

    public Connection getConnection() {
        return connection;
    }

    public void close() throws SQLException {
        connection.close();
    }
}
