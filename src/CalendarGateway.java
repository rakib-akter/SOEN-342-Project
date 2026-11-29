import java.io.IOException;
import java.util.List;

// Gateway: the domain's only access to an external calendar format.
// The domain hands it neutral CalendarEvents; the implementation (ICal4jCalendarGateway) knows the library.
public interface CalendarGateway {
    void exportEvents(List<CalendarEvent> events, String filePath) throws IOException;
}
