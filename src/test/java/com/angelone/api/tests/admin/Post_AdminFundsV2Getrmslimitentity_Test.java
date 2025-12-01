package com.angelone.api.tests.admin;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.anyOf;

public class Post_AdminFundsV2Getrmslimitentity_Test {

    private static String adminToken;

    @BeforeClass
    public void setup() {
        // Base URL of the Angel One admin services – adjust if needed
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Replace with real S2S token generation logic
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // Fallback to system property / environment variable for quick local runs
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    /**
     * Positive test – full valid payload, expecting a 200 response and a contract‑compliant body.
     */
    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildRequestPayload("MK9068", "MK9068");

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .header("Authorization", "Bearer " + adminToken)
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                // Top‑level contract
                .body("status", equalTo(true))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", notNullValue())
                // Sample fields inside data – type checks
                .body("data.accountId", notNullValue())
                .body("data.accountId", instanceOf(String.class))
                .body("data.boardLotLimit", notNullValue())
                .body("data.boardLotLimit", instanceOf(Integer.class))
                .body("data.category", notNullValue())
                .body("data.category", instanceOf(String.class))
                .body("data.daddMrgnMisPrsnt", notNullValue())
                .body("data.daddMrgnMisPrsnt", anyOf(instanceOf(Float.class), instanceOf(Double.class)))
                .body("data.entity", notNullValue())
                .body("data.exchSeg", notNullValue())
                .body("data.product", notNullValue())
                .body("data.segment", notNullValue());
    }

    /**
     * Minimal valid request – only required fields (accountid, userid) are sent.
     * The API should still return a successful contract‑compliant response.
     */
    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("accountid", "MK9068");
        payload.put("userid", "MK9068");

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .header("Authorization", "Bearer " + adminToken)
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("status", equalTo(true))
                .body("data.accountId", equalTo("MK9068"));
    }

    /**
     * Positive test with different realistic identifiers to ensure the API accepts any valid strings.
     */
    @Test(groups = {"admin", "smoke"})
    public void testVariousValidIdentifiers() {
        String[] accounts = {"MK9068", "MK1234", "MK9999"};
        String[] users    = {"USER001", "USER002", "USER003"};

        for (int i = 0; i < accounts.length; i++) {
            Map<String, Object> payload = buildRequestPayload(accounts[i], users[i]);

            given()
                    .contentType(ContentType.JSON)
                    .header("X-Client-Id", "C123456")
                    .header("X-Gm-Id", "GM001")
                    .header("Authorization", "Bearer " + adminToken)
                    .body(payload)
            .when()
                    .post("/admin/funds/v2/getRMSLimitEntity")
            .then()
                    .statusCode(200)
                    .body("status", equalTo(true))
                    .body("data.accountId", equalTo(accounts[i]));
        }
    }

    /**
     * Negative test – missing required field 'userid' should result in a 400 Bad Request
     * with a contract‑compliant error payload.
     */
    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400_MissingRequiredField() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("accountid", "MK9068");
        // userid omitted intentionally

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                .header("Authorization", "Bearer " + adminToken)
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .statusCode(400)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }

    /**
     * Negative test – invalid or missing auth token should result in a 403 Forbidden
     * with a contract‑compliant error payload.
     */
    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403_Unauthorized() {
        Map<String, Object> payload = buildRequestPayload("MK9068", "MK9068");

        given()
                .contentType(ContentType.JSON)
                .header("X-Client-Id", "C123456")
                .header("X-Gm-Id", "GM001")
                // Intentionally wrong token
                .header("Authorization", "Bearer INVALID_TOKEN")
                .body(payload)
        .when()
                .post("/admin/funds/v2/getRMSLimitEntity")
        .then()
                .statusCode(403)
                .contentType(ContentType.JSON)
                .body("status", equalTo(false))
                .body("message", notNullValue())
                .body("errorcode", notNullValue())
                .body("data", nullValue());
    }

    /**
     * Helper to build a request payload with given identifiers.
     *
     * @param accountId the account identifier
     * @param userId    the user identifier
     * @return map representing JSON body
     */
    private Map<String, Object> buildRequestPayload(String accountId, String userId) {
        Map<String, Object> map = new HashMap<>();
        map.put("accountid", accountId);
        map.put("userid", userId);
        return map;
    }
}