# Arquetipo de Usuarios

Esta plantilla permite generar otro proyecto con la estructura de nuestro microservicio: modelo, repositorio, servicio, seguridad y controladores. Incluye pruebas con H2, SQL y Dockerfile. No contiene la wallet ni la contraseña de Oracle.

Desde la carpeta del proyecto, con Java instalado:

```powershell
.\mvnw.cmd -B -ntp -f arquetipo/pom.xml install
.\mvnw.cmd -B -ntp org.apache.maven.plugins:maven-archetype-plugin:3.4.1:generate "-DarchetypeGroupId=cl.duoc.fullstack" "-DarchetypeArtifactId=usuarios-arquetipo" "-DarchetypeVersion=1.0.0" "-DgroupId=cl.duoc.entrega" "-DartifactId=usuarios-generado" "-Dversion=1.0.0" "-Dpackage=cl.duoc.entrega.usuarios" "-DinteractiveMode=false" "-DoutputDirectory=target/proyectos"
.\mvnw.cmd -B -ntp -f target/proyectos/usuarios-generado/pom.xml test
```

Si se modifica el microservicio, la plantilla se vuelve a copiar con `python scripts/actualizar-arquetipo.py` (requiere Python).

Las pruebas usan H2 y no alteran Oracle. Para ejecutar la API generada con Oracle hay que agregar su wallet y completar `config/application-local.properties` tomando el archivo de ejemplo.
