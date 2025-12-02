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

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // OR: Use environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> position1 = new HashMap<>();
        position1.put("exchange", "NSE");
        position1.put("price", 1500.00);
        position1.put("productType", "DELIVERY");
        position1.put("qty", 5);
        position1.put("token", "1594"); // INFY-EQ
        position1.put("tradeType", "BUY");

        Map<String, Object> position2 = new HashMap<>();
        position2.put("exchange", "NSE");
        position2.put("price", 1800.00);
        position2.put("productType", "INTRADAY");
        position2.put("qty", 2);
        position2.put("token", "3045"); // SBIN-EQ
        position2.put("tradeType", "SELL");

        List<Map<String, Object>> positions = Arrays.asList(position1, position2);

        Map<String, Object> payload = new HashMap<>();
        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> position = new HashMap<>();
        position.put("exchange", "NSE");
        position.put("price", 2000.00);
        position.put("productType", "DELIVERY");
        position.put("qty", 1);
        position.put("token", "2885"); // RELIANCE-EQ
        position.put("tradeType", "BUY");

        Map<String, Object> payload = new HashMap<>();
        payload.put("positions", Collections.singletonList(position));
        return payload;
    }

    private Map<String, Object> buildPayloadWithTradeType(String tradeType) {
        Map<String, Object> position = new HashMap<>();
        position.put("exchange", "NSE");
        position.put("price", 1550.00);
        position.put("productType", "DELIVERY");
        position.put("qty", 3);
        position.put("token", "1594"); // INFY-EQ
        position.put("tradeType", tradeType);

        Map<String, Object> payload = new HashMap<>();
        payload.put("positions", Collections.singletonList(position));
        return payload;
    }

    private Map<String, Object> buildInvalidPayloadMissingPositions() {
        // Empty body or missing required field
        return new HashMap<>();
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
        return headers;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .headers(commonHeaders())
                .header("Authorization", "Bearer " + adminToken)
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
                .body("data.marginComponents.deliveryMargin", instanceOf(Number.class))
                .body("data.marginComponents.exposureMargin", instanceOf(Number.class))
                .body("data.marginComponents.spanMargin", instanceOf(Number.class))
                .body("data.totalMarginRequired", instanceOf(Number.class))
                .body("data.marginBreakup", notNullValue())
                .body("data.marginBreakup.size()", greaterThanOrEqualTo(1))
                .body("data.marginBreakup[0].exchange", notNullValue())
                .body("data.marginBreakup[0].productType", notNullValue())
                .body("data.marginBreakup[0].totalMarginRequired", instanceOf(Number.class))
                .body("message", equalTo("SUCCESS"))
                .body("errorcode", anyOf(nullValue(), equalTo("")));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .headers(commonHeaders())
                .header("Authorization", "Bearer " + adminToken)
                .contentType(ContentType.JSON)
                .body(buildMinimalPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.totalMarginRequired", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // BUY
        given()
                .headers(commonHeaders())
                .header("Authorization", "Bearer " + adminToken)
                .contentType(ContentType.JSON)
                .body(buildPayloadWithTradeType("BUY"))
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true));

        // SELL
        given()
                .headers(commonHeaders())
                .header("Authorization", "Bearer " + adminToken)
                .contentType(ContentType.JSON)
                .body(buildPayloadWithTradeType("SELL"))
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        given()
                .headers(commonHeaders())
                .header("Authorization", "Bearer " + adminToken)
                .contentType(ContentType.JSON)
                .body(buildInvalidPayloadMissingPositions())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .assertThat()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        given()
                .headers(commonHeaders())
                .header("Authorization", "Bearer INVALID_TOKEN")
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .assertThat()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}