package et.alad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class AladTest {

    /** Captures the last request and returns a canned response. */
    static final class FakeTransport implements Alad.Transport {
        String method;
        String url;
        Map<String, String> headers;
        String body;
        final int status;
        final String response;

        FakeTransport(int status, String response) {
            this.status = status;
            this.response = response;
        }

        @Override
        public Response request(String method, String url, Map<String, String> headers, String body) {
            this.method = method;
            this.url = url;
            this.headers = headers;
            this.body = body;
            return new Response(status, response);
        }
    }

    @Test
    void createCheckoutMapsFields() {
        FakeTransport t = new FakeTransport(201,
                "{\"success\":true,\"order_id\":\"LK123\",\"pay_url\":\"https://pay.alad.et/LK123\","
                + "\"data\":{\"sessionId\":\"LK123\",\"token\":\"tok_1\",\"paymentUrl\":\"https://pay.alad.et/LK123\","
                + "\"totalAmount\":250,\"currency\":\"ETB\"}}");
        Alad alad = new Alad("lk_test_key", Alad.DEFAULT_BASE_URL, t);

        Checkout co = alad.createCheckout(CheckoutParams.create().amount(250).successUrl("https://x/ok"));

        assertEquals("LK123", co.orderId);
        assertEquals("tok_1", co.token);
        assertEquals("https://pay.alad.et/LK123", co.payUrl);
        assertEquals(250.0, co.amount);
        assertEquals("ETB", co.currency);
        assertEquals("POST", t.method);
        assertEquals("Bearer lk_test_key", t.headers.get("Authorization"));
    }

    @Test
    void verifyMapsResult() {
        FakeTransport t = new FakeTransport(200,
                "{\"valid\":true,\"status\":\"valid\",\"bank\":\"cbe\",\"data\":{\"amount\":100}}");
        Alad alad = new Alad("lk_test_key", Alad.DEFAULT_BASE_URL, t);

        VerifyResult r = alad.verify(VerifyParams.create().bank("cbe").reference("FT123"));

        assertTrue(r.valid);
        assertEquals("valid", r.status);
        assertEquals("cbe", r.bank);
        assertTrue(t.url.contains("/api/v2/verify"));
        assertTrue(t.url.contains("reference=FT123"));
    }

    @Test
    void apiErrorThrows() {
        FakeTransport t = new FakeTransport(401, "{\"error\":true,\"msg\":\"invalid or missing API key\"}");
        Alad alad = new Alad("lk_test_key", Alad.DEFAULT_BASE_URL, t);

        AladException e = assertThrows(AladException.class, alad::listInstitutions);
        assertEquals(401, e.statusCode());
        assertEquals("invalid or missing API key", e.getMessage());
    }

    @Test
    void webhookHelpers() {
        Map<String, Object> event = Webhook.parse("{\"order_id\":\"LK1\",\"status\":\"paid\",\"amount\":250}");
        assertEquals("LK1", event.get("order_id"));
        assertTrue(Webhook.isPaid(event));
    }
}
