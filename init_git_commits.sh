#!/usr/bin/env bash
set -e

git init
git add settings.gradle.kts build.gradle.kts gradle.properties gradle/ app/build.gradle.kts app/proguard-rules.pro app/src/main/res/ app/src/main/AndroidManifest.xml
git commit -m "chore: configurar proyecto Android base y dependencias Firebase/Compose"

git add app/src/main/java/com/itq/fasteat/FastEatModels.kt app/src/main/java/com/itq/fasteat/FastEatRepository.kt
git commit -m "feat: agregar modelos de datos y repositorio en tiempo real con Firestore y Storage"

git add app/src/main/java/com/itq/fasteat/CampusGeofenceHelper.kt app/src/main/java/com/itq/fasteat/FastEatMessagingService.kt
git commit -m "feat: implementar geofencing GPS (<3 km) y servicio de notificaciones FCM"

git add app/src/main/java/com/itq/fasteat/FastEatViewModel.kt app/src/main/java/com/itq/fasteat/MainActivity.kt
git commit -m "feat: construir vistas de Cliente y Cafeteria en Jetpack Compose"

git add app/src/test/ app/src/androidTest/
git commit -m "test: agregar pruebas unitarias JUnit 4 y pruebas de interfaz"

git add README.md apk/README.md ENTREGA_CLASSROOM.txt init_git_commits.sh
git commit -m "docs: agregar README tecnico con 7 secciones y guias de entrega"

echo "Listo. Agrega apk/app-debug.apk y tus capturas, haz el commit final y publica en GitHub."
