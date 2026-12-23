import { PrismaClient } from "@prisma/client";
import { buildApp } from "./app";
import { loadConfig } from "./config";
import { LocalArtworkStorage } from "./files";
import { PrismaBackendStore } from "./store";

function assertProductionSecurity(config: ReturnType<typeof loadConfig>): void {
  const weakJwt =
    config.jwtSecret.includes("change_me") ||
    config.jwtSecret.includes("dev_insecure") ||
    config.jwtSecret.length < 32;
  const weakAdmin =
    config.adminKey.includes("change_me") ||
    config.adminKey.includes("dev_insecure") ||
    config.adminKey.length < 16;

  if (config.isProduction) {
    if (weakJwt) {
      throw new Error("SECURITY ERROR: JWT_SECRET must be set to a strong 32+ character secret in production.");
    }
    if (weakAdmin) {
      throw new Error("SECURITY ERROR: ADMIN_KEY must be set to a strong 16+ character secret in production.");
    }
    if (config.corsOrigin.trim() === "*") {
      throw new Error("SECURITY ERROR: CORS_ORIGIN='*' cannot be used with credentials in production.");
    }
  } else {
    if (weakJwt) {
      console.warn("[SECURITY WARNING] Weak/default JWT_SECRET detected! Set a strong 32+ char secret in .env.");
    }
    if (weakAdmin) {
      console.warn("[SECURITY WARNING] Weak/default ADMIN_KEY detected! Set a strong admin secret in .env.");
    }
  }
}

async function main() {
  const config = loadConfig();
  assertProductionSecurity(config);

  const prisma = new PrismaClient();
  await prisma.$connect();

  const storage = new LocalArtworkStorage(config.uploadDir);
  await storage.ensureRoot();

  const store = new PrismaBackendStore(prisma);
  const app = buildApp({ config, store, storage });

  await app.listen({ port: config.port, host: "0.0.0.0" });
  console.log(`BeTapTo API listening on http://0.0.0.0:${config.port}`);

  const shutdown = async () => {
    await app.close();
    await prisma.$disconnect();
    process.exit(0);
  };
  process.on("SIGINT", shutdown);
  process.on("SIGTERM", shutdown);
}

main().catch((err) => {
  console.error("Failed to start API server:", err);
  process.exit(1);
});
