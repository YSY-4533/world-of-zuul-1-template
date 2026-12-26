package cn.edu.whut.sept.zuul;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.WindowConstants;

/**
 * “World of Zuul”的单窗口 Swing 图形界面。
 *
 * <p>窗口上方显示当前位置，中间的只读文本区记录欢迎信息、房间描述和每次操作的输出，
 * 下方提供可用出口按钮、帮助/后退/退出按钮、命令输入框，以及仅在传送房间中出现的
 * 目的地下拉框。所有操作都提交给 {@link GameSession}，因此图形界面完整支持
 * {@code go}、{@code help}、{@code back}、{@code quit} 和 portal 传送选择。
 *
 * <p>本类应在 Swing 事件分派线程中创建和操作，参见 {@link GuiMain}。
 *
 * @see GameSession
 * @see GuiMain
 */
public class GameFrame extends JFrame
{
    /** Swing 组件的序列化版本标识。 */
    private static final long serialVersionUID = 1L;

    /**
     * 当前窗口所绑定的游戏会话。
     *
     * <p>界面窗口不作为序列化对象使用，因此标记为 {@code transient}，
     * 避免要求游戏会话及其房间模型实现序列化。
     */
    private transient GameSession session = new GameSession();

    /** 按时间顺序显示游戏文本的只读日志区。 */
    private final JTextArea logArea = new JTextArea();

    /** 显示玩家当前所在房间描述的标签。 */
    private final JLabel locationLabel = new JLabel();

    /** 显示可用出口提示的标签。 */
    private final JLabel exitsLabel = new JLabel("可用出口：");

