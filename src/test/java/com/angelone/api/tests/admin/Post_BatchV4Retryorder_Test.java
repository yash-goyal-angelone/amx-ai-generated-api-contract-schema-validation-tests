package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_BatchV4Retryorder_Test {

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

    // -------------------------------------------------------------------------
    // Mandatory helper methods
    // -------------------------------------------------------------------------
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
        headers.put("X-Ts", generateTimestamp()); // MUST call generateTimestamp()
        headers.put("X-ClientLocalIP", generateClientIP()); // MUST call generateClientIP()
        headers.put("X-ClientPublicIP", generateClientIP()); // MUST call generateClientIP()
        return headers;
    }

    // -------------------------------------------------------------------------
    // Payload builders
    // -------------------------------------------------------------------------
    private Map<String, Object> buildFullValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", true);

        List<Map<String, Object>> orders = new ArrayList<>();
        Map<String, Object> order = new HashMap<>();
        order.put("exchange", "NSE");
        order.put("tradingsymbol", "INFY-EQ");
        order.put("transactiontype", "BUY");
        order.put("variety", "NORMAL");
        order.put("ordertype", "LIMIT");
        order.put("price", "1500.00");
        order.put("quantity", "5");
        order.put("producttype", "INTRADAY");
        order.put("duration", "DAY");
        order.put("symboltoken", "1594");
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());
        // optional but realistic fields
        order.put("disclosedquantity", "0");
        order.put("triggerprice", "0");
        order.put("stopLossPrice", "0");
        order.put("targetPrice", "0");
        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildMinimalValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", true);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();
        Map<String, Object> order = new HashMap<>();
        order.put("exchange", "NSE");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("transactiontype", "SELL");
        order.put("variety", "NORMAL");
        order.put("ordertype", "MARKET");
        order.put("quantity", "1");
        order.put("producttype", "DELIVERY");
        order.put("duration", "DAY");
        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    // -------------------------------------------------------------------------
    // Test cases
    // -------------------------------------------------------------------------

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildFullValidPayload();

        given()
                .headers(getAuthHeaders())
                .header("X-UserType", "1")
                .header("X-SourceID", "5")
                .header("X-MACAddress", "0")
                .header("X-Request-Id", UUID.randomUUID().toString())
                .header("X-SystemInfo", "TestSystem")
                .header("X-Location", "IN")
                .header("X-GM-ID", "GM12345")
                .header("X-AppID", "APP001")
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/batch/v4/retryOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .body("id", notNullValue())
                .body("data", notNullValue())
                .body("data.size()", greaterThanOrEqualTo(1))
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)))
                .body("data[0].guiOrdId", notNullValue())
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> requestBody = buildMinimalValidPayload();

        given()
                .headers(getAuthHeaders())
                .header("X-UserType", "1")
                .header("X-SourceID", "5")
                .header("X-MACAddress", "0")
                .header("X-Request-Id", UUID.randomUUID().toString())
                .header("X-SystemInfo", "TestSystem")
                .header("X-Location", "IN")
                .header("X-GM-ID", "GM12345")
                .header("X-AppID", "APP001")
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/batch/v4/retryOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .body("id", notNullValue())
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        String[] orderTypes = {"MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET", "SPREAD_ORDER", "2_LEGGED_ORDER", "3_LEGGED_ORDER"};
        String[] transactionTypes = {"BUY", "SELL"};

        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                Map<String, Object> payload = buildMinimalValidPayload();
                List<Map<String, Object>> orders = (List<Map<String, Object>>) payload.get("orders");
                Map<String, Object> order = orders.get(0);
                order.put("ordertype", ot);
                order.put("transactiontype", tt);

                given()
                        .headers(getAuthHeaders())
                        .header("X-UserType", "1")
                        .header("X-SourceID", "5")
                        .header("X-MACAddress", "0")
                        .header("X-Request-Id", UUID.randomUUID().toString())
                        .header("X-SystemInfo", "TestSystem")
                        .header("X-Location", "IN")
                        .header("X-GM-ID", "GM12345")
                        .header("X-AppID", "APP001")
                        .contentType(ContentType.JSON)
                        .body(payload)
                .when()
                        .post("/batch/v4/retryOrder")
                .then()
                        .statusCode(anyOf(is(200), is(206)))
                        .body("data[0].orderid", notNullValue())
                        .body("data[0].status", anyOf(is(true), is(false)));
            }
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        // Missing required field 'orders'
        Map<String, Object> invalidPayload = new HashMap<>();
        invalidPayload.put("id", "test-" + System.currentTimeMillis());
        invalidPayload.put("isAsync", true);
        invalidPayload.put("isCustomSorted", false);
        // 'orders' omitted intentionally

        given()
                .headers(getAuthHeaders())
                .header("X-UserType", "1")
                .header("X-SourceID", "5")
                .header("X-MACAddress", "0")
                .header("X-Request-Id", UUID.randomUUID().toString())
                .header("X-SystemInfo", "TestSystem")
                .header("X-Location", "IN")
                .header("X-GM-ID", "GM12345")
                .header("X-AppID", "APP001")
                .contentType(ContentType.JSON)
                .body(invalidPayload)
        .when()
                .post("/batch/v4/retryOrder")
        .then()
                .statusCode(400)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> requestBody = buildMinimalValidPayload();

        // Use an invalid token deliberately
        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer invalid-token-123");

        given()
                .headers(badHeaders)
                .header("X-UserType", "1")
                .header("X-SourceID", "5")
                .header("X-MACAddress", "0")
                .header("X-Request-Id", UUID.randomUUID().toString())
                .header("X-SystemInfo", "TestSystem")
                .header("X-Location", "IN")
                .header("X-GM-ID", "GM12345")
                .header("X-AppID", "APP001")
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/batch/v4/retryOrder")
        .then()
                .statusCode(403)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }
}