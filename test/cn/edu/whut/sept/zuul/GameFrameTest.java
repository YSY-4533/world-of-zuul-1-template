package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.Component;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 验证 Swing 图形界面：控件状态、按钮和输入框、portal 传送选择、退出与重新开始。
 *
 * <p>界面没有公开的模型访问器，因此测试通过反射读取窗口内部控件，
 * 并用真实的 Swing 按钮点击、文本框动作和下拉框选择来驱动界面。
 * 无图形桌面的环境会跳过这些测试。
 */
class GameFrameTest
{
    private static final String OUTSIDE_LOCATION =
            "当前位置：outside the main entrance of the university";
    private static final String LAB_LOCATION = "当前位置：in a computing lab";
    private static final String OFFICE_LOCATION = "当前位置：in the computing admin office";
    private static final String PORTAL_LOCATION = "当前位置：a portal";
    private static final String GOODBYE = "Thank you for playing.  Good bye.\n";
    private static final List<String> DESTINATIONS =
            List.of("outside", "theater", "pub", "lab", "office");

    private GameFrame frame;

    @BeforeEach
    void createFrame() throws Exception
    {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Swing 界面测试需要可用的桌面显示环境");
        onEdt(() -> frame = new GameFrame());
    }

    @AfterEach
    void disposeFrame() throws Exception
    {
        if (frame != null) {
            GameFrame toDispose = frame;
            frame = null;
            onEdt(toDispose::dispose);
        }
    }

    @Test
    void initialFrameDisplaysWelcomeAndIdleControls() throws Exception
    {
        onEdt(() -> {
            assertEquals("World of Zuul - 图形版", frame.getTitle());
            JTextArea log = control("logArea");
            assertEquals(new GameSession().getWelcomeMessage(), log.getText());
            assertFalse(log.isEditable());
            assertEquals(OUTSIDE_LOCATION, ((JLabel) control("locationLabel")).getText());
            assertEquals("可用出口：", ((JLabel) control("exitsLabel")).getText());
            assertEquals(List.of("east", "south", "west"), exitButtonLabels());

            JPanel portalPanel = control("portalPanel");
            assertFalse(portalPanel.isVisible());
            JComboBox<String> combo = control("destinationCombo");
            assertFalse(combo.isEnabled());
            assertEquals(0, combo.getItemCount());
            assertFalse(((JButton) control("teleportButton")).isEnabled());
            assertTrue(((JButton) control("helpButton")).isEnabled());
            assertTrue(((JButton) control("backButton")).isEnabled());
            assertTrue(((JButton) control("quitButton")).isEnabled());
            assertTrue(((JButton) control("restartButton")).isEnabled());
            JTextField command = control("commandField");
            assertEquals("", command.getText());
            assertTrue(command.isEnabled());
            assertTrue(((JButton) control("sendButton")).isEnabled());

            // 窗口可以实际显示，作为真实的 Swing 顶层组件工作
            frame.setVisible(true);
            assertTrue(frame.isShowing());
            frame.requestInputFocus();
        });
    }

    @Test
    void exitButtonsMovePlayerAndRefreshAvailableExits() throws Exception
    {
        onEdt(() -> {
            JLabel location = control("locationLabel");

            clickExit("south");
            assertEquals(LAB_LOCATION, location.getText());
            assertEquals(List.of("east", "north", "west"), exitButtonLabels());
            assertLogContains("> go south\nYou are in a computing lab.");

            clickExit("east");
            assertEquals(OFFICE_LOCATION, location.getText());
            assertEquals(List.of("west"), exitButtonLabels());
            assertLogContains("> go east\nYou are in the computing admin office.");

            clickExit("west");
            assertEquals(LAB_LOCATION, location.getText());
            assertEquals(List.of("east", "north", "west"), exitButtonLabels());
            assertLogContains("> go west\nYou are in a computing lab.");
        });
    }

