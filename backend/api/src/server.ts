import { PrismaClient } from "@prisma/client";
import { buildApp } from "./app";
import { loadConfig } from "./config";
import { LocalArtworkStorage } from "./files";
import { PrismaBackendStore } from "./store";

async function main() {
  const config = loadConfig();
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
