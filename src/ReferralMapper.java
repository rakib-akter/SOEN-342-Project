import java.util.ArrayList;
import java.util.List;

// Data Mapper for Referral. Identity Field: referralId. Foreign Key Mapping: Refers (patientId).
// Referrals are startup data, so they are only read.
public class ReferralMapper {
    private final Database database;

    public ReferralMapper(Database database) {
        this.database = database;
    }

    public List<Referral> findByPatient(String patientId) {
        List<Referral> referrals = new ArrayList<>();
        database.query("SELECT referralId, type FROM Referral WHERE patientId = ?",
                row -> referrals.add(new Referral(row.getString("referralId"), row.getString("type"))), patientId);
        return referrals;
    }
}
