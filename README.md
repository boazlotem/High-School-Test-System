# High School Test System (HSTS)

A multi-tier client-server desktop application for managing high school exams: creating questions and exams, approval by course heads, publishing timed exams to students, and grading.
Built as a team project in the Software Engineering course at the University of Haifa.

## Tech stack
- **Client:** Java, JavaFX, OCSF, GreenRobot EventBus
- **Server:** Java, OCSF, Hibernate, MySQL
- **AI assistant:** an educational chatbot that answers student questions based on course materials, using the Gemini API

## Features
- Role-based screens for teachers, course heads, principals and students
- Exam lifecycle: create (manually or auto-generated) → pending → approved or rejected → published with a time window and access code
- Real-time push updates from the server to connected clients (no polling)

## Running
1. Install MySQL and set your local password in `server/src/main/resources/hibernate.properties`.
2. Run `mvn install` in the root project.
3. Start the server: `cd server && mvn exec:java`
4. Start the client: `cd client && mvn javafx:run`

## Team
Developed by Boaz Lotem ([@boazlotem](https://github.com/boazlotem)), Amit Erez ([@Amiterez17](https://github.com/Amiterez17)), Tomer Bercovich ([@tomer2424](https://github.com/tomer2424)), Netanel ([@Netanels12](https://github.com/Netanels12)) and Niv Sofir ([@nivsofir](https://github.com/nivsofir)).
Original repository: [Amiterez17/HSTS](https://github.com/Amiterez17/HSTS)
