import java.util.ArrayList;
import java.util.List;

// Data Mapper for ClinicLocation. Identity Field: locationId. Locations are startup data, so they are only read.
public class ClinicLocationMapper {
    private final Database database;

    public ClinicLocationMapper(Database database) {
        this.database = database;
    }

    public List<ClinicLocation> findAll() {
        List<ClinicLocation> locations = new ArrayList<>();
        database.query("SELECT * FROM ClinicLocation", row -> locations.add(new ClinicLocation(
                row.getString("locationId"), row.getString("name"), row.getString("address"))));
        return locations;
    }
}
