# Software Development Document Environment

## Run with Docker

From the project directory, build and start the application:

```sh
docker compose up --build
```

Open [http://localhost:8080](http://localhost:8080). Stop the application with
`Ctrl+C`, or run `docker compose down`. The Compose setup stores the H2 database,
incoming pickup files, and uploaded documents in Docker-managed volumes, so they
survive container restarts and rebuilds.

The default demo accounts are `admin` / `admin123`, `maker` / `maker123`, and
`checker` / `checker123`. Change these credentials before exposing the app
outside a trusted development environment.

To remove the containers and all persisted application data, run
`docker compose down --volumes`.
