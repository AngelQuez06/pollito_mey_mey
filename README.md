# Pollito Mey Mey — Restaurant Self-Service & Operations System

A desktop **Client–Server** application built in **Java 17** for **Pollito Mey Mey**, a local restaurant and rotisserie chicken shop. It combines a self-service ordering kiosk, a real-time kitchen monitor, and an administrative sales dashboard, all connected over TCP sockets and backed by an embedded **SQLite** database.

---

## Purpose & Who It Helps

Small and medium local restaurants often deal with long waiting lines, order mistakes between the counter and the kitchen, and a lack of sales tracking. This system solves those problems by providing:

- **For customers**: A guided, 4-step self-service kiosk (`KioscoView`) to browse the menu with photos, customize dishes, get a digital/`.txt` receipt, and track their order status in real time with a live countdown.
- **For kitchen staff**: A passive real-time monitor (`CocinaView`) displaying incoming orders across `Pendiente`, `En preparación`, and `Entregado` with an audio alert when an order is ready.
- **For managers**: An auto-refreshing analytics dashboard (`AdminView`) showing total orders, total revenue, orders by status, top 5 best-selling products, and recent transactions.
- **Offline reliability**: Because everything runs locally on SQLite and LAN/localhost sockets, the restaurant can operate without depending on internet access or cloud servers.

### UN Sustainable Development Goal (SDG)

This project aligns with **SDG 9: Industry, Innovation and Infrastructure**, specifically promoting practical digital innovation and technological infrastructure for local small businesses.

---

## Tech Stack

