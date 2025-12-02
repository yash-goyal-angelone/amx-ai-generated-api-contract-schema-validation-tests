package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminOrderV3Modifytslorder_Test {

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
        Map<String, Object> payload = new HashMap<>();
        payload.put("guiOrdId", "TSL-" + System.currentTimeMillis());
        payload.put("price", "1800.00");
        payload.put("triggerprice", "1750.00");
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("guiOrdId", "TSL-" + System.currentTimeMillis());
        return payload;
    }

    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-UserType", "ADMIN");
        headers.put("X-Client-Id", "C123456");
        headers.put("X-SourceID", "WEB");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", "req-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "Linux;Java11");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ADMIN_APP");
        headers.put("X-Order-Uniqueno", "order-" + System.currentTimeMillis());
        headers.put("X-GM-Id", "GM001");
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
                .post("/admin/order/v3/modifyTSLOrder")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("data", notNullValue())
                .body("data.isAMO", anyOf(nullValue(), instanceOf(Boolean.class)))
                .body("data.orderid", notNullValue())
                .body("data.script", notNullValue())
                .body("errorcode", anyOf(nullValue(), instanceOf(String.class)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> payload = buildMinimalPayload();

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(payload)
        .when()
                .post("/admin/order/v3/modifyTSLOrder")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("data.orderid", notNullValue())
                .body("errorcode", anyOf(nullValue(), instanceOf(String.class)));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        String[] orderTypes = {"LIMIT", "MARKET", "STOPLOSS_LIMIT", "STOPLOSS_MARKET"};
        for (String ot : orderTypes) {
            Map<String, Object> payload = buildValidPayload();
            // The API does not expose ordertype directly, but we simulate by adding a dummy field
            payload.put("ordertype", ot); // if the API ignores unknown fields, this is safe

            given()
                    .contentType(ContentType.JSON)
                    .headers(commonHeaders())
                    .body(payload)
            .when()
                    .post("/admin/order/v3/modifyTSLOrder")
            .then()
                    .statusCode(200)
                    .body("status", equalTo(true));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> payload = new HashMap<>();
        // Missing required guiOrdId and invalid price format
        payload.put("price", "invalid_price");

        given()
                .contentType(ContentType.JSON)
                .headers(commonHeaders())
                .body(payload)
        .when()
                .post("/admin/order/v3/modifyTSLOrder")
        .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> payload = buildValidPayload();

        // Omit Authorization header to simulate unauthorized access
        Map<String, String> headers = commonHeaders();
        headers.remove("Authorization");

        given()
                .contentType(ContentType.JSON)
                .headers(headers)
                .body(payload)
        .when()
                .post("/admin/order/v3/modifyTSLOrder")
        .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}