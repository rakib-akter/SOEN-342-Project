import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

// Facade controller: receives every system operation and keeps the data in memory.
// The data is loaded from the database at startup, and every change is saved right away (Data Mappers).
public class AppointmentSystem {
    private List<Patient> patients;
    private List<MedicalService> services;
    private List<AvailabilitySlot> slots;
    private List<Appointment> appointments;
    private List<HealthcareProfessional> professionals;
    private List<Specialty> specialties;
    private List<ClinicLocation> locations;
    private AdministrativeStaff staff;
    private CalendarGateway gateway = new ICal4jCalendarGateway(); // Gateway: the only way out to a calendar file
    private Patient currentPatient;
    private MedicalService currentService;
    private AvailabilitySlotMapper slotMapper;
    private AppointmentMapper appointmentMapper;
    private HealthcareProfessionalMapper professionalMapper;
    private SpecialtyMapper specialtyMapper;
    private ActivityLogEntryMapper logMapper;

    // Loads everything from the database. staffId is the logged-in AdministrativeStaff member.
    public AppointmentSystem(Database database, String staffId) {
        slotMapper = new AvailabilitySlotMapper(database);
        appointmentMapper = new AppointmentMapper(database);
        professionalMapper = new HealthcareProfessionalMapper(database);
        specialtyMapper = new SpecialtyMapper(database);
        logMapper = new ActivityLogEntryMapper(database);

        locations = new ClinicLocationMapper(database).findAll();
        specialties = specialtyMapper.findAll();
        List<Resource> resources = new ResourceMapper(database).findAll();
        services = new MedicalServiceMapper(database).findAll(resources);
        professionals = professionalMapper.findAll(specialties, locations);
        List<AdministrativeStaff> staffMembers = new AdministrativeStaffMapper(database).findAll();
        staff = find(staffMembers, s -> s.getEmployeeId().equals(staffId));
        patients = new PatientMapper(database).findAll();
        slots = slotMapper.findAll(professionals, locations);
        appointments = appointmentMapper.findAll(patients, slots, services, staffMembers, resources);
        staff.getActivityLog().addAll(logMapper.findByStaff(staff, patients));
    }

    // CO1
    public List<Patient> findPatient(String insuranceNumber, LocalDate dateOfBirth, String phoneNumber,
                                     String firstName, String lastName) {
        List<Patient> found = new ArrayList<>();
        for (Patient patient : patients) {
            if (patient.matches(insuranceNumber, dateOfBirth, phoneNumber, firstName, lastName)) {
                found.add(patient);
            }
        }
        return found;
    }

    // CO2. Returns the active referrals if the service requires one, or null if the patient or service is unknown.
    public List<Referral> selectMedicalService(String patientId, String serviceId) {
        currentPatient = find(patients, patient -> patient.getPatientId().equals(patientId));
        currentService = find(services, service -> service.getServiceId().equals(serviceId));
        if (currentPatient == null || currentService == null) {
            currentPatient = null;
            currentService = null;
            return null;
        }
        if (currentService.requiresReferral()) {
            return currentPatient.getActiveReferrals();
        }
        return new ArrayList<>();
    }

    public Appointment bookAppointment(String slotId, String referralId) {
        AvailabilitySlot slot = find(slots, s -> s.getSlotId().equals(slotId));
        if (currentPatient == null || currentService == null || slot == null) {
            return null;
        }
        Referral referral = referralId == null ? null : currentPatient.getReferral(referralId);
        if (currentService.requiresReferral() && (referral == null || !referral.isActive())) {
            return null;
        }
        Appointment appointment = slot.book(currentPatient, currentService, referral, staff);
        if (appointment != null) {
            currentPatient.addAppointment(appointment);
            appointments.add(appointment);
            appointmentMapper.insert(appointment);
            slotMapper.update(slot);
            logMapper.insert(staff.logAction("book appointment", currentPatient), staff);
        }
        return appointment;
    }


    // CO18. Returns the cancelled appointment, or null if it is unknown or not BOOKED/CONFIRMED.
    public Appointment cancelAppointment(String appointmentId) {
        Appointment appointment = find(appointments, a -> a.getAppointmentId().equals(appointmentId));
        if (appointment == null || !appointment.cancel()) {
            return null;
        }
        appointmentMapper.update(appointment);
        slotMapper.update(appointment.getSlot());
        logMapper.insert(staff.logAction("cancel appointment", appointment.getPatient()), staff);
        return appointment;
    }

