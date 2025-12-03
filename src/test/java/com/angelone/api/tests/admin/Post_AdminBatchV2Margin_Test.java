package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminBatchV2Margin_Test {

    private static String adminToken;
    private static final String CLIENT_ID = "J61939018";
    private static final String GM_ID = "GM123456"; // placeholder, replace with valid GM ID if needed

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

    private Map<String, String> getAuthHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-GM-Id", GM_ID);
        // optional/common headers with dummy realistic values
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "WEB");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Linux");
        headers.put("X-Location", "Bangalore");
        headers.put("X-AppID", "AMX_ADMIN");
        return headers;
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos1 = new HashMap<>();
        pos1.put("exchange", "NSE");
        pos1.put("price", 1500.75);
        pos1.put("productType", "DELIVERY");
        pos1.put("qty", 5);
        pos1.put("token", "3148");
        pos1.put("tradeType", "SELL");
        positions.add(pos1);

        Map<String, Object> pos2 = new HashMap<>();
        pos2.put("exchange", "NSE");
        pos2.put("price", 1525.50);
        pos2.put("productType", "INTRADAY");
        pos2.put("qty", 2);
        pos2.put("token", "3150");
        pos2.put("tradeType", "BUY");
        positions.add(pos2);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        // Same as full payload because all fields are required by schema,
        // but we keep only one position to represent minimal valid request.
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "NSE");
        pos.put("price", 1480.00);
        pos.put("productType", "DELIVERY");
        pos.put("qty", 1);
        pos.put("token", "3149");
        pos.put("tradeType", "BUY");
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildPayloadWithEnum(String tradeType, String productType) {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "NSE");
        pos.put("price", 1490.25);
        pos.put("productType", productType);
        pos.put("qty", 3);
        pos.put("token", "3151");
        pos.put("tradeType", tradeType);
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data", notNullValue())
                .body("data.marginComponents", notNullValue())
                .body("data.marginComponents.deliveryMargin", notNullValue())
                .body("data.marginComponents.exposureMargin", notNullValue())
                .body("data.marginComponents.spanMargin", notNullValue())
                .body("data.totalMarginRequired", notNullValue())
                .body("data.marginBreakup", notNullValue())
                .body("data.marginBreakup.size()", greaterThanOrEqualTo(1))
                .body("data.marginBreakup[0].exchange", notNullValue())
                .body("data.marginBreakup[0].productType", notNullValue())
                .body("data.marginBreakup[0].totalMarginRequired", notNullValue())
                .body("errorcode", equalTo("AB11001"))
                .body("message", equalTo("SUCCESS"));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(buildMinimalPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data", notNullValue())
                .body("data.totalMarginRequired", notNullValue())
                .body("errorcode", equalTo("AB11001"))
                .body("message", equalTo("SUCCESS"));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Test BUY/SELL and DELIVERY/INTRADAY combos
        String[][] combos = {
                {"BUY", "DELIVERY"},
                {"SELL", "INTRADAY"},
                {"BUY", "INTRADAY"},
                {"SELL", "DELIVERY"}
        };

        for (String[] combo : combos) {
            Map<String, Object> payload = buildPayloadWithEnum(combo[0], combo[1]);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
            .when()
                    .post("/admin/batch/v2/margin")
            .then()
                    .assertThat()
                    .statusCode(200)
                    .body("status", equalTo(true))
                    .body("data", notNullValue())
                    .body("errorcode", equalTo("AB11001"))
                    .body("message", equalTo("SUCCESS"));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Build payload missing required field 'exchange' in position
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> badPos = new HashMap<>();
        // badPos.put("exchange", "NSE"); // intentionally omitted
        badPos.put("price", 1500);
        badPos.put("productType", "DELIVERY");
        badPos.put("qty", 2);
        badPos.put("token", "3152");
        badPos.put("tradeType", "BUY");
        positions.add(badPos);
        payload.put("positions", positions);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/batch/v2/margin")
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
        // Omit Authorization header to simulate unauthorized access
        Map<String, String> headers = new HashMap<>(getAuthHeaders());
        headers.remove("Authorization"); // remove token

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .assertThat()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }
}