package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_BatchV5Retry_Test {

    private static String accessToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Perform user login (SSO + MPIN) to obtain a valid access token
        // Step 1: SSO login to get NTT token
        // Step 2: MPIN login with NTT token to get access token

        // For now, fallback to environment variable or placeholder
        accessToken = System.getProperty("ACCESS_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("X-UserType", "TRADER");
        headers.put("X-SourceID", "WEB");
        headers.put("X-ClientLocalIP", "127.0.0.1");
        headers.put("X-ClientPublicIP", "127.0.0.1");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Windows10");
        headers.put("X-Location", "Bangalore");
        headers.put("X-GM-ID", "GM12345"); // required
        headers.put("X-AppID", "ANGELONE_APP");
        return headers;
    }

    private Map<String, Object> buildValidOrderPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("basketID", "");
        order.put("disclosedquantity", "0");
        order.put("duration", "DAY");
        order.put("exchange", "NSE");
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order.put("isNewAmoOrder", false);
        order.put("isOrderDelayed", false);
        order.put("isSetExitMultiOrder", false);
        order.put("multiplier", "1");
        order.put("orderRoutingType", "MARKET");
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
        order.put("stoploss", "0");
        order.put("strategyCode", "SPARK");
        order.put("symboltoken", "1594");
        order.put("tickSize", "0");
        order.put("tradingsymbol", "INFY-EQ");
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0");
        order.put("transactiontype", "BUY");
        order.put("triggerprice", "1750.00");
        order.put("variety", "NORMAL");

        // Minimal priceFeedData and trailInfo (optional)
        Map<String, Object> priceFeedData = new LinkedHashMap<>();
        priceFeedData.put("highCircuitPrice", "1900.00");
        priceFeedData.put("highLimitProtectionPrice", "1850.00");
        priceFeedData.put("lowCircuitPrice", "1700.00");
        priceFeedData.put("lowLimitProtectionPrice", "1750.00");
        priceFeedData.put("ltp", "1800.00");
        priceFeedData.put("priceFeedLastUpdateTime", "2024-01-01T10:00:00Z");
        order.put("priceFeedData", priceFeedData);

        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "1800.00");
        trailInfo.put("maxTrailCount", "5");
        trailInfo.put("trailCeilingValue", "2000.00");
        trailInfo.put("value", "10");
        order.put("trailInfo", trailInfo);

        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildMinimalOrderPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-min-" + System.currentTimeMillis());
        payload.put("isAsync", true);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("symboltoken", "3045");
        order.put("quantity", "1");
        order.put("price", "600.00");
        order.put("ordertype", "MARKET");
        order.put("transactiontype", "BUY");
        order.put("producttype", "DELIVERY");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        orders.add(order);

        payload.put("orders", orders);
        return payload;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildValidOrderPayload();

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/batch/v5/retry")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("id", equalTo(requestBody.get("id")))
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
        Map<String, Object> requestBody = buildMinimalOrderPayload();

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/batch/v5/retry")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("id", equalTo(requestBody.get("id")))
                .body("data", notNullValue())
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        List<String> transactionTypes = Arrays.asList("BUY", "SELL");
        List<String> orderTypes = Arrays.asList("MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET");

        for (String txn : transactionTypes) {
            for (String ot : orderTypes) {
                Map<String, Object> payload = buildMinimalOrderPayload();
                Map<String, Object> order = ((List<Map<String, Object>>) payload.get("orders")).get(0);
                order.put("transactiontype", txn);
                order.put("ordertype", ot);
                order.put("price", ot.equals("MARKET") ? "0" : "1500.00"); // price ignored for market

                given()
                        .headers(getAuthHeaders())
                        .contentType(ContentType.JSON)
                        .body(payload)
                .when()
                        .post("/batch/v5/retry")
                .then()
                        .assertThat()
                        .statusCode(anyOf(is(200), is(206)))
                        .contentType(ContentType.JSON)
                        .body("data[0].status", anyOf(is(true), is(false)));
            }
        }
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> invalidPayload = new LinkedHashMap<>();
        // Missing required 'id' field and orders array
        invalidPayload.put("isAsync", false);
        invalidPayload.put("isCustomSorted", false);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(invalidPayload)
        .when()
                .post("/batch/v5/retry")
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("errorCode", notNullValue())
                .body("message", notNullValue())
                .body("id", nullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> requestBody = buildValidOrderPayload();

        // Use an invalid token
        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer INVALID_TOKEN");

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/batch/v5/retry")
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }
}