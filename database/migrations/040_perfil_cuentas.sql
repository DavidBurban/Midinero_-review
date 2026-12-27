-- Clasificación explícita individual, nunca inferida de los movimientos.
CREATE TABLE IF NOT EXISTS perfil_cuentas (
  cuenta_id TEXT PRIMARY KEY NOT NULL REFERENCES cuentas(id) ON DELETE CASCADE,
  uso TEXT NOT NULL CHECK(uso IN ('personal','negocio','sin_clasificar'))
);
