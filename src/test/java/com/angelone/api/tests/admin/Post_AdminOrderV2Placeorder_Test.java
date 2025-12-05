package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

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

    // 🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴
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
    // 🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴🔴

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
                .body("data.orderid", notNullValue())
                .body("data.script", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        Map<String, Object> payload = buildValidPayload();

        // Keep only mandatory fields (as per schema)
        payload.keySet().retainAll(java.util.Arrays.asList(
                "symboltoken", "tradingsymbol", "exchange", "ordertype",
                "producttype", "transactiontype", "quantity", "variety", "duration"));

        System.out.println("Request Payload (minimal): " + payload);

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
    public void testEnumValidation() {
        System.out.println("\n=== Test: testEnumValidation ===");
        String[] orderTypes = {"MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET"};
        String[] transactionTypes = {"BUY", "SELL"};
        String[] productTypes = {"DELIVERY", "CARRYFORWARD", "MARGIN", "INTRADAY", "BO", "CO", "ARB"};

        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                for (String pt : productTypes) {
                    Map<String, Object> payload = buildValidPayload();
                    payload.put("ordertype", ot);
                    payload.put("transactiontype", tt);
                    payload.put("producttype", pt);
                    System.out.println("Payload enum combo: ordertype=" + ot + ", transactiontype=" + tt + ", producttype=" + pt);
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
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Test: testErrorResponse400 ===");
        Map<String, Object> payload = buildValidPayload();
        // Introduce malformed price (non‑numeric string)
        payload.put("price", "invalid_price");
        System.out.println("Malformed payload: " + payload);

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
                .body("message", notNullValue())
                .body("status", is(false));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Test: testErrorResponse401or403 ===");
        Map<String, Object> payload = buildValidPayload();

        // Omit Authorization header
        given()
                .headers(getAuthHeadersWithoutAuth())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue())
                .body("status", is(false));
    }

    private Map<String, String> getAuthHeadersWithoutAuth() {
        Map<String, String> headers = new HashMap<>();
        // Include all required headers except Authorization
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        return headers;
    }

    @Test(groups = {"admin", "smoke"})
    public void testInvalidDataTypes() {
        System.out.println("\n=== Test: testInvalidDataTypes ===");
        Map<String, Object> payload = buildValidPayload();
        // quantity should be string, send as integer
        payload.put("quantity", 5);
        // price should be string, send as double
        payload.put("price", 1234.56);
        System.out.println("Payload with wrong data types: " + payload);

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

    @DataProvider(name = "missingFieldsProvider")
    public Object[][] missingFieldsProvider() {
        return new Object[][]{
                {"symboltoken"},
                {"tradingsymbol"},
                {"exchange"},
                {"ordertype"},
                {"producttype"},
                {"transactiontype"},
                {"quantity"},
                {"variety"},
                {"duration"}
        };
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "missingFieldsProvider")
    public void testMissingRequiredFields(String missingField) {
        System.out.println("\n=== Test: testMissingRequiredFields - missing " + missingField + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.remove(missingField);
        System.out.println("Payload without " + missingField + ": " + payload);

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
    public void testInvalidEnumValues() {
        System.out.println("\n=== Test: testInvalidEnumValues ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", "INVALID_TYPE");
        payload.put("producttype", "UNKNOWN");
        payload.put("transactiontype", "WRONG");
        System.out.println("Payload with invalid enums: " + payload);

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
    public void testBoundaryValues() {
        System.out.println("\n=== Test: testBoundaryValues ===");
        // Minimum quantity and price
        Map<String, Object> minPayload = buildValidPayload();
        minPayload.put("quantity", "1");
        minPayload.put("price", "0.05");
        System.out.println("Min boundary payload: " + minPayload);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(minPayload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .statusCode(anyOf(is(200), is(206)));

        // Maximum reasonable values
        Map<String, Object> maxPayload = buildValidPayload();
        maxPayload.put("quantity", "99999");
        maxPayload.put("price", "999999.99");
        System.out.println("Max boundary payload: " + maxPayload);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(maxPayload)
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
        Map<String, Object> payload = buildValidPayload();
        payload.put("unexpectedField", "surprise");
        System.out.println("Payload with extra field: " + payload);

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
    public void testNullValues() {
        System.out.println("\n=== Test: testNullValues ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", null);
        System.out.println("Payload with null price: " + payload);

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
    public void testEmptyStrings() {
        System.out.println("\n=== Test: testEmptyStrings ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("tradingsymbol", "");
        System.out.println("Payload with empty tradingsymbol: " + payload);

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

    @DataProvider(name = "enumCombinationProvider")
    public Object[][] enumCombinationProvider() {
        String[] orderTypes = {"MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET"};
        String[] transactionTypes = {"BUY", "SELL"};
        String[] productTypes = {"DELIVERY", "CARRYFORWARD", "MARGIN"};
        Object[][] data = new Object[orderTypes.length * transactionTypes.length * productTypes.length][];
        int idx = 0;
        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                for (String pt : productTypes) {
                    data[idx++] = new Object[]{ot, tt, pt};
                }
            }
        }
        return data;
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "enumCombinationProvider")
    public void testAllEnumCombinations(String ordertype, String transactiontype, String producttype) {
        System.out.println("\n=== Test: testAllEnumCombinations - " + ordertype + ", " + transactiontype + ", " + producttype + " ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("ordertype", ordertype);
        payload.put("transactiontype", transactiontype);
        payload.put("producttype", producttype);
        System.out.println("Payload: " + payload);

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
                .body("data.script", notNullValue())
                .body("errorcode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponseSchema() {
        System.out.println("\n=== Test: testErrorResponseSchema ===");
        Map<String, Object> payload = buildValidPayload();
        payload.put("price", "bad_price");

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
                .body("data", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testOptionalFieldCombinations() {
        System.out.println("\n=== Test: testOptionalFieldCombinations - No optional fields ===");
        Map<String, Object> payload = buildValidPayload();
        // Remove all optional fields present in the example
        payload.keySet().removeAll(java.util.Arrays.asList(
                "basketID", "disclosedquantity", "multiplier", "precision",
                "squareoff", "stoploss", "strategyCode", "tickSize",
                "trailTickYesNo", "trailingStopLoss", "triggerprice"));
        System.out.println("Payload without optional fields: " + payload);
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
        Map<String, Object> fullPayload = buildValidPayload(); // includes all optional fields already
        System.out.println("Full payload: " + fullPayload);
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(fullPayload)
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
        Map<String, Object> payload = buildValidPayload();
        payload.put("tradingsymbol", "SBIN-€£¥");
        payload.put("symboltoken", "3045"); // token stays numeric
        System.out.println("Payload with special chars: " + payload);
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
        Map<String, Object> payload = buildValidPayload();
        payload.put("quantity", "999999999");
        payload.put("price", "9999999999.99");
        payload.put("tradingsymbol", "SBIN-EQ".repeat(100)); // very long string
        System.out.println("Payload with very large values: " + payload);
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