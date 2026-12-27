# Posture Wearable: Overview and Checked Parts List

Written 19.12.2026. Based on the ILIAS slides (E00–E05b), the starter readme, the Battery Module and Battery Limiter READMEs, `ubicomp-ws2627-bestellen.xlsx` (your rows are **No. 10–17**, Matrikelnummer **2418346**) and `PROJECT_DOCUMENTATION.md`.

---

## 1. What the course actually wants from you

The whole course is one chain: **problem → idea → cardboard prototype → sensors → PCB → enclosure → firmware → evaluation with users**. Everything is written up in the **Device Workbook** and shown in the oral exam with a live demo.

Basic requirement: the device **detects something and gives an output**, and it is **worn**, not a bare board.
Your version: three IMUs on the back detect slouching, and a vibration motor buzzes.

### Deadlines from now on

| When | What | Notes |
|---|---|---|
| **Sun 20.12., 23:59** | `2418346_parts.xlsx` (Mouser + DigiKey numbers) | "No order number, no part." **Done: see `2418346_parts.xlsx`.** |
| **Sun 20.12., 23:59** | `2418346_gerber.zip` (Gerbers + drill files + `.kicad_sch` + `.kicad_pcb`) | **Not started yet.** `Ubicomp_Starter.kicad_sch` is still empty. Late board = no board. |
| Sun 27.12. | Workbook submission 1 (Steps 1–6) | Step 6 = schematic, layout, parts, checklist |
| Tue 12.1. | E07 enclosure lecture: export a STEP file from KiCad | |
| Sun 17.1. | STL of the housing + Workbook Step 7 | TECO prints it 18.–26.1. |
| 20./26./27.1. | Solder the board, build it into the housing | |
| 3.–11.2. | Summative evaluation with users | |
| Fri 12.2. | Complete workbook | then the oral exam |

---

## 2. How everything comes together

```
                 BACK OF THE USER
   upper back  [IMU U3 0x6A] ──400 mm QT cable──┐
   middle back [IMU U2 0x6A] ──400 mm QT cable──┤
   lower back  [IMU U1 0x6A] ──200 mm QT cable──┤
                                                │ ch2 / ch1 / ch0
                                     ┌──────────┴──────────┐
   inside the 3D-printed box         │ PCA9546 mux  (0x70) │  sits loose in a printed pocket
   (on the waistband, at the back)   └──────────┬──────────┘
                                                │ 200 mm QT cable, cut: bare end soldered to J3
   ┌────────────────────────────────────────────┴───────────────────┐
   │ YOUR ADD-ON PCB (starter board, 40 × 30 mm)                    │
   │                                                                │
   │   XIAO MG24 Sense plugged/soldered onto J1/J2 (USB-C at edge)  │
   │                                                                │
   │   J3  4 pads: GND, 3V3, SDA (D4), SCL (D5)  ──► to the mux     │
   │   SW1 push button  D0 ──► GND            (calibrate)           │
   │   Q1 + R1 + R2 + D1   D1 ──► motor driver ──► J4 ──► motor M1  │
   │   Battery: J5 (LiPo) → SW2 on/off → R3 ∥ D2 → J6 → wires to    │
   │            the XIAO BAT+/BAT− pads on its underside            │
   └────────────────────────────────────────────────────────────────┘
```

**What happens:**

1. You stand or sit upright and press **SW1**. The XIAO stores each IMU's gravity direction as your "good posture".
2. Every ~20 ms the XIAO selects mux channel 0, 1 and 2 in turn and reads each IMU.
3. The XIAO computes the **back curve**: how much more the upper-back sensor has tilted than the lower-back sensor, compared with the stored posture. If that stays above about 12° for more than about 25 s, and you are not walking, the XIAO turns on **Q1** and the motor buzzes.
   Leaning forward with a straight back tilts all three sensors by the same amount, so the curve stays near 0 and it doesn't count as slouching. For this to work, **mount all three sensors the same way round** (for example, cable pointing down and chip facing out), so their tilt angles can be compared directly.
