import java.time.LocalDateTime;

// A calendar entry built by an Appointment for export (CO23). It only holds what may leave the clinic:
// no RAMQ number, insurance or clinical data.
public class CalendarEvent {
    private String title;
    private LocalDateTime start;
    private LocalDateTime end;
    private String location;

    public CalendarEvent(String title, LocalDateTime start, LocalDateTime end, String location) {
        this.title = title;
        this.start = start;
        this.end = end;
        this.location = location;
    }

    public String getTitle() {
        return title;
    }

    public LocalDateTime getStart() {
        return start;
    }

    public LocalDateTime getEnd() {
        return end;
    }

    public String getLocation() {
        return location;
    }
}
