package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminOrderV3Cancelorder_Test {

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

    private Map<String, String> getHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        headers.put("Accept", "application/json");
        headers.put("Authorization", "Bearer " + token);
        // Required custom headers – values are placeholders for contract validation
        headers.put("X-UserType", "ADMIN");
        headers.put("X-Client-Id", "C123456");
        headers.put("X-SourceID", "SRC001");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", "req-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "Linux;Java11");
        headers.put("X-Order-Uniqueno", "order-" + System.currentTimeMillis());
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ADMIN_APP");
        return headers;
    }

    private Map<String, Object> buildPayload(String orderRoutingType, String orderId, String variety) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("orderRoutingType", orderRoutingType);
        payload.put("orderid", orderId);
        payload.put("variety", variety);
        return payload;
    }

    private String generateOrderId() {
        return "order-" + System.currentTimeMillis();
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        String orderId = generateOrderId();

        Map<String, Object> requestBody = buildPayload("MARKET", orderId, "NORMAL");

        given()
                .headers(getHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/admin/order/v3/cancelOrder")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", is(true))
                .body("errorcode", anyOf(is(emptyOrNullString()), equalTo("")))
                .body("message", notNullValue())
                .body("data.orderid", equalTo(orderId));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // All fields are required by the schema, but we keep values minimal and realistic
        String orderId = generateOrderId();

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("orderRoutingType", "NON-MARKET");
        requestBody.put("orderid", orderId);
        requestBody.put("variety", "ROBO");

        given()
                .headers(getHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/admin/order/v3/cancelOrder")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", is(true))
                .body("data.orderid", equalTo(orderId));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        String[] varieties = {"NORMAL", "STOPLOSS", "ROBO"};
        for (String variety : varieties) {
            String orderId = generateOrderId();
            Map<String, Object> requestBody = buildPayload("MARKET", orderId, variety);

            given()
                    .headers(getHeaders(adminToken))
                    .contentType(ContentType.JSON)
                    .body(requestBody)
            .when()
                    .post("/admin/order/v3/cancelOrder")
            .then()
                    .assertThat()
                    .statusCode(200)
                    .body("status", is(true))
                    .body("data.orderid", equalTo(orderId))
                    .body("errorcode", anyOf(is(emptyOrNullString()), equalTo("")))
                    .body("message", notNullValue());
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Missing required field 'orderid'
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("orderRoutingType", "MARKET");
        requestBody.put("variety", "NORMAL");

        given()
                .headers(getHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/admin/order/v3/cancelOrder")
        .then()
                .assertThat()
                .statusCode(400)
                .body("status", is(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Use an invalid/empty token
        String invalidToken = "INVALID_TOKEN";

        String orderId = generateOrderId();
        Map<String, Object> requestBody = buildPayload("MARKET", orderId, "NORMAL");

        given()
                .headers(getHeaders(invalidToken))
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/admin/order/v3/cancelOrder")
        .then()
                .assertThat()
                .statusCode(403)
                .body("status", is(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}