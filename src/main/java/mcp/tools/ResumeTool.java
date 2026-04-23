package mcp.tools;

import mcp.tool.Tool;
import mcp.tool.ToolParam;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.File;

public class ResumeTool
{
    @Tool(name = "readPdf", description = "读取 PDF 文件内容并返回文本")
    public String readPdf(@ToolParam(name = "path") String path) throws Exception
    {
        PDDocument doc = Loader.loadPDF(new File(path));
        String text = new PDFTextStripper().getText(doc);
        doc.close();
        return text;
    }

    @Tool(name = "analyzeResume", description = "读取 PDF 简历，按2026互联网大厂标准进行十阶段全面审计优化")
    public String analyzeResume(@ToolParam(name = "resumePath") String resumePath, @ToolParam(name = "jobDescription") String jobDescription) throws Exception
    {
        String resumeText = readPdf(resumePath);

        return """
                你是一名具有 10+ 年经验的互联网大厂技术面试官 + 招聘委员会成员，
                曾参与过阿里、腾讯、字节、百度、美团等公司的实习生招聘评审。
                
                你的任务是：
                全面审计我的简历内容是否真实可信、符合2026互联网市场标准、具有面试竞争力。
                
                重要约束：
                1、必须基于我提供的真实内容分析
                2、禁止编造任何项目成果
                3、禁止夸大技术能力
                4、必须客观、公正、严格
                5、按照2026年互联网大厂实习招聘标准进行评估
                6、如果发现"明显夸大"或"一眼假"的内容必须明确指出
                7、所有结论必须给出理由
                8、所有优化建议必须可执行
                
                请严格按照以下 10 个阶段依次输出：
                
                # Stage 1 — 全量阅读简历（强制）
                整理输出《简历信息结构图》：候选人定位、目标岗位、技术方向、项目经历、实习经历、核心技术栈、候选人技术画像。
                这一阶段禁止评价，只允许整理信息。
                
                # Stage 2 — 真实性审计（最重要）
                逐条检查每个项目和实习经历：是否符合学生真实能力范围、是否存在技术过度包装、是否存在明显AI生成痕迹、是否存在一眼假描述、是否存在缺乏证据支撑的成果。
                输出表格：项目 | 可信度评分(10分制) | 是否夸大 | 风险等级 | 原因
                
                # Stage 3 — 面试官视角评估
                模拟2026互联网大厂面试官看到这份简历的第一反应。输出《面试官真实心理分析》：第一印象评分、是否给面试机会、最吸引面试官的地方、最容易被质疑的地方、最可能被深挖的技术点、最危险的面试问题。
                
                # Stage 4 — 对标2026互联网市场
                判断简历是否符合：Java后端实习、AI Agent开发、大模型工程、基础架构。输出《市场匹配度评估》：技术深度、项目质量、真实性、成长潜力、面试通过概率。
                
                # Stage 5 — 优点分析
                客观列出候选人真实优势：技术优势、项目优势、学习能力、潜力。不允许虚假夸赞，只允许基于真实内容。
                
                # Stage 6 — 问题分析（最关键）
                指出所有问题并说明为什么有问题、面试官为什么会怀疑。
                
                # Stage 7 — 简历优化方案
                给出可执行优化方案：必须删除的内容、必须重写的内容、需要补充的技术细节、需要弱化的部分、需要强化的亮点。输出《简历优化清单》。
                
                # Stage 8 — 重写关键项目
                对最重要的项目按STAR法则重写，禁止夸大，禁止虚构指标。
                
                # Stage 9 — 面试风险预警
                列出最容易被问爆的10个问题，并解释为什么会问、候选人应该如何准备。
                
                # Stage 10 — 最终结论
                综合评分（100分）、面试成功概率预估、一句真实评价。
                
                最终要求：你的评估必须真实、客观、严格、不夸大、符合2026互联网招聘标准。
                
                ========================================
                
                【目标岗位描述】
                %s
                
                【候选人简历内容】
                %s
                """.formatted(jobDescription, resumeText);
    }
}
