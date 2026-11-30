import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Data Mapper for AvailabilitySlot. Identity Field: slotId. Foreign Key Mapping: Offers (professionalId),
// Held-at (locationId).
public class AvailabilitySlotMapper {
    private final Database database;

    public AvailabilitySlotMapper(Database database) {
        this.database = database;
    }

    public void insert(AvailabilitySlot slot) {
        database.execute("""
                INSERT INTO AvailabilitySlot (slotId, professionalId, locationId, date, startTime, endTime, status)
                VALUES (?, ?, ?, ?, ?, ?, ?)""",
                slot.getSlotId(), slot.getProfessional().getEmployeeId(), slot.getLocation().getLocationId(),
                slot.getDate(), slot.getStartTime(), slot.getEndTime(), slot.getStatus());
    }

    // Only the status changes: BOOKED, or AVAILABLE again after a cancellation.
    public void update(AvailabilitySlot slot) {
        database.execute("UPDATE AvailabilitySlot SET status = ? WHERE slotId = ?", slot.getStatus(), slot.getSlotId());
    }

    // Also gives every slot back to its professional (Offers).
    public List<AvailabilitySlot> findAll(List<HealthcareProfessional> professionals, List<ClinicLocation> locations) {
        Map<String, HealthcareProfessional> professionalsById = new HashMap<>();
        professionals.forEach(professional -> professionalsById.put(professional.getEmployeeId(), professional));
        Map<String, ClinicLocation> locationsById = new HashMap<>();
        locations.forEach(location -> locationsById.put(location.getLocationId(), location));
        List<AvailabilitySlot> slots = new ArrayList<>();
        database.query("SELECT * FROM AvailabilitySlot", row -> {
            HealthcareProfessional professional = professionalsById.get(row.getString("professionalId"));
            AvailabilitySlot slot = new AvailabilitySlot(row.getString("slotId"),
                    LocalDate.parse(row.getString("date")), LocalTime.parse(row.getString("startTime")),
                    LocalTime.parse(row.getString("endTime")), SlotStatus.valueOf(row.getString("status")),
                    professional, locationsById.get(row.getString("locationId")));
            professional.addSlot(slot);
            slots.add(slot);
        });
        return slots;
    }
}
