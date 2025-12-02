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

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // OR: Use environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, Object> buildValidPayload() {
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
        order.put("price", "1800.00");
        order.put("triggerprice", "1750.00");
        order.put("disclosedquantity", "0");
        order.put("ordertag", "test-order");
        order.put("squareoff", "0");
        order.put("stoploss", "0");
        order.put("isOrderDelayed", false);
        order.put("isNewAmoOrder", false);
        order.put("isSetExitMultiOrder", false);
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());

        // optional nested objects
        Map<String, Object> priceFeed = new LinkedHashMap<>();
        priceFeed.put("ltp", "1800.00");
        order.put("priceFeedData", priceFeed);

        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("value", "0");
        order.put("trailInfo", trailInfo);

        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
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
        order.put("tradingsymbol", "RELIANCE-EQ");
        order.put("symboltoken", "2885");
        order.put("exchange", exchange);
        order.put("transactiontype", transactionType);
        order.put("ordertype", orderType);
        order.put("producttype", productType);
        order.put("variety", variety);
        order.put("duration", duration);
        order.put("quantity", "2");
        if (!orderType.equals("MARKET")) {
            order.put("price", "2000.00");
        }

        orders.add(order);
        payload.put("orders", orders);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/placeOrder")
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
                .body("data[0].message", notNullValue())
                .body("data[0].errorCode", anyOf(nullValue(), notNullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "TEST001")
                .header("X-Gm-Id", "GM002")
                .body(buildMinimalPayload())
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("id", notNullValue())
                .body("data", notNullValue())
                .body("data[0].orderid", notNullValue())
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @DataProvider(name = "enumProvider")
    public Object[][] enumProvider() {
        return new Object[][]{
                {"BUY", "LIMIT", "NSE", "INTRADAY", "NORMAL", "DAY"},
                {"SELL", "MARKET", "BSE", "DELIVERY", "NORMAL", "IOC"},
                {"BUY", "STOPLOSS_LIMIT", "NFO", "MARGIN", "STOPLOSS", "GTC"},
                {"SELL", "STOPLOSS_MARKET", "MCX", "MARGIN", "ROBO", "EOS"}
        };
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "enumProvider")
    public void testEnumValidation(String transactionType, String orderType,
                                   String exchange, String productType,
                                   String variety, String duration) {
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .body(buildEnumPayload(transactionType, orderType, exchange, productType, variety, duration))
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("data[0].status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> invalidPayload = new LinkedHashMap<>();
        // Missing required 'orders' field
        invalidPayload.put("id", "bad-" + System.currentTimeMillis());
        invalidPayload.put("isAsync", false);
        invalidPayload.put("isCustomSorted", false);

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .body(invalidPayload)
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .assertThat()
                .statusCode(400)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer INVALID_TOKEN")
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/placeOrder")
        .then()
                .assertThat()
                .statusCode(403)
                .body("errorCode", notNullValue())
                .body("message", notNullValue());
    }
}