------

# 1. Yat Quick Start

## 1.1 简介

Note

本文是Yat测试框架快速入门介绍，文中介绍了基本的安装方法，用例编写，调度文件编写，配置文件修改、JDBC驱动安装方法和用例执行， 文中举一个测试zenith 逻辑导入导出lob类型特性的例子，初学者按照此例子可以进行简单用例编写和熟悉Yat框架。

## 1.2 安装

### 1.2.1 安装依赖

- Java 1.8+
- Python 3.6+
- pip

在执行安装前，请先安装上述依赖，yat提供两种安装方法，分别为在线安装和手动安装，推荐在线安装。

### 1.2.2 在线安装（推荐）

执行如下命令在线安装Yat：

```
bash <(curl -s http://7.218.109.163/script/install_yat.sh)
```

如果环境中已经安装了`Yat`，安装会报错，可以指定`-F`参数强制覆盖安装

```
bash <(curl -s http://7.218.109.163/script/install_yat.sh) -F
```

Warning

`-F`表示强制安装，如果环境中已经存在`-F`参数会先卸载旧版本Yat然后再执行安装

### 1.2.3 注意事项

依赖的python第三方包列表如下：

- xlrd
- requests
- pyyaml
- click
- openpyxl
- paramiko
- scp
- jinja2
- paramunittest
- pytest

install脚本会使用pip进行这些三方包的安装，需要用户环境上已经安装好了pip，如果没有安装pip，请自行google如何安装pip

### 1.2.4 手工安装

#### 1.2.4.1 第一步

下载最新版本Yat安装包

```
wget http://7.218.109.163/package/Yat/yat-latest.tgz
```

#### 1.2.4.2 第二步

解压并执行安装脚本

```
tar xf yat-latest.tgz
cd yat-x.x.x
./install -F
```

## 1.3 创建测试套模板

Yat提供命令创建测试套模板，执行如下命令：

```
yat suite init -d test-suite-name
```

`test-suite-name`指要创建测试套目录名字，一般取要测试特性的名字，本文举例测试逻辑导入导出`lob`类型特性，执行如下命令：

```
yat suite init -d exp-imp-lob
```

此命令会在当前目录创建一个`exp-imp-lob`的目录，目录中已经存在若干目录和文件，此目录就是我们生成的测试套。

## 1.4 编写用例

执行完`yat init`命令后，指定的测试套目录下会有`testcase`目录，所有的测试用例都放在此目录下，支持的用例类型有：

### 1.4.1 通用用例类型

- sql用例， 以.sql结尾的用例
- shell单元测试用例，以.u.sh结尾的用例
- python单元测试用例，以.py结尾的用例
- go单元测试用例，以test.go结尾的用例
- c++单元测试用例，以.cc结尾的用例，用例写法符合gtest框架即可
- groovy用例，以.groovy结尾的用例，且用例必须是一个junit用例
- spock用例，以.spec.groovy结尾的用例，用例写法符合spock框架即可

### 1.4.2 zenith 独有用例类型

- zsql用例，以.z.sql结尾的用例，内部直接调用zsql执行此用例
- zsql交互式用例，以.iz.sql结尾的用例

Note

为什么要有zsql用例和zsql交互式用例

主要考虑以下几点： 1） `zenith`中有很多功能性`SQL`是只能在`zsql`客户端中执行，如`exp`/`imp`/`load`/`dump`,此时如果用`shell`去调用`zsql`， 用户会书写用例会比较繁琐； 2） `zenith`中的`zsql`客户端工具有许多特性是`JDBC`无法承载的，如交互式绑定参数、server output等 3） `JDBC`的连接存活检查机制会后台启动一个线程去连接数据库测试数据库是否有响应，这样导致部分在`nomount`模式的用例（restore/recover）无法执行， 因为nomount模式只能有一个sys用户连接数据库，测试概率性JDBC的活性检查线程如果先链接上了数据库，会导致用例链接报错，不允许连接

### 1.4.3 openGauss（postgresql like database)

- gsql用例，以.g.sql结尾的用例，内部直接调用`gsql`执行用例

Note

如果是原生postgresql数据库，sql执行是用psql，需要在`conf/configure.yml`中设置gsql的路径/名字为psql即可：

**conf/configure.yml:**

```
# other setting

yat.gsql.path: psql
```

