package cn.edu.whut.sept.zuul;

import java.util.Scanner;

/**
 * 从标准输入读取用户输入，并将其解析为 {@link Command} 对象。
 *
 * <p>解析器取输入行的前两个词：第一个词作为命令词，第二个词作为附加参数，
 * 其余词被忽略。第一个词必须属于 {@link CommandWords} 维护的合法命令，
 * 否则生成未知命令。
 * 除了解析游戏命令，本类还通过 {@link #readLine()} 为传送选择等交互提供原始输入。
 *
 * @see Command
 * @see CommandWords
 */
public class Parser
{
    /** 用于校验命令词的合法命令集合。 */
    private CommandWords commands;

    /** 绑定标准输入、用于逐行读取用户输入的扫描器。 */
    private Scanner reader;

    /**
     * 创建解析器，并初始化命令词集合与标准输入扫描器。
     */
    public Parser()
    {
        // 初始化合法命令集合
        commands = new CommandWords();
        // 将扫描器绑定到标准输入，供 getCommand() 读取用户输入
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
        String inputLine;
        String word1 = null;
        String word2 = null;

        // 输出提示符且不换行，等待用户在同一行输入命令
        System.out.print("> ");

        // 从标准输入读取一整行文本
        inputLine = reader.nextLine();

        // 使用临时扫描器将输入行按空白拆分为词
        Scanner tokenizer = new Scanner(inputLine);
        if(tokenizer.hasNext()) {
            // 取第一个词作为命令词候选
            word1 = tokenizer.next();   
            if(tokenizer.hasNext()) {
                // 第二个词存在时，将其作为可选的附加参数
                word2 = tokenizer.next();
            }
        }

        if(commands.isCommand(word1)) {
            // 第一个词合法：用命令词和可选参数构造可识别的命令
            return new Command(word1, word2);
        }
        else {
            // 第一个词为空或不在合法命令中：命令词置为 null，表示未知命令
            return new Command(null, word2);
        }
    }

    /**
     * 读取用户输入的下一行原始文本，供传送选择等额外交互流程使用。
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
        commands.showAll();
    }
}
