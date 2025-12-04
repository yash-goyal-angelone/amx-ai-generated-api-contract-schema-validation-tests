package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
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

        // Additional required/optional headers with placeholder values
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "SRC123");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", "REQ-" + generateTimestamp());
        headers.put("X-SystemInfo", "TestSystem");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "APP123");
        headers.put("X-Order-Uniqueno", "ORD-" + generateTimestamp());
        headers.put("X-GM-Id", "GM123");
        return headers;
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();

        // ⚠️ COPY FROM FIELD TYPE MAPPING ABOVE - DO NOT MODIFY TYPES!
        payload.put("basketID", "example_value");  // STRING
        payload.put("disclosedquantity", "example_value");  // STRING
        payload.put("duration", "example_value");  // STRING
        payload.put("endDate", "example_value");  // STRING
        payload.put("exchange", "example_value");  // STRING
        payload.put("exitAllPositions", true);  // BOOLEAN
        payload.put("ltp", "example_value");  // STRING
        payload.put("multiplier", "example_value");  // STRING
        payload.put("orderValidityDate", "example_value");  // STRING
        payload.put("ordertag", "example_value");  // STRING
        payload.put("ordertype", "example_value");  // STRING
        payload.put("precision", "example_value");  // STRING
        payload.put("price", "example_value");  // STRING
        payload.put("producttype", "example_value");  // STRING
        payload.put("quantity", "example_value");  // STRING
        payload.put("squareoff", "example_value");  // STRING
        payload.put("stoploss", "example_value");  // STRING
        payload.put("stoplossprice", "example_value");  // STRING
        payload.put("stoplosstriggerprice", "example_value");  // STRING
        payload.put("strategyCode", "example_value");  // STRING
        payload.put("subSource", "example_value");  // STRING
        payload.put("symboltoken", "example_value");  // STRING
        payload.put("targetprice", "example_value");  // STRING
        payload.put("targettriggerprice", "example_value");  // STRING
        payload.put("tickSize", "example_value");  // STRING
        payload.put("tradingsymbol", "example_value");  // STRING
        payload.put("trailInfo.ltp", "example_value");  // STRING
        payload.put("trailInfo.maxTrailCount", "example_value");  // STRING
        payload.put("trailInfo.trailCeilingValue", "example_value");  // STRING
        payload.put("trailInfo.value", "example_value");  // STRING
        payload.put("trailTickYesNo", "example_value");  // STRING
        payload.put("trailingStopLoss", "example_value");  // STRING
        payload.put("transactiontype", "example_value");  // STRING
        payload.put("triggerprice", "example_value");  // STRING
        payload.put("variety", "example_value");  // STRING

        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("basketID", "test-" + System.currentTimeMillis()); // STRING
        payload.put("exchange", "NSE"); // STRING (enum)
        payload.put("ordertype", "MARKET"); // STRING (enum)
        payload.put("producttype", "INTRADAY"); // STRING (enum)
        payload.put("quantity", "1"); // STRING
        payload.put("price", "1500.00"); // STRING
        payload.put("transactiontype", "BUY"); // STRING (enum)
        payload.put("variety", "NORMAL"); // STRING (enum)
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();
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
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.isAMO", anyOf(is(true), is(false)));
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
                .body("data.orderid", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Test: testEnumValidation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        // Override enum fields with other valid values
        payload.put("duration", "IOC"); // valid enum
        payload.put("exchange", "BSE");
        payload.put("ordertype", "LIMIT");
        payload.put("producttype", "DELIVERY");
        payload.put("transactiontype", "SELL");
        payload.put("variety", "AMO");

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
                .body("data.orderid", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Test: testErrorResponse400 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        // Introduce an invalid field value
        payload.put("price", "invalid_price"); // should cause 400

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
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Test: testErrorResponse401or403 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        // Build headers without Authorization (or with invalid token)
        Map<String, String> headers = new HashMap<>(getAuthHeaders());
        headers.remove("Authorization"); // simulate missing token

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
                .body("message", notNullValue());
    }
}