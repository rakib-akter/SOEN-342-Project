import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.util.List;

import net.fortuna.ical4j.data.CalendarOutputter;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.property.Location;
import net.fortuna.ical4j.model.property.ProdId;
import net.fortuna.ical4j.model.property.immutable.ImmutableCalScale;
import net.fortuna.ical4j.model.property.immutable.ImmutableVersion;
import net.fortuna.ical4j.util.RandomUidGenerator;

// Gateway implementation: the only class that knows the iCal4j library.
// Writes the events to an iCalendar (.ics) file that calendar apps can import.
public class ICal4jCalendarGateway implements CalendarGateway {
    private final RandomUidGenerator uidGenerator = new RandomUidGenerator();

    @Override
    public void exportEvents(List<CalendarEvent> events, String filePath) throws IOException {
        Calendar calendar = new Calendar();
        calendar.add(new ProdId("-//SOEN 342//Clinic Appointment System//EN"));
        calendar.add(ImmutableVersion.VERSION_2_0);
        calendar.add(ImmutableCalScale.GREGORIAN);
        for (CalendarEvent event : events) {
            VEvent vEvent = new VEvent(event.getStart(), event.getEnd(), event.getTitle());
            vEvent.add(uidGenerator.generateUid()); // every event needs a unique id
            vEvent.add(new Location(event.getLocation()));
            calendar.add(vEvent);
        }
        try (Writer writer = new FileWriter(filePath)) {
            new CalendarOutputter().output(calendar, writer);
        }
    }
}
