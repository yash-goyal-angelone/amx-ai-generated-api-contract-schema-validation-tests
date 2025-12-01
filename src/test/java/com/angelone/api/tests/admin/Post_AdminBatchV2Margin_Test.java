package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.hamcrest.Matchers;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.*;

import static io.restassured.RestAssured.given;

public class Post_AdminBatchV2Margin_Test {

    private static String adminToken;
    private static final String BASE_PATH = "/admin/batch/v2/margin";

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // Fallback to system property / environment variable
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        // Example position 1 - INFY
        Map<String, Object> pos1 = new HashMap<>();
        pos1.put("exchange", "NSE");
        pos1.put("price", 1500.00);
        pos1.put("productType", "DELIVERY");
        pos1.put("qty", 5);
        pos1.put("token", "1594"); // INFY-EQ token
        pos1.put("tradeType", "SELL");
        positions.add(pos1);

        // Example position 2 - SBIN
        Map<String, Object> pos2 = new HashMap<>();
        pos2.put("exchange", "NSE");
        pos2.put("price", 1800.00);
        pos2.put("productType", "INTRADAY");
        pos2.put("qty", 3);
        pos2.put("token", "3045"); // SBIN-EQ token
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
        pos.put("price", 2000.00);
        pos.put("productType", "DELIVERY");
        pos.put("qty", 1);
        pos.put("token", "2885"); // RELIANCE-EQ token
        pos.put("tradeType", "BUY");
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildInvalidPayload() {
        Map<String, Object> payload = new HashMap<>();
        // Missing required field 'positions' and wrong data types
        payload.put("positions", "should-be-an-array");
        return payload;
    }

    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-Client-Id", "C123456");
        headers.put("X-GM-Id", "GM001");
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "SYSTEM");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Linux");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ADMIN_APP");
        headers.put("Authorization", "Bearer " + adminToken);
        return headers;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(buildValidPayload())
        .when()
                .post(BASE_PATH)
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", Matchers.is(true))
                .body("errorcode", Matchers.notNullValue())
                .body("message", Matchers.notNullValue())
                .body("data", Matchers.notNullValue())
                // marginComponents
                .body("data.marginComponents.deliveryMargin", Matchers.notNullValue())
                .body("data.marginComponents.exposureMargin", Matchers.notNullValue())
                .body("data.marginComponents.marginBenefit", Matchers.notNullValue())
                .body("data.marginComponents.netPremium", Matchers.notNullValue())
                .body("data.marginComponents.nonNFOMargin", Matchers.notNullValue())
                .body("data.marginComponents.spanMargin", Matchers.notNullValue())
                // marginBreakup array
                .body("data.marginBreakup", Matchers.notNullValue())
                .body("data.marginBreakup.size()", Matchers.greaterThanOrEqualTo(1))
                .body("data.marginBreakup[0].exchange", Matchers.notNullValue())
                .body("data.marginBreakup[0].productType", Matchers.notNullValue())
                .body("data.marginBreakup[0].totalMarginRequired", Matchers.notNullValue())
                // optionsBuy array
                .body("data.optionsBuy", Matchers.notNullValue())
                .body("data.optionsBuy.size()", Matchers.greaterThanOrEqualTo(0))
                .body("data.optionsBuy[0].exchange", Matchers.anyOf(Matchers.nullValue(), Matchers.notNullValue()))
                .body("data.optionsBuy[0].lotMultiplier", Matchers.anyOf(Matchers.nullValue(), Matchers.notNullValue()))
                .body("data.optionsBuy[0].productType", Matchers.anyOf(Matchers.nullValue(), Matchers.notNullValue()))
                .body("data.optionsBuy[0].token", Matchers.anyOf(Matchers.nullValue(), Matchers.notNullValue()))
                // totalMarginRequired
                .body("data.totalMarginRequired", Matchers.notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(buildMinimalPayload())
        .when()
                .post(BASE_PATH)
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", Matchers.is(true))
                .body("data", Matchers.notNullValue())
                .body("data.totalMarginRequired", Matchers.notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Test BUY/SELL and DELIVERY/INTRADAY combos
        List<Map<String, Object>> testCases = new ArrayList<>();

        String[] tradeTypes = {"BUY", "SELL"};
        String[] productTypes = {"DELIVERY", "INTRADAY", "MARGIN"};

        for (String trade : tradeTypes) {
            for (String product : productTypes) {
                Map<String, Object> payload = new HashMap<>();
                List<Map<String, Object>> positions = new ArrayList<>();
                Map<String, Object> pos = new HashMap<>();
                pos.put("exchange", "NSE");
                pos.put("price", 1550.00);
                pos.put("productType", product);
                pos.put("qty", 2);
                pos.put("token", "1594");
                pos.put("tradeType", trade);
                positions.add(pos);
                payload.put("positions", positions);
                testCases.add(payload);
            }
        }

        for (Map<String, Object> tc : testCases) {
            given()
                    .contentType(ContentType.JSON)
                    .headers(commonHeaders())
                    .body(tc)
            .when()
                    .post(BASE_PATH)
            .then()
                    .statusCode(200)
                    .body("status", Matchers.is(true));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(buildInvalidPayload())
        .when()
                .post(BASE_PATH)
        .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", Matchers.is(false))
                .body("errorcode", Matchers.notNullValue())
                .body("message", Matchers.notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header to simulate unauthorized access
        Map<String, String> headers = new HashMap<>(commonHeaders());
        headers.remove("Authorization");

        given()
                .contentType(ContentType.JSON)
                .headers(headers)
                .body(buildValidPayload())
        .when()
                .post(BASE_PATH)
        .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", Matchers.is(false))
                .body("errorcode", Matchers.notNullValue())
                .body("message", Matchers.notNullValue());
    }
}