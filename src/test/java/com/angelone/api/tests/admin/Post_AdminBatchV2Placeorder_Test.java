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

    private Map<String, Object> buildValidOrderPayload() {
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
        order.put("exchange", "NSE");
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order.put("isNewAmoOrder", false);
        order.put("isOrderDelayed", false);
        order.put("isSetExitMultiOrder", false);
        order.put("ltp", "0");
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
        order.put("priceFeedData", new LinkedHashMap<String, Object>());
        order.put("trailInfo", new LinkedHashMap<String, Object>());

        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildMinimalOrderPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", true);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("ordertype", "MARKET");
        order.put("producttype", "DELIVERY");
        order.put("quantity", "1");
        order.put("transactiontype", "BUY");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("symboltoken", "3045");

        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildEnumVariationPayload(String transactionType, String orderType) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "enum-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("ordertype", orderType);
        order.put("producttype", "INTRADAY");
        order.put("quantity", "2");
        order.put("transactiontype", transactionType);
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        order.put("tradingsymbol", "RELIANCE-EQ");
        order.put("symboltoken", "2885");
        order.put("price", orderType.equals("LIMIT") ? "2000.00" : "0");
        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildValidOrderPayload();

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
                .body("id", notNullValue())
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.size()", greaterThanOrEqualTo(1))
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)))
                .body("data[0].guiOrdId", notNullValue())
                .body("data[0].errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> requestBody = buildMinimalOrderPayload();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "TEST001")
                .header("X-Gm-Id", "GM002")
                .body(requestBody)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("id", notNullValue())
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // BUY + LIMIT
        Map<String, Object> payloadBuyLimit = buildEnumVariationPayload("BUY", "LIMIT");
        // SELL + MARKET
        Map<String, Object> payloadSellMarket = buildEnumVariationPayload("SELL", "MARKET");

        // BUY + LIMIT
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM003")
                .body(payloadBuyLimit)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("data[0].transactiontype", equalTo("BUY"))
                .body("data[0].ordertype", equalTo("LIMIT"));

        // SELL + MARKET
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM004")
                .body(payloadSellMarket)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("data[0].transactiontype", equalTo("SELL"))
                .body("data[0].ordertype", equalTo("MARKET"));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> invalidPayload = buildValidOrderPayload();
        // Introduce invalid price format
        ((List<Map<String, Object>>) invalidPayload.get("orders")).get(0).put("price", "invalid_price");
        // Remove a required field
        ((List<Map<String, Object>>) invalidPayload.get("orders")).get(0).remove("exchange");

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM005")
                .body(invalidPayload)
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
        Map<String, Object> requestBody = buildValidOrderPayload();

        given()
                .contentType(ContentType.JSON)
                // Intentionally omit Authorization header or use invalid token
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM006")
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