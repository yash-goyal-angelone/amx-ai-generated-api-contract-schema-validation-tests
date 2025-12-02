package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminBatchV2Placeorder_Test {

    private static String adminToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // OR: Use environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    /**
     * Helper to build a full valid order payload.
     */
    private Map<String, Object> buildFullValidPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("acPosSqrOffFlag", "N");
        order.put("basketID", "");
        order.put("disclosedquantity", "0");
        order.put("duration", "DAY");
        order.put("endDate", "");
        order.put("exchange", "NSE");
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order.put("isNewAmoOrder", false);
        order.put("isOrderDelayed", false);
        order.put("isSetExitMultiOrder", false);
        order.put("ltp", "1800.00");
        order.put("mpp", "0");
        order.put("multiplier", "1");
        order.put("orderValidityDate", "");
        order.put("ordertag", "test-order");
        order.put("ordertype", "LIMIT");
        order.put("precision", "2");
        order.put("price", "1800.00");
        order.put("producttype", "INTRADAY");
        order.put("quantity", "5");
        order.put("retryGuiOrdId", "");
        order.put("setExitGuiOrderId", "");
        order.put("setExitOrderType", "");
        order.put("squareoff", "0");
        order.put("stopLossPrice", "0");
        order.put("stopLossTriggerPrice", "0");
        order.put("stoploss", "0");
        order.put("strategyCode", "0");
        order.put("symboltoken", "1594");
        order.put("targetPrice", "0");
        order.put("targetTriggerPrice", "0");
        order.put("tickSize", "0");
        order.put("tradingsymbol", "INFY-EQ");
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0");
        order.put("transactiontype", "BUY");
        order.put("triggerprice", "0");
        order.put("variety", "NORMAL");

        // Optional nested objects (empty for simplicity)
        order.put("priceFeedData", new LinkedHashMap<>());
        order.put("trailInfo", new LinkedHashMap<>());

        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    /**
     * Helper to build a minimal valid payload (only required fields).
     */
    private Map<String, Object> buildMinimalValidPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());

        List<Map<String, Object>> orders = new ArrayList<>();
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("ordertype", "MARKET");
        order.put("producttype", "DELIVERY");
        order.put("quantity", "1");
        order.put("transactiontype", "BUY");
        order.put("variety", "NORMAL");
        // Minimal required fields for a batch order – other fields omitted intentionally
        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    /**
     * Helper to build a payload with varied enum values.
     */
    private Map<String, Object> buildEnumVariationPayload(String ordertype, String transactiontype, String producttype, String duration) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "enum-" + System.currentTimeMillis());

        List<Map<String, Object>> orders = new ArrayList<>();
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("ordertype", ordertype);
        order.put("producttype", producttype);
        order.put("quantity", "2");
        order.put("transactiontype", transactiontype);
        order.put("variety", "NORMAL");
        order.put("duration", duration);
        // Add price for LIMIT orders
        if ("LIMIT".equals(ordertype)) {
            order.put("price", "1500.00");
        }
        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildFullValidPayload();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                // Top‑level fields
                .body("id", notNullValue())
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()))
                .body("data", notNullValue())
                // Data array items
                .body("data.size()", greaterThanOrEqualTo(0))
                .body("data[0].orderid", notNullValue())
                .body("data[0].guiOrdId", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)))
                .body("data[0].message", notNullValue())
                .body("data[0].errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> requestBody = buildMinimalValidPayload();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "TEST001")
                .header("X-Gm-Id", "GM002")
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

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Test a matrix of enum combinations
        String[][] combos = {
                {"MARKET", "BUY", "DELIVERY", "DAY"},
                {"LIMIT", "SELL", "INTRADAY", "IOC"},
                {"STOPLOSS_LIMIT", "BUY", "MARGIN", "GTC"},
                {"STOPLOSS_MARKET", "SELL", "DELIVERY", "EOS"}
        };

        for (String[] combo : combos) {
            Map<String, Object> requestBody = buildEnumVariationPayload(combo[0], combo[1], combo[2], combo[3]);

            given()
                    .contentType(ContentType.JSON)
                    .header("Authorization", "Bearer " + adminToken)
                    .header("X-Client-Id", "C123456")
                    .header("X-Gm-Id", "GM001")
                    .body(requestBody)
            .when()
                    .post("/admin/batch/v2/placeOrder")
            .then()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)))
                    .contentType(ContentType.JSON)
                    .body("id", notNullValue())
                    .body("data[0].status", anyOf(is(true), is(false)));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Build a payload with an invalid price format (non‑numeric)
        Map<String, Object> requestBody = buildFullValidPayload();
        List<Map<String, Object>> orders = (List<Map<String, Object>>) requestBody.get("orders");
        orders.get(0).put("price", "invalid-price");

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("errorCode", notNullValue())
                .body("message", notNullValue())
                .body("data", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header to simulate unauthorized access
        Map<String, Object> requestBody = buildFullValidPayload();

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }
}