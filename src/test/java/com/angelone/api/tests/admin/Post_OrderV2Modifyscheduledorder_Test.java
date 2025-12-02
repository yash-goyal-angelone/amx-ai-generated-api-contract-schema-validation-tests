package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_OrderV2Modifyscheduledorder_Test {

    private static String accessToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Perform user login (SSO + MPIN) to obtain a valid access token.
        // Example steps:
        // 1. SSO login to get NTT token.
        // 2. MPIN login with NTT token to get access token.
        // For now, fallback to system property or placeholder.
        accessToken = System.getProperty("ACCESS_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, Object> buildFullValidPayload() {
        Map<String, Object> payload = new HashMap<>();

        payload.put("disclosedquantity", "0");
        payload.put("duration", "DAY");
        payload.put("exchange", "NSE");
        payload.put("mpp", "0");
        payload.put("multiplier", "1");
        payload.put("orderValidityDate", "31/12/2099");
        payload.put("orderid", "order-" + System.currentTimeMillis());
        payload.put("ordertype", "LIMIT");
        payload.put("precision", "2");
        payload.put("price", "1500.00");
        payload.put("quantity", "5");
        payload.put("symboltoken", "1594"); // INFY-EQ
        payload.put("transactionType", "BUY");
        payload.put("triggerprice", "1490.00");
        payload.put("variety", "NORMAL");

        Map<String, Object> priceFeed = new HashMap<>();
        priceFeed.put("highCircuitPrice", "1600.00");
        priceFeed.put("highLimitProtectionPrice", "1580.00");
        priceFeed.put("lowCircuitPrice", "1400.00");
        priceFeed.put("lowLimitProtectionPrice", "1420.00");
        priceFeed.put("ltp", "1500.00");
        priceFeed.put("priceFeedLastUpdateTime", "2025-12-02T10:15:30Z");
        payload.put("priceFeedData", priceFeed);

        Map<String, Object> scheduledOrder = new HashMap<>();
        scheduledOrder.put("category", "CUSTOM");
        scheduledOrder.put("punchTime", "09:30");
        payload.put("scheduledOrder", scheduledOrder);

        Map<String, Object> setExitInfo = new HashMap<>();
        setExitInfo.put("endDate", "31/12/2099");
        setExitInfo.put("isSetExitMultiOrder", false);
        setExitInfo.put("ltp", "1500.00");
        setExitInfo.put("setExitGuiOrderId", "SE-" + System.currentTimeMillis());
        setExitInfo.put("setExitOrderType", "LIMIT");
        setExitInfo.put("stopLossPrice", "1450.00");
        setExitInfo.put("stopLossTriggerPrice", "1445.00");
        setExitInfo.put("targetPrice", "1550.00");
        setExitInfo.put("targetTriggerPrice", "1545.00");
        payload.put("setExitInfo", setExitInfo);

        Map<String, Object> trailInfo = new HashMap<>();
        trailInfo.put("ltp", "1500.00");
        trailInfo.put("maxTrailCount", "5");
        trailInfo.put("trailCeilingValue", "1600.00");
        trailInfo.put("value", "10");
        payload.put("trailInfo", trailInfo);

        return payload;
    }

    private Map<String, Object> buildMinimalValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("duration", "DAY");
        payload.put("exchange", "NSE");
        payload.put("orderid", "order-" + System.currentTimeMillis());
        payload.put("ordertype", "MARKET");
        payload.put("quantity", "1");
        payload.put("symboltoken", "3045"); // SBIN-EQ
        payload.put("transactionType", "SELL");
        payload.put("variety", "NORMAL");
        return payload;
    }

    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("X-UserType", "TRADER");
        headers.put("X-SourceID", "WEB");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", "req-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "Windows 10; Chrome/120.0");
        headers.put("X-Location", "Bangalore");
        headers.put("X-AppID", "ANGELONE_APP");
        headers.put("X-Order-Uniqueno", "uni-" + System.currentTimeMillis());
        return headers;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildFullValidPayload();

        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/order/v2/modifyScheduledOrder")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("errorcode", anyOf(nullValue(), emptyOrNullString()))
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.orderid", instanceOf(String.class));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> payload = buildMinimalValidPayload();

        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/order/v2/modifyScheduledOrder")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("data", notNullValue())
                .body("data.orderid", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        String[] durations = {"DAY", "IOC", "GTD", "GTC", "EOS"};
        String[] exchanges = {"NSE", "BSE", "NFO", "MCX", "CDS", "NCDEX"};
        String[] orderTypes = {"MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET"};
        String[] varieties = {"NORMAL", "AMO"};

        for (String dur : durations) {
            for (String exch : exchanges) {
                for (String otype : orderTypes) {
                    for (String var : varieties) {
                        Map<String, Object> payload = buildMinimalValidPayload();
                        payload.put("duration", dur);
                        payload.put("exchange", exch);
                        payload.put("ordertype", otype);
                        payload.put("variety", var);
                        payload.put("symboltoken", "2885"); // RELIANCE-EQ

                        given()
                                .headers(commonHeaders())
                                .contentType(ContentType.JSON)
                                .body(payload)
                        .when()
                                .post("/order/v2/modifyScheduledOrder")
                        .then()
                                .statusCode(200)
                                .body("status", equalTo(true));
                    }
                }
            }
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> payload = buildMinimalValidPayload();
        // Introduce invalid price format (price is required for LIMIT orders)
        payload.put("ordertype", "LIMIT");
        payload.put("price", "invalid_price");

        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/order/v2/modifyScheduledOrder")
        .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> payload = buildMinimalValidPayload();

        // Omit Authorization header to simulate unauthorized request
        given()
                .headers(commonHeadersWithoutAuth())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/order/v2/modifyScheduledOrder")
        .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue());
    }

    private Map<String, String> commonHeadersWithoutAuth() {
        Map<String, String> headers = commonHeaders();
        headers.remove("Authorization");
        return headers;
    }
}