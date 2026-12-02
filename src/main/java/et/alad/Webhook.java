package et.alad;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import java.util.Map;

/**
 * Helpers for the JSON body Alad POSTs to your callback URL.
 *
 * <p>Alad does not yet sign webhooks. Treat the payload as a notification and
 * confirm the authoritative status with {@link Alad#getCheckout} before
 * fulfilling.
 */
public final class Webhook {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private Webhook() {
    }

    public static Map<String, Object> parse(String body) {
        try {
            return MAPPER.readValue(body, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new AladException("Invalid webhook body: " + e.getMessage(), e);
        }
    }

    public static boolean isPaid(Map<String, Object> event) {
        Object status = event.get("status");
        return "paid".equals(status) || "completed".equals(status);
    }
}
