# AI CareerMatch — Project Progress

## 1. Project idea

AI CareerMatch is an intelligent internship recommendation platform that helps students find internships that match their skills using Artificial Intelligence.

**The problem:** there are many internship offers, but not all of them match a student's skills, so finding the right one takes a long time.

**Our solution:** a website that automatically recommends internships based on the student's skills.

**How it works:**
1. The student enters their skills (for example Java, Python, SQL) or selects their saved profile.
2. The system retrieves the available internships from the database.
3. The AI compares the student's skills with the skills required by each internship.
4. The system calculates a matching score for each internship.
5. The student receives the internships ranked from most relevant to least relevant, with the skills they already have and the skills they are missing.

## 2. Project progress — working prototype

- [x] Created the Spring Boot backend
- [x] Connected the backend to MySQL (XAMPP)
- [x] Developed Student CRUD operations
- [x] Developed Internship CRUD operations
- [x] Created the Python AI recommendation service
- [x] Connected Python with Spring Boot
- [x] Created the HTML/CSS/JavaScript website
- [x] Displayed internships with matching scores
- [x] Tested all APIs with Postman
- [x] Registration, login and logout with Student and Administrator roles
- [x] Student dashboard: profile and skills saved, recommendations, filters
- [x] Administrator dashboard: statistics, manage internships and students
- [x] Version 3: CV upload and skill extraction, explainable AI, skill gap and learning path, favorites, applications, notifications, career assistant
- [x] Version 3: recruiter role (company profile, own offers, AI-ranked candidates, accept/decline, statistics)
- [x] Version 3: admin KPIs, Chart.js charts, company and account management, activity log, PDF report
- [x] Version 3: new design with sidebar, light/dark mode, responsive layout

## 3. What I've developed

**Spring Boot backend:** created the Student and Internship entities, repositories, services and controllers, and implemented all CRUD operations. All fields are required, and the API returns 400, 404 or 503 with a clear message when something is wrong.

**MySQL database:** connected Spring Boot to MySQL (XAMPP) to store student and internship information. The database and tables are created automatically, and demo data is added on the first run.

**Python AI service:** created a recommendation algorithm using TF-IDF and cosine similarity to compare student skills with internship requirements. Each skill is kept whole ("Spring Boot", "C++", "C#"), and common short forms are recognized (JS = JavaScript, ML = Machine Learning).

**Backend and AI integration:** connected Spring Boot to the Python FastAPI service so the application can calculate internship matching scores. If the AI service is stopped, the website shows a clear message instead of crashing.

**Frontend:** created a responsive website using HTML, CSS and JavaScript. Students can enter their skills and receive internship recommendations ranked by matching score. Matched skills are shown in green and missing skills are dashed. Students can also pick a saved profile. The website has separate pages to add, edit and delete students and internships.

**Testing:** a Postman collection tests every API (CRUD, recommendations and error cases). Automated tests (pytest) cover the AI service.

## 4. Technologies used

| Technology | Role |
|---|---|
| Java / Spring Boot | Backend and REST APIs |
| MySQL (XAMPP) | Stores students and internships |
| Python / FastAPI | AI recommendation service |
| TF-IDF and cosine similarity | Compare skills and calculate matching scores |
| HTML, CSS, JavaScript | Website interface |
| Postman | Tests the APIs |
| VS Code | Development environment |

## 5. Next steps

- Student and company accounts (login)
- Skill levels (beginner, intermediate, advanced)
- Extract skills automatically from a PDF CV
- Recognize related skills (for example "Spring" and "Spring Boot")

## 6. Short explanation for the professor (30 seconds)

Our project is called AI CareerMatch. It is an intelligent platform that helps students find suitable internships based on their skills. Students enter their skills, and our AI system compares them with the requirements of available internships. It then calculates a matching score and recommends the most relevant opportunities. We developed this project using Spring Boot, MySQL, Python and web technologies. Our main objective is to simplify internship searching and help students find better opportunities.
