package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.hamcrest.Matcher;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminBatchV2Placeorder_Test {

    private static String adminToken;
    private static final String CLIENT_ID = "TEST001";
    private static final String GM_ID = "GM12345";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // OR: Use environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildFullValidPayload();

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-GM-Id", GM_ID)
                .header("Authorization", "Bearer " + adminToken)
                .body(payload)
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .body("id", notNullValue())
                .body("message", notNullValue())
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
        Map<String, Object> payload = buildMinimalValidPayload();

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-GM-Id", GM_ID)
                .header("Authorization", "Bearer " + adminToken)
                .body(payload)
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @DataProvider(name = "enumProvider")
    public Object[][] enumProvider() {
        return new Object[][]{
                {"BUY", "MARKET"},
                {"SELL", "LIMIT"},
                {"BUY", "STOPLOSS_LIMIT"},
                {"SELL", "STOPLOSS_MARKET"}
        };
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "enumProvider")
    public void testEnumValidation(String transactionType, String orderType) {
        Map<String, Object> payload = buildPayloadWithEnums(transactionType, orderType);

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-GM-Id", GM_ID)
                .header("Authorization", "Bearer " + adminToken)
                .body(payload)
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .statusCode(anyOf(is(200), is(206)))
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> payload = buildInvalidPayloadMissingRequiredField();

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-GM-Id", GM_ID)
                .header("Authorization", "Bearer " + adminToken)
                .body(payload)
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .statusCode(400)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> payload = buildFullValidPayload();

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-GM-Id", GM_ID)
                // Intentionally omit or use wrong token
                .header("Authorization", "Bearer INVALID_TOKEN")
                .body(payload)
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .statusCode(403)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }

    // ---------------- Helper Methods ----------------

    private Map<String, Object> buildFullValidPayload() {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("id", "test-" + System.currentTimeMillis());
        request.put("isAsync", false);
        request.put("isCustomSorted", false);
        request.put("orders", Collections.singletonList(buildFullOrder()));
        return request;
    }

    private Map<String, Object> buildMinimalValidPayload() {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("id", "test-" + System.currentTimeMillis());
        request.put("isAsync", false);
        request.put("isCustomSorted", false);
        request.put("orders", Collections.singletonList(buildMinimalOrder()));
        return request;
    }

    private Map<String, Object> buildPayloadWithEnums(String transactionType, String orderType) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("id", "test-" + System.currentTimeMillis());
        request.put("isAsync", false);
        request.put("isCustomSorted", false);
        Map<String, Object> order = buildMinimalOrder();
        order.put("transactiontype", transactionType);
        order.put("ordertype", orderType);
        request.put("orders", Collections.singletonList(order));
        return request;
    }

    private Map<String, Object> buildInvalidPayloadMissingRequiredField() {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("id", "test-" + System.currentTimeMillis());
        request.put("isAsync", false);
        request.put("isCustomSorted", false);
        // Missing 'tradingsymbol' which is required for order processing
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("transactiontype", "BUY");
        order.put("ordertype", "MARKET");
        order.put("producttype", "INTRADAY");
        order.put("quantity", "1");
        order.put("price", "1500.00");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        request.put("orders", Collections.singletonList(order));
        return request;
    }

    private Map<String, Object> buildFullOrder() {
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
        order.put("priceFeedData", buildPriceFeedData());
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
        order.put("trailInfo", buildTrailInfo());
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0");
        order.put("transactiontype", "BUY");
        order.put("triggerprice", "0");
        order.put("variety", "NORMAL");
        return order;
    }

    private Map<String, Object> buildMinimalOrder() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("symboltoken", "3045");
        order.put("transactiontype", "BUY");
        order.put("ordertype", "MARKET");
        order.put("producttype", "DELIVERY");
        order.put("quantity", "1");
        order.put("price", "1500.00");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        return order;
    }

    private Map<String, Object> buildPriceFeedData() {
        Map<String, Object> pf = new LinkedHashMap<>();
        pf.put("highCircuitPrice", "0");
        pf.put("highLimitProtectionPrice", "0");
        pf.put("lowCircuitPrice", "0");
        pf.put("lowLimitProtectionPrice", "0");
        pf.put("ltp", "0");
        pf.put("priceFeedLastUpdateTime", "");
        return pf;
    }

    private Map<String, Object> buildTrailInfo() {
        Map<String, Object> ti = new LinkedHashMap<>();
        ti.put("ltp", "0");
        ti.put("maxTrailCount", "0");
        ti.put("trailCeilingValue", "0");
        ti.put("value", "0");
        return ti;
    }
}