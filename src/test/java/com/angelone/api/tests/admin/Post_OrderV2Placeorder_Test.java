package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_OrderV2Placeorder_Test {

    private static String accessToken;
    private static final String CLIENT_ID = "J61939018";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://amxuat.internal.angelone.in";
        setupUserAuth();
    }

    private void setupUserAuth() {
        // STEP 1: Get initial bearer token from environment
        String initialToken = System.getProperty("ACCESS_TOKEN");
        if (initialToken == null || initialToken.isEmpty()) {
            throw new RuntimeException("ACCESS_TOKEN not set in environment");
        }

        // STEP 2: Call login API to get actual access token
        Map<String, Object> loginPayload = new HashMap<>();
        loginPayload.put("requestIDType", "USERID");
        loginPayload.put("requestID", "S60192979"); // TODO: externalize
        loginPayload.put("passOrPIN", "2475");      // TODO: externalize

        Response loginResponse = given()
                .baseUri("https://login-service-uat.angelone.in")
                .header("Authorization", "Bearer " + initialToken)
                .header("X-SourceID", "5")
                .header("X-UserType", "1")
                .header("X-ClientLocalIP", "172.29.24.126")
                .header("X-ClientPublicIP", "172.29.24.126")
                .header("X-MACAddress", "0")
                .header("X-OperatingSystem", "Ubuntu")
                .header("X-DeviceID", "1234")
                .contentType(ContentType.JSON)
                .body(loginPayload)
                .when()
                .post("/login/v5/loginWithMPIN")
                .then()
                .statusCode(200)
                .extract()
                .response();

        // STEP 3: Extract access token from response
        accessToken = loginResponse.path("data.accesstoken");
        if (accessToken == null || accessToken.isEmpty()) {
            throw new RuntimeException("Failed to get access token from login response");
        }
        System.out.println("✓ Access token obtained successfully");
    }

    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("X-Client-Id", CLIENT_ID);
        return headers;
    }

    private Map<String, String> getStaticHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-UserType", "1");
        headers.put("X-SourceID", "5");
        headers.put("X-ClientLocalIP", "172.29.24.126");
        headers.put("X-ClientPublicIP", "172.29.24.126");
        headers.put("X-MACAddress", "0");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Ubuntu");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ANGELONE_APP");
        headers.put("X-Order-Uniqueno", "test-" + System.currentTimeMillis());
        return headers;
    }

    private Map<String, Object> buildFullValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("basketID", "test-" + System.currentTimeMillis());
        payload.put("disclosedquantity", "5");
        payload.put("duration", "DAY");
        payload.put("endDate", LocalDate.now().plusDays(5).format(DateTimeFormatter.ISO_DATE));
        payload.put("exchange", "NSE");
        payload.put("exitAllPositions", false);
        payload.put("ltp", "1800.00");
        payload.put("multiplier", "1");
        payload.put("orderValidityDate", LocalDate.now().plusDays(1).format(DateTimeFormatter.ISO_DATE));
        payload.put("ordertag", "auto");
        payload.put("ordertype", "LIMIT");
        payload.put("precision", "2");
        payload.put("price", "1800.00");
        payload.put("producttype", "INTRADAY");
        payload.put("quantity", "5");
        payload.put("squareoff", "0");
        payload.put("stoploss", "0");
        payload.put("stoplossprice", "1750.00");
        payload.put("stoplosstriggerprice", "1750.00");
        payload.put("strategyCode", "0");
        payload.put("subSource", "ARQ");
        payload.put("symboltoken", "1594");
        payload.put("targetprice", "1850.00");
        payload.put("targettriggerprice", "1850.00");
        payload.put("tickSize", "0");
        payload.put("tradingsymbol", "INFY-EQ");
        Map<String, Object> trailInfo = new HashMap<>();
        trailInfo.put("ltp", "1800.00");
        trailInfo.put("maxTrailCount", "5");
        trailInfo.put("trailCeilingValue", "1900.00");
        trailInfo.put("value", "10");
        payload.put("trailInfo", trailInfo);
        payload.put("trailTickYesNo", "NO");
        payload.put("trailingStopLoss", "0");
        payload.put("transactiontype", "BUY");
        payload.put("triggerprice", "0");
        payload.put("variety", "NORMAL");
        return payload;
    }

    private Map<String, Object> buildMinimalValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("exchange", "NSE");
        payload.put("ordertype", "MARKET");
        payload.put("producttype", "DELIVERY");
        payload.put("quantity", "1");
        payload.put("tradingsymbol", "SBIN-EQ");
        payload.put("transactiontype", "BUY");
        payload.put("variety", "NORMAL");
        return payload;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildFullValidPayload();

        given()
                .headers(getAuthHeaders())
                .headers(getStaticHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("data.orderid", notNullValue())
                .body("data.isAMO", anyOf(equalTo(true), equalTo(false)))
                .body("data.script", notNullValue())
                .body("errorcode", anyOf(nullValue(), equalTo("")))
                .body("data", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> payload = buildMinimalValidPayload();

        given()
                .headers(getAuthHeaders())
                .headers(getStaticHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.orderid", notNullValue())
                .body("data.script", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        // Test BUY/SELL and LIMIT/MARKET variations
        List<Map<String, Object>> variations = new ArrayList<>();

        Map<String, Object> buyMarket = buildMinimalValidPayload();
        buyMarket.put("ordertype", "MARKET");
        buyMarket.put("transactiontype", "BUY");
        variations.add(buyMarket);

        Map<String, Object> sellLimit = buildMinimalValidPayload();
        sellLimit.put("ordertype", "LIMIT");
        sellLimit.put("price", "1500.00");
        sellLimit.put("transactiontype", "SELL");
        variations.add(sellLimit);

        for (Map<String, Object> payload : variations) {
            given()
                    .headers(getAuthHeaders())
                    .headers(getStaticHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
            .when()
                    .post("/order/v2/placeOrder")
            .then()
                    .statusCode(200)
                    .body("status", equalTo(true))
                    .body("data.orderid", notNullValue());
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        // Missing required field 'tradingsymbol' and invalid price format
        Map<String, Object> invalidPayload = new HashMap<>();
        invalidPayload.put("exchange", "NSE");
        invalidPayload.put("ordertype", "LIMIT");
        invalidPayload.put("price", "invalid_price");
        invalidPayload.put("producttype", "DELIVERY");
        invalidPayload.put("quantity", "1");
        invalidPayload.put("transactiontype", "BUY");
        invalidPayload.put("variety", "NORMAL");

        given()
                .headers(getAuthHeaders())
                .headers(getStaticHeaders())
                .contentType(ContentType.JSON)
                .body(invalidPayload)
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header
        Map<String, Object> payload = buildMinimalValidPayload();

        given()
                .headers(getStaticHeaders()) // only static, no auth
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/order/v2/placeOrder")
        .then()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}