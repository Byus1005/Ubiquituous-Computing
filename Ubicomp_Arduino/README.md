# XIAO MG24 Sense

- Blink sketch: `first_program.ino`
- USB accelerometer sketch: `accelerometer/accelerometer.ino` (open as a separate sketch)
- [Quick start with illustrated IDE controls](Arduino_Getting_Started.docx)
- [Full course guide](Ubicomp_Arduino_Guide.docx)

In Arduino IDE 2, select **Seeed Studio XIAO MG24 (Sense)**, the COM port assigned by Windows, and the **None** protocol stack for Blink and for acceleration over USB. These sketches were tested with Silicon Labs 5.0.0 and Seeed Arduino LSM6DS3 2.0.7.

Use **115200 baud** in Serial Monitor or Serial Plotter and open one view at a time. Both sketches were compiled and uploaded on November 7, 2026. Example readings from the sensor were X = 0.022 g, Y = −0.085 g, and Z = 1.033 g. Each upload replaces the sketch currently running on the board.

The quick start uses simplified drawings. The sensor's serial output was tested on the board and follows Arduino's Serial Plotter data format.

- [Seeed onboard sensor documentation](https://wiki.seeedstudio.com/xiao_mg24_sense_built_in_sensor/)
- [Arduino Serial Plotter documentation](https://docs.arduino.cc/software/ide-v2/tutorials/ide-v2-serial-plotter/)

## Live acceleration on an Android phone (slide 9)

1. Open `ble_accelerometer/ble_accelerometer.ino` in Arduino IDE. Select **Seeed Studio XIAO MG24 (Sense)** and its USB port. Under **Tools > Protocol Stack**, select **BLE (Arduino)**. Install **ArduinoBLE** and **Seeed Arduino LSM6DS3** in Library Manager if they are missing. The tested versions are Silicon Labs **5.0.0**, ArduinoBLE **2.1.0**, and Seeed Arduino LSM6DS3 **2.0.8**. Click **Upload**.
2. Open `ble_phone` in Android Studio. The app requires Android 13 or later. With USB debugging enabled, select the connected phone and click **Run**. To build from the command line, use JDK 17 or later and Android SDK 36. Run `cd ble_phone` and `./gradlew.bat :app:assembleDebug`. Install the APK with `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
3. Turn on Bluetooth. Open **XIAO BLE**, tap **Connect**, and grant **Nearby devices** permission if prompted. When connected, the app displays X, Y, and Z in *g*. Tilt the board to see how the values change. To start a new scan, tap **Disconnect**, then **Connect**.

USB powers the board and lets you install the programs. Bluetooth Low Energy carries the measurements to the phone. You can still view the same measurements in Serial Monitor or Serial Plotter at **115200 baud**.

The XIAO advertises service `0715343c-5825-4d30-bb94-2b73ab06af49` with characteristic `0715343d-5825-4d30-bb94-2b73ab06af49`. The app scans for the service UUID and subscribes to notifications on the characteristic. About every 100 ms, the XIAO sends six bytes for X, Y, and Z. Each axis is a signed, little-endian 16-bit integer in thousandths of *g*. The app divides each received value by 1000 before displaying it in *g*.

On November 20, 2026, the BLE sketch was uploaded to the XIAO on COM7, and readings were received over USB and by a Windows BLE client. The original debug APK was installed on the Samsung Galaxy A53. The updated English APK was built successfully.

- [Silicon Labs Arduino core and protocol stacks](https://github.com/SiliconLabsSoftware/arduino)
- [Android documentation on BLE notifications](https://developer.android.com/develop/connectivity/bluetooth/ble/transfer-ble-data)
