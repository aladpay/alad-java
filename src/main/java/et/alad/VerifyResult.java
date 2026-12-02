package et.alad;

import java.util.Map;

/** The outcome of a payment verification. */
public final class VerifyResult {

    public final boolean valid;
    public final String status;
    public final String bank;
    public final boolean cached;
    public final Map<String, Object> data;
    public final String error;
    public final Map<String, Object> raw;

    VerifyResult(Map<String, Object> m) {
        this.valid = Maps.bool(m, "valid");
        this.status = m.get("status") instanceof String s ? s : "";
        this.bank = Maps.str(m, "bank");
        this.cached = Maps.bool(m, "cached");
        this.data = Maps.object(m, "data");
        this.error = Maps.str(m, "error");
        this.raw = m;
    }
}
