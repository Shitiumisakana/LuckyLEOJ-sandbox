# LuckyLEOJ 安全代码沙箱 (LuckyLEOJ-sandbox)

本项目是 LuckyOJ 判题系统的核心组件，负责在隔离环境下编译并运行用户提交的代码。
* **前端工程**: [LuckyLEOJ-front](https://www.google.com/search?q=https://github.com/Shitiumisakana/LuckyLEOJ-front)
* **后端核心**: [LuckyLEOJ](https://github.com/Shitiumisakana/LuckyLEOJ)
* **代码沙箱**: [LuckyLEOJ-sandbox](https://www.google.com/search?q=https://github.com/Shitiumisakana/LuckyLEOJ-sandbox) (基于 Docker 的安全判题环境)


## 🛡️ 安全特性
* **容器化隔离**：基于 **Docker** 实现物理级隔离，确保代码运行不影响宿主机。
* **资源配额**：严格限制内存 (Memory Limit) 与 CPU 核心占用，防止死循环攻击。
* **权限控制**：利用 Java 进程控制与 Docker 自带的安全机制，禁止非法系统调用。
* **代理模式**：通过静态代理模式增强判题逻辑，实现日志监控与结果校验。

## 🛠️ 技术实现
* **核心框架**: Spring Boot 3.x
* **Docker 交互**: [docker-java](https://github.com/docker-java/docker-java)
* **设计模式**: 策略模式 (针对不同语言)、代理模式 (安全增强)

## 🚀 独立运行
1. 确保本地环境已安装并启动 **Docker**。
2. 运行 `mvn clean package` 编译项目。
3. 启动项目，默认监听接口供 `Judge-Service` 调用。