详见[配置文件配置](http://7.218.109.163/static/html/yat/config/configure)

### 1.4.4 用例编写

承接文中举例，我们做如下操作：

```
cd exp-imp-lob
touch testcase/create_user.sql
touch testcase/create_lob_data.py
touch testcase/exp.z.sql
touch testcase/imp.z.sql
touch testcase/cleanup.sql
```

每个文件内容如下：

**create_user.sql:**

```
@conn sys;
create user yat identified by 'gauss@123';
grant dba to yat;
```

**create_lob_data.py:**

```
def test_create_lob_csv(node):
    node.sql('create table lob_tbl(a clob)').ok()
    for _ in range(200):
        node.sql('insert into lob_tbl values(?)', ('0'*1000)).ok()
```

**exp.z.sql:**

```
exp table=lob_tbl file="temp/lob_bin_exp.dmp" filetype=bin parallel=3;
```

**imp.z.sql:**

```
imp file="temp/lob_bin_exp.dmp" filetype=bin table=lob_tbl;
```

**cleanup.sql:**

```
drop user yat cascade
```

除了setup和cleanup用例，上面我们创建了2个用例在testcase目录下，下一步是编写调度文件。

## 1.5 创建调度文件

执行完`yat init`命令后，指定的测试套目录下会有`schedule`目录，创建`schedule/schedule.schd`文件指定调度顺序， 详细用法参考[调度文件章节](http://7.218.109.163/static/html/yat/config/schedule/#12-regression-format)

按文件举例修改调入文件如下：

**schedule/schedule.schd**:

```
setup: create_user create_lob_data
group: exp
group: imp
cleanup: cleanup
```

## 1.6 修改节点配置文件

Yat框架配置节点信息的文件为`conf/nodes.yml`，配置如下：

```
# 配置默认节点，链接zenith数据库
default:
  host: '127.0.0.1'
  db:
    type: 'zenith'
    username: 'yat'
    password: 'gauss@123'
    port: 1611
  ssh:
    port: 22
    username: yat
    password: 'Gauss_234'

# 配置数据库超级用户链接节点，链接zenith数据库
sys:
  host: '127.0.0.1'
  db:
    type: 'zenith'
    username: 'sys'
    password: 'Changeme_123'
    port: 1611
  ssh:
    port: 22
    username: root
    password: 'Gauss_234'
```

Warning

对于PG、MySQL或者其他数据库的链接配置方法见[节点配置文件章节](http://7.218.109.163/static/html/yat/config/nodes)

上述配置文件中配置了两个节点信息，都是连接本地节点，不同之处在于`sys`节点， 使用操作系统`root`用户进行`ssh`访问，使用数据库`sys`用户进行数据库访问，在`create_user.sql`用例中 使用`conn sys;`建立`sys`用户数据库链接,并执行后续sql语句。

可以配置多个节点的信息，至少需要配置`name`为`default`的节点

## 1.7 安装驱动

以在`zenith`数据库上执行为例，需要安装`zenith`的`JDBC`驱动，提供三种驱动安装方式。

### 1.7.1 方式一：局部安装

Warning

由于lib目录和c、c++用例库目录冲突 从0.12.12版本开始，jdbc的驱动jar文件，需要放到测试套java子目录中

适用场景，只有一个测试套需要运行

在测试套根目录添加java目录，并将驱动拷贝到此目录，注意驱动文件要有读权限

```
mkdir -p java
cp /path/to/com.huwei.gauss.jdbc.ZenithDriver-XXX.jar java
chmod a+r java/*.jar
```

最终目录结构如下：

```
|-- suite1
|   |-- conf
|   |-- schedule
|   |-- testcase
|   |   |-- tc_test_001.sql
|   |   |-- tc_test_002.sql
|   |-- java
|   |   |-- com.huwei.gauss.jdbc.ZenithDriver-XXX.jar
```

### 1.7.2 方式二：共享安装

试用场景，有多个测试套需要共享JDBC驱动的场景

例如如下目录结构：

```
|-- suites
|   |-- suite1
|   |   |-- conf
|   |   |-- schedule
|   |   |-- testcase
|   |-- suite2
|   |   |-- conf
|   |   |-- schedule
|   |   |-- testcase
|   |-- suite3
|   |   |-- conf
|   |   |-- schedule
|   |   |-- testcase
|   |-- common
|   |   |-- java
|   |   |   |-- com.huwei.gauss.jdbc.ZenithDriver-XXX.jar
|   |   |-- lib
|   |   |-- python
```

执行时带上`--library/-L`选项指向common目录即可，让suite1、suite2、suite3三个测试套共享相同的jdbc驱动、python驱动等

```
yat suite -d suites/suite1 -L suites/common
```

Warning

这里有个缺点：需要执行yat命令行上每次多多带一个'-L'参数

### 1.7.3 方式三：全局安装

和局部安装类似，直接将JDBC jar驱动包拷贝的yat安装目录下的java目录中

例如安装yat是，默认安装到了`/usr/local/yat`目录中，执行一下命令按照驱动

```
cp /path/to/com.huwei.gauss.jdbc.ZenithDriver-XXX.jar /usr/local/yat/java
chmod a+r /usr/local/yat/java
```

Warning

同理安装python驱动，只不过是把java目录换成python目录，安装C、C++库，使用lib目录

## 1.8 执行测试套

### 1.8.1 方式一

进入测试套根目录，并执行

```
cd exp-imp-lob
yat suite [run]
```

### 1.8.2 方式二

不在测试套根目录，通过命令行参数指定测试套路径执行

```
Yat suite [run] -d /data/gaussdba/testcase/exp-imp-lob
```

## 1.9 附录

### 1.9.1 常用操作命令

#### 1.9.1.1 查看yat帮助说明

```
yat --help
```

Yat子命令如init、schedule、run-test也都有自己的帮助命令，执行：

yat <sub-command> --help查看具体信息，例如run-test子命令的帮助信息

```
yat suite --help
yat playbook --help
```

#### 1.9.1.2 查看yat版本

```
yat version
```



























# 2. playbook

## 2.1 概述

`playbook`是`yat`框架提供的一种新的用例的编写和执行模式，用户可以将用例写在excel中，框架自动将excel中的用例生成文本用例并自动执行。

## 2.2 约束

- 编写的测试用例必须符合playbook用例规范
- Excel编码只支持utf-8编码

## 2.3 Playbook用例编写规范

- 可以写多个excel SHEET页签
- 每个页签标记为一组相关用例
- 每个页签必须在第0行写上表头，其余每一行表示一个用例，表头模板见表3.1
- 标签顺序不敏感
- 支持配置页签，在配置页签中可以指定执行那些SHEET，配置页签名字必须为`configure`
- 可以在`macros`页签中定义宏变量
- 如果没有配置页签，默认第一个页签会被当做封面，或者自由格式的说明页签，被跳过，其他所有页签都被认为是一个测试用例集合

### 2.3.1 用例页签表头字段说明

#### 2.3.1.1 POC 用例说明

##### 2.3.1.1.1 字段说明

- `Test Case Name`：测试用例名称，必须符合正则表达式：`[a-zA-Z0-9_-]+`
- `Test Case Setup`：测试用例的前置步骤，必须是一个yat可以支持的用例，如果不出现，则用例中没有Setup
- `Test Case Setp`：测试用例步骤，必须是一个yat可以解析的用例
- `Test Case Cleanup`：测试用例的后置步骤，必须是一个yat可以解析的用例，如果不出现，则用例中没有Cleanup
- `Test Case Expected`：用例正确时yat输出的文本结果，作为自动化对比参考
- `Test Case Output`：用于执行输出的回填，如果没有此字段不进行回填此字段
- `Test Case Result`：用于执行结果的回填，ok表示成功，failed表示失败，如果没有此字段不进行回填此字段
- `Test Case Execute Type`：当前支持`unit.sql` `z.sql` `sh`，分别表示单元测试sql用例、 zsql用例、shell用例，没有此字段或者字段为空，默认为unit.sql
- `Test Case Automated`：只允许出现Y或者N，只有标记为Y的用例才会自动化运行

Note

**必须有的字段**：`Test Case Name`、`Test Case Setp`、`Test Case Expected`

**选填字段**：其他字段

#### 2.3.1.2 TMSS用例说明

##### 2.3.1.2.1 字段说明

- `Testcase Number`：测试用例名称，必须符合正则表达式：`[a-zA-Z0-9_-]+`
- `Testcase_Pretreatment Condition`：测试用例的前置步骤，必须是一个yat可以支持的用例，如果不出现，则用例中没有Setup
- `Testcase_Test Steps`：测试用例步骤，必须是一个yat可以解析的用例
- `Testcase Cleanup`：测试用例的后置步骤，必须是一个yat可以解析的用例，如果不出现，则用例中没有Cleanup
- `Testcase_Expected Result`：用例正确时yat输出的文本结果，作为自动化对比参考
- `Testcase_Outputt`：用于执行输出的回填，如果没有此字段不进行回填此字段
- `Testcase_Result`：用于执行结果的回填，ok表示成功，failed表示失败，如果没有此字段不进行回填此字段
- `Testcase Execute Type`：当前支持`unit.sql` `z.sql` `sh`，分别表示单元测试sql用例、 zsql用例、shell用例，没有此字段或者字段为空，默认为unit.sql
- `Testcase_Automated`：只允许出现Y或者N，只有标记为Y的用例才会自动化运行

Note

**必须有的字段**：`Testcase Number`、`Testcase_Test Steps`、`Testcase_Expected Result`

**选填字段**：其他字段

### 2.3.2 配置页签表头字段说明

| sheet     | execute |
| --------- | ------- |
| SHEET_001 | Y/N     |
| SHEET_002 | Y/N     |
| SHEET_003 | Y/N     |

**必填字段**：`sheet`、`execute`

`sheet`：需要执行或禁止执行的页签名字

`execute`：只能是Y或者N，Y表示执行此页签下的自动化用例，N表示不执行

### 2.3.3 宏变量页签表头字段说明

| macro  | value  |
| ------ | ------ |
| macro1 | value1 |
| macro2 | value2 |
| macro3 | value3 |

**必填字段**：`macro`、`value`

`macro`：宏变量名字 `value`：宏变量值

## 2.4 Yat支持语法说明

支持的语句：

- 任何sql语句
- Shell语句：`SHELL shell_command`
- `\!`语句：等价shell语句，建议用shell语句
- `conn`表达式：同`zsql conn`语句
- `reconnect`：重新连接数据
- `set autocommit on/off`语句

Note

每一个语句必须以分号结尾

## 2.5 命令行接口

### 2.5.1 如何选择excel用例格式

当前框架支持两种用例格式，分别是`poc`和`tmss`格式，那么如何指定要指向那种格式的playbook哪？

在命令行参数`-p`后面可以跟上一个路径指向一个playbook excel，此时默认使用tmss格式的用例，还可以指定一个url来指定路径和playbook格式

具体格式如下：

```
url := <schema>:/path/to/playbook.xlsx

<schema> := tmss | poc
```

例如：

```
yat playbook [run] -p tmss:/path/to/playbook.xlsx
yat playbook [run] -p poc:/path/to/playbook.xlsx
```

### 2.5.2 执行playbook

执行一个`tmss`格式的excel并将执行结果和执行输出回填到新excel文件（playbook.result.xlsx）

```
yat playbook [run] –p playbook.xlsx
yat playbook [run] –p /path/to/playbook.xlsx

## or

yat playbook [run] -p tmss:playbook.xlsx
yat playbook [run] –p tmss:/path/to/playbook.xlsx
```

执行一个excel并将执行结果和执行输出回填到原excel文件

```
yat playbook [run] –p playbook.xlsx –force
```

### 2.5.3 playbook生成测试套

将一个excel生成一个测试套，不执行，不回填执行结果

```
yat playbook gen –p playbook.xlsx
```

### 2.5.4 预期回填

回填预期到新的excel文件（playbook.back-fill.xlsx）

```
yat playbook bkfill –p playbook.xlsx
```

回填预期到原文件

```
yat playbook bkfill –p playbook.xlsx --force
```

### 2.5.5 配置node连接信息

指定node配置

```
yat playbook [run] –p playbook.xlsx –n nodes.yml
```

























# 3. Yat suite命令说明

## 3.1 命令行格式说明

```
yat suite [sub-command] [options]
```

支持的子命令有：

- run
- init
- mkschd
- bkfill (not support now)

下面对子命令和其选项进行详细说明

## 3.2子命令说明

### run

run命令用来执行测试套，其中run关键字可以省略，例如：

```
yat suite run

yat suite # 等于 yat suite run 
```

run命令支持很多选项以丰富其功能，具体的每一项选项如下：

#### -d/--test-dir

用来指定测试套所在目录，不指定默认为当前目录

#### -s/--schedule

用来指定要执行的调度文件，不指定的话默认从schedule/schedule.schd中加载，如果找不到给定的文件，就会报错

**需要注意**

如果用户指定的调度文件路径是一个相对路径，调度文件的搜索顺序为：

1. 当前目录
2. 测试套根目录下的schedule目录

如果用户指定的调度文件是一个绝对路径，这直接使用此文件

Note

推荐将调度文件都放到测试套根目录下的`schedule`目录中，所有需要指定调度文件时，直接使用相对路径指定即可

如,在下面目录结构下：

```
.
├── conf
│   ├── configure.yml
│   ├── env.sh
│   ├── macro.yml
│   └── nodes.yml
├── expect
│   └── abc
├── lib
│   └── pyzenith.so
├── log
├── result
│   └── test_001
├── schedule
│   ├── schedule1.schd
│   ├── schedule2.schd
│   └── sub-schedule
│       ├── schedule3.schd
│       └── schedule4.schd
├── temp
└── testcase
    └── test_001.py
```

指定不同的调度文件可以这么写：

```
yat sutie -s schedule1.schd
yat suite -s schedule2.schd
yat suite -s sub-schedule/schedule3.schd
yat suite -s sub-schedule/schedule4.schd
```

可以看到用户根本不需要关系调度文件的绝对路径和位置，只需要指定名称即可

#### -m/--mode

#### -l/--left

#### -r/--right

#### -t/--target

#### -f/--configure

#### -p/prefix-run-shell

#### --timeout

设置所有用例超时时间，单位秒，详见[用例超时设置章节](http://7.218.109.163/static/html/yat/advanced/timeout)

#### -i/--macro

#### -n/--node

#### -e/--macro-file

#### -o/--output

#### -x/--cases

#### --width

设置打印报告宽度，在用例名字特别长、嵌套目录特别深的情况下，由于报告宽度限制，用例名字会被截断，适当增加打印宽度

Note

其实终极解决办法是，用例命名规范、用例目录嵌套规范，如果目录嵌套大于4层，用例名字过长，要考虑一下自己对用例的类型划分和用例要测什么 真的清楚了吗？思路越清晰，用例越简单！！

#### --bare

不打印报告头和报告尾信息，直接打印一行一行的用例执行情况

#### --color

打印报告在终端中彩色输出

Warning

前提是中断支持彩色模式

#### --lib-path

#### --no-echo

#### --panic

只要有用例失败，就直接退出yat

#### --no-clean

### init

init子命令可以初始化一个空的默认测试套模板，用户可以使用此命令快速生成测试套

#### -d/--test-dir

同run，不指定默认在当前目录生成测试套模板

如：

```
yat suite init  # 在当前目录生成测试套模板
yat suite init -d ../abc # 在上级目录生成一个目录名字为abc的测试套
```

#### -c/--config-opt

初始化测试套时，覆盖默认的配置文件

### mkschd

mkschd子命令用来生成默认的调度文件

Warning

使用此命令生成的调度文件默认使用用例名字字典序，如果对调度顺序没有要求，这样是方便快捷的，但是如果对调度顺序敏感，就不适合直接生成了 用户可以使用此命令生成一个用例名字字典序排序的调度文件，然后手工调整

#### -d/--test-dir

同run





















# 4. yat测试套系统配置文件说明

## 4.1 文件默认位置

文件默认在conf/configure.yml中

## 4.2 配置选项说明

### yat.testcase.out.suffix

配置result和expect文件后缀 默认值：空，没有后缀

例： 默认情况下result和expect情况如下：

```
|-- suite
|   |-- conf
|   |-- schedule
|   |-- result
|   |   |-- tc_test_case_001
|   |   |-- tc_test_case_002
|   |   |-- tc_test_case_003
|   |-- expect
|   |   |-- tc_test_case_001
|   |   |-- tc_test_case_002
|   |   |-- tc_test_case_003
```

如果改为

```
yat.testcase.out.suffix: '.out'
```

result和expect情况如下：

```
|-- suite
|   |-- conf
|   |-- schedule
|   |-- result
|   |   |-- tc_test_case_001.out
|   |   |-- tc_test_case_002.out
|   |   |-- tc_test_case_003.out
|   |-- expect
|   |   |-- tc_test_case_001.out
|   |   |-- tc_test_case_002.out
|   |   |-- tc_test_case_003.out
```

### yat.filling

配置yat中断打印报告空白部分的填充字符 默认值：`.`

例： 默认打印格式如下

```
####################################### 2021-12-29 10:37:26 ########################################
         Yat Version: Version 0.13.1 Build At 2021-12-27T19:54:20.557+08:00[Asia/Shanghai]          
                                          Test Suite: abc                                           
[+] [2021-12-29 10:37:26] [00.029 s] [v] tc_script ............................................ : ok
[-] [2021-12-29 10:37:26] [00.534 s] [v] tc_sql_001 ........................................... : er
[+] [2021-12-29 10:37:27] [00.006 s] [v] tc_sql_002 ........................................... : er
################## Testing Result 1/3 Using Time PT0.604S At 2021-12-29 10:37:27 ###################
```

空白部分用`.`填充，如果设置为，空格``

```
yat.filling: ' '
```

效果如下：

```
####################################### 2021-12-29 10:41:57 ########################################
         Yat Version: Version 0.13.1 Build At 2021-12-27T19:54:20.557+08:00[Asia/Shanghai]          
                                          Test Suite: abc                                           
[+] [2021-12-29 10:41:57] [00.035 s] [v] tc_script                                              : ok
[-] [2021-12-29 10:41:57] [00.591 s] [v] tc_sql_001                                             : er
[+] [2021-12-29 10:41:58] [00.005 s] [v] tc_sql_002                                             : er
################## Testing Result 1/3 Using Time PT0.669S At 2021-12-29 10:41:58 ###################
```

### yat.txt.report.width

配置中断打印报告的字符宽度 默认值：100

### yat.limit.case.count.max

### yat.limit.case.size.max

### yat.limit.case.depth.max

### yat.limit.case.name.pattern

### yat.gsql.path

设置gsql程序路径 默认值： gsql

如果程序路径在PATH中，直接设置为:`gsql`即可，如果不在PATH中可以直接指定相对或绝对路径

例如：

gsql在/home/tester/bin/gsql目录，且不在PATH，这可以这样设置：

```
yat.gsql.path: /home/tester/bin/gsql
```

### yat.zsql.path

设置zsql程序路径 默认值： gsql

同yat.gsql.path























# 5. 节点信息配置说明

nodes.yml是yat中非常重要的一个配置文件，这个文件中定义了我们如何连接数据库，连接数据库的用户名密码IP端口等信息， 同时配置了目标主机的ssh用户名密码，方便我们远程执行shell命令

## 5.1 节点信息配置详解

定义一个节点的方法如下

```
# 定义链接zenith的节点
default:
  host: '127.0.0.1'
  db:
    type: 'zenith'
    username: 'yat'
    password: 'gauss@123'
    port: 1611
  ssh:
    port: 22
    username: yat
    password: 'Gauss_234'
```

Note

注意`type`字段，此字段指明我们要定义的`node`链接zenith数据库，我们不需要写`url`和`driver`，yat知道默认的url和driver， 但是如果需要自定义链接url，则定义如下

```
# 定义链接zenith的节点，CN读写分离
default:
  host: '127.0.0.1'
  db:
    type: 'zenith'
    url: 'jdbc:zenith:db:@ip1:port1,ip2:port2?shardRwFlag=rw'
    username: 'yat'
    password: 'gauss@123'
    port: 1611
  ssh:
    port: 22
    username: yat
    password: 'Gauss_234'
```

Note

这里不用写`driver`字段，因为定义了type字段，yat知道driver是什么

当前yat支持的type字段为：

1. zenith
2. postgresql
3. oracle

但是如果遇到了yat不支持type字段如何定义那？

我们这么定义：

```
# 定义链接不直接支持的数据库，CN读写分离
default:
  host: '127.0.0.1'
  db:
    driver: 'org.xxx.xxx.XXXDriver'
    url: 'jdbc:xxx://${host}:${port}/dbname'
    username: 'yat'
    password: 'gauss@123'
    port: 1611
  ssh:
    port: 22
    username: yat
    password: 'Gauss_234'
```

用户可以同时定义多个不同命的节点信息，例如定义三个节点信息：

```
default:
  host: '127.0.0.1'
  db:
    type: 'zenith'
    username: 'yat'
    password: 'gauss@123'
    port: 1611
  ssh:
    port: 22
    username: yat
    password: 'Gauss_234'

admin:
  host: '192.168.1.3'
  db:
    type: 'zenith'
    username: 'sys'
    password: 'Changeme_123'
    port: 1611
  ssh:
    port: 22
    username: root
    password: 'Gauss_234'

normal:
  host: '192.168.1.3'
  db:
    type: 'zenith'
    username: 'yat'
    password: 'gauss@123'
    port: 1611
  ssh:
    port: 22
    username: yat
    password: 'Gauss_234'
```

上面我们定义了3个节点，用户可以在用例中自由指定连接那个节点进行用例操作

Warning

如果版本是0.8.12或者以下版本，上述配置会报错，请修改为老版本的配置，0.8.12及以下版本都只支持老版本的配置文件， 0.8.13及以上版本可以支持两种配置文件，但是未来会移除老版本的支撑，建议使用新版本的配置文件

0.12.12版本及之后的版本，不在支持老版本配置方式了

**老版本的配置文件**

```
-
  host: '127.0.0.1'
  name: default
  db:
    url: 'jdbc:zenith:@${host}:${port}'
    driver: 'com.huawei.gauss.jdbc.ZenithDriver'
    username: 'yat'
    password: 'gauss@123'
    port: 1611
  ssh:
    port: 22
    username: yat
    password: 'Gauss_234'

-
  host: '192.168.1.3'
  name: admin
  db:
    url: 'jdbc:zenith:@${host}:${port}'
    driver: 'com.huawei.gauss.jdbc.ZenithDriver'
    username: 'sys'
    password: 'Changeme_123'
    port: 1611
  ssh:
    port: 22
    username: root
    password: 'Gauss_234'

-
  host: '192.168.1.3'
  name: normal
  db:
    url: 'jdbc:zenith:@${host}:${port}'
    driver: 'com.huawei.gauss.jdbc.ZenithDriver'
    username: 'yat'
    password: 'gauss@123'
    port: 1611
  ssh:
    port: 22
    username: yat
    password: 'Gauss_234'
```

## yat指定默认加载节点

Note

yat默认会使用名字叫default的节点去做所有没有明确指定节点的用例操作，用户可以通过yat命令行中的-t参数指定默认使用哪个节点

例如

1) 默认使用default节点

```
yat suite run
```

2) 使用admin节点

```
yat suite run -t admin
```

## 在用例中指定使用哪个节点

### sql用例

```
@conn admin;
```

可以通过`conn node_name`的方式，指定使用指定名字的节点进行数据库重新链接

### shell用例

```
# 连接节点名字为default的节点，并执行sql语句
zsql $(node_conn default) -q -c "select * from v$session"

# 连接节点名字为admin的节点
zsql $(node_conn admin) -q -c "select * from v$session"
```

可以通过命令`node_conn <name>`获得给定节点名字zsql形式的连接字符串

### python用例

```
from unittest import TestCase
from yat.test import Node


class TestSelect(TestCase):
    primary = None
    standby = None

    @classmethod
    def setUpClass(cls):
        self.primary = Node(node='primary')
        self.standby = Node(node='standby')

    def test_select_sessions(self):
        self.primary.sql('select * from v$session').count(200)
        self.standby.sql('select * from v$session').count(1)
        self.standby.shell('zctl.py -t stop')
```

通过`yat.test.Node`对象获取对应node名字的链接对象，并以此对象进行sql和shell操作

### zsql用例

由于zsql用例的sql文本解析和执行都是有yat启动一个zsql子进程来执行的，不受yat控制，所以zsql用例只能通过conn命令进行数据库链接切换

```
conn ${DEFAULT_DB_USER}/${DEFAULT_DB_PASSWD}@${DEFAULT_DB_HOST}:${DEFAULT_DB_PORT}
conn ${ADMIN_DB_USER}/${ADMIN_DB_PASSWD}@${ADMIN_DB_HOST}:${ADMIN_DB_PORT}
```

用户不需要自己在定义${DEFAULT_DB_USER} ${ADMIN_DB_PASSWD}等之类的宏变量了，系统默认会根据nodes.yml中的定义自动定义这些变量的 见：[宏变量说明中的系统默认宏变量章节](http://7.218.109.163/static/html/yat/config/macro/#134)





















# 6. Yat宏系统

## 6.1 配置文件位置

宏配置文件只能配置在`conf/macro.yml`中，用户通过`key-value`的方式指定变量值

为了兼容老版本的yat测试套，支持java properties文件形式的宏配置文件，但是在未来版本可能移除这种兼容支持

## 6.2 使用方法

yat宏系统中的宏变量可以在用例和期望文件中使用

### 6.2.1 在用例中

主要分为两种情况

- 如`sql`脚本等没有类型系统等的专用语言宏变量通过字符替换实现
- 如`shell`、有变量概念的语言，宏变量通过环境变量的形式注入
- 如`python`、`groovy`等高级语言，宏变量通过提高宏变量包库的形式读取宏变量

例如，如果定义宏配置文件如下：

```
COMMON_PATH: temp/test_path
```

#### 在sql用例中

```
select * from tbl_test where path like '%${COMMON_PATH}%';
```

#### 在python用例中

```
from unittest import TestCase
from yat.test import Node
from yat.test import macro


class TestMacro(TestCase):
    node = None

    @classmethod
    def setUpClass(cls):
        self.node = Node()

    def test_select(self):
        sql = 'select * from tbl_test where path like '%{}%'.format(macro.COMMON_PATH)
        self.node.sql(sql).expect(
            (0, 'abc', 34, 'temp/test_path'),
            (1, 'bcx', 35, 'temp/test_path'),
        )
```

#### 在shell用例中

```
zsql ${DEFAULT_DB_USER}/${DEFAULT_DB_PASSWD}@${DEFAULT_DB_HOST}:${DEFAULT_DB_PORT} \
    -c "select * from tbl_test where path like '%${COMMON_PATH}%' 
```

### 在期望文件中

例如上述SQL用例的期望文件查询结果中带`${COMMON_PATH}`变量的实际值，如果环境或者路径改变，期望文件也会频繁修改，为了应对这种情况我们可以在 期望文件中使用宏变量来消除这种路径依赖

```
select * from tbl_test where path like '%${COMMON_PATH}%';

ID | NAME  | MARK | PATH                |
-----------------------------------------
0    abc    34     ${COMMON_PATH}
1    bcx    35     ${COMMON_PATH}
```

## Yat系统默认定义的宏

### RUN_SUITE

表示当前执行的测试套名称，如果有子测试套，就是子测试套的名称

### YAT_SUITE_DIR

表示当前测试套根目录的绝对路径

### YAT_SUITE_TEMP

表示当前测试套根目录下的temp目录的绝对路径

### 节点信息

在`nodes.yml`中配置的每一个节点信息都会对应9个宏变量如下：

Note

`nodes.yml`和节点等概念见章节[nodes配置章节](http://7.218.109.163/static/html/yat/config/nodes)

- <NODE_NAME>_DB_USER
- - <NODE_NAME>_DB_TYPE
- <NODE_NAME>_DB_PASSWD
- <NODE_NAME>_DB_HOST
- <NODE_NAME>_DB_PORT
- <NODE_NAME>_DB_URL
- <NODE_NAME>_DB_NAME
- <NODE_NAME>_SSH_USER
- <NODE_NAME>_SSH_PASSWD
- <NODE_NAME>_SSH_HOST
- <NODE_NAME>_SSH_PORT

这里面的`<NODE_NAME>`表示nodes.yml中定义的节点的名字

例如nodes.yml中有如下定义

```
default:
  host: '127.0.0.1'
  db:
    url: 'jdbc:zenith:@${host}:${port}'
    driver: 'com.huawei.gauss.jdbc.ZenithDriver'
    username: 'yat'
    dbname: 'dbname'
    password: 'gauss@123'
    type: zenith
    port: 1611
  ssh:
    port: 22
    username: yat
    password: 'Gauss_234'

sys:
  host: '127.0.0.1'
  db:
    url: 'jdbc:zenith:@${host}:${port}'
    driver: 'com.huawei.gauss.jdbc.ZenithDriver'
    username: 'sys'
    password: 'Changeme_123'
    dbname: 'dbname'
    port: 1611
  ssh:
    port: 22
    username: root
    password: 'Gauss_234'
```

则默认会定义如下宏变量

```
DEFAULT_DB_USER: yat
DEFAULT_DB_PASSWD: 'gauss@123'
DEFAULT_DB_HOST: 127.0.0.1
DEFAULT_DB_PORT: '1611'
DEFAULT_DB_TYPE: zenith
DEFAULT_DB_URL: 'jdbc:zenith:@${host}:${port}'
DEFAULT_DB_DBNAME: 'dbname'

DEFAULT_SSH_USER: yat
DEFAULT_SSH_PASSWD: 'Gauss_234'
DEFAULT_SSH_HOST: 127.0.0.1
DEFAULT_SSH_PORT: 22

SYS_DB_USER: sys
SYS_DB_PASSWD: 'Changeme_123'
SYS_DB_HOST: 127.0.0.1
SYS_DB_PORT: '1611'
SYS_DB_URL: 'jdbc:zenith:@${host}:${port}'
SYS_DB_DBNAME: 'dbname'

SYS_SSH_USER: root
SYS_SSH_PASSWD: 'Gauss_234'
SYS_SSH_HOST: 127.0.0.1
SYS_SSH_PORT: 22
```























# 7. env.sh配置说明

最新版本yat已经移除对env.sh的支持，请使用macro.yml进行变量设置

















# 8. Yat 调度文件语法和功能说明

Yat执行测试套时需要指定调度文件来按用户指定的调度逻辑执行，下面介绍了两种当前支持的`Yat`调度文件

## 概述

`Yat`执行测试套时需要指定调度文件来按用户指定的调度逻辑执行，当前`Yat`支持两种调度文件格式：

1. `Regression Format`
2. `Yat Format`

下面分别对两种调度文件格式进行语法和功能说明

## Regression Format

Regression 格式的调度文件是从 Regression 框架沿袭过来的，调度文件优点简单易懂，缺点也很明显对于较大的调度文件，文件会很长，前后逻辑关系混乱，缺乏灵活性。

Yat在此基础上进行了扩展和和功能丰富，下面进行说明。

### 原始 Regression 格式调度文件语法

```
test: test_case_001 test_case_002
test: test_case_003
test: test_case_004 test_case_005 test_case_006
```

**语法要点**：

- 一组用例写在 `test：` 后面，同一组用例必须写在**同一行**，用例之间用空格划分
- 多组用例串行列出

**功能要点**：

- 同一组用例并行执行
- 组与组之间按照先后顺序串行执行

### Yat 扩展后的 Regression 格式调度文件语法

扩展后的语法兼容`Regression`格式语法，同时提供两级语法支持

#### level 1

```
setup: setup_case_001(valid = false) setup_case_002(valid = false)
macro: DB_USER test_user1
group: test_case_001 test_case_002
group: test_case_003(diff = false valid=false)
group: test_case_004 test_case_005
       test_case_006 test_case_007
       test_case_007 test_case_008

import: sub-suite.schd
cleanup: cleanup_case
```

**语法要点**：

- 每组用例用 `group:` 开头，当然老版本的 `test:` 开头依然支持，但是建议都用 `group:` 开头，**用例之间可以任意换行**
- `setup` 用例组表示一个测试套中的前置用例
- `cleanup` 用例组表示一个测试套中的后置清理用例
- `macro` 标签不是一个用例组，表示一个宏变量定义
- `import` 标签不是一个用例组，表示导入子调度文件
- 用例名字后面括号中的键值对（`valid = false diff=false`）表示用例属性，一个用例可以有多组属性，或者没有属性

**功能要点**：

- `setup` 用例组无论放到哪里都会**最先**执行
- `cleanup` 用例无论放到哪里都会**最后**执行
- `macro` 标签配置的宏变量可以在本组用例中使用
- `import` 导入的子调度文件

#### level 2

```
name: user_without_grant
setup: setup_case_001(valid = false) setup_case_002(valid = false)
macro: DB_USER test_user1
group: test_case_001 test_case_002
group: test_case_003(diff = false)
group: test_case_004 test_case_005 test_case_006
import: sub-suite.schd

------

name: user_with_grant
setup: setup_case_003(valid = false)
macro: DB_USER test_user2
group: test_case_001 test_case_002
group: test_case_003(diff = false)
group: test_case_004 test_case_005 test_case_006
import: sub-suite.schd
group: test_case_100
cleanup: cleanup_case
```

在`level 1`的基础上，用户可以指定`name`选项，指定子测试套名称，并通过`------`分隔开两个子测试套











# 9. multi-suite schedule

`Yat Schedule`是`Yat`提供的一种同时调度多个`Yat`测试套的调度器，用户通过制定调度文件来进行多个`Yat`测试套的并行或串行的调度

## Yat Schedule文法说明

### 并行调度

```
parallel {
    suite 'path/to/suite/dir/1';
    suite 'path/to/suite/dir/2' '-s' 'schedule-A.schd';
    suite 'path/to/suite/dir/2' '-s' 'schedule-B.schd';

    ...
}
```

- 其中`parallel {}`表示一组并行调度的调度列表，将所需要进行调度的测试套列表写进`{}`中间即可
- `suite suite-path param1 param2 param3 ...` 描述了调度一个测试套需要的信息，包括：
- - 关键字`suite`
- - `suite-path`测试套的路径，此路径如果是相对路径，相对`schedule`调度文件所在目录
- - 参数列表`param1 param2 param3 ...`运行yat测试套需要的参数，相当于运行`yat suite run param1 param2 param3 ...`
- `parallel {}`中所有的测试套都是并行调度的

### 串行调度

```
serial {
    suite 'path/to/suite/dir/1';
    suite 'path/to/suite/dir/2' '-s' 'schedule-A.schd';
    suite 'path/to/suite/dir/2' '-s' 'schedule-B.schd';

    ...
}
```

所有的文法表示都和并行调度相同，不同点：

- 调度组以`serial`开头
- 所有的测试套一个一个串行执行

### 串行并行嵌套调度

```
serial {
    suite 'path/to/suite/dir/1';
    suite 'path/to/suite/dir/2' '-s' 'schedule-A.schd';
    suite 'path/to/suite/dir/2' '-s' 'schedule-B.schd';

    ...

    parallel {
        suite 'path/to/suite/dir/1';
        suite 'path/to/suite/dir/2' '-s' schedule-A.schd '-m' single;
        suite 'path/to/suite/dir/2' '-s' 'schedule-B.schd';

        serial {
            suite 'path/to/suite/dir/1';
            suite 'path/to/suite/dir/2' '-s' 'schedule-A.schd';
            suite 'path/to/suite/dir/2' '-s' 'schedule-B.schd';
        }
    }

    ...
}
```

- 理论上嵌套层次没有限制，嵌套层次限制于内存资源和操作系统最大线程和进程数，建议最多嵌套2层
- 可以任意组合`serial {}`和`parallel {}`块儿

### 调度文件规范

- 一般情况下调度文件文件后缀用.ys结尾
- 调度文件放到所有测试套所在目录的上层目录

## 命令行接口说明

### 执行调度

```
yat schedule -s all.ys
```

### 帮助信息查看

```
yat schedule --help
```













# 10. sql 用例编写规范

Warning

yat支持的sql，是标准SQL的超集，即在标准SQL的基础上进行了扩充，所有标准SQL都支持，扩展点在下面章节有详细说明

## 标准SQL用例编写

所有SQL都以`;`结尾，包括扩充的SQL语法。目标数据库支持的SQL都可以支持；存储过程等块儿SQL，以`/`结尾，`/`后面不需要再添加一个`;`， 与大部分数据库的SQL写法一致，这里不做过多说明。

## 用例结果打印说明

没有返回结果的`SQL`，如`DDL`，`DCL`等`SQL`，执行成功后直接打印`SQL SUCCESS`，如果`SQL`语句是一个查询，默认打印如下风格的输出

```
select * from abc;

+----+------+-------------------------------+------------------------+
| ID | NAME | BORTH                         | IMG                    |
+----+------+-------------------------------+------------------------+
| 1  | abc  | 2018-01-01 00:00:00.000000000 | 334243bb234af234fbbc00 |
| 1  | abc  | 2020-01-01 00:00:00.000000000 | c8ff33                 |
| 2  | xxx  | 2020-02-01 00:00:00.000000000 | ffff33                 |
| 3  | ddd  | 2020-02-03 00:00:00.000000000 | 884433                 |
| 4  | ccc  | 2020-01-06 00:00:00.000000000 | 880033                 |
| 5  | fff  | 2020-01-03 00:00:00.000000000 | 889933                 |
| 6  | 23a  | 2020-01-04 00:00:00.000000000 | 8fff33                 |
| 7  | a23  | 2020-01-01 00:00:00.000000000 | 55ff33                 |
| 8  | 111  | 2020-01-01 00:00:00.000000000 | 00ff33                 |
| 1  | abc  | 2020-01-01 00:00:00.000000000 | c8ff33                 |
| 2  | xxx  | 2020-02-01 00:00:00.000000000 | ffff33                 |
| 3  | ddd  | 2020-02-03 00:00:00.000000000 | 884433                 |
| 4  | ccc  | 2020-01-06 00:00:00.000000000 | 880033                 |
| 5  | fff  | 2020-01-03 00:00:00.000000000 | 889933                 |
| 6  | 23a  | 2020-01-04 00:00:00.000000000 | 8fff33                 |
+----+------+-------------------------------+------------------------+
```

## 扩充的SQL语法

Note

扩充的`SQL`都有明显的标志就是关键字以`@`开头

举例：

```
create user abc identity by 'Gauss_234';
grant dba to abc;

@connect abc/Gauss_234;

create table abc
(
    id int,
    name varchar(20),
    address varchar(1024),
    img varbinary(20000),
    birthday date
);

insert into abc values(?, ?, ?, ?, ?);

@batch
{
    int 1 str 'Javen' str 'Swordsman Museum' bytes '00FA303030CB' date '1991-01-22'
    int 2 str 'Alice' str 'Swordsman Museum' bytes 'EE23A303030CB' date '1991-01-23'
    int 3 str 'Kat' str 'Swordsman Museum' bytes 'FF23A303030CB' date '1991-01-24'
    int 4 str 'Kathleen' str 'Swordsman Museum' bytes '00FB00A303030CB' date '1991-01-25' 
}

select * from abc;

@set autocommit false;

insert into abc values(10, 'XX', 'None', '', '2020-1-1');

-- do not commit

@sh cm ctl stop -H all;
@sh cm ctl start -H all;

select * from abc;
```

上面例子中我们使用`@connnect`命令重新用新用例链接数据库，在建表完成后，使用`@batch`命令，执行批量绑定插入操作，通过`@set`命令设置默认提交， 通过`@sh`命令执行`shell`命令

所有的扩展命令说明如下：

### @set

执行设置命令，设置当前链接属性，可支持的链接属性设置如下

#### autocommit

设置当前链接是否自动提交

```
@set autocommit [true/false];
```

#### charset

设置当前编码格式

```
@set charset 'utf-8';
@set charset 'gbk'
```

#### echo

控制是否打印运行情况和输出

```
@set echo [true/false];  -- 所有输出全部打开/关闭
```

echo还可以指定子选项来控制命令回显、命令结果输出、注释信息输出等，见下面详细描述

##### echo result

控制执行结果是否输出

```
@set echo result [true/false];
```

##### echo statement

控制执行命令是否回显

```
@set echo statement [true/false];
```

##### echo comment

控制注释是否输出

```
@set echo comment [true/false];
```

### @connect/@conn

```
@conn/@connect/conn/connect user/password[@ip[:port]];
```

放弃当前链接，重新以新的用户链接数据，或者链接其他数据

例如：

重新以yat用户链接

```
@conn yat/Gauss_234;
```

重新以链接到备机

```
conn yat/Gauss_234@192.168.1.2:4500;
```

重新以当前用来连接数据库

```
@conn;
```

### @desc/@describe

打印表的列值信息

### @bind

已绑定变量的方式执行SQL

例子：

```
select * from gcc where id > ? and name like ?;

@bind
{
    int 123 str abc
}

insert into table values(?, ?, ?);

@bind
{
    int 0 int 1 int 1
}
```

如果某个sql中带`?`即以绑定参数方式执行，语句后面需要紧跟一个`@bind`块儿，在块儿中输入绑定变量的类型和值

支持的数据类型如下,和对应常见数据库类型如下：

- str: varchar/char/nvarchar/varchar2/clob/text/longtext
- int: integer/int/smallint/tinyint
- long: bigint/long
- float: float
- double: double
- number: number/decimal
- bytes: blob/varbinary/binary/raw/image
- date: date
- time: time
- datetime: datetime/timestamp

### @batch

以批量绑定的方式执行SQL，此类SQL只能是无返回值的SQL，常见的如批量插入

例子：

```
insert into table values(?, ?, ?);

@batch
{
    int 0 int 1 int 1
    int 0 int 1 int 1
    int 0 int 1 int 1
    int 0 int 1 int 1
    int 0 int 1 int 1
    int 0 int 1 int 1
    int 0 int 1 int 1
    int 0 int 1 int 1
    int 0 int 1 int 1
    int 0 int 1 int 1
    int 0 int 1 int 1
}
```

批量插入数据11条

### @sh/@shell

执行本地`SHELL`命令

Note

shell命令兼容zsql debug模式下的!形式执行shell命令，例如：`\! zctl.pyt -t stop`，并且结尾可以不带`;`，用@sh/@shell结尾需要带`;`

例如：

```
@sh zctl.py -t stop;
@sh zctl.py -t start;
\! zctl.pt -t start
```

通过上述操作重启`zenith`数据库，可以执行任意SQL，但是注意必须以`;`结尾，如果shell中有`;`，需要用`'`引用起来 例如：

```
@sh 'zctl.py -t stop; zctl.py -t start';
```

### @for

循环之下块儿中的语句

语法如下：

```
@for (count: 10 [timing: timing_name [timing_type: [sum/average]]])
{
    <statements>
}
```

`<statements>`可以是任何sql或者扩展的sql

例如：

测试两表关联查询10次数的平均耗时

```
@for (count: 10 timing: time_select, timing_type: average)
{
    select count(1) from 
    (
        select * from a, b 
        where 
            a.id = b.id and
            (a.cast > 0.2 or b.cast < 0.1) 
        group by a.name
    );
}
```

测试批量插入10条数据的总耗时

```
@for (count: 10 timing: time_batch, timing_type: sum)
{  
    insert into tbl_test values(?, ?, ?);
    @bind { int 1 str abc int 0 }
}
```

### @timing

计算块儿中语句执行耗时

### @compare

执行块儿中的groovy句子，返回true打印成功，否则打印失败

### @eval

执行块儿中groovy句子，打印返回结果

### @var/@then

执行块儿中的代码，并经输出放入变量中，后续可以通过@then进行变量结果验证

例如： dump命令往往会打印很多无关信息到result文件中，导致用例输出diff不稳定，通过@var可以截获输出字符串到一个变量中，并在@then块儿中进行输出验证

```
drop table if exists abc;
create table abc(id int);
@bind {
    int 1
    int 2
    int 3
}
commit;

@var(out) {
    dump table abc into file 'temp/abc.dump';
} @then {
    // 判断输出中是否包含"dump table successfully"字符串
    out.contains("dump Table successfully")
}

@var(out) {
    dump table abc into file 'temp/abc.dump';
} @then {
    // 判断输出中是否包含给定的正则表达式并且 包含给定字符串
    // 正则表达式中开头的(?ms)表示跨行匹配，如果输出是多行的，不加（？ms)会导致匹配不上
    out ==~ /(?ms)Total \d+ rows dump/ && out.contains("dump Table successfully")
}
-- var 将{...}里面的sql或者shell代码执行的输出放到变量out里面，后续可以调用then进行结构判定
@var(out) {
    select * from abc;
} @then {
    // 进行diff比较
    diff(out, """
        select * from abc;
        +----+
        | ID |
        +----+
        | 1  |
        | 2  |
        | 3  |
        +----+
    """)
}
```

Warning

注意：`@then{...}`代码块中的代码其实是`groovy`表达式代码，除了上述举例外，用户可以输入任意`groovy`语言支持表达式，但是要求表达式的返回值是`Boolean`类型即可 另外then里面的代码注释需要改为groovy代码注释，`/* */`多行注释和`//`单行注释都可以

### @pipe

执行块儿中的代码，并将输出放入指定文件中，一般在我们不关注结果正确性和输出的情况下使用，里面的语句执行失败了也不报错

例如：

```
@pipe("temp/abc.out") {
    select * from tst;
    dump table tst into file "temp/a.data";
}
```















# sql 单元测试用例编写规范

Note

Sql单元测试用例，是专门设计的一种符合现代测试规范的sql用例形式

## 举例

**文件： test.u.sql**

```
@setup {
    drop table if exists utst;
    create table utst(id int, name varchar(20));
    insert into utst values(?, ?);
    @batch {
        int 1 str 'sss'
        int 2 str 'bbb'
        int 3 str 'xxx'
    }
    commit;
}

@test {
    @when {
        @var(out) { select * from utst; }
        select * from utst;
    }

    @then {
        out.contains("sss")
    }
}

@test {
    @when {
        @var(out) { select * from utst; }
        @var('dump', true) { dump table utst into file 'temp/abc.dmp'; }
    }

    @then {
        out.contains("sss") && dump.contains("Dump TABLE successfully")
    }
}

@test {

    @when {
        @var(out) { select * from utst; }
        @var('dump', true) { dump table utst into file 'temp/abc.dmp'; }
    }

    -- 也可以写多个then来判断，前一个then失败，后面的then也会执行
    @then {
        out.contains("sss")
    }

    @then {
        dump.contains("Dump TABLE successfully")
    }

    @cleanup {
        -- 清理导出文件，如果存在的话
        @sh if [ -f "temp/abc.dmp" ] then rm "temp/abc.dmp"; fi
    }
}

@cleanup {
    drop table utst;
}
```

sql单元测试用例需要满足如下约束：

1. sql单元测试用例文件名以`.u.sql`结尾
2. 可以执行sql用例的任何语句
3. 顶层只能写@setup @cleanup @test三种语句，sql语句卸载这三种语句块儿内部，@setup和@cleanup可选
4. @setup和@cleanup语句代表初始化和清理动作，@setup一定最先执行，如果执行失败，则停止执行，@cleanup一定在最后执行，并且无论其他sql语句执行失败与否
5. 用例以@test块组织，每个@test块儿中有@when和@then组成，@when中执行测试语句，@then中执行结果判断，需要配合@var命令来获取语句输出，并对输出进行判断
6. 顶层@setup和@cleanup只能写一个，@test块中的@setup和@cleanup也只能在test块中分别写一个















# python单元测试用例编写指导

Warning

虽然框架支持非单元测试（可以直接执行的）python用例，但是建议用户都使用python单元测试用例； 当前支持：unittest和pytest两种测试框架， python单元测试用例遵循所有的 python单元测试用例规范，用例结构清晰，不建议使用非单元测试用例

非单元测试用例编写规范见：[非单元测试用例规范](http://7.218.109.163/static/html/yat/case/python)

## 单元测试用例基本要求

先看下面例子：

**unittest**

```
from unittest import TestCase
from yat.test import Node

class TestSelect(TestCase):
    node = Node(node='default')

    def setUp(self):
        self.node.sql('select 1').ok()

    def tearDown(self):
        self.node.sql('select 1').ok()

    @classmethod
    def setUpClass(cls):
        pass

    @classmethod
    def tearDownClass(cls):
        pass

    def test_select_session(self):
        self.node.sql('select * from v$session').contains(
            ('1', '2', 'zsql', 'select * from v$session')
        )

    def test_restart_db(self):
        self.node.sh('zctl.py -t stop').ok()
        self.node.sh('zctl.py -t start').ok()

    def test_select_user_table(self):
        pass

    # ... other test case here
```

unittest是python官方支持的单元测试用例框架，具体的使用方法可以上官网学习，这里没有必要重复一遍

> 我们推荐写pytest用例，后续举例以pytest主

**pytest**

```
class TestSelect:
    @classmethod
    def setup_class(cls):
        pass

    @classmethod
    def teardown_class(cls):
        pass

    def test_select_session(self, node):
        node.sql('select * from v$session').contains(
            ('1', '2', 'zsql', 'select * from v$session')
        )

    def test_restart_db(self, node):
        node.sh('zctl.py -t stop').ok()
        node.sh('zctl.py -t start').ok()

    def test_select_user_table(self):
        pass

    # ... other test case here
```

`pytest`是对`unittest`能力不足的补充，可以让我们写出更为简洁，易维护的测试代码来，`pytest`官方文档结束的也很清楚，具体用法请上官网学习，这里不再赘述

下文介绍`Yat`框架对`pytest`和`unittest`的新增能力

## 数据驱动测试

### 介绍

我们经常遇到测试逻辑相似的测试代码，只是测试过程中的数据不同，这种情况下没有必要重复写很多相似的代码

```
def be_test_func(a, b):
    """
    一个测试函数，为了便于理解，实现了一个a+b功能的最简单函数，
    实际情况下，被测函数往往相当复杂
    """
    return a + b

def test_func1():
    """ 测试零只可以计算 """
    assert be_test_func(0, 0) == 0


def test_func2():
    """ 测试负数可以计算 """
    assert be_test_func(0, -1) == -1


def test_func3():
    """ 测试可以计算超大值 """
    assert be_test_func(0xffffffff, 1) == 0x100000000

# 其他等价类测试 ...
```

上述测试目的是测试`be_test_func`函数在各种边界值情况下，都能正常工作，但是显然写了很多重复的代码，也不利于维护，比如`be_test_func` 现在我们要求`be_test_func`支持浮点数运算，返回结果也是浮点数，这个时候上述测试用例就需要修改了，因为对浮点数进行`==`比较是不准确的，我们需要改为 对函数预算值与期望值的差小于一个精确误差值内即可，例如改为：

`abs(be_test_func(a, b) - expect) <= 0.00000001`

这样如果我们的等价类组合有几百个，修改工作量巨大

通常为了避免此类问题，我们可以将测试场景进行抽象，把导致测试用例差异的部分，提炼出来，面向数据的变化进行思考，对上面问题，这里面的测试思路是，构造一些 边界值然后调用函数对结果进行正确性校验，这样我们完全可以通过`循环`来解决

```
def test_func():
    dt = 0.00001

    data = (
        (0, 0, 0),
        (0, -1, -1),
        (0.0, 0.0, 0.0)
        # ...
    )
    for a, b, expect in data:
        assert abs(be_test_func(a, b) - expect) <= dt
```

这样我们就解决了，工作量大，不易维护的问题，但是还是引入了几个新问题

1. 循环中如果有一个用例失败，后面的用例就不会执行了
2. 额外的开销：需要写数据定义和循环类代码
3. 测试意图不明显，测试点混杂在混合代码中间

为了解决这些新问题，我们利用`python`灵活的`元编程`能力，简化操作，显性化数据驱动测试意图，具体我们介绍`pytest`和`unittest`下的使用方法，其他框架暂不支持

### pytest

对于上面的场景，pytest的写法如下：

```
import pytest

dt = 0.00001

@pytest.mark.data(
    (0, 0, 0),
    (0.0, 0.0, 0.0),
    (0, -1, -1.0),
    # ...
)
def test_func(a, b, expect):
    assert abs(be_test_func(a, b) - expect) <= dt
```

我们可以很清晰的看到测试场景在装饰器（`@pytest.mark.data`）的参数中，并且每一个测试场景都会生成一个新的测试步骤，其中一个失败了，其他的也会继续执行

同时代码也得到了简化，我们不需要循环代码，专注于测试逻辑本身，后续修改场景和增减测试数据都非常容易

#### 数据组合场景

```
@pytest.mark.data(*items)
```

使用上述注解会循环执行参数中的测试数据，例如

```
@pytest.mark.data((1, 2), (3, 6), (5, 6))
def test_less(a, b):
    assert a < b
```

上述代码会产生3组测试用例`test_less(1, 2), test_less(3, 6), test_less(5, 6)`

#### 笛卡尔积组合场景

许多场景下，我们的组合条件很多，我们就是要测试这些条件的全组合场景（笛卡尔积或者多层循环），组合起来后数据量巨大无比， 一行一行通过`tuple`或者`list`表示出来，比较笨拙，这里`yat`提供一个装饰器`@pytest.mark.produce`来生成组合条件的笛卡尔积

```
@pytest.mark.product(*sequences)
```

例如我们要测试`GaussDB` 数据库的数据类型转换能力，这样我们需要对全部类型进行一个正交矩阵验证：

```
from yat.test import Node

all_data_type = (
    'int',
    'bigint',
    'varchar',
    'double',
    # ...
)

create_table_ddl = '''
    create table t_datatype(
        f1 int,
        f2 bigint,
        f3 varchar(20),
        ...
'''

type_filed_map = {
    'int': 'f1',
    'bigint': 'f2',
    'varchar': 'f3'
    # ...
}

@pytest.mark.product(all_data_type, all_data_type)
def test_sql_datatype_convert(from_type, to_type):
    with Node() as node:
        assert node.sql('drop table if exists t_datatype')
        assert node.sql(create_table_ddl)
        # ... insert mock data to t_datatype tables code
        assert node.sql(f'select cast({type_filed_map[from_type]} as {to_type}) convert_value from t_datatype')
```

这样我们用很短的代码，就测试完了所有数据类型的类型转换了

> 其实上述测试场景还不算完备，因为不是任意两种数据类型都可以相互转换的，有一些不支持，是有失败场景的，这个如何解决，看下面从文件读取测试数据章节 这里只是说明`product`注解的威力

#### 组合场景

测试过程中会遇到，对一个序列进行组合的场景（这里的组合是数学意义上的组合），例如从`ABCD`中任意选取2个的组合序列为：`AB AC AD BC BD CD` 实际场景中这个组合数会很大，手写组合序列不现实，这里提供一个装饰器来解决`@pytest.mark.combinations`

```
@pytest.mark.combinations(sequence, count)
```

- sequence表示要进行组合的序列
- count表示每次生成的子序列的个数

例如：

```
@pytest.mark.combinations('ABCD', 2)
def test_comb(a, b):
    """ test code here """
```

将会产生6个测试点

#### 排列场景

排列是数学意义上的排列，和上述组合场景类型，这里不做过多介绍了

```
@pytest.mark.permutations(seq, count)
```

#### 从文件中读取测试数据

使用注解`@csv(*csv_files)`从文件中读取测试用例数据

```
@pytest.mark.csv(*csv_files, with_header=False, format='row')
```

接着上面的例子，我们需要对不同的数据类型之间的组合进行类型转换，提供一张使用csv写的数据类型矩阵图

```
datatypes,int,varchar,bigint,...
int,ok,ok,ok,...
varchar,ok,ok,ok,...
bigint,ok,ok,ok,...
...
```

然后使用csv读取转换矩阵

```
import pytest
import re

# other code

@pytest.mark.csv("convert.csv", with_header=True, format="item")
def test_convert(row, col, value):
    res = node.sql(f'select cast({type_filed_map[row]} as {col}) convert_value from t_datatype')
    if value == 'ok':
        assert res
    else:
        assert re.match(r'GS-XXXXX', res.error) is None
```

### unittest

`unittest`的装饰器和`pytest`的类似，只是使用上有一些不同，如下面例子

```
import unittest
from yat.test import ddt


def be_test_fun(a, b, c):
    return (a + b) * c


@ddt.ddt()
class TestDDT(unittest.TestCase):
    @ddt.produce((1, 2, 3), (2, 4, 6), (3, 4, 6))
    def test_ddt_1(self, a, b, c):
        self.assertEquals(be_test_fun(a, b, c), (a + b) * c)

    @ddt.data((1, 2), (0, 9), (3, 6))
    def test_ddt_2(self, a, b):
        self.assertTrue(a < b)
```

如上和pytest有几个不同点

1. 需要在测试类上加装饰器`@dt.ddt()`
2. 只能写成类的形式，不能讲`produce` `data`等数据驱动测试装饰器用在类外的函数上

其他使用步骤和`pytest`一样，`unittest`提供的装饰器列表如下，这里不详细介绍了

- data(*seq)
- product(*seqs)
- random_product(*seqs, count)
- combinations(seq, count)
- combinations_with_replacement(seq, count)
- permutations(seq, count)
- csv(*csv_files, with_header=False, format='row')

## yat公共库（AW）参考

### Node对象

#### Node.sh

在给定节点上执行shell命令

```
Node.sh(cmd: str) => ShellResult
```

例子：

```
import time

class TestRestart:

    def test_restart(self, node):
        node.sh('zctl.py -t stop; zctl.py -t start').ok()

        while True:
            if node.sh('ps aux | grep zengine | grep -v grep').return_code != 0:
                time.sleep(1)
                break
```

#### Node.scp_put

```
Node.scp_put(_from: str, to: str) => None
```

发送文件到此节点所在环境上

#### Node.scp_get

```
Node.scp_get(_from: str, to: str) => None
```

从此节点所在环境下载文件

#### Node.sql

在给定节点上执行sql

```
Node.sql(sql, *params) => SqlResult
```

```
class TestSql:
    def test_sql(self, node):
        data = (
            (1, 'abc'),
            (2, 'bbc'),
            (3, 'mcc')
        )
        node.sql("create table t_test(id int, name varchar(20))").ok()
        node.sql('insert into t_test (id, name) values(?, ?)', data).ok()
        node.sql('select * from t_test').expect(*data)
```

#### BaseResult

SqlResult和ShellResult的基类， 主要方法如下

##### BaseResult.ok

期望结果执行成功

```
Node.sql('create table t_test(id int)').ok()
```

##### BaseResult.res

获取sql执行结果，有如下两种情况

1. sql执行失败：res等于报错信息，res是一个字符串类型
2. sql执行成功且sql是查询语句：res等于查询结果集，类型是一个元组的元组
3. sql执行成功且sql是非查询语句：res等于None

##### BaseResult.ands

将多个判断串联起来执行结果取与操作

```
class TestAnds:
    def test_sql(self, node):
        data = (
            (1, 'abc'),
            (2, 'bbc'),
            (3, 'mcc')
        )
        node.sql("create table t_test(id int, name varchar(20))").ok()
        node.sql('insert into t_test (id, name) values(?, ?)', data).ok()
        node.sql('select * from t_test').ands(
            ('contains', 'bbc'),
            ('contains', 'abc')
        )
```

##### BaseResult.ors

将多个判断串联起来执行结果取或操作

#### SqlResult

继承于BaseResult

##### SqlResult.res

继承方法，将BaseResult描述

##### SqlResult.ok

继承方法，将BaseResult描述

##### SqlResult.expect

期望结果

##### SqlResult.error

期望sql执行失败，且失败信息为用户指定信息

##### SqlResult.contains

期望sql查询

##### SqlResult.regex

##### SqlResult.rows

#### ShellResult

继承于BaseResult，方法如下

##### ShellResult.res

##### ShellResult.ok

##### ShellResult.expect

##### ShellResult.return_code

##### SqlResult.contains

##### SqlResult.regex

##### SqlResult.code

##### SqlResult.not_code

















# zsql用例

## 介绍

zsql用例以.z.sql作为后缀，内部是直接调用zsql去执行sql用例







# yat下用groovy语言写junit单元测试用例

> 和java语言的单元测试用例一样，只是用groovy语言去编写用例而已

给出一个例子：

```
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test

class TestJunit {
    @Test
    void testBase1() {
        Assertions.assertEquals(3, 1 + 2)
    }

    @Test

    void testBase2() {
        def exception = Assertions.assertThrows(ArithmeticException.class, () -> {
            def a = 1 / 0
        })

        Assertions.assertEquals("Division by zero", exception.getMessage())
    }
}
```

几乎和java语言写单元测试用例一样

## yat下用例文件命名

用例文件必须以.groovy结尾

## 使用日志

默认支持slf4j，日志文件输出到result目录，名称是用例名称+.log后缀

例如：

```
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import org.util.logging.Slf4j

@Slf4j
class TestJunit {
    private static Logger log = LoggerFactory.getLogger(TestJunit.class)

    @Test
    void testBase1() {
        Assertions.assertEquals(3, 1 + 2)
        log.info("success")
    }
}
```



































# spock单元测试用例

## 文件命名

用例文件必须以.spec.groovy结尾

## 基本介绍

### 用例结构

```
class MyFirstSpecification extends Specification {
  // fields
  // fixture methods
  // feature methods
  // helper methods
}
```

详细信息参加spock官方文档，下面给出一个例子

```
import spock.lang.*

class TestSpock extends Specification {
    /**
     * 基本用法
     */
    def testBase1() {
        given:
        def a = 1
        def b = 2
        expect:
        a + b == 3
    }

    def testBase2() {
        given:
        def a = 1
        def b = 2
        when:
        def c = a + b
        then:
        c == 3
    }

    /**
     * 期望抛出异常
     */
    def testBase3() {
        given:
        def a = 1
        def b = 0
        when:
        def c = a / b
        then:
        thrown ArithmeticException
    }
    /**
     * 测试数据驱动测试（表格驱动测试），基本用法
     */
    def testDDT1(numA, numB, numC) {
        given:
        def numD = 2

        expect:
        (numA + numB) * numD == numC

        where:
        numA | numB | numC
        1    | 2    | 6
        3    | 3    | 12
        10   | 1    | 22
    }

    /**
     * 测试数据测试，数据组合用法
     */
    def testDDT2(numA, numB, numC) {
        expect:
        numA + numB == numC

        where:
        [numA, numB] << [
                [1, 2, 3],
                [0, 3],
        ].combinations()
        numC << [1, 2, 3, 4, 5, 6]
    }

    def testDDT3(numA, numB, numC) {
        expect:
        numA + numB + numA > 0

        where:
        [numA, numB, numC] << [
                1,
                2,
                3
        ].permutations()
    }
}
```

### yat提供的AW

yat提供了在数据库测试时的基本AW库： Node对象库，用户可以灵活使用，下面通过例子介绍

```
import spock.lang.*
import com.huawei.gauss.yat.testing.Node

class TestSql extends Specification {
    @Shared def node = new Node()

    /**
     * 测试使用AW库进行sql操作和结果验证
     */
    void testSqlBase1() {
        given:
        def node = new Node()

        when:
        def res = node.sql("select * from dv_sessions")

        then:
        res.rowCount() > 0
    }

    /**
     * 测试使用AW库进行sql操作和结果验证
     */
    void testSqlBase2() {
        when:
        node.sql('drop table if exists abc')
        node.sql("create table abc(id int)")
        node.autocommit(false)
        try {
            for (int i = 0; i < 5; i++) {
                node.sql('insert into abc values(?)', i)
            }
            node.commit()
        } finally {
            node.autocommit()
        }

        then:
        assert node.sql('select * from abc') == [
                [0],
                [1],
                [2],
                [3],
                [4],
        ]
    }

    /**
     * 测试使用AW获取原始API对象进行sql操作和结果验证
     */
    void testSqlOrigin1() {
        when:
        def conn = node.getConnection()

        def stmt1 = conn.createStatement()
        stmt1.execute('drop table if exists abc')
        stmt1.execute("create table abc(id int)")

        def stmt = conn.prepareStatement('insert into abc values(?)')

        for (int i = 0; i < 5; i++) {
            stmt.setInt(1, i)
            stmt.addBatch()
        }

        stmt.executeBatch()
        def res = stmt1.executeQuery('select * from abc')
        then:
        // assert res.rowCount() == 5
        assert res == [[0], [1], [2], [3], [4]]
    }

}
```

## Node 对象方法介绍

### 构造方法

- `Node()`
- `Node(String nodeName)`
- `Node(String nodeName, Properties props)`

用户直接new一个Node对象即可，对象构造时会自动读取yat配置的用户名密码信息，例如

```
def node = Node() # 读取名称为DEFAULT的节点配置信息
node = Node('standby') # 读取名称为S的节点配置信息

# 修改standb节点默认用户名密码信息，并建立Node对象
def props = new Properties()
props.setProperty("dbUser", "user1")
props.setProperty("dbPassword", "****")
node = Node('standb', props)
```

### 获取连接信息

- `Node.getDbHost()`
- `Node.getDbPort()`
- `Node.getDbUser()`
- `Node.getDbPassword()`
- `Node.getDbName`
- `Node.getDbType()`
- `Node.getSshHost()`
- `Node.getSshPort()`
- `Node.getSshUser()`
- `Node.getSshPassword()`

### 新建一个连接

- `Node.getConnection()`
- `Node.getConnection(String driver, String url, String user, String password)`
- `Node.getConnectionWithDriverUrl(String driver, String url)`
- `Node.getConnectionWithUrl()`
- `Node.getConnectionWithUserPassword()`

### 直接执行sql

- `Node.sql(sql, ...args)`
- `Node.isAutocommit()`
- `Node.autocommit(boolean autocommit=true)`
- `Node.commit()`

例子：

```
def node = Node()

node.sql('create table abc(id int)')
node.sql('insert into abc values(?)', 10)
```

## 使用日志

参见unit groovy用例























# yat下的c/c++语言单元测试用例

```
yat下的c/c++测试用例基于gtest开发，做了包装和简化，用户只需要关心测试用例即可，如何编译、如何执行、结果判断都由框架进行
```

## 依赖

1. Yat >= 0.10.31
2. g++ >= 5.4 / clang++
3. google test framework(gtest)

用户需要在测试环境中自行安装依赖

## gtest用例基本介绍

### 编写代码

**test_sql_query.cc**

```
#include <gtest/gtest.h> 

TEST(SqlQuery, QueryEmpty) {
    ASSERT_EQ(1, 1);
}

TEST(SqlQuery, QueryOneLine) {
    ASSERT_TRUE(1 == 2);
}

// ...

int main(int argc, char **argv) {
    ::testing::InitGoogleTest(&argc, argv);
    return RUN_ALL_TESTS();
}
```

### 测试执行

```
gcc test_sql_query.cc -l gtest -lpthread -o test
./test
```

具体参考官方文档：<https://google.github.io/googletest/primer.html>

## yat下的gtest用例

### 和原生gtest用例区别

1. 用户不用写主函数了，编译时自动带上了gtest_main库
2. 用例名字必须是tc_xxx_..._xxx.cc形式

### 初始化

用户需要把gtest动态库和其他三方库安装到`{library_path}/lib`目录，需要把gtest和其他三方库的头文件放到`{library_path}/include`目录

其中`{library_path}`默认是测试套根目录，用户也可以使用--library/-L去指定目录

### 编写用例

将用例编写完成并按一定目录结构放的到testcase目录即可

### 调度文件

调度文件是标准的yat调度文件，参加yat调度文件章节

### 测试执行

按下述命令自动按照调度文件执行用例

```
yat suite
```

 





















# yat下的go语言单元测试用例

```
yat下的go单元测试用例基于go原生testing测试框架，yat框架只是根据调度文件自动执行所有单个测试文件
```

## 依赖

1. Yat >= 0.10.31
2. go >= 1.14

用户需要在测试环境中自行安装依赖

## go原生单元测试

### 约束

1. 单元测试文件必须命名为xxx_test.go的形式
2. 单元测试文件中的测试项必须是TestXxx形式的函数
3. 方法参数必须是*testing.T/*testing.B/*testing.TB

### 基础例子

**add_test.go**

```
package main

import "testing"

func TestAdd(t *testing.T) {
    if 1 + 1 != 2 {
        t.Fail()
    }
} 

func TestSub(t *testing.T) {
    if 2 - 1 != 1 {
        t.Fail()
    }
}
```

### 执行

```
# run all test in package
go test

# run specific test file
go test add_test.go 
```

详细请参考：<https://pkg.go.dev/testing>

## yat下的go单元测试用例

> yat下的golang单元测试用例完全继承go的原生能力

### 和go原生单元测试用例差异

1. 用例需要tc_xxx_..._test.go形式命名
2. 依赖go mod能力
3. 和其他的单元测试用例一样，yat下的go单元测试用例没有期望文件概念，判断逻辑在单元测试代码中

### 基础例子

#### 新建一个测试套

```
yat suite init -d go_suite
cd go_suite
cd testcase
go mod init go_test
cd .. # 回到测试套根目录
```

#### 配置数据库驱动

```
在配置完华为go get代理后，第三方依赖库可以直接在go.mod中配置，如果要配置本地第三方库，
如数据库驱动库，可以使用下面的方法，详细用户见附录说明
```

```
mkdir lib
cd lib
cp -r zenithdriver .
```

然后修改go.mod文件添加本地依赖

**go.mod**

```
module to_suite

go 1.17

require "zenithdriver" v0.0.0
replace "zenithdriver" => "../lib/zenithdriver"
```

#### 创建AW

本例中创建连接数据的AW

```
mkdir -p lib/db
touch lib/db/conn.go
```

**conn.go**

```
package db

import (
    "database/sql"
    "os"
    "fmt"
    "strings"
    _ "zenithdriver"
)

func NewDBDefault() (*sql.DB, error) {
    return NewDB("default")
}

func NewDB(node string) (*sql.DB, error) {
    var realNode = strings.ToUpper(node)

    var host = os.Getenv(realNode + "_DB_HOST")
    var user = os.Getenv(realNode + "_DB_USER")
    var password = os.Getenv(realNode + "_DB_PWSSWD")
    var port = os.Getenv(realNode + "_DB_PORT")

    var dsn = fmt.Sprintf("%s/%s@%s:%s", user, password, host, port)

    db, err := sql.Open("zenith", dsn)

    if err != nil {
        return nil, err
    }

    return db, nil
}
```

然后修改go.mod添加aw库的依赖配置

**go.mod**

```
module to_suite

go 1.17

require "zenithdriver" v0.0.0
replace "zenithdriver" => "../lib/zenithdriver"

require "db" v0.0.0
replace "db" => "../lib/db"
```

#### 创建测试用例

```
touch tc_create_table_test.go
touch tc_select_test.go
```

**tc_create_table_test.go**

```
package go_test

import (
    "testing"
    "db"
)

func TestCreateTable(t *testing.T) {
    conn, err := db.NewDBDefault()
    if  err != nil {
        t.Fatal(err)
    }


    if _, err := conn.Exec("create table abc(id int)"); err != nil {
        t.Fatal(err)
    }
}

func TestCreateTowTable(t *testing.T) {
    // code here
}

func TestCreate1000Table(t *testing.T) {
    // code here
}

func TestCreatePartitionTable(t *testing.T) {
    // code here
}
```

**tc_create_table_test.go**

```
package go_test

import (
    "testing"
    "db"
)

func TestSelectAll(t *testing.T) {
    conn, err := db.NewDBDefault()
    if  err != nil {
        t.Fatal(err)
    }

    res, err := conn.Exec("select * from abc")

    if err != nil {
        t.Fatal(err)
    }

    // deal with res
}

func TestSelectOther(t *testing.T) {
    // code here
}
```

#### 调试单个用例

```
cd go_suite
yat suite debug -x tc_create_table_test
```

#### 编写调度文件

```
touch schedule/schedule.schd
```

```
group: tc_create_table_test
group: tc_select_test
```

#### 执行全部用例

```
yat suite
```

## 附录

### go mod库依赖库

一般情况下我们的库放到git仓库等仓库中心，如果要使用这些库直接在go.mod中添加依赖即可，go get会自动下载这些第三方库

```
# 例如下载mysql的go驱动
go get -u github.com/go-sql-driver/mysql
```

会自动在go.mod文件中添加依赖语句（当然如果你很熟悉go.mod的语法，也可以自己手动写）

```
module go_suite

go 1.17

require github.com/go-sql-driver/mysql v1.6.0 // indirect
```

但是如果遇到本地库的情况，这样就不行了，我们需要用到go mod的replace功能去改写依赖规则

例如我们把go的mysql驱动库下载到本地目录了，就可以这样写：

```
module go_suite

go 1.17

require github.com/go-sql-driver/mysql v1.6.0 // indirect
replace github.com/go-sql-driver/mysql => "../lib/mysql"
```



 













# Random parallel testcase (rpt) 用户文档

## 背景

在数据库测试领域有这样一种测试场景：两个sql操作内部有关联，在并发操作时可能引起问题，测试人员需要设计场景将两个操作并行执行，观察是否有异常情况 但是这面临一个问题：触发问题的时间窗往往很短，并发操作大概率无法碰撞到问题，解决这一问题的办法是循环并发随机执行两个并发操作，增大碰撞的概率，这 是一种典型的测试模式，测试者并发执行几个特定操作，观察异常情况，分析发现问题

### 在python如何实现

例如：

```
from concurrent.futures import ThreadPoolExecutor, wait
from yat.test import Node


class TestParallel:
    node = Node()

    @classmethod
    def teardown_class(cls):
        cls.node.close()

    def session_1(self):
        with Node() as node:
            assert node.sql('create table t_a(id int, name varchar(20))')

    def session_2(self):
        with Node() as node:
            res = node.sql('create index t_a_idx on t_a(id, name)')
            if not res:
                assert res % 'table t_a not exists'

    def test_parallel_loop(self):
        with ThreadPoolExecutor() as pool:
            for _ in range(20):
                assert self.node.sql('drop table if exists t_a')
                f1 = pool.submit(self.session_1)
                f2 = pool.submit(self.session_2)
                wait((f1, f2))
```

但是有如下缺点：

缺点： 1. 有一定使用门槛，对初级测试者有一定上手难度 2. 代码相对偏多，不直接

于是我们想到，用python对上述操作进行封装，简化操作并形成固定模式，方便理解和上手，rpt框架应运而生，下面介绍rpt框架

## rpt框架介绍

### rpt的目标

rpt框架基于python语言提供一套简洁的测试库和范式，解决python并发随机测试的痛点

### 初识rpt

我们先看一个例子： 我们要测试创建表和创建索引并发执行

```
import re
from yat.test import rpt, Node

@rpt.testcase(pre_sleep=(0, 0.5))
class TestRptRunner(rpt.Specification):
    node = Node()

    @classmethod
    def teardown_class(cls):
        cls.node.close()

    @rpt.step()
    def step_create_table(self):
        """
        步骤1：执行创建表语句
        """
        with Node() as node:
            assert node.sql('create table t_a(id int, name varchar(20))')

    @rpt.step()
    def step_create_index(self):
        """
        步骤2：执行创建表索引语句
        """
        with Node() as node:
            res = node.sql('create index t_a_idx on t_a(id, name)')
            if not res:
                assert re.match(r'GS-00843|GS-00726', res.error)

    @rpt.setup()
    def drop_table_before(cls):
        assert cls.node.sql('drop table if exists t_a')

    def test_run_1(self):
        """
        定义并发顺序，并执行上述步骤
        """
        # 字符串格式的steps描述
        steps = 'step_create_table, step_create_index'

        self.run_steps(steps, times=20)

    # 或者        
    def test_run_2(self):
        """
        定义并发顺序，并执行上述步骤
        """
        # 数组形式的steps描述
        steps = (
            (('step_create_table', 'step_create_index'),)
        )

        self.run_steps(steps, times=20)
```

关键点： 1. 基于pytest实现 2. 必须将并发测试定义在一个类里面，且类必须继承`rpt.Specification` 3. 测试类需要用`@rpt.testcase`进行装饰 4. 并发测试步骤必须用一个方法表示，且方法上要用`@rpt.step`装饰 5. 测试方法以test开头，在test方法中通过`self.run_steps`执行并发用例, `times`表示循环并发执行`times`次 6. `@rpt.setup`装饰的方法，是类方法，并且在每次循环开始前执行，对应的还有`@rpt.teardown`

上述用例屏蔽了多线程操作的API，用户按照上述要点，通过定义几个函数和并发顺序即可并行随机循环执行并发用例

### rpt进阶

#### 并发控制

rpt有对并发的高级控制能力，用户可以编排并发次序，例如：

下图表示的并发次序：

```
1 ---------------------- 5 ---- 6
2---\           --------/
     \         /
       --> 4 --
     /         \---------7
3---/
```

- 任务6等待任务5执行结束后执行
- 任务5等待任务1和任务4结束后执行
- 任务7等待任务4结束后执行
- 任务4等待任务2和任务3结束后执行

如何表示上述复杂并发关系哪？，rpt考虑到了这种情况，具体做法如下：

```
from yat.test import rpt, Node

@rpt.testcase(pre_sleep=(0, 0.5))
class TestRptRunner(rpt.Specification):

    @rpt.step()
    def step_1(self):
        """ do something """

    @rpt.step()
    def step_2(self):
        """ do something """

    @rpt.step()
    def step_3(self):
        """ do something """

    @rpt.step()
    def step_4(self):
        """ do something """

    @rpt.step()
    def step_5(self):
        """ do something """

    @rpt.step()
    def step_6(self):
        """ do something """

    @rpt.step()
    def step_7(self):
        """ do something """

    def test_run_1(self):
        """
        定义并发顺序，并执行上述步骤
        """
        # 字符串格式的steps描述
        steps = """
            step_1 | step_5 | step_6
            step_2, step_3 | step_4 | step_5, step_7
        """

        self.run_steps(steps, times=20)

    # 或者        
    def test_run_2(self):
        """
        定义并发顺序，并执行上述步骤
        """
        # 数组形式的steps描述
        steps = (
            ('step_1', 'step_5', 'step_6'),
            (('step_2', 'step_3'), 'step_4', ('step_5', 'step_7'))
        )

        self.run_steps(steps, times=20)
```















# Yat 升级指导

## Yat升级一般性原则

### 目录结构变化

Note

yat测试套下一般有若干必须存在的目录，如果不存在yat会拒绝执行，这些目录，随着后续渐进，需要新增的必须目录， 一般升级yat时需要关注目录变化

#### 升级代价和操作

升级代价：极小

升级操作：添加必须的目录和文件

### 配置文件变化

Note

yat配置文件之前采样properties、xml等形式配置，但是不同类型的配置文件优缺点不一，yat后面慢慢会演进到统一使用yaml形式的配置文件

#### 升级代价和操作

升级代价：极小

升级操作：修改配置文件的形式和内容

### 用例输出变化

Note

yat支持众多类型的测试用例，yat升级时可能伴随着用例输出文件变化的情况

一般对于不同的用例类型yat输出情况不同：

- zsql用例：输出依赖zsql本身的变化，yat不做任何处理（例外，yat新版本输出会在zsql上加上-a参数，用例输出会带上执行的sql）
- sql用例：这部分用例的输出是yat本身控制的，版本升级会有一定变化
- shell：用例几乎不会有变化
- python单元测试用例：不依赖输出，单元测试用例自判断结果

#### 升级代价和操作

依情况而定，具体如下

##### 使用了多文件匹配功能

升级代价：代价中

升级操作：找到一个100%用例通过的数据库版本，重新执行后替换所有期望文件， 之后多次跑用例，获取大部分多目标期望文件，小概率的期望文件可以在平时跑CI时得到

##### 使用了正则匹配功能

升级代价：代价中

升级操作：找到一个100%用例通过的数据库版本，重新执行后替换所有期望文件，后续发现失败，在手动修改期望文件

##### 未使用上述功能

升级代价：代价小

升级操作：找到一个100%用例通过的数据库版本，重新执行后替换所有期望文件

## 0.4.X版本升级0.10.X

1. 必须目录新增：schedule
2. 调度文件放到：schedule
3. 配置文件改为yaml形式
4. 期望替换

## 0.7.X版本升级0.10.X

1. 必须目录新增：schedule
2. 调度文件放到：schedule
3. 配置文件改为yaml形式
4. 期望替换





# 用例超时设置

Note

用例超时时间可以通过三种方式设置

## 通过配置文件设置

设置粒度：全局设置

在configure.xml中添加

```
yat.case.timeout = 5
```

设置全局用例超时

## 通过命令行设置

设置粒度：全局设置

通过如下方式设置

```
yat suite --timeout 5
```

## 通过用例属性设置

设置粒度：用例级别设置

在调度文件中给用例添加timeout属性进行设置，例如：

```
setup: data_init
group: tc_test_case_001(timeout=5) tc_test_case_002
```

## 三种设置方式优先级

通过用例属性设置 > 通过命令行设置 > 通过配置文件设置

 