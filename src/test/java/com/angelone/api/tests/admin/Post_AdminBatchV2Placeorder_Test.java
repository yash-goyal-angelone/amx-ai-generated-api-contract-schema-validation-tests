package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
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

    private Map<String, String> getCommonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", "TEST001");
        headers.put("X-GM-Id", adminToken);
        // optional headers can be added here if needed
        return headers;
    }

    private Map<String, Object> buildValidOrderPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "test-" + System.currentTimeMillis());
        payload.put("isAsync", false);
        payload.put("isCustomSorted", false);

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
        order.put("triggerprice", "1450.00");
        order.put("disclosedquantity", "0");
        order.put("ordertag", "test-order");
        order.put("squareoff", "0");
        order.put("stoploss", "0");
        order.put("stopLossPrice", "0");
        order.put("stopLossTriggerPrice", "0");
        order.put("targetPrice", "0");
        order.put("targetTriggerPrice", "0");
        order.put("ltp", "0");
        order.put("mpp", "0");
        order.put("multiplier", "1");
        order.put("precision", "2");
        order.put("tickSize", "0");
        order.put("basketID", "");
        order.put("acPosSqrOffFlag", "N");
        order.put("isNewAmoOrder", false);
        order.put("isOrderDelayed", false);
        order.put("isSetExitMultiOrder", false);
        order.put("priceFeedData", Collections.emptyMap());
        order.put("trailInfo", Collections.emptyMap());

        payload.put("orders", Collections.singletonList(order));
        return payload;
    }

    private Map<String, Object> buildMinimalOrderPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("id", "min-" + System.currentTimeMillis());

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
        payload.put("orders", Collections.singletonList(order));
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .basePath(BASE_PATH)
                .headers(getCommonHeaders())
                .contentType(ContentType.JSON)
                .body(buildValidOrderPayload())
        .when()
                .post()
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("id", notNullValue())
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.size()", greaterThanOrEqualTo(1))
                .body("data[0].orderid", notNullValue())
                .body("data[0].guiOrdId", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)))
                .body("data[0].errorCode", anyOf(nullValue(), notNullValue()))
                .body("data[0].message", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .basePath(BASE_PATH)
                .headers(getCommonHeaders())
                .contentType(ContentType.JSON)
                .body(buildMinimalOrderPayload())
        .when()
                .post()
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("id", notNullValue())
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @DataProvider(name = "enumVariations")
    public Object[][] enumVariations() {
        return new Object[][]{
                {"BUY", "LIMIT"},
                {"SELL", "MARKET"},
                {"BUY", "STOPLOSS_LIMIT"},
                {"SELL", "STOPLOSS_MARKET"}
        };
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "enumVariations")
    public void testEnumValidation(String transactionType, String orderType) {
        Map<String, Object> payload = buildValidOrderPayload();
        List<Map<String, Object>> orders = (List<Map<String, Object>>) payload.get("orders");
        Map<String, Object> order = orders.get(0);
        order.put("transactiontype", transactionType);
        order.put("ordertype", orderType);
        // Adjust price requirement for MARKET type
        if ("MARKET".equals(orderType)) {
            order.remove("price");
        }

        given()
                .basePath(BASE_PATH)
                .headers(getCommonHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post()
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> payload = buildValidOrderPayload();
        // Introduce an invalid field: price as non‑numeric string
        List<Map<String, Object>> orders = (List<Map<String, Object>>) payload.get("orders");
        Map<String, Object> order = orders.get(0);
        order.put("price", "invalid-price");

        given()
                .basePath(BASE_PATH)
                .headers(getCommonHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post()
        .then()
                .assertThat()
                .statusCode(400)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, String> badHeaders = new HashMap<>(getCommonHeaders());
        badHeaders.put("X-GM-Id", "invalid-token");

        given()
                .basePath(BASE_PATH)
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(buildValidOrderPayload())
        .when()
                .post()
        .then()
                .assertThat()
                .statusCode(403)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }
}