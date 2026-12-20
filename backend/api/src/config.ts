import path from "node:path";

export interface AppConfig {
  port: number;
  jwtSecret: string;
  adminKey: string;
  uploadDir: string;
  publicMediaBaseUrl: string;
  corsOrigin: string;
  cookieSecureMode: "auto" | "true" | "false";
}

export function loadConfig(env: NodeJS.ProcessEnv = process.env): AppConfig {
  const cookieRaw = (env.COOKIE_SECURE || "auto").toLowerCase();
  const cookieSecureMode =
    cookieRaw === "true" || cookieRaw === "false" ? cookieRaw : "auto";

  return {
    port: Number(env.PORT || 4000),
    jwtSecret: env.JWT_SECRET || "dev_insecure_jwt_secret_change_in_prod",
    adminKey: env.ADMIN_KEY || "dev_insecure_admin_key_change_in_prod",
    uploadDir: path.resolve(env.UPLOAD_DIR || path.join(process.cwd(), "data", "artworks")),
    publicMediaBaseUrl: (env.PUBLIC_MEDIA_BASE_URL || "/media").replace(/\/+$/, ""),
    corsOrigin: env.CORS_ORIGIN || "https://tomau.minhnv.work",
    cookieSecureMode
  };
}
