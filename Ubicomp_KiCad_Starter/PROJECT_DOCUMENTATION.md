# Wearable Posture Monitor — Complete Project Documentation

**Course:** 2424146 — Ubiquitous Computing, WS 26/27 (KIT / TECO, Prof. Dr. Michael Beigl)
**Project:** Wearable posture and spinal-alignment monitor with haptic feedback
**Hardware:** Seeed Studio XIAO MG24 Sense + ILIAS battery module + custom 50 × 35 mm add-on PCB + PCA9546 I²C multiplexer + 3 external IMUs + coin vibration motor + 3D-printed enclosure
**Student:** `[VORNAME NACHNAME]` — Matriculation number `[MATRIKELNUMMER]`
**Document status:** design freeze / pre-order revision — 19.12.2026
**KiCad project:** `Ubicomp_Starter.kicad_pro` (this folder)

> Replace every `[VORNAME NACHNAME]` and `[MATRIKELNUMMER]` before submitting.
> The same data must appear on the PCB silkscreen, in the file names
> (`[MATRIKELNUMMER]_gerber.zip`, `[MATRIKELNUMMER]_parts.xlsx`) and in the workbook.

---

## 0. One-page summary

| Item | Value |
|---|---|
| Product | Wearable that detects slouching and vibrates to prompt correction |
| Worn at | Hip / waistband (main box), 3 thin sensor nodes on the back |
| Controller | XIAO MG24 Sense (EFR32MG24, Cortex-M33, BLE 5.3, onboard 6-axis IMU) |
| Sensor bus | I²C0 on **D4 (SDA) / D5 (SCL)**, 3.3 V logic, 400 kHz |
| Multiplexer | PCA9546 breakout at **0x70**, 4 channels, mounted on the add-on PCB |
| External sensors | 3 × Adafruit 4503 (LSM6DSOX + LIS3MDL), all at **0x6A**, one per mux channel |
| User input | B3FS-1000P tactile button on **D0** (`INPUT_PULLUP`) = calibration |
| User input 2 | PCM12SMTR side-actuated slide switch on **D3** = monitor on/off (mode) |
| Actuator | 3 V coin vibration motor, low-side N-MOSFET **AO3400A** on **D1** (PWM) |
| Indicator | 0805 LED on **D2** with 470 Ω series resistor |
| Power | Jauch LP402025JU 140 mAh LiPo → ILIAS battery module (67 mA charger, power switch) → XIAO 5V pin → XIAO 1 A 3V3 buck |
| PCB | 50 × 35 mm, 2 layers, 1.6 mm, HASL, 0 DRC, all parts hand-solderable |
| PCB order | JLCPCB, 5 boards, cheapest 2-layer option |
| Enclosure | FDM print, Fusion 360, STEP exported from KiCad for Exercise 7 |

---

## 1. Project goal

### 1.1 The problem

People who study or work at a desk for hours gradually slump: the pelvis rolls back,
the lumbar curve flattens, the shoulders round forward and the head drifts in front of
the body's centre line. Sustained over a session, this static overload is associated
with muscular fatigue and lower/upper back discomfort. The person usually does not
notice the drift, because it happens slowly and there is no feedback channel.

### 1.2 The goal

Build a **standalone, battery-powered, wearable information appliance** (in Don Norman's
sense: one activity, one purpose, unobtrusive) that

1. measures the orientation of the upper body continuously,
2. detects a sustained slouch relative to a personal, calibrated upright posture,
3. gives a **silent haptic reminder** so the user corrects the posture without
   interrupting work or disturbing others,
4. optionally streams posture state and calibration status over **BLE**,
5. runs for hours on a 140 mAh LiPo inside a 3D-printed housing worn on the body.

### 1.3 Success criteria

| # | Criterion | Target |
|---|---|---|
| 1 | Correct slouch detection | ≥ 80 % of induced slouches detected in a self-test |
| 2 | False alarms | < 1 per 10 min of normal desk activity (typing, reaching) |
| 3 | Latency | Alert after 20–30 s of sustained deviation |
| 4 | Runtime | ≥ 3 h per charge, measured |
| 5 | Comfort | Box ≤ 60 × 45 × 20 mm, nodes ≤ 4 mm thick, no sharp edges |
| 6 | Build quality | 0 DRC errors, 0 unconnected pads, board works first try |
| 7 | Course compliance | name + matriculation number on silkscreen, Gerber + BOM + source files uploaded |

---

## 2. System overview

### 2.1 Block diagram

```
                       ┌──────────────────────────────────────────┐
                       │            XIAO MG24 Sense               │
                       │  EFR32MG24, BLE 5.3, 1 A 3V3 buck        │
                       │                                          │
   USB-C ──────────────┤ 5V (VBUS)      D0  ──── BTN1 (calibrate) │
   (charging +         │ GND            D1  ──── Q1 gate (motor)  │
    programming)       │ 3V3            D2  ──── LED + R3         │
                       │                D3  ──── SW1 (mode)       │
   ┌───────────────┐   │                D4  ──── SDA ─┐           │
   │ ILIAS battery │   │                D5  ──── SCL ─┤           │
   │ module        │   │                D13/D14 ── onboard IMU    │
   │ MCP73831      ├───┤ 5V pin (via D2)                  (I²C1)  │
   │ 67 mA charger │   │                                          │
   │ + power switch│   └──────────────────────┬───────────────────┘
   └───────┬───────┘                          │ I²C0 (D4/D5)
           │                                  │
   ┌───────┴───────┐                  ┌───────┴────────┐
   │ LiPo 140 mAh  │                  │ J3 (4 pads)    │
   │ LP402025JU    │                  │ GND 3V3 SDA SCL│
   └───────────────┘                  └───────┬────────┘
                                              │ W1 cable (cut)
                                     ┌────────┴─────────┐
                                     │ PCA9546 @ 0x70   │
                                     │ 4-channel mux    │
                                     └─┬────┬────┬───┬──┘
                                       │    │    │   │
                                      ch0  ch1  ch2 ch3
                                       │    │    │   (spare)
                              ┌────────┴┐ ┌─┴──────┐ ┌┴────────┐
                              │ IMU 0x6A│ │ IMU    │ │ IMU     │
                              │ lower   │ │ middle │ │ upper   │
                              └─────────┘ └────────┘ └─────────┘

   +3V3 ──► C1 10 µF, C2 100 nF ──► motor J4 ──► Q1 drain
   motor return: Q1 source ──► GND,  D2 (1N5819) across J4
```

