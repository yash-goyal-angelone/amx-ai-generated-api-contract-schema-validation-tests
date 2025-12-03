import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminBatchV2Margin_Test {

    private static String adminToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";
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

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos1 = new HashMap<>();
        pos1.put("exchange", "NSE");
        pos1.put("price", 1500.50);
        pos1.put("productType", "DELIVERY");
        pos1.put("qty", 5);
        pos1.put("token", "3148");
        pos1.put("tradeType", "SELL");
        positions.add(pos1);

        Map<String, Object> pos2 = new HashMap<>();
        pos2.put("exchange", "NSE");
        pos2.put("price", 1520.75);
        pos2.put("productType", "INTRADAY");
        pos2.put("qty", 3);
        pos2.put("token", "3158");
        pos2.put("tradeType", "BUY");
        positions.add(pos2);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "NSE");
        pos.put("price", 1400);
        pos.put("productType", "DELIVERY");
        pos.put("qty", 1);
        pos.put("token", "3148");
        pos.put("tradeType", "BUY");
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildPayloadWithEnumVariation(String tradeType) {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "NSE");
        pos.put("price", 1550);
        pos.put("productType", "INTRADAY");
        pos.put("qty", 2);
        pos.put("token", "3168");
        pos.put("tradeType", tradeType); // BUY or SELL
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-Client-Id", "test-client-" + System.currentTimeMillis());
        headers.put("X-GM-Id", "test-gm-" + System.currentTimeMillis());
        // optional headers can be added as needed
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "API_TEST");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        return headers;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                // top level fields
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("errorcode", anyOf(nullValue(), equalTo("")))
                // data object existence
                .body("data", notNullValue())
                // marginComponents fields
                .body("data.marginComponents", notNullValue())
                .body("data.marginComponents.deliveryMargin", notNullValue())
                .body("data.marginComponents.exposureMargin", notNullValue())
                .body("data.marginComponents.marginBenefit", notNullValue())
                .body("data.marginComponents.netPremium", notNullValue())
                .body("data.marginComponents.nonNFOMargin", notNullValue())
                .body("data.marginComponents.spanMargin", notNullValue())
                // marginBreakup array validation
                .body("data.marginBreakup", notNullValue())
                .body("data.marginBreakup.size()", greaterThanOrEqualTo(0))
                .body("data.marginBreakup[0].exchange", notNullValue())
                .body("data.marginBreakup[0].productType", notNullValue())
                .body("data.marginBreakup[0].totalMarginRequired", notNullValue())
                // optionsBuy array validation (if present)
                .body("data.optionsBuy", notNullValue())
                // totalMarginRequired
                .body("data.totalMarginRequired", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(buildMinimalPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data", notNullValue())
                .body("data.totalMarginRequired", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Test BUY enum
        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(buildPayloadWithEnumVariation("BUY"))
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true));

        // Test SELL enum
        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(buildPayloadWithEnumVariation("SELL"))
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> invalidPayload = new HashMap<>();
        // Missing required 'positions' field
        invalidPayload.put("invalidField", "value");

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(invalidPayload)
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header
        Map<String, String> headersWithoutAuth = new HashMap<>(commonHeaders());
        headersWithoutAuth.remove("Authorization");

        given()
                .contentType(ContentType.JSON)
                .headers(headersWithoutAuth)
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}