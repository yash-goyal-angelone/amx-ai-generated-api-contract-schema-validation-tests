package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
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

        List<Map<String, Object>> positions = new ArrayList<>();
        positions.add(position1);
        positions.add(position2);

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

    private Map<String, Object> buildEnumVariationPayload(String tradeType, String productType) {
        Map<String, Object> position = new HashMap<>();
        position.put("exchange", "NSE");
        position.put("price", 1550.00);
        position.put("productType", productType);
        position.put("qty", 3);
        position.put("token", "1594"); // INFY-EQ
        position.put("tradeType", tradeType);

        Map<String, Object> payload = new HashMap<>();
        payload.put("positions", Collections.singletonList(position));
        return payload;
    }

    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-Client-Id", "C123456");
        headers.put("X-GM-Id", "GM001");
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "TEST_SUITE");
        headers.put("X-ClientLocalIP", "127.0.0.1");
        headers.put("X-ClientPublicIP", "127.0.0.1");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Java-Test");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ADMIN_APP");
        return headers;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildValidPayload();

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(payload)
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("data", notNullValue())
                .body("data.totalMarginRequired", notNullValue())
                .body("data.marginComponents", notNullValue())
                .body("data.marginComponents.deliveryMargin", instanceOf(Number.class))
                .body("data.marginComponents.exposureMargin", instanceOf(Number.class))
                .body("data.marginComponents.spanMargin", instanceOf(Number.class))
                .body("data.marginBreakup", notNullValue())
                .body("data.marginBreakup.size()", greaterThanOrEqualTo(1))
                .body("data.marginBreakup[0].exchange", notNullValue())
                .body("data.marginBreakup[0].totalMarginRequired", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> payload = buildMinimalPayload();

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(payload)
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.totalMarginRequired", notNullValue())
                .body("data.marginComponents", notNullValue())
                .body("data.marginComponents.deliveryMargin", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // BUY / SELL
        Map<String, Object> buyPayload = buildEnumVariationPayload("BUY", "DELIVERY");
        Map<String, Object> sellPayload = buildEnumVariationPayload("SELL", "INTRADAY");

        // BUY case
        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(buyPayload)
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true));

        // SELL case
        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(sellPayload)
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Missing required field 'token' in position
        Map<String, Object> invalidPosition = new HashMap<>();
        invalidPosition.put("exchange", "NSE");
        invalidPosition.put("price", 1500.00);
        invalidPosition.put("productType", "DELIVERY");
        invalidPosition.put("qty", 5);
        // token omitted
        invalidPosition.put("tradeType", "BUY");

        Map<String, Object> payload = new HashMap<>();
        payload.put("positions", Collections.singletonList(invalidPosition));

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(payload)
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Use an invalid token
        Map<String, String> badHeaders = new HashMap<>(commonHeaders());
        badHeaders.put("Authorization", "Bearer INVALID_TOKEN");

        Map<String, Object> payload = buildValidPayload();

        given()
                .contentType(ContentType.JSON)
                .headers(badHeaders)
                .body(payload)
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}