    @Test
    void typedCommandsWorkThroughSendButtonAndEnterAction() throws Exception
    {
        onEdt(() -> {
            JTextField command = control("commandField");
            JButton send = control("sendButton");
            JLabel location = control("locationLabel");

            command.setText("go west");
            command.postActionEvent();
            assertEquals("", command.getText());
            assertEquals("当前位置：in the campus pub", location.getText());
            assertEquals(List.of("east"), exitButtonLabels());
            assertLogContains("> go west\nYou are in the campus pub.");

            command.setText("go south");
            send.doClick();
            assertEquals("", command.getText());
            assertEquals("当前位置：in the campus pub", location.getText());
            assertLogContains("> go south\nThere is no door!\n");

            command.setText("help");
            send.doClick();
            assertEquals("", command.getText());
            assertLogContains("Your command words are:\ngo  quit  help  back  \n");
        });
    }

    @Test
    void helpAndBackButtonsUseTheSameRulesAsConsoleCommands() throws Exception
    {
        onEdt(() -> {
            JLabel location = control("locationLabel");
            JButton help = control("helpButton");
            JButton back = control("backButton");

            back.doClick();
            assertEquals(OUTSIDE_LOCATION, location.getText());
            assertLogContains("> back\nThere is no room to go back to.\n");

            help.doClick();
            assertEquals(OUTSIDE_LOCATION, location.getText());
            assertLogContains("Your command words are:\ngo  quit  help  back  \n");

            clickExit("east");
            assertEquals("当前位置：in a lecture theater", location.getText());
            back.doClick();
            assertEquals(OUTSIDE_LOCATION, location.getText());
            assertEquals(List.of("east", "south", "west"), exitButtonLabels());
            assertLogContains("> back\nYou are outside the main entrance of the university.");
        });
    }

    @Test
    void portalControlsAppearAndTeleportButtonUsesSelectedDestination() throws Exception
    {
        onEdt(() -> {
            clickExit("south");
            clickExit("west");

            JLabel location = control("locationLabel");
            JLabel exitsLabel = control("exitsLabel");
            JPanel portalPanel = control("portalPanel");
            JComboBox<String> combo = control("destinationCombo");
            JButton teleport = control("teleportButton");
            JButton help = control("helpButton");
            JButton back = control("backButton");
            JButton quit = control("quitButton");
            JButton send = control("sendButton");
            JTextField command = control("commandField");

            assertEquals(PORTAL_LOCATION, location.getText());
            assertEquals("可用出口：无（请选择传送目的地）", exitsLabel.getText());
            assertEquals(List.of(), exitButtonLabels());
            assertTrue(portalPanel.isVisible());
            assertTrue(combo.isEnabled());
            assertEquals(DESTINATIONS.size(), combo.getItemCount());
            for (int i = 0; i < DESTINATIONS.size(); i++) {
                assertEquals(DESTINATIONS.get(i), combo.getItemAt(i));
            }
            assertEquals("outside", combo.getSelectedItem());
            assertTrue(teleport.isEnabled());
            assertFalse(help.isEnabled());
            assertTrue(back.isEnabled());
            assertTrue(quit.isEnabled());
            assertTrue(command.isEnabled());
            assertTrue(send.isEnabled());
            assertLogContains("Choose a teleport destination:\n"
                    + "  1. outside\n  2. theater\n  3. pub\n  4. lab\n  5. office\n"
                    + "Enter a number or room name, or type 'back' to return, or 'quit' to quit.\n");

            combo.setSelectedItem("office");
            teleport.doClick();

            assertEquals(OFFICE_LOCATION, location.getText());
            assertEquals("可用出口：", exitsLabel.getText());
            assertEquals(List.of("west"), exitButtonLabels());
            assertFalse(portalPanel.isVisible());
            assertFalse(combo.isEnabled());
            assertEquals(0, combo.getItemCount());
            assertFalse(teleport.isEnabled());
            assertTrue(help.isEnabled());
            assertLogContains("> office\nYou teleport through the portal.\n"
                    + "You are in the computing admin office.");

            // 传送到 office 时保留了进入 portal 前的 lab 作为回退目标
            back.doClick();
            assertEquals(LAB_LOCATION, location.getText());
            assertEquals(List.of("east", "north", "west"), exitButtonLabels());
        });
    }

