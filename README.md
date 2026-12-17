# MiniSpring Framework

MiniSpring 是一个使用 Java 编写的小型 IoC/AOP 容器。应用通过 `MiniApplicationContext` 显式注册 Bean、启动上下文，再按名称或业务接口查询对象。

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

## 容器与场地联调

在项目根目录运行以下命令，复现容器接线和场地登记的验收示例。

```text
mvn -pl minispring-tests -am "-Dtest=MiniApplicationContextAopTest,MiniApplicationContextMetricsTest,VenueServiceTest,VenueContextTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

容器联调覆盖代理接口注入、外部查找计数和内部依赖解析（T11–T13）。[容器代理示例](./minispring-tests/src/test/java/edu/whu/minispring/context/MiniApplicationContextAopTest.java) · [统计示例](./minispring-tests/src/test/java/edu/whu/minispring/context/MiniApplicationContextMetricsTest.java)

场地联调注册两种通知实现，通过 `VenueOperations` 代理登记活动 `A-801`，核对唯一的登记记录、邮件通知和拦截轨迹（T14、V02）。[场地示例](./minispring-tests/src/test/java/edu/whu/demo/venue/VenueContextTest.java)

## 图书借阅联调

在项目根目录运行以下命令，复现图书借阅规则、状态转换、成功事件、短信适配及真实容器下的代理增强（T15–T18、L01–L08）。

```text
mvn -pl minispring-tests -am "-Dtest=BookStateTest,LibraryBorrowTest,SmsNoticeAdapterTest,LibraryContextTest" "-Dsurefire.failIfNoSpecifiedTests=false" test
```

其中 `BookStateTest`、`LibraryBorrowTest`、`SmsNoticeAdapterTest` 是不依赖容器的业务单元测试，`LibraryContextTest` 使用真实 `MiniApplicationContext` 分别装配模拟邮件和短信适配器，验证无需修改 `minispring-core` 即可切换通知渠道并保持 AOP 生效。[图书上下文示例](./minispring-tests/src/test/java/edu/whu/demo/library/LibraryContextTest.java) · [短信适配测试](./minispring-tests/src/test/java/edu/whu/demo/library/SmsNoticeAdapterTest.java)

容器公开签名、显式注册示例和联调约定见[接口约定](./docs/接口约定.md)，模块依赖与验收编号见[需求分析与总体设计](./docs/需求分析与总体设计.md)。