    // CO24. Returns the appointment, or null if it is unknown, not BOOKED/CONFIRMED, or not today.
    public Appointment registerArrival(String appointmentId) {
        Appointment appointment = find(appointments, a -> a.getAppointmentId().equals(appointmentId));
        if (appointment == null || !appointment.registerArrival(staff)) {
            return null;
        }
        appointmentMapper.update(appointment);
        logMapper.insert(staff.logAction("register arrival", appointment.getPatient()), staff);
        return appointment;
    }

    // CO10. Closes an ARRIVED appointment with optional free-text notes. Returns null if that is not possible.
    // The PoC does not record the consultation itself (CO4-CO9), so the appointment is given by its id.
    public Appointment endConsultation(String appointmentId, String additionalNotes) {
        Appointment appointment = find(appointments, a -> a.getAppointmentId().equals(appointmentId));
        if (appointment == null || !appointment.endConsultation(additionalNotes)) {
            return null;
        }
        appointmentMapper.update(appointment);
        logMapper.insert(staff.logAction("record consultation", appointment.getPatient()), staff);
        return appointment;
    }

    public List<AvailabilitySlot> searchAvailability(String professionalId, String specialtyName, String locationId,
                                                     LocalDate fromDate, LocalDate toDate) {
        HealthcareProfessional professional = find(professionals, p -> p.getEmployeeId().equals(professionalId));
        Specialty specialty = find(specialties, s -> s.getName().equalsIgnoreCase(specialtyName));
        ClinicLocation location = find(locations, l -> l.getLocationId().equals(locationId));
        if ((professionalId != null && professional == null) || (specialtyName != null && specialty == null)
                || (locationId != null && location == null)
                || (fromDate != null && toDate != null && fromDate.isAfter(toDate))) {
            return null;
        }
        List<AvailabilitySlot> found = new ArrayList<>();
        for (AvailabilitySlot slot : slots) {
            if (slot.matches(professional, specialty, location, fromDate, toDate)) {
                found.add(slot);
            }
        }
        found.sort(Comparator.comparing(AvailabilitySlot::getDate).thenComparing(AvailabilitySlot::getStartTime));
        return found;
    }


    public String makeAvailability(String professionalId, String locationId, LocalDate fromDate, LocalDate toDate,
                                   Set<DayOfWeek> daysOfWeek, Integer dayOfMonth, LocalTime startTime,
                                   LocalTime endTime, Duration slotLength) {
        HealthcareProfessional professional = find(professionals, p -> p.getEmployeeId().equals(professionalId));
        ClinicLocation location = find(locations, l -> l.getLocationId().equals(locationId));
        if (professional == null || location == null) {
            return "Unknown professional or location.";
        }
        if (!professional.practicesAt(location)) {
            return "The professional does not practise at this location.";
        }
        if (fromDate.isAfter(toDate) || !startTime.isBefore(endTime) || slotLength.isZero() || slotLength.isNegative()) {
            return "Invalid availability parameters.";
        }
        int created = 0;
        int skipped = 0;
        for (LocalDate date = fromDate; !date.isAfter(toDate); date = date.plusDays(1)) {
            if (!matchesPattern(date, daysOfWeek, dayOfMonth)) {
                continue;
            }
            // Stop when the next slot would end after endTime (or wrap past midnight).
            for (LocalTime start = startTime; !start.plus(slotLength).isAfter(endTime)
                    && start.plus(slotLength).isAfter(start); start = start.plus(slotLength)) {
                AvailabilitySlot slot = professional.addSlot(location, date, start, start.plus(slotLength));
                if (slot == null) {
                    skipped++;
                } else {
                    slots.add(slot);
                    slotMapper.insert(slot);
                    created++;
                }
            }
        }
        logMapper.insert(staff.logAction("make availability"), staff);
        return "Created " + created + " slots, skipped " + skipped + " (clash with an existing slot).";
    }

