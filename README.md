# alad-java

Official Java client for the [Alad](https://alad.et) payments API — hosted
checkout and payment verification for Ethiopian banks and wallets. Java 17+.

```xml
<dependency>
  <groupId>et.alad</groupId>
  <artifactId>alad-java</artifactId>
  <version>0.1.0</version>
</dependency>
```

## Usage

```java
import et.alad.*;

Alad alad = new Alad("lk_live_..."); // your API key

Checkout checkout = alad.createCheckout(
    CheckoutParams.create()
        .amount(250) // ETB
        .successUrl("https://shop.example/success")
        .callbackUrl("https://shop.example/webhooks/alad")
        .customer("Abebe", "0911000000", null));

// Redirect the payer to checkout.payUrl
```

Point at a sandbox: `new Alad(key, "https://sandbox.api.alad.et")`.

## API

| Method | Description |
|---|---|
| `createCheckout(params)` | Create a hosted checkout; redirect to `checkout.payUrl`. |
| `getCheckout(token)` | Fetch a session by token or order id. |
| `cancelCheckout(token)` | Cancel an open session. |
| `confirmCheckout(token, params)` | Submit a payment reference. |
| `verify(params)` | Verify a payment at the source. |
| `listInstitutions()` / `listPlans()` / `getStatus()` | Reference data. |

Non-2xx responses throw `AladException` (`statusCode()`, `body()`).

## Webhooks

```java
Map<String, Object> event = Webhook.parse(requestBody);
if (Webhook.isPaid(event)) {
    // fulfil order event.get("order_id")
}
```

Webhooks are not yet signed — confirm with `getCheckout` before fulfilling.

## Examples

- [`examples/Quickstart.java`](examples/Quickstart.java) — create, fetch and verify.
- [`examples/Shop.java`](examples/Shop.java) — a small web shop on the JDK `HttpServer` with a pay
  button, success page, webhook handler and a `/verify` endpoint.

```bash
mvn -q package -DskipTests && mvn -q dependency:build-classpath -Dmdep.outputFile=cp.txt
ALAD_API_KEY=lk_test_... PUBLIC_URL=https://your-tunnel.example   java -cp "target/classes:$(cat cp.txt)" examples/Shop.java
```

## License

MIT
