package com.masterypath.chat;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.spring.AiService;

@AiService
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
            """)
    TokenStream chat(@MemoryId String sessionId, @UserMessage String message);
}
