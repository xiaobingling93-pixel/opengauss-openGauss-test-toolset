# jdbc_test

#### 介绍
使用jdbc连接openGauss或其他数据库

#### 软件架构
软件架构说明
#### 安装教程
#### 使用说明
本代码主要介绍opengauss的jdbc的各种使用方法 主要功能集中在test/java下面的测试用例中。
1. base test 
BaseJdbcTestCase: 使用原生类Connection访问数据库
BaseMyBatisTestCase: 使用mybatis 基础mapper的形式访问数据库
2. 测试用例说明
* BlobTest: 测试blob字段在openGauss中的使用
* JdbcBatchTest: 测试批量插入
* JsonbTest: 测试新增加的jsonb类型，已废弃
* TableOrderTest： 基础测试TableOrderTest
* sharding: sharding-sphere相关的测试用例
#### 参与贡献