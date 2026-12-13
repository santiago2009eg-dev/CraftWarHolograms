@echo off
echo Compilando CraftWarHolograms (necesita Java 17 o superior y Maven)...
call mvn clean package
echo.
echo Listo: el .jar esta en la carpeta target\CraftWarHolograms.jar
pause
