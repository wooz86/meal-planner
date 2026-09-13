# Java i stället för Go i backenden

Backenden skrivs i Java (standardval Spring Boot) i stället för Go, som var tanken från början. Att lära sig Go är inte längre ett mål med projektet. Med 1–2 timmar i veckan väger det tyngre att komma framåt varje kväll och att kunna granska koden själv, och Java är det språk jag kan bäst. Det som finns kvar att lära sig i projektet är RAG och agentmönster.

## Konsekvenser

- En JVM drar mer minne än en Go-binär. Därför begränsas JVM:ens minne uttryckligen i Compose och stäms av mot RAM-minnet i NUC:ens virtuella maskin (T2-1).
- Frontenden är en Vite-SPA vars byggda filer Caddy serverar. Next.js och en Node-tjänst behövs inte, eftersom backenden inte är skriven i JavaScript.
