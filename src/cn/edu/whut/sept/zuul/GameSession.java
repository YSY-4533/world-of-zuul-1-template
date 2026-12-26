package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 与输入输出方式无关的游戏会话。
 *
 * <p>本类集中维护房间地图、玩家位置、回退记录和传送选择状态，并把每条输入
 * 转换为应当显示的文本。控制台入口 {@link Game} 和图形界面 {@link GameFrame}
 * 共用同一个会话实现，因此两种界面遵循完全相同的游戏规则。
 *
 * <p>{@link #submit(String)} 每次接收一整行玩家输入，并返回本次操作产生的文本；
 * 调用方负责显示文本和输出提示符。本类不读取标准输入，也不直接向标准输出打印。
 *
 * @see Game
 * @see GameFrame
 */
public class GameSession
{
    /** 游戏结束时显示的告别信息，包含结尾换行。 */
    public static final String GOODBYE_MESSAGE = "Thank you for playing.  Good bye.\n";

    /** 提供合法命令词及其顺序，用于生成帮助信息。 */
    private final CommandWords commandWords = new CommandWords();

    /** 可传送的目标房间，键为房间名称，映射顺序决定传送菜单的编号顺序。 */
    private final Map<String, Room> teleportDestinations = new LinkedHashMap<>();

    /** 传送房间；玩家进入后通过传送菜单选择目的地。 */
    private Room portal;

    /** 玩家当前所在的房间，初始位置为地图入口 {@code outside}。 */
    private Room currentRoom;

    /**
     * 供 {@code back} 返回的房间。通过出口移动（包括进入 portal）时记录出发房间，
     * 传送到目的地时保留该记录；没有可回退的房间时为 {@code null}。
     */
    private Room previousRoom;

    /** 玩家是否正在传送房间中等待选择目的地。 */
    private boolean choosingDestination;

    /** 玩家是否已通过 quit（包括传送菜单中的 quit）结束本次游戏。 */
    private boolean finished;

    /**
     * 创建新的游戏会话，并初始化房间地图与玩家初始位置。
     */
    public GameSession()
    {
        // 创建全部房间并设置出口，建立初始地图
        createRooms();
    }

    /**
     * 创建游戏中的六个房间，并为它们设置出口及传送关系。
     *
     * <p>普通房间连接关系为：{@code outside} 与 {@code theater}、{@code pub}、
     * {@code lab} 相连，{@code lab} 又与 {@code office} 相连；{@code lab} 向西可进入
     * 传送房间 {@code portal}。同时按菜单顺序登记除 {@code portal} 本身外的所有房间，
     * 作为传送目的地。
     * 玩家的初始房间为 {@code outside}。
     */
    private void createRooms()
    {
        // 声明五个普通房间的局部引用；传送房间 portal 由同名字段保存
        Room outside, theater, pub, lab, office;

        // 创建房间并设置各自的文字描述
        outside = new Room("outside the main entrance of the university");
        theater = new Room("in a lecture theater");
        pub = new Room("in the campus pub");
        lab = new Room("in a computing lab");
        office = new Room("in the computing admin office");
        portal = new Room("a portal");

        // 登记玩家可选择的传送目的地，顺序即传送菜单中显示的编号顺序
        teleportDestinations.put("outside", outside);
        teleportDestinations.put("theater", theater);
        teleportDestinations.put("pub", pub);
        teleportDestinations.put("lab", lab);
        teleportDestinations.put("office", office);

        // outside 有三个出口，分别通向 east、south 和 west 方向的房间
        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);

        // theater 只能向西返回 outside
        theater.setExit("west", outside);

        // pub 只能向东返回 outside
        pub.setExit("east", outside);

        // lab 可向北返回 outside，也可向东进入 office，还可向西进入 portal
        lab.setExit("north", outside);
        lab.setExit("east", office);
        lab.setExit("west", portal);

        // office 只能向西返回 lab
        office.setExit("west", lab);

        // 将玩家初始位置设为 outside
        currentRoom = outside;
    }

    /**
     * 返回游戏开始时显示的欢迎信息、帮助提示和初始房间描述。
     *
     * @return 以换行开头、以换行结尾的欢迎文本
     */
    public String getWelcomeMessage()
    {
        // 欢迎语与房间描述之间保留一个空行，与控制台版本保持一致
        return "\nWelcome to the World of Zuul!\n"
                + "World of Zuul is a new, incredibly boring adventure game.\n"
                + "Type 'help' if you need help.\n\n"
                + currentRoom.getLongDescription() + "\n";
    }

    /**
     * 提交玩家输入的一整行文本，执行对应操作并返回本次操作产生的输出。
     *
     * <p>当玩家正在传送房间中选择目的地时，本方法把输入解释为菜单编号、
     * 房间名称、{@code back} 或 {@code quit}；否则把输入解析为普通游戏命令。
     * 传入 {@code null} 等同于提交空行。游戏已结束后，后续输入被忽略并返回空字符串。
     *
     * @param inputLine 玩家输入的原始一行文本，可以为 {@code null}
     * @return 本次操作产生的文本；命令被接受退出或被忽略时返回空字符串
     */
    public String submit(String inputLine)
    {
        if (finished) {
            return "";
        }

        if (choosingDestination) {
            String choice = inputLine == null ? "" : inputLine.trim();
            return handleTeleportChoice(choice);
        }

        // 普通状态：由解析器生成命令，再交给命令分派逻辑执行
        Command command = Parser.parseCommand(inputLine);
        return processCommand(command);
    }

    /**
     * 判断玩家是否正在传送房间中等待选择目的地。
     *
     * @return 正在等待传送选择时返回 {@code true}，否则返回 {@code false}
     */
    public boolean isChoosingDestination()
    {
        return choosingDestination;
    }

    /**
     * 判断本次游戏是否已结束。
     *
     * @return 玩家已确认退出时返回 {@code true}，否则返回 {@code false}
     */
    public boolean isFinished()
    {
        return finished;
    }

    /**
     * 返回玩家当前所在的房间。
     *
     * <p>该访问方法供界面读取当前位置描述和可用出口；修改房间状态应通过
     * {@link #submit(String)} 提交游戏命令完成。
     *
     * @return 玩家当前所在的房间
     */
    public Room getCurrentRoom()
    {
        return currentRoom;
    }

    /**
     * 按传送菜单中的显示顺序返回可选目的地名称。
     *
     * @return 新的可变列表，包含除 portal 本身外的所有目的地名称
     */
    public List<String> getTeleportDestinations()
    {
        return new ArrayList<>(teleportDestinations.keySet());
    }

    /**
     * 根据解析后的命令执行对应操作，并返回要显示的输出。
     *
     * @param command 待处理的命令，由 {@link Parser#parseCommand(String)} 生成
     * @return 本次命令产生的输出文本；不产生输出的成功 quit 命令返回空字符串
     */
    private String processCommand(Command command)
    {
        // 命令词为 null 表示无法识别输入：提示后继续游戏
        if (command.isUnknown()) {
            return "I don't know what you mean...\n";
        }

        // 取出已识别的命令词，按命令分派到对应的处理逻辑
        String commandWord = command.getCommandWord();
        switch (commandWord) {
            case "help":
                // 生成帮助信息和命令列表
                return getHelpMessage();
            case "go":
                // 尝试沿命令中的方向移动；进入 portal 时显示传送目的地菜单
                return goRoom(command);
            case "back":
                // 返回上一次成功移动前所在的房间（基础版只支持回退一步）
                return goBack(command);
            case "quit":
                // 仅在没有多余参数时把会话标记为已结束
                return quit(command);
            default:
                // 解析器只保留合法命令词；该分支为未知命令词提供统一的防御性处理
                return "I don't know what you mean...\n";
        }
    }

    /**
     * 生成 {@code help} 命令的帮助文字和可用命令列表。
     *
     * @return 帮助信息，以换行结尾
     */
    private String getHelpMessage()
    {
        // 输出引导式帮助文字、空行，以及与合法性校验共用同一份命令列表
        return "You are lost. You are alone. You wander\n"
                + "around at the university.\n\n"
                + "Your command words are:\n"
                + commandWords.getCommandList() + "\n";
    }

    /**
     * 处理 {@code go} 命令，尝试沿指定方向进入相邻房间。
     *
     * <p>如果未提供方向，或者当前房间在该方向上没有出口，则返回提示信息且位置不变；
     * 移动成功后更新当前房间并返回新房间的描述和出口。进入传送房间 {@code portal} 时，
     * 还会返回传送菜单并把会话切换到等待传送选择的状态。
     *
     * @param command 带有方向参数的 {@code go} 命令
     * @return 本次移动产生的输出文本
     */
    private String goRoom(Command command)
    {
        // 若 go 后没有方向词，就无法确定目的地
        if (!command.hasSecondWord()) {
            return "Go where?\n";
        }

        // 第二个词表示要尝试的出口方向
        String direction = command.getSecondWord();

        // 在当前房间的出口表中查找该方向的相邻房间
        Room nextRoom = currentRoom.getExit(direction);
        if (nextRoom == null) {
            // 该方向没有出口：提示没有门，玩家留在当前房间
            return "There is no door!\n";
        }

        // 找到出口：先记录移动前的房间，再更新玩家位置并生成新房间的描述
        previousRoom = currentRoom;
        currentRoom = nextRoom;
        String output = currentRoom.getLongDescription() + "\n";

        // 进入 portal 后立即进入选择状态，并附上可选目的地的菜单
        if (currentRoom == portal) {
            choosingDestination = true;
            output += getTeleportMenu();
        }
        return output;
    }

    /**
     * 生成传送目的地菜单，供进入 portal、无效输入后重新提示时使用。
     *
     * @return 以换行开头的传送菜单文本，以换行结尾
     */
    private String getTeleportMenu()
    {
        StringBuilder menu = new StringBuilder();
        menu.append("\nChoose a teleport destination:\n");
        int number = 1;
        for (String roomName : teleportDestinations.keySet()) {
            menu.append("  ").append(number).append(". ").append(roomName).append('\n');
            number++;
        }
        menu.append("Enter a number or room name, or type 'back' to return, or 'quit' to quit.\n");
        return menu.toString();
    }

    /**
     * 处理传送房间中提交的一行选择。
     *
     * <p>玩家可以输入从 1 开始的编号或房间名选择目的地，输入不区分大小写；
     * 无效输入返回提示并重新显示菜单。输入 {@code back} 返回进入 portal 前的房间，
     * 输入 {@code quit} 请求结束游戏。目的地不包括 {@code portal} 本身。
     *
     * @param choice 去掉首尾空白后的玩家输入
     * @return 本次选择产生的输出文本；确认退出时返回空字符串
     */
    private String handleTeleportChoice(String choice)
    {
        // back 放弃传送并退出 portal，回到进入 portal 前所在的房间
        if (choice.equalsIgnoreCase("back")) {
            if (previousRoom == null) {
                // 正常情况下进入 portal 时必有一条回退记录；若缺失则留在菜单中
                return "There is no room to go back to.\n" + getTeleportMenu();
            }
            choosingDestination = false;
            return returnToPreviousRoom();
        }

        // quit 结束整个会话，调用方随后显示告别信息
        if (choice.equalsIgnoreCase("quit")) {
            choosingDestination = false;
            finished = true;
            return "";
        }

        Room destination = findTeleportDestination(choice);
        if (destination == null) {
            // 无效输入不改变位置，重新提示并等待玩家选择
            return "Unknown destination. Please choose again.\n" + getTeleportMenu();
        }

        // 传送不属于普通 go 移动，保留进入 portal 前的回退记录；
        // 若目的地正是该记录中的房间，玩家已回到那里，记录不再有回退意义
        if (destination == previousRoom) {
            previousRoom = null;
        }
        currentRoom = destination;
        choosingDestination = false;
        return "You teleport through the portal.\n" + currentRoom.getLongDescription() + "\n";
    }

    /**
     * 根据玩家输入的菜单编号或房间名称查找传送目的地。
     *
     * @param choice 去掉首尾空白后的玩家输入
     * @return 匹配的房间；输入为空、编号无效或名称不存在时返回 {@code null}
     */
    private Room findTeleportDestination(String choice)
    {
        if (choice.isEmpty()) {
            return null;
        }

        // 输入能解析为整数时，按菜单中从 1 开始的编号查找
        try {
            int number = Integer.parseInt(choice);
            int currentNumber = 1;
            for (Room room : teleportDestinations.values()) {
                if (currentNumber == number) {
                    return room;
                }
                currentNumber++;
            }
            return null;
        }
        catch (NumberFormatException e) {
            // 非数字输入按房间名称查找，并忽略大小写
            return teleportDestinations.get(choice.toLowerCase(Locale.ROOT));
        }
    }

    /**
     * 处理 {@code back} 命令，把玩家带回上一次成功移动前所在的房间。
     *
     * <p>基础版只记录一步：回退成功后清除记录，不能继续逐层回退。
     * 无附加参数且存在可用记录时，恢复当前房间并返回其描述和出口；
     * 否则返回提示且玩家位置不变。
     *
     * @param command 待处理的 {@code back} 命令
     * @return 回退结果或错误提示文本
     */
    private String goBack(Command command)
    {
        // back 后不应带有参数；若有附加词则按无效请求处理，保留原有回退记录
        if (command.hasSecondWord()) {
            return "Back what?\n";
        }

        // 尝试回到记录中的房间；没有记录时返回提示并保持位置
        return returnToPreviousRoom();
    }

    /**
     * 返回到 {@code previousRoom} 记录的房间，并在成功后清除该记录。
     *
     * <p>该辅助方法只负责执行回退，供普通 {@code back} 命令和传送菜单中的
     * {@code back} 选项共用。没有可返回的房间时返回提示文本。
     *
     * @return 回退成功时为房间描述；否则为不可回退的提示
     */
    private String returnToPreviousRoom()
    {
        // 从未成功移动或已使用过回退时，不存在可返回的上一个房间
        if (previousRoom == null) {
            return "There is no room to go back to.\n";
        }

        // 恢复移动前所在的房间，并清除记录，限定为基础版的单步回退
        currentRoom = previousRoom;
        previousRoom = null;
        return currentRoom.getLongDescription() + "\n";
    }

    /**
     * 处理 {@code quit} 命令，根据是否带有附加参数决定能否退出。
     *
     * <p>仅输入 {@code quit} 时把会话标记为已结束并返回空字符串；
     * 若 {@code quit} 后还有其他词，则返回提示并让游戏继续。
     *
     * @param command 待处理的 {@code quit} 命令
     * @return 无效退出请求的提示文本；确认退出时返回空字符串
     */
    private String quit(Command command)
    {
        if (command.hasSecondWord()) {
            // quit 后带有多余参数，视为无效的退出请求
            return "Quit what?\n";
        }

        // 没有多余参数，将当前会话标记为已结束
        finished = true;
        return "";
    }
}
