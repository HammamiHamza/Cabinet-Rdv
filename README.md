# Cabinet médical – gestion des rendez-vous

Application web pour un cabinet médical : plusieurs médecins, agenda hebdomadaire, congés, rappels automatiques par e-mail et SMS, et espace en ligne pour que les patients réservent eux-mêmes.

- **Backend** : Spring Boot 3.3, Java 17, Spring Security + JWT, JPA, H2 (par défaut) ou PostgreSQL, Swagger
- **Frontend** : Angular 17 (composants standalone, signals, syntaxe `@if` / `@for`), sans bibliothèque UI externe
- **Tests** : JUnit 5, Mockito et MockMvc (backend) ; Jest (frontend)

## Démarrage rapide

### 1. Backend (port 8080)
```bash
cd Cabinet-Rdv-Backend
mvn spring-boot:run
```
Base H2 locale créée dans `backend/data/`. Documentation de l'API : http://localhost:8080/swagger-ui.html

### 2. Frontend (port 4200)
```bash
cd Cabinet-Rdv-Frontend
npm install
npm start
```
Ouvrez http://localhost:4200 (les appels `/api` sont redirigés vers le backend par `proxy.conf.json`).

### Avec Docker (PostgreSQL + backend + frontend)
```bash
docker compose up --build
```
Ouvrez http://localhost:4200

> **Mise à jour depuis la première version** : le schéma a changé (médecins, congés, comptes patients). Supprimez le dossier `backend/data/` (ou le volume Docker `dbdata`) pour repartir d'une base propre, car les données de la v1 étaient des données de démonstration.

## Comptes de démonstration
| Rôle | E-mail | Mot de passe |
|---|---|---|
| Médecin (Dr. Ben Salah) | medecin@cabinet.tn | Medecin123! |
| Médecin (Dr. Karray) | salma@cabinet.tn | Medecin123! |
| Secrétaire | secretaire@cabinet.tn | Secretaire123! |
| Patient | patient@example.tn | Patient123! |

Ces comptes, 3 patients, 2 médecins, 3 rendez-vous et un congé d'exemple sont créés au premier lancement, si la base est vide. **Supprimez-les avant toute mise en production.**

## Fonctionnalités

**Cabinet (médecins et secrétariat)**
- Tableau de bord : chiffres du jour et de la semaine, rendez-vous à confirmer, prochains rendez-vous. Un médecin voit ses propres chiffres.
- Agenda hebdomadaire par médecin : clic sur un créneau libre pour planifier, clic sur un rendez-vous pour le modifier, le confirmer, l'annuler ou le supprimer. Les jours de congé sont grisés et fermés à la réservation.
- Patients : recherche, création, modification, suppression (refusée si le patient a des rendez-vous).
- Médecins : liste, ajout (avec compte de connexion facultatif), activation et désactivation. Réservé aux médecins.
- Congés : enregistrement par médecin. Refusé s'il chevauche un autre congé ou des rendez-vous existants.

**Patients (espace en ligne)**
- Création de compte, puis réservation : choix du médecin, de la date et d'un créneau libre.
- La demande est « à confirmer » tant que le cabinet ne l'a pas validée (réglable : `app.booking.auto-confirm`).
- Liste de ses rendez-vous et annulation en ligne jusqu'à 2 h avant.
- Limites anti-abus : 3 rendez-vous à venir maximum, réservation entre 60 minutes et 60 jours à l'avance.

**Rappels et notifications**
- Un rappel est envoyé 24 h avant chaque rendez-vous **confirmé** (tâche planifiée toutes les 10 minutes, jamais deux fois ; l'heure d'envoi est visible dans le rendez-vous).
- Un message est aussi envoyé à la confirmation et à l'annulation d'un rendez-vous.
- Si tous les envois échouent, le rappel est retenté au passage suivant.

## Activer les e-mails et les SMS
Par défaut, rien n'est envoyé : les SMS sont seulement écrits dans les journaux (`SMS_PROVIDER=log`) et les e-mails sont désactivés. Pour les activer, définissez des variables d'environnement :

```bash
# E-mails (n'importe quel serveur SMTP)
EMAIL_ENABLED=true
SPRING_MAIL_HOST=smtp.exemple.com
SPRING_MAIL_PORT=587
SPRING_MAIL_USERNAME=...
SPRING_MAIL_PASSWORD=...
EMAIL_FROM=rdv@moncabinet.tn

# SMS via Twilio
SMS_PROVIDER=twilio
TWILIO_SID=...
TWILIO_TOKEN=...
TWILIO_FROM=+1234567890
```
Les numéros saisis sans indicatif sont complétés par `+216` (réglable dans `application.yml`). Pour un autre fournisseur de SMS, implémentez l'interface `SmsSender` (une seule méthode).

## Tests
```bash
cd backend && mvn test      # 40 tests : règles métier, rappels, notifications, sécurité par rôles
cd frontend && npm test     # 22 tests : dates, authentification, intercepteur, gardes de routes
```
Les tests du backend utilisent une base H2 en mémoire et une horloge figée (4 janvier 2027, 7 h) : ils ne dépendent pas de la date du jour.

## Configuration
Dans `backend/src/main/resources/application.yml` : horaires du cabinet (`app.agenda`), rappels (`app.reminders`), réservation en ligne (`app.booking`), notifications (`app.notifications`).

Variables d'environnement utiles : `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` (**à changer en production**, 32 caractères minimum), `CORS_ORIGINS`, `CLINIC_NAME`.

## API principale
| Méthode | Route | Qui |
|---|---|---|
| POST | `/api/auth/login` | Tous |
| POST | `/api/public/register` | Nouveau patient |
| GET/POST/PUT/DELETE | `/api/patients` | Cabinet |
| GET/POST/PUT | `/api/doctors` | Cabinet (écriture : médecins) |
| GET/POST/DELETE | `/api/time-off` | Cabinet |
| GET/POST/PUT/DELETE | `/api/appointments`, `/availability`, `/{id}/status` | Cabinet |
| GET | `/api/dashboard`, `/api/agenda/config` | Cabinet |
| GET/POST/DELETE | `/api/portal/doctors`, `/availability`, `/appointments` | Patient |

## Limites connues et pistes d'évolution
- **Le code du backend n'a pas pu être compilé ni testé dans l'environnement où il a été écrit** (pas d'accès à Maven Central) ; seuls le frontend (compilation et tests) l'ont été. Lancez `mvn test` en premier et corrigez les éventuelles erreurs.
- Les e-mails et les SMS réels n'ont pas été testés (pas d'identifiants) ; l'envoi Twilio utilise directement l'API REST.
- Les dates sont stockées en heure locale du cabinet (un seul fuseau). Les horaires sont communs à tous les médecins.
- Une inscription patient crée toujours un **nouveau** dossier : on ne rattache pas un compte à un dossier existant sur la seule foi d'une adresse e-mail non vérifiée. Prévoyez une fusion manuelle des doublons et, idéalement, une vérification de l'e-mail.
- Pas de limitation des tentatives de connexion, ni de réinitialisation de mot de passe.
- Le contrôle des chevauchements n'a pas de verrou : deux réservations simultanées du même créneau sont improbables mais possibles.
- Données de santé : activez HTTPS, changez `JWT_SECRET`, remplacez `ddl-auto: update` par des migrations (Flyway), ajoutez des index sur les rendez-vous (date, médecin) et respectez la réglementation locale (consentement aux SMS et e-mails, protection des données personnelles).
