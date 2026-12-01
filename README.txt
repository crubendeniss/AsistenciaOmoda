SISTEMA DE CONTROL DE ASISTENCIA - OMODA Y JAECOO (NetBeans + SQLite)

REQUISITOS: NetBeans 8.2 (o más nuevo) y JDK 8. El código está escrito para Java 8.

CÓMO ABRIRLO EN NETBEANS
1. Archivo > Abrir proyecto > elige la carpeta AsistenciaOmoda (la que tiene el pom.xml).
2. Espera a que NetBeans descargue las librerías (necesita internet la primera vez):
   sqlite-jdbc (base de datos), OpenPDF (PDF) y FlatLaf (diseño).
3. Clic derecho en el proyecto > Run (o F6).

USUARIOS DE PRUEBA
   ADMIN     / ADMIN2026      (administrador)
   SEGDIA    / SEGDIA2026     (agente de seguridad)
   SEGNOCHE  / SEGNOCHE2026   (agente de seguridad)

DATOS
   La base está en data/asistenciaomoda.db (tiene datos del 18 al 25 de noviembre de 2026).
   En los reportes elige DESDE 18/11/2026 y HASTA 25/11/2026 para verlos.
   bd/asistenciaomoda.sql es el mismo contenido en texto, por si quieres volver a crear la base:
       sqlite3 data/asistenciaomoda.db < bd/asistenciaomoda.sql

CARPETAS
   src/main/java/pe/omoda/asistencia  -> el código
   data                               -> la base SQLite (NetBeans debe ejecutar desde la carpeta del proyecto)
   bd                                 -> el script SQL

EQUIVALENCIAS CON LA VERSIÓN DE C#
   CONEXION.cs        -> Conexion.java
   SESION.cs          -> Sesion.java
   ESTILO.cs          -> Estilo.java
   GeneradorPDF.cs    -> GeneradorPDF.java (OpenPDF en lugar de iTextSharp)
   Procedimientos SQL -> AsistenciaDAO.java (SQLite no tiene procedimientos almacenados)
   frmLogin, frmMenu, frmReporteDia, frmReporteSemanal, frmRegistroAsistencia, frmPersonal,
   frmAusencias, frmProgramacion -> FrmLogin, FrmMenu, PnlReporteDia, PnlReporteSemanal, PnlRegistro, PnlTabla
