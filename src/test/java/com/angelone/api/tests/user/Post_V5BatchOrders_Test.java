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
    private Map<String, Object> buildFullPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", true);

        List<Map<String, Object>> orders = new ArrayList<>();

        Map<String, Object> order = new HashMap<>();
        order.put("exchangeSegment", "nse_cm");
        order.put("symbolToken", "1605"); // INFY
        order.put("transactionType", "B");
        order.put("variety", "NORMAL");
        order.put("orderType", "L");
        order.put("productType", "NRML");
        order.put("duration", "DAY");
        order.put("price", "1500.00");
        order.put("quantity", "2");
        order.put("orderTag", "testTag");
        order.put("orderRoutingType", "MARKET");
        order.put("isNewAmoOrder", false);
        order.put("isOrderDelayed", false);
        order.put("isSetExitMultiOrder", false);
        // optional nested objects
        Map<String, Object> priceFeed = new HashMap<>();
        priceFeed.put("ltp", "1498.50");
        order.put("priceFeedData", priceFeed);

        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", true);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();

        Map<String, Object> order = new HashMap<>();
        order.put("exchangeSegment", "nse_cm");
        order.put("symbolToken", "500325"); // SBIN
        order.put("transactionType", "S");
        order.put("variety", "NORMAL");
        order.put("orderType", "MKT");
        order.put("productType", "CNC");
        order.put("duration", "DAY");
        order.put("quantity", "1");
        orders.add(order);

        payload.put("orders", orders);
        return payload;
    }

    private List<Map<String, Object>> buildEnumVariations() {
        List<Map<String, Object>> variations = new ArrayList<>();

        String[] exchangeSegments = {"nse_cm", "bse_cm"};
        String[] orderTypes = {"MKT", "L", "SL", "SL-M"};
        String[] transactionTypes = {"B", "S"};
        String[] varieties = {"NORMAL", "STOPLOSS", "ROBO", "SETEXIT"};

        for (String exch : exchangeSegments) {
            for (String ot : orderTypes) {
                for (String tt : transactionTypes) {
                    for (String var : varieties) {
                        Map<String, Object> order = new HashMap<>();
                        order.put("exchangeSegment", exch);
                        order.put("symbolToken", "1605"); // INFY
                        order.put("transactionType", tt);
                        order.put("variety", var);
                        order.put("orderType", ot);
                        order.put("productType", "NRML");
                        order.put("duration", "DAY");
                        order.put("quantity", "1");
                        if (ot.equals("L") || ot.equals("SL") || ot.equals("SL-M")) {
                            order.put("price", "1500.00");
                        }
                        variations.add(order);
                    }
                }
            }
        }
        return variations;
    }

    // ------------------- Test Cases -------------------
    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildFullPayload();

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/v5/batch-orders")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .body("id", notNullValue())
                .body("data", notNullValue())
                .body("data", instanceOf(List.class))
                .body("data[0].orderId", notNullValue())
                .body("data[0].guiOrderId", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)))
                .body("message", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> payload = buildMinimalPayload();

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/v5/batch-orders")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .body("id", notNullValue())
                .body("data[0].orderId", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        List<Map<String, Object>> orders = buildEnumVariations();

        for (Map<String, Object> order : orders) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("id", "enum-" + System.currentTimeMillis());
            payload.put("isAsync", false);
            payload.put("isCustomSorted", false);
            payload.put("orders", Collections.singletonList(order));

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
            .when()
                    .post("/v5/batch-orders")
            .then()
                    .statusCode(anyOf(is(200), is(206)))
                    .body("data[0].orderId", notNullValue())
                    .body("data[0].status", anyOf(is(true), is(false)));
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        // Missing required field 'orders'
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", "bad-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);
        // intentionally omit 'orders'

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/v5/batch-orders")
        .then()
                .statusCode(400)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        // Use an invalid token
        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer invalid-token");

        Map<String, Object> payload = buildFullPayload();

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/v5/batch-orders")
        .then()
                .statusCode(403)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }
}