// Minimal end-to-end example for the Alad Java SDK.
//
// Run (from the repo root, Java 17+):
//   mvn -q package -DskipTests && mvn -q dependency:build-classpath -Dmdep.outputFile=cp.txt
//   ALAD_API_KEY=lk_live_... java -cp "target/classes:$(cat cp.txt)" examples/Quickstart.java

import et.alad.Alad;
import et.alad.Checkout;
import et.alad.CheckoutParams;
import et.alad.VerifyParams;
import et.alad.VerifyResult;

public class Quickstart {
    public static void main(String[] args) {
        String key = System.getenv().getOrDefault("ALAD_API_KEY", "lk_live_...");
        Alad alad = new Alad(key);

        // 1. Create a hosted checkout and send the payer to payUrl.
        Checkout checkout = alad.createCheckout(CheckoutParams.create()
                .amount(250) // ETB
                .successUrl("https://shop.example/success")
                .callbackUrl("https://shop.example/webhooks/alad")
                .customer("Abebe", "0911000000", null));
        System.out.println("Pay URL: " + checkout.payUrl);
        System.out.println("Order: " + checkout.orderId + " status: " + checkout.status);

        // 2. Later, confirm status (poll or from your webhook).
        Checkout latest = alad.getCheckout(checkout.token);
        System.out.println("Latest status: " + latest.status + " paid: " + latest.isPaid());

        // 3. Verify a bank reference directly.
        VerifyResult result = alad.verify(VerifyParams.create().bank("cbe").reference("FT25ABC123"));
        System.out.println("Verify: " + result.status + " valid: " + result.valid);
    }
}
