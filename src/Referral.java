// A referral for a patient. A new referral is PENDING (CO12), and it is active while PENDING.
// type is free text (for example "Cardiology"), used to choose which appointments to export to a calendar.
public class Referral {
    private String referralId;
    private String type;
    private ReferralStatus status;

    public Referral(String referralId, String type) {
        this.referralId = referralId;
        this.type = type;
        this.status = ReferralStatus.PENDING;
    }

    public String getReferralId() {
        return referralId;
    }

    public String getType() {
        return type;
    }

    public ReferralStatus getStatus() {
        return status;
    }

    public boolean isActive() {
        return status == ReferralStatus.PENDING;
    }
}