### 2.2 What is on the custom PCB and what is not

| On the custom add-on PCB | Off-board (purchased modules) |
|---|---|
| XIAO socket rows J1/J2 (2 × 1×07) | XIAO MG24 Sense (plugs in) |
| J3: 4 THT pads for the I²C link to the mux | ILIAS battery module (plugs into J1/J2) |
| 4 × M2 mounting holes + standoffs for the mux board | PCA9546 mux breakout (screwed on, wired to J3) |
| B3FS-1000P calibration button | 3 × IMU breakouts on the back (plugged into mux) |
| PCM12SMTR mode slide switch | LiPo battery, coin motor, cables |
| LED + 470 Ω, AO3400A + 100 Ω + 10 kΩ + 1N5819 | Enclosure, battery wires |
| C1 10 µF + C2 100 nF on +3V3 | |

**Explicitly NOT on the PCB** (course rules and design decision):

- **No battery connector and no battery charging circuit.** The XIAO BAT pads stay
  unconnected (starter readme: *"Do NOT connect anything to the XIAO BAT pads"*).
  The ILIAS battery module does the charging at a battery-safe 67 mA and carries the
  power switch. This avoids the XIAO's fixed 200 mA charger, which exceeds the
  1 C = 150 mA limit of the 140 mAh cell.
- **No second power switch.** The ILIAS module has SW1 (CHS-01TA) on the USB-C edge.
  The PCM12SMTR is only a signal/mode switch, never in the battery or motor path.
- **No 5 V parts.** Everything runs from +3V3.

### 2.3 Physical stack (bottom to top)

```
   enclosure lid
   ┌──────────────────────────────────┐
   │ XIAO MG24 Sense                  │  ← USB-C to the enclosure side
   ├──────────────────────────────────┤
   │ ILIAS battery module (vB variant)│  ← 17.8 × 21 mm, XIAO-sized,
   │                                  │     plugs onto the XIAO pins
   ├──────────────────────────────────┤
   │ 2 × 1×07 female sockets (J1/J2)  │
   │ CUSTOM PCB 50 × 35 mm            │  ← this board
   └──────────────────────────────────┘
   enclosure base / battery compartment
```

The XIAO's 14 pins pass **through** the ILIAS module (its J1/J2 are the same nets) and
end in the female sockets of the custom PCB. All 14 signals therefore reach the custom
board; the module only taps 5V, GND and (optionally) D2.

**Use the `PCB_vB_below_XIAO` variant** of the ILIAS module: components face down,
GND plane faces the XIAO, and its pin headers point into the custom board's sockets.

---

## 3. How the project works

### 3.1 Sensing principle

Gravity gives every accelerometer a constant 1 g reference vector. When the torso tilts,
the measured gravity vector rotates in the sensor frame. Three IMUs along the spine let
the firmware compare *relative* angles between lower, middle and upper back, which is a
much better proxy for spinal curvature than a single sensor and also detects a twisted
or sideways-leaning posture.

- 6-axis IMUs (accel + gyro) measure **pitch and roll** relative to gravity accurately.
- Yaw (rotation about the vertical axis, i.e. a horizontal twist) is **not** observable
  without a magnetometer. This limitation is documented and accepted.
- The LSM6DSOX additionally has a magnetometer on the same breakout (LIS3MDL), which is
  available if yaw is needed later.

### 3.2 Signal-processing pipeline (firmware)

```
 every 20 ms (50 Hz):
   for ch in 0..2:
       select mux channel ch
       read accel (ax, ay, az) from IMU at 0x6A
   read onboard IMU (D13/D14, I²C1)

   EMA low-pass:  g = (1-α)·g + α·a          α ≈ 0.1  → ~1.6 Hz cut-off

   tilt:          θ_i = acos( (g_i · g0_i) / (|g_i|·|g0_i|) ) · 180/π

   activity:      |a| deviation from 1 g  → walking / standing up

   if θ_upper > 18° and not walking:
       slouch_timer += 20 ms
   else:
       slouch_timer = 0

   if slouch_timer > 25 s:
       vibrate(300 ms);  slouch_timer = 0;  cooldown 30 s
```

1. **3D baseline calibration.** On a button press in an upright posture, average the
   accelerometer for ~1 s per sensor and store `g0` for each IMU:
   `g0 = (ax0, ay0, az0)`. The vector formulation means the mounting tilt of each node
   does not matter — only the *change* from the calibrated pose counts.
2. **Low-pass filtering.** An exponential moving average removes typing vibration and
   short micro-movements. Optional second stage: a 0.5 s median filter on θ.
3. **3D angular deviation.** The dot product gives the total tilt angle between the live
   and the calibrated gravity vector:
   `θ = arccos( (g·g0) / (|g|·|g0|) ) · 180/π`. Threshold **18°** (range 15–20°).
4. **Sustained timer + activity filter.** The timer only runs while θ > 18°; straightening
   up resets it. If `| |a| − 1 g |` shows walking spikes, alerts pause automatically.

### 3.3 Feedback

- **Slouch event:** 300 ms vibration, then a 30 s cooldown, so the reminder is felt but
  not annoying.
- **Calibration confirmation:** one short buzz when the new baseline is stored.
- **Re-attachment check:** after power-on (or a long button press) the firmware compares
  each node's live tilt with the stored baseline and buzzes once when all nodes are
  within ±3°. This solves the "sensors were put back on a different shirt" problem.
- **Low battery (optional):** double buzz. Requires the optional battery-sense divider
  on the ILIAS module — see §9.

### 3.4 BLE

The XIAO advertises a custom service with:

| Characteristic | Content |
|---|---|
| Posture state | upright / slouching / walking / calibrating |
| Tilt angles | θ_lower, θ_middle, θ_upper (0.1° resolution) |
| Calibration status | valid / invalid + timestamp |
| Device status | battery (if measured), firmware version |

A phone/PC app is optional for the course; the device must work standalone.

### 3.5 Power and runtime

