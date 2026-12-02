package et.alad;

import java.util.Map;

/** A hosted checkout session. */
public final class Checkout {

    public final String orderId;
    public final String token;
    public final String status;
    public final double amount;
    public final String currency;
    public final String paymentMethod;
    public final String paymentReference;
    public final String payUrl;
    public final String expiresAt;
    /** The full decoded response object. */
    public final Map<String, Object> raw;

    Checkout(Map<String, Object> m) {
        this.orderId = orEmpty(Maps.str(m, "order_id", "sessionId", "session_id"));
        this.token = orEmpty(Maps.str(m, "token"));
        this.status = orEmpty(Maps.str(m, "status"));
        this.amount = Maps.num(m, "amount", "totalAmount", "total_amount");
        this.currency = orEmpty(Maps.str(m, "currency"));
        this.paymentMethod = Maps.str(m, "payment_method");
        this.paymentReference = Maps.str(m, "payment_reference");
        this.payUrl = Maps.str(m, "pay_url", "paymentUrl", "payment_url");
        this.expiresAt = Maps.str(m, "expires_at");
        this.raw = m;
    }

    public boolean isPaid() {
        return "paid".equals(status) || "completed".equals(status);
    }

    private static String orEmpty(String s) {
        return s == null ? "" : s;
    }
}
