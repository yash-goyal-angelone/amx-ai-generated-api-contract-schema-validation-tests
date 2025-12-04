package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminOrderV3Placeorder_Test {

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
        // Optional headers can be added here if needed
        return headers;
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> order = new LinkedHashMap<>();

        order.put("basketID", "test-" + System.currentTimeMillis());
        order.put("disclosedquantity", "INFY-EQ");
        order.put("duration", "DAY");
        order.put("endDate", "INFY-EQ");
        order.put("exchange", "NSE");
        order.put("exitAllPositions", false);
        order.put("ltp", "INFY-EQ");
        order.put("multiplier", "INFY-EQ");
        order.put("orderValidityDate", "test-" + System.currentTimeMillis());
        order.put("ordertag", "INFY-EQ");
        order.put("ordertype", "LIMIT");
        order.put("precision", "INFY-EQ");
        order.put("price", "INFY-EQ");
        order.put("producttype", "DELIVERY");
        order.put("quantity", "INFY-EQ");
        order.put("squareoff", "INFY-EQ");
        order.put("stoploss", "INFY-EQ");
        order.put("stoplossprice", "INFY-EQ");
        order.put("stoplosstriggerprice", "INFY-EQ");
        order.put("strategyCode", "INFY-EQ");
        order.put("subSource", "INFY-EQ");
        order.put("symboltoken", "2885");
        order.put("targetprice", "INFY-EQ");
        order.put("targettriggerprice", "INFY-EQ");
        order.put("tickSize", "INFY-EQ");
        order.put("tradingsymbol", "INFY-EQ");

        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "INFY-EQ");
        trailInfo.put("maxTrailCount", "INFY-EQ");
        trailInfo.put("trailCeilingValue", "INFY-EQ");
        trailInfo.put("value", "INFY-EQ");
        order.put("trailInfo", trailInfo);

        order.put("trailTickYesNo", "INFY-EQ");
        order.put("trailingStopLoss", "INFY-EQ");
        order.put("transactiontype", "BUY");
        order.put("triggerprice", "INFY-EQ");
        order.put("variety", "NORMAL");

        return order;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Testing: POST /admin/order/v3/placeOrder ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", notNullValue())
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.isAMO", notNullValue())
                .body("data.script", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Testing: Minimal required fields ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("tradingsymbol", "INFY-EQ");
        payload.put("exchange", "NSE");
        payload.put("ordertype", "MARKET");
        payload.put("transactiontype", "BUY");
        payload.put("quantity", "INFY-EQ");
        payload.put("price", "INFY-EQ");
        payload.put("producttype", "DELIVERY");
        payload.put("duration", "DAY");
        payload.put("variety", "NORMAL");

        System.out.println("Request Payload: " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(200), is(206)))
                .body("status", notNullValue())
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Testing: Enum field variations ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        List<String> durations = List.of("DAY", "IOC", "GTD", "GTC", "EOS");
        List<String> orderTypes = List.of("MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET", "SPREAD_ORDER", "2_LEGGED_ORDER", "3_LEGGED_ORDER", "OCO_LIMIT", "OCO_MARKET");
        List<String> exchanges = List.of("BSE", "NSE", "NFO", "MCX", "CDS", "NCDEX", "BFO");
        List<String> productTypes = List.of("DELIVERY", "CARRYFORWARD", "MARGIN", "INTRADAY", "BO", "CO", "ARB");
        List<String> transactionTypes = List.of("BUY", "SELL");
        List<String> varieties = List.of("NORMAL", "STOPLOSS", "AMO", "ROBO", "SETEXIT");

        for (String dur : durations) {
            for (String ot : orderTypes) {
                Map<String, Object> payload = buildValidPayload();
                payload.put("duration", dur);
                payload.put("ordertype", ot);
                payload.put("exchange", exchanges.get(0)); // keep exchange valid
                payload.put("producttype", productTypes.get(0));
                payload.put("transactiontype", transactionTypes.get(0));
                payload.put("variety", varieties.get(0));

                System.out.println("\n--- Subtest: duration=" + dur + ", ordertype=" + ot + " ---");
                System.out.println("Payload: " + payload);

                given()
                        .headers(getAuthHeaders())
                        .contentType(ContentType.JSON)
                        .body(payload)
                        .log().all()
                .when()
                        .post("/admin/order/v3/placeOrder")
                .then()
                        .log().all()
                        .assertThat()
                        .statusCode(anyOf(is(200), is(206)));
            }
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Testing: 400 Bad Request with missing required field ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        payload.remove("tradingsymbol"); // remove a required field

        System.out.println("Request Payload (missing tradingsymbol): " + payload);

        given()
                .headers(getAuthHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Testing: Unauthorized access (missing/invalid token) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildValidPayload();

        System.out.println("Request Payload: " + payload);

        given()
                // Intentionally omit Authorization header
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Ts", generateTimestamp())
                .header("X-ClientLocalIP", generateClientIP())
                .header("X-ClientPublicIP", generateClientIP())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("status", equalTo(false))
                .body("message", notNullValue());
    }
}