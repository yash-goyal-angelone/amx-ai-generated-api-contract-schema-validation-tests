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

    // ==================== Dynamic Header Generation ====================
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

    // ==================== Payload Builder ====================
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

    // ==================== Data Providers ====================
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

    // ==================== Logging Helpers ====================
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

    // ==================== Test Cases ====================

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
        response.then()
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.isAMO", anyOf(is(true), is(false)));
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
    public void testInvalidEnumValues() {
        printTestHeader("testInvalidEnumValues");
        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", "INVALID_ORDER");
        payload.put("transactiontype", "WRONG_SIDE");
        payload.put("producttype", "UNKNOWN_PRODUCT");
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
    public void testErrorResponse400InvalidPrice() {
        printTestHeader("testErrorResponse400InvalidPrice");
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
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401Unauthorized() {
        printTestHeader("testErrorResponse401Unauthorized");
        Map<String, Object> payload = buildValidPayload();
        printRequestPayload(payload);

        // Omit Authorization header
        Map<String, String> headers = new HashMap<>(getAuthHeaders());
        headers.remove("Authorization");

        Response response = given()
                .headers(headers)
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

    @Test(groups = {"admin", "smoke"})
    public void testInvalidDataTypes() {
        printTestHeader("testInvalidDataTypes");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("basketID", 0); // integer instead of string
        payload.put("disclosedquantity", 0);
        payload.put("duration", "DAY");
        payload.put("exchange", "NSE");
        payload.put("multiplier", 1);
        payload.put("ordertype", "LIMIT");
        payload.put("precision", 2);
        payload.put("price", 898.0); // double instead of string
        payload.put("producttype", "DELIVERY");
        payload.put("quantity", 1); // integer
        payload.put("squareoff", 0.0);
        payload.put("stoploss", 0.0);
        payload.put("strategyCode", 0);
        payload.put("symboltoken", "3045");
        payload.put("tickSize", 0.05);
        payload.put("tradingsymbol", "SBIN-EQ");
        payload.put("trailTickYesNo", "NO");
        payload.put("trailingStopLoss", 0.0);
        payload.put("transactiontype", "BUY");
        payload.put("triggerprice", 0.0);
        payload.put("variety", "NORMAL");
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
        payload.put("quantity", "1"); // minimum quantity
        payload.put("price", "0.05"); // minimum price tick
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
    public void testExtraFields() {
        printTestHeader("testExtraFields");
        Map<String, Object> payload = buildValidPayload();
        payload.put("extraField", "unexpected");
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
    public void testEmptyStringValues() {
        printTestHeader("testEmptyStringValues");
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
        // Reuse same logic as testEnumValidation – ensures coverage of all combos
        testEnumValidation(ordertype, transactiontype, producttype);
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
        response.then()
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.isAMO", anyOf(is(true), is(false)))
                .body("data.script", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponseSchema() {
        printTestHeader("testErrorResponseSchema");
        Map<String, Object> payload = buildValidPayload();
        payload.remove("symboltoken"); // trigger error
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
        response.then()
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testOptionalFieldCombinations() {
        printTestHeader("testOptionalFieldCombinations - minimal");
        // Minimal (only required fields)
        Map<String, Object> minimal = new LinkedHashMap<>();
        minimal.put("symboltoken", "3045");
        minimal.put("tradingsymbol", "SBIN-EQ");
        minimal.put("exchange", "NSE");
        minimal.put("ordertype", "LIMIT");
        minimal.put("producttype", "DELIVERY");
        minimal.put("transactiontype", "BUY");
        minimal.put("quantity", "1");
        minimal.put("variety", "NORMAL");
        minimal.put("duration", "DAY");
        printRequestPayload(minimal);

        Response respMin = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(minimal)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(respMin);
        respMin.then().statusCode(anyOf(is(200), is(206)));

        printTestHeader("testOptionalFieldCombinations - full");
        Map<String, Object> full = buildValidPayload();
        printRequestPayload(full);

        Response respFull = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(full)
                .log().all()
                .when()
                .post("/admin/order/v2/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(respFull);
        respFull.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testSpecialCharacters() {
        printTestHeader("testSpecialCharacters");
        Map<String, Object> payload = buildValidPayload();
        payload.put("tradingsymbol", "SBIN-EQ!@#");
        payload.put("symboltoken", "3045");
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
        // Expect either success (if API sanitises) or 400
        response.then().statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testVeryLargeValues() {
        printTestHeader("testVeryLargeValues");
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "999999");
        payload.put("price", "9999999.99");
        payload.put("ordertag", String.join("", Collections.nCopies(1000, "A")));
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
        response.then().statusCode(anyOf(is(400), is(413)));
    }
}