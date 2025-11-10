# LogPlus-操作日志记录工具

![Java Version](https://img.shields.io/badge/java-8%2B-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-2.7%2B-brightgreen)

## 一、简介
Log Plus这是一个轻量级的 SpringBoot 工具库，通过简单的注解即可自动记录对象属性变更前后的差异。只需引入依赖并添加注解，无需配置或者只需要非常简单的yml配置，即可实现对象操作日志的自动记录，可以用于任何SpringBoot项目。

## 二、特性 ✨

* **零配置集成**：只需添加依赖即可使用，无需复杂配置
* **注解驱动**：通过 `@UpdateLog`注解标记需要记录变更的方法
* **自动差异对比**：自动捕获对象属性变更前后的值
* **灵活定制**：支持通过 YAML 文件进行简单配置
* **多种记录方式**：支持数据库存储、文件记录、日志输出等多种记录方式
* **细粒度控制**：可通过注解参数控制记录级别和范围

## 二、快速开始 🚀

### 1. 添加依赖

引入依赖前，请将Cikian的Maven服务器添加到setting.xml中，或者添加到项目的pom文件中：

```xml
<mirrors>
	<mirror>
		<id>CikianMaven</id>
		<mirrorOf>*</mirrorOf>
		<name>Cikian私服</name>
		<url>http://mvnrep.cikian.cn/repository/public/</url>
	</mirror>
</mirrors>
```

> Cikian私服集合了大部分Maven仓库，包括Maven官方服务器、阿里云、网易、华为云等，所以大部分依赖在Cikian私服中可以正常下载

添加依赖：

```xml
<dependency>
	<groupId>cn.cikian.log</groupId>
	<artifactId>log-plus-spring-boot-starter</artifactId>
	<version>{version}</version>
</dependency>
```

当前最新版本`0.5.21`，更多版本请查看[LogPlus](http://mvnrep.cikian.cn/#browse/browse:public-reposity:cn%2Fcikian%2Flog%2Flog-plus-spring-boot-starter%2F0.5.21)，

> 目前该工具只适用于Maven项目

## 2. 使用`@UpdateLog`

在需要记录变更的方法上使用`@UpdateLog`注解，例如：
```java
@PostMapping("/edit")
@UpdateLog(Student.class)
public Result<String> edit(@RequestBody Student stu) {
	stuService.update(stu);
	return Result.OK("success!");
}
```

这样，当调用这个接口时，如果有字段更新，那么LogPlus将会在`lp_log`表中生成一条记录，同时在`lp_log_item`表中插入所有更新的属性的更新前后的值，例如这样：

* lp_log：

  |    id    | entity_id |      log_time       | operator |         entity         |  type  | remark |
  | :------: | :-------: | :-----------------: | :------: | :--------------------: | :----: | :----: |
  | 02043ca1 |   86369   | 2025-10-21 17:37:17 |   NULL   | example.entity.Student | update |        |

* lp_log_item：

  |    id    | main_id  | log_obj | log_property | before_operation | after_operation | remark |
  | :------: | :------: | :-----: | :----------: | :--------------: | :-------------: | :----: |
  | 6d0ebc57 | 02043ca1 |  name   |     name     |       张三       |     张小三      |  NULL  |
  | 5bf5d607 | 02043ca1 |   age   |     name     |        18        |       19        |  NULL  |

<br>

到这里，已经了解了LogPlus的最基础使用方法

## 三、核心功能详解 🔍

### 1. `@UpdateLog`注解

`@UpdateLog`是 LogPlus 的核心注解，用于标记需要记录操作日志的方法。

**属性：**

|    属性名     |    类型    |    默认值    |                             描述                             |
| :-----------: | :--------: | :----------: | :----------------------------------------------------------: |
|    `value`    | `Class<?>` | `Void.class` |   **无`entityClass`属性时必填**，指定变更操作对应的实体类    |
| `entityClass` | `Class<?>` | `Void.class` | 与`value`作用相同，当指定`idParam`使用，否则只传入value即可  |
|   `idParam`   |  `String`  |     `""`     | **非必须，**指定实体类的`id`属性，即填入表`lp_log`的`entity_id`字段的属性名 |

**完整使用示例：**

```java
@UpdateLog(entityClass = Student.class, idParam = "id")
public Result<String> edit(@RequestBody Student stu) {
	stuService.update(stu);
	return Result.OK("success!");
}
```

### 2. `@LogProperty`注解

当记录`lp_log_item`表时，有一个`log_obj`字段，这个字段默认是对象的属性名称，出于可读性考虑，可以在实体类中使用`@LogProperty`注解为属性指定一个别名来填充到`log_obj`字段，例如：
```java
public class Student {
    String id;
    @LogProperty("姓名")
    String name;
    @LogProperty("年龄")
    String age;
    String sex;
}
```

这样，`lp_log_item`表中记录的数据将如下：

|    id    | main_id  | log_obj | log_property | before_operation | after_operation | remark |
| :------: | :------: | :-----: | :----------: | :--------------: | :-------------: | :----: |
| 6d0ebc57 | 02043ca1 |  姓名   |     name     |       张三       |     张小三      |  NULL  |
| 5bf5d607 | 02043ca1 |  年龄   |     name     |        18        |       19        |  NULL  |
