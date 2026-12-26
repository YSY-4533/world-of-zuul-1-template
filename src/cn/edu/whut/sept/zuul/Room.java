package cn.edu.whut.sept.zuul;

import java.util.Collections;
import java.util.HashMap;
import java.util.Set;

/**
 * 表示游戏中的一个房间。
 *
 * <p>每个房间包含一段文字描述，并维护从出口方向到相邻房间的映射。
 * 当前示例中的房间只保存出口关系，尚未包含物品或玩家。
 *
 * @see Game
 */
public class Room
{
    /** 房间的文字描述，例如 {@code in a lecture theater}。 */
    private String description;

    /** 从出口方向（如 {@code east}）到相邻房间的映射。 */
    private HashMap<String, Room> exits;

    /**
     * 创建具有指定描述的房间，并初始化空的出口映射。
     *
     * @param description 房间的文字描述
     */
    public Room(String description)
    {
        // 保存房间描述，供短描述与长描述查询使用
        this.description = description;
        // 创建空的出口表，之后可通过 setExit 添加方向到相邻房间的映射
        exits = new HashMap<>();
    }

    /**
     * 为当前房间设置一个方向出口。
     *
     * <p>若该方向已存在出口，新房间将替换原有的相邻房间。
     *
     * @param direction 出口方向，例如 {@code east}
     * @param neighbor  通过该方向可到达的相邻房间
     */
    public void setExit(String direction, Room neighbor)
    {
        // 将出口方向与目标房间关联；同一方向重复设置会覆盖旧值
        exits.put(direction, neighbor);
    }

    /**
     * 返回房间的简短描述。
     *
     * @return 创建房间时提供的描述文本
     */
    public String getShortDescription()
    {
        return description;
    }

    /**
     * 返回房间的完整描述，包含房间描述和所有出口方向。
     *
     * @return 以 {@code You are } 开头并附有出口列表的描述文本
     */
    public String getLongDescription()
    {
        // 将房间描述与出口列表拼接成用于终端显示的长描述
        return "You are " + description + ".\n" + getExitString();
    }

    /**
     * 构造当前房间所有出口方向的显示文本。
     *
     * @return 以 {@code Exits:} 开头、后接各出口方向的字符串
     */
    private String getExitString()
    {
        String returnString = "Exits:";
        Set<String> keys = exits.keySet();
        // 遍历出口方向，并以空格分隔追加到结果中
        for(String exit : keys) {
            returnString += " " + exit;
        }
        return returnString;
    }

    /**
     * 查询指定方向的相邻房间。
     *
     * @param direction 要查询的出口方向
     * @return 该方向连接的房间；不存在该方向时返回 {@code null}
     */
    public Room getExit(String direction)
    {
        // 从出口映射中查找目标房间，找不到时返回 null
        return exits.get(direction);
    }

    /**
     * 返回当前房间所有出口方向的只读集合。
     *
     * <p>该视图不创建副本，修改房间出口后集合内容会同步变化，
     * 但调用方不能通过该视图增删方向。
     *
     * @return 当前房间全部出口方向组成的只读集合
     */
    public Set<String> getExitDirections()
    {
        // 只读包装避免界面等调用方绕过 setExit 直接修改出口表
        return Collections.unmodifiableSet(exits.keySet());
    }
}
