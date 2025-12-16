EventHub Backend - README Rapide
📋 Aperçu
API RESTful Spring Boot pour EventHub : gestion d'événements, authentification JWT, feedbacks et likes. Supporte rôles ADMIN/CLIENT.
🛠️ Stack Tech

Java/Spring Boot 3.x : Framework principal
Spring Security + JWT : Authentification stateless
JPA/Hibernate + H2 : Persistance (H2 pour dev)
Jasypt : Chiffrement sensible
Lombok/Maven : Simplification et build

🚀 Setup

Clone : git clone <repo-url> && cd eventhub-backend
Config : Copiez application.yml.example → application.yml et ajustez DB/JWT secrets
Build & Run : mvn clean install && mvn spring-boot:run
API sur http://localhost:8080
H2 Console : http://localhost:8080/h2-console


🔑 Endpoints Clés

Auth (/apii/auth/**) : /register, /authenticate, /logout (POST, permitAll)
Events (/api/events/**) : GET /, POST / (ADMIN), POST /{id}/like (CLIENT)
Feedbacks (/api/feedbacks/**) : GET /, POST / (CLIENT)

🔒 Sécurité

JWT : Access (24h), Refresh (7j)
Rôles : ADMIN (CRUD events), CLIENT (likes/feedbacks)
CORS : localhost:4200

🧪 Tests
mvn test
