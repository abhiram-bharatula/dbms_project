# dbms_project
hello guys this is our DBMS project <br>
author-ABHIRAM BHARATULA SHARMA

## Structure
- `backend/` — Spring Boot app (Maven wrapper, Java 25)
- `backend/src/main/resources/static/` — the frontend (HTML/CSS/JS), served by Spring Boot itself

## Run
```
cd backend
.\mvnw.cmd spring-boot:run
```
Then open http://localhost:8080/ in your browser.

Note: DB credentials live in `backend/src/main/resources/application-local.properties`
(git-ignored, local machine only).
