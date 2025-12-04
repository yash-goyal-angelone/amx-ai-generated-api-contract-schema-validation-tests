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

    // ---------- Dynamic Header Helpers ----------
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

    // ---------- Payload Builders ----------
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();

        // MANDATORY FIELD TYPE MAPPING (copied verbatim)
        order.put("basketID", "test-" + System.currentTimeMillis());  // STRING - dynamic ID
        order.put("disclosedquantity", "test_value");  // STRING - no example in schema
        order.put("duration", "DAY");  // STRING - valid values: DAY, IOC, GTD
        order.put("endDate", "test_value");  // STRING - no example in schema
        order.put("exchange", "BSE");  // STRING - valid values: BSE, NSE, NFO
        order.put("exitAllPositions", false);  // BOOLEAN - no example in schema
        order.put("ltp", "test_value");  // STRING - no example in schema
        order.put("multiplier", "test_value");  // STRING - no example in schema
        order.put("orderValidityDate", "test-" + System.currentTimeMillis());  // STRING - dynamic ID
        order.put("ordertag", "test_value");  // STRING - no example in schema
        order.put("ordertype", "MARKET");  // STRING - valid values: MARKET, LIMIT, STOPLOSS_LIMIT
        order.put("precision", "test_value");  // STRING - no example in schema
        order.put("price", "test_value");  // STRING - no example in schema
        order.put("producttype", "DELIVERY");  // STRING - valid values: DELIVERY, CARRYFORWARD, MARGIN
        order.put("quantity", "test_value");  // STRING - no example in schema
        order.put("squareoff", "test_value");  // STRING - no example in schema
        order.put("stoploss", "test_value");  // STRING - no example in schema
        order.put("stoplossprice", "test_value");  // STRING - no example in schema
        order.put("stoplosstriggerprice", "test_value");  // STRING - no example in schema
        order.put("strategyCode", "test_value");  // STRING - no example in schema
        order.put("subSource", "test_value");  // STRING - no example in schema
        order.put("symboltoken", "test_value");  // STRING - no example in schema
        order.put("targetprice", "test_value");  // STRING - no example in schema
        order.put("targettriggerprice", "test_value");  // STRING - no example in schema
        order.put("tickSize", "test_value");  // STRING - no example in schema
        order.put("tradingsymbol", "test_value");  // STRING - no example in schema
        order.put("trailInfo.ltp", "test_value");  // STRING - no example in schema
        order.put("trailInfo.maxTrailCount", "test_value");  // STRING - no example in schema
        order.put("trailInfo.trailCeilingValue", "test_value");  // STRING - no example in schema
        order.put("trailInfo.value", "test_value");  // STRING - no example in schema
        order.put("trailTickYesNo", "test_value");  // STRING - no example in schema
        order.put("trailingStopLoss", "test_value");  // STRING - no example in schema
        order.put("transactiontype", "BUY");  // STRING - valid values: BUY, SELL
        order.put("triggerprice", "test_value");  // STRING - no example in schema
        order.put("variety", "NORMAL");  // STRING - valid values: NORMAL, STOPLOSS, AMO

        return order;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("basketID", "test-" + System.currentTimeMillis());
        order.put("variety", "NORMAL");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("exchange", "NSE");
        order.put("ordertype", "LIMIT");
        order.put("producttype", "DELIVERY");
        order.put("transactiontype", "BUY");
        order.put("quantity", "1");
        // optional fields omitted
        return order;
    }

    // ---------- Test Cases ----------
    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Testing: POST /order/v2/placeOrder ===");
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
                .body("data", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Testing: Minimal payload (required fields only) ===");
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
                .body("data", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Testing: Enum field variations ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        // Test different enum values for ordertype, transactiontype, variety
        String[] orderTypes = {"MARKET", "LIMIT", "STOPLOSS_LIMIT"};
        String[] transactionTypes = {"BUY", "SELL"};
        String[] varieties = {"NORMAL", "STOPLOSS", "AMO"};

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
                            .post("/order/v2/placeOrder")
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
        System.out.println("\n=== Testing: Invalid request (missing required field) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        // Remove a required field to provoke 400
        payload.remove("tradingsymbol");
        System.out.println("Invalid Payload (missing tradingsymbol): " + payload);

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
        System.out.println("\n=== Testing: Unauthorized request (invalid token) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Payload: " + payload);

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
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }
}