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

    private Map<String, String> getHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", "C123456");
        headers.put("X-Gm-Id", token);
        headers.put("X-UserType", "ADMIN");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        // optional headers can be added here if needed
        return headers;
    }

    private Map<String, Object> buildValidOrderPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("tradingsymbol", "INFY-EQ");
        order.put("symboltoken", "1594");
        order.put("exchange", "NSE");
        order.put("ordertype", "LIMIT");
        order.put("transactiontype", "BUY");
        order.put("producttype", "INTRADAY");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        order.put("quantity", "1");
        order.put("price", "1800.00");
        order.put("triggerprice", "1750.00");
        order.put("disclosedquantity", "0");
        order.put("ordertag", "test-order");
        order.put("squareoff", "0");
        order.put("stoploss", "0");
        order.put("isNewAmoOrder", false);
        order.put("isOrderDelayed", false);
        order.put("isSetExitMultiOrder", false);
        // add empty optional objects to keep schema happy
        order.put("priceFeedData", new LinkedHashMap<>());
        order.put("trailInfo", new LinkedHashMap<>());

        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildMinimalOrderPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "min-" + System.currentTimeMillis());
        payload.put("isAsync", true);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();

        Map<String, Object> order = new LinkedHashMap<>();
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("symboltoken", "3045");
        order.put("exchange", "NSE");
        order.put("ordertype", "MARKET");
        order.put("transactiontype", "SELL");
        order.put("producttype", "DELIVERY");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        order.put("quantity", "5");
        // price not required for MARKET
        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildEnumVariationPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "enum-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);

        List<Map<String, Object>> orders = new ArrayList<>();

        // Order with LIMIT BUY INTRADAY
        Map<String, Object> order1 = new LinkedHashMap<>();
        order1.put("tradingsymbol", "RELIANCE-EQ");
        order1.put("symboltoken", "2885");
        order1.put("exchange", "NSE");
        order1.put("ordertype", "LIMIT");
        order1.put("transactiontype", "BUY");
        order1.put("producttype", "INTRADAY");
        order1.put("variety", "NORMAL");
        order1.put("duration", "DAY");
        order1.put("quantity", "2");
        order1.put("price", "2000.00");
        orders.add(order1);

        // Order with MARKET SELL DELIVERY
        Map<String, Object> order2 = new LinkedHashMap<>();
        order2.put("tradingsymbol", "INFY-EQ");
        order2.put("symboltoken", "1594");
        order2.put("exchange", "NSE");
        order2.put("ordertype", "MARKET");
        order2.put("transactiontype", "SELL");
        order2.put("producttype", "DELIVERY");
        order2.put("variety", "NORMAL");
        order2.put("duration", "IOC");
        order2.put("quantity", "3");
        orders.add(order2);

        // Order with STOPLOSS_LIMIT BUY MARGIN
        Map<String, Object> order3 = new LinkedHashMap<>();
        order3.put("tradingsymbol", "SBIN-EQ");
        order3.put("symboltoken", "3045");
        order3.put("exchange", "NSE");
        order3.put("ordertype", "STOPLOSS_LIMIT");
        order3.put("transactiontype", "BUY");
        order3.put("producttype", "MARGIN");
        order3.put("variety", "NORMAL");
        order3.put("duration", "GTC");
        order3.put("quantity", "1");
        order3.put("price", "1500.00");
        order3.put("triggerprice", "1490.00");
        orders.add(order3);

        payload.put("orders", orders);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, String> headers = getHeaders(adminToken);
        Map<String, Object> payload = buildValidOrderPayload();

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("id", equalTo(payload.get("id")))
                .body("data", notNullValue())
                .body("data.size()", greaterThanOrEqualTo(1))
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)))
                .body("data[0].guiOrdId", notNullValue())
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, String> headers = getHeaders(adminToken);
        Map<String, Object> payload = buildMinimalOrderPayload();

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("id", equalTo(payload.get("id")))
                .body("data", notNullValue())
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        Map<String, String> headers = getHeaders(adminToken);
        Map<String, Object> payload = buildEnumVariationPayload();

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("id", equalTo(payload.get("id")))
                .body("data.size()", is(3))
                .body("data[0].orderid", notNullValue())
                .body("data[1].orderid", notNullValue())
                .body("data[2].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)))
                .body("data[1].status", anyOf(is(true), is(false)))
                .body("data[2].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, String> headers = getHeaders(adminToken);
        Map<String, Object> payload = buildValidOrderPayload();

        // Introduce an invalid price format
        List<Map<String, Object>> orders = (List<Map<String, Object>>) payload.get("orders");
        orders.get(0).put("price", "invalid_price");

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(payload)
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
        // Use an invalid token
        Map<String, String> headers = getHeaders("INVALID_TOKEN");
        Map<String, Object> payload = buildValidOrderPayload();

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(payload)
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
