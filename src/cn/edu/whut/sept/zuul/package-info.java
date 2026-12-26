/**
 * 提供“World of Zuul”文本冒险游戏的示例实现。
 *
 * <p>该包包含控制台与图形界面入口、共享游戏会话、命令解析器和房间模型：
 * <ul>
 *   <li>{@link cn.edu.whut.sept.zuul.Main}：创建控制台游戏并启动主循环；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.GuiMain} 与
 *       {@link cn.edu.whut.sept.zuul.GameFrame}：启动并呈现 Swing 图形界面；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.GameSession}：集中维护房间地图、
 *       玩家状态和命令执行规则，供两种界面共用；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.Game}：把共享会话适配到控制台输入输出；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.Parser}：读取控制台输入或解析已有文本为命令；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.Command} 与
 *       {@link cn.edu.whut.sept.zuul.CommandWords}：表示和校验命令；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.Room}：表示带方向出口的房间及其只读出口视图。</li>
 * </ul>
 *
 * <p>游戏在基础移动、帮助、退出与单步回退功能之上提供 portal 传送房间，
 * 并可通过控制台或图形界面执行同一套游戏功能。
 */
package cn.edu.whut.sept.zuul;
