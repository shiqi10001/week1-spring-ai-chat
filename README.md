# 第一周：一个会返回 token 用量的聊天接口

这是一个很小的 Spring Boot 示例。客户端提交一个问题，服务端用 Spring AI 的 `ChatClient` 调用大模型，响应里同时给出回答和本次的 token 用量。换厂商只改配置，不改业务代码。

## 1. 准备环境

- JDK 17 或更高。Spring Boot 4.2 最低要求是 17，本仓库按 17 编译，用 21 也可以。
- 不需要单独安装 Maven。仓库自带 Maven Wrapper（`./mvnw`）。如果你本机已有 Maven 3.6.3+，用 `mvn` 也行。
- 一个模型服务，任选其一：
  - [DeepSeek](https://platform.deepseek.com/api_keys)：注册后在 API keys 页面创建密钥，这是默认配置。
  - [阿里云百炼](https://help.aliyun.com/zh/model-studio/get-api-key)：按官方说明创建 API Key。Key 和调用地域必须一致。
  - [智谱开放平台](https://docs.bigmodel.cn/cn/guide/develop/openai/introduction)：在 API Keys 页面创建密钥。
  - 本地 [Ollama](https://ollama.com/download)：不需要云上的密钥。安装后执行 `ollama pull mistral`（模型名可以换成你自己拉取的）。

不要把密钥写进代码、配置文件或本 README。

## 2. 启动并调用

在仓库根目录：

```bash
export DEEPSEEK_API_KEY=你的密钥
./mvnw spring-boot:run
```

另一个终端：

```bash
curl -s http://localhost:8080/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"question":"用一句话解释什么是 token"}'
```

返回类似：

```json
{
  "answer": "……",
  "usage": {
    "promptTokens": 30,
    "completionTokens": 20,
    "totalTokens": 50
  }
}
```

数字以你这次调用的实际返回为准。`promptTokens` 是输入（系统提示加你的问题），`completionTokens` 是模型生成的部分，`totalTokens` 是两者之和。

`question` 为空时接口返回 400。

## 3. 用配置切换厂商

业务代码在 `ChatController`：注入自动配置的 `ChatClient.Builder`，加上系统提示，调用 `chatResponse()`，再从 `ChatResponse` 的 metadata 里读取 `Usage`。这段代码不包含任何厂商地址。

默认是 DeepSeek，见 `src/main/resources/application.yaml`：

```yaml
spring:
  ai:
    openai:
      api-key: ${DEEPSEEK_API_KEY}
      base-url: https://api.deepseek.com
      chat:
        model: deepseek-flash
        temperature: 0.7
```

Spring AI 2.1 把 `base-url` 原样交给 OpenAI Java SDK，SDK 再请求 `{base-url}/chat/completions`。所以这里填写各厂商文档里给 OpenAI SDK 的 base URL，不要自己再加 `/chat/completions`。

DeepSeek 当前的模型名是 `deepseek-flash` 或 `deepseek-v4-pro`（[模型与价格](https://api-docs.deepseek.com/quick_start/pricing)、[Chat Completions](https://api-docs.deepseek.com/api/create-chat-completion)）。Spring AI 2.1 文档里的旧示例 `deepseek-chat` 已于 2026-07-24 停用，写回去会调用失败。

### 阿里云百炼

```bash
export DASHSCOPE_API_KEY=你的百炼密钥
export SPRING_PROFILES_ACTIVE=bailian
./mvnw spring-boot:run
```

地址和模型写在 `application-bailian.yaml`。官方兼容说明：<https://help.aliyun.com/zh/model-studio/compatibility-of-openai-with-dashscope>。推荐换成你自己的业务空间域名（把 `{WorkspaceId}` 换成控制台里的业务空间 ID）。配置里先放了文档仍声明可用的华北共享域名 `https://dashscope.aliyuncs.com/compatible-mode/v1`。模型列表示例见 <https://help.aliyun.com/zh/model-studio/getting-started/models>。

### 智谱

```bash
export ZAI_API_KEY=你的智谱密钥
export SPRING_PROFILES_ACTIVE=zhipu
./mvnw spring-boot:run
```

`application-zhipu.yaml` 使用官方兼容地址 `https://open.bigmodel.cn/api/paas/v4`，示例模型 `glm-5.4`。说明见 <https://docs.bigmodel.cn/cn/guide/develop/openai/introduction>，端点见 <https://docs.bigmodel.cn/cn/api/introduction>。上线前以开放平台当前模型名为准。

同一时间只激活一个 profile。百炼和智谱的 profile 会覆盖 `api-key`、`base-url` 和 `model`，系统提示和温度仍沿用 `application.yaml`。

### 本地 Ollama

Ollama 使用另一个 starter，不能只改 `base-url`。按 [Spring AI 2.1 quickstart](https://docs.spring.io/spring-ai/reference/2.1-SNAPSHOT/get-started/quickstart.html) 的 “Run Against a Local Model”：

1. 在 `pom.xml` 里把 `spring-ai-starter-model-openai` 换成 `spring-ai-starter-model-ollama`。版本仍由 `spring-ai-bom` 2.1.0 管理。
2. 去掉 DeepSeek 的 `api-key` 配置（这个 starter 不需要密钥）。
3. 指定本机已经 `ollama pull` 过的模型名。2.1.0 的属性名是 `spring.ai.ollama.chat.model`（不再套一层 `options`）：

```yaml
spring:
  ai:
    ollama:
      base-url: http://localhost:11434
      chat:
        model: mistral
        temperature: 0.7
```

`ChatController` 不用改。属性表见 [Ollama Chat（v2.1.0 文档源）](https://github.com/spring-projects/spring-ai/blob/v2.1.0/spring-ai-docs/src/main/antora/modules/ROOT/pages/api/chat/ollama-chat.adoc)。

## 4. 这一周自己做的事

1. 把默认配置跑通，用上面的 curl 看到 `answer` 和三个 token 数字。
2. 改 `application.yaml` 里的 `app.chat.system-prompt`，例如要求“只用一句话，并且先说结论”。重启后再问同一个问题，看回答变了，同时 `promptTokens` 通常也会变。
3. 把 `spring.ai.openai.chat.temperature` 改成 `0.1` 和 `1.2` 各问一次同一个开放式问题（例如“给一个变量命名”），体会回答的稳定程度。
4. 用百炼或智谱的 profile 再调一次。确认 Java 文件没有改动。
5. 有条件的话换成本地 Ollama，确认换的是 starter 和配置，不是控制器。
6. 准备能讲清楚这件事：计费单位是 token，不是“一次调用”。系统提示和用户问题都算进 `promptTokens`，所以提示词变长，同一次回答的费用就变高；`completionTokens` 只统计模型新生成的部分。`totalTokens` 是两者相加。

## 版本

| 组件 | 版本 | 依据 |
| --- | --- | --- |
| Spring Boot | 4.2.0 | 当前 4.2 线的正式版。最低 Java 17 |
| Spring AI BOM | 2.1.0 | `org.springframework.ai:spring-ai-bom` |
| Web | `spring-boot-starter` 与 `spring-boot-starter-web` | 4.2.0 的 `spring-boot-starter-web` 不再传递核心 starter。没有 `spring-boot-starter` 就没有 SnakeYAML，`application.yaml` 不会被读取。该 web starter 的描述建议新项目改用 `spring-boot-starter-webmvc`，本示例按课程指定的坐标保留 |
| 模型 | `spring-ai-starter-model-openai` | 用 OpenAI 兼容接口调用 DeepSeek、百炼和智谱 |

构建检查：`./mvnw package`。测试只启动 Spring 容器，使用占位密钥 `test-not-a-real-key`，不会请求真实模型。
