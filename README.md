# MédiLabo Solutions

Application en microservices d'aide à la détection du risque de diabète de type 2 chez les patients.

## Architecture

| Service              | Rôle                                  | Base de données | Port |
|----------------------|---------------------------------------|-----------------|------|
| `patient-service`    | Gestion des informations personnelles | MySQL           | 8081 |
| `notes-service`      | Notes des médecins sur les patients   | MongoDB         | 8082 |
| `assessment-service` | Évaluation du risque de diabète       | Aucune          | 8083 |
| `gateway`            | Point d'entrée unique et sécurité     | Aucune          | 8080 |
| `front`              | Interface utilisateur                 | Aucune          | 8084 |

Stack : Java 21, Spring Boot 4.2.1, Spring Cloud 2026.0.1 (gateway), Maven.

## Images Docker

Chaque microservice a son `Dockerfile`, dans son dossier. Depuis la racine du projet :

```bash
docker build -t medilabo/patient-service ./patient-service
docker build -t medilabo/notes-service ./notes-service
docker build -t medilabo/assessment-service ./assessment-service
docker build -t medilabo/gateway ./gateway
docker build -t medilabo/front ./front
```

La construction se fait en deux étapes :

1. Une image avec Maven compile l'application.
2. L'image finale ne garde que Java et l'application : ni Maven, ni code source. Elle est 3 à 4 fois plus petite
   (330 à 400 Mo au lieu de 1,4 Go).

- L'application ne tourne pas en administrateur (`root`) dans le conteneur.
- Le fichier `.env` n'entre jamais dans l'image (`.dockerignore`) : les mots de passe sont donnés au lancement du
  conteneur.
- Les tests ne sont pas lancés pendant la construction : ils ont besoin d'une base de données ou des mots de passe du
  `.env`. Ils sont lancés avant, sur le poste de développement.

## Lancer toute l'application avec Docker

Le fichier `docker-compose.yml` lance les 5 microservices, MySQL et MongoDB.

### Prérequis

- Docker Desktop démarré
- Ports 8080 et 8084 libres (gateway et front lancés depuis IntelliJ arrêtés)

### 1. Créer le fichier `.env`

À la racine du projet, copier `.env.example` en `.env` et remplacer chaque `VOTRE_PWD` par un mot de passe :

| Variable              | Rôle                                               |
|-----------------------|----------------------------------------------------|
| `MYSQL_ROOT_PASSWORD` | Administrateur de MySQL                            |
| `DB_USERNAME`         | Utilisateur MySQL du patient-service               |
| `DB_PASSWORD`         | Son mot de passe                                   |
| `MONGO_USERNAME`      | Utilisateur MongoDB du notes-service               |
| `MONGO_PASSWORD`      | Son mot de passe                                   |
| `GATEWAY_USERNAME`    | Utilisateur du gateway (utilisé aussi par le front) |
| `GATEWAY_PASSWORD`    | Son mot de passe                                   |

N'utiliser que des lettres et des chiffres : un `@` ou un `/` casserait l'adresse de MongoDB.
Les bases et les utilisateurs sont créés au premier démarrage, avec ces valeurs.

### 2. Lancer

```bash
docker compose up -d --build
```

- Front : http://localhost:8084/patients (page de connexion : `GATEWAY_USERNAME` et `GATEWAY_PASSWORD` du `.env`)
- Gateway : http://localhost:8080 (authentification HTTP Basic)

Seuls le front et le gateway sont ouverts sur le PC. Les bases et les autres services ne sont joignables
qu'entre conteneurs, par leur nom (`mysql`, `patient-service`...).

### 3. Arrêter

```bash
docker compose down      # arrête et supprime les conteneurs, les données restent
docker compose down -v   # supprime aussi les données (volumes mysql-data et mongo-data)
```

- Les données sont gardées dans deux volumes Docker : elles survivent à la destruction des conteneurs.
- Un conteneur qui plante est relancé tout seul par Docker (`restart: on-failure`). C'est le cas du patient-service
  au premier lancement, tant que MySQL n'est pas prêt.
