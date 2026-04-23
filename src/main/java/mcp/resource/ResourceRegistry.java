package mcp.resource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ResourceRegistry
{
    private final Map<String, McpResource> resources = new HashMap<>();

    public void register(McpResource resource)
    {
        resources.put(resource.getUri(), resource);
    }

    public List<Map<String, Object>> listResources()
    {
        List<Map<String, Object>> result = new ArrayList<>();
        for (McpResource resource : resources.values())
        {
            Map<String, Object> map = new HashMap<>();
            map.put("uri", resource.getUri());
            map.put("name", resource.getName());
            map.put("description", resource.getDescription());
            map.put("mimeType", resource.getMimeType());
            result.add(map);
        }
        return result;
    }

    public Map<String, Object> readResource(String uri)
    {
        McpResource resource = resources.get(uri);
        if (resource == null) return null;

        String content = resource.read();
        String mimeType = resource.getMimeType();

        Map<String, Object> contentItem = new HashMap<>();
        contentItem.put("type", isTextMime(mimeType) ? "text" : "blob");

        if (isTextMime(mimeType))
        {
            contentItem.put("text", content);
        }
        else
        {
            contentItem.put("blob", Base64.getEncoder().encodeToString(
                    content.getBytes(StandardCharsets.UTF_8)));
            contentItem.put("mimeType", mimeType);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("contents", List.of(contentItem));
        return result;
    }

    private boolean isTextMime(String mimeType)
    {
        return mimeType != null && (mimeType.startsWith("text/")
                || mimeType.equals("application/json")
                || mimeType.equals("application/xml")
                || mimeType.equals("application/yaml"));
    }

    public static String readFileContent(String filePath)
    {
        try
        {
            Path path = Paths.get(filePath);
            if (!Files.exists(path)) return "(File not found: " + filePath + ")";
            return Files.readString(path, StandardCharsets.UTF_8);
        }
        catch (Exception e)
        {
            return "(Failed to read file: " + e.getMessage() + ")";
        }
    }
}
