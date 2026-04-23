package mcp.transport;

import mcp.protocol.JsonRpcRequest;
import mcp.protocol.JsonRpcMessage;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class StdioTransportTest
{
    // ==================== send 测试 ====================

    @Test
    void sendWritesJsonToOutput()
    {
        // 用 ByteArrayOutputStream 模拟 stdout
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream writer = new PrintStream(output);
        BufferedReader reader = new BufferedReader(new InputStreamReader(
            new ByteArrayInputStream("".getBytes())));

        StdioTransport transport = new StdioTransport(reader, writer);
        JsonRpcRequest request = new JsonRpcRequest(1, "tools/list", Map.of());

        transport.send(request);

        String result = output.toString();
        assertTrue(result.contains("\"jsonrpc\":\"2.0\""));
        assertTrue(result.contains("\"method\":\"tools/list\""));
        assertTrue(result.contains("\"id\":1"));
    }

    // ==================== receive 测试 ====================

    @Test
    void startReadsInputAndCallsHandler() throws Exception
    {
        // 模拟 stdin 输入一条 JSON-RPC Request
        String input = "{\"jsonrpc\":\"2.0\",\"id\":42,\"method\":\"test/method\",\"params\":{}}\n";
        BufferedReader reader = new BufferedReader(new InputStreamReader(
            new ByteArrayInputStream(input.getBytes())));
        PrintStream writer = new PrintStream(new ByteArrayOutputStream());

        StdioTransport transport = new StdioTransport(reader, writer);

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<JsonRpcMessage> received = new AtomicReference<>();

        transport.onMessage(msg ->
        {
            received.set(msg);
            latch.countDown();
        });

        transport.start();

        assertTrue(latch.await(2, TimeUnit.SECONDS), "Handler was not called within timeout");
        transport.close();

        JsonRpcMessage msg = received.get();
        assertInstanceOf(JsonRpcRequest.class, msg);
        JsonRpcRequest req = (JsonRpcRequest) msg;
        assertEquals(42, req.getId());
        assertEquals("test/method", req.getMethod());
    }

    @Test
    void startReceivesMultipleMessages() throws Exception
    {
        String input =
            "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"first\",\"params\":{}}\n" +
            "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"second\",\"params\":{}}\n";
        BufferedReader reader = new BufferedReader(new InputStreamReader(
            new ByteArrayInputStream(input.getBytes())));
        PrintStream writer = new PrintStream(new ByteArrayOutputStream());

        StdioTransport transport = new StdioTransport(reader, writer);

        CountDownLatch latch = new CountDownLatch(2);
        AtomicReference<Integer> count = new AtomicReference<>(0);

        transport.onMessage(msg ->
        {
            count.set(count.get() + 1);
            latch.countDown();
        });

        transport.start();

        assertTrue(latch.await(2, TimeUnit.SECONDS), "Did not receive all messages");
        transport.close();
        assertEquals(2, count.get());
    }

    // ==================== close 测试 ====================

    @Test
    void closeDoesNotThrow()
    {
        BufferedReader reader = new BufferedReader(new InputStreamReader(
            new ByteArrayInputStream("".getBytes())));
        PrintStream writer = new PrintStream(new ByteArrayOutputStream());

        StdioTransport transport = new StdioTransport(reader, writer);
        transport.onMessage(msg -> {});
        transport.start();

        assertDoesNotThrow(transport::close);
    }

    // ==================== 往返测试 ====================

    @Test
    void sendAndReceiveRoundTrip() throws Exception
    {
        // 用管道连接：A 发送 → 管道 → B 接收
        java.io.PipedOutputStream pipeOut = new java.io.PipedOutputStream();
        java.io.PipedInputStream pipeIn = new java.io.PipedInputStream(pipeOut);

        // Transport B：从管道读，写到一个空的输出
        BufferedReader receiverReader = new BufferedReader(new InputStreamReader(pipeIn));
        ByteArrayOutputStream receiverOutput = new ByteArrayOutputStream();
        StdioTransport receiver = new StdioTransport(receiverReader, new PrintStream(receiverOutput));

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<JsonRpcMessage> received = new AtomicReference<>();

        receiver.onMessage(msg ->
        {
            received.set(msg);
            latch.countDown();
        });
        receiver.start();

        // 模拟发送端：直接往管道写 JSON
        String json = "{\"jsonrpc\":\"2.0\",\"id\":99,\"method\":\"roundTrip\",\"params\":{}}\n";
        pipeOut.write(json.getBytes());
        pipeOut.flush();

        assertTrue(latch.await(2, TimeUnit.SECONDS), "Round trip message not received");

        // 先关管道输出端，让 receiver 的 readLine() 读到 EOF 自动退出
        pipeOut.close();
        Thread.sleep(100);
        receiver.close();

        JsonRpcMessage msg = received.get();
        assertInstanceOf(JsonRpcRequest.class, msg);
        assertEquals(99, ((JsonRpcRequest) msg).getId());
        assertEquals("roundTrip", ((JsonRpcRequest) msg).getMethod());
    }
}
