
package mcp.protocol;

import com.fasterxml.jackson.annotation.JsonInclude;

/*
 * JSON-RPC Response
 * {
 *   "jsonrpc": "2.0",
 *   "result": 39,
 *   "id": 1
 * }

 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class JsonRpcResponse extends JsonRpcMessage
{
    Object id;
    Object result;
    JsonRpcError error;

    public JsonRpcResponse()
    {
    }
    public JsonRpcResponse(Object id, Object result, JsonRpcError error)
    {
        this.id = id;
        this.result = result;
        this.error = error;
    }
    public Object getId()
    {
        return id;
    }

    public Object getResult()
    {
        return result;
    }

    public JsonRpcError getError()
    {
        return error;
    }
    public void setId(Object id)
    {
        this.id = id;
    }
    public void setResult(Object result)
    {
        this.result = result;
    }

    public void setError(JsonRpcError error)
    {
        this.error = error;
    }
}
