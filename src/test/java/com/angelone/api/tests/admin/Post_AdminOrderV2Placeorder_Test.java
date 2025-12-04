package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminOrderV2Placeorder_Test {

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
        // Add other optional headers if needed
        return headers;
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();

        order.put("basketID", "test-" + System.currentTimeMillis()); // STRING - dynamic ID
        order.put("disclosedquantity", "test_value"); // STRING - no example in schema
        order.put("duration", "DAY"); // STRING - valid values: DAY, IOC, GTD
        order.put("endDate", "test_value"); // STRING - no example in schema
        order.put("exchange", "BSE"); // STRING - valid values: BSE, NSE, NFO
        order.put("exitAllPositions", false); // BOOLEAN - no example in schema
        order.put("ltp", "test_value"); // STRING - no example in schema
        order.put("multiplier", "test_value"); // STRING - no example in schema
        order.put("orderValidityDate", "test-" + System.currentTimeMillis()); // STRING - dynamic ID
        order.put("ordertag", "test_value"); // STRING - no example in schema
        order.put("ordertype", "MARKET"); // STRING - valid values: MARKET, LIMIT, STOPLOSS_LIMIT
        order.put("precision", "test_value"); // STRING - no example in schema
        order.put("price", "test_value"); // STRING - no example in schema
        order.put("producttype", "DELIVERY"); // STRING - valid values: DELIVERY, CARRYFORWARD, MARGIN
        order.put("quantity", "test_value"); // STRING - no example in schema
        order.put("squareoff", "test_value"); // STRING - no example in schema
        order.put("stoploss", "test_value"); // STRING - no example in schema
        order.put("stoplossprice", "test_value"); // STRING - no example in schema
        order.put("stoplosstriggerprice", "test_value"); // STRING - no example in schema
        order.put("strategyCode", "test_value"); // STRING - no example in schema
        order.put("subSource", "test_value"); // STRING - no example in schema
        order.put("symboltoken", "test_value"); // STRING - no example in schema
        order.put("targetprice", "test_value"); // STRING - no example in schema
        order.put("targettriggerprice", "test_value"); // STRING - no example in schema
        order.put("tickSize", "test_value"); // STRING - no example in schema
        order.put("tradingsymbol", "test_value"); // STRING - no example in schema

        // TrailInfo nested object
        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "test_value"); // STRING - no example in schema
        trailInfo.put("maxTrailCount", "test_value"); // STRING - no example in schema
        trailInfo.put("trailCeilingValue", "test_value"); // STRING - no example in schema
        trailInfo.put("value", "test_value"); // STRING - no example in schema
        order.put("trailInfo", trailInfo);

        order.put("trailTickYesNo", "test_value"); // STRING - no example in schema
        order.put("trailingStopLoss", "test_value"); // STRING - no example in schema
        order.put("transactiontype", "BUY"); // STRING - valid values: BUY, SELL
        order.put("triggerprice", "test_value"); // STRING - no example in schema
        order.put("variety", "NORMAL"); // STRING - valid values: NORMAL, STOPLOSS, AMO

        return order;
    }

    private Map<String, Object> buildMinimalPayload() {
        // Minimal payload using only fields that are most likely required.
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("basketID", "test-" + System.currentTimeMillis());
        order.put("duration", "DAY");
        order.put("exchange", "BSE");
        order.put("exitAllPositions", false);
        order.put("ordertype", "MARKET");
        order.put("producttype", "DELIVERY");
        order.put("quantity", "test_value");
        order.put("tradingsymbol", "test_value");
        order.put("transactiontype", "BUY");
        order.put("variety", "NORMAL");
        // Add nested trailInfo with minimal fields
        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "test_value");
        order.put("trailInfo", trailInfo);
        return order;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Testing: POST /admin/order/v2/placeOrder ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Testing: Minimal payload for /admin/order/v2/placeOrder ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Testing: Enum variations for /admin/order/v2/placeOrder ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        String[] durations = {"DAY", "IOC", "GTD"};
        String[] exchanges = {"BSE", "NSE", "NFO"};
        String[] ordertypes = {"MARKET", "LIMIT", "STOPLOSS_LIMIT"};
        String[] producttypes = {"DELIVERY", "CARRYFORWARD", "MARGIN"};
        String[] transactionTypes = {"BUY", "SELL"};
        String[] varieties = {"NORMAL", "STOPLOSS", "AMO"};

        for (String dur : durations) {
            for (String exch : exchanges) {
                Map<String, Object> payload = buildValidPayload();
                payload.put("duration", dur);
                payload.put("exchange", exch);
                payload.put("ordertype", ordertypes[0]); // keep valid
                payload.put("producttype", producttypes[0]);
                payload.put("transactiontype", transactionTypes[0]);
                payload.put("variety", varieties[0]);

                System.out.println("\n--- Subtest: duration=" + dur + ", exchange=" + exch + " ---");
                System.out.println("Payload: " + payload);

                given()
                        .headers(getAuthHeaders())
                        .contentType(ContentType.JSON)
                        .body(payload)
                        .log().all()
                .when()
                        .post("/admin/order/v2/placeOrder")
                .then()
                        .log().all()
                        .assertThat()
                        .statusCode(anyOf(is(200), is(206)));
            }
        }

        // Additional checks for other enums
        for (String ot : ordertypes) {
            Map<String, Object> payload = buildValidPayload();
            payload.put("ordertype", ot);
            System.out.println("\n--- Subtest: ordertype=" + ot + " ---");
            System.out.println("Payload: " + payload);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .log().all()
            .when()
                    .post("/admin/order/v2/placeOrder")
            .then()
                    .log().all()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)));
        }

        for (String pt : producttypes) {
            Map<String, Object> payload = buildValidPayload();
            payload.put("producttype", pt);
            System.out.println("\n--- Subtest: producttype=" + pt + " ---");
            System.out.println("Payload: " + payload);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .log().all()
            .when()
                    .post("/admin/order/v2/placeOrder")
            .then()
                    .log().all()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)));
        }

        for (String tt : transactionTypes) {
            Map<String, Object> payload = buildValidPayload();
            payload.put("transactiontype", tt);
            System.out.println("\n--- Subtest: transactiontype=" + tt + " ---");
            System.out.println("Payload: " + payload);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .log().all()
            .when()
                    .post("/admin/order/v2/placeOrder")
            .then()
                    .log().all()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)));
        }

        for (String var : varieties) {
            Map<String, Object> payload = buildValidPayload();
            payload.put("variety", var);
            System.out.println("\n--- Subtest: variety=" + var + " ---");
            System.out.println("Payload: " + payload);

            given()
                    .headers(getAuthHeaders())
                    .contentType(ContentType.JSON)
                    .body(payload)
                    .log().all()
            .when()
                    .post("/admin/order/v2/placeOrder")
            .then()
                    .log().all()
                    .assertThat()
                    .statusCode(anyOf(is(200), is(206)));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Testing: 400 Bad Request for /admin/order/v2/placeOrder ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        // Remove a required field to trigger validation error
        payload.remove("tradingsymbol");
        // Introduce an invalid format for price
        payload.put("price", "invalid_price");

        System.out.println("Request Payload (invalid): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Testing: Unauthorized (401/403) for /admin/order/v2/placeOrder ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        // Omit Authorization header
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", CLIENT_ID);
        headers.put("X-Ts", generateTimestamp());
        headers.put("X-ClientLocalIP", generateClientIP());
        headers.put("X-ClientPublicIP", generateClientIP());

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }
}