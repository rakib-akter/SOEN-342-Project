import java.util.ArrayList;
import java.util.List;

// Data Mapper for Specialty. Identity Field: name.
public class SpecialtyMapper {
    private final Database database;

    public SpecialtyMapper(Database database) {
        this.database = database;
    }

    public void insert(Specialty specialty) {
        database.execute("INSERT INTO Specialty (name) VALUES (?)", specialty.getName());
    }

    public List<Specialty> findAll() {
        List<Specialty> specialties = new ArrayList<>();
        database.query("SELECT name FROM Specialty", row -> specialties.add(new Specialty(row.getString("name"))));
        return specialties;
    }
}
