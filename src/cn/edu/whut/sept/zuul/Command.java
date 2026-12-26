package cn.edu.whut.sept.zuul;

/**
 * 表示一次用户输入解析后得到的命令。
 *
 * <p>命令最多包含两个词：第一个词是命令词，第二个词是可选的附加参数，
 * 例如 {@code go east} 中的 {@code east}。命令词为 {@code null} 时，
 * 表示该输入无法被识别为合法命令。
 *
 * @see Parser
 * @see CommandWords
 */
public class Command
{
    /** 命令词；为 {@code null} 表示未知命令。 */
    private String commandWord;

    /** 可选的第二个词（附加参数）；不存在时为 {@code null}。 */
    private String secondWord;

    /**
     * 创建命令对象并保存命令词及可选的附加参数。
     *
     * @param firstWord  命令词；传入 {@code null} 表示无法识别的命令
     * @param secondWord 可选的第二个词（附加参数）；没有时传入 {@code null}
     */
    public Command(String firstWord, String secondWord)
    {
        // 保存命令词，null 将用于表示未知命令
        commandWord = firstWord;
        // 保存附加参数，null 表示该命令没有第二个词
        this.secondWord = secondWord;
    }

    /**
     * 获取命令词。
     *
     * @return 命令词；未知命令返回 {@code null}
     */
    public String getCommandWord()
    {
        return commandWord;
    }

    /**
     * 获取命令的第二个词。
     *
     * @return 附加参数；命令没有第二个词时返回 {@code null}
     */
    public String getSecondWord()
    {
        return secondWord;
    }

    /**
     * 判断该命令是否无法识别。
     *
     * @return 命令词为 {@code null} 时返回 {@code true}，否则返回 {@code false}
     */
    public boolean isUnknown()
    {
        // 命令词为 null 是未知命令的唯一判定条件
        return (commandWord == null);
    }

    /**
     * 判断该命令是否带有第二个词。
     *
     * @return 存在附加参数时返回 {@code true}，否则返回 {@code false}
     */
    public boolean hasSecondWord()
    {
        // 第二个词非 null 表示命令带有附加参数
        return (secondWord != null);
    }
}
