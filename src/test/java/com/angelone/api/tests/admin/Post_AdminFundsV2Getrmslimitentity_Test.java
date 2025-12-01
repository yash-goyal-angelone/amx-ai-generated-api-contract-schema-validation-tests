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
    private static final String BASE_URI = "https://api.angelone.in";
    private static final String ENDPOINT = "/admin/funds/v2/getRMSLimitEntity";

    // Required custom headers – values can be overridden via system properties if needed
    private static final String CLIENT_ID = System.getProperty("X_CLIENT_ID", "C123456");
    private static final String GM_ID = System.getProperty("X_GM_ID", "GM001");

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = BASE_URI;

        // TODO: Generate S2S admin token
        // s2sTokenGenerator tokenGen = new s2sTokenGenerator();
        // adminToken = tokenGen.generateToken1("YOUR_CLIENT_ID");

        // Fallback to system property or placeholder
        adminToken = System.getProperty("ADMIN_TOKEN", "YOUR_TOKEN_HERE");
    }

    /**
     * Successful contract validation – full payload, expect 200 and full response schema.
     */
    @Test(groups = {"admin", "smoke"})
    public void testSuccessContract() {
        Map<String, Object> payload = buildValidRequestPayload("MK9068", "MK9068");

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .body(payload)
        .when()
                .post(ENDPOINT)
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("errorcode", notNullValue())
                .body("data", notNullValue())
                // Top‑level data fields validation (sample of key fields)
                .body("data.accountId", equalTo("MK9068"))
                .body("data.boardLotLimit", notNullValue())
                .body("data.category", notNullValue())
                .body("data.boardLotLimit", instanceOf(Integer.class))
                .body("data.daddMrgnMisPrsnt", anyOf(instanceOf(Float.class), instanceOf(Double.class)))
                .body("data.entity", notNullValue())
                .body("data.exchSeg", notNullValue())
                .body("data.product", notNullValue())
                .body("data.segment", notNullValue());
    }

    /**
     * Minimal required fields only – same as full payload for this endpoint.
     */
    @Test(groups = {"admin", "smoke"})
    public void testRequiredFieldsOnly() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("accountid", "MK9068");
        payload.put("userid", "MK9068");

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .body(payload)
        .when()
                .post(ENDPOINT)
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("data.accountId", equalTo("MK9068"))
                .body("data.boardLotLimit", notNullValue())
                .body("data.category", notNullValue());
    }

    /**
     * Validate that the API accepts different valid account/user identifiers.
     */
    @Test(groups = {"admin", "smoke"})
    public void testEnumLikeValidation() {
        // Using a set of realistic account/user ids
        String[] ids = {"MK9068", "INFY123", "SBIN999", "RELIANCE001"};
        for (String id : ids) {
            Map<String, Object> payload = buildValidRequestPayload(id, id);

            given()
                    .contentType(ContentType.JSON)
                    .header("Authorization", "Bearer " + adminToken)
                    .header("X-Client-Id", CLIENT_ID)
                    .header("X-Gm-Id", GM_ID)
                    .body(payload)
            .when()
                    .post(ENDPOINT)
            .then()
                    .assertThat()
                    .statusCode(200)
                    .body("status", equalTo(true))
                    .body("data.accountId", equalTo(id));
        }
    }

    /**
     * 400 Bad Request – missing required field 'accountid'.
     */
    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse400() {
        Map<String, Object> payload = new HashMap<>();
        // Intentionally omit 'accountid'
        payload.put("userid", "MK9068");

        given()
                .contentType(ContentType.JSON)
                .header("Authorization", "Bearer " + adminToken)
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .body(payload)
        .when()
                .post(ENDPOINT)
        .then()
                .assertThat()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    /**
     * 403 Forbidden – invalid or missing admin token.
     */
    @Test(groups = {"admin", "smoke"})
    public void testErrorResponse403() {
        Map<String, Object> payload = buildValidRequestPayload("MK9068", "MK9068");

        given()
                .contentType(ContentType.JSON)
                // Deliberately send an invalid token
                .header("Authorization", "Bearer INVALID_TOKEN")
                .header("X-Client-Id", CLIENT_ID)
                .header("X-Gm-Id", GM_ID)
                .body(payload)
        .when()
                .post(ENDPOINT)
        .then()
                .assertThat()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("errorcode", notNullValue())
                .body("message", notNullValue());
    }

    /**
     * Helper to build a valid request payload.
     *
     * @param accountId realistic account identifier
     * @param userId    realistic user identifier
     * @return map representing JSON body
     */
    private Map<String, Object> buildValidRequestPayload(String accountId, String userId) {
        Map<String, Object> map = new HashMap<>();
        map.put("accountid", accountId);
        map.put("userid", userId);
        return map;
    }
}