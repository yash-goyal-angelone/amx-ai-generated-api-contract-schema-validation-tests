package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Patch_AdminOrderV3AmxPendingOrders_Test {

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

    private Map<String, Object> buildValidOrderPayload() {
        Map<String, Object> order = new HashMap<>();
        order.put("guiOrderId", "gui-" + System.currentTimeMillis());
        order.put("isPending", true);
        order.put("orderId", "order-" + System.currentTimeMillis());
        order.put("rejectionReason", "NONE");
        order.put("status", "PENDING");

        List<Map<String, Object>> orders = new ArrayList<>();
        orders.add(order);

        Map<String, Object> payload = new HashMap<>();
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildMinimalOrderPayload() {
        Map<String, Object> order = new HashMap<>();
        order.put("orderId", "order-" + System.currentTimeMillis());

        List<Map<String, Object>> orders = new ArrayList<>();
        orders.add(order);

        Map<String, Object> payload = new HashMap<>();
        payload.put("orders", orders);
        return payload;
    }

    private Map<String, Object> buildInvalidOrderPayload() {
        // isPending should be boolean, provide a string to trigger 400
        Map<String, Object> order = new HashMap<>();
        order.put("orderId", "order-" + System.currentTimeMillis());
        order.put("isPending", "notABoolean");

        List<Map<String, Object>> orders = new ArrayList<>();
        orders.add(order);

        Map<String, Object> payload = new HashMap<>();
        payload.put("orders", orders);
        return payload;
    }

    private String generateRequestId() {
        return "req-" + UUID.randomUUID();
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildValidOrderPayload();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-UserType", "ADMIN")
                .header("X-Gm-Id", "GM12345")
                .header("X-Client-Id", "C123456")
                .header("X-Request-Id", generateRequestId())
                .body(payload)
        .when()
                .patch("/admin/order/v3/amx-pending-orders")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.orderid", instanceOf(String.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> payload = buildMinimalOrderPayload();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-UserType", "ADMIN")
                .header("X-Gm-Id", "GM12345")
                .header("X-Client-Id", "C123456")
                .header("X-Request-Id", generateRequestId())
                .body(payload)
        .when()
                .patch("/admin/order/v3/amx-pending-orders")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", anyOf(is(true), is(false)))
                .body("data.orderid", notNullValue())
                .body("data.orderid", instanceOf(String.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // In this API the enum-like fields are strings; we will test a few valid status values
        List<String> validStatuses = Arrays.asList("PENDING", "COMPLETED", "REJECTED");
        for (String statusVal : validStatuses) {
            Map<String, Object> order = new HashMap<>();
            order.put("orderId", "order-" + System.currentTimeMillis());
            order.put("status", statusVal);
            order.put("isPending", false);

            Map<String, Object> payload = new HashMap<>();
            payload.put("orders", Collections.singletonList(order));

            given()
                    .contentType(ContentType.JSON)
                    .header("Authorization", "Bearer " + adminToken)
                    .header("X-UserType", "ADMIN")
                    .header("X-Gm-Id", "GM12345")
                    .header("X-Client-Id", "C123456")
                    .header("X-Request-Id", generateRequestId())
                    .body(payload)
            .when()
                    .patch("/admin/order/v3/amx-pending-orders")
            .then()
                    .statusCode(200)
                    .body("status", anyOf(is(true), is(false)));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> payload = buildInvalidOrderPayload();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-UserType", "ADMIN")
                .header("X-Gm-Id", "GM12345")
                .header("X-Client-Id", "C123456")
                .header("X-Request-Id", generateRequestId())
                .body(payload)
        .when()
                .patch("/admin/order/v3/amx-pending-orders")
        .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> payload = buildValidOrderPayload();

        given()
                .contentType(ContentType.JSON)
                // Intentionally omit or provide wrong token
                .header("Authorization", "Bearer INVALID_TOKEN")
                .header("X-UserType", "ADMIN")
                .header("X-Gm-Id", "GM12345")
                .header("X-Client-Id", "C123456")
                .header("X-Request-Id", generateRequestId())
                .body(payload)
        .when()
                .patch("/admin/order/v3/amx-pending-orders")
        .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}