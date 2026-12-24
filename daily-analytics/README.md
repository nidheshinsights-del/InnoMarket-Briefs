# Daily Analytics

Java 21 LTS project for the daily market-briefing pipeline.

Package: `com.innomarket.briefings`

Local-first flow:
1. Concurrent AI-provider calls.
2. Combine responses into one document.
3. Gemini presentation-spec generation.
4. Google Slides deterministic rendering.
5. Slide thumbnails -> WebP.
6. `001.webp`, `002.webp`, ... numbering.
7. Upload document and images to existing Cloudflare R2.

`APP_MODE=mock` is the default so the project can be compiled and exercised without credentials.

Build:
```bash
mvn clean package
java -cp target/daily-analytics.jar com.innomarket.briefings.Application
```

AWS Lambda handler:
`com.innomarket.briefings.Application::handleRequest`

No Git setup is included.
