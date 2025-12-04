package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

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
        // optional but realistic static headers
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "WEB");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ANGELONE");
        headers.put("X-Order-Uniqueno", "ORD-" + System.currentTimeMillis());
        headers.put("X-GM-Id", "GM12345");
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
        order.put("trailTickYesNo", "INFY-EQ");
        order.put("trailingStopLoss", "INFY-EQ");
        order.put("transactiontype", "BUY");
        order.put("triggerprice", "INFY-EQ");
        order.put("variety", "NORMAL");

        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "INFY-EQ");
        trailInfo.put("maxTrailCount", "INFY-EQ");
        trailInfo.put("trailCeilingValue", "INFY-EQ");
        trailInfo.put("value", "INFY-EQ");
        order.put("trailInfo", trailInfo);

        return order;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> order = new LinkedHashMap<>();
        order.put("exchange", "NSE");
        order.put("tradingsymbol", "INFY-EQ");
        order.put("ordertype", "MARKET");
        order.put("quantity", "1");
        order.put("price", "1500.50");
        order.put("transactiontype", "BUY");
        order.put("variety", "NORMAL");
        order.put("producttype", "DELIVERY");
        order.put("duration", "DAY");
        order.put("exitAllPositions", false);
        return order;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Testing: POST /admin/order/v2/placeOrder (Success) ===");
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
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Testing: POST /admin/order/v2/placeOrder (Minimal Payload) ===");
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
                .body("data", notNullValue())
                .body("data.orderid", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Testing: POST /admin/order/v2/placeOrder (Enum Variations) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        List<String> orderTypes = Arrays.asList("MARKET", "LIMIT", "STOPLOSS_LIMIT", "STOPLOSS_MARKET");
        List<String> transactionTypes = Arrays.asList("BUY", "SELL");
        List<String> varieties = Arrays.asList("NORMAL", "STOPLOSS", "AMO", "ROBO", "SETEXIT");
        List<String> durations = Arrays.asList("DAY", "IOC", "GTD", "GTC", "EOS");

        for (String ot : orderTypes) {
            for (String tt : transactionTypes) {
                for (String var : varieties) {
                    for (String dur : durations) {
                        Map<String, Object> payload = buildMinimalPayload();
                        payload.put("ordertype", ot);
                        payload.put("transactiontype", tt);
                        payload.put("variety", var);
                        payload.put("duration", dur);

                        System.out.println("\n--- Subtest: ordertype=" + ot + ", transactiontype=" + tt +
                                ", variety=" + var + ", duration=" + dur + " ---");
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
            }
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Testing: POST /admin/order/v2/placeOrder (Invalid Payload) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        // Introduce an invalid field: price with non‑numeric string
        payload.put("price", "invalid_price");
        // Remove a required field to trigger validation error
        payload.remove("tradingsymbol");

        System.out.println("Invalid Request Payload: " + payload);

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
                .body("status", is(false))
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Testing: POST /admin/order/v2/placeOrder (Unauthorized) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v2/placeOrder");

        Map<String, Object> payload = buildValidPayload();
        System.out.println("Request Payload: " + payload);

        // Use an invalid token
        Map<String, String> badHeaders = new HashMap<>(getAuthHeaders());
        badHeaders.put("Authorization", "Bearer invalid_token");

        given()
                .headers(badHeaders)
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v2/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("status", is(false))
                .body("message", notNullValue());
    }
}