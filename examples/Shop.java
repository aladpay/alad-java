// Example shop: a tiny web app that takes payments through Alad, using the
// JDK's built-in HTTP server so it needs nothing beyond the SDK.
//
//   GET  /                 product page with a "Pay" button
//   POST /checkout         creates a hosted checkout and redirects to Alad
//   GET  /success          where Alad sends the payer back
//   POST /webhooks/alad    Alad's callback; re-checks the session before fulfilling
//   GET  /verify?bank=cbe&reference=FT...   verify a transfer reference
//
// Run (from the repo root, Java 17+):
//   mvn -q package -DskipTests && mvn -q dependency:build-classpath -Dmdep.outputFile=cp.txt
//   ALAD_API_KEY=lk_test_... PUBLIC_URL=https://your-tunnel.example \
//     java -cp "target/classes:$(cat cp.txt)" examples/Shop.java

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import et.alad.Alad;
import et.alad.AladException;
import et.alad.Checkout;
import et.alad.CheckoutParams;
import et.alad.VerifyParams;
import et.alad.VerifyResult;
import et.alad.Webhook;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

public class Shop {
    static final String PRODUCT_NAME = "Habesha coffee, 500g";
    static final double PRODUCT_PRICE = 250.0;
    static final ObjectMapper JSON = new ObjectMapper();
    static final Set<String> PAID_ORDERS = ConcurrentHashMap.newKeySet(); // use your database in a real app

    static final String PAGE = String.join("\n",
            "<!doctype html><meta charset=\"utf-8\"><title>Alad example shop</title>",
            "<body style=\"font-family:system-ui;max-width:32rem;margin:4rem auto\">",
            "<h1>%s</h1><p>%.2f ETB</p>",
            "<form method=\"post\" action=\"/checkout\"><button>Pay with Alad</button></form></body>");

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8000"));
        String publicUrl = System.getenv().getOrDefault("PUBLIC_URL", "http://localhost:" + port).replaceAll("/+$", "");
        Alad alad = new Alad(
                System.getenv().getOrDefault("ALAD_API_KEY", "lk_test_replace_me"),
                System.getenv().getOrDefault("ALAD_BASE_URL", Alad.DEFAULT_BASE_URL));

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newCachedThreadPool());

        server.createContext("/", ex -> {
            String path = ex.getRequestURI().getPath();
            if (path.equals("/")) {
                send(ex, 200, "text/html", String.format(PAGE, PRODUCT_NAME, PRODUCT_PRICE));
            } else if (path.equals("/success")) {
                String order = query(ex).getOrDefault("order_id", "").replaceAll("[^A-Za-z0-9_-]", "");
                send(ex, 200, "text/html", "<p>Thanks! Order " + order + " is being confirmed.</p>");
            } else {
                send(ex, 404, "text/plain", "not found");
            }
        });

        server.createContext("/checkout", ex -> {
            try {
                Checkout checkout = alad.createCheckout(CheckoutParams.create()
                        .amount(PRODUCT_PRICE)
                        .items(List.of(Map.of("name", PRODUCT_NAME, "quantity", 1, "price", PRODUCT_PRICE)))
                        .successUrl(publicUrl + "/success")
                        .cancelUrl(publicUrl + "/")
                        .callbackUrl(publicUrl + "/webhooks/alad")
                        .nonce(UUID.randomUUID().toString())); // idempotency key
                ex.getResponseHeaders().add("Location", checkout.payUrl != null ? checkout.payUrl : "/");
                ex.sendResponseHeaders(303, -1);
                ex.close();
            } catch (AladException e) {
                send(ex, 502, "text/plain", "Could not start checkout: " + e.getMessage());
            }
        });

        server.createContext("/webhooks/alad", ex -> {
            try {
                String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                Map<String, Object> event = Webhook.parse(body);
                Object ref = event.getOrDefault("order_id", event.get("sessionId"));
                // Webhooks are unsigned: always re-check with the API before fulfilling.
                Checkout checkout = alad.getCheckout(String.valueOf(ref));
                if (checkout.isPaid() && PAID_ORDERS.add(checkout.orderId)) {
                    System.out.printf("fulfil order %s: %.2f %s%n", checkout.orderId, checkout.amount, checkout.currency);
                }
                json(ex, 200, Map.of("received", true));
            } catch (AladException e) {
                json(ex, 400, Map.of("error", String.valueOf(e.getMessage())));
            }
        });

        server.createContext("/verify", ex -> {
            Map<String, String> q = query(ex);
            VerifyParams params = VerifyParams.create();
            if (q.containsKey("url")) {
                params.url(q.get("url"));
            }
            if (q.containsKey("bank")) {
                params.bank(q.get("bank"));
            }
            if (q.containsKey("reference")) {
                params.reference(q.get("reference"));
            }
            try {
                VerifyResult r = alad.verify(params);
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("valid", r.valid);
                out.put("status", r.status);
                out.put("bank", r.bank);
                out.put("data", r.data);
                json(ex, 200, out);
            } catch (AladException e) {
                json(ex, e.statusCode() == 0 ? 502 : e.statusCode(), Map.of("error", String.valueOf(e.getMessage())));
            }
        });

        server.start();
        System.out.println("Example shop on http://localhost:" + port);
    }

    static Map<String, String> query(HttpExchange ex) {
        Map<String, String> out = new HashMap<>();
        String raw = ex.getRequestURI().getRawQuery();
        if (raw == null) {
            return out;
        }
        for (String pair : raw.split("&")) {
            int i = pair.indexOf('=');
            if (i > 0) {
                out.put(URLDecoder.decode(pair.substring(0, i), StandardCharsets.UTF_8),
                        URLDecoder.decode(pair.substring(i + 1), StandardCharsets.UTF_8));
            }
        }
        return out;
    }

    static void json(HttpExchange ex, int status, Object body) throws IOException {
        send(ex, status, "application/json", JSON.writeValueAsString(body));
    }

    static void send(HttpExchange ex, int status, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", type + "; charset=utf-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