4. **Power:** the LiPo charges from the XIAO's own charger over USB-C. The 10 Ω resistor R3 keeps the charge current under the battery's 150 mA limit. **SW2** turns the whole device off.

**Why a multiplexer?** All three LSM6DS3TR-C IMUs have the I²C address 0x6A. On one bus they would collide. The mux puts each one on its own channel. It also splits the long cables into separate segments, which keeps the I²C signal clean.

**Why no conflict with the onboard IMU?** The XIAO's own IMU is also at 0x6A, but it sits on a second, internal I²C bus. It is not on D4/D5.

---

## 3. Problems I found in the current plan (`PROJECT_DOCUMENTATION.md`)

These are important. The document reads well, but several of its assumptions would leave you without parts or with a board that doesn't fit the parts.

1. **The "ILIAS battery module" will not be made or bought for you.**
   The document stacks a separate charger board (MCP73831 module) plus your own board. TECO makes **one add-on board design per student**, and the module's parts (MCP73831, CHS-01TA switch, and so on) are **not in your order rows**. The course page says: *"Choose one: charger module (v1.5) or limiter – or copy one of them into your own board."*
   → **Fix:** copy the **Battery Limiter** (only two parts: 10 Ω 1206 + 1N5819HW) into your own board. This is the simplest option the course offers.

2. **Your motor-driver parts come from TECO's pool, and they have different packages than the document assumes.**
   Rows No. 65–68 are "1 per planned motor", and your motor (No. 10) is one of the 13. So TECO already orders **DMN3042L-7 (SOT-23), SS14 (SMA package), 1 kΩ 1206 and 100 kΩ 1206** for you.
   The document uses an AO3400A, a 1N5819HW (SOD-123) and 100 Ω / 10 kΩ in 0805. The MOSFET footprint is the same (SOT-23), but **the diode must use the SMA footprint and the resistors the 1206 footprint**. Otherwise the parts you receive won't fit the board.

3. **Adafruit 4503 is an LSM6DS3TR-C, not an "LSM6DSOX + LIS3MDL".**
   There is no magnetometer, and WHO_AM_I returns **0x6A**, not 0x6C. On the plus side, it's the **same chip as the XIAO's onboard IMU**, so the `Seeed Arduino LSM6DS3` library from Exercise 3 works for all four IMUs.

4. **The PCA9546 mux on M2 standoffs:** the standoffs and screws have no order numbers, so they won't be ordered. They also make the board bigger (50 × 35 mm).
   → Let the mux sit in a pocket of the printed housing and connect it by cable. The board can then stay at the starter size, 40 × 30 mm.

5. **Cable length:** 200 mm doesn't reach the middle and upper back from a waist box. The school's own note on No. 8/13 suggests the 400 mm cable (Adafruit 5385).
   Adafruit warns that the 400 mm cable may not work at high I²C speeds → use **`Wire.setClock(100000)`**, not 400 kHz.

6. **The PCM12SMTR "mode switch on D3"** is a weak reason to have the part. Once the battery limiter is used, there is **no power switch at all**. The PCM12SMTR (300 mA rating) is exactly what's needed as **battery ON/OFF**, which is also how TECO labelled it for another student.

7. **External LED + 470 Ω** isn't in your order rows and isn't required. Vibration is your output. The XIAO's onboard user LED can show status through a small hole in the lid. I left the LED out.

8. **Nothing is drawn yet.** `Ubicomp_Starter.kicad_sch` has only the two XIAO rows. The old `xiao_addon_board` project uses through-hole 2N7000 and axial resistors, which don't match any ordered part. Start fresh in the starter project.

---

## 4. Verdict on every row of yours in `bestellen.xlsx`

