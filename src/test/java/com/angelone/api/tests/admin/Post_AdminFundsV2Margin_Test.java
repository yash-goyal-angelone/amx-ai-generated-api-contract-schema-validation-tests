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

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // OR: Use environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-Client-Id", "C123456");          // required
        headers.put("X-Gm-Id", "GM001");                // required
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "TEST_SUITE");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "java-test");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ADMIN_APP");
        return headers;
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos1 = new HashMap<>();
        pos1.put("exchange", "NSE");
        pos1.put("price", 1500.00);
        pos1.put("productType", "DELIVERY");
        pos1.put("qty", 5);
        pos1.put("token", "1594");          // INFY-EQ
        pos1.put("tradeType", "BUY");
        positions.add(pos1);

        Map<String, Object> pos2 = new HashMap<>();
        pos2.put("exchange", "NSE");
        pos2.put("price", 1800.00);
        pos2.put("productType", "INTRADAY");
        pos2.put("qty", 2);
        pos2.put("token", "3045");          // SBIN-EQ
        pos2.put("tradeType", "SELL");
        positions.add(pos2);

        payload.put("position", positions);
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
        pos.put("token", "2885");          // RELIANCE-EQ
        pos.put("tradeType", "BUY");
        positions.add(pos);

        payload.put("position", positions);
        return payload;
    }

    private Map<String, Object> buildInvalidPayloadMissingRequired() {
        // Missing 'position' field entirely
        return new HashMap<>();
    }

    private Map<String, Object> buildInvalidPayloadBadPrice() {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "NSE");
        pos.put("price", "invalid_price"); // wrong type
        pos.put("productType", "DELIVERY");
        pos.put("qty", 1);
        pos.put("token", "1594");
        pos.put("tradeType", "BUY");
        positions.add(pos);

        payload.put("position", positions);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/admin/funds/v2/margin")
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue())
                .body("data.fnoMarginDetails", notNullValue())
                .body("data.fnoMarginDetails.margin.exposureMargin", notNullValue())
                .body("data.fnoMarginDetails.margin.exposureMargin", instanceOf(Number.class))
                .body("data.fnoMarginDetails.margin.marginBenefit", instanceOf(Number.class))
                .body("data.fnoMarginDetails.margin.netPremium", instanceOf(Number.class))
                .body("data.fnoMarginDetails.margin.spanMargin", instanceOf(Number.class))
                .body("data.fnoMarginDetails.margin.totalMargin", instanceOf(Number.class))
                .body("data.fnoMarginDetails.totalPositionMargin", instanceOf(Number.class))
                .body("data.margin", notNullValue())
                .body("data.margin", instanceOf(List.class))
                .body("data.optionsBuy", notNullValue())
                .body("data.optionsBuy", instanceOf(List.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(buildMinimalPayload())
        .when()
                .post("/admin/funds/v2/margin")
        .then()
                .assertThat()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("data.fnoMarginDetails", notNullValue())
                .body("data.margin", notNullValue())
                .body("data.optionsBuy", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // Test BUY/SELL and DELIVERY/INTRADAY combos
        List<Map<String, Object>> testCases = new ArrayList<>();

        // BUY + DELIVERY
        Map<String, Object> case1 = new HashMap<>();
        case1.put("exchange", "NSE");
        case1.put("price", 1500.00);
        case1.put("productType", "DELIVERY");
        case1.put("qty", 1);
        case1.put("token", "1594");
        case1.put("tradeType", "BUY");
        testCases.add(case1);

        // SELL + INTRADAY
        Map<String, Object> case2 = new HashMap<>();
        case2.put("exchange", "NSE");
        case2.put("price", 1800.00);
        case2.put("productType", "INTRADAY");
        case2.put("qty", 2);
        case2.put("token", "3045");
        case2.put("tradeType", "SELL");
        testCases.add(case2);

        Map<String, Object> payload = new HashMap<>();
        payload.put("position", testCases);

        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/funds/v2/margin")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(buildInvalidPayloadBadPrice())
        .when()
                .post("/admin/funds/v2/margin")
        .then()
                .assertThat()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header
        Map<String, String> headers = new HashMap<>(commonHeaders());
        headers.remove("Authorization");

        given()
                .headers(headers)
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/admin/funds/v2/margin")
        .then()
                .assertThat()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }
}
