package mcp.transport;

import mcp.protocol.JsonRpcMessage;

import java.util.function.Consumer;

public interface Transport
{
    void start();
    void send(JsonRpcMessage message);
    void onMessage(Consumer<JsonRpcMessage> handler);
    void close();



}
