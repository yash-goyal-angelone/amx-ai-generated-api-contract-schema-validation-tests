package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_V5AdminOrder_Test {

    private static String adminToken;
    private static final String CLIENT_ID = "J61939018";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://amxuat.internal.angelone.in";
        setupAdminAuth();
    }

    private void setupAdminAuth() {
        adminToken = System.getProperty("ADMIN_ACCESS_TOKEN");
        if (adminToken == null || adminToken.isEmpty()) {
            throw new RuntimeException("ADMIN_ACCESS_TOKEN not set");
        }
        System.out.println("✓ Admin token loaded");
    }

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
        // Additional static headers required by the API (example values)
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "UT");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Linux");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ANGELONE_APP");
        headers.put("X-GM-Id", "GM12345");
        return headers;
    }

    private Map<String, Object> buildValidOrderPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchangeSegment", "nse_cm");
        order.put("duration", "DAY");
        order.put("transactionType", "B");
        order.put("variety", "NORMAL");
        order.put("productType", "CNC");
        order.put("quantity", "5");
        order.put("price", "1500.50");
        order.put("symbolToken", "1594"); // INFY-EQ
        order.put("orderType", "L");
        order.put("guiOrderId", "test-" + System.currentTimeMillis());
        order.put("basketID", "test-" + System.currentTimeMillis());
        order.put("disclosedQuantity", "0");
        order.put("exitAllPositions", false);
        order.put("isSetExitMultiOrder", false);
        order.put("ltp", "1500.00");
        order.put("orderTag", "API_TEST");
        order.put("price", "1500.50");
        order.put("priceFeedData", new LinkedHashMap<String, Object>() {{
            put("highCircuitPrice", "1600.00");
            put("lowCircuitPrice", "1400.00");
            put("ltp", "1500.00");
            put("priceFeedLastUpdateTime", "2024-09-01T10:00:00Z");
        }});
        order.put("squareOff", "0");
        order.put("stopLoss", "0");
        order.put("stopLossPrice", "0");
        order.put("stopLossTriggerPrice", "0");
        order.put("strategyCode", "0");
        order.put("subSource", "ARQ");
        order.put("targetPrice", "0");
        order.put("targetTriggerPrice", "0");
        order.put("trailInfo", new LinkedHashMap<String, Object>() {{
            put("ltp", "1500.00");
            put("maxTrailCount", "5");
            put("trailCeilingValue", "2000.00");
            put("value", "10");
        }});
        order.put("trailTickYesNo", "NO");
        order.put("trailingStopLoss", "0");
        order.put("triggerPrice", "0");
        return order;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchangeSegment", "nse_cm");
        order.put("duration", "DAY");
        order.put("transactionType", "B");
        order.put("variety", "NORMAL");
        order.put("productType", "CNC");
        order.put("quantity", "1");
        order.put("price", "1500.00");
        order.put("symbolToken", "1594");
        order.put("orderType", "MKT");
        return order;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Test: testSuccessContract ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/admin/order");

        Map<String, Object> payload = buildValidOrderPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/v5/admin/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.orderId", notNullValue())
                .body("data.isAMO", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Test: testRequiredFieldsOnly ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/admin/order");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/v5/admin/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("message", notNullValue())
                .body("data.orderId", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Test: testEnumValidation ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/admin/order");

        List<String> orderTypes = Arrays.asList("MKT", " L", " SL", " SL-M", " SP", " 2L", " 3L", " OCO_LIMIT", " OCO_MARKET");
        List<String> durations = Arrays.asList("DAY", "IOC", "GTD", "GTC", "EOS", "CF");
        List<String> exchangeSegments = Arrays.asList("bse_cm", " nse_cm", " nse_fo", " mcx_fo", " cde_fo", " ncx_fo", " bse_fo", " nse_com");
        List<String> productTypes = Arrays.asList("CNC", " NRML", " MARGIN", " MIS", " BO", " ARB", " CO");
        List<String> transactionTypes = Arrays.asList("B", "S");
        List<String> varieties = Arrays.asList("NORMAL", "STOPLOSS", "AMO", "ROBO", "SETEXIT");

        for (String ot : orderTypes) {
            Map<String, Object> payload = buildMinimalPayload();
            payload.put("orderType", ot);
            payload.put("duration", durations.get(0));
            payload.put("exchangeSegment", exchangeSegments.get(1));
            payload.put("productType", productTypes.get(0));
            payload.put("transactionType", transactionTypes.get(0));
            payload.put("variety", varieties.get(0));

            System.out.println("\n--- Subtest with orderType: '" + ot + "' ---");
            System.out.println("Payload: " + payload);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .log().all()
            .when()
                    .post("/v5/admin/order")
            .then()
                    .log().all()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Test: testErrorResponse400 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/admin/order");

        Map<String, Object> payload = buildMinimalPayload();
        // Introduce an invalid enum value and remove a required field
        payload.put("orderType", "INVALID_TYPE");
        payload.remove("symbolToken"); // missing required field

        System.out.println("Request Payload (invalid): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/v5/admin/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Test: testErrorResponse401or403 ===");
        System.out.println("URL: " + RestAssured.baseURI + "/v5/admin/order");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        // Omit Authorization header to simulate unauthorized access
        Map<String, String> headers = new HashMap<>(getAuthHeaders());
        headers.remove("Authorization");

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/v5/admin/order")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }
}