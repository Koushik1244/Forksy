package com.forksy.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"DB_PASSWORD=test",
		"spring.datasource.hikari.initialization-fail-timeout=-1",
		"spring.flyway.enabled=false"
})
class ForksyBackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