- Les conteneurs sont à l'heure de Paris (`TZ`), sinon la date des notes serait en UTC.

### Un service reste « indisponible » après un redémarrage

**Quand :** plusieurs services ont été relancés, mais pas le gateway. `docker compose ps` les affiche bien `Up`,
pourtant la fiche patient indique que les notes ou le risque sont indisponibles.

**Pourquoi :** en redémarrant, un conteneur peut changer d'adresse IP. Le gateway garde l'ancienne en mémoire pendant
quelques minutes et appelle donc la mauvaise adresse.

**Solution :** redémarrer le gateway, qui redemande alors les bonnes adresses :

```bash
docker compose restart gateway
```

## Lancer le patient-service en local

### Prérequis

- Java 21
- MySQL 8

### 1. Créer la base et l'utilisateur

Dans MySQL (Workbench ou `mysql -u root -p`) :

```sql
CREATE DATABASE medilabo_patient
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

CREATE USER 'medilabo_patient'@'localhost' IDENTIFIED BY 'votre_mot_de_passe';
GRANT ALL PRIVILEGES ON medilabo_patient.* TO 'medilabo_patient'@'localhost';
FLUSH PRIVILEGES;
```

`utf8mb4` permet de stocker correctement tous les caractères (accents, etc.).

### 2. Configurer les variables d'environnement

Copier `patient-service/.env.example` en `patient-service/.env`, puis renseigner le mot de passe choisi à l'étape
précédente.

Le fichier `.env` contient des secrets : il est ignoré par Git et ne doit jamais être commité.

### 3. Démarrer

```bash
cd patient-service
./mvnw spring-boot:run
```

Le service écoute sur le port **8081**.

Depuis IntelliJ, régler le *Working directory* de la configuration de lancement sur `$MODULE_WORKING_DIR$` : sinon le
fichier `.env` n'est pas trouvé.

Au démarrage, les tables (`schema.sql`) et les 4 patients de test du sujet (`data.sql`) sont créés automatiquement. Les
scripts peuvent être relancés sans risque : les tables existantes et les patients déjà présents sont conservés, sans
doublon.

### API

| Verbe  | URL                  | Rôle                      | Réponse              |
|--------|----------------------|---------------------------|----------------------|
| `GET`  | `/api/patients`      | Liste des patients        | 200                  |
| `GET`  | `/api/patients/{id}` | Informations d'un patient | 200, 400 ou 404      |
| `POST` | `/api/patients`      | Ajouter un patient        | 201, 400 ou 409      |
| `PUT`  | `/api/patients/{id}` | Modifier un patient       | 200, 400, 404 ou 409 |

Un patient est identifié par son prénom, son nom et sa date de naissance : deux patients ne peuvent pas avoir les trois
identiques (contrainte `UNIQUE` en base, réponse 409).

Exemple de corps pour `POST` / `PUT` (`address` et `phone` sont facultatifs, `gender` vaut `F` ou `M`) :

```json
{
  "firstName": "Test",
  "lastName": "TestNone",
  "birthDate": "1966-12-31",
  "gender": "F",
  "address": "1 Brookside St",
  "phone": "100-222-3333"
}
```

### Erreurs

Les erreurs du tableau ci-dessous sont renvoyées au format standard `ProblemDetail` (RFC 9457,
`Content-Type: application/problem+json`) :

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Données invalides",
  "errors": {
    "lastName": "Le nom est obligatoire",
    "birthDate": "La date de naissance ne peut pas être dans le futur"
  }
}
```

| Code | Cas                                                                                                 |
|------|-----------------------------------------------------------------------------------------------------|
| 400  | Données invalides (détail par champ dans `errors`), genre inconnu, id non numérique, JSON illisible |
| 404  | Patient introuvable, URL inexistante                                                                |
| 405  | Méthode HTTP non autorisée (par exemple `DELETE`)                                                   |
| 409  | Patient déjà existant : même prénom, nom et date de naissance (majuscules et accents ignorés)       |
| 415  | Corps de la requête envoyé dans un autre format que JSON                                            |

### Tests et couverture

MySQL doit être démarré et le fichier `.env` créé : un des tests démarre toute l'application, avec sa base.

```bash
./mvnw test
```

Le rapport de couverture JaCoCo est dans `target/site/jacoco/index.html`.

## Lancer le notes-service en local

### Prérequis

- Java 21
- MongoDB (service démarré sur le port 27017)
- `patient-service` démarré : avant de lire ou d'ajouter une note, le notes-service lui demande si le patient existe

### 1. Configurer les variables d'environnement

Copier `notes-service/.env.example` en `notes-service/.env`.

| Variable              | Rôle                         | Valeur par défaut                                    |
|-----------------------|------------------------------|------------------------------------------------------|
| `MONGODB_URI`         | Adresse de la base MongoDB   | Aucune (exemple : `mongodb://localhost:27017/medilabo_notes`) |
| `PATIENT_SERVICE_URL` | Adresse du `patient-service` | `http://localhost:8081`                              |

