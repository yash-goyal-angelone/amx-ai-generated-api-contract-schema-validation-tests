package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_V6BatchOrders_Test {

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
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error generating SHA-256 hash", e);
        }
    }

    // ---------- Dynamic Header Generation ----------
    private String generateTimestamp() {
        return String.valueOf(System.currentTimeMillis());
    }

    private String generateClientIP() {
        return "192.168.1." + (int) (Math.random() * 255);
    }

    // ---------- Auth Headers ----------
    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        return headers;
    }

    // ---------- Payload Builders ----------
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", true);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchangeSegment", "nse_cm");
        order.put("duration", "DAY");
        order.put("orderType", "MKT");
        order.put("productType", "NRML");
        order.put("quantity", "5");
        order.put("price", "1500.00");
        order.put("symbolToken", "2885");
        order.put("transactionType", "B");
        order.put("variety", "NORMAL");
        order.put("isOrderDelayed", false);
        order.put("isNewAmoOrder", false);
        order.put("isSetExitMultiOrder", false);
        order.put("orderTag", "testTag");
        order.put("orderRoutingType", "MARKET");
        // optional nested objects can be omitted for minimal valid request
        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "min-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchangeSegment", "nse_cm");
        order.put("duration", "DAY");
        order.put("orderType", "MKT");
        order.put("productType", "NRML");
        order.put("quantity", "1");
        order.put("price", "1500.00");
        order.put("symbolToken", "2885");
        order.put("transactionType", "B");
        order.put("variety", "NORMAL");
        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildEnumPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "enum-" + System.currentTimeMillis());
        payload.put("isAsync", true);
        payload.put("isCustomSorted", true);

        List<Map<String, Object>> orders = new ArrayList<>();
        Map<String, Object> order = new LinkedHashMap<>();
        // Test various enum values
        order.put("exchangeSegment", "nse_cm");
        order.put("duration", "GTC");
        order.put("orderType", "MKT");
        order.put("productType", "CNC");
        order.put("quantity", "2");
        order.put("price", "1500.00");
        order.put("symbolToken", "2885");
        order.put("transactionType", "B");
        order.put("variety", "NORMAL");
        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildInvalidPayloadMissingOrders() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "invalid-" + System.currentTimeMillis());
        payload.put("isAsync", true);
        payload.put("isCustomSorted", false);
        // 'orders' field omitted intentionally
        return payload;
    }

    // ---------- Test Cases ----------
    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Testing: POST /v6/batch-orders (Success Contract) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/batch-orders");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/v6/batch-orders")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("data", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Testing: POST /v6/batch-orders (Required Fields Only) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/batch-orders");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/v6/batch-orders")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("data", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Testing: POST /v6/batch-orders (Enum Validation) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/batch-orders");

        Map<String, Object> payload = buildEnumPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/v6/batch-orders")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("data", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Testing: POST /v6/batch-orders (Bad Request 400) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/batch-orders");

        Map<String, Object> payload = buildInvalidPayloadMissingOrders();
        System.out.println("Request Payload (invalid): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/v6/batch-orders")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Testing: POST /v6/batch-orders (Unauthorized 401/403) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v6/batch-orders");

        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer invalid-token");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);
        System.out.println("Using invalid Authorization header");

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/v6/batch-orders")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }
}