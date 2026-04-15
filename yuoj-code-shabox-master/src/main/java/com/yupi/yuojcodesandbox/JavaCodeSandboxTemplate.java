package com.yupi.yuojcodesandbox;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.yupi.yuojcodesandbox.model.ExecuteCodeRequest;
import com.yupi.yuojcodesandbox.model.ExecuteCodeResponse;
import com.yupi.yuojcodesandbox.model.ExecuteMessage;
import com.yupi.yuojcodesandbox.model.JudgeInfo;
import com.yupi.yuojcodesandbox.utils.ProcessUtils;
import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * @author lonelykkk
 * @email 2765314967@qq.com
 * @date 2024/9/11 18:40
 * @Version V1.0
 */
@Slf4j
public class JavaCodeSandboxTemplate implements CodeSandbox {

    private static final String GLOBAL_CODE_DIR_NAME = "tmpCode";
    private static final String GLOBAL_JAVA_CLASS_NAME = "Main.java";
    private static final long TIME_OUT = 10000L;

    /**
     * 把用戶代码保存为文件
     *
     * @param code 用户代码
     * @return
     */
    public File saveCodeTOFile(String code) {
        String userDir = System.getProperty("user.dir");
        String globalCodePathName = userDir + File.separator + GLOBAL_CODE_DIR_NAME;
        //判断全局代码目录是否存在,没有则新建
        if (FileUtil.exist(globalCodePathName)) {
            FileUtil.mkdir(globalCodePathName);
        }
        //把用户代码保存文件，隔离存放
        String userCodeParentPath = globalCodePathName + File.separator + UUID.randomUUID();
        String userCodePath = userCodeParentPath + File.separator + GLOBAL_JAVA_CLASS_NAME;
        File userCodeFile = FileUtil.writeString(code, userCodePath, StandardCharsets.UTF_8);
        return userCodeFile;
    }

