-- Se ejecuta automaticamente la PRIMERA vez que se crea el volumen del
-- contenedor de PostgreSQL. La base "mediconnect_patients" ya la crea la
-- variable POSTGRES_DB del docker-compose; aqui se crean las otras dos.

CREATE DATABASE mediconnect_medical;
GRANT ALL PRIVILEGES ON DATABASE mediconnect_medical TO mediconnect;

CREATE DATABASE mediconnect_auth;
GRANT ALL PRIVILEGES ON DATABASE mediconnect_auth TO mediconnect;
