package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_OrderV2Modifyorderext_Test {

    private static String accessToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Perform user login (SSO + MPIN) to obtain a valid access token
        // Step 1: SSO login to get NTT token
        // Step 2: MPIN login with NTT token to get access token

        // For quick local execution you can pass the token as a JVM property:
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
        headers.put("X-Request-Id", "req-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "Windows 10; Chrome/120.0");
        headers.put("X-Location", "IN");
        headers.put("X-Order-Uniqueno", "order-" + System.currentTimeMillis());
        headers.put("X-AppID", "ANGELONE_APP");
        return headers;
    }

    private Map<String, Object> buildValidOrderPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("disclosedquantity", "0");
        payload.put("duration", "DAY");
        payload.put("exchange", "NSE");
        payload.put("guiOrderId", "gui-" + System.currentTimeMillis());
        payload.put("ltp", "1500.00");
        payload.put("multiplier", "1");
        payload.put("orderTag", "test-order");
        payload.put("orderValidityDate", "2025-12-31");
        payload.put("orderid", "order-" + System.currentTimeMillis());
        payload.put("ordertype", "LIMIT");
        payload.put("precision", "2");
        payload.put("price", "1500.00");
        payload.put("quantity", "5");
        payload.put("symboltoken", "1594"); // INFY-EQ
        payload.put("transactionType", "B");
        payload.put("triggerprice", "1490.00");
        payload.put("variety", "NORMAL");
        // Optional nested objects
        Map<String, String> priceFeedData = new HashMap<>();
        priceFeedData.put("highCircuitPrice", "1600.00");
        priceFeedData.put("lowCircuitPrice", "1400.00");
        priceFeedData.put("ltp", "1500.00");
        priceFeedData.put("priceFeedLastUpdateTime", "2025-12-02T10:15:30Z");
        payload.put("priceFeedData", priceFeedData);

        Map<String, String> trailInfo = new HashMap<>();
        trailInfo.put("ltp", "1500.00");
        trailInfo.put("maxTrailCount", "5");
        trailInfo.put("trailCeilingValue", "1550.00");
        trailInfo.put("value", "10");
        payload.put("trailInfo", trailInfo);

        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("orderid", "order-" + System.currentTimeMillis());
        payload.put("ordertype", "MARKET");
        payload.put("exchange", "NSE");
        payload.put("symboltoken", "3045"); // SBIN-EQ
        payload.put("quantity", "1");
        payload.put("transactionType", "S");
        payload.put("variety", "NORMAL");
        payload.put("duration", "DAY");
        return payload;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildValidOrderPayload();

        given()
                .contentType(ContentType.JSON)
                .headers(getHeaders(accessToken))
                .body(requestBody)
        .when()
                .post("/order/v2/modifyOrderExt")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("data.guiorderid", notNullValue())
                .body("data.nestorderid", notNullValue())
                .body("data.userid", notNullValue())
                .body("errorcode", anyOf(nullValue(), equalTo("")))
                .body("data", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> requestBody = buildMinimalPayload();

        given()
                .contentType(ContentType.JSON)
                .headers(getHeaders(accessToken))
                .body(requestBody)
        .when()
                .post("/order/v2/modifyOrderExt")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("data.guiorderid", notNullValue())
                .body("data.nestorderid", notNullValue())
                .body("data.userid", notNullValue());
    }

    @DataProvider(name = "enumValues")
    public Object[][] enumValuesProvider() {
        return new Object[][]{
                {"DAY", "NSE", "MARKET", "B", "NORMAL"},
                {"IOC", "BSE", "LIMIT", "S", "AMO"},
                {"GTC", "NFO", "STOPLOSS_LIMIT", "B", "ROBO"},
                {"EOS", "MCX", "STOPLOSS_MARKET", "S", "STOPLOSS"}
        };
    }

    @Test(groups = {"user", "smoke"}, dataProvider = "enumValues")
    public void testEnumValidation(String duration, String exchange, String ordertype,
                                   String transactionType, String variety) {
        Map<String, Object> payload = buildMinimalPayload();
        payload.put("duration", duration);
        payload.put("exchange", exchange);
        payload.put("ordertype", ordertype);
        payload.put("transactionType", transactionType);
        payload.put("variety", variety);

        given()
                .contentType(ContentType.JSON)
                .headers(getHeaders(accessToken))
                .body(payload)
        .when()
                .post("/order/v2/modifyOrderExt")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("data.guiorderid", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> payload = buildValidOrderPayload();
        // Introduce an invalid price format and remove a required field
        payload.put("price", "invalid_price");
        payload.remove("orderid"); // assume orderid is required by the service

        given()
                .contentType(ContentType.JSON)
                .headers(getHeaders(accessToken))
                .body(payload)
        .when()
                .post("/order/v2/modifyOrderExt")
        .then()
                .assertThat()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> payload = buildValidOrderPayload();

        // Use an invalid/empty token
        Map<String, String> badHeaders = getHeaders("INVALID_TOKEN");

        given()
                .contentType(ContentType.JSON)
                .headers(badHeaders)
                .body(payload)
        .when()
                .post("/order/v2/modifyOrderExt")
        .then()
                .assertThat()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }
}