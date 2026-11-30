import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

// An appointment. It takes its date, time and location from the slot it occupies.
public class Appointment {
    private static int nextId = 1;

    private String appointmentId;
    private AppointmentStatus status;
    private Patient patient;
    private AvailabilitySlot slot;
    private HealthcareProfessional professional;
    private MedicalService service;
    private Referral referral;
    private AdministrativeStaff staff;
    private List<Resource> resources;

    public Appointment(Patient patient, AvailabilitySlot slot, HealthcareProfessional professional,
                       MedicalService service, Referral referral, AdministrativeStaff staff) {
        this("A" + nextId, AppointmentStatus.BOOKED, patient, slot, professional, service, referral, staff,
                service.getResources());
    }

    // Rebuilds a saved appointment when it is loaded. New ids continue after the highest one loaded.
    public Appointment(String appointmentId, AppointmentStatus status, Patient patient, AvailabilitySlot slot,
                       HealthcareProfessional professional, MedicalService service, Referral referral,
                       AdministrativeStaff staff, List<Resource> resources) {
        this.appointmentId = appointmentId;
        nextId = Math.max(nextId, Integer.parseInt(appointmentId.substring(1)) + 1);
        this.status = status;
        this.patient = patient;
        this.slot = slot;
        this.professional = professional;
        this.service = service;
        this.referral = referral;
        this.staff = staff;
        this.resources = resources;
        for (Resource resource : resources) {
            resource.allocate(this);
        }
    }

    // CO18: only a BOOKED or CONFIRMED appointment can be cancelled. Frees its slot.
    public boolean cancel() {
        if (status != AppointmentStatus.BOOKED && status != AppointmentStatus.CONFIRMED) {
            return false;
        }
        status = AppointmentStatus.CANCELLED;
        slot.markAvailable();
        return true;
    }

    // CO23: should this appointment be in the exported calendar? Cancelled and past ones never are.
    // Exactly one of professional, patient or referralType is given.
    public boolean isExportable(HealthcareProfessional professional, Patient patient, String referralType,
                                LocalDate fromDate) {
        if (status == AppointmentStatus.CANCELLED || slot.getDate().isBefore(fromDate)) {
            return false;
        }
        if (professional != null) {
            return this.professional == professional;
        }
        if (patient != null) {
            return this.patient == patient;
        }
        return referral != null && referral.getType().equalsIgnoreCase(referralType);
    }

    // CO23: only the service, time and location leave the clinic (no RAMQ number, insurance or diagnoses).
    // A professional's calendar has no patient names.
    public CalendarEvent toCalendarEvent(boolean forProfessional) {
        String title = forProfessional ? service.getName()
                : service.getName() + " - " + patient.getFirstName() + " " + patient.getLastName();
        ClinicLocation location = slot.getLocation();
        return new CalendarEvent(title, LocalDateTime.of(slot.getDate(), slot.getStartTime()),
                LocalDateTime.of(slot.getDate(), slot.getEndTime()), location.getName() + ", " + location.getAddress());
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public Patient getPatient() {
        return patient;
    }

    public AvailabilitySlot getSlot() {
        return slot;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public MedicalService getService() {
        return service;
    }

    public Referral getReferral() {
        return referral;
    }

    public AdministrativeStaff getStaff() {
        return staff;
    }

    public List<Resource> getResources() {
        return resources;
    }

    public String toString() {
        return appointmentId + " (" + status + ") " + service.getName() + " for "
                + patient.getFirstName() + " " + patient.getLastName() + " with " + professional
                + (referral == null ? "" : ", referral " + referral.getReferralId())
                + (resources.isEmpty() ? "" : ", resources " + resources)
                + ", booked by " + staff + "\n  slot " + slot;
    }
}