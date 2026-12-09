package com.tapup.user_bff;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * Starts the full application context without external services:
 * an in-memory H2 database replaces PostgreSQL, and a mock S3 client
 * replaces AWS S3 (S3Service checks its buckets on startup).
 */
@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:user_bff;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;NON_KEYWORDS=KEY,VALUE,YEAR,MONTH,DAY",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		// AttachmentCleanupService deletes this folder on startup: keep it inside target/
		"attachments.base.path=target/test-attachments"
})
class UserBffApplicationTests {

	@MockBean
	private S3Client s3Client;

	@Test
	void contextLoads() {
	}

}
