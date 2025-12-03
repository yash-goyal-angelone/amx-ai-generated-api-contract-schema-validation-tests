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
        // Get admin token from system property (set via -DADMIN_ACCESS_TOKEN=xxxx)
        adminToken = System.getProperty("ADMIN_ACCESS_TOKEN");
        if (adminToken == null || adminToken.isEmpty()) {
            throw new RuntimeException("ADMIN_ACCESS_TOKEN not set");
        }
        System.out.println("✓ Admin token loaded");
    }

    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-Client-Id", CLIENT_ID);
        return headers;
    }

    private Map<String, Object> buildValidPayload(boolean includeIsAsync, boolean isAsyncValue, List<Map<String, String>> orderInfo) {
        Map<String, Object> payload = new LinkedHashMap<>();
        if (includeIsAsync) {
            payload.put("isAsync", isAsyncValue);
        }
        payload.put("orderInfo", orderInfo);
        return payload;
    }

    private List<Map<String, String>> buildOrderInfoList(String... varieties) {
        List<Map<String, String>> list = new ArrayList<>();
        for (String variety : varieties) {
            Map<String, String> order = new HashMap<>();
            order.put("guiOrdId", "test-gui-" + System.currentTimeMillis());
            order.put("orderId", "test-ord-" + System.currentTimeMillis());
            order.put("variety", variety);
            list.add(order);
        }
        return list;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        List<Map<String, String>> orders = buildOrderInfoList("NORMAL", "NORMAL");
        Map<String, Object> payload = buildValidPayload(true, false, orders);

        given()
                .headers(getAuthHeaders())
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
                .body("data.orderStatus[0].statusCode", instanceOf(Integer.class))
                .body("errorcode", anyOf(nullValue(), equalTo("")));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // isAsync is optional, omit it
        List<Map<String, String>> orders = buildOrderInfoList("NORMAL");
        Map<String, Object> payload = buildValidPayload(false, false, orders);

        given()
                .headers(getAuthHeaders())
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
    public void testEnumValidation() {
        // Variety field may accept values like NORMAL, STOP, LIMIT etc.
        List<String> validVarieties = Arrays.asList("NORMAL", "STOP", "LIMIT");
        for (String variety : validVarieties) {
            List<Map<String, String>> orders = buildOrderInfoList(variety);
            Map<String, Object> payload = buildValidPayload(true, false, orders);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
            .when()
                    .post("/admin/batch/v2/cancelOrder")
            .then()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)))
                    .body("status", is(true))
                    .body("message", equalTo("SUCCESS"))
                    .body("data.orderStatus[0].variety", equalTo(variety));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Missing required field orderInfo
        Map<String, Object> payload = new HashMap<>();
        payload.put("isAsync", false);

        given()
                .headers(getAuthHeaders())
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
        // Omit Authorization header
        List<Map<String, String>> orders = buildOrderInfoList("NORMAL");
        Map<String, Object> payload = buildValidPayload(true, false, orders);

        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", CLIENT_ID); // only client id, no auth

        given()
                .headers(headers)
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