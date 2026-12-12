@echo off
rem Mo 7 service va frontend, moi cai mot cua so rieng. Dong cua so = tat service do.
rem Can bat san: MariaDB (3306), PostgreSQL (5432), RabbitMQ (5672).
cd /d "%~dp0"
for %%s in (productservice customerservice inventoryservice promotionservice paymentservice orderservice returnservice) do (
  start "%%s" /d "backend\%%s" cmd /k .\mvnw.cmd spring-boot:run
)
start "frontend" /d "frontend" cmd /k npm run dev
