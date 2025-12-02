package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_BatchV3Retryorder_Test {

    private static String accessToken;
    private static final String ENDPOINT = "/batch/v3/retryOrder";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Perform user login (SSO + MPIN) to obtain a valid access token
        // Step 1: SSO login to get NTT token
        // Step 2: MPIN login with NTT token to get access token

        // For quick local runs you can pass the token as a JVM argument:
        // -DACCESS_TOKEN=eyJhbGciOiJIUzI1NiIsInR5cCI6...
        accessToken = System.getProperty("ACCESS_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, String> getHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + token);
        headers.put("X-UserType", "TRADER");
        headers.put("X-SourceID", "WEB");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Windows 10; Chrome/120.0");
        headers.put("X-Location", "IN");
        headers.put("X-GM-ID", "GM12345"); // required
        headers.put("X-AppID", "ANGELONE_APP");
        return headers;
    }

    private Map<String, Object> buildBasePayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);
        payload.put("orders", Collections.singletonList(buildFullOrder()));
        return payload;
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
        order.put("ltp", "1800.00");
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

    private Map<String, Object> buildPriceFeedData() {
        Map<String, Object> pf = new LinkedHashMap<>();
        pf.put("highCircuitPrice", "2000.00");
        pf.put("highLimitProtectionPrice", "1950.00");
        pf.put("lowCircuitPrice", "1500.00");
        pf.put("lowLimitProtectionPrice", "1550.00");
        pf.put("ltp", "1800.00");
        pf.put("priceFeedLastUpdateTime", "2024-09-01T10:15:30Z");
        return pf;
    }

    private Map<String, Object> buildTrailInfo() {
        Map<String, Object> ti = new LinkedHashMap<>();
        ti.put("ltp", "1800.00");
        ti.put("maxTrailCount", "5");
        ti.put("trailCeilingValue", "1900.00");
        ti.put("value", "10");
        return ti;
    }

    private Map<String, Object> buildMinimalOrder() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("ordertype", "MARKET");
        order.put("transactiontype", "BUY");
        order.put("quantity", "1");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("producttype", "DELIVERY");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        return order;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildBasePayload();

        given()
                .headers(getHeaders(accessToken))
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post(ENDPOINT)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("id", equalTo(payload.get("id")))
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.size()", greaterThanOrEqualTo(1))
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)))
                .body("data[0].guiOrdId", notNullValue())
                .body("data[0].errorCode", anyOf(nullValue(), notNullValue()))
                .body("data[0].message", notNullValue())
                .body("data[0].script", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);
        payload.put("orders", Collections.singletonList(buildMinimalOrder()));

        given()
                .headers(getHeaders(accessToken))
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post(ENDPOINT)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("id", equalTo(payload.get("id")))
                .body("data", notNullValue())
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        List<String> exchanges = Arrays.asList("NSE", "BSE", "NFO", "MCX");
        List<String> orderTypes = Arrays.asList("MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET");
        List<String> transactionTypes = Arrays.asList("BUY", "SELL");
        List<String> productTypes = Arrays.asList("DELIVERY", "INTRADAY", "MARGIN");
        List<String> varieties = Arrays.asList("NORMAL", "STOPLOSS", "AMO", "ROBO");
        List<String> durations = Arrays.asList("DAY", "IOC", "GTD", "GTC", "EOS");

        for (String exchange : exchanges) {
            for (String ordertype : orderTypes) {
                for (String txn : transactionTypes) {
                    Map<String, Object> order = buildMinimalOrder();
                    order.put("exchange", exchange);
                    order.put("ordertype", ordertype);
                    order.put("transactiontype", txn);
                    order.put("producttype", productTypes.get(0));
                    order.put("variety", varieties.get(0));
                    order.put("duration", durations.get(0));

                    Map<String, Object> payload = new LinkedHashMap<>();
                    payload.put("id", "enum-" + System.currentTimeMillis());
                    payload.put("isAsync", false);
                    payload.put("isCustomSorted", false);
                    payload.put("orders", Collections.singletonList(order));

                    given()
                            .headers(getHeaders(accessToken))
                            .contentType(ContentType.JSON)
                            .body(payload)
                    .when()
                            .post(ENDPOINT)
                    .then()
                            .assertThat()
                            .statusCode(anyOf(is(200), is(206)))
                            .contentType(ContentType.JSON)
                            .body("id", equalTo(payload.get("id")))
                            .body("data[0].status", anyOf(is(true), is(false)));
                }
            }
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        // Missing required field 'exchange' in order
        Map<String, Object> invalidOrder = new LinkedHashMap<>();
        invalidOrder.put("ordertype", "LIMIT");
        invalidOrder.put("transactiontype", "BUY");
        invalidOrder.put("quantity", "1");
        invalidOrder.put("tradingsymbol", "RELIANCE-EQ");
        invalidOrder.put("producttype", "DELIVERY");
        invalidOrder.put("variety", "NORMAL");
        invalidOrder.put("duration", "DAY");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "bad-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);
        payload.put("orders", Collections.singletonList(invalidOrder));

        given()
                .headers(getHeaders(accessToken))
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post(ENDPOINT)
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        // Use an obviously invalid token
        String invalidToken = "invalid-token";

        Map<String, Object> payload = buildBasePayload();

        given()
                .headers(getHeaders(invalidToken))
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post(ENDPOINT)
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }
}