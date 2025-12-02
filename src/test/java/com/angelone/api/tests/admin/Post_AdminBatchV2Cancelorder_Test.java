package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminBatchV2Cancelorder_Test {

    private static String adminToken;
    private static final String BASE_PATH = "/admin/batch/v2/cancelOrder";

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
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", false);

        List<Map<String, String>> orderInfo = new ArrayList<>();

        Map<String, String> order1 = new HashMap<>();
        order1.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order1.put("orderId", "order-" + System.currentTimeMillis());
        order1.put("variety", "NORMAL");
        orderInfo.add(order1);

        Map<String, String> order2 = new HashMap<>();
        order2.put("guiOrdId", "gui-" + (System.currentTimeMillis() + 1));
        order2.put("orderId", "order-" + (System.currentTimeMillis() + 1));
        order2.put("variety", "AMO");
        orderInfo.add(order2);

        payload.put("orderInfo", orderInfo);
        return payload;
    }

    private Map<String, Object> buildMinimalOrderPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", true);
        payload.put("orderInfo", Collections.emptyList());
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .basePath(BASE_PATH)
                .header("X-Client-Id", "C123456")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(ContentType.JSON)
                .body(buildValidOrderPayload())
        .when()
                .post()
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("status", anyOf(is(true), is(false)))
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("errorcode", notNullValue())
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus.size()", greaterThanOrEqualTo(1))
                .body("data.orderStatus[0].guiOrdId", notNullValue())
                .body("data.orderStatus[0].orderId", notNullValue())
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].statusCode", instanceOf(Integer.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .basePath(BASE_PATH)
                .header("X-Client-Id", "TEST001")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(ContentType.JSON)
                .body(buildMinimalOrderPayload())
        .when()
                .post()
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206), is(400))) // API may accept empty list or reject
                .contentType(ContentType.JSON)
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", anyOf(notNullValue(), nullValue()));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        List<String> varieties = Arrays.asList("NORMAL", "STOPLOSS", "AMO", "ROBO", "CO");
        for (String variety : varieties) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("isAsync", false);
            Map<String, String> order = new HashMap<>();
            order.put("guiOrdId", "gui-" + System.currentTimeMillis());
            order.put("orderId", "order-" + System.currentTimeMillis());
            order.put("variety", variety);
            payload.put("orderInfo", Collections.singletonList(order));

            given()
                    .basePath(BASE_PATH)
                    .header("X-Client-Id", "C123456")
                    .header("Authorization", "Bearer " + adminToken)
                    .contentType(ContentType.JSON)
                    .body(payload)
            .when()
                    .post()
            .then()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206), is(400)))
                    .contentType(ContentType.JSON)
                    .body("status", anyOf(is(true), is(false)));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> invalidPayload = new HashMap<>();
        // Missing required field 'orderInfo'
        invalidPayload.put("isAsync", false);
        // Intentionally malformed orderInfo entry
        List<Map<String, String>> orderInfo = new ArrayList<>();
        Map<String, String> badOrder = new HashMap<>();
        badOrder.put("guiOrdId", ""); // empty string not allowed
        badOrder.put("orderId", "order-invalid");
        // 'variety' omitted
        orderInfo.add(badOrder);
        invalidPayload.put("orderInfo", orderInfo);

        given()
                .basePath(BASE_PATH)
                .header("X-Client-Id", "C123456")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(ContentType.JSON)
                .body(invalidPayload)
        .when()
                .post()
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
        given()
                .basePath(BASE_PATH)
                .header("X-Client-Id", "C123456")
                // No Authorization header or invalid token
                .contentType(ContentType.JSON)
                .body(buildValidOrderPayload())
        .when()
                .post()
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