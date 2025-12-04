package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminOrderV3Placeorder_Test {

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
        // optional static headers (can be dummy values)
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "SRC123");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", "REQ-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "TestSystem");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "APP123");
        headers.put("X-Order-Uniqueno", "ORD-" + System.currentTimeMillis());
        headers.put("X-GM-Id", "GM001");
        return headers;
    }

    private Map<String, String> getHeadersWithoutAuth() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());
        return headers;
    }

    private Map<String, Object> buildValidOrderPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("basketID", "test-" + System.currentTimeMillis());
        order.put("disclosedquantity", "0");
        order.put("duration", "DAY");
        order.put("exchange", "NSE");
        order.put("exitAllPositions", false);
        order.put("ltp", "1500.00");
        order.put("multiplier", "1");
        order.put("orderValidityDate", "2025-12-31");
        order.put("ordertag", "testTag");
        order.put("ordertype", "LIMIT");
        order.put("precision", "2");
        order.put("price", "1500.00");
        order.put("producttype", "INTRADAY");
        order.put("quantity", "5");
        order.put("squareoff", "0");
        order.put("stoploss", "0");
        order.put("stoplossprice", "1490.00");
        order.put("stoplosstriggerprice", "1490.00");
        order.put("strategyCode", "0");
        order.put("subSource", "ARQ");
        order.put("symboltoken", "1594");
        order.put("targetprice", "1520.00");
        order.put("targettriggerprice", "1520.00");
        order.put("tickSize", "0");
        order.put("tradingsymbol", "INFY-EQ");
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0");
        order.put("transactiontype", "BUY");
        order.put("triggerprice", "0");
        order.put("variety", "NORMAL");

        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "1500.00");
        trailInfo.put("maxTrailCount", "5");
        trailInfo.put("trailCeilingValue", "1600.00");
        trailInfo.put("value", "10");
        order.put("trailInfo", trailInfo);

        return order;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("tradingsymbol", "INFY-EQ");
        order.put("symboltoken", "1594");
        order.put("variety", "NORMAL");
        order.put("ordertype", "MARKET");
        order.put("transactiontype", "BUY");
        order.put("producttype", "INTRADAY");
        order.put("quantity", "1");
        order.put("price", "1500.00");
        order.put("duration", "DAY");
        return order;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidOrderPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", notNullValue())
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.isAMO", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", notNullValue())
                .body("data.orderid", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Test: testEnumValidation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        // Change enum fields to other valid values
        payload.put("ordertype", "MARKET");
        payload.put("transactiontype", "SELL");
        payload.put("duration", "IOC");
        payload.put("variety", "AMO");
        System.out.println("Request Payload (enum variations): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", notNullValue())
                .body("data.orderid", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Test: testErrorResponse400 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        // Introduce invalid data: missing required field 'exchange' and invalid price format
        payload.remove("exchange");
        payload.put("price", "invalid_price");
        System.out.println("Request Payload (invalid): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue())
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Test: testErrorResponse401or403 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getHeadersWithoutAuth()) // No Authorization header
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }
}