/*
 * File: MainActivity.java
 * Author: Michael Beigl with codex / KIT, TECO, Ubiquitous Computing lecture.
 * Date: 2026-11-20
 * Description: Finds the XIAO over Bluetooth LE, receives samples, and displays live X, Y, and Z values in g.
 */

package de.teco.xiaoble;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothGatt;
import android.bluetooth.BluetoothGattCallback;
import android.bluetooth.BluetoothGattCharacteristic;
import android.bluetooth.BluetoothGattDescriptor;
import android.bluetooth.BluetoothGattService;
import android.bluetooth.BluetoothManager;
import android.bluetooth.BluetoothProfile;
import android.bluetooth.BluetoothStatusCodes;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.pm.PackageManager;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;
import android.util.Log;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Collections;
import java.util.Locale;
import java.util.UUID;

/** BLE central that finds the board, connects, and displays three axes of acceleration. */
public final class MainActivity extends Activity {
    private static final String TAG = "XiaoBle";
    private static final UUID SERVICE = UUID.fromString("0715343c-5825-4d30-bb94-2b73ab06af49");
    private static final UUID ACCEL = UUID.fromString("0715343d-5825-4d30-bb94-2b73ab06af49");
    private static final UUID CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb");
    private static final int BLE_PERMISSION_REQUEST = 1;
    private static final String[] BLE_PERMISSIONS = {
        Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT
    };
    private static final String NO_VALUES = "X   — g\nY   — g\nZ   — g";

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable scanTimeout = () -> reset("XIAO-Accel not found. Is the BLE sketch running?");
    private final Runnable dataTimeout = () -> reset("No samples received. Try connecting again.");
    private BluetoothLeScanner scanner;
    private ScanCallback scanCallback;
    private BluetoothGatt connection;
    private TextView status;
    private TextView values;
    private Button connect;
    private int samples;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        layout.setPadding(pad, pad, pad, pad);
        layout.setOnApplyWindowInsetsListener((view, insets) -> {
            Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            view.setPadding(pad + bars.left, pad + bars.top, pad + bars.right, pad + bars.bottom);
            return insets;
        });

        TextView title = new TextView(this);
        title.setText("XIAO BLE");
        title.setTextSize(30);
        title.setTypeface(null, Typeface.BOLD);
        layout.addView(title);

        TextView description = new TextView(this);
        description.setText("Acceleration from the XIAO MG24 Sense");
        description.setTextSize(17);
        layout.addView(description);

        connect = new Button(this);
        connect.setText("Connect");
        connect.setOnClickListener(view -> {
            if (scanCallback != null || connection != null) {
                reset("Disconnected");
            } else if (hasBlePermissions()) {
                startScan();
            } else {
                requestPermissions(BLE_PERMISSIONS, BLE_PERMISSION_REQUEST);
            }
        });
        layout.addView(connect);

        status = new TextView(this);
        status.setText("Ready. Tap Connect.");
        status.setTextSize(18);
        status.setAccessibilityLiveRegion(TextView.ACCESSIBILITY_LIVE_REGION_POLITE);
        layout.addView(status);

