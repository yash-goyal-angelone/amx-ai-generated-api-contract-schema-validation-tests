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
    private static final String CLIENT_ID = "J61939018";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://amxuat.internal.angelone.in";
        setupAdminAuth();
    }

    private void setupAdminAuth() {
        // Get admin token from system property
        adminToken = System.getProperty("ADMIN_ACCESS_TOKEN");
        if (adminToken == null || adminToken.isEmpty()) {
            throw new RuntimeException("ADMIN_ACCESS_TOKEN not set");
        }
        System.out.println("✓ Admin token loaded");
    }

    // -------------------- Dynamic Header Helpers --------------------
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
        return headers;
    }

    // -------------------- Payload Builders --------------------
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("isAsync", false);

        List<Map<String, Object>> orderInfoList = new ArrayList<>();

        Map<String, Object> order1 = new LinkedHashMap<>();
        order1.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order1.put("orderId", "ord-" + System.currentTimeMillis());
        order1.put("variety", "NORMAL");
        orderInfoList.add(order1);

        Map<String, Object> order2 = new LinkedHashMap<>();
        order2.put("guiOrdId", "gui-" + (System.currentTimeMillis() + 1));
        order2.put("orderId", "ord-" + (System.currentTimeMillis() + 1));
        order2.put("variety", "NORMAL");
        orderInfoList.add(order2);

        payload.put("orderInfo", orderInfoList);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("isAsync", true);

        List<Map<String, Object>> orderInfoList = new ArrayList<>();
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("guiOrdId", "gui-" + System.currentTimeMillis());
        order.put("orderId", "ord-" + System.currentTimeMillis());
        order.put("variety", "NORMAL");
        orderInfoList.add(order);

        payload.put("orderInfo", orderInfoList);
        return payload;
    }

    private Map<String, Object> buildInvalidPayload() {
        // isAsync as String (invalid) and missing orderInfo
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("isAsync", "true"); // invalid type
        return payload;
    }

    // -------------------- Test Cases --------------------
    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildValidPayload();

        Response response =
                given()
                        .headers(getAuthHeaders())
                        .contentType(ContentType.JSON)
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
                        .body("data.orderStatus.size()", greaterThanOrEqualTo(1))
                        // Validate each order status item
                        .body("data.orderStatus[0].guiOrdId", notNullValue())
                        .body("data.orderStatus[0].orderId", notNullValue())
                        .body("data.orderStatus[0].status", notNullValue())
                        .body("data.orderStatus[0].statusCode", notNullValue())
                        .extract()
                        .response();

        // Additional type assertions (optional)
        response.then().body("status", instanceOf(Boolean.class));
        response.then().body("data.orderStatus[0].statusCode", instanceOf(Integer.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> requestBody = buildMinimalPayload();

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                .body("status", anyOf(is(true), is(false)))
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("data.orderStatus", notNullValue())
                .body("data.orderStatus[0].guiOrdId", notNullValue())
                .body("data.orderStatus[0].orderId", notNullValue())
                .body("data.orderStatus[0].status", notNullValue())
                .body("data.orderStatus[0].statusCode", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        Map<String, Object> requestBody = buildValidPayload();

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(requestBody)
        .when()
                .post("/admin/batch/v2/cancelOrder")
        .then()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .contentType(ContentType.JSON)
                // Enum validation for response fields
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")))
                .body("status", anyOf(is(true), is(false)))
                .body("errorcode", anyOf(
                        equalTo("AB11001"),
                        equalTo("AB11002"),
                        equalTo("AB11003")
                ));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> requestBody = buildInvalidPayload();

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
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
        Map<String, Object> requestBody = buildValidPayload();

        // Intentionally omit Authorization header
        Map<String, String> headers = new HashMap<>();
        headers.putAll(getAuthHeaders());
        headers.remove("Authorization"); // remove token

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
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