    /** 动态容纳当前房间各个出口按钮的面板。 */
    private final JPanel exitButtonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));

    /** 传送目的地选择面板，仅在等待传送选择时显示。 */
    private final JPanel portalPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));

    /** 传送目的地下拉框，选项顺序与游戏菜单编号一致。 */
    private final JComboBox<String> destinationCombo = new JComboBox<>();

    /** 确认传送到当前下拉框所选房间的按钮。 */
    private final JButton teleportButton = new JButton("传送");

    /** 供玩家输入任意游戏命令或传送选择的文本框。 */
    private final JTextField commandField = new JTextField();

    /** 提交文本框中当前输入的命令按钮。 */
    private final JButton sendButton = new JButton("发送");

    /** 触发 help 命令的快捷按钮。 */
    private final JButton helpButton = new JButton("帮助");

    /** 触发 back 命令的快捷按钮。 */
    private final JButton backButton = new JButton("后退");

    /** 触发 quit 命令的快捷按钮。 */
    private final JButton quitButton = new JButton("退出游戏");

    /** 放弃当前进度并开始新一局游戏的按钮。 */
    private final JButton restartButton = new JButton("新游戏");

    /**
     * 创建并初始化图形界面窗口。
     *
     * <p>构造完成后窗口包含初始欢迎信息，但尚未显示；调用方随后应调用
     * {@code setVisible(true)} 显示窗口。
     */
    @SuppressWarnings("this-escape")
    public GameFrame()
    {
        super("World of Zuul - 图形版");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        // 日志区只用于显示，不直接编辑；保留单词和行边界以便阅读长文本
        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        logArea.setBackground(new Color(250, 251, 253));
        logArea.setForeground(new Color(28, 32, 38));
        logArea.setMargin(new Insets(12, 12, 12, 12));
        logArea.setRows(18);
        logArea.setColumns(62);

        // 标题与当前位置放在窗口上方
        JPanel header = buildHeader();

        // 为消息日志加上滚动条和四周留白
        JScrollPane scrollPane = new JScrollPane(logArea);
        JPanel logContainer = new JPanel(new BorderLayout());
        logContainer.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
        logContainer.add(scrollPane, BorderLayout.CENTER);

        // 操作区放在窗口下方，包含出口、传送和命令输入三部分
        JPanel controls = buildControls();

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(header, BorderLayout.NORTH);
        getContentPane().add(logContainer, BorderLayout.CENTER);
        getContentPane().add(controls, BorderLayout.SOUTH);

        // 先按内容计算合适大小，再保证初始窗口足够宽、高以容纳全部控件
        pack();
        setSize(new Dimension(Math.max(getWidth(), 900), Math.max(getHeight(), 650)));
        setMinimumSize(new Dimension(760, 520));
        setLocationRelativeTo(null);

        // 显示欢迎信息和初始房间，并按初始状态同步控件
        appendLog(session.getWelcomeMessage());
        refreshView();
    }

    /**
     * 把键盘焦点放到命令输入框；游戏已结束时放到“新游戏”按钮。
     *
     * <p>该方法应在窗口显示之后调用，参见 {@link GuiMain#main(String[])}。
     */
    public void requestInputFocus()
    {
        if (session.isFinished()) {
            restartButton.requestFocusInWindow();
        }
        else {
            commandField.requestFocusInWindow();
        }
    }

    /**
     * 创建窗口顶部的标题与当前位置区域。
     *
     * @return 已设置样式的标题面板
     */
    private JPanel buildHeader()
    {
        JPanel header = new JPanel(new BorderLayout(0, 6));
        header.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));

        JLabel title = new JLabel("World of Zuul");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        locationLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));

        header.add(title, BorderLayout.NORTH);
        header.add(locationLabel, BorderLayout.SOUTH);
        return header;
    }

    /**
     * 创建窗口下方的操作面板，并绑定按钮、输入框和传送控件的事件。
     *
     * @return 包含出口按钮、传送选择和命令输入框的面板
     */
    private JPanel buildControls()
    {
        // 给按钮和输入框设置提示文字，方便识别它们对应的游戏命令
        helpButton.setToolTipText("显示帮助信息和可用命令（help）");
        backButton.setToolTipText("返回上一次移动前所在的房间（back）");
        quitButton.setToolTipText("结束当前游戏（quit）");
        restartButton.setToolTipText("重新开始一局新游戏");
        destinationCombo.setToolTipText("选择要传送到的房间");
        teleportButton.setToolTipText("传送到下拉框选中的房间");
        commandField.setToolTipText("输入命令后按 Enter 或点击“发送”，例如 go east、help、back、quit");

        helpButton.addActionListener(event -> submitInput("help"));
        backButton.addActionListener(event -> submitInput("back"));
        quitButton.addActionListener(event -> submitInput("quit"));
        restartButton.addActionListener(event -> restartGame());
        sendButton.addActionListener(event -> submitTypedCommand());
        commandField.addActionListener(event -> submitTypedCommand());
        teleportButton.addActionListener(event -> submitTeleportChoice());

        // 出口提示和动态出口按钮位于左侧，全局操作按钮位于右侧
        JPanel quickPanel = new JPanel(new BorderLayout(12, 0));
        JPanel exitsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        exitsPanel.add(exitsLabel);
        exitsPanel.add(exitButtonsPanel);
        quickPanel.add(exitsPanel, BorderLayout.CENTER);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actionPanel.add(helpButton);
        actionPanel.add(backButton);
        actionPanel.add(quitButton);
        actionPanel.add(restartButton);
        quickPanel.add(actionPanel, BorderLayout.EAST);
        quickPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        // 传送选择行：只有进入 portal 后才显示并启用
        portalPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        portalPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        portalPanel.add(new JLabel("传送目的地："));
        destinationCombo.setPreferredSize(new Dimension(140, 28));
        portalPanel.add(destinationCombo);
        portalPanel.add(teleportButton);

        // 命令输入行：输入框支持任意控制台命令以及传送编号/房间名
        JPanel inputPanel = new JPanel(new BorderLayout(8, 0));
        inputPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel promptLabel = new JLabel(">");
        promptLabel.setFont(new Font(Font.MONOSPACED, Font.BOLD, 16));
        commandField.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        inputPanel.add(promptLabel, BorderLayout.WEST);
        inputPanel.add(commandField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        // 使用纵向盒式布局：出口行、可隐藏的传送行、命令输入行
        JPanel controls = new JPanel();
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        controls.setBorder(BorderFactory.createEmptyBorder(10, 16, 14, 16));
        controls.add(quickPanel);
        controls.add(Box.createVerticalStrut(8));
        controls.add(portalPanel);
        controls.add(inputPanel);
        return controls;
    }

    /**
     * 提交玩家在命令输入框中键入的文本，并清空输入框。
     */
    private void submitTypedCommand()
    {
        if (session.isFinished()) {
            return;
        }
        String input = commandField.getText();
        commandField.setText("");
        submitInput(input);
    }

    /**
     * 提交传送下拉框当前选中的目的地名称。
     */
    private void submitTeleportChoice()
    {
        String destination = (String) destinationCombo.getSelectedItem();
        if (destination != null) {
            submitInput(destination);
        }
    }

    /**
     * 把一条原始输入记录并提交给当前会话，显示返回文本并刷新控件状态。
     *
     * @param input 要提交的完整输入行；空字符串表示一次空输入
     */
    private void submitInput(String input)
    {
        if (session.isFinished()) {
            return;
        }

        // 在日志中回显输入，使玩家能够看清每次操作及对应结果
        appendLog("> " + input + "\n");
        appendLog(session.submit(input));

        // 游戏退出后由界面补上与控制台一致的告别信息
        if (session.isFinished()) {
            appendLog(GameSession.GOODBYE_MESSAGE);
        }
        refreshView();

        if (!session.isFinished()) {
            commandField.requestFocusInWindow();
        }
    }

    /**
     * 丢弃当前会话，重新创建地图与玩家状态，并清空日志后显示欢迎信息。
     */
    private void restartGame()
    {
        session = new GameSession();
        logArea.setText("");
        commandField.setText("");
        appendLog(session.getWelcomeMessage());
        refreshView();
        commandField.requestFocusInWindow();
    }

    /**
     * 向日志区追加文本并滚动到末尾；空文本不产生任何变化。
     *
     * @param text 要追加的文本，可以为 {@code null}
     */
    private void appendLog(String text)
    {
        if (text == null || text.isEmpty()) {
            return;
        }
        logArea.append(text);
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    /**
     * 根据当前会话状态刷新位置提示、出口按钮、传送选择区和各按钮的可用性。
     */
    private void refreshView()
    {
        boolean finished = session.isFinished();
        boolean choosing = session.isChoosingDestination();

        if (finished) {
            locationLabel.setText("当前位置：游戏已结束");
            exitsLabel.setText("可用出口：");
        }
        else {
            locationLabel.setText("当前位置：" + session.getCurrentRoom().getShortDescription());
            if (choosing) {
                exitsLabel.setText("可用出口：无（请选择传送目的地）");
            }
            else {
                exitsLabel.setText("可用出口：");
            }
        }

        refreshExitButtons(finished, choosing);
        refreshPortalControls(finished, choosing);

        // 传送选择期间普通命令会被当作目的地输入，故禁用帮助按钮提示玩家
        helpButton.setEnabled(!finished && !choosing);
        backButton.setEnabled(!finished);
        quitButton.setEnabled(!finished);
        commandField.setEnabled(!finished);
        sendButton.setEnabled(!finished);
        restartButton.setEnabled(true);

        if (choosing && !finished) {
            commandField.setToolTipText("输入编号或房间名选择目的地，也可输入 back 取消或 quit 退出");
        }
        else {
            commandField.setToolTipText("输入命令后按 Enter 或点击“发送”，例如 go east、help、back、quit");
        }

        // 显示或隐藏传送行会改变下方操作区的高度，需要重新布局
        revalidate();
        repaint();
    }

    /**
     * 重建当前房间的出口按钮；游戏结束或等待传送选择时不显示出口按钮。
     *
     * @param finished 游戏是否已结束
     * @param choosing 是否正在等待传送选择
     */
    private void refreshExitButtons(boolean finished, boolean choosing)
    {
        exitButtonsPanel.removeAll();
        if (!finished && !choosing) {
            // 复制房间的只读出口集合后排序，使按钮顺序稳定且不依赖哈希表遍历顺序
            List<String> directions = new ArrayList<>(session.getCurrentRoom().getExitDirections());
            Collections.sort(directions);
            for (String direction : directions) {
                JButton exitButton = new JButton(direction);
                exitButton.setToolTipText("执行命令：go " + direction);
                exitButton.addActionListener(event -> submitInput("go " + direction));
                exitButtonsPanel.add(exitButton);
            }
        }
        exitButtonsPanel.revalidate();
        exitButtonsPanel.repaint();
    }

    /**
     * 根据会话状态显示或隐藏传送选择控件，并同步下拉框中的目的地选项。
     *
     * @param finished 游戏是否已结束
     * @param choosing 是否正在等待传送选择
     */
    private void refreshPortalControls(boolean finished, boolean choosing)
    {
        boolean active = choosing && !finished;
        portalPanel.setVisible(active);
        destinationCombo.setEnabled(active);
        teleportButton.setEnabled(active);

        if (!active) {
            destinationCombo.removeAllItems();
            return;
        }

        // 进入传送状态或提交无效选择后，重新同步选项并尽量保留之前选中的目的地
        String previousSelection = (String) destinationCombo.getSelectedItem();
        destinationCombo.removeAllItems();
        for (String roomName : session.getTeleportDestinations()) {
            destinationCombo.addItem(roomName);
        }
        if (previousSelection != null) {
            destinationCombo.setSelectedItem(previousSelection);
        }
        if (destinationCombo.getSelectedItem() == null && destinationCombo.getItemCount() > 0) {
            destinationCombo.setSelectedIndex(0);
        }
    }
}
