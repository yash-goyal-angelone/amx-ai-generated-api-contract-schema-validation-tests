package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Patch_V5Order_Test {

    private static String accessToken;
    private static final String CLIENT_ID = "J61939018";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://amxuat.internal.angelone.in";
        setupUserAuth();
    }

    private void setupUserAuth() {
        // STEP 1: Generate fetchTokenHashStr
        String apiSecret = System.getProperty("SSOAPISecret");
        String apiKey = System.getProperty("SSOAPIKey");
        if (apiSecret == null || apiSecret.isEmpty() || apiKey == null || apiKey.isEmpty()) {
            throw new RuntimeException("SSOAPISecret and SSOAPIKey must be set");
        }

        String sigString = apiSecret + "|" + CLIENT_ID;
        String fetchTokenHashStr = generateSHA256Hash(sigString);
        System.out.println("✓ Generated auth hash");

        // STEP 2: MANDATORY - Generate dynamic header values (DO NOT HARDCODE)
        String timestamp = String.valueOf(System.currentTimeMillis());
        String clientIP = "192.168.1." + (int) (Math.random() * 255);
        System.out.println("✓ Generated dynamic headers: IP=" + clientIP + ", Timestamp=" + timestamp);

        // STEP 3: Call SSO API with DYNAMIC headers (use timestamp and clientIP variables)
        Response ssoResponse = given()
                .baseUri("https://login-service-uat.angelone.in")
                .queryParam("api-key", apiKey)
                .queryParam("auth-token", fetchTokenHashStr)
                .queryParam("client-id", CLIENT_ID)
                .header("Content-Type", "application/json")
                .header("X-DeviceID", "1234")
                .header("X-ClientLocalIP", clientIP)
                .header("X-ClientPublicIP", clientIP)
                .header("X-MACAddress", "1")
                .header("X-SystemInfo", "1")
                .header("X-AppID", "1")
                .header("X-ProductVersion", "1")
                .header("X-SourceID", "5")
                .header("X-OperatingSystem", "1")
                .header("ApplicationName", "1")
                .header("X-UserType", "1")
                .header("X-Ts", timestamp)
                .when()
                .get("/login/v3/sso")
                .then()
                .statusCode(200)
                .extract()
                .response();

        String nonTradeAccessToken = ssoResponse.path("data.TokenDetails.non_trade_access_token");
        if (nonTradeAccessToken == null || nonTradeAccessToken.isEmpty()) {
            throw new RuntimeException("Failed to get non_trade_access_token from SSO");
        }
        System.out.println("✓ Got SSO token");

        // STEP 4: Login with MPIN to get final access token
        Map<String, Object> loginPayload = new HashMap<>();
        loginPayload.put("requestIDType", "USERID");
        loginPayload.put("requestID", CLIENT_ID);
        loginPayload.put("passOrPIN", "8145");

        Response loginResponse = given()
                .baseUri("https://login-service-uat.angelone.in")
                .header("Authorization", "Bearer " + nonTradeAccessToken)
                .header("X-SourceID", "5")
                .header("X-UserType", "1")
                .header("X-ClientLocalIP", clientIP)
                .header("X-ClientPublicIP", clientIP)
                .header("X-MACAddress", "0")
                .header("X-SystemInfo", "")
                .header("X-Location", "")
                .header("X-AppID", "")
                .header("X-ProductVersion", "")
                .header("X-OperatingSystem", "Ubuntu")
                .header("X-DeviceID", "1234")
                .contentType(ContentType.JSON)
                .body(loginPayload)
                .when()
                .post("/login/v5/loginWithMPIN")
                .then()
                .statusCode(200)
                .extract()
                .response();

        // STEP 5: Extract final access token
        accessToken = loginResponse.path("data.accesstoken");
        if (accessToken == null || accessToken.isEmpty()) {
            throw new RuntimeException("Failed to get access token from login response");
        }
        System.out.println("✓ Access token obtained successfully");
    }

    private static String generateSHA256Hash(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error generating SHA-256 hash", e);
        }
    }

    private String generateTimestamp() {
        return String.valueOf(System.currentTimeMillis());
    }

    private String generateClientIP() {
        return "192.168.1." + (int) (Math.random() * 255);
    }

    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        return headers;
    }

    // -------------------------------------------------------------------------
    // Payload builder (mandatory – do NOT modify)
    // -------------------------------------------------------------------------
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();

        // ✅ Generated directly from YOUR Postman working example
        order.put("orderId", "251204000002669");
        order.put("price", "10600");
        order.put("quantity", "2");
        order.put("variety", "NORMAL");

        return order;
    }

    // -------------------------------------------------------------------------
    // 1. Success contract test (full valid payload)
    // -------------------------------------------------------------------------
    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("message", notNullValue())
                .body("data.orderId", equalTo("251204000002669"));
    }

    // -------------------------------------------------------------------------
    // 2. Minimal required fields only
    // -------------------------------------------------------------------------
    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("variety", "NORMAL");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("message", notNullValue());
    }

    // -------------------------------------------------------------------------
    // 3. Enum validation (valid enum values)
    // -------------------------------------------------------------------------
    @DataProvider(name = "validEnumProvider")
    public Object[][] validEnumProvider() {
        return new Object[][]{
                {"DAY", "bse_cm", "MKT", "CNC", "B"},
                {"IOC", " nse_cm", " L", " MIS", "S"},
                {"GTD", " nse_fo", " SL", " NRML", "B"},
                {"GTC", " mcx_fo", " SL-M", " MARGIN", "S"},
                {"EOS", " cde_fo", " SP", " BO", "B"}
        };
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "validEnumProvider")
    public void testEnumValidation(String duration, String exchangeSegment, String orderType,
                                   String productType, String transactionType) {
        System.out.println("\n=== Test: testEnumValidation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put("duration", duration);
        payload.put("exchangeSegment", exchangeSegment);
        payload.put("orderType", orderType);
        payload.put("productType", productType);
        payload.put("transactionType", transactionType);

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    // -------------------------------------------------------------------------
    // 4. 400 Bad Request – malformed payload
    // -------------------------------------------------------------------------
    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Test: testErrorResponse400 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "INVALID_ORDER_ID"); // malformed orderId
        payload.put("price", "not_a_number");       // invalid price format
        payload.put("quantity", "2");
        payload.put("variety", "NORMAL");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // -------------------------------------------------------------------------
    // 5. Unauthorized – missing/invalid token
    // -------------------------------------------------------------------------
    @Test(groups = {"user", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Test: testErrorResponse401or403 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        // Omit Authorization header
        given()
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Ts", generateTimestamp())
                .header("X-ClientLocalIP", generateClientIP())
                .header("X-ClientPublicIP", generateClientIP())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }

    // -------------------------------------------------------------------------
    // 6. Invalid data types
    // -------------------------------------------------------------------------
    @Test(groups = {"user", "smoke"})
    public void testInvalidDataTypes() {
        System.out.println("\n=== Test: testInvalidDataTypes ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", 123456); // should be string
        payload.put("price", 10600);    // should be string
        payload.put("quantity", 2);     // should be string
        payload.put("variety", "NORMAL");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // -------------------------------------------------------------------------
    // 7. Missing required fields (data driven)
    // -------------------------------------------------------------------------
    @DataProvider(name = "missingRequiredProvider")
    public Object[][] missingRequiredProvider() {
        return new Object[][]{
                {"orderId"},
                {"variety"}
        };
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "missingRequiredProvider")
    public void testMissingRequiredFields(String missingField) {
        System.out.println("\n=== Test: testMissingRequiredFields - missing " + missingField + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        if (!"orderId".equals(missingField)) {
            payload.put("orderId", "251204000002669");
        }
        if (!"variety".equals(missingField)) {
            payload.put("variety", "NORMAL");
        }
        payload.put("price", "10600");
        payload.put("quantity", "2");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // -------------------------------------------------------------------------
    // 8. Invalid enum values
    // -------------------------------------------------------------------------
    @Test(groups = {"user", "smoke"})
    public void testInvalidEnumValues() {
        System.out.println("\n=== Test: testInvalidEnumValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put("duration", "INVALID_DURATION");
        payload.put("orderType", "WRONG_TYPE");
        payload.put("productType", "UNKNOWN");
        payload.put("transactionType", "X");
        payload.put("variety", "WRONG_VAR");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // -------------------------------------------------------------------------
    // 9. Boundary values
    // -------------------------------------------------------------------------
    @Test(groups = {"user", "smoke"})
    public void testBoundaryValues() {
        System.out.println("\n=== Test: testBoundaryValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        // Minimum quantity and price
        Map<String, Object> minPayload = buildValidPayload();
        minPayload.put("quantity", "1");
        minPayload.put("price", "0");

        System.out.println("Min Payload: " + minPayload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(minPayload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        // Maximum reasonable values
        Map<String, Object> maxPayload = buildValidPayload();
        maxPayload.put("quantity", "999999");
        maxPayload.put("price", "99999999");

        System.out.println("Max Payload: " + maxPayload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(maxPayload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    // -------------------------------------------------------------------------
    // 10. Extra unknown fields
    // -------------------------------------------------------------------------
    @Test(groups = {"user", "smoke"})
    public void testExtraFields() {
        System.out.println("\n=== Test: testExtraFields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put("unknownField1", "someValue");
        payload.put("extraInfo", 12345);

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    // -------------------------------------------------------------------------
    // 11. Null values for required fields
    // -------------------------------------------------------------------------
    @Test(groups = {"user", "smoke"})
    public void testNullValues() {
        System.out.println("\n=== Test: testNullValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", null);
        payload.put("variety", null);
        payload.put("price", "10600");
        payload.put("quantity", "2");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // -------------------------------------------------------------------------
    // 12. Empty strings for required fields
    // -------------------------------------------------------------------------
    @Test(groups = {"user", "smoke"})
    public void testEmptyStrings() {
        System.out.println("\n=== Test: testEmptyStrings ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "");
        payload.put("variety", "");
        payload.put("price", "10600");
        payload.put("quantity", "2");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // -------------------------------------------------------------------------
    // 13. All enum combinations (data driven)
    // -------------------------------------------------------------------------
    @DataProvider(name = "enumCombinationProvider")
    public Object[][] enumCombinationProvider() {
        String[] orderTypes = {"MKT", " L", " SL", " SL-M"};
        String[] transactionTypes = {"B", "S"};
        String[] productTypes = {"CNC", "MIS", "NRML"};
        List<Object[]> combos = new ArrayList<>();
        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                for (String pt : productTypes) {
                    combos.add(new Object[]{ot, tt, pt});
                }
            }
        }
        return combos.toArray(new Object[0][]);
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "enumCombinationProvider")
    public void testAllEnumCombinations(String orderType, String transactionType, String productType) {
        System.out.println("\n=== Test: testAllEnumCombinations - " + orderType + "," + transactionType + "," + productType + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put("orderType", orderType);
        payload.put("transactionType", transactionType);
        payload.put("productType", productType);

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    // -------------------------------------------------------------------------
    // 14. Validate success response schema
    // -------------------------------------------------------------------------
    @Test(groups = {"user", "smoke"})
    public void testResponseSchema() {
        System.out.println("\n=== Test: testResponseSchema ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("data", notNullValue())
                .body("data.orderId", equalTo("251204000002669"))
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()));
    }

    // -------------------------------------------------------------------------
    // 15. Validate error response schema
    // -------------------------------------------------------------------------
    @Test(groups = {"user", "smoke"})
    public void testErrorResponseSchema() {
        System.out.println("\n=== Test: testErrorResponseSchema ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", ""); // trigger validation error
        payload.put("variety", "NORMAL");
        payload.put("price", "10600");
        payload.put("quantity", "2");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue())
                .body("errorCode", notNullValue())
                .body("data", anyOf(nullValue(), notNullValue()));
    }

    // -------------------------------------------------------------------------
    // 16. Optional field combinations
    // -------------------------------------------------------------------------
    @Test(groups = {"user", "smoke"})
    public void testOptionalFieldCombinations() {
        System.out.println("\n=== Test: testOptionalFieldCombinations ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        // No optional fields (already covered by required-only test)
        // Some optional fields
        Map<String, Object> payload = buildValidPayload();
        payload.put("duration", "DAY");
        payload.put("orderType", "MKT");
        payload.put("productType", "CNC");
        payload.put("transactionType", "B");

        System.out.println("Request Payload with optional fields: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    // -------------------------------------------------------------------------
    // 17. Special characters in string fields
    // -------------------------------------------------------------------------
    @Test(groups = {"user", "smoke"})
    public void testSpecialCharacters() {
        System.out.println("\n=== Test: testSpecialCharacters ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put("orderId", "251204000002669");
        payload.put("variety", "NORMAL");
        payload.put("price", "10600");
        payload.put("quantity", "2");
        payload.put("orderTag", "特殊字符🚀");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    // -------------------------------------------------------------------------
    // 18. Very large values (stress test)
    // -------------------------------------------------------------------------
    @Test(groups = {"user", "smoke"})
    public void testVeryLargeValues() {
        System.out.println("\n=== Test: testVeryLargeValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        String longString = "A".repeat(2000);
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", "999999999999");
        payload.put("quantity", "999999999");
        payload.put("orderTag", longString);

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }
}