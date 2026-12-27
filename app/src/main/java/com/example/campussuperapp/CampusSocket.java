package com.example.campussuperapp;

import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.UUID;

public class CampusSocket {

    // Emulator: "10.0.2.2". Real phone by USB: "127.0.0.1" + adb reverse tcp:5000 tcp:5000
    // Real phone by Wi-Fi: your laptop's Wi-Fi IP, e.g. "192.168.1.5"
    public static final String HOST = "192.168.100.16";

    public static final int PORT = 5000;

    private static final int CONNECT_TIMEOUT_MS = 3000;
    private static final int READ_TIMEOUT_MS = 3000;
    private static final int PING_INTERVAL_MS = 10000;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    // Identifies this app installation (this phone) for the whole time the app process lives.
    private static final String CLIENT_ID = UUID.randomUUID().toString();

    // The open login session, if any.
    private static volatile Socket sessionSocket = null;

    public interface Reply {
        // reply is the server's answer line, or null if the server could not be reached
        void onReply(String reply);
    }

    // ------------------------------------------------------------------
    // One request, one reply (used by the sign-up screens)
    // ------------------------------------------------------------------
    public static void request(String line, Reply callback) {
        new Thread(() -> {
            String reply = null;
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(HOST, PORT), CONNECT_TIMEOUT_MS);
                socket.setSoTimeout(READ_TIMEOUT_MS);

                BufferedWriter writer = new BufferedWriter(
                        new OutputStreamWriter(socket.getOutputStream()));
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(socket.getInputStream()));

                writer.write(line);
                writer.newLine();
                writer.flush();

                reply = reader.readLine();
            } catch (IOException e) {
                reply = null;   // server offline or unreachable
            }
            final String result = reply;
            MAIN.post(() -> callback.onReply(result));
        }).start();
    }

    // ------------------------------------------------------------------
    // Login session (used by the sign-in screens)
    //
    // Asks the server "may this account log in?". If the answer is OK, the
    // connection stays open and a PING is sent every 10 seconds so the
    // server knows this phone is still using the app.
    // The callback gets "OK", "ERROR|reason", or null if the server is offline.
    // ------------------------------------------------------------------
    public static void startSession(String role, String email, Reply callback) {
        endSession();   // close any earlier session of this phone first

        new Thread(() -> {
            Socket socket = new Socket();
            BufferedWriter writer = null;
            String reply = null;

            try {
                socket.connect(new InetSocketAddress(HOST, PORT), CONNECT_TIMEOUT_MS);
                socket.setSoTimeout(READ_TIMEOUT_MS);

                writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(socket.getInputStream()));

                writer.write("LOGIN|" + role + "|" + clean(email) + "|" + CLIENT_ID);
                writer.newLine();
                writer.flush();

                reply = reader.readLine();
            } catch (IOException e) {
                reply = null;   // server offline or unreachable
            }

            final String result = reply;
            MAIN.post(() -> callback.onReply(result));

            if ("OK".equals(result)) {
                sessionSocket = socket;
                try {
                    while (sessionSocket == socket) {
                        Thread.sleep(PING_INTERVAL_MS);
                        if (sessionSocket != socket) break;
                        writer.write("PING");
                        writer.newLine();
                        writer.flush();
                    }
                } catch (IOException | InterruptedException e) {
                    // connection lost or session ended
                }
            }

            try { socket.close(); } catch (IOException ignored) { }
            if (sessionSocket == socket) sessionSocket = null;
        }).start();
    }

    // Closes the login session. The server then frees the account at once.
    // (Optional: call this in a Sign Out button.)
    public static void endSession() {
        final Socket socket = sessionSocket;
        sessionSocket = null;
        if (socket != null) {
            new Thread(() -> {
                try { socket.close(); } catch (IOException ignored) { }
            }).start();
        }
    }

    // Removes the separator character so a name can never break the message format.
    public static String clean(String text) {
        return text == null ? "" : text.replace("|", " ").trim();
    }
}