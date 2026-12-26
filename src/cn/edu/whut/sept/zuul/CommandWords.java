package cn.edu.whut.sept.zuul;

/**
 * 维护并校验游戏支持的合法命令词。
 *
 * <p>当前合法命令为 {@code go}、{@code quit}、{@code help} 和 {@code back}。
 * 解析器使用本类判断输入的第一个词能否作为 {@link Command} 的命令词，
 * 帮助功能则通过本类输出完整的命令列表。
 *
 * @see Command
 * @see Parser
 */
public class CommandWords
{
    /** 游戏支持的全部合法命令词。 */
    private static final String[] validCommands = {
            "go", "quit", "help", "back"
    };

    /**
     * 创建命令词集合。
     *
     * <p>合法命令保存在静态数组中，因此每个实例无需额外初始化状态。
     */
    public CommandWords()
    {
        // 合法命令由静态数组维护，构造实例时无需执行额外操作
    }

    /**
     * 判断给定字符串是否为合法的命令词。
     *
     * @param aString 待校验的词；可以为 {@code null}
     * @return {@code aString} 是合法命令时返回 {@code true}，否则返回 {@code false}
     */
    public boolean isCommand(String aString)
    {
        // 依次与合法命令比较；equals 可安全处理 null 参数
        for(int i = 0; i < validCommands.length; i++) {
            // 找到相同命令即可提前确认该词合法
            if(validCommands[i].equals(aString))
                return true;
        }
        // 所有合法命令均未匹配，说明输入不是已支持的命令
        return false;
    }

    /**
     * 返回全部合法命令词组成的单行文本，命令之间以两个空格分隔。
     *
     * <p>返回文本末尾保留两个空格，便于调用方直接按原有控制台格式在其后换行。
     *
     * @return 按合法命令声明顺序排列的命令列表文本
     */
    public String getCommandList()
    {
        StringBuilder result = new StringBuilder();
        // 逐个追加合法命令，每个命令后附两个空格作为分隔
        for (String command : validCommands) {
            result.append(command).append("  ");
        }
        return result.toString();
    }

    /**
     * 向标准输出打印全部合法命令词，命令之间以两个空格分隔。
     */
    public void showAll()
    {
        // 复用命令列表文本，使控制台输出与图形界面的帮助内容保持一致
        System.out.println(getCommandList());
    }
}
