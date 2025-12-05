package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.*;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminOrderV3Placeorder_Test {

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

    // ──────────────────────────────────────────────────────────────
    // Helper methods
    // ──────────────────────────────────────────────────────────────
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
        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "0");
        trailInfo.put("maxTrailCount", "0");
        trailInfo.put("trailCeilingValue", "0");
        trailInfo.put("value", "10.5");
        order.put("trailInfo", trailInfo);

        return order;
    }

    private void printTestHeader(String testName) {
        System.out.println("\n");
        System.out.println("╔══════════════════════════════════════════════════════════════════════════════╗");
        System.out.println("║ TEST: " + testName);
        System.out.println("╠══════════════════════════════════════════════════════════════════════════════╣");
        System.out.println("║ URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");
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

    // ──────────────────────────────────────────────────────────────
    // DataProviders
    // ──────────────────────────────────────────────────────────────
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

    @DataProvider(name = "missingRequiredFields")
    public Object[][] missingRequiredFields() {
        return new Object[][]{
                {"symboltoken"},
                {"tradingsymbol"},
                {"exchange"},
                {"ordertype"},
                {"producttype"},
                {"transactiontype"},
                {"quantity"},
                {"variety"},
                {"duration"},
        };
    }

    @DataProvider(name = "invalidEnumValues")
    public Object[][] invalidEnumValues() {
        return new Object[][]{
                {"ordertype", "INVALID_ORDER"},
                {"exchange", "UNKNOWN_EX"},
                {"producttype", "WRONG_PRODUCT"},
                {"transactiontype", "SIDEWAYS"},
                {"variety", "WRONG_VAR"},
                {"duration", "WRONG_DUR"},
        };
    }

    @DataProvider(name = "boundaryValues")
    public Object[][] boundaryValues() {
        return new Object[][]{
                {"quantity", "0"},
                {"quantity", "1"},
                {"quantity", "999999"},
                {"price", "0.00"},
                {"price", "0.05"},
                {"price", "1000000.00"},
        };
    }

    // ──────────────────────────────────────────────────────────────
    // Test Cases
    // ──────────────────────────────────────────────────────────────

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
                .post("/admin/order/v3/placeOrder")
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
                .post("/admin/order/v3/placeOrder")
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
                .post("/admin/order/v3/placeOrder")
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
                .post("/admin/order/v3/placeOrder")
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
                .headers(getAuthHeadersWithoutToken())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v3/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(anyOf(is(401), is(403)));
        response.then().body("message", notNullValue());
    }

    private Map<String, String> getAuthHeadersWithoutToken() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        return headers;
    }

    @Test(groups = {"admin", "smoke"})
    public void testInvalidDataTypes() {
        printTestHeader("testInvalidDataTypes");
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", 5); // should be string
        payload.put("price", 898.0); // should be string
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v3/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(dataProvider = "missingRequiredFields", groups = {"admin", "smoke"})
    public void testMissingRequiredFields(String missingField) {
        printTestHeader("testMissingRequiredFields - omit " + missingField);
        Map<String, Object> payload = buildValidPayload();
        payload.remove(missingField);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v3/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
        response.then().body("message", notNullValue());
    }

    @Test(dataProvider = "invalidEnumValues", groups = {"admin", "smoke"})
    public void testInvalidEnumValues(String field, String invalidValue) {
        printTestHeader("testInvalidEnumValues - " + field + "=" + invalidValue);
        Map<String, Object> payload = buildValidPayload();
        payload.put(field, invalidValue);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v3/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(dataProvider = "boundaryValues", groups = {"admin", "smoke"})
    public void testBoundaryValues(String field, String value) {
        printTestHeader("testBoundaryValues - " + field + "=" + value);
        Map<String, Object> payload = buildValidPayload();
        payload.put(field, value);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v3/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        // Accept both success and validation failure depending on business rule
        response.then().statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testExtraFields() {
        printTestHeader("testExtraFields");
        Map<String, Object> payload = buildValidPayload();
        payload.put("unexpectedField", "someValue");
        payload.put("anotherOne", 12345);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v3/placeOrder")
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
        payload.put("price", null);
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v3/placeOrder")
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
                .post("/admin/order/v3/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
    }

    @Test(groups = {"admin", "smoke"})
    public void testAllEnumCombinations() {
        printTestHeader("testAllEnumCombinations");
        String[] orderTypes = {"LIMIT", "MARKET", "STOPLOSS_LIMIT"};
        String[] transactionTypes = {"BUY", "SELL"};
        String[] productTypes = {"DELIVERY", "INTRADAY", "MARGIN"};

        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                for (String pt : productTypes) {
                    Map<String, Object> payload = buildValidPayload();
                    payload.put("ordertype", ot);
                    payload.put("transactiontype", tt);
                    payload.put("producttype", pt);
                    System.out.println("\n--- Combination: " + ot + "/" + tt + "/" + pt + " ---");
                    printRequestPayload(payload);

                    Response response = given()
                            .headers(getAuthHeaders())
                            .contentType(ContentType.JSON)
                            .body(payload)
                            .log().all()
                            .when()
                            .post("/admin/order/v3/placeOrder")
                            .then()
                            .log().all()
                            .extract().response();

                    printResponseSummary(response);
                    response.then().statusCode(anyOf(is(200), is(206)));
                }
            }
        }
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
                .post("/admin/order/v3/placeOrder")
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
                .post("/admin/order/v3/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        response.then().statusCode(400);
        response.then().body("status", is(false));
        response.then().body("message", notNullValue());
        response.then().body("errorcode", notNullValue());
        response.then().body("data", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testOptionalFieldCombinations() {
        printTestHeader("testOptionalFieldCombinations");
        // Minimal payload (already tested) + add optional fields gradually
        Map<String, Object> base = buildValidPayload();

        // 1) No optional fields (already minimal)
        Map<String, Object> payload1 = new LinkedHashMap<>(base);
        payload1.keySet().retainAll(Arrays.asList("symboltoken","tradingsymbol","exchange","ordertype","producttype","transactiontype","quantity","variety","duration"));
        System.out.println("\n--- Payload with NO optional fields ---");
        printRequestPayload(payload1);
        Response r1 = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload1)
                .log().all()
                .when()
                .post("/admin/order/v3/placeOrder")
                .then()
                .log().all()
                .extract().response();
        printResponseSummary(r1);
        r1.then().statusCode(anyOf(is(200), is(206)));

        // 2) Some optional fields
        Map<String, Object> payload2 = new LinkedHashMap<>(base);
        payload2.put("disclosedquantity", "5");
        payload2.put("stoploss", "10.0");
        System.out.println("\n--- Payload with SOME optional fields ---");
        printRequestPayload(payload2);
        Response r2 = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload2)
                .log().all()
                .when()
                .post("/admin/order/v3/placeOrder")
                .then()
                .log().all()
                .extract().response();
        printResponseSummary(r2);
        r2.then().statusCode(anyOf(is(200), is(206)));

        // 3) All optional fields (already in base)
        Map<String, Object> payload3 = new LinkedHashMap<>(base);
        System.out.println("\n--- Payload with ALL optional fields (full payload) ---");
        printRequestPayload(payload3);
        Response r3 = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload3)
                .log().all()
                .when()
                .post("/admin/order/v3/placeOrder")
                .then()
                .log().all()
                .extract().response();
        printResponseSummary(r3);
        r3.then().statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testSpecialCharacters() {
        printTestHeader("testSpecialCharacters");
        Map<String, Object> payload = buildValidPayload();
        payload.put("tradingsymbol", "SBIN-€£¥");
        payload.put("symboltoken", "3045");
        payload.put("orderid", "🧪");
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v3/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        // Expect either success or proper validation error
        response.then().statusCode(anyOf(is(200), is(206), is(400)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testVeryLargeValues() {
        printTestHeader("testVeryLargeValues");
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "999999999");
        payload.put("price", "9999999999.99");
        payload.put("symboltoken", "12345678901234567890");
        payload.put("tradingsymbol", "VERYLONGSYMBOL".repeat(50));
        payload.put("strategyCode", "9".repeat(200));
        printRequestPayload(payload);

        Response response = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
                .when()
                .post("/admin/order/v3/placeOrder")
                .then()
                .log().all()
                .extract().response();

        printResponseSummary(response);
        // Expect validation error due to size limits
        response.then().statusCode(anyOf(is(400), is(413)));
    }
}