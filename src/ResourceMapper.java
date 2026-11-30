import java.util.ArrayList;
import java.util.List;

// Data Mapper for Resource. Identity Field: name. Resources are startup data, so they are only read.
public class ResourceMapper {
    private final Database database;

    public ResourceMapper(Database database) {
        this.database = database;
    }

    public List<Resource> findAll() {
        List<Resource> resources = new ArrayList<>();
        database.query("SELECT * FROM Resource", row -> resources.add(
                new Resource(row.getString("name"), ResourceType.valueOf(row.getString("type")))));
        return resources;
    }
}
