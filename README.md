# FastEat - Pedidos Anticipados para Cafetería

## 1. Título y Datos del Proyecto
- **Aplicación:** FastEat (Pedidos Anticipados para Cafetería)
- **PRD Seleccionado:** PRD 4 — FastEat: Pedidos Anticipados para Cafetería
- **Estudiante:** l24141350@queretaro.tecnm.mx
- **Asignatura:** Tópicos Avanzados de Programación (SCD-1027)
- **Institución:** TecNM Campus Querétaro (Instituto Tecnológico de Querétaro)
- **Periodo Escolar:** Agosto - Diciembre 2026 (Entrega límite: Viernes 11 de Diciembre de 2026, 23:55 hrs)

## 2. Visión General y Roles
FastEat elimina las filas en las cafeterías del campus permitiendo encargar alimentos con anticipación y retirarlos cuando estén listos.

- **Estudiante / Cliente:** Explora el menú disponible por categoría, verifica su proximidad al campus, arma su carrito, confirma pedidos anticipados y consulta el estado de sus órdenes.
- **Personal de Cafetería:** Recibe comandas en tiempo real, avanza el estatus de preparación (`recibido` -> `preparando` -> `listo` -> `entregado`), administra la disponibilidad de platillos y sube/edita platillos con fotografía.

## 3. Matriz de Requisitos Técnicos
| Módulo | Tecnología / Implementación | Estado |
| :--- | :--- | :--- |
| Persistencia NoSQL & Multimedia | Cloud Firestore (`menu_items`, `ordenes`) + Firebase Storage (`menu_photos/`) | Implementado |
| Geofencing de Seguridad | GPS Nativo (`FusedLocationProviderClient`) con validación `< 3.0 km` del campus | Implementado |
| Alertas de Entrega | Firebase Cloud Messaging (`FastEatMessagingService`) + canal de alta prioridad | Implementado |
| Arquitectura | Separación en Modelos, Repositorio, ViewModel (`StateFlow`) e Interfaz Compose | Implementado |

## 4. Demostración Visual
Capturas de referencia de la interfaz de **FastEat · Cafetería ITQ**:
- **Vista Cliente (`docs/cliente.png`)**: verificación GPS (`< 3.0 km`), filtros por categoría (`Todos`, `Desayunos`, `Comidas`, `Bebidas`, `Snacks`), menú con fotografía y precio, carrito y confirmación de pedido.
- **Vista Cafetería (`docs/cafeteria.png`)**: comandas en tiempo real, avance de estatus (`recibido` -> `preparando` -> `listo` -> `entregado`), formulario para agregar/editar platillos y gestión de disponibilidad.

![Vista Cliente](docs/cliente.png)
![Vista Cafetería](docs/cafeteria.png)

## 5. Instrucciones de Compilación y Ejecución
- **Prerrequisitos:** Android Studio, JDK 17, dispositivo o emulador con Android 8.0+ (`minSdk = 24`) y Servicios de Google Play.
- **Pasos:**
  1. Clona el repositorio público de GitHub:
     ```bash
     git clone <URL_DEL_REPOSITORIO_PUBLICO>
     ```
  2. Descarga `google-services.json` desde Firebase Console y colócalo en `app/google-services.json`.
  3. Abre el proyecto en Android Studio, sincroniza Gradle y ajusta `CAMPUS_LAT` / `CAMPUS_LNG` en `CampusGeofenceHelper.kt` si deseas probar con otra coordenada.
  4. Compila el APK (`./gradlew assembleDebug`), colócalo en `apk/app-debug.apk` y ejecuta en emulador AVD o teléfono físico.

## 6. Ejecución de Pruebas
- **Pruebas unitarias locales (JUnit 4):**
  ```bash
  ./gradlew test
  ```
- **Pruebas de interfaz automatizadas (AndroidX Test / Espresso):**
  ```bash
  ./gradlew connectedDebugAndroidTest
  ```

## 7. Cuentas de Prueba (Demo Accounts)
- **Cliente / Estudiante de prueba:** `l24141350@queretaro.tecnm.mx` (configurado como `usuarioId` por defecto en `FastEatUiState` para pruebas rápidas de pedidos y seguimiento).
- **Personal de Cafetería:** Accesible desde la pestaña **Cafetería** dentro de la aplicación para gestionar comandas en tiempo real y disponibilidad de `menu_items`.
