package com.medilabo.assessment;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class AssessmentServiceApplicationTests {

	@Test
	void contextLoads() {
	}

	// contextLoads vérifie la configuration, ce test vérifie que l'application démarre vraiment, avec son serveur.
	// Port 0 = un port libre au hasard : le test marche même si l'application tourne déjà sur le port 8083.
	// Pas d'assertEquals : si l'application ne démarre pas, main lance une exception et le test échoue.
	@Test
	void main() {
		AssessmentServiceApplication.main(new String[]{"--server.port=0"});
	}

}
