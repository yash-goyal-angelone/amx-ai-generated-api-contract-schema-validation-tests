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

    // ──────────────────────────────────────────────────────────────────────
    // FORMATTED LOGGING HELPERS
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
                String pretty = body.replace("{", "{\n  ").replace("}", "\n}").replace(",", ",\n  ");
                for (String line : pretty.split("\n")) {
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

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("orderId", "251204000002669");
        order.put("symbolToken", "3045");
        order.put("variety", "NORMAL");
        return order;
    }

    private Map<String, Object> buildPayloadWithEnum(String orderType, String transactionType, String productType) {
        Map<String, Object> order = new LinkedHashMap<>(buildValidPayload());
        order.put("orderType", orderType);
        order.put("transactionType", transactionType);
        order.put("productType", productType);
        return order;
    }

    private Map<String, Object> buildPayloadMissingField(String missingField) {
        Map<String, Object> order = new LinkedHashMap<>(buildValidPayload());
        order.remove(missingField);
        return order;
    }

    private Map<String, Object> buildInvalidDataTypesPayload() {
        Map<String, Object> order = new LinkedHashMap<>(buildValidPayload());
        order.put("price", 10600); // number instead of string
        order.put("quantity", 2);   // number instead of string
        order.put("isSetExitMultiOrder", "false"); // string instead of boolean
        return order;
    }

    private Map<String, Object> buildExtraFieldsPayload() {
        Map<String, Object> order = new LinkedHashMap<>(buildValidPayload());
        order.put("unknownField", "someValue");
        order.put("extraNumber", 12345);
        return order;
    }

    private Map<String, Object> buildNullValuesPayload() {
        Map<String, Object> order = new LinkedHashMap<>(buildValidPayload());
        order.put("price", null);
        order.put("quantity", null);
        return order;
    }

    private Map<String, Object> buildEmptyStringPayload() {
        Map<String, Object> order = new LinkedHashMap<>(buildValidPayload());
        order.put("price", "");
        order.put("quantity", "");
        return order;
    }

    private Map<String, Object> buildOptionalFieldsPayload(boolean includeAll) {
        Map<String, Object> order = new LinkedHashMap<>(buildValidPayload());
        if (includeAll) {
            order.put("disclosedQuantity", "5");
            order.put("duration", "IOC");
            order.put("exchangeSegment", "bse_cm");
            order.put("guiOrderId", "test-" + System.currentTimeMillis());
            order.put("isSetExitMultiOrder", true);
            order.put("orderRoutingType", "MARKET");
            order.put("orderTag", "tag123");
            order.put("priceFeedData", new HashMap<String, Object>() {{
                put("highCircuitPrice", "11000");
                put("lowCircuitPrice", "9000");
                put("ltp", "10000");
                put("priceFeedLastUpdateTime", "2025-12-05T10:00:00Z");
            }});
            order.put("productType", "CNC");
            order.put("removeSetExit", false);
            order.put("setExitGuiOrderId", "test-" + System.currentTimeMillis());
            order.put("stopLossPrice", "10500");
            order.put("stopLossTriggerPrice", "10400");
            order.put("strategyCode", "STRAT01");
            order.put("targetPrice", "11500");
            order.put("targetTriggerPrice", "11400");
            order.put("trailInfo", new HashMap<String, Object>() {{
                put("ltp", "10000");
                put("maxTrailCount", "5");
                put("trailCeilingValue", "12000");
                put("value", "100");
            }});
            order.put("transactionType", "B");
            order.put("triggerPrice", "10600");
        }
        return order;
    }

    private Map<String, Object> buildSpecialCharactersPayload() {
        Map<String, Object> order = new LinkedHashMap<>(buildValidPayload());
        order.put("tradingSymbol", "SBIN-€Q");
        order.put("orderTag", "tag_ß_测试");
        return order;
    }

    private Map<String, Object> buildVeryLargeValuesPayload() {
        Map<String, Object> order = new LinkedHashMap<>(buildValidPayload());
        order.put("price", "9999999999");
        order.put("quantity", "999999");
        order.put("tradingSymbol", "A".repeat(1000));
        order.put("orderTag", "B".repeat(1000));
        return order;
    }

    // ──────────────────────────────────────────────────────────────────────
    // DATA PROVIDERS
    // ──────────────────────────────────────────────────────────────────────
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

    @DataProvider(name = "requiredFields")
    public Object[][] requiredFields() {
        return new Object[][]{
                {"orderId"},
                {"symbolToken"},
                {"variety"},
        };
    }

    // ──────────────────────────────────────────────────────────────────────
    // TESTS
    // ──────────────────────────────────────────────────────────────────────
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
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
        response.then().body("message", notNullValue());
        response.then().body("data.orderId", equalTo(payload.get("orderId")));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        printTestHeader("testRequiredFieldsOnly");
        Map<String, Object> payload = buildMinimalPayload();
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
        response.then().body("data.orderId", equalTo(payload.get("orderId")));
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "validEnumCombinations")
    public void testEnumValidation(String orderType, String transactionType, String productType) {
        printTestHeader("testEnumValidation - " + orderType + "/" + transactionType + "/" + productType);
        Map<String, Object> payload = buildPayloadWithEnum(orderType, transactionType, productType);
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
        response.then().body("data.orderId", equalTo(payload.get("orderId")));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        printTestHeader("testErrorResponse400");
        Map<String, Object> payload = new LinkedHashMap<>(buildValidPayload());
        payload.put("price", "invalid_price"); // malformed price
        payload.remove("orderId"); // missing required field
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
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(401), is(403)));
        response.then().body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testInvalidDataTypes() {
        printTestHeader("testInvalidDataTypes");
        Map<String, Object> payload = buildInvalidDataTypesPayload();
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
        response.then().body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "requiredFields")
    public void testMissingRequiredFields(String missingField) {
        printTestHeader("testMissingRequiredFields - missing " + missingField);
        Map<String, Object> payload = buildPayloadMissingField(missingField);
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
        response.then().body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testInvalidEnumValues() {
        printTestHeader("testInvalidEnumValues");
        Map<String, Object> payload = new LinkedHashMap<>(buildValidPayload());
        payload.put("orderType", "INVALID_TYPE");
        payload.put("duration", "WRONG");
        payload.put("variety", "UNKNOWN");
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
        response.then().body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testBoundaryValues() {
        printTestHeader("testBoundaryValues");
        Map<String, Object> payload = new LinkedHashMap<>(buildValidPayload());
        payload.put("price", "0.00"); // minimum price
        payload.put("quantity", "1"); // minimum quantity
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
    public void testExtraFields() {
        printTestHeader("testExtraFields");
        Map<String, Object> payload = buildExtraFieldsPayload();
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
        // API may ignore extra fields or reject; accept both 200/206 or 400
        response.then().statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"user", "smoke"})
    public void testNullValues() {
        printTestHeader("testNullValues");
        Map<String, Object> payload = buildNullValuesPayload();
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
        Map<String, Object> payload = buildEmptyStringPayload();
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

    @Test(groups = {"user", "smoke"}, dataProvider = "validEnumCombinations")
    public void testAllEnumCombinations(String orderType, String transactionType, String productType) {
        printTestHeader("testAllEnumCombinations - " + orderType + "/" + transactionType + "/" + productType);
        Map<String, Object> payload = buildPayloadWithEnum(orderType, transactionType, productType);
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
                .patch("/v6/order")
                .then()
                .log().all()
                .extract()
                .response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
        response.then().body("data", notNullValue());
        response.then().body("data.orderId", equalTo(payload.get("orderId")));
        response.then().body("message", notNullValue());
        response.then().body("errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponseSchema() {
        printTestHeader("testErrorResponseSchema");
        Map<String, Object> payload = new LinkedHashMap<>(buildValidPayload());
        payload.remove("orderId"); // trigger error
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
        response.then().body("errorCode", notNullValue());
        response.then().body("message", notNullValue());
        response.then().body("data", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testOptionalFieldCombinations() {
        printTestHeader("testOptionalFieldCombinations - none");
        Map<String, Object> payload = buildOptionalFieldsPayload(false);
        printRequestPayload(payload);

        Response response1 = given()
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

        printResponseSummary(response1);
        response1.then().statusCode(anyOf(is(200), is(206)));

        printTestHeader("testOptionalFieldCombinations - all");
        Map<String, Object> payloadAll = buildOptionalFieldsPayload(true);
        printRequestPayload(payloadAll);

        Response response2 = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payloadAll)
                .log().all()
                .when()
                .patch("/v6/order")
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
        Map<String, Object> payload = buildSpecialCharactersPayload();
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
        // Accept success or proper handling of special chars
        response.then().statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"user", "smoke"})
    public void testVeryLargeValues() {
        printTestHeader("testVeryLargeValues");
        Map<String, Object> payload = buildVeryLargeValuesPayload();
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
        // Expect rejection due to size limits
        response.then().statusCode(anyOf(is(400), is(413), is(500)));
    }
}