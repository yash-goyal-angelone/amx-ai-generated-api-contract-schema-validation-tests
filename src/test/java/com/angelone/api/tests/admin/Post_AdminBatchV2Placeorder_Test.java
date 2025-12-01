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
    private static final String CLIENT_ID = "C123456";
    private static final String GM_ID = "GM001";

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
        order.put("endDate", "");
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

        Map<String, Object> priceFeedData = new LinkedHashMap<>();
        priceFeedData.put("highCircuitPrice", "0");
        priceFeedData.put("highLimitProtectionPrice", "0");
        priceFeedData.put("lowCircuitPrice", "0");
        priceFeedData.put("lowLimitProtectionPrice", "0");
        priceFeedData.put("ltp", "0");
        priceFeedData.put("priceFeedLastUpdateTime", "");
        order.put("priceFeedData", priceFeedData);

        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "0");
        trailInfo.put("maxTrailCount", "0");
        trailInfo.put("trailCeilingValue", "0");
        trailInfo.put("value", "0");
        order.put("trailInfo", trailInfo);

        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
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

    private Map<String, Object> buildEnumPayload(String transactionType, String orderType,
                                                 String exchange, String productType,
                                                 String variety, String duration) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "enum-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", exchange);
        order.put("ordertype", orderType);
        order.put("producttype", productType);
        order.put("quantity", "2");
        order.put("transactiontype", transactionType);
        order.put("variety", variety);
        order.put("duration", duration);
        order.put("tradingsymbol", "RELIANCE-EQ");
        order.put("symboltoken", "2885");
        orders.add(order);

        payload.put("orders", orders);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .body(buildValidOrderPayload())
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("id", notNullValue())
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()))
                .body("data", notNullValue())
                .body("data.size()", greaterThanOrEqualTo(1))
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)))
                .body("data[0].guiOrdId", notNullValue())
                .body("data[0].script", notNullValue())
                .body("data[0].message", notNullValue())
                .body("data[0].errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .body(buildMinimalPayload())
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("id", notNullValue())
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Test BUY + LIMIT
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .body(buildEnumPayload("BUY", "LIMIT", "NSE", "INTRADAY", "NORMAL", "DAY"))
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)));

        // Test SELL + MARKET
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .body(buildEnumPayload("SELL", "MARKET", "BSE", "DELIVERY", "NORMAL", "IOC"))
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)));

        // Test STOPLOSS order type
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .body(buildEnumPayload("BUY", "STOPLOSS_LIMIT", "NFO", "MARGIN", "STOPLOSS", "DAY"))
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> invalidPayload = buildValidOrderPayload();
        List<Map<String, Object>> orders = (List<Map<String, Object>>) invalidPayload.get("orders");
        orders.get(0).put("price", "invalid_price");

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .body(invalidPayload)
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("errorCode", notNullValue())
                .body("message", notNullValue())
                .body("data", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        given()
                .contentType(ContentType.JSON)
                // No Authorization header or invalid token
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .body(buildValidOrderPayload())
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }
}