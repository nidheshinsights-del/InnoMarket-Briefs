package com.innomarket.briefings;

import java.util.Properties;

public record Config(String mode, int maxSlides, int aiTimeoutSeconds,
                     String r2Prefix, String documentExportFormat) {
    public static Config load() {
        var p = new Properties();
        try (var in = Config.class.getResourceAsStream("/application.properties")) {
            if (in != null) p.load(in);
        } catch (Exception e) { throw new IllegalStateException(e); }
        return new Config(
            env("APP_MODE", p.getProperty("APP_MODE","mock")),
            Integer.parseInt(env("MAX_SLIDES",p.getProperty("MAX_SLIDES","12"))),
            Integer.parseInt(env("AI_TIMEOUT_SECONDS",p.getProperty("AI_TIMEOUT_SECONDS","90"))),
            env("R2_PREFIX",p.getProperty("R2_PREFIX","daily-analytics")),
            env("DOCUMENT_EXPORT_FORMAT",p.getProperty("DOCUMENT_EXPORT_FORMAT","pdf")));
    }
    public boolean mock() { return !"live".equalsIgnoreCase(mode); }
    public String briefingPrompt() {
        return "Prepare today's factual market briefing using verifiable information. "
             + "Separate facts from analysis and include source references.";
    }
    static String requiredEnv(String name) {
        var v = System.getenv(name);
        if (v == null || v.isBlank()) throw new IllegalStateException("Missing environment variable: "+name);
        return v;
    }
    static String env(String name,String fallback) {
        var v = System.getenv(name);
        return v == null || v.isBlank() ? fallback : v;
    }
}
