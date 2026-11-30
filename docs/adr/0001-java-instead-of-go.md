# Java instead of Go for the backend

The backend is written in Java (Spring Boot by default) instead of Go, which was the original idea. Learning Go is no longer a goal of the project. With 1–2 hours a week, making progress every evening and being able to review the code myself matter more, and Java is the language I know best. What is left to learn in the project is RAG and agent patterns.

## Consequences

- A JVM uses more memory than a Go binary. The JVM's memory is therefore capped explicitly in Compose and checked against the RAM of the NUC's virtual machine (T2-1).
- The frontend is a Vite SPA whose built files Caddy serves. Next.js and a Node service are not needed, since the backend is not written in JavaScript.
