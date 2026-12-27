# SPEC: CosteVital (Android MVP)

## 1. Objetivo y restricciones
Construye el MVP de **CosteVital**, una app Android *local-first* para traducir compras y suscripciones a horas de trabajo, coste de oportunidad y ahorro evitado.
- **PROHIBIDO:** backend, autenticación, cuentas de usuario, analítica invasiva, AdMob/banners.
- **Idioma:** español por defecto, strings extraídos a `strings.xml` listos para i18n.
- **Persistencia:** 100% local con Room (entidades) y DataStore Preferences (ajustes).

## 2. Stack técnico
- Kotlin, Jetpack Compose, Material 3, Navigation Compose.
- Room + KSP, DataStore, WorkManager, Glance (widget de ahorro anual).
- Google Play Billing Library: un producto `INAPP` (`pro_lifetime`) con verificación local de estado y restauración de compras.

## 3. Modelo de datos (Room)
- `ProfileConfig`: `hourlyNetRate` (Double), `weeklyHours` (Double), `expectedAnnualReturn` (Double, default 0.07), `inflationRate` (Double, default 0.025), `currencySymbol` (String, default "€").
- `PausedItem`: `id`, `title`, `amount`, `mode` (ONE_TIME | MONTHLY | YEARLY), `createdAtEpochMs`, `remindAtEpochMs`, `status` (WAITING | BOUGHT | SAVED), `isProLocked`.
- `SubscriptionItem`: `id`, `name`, `amount`, `billingCycle` (MONTHLY | YEARLY), `active`.
- `SavedEvent`: `id`, `sourceTitle`, `amountSaved`, `savedAtEpochMs`.

## 4. Fórmulas (implementar en un módulo puro `domain/CostCalculator.kt` con tests unitarios)
- `workHours = amount / hourlyNetRate` (si `hourlyNetRate <= 0`, devolver `null` y pedir configurar perfil).
- Pago único a `years` (3, 5, 10, 20): `fv = amount * (1 + r)^years`, y real (ajustado a inflación): `fvReal = amount * ((1 + r) / (1 + i))^years`.
- Suscripción mensual `m` a `years`: `fv = m * (((1 + r/12)^(12*years) - 1) / (r/12))`.
- Amortización (estimación simple): mostrar ahorro de intereses aproximado dado `mortgageRate` y `remainingYears` solo si el usuario lo activa en Pro.

## 5. Pantallas y flujos
1. **Calculadora (Home):** input numérico grande + selector `Único / Mensual / Anual` + tarjetas de horas, futuro (10 años) y equivalencia configurable + botón "Pausar 30 días" + botón "Compartir tarjeta" (renderizar Composable a bitmap y lanzar `Intent.ACTION_SEND`).
2. **En pausa & Suscripciones:** pestañas o secciones con cuenta atrás, acciones `Comprado` / `Ahorrado` (suma a `SavedEvent`), y total anualizado de suscripciones.
3. **Ajustes:** perfil económico + acceso a desbloquear `CosteVital Pro` (`pro_lifetime`).
4. **Paywall:** se dispara al intentar añadir el 4.º `PausedItem` activo, la 4.ª `SubscriptionItem`, exportar CSV o abrir escenarios avanzados (inflación/amortización).

## 6. Reglas de trabajo para el agente
- Trabaja en **fases pequeñas** (Fase 1: modelo + `CostCalculator` + tests; Fase 2: UI Calculadora + Room; Fase 3: WorkManager + Share Card; Fase 4: Billing + Widget).
- Antes de tocar varios archivos, resume el plan en 3 líneas.
- No inventes librerías externas si basta con AndroidX/Compose estándar.