    @Test
    void portalAcceptsTypedNumberAndKeepsControlsAfterInvalidInput() throws Exception
    {
        onEdt(() -> {
            clickExit("south");
            clickExit("west");

            JLabel location = control("locationLabel");
            JPanel portalPanel = control("portalPanel");
            JComboBox<String> combo = control("destinationCombo");
            JButton teleport = control("teleportButton");
            JButton help = control("helpButton");
            JButton send = control("sendButton");
            JTextField command = control("commandField");
            combo.setSelectedItem("office");

            // 选择目的地时输入普通 go 命令会被当作无效目的地，选择框保留原选中项
            command.setText("go east");
            command.postActionEvent();
            assertEquals("", command.getText());
            assertEquals(PORTAL_LOCATION, location.getText());
            assertTrue(portalPanel.isVisible());
            assertTrue(combo.isEnabled());
            assertTrue(teleport.isEnabled());
            assertFalse(help.isEnabled());
            assertEquals(DESTINATIONS.size(), combo.getItemCount());
            assertEquals("office", combo.getSelectedItem());
            assertEquals(List.of(), exitButtonLabels());
            assertLogContains("> go east\nUnknown destination. Please choose again.\n");

            command.setText("3");
            send.doClick();
            assertEquals("", command.getText());
            assertEquals("当前位置：in the campus pub", location.getText());
            assertFalse(portalPanel.isVisible());
            assertFalse(combo.isEnabled());
            assertEquals(0, combo.getItemCount());
            assertFalse(teleport.isEnabled());
            assertTrue(help.isEnabled());
            assertEquals(List.of("east"), exitButtonLabels());
            assertLogContains("> 3\nYou teleport through the portal.\nYou are in the campus pub.");
        });
    }

    @Test
    void backButtonCancelsPortalAndQuitButtonEndsGameDuringSelection() throws Exception
    {
        onEdt(() -> {
            clickExit("south");
            clickExit("west");

            JLabel location = control("locationLabel");
            JPanel portalPanel = control("portalPanel");
            JButton back = control("backButton");
            JButton help = control("helpButton");
            JButton quit = control("quitButton");

            back.doClick();
            assertEquals(LAB_LOCATION, location.getText());
            assertEquals(List.of("east", "north", "west"), exitButtonLabels());
            assertFalse(portalPanel.isVisible());
            assertTrue(help.isEnabled());
            assertTrue(quit.isEnabled());
            assertLogContains("> back\nYou are in a computing lab.");

            // 取消后仍可重新进入 portal；选择期间的退出按钮同样结束会话
            clickExit("west");
            assertEquals(PORTAL_LOCATION, location.getText());
            assertTrue(portalPanel.isVisible());
            assertFalse(help.isEnabled());
            quit.doClick();
            assertGameOverView();
            JTextArea log = control("logArea");
            assertTrue(log.getText().endsWith("> quit\n" + GOODBYE));
        });
    }

    @Test
    void typedQuitEndsGameAndRestartResetsToFreshSession() throws Exception
    {
        onEdt(() -> {
            clickExit("east");
            JTextField command = control("commandField");
            JButton send = control("sendButton");
            command.setText("quit");
            send.doClick();
            assertGameOverView();
            JTextArea log = control("logArea");
            assertTrue(log.getText().endsWith("> quit\n" + GOODBYE));

            JButton restart = control("restartButton");
            restart.doClick();
            assertEquals(new GameSession().getWelcomeMessage(), log.getText());
            assertEquals(OUTSIDE_LOCATION, ((JLabel) control("locationLabel")).getText());
            assertEquals("可用出口：", ((JLabel) control("exitsLabel")).getText());
            assertEquals(List.of("east", "south", "west"), exitButtonLabels());
            assertFalse(((JPanel) control("portalPanel")).isVisible());
            JComboBox<String> combo = control("destinationCombo");
            assertFalse(combo.isEnabled());
            assertEquals(0, combo.getItemCount());
            assertFalse(((JButton) control("teleportButton")).isEnabled());
            for (String buttonName : List.of(
                    "helpButton", "backButton", "quitButton", "sendButton", "restartButton")) {
                JButton button = control(buttonName);
                assertTrue(button.isEnabled(), buttonName);
            }
            assertEquals("", command.getText());
            assertTrue(command.isEnabled());

            // 重新开始后的界面仍能驱动新会话
            clickExit("west");
            assertEquals("当前位置：in the campus pub", ((JLabel) control("locationLabel")).getText());
            assertLogContains("> go west\nYou are in the campus pub.");
        });
    }