| No. | Part | Verdict | Why |
|---|---|---|---|
| 10 | Coin vibration motor VCLP1020B002L | ✅ **keep** | your output (haptic reminder) |
| 11 | IMU Adafruit 4503 (LSM6DS3TR-C), qty 1 | ✏️ **change qty 1 → 3** | 3 identical back IMUs: one library, low power (see §7 for the alternative) |
| 12 | Mux PCA9546 (Adafruit 5664) | ✅ **keep** | needed, all IMUs have address 0x6A |
| 13 | STEMMA QT cable 200 mm, qty 4 | ✏️ **change qty 4 → 2**, add 2 × 400 mm (Adafruit 5385) | 200 mm is too short for the middle and upper back |
| 14 | Push button B3FS-1000P | ✅ **keep** | calibration button on D0 |
| 15 | Slide switch PCM12SMTR | ✅ **keep**, used as **battery on/off** | the limiter has no switch of its own |
| 16 | BNO055 (INV-0025), still needed? | ❌ **not needed, return it** | replaced by the LSM6DS3TR-C (BNO055 draws about 12 mA each in fusion mode, which is hard on a 140 mAh battery) |
| 17 | BNO055 (INV-0078), still needed? | ❌ **not needed, return it** | same |
| 65–68 | Pool: DMN3042L-7, SS14, 1 kΩ, 100 kΩ (1206) | ✅ **use these** | your motor driver, already ordered by TECO |
| new | 10 Ω 1206 0.25 W + 1N5819HW | ➕ **add** | Battery Limiter (protects the 140 mAh cell from the XIAO's 200 mA charger) |
| new | 2 × 4.7 kΩ 1206 (R4, R5) | ➕ **add** | I²C pull-ups on D4/D5. The course self-check asks for them, and I couldn't confirm that the mux board has its own on the XIAO side. |

### Paste-ready change text for the submission (date + row No., as required)

```
19.12.: No. 10 OK (motor M1).
19.12.: No. 11 change qty 1 -> 3 (three identical LSM6DS3TR-C IMUs for lower/middle/upper back).
19.12.: No. 12 OK (mux, all IMUs at 0x6A).
19.12.: No. 13 change qty 4 -> 2; NEW: 2 x Adafruit 5385 (400 mm), Mouser 485-5385 / DigiKey 1528-5385-ND, for middle and upper back (200 mm too short).
19.12.: No. 14 OK (calibration button). No. 15 OK, used as battery ON/OFF switch.
19.12.: No. 16 and No. 17 (BNO055, INV-0025, INV-0078) not needed any more - I return both.
19.12.: Motor driver from the pool No. 65-68 (DMN3042L-7, SS14, 1 k / 100 k 1206) - footprints in my board match.
19.12.: NEW: 2 x 4.7 kOhm 1206 I2C pull-ups (RC1206FR-074K7L, Mouser 603-RC1206FR-074K7L / DigiKey 311-4.70KFRCT-ND).
19.12.: NEW for the Battery Limiter: 1 x 10 Ohm 1206 0.25 W (RC1206FR-0710RL, Mouser 603-RC1206FR-0710RL / DigiKey 311-10.0FRCT-ND), 1 x 1N5819HW-7-F (Mouser 621-1N5819HW-F / DigiKey 1N5819HW-FDICT-ND).
```

---

## 5. The checked parts list (also in `2418346_parts.xlsx`)

| Ref | Part | Package (KiCad footprint) | Qty | Mouser | DigiKey | Source |
|---|---|---|---|---|---|---|
| U1–U3 | Adafruit 4503 LSM6DS3TR-C IMU | breakout (off-board) | 3 | 485-4503 | 1528-4503-ND | No. 11 |
| U4 | Adafruit 5664 PCA9546 mux | breakout (off-board) | 1 | 485-5664 | 1528-5664-ND ⚠ | No. 12 |
| W1, W2 | Adafruit 4401 QT cable 200 mm | cable | 2 | 485-4401 | 1528-4401-ND ⚠ | No. 13 |
| W3, W4 | Adafruit 5385 QT cable 400 mm | cable | 2 | 485-5385 ⚠ | 1528-5385-ND | new |
| M1 | Vybronics VCLP1020B002L motor | wire leads → 2 pads | 1 | not at Mouser | 1670-VCLP1020B002L-ND | No. 10 |
| Q1 | DMN3042L-7 N-MOSFET | `Package_TO_SOT_SMD:SOT-23` | 1 | 621-DMN3042L-7 | DMN3042L-7DICT-ND | pool 65 |
| D1 | SS14 Schottky (flyback) | `Diode_SMD:D_SMA` | 1 | 821-SS14 | SS14R3GCT-ND ⚠ | pool 66 |
| R1 | 1 kΩ gate resistor | `Resistor_SMD:R_1206_3216Metric` | 1 | 603-RC1206FR-071KL | 311-1.00KFRCT-ND | pool 67 |
| R2 | 100 kΩ gate pull-down | `Resistor_SMD:R_1206_3216Metric` | 1 | 603-RC1206FR-07100KL | 311-100KFRCT-ND ⚠ | pool 68 |
| SW1 | Omron B3FS-1000P button | `Button_Switch_SMD:SW_SPST_Omron_B3FS-100xP` | 1 | 653-B3FS-1000P | SW423CT-ND | No. 14 |
| SW2 | C&K PCM12SMTR slide switch | `Button_Switch_SMD:SW_SPDT_PCM12` | 1 | 611-PCM12SMTR | 401-2016-1-ND | No. 15 |
| R3 | 10 Ω 1 % 0.25 W (limiter) | `Resistor_SMD:R_1206_3216Metric` | 1 | 603-RC1206FR-0710RL | 311-10.0FRCT-ND | new |
| D2 | 1N5819HW-7-F (limiter bypass) | `Diode_SMD:D_SOD-123` | 1 | 621-1N5819HW-F | 1N5819HW-FDICT-ND | new |
| R4, R5 | 4.7 kΩ I²C pull-ups | `Resistor_SMD:R_1206_3216Metric` | 2 | 603-RC1206FR-074K7L | 311-4.70KFRCT-ND ⚠ | new |
| BT1 | Jauch LP402025JU 140 mAh | wires → J5 | 1 | TECO | TECO | handed out |
| A1 | XIAO MG24 Sense | J1/J2 | 1 | TECO | TECO | on loan |

⚠ = number follows the standard pattern of that shop but I couldn't confirm it in my searches. Type it into the shop's search before you submit; it takes 30 seconds each.
The motor isn't listed at Mouser; DigiKey only is fine, because the school already planned it from DigiKey. Stock changes daily, so check the DigiKey.de / Mouser.de pages once.

**PCB-only items (nothing to order):** J3 (4 pads), J4 (motor, 2 pads), J5 (battery, 2 pads, 2.0 mm), J6 (2 pads to the XIAO BAT pads).
**Optional:** place a C1 10 µF 1206 footprint on +3V3 near the motor and mark it DNP (do not populate). It's free insurance in case the XIAO resets when the motor starts.
**Pin headers:** the unsoldered XIAO MG24 Sense ships with two 1×7 pin headers. You need them to mount it on the board. If yours is missing them, ask TECO.
**Onboard IMU bus:** the XIAO's own IMU is reported to sit on a separate I²C bus (`Wire1`), so it doesn't clash with your sensors on D4/D5. As extra safety, write `0x00` to the mux (all channels off) before you read the onboard IMU.

---

## 6. What to draw in KiCad (starter project, 40 × 30 mm)

### Pin map

| XIAO pin | Net | Connects to |
|---|---|---|
| D0 | `D0_A0` | SW1 → GND (firmware: `INPUT_PULLUP`) |
| D1 | `D1_A1` | R1 1 kΩ → Q1 gate; R2 100 kΩ gate → GND |
| D4 | `D4_SDA` | J3 pin 3 |
| D5 | `D5_SCL` | J3 pin 4 |
| D4, D5 | | R4 / R5 4.7 kΩ each to `+3V3` (pull-ups) |
| 3V3 | `+3V3` | J3 pin 2, J4 pin 1 (motor +), D1 cathode |
| GND | `GND` | J3 pin 1, Q1 source, SW1, R2, J5 pin 2, J6 pin 2 |
| D2, D3, D6–D10, 5V | — | free (nothing connected) |

### Circuits

- **Motor:** `+3V3 → J4-1 → motor → J4-2 → Q1 drain`, `Q1 source → GND`. **D1 (SS14)** goes across the motor: cathode (band) to +3V3, anode to the drain.
- **I²C link J3:** pad 1 (square) GND/black, 2 = 3V3/red, 3 = SDA/blue, 4 = SCL/yellow. No extra pull-ups, because the mux board has them.
- **Battery** (from `ilias_files/Ubicomp_Battery_Limiter`):
  `J5-1 (BAT+, square, red) → SW2 common; SW2 one side → node VB`, then
  `VB → R3 10 Ω → XBAT` **and** `VB → D2 anode, D2 cathode → XBAT`, then
  `XBAT → J6-1 (square) → short wire to the XIAO BAT+ pad`; `J6-2 → XIAO BAT−`. `J5-2 = GND`.
  Never connect the battery directly to the XIAO.

### Layout rules (from the slides and the DRC file)

- Tracks ≥ 0.25 mm, power ≥ 0.5 mm, clearance ≥ 0.2 mm.
- Nothing in the antenna keep-out at the end opposite the USB-C.
- USB-C stays free.
- **SW2 on a board edge** so its actuator sticks out over the edge.
- SW1 reachable through the lid.
- **Name + Matrikelnummer on the silkscreen** (text ≥ 1 mm).
- DRC = 0 errors.
- Check the 3D view to make sure the board isn't mirrored (common mistake).

### Gerber zip

Plot the Gerbers and drill files, then zip them with `Ubicomp_Starter.kicad_sch` and `.kicad_pcb` as `2418346_gerber.zip`.

---

## 7. The one decision for you: 3 × LSM6DS3TR-C or keep the 2 BNO055?

TECO's original plan for you was **2 × BNO055 (already issued to you) + 1 × LSM6DS3TR-C**.

- **My recommendation: 3 × LSM6DS3TR-C** (what the list above does).
  - Three identical sensors means one library, the same one as the onboard IMU from Exercise 3.
  - About 0.5 mA each, compared with about 12 mA per BNO055 in fusion mode. That matters on a 140 mAh battery.
  - It costs TECO about 18 € more.
- **If you'd rather reuse the BNO055s** (zero extra cost, which matches "reuse issued parts where possible"):
  - keep No. 11 at qty 1, and answer No. 16/17 with "19.12.: still needed".
  - In the xlsx: set U1–U3 qty to 1, and change the BNO055 row to qty 2, "TECO".
  - The board doesn't change at all; the mux stays.
  - The firmware then needs the Adafruit BNO055 library as well.

Either way the **PCB is identical**, so this decision doesn't block the Gerber deadline.

---

## 8. To-do for tomorrow (Sun 20.12.), in order

1. Decide §7, fill in your **name** in `2418346_parts.xlsx`, and check the ⚠ numbers.
2. Upload `2418346_parts.xlsx` and put the change text from §4 in the submission comment.
3. Draw the schematic (§6) in `Ubicomp_Starter.kicad_sch`, then run ERC.
4. Assign footprints (§5 column), place, route, fill the ground plane, run DRC = 0.
5. Add name + Matrikelnummer on the silkscreen, then check the 3D view.
6. Plot, zip, and upload `2418346_gerber.zip` **before 23:59**.

`PROJECT_DOCUMENTATION.md` is now out of date on the points in §3. Fix it later for the workbook; don't spend time on it tonight.
