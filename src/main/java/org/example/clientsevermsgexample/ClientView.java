package org.example.clientsevermsgexample;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

public class ClientView extends AbstractChatView {
    private static final long RETRY_DELAY_MILLIS = 1000L;

    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicBoolean connecting = new AtomicBoolean(false);

    private volatile Socket socket;
    private volatile BufferedReader reader;
    private volatile PrintWriter writer;

    @Override
    protected void initializeChat() {
        addSystemMessage("Client will connect through localhost only.");
        startConnectionLoop();
    }

    @Override
    protected boolean sendMessage(String message) {
        PrintWriter currentWriter = writer;
        if (currentWriter == null) {
            addSystemMessage("Not connected to the localhost server yet.");
            return false;
        }

        currentWriter.println(message);
        if (currentWriter.checkError()) {
            addSystemMessage("The message could not be sent.");
            reconnectAfterDrop();
            return false;
        }

        return true;
    }

    @Override
    protected void shutdown() {
        running.set(false);
        clearConnection();
    }

    private void startConnectionLoop() {
        if (!running.get() || !connecting.compareAndSet(false, true)) {
            return;
        }

        Thread connectThread = new Thread(() -> {
            boolean waitingMessageShown = false;

            try {
                while (running.get() && writer == null) {
                    try {
                        Socket newSocket = new Socket(InetAddress.getLoopbackAddress(), LocalChatConfig.PORT);
                        newSocket.setTcpNoDelay(true);

                        synchronized (this) {
                            socket = newSocket;
                            reader = new BufferedReader(new InputStreamReader(newSocket.getInputStream(), StandardCharsets.UTF_8));
                            writer = new PrintWriter(new OutputStreamWriter(newSocket.getOutputStream(), StandardCharsets.UTF_8), true);
                        }

                        addSystemMessage("Connected to localhost:" + LocalChatConfig.PORT + ".");
                        startReaderThread();
                        return;
                    } catch (IOException connectionError) {
                        if (!waitingMessageShown) {
                            addSystemMessage("Waiting for localhost:" + LocalChatConfig.PORT + "...");
                            waitingMessageShown = true;
                        }

                        sleepQuietly();
                    }
                }
            } finally {
                connecting.set(false);
            }
        }, "localhost-chat-client-connect");

        connectThread.setDaemon(true);
        connectThread.start();
    }

    private void startReaderThread() {
        Thread readerThread = new Thread(this::listenForMessages, "localhost-chat-client-read");
        readerThread.setDaemon(true);
        readerThread.start();
    }

    private void listenForMessages() {
        try {
            BufferedReader currentReader = reader;
            String incomingMessage;
            while (running.get() && currentReader != null && (incomingMessage = currentReader.readLine()) != null) {
                addPeerMessage(incomingMessage);
            }
        } catch (IOException readError) {
            if (running.get()) {
                addSystemMessage("The localhost connection was interrupted.");
            }
        } finally {
            reconnectAfterDrop();
        }
    }

    private void reconnectAfterDrop() {
        clearConnection();

        if (!running.get()) {
            return;
        }

        addSystemMessage("Reconnecting to localhost...");
        startConnectionLoop();
    }

    private synchronized void clearConnection() {
        closeQuietly(socket);

        if (writer != null) {
            writer.close();
        }

        closeQuietly(reader);

        reader = null;
        writer = null;
        socket = null;
    }

    private void sleepQuietly() {
        try {
            Thread.sleep(RETRY_DELAY_MILLIS);
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
        }
    }

    private void closeQuietly(Closeable resource) {
        if (resource == null) {
            return;
        }

        try {
            resource.close();
        } catch (IOException ignored) {
        }
    }
}
