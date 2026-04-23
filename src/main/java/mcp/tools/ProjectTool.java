package mcp.tools;

import mcp.tool.Tool;
import mcp.tool.ToolParam;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ProjectTool
{
    private static final Set<String> IGNORED_DIRS = Set.of(
            ".git", "node_modules", "target", "build", "dist", ".idea", ".vscode",
            "__pycache__", ".gradle", ".mvn", "out", "bin", ".next", ".nuxt",
            "vendor", "Pods", ".cache", ".tox", "venv", ".venv", "env",
            ".settings", ".project", ".classpath", ".factorypath", ".claude"
    );

    private static final Set<String> SOURCE_EXTENSIONS = Set.of(
            ".java", ".kt", ".scala", ".py", ".js", ".ts", ".tsx", ".jsx",
            ".go", ".rs", ".c", ".cpp", ".h", ".hpp", ".cs", ".rb", ".php",
            ".swift", ".m", ".vue", ".svelte", ".groovy"
    );

    private static final Set<String> CONFIG_FILE_NAMES = Set.of(
            "pom.xml", "build.gradle", "build.gradle.kts", "package.json",
            "requirements.txt", "Cargo.toml", "go.mod", "Gemfile",
            "Dockerfile", "docker-compose.yml", "docker-compose.yaml",
            "Makefile", "CMakeLists.txt", "application.yml", "application.yaml",
            "application.properties", "logback.xml", "logback-spring.xml"
    );

    private static final Pattern JAVA_CLASS_PATTERN = Pattern.compile(
            "^[\\s]*(public|private|protected)?\\s*(abstract\\s+)?(class|interface|enum|record)\\s+(\\w+)",
            Pattern.MULTILINE);

    private static final Pattern JAVA_METHOD_PATTERN = Pattern.compile(
            "^[\\s]*(public|private|protected)\\s+[\\w<>\\[\\],\\s]+\\s+(\\w+)\\s*\\(",
            Pattern.MULTILINE);

    private static final Pattern MAVEN_DEP_PATTERN = Pattern.compile(
            "<groupId>([^<]+)</groupId>\\s*<artifactId>([^<]+)</artifactId>");

    private static final int MAX_TREE_DEPTH = 5;
    private static final int MAX_CHILDREN_PER_DIR = 40;

    // ==================== Tool Entry Points ====================

    @Tool(name = "analyzeProject",
            description = "全方位分析项目含金量：扫描项目结构、读取配置和源码、统计代码量，按2026互联网大厂标准进行九阶段项目审计。传入项目根目录绝对路径即可使用。")
    public String analyzeProject(
            @ToolParam(name = "projectPath", description = "要分析的项目根目录绝对路径")
            String projectPath)
    {
        try
        {
            Path root = Paths.get(projectPath).toAbsolutePath().normalize();
            if (!Files.exists(root) || !Files.isDirectory(root))
            {
                return "Error: path does not exist or is not a directory - " + projectPath;
            }

            ProjectAnalysis analysis = analyze(root);
            return buildAuditPrompt(analysis, root.getFileName().toString());
        }
        catch (Exception e)
        {
            return "Analysis failed: " + e.getMessage();
        }
    }

    @Tool(name = "codeStats",
            description = "统计项目的代码量：按语言分类统计文件数、代码行数、空行数、注释行数")
    public String codeStats(
            @ToolParam(name = "projectPath", description = "要分析的项目根目录绝对路径")
            String projectPath)
    {
        try
        {
            Path root = Paths.get(projectPath).toAbsolutePath().normalize();
            if (!Files.exists(root)) return "Error: path not found - " + projectPath;

            Map<String, LanguageStats> stats = computeLanguageStats(root);
            return formatStats(stats);
        }
        catch (Exception e)
        {
            return "Stats failed: " + e.getMessage();
        }
    }

    @Tool(name = "dependencyAnalysis",
            description = "分析项目依赖：从pom.xml或build.gradle中提取依赖列表，识别框架和库")
    public String dependencyAnalysis(
            @ToolParam(name = "projectPath", description = "要分析的项目根目录绝对路径")
            String projectPath)
    {
        try
        {
            Path root = Paths.get(projectPath).toAbsolutePath().normalize();
            if (!Files.exists(root)) return "Error: path not found - " + projectPath;

            List<String> deps = extractDependencies(root);
            if (deps.isEmpty()) return "No dependencies found (no pom.xml or build.gradle detected)";

            StringBuilder sb = new StringBuilder();
            sb.append("Found ").append(deps.size()).append(" dependencies:\n\n");
            for (String dep : deps)
            {
                sb.append("- ").append(dep).append("\n");
            }

            sb.append("\n").append(categorizeDependencies(deps));
            return sb.toString();
        }
        catch (Exception e)
        {
            return "Dependency analysis failed: " + e.getMessage();
        }
    }

    @Tool(name = "complexityReport",
            description = "分析代码复杂度：统计类数量、方法数量、平均方法密度、最大文件行数等指标")
    public String complexityReport(
            @ToolParam(name = "projectPath", description = "要分析的项目根目录绝对路径")
            String projectPath)
    {
        try
        {
            Path root = Paths.get(projectPath).toAbsolutePath().normalize();
            if (!Files.exists(root)) return "Error: path not found - " + projectPath;

            List<Path> javaFiles = findSourceFiles(root, ".java");
            if (javaFiles.isEmpty()) return "No Java source files found";

            ComplexityMetrics metrics = computeComplexity(root, javaFiles);
            return formatComplexity(metrics);
        }
        catch (Exception e)
        {
            return "Complexity analysis failed: " + e.getMessage();
        }
    }

    @Tool(name = "engineeringCheck",
            description = "检查项目工程化程度：是否有CI/CD、Docker、测试、日志、多环境配置等")
    public String engineeringCheck(
            @ToolParam(name = "projectPath", description = "要分析的项目根目录绝对路径")
            String projectPath)
    {
        try
        {
            Path root = Paths.get(projectPath).toAbsolutePath().normalize();
            if (!Files.exists(root)) return "Error: path not found - " + projectPath;

            return checkEngineering(root);
        }
        catch (Exception e)
        {
            return "Engineering check failed: " + e.getMessage();
        }
    }

    // ==================== Core Analysis Engine ====================

    private ProjectAnalysis analyze(Path root) throws IOException
    {
        ProjectAnalysis a = new ProjectAnalysis();
        a.dirTree = buildDirectoryTree(root);
        a.configContents = readConfigFiles(root);
        a.readmeContent = readReadme(root);
        a.languageStats = computeLanguageStats(root);
        a.testFiles = detectTests(root);
        a.engineering = checkEngineering(root);
        a.dependencies = extractDependencies(root);

        List<Path> javaFiles = findSourceFiles(root, ".java");
        if (!javaFiles.isEmpty())
        {
            a.complexity = computeComplexity(root, javaFiles);
        }
        return a;
    }

    // ==================== Directory Tree ====================

    private boolean isIgnored(Path path, Path root)
    {
        Path relative = root.relativize(path);
        for (int i = 0; i < relative.getNameCount(); i++)
        {
            if (IGNORED_DIRS.contains(relative.getName(i).toString())) return true;
        }
        return false;
    }

    private String buildDirectoryTree(Path root) throws IOException
    {
        StringBuilder sb = new StringBuilder();
        sb.append(root.getFileName()).append("/\n");
        buildTreeRecursive(root, root, "", 0, sb);
        return sb.toString();
    }

    private void buildTreeRecursive(Path dir, Path root, String prefix, int depth,
                                     StringBuilder sb) throws IOException
    {
        if (depth >= MAX_TREE_DEPTH)
        {
            sb.append(prefix).append("... (depth limit)\n");
            return;
        }

        try (Stream<Path> stream = Files.list(dir))
        {
            List<Path> children = stream
                    .filter(p -> !isIgnored(p, root))
                    .filter(p -> {
                        String name = p.getFileName().toString();
                        return !name.endsWith(".class") && !name.endsWith(".jar")
                                && !name.endsWith(".iml") && !name.endsWith(".war");
                    })
                    .sorted(Comparator.comparing((Path p) -> !Files.isDirectory(p))
                            .thenComparing(p -> p.getFileName().toString()))
                    .limit(MAX_CHILDREN_PER_DIR)
                    .collect(Collectors.toList());

            for (int i = 0; i < children.size(); i++)
            {
                Path child = children.get(i);
                boolean isLast = (i == children.size() - 1);
                String connector = isLast ? "└── " : "├── ";
                String childPrefix = isLast ? "    " : "│   ";

                sb.append(prefix).append(connector).append(child.getFileName());
                if (Files.isDirectory(child))
                {
                    sb.append("/");
                    try (Stream<Path> childStream = Files.list(child))
                    {
                        long count = childStream.filter(p -> !isIgnored(p, root)).count();
                        if (count > 20) sb.append(" (").append(count).append(" items)");
                    }
                }
                sb.append("\n");

                if (Files.isDirectory(child) && depth < MAX_TREE_DEPTH - 1)
                {
                    buildTreeRecursive(child, root, prefix + childPrefix, depth + 1, sb);
                }
            }
        }
    }

    // ==================== Code Statistics ====================

    private Map<String, LanguageStats> computeLanguageStats(Path root) throws IOException
    {
        Map<String, LanguageStats> stats = new TreeMap<>();

        try (Stream<Path> stream = Files.walk(root))
        {
            List<Path> sourceFiles = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> !isIgnored(p, root))
                    .filter(p -> {
                        String name = p.getFileName().toString();
                        int dot = name.lastIndexOf('.');
                        return dot >= 0 && SOURCE_EXTENSIONS.contains(name.substring(dot).toLowerCase());
                    })
                    .collect(Collectors.toList());

            for (Path file : sourceFiles)
            {
                String ext = getExtension(file);
                LanguageStats ls = stats.computeIfAbsent(ext, k -> new LanguageStats());

                try
                {
                    List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
                    ls.fileCount++;
                    for (String line : lines)
                    {
                        ls.totalLines++;
                        String trimmed = line.trim();
                        if (trimmed.isEmpty()) ls.blankLines++;
                        else if (trimmed.startsWith("//") || trimmed.startsWith("/*")
                                || trimmed.startsWith("*") || trimmed.startsWith("#"))
                            ls.commentLines++;
                    }
                }
                catch (Exception ignored) {}
            }
        }
        return stats;
    }

    private String formatStats(Map<String, LanguageStats> stats)
    {
        StringBuilder sb = new StringBuilder();
        long totalFiles = 0, totalLines = 0, totalBlank = 0, totalComment = 0;

        sb.append("| Language | Files | Total Lines | Code Lines | Comment Lines | Blank Lines |\n");
        sb.append("|----------|-------|-------------|------------|---------------|-------------|\n");

        for (var entry : stats.entrySet())
        {
            LanguageStats ls = entry.getValue();
            long codeLines = ls.totalLines - ls.blankLines - ls.commentLines;
            sb.append(String.format("| %s | %d | %d | %d | %d | %d |\n",
                    entry.getKey(), ls.fileCount, ls.totalLines, codeLines, ls.commentLines, ls.blankLines));
            totalFiles += ls.fileCount;
            totalLines += ls.totalLines;
            totalBlank += ls.blankLines;
            totalComment += ls.commentLines;
        }

        sb.append(String.format("\n**Total**: %d files, %d lines (%d code, %d comment, %d blank)\n",
                totalFiles, totalLines, totalLines - totalBlank - totalComment, totalComment, totalBlank));

        return sb.toString();
    }

    // ==================== Complexity Metrics ====================

    private ComplexityMetrics computeComplexity(Path root, List<Path> javaFiles)
    {
        ComplexityMetrics m = new ComplexityMetrics();
        m.javaFileCount = javaFiles.size();

        for (Path file : javaFiles)
        {
            try
            {
                String content = Files.readString(file, StandardCharsets.UTF_8);
                List<String> lines = content.lines().toList();
                int lineCount = lines.size();

                m.totalLines += lineCount;
                if (lineCount > m.maxFileLines)
                {
                    m.maxFileLines = lineCount;
                    m.maxFile = root.relativize(file).toString();
                }
                if (lineCount > 300) m.filesOver300Lines++;

                Matcher classMatcher = JAVA_CLASS_PATTERN.matcher(content);
                while (classMatcher.find()) m.classCount++;

                Matcher methodMatcher = JAVA_METHOD_PATTERN.matcher(content);
                while (methodMatcher.find()) m.methodCount++;
            }
            catch (Exception ignored) {}
        }

        if (m.javaFileCount > 0)
        {
            m.avgLinesPerFile = (double) m.totalLines / m.javaFileCount;
            m.avgMethodsPerClass = m.classCount > 0 ? (double) m.methodCount / m.classCount : 0;
        }
        return m;
    }

    private String formatComplexity(ComplexityMetrics m)
    {
        StringBuilder sb = new StringBuilder();
        sb.append("## Code Complexity Report\n\n");
        sb.append("| Metric | Value |\n");
        sb.append("|--------|-------|\n");
        sb.append(String.format("| Java source files | %d |\n", m.javaFileCount));
        sb.append(String.format("| Total lines | %d |\n", m.totalLines));
        sb.append(String.format("| Class/interface/enum count | %d |\n", m.classCount));
        sb.append(String.format("| Method count | %d |\n", m.methodCount));
        sb.append(String.format("| Avg lines per file | %.1f |\n", m.avgLinesPerFile));
        sb.append(String.format("| Avg methods per class | %.1f |\n", m.avgMethodsPerClass));
        sb.append(String.format("| Largest file | %s (%d lines) |\n", m.maxFile, m.maxFileLines));
        sb.append(String.format("| Files over 300 lines | %d |\n", m.filesOver300Lines));
        sb.append("\n");

        if (m.filesOver300Lines > 0)
        {
            sb.append("Warning: ").append(m.filesOver300Lines)
              .append(" file(s) exceed 300 lines, consider splitting.\n");
        }
        if (m.avgMethodsPerClass > 15)
        {
            sb.append("Warning: Average methods per class is high (").append(String.format("%.1f", m.avgMethodsPerClass))
              .append("), some classes may have too many responsibilities.\n");
        }

        return sb.toString();
    }

    // ==================== Dependency Analysis ====================

    private List<String> extractDependencies(Path root) throws IOException
    {
        List<String> deps = new ArrayList<>();

        Path pomXml = root.resolve("pom.xml");
        if (Files.exists(pomXml))
        {
            deps.addAll(parseMavenDeps(Files.readString(pomXml, StandardCharsets.UTF_8)));
        }

        Path buildGradle = root.resolve("build.gradle");
        if (!Files.exists(buildGradle)) buildGradle = root.resolve("build.gradle.kts");
        if (Files.exists(buildGradle))
        {
            deps.addAll(parseGradleDeps(Files.readString(buildGradle, StandardCharsets.UTF_8)));
        }

        return deps;
    }

    private List<String> parseMavenDeps(String pomContent)
    {
        List<String> deps = new ArrayList<>();
        Matcher m = MAVEN_DEP_PATTERN.matcher(pomContent);
        while (m.find())
        {
            deps.add(m.group(1) + ":" + m.group(2));
        }
        return deps;
    }

    private List<String> parseGradleDeps(String gradleContent)
    {
        List<String> deps = new ArrayList<>();
        Pattern p = Pattern.compile("['\"]([^'\"]+)['\"]");
        for (String line : gradleContent.split("\n"))
        {
            String trimmed = line.trim();
            if (trimmed.startsWith("implementation") || trimmed.startsWith("api")
                    || trimmed.startsWith("compile") || trimmed.startsWith("testImplementation"))
            {
                Matcher m = p.matcher(trimmed);
                if (m.find()) deps.add(m.group(1));
            }
        }
        return deps;
    }

    private String categorizeDependencies(List<String> deps)
    {
        Set<String> categories = new LinkedHashSet<>();
        for (String dep : deps)
        {
            String lower = dep.toLowerCase();
            if (lower.contains("spring")) categories.add("Spring Framework");
            if (lower.contains("jackson")) categories.add("JSON Processing (Jackson)");
            if (lower.contains("slf4j") || lower.contains("logback") || lower.contains("log4j"))
                categories.add("Logging (SLF4J/Logback)");
            if (lower.contains("junit") || lower.contains("mockito") || lower.contains("testcontainers"))
                categories.add("Testing (JUnit/Mockito)");
            if (lower.contains("pdfbox")) categories.add("PDF Processing (PDFBox)");
            if (lower.contains("netty") || lower.contains("undertow") || lower.contains("tomcat"))
                categories.add("Network/Web Server");
            if (lower.contains("redis") || lower.contains("jedis") || lower.contains("lettuce"))
                categories.add("Redis Client");
            if (lower.contains("mybatis") || lower.contains("hibernate") || lower.contains("jdbc"))
                categories.add("Database ORM");
            if (lower.contains("kafka") || lower.contains("rabbitmq") || lower.contains("rocketmq"))
                categories.add("Message Queue");
        }

        if (categories.isEmpty()) return "Dependency categories: General libraries";
        return "Dependency categories: " + String.join(", ", categories);
    }

    // ==================== Engineering Check ====================

    private String checkEngineering(Path root)
    {
        StringBuilder sb = new StringBuilder();
        sb.append("## Engineering Check\n\n");

        sb.append(check("CI/CD (.github/workflows, .gitlab-ci.yml, Jenkinsfile)",
                Files.exists(root.resolve(".github").resolve("workflows"))
                        || Files.exists(root.resolve(".gitlab-ci.yml"))
                        || Files.exists(root.resolve("Jenkinsfile"))));

        sb.append(check("Docker (Dockerfile, docker-compose)",
                Files.exists(root.resolve("Dockerfile"))
                        || Files.exists(root.resolve("docker-compose.yml"))));

        sb.append(check("Git (.git)", Files.exists(root.resolve(".git"))));
        sb.append(check(".gitignore", Files.exists(root.resolve(".gitignore"))));

        sb.append(check("Logging config (logback, log4j2)",
                fileExistsDeep(root, 4, "logback.xml", "logback-spring.xml", "log4j2.xml")));

        sb.append(check("Multi-env config (application-*, .env)",
                fileExistsDeep(root, 3, s -> s.startsWith("application-") && !s.endsWith(".class")
                        || s.equals(".env") || s.equals(".env.local"))));

        sb.append(check("Code quality tools (eslint, checkstyle, prettier)",
                Files.exists(root.resolve(".eslintrc.js")) || Files.exists(root.resolve("checkstyle.xml"))
                        || Files.exists(root.resolve(".prettierrc"))));

        sb.append(check("README", fileExistsDeep(root, 1, "README.md", "README.MD", "readme.md")));

        sb.append(check("Unit tests",
                hasDirectoryDeep(root, 4, "test")));

        return sb.toString();
    }

    // ==================== Test Detection ====================

    private String detectTests(Path root) throws IOException
    {
        try (Stream<Path> stream = Files.walk(root, 6))
        {
            List<Path> testFiles = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> !isIgnored(p, root))
                    .filter(p -> {
                        String pathStr = root.relativize(p).toString().replace('\\', '/');
                        String name = p.getFileName().toString();
                        return pathStr.contains("test/") || pathStr.contains("tests/")
                                || name.contains("Test") || name.contains(".test.")
                                || name.contains(".spec.");
                    })
                    .filter(p -> {
                        String name = p.getFileName().toString();
                        int dot = name.lastIndexOf('.');
                        return dot >= 0 && SOURCE_EXTENSIONS.contains(name.substring(dot).toLowerCase());
                    })
                    .sorted()
                    .collect(Collectors.toList());

            if (testFiles.isEmpty()) return "No test files found\n";

            StringBuilder sb = new StringBuilder();
            sb.append("Found ").append(testFiles.size()).append(" test file(s):\n");
            for (Path tf : testFiles) sb.append("- ").append(root.relativize(tf)).append("\n");
            return sb.toString();
        }
    }

    // ==================== Config / README Readers ====================

    private String readConfigFiles(Path root) throws IOException
    {
        StringBuilder sb = new StringBuilder();
        try (Stream<Path> stream = Files.walk(root, 4))
        {
            stream.filter(Files::isRegularFile)
                    .filter(p -> !isIgnored(p, root))
                    .filter(p -> CONFIG_FILE_NAMES.contains(p.getFileName().toString()))
                    .sorted()
                    .forEach(p -> {
                        try
                        {
                            long size = Files.size(p);
                            sb.append("\n### ").append(root.relativize(p))
                              .append(" (").append(size).append(" bytes)\n```\n");
                            if (size > 50000)
                            {
                                sb.append("// (file too large, showing first 50KB)\n");
                            }
                            else
                            {
                                sb.append(Files.readString(p, StandardCharsets.UTF_8));
                            }
                            sb.append("\n```\n");
                        }
                        catch (IOException e)
                        {
                            sb.append("(read failed: ").append(e.getMessage()).append(")\n");
                        }
                    });
        }
        if (sb.isEmpty()) sb.append("(No standard config files found)\n");
        return sb.toString();
    }

    private String readReadme(Path root)
    {
        for (String name : List.of("README.md", "README.MD", "readme.md", "README"))
        {
            Path readme = root.resolve(name);
            if (Files.exists(readme))
            {
                try { return Files.readString(readme, StandardCharsets.UTF_8); }
                catch (IOException e) { return "(README read failed: " + e.getMessage() + ")"; }
            }
        }
        return "(No README found)";
    }

    // ==================== Prompt Builder ====================

    private String buildAuditPrompt(ProjectAnalysis a, String projectName)
    {
        return """
                You are a senior tech interviewer + Tech Lead at a top internet company (2026).
                Perform a strict, objective, code-level project technical audit.

                All analysis must be based on real code evidence below. No guessing. No sugarcoating.

                ========================================================

                ## Project Directory Structure

                ```
                %s
                ```

                ## README

                %s

                ## Configuration Files

                %s

                ## Code Statistics

                %s

                ## Complexity Metrics

                %s

                ## Dependencies

                %s

                ## Test Files

                %s

                ## Engineering

                %s

                ========================================================
                Based on the real data above, perform a 9-stage audit:
                ========================================================

                # Stage 1 — Project Recon
                Project type, tech stack, scale, module structure, engineering maturity (A-E).

                # Stage 2 — Tech Stack Depth
                For each technology: real usage, depth, API-only or engineering skill.

                # Stage 3 — Code Quality Audit
                Layering, interface design, code smells, AI-generated traces, engineering practices.

                # Stage 4 — Highlight Authenticity
                Verify every claimed feature against real code.

                # Stage 5 — Interviewer Scoring (0-10 each)
                Technical depth / Architecture / Engineering / Innovation / Code quality → Total /50

                # Stage 6 — Interviewer Perspective
                Would you give an interview? What would you probe? What looks suspicious?

                # Stage 7 — Fatal Issues (Top 5)

                # Stage 8 — Evolution Roadmap (must be concrete and actionable)

                # Stage 9 — Resume Value
                Can this be a main / secondary / supporting project?

                # Final Verdict
                One-sentence assessment. Would you give an interview opportunity?
                """.formatted(
                a.dirTree, a.readmeContent, a.configContents,
                formatStats(a.languageStats),
                a.complexity != null ? formatComplexity(a.complexity) : "(No Java files)",
                a.dependencies.isEmpty() ? "(No dependencies found)" : String.join("\n", a.dependencies),
                a.testFiles, a.engineering);
    }

    // ==================== Utility ====================

    private List<Path> findSourceFiles(Path root, String extension) throws IOException
    {
        try (Stream<Path> stream = Files.walk(root))
        {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(p -> !isIgnored(p, root))
                    .filter(p -> p.getFileName().toString().endsWith(extension))
                    .sorted()
                    .collect(Collectors.toList());
        }
    }

    private String getExtension(Path file)
    {
        String name = file.getFileName().toString();
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot).toLowerCase() : "";
    }

    private boolean fileExistsDeep(Path root, int maxDepth, String... names)
    {
        Set<String> nameSet = Set.of(names);
        try (Stream<Path> stream = Files.walk(root, maxDepth))
        {
            return stream.anyMatch(p -> nameSet.contains(p.getFileName().toString()));
        }
        catch (IOException e) { return false; }
    }

    private boolean fileExistsDeep(Path root, int maxDepth, java.util.function.Predicate<String> predicate)
    {
        try (Stream<Path> stream = Files.walk(root, maxDepth))
        {
            return stream.anyMatch(p -> predicate.test(p.getFileName().toString()));
        }
        catch (IOException e) { return false; }
    }

    private boolean hasDirectoryDeep(Path root, int maxDepth, String dirName)
    {
        try (Stream<Path> stream = Files.walk(root, maxDepth))
        {
            return stream.anyMatch(p -> Files.isDirectory(p) && p.getFileName().toString().equals(dirName));
        }
        catch (IOException e) { return false; }
    }

    private String check(String label, boolean exists)
    {
        return String.format("- %-50s %s\n", label, exists ? "YES" : "NO");
    }

    // ==================== Data Classes ====================

    private static class ProjectAnalysis
    {
        String dirTree;
        String configContents;
        String readmeContent;
        Map<String, LanguageStats> languageStats;
        ComplexityMetrics complexity;
        String testFiles;
        String engineering;
        List<String> dependencies;
    }

    private static class LanguageStats
    {
        int fileCount;
        long totalLines;
        long blankLines;
        long commentLines;
    }

    private static class ComplexityMetrics
    {
        int javaFileCount;
        int totalLines;
        int classCount;
        int methodCount;
        int maxFileLines;
        String maxFile = "";
        int filesOver300Lines;
        double avgLinesPerFile;
        double avgMethodsPerClass;
    }
}
