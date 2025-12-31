# RAG服务器项目文档

## 项目概述

这是一个基于Spring Boot和Spring AI的RAG（检索增强生成）服务器项目，用于处理文档上传、向量化存储，并通过大语言模型提供基于文档内容的智能问答服务。

## 技术栈

- **后端框架**: Spring Boot 3.4.1
- **AI框架**: Spring AI 1.0.0-M6
- **编程语言**: Java 21
- **向量存储**: 基于内存的SimpleVectorStore（支持文件持久化）
- **文档数据库**: Redis（使用Jedis客户端）
- **文档解析**: 支持PDF、DOC、DOCX、TXT格式
- **AI模型**: DeepSeek（通过API调用）

## 项目结构

```
src/main/java/com/xteammors/comm/rag/
├── config/                 # 配置类
│   ├── DeepSeekClientConfig.java
│   ├── FileUploadConfig.java
│   └── VectorStoreConfig.java
├── controller/             # 控制器层
│   ├── FileUploadController.java
│   └── RAGController.java
├── handler/                # 异常处理器
│   └── GlobalExceptionHandler.java
├── service/                # 服务层
│   ├── document/           # 文档处理
│   │   └── DocumentParser.java
│   ├── rag/                # RAG核心服务
│   │   └── RAGService.java
│   ├── upload/             # 文件上传
│   │   └── FileUploadService.java
│   ├── vector/             # 向量存储
│   │   └── VectorStoreService.java
│   └── ValidationService.java
└── RAGServerApplication.java  # 主应用类
```

## 核心组件说明

### 1. RAGServerApplication.java
- 项目主应用类，使用@SpringBootApplication注解
- 启动时验证DeepSeek API连接
- 应用启动后输出服务访问地址

### 2. RAGService.java
- 核心RAG服务类，提供问答功能
- 实现`answerQuestion()`方法：处理单次问答请求
- 实现`answerQuestionWithHistory()`方法：支持带历史记录的对话
- 包含文档上下文构建、系统提示词构建和大模型调用逻辑

### 3. VectorStoreService.java
- 向量存储服务，负责文档的向量化存储和检索
- 支持文档添加、批量添加和相似性搜索
- 提供关键词搜索作为向量搜索的降级方案
- 使用Redis进行文档持久化存储

### 4. DocumentParser.java
- 文档解析服务，支持PDF、DOC、DOCX、TXT格式
- 实现文档内容提取和文本分块功能
- 分块时保留重叠部分以保持上下文连续性

### 5. FileUploadService.java
- 文件上传服务，处理文档上传和预处理
- 验证文件类型和大小
- 将文档解析为文本块并存储到向量数据库

## 接口文档

### 1. 文件上传接口

#### POST `/api/v1/files/upload`
上传文件并进行处理

**请求**:
- 参数: `file` (multipart/form-data)

**响应**:
```json
{
  "filename": "文档名称",
  "chunks_count": 10,
  "content_length": 5000,
  "saved_path": "./uploads/xxx.txt",
  "status": "success"
}
```

### 2. 问答接口

#### POST `/api/v1/query`
基于文档内容进行问答

**请求**:
```json
{
  "question": "你的问题内容"
}
```

**响应**:
```json
{
  "question": "你的问题内容",
  "answer": "AI生成的答案",
  "status": "success",
  "timestamp": 1234567890
}
```

#### POST `/api/v1/chat`
支持对话历史的问答

**请求**:
```json
{
  "question": "你的问题内容",
  "history": [
    {
      "role": "user",
      "content": "上一个问题"
    },
    {
      "role": "assistant", 
      "content": "上一个回答"
    }
  ]
}
```

**响应**:
```json
{
  "question": "你的问题内容",
  "answer": "AI生成的答案",
  "status": "success",
  "timestamp": 1234567890
}
```

### 3. 健康检查接口

#### GET `/api/v1/health`
检查服务健康状态

**响应**:
```json
{
  "status": "UP",
  "service": "RAG Server",
  "timestamp": 1234567890
}
```

## 配置说明

### application.yml 配置

```yaml
server:
  port: 8080
  servlet:
    context-path: /springai/rag

spring:
  servlet:
    multipart:
      max-file-size: 20MB
      max-request-size: 20MB
  application:
    name: xteammors-rag-server

  # Redis配置
  data:
    redis:
      host: <Redis ip address>
      port: 6379
      password: <Redis password>
      client-type: jedis
      database: 0
      timeout: 5000ms

  # Spring AI 配置
  ai:
    openai:
      api-key: <deepseek api key>
      base-url: https://api.deepseek.com
      chat:
        options:
          model: deepseek-chat
          temperature: 0.7
          max-tokens: 2000
    transformers:
      embedding:
        enabled: true
        model: sentence-transformers/all-MiniLM-L6-v2

# 文件上传配置
file:
  upload:
    max-size: 10000000
    allowed-extensions: .pdf,.doc,.docx,.txt
    storage-location: ./uploads

# 日志配置
logging:
  level:
    com.xteammors: DEBUG
    org.springframework.ai: INFO
```

## 工作流程

1. **文档上传**: 用户上传文档，系统解析内容并分块
2. **向量化存储**: 文档块被向量化并存储到向量数据库
3. **问题检索**: 用户提问时，系统在向量数据库中检索相关文档
4. **上下文构建**: 将检索到的文档作为上下文构建提示词
5. **AI问答**: 调用DeepSeek API生成基于上下文的答案
6. **结果返回**: 返回包含答案和元数据的响应

## 异常处理

- 全局异常处理器(GlobalExceptionHandler)处理所有未捕获异常
- 文件大小超限异常(MaxUploadSizeExceededException)特殊处理
- 向量检索失败时自动降级到关键词检索

## 启动说明

项目启动时会自动验证DeepSeek API连接，如果连接成功则输出服务启动信息，访问地址为 `http://localhost:8080/springai/rag/<接口>`。

## 注意事项

- 确保Redis服务已启动并配置正确
- 需要有效的DeepSeek API密钥
- 向量数据库支持文件持久化，重启后数据不会丢失
- 支持中文文档的解析和检索

## 📝 许可证

该项目采用MIT许可证。