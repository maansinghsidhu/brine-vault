# BrineVault — Laboratorio de Fermentación, Kimchi y Kombucha

**BrineVault** (`com.northfield.brinevault`) es una aplicación de fermentación offline para Android, programador de ventilación adaptativa de CO2 y registro de seguridad alimentaria `< 4.6 pH` creada con Kotlin, Jetpack Compose, Material 3, Room, WorkManager y Jetpack Glance.

## Características Principales
- **Motor de Salinidad Preciso:** Salmuera por inmersión `(Vegetal + Agua) * %`, salado seco / machacado `Vegetal * %`, corrección de dilución por equilibrio y escalado de proporciones de té, azúcar y té madre para Kombucha 1F/2F.
- **Lienzo Interactivo de Curva de Llenado y Acidificación pH:** Desliza a través de los días de fermentación para inspeccionar el umbral de acidificación `< 4.6 pH`, la zona estable `< 4.2 pH` y la reducción diaria de actividad de CO2.
- **Programador Adaptativo de Ventilación y Widget Jetpack Glance:** Los recordatorios de WorkManager se reducen naturalmente desde los días 1–5 hasta los días 6–21+, con botones interactivos de **Ventilación Hecha** en notificaciones y widget de pantalla de inicio.
- **BrineVault Pro (Google Play Billing v8):** Membresía Pro opcional (`$3.99/mes`, `$24.99/año`, `$49.99` vitalicio) que desbloquea inspección de superficie (kahm vs moho) y tiras de pH con Gemini 2.5 Flash, sincronización multidevice en Firestore Cloud Vault y hojas de seguridad PDF imprimibles.

## Compilar desde el Código Fuente
```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

## Política de Privacidad
Consulta [PRIVACY_POLICY.es.md](PRIVACY_POLICY.es.md) o visita https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#brine-vault.
