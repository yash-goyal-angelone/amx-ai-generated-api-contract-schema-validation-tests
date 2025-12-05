package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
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
        order.put("producttype", "INTRADAY");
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
        order.put("symboltoken", "3045");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("exchange", "NSE");
        order.put("ordertype", "LIMIT");
        order.put("producttype", "INTRADAY");
        order.put("transactiontype", "BUY");
        order.put("quantity", "1");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        return order;
    }

    private Map<String, Object> buildPayloadMissingField(String missingField) {
        Map<String, Object> payload = buildValidPayload();
        payload.remove(missingField);
        return payload;
    }

    private Map<String, Object> buildPayloadInvalidEnum(String field, String invalidValue) {
        Map<String, Object> payload = buildValidPayload();
        payload.put(field, invalidValue);
        return payload;
    }

    private Map<String, Object> buildPayloadWrongTypes() {
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", 5);               // should be string
        payload.put("price", 898.0);              // should be string
        payload.put("exitAllPositions", "false"); // should be boolean
        return payload;
    }

    private Map<String, Object> buildPayloadExtraField() {
        Map<String, Object> payload = buildValidPayload();
        payload.put("unknownField", "someValue");
        return payload;
    }

    private Map<String, Object> buildPayloadNullField(String field) {
        Map<String, Object> payload = buildValidPayload();
        payload.put(field, null);
        return payload;
    }

    private Map<String, Object> buildPayloadEmptyString(String field) {
        Map<String, Object> payload = buildValidPayload();
        payload.put(field, "");
        return payload;
    }

    private Map<String, Object> buildPayloadSpecialChars() {
        Map<String, Object> payload = buildValidPayload();
        payload.put("tradingsymbol", "SBIN-€£¥");
        payload.put("symboltoken", "3045");
        return payload;
    }

    private Map<String, Object> buildPayloadLargeValues() {
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "999999");
        payload.put("price", "9999999.99");
        payload.put("tradingsymbol", "SBIN-EQ-" + "X".repeat(1000));
        payload.put("symboltoken", "3045");
        return payload;
    }

    private Map<String, Object> buildPayloadOptionalFields(boolean includeAll) {
        Map<String, Object> payload = buildMinimalPayload();
        if (includeAll) {
            payload.putAll(buildValidPayload());
        }
        return payload;
    }

    // -------------------- Data Providers --------------------

    @DataProvider(name = "requiredFields")
    public Object[][] requiredFieldsProvider() {
        return new Object[][]{
                {"basketID"}, {"disclosedquantity"}, {"duration"}, {"exchange"},
                {"multiplier"}, {"ordertype"}, {"precision"}, {"price"},
                {"producttype"}, {"quantity"}, {"squareoff"}, {"stoploss"},
                {"strategyCode"}, {"symboltoken"}, {"tickSize"},
                {"tradingsymbol"}, {"trailTickYesNo"}, {"trailingStopLoss"},
                {"transactiontype"}, {"triggerprice"}, {"variety"}
        };
    }

    @DataProvider(name = "enumFields")
    public Object[][] enumFieldsProvider() {
        return new Object[][]{
                {"duration", new String[]{"DAY", "IOC", "GTD", "GTC", "EOS"}},
                {"exchange", new String[]{"BSE", "NSE", "NFO", "MCX", "CDS", "NCDEX", "BFO"}},
                {"ordertype", new String[]{"MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET",
                        "SPREAD_ORDER", "2_LEGGED_ORDER", "3_LEGGED_ORDER", "OCO_LIMIT", "OCO_MARKET"}},
                {"producttype", new String[]{"DELIVERY", "CARRYFORWARD", "MARGIN", "INTRADAY",
                        "BO", "CO", "ARB"}},
                {"transactiontype", new String[]{"BUY", "SELL"}},
                {"variety", new String[]{"NORMAL", "STOPLOSS", "AMO", "ROBO", "SETEXIT"}}
        };
    }

    @DataProvider(name = "invalidEnumValues")
    public Object[][] invalidEnumValuesProvider() {
        return new Object[][]{
                {"duration", "WEEKLY"},
                {"exchange", "XYZ"},
                {"ordertype", "FAST"},
                {"producttype", "UNKNOWN"},
                {"transactiontype", "HOLD"},
                {"variety", "INVALID"}
        };
    }

    @DataProvider(name = "enumCombinations")
    public Object[][] enumCombinationsProvider() {
        List<Object[]> combos = new ArrayList<>();
        String[] orderTypes = {"LIMIT", "MARKET", "STOPLOSS_LIMIT"};
        String[] transactionTypes = {"BUY", "SELL"};
        String[] productTypes = {"INTRADAY", "DELIVERY", "MARGIN"};
        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                for (String pt : productTypes) {
                    combos.add(new Object[]{ot, tt, pt});
                }
            }
        }
        return combos.toArray(new Object[0][]);
    }

    // -------------------- Test Cases --------------------

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data.orderid", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "enumFields")
    public void testEnumValidation(String field, String[] validValues) {
        System.out.println("\n=== Test: testEnumValidation - Field: " + field + " ===");
        for (String val : validValues) {
            System.out.println("Testing " + field + " = " + val);
            Map<String, Object> payload = buildValidPayload();
            payload.put(field, val);
            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .log().all()
            .when()
                    .post("/admin/order/v2/placeOrder")
            .then()
                    .log().all()
                    .statusCode(anyOf(is(200), is(206)));
        }
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "requiredFields")
    public void testMissingRequiredFields(String missingField) {
        System.out.println("\n=== Test: testMissingRequiredFields - Missing: " + missingField + " ===");
        Map<String, Object> payload = buildPayloadMissingField(missingField);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("status", is(false))
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "invalidEnumValues")
    public void testInvalidEnumValues(String field, String invalidValue) {
        System.out.println("\n=== Test: testInvalidEnumValues - Field: " + field + " Invalid: " + invalidValue + " ===");
        Map<String, Object> payload = buildPayloadInvalidEnum(field, invalidValue);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("status", is(false));
    }

    @Test(groups = {"admin", "smoke"})
    public void testInvalidDataTypes() {
        System.out.println("\n=== Test: testInvalidDataTypes ===");
        Map<String, Object> payload = buildPayloadWrongTypes();
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("status", is(false));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Test: testErrorResponse400 (malformed request) ===");
        Map<String, Object> payload = new HashMap<>();
        payload.put("symboltoken", "3045"); // only one required field
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("status", is(false));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Test: testErrorResponse401or403 (missing auth) ===");
        Map<String, Object> payload = buildValidPayload();
        given()
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(401), is(403)))
                .body("status", is(false));
    }

    @Test(groups = {"admin", "smoke"})
    public void testBoundaryValues() {
        System.out.println("\n=== Test: testBoundaryValues ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "1");          // minimum quantity
        payload.put("price", "0.05");          // minimum price tick
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testExtraFields() {
        System.out.println("\n=== Test: testExtraFields ===");
        Map<String, Object> payload = buildPayloadExtraField();
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "requiredFields")
    public void testNullValues(String field) {
        System.out.println("\n=== Test: testNullValues - Field: " + field + " ===");
        Map<String, Object> payload = buildPayloadNullField(field);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("status", is(false));
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "requiredFields")
    public void testEmptyStrings(String field) {
        System.out.println("\n=== Test: testEmptyStrings - Field: " + field + " ===");
        Map<String, Object> payload = buildPayloadEmptyString(field);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("status", is(false));
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "enumCombinations")
    public void testAllEnumCombinations(String ordertype, String transactiontype, String producttype) {
        System.out.println("\n=== Test: testAllEnumCombinations - ordertype:" + ordertype +
                " transactiontype:" + transactiontype + " producttype:" + producttype + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", ordertype);
        payload.put("transactiontype", transactiontype);
        payload.put("producttype", producttype);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testResponseSchema() {
        System.out.println("\n=== Test: testResponseSchema ===");
        Map<String, Object> payload = buildValidPayload();
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.isAMO", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponseSchema() {
        System.out.println("\n=== Test: testErrorResponseSchema (trigger 400) ===");
        Map<String, Object> payload = new HashMap<>();
        payload.put("symboltoken", "3045"); // insufficient payload
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(400)
                .body("status", is(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testOptionalFieldCombinations() {
        System.out.println("\n=== Test: testOptionalFieldCombinations - No optional fields ===");
        Map<String, Object> payload = buildPayloadOptionalFields(false);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        System.out.println("\n=== Test: testOptionalFieldCombinations - All optional fields ===");
        Map<String, Object> payloadAll = buildPayloadOptionalFields(true);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payloadAll)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testSpecialCharacters() {
        System.out.println("\n=== Test: testSpecialCharacters ===");
        Map<String, Object> payload = buildPayloadSpecialChars();
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testVeryLargeValues() {
        System.out.println("\n=== Test: testVeryLargeValues ===");
        Map<String, Object> payload = buildPayloadLargeValues();
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206), is(400)));
    }
}