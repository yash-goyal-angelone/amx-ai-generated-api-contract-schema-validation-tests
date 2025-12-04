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

    private Map<String, String> getInvalidAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer invalid_token");
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        return headers;
    }

    // ---------- Payload Builder ----------
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();

        // MANDATORY FIELD TYPE MAPPING - DO NOT MODIFY TYPES!
        payload.put("basketID", "example_value");                     // STRING
        payload.put("disclosedquantity", "example_value");            // STRING
        payload.put("duration", "example_value");                     // STRING
        payload.put("endDate", "example_value");                      // STRING
        payload.put("exchange", "example_value");                     // STRING
        payload.put("exitAllPositions", true);                        // BOOLEAN
        payload.put("ltp", "example_value");                         // STRING
        payload.put("multiplier", "example_value");                   // STRING
        payload.put("orderValidityDate", "example_value");            // STRING
        payload.put("ordertag", "example_value");                     // STRING
        payload.put("ordertype", "example_value");                    // STRING
        payload.put("precision", "example_value");                    // STRING
        payload.put("price", "example_value");                        // STRING
        payload.put("producttype", "example_value");                  // STRING
        payload.put("quantity", "example_value");                     // STRING
        payload.put("squareoff", "example_value");                    // STRING
        payload.put("stoploss", "example_value");                     // STRING
        payload.put("stoplossprice", "example_value");                // STRING
        payload.put("stoplosstriggerprice", "example_value");         // STRING
        payload.put("strategyCode", "example_value");                 // STRING
        payload.put("subSource", "example_value");                    // STRING
        payload.put("symboltoken", "example_value");                  // STRING
        payload.put("targetprice", "example_value");                  // STRING
        payload.put("targettriggerprice", "example_value");           // STRING
        payload.put("tickSize", "example_value");                     // STRING
        payload.put("tradingsymbol", "example_value");                // STRING

        // Nested trailInfo object
        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "example_value");                       // STRING
        trailInfo.put("maxTrailCount", "example_value");              // STRING
        trailInfo.put("trailCeilingValue", "example_value");          // STRING
        trailInfo.put("value", "example_value");                     // STRING
        payload.put("trailInfo", trailInfo);

        payload.put("trailTickYesNo", "example_value");               // STRING
        payload.put("trailingStopLoss", "example_value");             // STRING
        payload.put("transactiontype", "example_value");              // STRING
        payload.put("triggerprice", "example_value");                 // STRING
        payload.put("variety", "example_value");                      // STRING

        return payload;
    }

    // ---------- Test Cases ----------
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
                .body("data.orderid", notNullValue())
                .body("data.isAMO", anyOf(is(true), is(false)));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        // Using the same full payload as minimal required fields are unknown.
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
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Test: testEnumValidation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        // First variation: MARKET BUY
        Map<String, Object> payloadMarketBuy = buildValidPayload();
        payloadMarketBuy.put("ordertype", "MARKET");
        payloadMarketBuy.put("transactiontype", "BUY");
        System.out.println("Request Payload (MARKET BUY): " + payloadMarketBuy);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payloadMarketBuy)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));

        // Second variation: LIMIT SELL
        Map<String, Object> payloadLimitSell = buildValidPayload();
        payloadLimitSell.put("ordertype", "LIMIT");
        payloadLimitSell.put("transactiontype", "SELL");
        System.out.println("Request Payload (LIMIT SELL): " + payloadLimitSell);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payloadLimitSell)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Test: testErrorResponse400 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        // Create an invalid payload: missing required field 'tradingsymbol' and invalid price format
        Map<String, Object> invalidPayload = buildValidPayload();
        invalidPayload.remove("tradingsymbol");
        invalidPayload.put("price", "invalid_price");
        System.out.println("Invalid Request Payload: " + invalidPayload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(invalidPayload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Test: testErrorResponse401or403 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload with Invalid Token: " + payload);

        given()
                .headers(getInvalidAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }
}