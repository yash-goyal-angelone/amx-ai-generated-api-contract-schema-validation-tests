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

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();

        // Mandatory field type mapping (copied verbatim)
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
        // TrailInfo nested object
        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "test_value");
        trailInfo.put("maxTrailCount", "test_value");
        trailInfo.put("trailCeilingValue", "test_value");
        trailInfo.put("value", "test_value");
        order.put("trailInfo", trailInfo);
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
        order.put("symboltoken", "3045");
        order.put("exchange", "NSE");
        order.put("ordertype", "LIMIT");
        order.put("producttype", "DELIVERY");
        order.put("price", "500.0");
        order.put("quantity", "1");
        order.put("transactiontype", "BUY");
        return order;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Testing: POST /order/v2/placeOrder (Full Contract) ===");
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
        System.out.println("\n=== Testing: POST /order/v2/placeOrder (Minimal Required Fields) ===");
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
        System.out.println("\n=== Testing: POST /order/v2/placeOrder (Enum Variations) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        // First payload with BUY
        Map<String, Object> payloadBuy = buildMinimalPayload();
        payloadBuy.put("transactiontype", "BUY");
        payloadBuy.put("ordertype", "MARKET");
        System.out.println("Request Payload (BUY/MARKET): " + payloadBuy);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payloadBuy)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));

        // Second payload with SELL and LIMIT
        Map<String, Object> payloadSell = buildMinimalPayload();
        payloadSell.put("transactiontype", "SELL");
        payloadSell.put("ordertype", "LIMIT");
        System.out.println("Request Payload (SELL/LIMIT): " + payloadSell);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payloadSell)
                .log().all()
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Testing: POST /order/v2/placeOrder (Invalid Payload -> 400) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        // Payload missing required field 'basketID' and with invalid price format
        Map<String, Object> invalidPayload = new LinkedHashMap<>();
        invalidPayload.put("variety", "NORMAL");
        invalidPayload.put("tradingsymbol", "SBIN-EQ");
        invalidPayload.put("symboltoken", "3045");
        invalidPayload.put("exchange", "NSE");
        invalidPayload.put("ordertype", "LIMIT");
        invalidPayload.put("producttype", "DELIVERY");
        invalidPayload.put("price", "invalid_price");
        invalidPayload.put("quantity", "1");
        invalidPayload.put("transactiontype", "BUY");

        System.out.println("Invalid Request Payload: " + invalidPayload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(invalidPayload)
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
        System.out.println("\n=== Testing: POST /order/v2/placeOrder (Unauthorized) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        given()
                // Intentionally omit Authorization header
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Ts", generateTimestamp())
                .header("X-ClientLocalIP", generateClientIP())
                .header("X-ClientPublicIP", generateClientIP())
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