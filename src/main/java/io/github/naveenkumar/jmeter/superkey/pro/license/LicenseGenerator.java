package io.github.naveenkumar.jmeter.superkey.pro.license;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.LocalDate;
import java.util.Base64;

/**
 * Developer tool to generate a signed `superkey.lic` payload for a customer.
 */
public class LicenseGenerator {

    private static final String PRIVATE_KEY_BASE64 = System.getenv("SUPERKEY_PRIVATE_KEY");

    public static void main(String[] args) throws Exception {
        if (PRIVATE_KEY_BASE64 == null || PRIVATE_KEY_BASE64.isEmpty()) {
            System.err.println("ERROR: Missing SUPERKEY_PRIVATE_KEY environment variable.");
            System.exit(1);
        }

        // Default values
        String name = "NaveenKumar Namachivayam";
        String email = "catch.nkn@gmail.com";
        String tier = "PRO";
        String expires = LocalDate.now().plusYears(1).toString(); // 1 year from today
        String output = "superkey.lic";

        // Parse CLI arguments
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "-n":
                case "--name":
                    if (i + 1 < args.length) name = args[++i];
                    break;
                case "-e":
                case "--email":
                    if (i + 1 < args.length) email = args[++i];
                    break;
                case "-t":
                case "--tier":
                    if (i + 1 < args.length) tier = args[++i];
                    break;
                case "-d":
                case "--expires":
                    if (i + 1 < args.length) expires = args[++i];
                    break;
                case "-o":
                case "--output":
                    if (i + 1 < args.length) output = args[++i];
                    break;
                case "-h":
                case "--help":
                    printHelp();
                    System.exit(0);
                    break;
            }
        }

        // Validate required fields
        if (name == null || name.isEmpty() || email == null || email.isEmpty()) {
            System.err.println("ERROR: Name and email are required.");
            printHelp();
            System.exit(1);
        }

        // The exact payload string format that the plugin will reconstruct and verify
        String payload = String.format("Name=%s\nEmail=%s\nTier=%s\nExpires=%s", name, email, tier, expires);

        // Sign the payload using the Private Key
        String signatureBase64 = sign(payload, PRIVATE_KEY_BASE64);

        String finalLicenseData = "--[SUPERKEY PRO LICENSE]--\n" +
                "Name: " + name + "\n" +
                "Email: " + email + "\n" +
                "Tier: " + tier + "\n" +
                "Expires: " + expires + "\n" +
                "Signature: " + signatureBase64 + "\n";

        Files.write(Paths.get(output), finalLicenseData.getBytes(StandardCharsets.UTF_8));

        System.out.println("=================================================");
        System.out.println("Success! Wrote signed license to '" + output + "'");
        System.out.println("Place this file in JMeter bin/ directory to unlock PRO.");
        System.out.println("=================================================");
    }

    private static void printHelp() {
        System.out.println("LicenseGenerator - Generate SuperKey Pro license keys");
        System.out.println("");
        System.out.println("Usage: java LicenseGenerator [options]");
        System.out.println("");
        System.out.println("Options:");
        System.out.println("  -n, --name <name>       License holder name (required)");
        System.out.println("  -e, --email <email>     License holder email (required)");
        System.out.println("  -t, --tier <tier>       License tier: PRO, TEAM, ENTERPRISE (default: PRO)");
        System.out.println("  -d, --expires <date>    Expiration date YYYY-MM-DD (default: 1 year from today)");
        System.out.println("  -o, --output <file>     Output file path (default: superkey.lic)");
        System.out.println("  -h, --help              Show this help message");
        System.out.println("");
        System.out.println("Environment:");
        System.out.println("  SUPERKEY_PRIVATE_KEY    Base64-encoded RSA private key (required)");
        System.out.println("");
        System.out.println("Examples:");
        System.out.println("  java LicenseGenerator -n \"John Doe\" -e john@example.com");
        System.out.println("  java LicenseGenerator -n \"Jane Doe\" -e jane@example.com -t TEAM -d 2025-12-31");
        System.out.println("  java LicenseGenerator -n \"Acme Corp\" -e admin@acme.com -t ENTERPRISE -o acme.lic");
    }

    private static String sign(String payload, String privateKeyBase64) throws Exception {
        byte[] keyBytes = Base64.getDecoder().decode(privateKeyBase64);
        PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(keyBytes);
        KeyFactory kf = KeyFactory.getInstance("RSA");
        PrivateKey privateKey = kf.generatePrivate(spec);

        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(privateKey);
        signature.update(payload.getBytes(StandardCharsets.UTF_8));

        return Base64.getEncoder().encodeToString(signature.sign());
    }
}
