package et.alad;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Client for the Alad payments API — hosted checkout and payment verification
 * for Ethiopian banks and wallets.
 *
 * <pre>{@code
 * Alad alad = new Alad("lk_live_...");
 * Checkout co = alad.createCheckout(
 *     CheckoutParams.create().amount(250).successUrl("https://shop/ok"));
 * // redirect the payer to co.payUrl
 * }</pre>
 */
public final class Alad {

    public static final String VERSION = "0.1.0";
    public static final String DEFAULT_BASE_URL = "https://api.alad.et";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final String apiKey;
    private final String baseUrl;
    private final Transport transport;

    public Alad(String apiKey) {
        this(apiKey, DEFAULT_BASE_URL, new HttpClientTransport());
    }

    public Alad(String apiKey, String baseUrl) {
        this(apiKey, baseUrl, new HttpClientTransport());
    }

    public Alad(String apiKey, String baseUrl, Transport transport) {
        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalArgumentException("apiKey is required");
        }
        this.apiKey = apiKey;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.transport = transport;
    }

    /** Create a hosted checkout session. Direct the payer to {@link Checkout#payUrl}. */
    public Checkout createCheckout(CheckoutParams params) {
        Map<String, Object> env = request("POST", "/api/v1/checkout/session", null, params.toMap());
        Map<String, Object> data = new java.util.LinkedHashMap<>(Maps.object(env, "data"));
        for (String k : new String[] {"order_id", "pay_url"}) {
            if (!data.containsKey(k) && env.containsKey(k)) {
                data.put(k, env.get(k));
            }
        }
        return new Checkout(data);
    }

    /** Fetch a checkout session by its public token or order id. */
    public Checkout getCheckout(String token) {
        Map<String, Object> env = request("GET", "/api/v1/checkouts/" + enc(token), null, null);
        return new Checkout(Maps.object(env, "checkout", "data"));
    }

    /** Cancel an open checkout session. */
    public Checkout cancelCheckout(String token) {
        Map<String, Object> env = request("POST", "/api/v1/checkouts/" + enc(token) + "/cancel", null, null);
        return new Checkout(Maps.object(env, "checkout", "data"));
    }

    /** Submit a payment reference against a session. */
    public Checkout confirmCheckout(String token, ConfirmParams params) {
        Map<String, Object> env =
                request("POST", "/api/v1/checkouts/" + enc(token) + "/confirm", null, params.toMap());
        return new Checkout(Maps.object(env, "checkout", "data"));
    }

    /** Verify a payment at the source. */
    public VerifyResult verify(VerifyParams params) {
        Map<String, Object> env = request("GET", "/api/v2/verify", params.toQuery(), null);
        return new VerifyResult(env);
    }

    /** List supported banks and wallets. */
    public List<Map<String, Object>> listInstitutions() {
        return Maps.list(request("GET", "/api/v1/institutions", null, null), "data");
    }

    /** List public pricing plans. */
    public List<Map<String, Object>> listPlans() {
        return Maps.list(request("GET", "/api/v1/plans", null, null), "data");
    }

    /** Current platform status. */
    public Map<String, Object> getStatus() {
        return request("GET", "/api/v1/status", null, null);
    }

    private Map<String, Object> request(
            String method, String path, Map<String, String> query, Map<String, Object> body) {
        StringBuilder url = new StringBuilder(baseUrl).append(path);
        if (query != null && !query.isEmpty()) {
            StringBuilder qs = new StringBuilder();
            for (Map.Entry<String, String> e : query.entrySet()) {
                if (e.getValue() == null || e.getValue().isEmpty()) {
                    continue;
                }
                if (qs.length() > 0) {
                    qs.append('&');
                }
                qs.append(enc(e.getKey())).append('=').append(enc(e.getValue()));
            }
            if (qs.length() > 0) {
                url.append('?').append(qs);
            }
        }

        Map<String, String> headers = new java.util.LinkedHashMap<>();
        headers.put("Authorization", "Bearer " + apiKey);
        headers.put("Accept", "application/json");
        headers.put("User-Agent", "alad-java/" + VERSION);
        String payload = null;
        if (body != null) {
            headers.put("Content-Type", "application/json");
            try {
                payload = MAPPER.writeValueAsString(body);
            } catch (Exception e) {
                throw new AladException("Failed to encode request body", e);
            }
        }

        Transport.Response res;
        try {
            res = transport.request(method, url.toString(), headers, payload);
        } catch (Exception e) {
            throw new AladException("Network error: " + e.getMessage(), e);
        }

        Map<String, Object> decoded = Map.of();
        if (res.body() != null && !res.body().isEmpty()) {
            try {
                decoded = MAPPER.readValue(res.body(), new TypeReference<Map<String, Object>>() {});
            } catch (Exception e) {
                decoded = Map.of();
            }
        }

        if (res.status() < 200 || res.status() >= 300) {
            String msg = Maps.str(decoded, "msg", "error", "message");
            throw new AladException(msg != null ? msg : "HTTP " + res.status(), res.status(), decoded);
        }
        return decoded;
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    /** HTTP transport abstraction so the client can be tested without real I/O. */
    public interface Transport {
        Response request(String method, String url, Map<String, String> headers, String body) throws Exception;

        /** A raw HTTP response. */
        record Response(int status, String body) {
        }
    }

    /** Default transport backed by {@link java.net.http.HttpClient}. */
    public static final class HttpClientTransport implements Transport {
        private final HttpClient client =
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(30)).build();

        @Override
        public Response request(String method, String url, Map<String, String> headers, String body)
                throws Exception {
            HttpRequest.BodyPublisher publisher =
                    body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body);
            HttpRequest.Builder b =
                    HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).method(method, publisher);
            headers.forEach(b::header);
            HttpResponse<String> res = client.send(b.build(), HttpResponse.BodyHandlers.ofString());
            return new Response(res.statusCode(), res.body());
        }
    }
}
