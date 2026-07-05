-- Este script se ejecuta automaticamente la PRIMERA vez que se crea el
-- contenedor de PostgreSQL (docker-entrypoint-initdb.d).
-- La base "mediconnect_patients" ya la crea la variable POSTGRES_DB del
-- docker-compose; aqui creamos la segunda base para el Medical Service.

CREATE DATABASE mediconnect_medical;
GRANT ALL PRIVILEGES ON DATABASE mediconnect_medical TO mediconnect;
