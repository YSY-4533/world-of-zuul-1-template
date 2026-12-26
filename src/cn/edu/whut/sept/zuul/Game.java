package cn.edu.whut.sept.zuul;

/**
 * “World of Zuul”文本冒险游戏的控制台前端。
 *
 * <p>游戏规则、房间地图和状态由 {@link GameSession} 统一维护；本类负责显示
 * 欢迎信息、输出控制台提示符、读取玩家输入并展示会话返回的文本。
 * 图形界面由 {@link GameFrame} 提供，与文本前端共用同一个会话实现。
 *
 * <p>若要开始控制台游戏，可创建 {@code Game} 的实例并调用 {@link #play()}。
 * 实例创建过程中会同时构建游戏会话和读取标准输入的解析器。
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 * @see GameSession
 * @see GuiMain
 */
public class Game
{
    /** 维护游戏状态并执行命令的会话。 */
    private final GameSession session;

    /** 负责从标准输入读取原始文本行的解析器。 */
    private final Parser parser;

    /**
     * 创建控制台游戏，并初始化游戏会话与输入解析器。
     */
    public Game()
    {
        // 创建游戏会话会同时构建房间地图和玩家初始状态
        session = new GameSession();
        // 解析器绑定标准输入，由 play() 逐行读取玩家输入
        parser = new Parser();
    }

    /**
     * 运行控制台游戏循环：显示欢迎信息，重复读取并执行玩家输入，直到玩家退出。
     *
     * <p>每条输入执行时先输出提示符 {@code > }，再显示会话返回的文本，
     * 最后在退出后输出告别信息。
     */
    public void play()
    {
        // 显示欢迎语、帮助提示和初始房间描述
        System.out.print(session.getWelcomeMessage());

        // 只要玩家尚未退出，就读取下一行输入并交给会话执行
        while (!session.isFinished()) {
            System.out.print("> ");
            String inputLine = parser.readLine();
            System.out.print(session.submit(inputLine));
        }
        // 游戏循环结束后输出告别信息
        System.out.print(GameSession.GOODBYE_MESSAGE);
    }
}
