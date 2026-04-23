package mcp.resource.resources;

import mcp.resource.McpResource;

public class SystemInfoResource implements McpResource
{
    @Override
    public String getUri()
    {
        return "mcp://system/info";
    }

    @Override
    public String getName()
    {
        return "System Information";
    }

    @Override
    public String getDescription()
    {
        return "Runtime environment information: Java version, OS, available processors, memory";
    }

    @Override
    public String getMimeType()
    {
        return "application/json";
    }

    @Override
    public String read()
    {
        Runtime runtime = Runtime.getRuntime();
        long totalMB = runtime.totalMemory() / (1024 * 1024);
        long freeMB = runtime.freeMemory() / (1024 * 1024);
        long maxMB = runtime.maxMemory() / (1024 * 1024);
        long usedMB = totalMB - freeMB;

        return """
                {
                  "javaVersion": "%s",
                  "javaVendor": "%s",
                  "osName": "%s",
                  "osVersion": "%s",
                  "osArch": "%s",
                  "availableProcessors": %d,
                  "memory": {
                    "usedMB": %d,
                    "totalMB": %d,
                    "maxMB": %d
                  }
                }""".formatted(
                System.getProperty("java.version"),
                System.getProperty("java.vendor"),
                System.getProperty("os.name"),
                System.getProperty("os.version"),
                System.getProperty("os.arch"),
                runtime.availableProcessors(),
                usedMB, totalMB, maxMB);
    }
}
