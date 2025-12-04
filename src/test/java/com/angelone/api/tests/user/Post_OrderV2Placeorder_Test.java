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

        order.put("basketID", "test-" + System.currentTimeMillis());
        order.put("disclosedquantity", "test_value");
        order.put("duration", "DAY");
        order.put("endDate", "test_value");
        order.put("exchange", "BSE");
        order.put("exitAllPositions", false);
        order.put("ltp", "test_value");
        order.put("multiplier", "test_value");
        order.put("orderValidityDate", "test-" + System.currentTimeMillis());
        order.put("ordertag", "test_value");
        order.put("ordertype", "MARKET");
        order.put("precision", "test_value");
        order.put("price", "test_value");
        order.put("producttype", "DELIVERY");
        order.put("quantity", "test_value");
        order.put("squareoff", "test_value");
        order.put("stoploss", "test_value");
        order.put("stoplossprice", "test_value");
        order.put("stoplosstriggerprice", "test_value");
        order.put("strategyCode", "test_value");
        order.put("subSource", "test_value");
        order.put("symboltoken", "test_value");
        order.put("targetprice", "test_value");
        order.put("targettriggerprice", "test_value");
        order.put("tickSize", "test_value");
        order.put("tradingsymbol", "test_value");

        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "test_value");
        trailInfo.put("maxTrailCount", "test_value");
        trailInfo.put("trailCeilingValue", "test_value");
        trailInfo.put("value", "test_value");
        order.put("trailInfo", trailInfo);

        order.put("trailTickYesNo", "test_value");
        order.put("trailingStopLoss", "test_value");
        order.put("transactiontype", "BUY");
        order.put("triggerprice", "test_value");
        order.put("variety", "NORMAL");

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
        return order;
    }

    private Map<String, Object> buildInvalidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        // Missing required field basketID and invalid price format
        order.put("variety", "NORMAL");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("exchange", "NSE");
        order.put("ordertype", "LIMIT");
        order.put("producttype", "DELIVERY");
        order.put("transactiontype", "BUY");
        order.put("quantity", "1");
        order.put("price", "invalid_price");
        return order;
    }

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
        System.out.println("\n=== Testing: Minimal payload for /order/v2/placeOrder ===");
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
        System.out.println("\n=== Testing: Enum field variations for /order/v2/placeOrder ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        String[] durations = {"DAY", "IOC", "GTD", "GTC", "EOS"};
        String[] exchanges = {"BSE", "NSE", "NFO", "MCX", "CDS", "NCDEX", "BFO"};
        String[] ordertypes = {"MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET", "SPREAD_ORDER", "2_LEGGED_ORDER", "3_LEGGED_ORDER", "OCO_LIMIT", "OCO_MARKET"};
        String[] producttypes = {"DELIVERY", "CARRYFORWARD", "MARGIN", "INTRADAY", "BO", "CO", "ARB"};
        String[] transactiontypes = {"BUY", "SELL"};
        String[] varieties = {"NORMAL", "STOPLOSS", "AMO", "ROBO", "SETEXIT"};

        for (String duration : durations) {
            Map<String, Object> payload = buildMinimalPayload();
            payload.put("duration", duration);
            System.out.println("\n--- Testing duration: " + duration + " ---");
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
                    .statusCode(anyOf(is(200), is(206)));
        }

        for (String exchange : exchanges) {
            Map<String, Object> payload = buildMinimalPayload();
            payload.put("exchange", exchange);
            System.out.println("\n--- Testing exchange: " + exchange + " ---");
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
                    .statusCode(anyOf(is(200), is(206)));
        }

        for (String ordertype : ordertypes) {
            Map<String, Object> payload = buildMinimalPayload();
            payload.put("ordertype", ordertype);
            System.out.println("\n--- Testing ordertype: " + ordertype + " ---");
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
                    .statusCode(anyOf(is(200), is(206)));
        }

        for (String producttype : producttypes) {
            Map<String, Object> payload = buildMinimalPayload();
            payload.put("producttype", producttype);
            System.out.println("\n--- Testing producttype: " + producttype + " ---");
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
                    .statusCode(anyOf(is(200), is(206)));
        }

        for (String txn : transactiontypes) {
            Map<String, Object> payload = buildMinimalPayload();
            payload.put("transactiontype", txn);
            System.out.println("\n--- Testing transactiontype: " + txn + " ---");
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
                    .statusCode(anyOf(is(200), is(206)));
        }

        for (String variety : varieties) {
            Map<String, Object> payload = buildMinimalPayload();
            payload.put("variety", variety);
            System.out.println("\n--- Testing variety: " + variety + " ---");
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
                    .statusCode(anyOf(is(200), is(206)));
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Testing: Bad Request (400) for /order/v2/placeOrder ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildInvalidPayload();
        System.out.println("Invalid Payload: " + payload);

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
        System.out.println("\n=== Testing: Unauthorized (401/403) for /order/v2/placeOrder ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v2/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Payload with invalid token: " + payload);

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