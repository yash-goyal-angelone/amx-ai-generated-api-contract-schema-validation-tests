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

    /**
     * Helper to build a fully populated valid payload.
     */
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

    /**
     * Helper to build a minimal payload containing only required fields.
     * According to the schema, the array items have no mandatory fields, but
     * the API expects at least one order object with an orderId.
     */
    private Map<String, Object> buildMinimalOrderPayload() {
        Map<String, Object> order = new HashMap<>();
        order.put("orderId", "order-" + System.currentTimeMillis());

        List<Map<String, Object>> orders = new ArrayList<>();
        orders.add(order);

        Map<String, Object> payload = new HashMap<>();
        payload.put("orders", orders);
        return payload;
    }

    /**
     * Helper to build payloads with different enum values for the "status" field.
     */
    private Map<String, Object> buildEnumOrderPayload(String statusValue) {
        Map<String, Object> order = new HashMap<>();
        order.put("guiOrderId", "gui-" + System.currentTimeMillis());
        order.put("isPending", false);
        order.put("orderId", "order-" + System.currentTimeMillis());
        order.put("rejectionReason", "NONE");
        order.put("status", statusValue);

        List<Map<String, Object>> orders = new ArrayList<>();
        orders.add(order);

        Map<String, Object> payload = new HashMap<>();
        payload.put("orders", orders);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Gm-Id", "GM12345")
                .header("X-Client-Id", "C123456")
                .header("X-UserType", "ADMIN")
                .header("X-Request-Id", UUID.randomUUID().toString())
                .body(buildValidOrderPayload())
        .when()
                .patch("/admin/order/v3/amx-pending-orders")
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                // Response schema validation (contract)
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.orderid", instanceOf(String.class))
                .body("errorcode", notNullValue())
                .body("errorcode", instanceOf(String.class))
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Gm-Id", "GM12345")
                .header("X-Client-Id", "C123456")
                .body(buildMinimalOrderPayload())
        .when()
                .patch("/admin/order/v3/amx-pending-orders")
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("errorcode", notNullValue())
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        List<String> validStatuses = Arrays.asList("PENDING", "COMPLETED", "REJECTED");
        for (String status : validStatuses) {
            given()
                    .contentType(ContentType.JSON)
                    .header("Authorization", "Bearer " + adminToken)
                    .header("X-Gm-Id", "GM12345")
                    .header("X-Client-Id", "C123456")
                    .body(buildEnumOrderPayload(status))
            .when()
                    .patch("/admin/order/v3/amx-pending-orders")
            .then()
                    .assertThat()
                    .statusCode(200)
                    .contentType(ContentType.JSON)
                    .body("data", notNullValue())
                    .body("data.orderid", notNullValue())
                    .body("errorcode", notNullValue())
                    .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                    .body("status", anyOf(is(true), is(false)));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Malformed payload: missing 'orders' field
        Map<String, Object> malformedPayload = new HashMap<>();
        malformedPayload.put("invalidField", "invalidValue");

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Gm-Id", "GM12345")
                .header("X-Client-Id", "C123456")
                .body(malformedPayload)
        .when()
                .patch("/admin/order/v3/amx-pending-orders")
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("status", is(false));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Use an invalid/empty token
        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer INVALID_TOKEN")
                .header("X-Gm-Id", "GM12345")
                .header("X-Client-Id", "C123456")
                .body(buildValidOrderPayload())
        .when()
                .patch("/admin/order/v3/amx-pending-orders")
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("status", is(false));
    }
}