package com.medilabo.front;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class FrontApplicationTests {

	@Test
	void contextLoads() {
	}

	// contextLoads vérifie la configuration, ce test vérifie que l'application démarre vraiment, avec son serveur.
	// Port 0 = un port libre au hasard : le test marche même si l'application tourne déjà sur le port 8084.
	// Pas d'assertEquals : si l'application ne démarre pas, main lance une exception et le test échoue.
	@Test
	void main() {
		FrontApplication.main(new String[]{"--server.port=0"});
	}

}