| Consumer | Typical current |
|---|---|
| XIAO MG24, BLE advertising/connected, IMU polling | 20–30 mA |
| PCA9546 | < 0.1 mA |
| 3 × IMU breakout (regulator + level shifter quiescent) | ~1.5 mA total |
| LED (470 Ω) | ~2.8 mA when on |
| Coin motor (3 V, ~10 mm) | 60–100 mA, only in 300 ms bursts |
| **Average** | **~25–35 mA** |

Runtime estimate: 140 mAh / 30 mA ≈ **4.5 h** (measure it; the number goes into the
workbook). Charging at 67 mA takes ~2.5 h.

Because the motor is fed from **+3V3** (the XIAO's 1 A TPS628438 buck), it also works
while USB is plugged in. It never loads the battery directly.

---

## 4. Hardware

### 4.1 XIAO MG24 Sense

| Property | Value |
|---|---|
| SoC | Silicon Labs EFR32MG24, Cortex-M33 @ 78 MHz |
| Memory | 256 KB RAM, 1536 KB + 4 MB flash |
| Radio | BLE 5.3 |
| Onboard sensors | LSM6DS3TR-C 6-axis IMU, analog MEMS microphone |
| Onboard IMU bus | **I²C1 = PB02/PB03 = D13/D14**, powered by PD05 — separate from I²C0 |
| 3V3 rail | TPS628438 buck, **1 A** |
| Battery charging | fixed **200 mA** on the BAT pads — *not used* (too high for the cell) |
| Footprint | 21 × 17.8 mm, 2 × 7 pins, 2.54 mm pitch, rows 15.24 mm apart |
| USB-C | must stay free and reachable in the enclosure |

**Pin map used in this project** (starter schematic labels):

| XIAO pin | Header pin | Net | Function |
|---|---|---|---|
| D0 / A0 | J1-1 | `D0_A0` | calibration button, `INPUT_PULLUP` |
| D1 / A1 | J1-2 | `D1_A1` | MOSFET gate, PWM |
| D2 / A2 | J1-3 | `D2_A2` | LED (and optional battery sense on the ILIAS module) |
| D3 / A3 | J1-4 | `D3_A3` | mode slide switch, `INPUT_PULLUP` |
| D4 | J1-5 | `D4_SDA` | I²C0 SDA |
| D5 | J1-6 | `D5_SCL` | I²C0 SCL |
| D6 / TX | J1-7 | `D6_TX` | free (debug UART) |
| 5V / VBUS | J2-1 | `VBUS` | battery module output / USB 5 V — unused on this PCB |
| GND | J2-2 | `GND` | ground |
| 3V3 | J2-3 | `+3V3` | system supply |
| D10 / MOSI | J2-4 | `D10_MOSI` | free |
| D9 / MISO | J2-5 | `D9_MISO` | free |
| D8 / SCK | J2-6 | `D8_SCK` | free |
| D7 / RX | J2-7 | `D7_RX` | free (debug UART) |
| D13 / D14 | — | onboard | LSM6DS3TR-C on I²C1, not on the header |

### 4.2 ILIAS battery module

Two ready-made 17.8 × 21 mm boards are provided on ILIAS. **This project uses
`Ubicomp_Battery_Module`, variant vB.** It is *not* re-drawn on the custom PCB — it is a
separate board in the stack.

| Part | Function |
|---|---|
| U1 MCP73831-2 | LiPo charger, 4.20 V end-of-charge, **I = 1000 V / 15 kΩ = 67 mA** |
| R1 15 kΩ | charge-current programming |
| R2 1 kΩ + D1 LED | charge indicator |
| C1, C2 4.7 µF | charger in/out |
| SW1 CHS-01TA | power switch at the USB-C edge (charger stays connected before the switch, so it charges when off) |
| D2 1N5819HW | battery → XIAO 5V pin; blocks USB back-feed |
| R3, R4 470 kΩ | **optional** battery divider → A2 (D2); leave unpopulated in this project |
| J1, J2 1×07 | XIAO pin rows (pass-through) |
| J3 2 pads | battery wires, **square = BAT+ (red)** |

Consequences for the custom PCB:

- **D2 is used for the LED** → do **not** populate R3/R4 on the battery module.
- The module's 5V pin is the XIAO's VBUS net; the custom board leaves it unconnected.
- The module has no I²C, so D4/D5 pass through untouched.

### 4.3 PCA9546 I²C multiplexer board

| Property | Value |
|---|---|
| Function | 1 → 4 I²C switch, needed because all 3 IMUs share address 0x6A |
| Board size | **25.4 × 20.32 mm** |
| Mounting holes | 4 × M2, pattern **20.32 × 15.24 mm**, 2.54 mm from each edge |
| I²C address | **0x70** (fixed) |
| Pull-ups | 10 kΩ on the controller side — **no extra pull-ups on the custom PCB** |
| Supply | 3.3 V from the XIAO, `V+` jumper in default position |
| Connectors | 1 × STEMMA QT controller port + 4 × STEMMA QT channel ports + 1 × 6 header (unused) |
| Channel select | write one byte, bit *n* = 1 enables channel *n* |

Orientation on the custom PCB (Option B, decided):

- top-right corner of the 50 × 35 mm board,
- **controller port faces the XIAO / J3** (left edge of the mux board),
- channel ports 0/1 on the bottom edge, 2/3 on the top edge,
- the 1×6 header stays unused and points away from the XIAO,
- mounted on **4 × M2 standoffs (8 mm)** so cables can leave under the board.

### 4.4 External IMU breakouts

| Property | Value |
|---|---|
| Board | Adafruit 4503, LSM6DSOX + LIS3MDL, 9 DoF |
| Supply | 3.3 V (onboard regulator + level shifters), ~0.5 mA each |
| I²C address | **0x6A** (0x6B with the AD0 jumper) — all three left at 0x6A |
| Interface | STEMMA QT (JST-SH, 4 pin) or solder pads |
| Placement | lower, middle, upper back, on thin flexible 4-wire cables |
| Encapsulation | heat-shrink / silicone, 1–2 cm strain relief at the wire exit |

Because all three are at 0x6A, they **must** sit behind the mux. The XIAO's onboard
LSM6DS3TR-C is also at 0x6A but on **I²C1 (D13/D14)**, so there is no bus conflict.

### 4.5 Haptic motor and driver

| Part | Value | Note |
|---|---|---|
| Motor | 3 V coin ERM, ~10 mm | 60–100 mA |
| Q1 | **AO3400A** (SOT-23) | logic-level N-MOSFET, Rds(on) ≈ 30 mΩ at Vgs = 3.3 V |
| R1 | 100 Ω (0805) | gate series resistor |
| R2 | 10 kΩ (0805) | gate pull-down → motor off during boot |
| D2 | **1N5819HW** (SOD-123) | flyback, cathode to +3V3 / motor+, anode to drain |

Wiring: `+3V3 → J4-1 (motor+) → motor → J4-2 (motor−) → Q1 drain`; `Q1 source → GND`;
`D1 pin → R1 → Q1 gate`, `Q1 gate → R2 → GND`.

> The original plan used a 2N7000 / 2N7002 with a 1N4148. At Vgs = 3.3 V the 2N7000 is
> not specified for Rds(on) and the 1N4148 is only rated 200 mA — both are marginal for
> a 100 mA inductive load. **AO3400A + 1N5819HW is the recommended pair.** If only the
> 2N7000 is available, it will most likely work, but the FET may get warm and the
> flyback diode must be a 1N5819 (or similar ≥ 500 mA Schottky).

### 4.6 Switches

| Ref | Part | Type | Connection | Mechanical |
|---|---|---|---|---|
| BTN1 | **B3FS-1000P** | 6 × 6 × 3.1 mm top-actuated tactile, SPST-NO | D0 → GND, `INPUT_PULLUP` | Ø3 mm plunger, needs a lid hole + printed cap |
| SW1 | **PCM12SMTR** | 6.7 × 2.6 × 1.4 mm **side-actuated** slide switch | D3 → GND, `INPUT_PULLUP` | must sit on a board edge, slot in the enclosure wall |

Both are signal switches only (a few mA). **Never** route battery or motor current
through them.

`SW1` function: hardware "monitoring enable / mode" — the firmware can use it to pause
alerts (e.g. during a lecture) without touching the phone. If a mode switch is not
wanted, leave SW1 unpopulated; the board and firmware still work (D3 reads high).

### 4.7 Enclosure (Exercise 7)

- FDM print (Bambu Lab at TECO), wall ≥ 1.6 mm, fillets for body contact.
- Cut-outs: USB-C, SW1 slot, BTN1 plunger + cap, strain-relieved cable exit for the
  4-wire sensor bus.
- Battery compartment: **25 × 20 × 4 mm** (the `LP402025JU` part number decodes to
  4.0 mm × 20 mm × 25 mm; the "27 × 22 × 4 mm" in the exercise slides is a rough
  estimate).
- Belt clip / strap loops; embossed matriculation number.
- Import the KiCad **STEP** export to check the stack and the USB-C position.

---

## 5. Custom PCB design

### 5.1 Requirements and constraints

| # | Requirement | Value / rule |
|---|---|---|
| 1 | Outline | **50 × 35 mm**, rectangle, 2 layers |
| 2 | Track width | ≥ 0.25 mm (signals), ≥ 0.5 mm (power: +3V3, GND, motor) |
| 3 | Clearance | ≥ 0.2 mm |
| 4 | Vias | 0.6 mm diameter / 0.3 mm drill |
| 5 | Copper to board edge | ≥ 0.3 mm |
| 6 | Silkscreen | text ≥ 1.0 mm high, 0.15 mm stroke, not on pads |
| 7 | Parts | THT or SMD **0805 and larger**; all hand-solderable |
| 8 | DRC | **0 errors, 0 unconnected pads** |
| 9 | XIAO | pin rows exactly as the official footprint; **USB-C stays free** |
| 10 | Antenna | no copper/tracks/vias/parts in the XIAO antenna keep-out |
| 11 | Silkscreen ID | **name + matriculation number** |
| 12 | Power | 3.3 V only, no 5 V parts |
| 13 | Battery | **no** battery connector, **no** charger, **no** BAT-pad connection |
| 14 | I²C | D4/D5, pull-ups provided by the mux board |
| 15 | Addresses | no conflict: mux 0x70, IMUs 0x6A behind the mux, onboard IMU on I²C1 |
| 16 | Motor | transistor + flyback diode, never directly from a GPIO |

The complete rule set is in `Ubicomp_Starter.kicad_dru` (identical to `JLCPCB.kicad_dru`).

### 5.2 Board outline and coordinate system

All coordinates below are in the **starter project coordinate system** (mm), so they can
be typed directly into KiCad. The USB-C / XIAO top edge is at **y = 100**, +x points
right, +y points down.

| Element | Coordinates |
|---|---|
| Board outline | (100, 100) → (150, 135) = **50 × 35 mm** |
| XIAO body | x 101.0 … 118.8, y 100.0 … 121.0 |
| J1 (left row, D0…D6) | x = 102.28, y = 102.88 … 118.12, pin 1 at y = 102.88 |
| J2 (right row) | x = 117.52, y = 102.88 … 118.12 (5V, GND, 3V3, D10, D9, D8, D7) |
| XIAO antenna keep-out | x 103.4 … 116.4, y 117.4 … 121.0 — **no copper on F.Cu or B.Cu** |
| Mux board outline | x 122.0 … 147.4, y 101.0 … 121.32 |
| Mux mounting holes | (124.54, 103.54), (144.86, 103.54), (124.54, 118.78), (144.86, 118.78) |

The 40 × 30 mm starter outline is extended by 10 mm to the right and 5 mm at the bottom;
the XIAO position and the antenna keep-out are unchanged.

### 5.3 Placement map (top side, F.Cu)

| Ref | Part | x (mm) | y (mm) | Rot | Note |
|---|---|---|---|---|---|
| J1 | 1×07 female header | 102.28 | 102.88 | 0° | D0 … D6, pin 1 = D0 |
| J2 | 1×07 female header | 117.52 | 102.88 | 0° | 5V, GND, 3V3, D10 … D7 |
| H1 | M2 clearance hole, 2.2 mm | 124.54 | 103.54 | — | mux standoff, top-left |
| H2 | M2 clearance hole, 2.2 mm | 144.86 | 103.54 | — | top-right |
| H3 | M2 clearance hole, 2.2 mm | 124.54 | 118.78 | — | bottom-left |
| H4 | M2 clearance hole, 2.2 mm | 144.86 | 118.78 | — | bottom-right |
| C1 | 10 µF 0805 | 120.2 | 124.0 | 90° | +3V3 bulk |
| C2 | 100 nF 0805 | 122.7 | 124.0 | 90° | +3V3 HF |
| J3 | 4 THT pads, 2.54 mm | 121.5 / 124.04 / 126.58 / 129.12 | 126.5 | 0° | GND, +3V3, SDA, SCL; pin 1 square |
| BTN1 | B3FS-1000P | 113.5 | 128.0 | 0° | body 6 × 6 mm, plunger up |
| SW1 | PCM12SMTR | 104.5 | 133.7 | 0° | body 132.4 … 135.0, actuator over the bottom edge |
| D1 | LED 0805 | 132.0 | 123.5 | 0° | anode to R3 |
| R3 | 470 Ω 0805 | 135.0 | 123.5 | 0° | LED series resistor |
| Q1 | AO3400A SOT-23 | 133.0 | 129.0 | 0° | motor low-side switch |
| R1 | 100 Ω 0805 | 137.5 | 128.0 | 90° | gate series |
| R2 | 10 kΩ 0805 | 137.5 | 130.5 | 90° | gate pull-down |
| D2 | 1N5819HW SOD-123 | 142.0 | 129.0 | 90° | flyback, cathode to +3V3 |
| J4 | 2 THT pads, 2.54 mm | 146.5 | 127.5 / 130.04 | 0° | motor, pin 1 = +3V3 |

**Why this placement works**

- Everything except the XIAO sits in the 13 mm strip below y = 121.5, so the XIAO body
  and the antenna keep-out stay completely clear.
- The mux board sits above the PCB on 8 mm standoffs; the area underneath (x 122 … 147,
  y 101 … 121) stays free of tall parts.
- SW1 is on the bottom edge → the enclosure only needs a slot in one wall.
- BTN1 is reachable from the top through the lid.
- The motor driver and J4 are at the right edge, far from the XIAO antenna and from the
  IMU cables, to keep motor current away from the sensitive analog front end.

> The positions are the design intent. After `Update PCB from Schematic`, run DRC and
> the 3D check, and nudge by ≤ 1 mm where the courtyard requires it. The mux holes and
> the XIAO rows are the only fixed points.

### 5.4 Mux mounting geometry

The PCA9546 board is **not** soldered down — it is screwed onto four M2 standoffs so it
can be removed for repair.

| Item | Value |
|---|---|
| Mux board | 25.4 × 20.32 mm, 2 layers |
| Hole pattern on the mux board | 20.32 × 15.24 mm, 2.54 mm from each edge |
| Holes on our PCB | 2.2 mm NPTH (M2 clearance), 4.4 mm keep-clear of copper and parts |
| Standoffs | 4 × M2 nylon, **8 mm** long |
| Screws | 4 × M2 × 6 mm, pan head |
| Orientation | controller QT port → left (toward XIAO/J3); ch 0/1 bottom, ch 2/3 top |
| Clearance to XIAO | 3.2 mm horizontal gap; mux is above the XIAO PCB level, no collision |

Check in the 3D view that the QT plug at the controller port clears the XIAO body. If it
does not, the fallback is to solder the four wires directly to the unused 1×6 header on
the controller side of the mux board (no plug body).

### 5.5 Nets and wiring

| Net | From | To | Width |
|---|---|---|---|
| `+3V3` | J2-3 (117.52, 107.96) | C1, C2, J3-2, J4-1 | 0.5 mm |
| `GND` | J2-2, B.Cu plane | all GND pads, C1/C2, J3-1, Q1 source, R2, BTN1, SW1, D1 cathode | 0.5 mm / plane |
| `D0_A0` | J1-1 | BTN1 pin 1 | 0.25 mm |
| `D1_A1` | J1-2 | R1 → Q1 gate | 0.25 mm |
| `D2_A2` | J1-3 | R3 → D1 anode | 0.25 mm |
| `D3_A3` | J1-4 | SW1 pin 1 | 0.25 mm |
| `D4_SDA` | J1-5 | J3-3 | 0.25 mm |
| `D5_SCL` | J1-6 | J3-4 | 0.25 mm |
| `MOTOR_P` | J4-1, D2 cathode | +3V3 | 0.5 mm |
| `MOTOR_N` | J4-2, D2 anode | Q1 drain | 0.5 mm |
| `GATE` | R1 | Q1 gate, R2 | 0.25 mm |

**J3 pinout and wire colours** (the cut end of the W1 STEMMA QT cable):

| J3 pin | Signal | Wire colour (Adafruit cable) |
|---|---|---|
| 1 (square) | GND | **black** |
| 2 | +3V3 | **red** |
| 3 | SDA | **blue** |
| 4 | SCL | **yellow** |

The other end of W1 keeps its QT plug and goes into the mux controller port.

> Check the colours with a multimeter before soldering — Adafruit cable colours are
> consistent, but a continuity check costs 30 seconds and saves a board.

### 5.6 Routing strategy

1. Place the fixed items first: J1, J2, mux holes, J3, then the rest of §5.3.
2. Route signals on **F.Cu**, GND on **B.Cu** (plane) — same layer assignment as the
   starter board.
3. Route `D0`, `D1`, `D2`, `D3` from the left header row down inside the XIAO footprint
   (copper under the XIAO body is allowed; only the antenna window is forbidden), then
   fan out to the bottom strip.
4. Route `D4_SDA` and `D5_SCL` down and across **below y = 121.5** (never through the
   antenna keep-out at y 117.4 … 121.0), then into J3.
5. Route `+3V3` from J2-3 down the right side of the XIAO footprint at 0.5 mm.
6. Keep the motor loop (`J4` → `Q1` → GND) short and wide; the flyback diode sits right
   next to J4.
7. Add stitching vias along the GND plane edges and around the motor driver.
8. Refill zones (`B`), run DRC, fix, repeat until 0 errors / 0 unconnected.

### 5.7 I²C address map

| Device | Address | Bus / channel |
|---|---|---|
| PCA9546 mux | **0x70** | I²C0 (D4/D5) |
| IMU lower back | **0x6A** | mux channel 0 |
| IMU middle back | **0x6A** | mux channel 1 |
| IMU upper back | **0x6A** | mux channel 2 |
| (spare) | 0x6A | mux channel 3 |
| XIAO onboard LSM6DS3TR-C | 0x6A | **I²C1 (D13/D14)** — separate bus |

Sanity check at bring-up: `WHO_AM_I` (register 0x0F) returns **0x6C** for the LSM6DSOX
breakouts and **0x6A** for the XIAO's LSM6DS3TR-C.

### 5.8 Power distribution and decoupling

- The XIAO's 3V3 buck (1 A) is the single 3.3 V source. No second regulator.
- C1 (10 µF, X5R/X7R, ≥ 10 V) buffers motor current bursts; C2 (100 nF) filters HF.
- Both sit within ~10 mm of J3 and the motor loop, on the +3V3 rail.
- The mux board has its own 3.3 V regulator and 10 kΩ pull-ups; the `V+` jumper stays in
  the default position so the channels are powered from the mux's 3.3 V.
- Each IMU breakout has its own regulator and level shifters; no additional parts.

### 5.9 Silkscreen

Minimum text height 1.0 mm, stroke 0.15 mm, never on pads.

| Text | Position (approx.) |
|---|---|
| `[VORNAME NACHNAME] · [MATRIKELNUMMER]` | (130, 133.0) |
| `J3  1 GND  2 3V3  3 SDA  4 SCL` | next to J3, (125.0, 128.3) |
| `MOTOR  + −` | next to J4 |
| `CAL` | next to BTN1 |
| `MODE ON/OFF` | next to SW1 |
| `+3V3` | near C1/C2 |
| `USB-C` + arrow | near the XIAO USB-C edge |
| `M2 MUX` | at each mux hole |
| `50 × 35 mm · Rev 1.0 · 2026-12` | bottom-left corner |

### 5.10 3D check and STEP export

1. Add the XIAO 3D model (Seeed OPL KiCad library) and the ILIAS module model if
   available; check the stack height and the USB-C position.
2. Add simple 3D bodies for the mux board, the battery, the motor and the switch
   actuators (or use the real models from the vendor libraries).
3. Verify: nothing under the mux board, button plunger free, switch actuator over the
   edge, battery fits the compartment, no collision with the enclosure walls.
4. `File → Export → STEP` → `[MATRIKELNUMMER]_pcb.step` for Fusion 360.

---

## 6. Purchases / BOM

### 6.1 PCB bill of materials

| Ref | Value | Footprint (KiCad) | Qty | Supply / interface | Note |
|---|---|---|---|---|---|
| J1 | 1×07 female header | `Connector_PinHeader_2.54mm:PinHeader_1x07_P2.54mm_Vertical` | 1 | — | XIAO left row |
| J2 | 1×07 female header | same | 1 | — | XIAO right row |
| J3 | 4 × THT solder pad | custom, 2.54 mm pitch, 1.0 mm drill | 1 | I²C | link to the mux |
| J4 | 2 × THT solder pad | custom, 2.54 mm pitch, 1.0 mm drill | 1 | motor | pin 1 = +3V3 |
| H1–H4 | M2 clearance hole | 2.2 mm NPTH | 4 | mechanical | mux standoffs |
| BTN1 | B3FS-1000P | `Button_Switch_SMD:SW_SPST_B3FS-1000P` (or hand-made) | 1 | D0 → GND | 6 × 6 × 3.1 mm |
| SW1 | PCM12SMTR | `Button_Switch_SMD:SW_Slide_DPDT_...` (PCM12, side-actuated) | 1 | D3 → GND | 6.7 × 2.6 × 1.4 mm |
| D1 | LED red/green | `LED_SMD:LED_0805_2012Metric` | 1 | D2 | 2 mA |
| R3 | 470 Ω | `Resistor_SMD:R_0805_2012Metric` | 1 | — | LED series |
| Q1 | AO3400A | `Package_TO_SOT_SMD:SOT-23` | 1 | D1 gate | logic-level N-MOSFET |
| R1 | 100 Ω | `Resistor_SMD:R_0805_2012Metric` | 1 | — | gate series |
| R2 | 10 kΩ | `Resistor_SMD:R_0805_2012Metric` | 1 | — | gate pull-down |
| D2 | 1N5819HW | `Diode_SMD:D_SOD-123` | 1 | — | flyback, 1 A / 40 V |
| C1 | 10 µF | `Capacitor_SMD:C_0805_2012Metric` | 1 | +3V3 | X5R/X7R, ≥ 10 V |
| C2 | 100 nF | `Capacitor_SMD:C_0805_2012Metric` | 1 | +3V3 | 16 V |
| — | M2 nylon standoff 8 mm | — | 4 | mechanical | mux mounting |
| — | M2 × 6 mm screw | — | 4 | mechanical | mux mounting |

### 6.2 Modules and purchased parts

| # | Part | Qty | Purpose | Order numbers |
|---|---|---|---|---|
| 1 | Seeed XIAO MG24 Sense | 1 | controller | TECO inventory |
| 2 | ILIAS battery module, `PCB_vB_below_XIAO` | 1 | charger + power switch | TECO / ILIAS |
| 3 | Jauch `LP402025JU` LiPo, 3.7 V, 140 mAh, 20 × 25 × 4 mm | 1 | energy | TECO inventory |
| 4 | Adafruit 4503 IMU breakout (LSM6DSOX + LIS3MDL) | 3 | back sensors | Mouser: ____ / DigiKey: ____ |
| 5 | PCA9546 4-channel STEMMA QT mux breakout | 1 | I²C expansion | Mouser: ____ / DigiKey: ____ |
| 6 | STEMMA QT / Qwiic cable (W1), 4-pin JST-SH | 1 | mux link, cut in half | Mouser: ____ / DigiKey: ____ |
| 7 | STEMMA QT / Qwiic cables for the IMUs (or silicone 4-wire) | 3 | sensor nodes | Mouser: ____ / DigiKey: ____ |
| 8 | 3 V coin vibration motor, ~10 mm | 1 | haptic feedback | Mouser: ____ / DigiKey: ____ |
| 9 | B3FS-1000P tactile switch | 1 | calibration button | Mouser: ____ / DigiKey: ____ |
| 10 | PCM12SMTR slide switch | 1 | mode switch | Mouser: ____ / DigiKey: ____ |
| 11 | AO3400A | 2 (1 spare) | motor switch | Mouser: ____ / DigiKey: ____ |
| 12 | 1N5819HW | 2 | flyback | Mouser: ____ / DigiKey: ____ |
| 13 | Resistors 100 Ω, 470 Ω, 10 kΩ (0805) | 10 each | passives | Mouser: ____ / DigiKey: ____ |
| 14 | Capacitors 10 µF, 100 nF (0805) | 10 each | decoupling | Mouser: ____ / DigiKey: ____ |
| 15 | LED 0805 red | 5 | indicator | Mouser: ____ / DigiKey: ____ |
| 16 | 1×07 female header, 2.54 mm | 2 | XIAO socket | Mouser: ____ / DigiKey: ____ |
| 17 | Silicone wire, 4-core, thin | 1 m | sensor nodes | Mouser: ____ / DigiKey: ____ |
| 18 | Heat-shrink tubing 2–4 mm | 1 set | node encapsulation | Mouser: ____ / DigiKey: ____ |
| 19 | M2 nylon standoffs + screws | 4 + 4 | mux mounting | Mouser: ____ / DigiKey: ____ |

### 6.3 Consumables / tools

Solder wire (0.5 mm), flux, tweezers, side cutters, multimeter, USB power supply
(≥ 65 W USB-C), soldering iron with fine tip, 3D printer access (TECO), IPA, tape.

### 6.4 PCB order

| Parameter | Value |
|---|---|
| Fab | JLCPCB |
| Size | 50 × 35 mm |
| Layers | 2 |
| Thickness | 1.6 mm |
| Copper | 1 oz |
| Surface | HASL |
| Quantity | 5 (minimum) |
| Colour | any (green is cheapest) |
| Files | `[MATRIKELNUMMER]_gerber.zip` |

### 6.5 Before uploading the parts list

- Every part needs **both** a Mouser and a DigiKey number; if one shop is out of stock,
  the other is used.
- Check the ILIAS file `ubicomp-ws2627-bestellen.xlsx` row by row for your matriculation
  number; describe changes **with date and row number**.
- Reuse TECO inventory where possible and answer "still needed?" **with the date**.
- Parts from TECO inventory: write `TECO` instead of the order numbers.
- Footprint in KiCad must match the ordered part (check the datasheet, not the name).

---

## 7. Firmware outline (Arduino / Silicon Labs core)

### 7.1 Pin definitions

```cpp
constexpr uint8_t PIN_BTN  = D0;   // calibration button, INPUT_PULLUP
constexpr uint8_t PIN_MOTOR= D1;   // MOSFET gate, PWM
constexpr uint8_t PIN_LED  = D2;   // status LED
constexpr uint8_t PIN_MODE = D3;   // slide switch, INPUT_PULLUP
// I2C0: D4 = SDA, D5 = SCL (Wire)
// I2C1: D13/D14 = onboard LSM6DS3TR-C (Wire1)
```

### 7.2 Mux access

```cpp
constexpr uint8_t MUX_ADDR = 0x70;
constexpr uint8_t IMU_ADDR = 0x6A;

void selectChannel(uint8_t ch) {          // ch = 0..3
  Wire.beginTransmission(MUX_ADDR);
  Wire.write(uint8_t(1u << ch));          // one-hot channel mask
  Wire.endTransmission();
}
```

### 7.3 Main loop (pseudocode)

```cpp
void setup() {
  Wire.begin();  Wire.setClock(400000);
  Wire1.begin();
  pinMode(PIN_BTN, INPUT_PULLUP);
  pinMode(PIN_MODE, INPUT_PULLUP);
  pinMode(PIN_MOTOR, OUTPUT);
  pinMode(PIN_LED, OUTPUT);
  loadBaselineFromFlash();          // LittleFS / NVS
  initIMUs();                       // WHO_AM_I check on every channel
}

void loop() {
  if (buttonPressed()) calibrate();          // 1 s averaging, store g0
  if (digitalRead(PIN_MODE) == LOW) { delay(50); return; }  // monitoring off

  Vec3 g[3];
  for (uint8_t ch = 0; ch < 3; ch++) {
    selectChannel(ch);
    g[ch] = readAccelEMA();                   // α = 0.1
  }
  Vec3 gOnboard = readAccelEMA(Wire1);

  bool walking = isWalking(gOnboard);
  float tilt = angle(g[2], g0[2]);            // upper back decides

  if (!walking && tilt > 18.0f) slouchMs += 20;
  else                          slouchMs  = 0;

  if (slouchMs > 25000 && millis() - lastBuzz > 30000) {
    vibrate(300);  lastBuzz = millis();  slouchMs = 0;
  }

  updateBLE(tilt, g);
  delay(20);
}
```

### 7.4 Implementation notes

- Use `INPUT_PULLUP` for BTN1 and SW1; debounce 20–30 ms in software.
- Average ~1 s of samples for calibration; require the device to be still.
- Store the baseline in NVS so a power cycle does not force recalibration.
- PWM the motor (`analogWrite`) for intensity; start at 50 %.
- Use `Wire.setClock(400000)`; the mux and the LSM6DSOX both support 400 kHz.
- Check `WHO_AM_I` on every channel at boot and report a missing node over BLE.
- Never block longer than ~50 ms in the main loop, or the BLE stack and the sampling
  cadence suffer.

---

## 8. Build, bring-up and test

### 8.1 Before powering

1. Visual inspection: no solder bridges, no tombstoned 0805s, no pads lifted.
2. Continuity: `+3V3` ↔ `GND` **not** shorted; `VBUS` not connected to `+3V3`.
3. Check J3 pin order with the cable colours (black/red/blue/yellow).
4. Check the mux board orientation and that the standoffs do not touch copper.

### 8.2 First power-up (USB only, no battery)

1. Plug USB into the XIAO. The XIAO LED should come on.
2. Measure +3V3 at C1: 3.3 V ± 0.1 V.
3. I²C scan on `Wire` (D4/D5): expect **0x70**.
4. Select channel 0, scan again: expect **0x6A**; repeat for 1 and 2.
5. Scan `Wire1`: expect **0x6A** (onboard IMU).
6. Press BTN1: firmware stores a baseline and buzzes once.
7. Motor test: 300 ms buzz, measure current (~60–100 mA); no reset of the XIAO.

### 8.3 Battery test

1. Connect the battery to the ILIAS module (square pad = BAT+, red wire).
2. USB unplugged, module switch ON: the XIAO keeps running.
3. USB plugged in: charge current in the red wire ≈ **60–67 mA**, never > 150 mA.
4. Runtime test: log timestamps until the device stops; target ≥ 3 h.
5. **Do not** populate R3/R4 on the battery module (D2 is the LED).

### 8.4 Functional / acceptance test

| Test | Pass criterion |
|---|---|
| Calibration | button press → single buzz, baseline stored |
| Slouch detection | tilt upper back > 18° for 25 s → buzz |
| Straightening up | timer resets, no buzz |
| Walking | alerts paused while walking |
| Mode switch | SW1 off → no alerts, device still runs |
| Re-attachment | all nodes within ±3° → confirmation buzz |
| BLE | posture state and tilt visible on a phone |
| DRC | 0 errors, 0 unconnected |
| 3D | XIAO, module, mux, battery, motor all fit |

---

## 9. Risks and open decisions

| # | Risk / decision | Status | Mitigation |
|---|---|---|---|
| 1 | **D2 conflict**: LED vs. optional battery sense on the ILIAS module | **decided**: D2 = LED, R3/R4 on the module **not populated** | no battery voltage telemetry; add later on another pin if needed |
| 2 | **PCM12SMTR purpose** | **decided**: signal "mode/enable" switch on D3, `INPUT_PULLUP` | leave unpopulated if not wanted; never in the battery path |
| 3 | Motor driver choice | **decided**: AO3400A + 1N5819HW | fallback 2N7000 + 1N5819 if unavailable |
| 4 | Mux QT plug clearance vs. XIAO | open — check in 3D | fallback: solder 4 wires to the unused 1×6 header |
| 5 | Antenna keep-out with the real XIAO | open — check the antenna position | keep the starter keep-out x 103.4–116.4, y 117.4–121 free on both layers |
| 6 | Battery module stacking height | open — check with the printed parts | vB variant, 8.5 mm female headers, measure the stack |
| 7 | Battery size in the slides (27 × 22 × 4 mm) vs. the real cell (25 × 20 × 4 mm) | resolved: use the real cell | compartment 25 × 20 × 4 mm + wire space |
| 8 | 140 mAh capacity vs. runtime target | open — measure | reduce LED duty, lower BLE rate, sample at 25 Hz |
| 9 | Yaw / horizontal twist not measurable | accepted limitation | document; magnetometer available on the LSM6DSOX if needed |
| 10 | Deadline | **Sun 20.12.2026, 23:59** (postponed per the 5b slides) | upload parts list + Gerber + sources before then; late boards cannot be ordered |

---

## 10. Timeline and deliverables

| Date | Deliverable |
|---|---|
| Wed 02.12.2026 | Workbook steps 1–4 (done) |
| Tue 15.12.2026 | PCB design lab, schematic + layout review |
| **Sun 20.12.2026, 23:59** | **`[MATRIKELNUMMER]_parts.xlsx`** (Mouser + DigiKey numbers) |
| **Sun 20.12.2026, 23:59** | **`[MATRIKELNUMMER]_gerber.zip`** + KiCad source files |
| after 20.12.2026 | TECO checks every board and orders (date tba) |
| January 2027 | boards and parts arrive, assembly/soldering session |
| Tue 12.01.2027 | **STEP export** for the enclosure (Exercise 7) |
| Fri 12.02.2027 | final workbook submission, demo video, oral exam |

Gerber zip contents: Gerbers (all layers), drill files, `Ubicomp_Starter.kicad_sch`,
`Ubicomp_Starter.kicad_pcb`, and a PDF of the schematic.

---

## 11. File inventory

| File | Content |
|---|---|
| `Ubicomp_Starter.kicad_pro` | KiCad project |
| `Ubicomp_Starter.kicad_sch` | schematic (XIAO rows + labels) |
| `Ubicomp_Starter.kicad_pcb` | 40 × 30 mm starter board, XIAO footprint, GND plane, antenna keep-out |
| `Ubicomp_Starter.kicad_dru` | lecture + JLCPCB design rules |
| `JLCPCB.kicad_dru` | same rules, standalone copy |
| `Ubicomp_Starter.pdf` | schematic PDF |
| `preview.png` | starter board preview |
| `readme.txt` | starter instructions and rules |
| `PROJECT_DOCUMENTATION.md` | this document |
| `ilias_files/Ubicomp_Battery_Module/` | ILIAS charger module (schematic, PCB vA/vB, BOM) |
| `ilias_files/Ubicomp_Battery_Limiter/` | ILIAS R + D limiter alternative |
| `ilias_files/ubicomp-ws2627-exercise05b-PCB_Design.pdf.md` | course PCB rules and workflow |

---

## 12. References

- Seeed Studio XIAO MG24 Sense wiki and pinout; Seeed OPL KiCad library
  (`github.com/Seeed-Studio/OPL_Kicad_Library`)
- NXP PCA9546A datasheet (4-channel I²C switch, address 0x70)
- ST LSM6DSOX datasheet (WHO_AM_I = 0x6C) and LSM6DS3TR-C datasheet (WHO_AM_I = 0x6A)
- Microchip MCP73831 datasheet (charge current = 1000 V / R_PROG)
- Jauch `LP402025JU` datasheet (140 mAh, 1 C max, protection circuit)
- Adafruit 4503 (LSM6DSOX + LIS3MDL) and PCA9546 breakout product pages
- AOS AO3400A datasheet; Vishay 1N5819HW datasheet
- Omron B3FS-1000P datasheet; C&K PCM12SMTR datasheet
- Course material: Exercise 5a (sensor selection), Exercise 5b (PCB design),
  `ubicomp-ws2627-bestellen.xlsx`, workbook steps 1–9
- Don Norman, *The Design of Everyday Things* — information appliance concept

---

### Change log

| Rev | Date | Change |
|---|---|---|
| 1.0 | 19.12.2026 | First complete revision: 50 × 35 mm board, Option B mux, ILIAS battery module only, J3 4-pad link, SMD switches, pin map, BOM, test plan |
