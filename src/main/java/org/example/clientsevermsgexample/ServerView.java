package org.example.clientsevermsgexample;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

public class ServerView extends AbstractChatView {
    private final AtomicBoolean running = new AtomicBoolean(true);

    private volatile ServerSocket serverSocket;
    private volatile Socket clientSocket;
    private volatile BufferedReader reader;
    private volatile PrintWriter writer;

    @Override
    protected void initializeChat() {
        addSystemMessage("Server is bound to localhost only.");

        Thread serverThread = new Thread(this::runServer, "localhost-chat-server");
        serverThread.setDaemon(true);
        serverThread.start();
    }

    @Override
    protected boolean sendMessage(String message) {
        PrintWriter currentWriter = writer;
        if (currentWriter == null) {
            addSystemMessage("No localhost client is connected.");
            return false;
        }

        currentWriter.println(message);
        if (currentWriter.checkError()) {
            addSystemMessage("The message could not be sent.");
            clearClientConnection();
            return false;
        }

        return true;
    }

    @Override
    protected void shutdown() {
        running.set(false);
        closeQuietly(serverSocket);
        clearClientConnection();
    }

    private void runServer() {
        try (ServerSocket listeningSocket = new ServerSocket(LocalChatConfig.PORT, 1, InetAddress.getLoopbackAddress())) {
            listeningSocket.setReuseAddress(true);
            serverSocket = listeningSocket;
            addSystemMessage("Listening on localhost:" + LocalChatConfig.PORT + ".");

            while (running.get()) {
                addSystemMessage("Waiting for a localhost client...");

                try (Socket acceptedSocket = listeningSocket.accept()) {
                    acceptedSocket.setTcpNoDelay(true);

                    synchronized (this) {
                        clientSocket = acceptedSocket;
                        reader = new BufferedReader(new InputStreamReader(acceptedSocket.getInputStream(), StandardCharsets.UTF_8));
                        writer = new PrintWriter(new OutputStreamWriter(acceptedSocket.getOutputStream(), StandardCharsets.UTF_8), true);
                    }

                    addSystemMessage("Client connected from " + acceptedSocket.getInetAddress().getHostAddress() + ".");

                    String incomingMessage;
                    BufferedReader currentReader = reader;
                    while (running.get() && currentReader != null && (incomingMessage = currentReader.readLine()) != null) {
                        addPeerMessage(incomingMessage);
                    }
                } catch (IOException connectionError) {
                    if (running.get()) {
                        addSystemMessage("Client connection ended.");
                    }
                } finally {
                    boolean hadConnection = clientSocket != null || writer != null || reader != null;
                    clearClientConnection();

                    if (running.get() && hadConnection) {
                        addSystemMessage("Client disconnected.");
                    }
                }
            }
        } catch (IOException serverError) {
            if (running.get()) {
                addSystemMessage("Unable to start the localhost server: " + serverError.getMessage());
            }
        } finally {
            closeQuietly(serverSocket);
            clearClientConnection();
        }
    }

    private synchronized void clearClientConnection() {
        closeQuietly(clientSocket);

        if (writer != null) {
            writer.close();
        }

        closeQuietly(reader);

        reader = null;
        writer = null;
        clientSocket = null;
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
