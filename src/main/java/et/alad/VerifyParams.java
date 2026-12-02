package et.alad;

import java.util.LinkedHashMap;
import java.util.Map;

/** Fluent builder for {@link Alad#verify}. Provide a receipt url, or bank + reference. */
public final class VerifyParams {

    private final Map<String, String> q = new LinkedHashMap<>();

    public static VerifyParams create() {
        return new VerifyParams();
    }

    public VerifyParams url(String value) {
        q.put("url", value);
        return this;
    }

    public VerifyParams bank(String value) {
        q.put("bank", value);
        return this;
    }

    public VerifyParams reference(String value) {
        q.put("reference", value);
        return this;
    }

    public VerifyParams phone(String value) {
        q.put("phone", value);
        return this;
    }

    public VerifyParams accountNumber(String value) {
        q.put("account_number", value);
        return this;
    }

    public VerifyParams settlementAccount(String value) {
        q.put("settlement_account", value);
        return this;
    }

    public VerifyParams expectedAmount(double value) {
        q.put("expected_amount", Double.toString(value));
        return this;
    }

    Map<String, String> toQuery() {
        return q;
    }
}
