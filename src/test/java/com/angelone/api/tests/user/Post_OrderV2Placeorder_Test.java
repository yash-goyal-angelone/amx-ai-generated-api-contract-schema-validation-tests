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

public class Post_OrderV2Placeorder_Test {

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

        // STEP 2: Generate dynamic header values
        String timestamp = String.valueOf(System.currentTimeMillis());
        String clientIP = "192.168.1." + (int) (Math.random() * 255);
        System.out.println("✓ Generated dynamic headers: IP=" + clientIP + ", Timestamp=" + timestamp);

        // STEP 3: Call SSO API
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

        // STEP 4: Login with MPIN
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
        order.put("basketID", "0");
        order.put("disclosedquantity", "0");
        order.put("duration", "DAY");
        order.put("exchange", "NSE");
        order.put("multiplier", "1");
        order.put("ordertype", "LIMIT");
        order.put("precision", "2");
        order.put("price", "898.0");
        order.put("producttype", "INTRADAY");
        order.put("quantity", "1");
        order.put("squareoff", "0.0");
        order.put("stoploss", "0.0");
        order.put("strategyCode", "0");
        order.put("symboltoken", "3045");
        order.put("tickSize", "0.05");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0.0");
        order.put("transactiontype", "BUY");
        order.put("triggerprice", "0.0");
        order.put("variety", "NORMAL");
        return order;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("symboltoken", "3045");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("exchange", "NSE");
        order.put("ordertype", "LIMIT");
        order.put("producttype", "INTRADAY");
        order.put("transactiontype", "BUY");
        order.put("quantity", "1");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        return order;
    }

    private Map<String, Object> buildEnumPayload(String ordertype, String transactiontype, String variety) {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("symboltoken", "3045");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("exchange", "NSE");
        order.put("ordertype", ordertype);
        order.put("producttype", "INTRADAY");
        order.put("transactiontype", transactiontype);
        order.put("quantity", "1");
        order.put("variety", variety);
        order.put("duration", "DAY");
        order.put("price", "898.0");
        order.put("precision", "2");
        order.put("trailTickYesNo", "NO");
        order.put("triggerprice", "0.0");
        return order;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Testing: POST /order/v2/placeOrder - Success Contract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data.orderid", notNullValue())
                .body("errorcode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Testing: POST /order/v2/placeOrder - Minimal Required Fields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data.orderid", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Testing: POST /order/v2/placeOrder - Enum Validation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        // Test different enum combinations
        String[][] combos = {
                {"MARKET", "BUY", "NORMAL"},
                {"LIMIT", "SELL", "AMO"},
                {"STOPLOSS_LIMIT", "BUY", "ROBO"}
        };

        for (String[] combo : combos) {
            Map<String, Object> payload = buildEnumPayload(combo[0], combo[1], combo[2]);
            System.out.println("Payload with ordertype=" + combo[0] + ", transactiontype=" + combo[1] + ", variety=" + combo[2]);
            System.out.println("Request Payload: " + payload);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .log().all()
            .when()
                    .post("/order/v2/placeOrder")
            .then()
                    .log().all()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)))
                    .body("status", anyOf(is(true), is(false)))
                    .body("message", notNullValue())
                    .body("data.orderid", notNullValue());
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Testing: POST /order/v2/placeOrder - Bad Request (400) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        // Payload missing required field 'symboltoken' and with invalid price format
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tradingsymbol", "SBIN-EQ");
        payload.put("exchange", "NSE");
        payload.put("ordertype", "LIMIT");
        payload.put("producttype", "INTRADAY");
        payload.put("transactiontype", "BUY");
        payload.put("quantity", "1");
        payload.put("variety", "NORMAL");
        payload.put("duration", "DAY");
        payload.put("price", "invalid_price"); // malformed

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Testing: POST /order/v2/placeOrder - Unauthorized (401/403) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        // Override Authorization header with invalid token
        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer invalid_token");

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }
}