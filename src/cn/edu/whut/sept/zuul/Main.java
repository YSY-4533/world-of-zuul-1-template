package cn.edu.whut.sept.zuul;

/**
 * “World of Zuul”文本冒险游戏的程序入口。
 */
public class Main {

    /**
     * 创建入口类的实例。
     *
     * <p>游戏通过静态方法 {@code main(String[])} 启动；该显式无参构造器
     * 保持了原先隐式默认构造器的公开访问方式。
     */
    public Main()
    {
        // 入口类不保存实例状态，所有启动工作由 main 方法完成
    }

    /**
     * 启动游戏：创建并初始化游戏实例，然后进入交互式主循环。
     *
     * @param args 命令行参数；当前游戏不使用这些参数
     */
    public static void main(String[] args) {
        // 创建 Game 实例会同时构建房间地图和命令解析器
        Game game = new Game();
        // 开始读取用户命令，直到玩家输入 quit 命令退出
        game.play();
    }
}
