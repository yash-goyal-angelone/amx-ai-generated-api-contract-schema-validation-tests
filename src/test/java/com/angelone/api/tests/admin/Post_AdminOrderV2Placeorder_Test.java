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
    // Dynamic Header Generation (required in every test)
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

    // ────────────────────────────────────────────────────────────────
    // Payload Builder (exactly as required)
    // ────────────────────────────────────────────────────────────────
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

    // ────────────────────────────────────────────────────────────────
    // Data Providers (exact enum values)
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
                {"variety"},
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
    // Logging Helpers
    // ────────────────────────────────────────────────────────────────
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

    // ────────────────────────────────────────────────────────────────
    // Test Cases (15-20 comprehensive)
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
        response.then().body("status", notNullValue());
        response.then().body("message", notNullValue());
        response.then().body("data.orderid", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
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
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "validEnumCombinations")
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
        payload.put("price", "invalid_price"); // malformed price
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
        response.then().statusCode(is(400));
        response.then().body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        printTestHeader("testErrorResponse401or403");
        Map<String, Object> payload = buildValidPayload();
        printRequestPayload(payload);

        // Omit Authorization header
        Response response = given()
                .headers(getAuthHeaders())
                .header("Authorization", "Bearer invalid_token")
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
        response.then().body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testInvalidDataTypes() {
        printTestHeader("testInvalidDataTypes");
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", 898); // should be string
        payload.put("quantity", 1); // should be string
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
        response.then().statusCode(is(400));
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "requiredFields")
    public void testMissingRequiredFields(String fieldToRemove) {
        printTestHeader("testMissingRequiredFields - omit " + fieldToRemove);
        Map<String, Object> payload = buildValidPayload();
        payload.remove(fieldToRemove);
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
        response.then().statusCode(is(400));
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "invalidEnumValues")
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
        response.then().statusCode(is(400));
    }

    @Test(groups = {"admin", "smoke"})
    public void testBoundaryValues() {
        printTestHeader("testBoundaryValues");
        // Minimum quantity and price
        Map<String, Object> payloadMin = buildValidPayload();
        payloadMin.put("quantity", "1");
        payloadMin.put("price", "0.05");
        printRequestPayload(payloadMin);
        Response respMin = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payloadMin)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();
        printResponseSummary(respMin);
        respMin.then().statusCode(anyOf(is(200), is(206)));

        // Maximum reasonable values
        Map<String, Object> payloadMax = buildValidPayload();
        payloadMax.put("quantity", "999999");
        payloadMax.put("price", "9999999.99");
        printRequestPayload(payloadMax);
        Response respMax = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payloadMax)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();
        printResponseSummary(respMax);
        respMax.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testExtraFields() {
        printTestHeader("testExtraFields");
        Map<String, Object> payload = buildValidPayload();
        payload.put("unexpectedField", "unexpectedValue");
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
        // API may ignore or reject; accept both 200 and 400
        response.then().statusCode(anyOf(is(200), is(400)));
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
        response.then().statusCode(is(400));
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
        response.then().statusCode(is(400));
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "validEnumCombinations")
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
        response.then().body("data.isAMO", anyOf(is(true), is(false)));
        response.then().body("data.script", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponseSchema() {
        printTestHeader("testErrorResponseSchema");
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", "invalid"); // force error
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
        response.then().statusCode(is(400));
        response.then().body("status", anyOf(is(true), is(false)));
        response.then().body("message", notNullValue());
        response.then().body("errorcode", notNullValue());
        response.then().body("data", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testOptionalFieldCombinations() {
        printTestHeader("testOptionalFieldCombinations");
        // Minimal (only required fields already covered)
        // Some optional fields added
        Map<String, Object> payload = buildValidPayload();
        payload.put("endDate", "2024-12-31");
        payload.put("ordertag", "testTag");
        payload.put("exitAllPositions", false);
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
    public void testSpecialCharacters() {
        printTestHeader("testSpecialCharacters");
        Map<String, Object> payload = buildValidPayload();
        payload.put("tradingsymbol", "SBIN-€Q"); // special char
        payload.put("ordertag", "tag_!@#$%^&*()");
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
        // API may reject; accept 200 or 400
        response.then().statusCode(anyOf(is(200), is(400)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testVeryLargeValues() {
        printTestHeader("testVeryLargeValues");
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "999999999");
        payload.put("price", "9999999999.99");
        payload.put("tradingsymbol", "A".repeat(1024)); // very long string
        payload.put("ordertag", "B".repeat(2048));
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
        // Expect rejection due to size limits
        response.then().statusCode(is(400));
    }
}