package com.innomarket.briefings.cognito;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CognitoSrpAuthenticationTest {

    @Test
    void authenticateWithCognitoSrp() throws Exception {

        String password = System.getenv("COGNITO_TEST_PASSWORD");

        Assumptions.assumeTrue(
                password != null && !password.isBlank(),
                "COGNITO_TEST_PASSWORD environment variable is not set"
        );

        Path projectDirectory =
                Path.of(System.getProperty("user.dir"));

        Path jsTestDirectory =
                projectDirectory.resolve("cognito-js-test");

        Path jsTestFile =
                jsTestDirectory.resolve("test.js");

        assertTrue(
                Files.exists(jsTestFile),
                "Cognito JS test not found: " + jsTestFile
        );

        System.out.println();
        System.out.println("=== COGNITO JS AUTHENTICATION TEST ===");
        System.out.println("Executing: node " + jsTestFile);
        System.out.println();

        ProcessBuilder processBuilder =
                new ProcessBuilder(
                        "node",
                        jsTestFile.toString()
                );

        processBuilder
                .directory(jsTestDirectory.toFile())
                .redirectErrorStream(true);

        Process process = processBuilder.start();

        String output =
                new String(
                        process.getInputStream().readAllBytes(),
                        StandardCharsets.UTF_8
                );

        int exitCode = process.waitFor();

        System.out.print(output);

        System.out.println();
        System.out.println("=== COGNITO JS AUTHENTICATION RESULT ===");
        System.out.println("Node.js exit code: " + exitCode);
        System.out.println("========================================");
        System.out.println();

        assertEquals(
                0,
                exitCode,
                "Cognito JS authentication failed"
        );
    }
}