    /**
     * 编译代码
     *
     * @param userCodeFile
     * @return
     */
    public ExecuteMessage compileFile(File userCodeFile) {
        String compileCmd = String.format("javac -encoding utf-8 %s", userCodeFile.getAbsolutePath());
        try {
            Process compileProcess = Runtime.getRuntime().exec(compileCmd);
            ExecuteMessage executeMessage = ProcessUtils.runProcessAndGetMessage(compileProcess, "编译");
            System.out.println(executeMessage);
            if (executeMessage.getExitValue() != 0) {
                throw new RuntimeException("编译错误");
            }
            return executeMessage;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

    }

    /**
     * 执行文件，获得执行结果列表
     *
     * @param userCodeFile
     * @param inputList
     * @return
     */
    public List<ExecuteMessage> runFile(File userCodeFile, List<String> inputList) {
        String userCodeParentPath = userCodeFile.getParentFile().getAbsolutePath();

        List<ExecuteMessage> executeMessageList = new ArrayList<>();
        for (String inputArgs : inputList) {
            // 去掉末尾的 %s，不再作为 args 传入
            String runCmd = String.format("java -Xmx256m -Dfile.encoding=UTF-8 -cp %s Main", userCodeParentPath);

            try {
                Process runProcess = Runtime.getRuntime().exec(runCmd);

                // 向进程的“嘴巴”里喂数据
                if (StrUtil.isNotBlank(inputArgs)) {
                    // 使用 try-with-resources 自动关闭流
                    try (OutputStream outputStream = runProcess.getOutputStream();
                         OutputStreamWriter writer = new OutputStreamWriter(outputStream, StandardCharsets.UTF_8)) {
                        writer.write(inputArgs);
                        writer.write("\n"); // 模拟按下回车键
                        writer.flush();
                    }
                }

                // 超时守护线程（保持不变）
                new Thread(() -> {
                    try {
                        Thread.sleep(TIME_OUT);
                        runProcess.destroy();
                    } catch (InterruptedException e) {
                        log.error("超时守护线程异常", e);
                    }
                }).start();

                // 获取执行结果
                ExecuteMessage executeMessage = ProcessUtils.runProcessAndGetMessage(runProcess, "运行");
                System.out.println(executeMessage);
                executeMessageList.add(executeMessage);

            } catch (Exception e) {
                throw new RuntimeException("程序执行异常", e);
            }
        }
        return executeMessageList;
    }

    /**
     * 获取输出结果
     *
     * @param executeMessageList
     * @return
     */
    public ExecuteCodeResponse getOutputResponse(List<ExecuteMessage> executeMessageList) {
        ExecuteCodeResponse executeCodeResponse = new ExecuteCodeResponse();
        List<String> outputList = new ArrayList<>();

        long maxTime = 0;
        for (ExecuteMessage executeMessage : executeMessageList) {
            String errorMessage = executeMessage.getErrorMessage();
            Long time = executeMessage.getTime();

            // 1. 优先检查是否有运行错误或超时
            if (StrUtil.isNotBlank(errorMessage) || (time != null && time >= TIME_OUT)) {
                // 如果是因为超时被 kill 掉的，errorMessage 可能是空的，手动补全提示
                String msg = StrUtil.isNotBlank(errorMessage) ? errorMessage : "程序运行超时";
                executeCodeResponse.setMessage(msg);
                executeCodeResponse.setStatus(2); // 运行异常/超时状态
                break;
            }

            // 2. 清洗并收集正确输出
            String message = executeMessage.getMessage();
            if (message != null) {
                // 使用 trim() 去掉 System.out.println 产生的多余换行符
                outputList.add(message.trim());
            }

            // 3. 统计最大耗时
            if (time != null) {
                maxTime = Math.max(maxTime, time);
            }
        }

        // 4. 判定最终状态
        // 只有当循环正常结束（没有 break）且输出列表数量对得上时，才判定为成功
        if (executeCodeResponse.getStatus() == null && outputList.size() == executeMessageList.size()) {
            executeCodeResponse.setStatus(0);
        }

        executeCodeResponse.setOutputList(outputList);

        // 封装判题信息
        JudgeInfo judgeInfo = new JudgeInfo();
        judgeInfo.setTime(maxTime);
        // judgeInfo.setMemory(maxMemory); // 如果你有内存统计逻辑可以加上
        executeCodeResponse.setJudgeInfo(judgeInfo);

        return executeCodeResponse;
    }

    /**
     * 删除文件
     *
     * @param userCodeFile
     * @return
     */
    public boolean deleteFile(File userCodeFile) {
        if (userCodeFile.getParentFile() != null) {
            String userCodeParentPath = userCodeFile.getParentFile().getAbsolutePath();
            final boolean del = FileUtil.del(userCodeParentPath);
            System.out.println("删除" + (del ? "成功" : "失败"));
            return del;
        }
        return true;
    }


    @Override
    public ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest) {
//        System.setSecurityManager(new DefaultSecurityManager());

        // 1. 初始化变量
        List<String> inputList = executeCodeRequest.getInputList();
        String code = executeCodeRequest.getCode();
        String language = executeCodeRequest.getLanguage();

        File userCodeFile = null;
        try {
            // 2. 把用户代码保存为文件
            userCodeFile = saveCodeTOFile(code);

            // 3. 编译代码，得到 class 文件
            // 如果 compileFile 内部抛出 RuntimeException，会直接跳到下面的 catch
            ExecuteMessage compileFileExecuteMessage = compileFile(userCodeFile);
            System.out.println("编译结果：" + compileFileExecuteMessage);

            // 4. 执行代码，得到输出结果
            List<ExecuteMessage> executeMessageList = runFile(userCodeFile, inputList);

            // 5. 收集整理输出结果并返回
            return getOutputResponse(executeMessageList);

        } catch (Exception e) {
            // 捕获编译、运行或业务逻辑中的所有异常
            log.error("沙箱执行过程中发生异常: ", e);
            // 返回你定义的错误响应对象（status=1 或 2）
            return getResponse(e);
        } finally {
            // 无论执行成功还是报错，都要清理文件，防止磁盘塞满
            if (userCodeFile != null) {
                boolean b = deleteFile(userCodeFile);
                if (!b) {
                    log.error("deleteFile error, userCodeFilePath = {}", userCodeFile.getAbsolutePath());
                }
            }
        }
    }

    /**
     * 获取错误响应
     * @param e
     * @return
     */
    private ExecuteCodeResponse getResponse(Exception e) {
        final ExecuteCodeResponse executeCodeResponse = new ExecuteCodeResponse();
        executeCodeResponse.setStatus(1);
        executeCodeResponse.setMessage(e.getMessage());
        executeCodeResponse.setOutputList(new ArrayList<>());
        executeCodeResponse.setJudgeInfo(new JudgeInfo());
        return executeCodeResponse;
    }
}
