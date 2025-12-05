package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.*;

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

    // ==================== AUTHENTICATION ====================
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

    // ==================== DYNAMIC HEADER HELPERS ====================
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

    // ==================== PAYLOAD BUILDERS ====================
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
        order.put("producttype", "DELIVERY");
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
        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "0");
        trailInfo.put("maxTrailCount", "0");
        trailInfo.put("trailCeilingValue", "0");
        trailInfo.put("value", "10.5");
        order.put("trailInfo", trailInfo);

        return order;
    }

    // ==================== LOGGING HELPERS ====================
    private void printTestHeader(String testName) {
        System.out.println("\n");
        System.out.println("╔══════════════════════════════════════════════════════════════════════════════╗");
        System.out.println("║ TEST: " + testName);
        System.out.println("╠══════════════════════════════════════════════════════════════════════════════╣");
        System.out.println("║ URL: " + RestAssured.baseURI + "/order/v3/placeOrder");
        System.out.println("║ Method: POST");
        System.out.println("╚══════════════════════════════════════════════════════════════════════════════╝");
    }

    private void printRequestPayload(Map<String, Object> payload) {
        System.out.println("\n┌─────────────────────────── REQUEST ───────────────────────────┐");
        System.out.println("│ Content-Type: application/json");
        System.out.println("├───────────────────────────────────────────────────────────────┤");
        System.out.println("│ PAYLOAD:");
        for (Map.Entry<String, Object> entry : payload.entrySet()) {
            System.out.println("│   " + entry.getKey() + ": " + entry.getValue());
        }
        System.out.println("└───────────────────────────────────────────────────────────────┘");
    }

    private void printResponseSummary(Response response) {
        System.out.println("\n┌─────────────────────────── RESPONSE ──────────────────────────┐");
        System.out.println("│ Status Code: " + response.getStatusCode());
        System.out.println("│ Status Line: " + response.getStatusLine());
        System.out.println("├───────────────────────────────────────────────────────────────┤");
        System.out.println("│ BODY:");
        String body = response.getBody().asString();
        try {
            if (body.startsWith("{")) {
                String[] lines = body.replace("{", "{\n  ").replace("}", "\n}").replace(",", ",\n  ").split("\n");
                for (String line : lines) {
                    System.out.println("│   " + line.trim());
                }
            } else {
                System.out.println("│   " + body);
            }
        } catch (Exception e) {
            System.out.println("│   " + body);
        }
        System.out.println("└───────────────────────────────────────────────────────────────┘");

        if (response.getStatusCode() >= 400) {
            System.out.println("\n⚠️⚠️⚠️ ERROR RESPONSE DETECTED ⚠️⚠️⚠️");
            System.out.println("│ Error Code: " + response.jsonPath().getString("errorcode"));
            System.out.println("│ Message: " + response.jsonPath().getString("message"));
        }
    }

    // ==================== DATA PROVIDERS ====================
    @DataProvider(name = "validEnumCombinations")
    public Object[][] validEnumCombinations() {
        return new Object[][]{
                {"LIMIT", "BUY", "DELIVERY"},
                {"MARKET", "SELL", "INTRADAY"},
                {"LIMIT", "BUY", "MARGIN"},
        };
    }

    @DataProvider(name = "validDurations")
    public Object[][] validDurations() {
        return new Object[][]{
                {"DAY"},
                {"IOC"},
        };
    }

    @DataProvider(name = "validVarieties")
    public Object[][] validVarieties() {
        return new Object[][]{
                {"NORMAL"},
                {"STOPLOSS"},
                {"ROBO"},
                {"AMO"},
        };
    }

    @DataProvider(name = "requiredFields")
    public Object[][] requiredFields() {
        return new Object[][]{
                {"basketID"},
                {"disclosedquantity"},
                {"duration"},
                {"exchange"},
                {"multiplier"},
                {"ordertype"},
                {"precision"},
                {"price"},
                {"producttype"},
                {"quantity"},
                {"symboltoken"},
                {"tradingsymbol"},
                {"transactiontype"},
                {"variety"},
        };
    }

    // ==================== TESTS ====================

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        printTestHeader("testSuccessContract");
        Map<String, Object> payload = buildValidPayload();
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        printTestHeader("testRequiredFieldsOnly");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("duration", "DAY");
        payload.put("exchange", "NSE");
        payload.put("ordertype", "LIMIT");
        payload.put("producttype", "DELIVERY");
        payload.put("quantity", "1");
        payload.put("symboltoken", "3045");
        payload.put("tradingsymbol", "SBIN-EQ");
        payload.put("transactiontype", "BUY");
        payload.put("variety", "NORMAL");
        // Minimal required fields only (others optional)
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(dataProvider = "validEnumCombinations", groups = {"user", "smoke"})
    public void testEnumValidation(String ordertype, String transactiontype, String producttype) {
        printTestHeader("testEnumValidation - " + ordertype + "/" + transactiontype + "/" + producttype);
        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", ordertype);
        payload.put("transactiontype", transactiontype);
        payload.put("producttype", producttype);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        printTestHeader("testErrorResponse400");
        Map<String, Object> payload = buildValidPayload();
        // Introduce malformed price (non‑numeric string)
        payload.put("price", "invalid_price");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(400);
        response.then().body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse401or403() {
        printTestHeader("testErrorResponse401or403");
        Map<String, Object> payload = buildValidPayload();
        printRequestPayload(payload);

        // Use an invalid token deliberately
        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer invalid_token");

        Response response = given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(401), is(403)));
    }

    @Test(groups = {"user", "smoke"})
    public void testInvalidDataTypes() {
        printTestHeader("testInvalidDataTypes");
        Map<String, Object> payload = buildValidPayload();
        // quantity should be string, send integer
        payload.put("quantity", 5);
        // price should be string, send double
        payload.put("price", 1234.56);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(dataProvider = "requiredFields", groups = {"user", "smoke"})
    public void testMissingRequiredFields(String missingField) {
        printTestHeader("testMissingRequiredFields - missing " + missingField);
        Map<String, Object> payload = buildValidPayload();
        payload.remove(missingField);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(groups = {"user", "smoke"})
    public void testInvalidEnumValues() {
        printTestHeader("testInvalidEnumValues");
        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", "INVALID_ORDER_TYPE");
        payload.put("transactiontype", "UNKNOWN");
        payload.put("producttype", "WRONG");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(groups = {"user", "smoke"})
    public void testBoundaryValues() {
        printTestHeader("testBoundaryValues");
        Map<String, Object> payload = buildValidPayload();
        // Minimum quantity
        payload.put("quantity", "1");
        // Minimum price (assuming 0.05 is min tick)
        payload.put("price", "0.05");
        // Zero squareoff/stoploss already present
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testExtraFields() {
        printTestHeader("testExtraFields");
        Map<String, Object> payload = buildValidPayload();
        payload.put("unexpectedField", "someValue");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        // API may ignore or reject; accept both 200 and 400
        response.then().statusCode(anyOf(is(200), is(400)));
    }

    @Test(groups = {"user", "smoke"})
    public void testNullValues() {
        printTestHeader("testNullValues");
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", null);
        payload.put("quantity", null);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(groups = {"user", "smoke"})
    public void testEmptyStrings() {
        printTestHeader("testEmptyStrings");
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", "");
        payload.put("tradingsymbol", "");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(dataProvider = "validEnumCombinations", groups = {"user", "smoke"})
    public void testAllEnumCombinations(String ordertype, String transactiontype, String producttype) {
        printTestHeader("testAllEnumCombinations - " + ordertype + "/" + transactiontype + "/" + producttype);
        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", ordertype);
        payload.put("transactiontype", transactiontype);
        payload.put("producttype", producttype);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testResponseSchema() {
        printTestHeader("testResponseSchema");
        Map<String, Object> payload = buildValidPayload();
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
        response.then().body("status", anyOf(is(true), is(false)));
        response.then().body("message", notNullValue());
        response.then().body("data", notNullValue());
        response.then().body("data.orderid", notNullValue());
        response.then().body("data.script", notNullValue());
        response.then().body("data.isAMO", anyOf(is(true), is(false)));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponseSchema() {
        printTestHeader("testErrorResponseSchema");
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", "bad_price");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(400);
        response.then().body("status", anyOf(is(true), is(false)));
        response.then().body("message", notNullValue());
        response.then().body("errorcode", notNullValue());
        response.then().body("data", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testOptionalFieldCombinations() {
        printTestHeader("testOptionalFieldCombinations - No optional fields");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("duration", "DAY");
        payload.put("exchange", "NSE");
        payload.put("ordertype", "LIMIT");
        payload.put("producttype", "DELIVERY");
        payload.put("quantity", "1");
        payload.put("symboltoken", "3045");
        payload.put("tradingsymbol", "SBIN-EQ");
        payload.put("transactiontype", "BUY");
        payload.put("variety", "NORMAL");
        printRequestPayload(payload);

        Response response1 = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response1);
        response1.then().statusCode(anyOf(is(200), is(206)));

        printTestHeader("testOptionalFieldCombinations - All optional fields");
        Map<String, Object> fullPayload = buildValidPayload();
        printRequestPayload(fullPayload);

        Response response2 = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(fullPayload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response2);
        response2.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testSpecialCharacters() {
        printTestHeader("testSpecialCharacters");
        Map<String, Object> payload = buildValidPayload();
        payload.put("tradingsymbol", "SBIN-€Q@#");
        payload.put("symboltoken", "3045"); // token stays numeric
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        // Expect rejection due to invalid symbol format
        response.then().statusCode(anyOf(is(400), is(422)));
    }

    @Test(groups = {"user", "smoke"})
    public void testVeryLargeValues() {
        printTestHeader("testVeryLargeValues");
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "999999");
        payload.put("price", "9999999.99");
        // Very long strings for optional fields
        payload.put("strategyCode", "S".repeat(1200));
        payload.put("ordertag", "T".repeat(800));
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v3/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        // API should reject oversized payloads
        response.then().statusCode(anyOf(is(400), is(413)));
    }
}