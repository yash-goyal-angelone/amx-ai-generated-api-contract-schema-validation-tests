package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminOrderV2Cancelopenorders_Test {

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

    /**
     * Helper to build a minimal valid payload for cancelOpenOrders.
     * The actual API expects an "orderid" field (string). Adjust if the real schema differs.
     */
    private Map<String, Object> buildCancelPayload(String orderId) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("orderid", orderId);
        return payload;
    }

    /**
     * Returns a map of all required headers with realistic placeholder values.
     */
    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-UserType", "ADMIN");
        headers.put("X-Client-Id", "C123456");
        headers.put("X-SourceID", "WEB");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", "req-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "Linux;Java11");
        headers.put("X-Location", "Bangalore");
        headers.put("X-AppID", "ANGELONE-ADMIN");
        return headers;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        String orderId = "order-" + System.currentTimeMillis();

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(buildCancelPayload(orderId))
        .when()
                .post("/admin/order/v2/cancelOpenOrders")
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                // Contract validation of response schema
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.orderid", instanceOf(String.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // Minimal payload – only the required orderid field
        String orderId = "order-" + System.currentTimeMillis();

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(buildCancelPayload(orderId))
        .when()
                .post("/admin/order/v2/cancelOpenOrders")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", anyOf(is(true), is(false)))
                .body("data.orderid", equalTo(orderId));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Although the cancel endpoint does not have enum fields,
        // we demonstrate sending different valid orderid patterns.
        String[] validOrderIds = {
                "ORD-" + System.currentTimeMillis(),
                "200910000000111",               // example from spec
                "test-" + System.currentTimeMillis()
        };

        for (String oid : validOrderIds) {
            given()
                    .contentType(ContentType.JSON)
                    .headers(commonHeaders())
                    .body(buildCancelPayload(oid))
            .when()
                    .post("/admin/order/v2/cancelOpenOrders")
            .then()
                    .statusCode(200)
                    .body("data.orderid", equalTo(oid));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Malformed payload: missing required "orderid"
        Map<String, Object> malformedPayload = new HashMap<>();
        malformedPayload.put("invalidField", "someValue");

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(malformedPayload)
        .when()
                .post("/admin/order/v2/cancelOpenOrders")
        .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header to simulate unauthorized access
        Map<String, String> headersWithoutAuth = commonHeaders();
        headersWithoutAuth.remove("Authorization");

        String orderId = "order-" + System.currentTimeMillis();

        given()
                .contentType(ContentType.JSON)
                .headers(headersWithoutAuth)
                .body(buildCancelPayload(orderId))
        .when()
                .post("/admin/order/v2/cancelOpenOrders")
        .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }
}