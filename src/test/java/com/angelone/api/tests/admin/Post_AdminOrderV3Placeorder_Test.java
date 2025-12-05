package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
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

    // -------------------- Payload Builders --------------------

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

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("duration", "DAY");
        order.put("exchange", "NSE");
        order.put("ordertype", "LIMIT");
        order.put("price", "898.0");
        order.put("producttype", "DELIVERY");
        order.put("quantity", "1");
        order.put("symboltoken", "3045");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("transactiontype", "BUY");
        order.put("variety", "NORMAL");
        return order;
    }

    private Map<String, Object> buildPayloadWithExtraField() {
        Map<String, Object> order = buildValidPayload();
        order.put("unexpectedField", "surprise");
        return order;
    }

    private Map<String, Object> buildPayloadWithNullField(String field) {
        Map<String, Object> order = buildValidPayload();
        order.put(field, null);
        return order;
    }

    private Map<String, Object> buildPayloadWithEmptyString(String field) {
        Map<String, Object> order = buildValidPayload();
        order.put(field, "");
        return order;
    }

    private Map<String, Object> buildPayloadWithInvalidEnum(String field, String invalidValue) {
        Map<String, Object> order = buildValidPayload();
        order.put(field, invalidValue);
        return order;
    }

    private Map<String, Object> buildPayloadWithWrongType(String field, Object wrongValue) {
        Map<String, Object> order = buildValidPayload();
        order.put(field, wrongValue);
        return order;
    }

    private Map<String, Object> buildLargeValuePayload() {
        Map<String, Object> order = buildValidPayload();
        order.put("quantity", "999999");
        order.put("price", "9999999.99");
        order.put("symboltoken", "999999");
        order.put("tradingsymbol", "LONGSYMBOL-EXTRA-CHARS-1234567890-ABCDEFGHIJKLMNOPQRSTUVWXYZ");
        return order;
    }

    // -------------------- DataProviders --------------------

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
                {"duration"},
                {"exchange"},
                {"ordertype"},
                {"price"},
                {"producttype"},
                {"quantity"},
                {"symboltoken"},
                {"tradingsymbol"},
                {"transactiontype"},
                {"variety"},
        };
    }

    // -------------------- Test Cases --------------------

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
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.isAMO", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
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
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(dataProvider = "validEnumCombinations", groups = {"admin", "smoke"})
    public void testEnumValidation(String ordertype, String transactiontype, String producttype) {
        System.out.println("\n=== Test: testEnumValidation - " + ordertype + "/" + transactiontype + "/" + producttype + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", ordertype);
        payload.put("transactiontype", transactiontype);
        payload.put("producttype", producttype);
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
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testInvalidEnumValues() {
        System.out.println("\n=== Test: testInvalidEnumValues ===");
        Map<String, Object> payload = buildInvalidEnumPayload();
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
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    private Map<String, Object> buildInvalidEnumPayload() {
        Map<String, Object> order = buildValidPayload();
        order.put("ordertype", "INVALID_ORDER_TYPE");
        order.put("transactiontype", "WRONG_TXN");
        order.put("producttype", "UNKNOWN_PRODUCT");
        return order;
    }

    @Test(dataProvider = "requiredFields", groups = {"admin", "smoke"})
    public void testMissingRequiredFields(String missingField) {
        System.out.println("\n=== Test: testMissingRequiredFields - missing " + missingField + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.remove(missingField);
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
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testInvalidDataTypes() {
        System.out.println("\n=== Test: testInvalidDataTypes ===");
        Map<String, Object> payload = buildValidPayload();
        // price should be string, send number
        payload.put("price", 898.0);
        // quantity should be string, send integer
        payload.put("quantity", 5);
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
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Test: testErrorResponse400 ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("symboltoken", "3045"); // only one required field, missing many others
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
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Test: testErrorResponse401or403 ===");
        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        // Omit Authorization header
        given()
                .headers(getAuthHeadersWithoutAuth())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }

    private Map<String, String> getAuthHeadersWithoutAuth() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        return headers;
    }

    @Test(groups = {"admin", "smoke"})
    public void testBoundaryValues() {
        System.out.println("\n=== Test: testBoundaryValues ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "1"); // minimum quantity
        payload.put("price", "0.05"); // minimum price step
        System.out.println("Request Payload (min values): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));

        // Max values (reasonable upper limits)
        payload.put("quantity", "9999");
        payload.put("price", "999999.99");
        System.out.println("Request Payload (max values): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testExtraFields() {
        System.out.println("\n=== Test: testExtraFields ===");
        Map<String, Object> payload = buildPayloadWithExtraField();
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
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testNullValues() {
        System.out.println("\n=== Test: testNullValues ===");
        String[] fieldsToNull = {"symboltoken", "tradingsymbol", "exchange"};
        for (String field : fieldsToNull) {
            System.out.println("Testing null for field: " + field);
            Map<String, Object> payload = buildPayloadWithNullField(field);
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
                    .assertThat()
                    .statusCode(400)
                    .body("message", notNullValue());
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testEmptyStrings() {
        System.out.println("\n=== Test: testEmptyStrings ===");
        String[] fieldsToEmpty = {"symboltoken", "tradingsymbol", "exchange"};
        for (String field : fieldsToEmpty) {
            System.out.println("Testing empty string for field: " + field);
            Map<String, Object> payload = buildPayloadWithEmptyString(field);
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
                    .assertThat()
                    .statusCode(400)
                    .body("message", notNullValue());
        }
    }

    @Test(dataProvider = "validEnumCombinations", groups = {"admin", "smoke"})
    public void testAllEnumCombinations(String ordertype, String transactiontype, String producttype) {
        System.out.println("\n=== Test: testAllEnumCombinations - " + ordertype + "/" + transactiontype + "/" + producttype + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", ordertype);
        payload.put("transactiontype", transactiontype);
        payload.put("producttype", producttype);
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
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testResponseSchema() {
        System.out.println("\n=== Test: testResponseSchema ===");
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
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.isAMO", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponseSchema() {
        System.out.println("\n=== Test: testErrorResponseSchema ===");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("symboltoken", "3045"); // insufficient payload to trigger error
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
                .assertThat()
                .statusCode(400)
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testOptionalFieldCombinations() {
        System.out.println("\n=== Test: testOptionalFieldCombinations ===");
        // No optional fields (already minimal payload)
        Map<String, Object> minimal = buildMinimalPayload();
        System.out.println("Minimal Payload: " + minimal);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(minimal)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        // Some optional fields added
        Map<String, Object> withOptionals = buildValidPayload();
        withOptionals.remove("trailInfo"); // remove nested optional
        System.out.println("Payload without trailInfo: " + withOptionals);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(withOptionals)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testSpecialCharacters() {
        System.out.println("\n=== Test: testSpecialCharacters ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("tradingsymbol", "SBIN-€-EQ");
        payload.put("symboltoken", "3045");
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
                .assertThat()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testVeryLargeValues() {
        System.out.println("\n=== Test: testVeryLargeValues ===");
        Map<String, Object> payload = buildLargeValuePayload();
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
                .assertThat()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }
}