package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_BatchV4Placeorder_Test {

    private static String accessToken;
    private static final String BASE_PATH = "/batch/v4/placeOrder";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Perform user login (SSO + MPIN) to obtain a valid access token
        // Step 1: SSO login to get NTT token
        // Step 2: MPIN login with NTT token to get access token

        // For quick local runs you can pass the token as a JVM property:
        // -DACCESS_TOKEN=eyJhbGciOi...
        accessToken = System.getProperty("ACCESS_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, Object> commonHeaders() {
        Map<String, Object> headers = new HashMap<>();
        headers.put("X-UserType", "TRADER");
        headers.put("X-SourceID", "WEB");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Windows 10; Chrome/120.0");
        headers.put("X-Location", "IN");
        headers.put("X-GM-ID", "GM123456"); // required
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
        order.put("exchange", "NSE");
        order.put("tradingsymbol", "INFY-EQ");
        order.put("symboltoken", "1594");
        order.put("transactiontype", "BUY");
        order.put("ordertype", "LIMIT");
        order.put("producttype", "INTRADAY");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        order.put("quantity", "1");
        order.put("price", "1500.00");
        order.put("triggerprice", "1495.00");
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
        order.put("basketID", "");
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());

        // Optional nested objects (empty for simplicity)
        order.put("priceFeedData", Collections.emptyMap());
        order.put("trailInfo", Collections.emptyMap());

        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", true);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("symboltoken", "3045");
        order.put("transactiontype", "SELL");
        order.put("ordertype", "MARKET");
        order.put("producttype", "DELIVERY");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        order.put("quantity", "1");
        // price not required for MARKET order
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
        order.put("tradingsymbol", "RELIANCE-EQ");
        order.put("symboltoken", "2885");
        order.put("transactiontype", transactionType);
        order.put("ordertype", orderType);
        order.put("producttype", productType);
        order.put("variety", variety);
        order.put("duration", duration);
        order.put("quantity", "5");
        if (!"MARKET".equals(orderType)) {
            order.put("price", "2000.00");
        }
        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        given()
                .headers(commonHeaders())
                .header("Authorization", "Bearer " + accessToken)
                .contentType(ContentType.JSON)
                .body(buildValidOrderPayload())
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("id", notNullValue())
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.size()", greaterThanOrEqualTo(1))
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)))
                .body("data[0].guiOrdId", notNullValue())
                .body("data[0].errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"user", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .headers(commonHeaders())
                .header("Authorization", "Bearer " + accessToken)
                .contentType(ContentType.JSON)
                .body(buildMinimalPayload())
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("id", notNullValue())
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValidation() {
        // BUY + LIMIT
        given()
                .headers(commonHeaders())
                .header("Authorization", "Bearer " + accessToken)
                .contentType(ContentType.JSON)
                .body(buildEnumPayload("BUY", "LIMIT", "NSE", "INTRADAY", "NORMAL", "DAY"))
        .when()
                .post(BASE_PATH)
        .then()
                .statusCode(anyOf(is(200), is(206)));

        // SELL + MARKET
        given()
                .headers(commonHeaders())
                .header("Authorization", "Bearer " + accessToken)
                .contentType(ContentType.JSON)
                .body(buildEnumPayload("SELL", "MARKET", "BSE", "DELIVERY", "NORMAL", "IOC"))
        .when()
                .post(BASE_PATH)
        .then()
                .statusCode(anyOf(is(200), is(206)));

        // BUY + STOPLOSS_LIMIT
        given()
                .headers(commonHeaders())
                .header("Authorization", "Bearer " + accessToken)
                .contentType(ContentType.JSON)
                .body(buildEnumPayload("BUY", "STOPLOSS_LIMIT", "NFO", "MARGIN", "STOPLOSS", "GTC"))
        .when()
                .post(BASE_PATH)
        .then()
                .statusCode(anyOf(is(200), is(206)));
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> invalidPayload = buildValidOrderPayload();
        // Introduce an invalid price format
        ((Map<String, Object>) ((List<?>) invalidPayload.get("orders")).get(0)).put("price", "invalid_price");

        given()
                .headers(commonHeaders())
                .header("Authorization", "Bearer " + accessToken)
                .contentType(ContentType.JSON)
                .body(invalidPayload)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(400)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testErrorResponse403() {
        given()
                .headers(commonHeaders())
                .header("Authorization", "Bearer INVALID_TOKEN")
                .contentType(ContentType.JSON)
                .body(buildValidOrderPayload())
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(403)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }
}