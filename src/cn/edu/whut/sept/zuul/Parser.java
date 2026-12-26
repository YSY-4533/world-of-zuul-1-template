package cn.edu.whut.sept.zuul;

import java.util.Scanner;

/**
 * 从标准输入读取用户输入，并将其解析为 {@link Command} 对象。
 *
 * <p>解析器取输入行的前两个词：第一个词作为命令词，第二个词作为附加参数，
 * 其余词被忽略。第一个词必须属于 {@link CommandWords} 维护的合法命令，
 * 否则生成未知命令。
 * 除了解析游戏命令，本类还通过 {@link #readLine()} 为控制台主循环、传送选择等交互
 * 提供原始输入；已有文本也可以通过静态方法 {@link #parseCommand(String)} 解析。
 *
 * @see Command
 * @see CommandWords
 */
public class Parser
{
    /** 用于校验和展示合法命令词的共享集合。 */
    private static final CommandWords COMMAND_WORDS = new CommandWords();

    /** 绑定标准输入、用于逐行读取用户输入的扫描器。 */
    private final Scanner reader;

    /**
     * 创建解析器，并初始化标准输入扫描器。
     *
     * <p>合法命令由共享的 {@link CommandWords} 实例维护，本实例只保存输入读取状态。
     */
    public Parser()
    {
        // 将扫描器绑定到标准输入，供 getCommand() 和 readLine() 读取用户输入
        reader = new Scanner(System.in);
    }

    /**
     * 读取用户输入的一行文本，并将其解析为命令对象。
     *
     * <p>读取前会在标准输出打印提示符 {@code >}。输入按空白拆分为词：
     * 第一个词必须为合法命令词，否则返回的命令词为 {@code null}；
     * 第二个词作为可选的附加参数保存，后续词被忽略。
     *
     * @return 解析得到的命令；无法识别命令词时返回未知命令
     */
    public Command getCommand()
    {
        // 输出提示符且不换行，等待用户在同一行输入命令
        System.out.print("> ");

        // 读取一整行文本，并复用不依赖标准输入的解析逻辑
        return parseCommand(readLine());
    }

    /**
     * 解析一行已有的输入文本并生成命令对象，不读取标准输入，也不输出提示符。
     *
     * <p>输入按空白拆分为词：第一个词作为命令词，必须属于 {@link CommandWords}；
     * 第二个词作为可选的附加参数，后续词被忽略。空行或无法识别的命令词
     * 生成命令词为 {@code null} 的未知命令。
     *
     * @param inputLine 待解析的输入行；为 {@code null} 时视为空行
     * @return 解析得到的命令；无法识别命令词时返回未知命令
     */
    public static Command parseCommand(String inputLine)
    {
        String word1 = null;
        String word2 = null;

        // 使用临时扫描器将输入行按空白拆分为词；null 输入按空行处理
        try (Scanner tokenizer = new Scanner(inputLine == null ? "" : inputLine)) {
            if (tokenizer.hasNext()) {
                // 取第一个词作为命令词候选
                word1 = tokenizer.next();
                if (tokenizer.hasNext()) {
                    // 第二个词存在时，将其作为可选的附加参数
                    word2 = tokenizer.next();
                }
            }
        }

        if (COMMAND_WORDS.isCommand(word1)) {
            // 第一个词合法：用命令词和可选参数构造可识别的命令
            return new Command(word1, word2);
        }
        else {
            // 第一个词为空或不在合法命令中：命令词置为 null，表示未知命令
            return new Command(null, word2);
        }
    }

    /**
     * 读取用户输入的下一行原始文本，供控制台主循环和传送选择等交互使用。
     *
     * <p>该方法不输出提示符，也不拆分或校验命令词，返回内容可能为空行。
     *
     * @return 用户输入的一整行文本（不含行结束符）
     */
    public String readLine()
    {
        // 与 getCommand() 共用同一个扫描器，避免多个扫描器争抢标准输入
        return reader.nextLine();
    }

    /**
     * 向标准输出打印当前可用的全部命令词。
     */
    public void showCommands()
    {
        // 委托给命令词集合输出，使帮助信息与合法性校验使用同一份命令列表
        COMMAND_WORDS.showAll();
    }
}
