package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminBatchV2Placeorder_Test {

    private static String adminToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";
        setupAdminAuth();
    }

    private void setupAdminAuth() {
        // Get admin token from system property
        adminToken = System.getProperty("ADMIN_ACCESS_TOKEN");
        if (adminToken == null || adminToken.isEmpty()) {
            throw new RuntimeException("ADMIN_ACCESS_TOKEN not set");
        }
        System.out.println("✓ Admin token loaded");
    }

    /**
     * Helper to build a realistic order object.
     * Overrides can be supplied to change specific fields per test.
     */
    private Map<String, Object> buildOrder(Map<String, Object> overrides) {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("acPosSqrOffFlag", "N");
        order.put("basketID", "BASKET123");
        order.put("disclosedquantity", "0");
        order.put("duration", "DAY");
        order.put("endDate", "2025-12-31");
        order.put("exchange", "NSE");
        order.put("guiOrdId", "GUI-" + System.currentTimeMillis());
        order.put("isNewAmoOrder", false);
        order.put("isOrderDelayed", false);
        order.put("isSetExitMultiOrder", false);
        order.put("ltp", "0");
        order.put("mpp", "0");
        order.put("multiplier", "1");
        order.put("orderValidityDate", "");
        order.put("ordertag", "testTag");
        order.put("ordertype", "LIMIT");
        order.put("precision", "2");
        order.put("price", "1500.00");
        order.put("producttype", "INTRADAY");
        order.put("quantity", "1");
        order.put("retryGuiOrdId", "");
        order.put("setExitGuiOrderId", "");
        order.put("setExitOrderType", "");
        order.put("squareoff", "0");
        order.put("stopLossPrice", "0");
        order.put("stopLossTriggerPrice", "0");
        order.put("stoploss", "0");
        order.put("strategyCode", "0");
        order.put("symboltoken", "12345");
        order.put("targetPrice", "0");
        order.put("targetTriggerPrice", "0");
        order.put("tickSize", "0");
        order.put("tradingsymbol", "INFY-EQ");
        order.put("trailInfo", new LinkedHashMap<String, Object>());
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0");
        order.put("transactiontype", "BUY");
        order.put("triggerprice", "0");
        order.put("variety", "NORMAL");
        // Apply overrides
        if (overrides != null) {
            order.putAll(overrides);
        }
        return order;
    }

    /**
     * Builds a full valid batch request payload.
     */
    private Map<String, Object> buildFullBatchPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", true);
        payload.put("isCustomSorted", false);
        List<Map<String, Object>> orders = new ArrayList<>();
        orders.add(buildOrder(null));
        // Add a second order with slight variations
        Map<String, Object> secondOverrides = new HashMap<>();
        secondOverrides.put("tradingsymbol", "SBIN-EQ");
        secondOverrides.put("price", "550.00");
        secondOverrides.put("quantity", "2");
        orders.add(buildOrder(secondOverrides));
        payload.put("orders", orders);
        return payload;
    }

    /**
     * Builds a minimal valid batch request payload (only required fields).
     */
    private Map<String, Object> buildMinimalBatchPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);
        List<Map<String, Object>> orders = new ArrayList<>();
        Map<String, Object> minimalOrder = new LinkedHashMap<>();
        minimalOrder.put("exchange", "NSE");
        minimalOrder.put("tradingsymbol", "INFY-EQ");
        minimalOrder.put("transactiontype", "BUY");
        minimalOrder.put("ordertype", "MARKET");
        minimalOrder.put("quantity", "1");
        minimalOrder.put("producttype", "INTRADAY");
        minimalOrder.put("variety", "NORMAL");
        orders.add(minimalOrder);
        payload.put("orders", orders);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildFullBatchPayload();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "client-123")
                .header("X-Gm-Id", "gm-456")
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                // Root level fields
                .body("id", notNullValue())
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()))
                .body("data", notNullValue())
                // Data array items
                .body("data.size()", greaterThanOrEqualTo(1))
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)))
                .body("data[0].guiOrdId", notNullValue())
                .body("data[0].message", notNullValue())
                .body("data[0].errorCode", anyOf(nullValue(), notNullValue()))
                .body("data[0].script", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> requestBody = buildMinimalBatchPayload();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "client-123")
                .header("X-Gm-Id", "gm-456")
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("id", notNullValue())
                .body("data", notNullValue())
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @DataProvider(name = "enumValues")
    public Object[][] enumValuesProvider() {
        return new Object[][]{
                {"MARKET", "BUY"},
                {"LIMIT", "SELL"},
                {"STOPLOSS_LIMIT", "BUY"},
                {"STOPLOSS_MARKET", "SELL"},
                {"SPREAD_ORDER", "BUY"},
                {"2_LEGGED_ORDER", "SELL"},
                {"3_LEGGED_ORDER", "BUY"}
        };
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "enumValues")
    public void testEnumValidation(String ordertype, String transactiontype) {
        Map<String, Object> overrides = new HashMap<>();
        overrides.put("ordertype", ordertype);
        overrides.put("transactiontype", transactiontype);
        Map<String, Object> requestBody = buildFullBatchPayload();
        // Replace first order with overridden enums
        List<Map<String, Object>> orders = (List<Map<String, Object>>) requestBody.get("orders");
        orders.set(0, buildOrder(overrides));
        requestBody.put("orders", orders);

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "client-123")
                .header("X-Gm-Id", "gm-456")
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> requestBody = buildFullBatchPayload();
        // Introduce a validation error: invalid price format
        List<Map<String, Object>> orders = (List<Map<String, Object>>) requestBody.get("orders");
        Map<String, Object> badOrder = new LinkedHashMap<>(orders.get(0));
        badOrder.put("price", "invalid-price");
        orders.set(0, badOrder);
        requestBody.put("orders", orders);

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "client-123")
                .header("X-Gm-Id", "gm-456")
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("message", notNullValue())
                .body("errorCode", notNullValue())
                .body("data", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> requestBody = buildFullBatchPayload();

        given()
                .contentType(ContentType.JSON)
                // Intentionally omit Authorization header or use wrong token
                .header("Authorization", "Bearer invalid-token")
                .header("X-Client-Id", "client-123")
                .header("X-Gm-Id", "gm-456")
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("message", notNullValue())
                .body("errorCode", notNullValue());
    }
}