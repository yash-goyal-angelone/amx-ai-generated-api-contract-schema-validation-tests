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
    private static final String CLIENT_ID = System.getProperty("CLIENT_ID", "TEST001");
    private static final String BASE_URI = System.getProperty("BASE_URI", "https://api.angelone.in");

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = BASE_URI;

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // Fallback to system property / environment variable
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, String> getHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("Content-Type", ContentType.JSON.toString());
        if (token != null && !token.isEmpty()) {
            headers.put("Authorization", "Bearer " + token);
        }
        // Optional headers can be added here if needed
        return headers;
    }

    private Map<String, Object> buildValidPayload(boolean async, int orderCount) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", async);

        List<Map<String, Object>> orderInfoList = new ArrayList<>();
        for (int i = 0; i < orderCount; i++) {
            long ts = System.currentTimeMillis();
            Map<String, Object> order = new HashMap<>();
            order.put("guiOrdId", "gui-" + ts + "-" + i);
            order.put("orderId", "order-" + ts + "-" + i);
            order.put("variety", "NORMAL");
            orderInfoList.add(order);
        }
        payload.put("orderInfo", orderInfoList);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildValidPayload(false, 2);

        given()
                .headers(getHeaders(adminToken))
                .body(requestBody)
                .when()
                .post("/admin/batch/v2/cancelOrder")
                .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("status", is(true))
                .body("message", is("SUCCESS"))
                .body("errorcode", anyOf(nullValue(), emptyString()))
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus.size()", greaterThanOrEqualTo(1))
                .body("data.orderStatus[0].guiOrdId", notNullValue())
                .body("data.orderStatus[0].orderId", notNullValue())
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].statusCode", instanceOf(Integer.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // Only required fields: isAsync and orderInfo with a single minimal order
        Map<String, Object> requestBody = buildValidPayload(true, 1);

        given()
                .headers(getHeaders(adminToken))
                .body(requestBody)
                .when()
                .post("/admin/batch/v2/cancelOrder")
                .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("status", is(true))
                .body("message", is("SUCCESS"))
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus.size()", is(1))
                .body("data.orderStatus[0].guiOrdId", notNullValue())
                .body("data.orderStatus[0].orderId", notNullValue())
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].statusCode", instanceOf(Integer.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidationVariety() {
        // Test all supported variety enum values
        String[] varieties = {"NORMAL", "STOPLOSS", "AMO", "ROBO", "CO"};
        for (String variety : varieties) {
            Map<String, Object> order = new HashMap<>();
            long ts = System.currentTimeMillis();
            order.put("guiOrdId", "gui-" + ts);
            order.put("orderId", "order-" + ts);
            order.put("variety", variety);

            Map<String, Object> payload = new HashMap<>();
            payload.put("isAsync", false);
            payload.put("orderInfo", Collections.singletonList(order));

            given()
                    .headers(getHeaders(adminToken))
                    .body(payload)
                    .when()
                    .post("/admin/batch/v2/cancelOrder")
                    .then()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)))
                    .contentType(ContentType.JSON)
                    .body("status", is(true))
                    .body("message", is("SUCCESS"))
                    .body("data.orderStatus[0].variety", anyOf(nullValue(), is(variety)));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Malformed payload: orderInfo as a string instead of array
        Map<String, Object> malformedPayload = new HashMap<>();
        malformedPayload.put("isAsync", false);
        malformedPayload.put("orderInfo", "invalid-format");

        given()
                .headers(getHeaders(adminToken))
                .body(malformedPayload)
                .when()
                .post("/admin/batch/v2/cancelOrder")
                .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("message", is("FAILURE"))
                .body("errorcode", notNullValue())
                .body("data", anyOf(nullValue(), anEmptyMap()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Use an invalid/empty token
        Map<String, Object> requestBody = buildValidPayload(false, 1);

        given()
                .headers(getHeaders("invalid-token"))
                .body(requestBody)
                .when()
                .post("/admin/batch/v2/cancelOrder")
                .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", is(false))
                .body("message", is("FAILURE"))
                .body("errorcode", notNullValue())
                .body("data", anyOf(nullValue(), anEmptyMap()));
    }
}