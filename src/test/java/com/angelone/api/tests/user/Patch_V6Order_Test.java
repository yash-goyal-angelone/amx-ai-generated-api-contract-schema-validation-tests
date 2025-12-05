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

public class Patch_V6Order_Test {

    private static String accessToken;
    private static final String CLIENT_ID = "J61939018";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://amxuat.internal.angelone.in";
        setupUserAuth();
    }

    // ──────────────────────────────────────────────────────────────────────
    // USER AUTH SETUP (DO NOT MODIFY)
    // ──────────────────────────────────────────────────────────────────────
    private void setupUserAuth() {
        String apiSecret = System.getProperty("SSOAPISecret");
        String apiKey = System.getProperty("SSOAPIKey");
        if (apiSecret == null || apiSecret.isEmpty() || apiKey == null || apiKey.isEmpty()) {
            throw new RuntimeException("SSOAPISecret and SSOAPIKey must be set");
        }

        String sigString = apiSecret + "|" + CLIENT_ID;
        String fetchTokenHashStr = generateSHA256Hash(sigString);
        System.out.println("✓ Generated auth hash");

        String timestamp = String.valueOf(System.currentTimeMillis());
        String clientIP = "192.168.1." + (int) (Math.random() * 255);
        System.out.println("✓ Generated dynamic headers: IP=" + clientIP + ", Timestamp=" + timestamp);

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

    // ──────────────────────────────────────────────────────────────────────
    // DYNAMIC HEADER HELPERS
    // ──────────────────────────────────────────────────────────────────────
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

    // ──────────────────────────────────────────────────────────────────────
    // LOGGING HELPERS
    // ──────────────────────────────────────────────────────────────────────
    private void printTestHeader(String testName) {
        System.out.println("\n");
        System.out.println("╔══════════════════════════════════════════════════════════════════════════════╗");
        System.out.println("║ TEST: " + testName);
        System.out.println("╠══════════════════════════════════════════════════════════════════════════════╣");
        System.out.println("║ URL: " + RestAssured.baseURI + "/v6/order");
        System.out.println("║ Method: PATCH");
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
            if (body.trim().startsWith("{")) {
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

    // ──────────────────────────────────────────────────────────────────────
    // PAYLOAD BUILDERS
    // ──────────────────────────────────────────────────────────────────────
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("orderId", "251204000002669");
        order.put("symbolToken", "3045");
        order.put("tradingSymbol", "SBIN-EQ");
        order.put("exchangeSegment", "nse_cm");
        order.put("price", "10600");
        order.put("quantity", "2");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        order.put("orderType", "LIMIT");
        return order;
    }

    private Map<String, Object> buildPatchPayload(String orderId) {
        System.out.println("\n│ Building V5/V6 PATCH payload (camelCase, FULL WORD enums)");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", orderId);
        payload.put("symbolToken", "3045");
        payload.put("tradingSymbol", "SBIN-EQ");
        payload.put("exchangeSegment", "nse_cm");
        payload.put("price", "78500"); // price in paise (e.g., 785.00)
        payload.put("quantity", "1");
        payload.put("variety", "NORMAL");
        payload.put("duration", "DAY");
        payload.put("orderType", "LIMIT");
        return payload;
    }

    private Map<String, Object> buildPatchPayload(String orderId, String orderType, String variety, String duration) {
        Map<String, Object> payload = buildPatchPayload(orderId);
        payload.put("orderType", orderType);
        payload.put("variety", variety);
        payload.put("duration", duration);
        return payload;
    }

    // ──────────────────────────────────────────────────────────────────────
    // HELPER TO PLACE ORDER (V2) FOR PATCH DEPENDENCY
    // ──────────────────────────────────────────────────────────────────────
    private String placeOrderAndGetOrderId() {
        System.out.println("\n┌─────────────── PLACING ORDER (V2 API) FOR PATCH TEST ───────────────┐");
        System.out.println("│ ⚠️ Using V2 API style: lowercase fields, full word enums, rupees    │");

        Map<String, Object> orderPayload = new LinkedHashMap<>();
        orderPayload.put("symboltoken", "3045");
        orderPayload.put("tradingsymbol", "SBIN-EQ");
        orderPayload.put("exchange", "NSE");
        orderPayload.put("ordertype", "LIMIT");
        orderPayload.put("producttype", "INTRADAY");
        orderPayload.put("transactiontype", "BUY");
        orderPayload.put("quantity", "1");
        orderPayload.put("price", "780.0");
        orderPayload.put("variety", "NORMAL");
        orderPayload.put("duration", "DAY");
        orderPayload.put("triggerprice", "0.0");
        orderPayload.put("squareoff", "0.0");
        orderPayload.put("stoploss", "0.0");
        orderPayload.put("disclosedquantity", "0");

        System.out.println("│ POST /order/v2/placeOrder (V2 style)");
        System.out.println("│ Payload: " + orderPayload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(orderPayload)
                .log().all()
                .when()
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract()
                .response();

        String orderId = null;
        try {
            orderId = response.jsonPath().getString("data.orderid");
            if (orderId == null) {
                orderId = response.jsonPath().getString("data[0].orderid");
            }
        } catch (Exception e) {
            System.out.println("│ ⚠️ Could not extract orderId: " + e.getMessage());
        }

        if (orderId != null) {
            System.out.println("│ ✅ Order placed successfully! orderId: " + orderId);
        } else {
            System.out.println("│ ❌ Failed to place order. Response: " + response.asString());
            orderId = "TEST-ORDER-" + System.currentTimeMillis();
            System.out.println("│ ⚠️ Using fallback orderId for testing: " + orderId);
        }

        System.out.println("└─────────────────────────────────────────────────────────────────────┘");
        return orderId;
    }

    // ──────────────────────────────────────────────────────────────────────
    // DATA PROVIDERS
    // ──────────────────────────────────────────────────────────────────────
    @DataProvider(name = "enumCombinations")
    public Object[][] enumCombinations() {
        return new Object[][]{
                {"LIMIT", "NORMAL", "DAY"},
                {"MARKET", "NORMAL", "DAY"},
                {"LIMIT", "STOPLOSS", "DAY"},
                {"LIMIT", "ROBO", "IOC"}
        };
    }

    @DataProvider(name = "validEnumCombinations")
    public Object[][] validEnumCombinations() {
        return new Object[][]{
                {"LIMIT", "B", "MIS"},
                {"MARKET", "S", "CNC"},
                {"LIMIT", "B", "NRML"},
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
        };
    }

    @DataProvider(name = "missingRequiredFields")
    public Object[][] missingRequiredFields() {
        return new Object[][]{
                {"orderId"},
                {"symbolToken"},
                {"tradingSymbol"},
                {"exchangeSegment"},
                {"price"},
                {"quantity"},
                {"variety"},
                {"duration"},
                {"orderType"}
        };
    }

    // ──────────────────────────────────────────────────────────────────────
    // TESTS
    // ──────────────────────────────────────────────────────────────────────

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        printTestHeader("testSuccessContract");
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = buildPatchPayload(orderId);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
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
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", orderId);
        payload.put("symbolToken", "3045");
        payload.put("tradingSymbol", "SBIN-EQ");
        payload.put("exchangeSegment", "nse_cm");
        payload.put("price", "78500");
        payload.put("quantity", "1");
        payload.put("variety", "NORMAL");
        payload.put("duration", "DAY");
        payload.put("orderType", "LIMIT");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(dataProvider = "enumCombinations", groups = {"user", "smoke"})
    public void testAllEnumCombinations(String orderType, String variety, String duration) {
        printTestHeader("testAllEnumCombinations");
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = buildPatchPayload(orderId, orderType, variety, duration);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        printTestHeader("testEnumValidation");
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = buildPatchPayload(orderId);
        payload.put("orderType", "MARKET"); // valid enum
        payload.put("variety", "ROBO");    // valid enum
        payload.put("duration", "IOC");    // valid enum
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testInvalidEnumValues() {
        printTestHeader("testInvalidEnumValues");
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = buildPatchPayload(orderId);
        payload.put("orderType", "INVALID_TYPE");
        payload.put("variety", "UNKNOWN");
        payload.put("duration", "WRONG");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        printTestHeader("testErrorResponse400");
        // Missing required field 'price'
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", orderId);
        payload.put("symbolToken", "3045");
        payload.put("tradingSymbol", "SBIN-EQ");
        payload.put("exchangeSegment", "nse_cm");
        payload.put("quantity", "1");
        payload.put("variety", "NORMAL");
        payload.put("duration", "DAY");
        payload.put("orderType", "LIMIT");
        // price omitted intentionally
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse401or403() {
        printTestHeader("testErrorResponse401or403");
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = buildPatchPayload(orderId);
        printRequestPayload(payload);

        // Omit Authorization header
        Response response = given()
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Ts", generateTimestamp())
                .header("X-ClientLocalIP", generateClientIP())
                .header("X-ClientPublicIP", generateClientIP())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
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
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = buildPatchPayload(orderId);
        // price should be string, send number
        payload.put("price", 78500);
        // quantity should be string, send integer
        payload.put("quantity", 1);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(dataProvider = "missingRequiredFields", groups = {"user", "smoke"})
    public void testMissingRequiredFields(String missingField) {
        printTestHeader("testMissingRequiredFields - " + missingField);
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = buildPatchPayload(orderId);
        payload.remove(missingField);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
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
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = buildPatchPayload(orderId);
        // Minimum quantity
        payload.put("quantity", "1");
        // Minimum price (e.g., 0.01 rupees = 1 paise)
        payload.put("price", "1");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"user", "smoke"})
    public void testExtraFields() {
        printTestHeader("testExtraFields");
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = buildPatchPayload(orderId);
        payload.put("unexpectedField", "someValue");
        payload.put("anotherOne", 12345);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        // API may ignore or reject; accept both 200/206 or 400
        response.then().statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"user", "smoke"})
    public void testNullValues() {
        printTestHeader("testNullValues");
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = buildPatchPayload(orderId);
        payload.put("price", null);
        payload.put("quantity", null);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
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
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = buildPatchPayload(orderId);
        payload.put("price", "");
        payload.put("quantity", "");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(groups = {"user", "smoke"})
    public void testResponseSchema() {
        printTestHeader("testResponseSchema");
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = buildPatchPayload(orderId);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then()
                .statusCode(anyOf(is(200), is(206)))
                .body("data", notNullValue())
                .body("data.orderId", notNullValue())
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponseSchema() {
        printTestHeader("testErrorResponseSchema");
        // Force error by sending invalid enum
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = buildPatchPayload(orderId);
        payload.put("orderType", "BAD_TYPE");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then()
                .statusCode(400)
                .body("errorCode", notNullValue())
                .body("message", notNullValue())
                .body("data", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testOptionalFieldCombinations() {
        printTestHeader("testOptionalFieldCombinations");
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", orderId);
        payload.put("symbolToken", "3045");
        payload.put("tradingSymbol", "SBIN-EQ");
        payload.put("exchangeSegment", "nse_cm");
        payload.put("price", "78500");
        payload.put("quantity", "1");
        payload.put("variety", "NORMAL");
        payload.put("duration", "DAY");
        payload.put("orderType", "LIMIT");
        // No optional fields added
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testSpecialCharacters() {
        printTestHeader("testSpecialCharacters");
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = buildPatchPayload(orderId);
        payload.put("tradingSymbol", "SBIN-€Q"); // special char
        payload.put("guiOrderId", "test-😀-" + System.currentTimeMillis());
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        // Accept success or proper validation error
        response.then().statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"user", "smoke"})
    public void testVeryLargeValues() {
        printTestHeader("testVeryLargeValues");
        String orderId = placeOrderAndGetOrderId();
        Map<String, Object> payload = buildPatchPayload(orderId);
        payload.put("quantity", "999999");
        payload.put("price", "9999999999"); // very large price in paise
        payload.put("tradingSymbol", "SBIN-EQ".repeat(200)); // extremely long string
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        // Expect validation error for size limits
        response.then().statusCode(400);
    }
}