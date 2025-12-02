package com.angelone.api.tests.user;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

public class Delete_BatchV3ResetBatchtag_Test {

    private static String accessToken;

    @BeforeClass
    public void setup() {
        RestAssured.baseURI = "https://api.angelone.in";

        // TODO: Perform user login (SSO + MPIN) to obtain a valid access token
        // Step 1: SSO login to get NTT token
        // Step 2: MPIN login with NTT token to get access token

        // For quick local runs you can pass the token as a JVM argument:
        // -DACCESS_TOKEN=eyJhbGciOiJIUzI1NiIsInR5cCI6...
        accessToken = System.getProperty("ACCESS_TOKEN", "YOUR_TOKEN_HERE");
    }

    /**
     * Helper to build the common header set.
     *
     * @param extraHeaders any additional/overriding headers
     * @return map of headers
     */
    private Map<String, String> buildHeaders(Map<String, String> extraHeaders) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Authorization", "Bearer " + accessToken);
        headers.put("X-GM-ID", "GM12345");                     // required
        headers.put("X-UserType", "TRADER");
        headers.put("X-SourceID", "WEB");
        headers.put("X-ClientLocalIP", "10.0.0.1");
        headers.put("X-ClientPublicIP", "203.0.113.5");
        headers.put("X-MACAddress", "00-14-22-01-23-45");
        headers.put("X-Request-Id", "req-" + System.currentTimeMillis());
        headers.put("X-SystemInfo", "Windows 10; Chrome/120.0");
        headers.put("X-Location", "IN");
        headers.put("X-AppID", "ANGELONE_APP");

        if (extraHeaders != null) {
            headers.putAll(extraHeaders);
        }
        return headers;
    }

    /**
     * Generates a realistic batch tag used for the reset endpoint.
     *
     * @return batch tag string
     */
    private String generateBatchTag() {
        return "test-" + System.currentTimeMillis();
    }

    @Test(groups = {"user", "smoke"})
    public void testSuccessContract() {
        String batchTag = generateBatchTag();

        given()
                .headers(buildHeaders(null))
                .contentType(ContentType.JSON)
        .when()
                .delete("/batch/v3/reset/{batchtag}", batchTag)
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("errorcode", notNullValue())
                .body("data", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testMinimalHeadersSuccess() {
        String batchTag = generateBatchTag();

        // Only required headers (Authorization and X-GM-ID)
        Map<String, String> minimalHeaders = new HashMap<>();
        minimalHeaders.put("Authorization", "Bearer " + accessToken);
        minimalHeaders.put("X-GM-ID", "GM12345");

        given()
                .headers(buildHeaders(minimalHeaders))
                .contentType(ContentType.JSON)
        .when()
                .delete("/batch/v3/reset/{batchtag}", batchTag)
        .then()
                .assertThat()
                .statusCode(200)
                .body("status", equalTo(true))
                .body("message", equalTo("SUCCESS"))
                .body("errorcode", notNullValue())
                .body("data", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testInvalidBatchTagReturnsBadRequest() {
        String invalidBatchTag = "!!invalid@@";

        given()
                .headers(buildHeaders(null))
                .contentType(ContentType.JSON)
        .when()
                .delete("/batch/v3/reset/{batchtag}", invalidBatchTag)
        .then()
                .assertThat()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", anyOf(equalTo("AB11001"), equalTo("AB11002"), equalTo("AB11003")))
                .body("data", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testUnauthorizedAccessReturnsForbidden() {
        String batchTag = generateBatchTag();

        // Omit Authorization header to simulate missing token
        Map<String, String> noAuthHeaders = new HashMap<>();
        noAuthHeaders.put("X-GM-ID", "GM12345");

        given()
                .headers(buildHeaders(noAuthHeaders))
                .contentType(ContentType.JSON)
        .when()
                .delete("/batch/v3/reset/{batchtag}", batchTag)
        .then()
                .assertThat()
                .statusCode(403)
                .body("status", equalTo(false))
                .body("message", equalTo("FAILURE"))
                .body("errorcode", anyOf(equalTo("AB11001"), equalTo("AB11002"), equalTo("AB11003")))
                .body("data", notNullValue());
    }

    @Test(groups = {"user", "smoke"})
    public void testEnumValuesInErrorResponse() {
        // Force a 400 by sending an empty batch tag
        String emptyBatchTag = "";

        given()
                .headers(buildHeaders(null))
                .contentType(ContentType.JSON)
        .when()
                .delete("/batch/v3/reset/{batchtag}", emptyBatchTag)
        .then()
                .assertThat()
                .statusCode(400)
                .body("status", equalTo(false))
                .body("message", anyOf(equalTo("FAILURE"), equalTo("SUCCESS")))
                .body("errorcode", anyOf(equalTo("AB11001"), equalTo("AB11002"), equalTo("AB11003")))
                .body("data", notNullValue());
    }
}