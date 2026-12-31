WEBCHECK SMART UI/UX ANALYZER - FINAL PROJECT

Requirements
- Java 21
- Maven 3.9+
- MySQL Server 8.x/9.x running on localhost:3306

Run
1. Open this folder in VS Code.
2. Open src/main/resources/application.properties.
3. If your local MySQL root account has a password, set the MYSQL_PASSWORD environment variable or enter that password in spring.datasource.password. If root has no password, the default blank password is already configured.
4. Make sure MySQL is running and the account can create the webcheck database.
5. Run: mvn spring-boot:run
6. Open: http://localhost:8080/

Database
- No SQL file is required or included.
- The application creates the webcheck database when the MySQL account has permission to create databases.
- On first successful connection it automatically creates users, projects and analyses tables.

User flow
Register -> Dashboard -> New Analysis -> enter project name and website source -> Run Analysis.
The analysis calculates separate UI, UX, Code, Responsive, Accessibility, Design, Typography and Interactive scores.
The project and analysis are saved in MySQL. Report, Score, Projects and History read the saved data.
Smart Modules use module-specific rules against the current/latest source.
Auto Fix and Before/After use the generated improved source.
Settings allows profile updates and a complete dark/white workspace theme.

MySQL troubleshooting
If the application shows:
Access denied for user 'root'@'localhost'
then the password in application.properties does not match the local MySQL root password. This is a MySQL credential issue, not a Maven or Java compile issue.

Important
Do not submit your real MySQL password to GitHub or any public repository.


SIMPLIFIED WORKFLOW UPDATE
- The sidebar has been simplified to remove repetitive Projects, Responsive, Design & Layout, Color & Typography, Interactive and Before/After navigation items. Related backend routes remain for compatibility but are no longer presented as separate main pages.
- History's View Report & Code link now uses a proper numeric analysis parameter. The report includes the saved source code, and Live Preview accepts the selected analysis ID so it previews that history item rather than always the newest one.
- New Analysis includes a public URL importer. It fetches the public page HTML and attempts to inline same-host linked CSS and JavaScript (limited resources). It cannot retrieve private server/backend source code, bypass login, or guarantee importing all third-party assets. Some sites block automated requests.
- Set your MySQL password in src/main/resources/application.properties before running. Build/run requires Java 21 and Maven, and the first Maven build needs internet access to download dependencies.


LOGIN / ACCOUNT FIXES
- Sign in accepts either the registered name or email address.
- Account creation validates name, email and minimum password length, then signs the new user in.
- Failed sign-in keeps the name/email field filled; account validation errors keep the non-password fields filled.
- Empty analysis submissions return safely to New Analysis with a helpful message instead of causing a template error.
- MySQL password configuration no longer contains a literal placeholder that makes every connection fail by default.
