package mcp.transport;

import mcp.protocol.JsonRpcCodec;
import mcp.protocol.JsonRpcMessage;
import mcp.protocol.JsonRpcException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.util.function.Consumer;

public class StdioTransport implements Transport
{
    private static final Logger log = LoggerFactory.getLogger(StdioTransport.class);

    private final BufferedReader reader;
    private final PrintStream writer;

    private Consumer<JsonRpcMessage> handler;
    private Thread readThread;
    private volatile boolean running = true;

    public StdioTransport()
    {
        this(new BufferedReader(new InputStreamReader(System.in)), System.out);
    }

    public StdioTransport(BufferedReader reader, PrintStream writer)
    {
        this.reader = reader;
        this.writer = writer;
    }

    public void start()
    {
        readThread = new Thread(() ->
        {
            String line;
            try
            {
                while ((line = reader.readLine()) != null && running)
                {
                    log.debug("Received: {}", line);
                    try
                    {
                        JsonRpcMessage message = JsonRpcCodec.decode(line);
                        if (handler != null)
                        {
                            handler.accept(message);
                        }
                    }
                    catch (JsonRpcException e)
                    {
                        log.error("Failed to decode message: {}", e.getMessage());
                    }
                }
            }
            catch (IOException e)
            {
                if (running)
                {
                    throw new TransportException(TransportException.TRANSPORT_ERROR,
                            "Read error: " + e.getMessage(), e);
                }
            }
        });
        readThread.setDaemon(true);
        readThread.start();
    }

    public void send(JsonRpcMessage message)
    {
        String json = JsonRpcCodec.encode(message);
        writer.print(json);
        writer.print('\n');
        writer.flush();
    }

    public void onMessage(Consumer<JsonRpcMessage> handler)
    {
        this.handler = handler;
    }

    public void close()
    {
        this.running = false;
        try
        {
            reader.close();
        }
        catch (IOException e)
        {
            log.warn("Close error: {}", e.getMessage());
        }
    }

    public void await() throws InterruptedException
    {
        if (readThread != null)
        {
            readThread.join();
        }
    }
}
