package app.cookietools.cellscope;

import android.hardware.usb.UsbConstants;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbEndpoint;
import android.hardware.usb.UsbInterface;
import android.hardware.usb.UsbManager;
import android.hardware.usb.UsbRequest;
import android.os.SystemClock;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

final class HackRf {
    static final int SAMPLE_RATE = 16_000_000;
    static final int FILTER_BANDWIDTH = 12_000_000;
    private static final int BUFFER_SIZE = 131_072;
    private static final int QUEUE_DEPTH = 8;

    interface Receiver { void accept(byte[] samples,int length); }

    static boolean supported(UsbDevice device) {
        return device.getVendorId() == 0x1d50 && device.getProductId() == 0x6089;
    }

    static void receive(UsbManager manager, UsbDevice device,
                        int center, int amp, int lna, int vga,
                        AtomicInteger desiredFreq, AtomicInteger activeFreq,
                        AutoGain agc, Receiver receiver) throws IOException {
        UsbInterface usbInterface = null;
        UsbEndpoint input = null;
        for (int i = 0; i < device.getInterfaceCount(); i++) {
            UsbInterface candidate = device.getInterface(i);
            for (int j = 0; j < candidate.getEndpointCount(); j++) {
                UsbEndpoint endpoint = candidate.getEndpoint(j);
                if (endpoint.getAddress() == 0x81 &&
                    endpoint.getType() == UsbConstants.USB_ENDPOINT_XFER_BULK) {
                    usbInterface = candidate;
                    input = endpoint;
                    break;
                }
            }
            if (input != null) break;
        }
        if (input == null) throw new IOException("No RX endpoint");

        UsbDeviceConnection connection = manager.openDevice(device);
        if (connection == null) throw new IOException("USB open failed");
        List<UsbRequest> requests = new ArrayList<>();
        boolean claimed = false;
        try {
            claimed = connection.claimInterface(usbInterface, true);
            if (!claimed) throw new IOException("USB busy");
            out(connection, 1, 0, 0, null);
            out(connection, 6, 0, 0, words(SAMPLE_RATE, 1));
            out(connection, 7, FILTER_BANDWIDTH & 0xffff, FILTER_BANDWIDTH >>> 16, null);
            if(center<1000||center>6000000||lna<0||lna>40||vga<0||vga>62)throw new IOException("Setting out of range");
            setFreq(connection, center);
            int current = center;
            if (activeFreq != null) activeFreq.set(current);
            out(connection, 23, 0, 0, null);
            out(connection, 17, amp != 0 ? 1 : 0, 0, null);
            gain(connection, 19, lna);
            gain(connection, 20, vga);

            for (int i = 0; i < QUEUE_DEPTH; i++) {
                UsbRequest request = new UsbRequest();
                requests.add(request);
                if (!request.initialize(connection, input)) throw new IOException("USB queue failed");
                ByteBuffer buffer = ByteBuffer.allocateDirect(BUFFER_SIZE);
                request.setClientData(buffer);
                queue(request, buffer);
            }
            if (Thread.currentThread().isInterrupted()) return;
            out(connection, 1, 1, 0, null);
            byte[] samples = new byte[BUFFER_SIZE];
            long lastSamples = SystemClock.elapsedRealtime();
            int skip = 0;
            int preset = agc == null ? -1 : agc.current();
            while (!Thread.currentThread().isInterrupted()) {
                if (agc != null && agc.current() != preset) {
                    int next = agc.current();
                    if (AutoGain.amp(preset) != 0) out(connection, 17, 0, 0, null);
                    gain(connection, 19, AutoGain.LNA[next]);
                    gain(connection, 20, AutoGain.VGA[next]);
                    if (AutoGain.amp(next) != 0) out(connection, 17, 1, 0, null);
                    android.util.Log.i("CellScope", "AUTO " + AutoGain.NAMES[preset] + " -> " + AutoGain.NAMES[next]);
                    preset = next;
                    skip = QUEUE_DEPTH + 1;
                }
                if (desiredFreq != null) {
                    int wanted = desiredFreq.get();
                    if (wanted != current && wanted >= 1000 && wanted <= 6000000) {
                        setFreq(connection, wanted);
                        current = wanted;
                        if (activeFreq != null) activeFreq.set(current);
                        skip = QUEUE_DEPTH + 1;
                    }
                }
                UsbRequest ready;
                try {
                    ready = connection.requestWait(350);
                } catch (TimeoutException timeout) {
                    ready = null;
                }
                if (ready == null) {
                    if (SystemClock.elapsedRealtime() - lastSamples > 2500)
                        throw new IOException("No data. Check USB power.");
                    continue;
                }
                ByteBuffer buffer = (ByteBuffer)ready.getClientData();
                int length = buffer.position();
                if ((length & 1) != 0) throw new IOException("Invalid sample");
                buffer.flip();
                buffer.get(samples, 0, length);
                buffer.clear();
                queue(ready, buffer);
                if (length == 0 && SystemClock.elapsedRealtime()-lastSamples>2500) throw new IOException("Empty USB stream");
                if (length > 0) {
                    lastSamples = SystemClock.elapsedRealtime();
                    if (skip > 0) {
                        skip--;
                    } else {
                        receiver.accept(samples, length);
                    }
                }
            }
        } finally {
            if (claimed) connection.controlTransfer(0x40, 1, 0, 0, null, 0, 350);
            for (UsbRequest request : requests) {
                request.cancel();
                request.close();
            }
            if (claimed) connection.releaseInterface(usbInterface);
            connection.close();
        }
    }

    private static void setFreq(UsbDeviceConnection connection, int center) throws IOException {
        long hz = Math.min(6_000_000_000L, center * 1000L + 15625L);
        out(connection, 16, 0, 0, words((int)(hz / 1000000L), (int)(hz % 1000000L)));
    }

    private static byte[] words(int first, int second) {
        return ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(first).putInt(second).array();
    }

    private static void queue(UsbRequest request, ByteBuffer buffer) throws IOException {
        if (!request.queue(buffer)) throw new IOException("USB stream lost");
    }

    private static void out(UsbDeviceConnection connection, int request, int value,
                            int index, byte[] data) throws IOException {
        int count = data == null ? 0 : data.length;
        if (connection.controlTransfer(0x40, request, value, index, data, count, 750) != count)
            throw new IOException("USB request failed " + request);
    }

    private static void gain(UsbDeviceConnection connection, int request, int value) throws IOException {
        byte[] result = new byte[1];
        if (connection.controlTransfer(0xc0, request, 0, value, result, 1, 750) != 1 || result[0] == 0)
            throw new IOException("Gain rejected");
    }
}
