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
    private static final String BASE_PATH = "/admin/batch/v2/placeOrder";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // OR: Use environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    /* ==================== Helper Methods ==================== */

    private Map<String, Object> buildBasePayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);
        payload.put("orders", new ArrayList<Map<String, Object>>());
        return payload;
    }

    private Map<String, Object> buildOrder(String tradingsymbol,
                                            String symboltoken,
                                            String exchange,
                                            String ordertype,
                                            String transactiontype,
                                            String producttype,
                                            String variety,
                                            String duration) {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("tradingsymbol", tradingsymbol);
        order.put("symboltoken", symboltoken);
        order.put("exchange", exchange);
        order.put("ordertype", ordertype);
        order.put("transactiontype", transactiontype);
        order.put("producttype", producttype);
        order.put("variety", variety);
        order.put("duration", duration);
        order.put("quantity", "1");
        order.put("price", "1500.00");
        order.put("triggerprice", "1450.00");
        order.put("disclosedquantity", "0");
        order.put("orderValidityDate", "");
        order.put("ordertag", "test-order");
        order.put("squareoff", "0");
        order.put("stoploss", "0");
        order.put("stopLossPrice", "0");
        order.put("stopLossTriggerPrice", "0");
        order.put("targetPrice", "0");
        order.put("targetTriggerPrice", "0");
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0");
        order.put("isNewAmoOrder", false);
        order.put("isOrderDelayed", false);
        order.put("isSetExitMultiOrder", false);
        order.put("isAsync", false);
        order.put("isCustomSorted", false);
        // Optional nested objects can be omitted for minimal payload
        return order;
    }

    private Map<String, Object> buildValidPayloadWithMultipleOrders() {
        Map<String, Object> payload = buildBasePayload();
        List<Map<String, Object>> orders = (List<Map<String, Object>>) payload.get("orders");

        orders.add(buildOrder("INFY-EQ", "1594", "NSE", "LIMIT", "BUY", "INTRADAY", "NORMAL", "DAY"));
        orders.add(buildOrder("SBIN-EQ", "3045", "NSE", "MARKET", "SELL", "DELIVERY", "NORMAL", "IOC"));
        orders.add(buildOrder("RELIANCE-EQ", "2885", "NSE", "STOPLOSS_LIMIT", "BUY", "MARGIN", "STOPLOSS", "GTC"));

        return payload;
    }

    private Map<String, Object> buildMinimalValidPayload() {
        Map<String, Object> payload = buildBasePayload();
        List<Map<String, Object>> orders = (List<Map<String, Object>>) payload.get("orders");

        // Minimal required fields for an order (based on schema most fields are optional)
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("tradingsymbol", "INFY-EQ");
        order.put("symboltoken", "1594");
        order.put("exchange", "NSE");
        order.put("ordertype", "MARKET");
        order.put("transactiontype", "BUY");
        order.put("producttype", "DELIVERY");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        order.put("quantity", "1");
        orders.add(order);

        return payload;
    }

    /* ==================== Test Cases ==================== */

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildValidPayloadWithMultipleOrders();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .body(requestBody)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                // Top‑level fields
                .body("id", notNullValue())
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()))
                // Data array validation
                .body("data", notNullValue())
                .body("data.size()", greaterThanOrEqualTo(1))
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)))
                .body("data[0].guiOrdId", notNullValue())
                .body("data[0].message", notNullValue())
                .body("data[0].errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> requestBody = buildMinimalValidPayload();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .body(requestBody)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("data", notNullValue())
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Test each valid ordertype and transactiontype combination
        String[] orderTypes = {"MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET"};
        String[] transactionTypes = {"BUY", "SELL"};

        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                Map<String, Object> payload = buildBasePayload();
                List<Map<String, Object>> orders = (List<Map<String, Object>>) payload.get("orders");
                orders.add(buildOrder("INFY-EQ", "1594", "NSE", ot, tt, "INTRADAY", "NORMAL", "DAY"));

                given()
                        .contentType(ContentType.JSON)
                        .header("Authorization", "Bearer " + adminToken)
                        .header("X-Client-Id", "C123456")
                        .header("X-Gm-Id", "GM001")
                        .body(payload)
                .when()
                        .post(BASE_PATH)
                .then()
                        .assertThat()
                        .statusCode(anyOf(is(200), is(206)))
                        .body("data[0].status", anyOf(is(true), is(false)));
            }
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Malformed payload: missing required 'orders' array
        Map<String, Object> malformedPayload = new LinkedHashMap<>();
        malformedPayload.put("id", "test-" + System.currentTimeMillis());
        malformedPayload.put("isAsync", false);
        malformedPayload.put("isCustomSorted", false);
        // 'orders' omitted intentionally

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .body(malformedPayload)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Valid payload but without Authorization header (or with invalid token)
        Map<String, Object> requestBody = buildValidPayloadWithMultipleOrders();

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                // Intentionally omit Authorization header
                .body(requestBody)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }
}