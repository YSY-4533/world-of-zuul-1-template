/**
 * 提供“World of Zuul”文本冒险游戏的示例实现。
 *
 * <p>该包包含游戏入口、主控类、命令解析器和房间模型：
 * <ul>
 *   <li>{@link cn.edu.whut.sept.zuul.Main}：创建游戏并启动主循环；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.Game}：构建房间地图并处理游戏命令；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.Parser}：把控制台输入解析为命令；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.Command} 与
 *       {@link cn.edu.whut.sept.zuul.CommandWords}：表示和校验命令；</li>
 *   <li>{@link cn.edu.whut.sept.zuul.Room}：表示带方向出口的房间。</li>
 * </ul>
 *
 * <p>当前实现提供基础的文本交互功能，作为软件工程实训中代码阅读、
 * 规范标注与功能扩充的起点。
 */
package cn.edu.whut.sept.zuul;
