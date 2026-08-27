# 🏦 Banco Costeño (HomeBank2) - v1.4

![Android](https://img.shields.io/badge/Platform-Android-green.svg)
![Kotlin](https://img.shields.io/badge/Language-Kotlin-purple.svg)
![Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-blue.svg)
![Material3](https://img.shields.io/badge/Design-Material%203-amber.svg)
![Version](https://img.shields.io/badge/Version-1.4-brightgreen.svg)

**Banco Costeño (HomeBank2)** es una aplicación móvil nativa para Android moderna, fluida y potente, diseñada para la gestión de finanzas personales con compatibilidad total nativa para archivos `.xhb` del ecosistema **HomeBank**.

---

## ✨ Características Principales

### 📊 1. Gestión Completa de Cuentas y Movimientos
- **Múltiples Cuentas**: Visualización y administración de saldo total, liquidado y conciliado por cuenta o de forma global.
- **Sistema Avanzado de Filtro de Transacciones (8 Criterios)**:
  - Filtrado por Fecha (intervalos predefinidos o personalizados).
  - Tipo de Movimiento (Gastos, Ingresos, Transferencias).
  - Estado (Ninguno/Vacío, Liquidado, Conciliado).
  - Beneficiarios, Categorías (con árbol jerárquico), Etiquetas, Rangos de Importe y Búsqueda por Texto.
  - Opción de incluir/excluir por cada criterio e inclusión de transacciones con *Recordar*.
- **Herencia y Edición Rápida**: Duplica transacciones existentes actualizando automáticamente la fecha al día de hoy (*Heredar*) o edítalas directamente desde cualquier pestaña.

### 📈 2. Gráficos Interactivos e Informes Financieros
- **Gráfico Total**: Gráficos circulares dinámicos agrupables por Categoría, Beneficiario o Cuenta, con selección de intervalo temporal (Hoy, Ayer, Esta Semana, Esta Quincena, Este Mes, Trimestre, Semestre, Año, etc.) y opción de toggle para *🔔 Incluir Recordar*.
- **Saldo Actual e Informe Avanzado**: Desglose detallado con soporte para drill-down en categorías y subcategorías.

### 🔔 3. Notificaciones en Segundo Plano y Transacciones Programadas
- **Alertas de Vencimiento de Programadas**: Notificaciones automáticas para transacciones vencidas (*¡ATENCIÓN! Programada Pendiente*) y recordatorios con 1 día de anticipación (*Próximo Vencimiento*).
- **Frecuencia Configurable**: Envío programado inteligente mediante `WorkManager` a horas específicas (6:00 AM, 12:00 PM, 6:00 PM) respetando batería y permisos `POST_NOTIFICATIONS` de Android 13+.
- **Insignia de Alertas**: Indicador numérico visual en la pestaña *Programadas* que muestra el conteo exacto de programadas atrasadas.

### 💾 4. Autoguardado e Integración SAF (Storage Access Framework)
- Compatibilidad directa con archivos XML nativos de HomeBank (`.xhb`).
- Sistema de **Autoguardado** configurable (al registrar transacción, cada 1 min o 5 min).
- Opción de refresco manual **"Actualizar"** en el menú lateral con overlay de carga.

### 🌐 5. Internacionalización y Tema Visual
- Soporte multilingüe completo en **Español** e **Inglés**.
- Interfaz moderna en **Jetpack Compose** con soporte automático para modo claro y oscuro (*Dark Mode*).

---

## 🛠️ Arquitectura y Tecnologías

El proyecto sigue los principios de **Clean Architecture** y patrón **MVVM/Unidirectional Data Flow**:

- **Lenguaje**: Kotlin 2.0+
- **UI Framework**: Jetpack Compose con Material Design 3
- **Concurrencia**: Kotlin Coroutines & `StateFlow` / `SharedFlow`
- **Persistencia de Preferencias**: Jetpack DataStore Preferences
- **Tareas en Segundo Plano**: AndroidX WorkManager 2.9.0
- **Manejo de Archivos**: Storage Access Framework (SAF) & XmlPullParser / XmlSerializer
- **Pruebas**: JUnit 4 & AndroidX Test

---

## 📂 Estructura del Proyecto

```plaintext
com.iamvitaljt.bancosteno/
├── data/
│   ├── local/
│   │   ├── preferences/       # DataStore para ajustes (Autoguardado, Notificaciones, etc.)
│   │   ├── saf/               # Manejador SAF para lectura y escritura de archivos .xhb
│   │   └── xml/               # Parsers y Serializadores XML de HomeBank
│   ├── model/                 # Modelos de datos (Account, Category, Payee, Transaction, Scheduled)
│   └── repository/            # Repositorio principal de datos (HomeBankRepository)
├── domain/
│   ├── model/                 # Estados de filtros y criterios de búsqueda
│   ├── usecase/               # Casos de uso (RataDieConverter, EvaluateScheduledNotificationsUseCase)
│   └── util/                  # Formateadores (CurrencyFormatter, LocaleHelper)
├── worker/                    # Worker y Scheduler de WorkManager para Notificaciones
└── ui/
    ├── components/            # Componentes reutilizables (DatePicker, Loading, Badges)
    ├── dashboard/             # Pantalla principal y pestañas (Accounts, TotalChart, Scheduled, etc.)
    │   ├── tabs/
    │   └── transaction/       # Modal de creación y edición de transacciones
    ├── modals/                # Modales de gestión (Categorías, Beneficiarios, Cuentas)
    ├── navigation/            # Barra superior y NavDrawer lateral
    ├── notification/          # NotificationHelper y canales de alerta
    └── preferences/           # Modal de Preferencias del Sistema
```

---

## 🚀 Compilación e Instalación

### Requisitos Previos
- **Android Studio**: Ladybug / 2024.2.1 o superior
- **JDK**: Java 17+
- **Android SDK**: Min SDK 26 (Android 8.0), Target SDK 35 (Android 15)

### Pasos para Compilar

1. **Clonar el repositorio**:
   ```bash
   git clone https://github.com/iamvitaljt/Bancosteno.git
   cd Bancosteno
   ```

2. **Compilar las pruebas unitarias**:
   ```bash
   ./gradlew test
   ```

3. **Generar e instalar el APK de depuración en un dispositivo conectado**:
   ```bash
   ./gradlew installDebug
   ```

---

## 📄 Licencia

Este proyecto se distribuye bajo la licencia MIT. Consulta el archivo `LICENSE` para más detalles.
