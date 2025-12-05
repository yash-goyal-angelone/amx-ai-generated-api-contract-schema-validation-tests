package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.annotations.DataProvider;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_OrderV3Placeorder_Test {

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
        order.put("symboltoken", "3045");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("exchange", "NSE");
        order.put("ordertype", "LIMIT");
        order.put("producttype", "DELIVERY");
        order.put("transactiontype", "BUY");
        order.put("quantity", "1");
        order.put("price", "1500.0");
        order.put("variety", "NORMAL");
        // optional realistic fields
        order.put("duration", "DAY");
        order.put("basketID", "test-" + System.currentTimeMillis());
        order.put("disclosedquantity", "1");
        order.put("exitAllPositions", false);
        order.put("orderValidityDate", "test-" + System.currentTimeMillis());
        order.put("ordertag", "testTag");
        return order;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("symboltoken", "3045");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("exchange", "NSE");
        order.put("ordertype", "LIMIT");
        order.put("producttype", "DELIVERY");
        order.put("transactiontype", "BUY");
        order.put("quantity", "1");
        order.put("price", "1500.0");
        order.put("variety", "NORMAL");
        return order;
    }

    private Map<String, Object> buildInvalidPayload() {
        Map<String, Object> order = buildValidPayload();
        // Introduce an invalid price format
        order.put("price", "abc");
        return order;
    }

    private Map<String, Object> buildBoundaryPayload(String quantity, String price) {
        Map<String, Object> order = buildValidPayload();
        order.put("quantity", quantity);
        order.put("price", price);
        return order;
    }

    // ==================== SUCCESS SCENARIOS ====================

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testWithOptionalFieldsVariant1() {
        System.out.println("\n=== Test: testWithOptionalFieldsVariant1 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("stoploss", "10");
        payload.put("targetprice", "1600.0");
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @DataProvider(name = "enumCombinations")
    public Object[][] enumCombinations() {
        return new Object[][]{
                {"LIMIT", "BUY", "DELIVERY"},
                {"MARKET", "SELL", "INTRADAY"},
                {"STOPLOSS_LIMIT", "BUY", "MARGIN"},
                {"STOPLOSS_MARKET", "SELL", "CARRYFORWARD"}
        };
    }

    @Test(dataProvider = "enumCombinations", groups = {"user", "smoke"})
    public void testAllValidEnumCombinations(String orderType, String transactionType, String productType) {
        System.out.println("\n=== Test: testAllValidEnumCombinations - ordertype=" + orderType +
                ", transactiontype=" + transactionType + ", producttype=" + productType + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", orderType);
        payload.put("transactiontype", transactionType);
        payload.put("producttype", productType);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testIdempotency() {
        System.out.println("\n=== Test: testIdempotency ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("First request payload: " + payload);

        Response firstResponse = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .extract()
                .response();

        System.out.println("Second request (same payload)...");
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("data.orderid", equalTo(firstResponse.path("data.orderid")));
    }

    // ==================== DATA TYPE VALIDATION ====================

    @Test(groups = {"user", "smoke"})
    public void testWrongDataType_NumberAsString() {
        System.out.println("\n=== Test: testWrongDataType_NumberAsString ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        // price expects string, we send number (should be accepted but we test opposite)
        payload.put("price", 1500);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testWrongDataType_StringAsNumber() {
        System.out.println("\n=== Test: testWrongDataType_StringAsNumber ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        // quantity expects string, we send integer
        payload.put("quantity", 5);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testNullRequiredFields() {
        System.out.println("\n=== Test: testNullRequiredFields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("symboltoken", null);
        System.out.println("Payload with null symboltoken: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEmptyStringsRequired() {
        System.out.println("\n=== Test: testEmptyStringsRequired ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("tradingsymbol", "");
        System.out.println("Payload with empty tradingsymbol: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ==================== BOUNDARY TESTING ====================

    @Test(groups = {"user", "smoke"})
    public void testMinimumBoundaryValues() {
        System.out.println("\n=== Test: testMinimumBoundaryValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildBoundaryPayload("1", "0.05");
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testNegativeValues() {
        System.out.println("\n=== Test: testNegativeValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildBoundaryPayload("-1", "-100.0");
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testZeroAndVeryLargeValues() {
        System.out.println("\n=== Test: testZeroAndVeryLargeValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        // Zero quantity (often invalid)
        Map<String, Object> zeroPayload = buildBoundaryPayload("0", "1500.0");
        System.out.println("Zero quantity payload: " + zeroPayload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(zeroPayload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400);

        // Very large values
        Map<String, Object> largePayload = buildBoundaryPayload("999999", "9999999.99");
        System.out.println("Very large payload: " + largePayload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(largePayload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    // ==================== REQUIRED FIELD MISSING ====================

    @DataProvider(name = "requiredFields")
    public Object[][] requiredFields() {
        return new Object[][]{
                {"symboltoken"},
                {"tradingsymbol"},
                {"exchange"},
                {"ordertype"},
                {"producttype"},
                {"transactiontype"},
                {"quantity"},
                {"price"},
                {"variety"}
        };
    }

    @Test(dataProvider = "requiredFields", groups = {"user", "smoke"})
    public void testMissingEachRequiredField(String fieldToRemove) {
        System.out.println("\n=== Test: testMissingEachRequiredField - removing " + fieldToRemove + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.remove(fieldToRemove);
        System.out.println("Payload without " + fieldToRemove + ": " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ==================== ENUM VALIDATION ====================

    @Test(groups = {"user", "smoke"})
    public void testInvalidEnumValues() {
        System.out.println("\n=== Test: testInvalidEnumValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", "INVALID_TYPE");
        payload.put("producttype", "UNKNOWN_PRODUCT");
        payload.put("variety", "AMO"); // AMO not allowed for this endpoint
        System.out.println("Payload with invalid enums: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumCaseSensitivity() {
        System.out.println("\n=== Test: testEnumCaseSensitivity ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", "limit"); // lower case should be rejected
        payload.put("transactiontype", "buy"); // lower case
        System.out.println("Payload with lower case enums: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400);
    }

    @Test(groups = {"user", "smoke"})
    public void testAllVarietyValues() {
        System.out.println("\n=== Test: testAllVarietyValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        String[] varieties = {"NORMAL", "STOPLOSS", "ROBO"};
        for (String var : varieties) {
            Map<String, Object> payload = buildValidPayload();
            payload.put("variety", var);
            System.out.println("Testing variety: " + var);
            System.out.println("Payload: " + payload);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .log().all()
            .when()
                    .post("/order/v3/placeOrder")
            .then()
                    .log().all()
                    .statusCode(anyOf(is(200), is(206)));
        }
    }

    // ==================== ERROR SCENARIOS ====================

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400_MalformedData() {
        System.out.println("\n=== Test: testErrorResponse400_MalformedData ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildInvalidPayload();
        System.out.println("Malformed payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse401_MissingToken() {
        System.out.println("\n=== Test: testErrorResponse401_MissingToken ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Payload: " + payload);

        given()
                .header("X-Client-Id", CLIENT_ID) // No Authorization header
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403_InvalidToken() {
        System.out.println("\n=== Test: testErrorResponse403_InvalidToken ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Payload: " + payload);

        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer invalid_token_12345");

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse422_BusinessRuleViolation() {
        System.out.println("\n=== Test: testErrorResponse422_BusinessRuleViolation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        // Example business rule: quantity exceeds allowed limit for producttype
        payload.put("quantity", "1000000");
        System.out.println("Payload with business rule violation: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(400), is(422)))
                .body("message", notNullValue());
    }

    // ==================== RESPONSE VALIDATION ====================

    @Test(groups = {"user", "smoke"})
    public void testResponseSchemaOnSuccess() {
        System.out.println("\n=== Test: testResponseSchemaOnSuccess ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.isAMO", anyOf(is(true), is(false)))
                .body("data.script", notNullValue())
                .body("errorcode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponseSchema() {
        System.out.println("\n=== Test: testErrorResponseSchema ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildInvalidPayload();
        System.out.println("Invalid payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue());
    }

    // ==================== EDGE CASES ====================

    @Test(groups = {"user", "smoke"})
    public void testExtraUnknownFields() {
        System.out.println("\n=== Test: testExtraUnknownFields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("unknownField1", "someValue");
        payload.put("extraInfo", 12345);
        System.out.println("Payload with extra fields: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testVeryLongStrings() {
        System.out.println("\n=== Test: testVeryLongStrings ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        String longString = "A".repeat(1200);
        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertag", longString);
        payload.put("strategyCode", longString);
        System.out.println("Payload with very long strings (length=" + longString.length() + ")");

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }
}