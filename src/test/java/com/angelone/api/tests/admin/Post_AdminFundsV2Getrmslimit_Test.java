import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminFundsV2Getrmslimit_Test {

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

    private Map<String, Object> getHeaders(String token) {
        Map<String, Object> headers = new HashMap<>();
        // Required headers
        headers.put("X-Client-Id", "test-client-" + System.currentTimeMillis());
        headers.put("X-Gm-Id", "test-gm-" + System.currentTimeMillis());
        // Authentication header (assuming Bearer token)
        headers.put("Authorization", "Bearer " + token);
        // Optional but realistic headers
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "API_TEST");
        headers.put("X-ClientLocalIP", "127.0.0.1");
        headers.put("X-ClientPublicIP", "127.0.0.1");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", "req-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "TestSystem");
        headers.put("X-Location", "Bangalore");
        headers.put("X-AppID", "AngelOneTestApp");
        return headers;
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("exchange", "NSE");
        payload.put("product", "DELIVERY");
        payload.put("segment", "EQUITY");
        return payload;
    }

    private Map<String, Object> buildPayloadWithOverrides(Map<String, Object> overrides) {
        Map<String, Object> payload = buildValidPayload();
        if (overrides != null) {
            payload.putAll(overrides);
        }
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> headers = getHeaders(adminToken);
        Map<String, Object> payload = buildValidPayload();

        given()
                .contentType(ContentType.JSON)
                .headers(headers)
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", notNullValue())
                // Validate a few numeric fields inside data
                .body("data.DCdsSpreadBenefit", notNullValue())
                .body("data.DCdsSpreadBenefit", instanceOf(Number.class))
                .body("data.cashDeposit", notNullValue())
                .body("data.cashDeposit", instanceOf(Number.class))
                .body("data.fundsAvailable", notNullValue())
                .body("data.fundsAvailable", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        // Assuming only exchange and product are mandatory for a minimal request
        Map<String, Object> overrides = new HashMap<>();
        overrides.put("segment", null); // omit optional segment
        Map<String, Object> payload = buildPayloadWithOverrides(overrides);
        payload.remove("segment"); // ensure it's not sent

        Map<String, Object> headers = getHeaders(adminToken);

        given()
                .contentType(ContentType.JSON)
                .headers(headers)
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data", notNullValue())
                .body("data.fundsForTrading", notNullValue())
                .body("data.fundsForTrading", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        String[] exchanges = {"NSE", "BSE"};
        String[] products = {"DELIVERY", "INTRADAY"};
        String[] segments = {"EQUITY", "FUTURES"};

        for (String exchange : exchanges) {
            for (String product : products) {
                for (String segment : segments) {
                    Map<String, Object> payload = new HashMap<>();
                    payload.put("exchange", exchange);
                    payload.put("product", product);
                    payload.put("segment", segment);

                    Map<String, Object> headers = getHeaders(adminToken);

                    given()
                            .contentType(ContentType.JSON)
                            .headers(headers)
                            .body(payload)
                    .when()
                            .post("/admin/funds/v2/getRMSLimit")
                    .then()
                            .assertThat()
                            .statusCode(200)
                            .body("status", equalTo(true))
                            .body("data", notNullValue())
                            .body("data.fundsAvailable", notNullValue())
                            .body("data.fundsAvailable", instanceOf(Number.class));
                }
            }
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Malformed payload: exchange as number, missing required header X-Client-Id
        Map<String, Object> payload = new HashMap<>();
        payload.put("exchange", 12345); // invalid type
        payload.put("product", "DELIVERY");
        payload.put("segment", "EQUITY");

        Map<String, Object> headers = getHeaders(adminToken);
        headers.remove("X-Client-Id"); // omit required header

        given()
                .contentType(ContentType.JSON)
                .headers(headers)
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .assertThat()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Use an invalid/empty token
        Map<String, Object> headers = getHeaders("invalid-token");
        Map<String, Object> payload = buildValidPayload();

        given()
                .contentType(ContentType.JSON)
                .headers(headers)
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimit")
        .then()
                .assertThat()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }
}