    @Test
    void guiMainShowsAVisibleGameWindow() throws Exception
    {
        GuiMain.main(new String[0]);
        // GuiMain 通过 invokeLater 创建窗口；再排入一个 EDT 任务以确保创建已经完成
        onEdt(() -> {
        });

        onEdt(() -> {
            List<GameFrame> shownFrames = new ArrayList<>();
            for (Window window : Window.getWindows()) {
                if (window instanceof GameFrame gameFrame && gameFrame.isShowing()) {
                    shownFrames.add(gameFrame);
                }
            }
            try {
                assertEquals(1, shownFrames.size(), "GuiMain 应显示且仅显示一个游戏主窗口");
                GameFrame mainFrame = shownFrames.get(0);
                assertTrue(mainFrame.isVisible());
                assertEquals("World of Zuul - 图形版", mainFrame.getTitle());
                JTextArea log = (JTextArea) fieldValue(mainFrame, GameFrame.class, "logArea");
                assertNotNull(log);
                assertEquals(new GameSession().getWelcomeMessage(), log.getText());
            }
            finally {
                for (GameFrame shown : shownFrames) {
                    shown.dispose();
                }
            }
        });
    }

    private void assertGameOverView() throws Exception
    {
        assertEquals("当前位置：游戏已结束", ((JLabel) control("locationLabel")).getText());
        assertEquals("可用出口：", ((JLabel) control("exitsLabel")).getText());
        assertEquals(List.of(), exitButtonLabels());
        assertFalse(((JPanel) control("portalPanel")).isVisible());
        assertFalse(((JButton) control("teleportButton")).isEnabled());
        JComboBox<String> combo = control("destinationCombo");
        assertFalse(combo.isEnabled());
        assertEquals(0, combo.getItemCount());
        for (String buttonName : List.of("helpButton", "backButton", "quitButton", "sendButton")) {
            JButton button = control(buttonName);
            assertFalse(button.isEnabled(), buttonName);
        }
        assertFalse(((JTextField) control("commandField")).isEnabled());
        assertTrue(((JButton) control("restartButton")).isEnabled());
    }

    private void clickExit(String direction) throws Exception
    {
        JPanel panel = control("exitButtonsPanel");
        for (Component component : panel.getComponents()) {
            if (component instanceof JButton button && direction.equals(button.getText())) {
                button.doClick();
                return;
            }
        }
        fail("找不到出口按钮：" + direction);
    }

    private List<String> exitButtonLabels() throws Exception
    {
        JPanel panel = control("exitButtonsPanel");
        List<String> labels = new ArrayList<>();
        for (Component component : panel.getComponents()) {
            if (component instanceof JButton button) {
                labels.add(button.getText());
            }
        }
        return labels;
    }

    private void assertLogContains(String expected) throws Exception
    {
        String log = ((JTextArea) control("logArea")).getText();
        assertTrue(log.contains(expected),
                () -> "日志中应包含：\n" + expected + "\n实际日志：\n" + log);
    }

    @SuppressWarnings("unchecked")
    private <T> T control(String name) throws Exception
    {
        return (T) fieldValue(frame, GameFrame.class, name);
    }

    private static Object fieldValue(Object target, Class<?> declaringClass, String name) throws Exception
    {
        Field field = declaringClass.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    @FunctionalInterface
    private interface EdtAction
    {
        void run() throws Exception;
    }

    /**
     * 在 Swing 事件分派线程上同步执行操作，并把其中的断言错误原样传回测试线程。
     */
    private static void onEdt(EdtAction action) throws Exception
    {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
            return;
        }
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                action.run();
            }
            catch (Throwable thrown) {
                failure.set(thrown);
            }
        });
        Throwable thrown = failure.get();
        if (thrown == null) {
            return;
        }
        if (thrown instanceof Error error) {
            throw error;
        }
        if (thrown instanceof Exception exception) {
            throw exception;
        }
        throw new RuntimeException(thrown);
    }
}
