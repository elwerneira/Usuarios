-- Solo para la demostracion academica. Las claves estan guardadas como BCrypt.
-- ADMIN: admin@foro.cl / AdminDemo2026!
-- USUARIO: ana@foro.cl / AnaDemo2026!
-- USUARIO: luis@foro.cl / LuisDemo2026!
-- Ejecutar una sola vez en una tabla nueva.
INSERT INTO usuarios (id,nombre,correo,clave,rol) VALUES (1,'Administrador','admin@foro.cl','$2a$10$FyBc13VoheGenvl6EyAaOetFomT0k7mDX60Qb6P7Y8TI59zVKIS.G','ADMIN');
INSERT INTO usuarios (id,nombre,correo,clave,rol) VALUES (2,'Ana','ana@foro.cl','$2a$10$PX003XAjTQXTj/RGBPoQ6.Qmum7i1OyRSU2rn8WxILOVQK7RtHRwO','USUARIO');
INSERT INTO usuarios (id,nombre,correo,clave,rol) VALUES (3,'Luis','luis@foro.cl','$2a$10$TgLOt9lpOH1jsCl/S78ojOYa2.dDJEZzt7M.EGByswO./cDZET/RK','USUARIO');
COMMIT;
