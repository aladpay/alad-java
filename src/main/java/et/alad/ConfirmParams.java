package et.alad;

import java.util.LinkedHashMap;
import java.util.Map;

/** Fluent builder for {@link Alad#confirmCheckout}. */
public final class ConfirmParams {

    private final Map<String, Object> m = new LinkedHashMap<>();

    public static ConfirmParams create() {
        return new ConfirmParams();
    }

    public ConfirmParams paymentMethod(String value) {
        m.put("payment_method", value);
        return this;
    }

    public ConfirmParams paymentReference(String value) {
        m.put("payment_reference", value);
        return this;
    }

    public ConfirmParams phone(String value) {
        m.put("phone", value);
        return this;
    }

    public ConfirmParams accountNumber(String value) {
        m.put("account_number", value);
        return this;
    }

    Map<String, Object> toMap() {
        return m;
    }
}
