package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.HashMap;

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

    // ------------------- Dynamic Header Helpers -------------------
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

        // Optional/required static headers – realistic placeholder values
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "SRC123");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", "REQ-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "Windows10;Chrome90");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "APP001");
        headers.put("X-Order-Uniqueno", "ORD-" + System.currentTimeMillis());
        headers.put("X-GM-Id", "GM12345");
        return headers;
    }

    private Map<String, String> getHeadersWithoutAuth() {
        Map<String, String> headers = getAuthHeaders();
        headers.remove("Authorization");
        return headers;
    }

    // ------------------- Payload Builder -------------------
    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();

        // ----- Mandatory Field Type Mapping (copy‑exact) -----
        payload.put("basketID", "example_value");                     // STRING
        payload.put("disclosedquantity", "example_value");            // STRING
        payload.put("duration", "example_value");                     // STRING
        payload.put("endDate", "example_value");                      // STRING
        payload.put("exchange", "example_value");                     // STRING
        payload.put("exitAllPositions", true);                        // BOOLEAN
        payload.put("ltp", "example_value");                          // STRING
        payload.put("multiplier", "example_value");                    // STRING
        payload.put("orderValidityDate", "example_value");            // STRING
        payload.put("ordertag", "example_value");                     // STRING
        payload.put("ordertype", "example_value");                    // STRING
        payload.put("precision", "example_value");                    // STRING
        payload.put("price", "example_value");                        // STRING
        payload.put("producttype", "example_value");                  // STRING
        payload.put("quantity", "example_value");                     // STRING
        payload.put("squareoff", "example_value");                    // STRING
        payload.put("stoploss", "example_value");                     // STRING
        payload.put("stoplossprice", "example_value");                // STRING
        payload.put("stoplosstriggerprice", "example_value");         // STRING
        payload.put("strategyCode", "example_value");                 // STRING
        payload.put("subSource", "example_value");                    // STRING
        payload.put("symboltoken", "example_value");                  // STRING
        payload.put("targetprice", "example_value");                  // STRING
        payload.put("targettriggerprice", "example_value");           // STRING
        payload.put("tickSize", "example_value");                     // STRING
        payload.put("tradingsymbol", "example_value");                // STRING

        // Nested object trailInfo
        Map<String, Object> trailInfo = new LinkedHashMap<>();
        trailInfo.put("ltp", "example_value");                        // STRING
        trailInfo.put("maxTrailCount", "example_value");              // STRING
        trailInfo.put("trailCeilingValue", "example_value");          // STRING
        trailInfo.put("value", "example_value");                      // STRING
        payload.put("trailInfo", trailInfo);

        payload.put("trailTickYesNo", "example_value");               // STRING
        payload.put("trailingStopLoss", "example_value");            // STRING
        payload.put("transactiontype", "example_value");              // STRING
        payload.put("triggerprice", "example_value");                 // STRING
        payload.put("variety", "example_value");                      // STRING

        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("exchange", "NSE");
        payload.put("ordertype", "MARKET");
        payload.put("producttype", "INTRADAY");
        payload.put("quantity", "1");
        payload.put("transactiontype", "BUY");
        payload.put("variety", "NORMAL");
        payload.put("tradingsymbol", "INFY-EQ");
        payload.put("price", "1500.00");
        payload.put("duration", "DAY");
        payload.put("exitAllPositions", false);
        return payload;
    }

    private Map<String, Object> buildInvalidPayload() {
        Map<String, Object> payload = new LinkedHashMap<>();
        // Missing required field 'exchange' and invalid price format
        payload.put("ordertype", "MARKET");
        payload.put("producttype", "INTRADAY");
        payload.put("quantity", "1");
        payload.put("transactiontype", "BUY");
        payload.put("variety", "NORMAL");
        payload.put("tradingsymbol", "INFY-EQ");
        payload.put("price", "invalid_price");
        payload.put("duration", "DAY");
        payload.put("exitAllPositions", false);
        return payload;
    }

    // ------------------- Test Cases -------------------

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        System.out.println("\n=== Testing: POST /admin/order/v3/placeOrder (Success) ===");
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
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue())
                .body("data.isAMO", anyOf(is(true), is(false)))
                .body("data.script", notNullValue())
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        System.out.println("\n=== Testing: POST /admin/order/v3/placeOrder (Minimal Payload) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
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
                .body("status", anyOf(is(true), is(false)))
                .body("message", notNullValue())
                .body("data", notNullValue())
                .body("data.orderid", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        System.out.println("\n=== Testing: POST /admin/order/v3/placeOrder (Enum Variations) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        // Test a set of valid enum combinations
        String[] durations = {"DAY", "IOC", "GTD"};
        String[] orderTypes = {"MARKET", "LIMIT", "STOPLOSS_LIMIT"};
        String[] transactionTypes = {"BUY", "SELL"};
        String[] varieties = {"NORMAL", "AMO", "ROBO"};

        for (String dur : durations) {
            for (String ot : orderTypes) {
                for (String tt : transactionTypes) {
                    for (String var : varieties) {
                        Map<String, Object> payload = buildMinimalPayload();
                        payload.put("duration", dur);
                        payload.put("ordertype", ot);
                        payload.put("transactiontype", tt);
                        payload.put("variety", var);

                        System.out.println("\n--- Subtest: duration=" + dur + ", ordertype=" + ot +
                                ", transactiontype=" + tt + ", variety=" + var + " ---");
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
                                .statusCode(anyOf(is(200), is(206)))
                                .body("status", anyOf(is(true), is(false)))
                                .body("message", notNullValue())
                                .body("data.orderid", notNullValue());
                    }
                }
            }
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        System.out.println("\n=== Testing: POST /admin/order/v3/placeOrder (Invalid Payload → 400) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildInvalidPayload();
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
                .statusCode(400)
                .body("message", notNullValue())
                .body("status", anyOf(is(true), is(false)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse401or403() {
        System.out.println("\n=== Testing: POST /admin/order/v3/placeOrder (Missing/Invalid Token → 401/403) ===");
        System.out.println("URL: " + RestAssured.baseURI + "/admin/order/v3/placeOrder");

        Map<String, Object> payload = buildMinimalPayload();
        System.out.println("Request Payload: " + payload);

        given()
                .headers(getHeadersWithoutAuth())
                .contentType(ContentType.JSON)
                .body(payload)
                .log().all()
        .when()
                .post("/admin/order/v3/placeOrder")
        .then()
                .log().all()
                .assertThat()
                .statusCode(anyOf(is(401), is(403)))
                .body("message", notNullValue());
    }
}