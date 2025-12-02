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

    private Map<String, String> getCommonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "ADMIN_PORTAL");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Linux");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ADMIN_APP");
        headers.put("X-Client-Id", "C123456");
        headers.put("X-GM-Id", "GM001");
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
        pos1.put("token", "1594"); // INFY-EQ
        pos1.put("tradeType", "BUY");
        positions.add(pos1);

        Map<String, Object> pos2 = new HashMap<>();
        pos2.put("exchange", "NSE");
        pos2.put("price", 1800.00);
        pos2.put("productType", "INTRADAY");
        pos2.put("qty", 2);
        pos2.put("token", "3045"); // SBIN-EQ
        pos2.put("tradeType", "SELL");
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
        pos.put("token", "2885"); // RELIANCE-EQ
        pos.put("tradeType", "BUY");
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    private Map<String, Object> buildEnumVariationPayload(String tradeType, String productType) {
        Map<String, Object> payload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();

        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "NSE");
        pos.put("price", 1550.00);
        pos.put("productType", productType);
        pos.put("qty", 3);
        pos.put("token", "1594");
        pos.put("tradeType", tradeType);
        positions.add(pos);

        payload.put("positions", positions);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, String> headers = getCommonHeaders();
        headers.put("Authorization", "Bearer " + adminToken);

        given()
                .contentType(ContentType.JSON)
                .headers(headers)
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("data", notNullValue())
                .body("data.marginComponents", notNullValue())
                .body("data.marginComponents.deliveryMargin", instanceOf(Number.class))
                .body("data.marginComponents.exposureMargin", instanceOf(Number.class))
                .body("data.marginComponents.marginBenefit", instanceOf(Number.class))
                .body("data.marginComponents.netPremium", instanceOf(Number.class))
                .body("data.marginComponents.nonNFOMargin", instanceOf(Number.class))
                .body("data.marginComponents.spanMargin", instanceOf(Number.class))
                .body("data.totalMarginRequired", instanceOf(Number.class))
                .body("message", equalTo("SUCCESS"))
                .body("errorcode", equalTo("AB11001"));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, String> headers = getCommonHeaders();
        headers.put("Authorization", "Bearer " + adminToken);

        given()
                .contentType(ContentType.JSON)
                .headers(headers)
                .body(buildMinimalPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("data", notNullValue())
                .body("data.totalMarginRequired", instanceOf(Number.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        Map<String, String> headers = getCommonHeaders();
        headers.put("Authorization", "Bearer " + adminToken);

        // BUY + DELIVERY
        given()
                .contentType(ContentType.JSON)
                .headers(headers)
                .body(buildEnumVariationPayload("BUY", "DELIVERY"))
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true));

        // SELL + INTRADAY
        given()
                .contentType(ContentType.JSON)
                .headers(headers)
                .body(buildEnumVariationPayload("SELL", "INTRADAY"))
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, String> headers = getCommonHeaders();
        headers.put("Authorization", "Bearer " + adminToken);

        // Payload missing required field 'token' in position
        Map<String, Object> invalidPayload = new HashMap<>();
        List<Map<String, Object>> positions = new ArrayList<>();
        Map<String, Object> pos = new HashMap<>();
        pos.put("exchange", "NSE");
        pos.put("price", "invalid_price"); // wrong type
        pos.put("productType", "DELIVERY");
        pos.put("qty", 5);
        // token omitted
        pos.put("tradeType", "BUY");
        positions.add(pos);
        invalidPayload.put("positions", positions);

        given()
                .contentType(ContentType.JSON)
                .headers(headers)
                .body(invalidPayload)
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, String> headers = getCommonHeaders();
        // Intentionally omit Authorization header or use invalid token
        headers.put("Authorization", "Bearer invalid_token");

        given()
                .contentType(ContentType.JSON)
                .headers(headers)
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue());
    }
}