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

    // 🔴🔴🔴 COPY THIS EXACT CODE - DO NOT MODIFY ANYTHING! 🔴🔴🔴
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();

        // ✅ Generated directly from YOUR Postman working example
        order.put("orderId", "251204000002669");
        order.put("price", "10600");
        order.put("quantity", "2");

        return order;
    }

    // --------------------------- Test Cases --------------------------------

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
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("message", notNullValue())
                .body("data.orderId", equalTo("251204000002669"));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669"); // only required field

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
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("data.orderId", equalTo("251204000002669"));
    }

    // ---------- Enum Validations ----------
    @DataProvider(name = "orderTypeValid")
    public Object[][] orderTypeValidProvider() {
        return new Object[][]{
                {"MKT"},
                {" L"},
                {" SL"},
                {" SL-M"},
                {" SP"},
                {" 2L"},
                {" 3L"},
                {"OCO_MARKET"},
                {"OCO_LIMIT"}
        };
    }

    @Test(dataProvider = "orderTypeValid", groups = {"user", "smoke"})
    public void testEnumOrderTypeValid(String orderType) {
        System.out.println("\n=== Test: testEnumOrderTypeValid - " + orderType + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("orderType", orderType);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    @DataProvider(name = "productTypeValid")
    public Object[][] productTypeValidProvider() {
        return new Object[][]{
                {"CNC"},
                {" NRML"},
                {" MARGIN"},
                {" MIS"},
                {" BO"},
                {" ARB"},
                {" CO"}
        };
    }

    @Test(dataProvider = "productTypeValid", groups = {"user", "smoke"})
    public void testEnumProductTypeValid(String productType) {
        System.out.println("\n=== Test: testEnumProductTypeValid - " + productType + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("productType", productType);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    @DataProvider(name = "transactionTypeValid")
    public Object[][] transactionTypeValidProvider() {
        return new Object[][]{
                {"B"},
                {"S"}
        };
    }

    @Test(dataProvider = "transactionTypeValid", groups = {"user", "smoke"})
    public void testEnumTransactionTypeValid(String transactionType) {
        System.out.println("\n=== Test: testEnumTransactionTypeValid - " + transactionType + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("transactionType", transactionType);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    @DataProvider(name = "varietyValid")
    public Object[][] varietyValidProvider() {
        return new Object[][]{
                {"NORMAL"},
                {"STOPLOSS"},
                {"ROBO"},
                {"SETEXIT"}
        };
    }

    @Test(dataProvider = "varietyValid", groups = {"user", "smoke"})
    public void testEnumVarietyValid(String variety) {
        System.out.println("\n=== Test: testEnumVarietyValid - " + variety + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("variety", variety);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    @DataProvider(name = "durationValid")
    public Object[][] durationValidProvider() {
        return new Object[][]{
                {"DAY"},
                {"IOC"},
                {"GTD"},
                {"GTC"},
                {"EOS"}
        };
    }

    @Test(dataProvider = "durationValid", groups = {"user", "smoke"})
    public void testEnumDurationValid(String duration) {
        System.out.println("\n=== Test: testEnumDurationValid - " + duration + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("duration", duration);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    @DataProvider(name = "exchangeSegmentValid")
    public Object[][] exchangeSegmentValidProvider() {
        return new Object[][]{
                {"bse_cm"},
                {" nse_cm"},
                {" nse_fo"},
                {" mcx_fo"},
                {" cde_fo"},
                {" ncx_fo"},
                {" bse_fo"},
                {" nse_com"}
        };
    }

    @Test(dataProvider = "exchangeSegmentValid", groups = {"user", "smoke"})
    public void testEnumExchangeSegmentValid(String exchangeSegment) {
        System.out.println("\n=== Test: testEnumExchangeSegmentValid - " + exchangeSegment + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("exchangeSegment", exchangeSegment);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    // ---------- Invalid Enum Values ----------
    @DataProvider(name = "invalidEnumValues")
    public Object[][] invalidEnumProvider() {
        return new Object[][]{
                {"orderType", "INVALID"},
                {"productType", "UNKNOWN"},
                {"transactionType", "X"},
                {"variety", "WRONG"},
                {"duration", "FOO"},
                {"exchangeSegment", "bad_segment"}
        };
    }

    @Test(dataProvider = "invalidEnumValues", groups = {"user", "smoke"})
    public void testInvalidEnumValues(String field, String invalidValue) {
        System.out.println("\n=== Test: testInvalidEnumValues - " + field + "=" + invalidValue + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put(field, invalidValue);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ---------- Missing Required Field ----------
    @Test(groups = {"user", "smoke"})
    public void testMissingRequiredFieldOrderId() {
        System.out.println("\n=== Test: testMissingRequiredFieldOrderId ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("price", "10600");
        payload.put("quantity", "2");
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ---------- Invalid Data Types ----------
    @Test(groups = {"user", "smoke"})
    public void testInvalidDataTypes() {
        System.out.println("\n=== Test: testInvalidDataTypes ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("price", 10600); // should be string
        payload.put("quantity", 2);  // should be string
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ---------- Unauthorized Access ----------
    @Test(groups = {"user", "smoke"})
    public void testUnauthorizedAccess() {
        System.out.println("\n=== Test: testUnauthorizedAccess ===");
        Map<String, Object> payload = buildValidPayload();
        System.out.println("Payload: " + payload);

        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer invalidtoken");

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }

    // ---------- Boundary Values ----------
    @Test(groups = {"user", "smoke"})
    public void testBoundaryValues() {
        System.out.println("\n=== Test: testBoundaryValues ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("price", "0"); // minimum price
        payload.put("quantity", "1"); // minimum quantity
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    // ---------- Extra Unknown Fields ----------
    @Test(groups = {"user", "smoke"})
    public void testExtraFields() {
        System.out.println("\n=== Test: testExtraFields ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("unknownField", "someValue");
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    // ---------- Null Values ----------
    @Test(groups = {"user", "smoke"})
    public void testNullValues() {
        System.out.println("\n=== Test: testNullValues ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", null);
        payload.put("price", "10600");
        payload.put("quantity", "2");
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ---------- Empty String Values ----------
    @Test(groups = {"user", "smoke"})
    public void testEmptyStringValues() {
        System.out.println("\n=== Test: testEmptyStringValues ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "");
        payload.put("price", "10600");
        payload.put("quantity", "2");
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ---------- All Enum Combinations ----------
    @DataProvider(name = "enumCombinations")
    public Object[][] enumCombinationsProvider() {
        String[] orderTypes = {"L", "MKT", "SL"};
        String[] transactionTypes = {"B", "S"};
        String[] productTypes = {"CNC", "MIS", "NRML"};
        Object[][] data = new Object[orderTypes.length * transactionTypes.length * productTypes.length][];
        int idx = 0;
        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                for (String pt : productTypes) {
                    data[idx++] = new Object[]{ot, tt, pt};
                }
            }
        }
        return data;
    }

    @Test(dataProvider = "enumCombinations", groups = {"user", "smoke"})
    public void testAllEnumCombinations(String orderType, String transactionType, String productType) {
        System.out.println("\n=== Test: testAllEnumCombinations - orderType=" + orderType +
                ", transactionType=" + transactionType + ", productType=" + productType + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("orderType", orderType);
        payload.put("transactionType", transactionType);
        payload.put("productType", productType);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    // ---------- Response Schema Validation ----------
    @Test(groups = {"user", "smoke"})
    public void testResponseSchema() {
        System.out.println("\n=== Test: testResponseSchema ===");
        Map<String, Object> payload = buildValidPayload();
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("data", notNullValue())
                .body("data.orderId", equalTo("251204000002669"))
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()));
    }

    // ---------- Error Response Schema Validation ----------
    @Test(groups = {"user", "smoke"})
    public void testErrorResponseSchema() {
        System.out.println("\n=== Test: testErrorResponseSchema ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "invalid"); // malformed orderId to trigger error
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue())
                .body("errorCode", notNullValue())
                .body("data", anyOf(nullValue(), notNullValue()));
    }

    // ---------- Special Characters ----------
    @Test(groups = {"user", "smoke"})
    public void testSpecialCharactersInFields() {
        System.out.println("\n=== Test: testSpecialCharactersInFields ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("orderId", "251204000002669");
        payload.put("price", "10💰"); // special character
        payload.put("quantity", "2");
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }

    // ---------- Very Large Values ----------
    @Test(groups = {"user", "smoke"})
    public void testVeryLargeValues() {
        System.out.println("\n=== Test: testVeryLargeValues ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", "251204000002669");
        payload.put("price", "9999999999"); // very large price
        payload.put("quantity", "999999");   // very large quantity
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .patch("/v5/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }
}