CREATE TABLE IF NOT EXISTS fotos_producto (
  id_producto INT NOT NULL PRIMARY KEY,
  jpeg MEDIUMBLOB NOT NULL,
  FOREIGN KEY (id_producto) REFERENCES productos(id_producto) ON DELETE CASCADE
);
