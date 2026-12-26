package cn.edu.whut.sept.zuul;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * “World of Zuul”图形版游戏的程序入口。
 *
 * <p>该入口与控制台入口 {@link Main} 相互独立：{@code Main} 仍启动文本界面，
 * 本类在 Swing 事件分派线程中创建并显示 {@link GameFrame}。
 */
public class GuiMain
{
    /**
     * 创建图形入口类的实例。
     *
     * <p>界面通过静态方法 {@code main(String[])} 启动，该显式无参构造器
     * 与文本入口 {@link Main} 保持相同的公开构造方式。
     */
    public GuiMain()
    {
        // 入口类不保存实例状态，所有启动工作由 main 方法完成
    }

    /**
     * 启动图形版游戏：优先采用系统外观，然后在事件分派线程中显示主窗口。
     *
     * @param args 命令行参数；当前图形界面不使用这些参数
     */
    public static void main(String[] args)
    {
        try {
            // 使用当前平台的原生外观，使按钮、输入框和下拉框符合系统风格
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        }
        catch (Exception e) {
            // 原生外观不可用时沿用 Swing 默认外观，不影响游戏功能
        }

        // Swing 窗口及其状态更新统一在事件分派线程中执行
        SwingUtilities.invokeLater(() -> {
            GameFrame frame = new GameFrame();
            frame.setVisible(true);
            frame.requestInputFocus();
        });
    }
}
