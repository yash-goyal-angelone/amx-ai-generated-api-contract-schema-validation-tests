package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminBatchV2Placeorder_Test {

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
        headers.put("X-Gm-Id", "GM12345"); // example required header
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        return headers;
    }

    private Map<String, Object> buildValidOrderPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("price", 1500.50);               // Double
        order.put("quantity", 1);                  // Integer
        order.put("squareoff", 0.0);                // Double
        order.put("stoploss", 0.0);                 // Double
        order.put("symboltoken", "2885");           // String
        order.put("exchange", "NSE");               // String
        order.put("tradingsymbol", "INFY-EQ");      // String
        order.put("transactiontype", "BUY");        // Enum String
        order.put("ordertype", "LIMIT");            // Enum String
        order.put("producttype", "INTRADAY");       // Enum String
        order.put("variety", "NORMAL");             // Enum String
        order.put("duration", "DAY");               // Enum String
        order.put("isNewAmoOrder", false);          // Boolean
        order.put("isOrderDelayed", false);         // Boolean
        order.put("isSetExitMultiOrder", false);    // Boolean
        order.put("isAsync", false);                // Boolean (though not part of order, kept for completeness)
        return order;
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", true);
        payload.put("isCustomSorted", false);
        List<Map<String, Object>> orders = new ArrayList<>();
        orders.add(buildValidOrderPayload());
        payload.put("orders", orders);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/batch/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("message", notNullValue())
                .body("data", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/batch/v2/placeOrder");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);
        List<Map<String, Object>> orders = new ArrayList<>();
        Map<String, Object> minimalOrder = new LinkedHashMap<>();
        minimalOrder.put("exchange", "NSE");
        minimalOrder.put("tradingsymbol", "SBIN-EQ");
        minimalOrder.put("transactiontype", "SELL");
        minimalOrder.put("ordertype", "MARKET");
        minimalOrder.put("quantity", 1);
        minimalOrder.put("price", 0.0);
        minimalOrder.put("producttype", "DELIVERY");
        minimalOrder.put("variety", "NORMAL");
        orders.add(minimalOrder);
        payload.put("orders", orders);

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("message", notNullValue())
                .body("data", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Test: testEnumValidation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/batch/v2/placeOrder");

        String[] transactionTypes = {"BUY", "SELL"};
        String[] orderTypes = {"MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET"};

        for (String txn : transactionTypes) {
            for (String ot : orderTypes) {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("id", "enum-" + txn + "-" + ot + "-" + System.currentTimeMillis());
                payload.put("isAsync", false);
                payload.put("isCustomSorted", false);
                Map<String, Object> order = buildValidOrderPayload();
                order.put("transactiontype", txn);
                order.put("ordertype", ot);
                payload.put("orders", Collections.singletonList(order));

                System.out.println("\n--- Subtest: txn=" + txn + ", ordertype=" + ot + " ---");
                System.out.println("Request Payload: " + payload);

                given()
                        .headers(getAuthHeaders())
                        .contentType(ContentType.JSON)
                        .body(payload)
                        .log().all()
                .when()
                        .post("/admin/batch/v2/placeOrder")
                .then()
                        .log().all()
                        .assertThat()
                        .statusCode(anyOf(is(200), is(206)))
                        .body("message", notNullValue())
                        .body("data", notNullValue());
            }
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Test: testErrorResponse400 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/batch/v2/placeOrder");

        Map<String, Object> payload = new LinkedHashMap<>();
        // Intentionally omit required 'id' and use wrong type for price
        payload.put("isAsync", true);
        payload.put("isCustomSorted", false);
        Map<String, Object> badOrder = new LinkedHashMap<>();
        badOrder.put("price", "invalid-price"); // wrong type
        badOrder.put("quantity", "five");       // wrong type
        badOrder.put("exchange", "NSE");
        badOrder.put("tradingsymbol", "TCS-EQ");
        badOrder.put("transactiontype", "BUY");
        badOrder.put("ordertype", "LIMIT");
        badOrder.put("producttype", "INTRADAY");
        badOrder.put("variety", "NORMAL");
        payload.put("orders", Collections.singletonList(badOrder));

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Test: testErrorResponse401or403 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/batch/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        // Omit Authorization header to simulate missing/invalid token
        Map<String, String> headers = new HashMap<>(getAuthHeaders());
        headers.remove("Authorization");

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }
}