    public String importAvailability(String filePath, String locationId) {
        ClinicLocation location = find(locations, l -> l.getLocationId().equals(locationId));
        if (location == null) {
            return "Unknown location.";
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(Path.of(filePath), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "Could not read " + filePath + ". Nothing was imported.";
        }
        int imported = 0;
        int skipped = 0;
        for (String line : lines.subList(Math.min(1, lines.size()), lines.size())) {
            if (line.isBlank()) {
                continue;
            }
            String[] row = line.split(",", -1);
            LocalDate date;
            LocalTime start;
            LocalTime end;
            try {
                date = LocalDate.parse(row[4].trim());
                start = LocalTime.parse(row[5].trim());
                end = LocalTime.parse(row[6].trim());
            } catch (DateTimeParseException | ArrayIndexOutOfBoundsException e) {
                skipped++;
                continue;
            }
            String firstName = row[0].trim();
            String lastName = row[1].trim();
            HealthcareProfessional professional = find(professionals,
                    p -> p.getFirstName().equalsIgnoreCase(firstName) && p.getLastName().equalsIgnoreCase(lastName));
            if (professional == null) {
                professional = new HealthcareProfessional("P" + (professionals.size() + 1), firstName, lastName, row[2].trim());
                professionals.add(professional);
            }
            for (String name : row[3].split(";")) {
                String specialtyName = name.trim();
                Specialty specialty = find(specialties, s -> s.getName().equalsIgnoreCase(specialtyName));
                if (specialty == null) {
                    specialty = new Specialty(specialtyName);
                    specialties.add(specialty);
                    specialtyMapper.insert(specialty);
                }
                professional.addSpecialty(specialty);
            }
            professional.addLocation(location);
            professionalMapper.save(professional);
            AvailabilitySlot slot = professional.addSlot(location, date, start, end);
            if (slot == null) {
                skipped++;
            } else {
                slots.add(slot);
                slotMapper.insert(slot);
                imported++;
            }
        }
        logMapper.insert(staff.logAction("import availability"), staff);
        return "Imported " + imported + " slots, skipped " + skipped + " rows (malformed or duplicate).";
    }


    // Returns the number of slots written, 0 if there is nothing to export, or -1 if the file cannot be written.
    public int exportAvailability(String filePath) {
        if (slots.isEmpty()) {
            return 0;
        }
        List<String> lines = new ArrayList<>();
        lines.add("First Name,Last Name,Title,Specialty,Date,Start,End");
        for (AvailabilitySlot slot : slots) {
            HealthcareProfessional professional = slot.getProfessional();
            List<String> specialtyNames = new ArrayList<>();
            for (Specialty specialty : professional.getSpecialties()) {
                specialtyNames.add(specialty.getName());
            }
            lines.add(String.join(",", professional.getFirstName(), professional.getLastName(), professional.getTitle(),
                    String.join(";", specialtyNames), slot.getDate().toString(),
                    slot.getStartTime().toString(), slot.getEndTime().toString()));
        }
        try {
            Files.write(Path.of(filePath), lines, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return -1;
        }
        return slots.size();
    }

    // CO23. Writes the matching appointments to an .ics file through the CalendarGateway.
    // Returns the number of appointments written, 0 if there is nothing to export (no file written),
    // -1 if the criteria are invalid, or -2 if the file cannot be written.
    public int exportAppointments(String professionalId, String patientId, String referralType,
                                  LocalDate fromDate, String filePath) {
        int given = (professionalId != null ? 1 : 0) + (patientId != null ? 1 : 0) + (referralType != null ? 1 : 0);
        HealthcareProfessional professional = find(professionals, p -> p.getEmployeeId().equals(professionalId));
        Patient patient = find(patients, p -> p.getPatientId().equals(patientId));
        if (given != 1 || (professionalId != null && professional == null) || (patientId != null && patient == null)) {
            return -1;
        }
        LocalDate from = fromDate == null ? LocalDate.now() : fromDate;
        List<CalendarEvent> events = new ArrayList<>();
        for (Appointment appointment : appointments) {
            if (appointment.isExportable(professional, patient, referralType, from)) {
                events.add(appointment.toCalendarEvent(professional != null));
            }
        }
        if (events.isEmpty()) {
            return 0;
        }
        try {
            gateway.exportEvents(events, filePath);
        } catch (IOException e) {
            return -2;
        }
        return events.size();
    }

    public MedicalService getCurrentService() {
        return currentService;
    }

    public AdministrativeStaff getStaff() {
        return staff;
    }

    public List<MedicalService> getServices() {
        return services;
    }

    // Weekly (days of the week) or monthly (day of the month) repeat pattern.
    private boolean matchesPattern(LocalDate date, Set<DayOfWeek> daysOfWeek, Integer dayOfMonth) {
        return (daysOfWeek != null && daysOfWeek.contains(date.getDayOfWeek()))
                || (dayOfMonth != null && date.getDayOfMonth() == dayOfMonth);
    }

    private static <T> T find(List<T> list, Predicate<T> test) {
        for (T item : list) {
            if (test.test(item)) {
                return item;
            }
        }
        return null;
    }
}