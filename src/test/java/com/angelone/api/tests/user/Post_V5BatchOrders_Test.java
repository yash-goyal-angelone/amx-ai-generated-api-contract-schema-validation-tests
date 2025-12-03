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

public class Post_V5BatchOrders_Test {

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

    // ------------------- Dynamic Header Helpers -------------------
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

    // ------------------- Payload Builders -------------------
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();
        Map<String, Object> order = new LinkedHashMap<>();

        order.put("exchangeSegment", "nse_cm");
        order.put("transactionType", "B");
        order.put("variety", "NORMAL");
        order.put("quantity", "5"); // string per schema
        order.put("price", "1500.00"); // string per schema
        order.put("orderType", "L"); // LIMIT
        order.put("productType", "NRML");
        order.put("symbolToken", "2885");
        order.put("duration", "DAY");
        order.put("orderRoutingType", "MARKET");
        order.put("orderTag", "testTag");
        order.put("isNewAmoOrder", false);
        order.put("isOrderDelayed", false);
        order.put("isSetExitMultiOrder", false);
        order.put("ltp", "1500.00");
        order.put("guiOrderId", "gui-12345");
        order.put("disclosedQuantity", "0");
        order.put("acPosSqrOffFlag", "N");
        order.put("basketID", "");
        order.put("endDate", "");
        order.put("orderValidityDate", "");
        order.put("priceFeedData", new LinkedHashMap<String, String>() {{
            put("highCircuitPrice", "1600.00");
            put("highLimitProtectionPrice", "1580.00");
            put("lowCircuitPrice", "1400.00");
            put("lowLimitProtectionPrice", "1420.00");
            put("ltp", "1500.00");
            put("priceFeedLastUpdateTime", "2024-01-01T10:00:00Z");
        }});
        order.put("retryGuiOrderId", "");
        order.put("setExitGuiOrderId", "");
        order.put("setExitOrderType", "");
        order.put("squareOff", "0.0");
        order.put("stopLoss", "0.0");
        order.put("stopLossPrice", "0.0");
        order.put("stopLossTriggerPrice", "0.0");
        order.put("strategyCode", "0");
        order.put("targetPrice", "0.0");
        order.put("targetTriggerPrice", "0.0");
        order.put("trailInfo", new LinkedHashMap<String, String>() {{
            put("ltp", "1500.00");
            put("maxTrailCount", "5");
            put("trailCeilingValue", "10");
            put("value", "2");
        }});
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0.0");
        order.put("triggerPrice", "0.0");

        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();
        Map<String, Object> order = new LinkedHashMap<>();

        order.put("exchangeSegment", "nse_cm");
        order.put("transactionType", "B");
        order.put("variety", "NORMAL");
        order.put("quantity", "1");
        order.put("price", "1500.00");
        order.put("orderType", "MKT");
        order.put("productType", "NRML");
        order.put("symbolToken", "2885");

        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    // ------------------- Test Cases -------------------
    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/batch-orders");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/v5/batch-orders")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/batch-orders");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/v5/batch-orders")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Test: testEnumValidation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/batch-orders");

        List<String> orderTypes = Arrays.asList("MKT", "L", "SL", "SL-M", "SP", "2L", "3L", "OCO_LIMIT", "OCO_MARKET");
        List<String> transactionTypes = Arrays.asList("B", "S");
        List<String> varieties = Arrays.asList("NORMAL", "STOPLOSS", "ROBO", "SETEXIT");
        List<String> productTypes = Arrays.asList("CNC", "NRML", "MARGIN", "MIS", "BO", "ARB", "CO");
        List<String> durations = Arrays.asList("DAY", "IOC", "GTD", "GTC", "EOS");
        List<String> exchangeSegments = Arrays.asList("bse_cm", "nse_cm", "nse_fo", "mcx_fo", "cde_fo", "ncx_fo", "bse_fo", "nse_com");

        for (String ot : orderTypes) {
            Map<String, Object> payload = buildMinimalPayload();
            ((List<Map<String, Object>>) payload.get("orders")).get(0).put("orderType", ot);
            System.out.println("\n--- Subtest with orderType=" + ot + " ---");
            System.out.println("Payload: " + payload);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .log().all()
            .when()
                    .post("/v5/batch-orders")
            .then()
                    .log().all()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)));
        }

        // Additional enum checks (transactionType, variety, productType, duration, exchangeSegment)
        // Example for transactionType
        for (String tt : transactionTypes) {
            Map<String, Object> payload = buildMinimalPayload();
            ((List<Map<String, Object>>) payload.get("orders")).get(0).put("transactionType", tt);
            System.out.println("\n--- Subtest with transactionType=" + tt + " ---");
            System.out.println("Payload: " + payload);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .log().all()
            .when()
                    .post("/v5/batch-orders")
            .then()
                    .log().all()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)));
        }

        // Example for variety
        for (String var : varieties) {
            Map<String, Object> payload = buildMinimalPayload();
            ((List<Map<String, Object>>) payload.get("orders")).get(0).put("variety", var);
            System.out.println("\n--- Subtest with variety=" + var + " ---");
            System.out.println("Payload: " + payload);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .log().all()
            .when()
                    .post("/v5/batch-orders")
            .then()
                    .log().all()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)));
        }

        // Example for productType
        for (String pt : productTypes) {
            Map<String, Object> payload = buildMinimalPayload();
            ((List<Map<String, Object>>) payload.get("orders")).get(0).put("productType", pt);
            System.out.println("\n--- Subtest with productType=" + pt + " ---");
            System.out.println("Payload: " + payload);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .log().all()
            .when()
                    .post("/v5/batch-orders")
            .then()
                    .log().all()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)));
        }

        // Example for duration
        for (String dur : durations) {
            Map<String, Object> payload = buildMinimalPayload();
            ((List<Map<String, Object>>) payload.get("orders")).get(0).put("duration", dur);
            System.out.println("\n--- Subtest with duration=" + dur + " ---");
            System.out.println("Payload: " + payload);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .log().all()
            .when()
                    .post("/v5/batch-orders")
            .then()
                    .log().all()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)));
        }

        // Example for exchangeSegment
        for (String es : exchangeSegments) {
            Map<String, Object> payload = buildMinimalPayload();
            ((List<Map<String, Object>>) payload.get("orders")).get(0).put("exchangeSegment", es);
            System.out.println("\n--- Subtest with exchangeSegment=" + es + " ---");
            System.out.println("Payload: " + payload);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .log().all()
            .when()
                    .post("/v5/batch-orders")
            .then()
                    .log().all()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)));
        }
    }
}