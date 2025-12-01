package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Arrays;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminOrderV2Placeorder_Test {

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

    private Map<String, Object> buildFullOrderPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("basketID", "");
        payload.put("disclosedquantity", "0");
        payload.put("duration", "DAY");
        payload.put("endDate", "");
        payload.put("exchange", "NSE");
        payload.put("exitAllPositions", false);
        payload.put("ltp", "0");
        payload.put("multiplier", "1");
        payload.put("orderValidityDate", "");
        payload.put("ordertag", "test-order");
        payload.put("ordertype", "LIMIT");
        payload.put("precision", "2");
        payload.put("price", "1800.00");
        payload.put("producttype", "INTRADAY");
        payload.put("quantity", "5");
        payload.put("squareoff", "0");
        payload.put("stoploss", "0");
        payload.put("stoplossprice", "0");
        payload.put("stoplosstriggerprice", "0");
        payload.put("strategyCode", "0");
        payload.put("subSource", "ARQ");
        payload.put("symboltoken", "1594");
        payload.put("targetprice", "0");
        payload.put("targettriggerprice", "0");
        payload.put("tickSize", "0");
        payload.put("tradingsymbol", "INFY-EQ");
        payload.put("trailInfo", new HashMap<String, Object>() {{
            put("ltp", "0");
            put("maxTrailCount", "0");
            put("trailCeilingValue", "0");
            put("value", "0");
        }});
        payload.put("trailTickYesNo", "NO");
        payload.put("trailingStopLoss", "0");
        payload.put("transactiontype", "BUY");
        payload.put("triggerprice", "0");
        payload.put("variety", "NORMAL");
        return payload;
    }

    private Map<String, Object> buildMinimalOrderPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("exchange", "NSE");
        payload.put("tradingsymbol", "SBIN-EQ");
        payload.put("symboltoken", "3045");
        payload.put("transactiontype", "SELL");
        payload.put("ordertype", "MARKET");
        payload.put("producttype", "DELIVERY");
        payload.put("quantity", "1");
        payload.put("price", "0"); // price ignored for market orders
        payload.put("variety", "NORMAL");
        payload.put("duration", "DAY");
        return payload;
    }

    private Map<String, String> commonHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + token);
        headers.put("X-UserType", "ADMIN");
        headers.put("X-Client-Id", "C123456");
        headers.put("X-SourceID", "SRC001");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", "req-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "Linux");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ADMIN_APP");
        headers.put("X-Order-Uniqueno", "order-" + System.currentTimeMillis());
        headers.put("X-GM-Id", "GM001");
        return headers;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildFullOrderPayload();

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders(adminToken))
                .body(payload)
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.isAMO", anyOf(nullValue(), instanceOf(Boolean.class)))
                .body("data.orderid", notNullValue())
                .body("data.script", notNullValue())
                .body("errorcode", anyOf(nullValue(), instanceOf(String.class)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> payload = buildMinimalOrderPayload();

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders(adminToken))
                .body(payload)
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("data.orderid", notNullValue())
                .body("data.script", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        List<String> orderTypes = Arrays.asList("MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET");
        List<String> transactionTypes = Arrays.asList("BUY", "SELL");
        List<String> productTypes = Arrays.asList("DELIVERY", "INTRADAY", "MARGIN");
        List<String> varieties = Arrays.asList("NORMAL", "STOPLOSS", "AMO", "ROBO", "CO");

        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                Map<String, Object> payload = buildMinimalOrderPayload();
                payload.put("ordertype", ot);
                payload.put("transactiontype", tt);
                payload.put("producttype", productTypes.get(0));
                payload.put("variety", varieties.get(0));

                given()
                        .contentType(ContentType.JSON)
                        .headers(commonHeaders(adminToken))
                        .body(payload)
                .when()
                        .post("/admin/order/v2/placeOrder")
                .then()
                        .statusCode(200)
                        .body("status", equalTo(true));
            }
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> payload = buildMinimalOrderPayload();
        // Remove a required field to trigger validation error
        payload.remove("exchange");

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders(adminToken))
                .body(payload)
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> payload = buildMinimalOrderPayload();

        // Use an invalid token
        String invalidToken = "INVALID_TOKEN";

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders(invalidToken))
                .body(payload)
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue());
    }
}