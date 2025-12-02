package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Post_AdminFundsV2Getrmslimitentity_Test {

    private static String adminToken;

    @BeforeClass
    public void setup() {
        // Base URI for Angel One APIs – adjust if needed
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // Fallback to system property / environment variable
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    /**
     * Successful contract validation – full payload
     */
    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildRequestPayload("MK9068", "MK9068");

        given()
                .contentType(ContentType.JSON)
                .headers(getHeaders(adminToken))
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("errorcode", notNullValue())
                .body("data", notNullValue())
                // Validate a few key fields inside data
                .body("data.accountId", equalTo("MK9068"))
                .body("data.boardLotLimit", notNullValue())
                .body("data.boardLotLimit", instanceOf(Integer.class))
                .body("data.category", notNullValue())
                .body("data.category", instanceOf(String.class))
                .body("data.daddMrgnMisPrsnt", notNullValue())
                .body("data.daddMrgnMisPrsnt", anyOf(instanceOf(Float.class), instanceOf(Double.class)));
    }

    /**
     * Minimal required fields – same as full payload because both fields are mandatory
     */
    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> payload = buildRequestPayload("MK9068", "MK9068");

        given()
                .contentType(ContentType.JSON)
                .headers(getHeaders(adminToken))
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.accountId", equalTo("MK9068"));
    }

    /**
     * Validate that different valid account/user IDs are accepted (enum‑like validation)
     */
    @Test(groups = {"admin", "smoke"})
    public void testValidIdVariations() {
        String[] validIds = {"MK9068", "ACC12345", "USER-001", "999999"};
        for (String id : validIds) {
            Map<String, Object> payload = buildRequestPayload(id, id);

            given()
                    .contentType(ContentType.JSON)
                    .headers(getHeaders(adminToken))
                    .body(payload)
            .when()
                    .post("/admin/funds/v2/getRMSLimitEntity")
            .then()
                    .statusCode(200)
                    .body("status", equalTo(true))
                    .body("data.accountId", equalTo(id));
        }
    }

    /**
     * 400 – Bad Request when required field is missing
     */
    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        // Omit the required 'userid' field
        Map<String, Object> payload = new HashMap<>();
        payload.put("accountid", "MK9068");

        given()
                .contentType(ContentType.JSON)
                .headers(getHeaders(adminToken))
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }

    /**
     * 403 – Forbidden when token is invalid or missing
     */
    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> payload = buildRequestPayload("MK9068", "MK9068");

        // Use an obviously invalid token
        String invalidToken = "InvalidToken";

        given()
                .contentType(ContentType.JSON)
                .headers(getHeaders(invalidToken))
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }

    /**
     * Helper to build request payload
     */
    private Map<String, Object> buildRequestPayload(String accountId, String userId) {
        Map<String, Object> map = new HashMap<>();
        map.put("accountid", accountId);
        map.put("userid", userId);
        return map;
    }

    /**
     * Common headers for the API – includes required admin headers
     */
    private Map<String, String> getHeaders(String token) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + token);
        headers.put("X-UserType", "ADMIN");
        headers.put("X-SourceID", "ANGELONE");
        headers.put("X-ClientLocalIP", "127.0.0.1");
        headers.put("X-ClientPublicIP", "127.0.0.1");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", "req-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "TestSystem");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ADMIN_APP");
        headers.put("X-Client-Id", "C123456"); // required
        headers.put("X-Gm-Id", "GM001");       // required
        return headers;
    }
}
