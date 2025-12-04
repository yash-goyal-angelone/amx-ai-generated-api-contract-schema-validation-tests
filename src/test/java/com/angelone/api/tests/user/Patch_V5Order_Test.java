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

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();

        // Mandatory field mapping (copied verbatim)
        order.put("disclosedQuantity", "test_value");
        order.put("duration", "DAY");
        order.put("endDate", "test_value");
        order.put("exchangeSegment", "bse_cm");
        order.put("guiOrderId", "test-" + System.currentTimeMillis());
        order.put("isSetExitMultiOrder", false);
        order.put("ltp", "test_value");
        order.put("orderId", "test-" + System.currentTimeMillis());
        order.put("orderRoutingType", "test_value");
        order.put("orderTag", "test_value");
        order.put("orderType", "MKT");
        order.put("orderValidityDate", "test-" + System.currentTimeMillis());
        order.put("price", "test_value");

        Map<String, Object> priceFeedData = new LinkedHashMap<>();
        priceFeedData.put("highCircuitPrice", "test_value");
        priceFeedData.put("highLimitProtectionPrice", "test_value");
        priceFeedData.put("lowCircuitPrice", "test_value");
        priceFeedData.put("lowLimitProtectionPrice", "test_value");
        priceFeedData.put("ltp", "test_value");
        priceFeedData.put("priceFeedLastUpdateTime", "test_value");
        order.put("priceFeedData", priceFeedData);

        order.put("productType", "CNC");
        order.put("quantity", "test_value");
        order.put("removeSetExit", false);
        order.put("setExitGuiOrderId", "test-" + System.currentTimeMillis());
        order.put("setExitOrderType", "test_value");
        order.put("stopLossPrice", "test_value");
        order.put("stopLossTriggerPrice", "test_value");
        order.put("strategyCode", "test_value");
        order.put("symbolToken", "test_value");
        order.put("targetPrice", "test_value");
        order.put("targetTriggerPrice", "test_value");

        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "test_value");
        trailInfo.put("maxTrailCount", "test_value");
        trailInfo.put("trailCeilingValue", "test_value");
        trailInfo.put("value", "test_value");
        order.put("trailInfo", trailInfo);

        order.put("transactionType", "B");
        order.put("triggerPrice", "test_value");
        order.put("variety", "NORMAL");

        return order;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        // Only required fields (as per API description)
        order.put("duration", "DAY");
        order.put("exchangeSegment", "bse_cm");
        order.put("orderType", "MKT");
        order.put("productType", "CNC");
        order.put("quantity", "1");
        order.put("transactionType", "B");
        order.put("variety", "NORMAL");
        order.put("price", "1000");
        order.put("symbolToken", "3045");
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
                .body("data.orderId", notNullValue());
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

        // Define enum sets
        String[] durations = {"DAY", "IOC", "GTD", "GTC", "EOS"};
        String[] exchangeSegments = {"bse_cm", " nse_cm", " nse_fo", " mcx_fo", " cde_fo", " ncx_fo", " bse_fo", " nse_com"};
        String[] orderTypes = {"MKT", " L", " SL", " SL-M", " SP", " 2L", " 3L", "OCO_MARKET", "OCO_LIMIT"};
        String[] productTypes = {"CNC", " NRML", " MARGIN", " MIS", " BO", " ARB", " CO"};
        String[] transactionTypes = {"B", "S"};
        String[] varieties = {"NORMAL", "STOPLOSS", "ROBO", "SETEXIT"};

        for (String dur : durations) {
            Map<String, Object> payload = buildMinimalPayload();
            payload.put("duration", dur);
            System.out.println("\n--- Enum Test: duration=" + dur + " ---");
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
                    .statusCode(anyOf(is(200), is(206)));
        }

        for (String seg : exchangeSegments) {
            Map<String, Object> payload = buildMinimalPayload();
            payload.put("exchangeSegment", seg);
            System.out.println("\n--- Enum Test: exchangeSegment=" + seg + " ---");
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
                    .statusCode(anyOf(is(200), is(206)));
        }

        for (String ot : orderTypes) {
            Map<String, Object> payload = buildMinimalPayload();
            payload.put("orderType", ot);
            System.out.println("\n--- Enum Test: orderType=" + ot + " ---");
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
                    .statusCode(anyOf(is(200), is(206)));
        }

        for (String pt : productTypes) {
            Map<String, Object> payload = buildMinimalPayload();
            payload.put("productType", pt);
            System.out.println("\n--- Enum Test: productType=" + pt + " ---");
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
                    .statusCode(anyOf(is(200), is(206)));
        }

        for (String tt : transactionTypes) {
            Map<String, Object> payload = buildMinimalPayload();
            payload.put("transactionType", tt);
            System.out.println("\n--- Enum Test: transactionType=" + tt + " ---");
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
                    .statusCode(anyOf(is(200), is(206)));
        }

        for (String var : varieties) {
            Map<String, Object> payload = buildMinimalPayload();
            payload.put("variety", var);
            System.out.println("\n--- Enum Test: variety=" + var + " ---");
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
                    .statusCode(anyOf(is(200), is(206)));
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Testing: PATCH /v5/order - Invalid Request (400) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = buildMinimalPayload();
        // Introduce invalid price format
        payload.put("price", "invalid_price");
        // Remove a required field to trigger validation error
        payload.remove("duration");
        System.out.println("Request Payload (invalid): " + payload);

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
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Testing: PATCH /v5/order - Unauthorized (401/403) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/order");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        // Use an invalid token deliberately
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