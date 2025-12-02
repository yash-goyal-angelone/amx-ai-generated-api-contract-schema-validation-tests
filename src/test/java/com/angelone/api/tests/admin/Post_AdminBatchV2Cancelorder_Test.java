package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminBatchV2Cancelorder_Test {

    private static String adminToken;
    private static final String CLIENT_ID = "C123456";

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
     * Helper to build a full valid payload for cancel order batch request.
     */
    private Map<String, Object> buildFullValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", false);

        List<Map<String, Object>> orderInfoList = new ArrayList<>();

        // Example order 1
        Map<String, Object> order1 = new HashMap<>();
        order1.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order1.put("orderId", "order-" + System.currentTimeMillis());
        order1.put("variety", "NORMAL");
        orderInfoList.add(order1);

        // Example order 2
        Map<String, Object> order2 = new HashMap<>();
        order2.put("guiOrdId", "gui-" + (System.currentTimeMillis() + 1));
        order2.put("orderId", "order-" + (System.currentTimeMillis() + 1));
        order2.put("variety", "AMO");
        orderInfoList.add(order2);

        payload.put("orderInfo", orderInfoList);
        return payload;
    }

    /**
     * Helper to build minimal valid payload (only required fields).
     */
    private Map<String, Object> buildMinimalValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        // isAsync is optional, omit it
        List<Map<String, Object>> orderInfoList = new ArrayList<>();

        Map<String, Object> order = new HashMap<>();
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order.put("orderId", "order-" + System.currentTimeMillis());
        order.put("variety", "NORMAL");
        orderInfoList.add(order);

        payload.put("orderInfo", orderInfoList);
        return payload;
    }

    /**
     * Helper to build payload with different enum values for variety.
     */
    private Map<String, Object> buildPayloadWithVariety(String variety) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", false);

        List<Map<String, Object>> orderInfoList = new ArrayList<>();
        Map<String, Object> order = new HashMap<>();
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order.put("orderId", "order-" + System.currentTimeMillis());
        order.put("variety", variety);
        orderInfoList.add(order);

        payload.put("orderInfo", orderInfoList);
        return payload;
    }

    /**
     * Helper to build an invalid payload (missing required field).
     */
    private Map<String, Object> buildInvalidPayloadMissingOrderId() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", false);

        List<Map<String, Object>> orderInfoList = new ArrayList<>();
        Map<String, Object> order = new HashMap<>();
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());
        // orderId omitted intentionally
        order.put("variety", "NORMAL");
        orderInfoList.add(order);

        payload.put("orderInfo", orderInfoList);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildFullValidPayload();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", CLIENT_ID)
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                // Top‑level fields
                .body("status", anyOf(is(true), is(false)))
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("errorcode", notNullValue())
                // Data object
                .body("data", notNullValue())
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus", instanceOf(List.class))
                // Validate each order status element
                .body("data.orderStatus.size()", greaterThanOrEqualTo(1))
                .body("data.orderStatus[0].guiOrdId", notNullValue())
                .body("data.orderStatus[0].orderId", notNullValue())
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].statusCode", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> requestBody = buildMinimalValidPayload();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", CLIENT_ID)
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("status", is(true))
                .body("message", equalTo("SUCCESS"))
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus[0].guiOrdId", notNullValue())
                .body("data.orderStatus[0].orderId", notNullValue())
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].statusCode", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidationVariety() {
        // Test each allowed variety enum value
        String[] allowedVarieties = {"NORMAL", "STOPLOSS", "AMO", "ROBO", "CO"};
        for (String variety : allowedVarieties) {
            Map<String, Object> requestBody = buildPayloadWithVariety(variety);

            given()
                    .contentType(ContentType.JSON)
                    .header("Authorization", "Bearer " + adminToken)
                    .header("X-Client-Id", CLIENT_ID)
                    .body(requestBody)
            .when()
                    .post("/admin/batch/v2/cancelOrder")
            .then()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)))
                    .contentType(ContentType.JSON)
                    .body("status", is(true))
                    .body("message", equalTo("SUCCESS"))
                    .body("data.orderStatus[0].variety", equalTo(variety));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> requestBody = buildInvalidPayloadMissingOrderId();

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", CLIENT_ID)
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> requestBody = buildFullValidPayload();

        given()
                .contentType(ContentType.JSON)
                // Intentionally omit Authorization header or use invalid token
                .header("Authorization", "Bearer INVALID_TOKEN")
                .header("X-Client-Id", CLIENT_ID)
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }
}