# MiniSpring Framework

MiniSpring 是一个使用 Java 编写的小型 IoC/AOP 容器。场地登记和图书借阅两个示例通过显式注册接入容器。

## 工程结构

| 模块 | 用途 |
| --- | --- |
| `minispring-core` | 容器、依赖注入、生命周期、代理与访问统计 |
| `demo-venue` | 场地登记示例，依赖核心模块 |
| `demo-library` | 图书借阅示例，依赖核心模块 |
| `minispring-tests` | JUnit 5 框架、业务和集成测试，依赖前三个模块 |

## 构建

使用 JDK 21 和 Maven，在项目根目录运行以下命令。

```text
mvn clean verify
```

本阶段可构建四个模块，并提供 `BeanFactory`、`BeanException`、`ScopeType` 和 A 负责的三个注解。真实容器、业务演示及验收测试随实现阶段接入。

容器公开签名、显式注册示例和联调约定见[接口约定](./docs/接口约定.md)，模块依赖与验收编号见[需求分析与总体设计](./docs/需求分析与总体设计.md)。
