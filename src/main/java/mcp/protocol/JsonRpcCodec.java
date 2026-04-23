package mcp.protocol;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;

public class JsonRpcCodec
{
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static String encode(JsonRpcMessage message)
    {
        try
        {
            return MAPPER.writeValueAsString(message);
        }
        catch (JsonProcessingException e)
        {
            throw new JsonRpcException(JsonRpcException.INTERNAL_ERROR,
                    "Failed to encode JSON-RPC message", e);
        }
    }

    public static JsonRpcMessage decode(String json)
    {
        Map<String, Object> map = parseToMap(json);
        validateVersion(map);

        boolean hasMethod = map.containsKey("method");
        boolean hasId = map.containsKey("id");
        boolean hasResult = map.containsKey("result");
        boolean hasError = map.containsKey("error");

        if (hasMethod && hasId)
        {
            return MAPPER.convertValue(map, JsonRpcRequest.class);
        }
        else if (hasMethod)
        {
            return MAPPER.convertValue(map, JsonRpcNotification.class);
        }
        else if (hasResult || hasError)
        {
            return MAPPER.convertValue(map, JsonRpcResponse.class);
        }
        else
        {
            throw new JsonRpcException(JsonRpcException.INVALID_REQUEST,
                    "Cannot determine message type from fields: " + map.keySet());
        }
    }

    private static Map<String, Object> parseToMap(String json)
    {
        try
        {
            return MAPPER.readValue(json, new TypeReference<Map<String, Object>>() {});
        }
        catch (JsonProcessingException e)
        {
            throw new JsonRpcException(JsonRpcException.INVALID_JSON,
                    "Invalid JSON: " + json, e);
        }
    }

    private static void validateVersion(Map<String, Object> map)
    {
        Object version = map.get("jsonrpc");
        if (!"2.0".equals(version))
        {
            throw new JsonRpcException(JsonRpcException.INVALID_REQUEST,
                    "Unsupported JSON-RPC version: " + version);
        }
    }
}