La base `medilabo_notes` n'a pas besoin d'être créée à la main : elle est créée au premier démarrage du service, avec la
collection `notes` et son index sur `patId`.

Au démarrage, si la collection `notes` est vide, les 9 notes de test sont chargées automatiquement. Si elle contient
déjà des notes, rien n'est ajouté : pas de doublon au redémarrage.

### 2. Démarrer

```bash
cd notes-service
./mvnw spring-boot:run
```

Le service écoute sur le port **8082**. Depuis IntelliJ, régler le *Working directory* sur `$MODULE_WORKING_DIR$`.

### API

| Verbe  | URL                          | Rôle                                                  | Réponse              |
|--------|------------------------------|-------------------------------------------------------|----------------------|
| `GET`  | `/api/notes/patient/{patId}` | Notes d'un patient, de la plus récente à la plus ancienne | 200, 400, 404 ou 503 |
| `POST` | `/api/notes`                 | Ajouter une note                                      | 201, 400, 404 ou 503 |

Exemple de corps pour `POST` (la date de la note est ajoutée par le service) :

```json
{
  "patId": 1,
  "content": "Le patient déclare qu'il 'se sent très bien'"
}
```

### Erreurs

Même format `ProblemDetail` que le `patient-service`.

| Code | Cas                                                                                                   |
|------|-------------------------------------------------------------------------------------------------------|
| 400  | Données invalides (détail par champ dans `errors`), `patId` non numérique, JSON illisible             |
| 404  | Patient introuvable dans le `patient-service`, URL inexistante                                        |
| 405  | Méthode HTTP non autorisée (par exemple `DELETE`)                                                     |
| 415  | Corps de la requête envoyé dans un autre format que JSON                                              |
| 503  | `patient-service` arrêté ou trop lent (plus de 2 s pour se connecter ou 5 s pour répondre) |

### Tests et couverture

MongoDB doit être démarré et le fichier `.env` créé : un des tests démarre toute l'application, avec sa base.
`patient-service` n'a pas besoin d'être démarré.

```bash
./mvnw test
```

Le rapport de couverture JaCoCo est dans `target/site/jacoco/index.html`.

## Lancer l'assessment-service en local

Le service calcule le niveau de risque de diabète d'un patient à partir de son âge, de son genre et des termes
déclencheurs trouvés dans les notes du médecin. Il n'a pas de base de données : il interroge le `patient-service` et
le `notes-service`.

### Prérequis

- Java 21
- `patient-service` et `notes-service` démarrés (voir ci-dessus)

### Démarrer

```bash
cd assessment-service
./mvnw spring-boot:run
```

Le service écoute sur le port **8083**. Depuis IntelliJ, régler le *Working directory* sur `$MODULE_WORKING_DIR$`.

Pas de fichier `.env` : ce service n'a ni base de données ni secret. Les adresses des deux services ont une valeur par
défaut, modifiable par variable d'environnement :

| Variable              | Rôle                         | Valeur par défaut       |
|-----------------------|------------------------------|-------------------------|
| `PATIENT_SERVICE_URL` | Adresse du `patient-service` | `http://localhost:8081` |
| `NOTES_SERVICE_URL`   | Adresse du `notes-service`   | `http://localhost:8082` |

