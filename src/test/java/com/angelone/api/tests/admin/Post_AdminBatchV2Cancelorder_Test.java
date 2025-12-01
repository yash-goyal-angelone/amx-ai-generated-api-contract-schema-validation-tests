package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminBatchV2Cancelorder_Test {

    private static String adminToken;
    private static final String CLIENT_ID = System.getProperty("CLIENT_ID", "TEST001");
    private static final String BASE_PATH = "/admin/batch/v2/cancelOrder";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // Fallback to system property / environment variable
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, String> commonHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "API_TEST");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        if (token != null && !token.isEmpty()) {
            headers.put("Authorization", "Bearer " + token);
        }
        return headers;
    }

    private Map<String, Object> buildValidPayload(boolean async, List<Map<String, String>> orders) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", async);
        payload.put("orderInfo", orders);
        return payload;
    }

    private List<Map<String, String>> buildOrderInfo(int count) {
        List<Map<String, String>> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            long ts = System.currentTimeMillis();
            Map<String, String> order = new HashMap<>();
            order.put("guiOrdId", "gui-" + ts + "-" + i);
            order.put("orderId", "order-" + ts + "-" + i);
            order.put("variety", "NORMAL");
            list.add(order);
        }
        return list;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildValidPayload(false, buildOrderInfo(2));

        given()
                .headers(commonHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("status", is(true))
                .body("message", equalTo("SUCCESS"))
                .body("errorcode", anyOf(nullValue(), emptyOrNullString()))
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus.size()", greaterThanOrEqualTo(1))
                .body("data.orderStatus[0].guiOrdId", notNullValue())
                .body("data.orderStatus[0].orderId", notNullValue())
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].statusCode", instanceOf(Integer.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // Minimal payload: only isAsync and orderInfo with required fields (guiOrdId, orderId)
        List<Map<String, String>> orders = new ArrayList<>();
        Map<String, String> order = new HashMap<>();
        long ts = System.currentTimeMillis();
        order.put("guiOrdId", "gui-min-" + ts);
        order.put("orderId", "order-min-" + ts);
        // variety omitted intentionally
        orders.add(order);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("isAsync", false);
        requestBody.put("orderInfo", orders);

        given()
                .headers(commonHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("status", is(true))
                .body("message", equalTo("SUCCESS"))
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus[0].guiOrdId", equalTo(order.get("guiOrdId")))
                .body("data.orderStatus[0].orderId", equalTo(order.get("orderId")))
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].statusCode", instanceOf(Integer.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidationVariety() {
        // Test both allowed enum values for variety: NORMAL and STOPLOSS
        List<String> varieties = List.of("NORMAL", "STOPLOSS");
        for (String variety : varieties) {
            List<Map<String, String>> orders = new ArrayList<>();
            Map<String, String> order = new HashMap<>();
            long ts = System.currentTimeMillis();
            order.put("guiOrdId", "gui-" + variety + "-" + ts);
            order.put("orderId", "order-" + variety + "-" + ts);
            order.put("variety", variety);
            orders.add(order);

            Map<String, Object> requestBody = buildValidPayload(false, orders);

            given()
                    .headers(commonHeaders(adminToken))
                    .contentType(ContentType.JSON)
                    .body(requestBody)
            .when()
                    .post(BASE_PATH)
            .then()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)))
                    .contentType(ContentType.JSON)
                    .body("status", is(true))
                    .body("message", equalTo("SUCCESS"))
                    .body("data.orderStatus[0].variety", anyOf(nullValue(), equalTo(variety)));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Malformed payload: missing required field isAsync
        Map<String, Object> malformedPayload = new HashMap<>();
        malformedPayload.put("orderInfo", buildOrderInfo(1));

        given()
                .headers(commonHeaders(adminToken))
                .contentType(ContentType.JSON)
                .body(malformedPayload)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue())
                .body("data", anyOf(nullValue(), emptyOrNullString()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header to simulate unauthorized access
        Map<String, Object> requestBody = buildValidPayload(false, buildOrderInfo(1));

        given()
                .headers(commonHeaders("")) // empty token -> no Authorization header
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post(BASE_PATH)
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", notNullValue())
                .body("data", anyOf(nullValue(), emptyOrNullString()));
    }
}
