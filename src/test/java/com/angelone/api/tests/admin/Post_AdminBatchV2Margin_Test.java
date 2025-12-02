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

    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "SYSTEM");
        headers.put("X-ClientLocalIP", "127.0.0.1");
        headers.put("X-ClientPublicIP", "127.0.0.1");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "TestSystem");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ADMIN_APP");
        headers.put("X-Client-Id", "C123456");
        headers.put("X-GM-Id", "GM001");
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
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("data", notNullValue())
                .body("data.marginComponents", notNullValue())
                .body("data.marginComponents.deliveryMargin", instanceOf(Number.class))
                .body("data.marginComponents.exposureMargin", instanceOf(Number.class))
                .body("data.marginComponents.marginBenefit", instanceOf(Number.class))
                .body("data.marginComponents.netPremium", instanceOf(Number.class))
                .body("data.marginComponents.nonNFOMargin", instanceOf(Number.class))
                .body("data.marginComponents.spanMargin", instanceOf(Number.class))
                .body("data.totalMarginRequired", instanceOf(Number.class))
                .body("data.marginBreakup", notNullValue())
                .body("data.marginBreakup.size()", greaterThanOrEqualTo(1))
                .body("data.marginBreakup[0].exchange", instanceOf(String.class))
                .body("data.marginBreakup[0].productType", instanceOf(String.class))
                .body("data.marginBreakup[0].totalMarginRequired", instanceOf(Number.class))
                .body("data.optionsBuy", notNullValue())
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(buildMinimalPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.totalMarginRequired", instanceOf(Number.class))
                .body("data.marginComponents", notNullValue())
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        List<String> tradeTypes = Arrays.asList("BUY", "SELL");
        for (String trade : tradeTypes) {
            Map<String, Object> payload = buildMinimalPayload();
            List<Map<String, Object>> positions = (List<Map<String, Object>>) payload.get("positions");
            positions.get(0).put("tradeType", trade);

            given()
                    .contentType(ContentType.JSON)
                    .headers(commonHeaders())
                    .body(payload)
            .when()
                    .post("/admin/batch/v2/margin")
            .then()
                    .statusCode(200)
                    .body("status", equalTo(true))
                    .body("data.totalMarginRequired", instanceOf(Number.class));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> invalidPayload = new HashMap<>();
        // Missing required 'positions' field
        invalidPayload.put("invalidField", "value");

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(invalidPayload)
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, String> badHeaders = new HashMap<>(commonHeaders());
        badHeaders.put("Authorization", "Bearer INVALID_TOKEN");

        given()
                .contentType(ContentType.JSON)
                .headers(badHeaders)
                .body(buildValidPayload())
        .when()
                .post("/admin/batch/v2/margin")
        .then()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue());
    }
}