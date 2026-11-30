package io.quarkiverse.antivirus.it;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;

@QuarkusTest
@TestProfile(AntivirusResourceTest.ClamAVOnlyProfile.class)
public class AntivirusResourceTest {

    private static final String EICAR = "X5O!P%@AP[4\\PZX54(P^)7CC)7}$EICAR-STANDARD-ANTIVIRUS-TEST-FILE!$H+H*";

    @Test
    public void testUploadAsyncValidFile() {
        given()
                .multiPart("file", "valid.txt", "Hello antivirus".getBytes(StandardCharsets.UTF_8),
                        "application/octet-stream")
                .multiPart("fileName", "valid.txt")
                .when().put("/antivirus/upload-async")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("$", hasSize(1))
                .body("[0].engine", is("ClamAV"))
                .body("[0].fileName", is("valid.txt"))
                .body("[0].status", is(200));
    }

    @Test
    public void testUploadAsyncInfectedFile() {
        given()
                .multiPart("file", "invalid.txt", EICAR.getBytes(StandardCharsets.UTF_8), "application/octet-stream")
                .multiPart("fileName", "invalid.txt")
                .when().put("/antivirus/upload-async")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("$", hasSize(1))
                .body("[0].engine", is("ClamAV"))
                .body("[0].status", is(400))
                .body("[0].message", containsString("Scan detected viruses in file 'invalid.txt'!"));
    }

    /**
     * Only run the ClamAV engine (started by Dev Services) so the test does not call external services.
     */
    public static class ClamAVOnlyProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("quarkus.antivirus.virustotal.enabled", "false");
        }
    }
}
