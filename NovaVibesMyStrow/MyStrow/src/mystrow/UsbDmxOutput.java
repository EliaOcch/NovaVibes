/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package mystrow;

import com.fazecast.jSerialComm.SerialPort;
import java.util.Arrays;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 *
 * @author allsupport
 */
public class UsbDmxOutput {

    private static final int DMX_BAUD_RATE = 250000;
    private static final int DMX_CHANNELS = 512;
    private static final int REFRESH_RATE_HZ = 30;

    private SerialPort activePort;
    private final byte[] universeData = new byte[DMX_CHANNELS];
    private final byte[] dmxPacket = new byte[1 + DMX_CHANNELS];
    private ScheduledExecutorService senderExecutor;

    public static String[] listAvailablePorts() {
        SerialPort[] ports = SerialPort.getCommPorts();
        if (ports == null || ports.length == 0) {
            return new String[0];
        }
        String[] names = new String[ports.length];
        for (int i = 0; i < ports.length; i++) {
            names[i] = ports[i].getSystemPortName();
        }
        return names;
    }

    public synchronized boolean connect(String portName) {
        if (portName == null || portName.isBlank()) {
            return false;
        }

        disconnect();

        SerialPort port = SerialPort.getCommPort(portName);
        if (port == null) {
            return false;
        }

        port.setComPortParameters(
                DMX_BAUD_RATE,
                8,
                SerialPort.TWO_STOP_BITS,
                SerialPort.NO_PARITY
        );
        port.setComPortTimeouts(SerialPort.TIMEOUT_WRITE_BLOCKING, 50, 50);

        if (!port.openPort()) {
            return false;
        }

        activePort = port;
        startTransmissionLoop();
        return true;
    }

    public synchronized void disconnect() {
        stopTransmissionLoop();

        if (activePort != null) {
            if (activePort.isOpen()) {
                activePort.closePort();
            }
            activePort = null;
        }
    }

    public synchronized boolean isConnected() {
        return activePort != null && activePort.isOpen();
    }

    public synchronized void updateUniverse(byte[] newUniverse) {
        if (newUniverse == null) {
            return;
        }
        Arrays.fill(universeData, (byte) 0);
        int length = Math.min(newUniverse.length, DMX_CHANNELS);
        System.arraycopy(newUniverse, 0, universeData, 0, length);
    }

    private void startTransmissionLoop() {
        stopTransmissionLoop();
        long periodMs = 1000L / REFRESH_RATE_HZ;
        senderExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "MyStrow-DMX-Sender");
            t.setDaemon(true);
            return t;
        });
        senderExecutor.scheduleAtFixedRate(this::sendDmxFrameSafe, 0, periodMs, TimeUnit.MILLISECONDS);
    }

    private void stopTransmissionLoop() {
        if (senderExecutor != null) {
            senderExecutor.shutdownNow();
            senderExecutor = null;
        }
    }

    private synchronized void sendDmxFrameSafe() {
        if (activePort == null || !activePort.isOpen()) {
            return;
        }

        dmxPacket[0] = 0x00;
        System.arraycopy(universeData, 0, dmxPacket, 1, DMX_CHANNELS);

        try {
            activePort.setBreak();
            sleepMicros(120);
            activePort.clearBreak();
            sleepMicros(16);

            activePort.writeBytes(dmxPacket, dmxPacket.length);
        } catch (Exception ex) {
            // Evita di interrompere il thread di trasmissione in caso di errori temporanei
        }
    }

    private void sleepMicros(long micros) {
        long millis = micros / 1000L;
        int nanos = (int) ((micros % 1000L) * 1000L);
        try {
            Thread.sleep(millis, nanos);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}