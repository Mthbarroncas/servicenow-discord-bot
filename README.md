# servicenow-discord-bot

Bot Discord em Java/Spring Boot para criar grupos de estudo e responder perguntas sobre ServiceNow usando a API Gemini.

## Variaveis obrigatorias

Crie um arquivo `.env` no servidor com:

```env
DISCORD_BOT_TOKEN=seu_token_do_discord
IA_API_KEY=sua_chave_do_gemini
```

O arquivo `.env` nao deve ser commitado.

## Rodando localmente

```bash
./mvnw test
DISCORD_BOT_TOKEN=... IA_API_KEY=... ./mvnw spring-boot:run
```

No Windows PowerShell:

```powershell
$env:DISCORD_BOT_TOKEN="..."
$env:IA_API_KEY="..."
.\mvnw.cmd spring-boot:run
```

## Deploy com Docker na Oracle

No servidor:

```bash
git clone https://github.com/Mthbarroncas/servicenow-discord-bot.git
cd servicenow-discord-bot
cp .env.example .env
nano .env
docker compose up -d --build
```

Ver logs:

```bash
docker compose logs -f discord-bot
```
