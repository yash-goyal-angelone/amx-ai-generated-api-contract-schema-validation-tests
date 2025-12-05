package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.*;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminOrderV2Placeorder_Test {

    private static String adminToken;
    private static final String CLIENT_ID = "J61939018";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://amxuat.internal.angelone.in";
        setupAdminAuth();
    }

    private void setupAdminAuth() {
        adminToken = System.getProperty("ADMIN_ACCESS_TOKEN");
        if (adminToken == null || adminToken.isEmpty()) {
            throw new RuntimeException("ADMIN_ACCESS_TOKEN not set");
        }
        System.out.println("✓ Admin token loaded");
    }

    // ────────────────────────────────────────────────────────────────
    // Helper methods
    // ────────────────────────────────────────────────────────────────
    private String generateTimestamp() {
        return String.valueOf(System.currentTimeMillis());
    }

    private String generateClientIP() {
        return "192.168.1." + (int) (Math.random() * 255);
    }

    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        return headers;
    }

    private void printTestHeader(String testName) {
        System.out.println("\n");
        System.out.println("╔══════════════════════════════════════════════════════════════════════════════╗");
        System.out.println("║ TEST: " + testName);
        System.out.println("╠══════════════════════════════════════════════════════════════════════════════╣");
        System.out.println("║ URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");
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

    // ────────────────────────────────────────────────────────────────
    // Payload builders
    // ────────────────────────────────────────────────────────────────
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();

        // ✅ Generated directly from YOUR Postman working example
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

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("duration", "DAY");
        order.put("exchange", "NSE");
        order.put("ordertype", "LIMIT");
        order.put("producttype", "DELIVERY");
        order.put("quantity", "1");
        order.put("symboltoken", "3045");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("transactiontype", "BUY");
        order.put("variety", "NORMAL");
        // price is required for LIMIT orders
        order.put("price", "898.0");
        return order;
    }

    // ────────────────────────────────────────────────────────────────
    // DataProviders
    // ────────────────────────────────────────────────────────────────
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
                {"variety"}
        };
    }

    @DataProvider(name = "invalidEnumValues")
    public Object[][] invalidEnumValues() {
        return new Object[][]{
                {"INVALID_ORDER_TYPE", "BUY", "DELIVERY"},
                {"LIMIT", "INVALID_TXN", "DELIVERY"},
                {"LIMIT", "BUY", "INVALID_PRODUCT"},
        };
    }

    // ────────────────────────────────────────────────────────────────
    // Test Cases
    // ────────────────────────────────────────────────────────────────

    @Test(groups = {"admin", "smoke"})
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
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
        response.then().body("status", anyOf(is(true), is(false)));
        response.then().body("message", notNullValue());
        response.then().body("data.orderid", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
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
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(dataProvider = "validEnumCombinations", groups = {"admin", "smoke"})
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
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        printTestHeader("testErrorResponse400");
        Map<String, Object> payload = buildValidPayload();
        // Introduce malformed price
        payload.put("price", "invalid_price");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
        response.then().body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        printTestHeader("testErrorResponse401or403");
        Map<String, Object> payload = buildValidPayload();
        printRequestPayload(payload);

        // Omit Authorization header
        Response response = given()
                .headers(new HashMap<String, String>() {{
                    put("X-Client-Id", CLIENT_ID);
                    put("X-Ts", generateTimestamp());
                    put("X-ClientLocalIP", generateClientIP());
                    put("X-ClientPublicIP", generateClientIP());
                }})
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(401), is(403)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testInvalidDataTypes() {
        printTestHeader("testInvalidDataTypes");
        Map<String, Object> payload = buildValidPayload();
        // Send numeric types where strings are expected
        payload.put("quantity", 5);
        payload.put("price", 898.0);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(dataProvider = "requiredFields", groups = {"admin", "smoke"})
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
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(dataProvider = "invalidEnumValues", groups = {"admin", "smoke"})
    public void testInvalidEnumValues(String ordertype, String transactiontype, String producttype) {
        printTestHeader("testInvalidEnumValues - " + ordertype + "/" + transactiontype + "/" + producttype);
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
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(groups = {"admin", "smoke"})
    public void testBoundaryValues() {
        printTestHeader("testBoundaryValues");
        Map<String, Object> payload = buildValidPayload();
        // Minimum quantity and price
        payload.put("quantity", "1");
        payload.put("price", "0.05");
        // Maximum reasonable values
        payload.put("quantity", "99999");
        payload.put("price", "999999.99");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        // Expect success for max reasonable values, failure for absurd values
        response.then().statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"admin", "smoke"})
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
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        // API may ignore or reject; accept both 200/206 or 400
        response.then().statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testNullValues() {
        printTestHeader("testNullValues");
        Map<String, Object> payload = buildValidPayload();
        payload.put("symboltoken", null);
        payload.put("tradingsymbol", null);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(groups = {"admin", "smoke"})
    public void testEmptyStrings() {
        printTestHeader("testEmptyStrings");
        Map<String, Object> payload = buildValidPayload();
        payload.put("symboltoken", "");
        payload.put("tradingsymbol", "");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(dataProvider = "validEnumCombinations", groups = {"admin", "smoke"})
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
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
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
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
        response.then().body("status", anyOf(is(true), is(false)));
        response.then().body("message", notNullValue());
        response.then().body("data", notNullValue());
        response.then().body("data.orderid", notNullValue());
        response.then().body("data.isAMO", instanceOf(Boolean.class));
        response.then().body("data.script", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponseSchema() {
        printTestHeader("testErrorResponseSchema");
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", "invalid_price");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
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

    @Test(groups = {"admin", "smoke"})
    public void testOptionalFieldCombinations() {
        printTestHeader("testOptionalFieldCombinations - only required");
        Map<String, Object> payload = buildMinimalPayload();
        printRequestPayload(payload);

        Response response1 = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response1);
        response1.then().statusCode(anyOf(is(200), is(206)));

        // Add some optional fields
        payload.put("disclosedquantity", "5");
        payload.put("basketID", "test-" + System.currentTimeMillis());
        payload.put("trailTickYesNo", "YES");
        payload.put("trailingStopLoss", "10.0");
        printTestHeader("testOptionalFieldCombinations - with optional");
        printRequestPayload(payload);

        Response response2 = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response2);
        response2.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testSpecialCharacters() {
        printTestHeader("testSpecialCharacters");
        Map<String, Object> payload = buildValidPayload();
        payload.put("tradingsymbol", "SBIN-€Q@#");
        payload.put("symboltoken", "3045"); // keep valid token
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        // Expect rejection due to invalid symbol format
        response.then().statusCode(anyOf(is(400), is(422)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testVeryLargeValues() {
        printTestHeader("testVeryLargeValues");
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "999999999");
        payload.put("price", "9999999999.99");
        payload.put("tradingsymbol", "SBIN-EQ");
        payload.put("symboltoken", "3045");
        // Very long strings for optional fields
        payload.put("basketID", "B".repeat(1024));
        payload.put("disclosedquantity", "D".repeat(1024));
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        // Expect the API to reject oversized payloads
        response.then().statusCode(anyOf(is(400), is(413)));
    }
}