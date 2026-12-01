# VerdantPulse (`io.appfactory.verdantpulse`) — Product & Engineering Spec

- **Slug**: `verdant-pulse`
- **Cluster**: Home, Nature & Sensor-Assisted Daily Care
- **Tagline**: Offline houseplant care rhythm, live lux light meter & propagation journal with zero subscriptions.
- **Primary ASO Keyword**: `offline plant watering tracker no ads`
- **Secondary ASO Keywords**: `houseplant care reminder offline`, `plant light meter lux android`, `gardening journal propagation log`, `planta alternative free offline`

## Design Archetype & Visual Identity
Botanical Herbarium & Terracotta Greenhouse — warm unbleached linen (#F7F3EB) / deep greenhouse moss (#0F1914) surfaces, terracotta clay (#C85A32) & chlorophyll sage (#2E7D52) accents, Fraunces/serif editorial headings paired with crisp tabular numerals, organic water-drop completion ripples, and an interactive radial Lux-Meter dial.

## Native Android Superpower
Glance Widget ('Today's Watering Queue' with 1-tap Mark Watered) + Quick Settings Tile ('Quick Lux Meter') + App Shortcuts ('Measure Light', 'Log Watering').

## Core Hardware / Algorithmic Engine
Android TYPE_LIGHT ambient sensor live Lux/FC meter with foot-candle plant zone classifier (Low/Medium/Bright Indirect/Direct), seasonal evapotranspiration watering-cadence calculator (adjusts intervals by winter/summer & pot material), Room DB with species library (120+ bundled houseplants) + photo timeline.

## Free Tier Features (Generous, 100% Offline, Zero Ads)
- Unlimited offline plant inventory with custom pot size, substrate, room tags & seasonal watering/misting reminders
- Real-time Ambient Lux & Foot-Candle Light Meter with instant plant-suitability zones (zero camera upload, zero ads)
- 120+ bundled offline houseplant care cards (light, soil dryness, humidity, pet-safety flags)
- One-tap 'Today's Care Queue' with Glance Home Screen Widget and overdue snooze/reschedule
- JSON backup & restore with zero account requirement

## Pro Tier Features (Local `Free <-> Pro Preview` Toggle via `EntitlementRepository`)
- Propagation & Growth Photo Time-Lapse Studio (side-by-side dated comparison slider & root-stage milestones)
- Smart Fertilizer (NPK) & Repotting Cycle Planner with seasonal dormancy auto-pause
- Multi-Room Microclimate Matrix (link room lux readings + humidity logs to flag mismatched plants automatically)
- Printable Botanical Care Cards & Plant-Sitter PDF/PNG Care Sheet Generator (shareable instructions while traveling)

## Required Maestro E2E Flows
- `.maestro/launch-and-add-plant.yaml`
- `.maestro/lux-meter-and-care-queue.yaml`
- `.maestro/pro-preview-and-care-sheet.yaml`
