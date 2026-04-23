package mcp.resource.resources;

import mcp.resource.McpResource;
import mcp.resource.ResourceRegistry;

import java.nio.file.Path;
import java.nio.file.Paths;

public class ProjectFileResource implements McpResource
{
    private final String fileName;
    private final String displayName;
    private final String description;

    public ProjectFileResource(String fileName, String displayName, String description)
    {
        this.fileName = fileName;
        this.displayName = displayName;
        this.description = description;
    }

    @Override
    public String getUri()
    {
        return "mcp://project/" + fileName;
    }

    @Override
    public String getName()
    {
        return displayName;
    }

    @Override
    public String getDescription()
    {
        return description;
    }

    @Override
    public String getMimeType()
    {
        if (fileName.endsWith(".json")) return "application/json";
        if (fileName.endsWith(".xml")) return "application/xml";
        if (fileName.endsWith(".yaml") || fileName.endsWith(".yml")) return "application/yaml";
        return "text/plain";
    }

    @Override
    public String read()
    {
        Path path = resolveProjectFile();
        return ResourceRegistry.readFileContent(path.toString());
    }

    private Path resolveProjectFile()
    {
        String cwd = System.getProperty("user.dir");
        return Paths.get(cwd, fileName).toAbsolutePath().normalize();
    }
}
