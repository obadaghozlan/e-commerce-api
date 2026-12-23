package com.e_commerce.rest;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestContainerConfig.class)
@SpringBootTest
class RestApplicationTests {

	@Test
	void contextLoads() {
	}

}