### Temps d'attente

| Service appelé    | Connexion | Réponse | Pourquoi                                                                   |
|-------------------|-----------|---------|----------------------------------------------------------------------------|
| `patient-service` | 2 s       | 5 s     | Même réglage que le `notes-service`                                        |
| `notes-service`   | 2 s       | 8 s     | Le `notes-service` vérifie lui-même le patient (jusqu'à 7 s) avant de répondre |

Le `patient-service` est donc appelé deux fois pour une même évaluation : une fois par l'`assessment-service`, une fois
par le `notes-service`. C'est voulu : chaque service vérifie lui-même que le patient existe et ne dépend pas de ce que
fait celui qui l'appelle.

### API

| Verbe | URL                        | Rôle                                   | Réponse              |
|-------|----------------------------|----------------------------------------|----------------------|
| `GET` | `/api/assessments/{patId}` | Niveau de risque de diabète du patient | 200, 400, 404 ou 503 |

Exemple de réponse :

```json
{
  "patId": 4,
  "riskLevel": "EarlyOnset"
}
```

`riskLevel` vaut `None`, `Borderline`, `InDanger` ou `EarlyOnset`, comme dans les réponses attendues du sujet. Les
niveaux vont du moins grave au plus grave : `EarlyOnset` (apparition précoce) est le plus grave, le diabète apparaît
déjà.

### Erreurs

Même format `ProblemDetail` que le `patient-service`.

| Code | Cas                                                                                                    |
|------|--------------------------------------------------------------------------------------------------------|
| 400  | `patId` non numérique                                                                                  |
| 404  | Patient introuvable dans le `patient-service`, URL inexistante                                         |
| 405  | Méthode HTTP non autorisée (seul `GET` existe)                                                         |
| 503  | `patient-service` ou `notes-service` arrêté, en erreur ou trop lent (voir « Temps d'attente »)         |

Le message du 503 dit quel service est en cause (`Service notes indisponible, réessayez plus tard`). La cause technique
n'est pas envoyée au client : elle est écrite dans les logs, au niveau `WARN`. Si les notes sont indisponibles, le
service répond 503 et jamais `None` : un risque calculé sans les notes serait faux.

### Calcul du risque

Termes déclencheurs cherchés dans toutes les notes du patient : Hémoglobine A1C, Microalbumine, Taille, Poids,
Fumeur/Fumeuse, Anormal, Cholestérol, Vertige, Rechute, Réaction, Anticorps.

- Les majuscules et minuscules sont ignorées.
- Les accents sont reconnus quelle que soit leur forme Unicode (« é » en un seul caractère, ou « e » suivi d'un accent,
  par exemple dans un texte copié depuis un PDF).
- Chaque terme compte une seule fois, même s'il apparaît dans plusieurs notes.
- Fumeur et Fumeuse forment un seul terme.
- « Vertige » trouve aussi « Vertiges », « Anormal » trouve aussi « anormale(s) ».

| Patient                  | None   | Borderline | InDanger | EarlyOnset |
|--------------------------|--------|------------|----------|------------|
| Homme de moins de 30 ans | 0 à 2  | -          | 3 ou 4   | 5 et plus  |
| Femme de moins de 30 ans | 0 à 3  | -          | 4 à 6    | 7 et plus  |
| 30 ans et plus           | 0 ou 1 | 2 à 5      | 6 ou 7   | 8 et plus  |

Choix faits là où le sujet n'est pas précis :

- `None` est le niveau par défaut : le patient 1 du sujet a une note avec « Poids » et doit pourtant être `None`.
- Un patient de 30 ans pile est dans le groupe « 30 ans et plus » (âge en années révolues).
- Les seuils se lisent « à partir de » : un patient ne devient jamais moins à risque en ayant plus de termes.
- `Borderline` est réservé aux 30 ans et plus, car le sujet précise « et le patient est âgé de plus de 30 ans ».

Les 4 patients de test donnent les résultats attendus par le sujet : 1 `None`, 2 `Borderline`, 3 `InDanger`,
4 `EarlyOnset`.

### Tests et couverture

```bash
./mvnw test
```

JaCoCo mesure la partie du code exécutée par les tests. Le rapport s'ouvre dans le navigateur :
`target/site/jacoco/index.html`.

## Lancer le gateway en local

Le gateway est le point d'entrée unique de l'application (port **8080**) : il vérifie l'authentification puis transmet
chaque requête au bon microservice.

### Prérequis

- Java 21
- `patient-service`, `notes-service` et `assessment-service` démarrés (voir ci-dessus)

### 1. Configurer les variables d'environnement

Copier `gateway/.env.example` en `gateway/.env`, puis choisir l'identifiant et le mot de passe de l'utilisateur
autorisé.

| Variable                 | Rôle                            | Valeur par défaut       |
|--------------------------|---------------------------------|-------------------------|
| `GATEWAY_USERNAME`       | Identifiant de l'utilisateur    | Aucune (obligatoire)    |
| `GATEWAY_PASSWORD`       | Mot de passe de l'utilisateur   | Aucune (obligatoire)    |
| `PATIENT_SERVICE_URL`    | Adresse du `patient-service`    | `http://localhost:8081` |
| `NOTES_SERVICE_URL`      | Adresse du `notes-service`      | `http://localhost:8082` |
| `ASSESSMENT_SERVICE_URL` | Adresse de l'`assessment-service` | `http://localhost:8083` |

### 2. Démarrer

```bash
cd gateway
./mvnw spring-boot:run
```

Depuis IntelliJ, régler le *Working directory* sur `$MODULE_WORKING_DIR$`, comme pour `patient-service`.

### Routes et sécurité

| Chemin                | Service cible        |
|-----------------------|----------------------|
| `/api/patients/**`    | `patient-service`    |
| `/api/notes/**`       | `notes-service`      |
| `/api/assessments/**` | `assessment-service` |

Toutes les requêtes doivent être authentifiées en HTTP Basic, sinon le gateway répond **401** :

```bash
curl -u medecin:votre_mot_de_passe http://localhost:8080/api/patients
curl -u medecin:votre_mot_de_passe http://localhost:8080/api/notes/patient/1
curl -u medecin:votre_mot_de_passe http://localhost:8080/api/assessments/1
```

### Temps d'attente et services indisponibles

Le gateway n'attend pas indéfiniment les services : 2 s maximum pour se connecter, 5 s maximum pour recevoir la réponse
(`connect-timeout` et `response-timeout` dans `application.properties`).

| Situation                                                     | Réponse du gateway                                          |
|---------------------------------------------------------------|-------------------------------------------------------------|
| Service arrêté (connexion refusée)                            | **503 Service Unavailable** immédiat                        |
| Service injoignable (connexion impossible en 2 s)             | **503 Service Unavailable** après 2 s                       |
| Service introuvable (par exemple conteneur supprimé)           | **503 Service Unavailable**                                 |
| Connexion coupée pendant la requête                           | **503 Service Unavailable**                                 |
| Service joint mais trop lent (pas de réponse dans le délai)   | **504 Gateway Timeout**                                     |

Exemple de réponse 503 (même format que les autres erreurs du gateway) :

```json
{
  "timestamp": "2026-11-28T17:53:19.194Z",
  "path": "/api/notes/patient/1",
  "status": 503,
  "error": "Service Unavailable",
  "requestId": "9096d943-2"
}
```

La route `/api/notes/**` attend jusqu'à 8 s pour la réponse : le `notes-service` appelle lui-même le `patient-service`
(jusqu'à 2 s pour se connecter + 5 s pour la réponse, soit 7 s au pire). Si celui-ci est trop lent, le client reçoit
ainsi le **503** clair du `notes-service` au lieu d'un 504.

| Délai de la route | Réponse reçue par le client quand `patient-service` est trop lent                                     |
|-------------------|--------------------------------------------------------------------------------------------------------|
| 5 s (par défaut)  | **504** du gateway : `"error":"Gateway Timeout"`, sans dire quel service est en cause                  |
| 8 s               | **503** du `notes-service` : `"detail":"Service patient indisponible, réessayez plus tard"` |

La route `/api/assessments/**` attend jusqu'à 9 s. Chaque étage attend un peu plus que celui qu'il appelle : 8 s pour les
notes dans l'`assessment-service`, 9 s dans le gateway, 10 s dans le front.

| Situation                             | Réponse reçue par le client                           |
|---------------------------------------|-------------------------------------------------------|
| `patient-service` trop lent           | **503** « Service patient indisponible » après 5 s    |
| `notes-service` trop lent             | **503** « Service notes indisponible » après 8 s      |
| Les deux lents en même temps          | **504** du gateway après 9 s                          |

Au pire, les deux appels pourraient durer 17 s (2 + 5 + 2 + 8). Le gateway coupe volontairement avant : l'utilisateur
n'attend pas 17 s pour recevoir une erreur.

### Tests et couverture

Le fichier `.env` doit être créé : un des tests démarre toute l'application, qui a besoin de l'identifiant et du mot de
passe. Les autres services n'ont pas besoin d'être démarrés.

```bash
./mvnw test
```

Le rapport de couverture JaCoCo est dans `target/site/jacoco/index.html`.

## Lancer le front en local

Le front affiche les pages HTML (Thymeleaf) et appelle uniquement le gateway.

### Prérequis

- Java 21
- `patient-service`, `notes-service`, `assessment-service` et `gateway` démarrés (voir ci-dessus). Sans `notes-service`
  ou sans `assessment-service`, la fiche patient s'affiche quand même, avec un message à la place de ce qui manque.

### 1. Configurer les variables d'environnement

Copier `front/.env.example` en `front/.env`, puis renseigner les mêmes identifiants que dans `gateway/.env`.

| Variable           | Rôle                           | Valeur par défaut       |
|--------------------|--------------------------------|-------------------------|
| `GATEWAY_URL`      | Adresse du gateway             | `http://localhost:8080` |
| `GATEWAY_USERNAME` | Identifiant envoyé au gateway, et demandé sur la page de connexion  | Aucune (obligatoire)    |
| `GATEWAY_PASSWORD` | Mot de passe envoyé au gateway, et demandé sur la page de connexion | Aucune (obligatoire)    |

### 2. Démarrer

```bash
cd front
./mvnw spring-boot:run
```

Le front est accessible sur http://localhost:8084. Depuis IntelliJ, régler le *Working directory* sur
`$MODULE_WORKING_DIR$`.

### Connexion

Toutes les pages demandent une connexion (Spring Security) : sans elle, le visiteur est renvoyé vers `/login`. Le bouton
« Se déconnecter » est sur la liste des patients.

Le front et le gateway sont les deux entrées ouvertes de l'application, chacune est donc protégée : le front authentifie
le médecin, le gateway authentifie le front.

Il y a un seul utilisateur : le sujet ne demande ni inscription, ni gestion de droits.

### Pages

| Verbe  | URL                     | Rôle                                                                          |
|--------|-------------------------|-------------------------------------------------------------------------------|
| `GET`  | `/login`                | Page de connexion                                                             |
| `GET`  | `/`                     | Redirige vers la liste des patients                                           |
| `GET`  | `/patients`             | Liste des patients (liens « Voir » et « Modifier » sur chaque ligne)          |
| `GET`  | `/patients/new`         | Formulaire d'ajout d'un patient                                               |
| `GET`  | `/patients/{id}`        | Fiche patient : informations, niveau de risque de diabète, notes du médecin (les plus récentes en premier) et formulaire d'ajout d'une note |
| `POST` | `/patients/{id}/notes`  | Ajoute une note au patient, puis revient sur sa fiche                         |
| `GET`  | `/patients/{id}/edit`   | Formulaire de modification d'un patient                                       |

Le niveau de risque est affiché avec les mots du sujet : « Aucun risque (None) », « Risque limité (Borderline) »,
« Danger (In Danger) » ou « Apparition précoce (Early onset) ». Il est recalculé à chaque affichage de la fiche.

Le patient de la note est pris dans l'URL, jamais dans le formulaire. Le contenu de la note est obligatoire.

Les notes sont affichées avec leur mise en forme d'origine : retours à la ligne et espaces (exigence du sujet).

La taille des notes n'est pas limitée par l'application (exigence du sujet). Seule reste la limite par défaut de Tomcat :
2 Mo par formulaire (environ 1000 pages de texte).

### Pages d'erreur

| Cas                                                                   | Page affichée                                        |
|-----------------------------------------------------------------------|------------------------------------------------------|
| Patient inexistant ou identifiant non numérique (`/patients/abc`)     | « Page introuvable » (**404**)                       |
| Formulaire envoyé sans jeton de sécurité CSRF                         | « Une erreur est survenue » (**403**)                |
| Formulaire de plus de 2 Mo                                            | « Contenu trop volumineux » (**413**)                |
| `patient-service` ou `gateway` indisponible                           | « Service momentanément indisponible » (**503**)     |
| Toute autre erreur (méthode non autorisée, erreur interne…)           | « Une erreur est survenue », avec le code            |

Les pages d'erreur n'affichent jamais de détail technique (message d'exception, pile d'appels).

### Pannes et temps d'attente

Le front n'attend pas indéfiniment le gateway : 2 s maximum pour se connecter, 10 s maximum pour recevoir la réponse
(`gateway.connect-timeout` et `gateway.read-timeout` dans `application.properties`).

Le patient est indispensable, les notes et le niveau de risque non :

| Panne                                            | Ce que voit l'utilisateur                                                                 |
|--------------------------------------------------|-------------------------------------------------------------------------------------------|
| `gateway` ou `patient-service` indisponible      | La page « Service momentanément indisponible » (**503**)                                  |
| `notes-service` indisponible, sur la fiche       | La fiche avec les informations du patient et les messages « Les notes sont momentanément indisponibles » et « Le niveau de risque est momentanément indisponible » |
| `assessment-service` indisponible, sur la fiche  | La fiche avec les informations du patient, les notes et le message « Le niveau de risque est momentanément indisponible » |
| `notes-service` indisponible, à l'ajout d'une note | La fiche avec le message « Le service des notes ne répond pas : la note n'a pas été enregistrée », le texte saisi est conservé |

Le risque se calcule à partir des notes : si elles sont indisponibles, le front ne demande pas le risque. Il évite ainsi un
appel inutile, et l'utilisateur n'attend pas deux fois.

### Tests et couverture

Le fichier `.env` doit être créé : un des tests démarre toute l'application, qui a besoin de l'identifiant et du mot de
passe. Le gateway et les autres services n'ont pas besoin d'être démarrés.

```bash
./mvnw test
```

Le rapport de couverture JaCoCo est dans `target/site/jacoco/index.html`.

## Green Code

Le Green Code consiste à rendre le même service en consommant moins de ressources : processeur, mémoire, réseau et
stockage.

### Déjà appliqué

- **Images Docker légères** : l'image finale contient seulement un petit Linux, le JRE (pour exécuter le `.jar`) et le
  `.jar`, sans Maven ni code source.
- **Index MongoDB sur `patId`** : la recherche des notes d'un patient ne parcourt pas toute la collection.
- **Appel inutile évité** : si les notes sont indisponibles, le front ne demande pas le niveau de risque.
- **Moins de logs** : les requêtes SQL ne sont plus affichées.

### Actions à mener

1. **Mesurer la consommation** : suivre le processeur et la mémoire des conteneurs avec `docker stats`, avant et après
   chaque amélioration.
2. **Ajouter une pagination** : la liste charge tous les patients d'un coup. En charger 20 par page suffirait.
3. **Limiter la mémoire des conteneurs** : aucun n'a de maximum aujourd'hui. Le fixer d'après un test de charge
   permettrait de choisir un serveur plus petit.
4. **Regrouper les services si l'application reste petite** : le front, les notes et le risque dépendent de
   `patient-service`, et chaque service a sa propre machine Java. Une seule application consommerait moins de mémoire et
   ferait moins d'appels réseau.
