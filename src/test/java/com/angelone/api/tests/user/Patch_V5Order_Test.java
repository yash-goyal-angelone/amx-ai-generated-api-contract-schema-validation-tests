package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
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

    // 🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();

        // ✅ Generated directly from YOUR Postman working example
        order.put("basketID", "0");
        order.put("disclosedQuantity", "0");
        order.put("duration", "DAY");
        order.put("exchangeSegment", "nse_cm");
        order.put("segment", "NSE");
        order.put("exitAllPositions", false);
        order.put("multiplier", "1");
        order.put("orderType", "L");
        order.put("precision", "2");
        order.put("price", "89895");
        order.put("productType", "MIS");
        order.put("quantity", "4");
        order.put("squareOff", "0.00");
        order.put("stopLoss", "0.00");
        order.put("strategyCode", "0");
        order.put("symbolToken", "3045");
        order.put("tickSize", "0.05");
        order.put("tradingSymbol", "SBIN-EQ");
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0.00");
        order.put("transactionType", "B");
        order.put("triggerPrice", "0");
        order.put("variety", "NORMAL");
        order.put("guiOrderId", "test-" + System.currentTimeMillis());

        return order;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("duration", "DAY");
        order.put("exchangeSegment", "nse_cm");
        order.put("orderType", "L");
        order.put("productType", "MIS");
        order.put("quantity", "1");
        order.put("price", "1500");
        order.put("symbolToken", "3045");
        order.put("tradingSymbol", "SBIN-EQ");
        order.put("transactionType", "B");
        order.put("variety", "NORMAL");
        order.put("guiOrderId", "test-" + System.currentTimeMillis());
        return order;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Testing: PATCH /v5/order - Success Contract ===");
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
                .body("data.orderId", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Testing: PATCH /v5/order - Minimal Required Fields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = buildMinimalPayload();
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
                .body("data.orderId", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Testing: PATCH /v5/order - Enum Validation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        // Test different enum combinations
        String[] orderTypes = {"L", "MKT"};
        String[] transactionTypes = {"B", "S"};
        String[] varieties = {"NORMAL", "ROBO"};

        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                for (String var : varieties) {
                    Map<String, Object> payload = buildValidPayload();
                    payload.put("orderType", ot);
                    payload.put("transactionType", tt);
                    payload.put("variety", var);
                    System.out.println("\n--- Subtest: orderType=" + ot + ", transactionType=" + tt + ", variety=" + var + " ---");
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
                            .body("message", notNullValue())
                            .body("data.orderId", notNullValue());
                }
            }
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Testing: PATCH /v5/order - Invalid Request (400) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = buildValidPayload();
        // Introduce error: remove required field symbolToken and set invalid price
        payload.remove("symbolToken");
        payload.put("price", "invalid_price");
        System.out.println("Invalid Payload: " + payload);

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
                .body("errorCode", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Testing: PATCH /v5/order - Unauthorized (401/403) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Payload: " + payload);

        // Use an invalid token
        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer invalid_token");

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
}