        values = new TextView(this);
        values.setText(NO_VALUES);
        values.setTextSize(28);
        values.setTypeface(Typeface.MONOSPACE);
        values.setPadding(0, pad, 0, 0);
        layout.addView(values);
        setContentView(layout);
    }

    private boolean hasBlePermissions() {
        return checkSelfPermission(BLE_PERMISSIONS[0]) == PackageManager.PERMISSION_GRANTED
            && checkSelfPermission(BLE_PERMISSIONS[1]) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int request, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(request, permissions, grants);
        if (request == BLE_PERMISSION_REQUEST) {
            if (hasBlePermissions()) {
                startScan();
            } else {
                showStatus("Allow Nearby devices in the app settings.");
            }
        }
    }

    @SuppressLint("MissingPermission") // The Connect button and permission dialog both check the required permissions.
    private void startScan() {
        BluetoothManager manager = getSystemService(BluetoothManager.class);
        BluetoothAdapter adapter = manager == null ? null : manager.getAdapter();
        scanner = adapter == null ? null : adapter.getBluetoothLeScanner();
        if (scanner == null) {
            showStatus("Turn on Bluetooth and try connecting again.");
            return;
        }

        scanCallback = new ScanCallback() {
            @Override
            public void onScanResult(int type, ScanResult result) {
                main.post(() -> {
                    if (scanCallback == this) {
                        connectTo(result.getDevice());
                    }
                });
            }

            @Override
            public void onScanFailed(int errorCode) {
                main.post(() -> {
                    if (scanCallback == this) {
                        reset("Bluetooth scan failed (" + errorCode + ").");
                    }
                });
            }
        };
        ScanFilter filter = new ScanFilter.Builder().setServiceUuid(new ParcelUuid(SERVICE)).build();
        ScanSettings settings = new ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build();
        showStatus("Searching for XIAO-Accel…");
        connect.setText("Cancel");
        scanner.startScan(Collections.singletonList(filter), settings, scanCallback);
        main.postDelayed(scanTimeout, 12_000);
    }

    @SuppressLint("MissingPermission") // Scanning requires Bluetooth permissions.
    private void connectTo(BluetoothDevice device) {
        stopScan();
        showStatus("Found XIAO. Connecting…");
        connection = device.connectGatt(this, false, gattCallback, BluetoothDevice.TRANSPORT_LE);
        if (connection == null) {
            reset("Could not connect.");
        } else {
            main.postDelayed(dataTimeout, 18_000);
        }
    }

    private final BluetoothGattCallback gattCallback = new BluetoothGattCallback() {
        // Update state on the UI thread and ignore callbacks from previous connections.
        @SuppressLint("MissingPermission")
        @Override
        public void onConnectionStateChange(BluetoothGatt gatt, int result, int state) {
            main.post(() -> {
                if (gatt != connection) return;
                if (result != BluetoothGatt.GATT_SUCCESS) {
                    reset("Bluetooth connection failed (" + result + ").");
                } else if (state == BluetoothProfile.STATE_DISCONNECTED) {
                    reset("Bluetooth connection lost.");
                } else if (state == BluetoothProfile.STATE_CONNECTED && !gatt.discoverServices()) {
                    reset("Could not start service discovery.");
                }
            });
        }

        @Override
        public void onServicesDiscovered(BluetoothGatt gatt, int result) {
            main.post(() -> {
                if (gatt != connection) return;
                if (result == BluetoothGatt.GATT_SUCCESS) {
                    subscribe(gatt);
                } else {
                    reset("Service discovery failed (" + result + ").");
                }
            });
        }

        @Override
        public void onDescriptorWrite(BluetoothGatt gatt, BluetoothGattDescriptor descriptor, int result) {
            main.post(() -> {
                if (gatt != connection || !CCCD.equals(descriptor.getUuid())) return;
                if (result != BluetoothGatt.GATT_SUCCESS) {
                    reset("Could not subscribe to live measurements (" + result + ").");
                }
            });
        }

        @Override
        public void onCharacteristicChanged(BluetoothGatt gatt, BluetoothGattCharacteristic characteristic,
                                            byte[] packet) {
            if (ACCEL.equals(characteristic.getUuid())) {
                main.post(() -> {
                    if (gatt == connection) showSample(packet);
                });
            }
        }
    };

    @SuppressLint("MissingPermission") // The GATT callback belongs to the active connection.
    private void subscribe(BluetoothGatt gatt) {
        BluetoothGattService service = gatt.getService(SERVICE);
        BluetoothGattCharacteristic characteristic = service == null ? null : service.getCharacteristic(ACCEL);
        BluetoothGattDescriptor descriptor = characteristic == null ? null : characteristic.getDescriptor(CCCD);
        if (descriptor == null) {
            reset("Acceleration service not found. Check the sketch.");
            return;
        }
        // Enable notifications locally on Android and on the XIAO through its descriptor.
        if (!gatt.setCharacteristicNotification(characteristic, true)
                || gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                   != BluetoothStatusCodes.SUCCESS) {
            reset("Could not subscribe to live measurements.");
        }
    }

    private void showSample(byte[] packet) {
        if (packet.length != 6) {
            reset("Unexpected data format. Check the sketch.");
            return;
        }
        // Each axis is a signed 16-bit integer in thousandths of g.
        ByteBuffer axes = ByteBuffer.wrap(packet).order(ByteOrder.LITTLE_ENDIAN);
        double x = axes.getShort() / 1000.0;
        double y = axes.getShort() / 1000.0;
        double z = axes.getShort() / 1000.0;
        if (++samples == 1) {
            showStatus("Connected · Live measurements");
            connect.setText("Disconnect");
        }
        main.removeCallbacks(dataTimeout);
        main.postDelayed(dataTimeout, 5_000);
        values.setText(String.format(Locale.ENGLISH, "X  %+.3f g\nY  %+.3f g\nZ  %+.3f g", x, y, z));
        if (samples == 1 || samples % 50 == 0) {
            Log.d(TAG, String.format(Locale.ROOT, "BLE sample %d: X=%+.3f Y=%+.3f Z=%+.3f g", samples, x, y, z));
        }
    }

    @SuppressLint("MissingPermission")
    private void stopScan() {
        main.removeCallbacks(scanTimeout);
        if (scanCallback != null && hasBlePermissions()) scanner.stopScan(scanCallback);
        scanCallback = null;
        scanner = null;
    }

    @SuppressLint("MissingPermission")
    private void reset(String message) {
        stopScan();
        main.removeCallbacks(dataTimeout);
        BluetoothGatt previous = connection;
        connection = null;
        if (previous != null && hasBlePermissions()) {
            previous.disconnect();
            previous.close();
        }
        samples = 0;
        values.setText(NO_VALUES);
        connect.setText("Connect");
        showStatus(message);
    }

    private void showStatus(String message) {
        Log.i(TAG, message);
        status.setText(message);
    }

    @Override
    protected void onStop() {
        if (scanCallback != null || connection != null) reset("Disconnected");
        super.onStop();
    }
}