- **Language**: Java 17
- **Build & Testing**: Maven, JUnit 5 (`junit-jupiter`)
- **UI**: Java Swing + [FlatLaf 3.7.1](https://www.formdev.com/flatlaf/) (`FlatDarkLaf`)
- **Database**: SQLite (`sqlite-jdbc` 3.53.0.0)
- **Networking**: Java TCP/IP `ServerSocket` & `Socket` (port `40103`) with object serialization and multithreading

---

## Project Structure

```text
src/main/java/codigo/ProyectoFinal/
├── AppLauncher.java              # Optional single-click launcher for demos
├── controller/
│   ├── AdminController.java      # Async socket requests for AdminView
│   └── KioscoController.java     # Socket client, auto-reconnect, .txt ticket generator
├── dao/
│   └── ConexionDB.java           # SQLite Singleton DAO & transactions
├── model/
│   ├── Producto.java             # Menu item entity (Strategy context)
│   ├── DetalleOrden.java         # Order line item (product + quantity)
│   ├── Orden.java                # Order aggregate (State context)
│   ├── decorator/                # ProductoExtra, ExtraQueso, AgrandarCombo
│   ├── state/                    # Estado, EstadoPendiente, EstadoEnPreparacion, EstadoEntregado
│   └── strategy/                 # Descuento, PrecioNormal, DescuentoEstudiante
├── server/
│   ├── MainServer.java           # TCP ServerSocket listener (port 40103)
│   └── MeseroServer.java         # Multithreaded client handler (Runnable)
├── service/
│   ├── RestauranteService.java   # Facade + Observer broadcaster + kitchen timer
│   └── ReporteService.java       # Sales summary helper
└── view/
    ├── KioscoView.java           # 4-step self-service kiosk UI
    ├── CocinaView.java           # 3-column real-time kitchen display
    ├── AdminView.java            # Auto-refreshing management dashboard
    └── ImageManager.java         # ImageIO loader, cache & thumbnail scaler
```

---

## Design Patterns Implemented

| Pattern | Where | Role |
| :--- | :--- | :--- |
| **MVC** | `view/` + `controller/` + `model/` | Separates UI rendering, network/business orchestration, and domain entities. |
| **Singleton** | `ConexionDB` | Guarantees a single DAO instance managing SQLite connections safely. |
| **Facade** | `RestauranteService` | Unifies database access, menu caching, kitchen simulation, and monitor notifications behind one interface. |
| **Decorator** | `ProductoExtra`, `ExtraQueso`, `AgrandarCombo` | Dynamically adds extras (`+$15` cheese, `+$25` upsize) and updates item names without modifying `Producto` or SQLite. |
| **Strategy** | `Descuento`, `PrecioNormal`, `DescuentoEstudiante` | Swaps pricing rules at runtime (standard price vs. 15% student discount). |
| **State** | `Estado`, `EstadoPendiente`, `EstadoEnPreparacion`, `EstadoEntregado` | Controls valid order lifecycle transitions (`Pendiente` → `En preparación` → `Entregado`). |
| **Observer (over Sockets)** | `RestauranteService` + `CocinaView` | Pushes real-time order updates (`PENDIENTE`, `PREPARANDO`, `LISTO`) to all connected kitchen monitors. |

---

## System Flow

1. **Startup**: `MainServer` loads the 18 menu items from `restaurante.db` (`Productos` table) and listens on port `40103`.
2. **Ordering (`KioscoView`)**: The customer browses categories, customizes items (quantity, student discount, extras), edits their cart, and confirms payment.
3. **Persistence (`ConexionDB`)**: `RestauranteService` saves the order in SQLite using an atomic transaction (`Ordenes` + `Detalle_Orden`), assigns a sequential folio (`#1`, `#2`, ...), and `KioscoController` generates a local receipt in `tickets/`.
4. **Kitchen Lifecycle (`RestauranteService` + `CocinaView`)**:
   - The order starts as **`Pendiente`** (`5s` countdown).
   - Automatically moves to **`En preparación`** (`15s` countdown) and notifies `CocinaView`.
   - Automatically moves to **`Entregado`**, updates SQLite, notifies `CocinaView` with a beep, and updates `KioscoView` Step 4.
5. **Analytics (`AdminView`)**: Polls the server every 5 seconds in the background to display updated revenue, order counts by status, top 5 products, and the latest 10 orders.

---

## How to Run

### Option 1: Single-Click Demo (`AppLauncher`)
Run `codigo.ProyectoFinal.AppLauncher` from your IDE. It starts `MainServer` in the background and opens `CocinaView`, `AdminView`, and `KioscoView` connected over localhost sockets.

### Option 2: Distributed Startup (Separate Terminals)
Run the classes in this order:
1. `codigo.ProyectoFinal.server.MainServer`
2. `codigo.ProyectoFinal.view.CocinaView`
3. `codigo.ProyectoFinal.view.KioscoView`
4. `codigo.ProyectoFinal.view.AdminView`

### Running Unit Tests
```bash
mvn test
```

---

## Screenshots & Demo

### Self-Service Kiosk (`KioscoView`)
| Menu & Categories | Customization (Strategy + Decorator) |
| :---: | :---: |
| ![Kiosk Menu](docs/screenshots/01_kiosco_menu.png) | ![Dish Customization](docs/screenshots/02_kiosco_personalizar.png) |

| Real-Time Order Tracking (`State`) | Order Ready |
| :---: | :---: |
| ![In Preparation](docs/screenshots/05_kiosco_en_preparacion.png) | ![Delivered](docs/screenshots/06_kiosco_entregado.png) |

### Kitchen Monitor (`CocinaView`) & Sales Dashboard (`AdminView`)
| Kitchen Monitor (`Observer`) | Management Dashboard |
| :---: | :---: |
| ![Kitchen Monitor](docs/screenshots/09_cocina_monitor.png) | ![Admin Dashboard](docs/screenshots/10_admin_dashboard.png) |

- **Full Demo Video**: [Watch Demo (`demo_pollito_mey_mey.mp4`)](docs/video/demo_pollito_mey_mey.mp4)

---

## Database Note

The included `restaurante.db` comes pre-populated with the 18 menu items in `Productos`, while `Ordenes` and `Detalle_Orden` are empty with `AUTOINCREMENT` counters reset so your first order starts at folio `#1`.

## Current Limitations & Future Work

- **Order Detail Persistence**: `Detalle_Orden` currently stores the base product ID and quantity; future versions can add columns for unit price paid, applied discounts, and extras (`ExtraQueso`, `AgrandarCombo`) for full item-level auditing.
- **In-Memory Kitchen Timer**: Order progression (`Pendiente` → `En preparación` → `Entregado`) runs in background threads; if `MainServer` restarts mid-order, active timers are not automatically resumed.
- **Cumulative Sales Summary**: `generarCorteDeCaja()` reports total historical orders and revenue; adding a date filter would support daily cash-register closing reports.
- **Network Scope**: TCP communication uses Java object serialization without TLS or deserialization filters, so it is intended for trusted local or LAN environments.

---

## Authors & Context

Developed as the final project for the **Object-Oriented Programming** course (Faculty of Engineering, Universidad La Salle México):

- **Angel Santiago Quezada Tapia** ([@AngelQuez06](https://github.com/AngelQuez06))
- **Luis Gabriel Buendía Cortés**
