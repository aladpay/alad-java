package et.alad;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Fluent builder for {@link Alad#createCheckout}. */
public final class CheckoutParams {

    private final Map<String, Object> m = new LinkedHashMap<>();

    public static CheckoutParams create() {
        return new CheckoutParams();
    }

    public CheckoutParams amount(double amount) {
        m.put("amount", amount);
        return this;
    }

    public CheckoutParams items(List<Map<String, Object>> items) {
        m.put("items", items);
        return this;
    }

    public CheckoutParams successUrl(String url) {
        m.put("success_url", url);
        return this;
    }

    public CheckoutParams failureUrl(String url) {
        m.put("failure_url", url);
        return this;
    }

    public CheckoutParams cancelUrl(String url) {
        m.put("cancel_url", url);
        return this;
    }

    public CheckoutParams callbackUrl(String url) {
        m.put("callback_url", url);
        return this;
    }

    public CheckoutParams nonce(String nonce) {
        m.put("nonce", nonce);
        return this;
    }

    public CheckoutParams expiresMinutes(int minutes) {
        m.put("expires_minutes", minutes);
        return this;
    }

    public CheckoutParams customer(String name, String phone, String email) {
        if (name != null) {
            m.put("name", name);
        }
        if (phone != null) {
            m.put("phone", phone);
        }
        if (email != null) {
            m.put("email", email);
        }
        return this;
    }

    public CheckoutParams metadata(Map<String, Object> metadata) {
        m.put("metadata", metadata);
        return this;
    }

    public CheckoutParams settlementAccounts(List<Map<String, Object>> accounts) {
        m.put("settlement_accounts", accounts);
        return this;
    }

    Map<String, Object> toMap() {
        return m;
    }
}
