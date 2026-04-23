package mcp.protocol;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class JsonRpcCodecTest
{
    // ==================== encode 测试 ====================

    @Test
    void encodeRequest()
    {
        JsonRpcRequest request = new JsonRpcRequest(1, "tools/list", Map.of());

        String json = JsonRpcCodec.encode(request);

        // 验证输出的 JSON 包含所有必要字段
        assertTrue(json.contains("\"jsonrpc\":\"2.0\""));
        assertTrue(json.contains("\"method\":\"tools/list\""));
        assertTrue(json.contains("\"id\":1"));
    }

    @Test
    void encodeResponseWithResult()
    {
        JsonRpcResponse response = new JsonRpcResponse(1, "hello", null);

        String json = JsonRpcCodec.encode(response);

        assertTrue(json.contains("\"result\":\"hello\""));
        assertTrue(json.contains("\"id\":1"));
    }

    @Test
    void encodeResponseWithError()
    {
        JsonRpcError error = new JsonRpcError(-32600, "Invalid Request", null);
        JsonRpcResponse response = new JsonRpcResponse(1, null, error);

        String json = JsonRpcCodec.encode(response);

        assertTrue(json.contains("\"code\":-32600"));
        assertTrue(json.contains("\"message\":\"Invalid Request\""));
    }

    @Test
    void encodeNotification()
    {
        JsonRpcNotification notification = new JsonRpcNotification("notifications/initialized", Map.of());

        String json = JsonRpcCodec.encode(notification);

        assertTrue(json.contains("\"method\":\"notifications/initialized\""));
        // notification 不应该有 id 字段
        assertFalse(json.contains("\"id\""));
    }

    // ==================== decode 测试 ====================

    @Test
    void decodeRequest()
    {
        String json = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\",\"params\":{}}";

        JsonRpcMessage msg = JsonRpcCodec.decode(json);

        assertInstanceOf(JsonRpcRequest.class, msg);
        JsonRpcRequest request = (JsonRpcRequest) msg;
        assertEquals(1, request.getId());
        assertEquals("tools/list", request.getMethod());
        assertNotNull(request.getParams());
    }

    @Test
    void decodeRequestWithStringId()
    {
        String json = "{\"jsonrpc\":\"2.0\",\"id\":\"abc\",\"method\":\"tools/call\",\"params\":{}}";

        JsonRpcMessage msg = JsonRpcCodec.decode(json);

        assertInstanceOf(JsonRpcRequest.class, msg);
        JsonRpcRequest request = (JsonRpcRequest) msg;
        assertEquals("abc", request.getId());
    }

    @Test
    void decodeResponseWithResult()
    {
        String json = "{\"jsonrpc\":\"2.0\",\"id\":1,\"result\":{\"tools\":[]}}";

        JsonRpcMessage msg = JsonRpcCodec.decode(json);

        assertInstanceOf(JsonRpcResponse.class, msg);
        JsonRpcResponse response = (JsonRpcResponse) msg;
        assertEquals(1, response.getId());
        assertNotNull(response.getResult());
        assertNull(response.getError());
    }

    @Test
    void decodeResponseWithError()
    {
        String json = "{\"jsonrpc\":\"2.0\",\"id\":1,\"error\":{\"code\":-32601,\"message\":\"Method not found\"}}";

        JsonRpcMessage msg = JsonRpcCodec.decode(json);

        assertInstanceOf(JsonRpcResponse.class, msg);
        JsonRpcResponse response = (JsonRpcResponse) msg;
        assertNull(response.getResult());
        assertNotNull(response.getError());
        assertEquals(-32601, response.getError().getCode());
        assertEquals("Method not found", response.getError().getMessage());
    }

    @Test
    void decodeNotification()
    {
        String json = "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\",\"params\":{}}";

        JsonRpcMessage msg = JsonRpcCodec.decode(json);

        assertInstanceOf(JsonRpcNotification.class, msg);
        JsonRpcNotification notification = (JsonRpcNotification) msg;
        assertEquals("notifications/initialized", notification.getMethod());
    }

    // ==================== 异常情况测试 ====================

    @Test
    void decodeInvalidJson()
    {
        assertThrows(RuntimeException.class, () -> JsonRpcCodec.decode("not json"));
    }

    @Test
    void decodeWrongVersion()
    {
        String json = "{\"jsonrpc\":\"1.0\",\"id\":1,\"method\":\"test\"}";

        assertThrows(RuntimeException.class, () -> JsonRpcCodec.decode(json));
    }

    @Test
    void decodeMissingVersion()
    {
        String json = "{\"id\":1,\"method\":\"test\"}";

        assertThrows(RuntimeException.class, () -> JsonRpcCodec.decode(json));
    }

    // ==================== 往返测试（encode → decode 应该还原） ====================

    @Test
    void roundTripRequest()
    {
        JsonRpcRequest original = new JsonRpcRequest(42, "tools/call", Map.of("name", "readFile"));
        String json = JsonRpcCodec.encode(original);

        JsonRpcMessage decoded = JsonRpcCodec.decode(json);

        assertInstanceOf(JsonRpcRequest.class, decoded);
        JsonRpcRequest restored = (JsonRpcRequest) decoded;
        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getMethod(), restored.getMethod());
    }
}
