package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import org.hamcrest.Matcher;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminBatchV2Cancelorder_Test {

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

    private Map<String, Object> buildPayload(boolean isAsync, List<Map<String, Object>> orderInfo) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", isAsync);
        payload.put("orderInfo", orderInfo);
        return payload;
    }

    private List<Map<String, Object>> buildOrderInfo(int count) {
        List<Map<String, Object>> list = new ArrayList<>();
        long ts = System.currentTimeMillis();
        for (int i = 0; i < count; i++) {
            Map<String, Object> order = new HashMap<>();
            order.put("guiOrdId", "gui-" + ts + "-" + i);
            order.put("orderId", "order-" + ts + "-" + i);
            order.put("variety", "NORMAL");
            list.add(order);
        }
        return list;
    }

    private Map<String, String> getHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", "C123456");
        headers.put("Authorization", "Bearer " + token);
        // optional headers can be added here if needed
        return headers;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        List<Map<String, Object>> orders = buildOrderInfo(2);
        Map<String, Object> payload = buildPayload(false, orders);

        given()
                .headers(getHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", is(true))
                .body("message", equalTo("SUCCESS"))
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus.size()", greaterThanOrEqualTo(1))
                .body("data.orderStatus[0].guiOrdId", notNullValue())
                .body("data.orderStatus[0].orderId", notNullValue())
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].statusCode", instanceOf(Integer.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // Only required fields: isAsync and orderInfo with minimal objects
        List<Map<String, Object>> orders = Collections.singletonList(
                new HashMap<String, Object>() {{
                    put("guiOrdId", "gui-min-" + System.currentTimeMillis());
                    put("orderId", "order-min-" + System.currentTimeMillis());
                    put("variety", "NORMAL");
                }}
        );
        Map<String, Object> payload = buildPayload(true, orders);

        given()
                .headers(getHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", is(true))
                .body("message", equalTo("SUCCESS"))
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus[0].guiOrdId", notNullValue())
                .body("data.orderStatus[0].orderId", notNullValue())
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].statusCode", instanceOf(Integer.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Test with different valid enum values for variety
        List<Map<String, Object>> orders = new ArrayList<>();
        long ts = System.currentTimeMillis();

        Map<String, Object> order1 = new HashMap<>();
        order1.put("guiOrdId", "gui-am-" + ts);
        order1.put("orderId", "order-am-" + ts);
        order1.put("variety", "AMO");
        orders.add(order1);

        Map<String, Object> order2 = new HashMap<>();
        order2.put("guiOrdId", "gui-robo-" + ts);
        order2.put("orderId", "order-robo-" + ts);
        order2.put("variety", "ROBO");
        orders.add(order2);

        Map<String, Object> payload = buildPayload(false, orders);

        given()
                .headers(getHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", is(true))
                .body("message", equalTo("SUCCESS"))
                .body("data.orderStatus.size()", is(2))
                .body("data.orderStatus[0].variety", anyOf(equalTo("AMO"), equalTo("ROBO")))
                .body("data.orderStatus[1].variety", anyOf(equalTo("AMO"), equalTo("ROBO")));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Malformed payload: missing orderInfo
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", false);
        // orderInfo omitted intentionally

        given()
                .headers(getHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(400)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Use an invalid token
        String invalidToken = "invalid-token";

        List<Map<String, Object>> orders = buildOrderInfo(1);
        Map<String, Object> payload = buildPayload(false, orders);

        given()
                .headers(getHeaders(invalidToken))
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(403)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }
}