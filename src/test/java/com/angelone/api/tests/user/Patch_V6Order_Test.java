package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Patch_V6Order_Test {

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

        // STEP 3: Call SSO API with DYNAMIC headers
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
                if (hex.length() == 1) hexString.append('0');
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

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();

        // ✅ Generated directly from YOUR Postman working example
        order.put("orderId", "251204000002669");
        order.put("price", "10600");
        order.put("quantity", "2");
        order.put("variety", "NORMAL");

        return order;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("message", notNullValue())
                .body("data.orderId", equalTo("251204000002669"));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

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
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Test: testEnumValidation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        String[] varieties = {"NORMAL", "STOPLOSS", "ROBO", "SETEXIT"};
        String[] orderTypes = {"MKT", " L", " SL", " SL-M"};
        String[] transactionTypes = {"B", "S"};

        for (String variety : varieties) {
            for (String orderType : orderTypes) {
                for (String txn : transactionTypes) {
                    Map<String, Object> payload = new LinkedHashMap<>();
                    payload.put("orderId", "251204000002669");
                    payload.put("variety", variety);
                    payload.put("orderType", orderType);
                    payload.put("transactionType", txn);
                    payload.put("price", "10600");
                    payload.put("quantity", "2");

                    System.out.println("Payload: " + payload);

                    given()
                            .headers(getAuthHeaders())
                            .contentType(ContentType.JSON)
                            .body(payload)
                            .log().all()
                    .when()
                            .patch("/v6/order")
                    .then()
                            .log().all()
                            .statusCode(anyOf(is(200), is(206)));
                }
            }
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Test: testErrorResponse400 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "invalid-order-id"); // malformed orderId
        payload.put("price", "not-a-number");      // invalid price format
        payload.put("quantity", "-5");             // negative quantity
        payload.put("variety", "NORMAL");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Test: testErrorResponse401or403 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        // Omit Authorization header to simulate missing token
        given()
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Ts", generateTimestamp())
                .header("X-ClientLocalIP", generateClientIP())
                .header("X-ClientPublicIP", generateClientIP())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testInvalidDataTypes() {
        System.out.println("\n=== Test: testInvalidDataTypes ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", 123456789); // should be string
        payload.put("price", 10600);       // should be string
        payload.put("quantity", 2);       // should be string
        payload.put("variety", true);     // should be string enum

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @DataProvider(name = "missingRequiredFields")
    public Object[][] missingRequiredFieldsProvider() {
        return new Object[][]{
                {"orderId"},
                {"variety"}
        };
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "missingRequiredFields")
    public void testMissingRequiredFields(String missingField) {
        System.out.println("\n=== Test: testMissingRequiredFields - missing " + missingField + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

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
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testInvalidEnumValues() {
        System.out.println("\n=== Test: testInvalidEnumValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("variety", "INVALID_VAR");
        payload.put("orderType", "WRONG_TYPE");
        payload.put("productType", "UNKNOWN");
        payload.put("price", "10600");
        payload.put("quantity", "2");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testBoundaryValues() {
        System.out.println("\n=== Test: testBoundaryValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        // Minimum values
        Map<String, Object> minPayload = new LinkedHashMap<>();
        minPayload.put("orderId", "251204000002669");
        minPayload.put("price", "0");
        minPayload.put("quantity", "1");
        minPayload.put("variety", "NORMAL");

        System.out.println("Min Payload: " + minPayload);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(minPayload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        // Maximum reasonable values
        Map<String, Object> maxPayload = new LinkedHashMap<>();
        maxPayload.put("orderId", "251204000002669");
        maxPayload.put("price", "99999999");
        maxPayload.put("quantity", "999999");
        maxPayload.put("variety", "NORMAL");

        System.out.println("Max Payload: " + maxPayload);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(maxPayload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testExtraFields() {
        System.out.println("\n=== Test: testExtraFields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        payload.put("unexpectedField", "unexpectedValue");
        payload.put("anotherOne", 12345);

        System.out.println("Request Payload with extra fields: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testNullValues() {
        System.out.println("\n=== Test: testNullValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", null);
        payload.put("price", null);
        payload.put("quantity", null);
        payload.put("variety", null);

        System.out.println("Payload with nulls: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEmptyStrings() {
        System.out.println("\n=== Test: testEmptyStrings ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "");
        payload.put("price", "");
        payload.put("quantity", "");
        payload.put("variety", "");

        System.out.println("Payload with empty strings: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @DataProvider(name = "enumCombinations")
    public Object[][] enumCombinationsProvider() {
        String[] orderTypes = {"MKT", " L", " SL", " SL-M"};
        String[] transactionTypes = {"B", "S"};
        String[] productTypes = {"CNC", "MIS", "NRML"};
        return new Object[][]{
                {orderTypes[0], transactionTypes[0], productTypes[0]},
                {orderTypes[0], transactionTypes[0], productTypes[1]},
                {orderTypes[0], transactionTypes[0], productTypes[2]},
                {orderTypes[0], transactionTypes[1], productTypes[0]},
                {orderTypes[0], transactionTypes[1], productTypes[1]},
                {orderTypes[0], transactionTypes[1], productTypes[2]},
                {orderTypes[1], transactionTypes[0], productTypes[0]},
                {orderTypes[1], transactionTypes[0], productTypes[1]},
                {orderTypes[1], transactionTypes[0], productTypes[2]},
                {orderTypes[1], transactionTypes[1], productTypes[0]},
                {orderTypes[1], transactionTypes[1], productTypes[1]},
                {orderTypes[1], transactionTypes[1], productTypes[2]},
                {orderTypes[2], transactionTypes[0], productTypes[0]},
                {orderTypes[2], transactionTypes[0], productTypes[1]},
                {orderTypes[2], transactionTypes[0], productTypes[2]},
                {orderTypes[2], transactionTypes[1], productTypes[0]},
                {orderTypes[2], transactionTypes[1], productTypes[1]},
                {orderTypes[2], transactionTypes[1], productTypes[2]},
        };
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "enumCombinations")
    public void testAllEnumCombinations(String orderType, String transactionType, String productType) {
        System.out.println("\n=== Test: testAllEnumCombinations - " + orderType + ", " + transactionType + ", " + productType + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("variety", "NORMAL");
        payload.put("orderType", orderType);
        payload.put("transactionType", transactionType);
        payload.put("productType", productType);
        payload.put("price", "10600");
        payload.put("quantity", "2");

        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testResponseSchema() {
        System.out.println("\n=== Test: testResponseSchema ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("data", notNullValue())
                .body("data.orderId", notNullValue())
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponseSchema() {
        System.out.println("\n=== Test: testErrorResponseSchema ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "invalid");
        payload.put("variety", "NORMAL");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue())
                .body("errorCode", notNullValue())
                .body("data", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testOptionalFieldCombinations() {
        System.out.println("\n=== Test: testOptionalFieldCombinations ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        // No optional fields (already covered by required only test)
        Map<String, Object> onlyRequired = new LinkedHashMap<>();
        onlyRequired.put("orderId", "251204000002669");
        onlyRequired.put("variety", "NORMAL");

        System.out.println("Payload - only required: " + onlyRequired);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(onlyRequired)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        // Some optional fields
        Map<String, Object> someOptional = new LinkedHashMap<>(onlyRequired);
        someOptional.put("price", "10600");
        someOptional.put("quantity", "2");

        System.out.println("Payload - some optional: " + someOptional);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(someOptional)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        // All optional fields (using a subset for brevity)
        Map<String, Object> allOptional = new LinkedHashMap<>(onlyRequired);
        allOptional.put("price", "10600");
        allOptional.put("quantity", "2");
        allOptional.put("orderType", "MKT");
        allOptional.put("productType", "MIS");
        allOptional.put("transactionType", "B");
        allOptional.put("duration", "DAY");

        System.out.println("Payload - all optional: " + allOptional);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(allOptional)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testSpecialCharacters() {
        System.out.println("\n=== Test: testSpecialCharacters ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("variety", "NORMAL");
        payload.put("price", "10@600#");
        payload.put("quantity", "2$");
        payload.put("orderType", "MKT");
        payload.put("productType", "MIS");
        payload.put("transactionType", "B");
        payload.put("duration", "DAY");

        System.out.println("Payload with special chars: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"user", "smoke"})
    public void testVeryLargeValues() {
        System.out.println("\n=== Test: testVeryLargeValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/order");

        String longString = "A".repeat(2000);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("variety", "NORMAL");
        payload.put("price", "99999999999999999999");
        payload.put("quantity", "999999999999");
        payload.put("orderType", longString);
        payload.put("productType", longString);
        payload.put("transactionType", "B");
        payload.put("duration", "DAY");

        System.out.println("Payload with very large values: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v6/order")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }
}