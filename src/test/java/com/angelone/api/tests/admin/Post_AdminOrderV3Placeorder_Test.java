package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.testng.annotations.DataProvider;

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
        String ts = generateTimestamp();

        order.put("basketID", "test-" + ts);
        order.put("disclosedquantity", "1");
        order.put("duration", "DAY");
        order.put("endDate", "2024-12-31");
        order.put("exchange", "NSE");
        order.put("exitAllPositions", false);
        order.put("ltp", "1500.0");
        order.put("multiplier", "1");
        order.put("orderValidityDate", "test-" + ts);
        order.put("ordertag", "tag123");
        order.put("ordertype", "MARKET");
        order.put("precision", "2");
        order.put("price", "1500.0");
        order.put("producttype", "DELIVERY");
        order.put("quantity", "1");
        order.put("squareoff", "0");
        order.put("stoploss", "0");
        order.put("stoplossprice", "0");
        order.put("stoplosstriggerprice", "0");
        order.put("strategyCode", "0");
        order.put("subSource", "ARQ");
        order.put("symboltoken", "3045");
        order.put("targetprice", "0");
        order.put("targettriggerprice", "0");
        order.put("tickSize", "0");
        order.put("tradingsymbol", "SBIN-EQ");

        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "1500.0");
        trailInfo.put("maxTrailCount", "10");
        trailInfo.put("trailCeilingValue", "2000");
        trailInfo.put("value", "10.5");
        order.put("trailInfo", trailInfo);

        order.put("trailTickYesNo", "YES");
        order.put("trailingStopLoss", "0");
        order.put("transactiontype", "BUY");
        order.put("triggerprice", "0");
        order.put("variety", "NORMAL");
        return order;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("symboltoken", "3045");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("exchange", "NSE");
        order.put("ordertype", "MARKET");
        order.put("producttype", "DELIVERY");
        order.put("transactiontype", "BUY");
        order.put("quantity", "1");
        order.put("price", "1500.0");
        order.put("variety", "NORMAL");
        return order;
    }

    private Map<String, Object> buildInvalidPayload() {
        Map<String, Object> order = buildValidPayload();
        order.remove("symboltoken"); // missing required field
        return order;
    }

    private Map<String, Object> buildBoundaryPayload(String quantity, String price) {
        Map<String, Object> order = buildMinimalPayload();
        order.put("quantity", quantity);
        order.put("price", price);
        return order;
    }

    // ==================== SUCCESS SCENARIOS ====================

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testWithOptionalFieldsVariant1() {
        System.out.println("\n=== Test: testWithOptionalFieldsVariant1 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        payload.put("ordertag", "optionalTag");
        payload.put("disclosedquantity", "2");
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @DataProvider(name = "enumCombinations")
    public Object[][] enumCombinations() {
        return new Object[][]{
                {"LIMIT", "BUY", "DELIVERY"},
                {"MARKET", "SELL", "INTRADAY"},
                {"STOPLOSS_LIMIT", "BUY", "CARRYFORWARD"},
                {"STOPLOSS_MARKET", "SELL", "MARGIN"}
        };
    }

    @Test(dataProvider = "enumCombinations", groups = {"admin", "smoke"})
    public void testAllValidEnumCombinations(String orderType, String transactionType, String productType) {
        System.out.println("\n=== Test: testAllValidEnumCombinations - ordertype=" + orderType +
                ", transactiontype=" + transactionType + ", producttype=" + productType + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", orderType);
        payload.put("transactiontype", transactionType);
        payload.put("producttype", productType);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testIdempotency() {
        System.out.println("\n=== Test: testIdempotency ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("First request payload: " + payload);

        Response first = given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .extract().response();

        System.out.println("Second request (same payload)...");
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("orderid", equalTo(first.path("orderid")));
    }

    // ==================== DATA TYPE VALIDATION ====================

    @Test(groups = {"admin", "smoke"})
    public void testWrongDataType_NumberAsString() {
        System.out.println("\n=== Test: testWrongDataType_NumberAsString ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("price", 1500); // number instead of string
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testWrongDataType_StringAsNumber() {
        System.out.println("\n=== Test: testWrongDataType_StringAsNumber ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", 5); // integer instead of string
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testNullRequiredFields() {
        System.out.println("\n=== Test: testNullRequiredFields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("symboltoken", null);
        System.out.println("Payload with null symboltoken: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEmptyStringsRequired() {
        System.out.println("\n=== Test: testEmptyStringsRequired ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("tradingsymbol", "");
        System.out.println("Payload with empty tradingsymbol: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ==================== BOUNDARY TESTING ====================

    @Test(groups = {"admin", "smoke"})
    public void testMinimumBoundaryValues() {
        System.out.println("\n=== Test: testMinimumBoundaryValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildBoundaryPayload("1", "0.01");
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testNegativeValues() {
        System.out.println("\n=== Test: testNegativeValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildBoundaryPayload("-1", "-100.00");
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testZeroAndVeryLargeValues() {
        System.out.println("\n=== Test: testZeroAndVeryLargeValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        // Zero quantity (should fail)
        Map<String, Object> zeroPayload = buildBoundaryPayload("0", "1500.0");
        System.out.println("Zero quantity payload: " + zeroPayload);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(zeroPayload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400);

        // Very large quantity
        Map<String, Object> largePayload = buildBoundaryPayload("999999", "9999999.99");
        System.out.println("Very large payload: " + largePayload);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(largePayload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    // ==================== REQUIRED FIELD MISSING ====================

    @DataProvider(name = "requiredFields")
    public Object[][] requiredFields() {
        return new Object[][]{
                {"symboltoken"},
                {"tradingsymbol"},
                {"exchange"},
                {"ordertype"},
                {"producttype"},
                {"transactiontype"},
                {"quantity"},
                {"price"},
                {"variety"}
        };
    }

    @Test(dataProvider = "requiredFields", groups = {"admin", "smoke"})
    public void testMissingEachRequiredField(String fieldToRemove) {
        System.out.println("\n=== Test: testMissingEachRequiredField - removing " + fieldToRemove + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.remove(fieldToRemove);
        System.out.println("Payload without " + fieldToRemove + ": " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    // ==================== ENUM VALIDATION ====================

    @Test(groups = {"admin", "smoke"})
    public void testInvalidEnumValues() {
        System.out.println("\n=== Test: testInvalidEnumValues ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", "INVALID_TYPE");
        payload.put("producttype", "UNKNOWN");
        payload.put("variety", "AMO"); // not allowed for this endpoint
        System.out.println("Payload with invalid enums: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumCaseSensitivity() {
        System.out.println("\n=== Test: testEnumCaseSensitivity ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", "market"); // lower case should be rejected
        payload.put("transactiontype", "buy"); // lower case
        System.out.println("Payload with lower case enums: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400);
    }

    @DataProvider(name = "varietyValues")
    public Object[][] varietyValues() {
        return new Object[][]{
                {"NORMAL"},
                {"STOPLOSS"},
                {"ROBO"}
        };
    }

    @Test(dataProvider = "varietyValues", groups = {"admin", "smoke"})
    public void testAllVarietyValues(String variety) {
        System.out.println("\n=== Test: testAllVarietyValues - variety=" + variety + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("variety", variety);
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    // ==================== ERROR SCENARIOS ====================

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400_MalformedData() {
        System.out.println("\n=== Test: testErrorResponse400_MalformedData ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("price", "abcde"); // non‑numeric string
        System.out.println("Payload with malformed price: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401_MissingToken() {
        System.out.println("\n=== Test: testErrorResponse401_MissingToken ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeadersWithoutToken())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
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
    public void testErrorResponse403_InvalidToken() {
        System.out.println("\n=== Test: testErrorResponse403_InvalidToken ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Payload: " + payload);

        Map<String, String> headers = new HashMap<>(getAuthHeaders());
        headers.put("Authorization", "Bearer INVALID_TOKEN");

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse422_BusinessRuleViolation() {
        System.out.println("\n=== Test: testErrorResponse422_BusinessRuleViolation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        // Example: quantity exceeds allowed limit for the instrument
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "1000000"); // excessively large
        System.out.println("Payload with business rule violation: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(400), is(422)))
                .body("message", notNullValue());
    }

    // ==================== RESPONSE VALIDATION ====================

    @Test(groups = {"admin", "smoke"})
    public void testResponseSchemaOnSuccess() {
        System.out.println("\n=== Test: testResponseSchemaOnSuccess ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.script", notNullValue())
                .body("data.isAMO", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponseSchema() {
        System.out.println("\n=== Test: testErrorResponseSchema ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildInvalidPayload(); // missing required field
        System.out.println("Invalid payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue());
    }

    // ==================== EDGE CASES ====================

    @Test(groups = {"admin", "smoke"})
    public void testExtraUnknownFields() {
        System.out.println("\n=== Test: testExtraUnknownFields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.put("unknownField1", "someValue");
        payload.put("extraInfo", 12345);
        System.out.println("Payload with extra fields: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testVeryLongStrings() {
        System.out.println("\n=== Test: testVeryLongStrings ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        String longString = "A".repeat(1200);
        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertag", longString);
        payload.put("strategyCode", longString);
        System.out.println("Payload with very long strings (length=" + longString.length() + ")");

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }
}