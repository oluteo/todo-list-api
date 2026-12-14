# Todo List API

A to-do list service with a web interface and a REST API, where each user manages only their own tasks. Built with Java 21, Spring Boot, and MongoDB.

![Web interface showing a to-do list](docs/images/web-ui.png)

## Overview & Key Features

This is an implementation of the [roadmap.sh Todo List API](https://roadmap.sh/projects/todo-list-api) project.

- Sign up and sign in through the web interface or the API.
- Create, edit, complete, and delete to-dos. Each user sees only their own.
- Search, filter by status, sort, and page through your list.
- See totals and your completion rate at a glance.
- Passwords are hashed, and sign-in and other requests are rate limited.
- A web interface at `/ui` and a REST API.
- GitHub Actions builds the project and checks formatting on every pull request.

## Tech Stack

- **Backend:** Java 21, Spring Boot 4.2, Spring Security, Spring Data MongoDB
- **Database:** MongoDB 8
- **Web interface:** Thymeleaf
- **Tools:** Maven, Docker, GitHub Actions

## Project Structure

- `src/main/java/com/todoapi`: application code, grouped by feature
- `src/main/resources`: configuration, web pages, and styles
- `docs/images`: screenshots used in this README
- `Dockerfile` and `docker-compose.yml`: run the app and its database

## Getting Started

You need Git, JDK 21, and Docker.

Clone the repository and create your environment file:

```bash
git clone https://github.com/oluteo/todo-list-api.git
cd todo-list-api
cp .env.example .env
```

Open `.env` and fill in both values:

- `DB_PASSWORD`: a password for the database
- `JWT_SECRET`: a random string of at least 32 characters, for example the output of `openssl rand -base64 48`

Start the app and its database:

```bash
docker compose up --build
```

Then open http://localhost:8080/ui/login for the web interface.

To build the project:

```bash
./mvnw package
```

On Windows, use `.\mvnw.cmd` instead.

## License

Released under the [MIT License](LICENSE).

## Author

Ibukunoluwa Olutayo ([github.com/oluteo](https://github.com/oluteo))
