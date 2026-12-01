import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Data Mapper for Appointment. Identity Field: appointmentId. Foreign Key Mapping: Occupies (slotId),
// Attends (patientId), Conducts (professionalId), Is-for (serviceId), Results-in (referralId),
// Requests (requestedById). Association Table Mapping: Allocates.
public class AppointmentMapper {
    private final Database database;

    public AppointmentMapper(Database database) {
        this.database = database;
    }

    public void insert(Appointment appointment) {
        Referral referral = appointment.getReferral();
        database.execute("""
                INSERT INTO Appointment (appointmentId, slotId, patientId, professionalId, serviceId, referralId,
                                         requestedById, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)""",
                appointment.getAppointmentId(), appointment.getSlot().getSlotId(),
                appointment.getPatient().getPatientId(), appointment.getSlot().getProfessional().getEmployeeId(),
                appointment.getService().getServiceId(), referral == null ? null : referral.getReferralId(),
                appointment.getStaff().getEmployeeId(), appointment.getStatus());
        for (Resource resource : appointment.getResources()) {
            database.execute("INSERT INTO Allocates VALUES (?, ?)", appointment.getAppointmentId(), resource.getName());
        }
    }

    // After booking, only the status, the arrival (CO24) and the notes (CO10) change.
    public void update(Appointment appointment) {
        AdministrativeStaff arrivalStaff = appointment.getArrivalStaff();
        database.execute("""
                UPDATE Appointment SET status = ?, arrivalTime = ?, arrivalRegisteredById = ?, additionalNotes = ?
                WHERE appointmentId = ?""",
                appointment.getStatus(), appointment.getArrivalTime(),
                arrivalStaff == null ? null : arrivalStaff.getEmployeeId(), appointment.getAdditionalNotes(),
                appointment.getAppointmentId());
    }

    // Also gives every appointment back to its patient, and allocates its resources again.
    public List<Appointment> findAll(List<Patient> patients, List<AvailabilitySlot> slots, List<MedicalService> services,
                                     List<AdministrativeStaff> staffMembers, List<Resource> resources) {
        Map<String, Patient> patientsById = new HashMap<>();
        patients.forEach(patient -> patientsById.put(patient.getPatientId(), patient));
        Map<String, AvailabilitySlot> slotsById = new HashMap<>();
        slots.forEach(slot -> slotsById.put(slot.getSlotId(), slot));
        Map<String, MedicalService> servicesById = new HashMap<>();
        services.forEach(service -> servicesById.put(service.getServiceId(), service));
        Map<String, AdministrativeStaff> staffById = new HashMap<>();
        staffMembers.forEach(staff -> staffById.put(staff.getEmployeeId(), staff));
        Map<String, Resource> resourcesByName = new HashMap<>();
        resources.forEach(resource -> resourcesByName.put(resource.getName(), resource));

        List<Appointment> appointments = new ArrayList<>();
        database.query("SELECT * FROM Appointment", row -> {
            String appointmentId = row.getString("appointmentId");
            Patient patient = patientsById.get(row.getString("patientId"));
            AvailabilitySlot slot = slotsById.get(row.getString("slotId"));
            List<Resource> allocated = new ArrayList<>();
            database.query("SELECT resourceName FROM Allocates WHERE appointmentId = ?",
                    allocates -> allocated.add(resourcesByName.get(allocates.getString("resourceName"))), appointmentId);
            Appointment appointment = new Appointment(appointmentId, AppointmentStatus.valueOf(row.getString("status")),
                    patient, slot, slot.getProfessional(), servicesById.get(row.getString("serviceId")),
                    patient.getReferral(row.getString("referralId")), staffById.get(row.getString("requestedById")),
                    allocated);
            String arrivalTime = row.getString("arrivalTime");
            appointment.restoreVisit(arrivalTime == null ? null : java.time.LocalTime.parse(arrivalTime),
                    staffById.get(row.getString("arrivalRegisteredById")), row.getString("additionalNotes"));
            patient.addAppointment(appointment);
            appointments.add(appointment);
        });
        return appointments;
    }
}