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

public class Post_OrderV2Placeorder_Test {

    private static String accessToken;
    private static final String CLIENT_ID = "J61939018";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://amxuat.internal.angelone.in";
        setupUserAuth();
    }

    // ==================== AUTHENTICATION ====================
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
        return order;
    }

    private Map<String, Object> buildPayloadWithoutField(String field) {
        Map<String, Object> payload = new LinkedHashMap<>(buildValidPayload());
        payload.remove(field);
        return payload;
    }

    private Map<String, Object> buildPayloadWithExtraField() {
        Map<String, Object> payload = new LinkedHashMap<>(buildValidPayload());
        payload.put("unknownField", "someValue");
        return payload;
    }

    private Map<String, Object> buildPayloadWithNullField(String field) {
        Map<String, Object> payload = new LinkedHashMap<>(buildValidPayload());
        payload.put(field, null);
        return payload;
    }

    private Map<String, Object> buildPayloadWithEmptyString(String field) {
        Map<String, Object> payload = new LinkedHashMap<>(buildValidPayload());
        payload.put(field, "");
        return payload;
    }

    private Map<String, Object> buildPayloadWithInvalidEnum(String field, String invalidValue) {
        Map<String, Object> payload = new LinkedHashMap<>(buildValidPayload());
        payload.put(field, invalidValue);
        return payload;
    }

    private Map<String, Object> buildPayloadWithInvalidDataType(String field, Object wrongValue) {
        Map<String, Object> payload = new LinkedHashMap<>(buildValidPayload());
        payload.put(field, wrongValue);
        return payload;
    }

    // ==================== LOGGING HELPERS ====================
    private void printTestHeader(String testName) {
        System.out.println("\n");
        System.out.println("╔══════════════════════════════════════════════════════════════════════════════╗");
        System.out.println("║ TEST: " + testName);
        System.out.println("╠══════════════════════════════════════════════════════════════════════════════╣");
        System.out.println("║ URL: " + RestAssured.baseURI + "/order/v2/placeOrder");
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
                {"squareoff"},
                {"stoploss"},
                {"strategyCode"},
                {"symboltoken"},
                {"tickSize"},
                {"tradingsymbol"},
                {"trailTickYesNo"},
                {"trailingStopLoss"},
                {"transactiontype"},
                {"triggerprice"},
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
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
        response.then().body("status", anyOf(is(true), is(false)));
        response.then().body("message", notNullValue());
        response.then().body("data.orderid", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        printTestHeader("testRequiredFieldsOnly");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("symboltoken", "3045");
        payload.put("tradingsymbol", "SBIN-EQ");
        payload.put("exchange", "NSE");
        payload.put("ordertype", "LIMIT");
        payload.put("producttype", "DELIVERY");
        payload.put("transactiontype", "BUY");
        payload.put("quantity", "1");
        payload.put("variety", "NORMAL");
        payload.put("duration", "DAY");
        payload.put("price", "898.0");
        payload.put("precision", "2");
        payload.put("multiplier", "1");
        payload.put("trailTickYesNo", "NO");
        payload.put("trailingStopLoss", "0.0");
        payload.put("triggerprice", "0.0");
        payload.put("squareoff", "0.0");
        payload.put("stoploss", "0.0");
        payload.put("strategyCode", "0");
        payload.put("tickSize", "0.05");
        payload.put("basketID", "0");
        payload.put("disclosedquantity", "0");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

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
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        printTestHeader("testErrorResponse400");
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", "invalid_price"); // malformed price
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
        response.then().body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse401or403() {
        printTestHeader("testErrorResponse401or403");
        Map<String, Object> payload = buildValidPayload();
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
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(401), is(403)));
        response.then().body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testInvalidDataTypes() {
        printTestHeader("testInvalidDataTypes");
        Map<String, Object> payload = buildInvalidDataTypePayload();
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    private Map<String, Object> buildInvalidDataTypePayload() {
        Map<String, Object> payload = buildValidPayload();
        // price expects string, give number
        payload.put("price", 898.0);
        // quantity expects string, give integer
        payload.put("quantity", 1);
        // exitAllPositions expects boolean, give string
        payload.put("exitAllPositions", "false");
        return payload;
    }

    @Test(dataProvider = "requiredFields", groups = {"user", "smoke"})
    public void testMissingRequiredFields(String missingField) {
        printTestHeader("testMissingRequiredFields - missing " + missingField);
        Map<String, Object> payload = buildPayloadWithoutField(missingField);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(groups = {"user", "smoke"})
    public void testInvalidEnumValues() {
        printTestHeader("testInvalidEnumValues");
        Map<String, Object> payload = buildPayloadWithInvalidEnum("ordertype", "INVALID_ORDER_TYPE");
        payload = buildPayloadWithInvalidEnum("transactiontype", "WRONG_TXN");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(groups = {"user", "smoke"})
    public void testBoundaryValues() {
        printTestHeader("testBoundaryValues");
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "1"); // minimum quantity
        payload.put("price", "0.05"); // minimum price tick
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testExtraFields() {
        printTestHeader("testExtraFields");
        Map<String, Object> payload = buildPayloadWithExtraField();
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        // API may ignore or reject; accept both 200 and 400
        response.then().statusCode(anyOf(is(200), is(400)));
    }

    @Test(groups = {"user", "smoke"})
    public void testNullValues() {
        printTestHeader("testNullValues");
        Map<String, Object> payload = buildPayloadWithNullField("symboltoken");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(groups = {"user", "smoke"})
    public void testEmptyStrings() {
        printTestHeader("testEmptyStrings");
        Map<String, Object> payload = buildPayloadWithEmptyString("tradingsymbol");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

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
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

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
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
        response.then().body("status", anyOf(is(true), is(false)));
        response.then().body("message", notNullValue());
        response.then().body("data", notNullValue());
        response.then().body("data.orderid", notNullValue());
        response.then().body("data.isAMO", anyOf(is(true), is(false)));
        response.then().body("data.script", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponseSchema() {
        printTestHeader("testErrorResponseSchema");
        Map<String, Object> payload = buildPayloadWithInvalidEnum("ordertype", "BAD_TYPE");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
        response.then().body("status", anyOf(is(true), is(false)));
        response.then().body("message", notNullValue());
        response.then().body("errorcode", notNullValue());
        response.then().body("data", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testOptionalFieldCombinations() {
        printTestHeader("testOptionalFieldCombinations - no optional fields");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("symboltoken", "3045");
        payload.put("tradingsymbol", "SBIN-EQ");
        payload.put("exchange", "NSE");
        payload.put("ordertype", "LIMIT");
        payload.put("producttype", "DELIVERY");
        payload.put("transactiontype", "BUY");
        payload.put("quantity", "1");
        payload.put("variety", "NORMAL");
        payload.put("duration", "DAY");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testSpecialCharacters() {
        printTestHeader("testSpecialCharacters");
        Map<String, Object> payload = buildValidPayload();
        payload.put("tradingsymbol", "SBIN-€¥∑");
        payload.put("symboltoken", "3045");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        // API may reject special chars; accept 200 or 400
        response.then().statusCode(anyOf(is(200), is(400)));
    }

    @Test(groups = {"user", "smoke"})
    public void testVeryLargeValues() {
        printTestHeader("testVeryLargeValues");
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "999999");
        payload.put("price", "9999999.99");
        payload.put("tradingsymbol", "SBIN-EQ".repeat(200)); // very long string
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        // Expect rejection due to size limits
        response.then().statusCode(anyOf(is(400), is(413)));
    }
}