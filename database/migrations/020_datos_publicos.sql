CREATE TABLE IF NOT EXISTS datos_publicos (
  id TEXT PRIMARY KEY,
  valor TEXT NOT NULL,
  fuente TEXT NOT NULL,
  desde TEXT NOT NULL,
  hasta TEXT NOT NULL,
  consultado_ms INTEGER NOT NULL
);
