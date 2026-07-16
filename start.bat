@echo off
chcp 936 >nul
cd /d D:\JavaProject\projects\src\list
:: 配置临时环境
set JAVA_HOME=D:\JavaProject\jdk1.8.0.432
set MAVEN_HOME=D:\JavaProject\projects\src\list\.maven\apache-maven-3.9.6
set PATH=%JAVA_HOME%\bin;%MAVEN_HOME%\bin;%PATH%
:: 打印环境校验
echo =================环境校验=================
echo JAVA_HOME: %JAVA_HOME%
echo MAVEN_HOME: %MAVEN_HOME%
mvn -v
echo ==========================================
echo 即将启动SpringBoot服务...
:: 核心启动命令，不可删除
mvn spring-boot:run
:: 窗口停留，防止运行完成闪退
echo.
echo 程序运行结束，按任意键关闭窗口
pause >nul
