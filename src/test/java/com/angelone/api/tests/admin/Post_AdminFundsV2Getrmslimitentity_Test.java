package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminFundsV2Getrmslimitentity_Test {

    private static String adminToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";
        setupAdminAuth();
    }

    private void setupAdminAuth() {
        adminToken = System.getProperty("ADMIN_ACCESS_TOKEN");
        if (adminToken == null || adminToken.isEmpty()) {
            throw new RuntimeException("ADMIN_ACCESS_TOKEN not set");
        }
        System.out.println("✓ Admin token loaded");
    }

    private Map<String, String> commonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + adminToken);
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "WEB");
        headers.put("X-ClientLocalIP", "127.0.0.1");
        headers.put("X-ClientPublicIP", "127.0.0.1");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "TestSystem");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ANGELONE_APP");
        headers.put("X-Client-Id", "client-123");
        headers.put("X-Gm-Id", "gm-456");
        return headers;
    }

    private Map<String, Object> buildValidPayload() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("accountid", "10");
        payload.put("userid", "test-" + System.currentTimeMillis());
        return payload;
    }

    private Map<String, Object> buildMinimalPayload() {
        // Same as full payload because both fields are required
        return buildValidPayload();
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("data.accountId", notNullValue())
                .body("data.accountId", instanceOf(String.class))
                .body("data.boardLotLimit", notNullValue())
                .body("data.boardLotLimit", instanceOf(Integer.class))
                .body("data.category", notNullValue())
                .body("data.category", instanceOf(String.class))
                .body("data.daddMrgnMisPrsnt", notNullValue())
                .body("data.daddMrgnMisPrsnt", anyOf(instanceOf(Float.class), instanceOf(Double.class)))
                .body("data.entity", notNullValue())
                .body("data.entity", instanceOf(String.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(buildMinimalPayload())
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.accountId", notNullValue())
                .body("data.accountId", instanceOf(String.class));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumValidation() {
        // The response enum fields are 'status' (boolean) and 'message' (SUCCESS/FAILURE)
        // Verify both possible values when forcing a failure scenario
        // Here we simulate a failure by sending an unknown accountid
        Map<String, Object> payload = new HashMap<>();
        payload.put("accountid", "nonexistent");
        payload.put("userid", "test-" + System.currentTimeMillis());

        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .statusCode(anyOf(is(200), is(400), is(403)))
                .body("status", anyOf(equalTo(true), equalTo(false)))
                .body("message", anyOf(equalTo("SUCCESS"), equalTo("FAILURE")));
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Missing required field 'accountid'
        Map<String, Object> invalidPayload = new HashMap<>();
        invalidPayload.put("userid", "test-" + System.currentTimeMillis());

        given()
                .headers(commonHeaders())
                .contentType(ContentType.JSON)
                .body(invalidPayload)
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        // Omit Authorization header
        Map<String, String> headersWithoutAuth = new HashMap<>(commonHeaders());
        headersWithoutAuth.remove("Authorization");

        given()
                .headers(headersWithoutAuth)
                .contentType(ContentType.JSON)
                .body(buildValidPayload())
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }
}