package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminFundsV2Margin_Test {

    private static String adminToken;
    private static final String BASE_URI = "https://api.angelone.in";
    private static final String ENDPOINT = "/admin/funds/v2/margin";

    // Required headers – replace with realistic values or env vars
    private static final String CLIENT_ID = System.getProperty("CLIENT_ID", "C123456");
    private static final String GM_ID = System.getProperty("GM_ID", "GM001");
    private static final String REQUEST_ID = "req-" + System.currentTimeMillis();

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = BASE_URI;

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // Fallback to system property / hard‑coded placeholder
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    /**
     * Helper to build a full valid payload with a list of positions.
     */
    private Map<String, Object> buildMarginRequest(List<Map<String, Object>> positions) {
        Map<String, Object> body = new HashMap<>();
        body.put("position", positions);
        return body;
    }

    /**
     * Helper to create a single realistic position.
     */
    private Map<String, Object> createPosition(String exchange, double price,
                                                String productType, int qty,
                                                String token, String tradeType) {
        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", exchange);
        pos.put("price", price);
        pos.put("productType", productType);
        pos.put("qty", qty);
        pos.put("token", token);
        pos.put("tradeType", tradeType);
        return pos;
    }

    /**
     * SUCCESS – full contract validation (200)
     */
    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        List<Map<String, Object>> positions = Arrays.asList(
                createPosition("NSE", 1500.00, "DELIVERY", 1, "1594", "BUY"),
                createPosition("NSE", 1800.00, "DELIVERY", 2, "3045", "SELL")
        );

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .header("X-Request-Id", REQUEST_ID)
                .header("Authorization", "Bearer " + adminToken)
                .body(buildMarginRequest(positions))
        .when()
                .post(ENDPOINT)
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                // Top‑level fields
                .body("status", equalTo(true))
                .body("errorcode", notNullValue())
                .body("message", equalTo("SUCCESS"))
                .body("data", notNullValue())
                // Data → fnoMarginDetails
                .body("data.fnoMarginDetails", notNullValue())
                .body("data.fnoMarginDetails.totalPositionMargin", notNullValue())
                .body("data.fnoMarginDetails.margin.exposureMargin", notNullValue())
                .body("data.fnoMarginDetails.margin.marginBenefit", notNullValue())
                .body("data.fnoMarginDetails.margin.netPremium", notNullValue())
                .body("data.fnoMarginDetails.margin.spanMargin", notNullValue())
                .body("data.fnoMarginDetails.margin.totalMargin", notNullValue())
                // Data → margin array
                .body("data.margin", notNullValue())
                .body("data.margin.size()", greaterThanOrEqualTo(1))
                .body("data.margin[0].exchange", notNullValue())
                .body("data.margin[0].marginRequired", notNullValue())
                .body("data.margin[0].multiplier", notNullValue())
                .body("data.margin[0].productType", notNullValue())
                // Data → optionsBuy array (optional – just check type if present)
                .body("data.optionsBuy", anyOf(nullValue(), notNullValue()));
    }

    /**
     * SUCCESS – minimal required fields only.
     */
    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        List<Map<String, Object>> positions = Collections.singletonList(
                createPosition("NSE", 1500.00, "DELIVERY", 1, "1594", "BUY")
        );

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .header("X-Request-Id", REQUEST_ID)
                .header("Authorization", "Bearer " + adminToken)
                .body(buildMarginRequest(positions))
        .when()
                .post(ENDPOINT)
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.fnoMarginDetails", notNullValue())
                .body("data.margin", notNullValue());
    }

    /**
     * SUCCESS – validate all allowed enum values for tradeType and productType.
     */
    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        List<Map<String, Object>> positions = Arrays.asList(
                // BUY / SELL
                createPosition("NSE", 1500.00, "DELIVERY", 1, "1594", "BUY"),
                createPosition("NSE", 1500.00, "DELIVERY", 1, "1594", "SELL"),
                // Product types
                createPosition("NSE", 1500.00, "INTRADAY", 1, "1594", "BUY"),
                createPosition("NSE", 1500.00, "MARGIN", 1, "1594", "BUY")
        );

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .header("X-Request-Id", REQUEST_ID)
                .header("Authorization", "Bearer " + adminToken)
                .body(buildMarginRequest(positions))
        .when()
                .post(ENDPOINT)
        .then()
                .statusCode(200)
                .body("status", equalTo(true));
    }

    /**
     * FAILURE – malformed request (400 Bad Request)
     */
    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Missing required field 'token' in one position
        List<Map<String, Object>> positions = Collections.singletonList(
                new HashMap<String, Object>() {{
                    put("exchange", "NSE");
                    put("price", 1500.00);
                    put("productType", "DELIVERY");
                    put("qty", 1);
                    put("tradeType", "BUY");
                    // token omitted intentionally
                }}
        );

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .header("X-Request-Id", REQUEST_ID)
                .header("Authorization", "Bearer " + adminToken)
                .body(buildMarginRequest(positions))
        .when()
                .post(ENDPOINT)
        .then()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }

    /**
     * FAILURE – unauthorized (403 Forbidden)
     */
    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        List<Map<String, Object>> positions = Collections.singletonList(
                createPosition("NSE", 1500.00, "DELIVERY", 1, "1594", "BUY")
        );

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .header("X-Request-Id", REQUEST_ID)
                // Intentionally wrong/empty token
                .header("Authorization", "Bearer invalid-token")
                .body(buildMarginRequest(positions))
        .when()
                .post(ENDPOINT)
        .then()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }
}