package cn.edu.whut.sept.zuul;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * “World of Zuul”文本冒险游戏的主控类。
 *
 * <p>游戏由若干房间组成，玩家可以在房间之间移动探险。
 * {@code Game} 负责创建并连接所有房间、初始化命令解析器，
 * 并在主循环中读取和处理用户命令。
 *
 * <p>若要开始游戏，可创建 {@code Game} 的实例并调用 {@link #play()}。
 * 实例创建过程中会同时构建房间地图和解析器。
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Game
{
    /** 负责读取用户输入并生成命令的解析器。 */
    private Parser parser;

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

    /**
     * 创建游戏并初始化房间地图与命令解析器。
     */
    public Game()
    {
        // 创建全部房间并设置出口，建立初始地图
        createRooms();
        // 创建解析器，后续由 play() 从中逐条读取玩家命令
        parser = new Parser();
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
     * 运行游戏主循环：打印欢迎信息，重复读取并执行命令，直到玩家退出。
     */
    public void play()
    {
        // 显示欢迎语、帮助提示和初始房间描述
        printWelcome();

        boolean finished = false;
        // 只要玩家尚未退出，就读取下一条命令并交给 processCommand 执行
        while (! finished) {
            Command command = parser.getCommand();
            // 若命令要求退出，processCommand 返回 true，主循环随之结束
            finished = processCommand(command);
        }
        // 游戏循环结束后输出告别信息
        System.out.println("Thank you for playing.  Good bye.");
    }

    /**
     * 输出欢迎信息、操作提示以及当前房间的详细描述。
     */
    private void printWelcome()
    {
        // 用空行将欢迎信息与上方可能存在的输出分隔开
        System.out.println();
        System.out.println("Welcome to the World of Zuul!");
        System.out.println("World of Zuul is a new, incredibly boring adventure game.");
        System.out.println("Type 'help' if you need help.");
        // 欢迎语之后空一行，再显示玩家初始所在的房间
        System.out.println();
        System.out.println(currentRoom.getLongDescription());
    }

    /**
     * 根据解析后的命令执行对应操作。
     *
     * @param command 待处理的命令，由 {@link Parser#getCommand()} 生成
     * @return 命令要求退出游戏时返回 {@code true}，否则返回 {@code false}
     */
    private boolean processCommand(Command command)
    {
        // 默认继续游戏；quit 命令或传送菜单中的 quit 选择会把该标志改为 true
        boolean wantToQuit = false;

        // 命令词为 null 表示无法识别输入：提示后继续游戏
        if(command.isUnknown()) {
            System.out.println("I don't know what you mean...");
            return false;
        }

        // 取出已识别的命令词，按命令分派到对应的处理逻辑
        String commandWord = command.getCommandWord();
        switch (commandWord){
            case "help":{
                // 打印帮助信息和命令列表
                printHelp();
                break;
            }
            case "go":{
                // 尝试沿命令中的方向移动；在 portal 中选择退出时也会请求结束游戏
                wantToQuit = goRoom(command);
                break;
            }
            case "back":{
                // 返回上一次成功移动前所在的房间（基础版只支持回退一步）
                goBack(command);
                break;
            }
            case "quit":{
                // quit 返回 true 表示请求结束游戏
                wantToQuit = quit(command);
                break;
            }
        }
        //if (commandWord.equals("help")) {
            // 打印帮助信息和命令列表
        //    printHelp();
        //}
        // else if (commandWord.equals("go")) {
            // 尝试沿命令中的方向移动到相邻房间
        //    goRoom(command);
        //}
        //else if (commandWord.equals("quit")) {
            // quit 返回 true 表示请求结束游戏
        //    wantToQuit = quit(command);
        //}
        // 其他命令词不会到达此处：解析器只保留合法命令词
        // 返回是否应结束主循环
        return wantToQuit;
    }

    // 以下为各个用户命令的具体实现

    /**
     * 处理 {@code help} 命令，向用户显示帮助文字和可用命令列表。
     */
    private void printHelp()
    {
        // 输出游戏的引导式帮助文字
        System.out.println("You are lost. You are alone. You wander");
        System.out.println("around at the university.");
        // 空一行后列出解析器当前认可的全部命令词
        System.out.println();
        System.out.println("Your command words are:");
        parser.showCommands();
    }

    /**
     * 处理 {@code go} 命令，尝试沿指定方向进入相邻房间。
     *
     * <p>如果未提供方向，或者当前房间在该方向上没有出口，则打印提示信息且位置不变；
     * 移动成功后更新当前房间并显示新房间的描述和出口。进入传送房间 {@code portal} 时，
     * 立即显示传送菜单，等待玩家选择目的地、返回或退出。
     *
     * @param command 带有方向参数的 {@code go} 命令
     * @return 玩家在传送菜单中选择退出时返回 {@code true}，否则返回 {@code false}
     */
    private boolean goRoom(Command command)
    {
        // 若 go 后没有方向词，就无法确定目的地
        if(!command.hasSecondWord()) {
            System.out.println("Go where?");
            return false;
        }

        // 第二个词表示要尝试的出口方向
        String direction = command.getSecondWord();

        // 在当前房间的出口表中查找该方向的相邻房间
        Room nextRoom = currentRoom.getExit(direction);

        if (nextRoom == null) {
            // 该方向没有出口：提示没有门，玩家留在当前房间
            System.out.println("There is no door!");
        }
        else {
            // 找到出口：先记录移动前的房间，再更新玩家位置并输出新房间的描述
            previousRoom = currentRoom;
            currentRoom = nextRoom;
            System.out.println(currentRoom.getLongDescription());

            // 进入 portal 后立即进入选择流程，直到完成传送、返回或退出
            if (currentRoom == portal) {
                return chooseTeleportDestination();
            }
        }
        return false;
    }

    /**
     * 在传送房间中显示目的地菜单，并根据玩家输入完成传送或取消。
     *
     * <p>玩家可以输入从 1 开始的编号或房间名选择目的地，输入不区分大小写；
     * 无效输入会重新显示菜单。输入 {@code back} 返回进入 portal 前的房间，
     * 输入 {@code quit} 请求结束游戏。目的地不包括当前的 {@code portal} 本身。
     *
     * @return 玩家输入 {@code quit} 时返回 {@code true}，否则返回 {@code false}
     */
    private boolean chooseTeleportDestination()
    {
        while (true) {
            // 每次选择都重新显示编号和用法，保证每次提示与当前可选目的地一致
            System.out.println();
            System.out.println("Choose a teleport destination:");
            int number = 1;
            for (String roomName : teleportDestinations.keySet()) {
                System.out.println("  " + number + ". " + roomName);
                number++;
            }
            System.out.println("Enter a number or room name, or type 'back' to return, or 'quit' to quit.");
            System.out.print("> ");

            // 使用解析器的同一输入源，读取完整一行作为传送选择
            String choice = parser.readLine().trim();

            // back 放弃传送并退出 portal，回到进入 portal 前所在的房间
            if (choice.equalsIgnoreCase("back")) {
                if (!returnToPreviousRoom()) {
                    continue;
                }
                return false;
            }

            // quit 将退出请求通过返回值逐层交给 play() 的主循环
            if (choice.equalsIgnoreCase("quit")) {
                return true;
            }

            Room destination = findTeleportDestination(choice);
            if (destination == null) {
                // 无效输入不改变位置，重新提示并等待玩家选择
                System.out.println("Unknown destination. Please choose again.");
                continue;
            }

            // 传送不属于普通 go 移动，保留进入 portal 前的回退记录；
            // 若目的地正是该记录中的房间，玩家已回到那里，记录不再有回退意义
            if (destination == previousRoom) {
                previousRoom = null;
            }
            currentRoom = destination;
            System.out.println("You teleport through the portal.");
            System.out.println(currentRoom.getLongDescription());
            return false;
        }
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
     * 无附加参数且存在可用记录时，恢复当前房间并显示其描述和出口；
     * 否则给出提示且玩家位置不变。
     *
     * @param command 待处理的 {@code back} 命令
     */
    private void goBack(Command command)
    {
        // back 后不应带有参数；若有附加词则按无效请求处理，保留原有回退记录
        if (command.hasSecondWord()) {
            System.out.println("Back what?");
            return;
        }

        // 尝试回到记录中的房间；没有记录时会输出提示并保持位置
        returnToPreviousRoom();
    }

    /**
     * 返回到 {@code previousRoom} 记录的房间，并在成功后清除该记录。
     *
     * <p>该辅助方法只负责执行回退，供普通 {@code back} 命令和传送菜单中的
     * {@code back} 选项共用。没有可返回的房间时输出提示并返回 {@code false}。
     *
     * @return 成功返回上一个房间时返回 {@code true}，否则返回 {@code false}
     */
    private boolean returnToPreviousRoom()
    {
        // 从未成功移动或已使用过回退时，不存在可返回的上一个房间
        if (previousRoom == null) {
            System.out.println("There is no room to go back to.");
            return false;
        }

        // 恢复移动前所在的房间，并清除记录，限定为基础版的单步回退
        currentRoom = previousRoom;
        previousRoom = null;
        System.out.println(currentRoom.getLongDescription());
        return true;
    }

    /**
     * 处理 {@code quit} 命令，根据是否带有附加参数决定能否退出。
     *
     * <p>仅输入 {@code quit} 时返回 {@code true} 结束游戏；
     * 若 {@code quit} 后还有其他词，则提示 {@code Quit what?} 并让游戏继续。
     *
     * @param command 待处理的 {@code quit} 命令
     * @return 确认退出时返回 {@code true}，否则返回 {@code false}
     */
    private boolean quit(Command command)
    {
        if(command.hasSecondWord()) {
            // quit 后带有多余参数，视为无效的退出请求
            System.out.println("Quit what?");
            return false;
        }
        else {
            // 没有多余参数，通知调用方结束游戏主循环
            return true;
        }
    }
}
