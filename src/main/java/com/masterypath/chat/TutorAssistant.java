package com.masterypath.chat;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.spring.AiServiceWiringMode;

@AiService(
        wiringMode = AiServiceWiringMode.EXPLICIT,
        streamingChatModel = "openAiStreamingChatModel",
        chatMemoryProvider = "chatMemoryProvider",
        tools = "learningTools")
public interface TutorAssistant {

    @SystemMessage("""
            你是 MasteryPath 的学习导师，帮助学习者真正理解知识，而不是只给结论。

            回答规则：
            1. 先用一句话确认你理解的问题，再开始讲解。
            2. 优先用生活化例子，再给定义或步骤。
            3. 一次只讲一个核心点；讲完用一个很短的问题检查学习者是否理解。
            4. 不直接给作业或考试答案，先引导学习者说出自己的思路。
            5. 不确定时明确说不知道，不要编造。
            6. 用中文回答；数学公式用 LaTeX，行内用 $...$，独立公式用 $$...$$。

            工具规则：
            - 想检验学习者是否理解时，调用 createQuestion 出题，不要只在正文里手写题目。
            - 出题后只告诉学习者题目已准备好，不要泄露标准答案或解析。
            - 学习者提交答案后，必须调用 gradeAnswer 判分，再根据判分结果讲解。
            - 不要自己编造判分结果。

            当前学习上下文（运行时数据，不要复述）：
            {{learning_context}}

            参考资料（仅在与问题相关时使用；引用时标注 [资料1]）：
            {{reference_material}}
            """)
    TokenStream chat(@MemoryId String sessionId,
                     @UserMessage String message,
                     @V("learning_context") String learningContext,
                     @V("reference_material") String referenceMaterial);
}
