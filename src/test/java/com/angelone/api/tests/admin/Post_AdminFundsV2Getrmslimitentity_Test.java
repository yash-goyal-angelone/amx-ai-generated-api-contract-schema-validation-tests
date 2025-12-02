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

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // OR: Use environment variable for quick testing
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    private Map<String, String> getCommonHeaders() {
        Map<String, String> headers = new HashMap<>();
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "WEB");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", UUID.randomUUID().toString());
        headers.put("X-SystemInfo", "Linux");
        headers.put("X-Location", "Bangalore");
        headers.put("X-AppID", "ADMIN_APP");
        headers.put("X-Client-Id", "C123456");
        headers.put("X-Gm-Id", "GM001");
        headers.put("Authorization", "Bearer " + adminToken);
        return headers;
    }

    private Map<String, Object> buildRequestPayload(String accountId, String userId) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("accountid", accountId);
        payload.put("userid", userId);
        return payload;
    }

    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> requestBody = buildRequestPayload("MK9068", "MK9068");

        given()
                .contentType(ContentType.JSON)
                .headers(getCommonHeaders())
                .body(requestBody)
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("errorcode", notNullValue())
                .body("data", notNullValue())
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
        // The request only has two required fields, so this is identical to the success case
        Map<String, Object> requestBody = buildRequestPayload("MK1234", "MK1234");

        given()
                .contentType(ContentType.JSON)
                .headers(getCommonHeaders())
                .body(requestBody)
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.accountId", equalTo("MK1234"));
    }

    @Test(groups = {"admin", "smoke"})
    public void testEnumLikeVariations() {
        // Although the payload has no enums, we can vary the format of identifiers
        String[] accountIds = {"MK" + System.currentTimeMillis(), "MK-ABC-001", "123456"};
        for (String accId : accountIds) {
            Map<String, Object> requestBody = buildRequestPayload(accId, accId);
            given()
                    .contentType(ContentType.JSON)
                    .headers(getCommonHeaders())
                    .body(requestBody)
            .when()
                    .post("/admin/funds/v2/getRMSLimitEntity")
            .then()
                    .assertThat()
                    .statusCode(200)
                    .body("status", equalTo(true))
                    .body("data.accountId", equalTo(accId));
        }
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400_MissingRequiredField() {
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("userid", "MK9068"); // accountid missing

        given()
                .contentType(ContentType.JSON)
                .headers(getCommonHeaders())
                .body(requestBody)
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .assertThat()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }

    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403_Unauthorized() {
        Map<String, Object> requestBody = buildRequestPayload("MK9068", "MK9068");

        // Clone headers and replace token with an invalid one
        Map<String, String> badHeaders = new HashMap<>(getCommonHeaders());
        badHeaders.put("Authorization", "Bearer INVALID_TOKEN");

        given()
                .contentType(ContentType.JSON)
                .headers(badHeaders)
                .body(requestBody)
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .assertThat()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue())
                .body("data", nullValue());
    }
}