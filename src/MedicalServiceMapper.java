import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Data Mapper for MedicalService. Identity Field: serviceId. Association Table Mapping: Requires.
// Services are startup data, so they are only read.
public class MedicalServiceMapper {
    private final Database database;

    public MedicalServiceMapper(Database database) {
        this.database = database;
    }

    public List<MedicalService> findAll(List<Resource> resources) {
        Map<String, Resource> resourcesByName = new HashMap<>();
        resources.forEach(resource -> resourcesByName.put(resource.getName(), resource));
        List<MedicalService> services = new ArrayList<>();
        database.query("SELECT * FROM MedicalService", row -> {
            String serviceId = row.getString("serviceId");
            List<Resource> required = new ArrayList<>();
            database.query("SELECT resourceName FROM Requires WHERE serviceId = ?",
                    requires -> required.add(resourcesByName.get(requires.getString("resourceName"))), serviceId);
            services.add(new MedicalService(serviceId, row.getString("name"), row.getBoolean("requiresReferral"),
                    required));
        });
        return services;
    }
}
