import java.util.ArrayList;
import java.util.List;

// Data Mapper for AdministrativeStaff. Identity Field: employeeId. Single Table Inheritance: a ClinicStaff row
// with staffType ADMINISTRATIVE. Staff are startup data, so they are only read.
public class AdministrativeStaffMapper {
    private final Database database;

    public AdministrativeStaffMapper(Database database) {
        this.database = database;
    }

    public List<AdministrativeStaff> findAll() {
        List<AdministrativeStaff> staffMembers = new ArrayList<>();
        database.query("SELECT * FROM ClinicStaff WHERE staffType = 'ADMINISTRATIVE'", row -> staffMembers.add(
                new AdministrativeStaff(row.getString("employeeId"), row.getString("firstName"),
                        row.getString("lastName"))));
        return staffMembers;
    }
}
