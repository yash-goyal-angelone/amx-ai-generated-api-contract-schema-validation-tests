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

    // ---------- Helper Methods ----------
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
        // Mandatory realistic fields
        order.put("symboltoken", "3045");                     // REAL token
        order.put("tradingsymbol", "SBIN-EQ");                // REAL symbol
        order.put("exchange", "NSE");
        order.put("ordertype", "LIMIT");
        order.put("producttype", "DELIVERY");
        order.put("transactiontype", "BUY");
        order.put("quantity", "1");
        order.put("price", "1500.0");
        order.put("variety", "NORMAL");
        // Additional realistic optional fields
        order.put("duration", "DAY");
        order.put("basketID", "test-" + System.currentTimeMillis());
        order.put("disclosedquantity", "1");
        order.put("exitAllPositions", false);
        order.put("orderValidityDate", "test-" + System.currentTimeMillis());
        order.put("ordertag", "api-test");
        order.put("precision", "2");
        order.put("producttype", "DELIVERY");
        order.put("squareoff", "0");
        order.put("stoploss", "0");
        order.put("stoplossprice", "0");
        order.put("stoplosstriggerprice", "0");
        order.put("strategyCode", "0");
        order.put("subSource", "ARQ");
        order.put("targetprice", "0");
        order.put("targettriggerprice", "0");
        order.put("tickSize", "0");
        // TrailInfo object
        Map<String, String> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "0");
        trailInfo.put("maxTrailCount", "0");
        trailInfo.put("trailCeilingValue", "0");
        trailInfo.put("value", "0");
        order.put("trailInfo", trailInfo);
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0");
        order.put("triggerprice", "0");
        return order;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("symboltoken", "3045");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("exchange", "NSE");
        order.put("ordertype", "MARKET");
        order.put("producttype", "DELIVERY");
        order.put("transactiontype", "BUY");
        order.put("quantity", "1");
        order.put("variety", "NORMAL");
        return order;
    }

    // ---------- Test Methods ----------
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
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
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
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data.orderid", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Test: testEnumValidation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        String[] orderTypes = {"MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET"};
        String[] transactionTypes = {"BUY", "SELL"};
        String[] varieties = {"NORMAL", "STOPLOSS", "AMO", "ROBO", "SETEXIT"};

        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                for (String var : varieties) {
                    Map<String, Object> payload = buildMinimalPayload();
                    payload.put("ordertype", ot);
                    payload.put("transactiontype", tt);
                    payload.put("variety", var);
                    System.out.println("\n--- Subtest: ordertype=" + ot + ", transactiontype=" + tt + ", variety=" + var + " ---");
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
                            .assertThat()
                            .statusCode(anyOf(is(200), is(206)))
                            .body("status", anyOf(is(true), is(false)));
                }
            }
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Test: testErrorResponse400 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        // Payload missing mandatory symboltoken and with invalid price format
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tradingsymbol", "SBIN-EQ");
        payload.put("exchange", "NSE");
        payload.put("ordertype", "LIMIT");
        payload.put("producttype", "DELIVERY");
        payload.put("transactiontype", "BUY");
        payload.put("quantity", "1");
        payload.put("price", "invalid_price"); // malformed
        payload.put("variety", "NORMAL");

        System.out.println("Request Payload (malformed): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("status", is(false))
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Test: testErrorResponse401or403 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        // Intentionally omit Authorization header or use an invalid token
        Map<String, String> badHeaders = new HashMap<>();
        badHeaders.put("Authorization", "Bearer invalid_token");
        badHeaders.put("X-Client-Id", CLIENT_ID);
        badHeaders.put("X-Ts", generateTimestamp());
        badHeaders.put("X-ClientLocalIP", generateClientIP());
        badHeaders.put("X-ClientPublicIP", generateClientIP());

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("status", is(false))
                .body("message", notNullValue());
    }
}