package com.example.campussuperapp;

import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SocketClient {

    // ====== YAHAN APNA LAPTOP KA IP LIKHEIN (NetBeans server ke console se) ======
    private static final String SERVER_HOST = "192.168.0.103";
    private static final int SERVER_PORT = 5050;

    public interface Callback {
        // reply null ho to matlab server se jawab nahi aaya
        void onResult(String reply);
    }

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public void send(String message, Callback callback) {
        executor.execute(() -> {
            String reply = null;
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(SERVER_HOST, SERVER_PORT), 5000);
                socket.setSoTimeout(5000);
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out.println(message);
                reply = in.readLine();
            } catch (IOException e) {
                e.printStackTrace();
            }

            final String result = reply;
            mainHandler.post(() -> callback.onResult(result));
        });
    }

    public void shutdown() {
        executor.shutdownNow();
    }
}