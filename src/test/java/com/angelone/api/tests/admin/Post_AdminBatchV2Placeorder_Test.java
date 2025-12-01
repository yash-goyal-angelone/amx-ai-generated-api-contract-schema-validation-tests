package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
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
        headers.put("Content-Type", ContentType.JSON.toString());
        headers.put("X-Client-Id", "C123456");
        headers.put("X-Gm-Id", "GM001");
        headers.put("Authorization", "Bearer " + token);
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
        order.put("transactiontype", "BUY");
        order.put("ordertype", "LIMIT");
        order.put("producttype", "INTRADAY");
        order.put("variety", "NORMAL");
        order.put("duration", "DAY");
        order.put("quantity", "5");
        order.put("price", "1500.00");
        order.put("triggerprice", "1450.00");
        order.put("disclosedquantity", "0");
        order.put("ordertag", "test-order");
        order.put("squareoff", "0");
        order.put("stoploss", "0");
        order.put("stopLossPrice", "0");
        order.put("stopLossTriggerPrice", "0");
        order.put("targetPrice", "0");
        order.put("targetTriggerPrice", "0");
        order.put("isNewAmoOrder", false);
        order.put("isOrderDelayed", false);
        order.put("isSetExitMultiOrder", false);
        // add nested objects if needed (priceFeedData, trailInfo) – omitted for brevity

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

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildValidOrderPayload();

        given()
                .headers(getHeaders(adminToken))
                .body(requestBody)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                // top‑level fields
                .body("id", notNullValue())
                .body("message", notNullValue())
                .body("errorCode", anyOf(nullValue(), notNullValue()))
                .body("data", notNullValue())
                // data array items
                .body("data.size()", greaterThanOrEqualTo(1))
                .body("data[0].orderid", notNullValue())
                .body("data[0].guiOrdId", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)))
                .body("data[0].message", notNullValue())
                .body("data[0].script", notNullValue())
                .body("data[0].errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> requestBody = buildMinimalOrderPayload();

        given()
                .headers(getHeaders(adminToken))
                .body(requestBody)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("id", notNullValue())
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @DataProvider(name = "enumCombinations")
    public Object[][] enumCombinations() {
        return new Object[][]{
                {"BUY", "LIMIT"},
                {"SELL", "MARKET"},
                {"BUY", "STOPLOSS_LIMIT"},
                {"SELL", "STOPLOSS_MARKET"}
        };
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "enumCombinations")
    public void testEnumValidation(String transactionType, String orderType) {
        Map<String, Object> payload = buildValidOrderPayload();
        List<Map<String, Object>> orders = (List<Map<String, Object>>) payload.get("orders");
        Map<String, Object> order = orders.get(0);
        order.put("transactiontype", transactionType);
        order.put("ordertype", orderType);
        // Adjust price requirement for MARKET orders
        if ("MARKET".equals(orderType)) {
            order.remove("price");
        }

        given()
                .headers(getHeaders(adminToken))
                .body(payload)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> payload = buildValidOrderPayload();
        // Introduce a validation error: remove required field tradingsymbol
        List<Map<String, Object>> orders = (List<Map<String, Object>>) payload.get("orders");
        orders.get(0).remove("tradingsymbol");

        given()
                .headers(getHeaders(adminToken))
                .body(payload)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("message", notNullValue())
                .body("errorCode", notNullValue())
                .body("data", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> payload = buildValidOrderPayload();

        // Use an invalid token
        String invalidToken = "invalid-token";

        given()
                .headers(getHeaders(invalidToken))
                .body(payload)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("message", notNullValue())
                .body("errorCode", notNullValue());
    }
}