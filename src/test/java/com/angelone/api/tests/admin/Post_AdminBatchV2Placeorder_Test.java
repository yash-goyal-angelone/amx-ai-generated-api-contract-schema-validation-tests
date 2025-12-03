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

    // ---------- Dynamic Header Generation ----------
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

    // ---------- Payload Builders ----------
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", true);

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("tradingsymbol", "INFY-EQ");
        order.put("symboltoken", "2885");
        order.put("quantity", "5");
        order.put("price", "1500.50");
        order.put("ordertype", "LIMIT");
        order.put("transactiontype", "BUY");
        order.put("variety", "NORMAL");
        order.put("producttype", "INTRADAY");
        order.put("duration", "DAY");
        order.put("orderValidityDate", "2025-12-31");
        order.put("disclosedquantity", "0");
        order.put("ltp", "1498.00");
        order.put("mpp", "0");
        order.put("multiplier", "1");
        order.put("precision", "2");
        order.put("tickSize", "0.05");
        order.put("targetPrice", "1550.00");
        order.put("stopLossPrice", "1450.00");
        order.put("stopLossTriggerPrice", "1450.00");
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0.0");
        order.put("squareoff", "0.0");
        order.put("stoploss", "0.0");
        order.put("strategyCode", "0");
        order.put("guiOrdId", "GUI12345");
        order.put("isNewAmoOrder", false);
        order.put("isOrderDelayed", false);
        order.put("isSetExitMultiOrder", false);
        order.put("setExitGuiOrderId", "SE-001");
        order.put("setExitOrderType", "LIMIT");
        order.put("retryGuiOrdId", "RETRY001");
        order.put("targetTriggerPrice", "1550.00");
        order.put("triggerprice", "0.0");
        order.put("ordertag", "testTag");
        order.put("basketID", "BASKET01");
        order.put("acPosSqrOffFlag", "N");
        order.put("priceFeedData", new LinkedHashMap<String, String>() {{
            put("highCircuitPrice", "1600.00");
            put("lowCircuitPrice", "1400.00");
            put("ltp", "1500.50");
            put("priceFeedLastUpdateTime", String.valueOf(System.currentTimeMillis()));
        }});
        order.put("trailInfo", new LinkedHashMap<String, String>() {{
            put("ltp", "1500.50");
            put("maxTrailCount", "5");
            put("trailCeilingValue", "1600.00");
            put("value", "10");
        }});

        payload.put("orders", Collections.singletonList(order));
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "min-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("symboltoken", "3045");
        order.put("quantity", "1");
        order.put("price", "600.00");
        order.put("ordertype", "MARKET");
        order.put("transactiontype", "BUY");
        order.put("variety", "NORMAL");
        order.put("producttype", "DELIVERY");
        order.put("duration", "DAY");

        payload.put("orders", Collections.singletonList(order));
        return payload;
    }

    private Map<String, Object> buildEnumPayload(String ordertype, String transactiontype) {
        Map<String, Object> payload = buildValidPayload();
        List<Map<String, Object>> orders = (List<Map<String, Object>>) payload.get("orders");
        Map<String, Object> order = orders.get(0);
        order.put("ordertype", ordertype);
        order.put("transactiontype", transactiontype);
        return payload;
    }

    // ---------- Test Cases ----------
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
                .body("data", notNullValue())
                .body("data.size()", greaterThanOrEqualTo(0));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/batch/v2/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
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

        String[][] combos = {
                {"MARKET", "BUY"},
                {"LIMIT", "SELL"},
                {"STOPLOSS_LIMIT", "BUY"},
                {"STOPLOSS_MARKET", "SELL"}
        };

        for (String[] combo : combos) {
            String ordertype = combo[0];
            String transactiontype = combo[1];
            System.out.println("\n--- Subtest: ordertype=" + ordertype + ", transactiontype=" + transactiontype + " ---");
            Map<String, Object> payload = buildEnumPayload(ordertype, transactiontype);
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

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Test: testErrorResponse400 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/batch/v2/placeOrder");

        Map<String, Object> invalidPayload = new LinkedHashMap<>();
        invalidPayload.put("id", "invalid-" + System.currentTimeMillis());
        invalidPayload.put("isAsync", false);
        invalidPayload.put("isCustomSorted", false);
        invalidPayload.put("dummyField", "shouldBeIgnored");
        System.out.println("Request Payload (invalid): " + invalidPayload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(invalidPayload)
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

        Map<String, String> headersWithoutAuth = new HashMap<>(getAuthHeaders());
        headersWithoutAuth.remove("Authorization");

        given()
                .headers(headersWithoutAuth)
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