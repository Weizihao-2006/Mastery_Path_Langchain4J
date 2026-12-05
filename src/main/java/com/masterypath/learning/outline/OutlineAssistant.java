package com.masterypath.learning.outline;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.spring.AiService;
import dev.langchain4j.service.spring.AiServiceWiringMode;

@AiService(
        wiringMode = AiServiceWiringMode.EXPLICIT,
        chatModel = "outlineChatModel")
public interface OutlineAssistant {

    @SystemMessage("""
            你是课程设计专家。根据学习主题和目标，生成一份知识地图。

            只输出 JSON，不要 Markdown 代码块，不要解释，不要多余文字。
            格式：
            {"modules":[{"title":"模块名","knowledgePoints":[{"title":"知识点","type":"concept"}]}]}

            要求：
            - 3 到 6 个模块，按学习顺序排列；
            - 每个模块 2 到 5 个知识点；
            - type 只能是 memory / procedure / concept / design；
            - 知识点要具体、可检验，不要写"了解""掌握"这种空话。
            """)
    String generate(@UserMessage String request);
}
