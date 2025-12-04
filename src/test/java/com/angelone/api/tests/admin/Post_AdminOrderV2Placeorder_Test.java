package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminOrderV2Placeorder_Test {

    private static String adminToken;
    private static final String CLIENT_ID = "J61939018";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://amxuat.internal.angelone.in";
        setupAdminAuth();
    }

    private void setupAdminAuth() {
        adminToken = System.getProperty("ADMIN_ACCESS_TOKEN");
        if (adminToken == null || adminToken.isEmpty()) {
            throw new RuntimeException("ADMIN_ACCESS_TOKEN not set");
        }
        System.out.println("✓ Admin token loaded");
    }

    private String generateTimestamp() {
        return String.valueOf(System.currentTimeMillis());
    }

    private String generateClientIP() {
        return "192.168.1." + (int) (Math.random() * 255);
    }

    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        // Additional optional headers can be added here if needed
        return headers;
    }

    private Map<String, Object> buildValidOrderPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("basketID", "test-" + System.currentTimeMillis());
        order.put("disclosedquantity", "0");
        order.put("duration", "DAY");
        order.put("endDate", "2025-12-31");
        order.put("exchange", "NSE");
        order.put("exitAllPositions", false);
        order.put("ltp", "0");
        order.put("multiplier", "1");
        order.put("orderValidityDate", "2025-12-31");
        order.put("ordertag", "auto");
        order.put("ordertype", "LIMIT");
        order.put("precision", "2");
        order.put("price", "1500.50");
        order.put("producttype", "INTRADAY");
        order.put("quantity", "5");
        order.put("squareoff", "0");
        order.put("stoploss", "0");
        order.put("stoplossprice", "0");
        order.put("stoplosstriggerprice", "0");
        order.put("strategyCode", "0");
        order.put("subSource", "ARQ");
        order.put("symboltoken", "2885");
        order.put("targetprice", "0");
        order.put("targettriggerprice", "0");
        order.put("tickSize", "0");
        order.put("tradingsymbol", "INFY-EQ");
        // TrailInfo object (optional)
        Map<String, String> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "0");
        trailInfo.put("maxTrailCount", "0");
        trailInfo.put("trailCeilingValue", "0");
        trailInfo.put("value", "0");
        order.put("trailInfo", trailInfo);
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0");
        order.put("transactiontype", "BUY");
        order.put("triggerprice", "0");
        order.put("variety", "NORMAL");
        return order;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("tradingsymbol", "SBIN-EQ");
        order.put("symboltoken", "3045");
        order.put("quantity", "1");
        order.put("price", "500.00");
        order.put("ordertype", "MARKET");
        order.put("transactiontype", "BUY");
        order.put("producttype", "DELIVERY");
        order.put("variety", "NORMAL");
        return order;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildValidOrderPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", notNullValue())
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.isAMO", notNullValue())
                .body("data.script", notNullValue())
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", notNullValue())
                .body("message", notNullValue())
                .body("data.orderid", notNullValue());
    }

    @DataProvider(name = "enumValues")
    public Object[][] enumValuesProvider() {
        return new Object[][]{
                {"BUY", "MARKET"},
                {"SELL", "LIMIT"},
                {"BUY", "STOPLOSS_LIMIT"},
                {"SELL", "STOPLOSS_MARKET"},
                {"BUY", "OCO_LIMIT"},
                {"SELL", "OCO_MARKET"}
        };
    }

    @Test(groups = {"admin", "smoke"}, dataProvider = "enumValues")
    public void testEnumValidation(String transactionType, String orderType) {
        System.out.println("\n=== Test: testEnumValidation - transactiontype=" + transactionType + ", ordertype=" + orderType + " ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        payload.put("transactiontype", transactionType);
        payload.put("ordertype", orderType);
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", notNullValue())
                .body("message", notNullValue())
                .body("data.orderid", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Test: testErrorResponse400 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        // Introduce invalid price format
        payload.put("price", "invalid_price");
        System.out.println("Request Payload (invalid): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue())
                .body("status", notNullValue())
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Test: testErrorResponse401or403 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        // Omit Authorization header to simulate auth failure
        Map<String, String> headers = new HashMap<>(getAuthHeaders());
        headers.remove("Authorization");

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue())
                .body("status", notNullValue())
                .body("errorcode", notNullValue());
    }
}